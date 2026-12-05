#!/usr/bin/env bash
set -euo pipefail
root=$(cd -- "$(dirname -- "$0")/.." && pwd)
cli=${PYTHON_KOTLIN_ANTLR:-"$root/../python-kotlin-antlr/build/local-python-proof/python-kotlin-antlr.kexe"}
source_root="$root/tmp/teams.py-2.2.1/packages/api/src/microsoft_teams"
common_source_root="$root/../kmpy-msteams-common/tmp/teams.py-2.2.1/packages/common/src/microsoft_teams"
cards_source_root="$root/../kmpy-msteams-cards/tmp/teams.py-2.2.1/packages/cards/src/microsoft_teams"
pyjwt_source_root="$root/../kmpy-pyjwt/tmp/pyjwt-2.15.1/jwt"
output_root="$root/src/common/commonMain/kotlin"
provenance_prefix="upstream-python: teams.py v2.2.1 packages/api/src/microsoft_teams/"
modules=(
    api/activities/activity_params.py
    api/activities/command/command_result.py
    api/activities/command/command_send.py
    api/activities/conversation/conversation_update.py
    api/activities/event/agent_lifecycle/activity.py
    api/activities/event/agent_lifecycle/value.py
    api/activities/event/meeting_end.py
    api/activities/event/meeting_participant.py
    api/activities/event/meeting_participant_join.py
    api/activities/event/meeting_participant_leave.py
    api/activities/event/meeting_start.py
    api/activities/event/read_reciept.py
    api/activities/install_update/add.py
    api/activities/install_update/remove.py
    api/activities/install_update/upgrade.py
    api/activities/invoke/adaptive_card/action.py
    api/activities/invoke/config/config_fetch.py
    api/activities/invoke/config/config_submit.py
    api/activities/invoke/execute_action.py
    api/activities/invoke/file_consent.py
    api/activities/invoke/handoff_action.py
    api/activities/invoke/html_widget/call_tool.py
    api/activities/invoke/message/fetch_task.py
    api/activities/invoke/message/submit_action.py
    api/activities/invoke/message_extension/anon_query_link.py
    api/activities/invoke/message_extension/card_button_clicked.py
    api/activities/invoke/message_extension/fetch_task.py
    api/activities/invoke/message_extension/query.py
    api/activities/invoke/message_extension/query_link.py
    api/activities/invoke/message_extension/query_setting_url.py
    api/activities/invoke/message_extension/select_item.py
    api/activities/invoke/message_extension/setting.py
    api/activities/invoke/message_extension/submit_action.py
    api/activities/invoke/search.py
    api/activities/invoke/sign_in/failure.py
    api/activities/invoke/sign_in/token_exchange.py
    api/activities/invoke/sign_in/verify_state.py
    api/activities/invoke/suggested_action_submit.py
    api/activities/invoke/tab/tab_fetch.py
    api/activities/invoke/tab/tab_submit.py
    api/activities/invoke/task/task_fetch.py
    api/activities/invoke/task/task_submit.py
    api/activities/invoke_activity.py
    api/activities/message/message.py
    api/activities/message/message_delete.py
    api/activities/message/message_reaction.py
    api/activities/message/message_update.py
    api/activities/protocols.py
    api/activities/sent_activity.py
    api/activities/typing.py
    api/activities/utils/strip_mentions_text.py
    api/auth/caller.py
    api/auth/cloud_environment.py
    api/auth/credentials.py
    api/auth/json_web_token.py
    api/auth/token.py
    api/clients/api_client.py
    api/clients/api_client_settings.py
    api/clients/base_client.py
    api/clients/bot/client.py
    api/clients/bot/params.py
    api/clients/bot/sign_in_client.py
    api/clients/bot/token_client.py
    api/clients/conversation/activity.py
    api/clients/conversation/client.py
    api/clients/conversation/member.py
    api/clients/conversation/params.py
    api/clients/meeting/client.py
    api/clients/reaction/client.py
    api/clients/team/client.py
    api/clients/team/params.py
    api/clients/user/client.py
    api/clients/user/params.py
    api/clients/user/token_client.py
    api/diagnostics/_constants.py
    api/diagnostics/_helpers.py
    api/diagnostics/_outbound.py
    api/diagnostics/_telemetry.py
    api/models/account.py
    api/models/action.py
    api/models/activity.py
    api/models/adaptive_card/adaptive_card_action_response.py
    api/models/adaptive_card/adaptive_card_authentication.py
    api/models/adaptive_card/adaptive_card_invoke_action.py
    api/models/adaptive_card/adaptive_card_invoke_value.py
    api/models/agentic_identity.py
    api/models/app_based_link_query.py
    api/models/attachment/attachment.py
    api/models/attachment/attachment_layout.py
    api/models/attachment/card_attachment.py
    api/models/cache_info.py
    api/models/card/animation_card.py
    api/models/card/audio_card.py
    api/models/card/basic_card.py
    api/models/card/card_action.py
    api/models/card/card_action_type.py
    api/models/card/card_image.py
    api/models/card/hero_card.py
    api/models/card/media_card.py
    api/models/card/media_url.py
    api/models/card/thumbnail_card.py
    api/models/card/thumbnail_url.py
    api/models/card/video_card.py
    api/models/channel_data/app_info.py
    api/models/channel_data/channel_data.py
    api/models/channel_data/channel_info.py
    api/models/channel_data/chat_info.py
    api/models/channel_data/feedback_loop.py
    api/models/channel_data/notification_info.py
    api/models/channel_data/reply_chain_info.py
    api/models/channel_data/settings.py
    api/models/channel_data/source_info.py
    api/models/channel_data/team_info.py
    api/models/channel_data/tenant_info.py
    api/models/channel_id.py
    api/models/config/config_auth.py
    api/models/config/config_response.py
    api/models/conversation/conversation.py
    api/models/conversation/conversation_reference.py
    api/models/conversation/conversation_resource.py
    api/models/conversation/paged_members_result.py
    api/models/conversation_type.py
    api/models/custom_base_model.py
    api/models/delivery_mode.py
    api/models/entity/ai_message_entity.py
    api/models/entity/citation_entity.py
    api/models/entity/client_info_entity.py
    api/models/entity/entity.py
    api/models/entity/entity_base.py
    api/models/entity/mention_entity.py
    api/models/entity/message_entity.py
    api/models/entity/plan_info_entity.py
    api/models/entity/product_info_entity.py
    api/models/entity/quoted_reply_entity.py
    api/models/entity/sensitive_usage_entity.py
    api/models/entity/sensitivity_usage_info.py
    api/models/entity/stream_info_entity.py
    api/models/entity/targeted_message_info_entity.py
    api/models/entity/unknown_entity.py
    api/models/error.py
    api/models/file/file_consent_card.py
    api/models/file/file_download_info.py
    api/models/file/file_info_card.py
    api/models/file/file_upload_info.py
    api/models/html_widget/call_tool_request.py
    api/models/html_widget/call_tool_result.py
    api/models/html_widget/html_widget_payload.py
    api/models/html_widget/update_model_context.py
    api/models/importance.py
    api/models/input_hint.py
    api/models/invoke_response.py
    api/models/meetings/meeting.py
    api/models/meetings/meeting_details.py
    api/models/meetings/meeting_info.py
    api/models/meetings/meeting_notification.py
    api/models/meetings/meeting_participant.py
    api/models/message/application_identity_type.py
    api/models/message/message.py
    api/models/message/message_app.py
    api/models/message/message_body.py
    api/models/message/message_conversation.py
    api/models/message/message_from.py
    api/models/message/message_mention.py
    api/models/message/message_reaction.py
    api/models/message/message_reaction_type.py
    api/models/message/message_user.py
    api/models/message/user_identity_type.py
    api/models/messaging_extension/messaging_extension_action.py
    api/models/messaging_extension/messaging_extension_action_response.py
    api/models/messaging_extension/messaging_extension_attachment.py
    api/models/messaging_extension/messaging_extension_attachment_layout.py
    api/models/messaging_extension/messaging_extension_parameter.py
    api/models/messaging_extension/messaging_extension_query.py
    api/models/messaging_extension/messaging_extension_response.py
    api/models/messaging_extension/messaging_extension_result.py
    api/models/messaging_extension/messaging_extension_result_type.py
    api/models/messaging_extension/messaging_extension_suggested_action.py
    api/models/o365/o365_connector_card_action_query.py
    api/models/oauth/oauth_card.py
    api/models/reaction_feedback.py
    api/models/search/search_response.py
    api/models/search/search_value.py
    api/models/sign_in/card.py
    api/models/sign_in/exchange_token.py
    api/models/sign_in/failure.py
    api/models/sign_in/response.py
    api/models/sign_in/state_verify_query.py
    api/models/stream_type.py
    api/models/suggested_actions.py
    api/models/tab/tab_context.py
    api/models/tab/tab_entity_context.py
    api/models/tab/tab_request.py
    api/models/tab/tab_response.py
    api/models/tab/tab_response_card.py
    api/models/tab/tab_submit.py
    api/models/tab/tab_suggested_actions.py
    api/models/task_module/task_module_card_response.py
    api/models/task_module/task_module_continue_response.py
    api/models/task_module/task_module_message_response.py
    api/models/task_module/task_module_request.py
    api/models/task_module/task_module_response.py
    api/models/task_module/task_module_response_base.py
    api/models/task_module/task_module_task_info.py
    api/models/team_details.py
    api/models/team_type.py
    api/models/text_format.py
    api/models/token/post_resource.py
    api/models/token/request.py
    api/models/token/response.py
    api/models/token/status.py
    api/models/token_exchange/invoke_request.py
    api/models/token_exchange/invoke_response.py
    api/models/token_exchange/request.py
    api/models/token_exchange/resource.py
    api/models/token_exchange/state.py
)
module=
check=false
while (($#)); do
    case $1 in
        --check) check=true; shift ;;
        --module)
            if [[ -z ${2:-} ]]; then
                echo 'Usage: regenerate-python.sh [--check] [--module <Python module>]' >&2
                exit 2
            fi
            found=false
            for m in "${modules[@]}"; do
                if [[ $m == "$2" ]]; then found=true; break; fi
            done
            $found || { echo "Unknown microsoft-teams-api module: $2" >&2; exit 2; }
            module=$2; shift 2 ;;
        *) echo 'Usage: regenerate-python.sh [--check] [--module <Python module>]' >&2; exit 2 ;;
    esac
done
mkdir -p "$root/build"
scratch=$(mktemp -d "$root/build/regenerate-python.XXXXXXXX")
trap 'rm -rf -- "$scratch"' EXIT
"$cli" plan-modules io.github.kotlinmania.msteams "${modules[@]}" > "$scratch/layout"
selected_outputs=()
while IFS=$'\t' read -r input package output kind; do
    [[ "$kind" == source ]] || { echo "Stub emission is not supported: $input" >&2; exit 2; }
    mkdir -p "$scratch/${output%/*}"
    if [[ -z $module || $module == "$input" ]]; then
        selected_outputs+=("$input"$'\t'"$output")
    fi
done < "$scratch/layout"
(("${#selected_outputs[@]}" > 0))
"$cli" translate-batch \
    --package-prefix io.github.kotlinmania.msteams \
    --source-root "$source_root" \
    --external-root "microsoft_teams:io.github.kotlinmania.msteams=$common_source_root" \
    --external-root "microsoft_teams:io.github.kotlinmania.msteams=$cards_source_root" \
    --external-root "jwt:io.github.kotlinmania.pyjwt=$pyjwt_source_root" \
    --output-root "$scratch" \
    --provenance-prefix "$provenance_prefix" \
    "${modules[@]}"
for entry in "${selected_outputs[@]}"; do
    input=${entry%%$'\t'*}
    output=${entry#*$'\t'}
    dest="$output_root/$output"
    provenance="// $provenance_prefix$input"
    if [[ -e $dest || -L $dest ]]; then
        if [[ ! -f $dest || -L $dest ]] || [[ $(head -n 1 -- "$dest") != "$provenance" ]]; then
            echo "Refusing to replace a file without matching provenance: $dest" >&2
            exit 2
        fi
    fi
    if $check; then
        cmp "$scratch/$output" "$dest"
    else
        mkdir -p "$output_root/${output%/*}"
        mv -f -- "$scratch/$output" "$dest"
    fi
done
