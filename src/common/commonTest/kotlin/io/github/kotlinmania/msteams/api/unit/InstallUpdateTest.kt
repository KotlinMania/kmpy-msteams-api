// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_install_update.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.installupdate.InstalledUpgradeActivity
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallUpdateTest {
    @Test
    fun installationUpdateUpgradeParses() {
        val payload =
            mapOf(
                "action" to "upgrade",
                "channelId" to "msteams",
                "conversation" to
                    mapOf(
                        "conversationType" to "personal",
                        "id" to "xxx",
                        "tenantId" to "xxx",
                    ),
                "entities" to
                    listOf(
                        mapOf(
                            "locale" to "en-US",
                            "type" to "clientInfo",
                        ),
                    ),
                "from" to
                    mapOf(
                        "aadObjectId" to "xxx",
                        "id" to "xxx",
                    ),
                "id" to "xxx",
                "recipient" to
                    mapOf(
                        "id" to "xxx",
                        "name" to "xxx",
                    ),
                "serviceUrl" to "https://smba.trafficmanager.net/emea/xxx/",
                "timestamp" to "2026-08-26T13:38:36.356Z",
                "type" to "installationUpdate",
            )

        val activity = InstalledUpgradeActivity.modelValidate(payload)
        assertEquals("upgrade", activity.action)
    }
}
