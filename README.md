# kmpy-msteams-api

Kotlin Multiplatform transliteration of Microsoft Teams SDK `microsoft-teams-api`, seeded from KotlinMania template `95834cc`. Upstream is [microsoft/teams.py `v2.2.1`][upstream]. The unmodified Python sources and license are pinned under `tmp/teams.py-2.2.1/`. The release archive SHA-256 is `540b2820199150b8528565f426c169e4d590520abd1c9b63a8093a3fbc8c2ae1`.

## Translated modules (118 import-closed modules)

Batch-generated via [scripts/regenerate-python.sh](scripts/regenerate-python.sh) using `python-kotlin-antlr translate-batch` across the import-closed subset of `packages/api/src/microsoft_teams/api`:

- `api/auth` (3 modules): `caller.py`, `credentials.py`, `token.py`
- `api/activities/event` (1 module): `agent_lifecycle/value.py`
- `api/models` (114 modules): `account.py`, `action.py`, `agentic_identity.py`, `app_based_link_query.py`, `cache_info.py`, `channel_id.py`, `conversation_type.py`, `custom_base_model.py`, `delivery_mode.py`, `error.py`, `importance.py`, `input_hint.py`, `reaction_feedback.py`, `stream_type.py`, `suggested_actions.py`, `team_details.py`, `team_type.py`, `text_format.py`, plus `adaptive_card/*`, `attachment/*`, `card/*`, `channel_data/*`, `config/*`, `conversation/*`, `entity/*`, `file/*`, `html_widget/*`, `meetings/*`, `message/*`, `messaging_extension/*`, `o365/*`, `oauth/*`, `search/*`, `sign_in/*`, `tab/*`, `task_module/*`, `token/*`, and `token_exchange/*`.

Unit tests in `ApiModelsTest` verify generated accounts, agentic identity derivation, conversations, attachments, enums, and link-query models.

## Verification

```sh
./scripts/regenerate-python.sh --check
./gradlew test
./gradlew build
```

Verified locally: `./scripts/regenerate-python.sh --check` (0 drift), `ktlintCheck`, `detekt`, `detektMainAndroid`, `allTests` (3 tests across JVM, JS, WasmJS browser + Node, WasmWasi, macosArm64, Apple simulators), Apple Debug/Release links, Android device tests (3 passed), and `validateAndroidNativeArm64Runtime` (3 passed). Note: `validateLinuxArm64Runtime` failed with the Parallels VM `--current-user` authentication error (`Unable to authenticate the user`, exit 255).

[upstream]: https://github.com/microsoft/teams.py/tree/v2.2.1
