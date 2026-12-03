# kmpy-msteams-api

Kotlin Multiplatform transliteration of Microsoft Teams SDK `microsoft-teams-api`, seeded from KotlinMania template `95834cc`. Upstream is [microsoft/teams.py `v2.2.1`][upstream]. The unmodified Python sources and license are pinned under `tmp/teams.py-2.2.1/`. The release archive SHA-256 is `540b2820199150b8528565f426c169e4d590520abd1c9b63a8093a3fbc8c2ae1`.

## Translated modules (193 modules: models, auth, and activities)

Batch-generated with PascalCase filenames via [scripts/regenerate-python.sh](scripts/regenerate-python.sh) using `python-kotlin-antlr translate-batch` (`io.github.kotlinmania.pythonantlr`) across `packages/api/src/microsoft_teams/api`, wired to `kmpy-lang-bridge`, `kmpy-pyjwt`, `kmpy-msteams-common`, and `kmpy-msteams-cards`, with Pydantic `modelValidate` / `modelDump` (`byAlias = true` default) / `PyValueEnum`, `@field_validator` (`before` / `after`), `@model_validator` (`after`), `@experimental` warnings, `Literal[...]` constraints, left-to-right 2-model unions, discriminated unions (`Field(discriminator=...)` / `Discriminator(...)`), and `Enum | str` coercion (`pyRequireEnumOrString` / `pyOptionalEnumOrString`):

- `api/auth` (5 modules): `caller.py`, `cloud_environment.py`, `credentials.py`, `json_web_token.py` (backed by `kmpy-pyjwt`), `token.py`
- `api/models` (137 modules): all `api/models/*.py` modules including `activity.py` (`Activity`, `ActivityInput`), `invoke_response.py`, `adaptive_card/*` (`adaptive_card_action_response.py`, `adaptive_card_invoke_value.py`), `attachment/*` (`card_attachment.py`), `card/*`, `channel_data/*`, `config/*`, `conversation/*`, `entity/*`, `file/*`, `html_widget/*`, `meetings/*`, `message/*`, `messaging_extension/*` (`messaging_extension_action.py`, `messaging_extension_result.py`), `o365/*`, `oauth/*`, `search/*`, `sign_in/*`, `tab/*`, `task_module/*`, `token/*`, and `token_exchange/*`
- `api/activities` (51 modules): all `api/activities/*.py` (`activity_params.py`, `invoke_activity.py`, `protocols.py`, `sent_activity.py`, `typing.py`), `command/*`, `conversation/*`, `event/*` (including `agent_lifecycle/*`, `meeting_start.py`, `meeting_end.py`, `meeting_participant.py`, etc.), `install_update/*`, `invoke/*` (including `suggested_action_submit.py`, `messaging_extension/*`, `message/*`, `config/*`, `file_consent.py`, `signin/*`, `tab/*`, `task/*`), `message/*` (`message.py`, `message_delete.py`, `message_reaction.py`, `message_update.py`), and `utils/*` (`strip_mentions_text.py`)

Tests in `src/common/commonTest` (120 unit tests total): auto-generated pytest suites from [scripts/regenerate-python-tests.sh](scripts/regenerate-python-tests.sh) ([CardActionTest.kt](src/common/commonTest/kotlin/io/github/kotlinmania/msteams/api/unit/CardActionTest.kt), [ConversationTypeTest.kt](src/common/commonTest/kotlin/io/github/kotlinmania/msteams/api/unit/ConversationTypeTest.kt), [QuotedReplyEntityTest.kt](src/common/commonTest/kotlin/io/github/kotlinmania/msteams/api/unit/QuotedReplyEntityTest.kt)), plus ported suites (`ActivityTest`, `AgentLifecycleEventTest`, `AgentLifecycleValueTest`, `ApiModelsTest`, `CallToolResultTest`, `ChannelDataSubmodelsTest`, `ChannelDataTest`, `CitationEntityTest`, `CloudEnvironmentTest`, `CustomBaseModelTest`, `EmptyInboundObjectsTest`, `EntityDiscriminatorTest`, `InstallUpdateTest`, `JsonWebTokenTest`, `MeetingEndEventTest`, `MeetingStartEventTest`, `MessageActivitiesTest`, `MessageReactionActivityTest`, `OpenProtocolVocabulariesModelTest`, `PlanInfoEntityTest`, `QuotedRepliesPropertyTest`, `SensitivityLabelTest`, `SensitivityUsageInfoTest`, `SentActivityTest`, `SuggestedActionSubmitTest`, `TargetedMessageInfoEntityTest`, `TypingTest`), plus Swift Export verification in `ExampleTests.swift`.

## Verification

```sh
./scripts/regenerate-python.sh --check
./scripts/regenerate-python-tests.sh --check
./gradlew test
./gradlew build
```

Verified locally: `./scripts/regenerate-python.sh --check` (0 drift across 193 modules), `./scripts/regenerate-python-tests.sh --check` (0 drift), `ktlintCheck`, `detekt`, `detektMainAndroid`, `detektDeviceTestAndroid`, `./gradlew test`, and `./gradlew build` (`allTests`, Android device tests, `validateAndroidNativeArm64Runtime`, and `swiftExportSmokeTest` / `MsteamsApiExportTests`). On this host, targets requiring an online x86_64 Android emulator or active Parallels Desktop GUI guest session skip gracefully when unavailable.

[upstream]: https://github.com/microsoft/teams.py/tree/v2.2.1
