# kmpy-msteams-api

Kotlin Multiplatform transliteration of Microsoft Teams SDK `microsoft-teams-api`, seeded from KotlinMania template `95834cc`. Upstream is [microsoft/teams.py `v2.2.1`][upstream]. The unmodified Python sources and license are pinned under `tmp/teams.py-2.2.1/`. The release archive SHA-256 is `540b2820199150b8528565f426c169e4d590520abd1c9b63a8093a3fbc8c2ae1`.

## Translated modules (118 import-closed modules)

Batch-generated with PascalCase filenames via [scripts/regenerate-python.sh](scripts/regenerate-python.sh) using `python-kotlin-antlr translate-batch` (`io.github.kotlinmania.pythonantlr`) across the import-closed subset of `packages/api/src/microsoft_teams/api`, with Pydantic `modelValidate` / `modelDump` / `PyValueEnum` and `Enum | str` coercion (`pyRequireEnumOrString` / `pyOptionalEnumOrString`):

- `api/auth` (3 modules): `caller.py`, `credentials.py`, `token.py`
- `api/activities/event` (1 module): `agent_lifecycle/value.py`
- `api/models` (114 modules): `account.py`, `action.py`, `agentic_identity.py`, `app_based_link_query.py`, `cache_info.py`, `channel_id.py`, `conversation_type.py`, `custom_base_model.py`, `delivery_mode.py`, `error.py`, `importance.py`, `input_hint.py`, `reaction_feedback.py`, `stream_type.py`, `suggested_actions.py`, `team_details.py`, `team_type.py`, `text_format.py`, plus `adaptive_card/*`, `attachment/*`, `card/*`, `channel_data/*`, `config/*`, `conversation/*`, `entity/*`, `file/*`, `html_widget/*`, `meetings/*`, `message/*`, `messaging_extension/*`, `o365/*`, `oauth/*`, `search/*`, `sign_in/*`, `tab/*`, `task_module/*`, `token/*`, and `token_exchange/*`.

Tests in `src/common/commonTest` (18 tests total): auto-generated pytest suites from [scripts/regenerate-python-tests.sh](scripts/regenerate-python-tests.sh) ([CardActionTest.kt](src/common/commonTest/kotlin/io/github/kotlinmania/msteams/api/unit/CardActionTest.kt), [ConversationTypeTest.kt](src/common/commonTest/kotlin/io/github/kotlinmania/msteams/api/unit/ConversationTypeTest.kt)), plus ported model-layer test suites (`ApiModelsTest`, `AgentLifecycleValueTest`, `ChannelDataSubmodelsTest`, `CustomBaseModelTest`, `OpenProtocolVocabulariesModelTest`, `SensitivityUsageInfoTest`).

## Verification

```sh
./scripts/regenerate-python.sh --check
./scripts/regenerate-python-tests.sh --check
./gradlew test
./gradlew build
```

Verified locally: `./scripts/regenerate-python.sh --check` (0 drift), `./scripts/regenerate-python-tests.sh --check` (0 drift), `ktlintCheck`, `detekt`, `detektMainAndroid`, `allTests` (18 tests across JVM, JS browser + Node, WasmJS browser + Node, WasmWasi Node, macosArm64, iosSimulatorArm64, tvosSimulatorArm64, watchosSimulatorArm64), `testAndroidHostTest`, Apple Debug/Release XCFramework links (`assembleMsteamsApiXCFramework`), Android device tests (18 passed), and `validateAndroidNativeArm64Runtime` (18 passed). Note: `validateLinuxArm64Runtime` failed with the Parallels VM `--current-user` authentication error (`Unable to authenticate the user`, exit 255).

[upstream]: https://github.com/microsoft/teams.py/tree/v2.2.1
