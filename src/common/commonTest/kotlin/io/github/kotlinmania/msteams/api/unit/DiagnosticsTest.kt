package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyHttpAsyncClient
import io.github.kotlinmania.kmpy.lang.PyHttpMockTransport
import io.github.kotlinmania.kmpy.lang.PyHttpResponse
import io.github.kotlinmania.kmpy.lang.PyHttpStatusError
import io.github.kotlinmania.kmpy.lang.PyImportlibMetadata
import io.github.kotlinmania.kmpy.lang.PyOtelInMemoryMeterProvider
import io.github.kotlinmania.kmpy.lang.PyOtelInMemoryMetricReader
import io.github.kotlinmania.kmpy.lang.PyOtelMeter
import io.github.kotlinmania.kmpy.lang.PyOtelMeterProvider
import io.github.kotlinmania.kmpy.lang.PyOtelMetrics
import io.github.kotlinmania.kmpy.lang.PyOtelNoopMeter
import io.github.kotlinmania.kmpy.lang.PyOtelSpanKind
import io.github.kotlinmania.kmpy.lang.PyOtelStatusCode
import io.github.kotlinmania.kmpy.lang.PyOtelTrace
import io.github.kotlinmania.msteams.api.diagnostics.API_ATTRIBUTE_NAMES
import io.github.kotlinmania.msteams.api.diagnostics.API_AUTH_FLOWS
import io.github.kotlinmania.msteams.api.diagnostics.API_METRIC_NAMES
import io.github.kotlinmania.msteams.api.diagnostics.API_OUTBOUND_OPERATIONS
import io.github.kotlinmania.msteams.api.diagnostics.API_SPAN_NAMES
import io.github.kotlinmania.msteams.api.diagnostics.ApiOutboundTelemetryMetadata
import io.github.kotlinmania.msteams.api.diagnostics.ApiOutboundTelemetryMiddleware
import io.github.kotlinmania.msteams.api.diagnostics.TEAMS_API_METER_NAME
import io.github.kotlinmania.msteams.api.diagnostics.TEAMS_API_TRACER_NAME
import io.github.kotlinmania.msteams.api.diagnostics.TeamsApiTelemetry
import io.github.kotlinmania.msteams.api.diagnostics.getMeter
import io.github.kotlinmania.msteams.api.diagnostics.getTracer
import io.github.kotlinmania.msteams.api.diagnostics.recordException
import io.github.kotlinmania.msteams.api.diagnostics.recordOutboundCall
import io.github.kotlinmania.msteams.api.diagnostics.recordOutboundError
import io.github.kotlinmania.msteams.common.http.Client
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame

class DiagnosticsTest {
    @Test
    fun publicTelemetryNamesAreExported() {
        assertEquals("Microsoft.Teams.Api", TEAMS_API_TRACER_NAME)
        assertEquals("Microsoft.Teams.Api", TEAMS_API_METER_NAME)
        assertEquals("Microsoft.Teams.Api", TeamsApiTelemetry.tracerName)
        assertEquals("Microsoft.Teams.Api", TeamsApiTelemetry.meterName)
        assertEquals(
            PyImportlibMetadata.version("microsoft-teams-api"),
            TeamsApiTelemetry.instrumentationVersion,
        )
    }

    @Test
    fun runtimeInstrumentationNamesStayInternalToDiagnostics() {
        // Kotlin uses explicit package separation (api.diagnostics) rather than Python __all__ re-export lists.
        assertEquals("operation", API_ATTRIBUTE_NAMES.operation)
        assertEquals("app_only", API_AUTH_FLOWS.appOnly)
        assertEquals("microsoft.teams.outbound.calls", API_METRIC_NAMES.outboundCalls)
        assertEquals("create", API_OUTBOUND_OPERATIONS.create)
        assertEquals("microsoft.teams.api.client", API_SPAN_NAMES.apiClient)
    }

    @Test
    fun helpersUseCanonicalSourceNames() {
        val tracerProvider = RecordingTracerProvider()
        val tracer =
            PyOtelTrace.withTracerProvider(tracerProvider) {
                getTracer()
            }
        assertEquals<List<Pair<String, String?>>>(
            listOf("Microsoft.Teams.Api" to TeamsApiTelemetry.instrumentationVersion),
            tracerProvider.calls,
        )
        assertSame(tracerProvider.tracer, tracer)

        val meterCalls = mutableListOf<Pair<String, String?>>()
        val fakeMeter = PyOtelNoopMeter()
        val meterProvider =
            object : PyOtelMeterProvider {
                override fun getMeter(
                    name: String,
                    version: String?,
                ): PyOtelMeter {
                    meterCalls += name to version
                    return fakeMeter
                }
            }
        val meter =
            PyOtelMetrics.withMeterProvider(meterProvider) {
                getMeter()
            }
        assertEquals<List<Pair<String, String?>>>(
            listOf("Microsoft.Teams.Api" to TeamsApiTelemetry.instrumentationVersion),
            meterCalls,
        )
        assertSame(fakeMeter, meter)
    }

    @Test
    fun outboundMetricsAreRecordedWithOperationAttribute() {
        val metricReader = PyOtelInMemoryMetricReader()
        val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))

        PyOtelMetrics.withMeterProvider(meterProvider) {
            recordOutboundCall("create")
            recordOutboundError("create")
        }

        val metricsData = assertNotNull(metricReader.getMetricsData())
        val metrics =
            metricsData.resourceMetrics
                .flatMap { it.scopeMetrics }
                .flatMap { it.metrics }
                .associateBy { it.name }

        val callsPoint = metrics.getValue("microsoft.teams.outbound.calls").dataPoints.single()
        val errorsPoint = metrics.getValue("microsoft.teams.outbound.errors").dataPoints.single()
        assertEquals(1L, callsPoint.value)
        assertEquals(mapOf<String, Any?>("operation" to "create"), callsPoint.attributes)
        assertEquals(1L, errorsPoint.value)
        assertEquals(mapOf<String, Any?>("operation" to "create"), errorsPoint.attributes)
        meterProvider.shutdown()
    }

    @Test
    fun recordExceptionMarksSpanError() {
        val span =
            RecordingSpan(
                name = "test",
                kind = PyOtelSpanKind.INTERNAL,
                recordExceptionFlag = false,
                setStatusOnExceptionFlag = false,
            )
        val exception = RuntimeException("boom")

        recordException(span, exception)

        assertEquals(listOf<Throwable>(exception), span.recordedExceptions)
        val status = span.statuses.single()
        assertEquals(PyOtelStatusCode.ERROR, status.statusCode)
        assertEquals("boom", status.description)
    }

    @Test
    fun httpx2StatusErrorRecordsOutboundSpanAndMetric() =
        runTest {
            val tracerProvider = RecordingTracerProvider()
            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))
            val client =
                Client(
                    http =
                        PyHttpAsyncClient(
                            transport =
                                PyHttpMockTransport {
                                    PyHttpResponse(statusCode = 503, content = ByteArray(0))
                                },
                        ),
                )
            client.use(ApiOutboundTelemetryMiddleware())

            val raised =
                PyOtelTrace.withTracerProviderSuspend(tracerProvider) {
                    PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                        assertFailsWith<PyHttpStatusError> {
                            client.get(
                                "https://example.test/send",
                                kwargs = mapOf("_metadata" to ApiOutboundTelemetryMetadata("create")),
                            )
                        }
                    }
                }

            val metrics =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
                    .associateBy { it.name }
            val callsPoint = metrics.getValue("microsoft.teams.outbound.calls").dataPoints.single()
            val errorsPoint = metrics.getValue("microsoft.teams.outbound.errors").dataPoints.single()
            assertEquals(1L, callsPoint.value)
            assertEquals(mapOf<String, Any?>("operation" to "create"), callsPoint.attributes)
            assertEquals(1L, errorsPoint.value)
            assertEquals(mapOf<String, Any?>("operation" to "create"), errorsPoint.attributes)

            val span = tracerProvider.tracer.spans.single()
            assertEquals(listOf<Throwable>(raised), span.recordedExceptions)
            assertEquals(PyOtelStatusCode.ERROR, span.statuses.single().statusCode)
            meterProvider.shutdown()
        }
}
