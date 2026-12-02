# kmpy-msteams-api

Kotlin Multiplatform transliteration of Microsoft Teams SDK `microsoft-teams-api`, seeded from KotlinMania template `95834cc`. Upstream is [microsoft/teams.py `v2.2.1`][upstream]. The unmodified Python sources and license are pinned under `tmp/teams.py-2.2.1/`. The release archive SHA-256 is `540b2820199150b8528565f426c169e4d590520abd1c9b63a8093a3fbc8c2ae1`.

## Translated modules (134 import-closed modules)

Batch-generated with PascalCase filenames via [scripts/regenerate-python.sh](scripts/regenerate-python.sh) using `python-kotlin-antlr translate-batch` (`io.github.kotlinmania.pythonantlr`) across the import-closed subset of `packages/api/src/microsoft_teams/api`, with Pydantic `modelValidate` / `modelDump` / `PyValueEnum`, `@field_validator` (`before` / `after`), `@model_validator` (`after`), `@experimental` warnings, `Literal[...]` constraints, left-to-right 2-model unions, discriminated unions (`Field(discriminator=...)` / `Discriminator(...)`), and `Enum | str` coercion (`pyRequireEnumOrString` / `pyOptionalEnumOrString`):

- `api/auth` (4 modules): `caller.py`, `cloud_environment.py`, `credentials.py`, `token.py`
- `api/activities/event` (1 module): `agent_lifecycle/value.py`
- `api/models` (129 modules): `account.py`, `action.py`, `agentic_identity.py`, `app_based_link_query.py`, `cache_info.py`, `channel_id.py`, `conversation_type.py`, `custom_base_model.py`, `delivery_mode.py`, `error.py`, `importance.py`, `input_hint.py`, `reaction_feedback.py`, `stream_type.py`, `suggested_actions.py`, `team_details.py`, `team_type.py`, `text_format.py`, plus `adaptive_card/*`, `attachment/*`, `card/*` (including `thumbnail_card.py`), `channel_data/*` (including `channel_data.py`), `config/*`, `conversation/*` (including `paged_members_result.py`), `entity/*` (including `citation_entity.py`, `entity.py`, `mention_entity.py`, `plan_info_entity.py`, `quoted_reply_entity.py`, `stream_info_entity.py`, `targeted_message_info_entity.py`, `unknown_entity.py`), `file/*`, `html_widget/*` (including `call_tool_result.py`, `update_model_context.py`), `meetings/*`, `message/*`, `messaging_extension/*`, `o365/*`, `oauth/*`, `search/*`, `sign_in/*` (including `card.py`), `tab/*`, `task_module/*`, `token/*` (including `response.py`), and `token_exchange/*`.

Tests in `src/common/commonTest` (53 tests total): auto-generated pytest suites from [scripts/regenerate-python-tests.sh](scripts/regenerate-python-tests.sh) ([CardActionTest.kt](src/common/commonTest/kotlin/io/github/kotlinmania/msteams/api/unit/CardActionTest.kt), [ConversationTypeTest.kt](src/common/commonTest/kotlin/io/github/kotlinmania/msteams/api/unit/ConversationTypeTest.kt), [QuotedReplyEntityTest.kt](src/common/commonTest/kotlin/io/github/kotlinmania/msteams/api/unit/QuotedReplyEntityTest.kt)), plus ported suites (`CallToolResultTest`, `ChannelDataTest`, `CitationEntityTest`, `CloudEnvironmentTest`, `EntityDiscriminatorTest`, `PlanInfoEntityTest`, `TargetedMessageInfoEntityTest`, `ApiModelsTest`, `AgentLifecycleValueTest`, `ChannelDataSubmodelsTest`, `CustomBaseModelTest`, `OpenProtocolVocabulariesModelTest`, `SensitivityUsageInfoTest`).

## Verification

```sh
./scripts/regenerate-python.sh --check
./scripts/regenerate-python-tests.sh --check
./gradlew test
./gradlew build
```

Verified locally: `./scripts/regenerate-python.sh --check` (0 drift), `./scripts/regenerate-python-tests.sh --check` (0 drift), `ktlintCheck`, `detekt`, `detektMainAndroid`, `detektDeviceTestAndroid`, `allTests` (53 tests across JVM, JS browser + Node, WasmJS browser + Node, WasmWasi Node, macosArm64, iosSimulatorArm64, tvosSimulatorArm64, watchosSimulatorArm64), `testAndroidHostTest`, Apple Debug/Release XCFramework links (`assembleMsteamsApiXCFramework`), Android device tests (`verifyAndroidDeviceTestResults`: 53 passed), `validateAndroidNativeArm64Runtime` (53 passed), `validateLinuxArm64Runtime` (53 passed), `validateLinuxX64Runtime` (53 passed), `validateMingwX64Runtime` (53 passed), and `swiftExportSmokeTest` (`MsteamsApiExportTests`: 1 test in 1 suite passed). `validateAndroidNativeX64Runtime` is skipped on this host because no online Android x86_64 emulator is connected (`emulator-5554` is `arm64-v8a`).

[upstream]: https://github.com/microsoft/teams.py/tree/v2.2.1
