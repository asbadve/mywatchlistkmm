package com.ajinkyabadve.kmmmywatchlist.features.auth.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ajinkyabadve.kmmmywatchlist.core.format.toRegionFlagEmoji
import com.ajinkyabadve.kmmmywatchlist.design.settings.SettingsGroup
import com.ajinkyabadve.kmmmywatchlist.design.settings.SettingsGroupRow
import com.ajinkyabadve.kmmmywatchlist.design.settings.SettingsRow
import com.ajinkyabadve.kmmmywatchlist.design.settings.SettingsSwitchRow
import com.ajinkyabadve.kmmmywatchlist.features.auth.viewmodel.AccountScreenModel
import mywatchlist.composeapp.generated.resources.Res
import mywatchlist.composeapp.generated.resources.auth_logout
import mywatchlist.composeapp.generated.resources.debug_clear_reminders_description
import mywatchlist.composeapp.generated.resources.debug_clear_reminders_label
import mywatchlist.composeapp.generated.resources.debug_fire_test_reminder_description
import mywatchlist.composeapp.generated.resources.debug_fire_test_reminder_label
import mywatchlist.composeapp.generated.resources.debug_poll_collection_notifications_now_description
import mywatchlist.composeapp.generated.resources.debug_poll_collection_notifications_now_label
import mywatchlist.composeapp.generated.resources.debug_poll_notifications_now_description
import mywatchlist.composeapp.generated.resources.debug_poll_notifications_now_label
import mywatchlist.composeapp.generated.resources.debug_poll_person_notifications_now_description
import mywatchlist.composeapp.generated.resources.debug_poll_person_notifications_now_label
import mywatchlist.composeapp.generated.resources.debug_poll_release_reminders_description
import mywatchlist.composeapp.generated.resources.debug_poll_release_reminders_label
import mywatchlist.composeapp.generated.resources.debug_reset_episode_alert_prompt_description
import mywatchlist.composeapp.generated.resources.debug_reset_episode_alert_prompt_label
import mywatchlist.composeapp.generated.resources.debug_show_pending_reminders_description
import mywatchlist.composeapp.generated.resources.debug_show_pending_reminders_label
import mywatchlist.composeapp.generated.resources.settings_backup_description
import mywatchlist.composeapp.generated.resources.settings_backup_label
import mywatchlist.composeapp.generated.resources.settings_dynamic_color_description
import mywatchlist.composeapp.generated.resources.settings_dynamic_color_label
import mywatchlist.composeapp.generated.resources.settings_episode_notifications_description
import mywatchlist.composeapp.generated.resources.settings_episode_notifications_title
import mywatchlist.composeapp.generated.resources.settings_fallback_region_description
import mywatchlist.composeapp.generated.resources.settings_fallback_region_label
import mywatchlist.composeapp.generated.resources.settings_group_account
import mywatchlist.composeapp.generated.resources.settings_group_content
import mywatchlist.composeapp.generated.resources.settings_group_data
import mywatchlist.composeapp.generated.resources.settings_group_debug
import mywatchlist.composeapp.generated.resources.settings_group_notifications
import mywatchlist.composeapp.generated.resources.settings_group_region
import mywatchlist.composeapp.generated.resources.settings_privacy_policy_label
import mywatchlist.composeapp.generated.resources.settings_region_label
import mywatchlist.composeapp.generated.resources.settings_release_reminders_description
import mywatchlist.composeapp.generated.resources.settings_release_reminders_title
import mywatchlist.composeapp.generated.resources.settings_reminder_time_description
import mywatchlist.composeapp.generated.resources.settings_reminder_time_label
import mywatchlist.composeapp.generated.resources.settings_restricted_mode_description
import mywatchlist.composeapp.generated.resources.settings_restricted_mode_label
import mywatchlist.composeapp.generated.resources.settings_trending_auto_scroll_description
import mywatchlist.composeapp.generated.resources.settings_trending_auto_scroll_label
import mywatchlist.composeapp.generated.resources.tmdb_attribution_notice
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The account screen's settings, as titled [SettingsGroup]s: Location (region, fallback region),
 * Content and display (restricted mode, trending autoscroll, wallpaper colours), Notifications
 * (episode notifications, release reminders + reminder time), Your data (backup), Debug, and
 * Account and privacy (log out, privacy policy) - then the TMDB attribution notice. Rows a platform
 * or build type hides are left out of their group's list, and a group left empty draws nothing.
 *
 * Presentational only (code-conventions §8): plain values in, one callback per row out. What a
 * click does - including asking for the notification permission - is [AccountScreenModel]'s call.
 *
 * @param onLogoutClicked null hides the row (there's no session to end while signed out).
 */
@Composable
internal fun SettingsList(
    uiState: AccountUiState,
    onRegionClicked: () -> Unit,
    onFallbackRegionClicked: () -> Unit,
    onRestrictedModeChanged: (Boolean) -> Unit,
    onTrendingAutoScrollChanged: (Boolean) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onEpisodeNotificationsChanged: (Boolean) -> Unit,
    onReleaseRemindersChanged: (Boolean) -> Unit,
    onReminderTimeClicked: () -> Unit,
    onBackupClicked: () -> Unit,
    debugCallbacks: SettingsDebugCallbacks,
    onLogoutClicked: (() -> Unit)?,
    onPrivacyPolicyClicked: () -> Unit,
) {
    val visibility = uiState.visibility
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroup(
            title = stringResource(Res.string.settings_group_region),
            rows =
                listOf(
                    { shapes ->
                        SettingsRow(
                            label = stringResource(Res.string.settings_region_label),
                            value = "${uiState.regionCode.toRegionFlagEmoji()} ${uiState.regionCode}".trim(),
                            onClick = onRegionClicked,
                            shapes = shapes,
                        )
                    },
                    { shapes ->
                        SettingsRow(
                            label = stringResource(Res.string.settings_fallback_region_label),
                            value = "${uiState.fallbackRegionCode.toRegionFlagEmoji()} ${uiState.fallbackRegionCode}".trim(),
                            onClick = onFallbackRegionClicked,
                            description = stringResource(Res.string.settings_fallback_region_description),
                            shapes = shapes,
                        )
                    },
                ),
        )
        SettingsGroup(
            title = stringResource(Res.string.settings_group_content),
            rows =
                buildList {
                    add { shapes ->
                        SettingsSwitchRow(
                            label = stringResource(Res.string.settings_restricted_mode_label),
                            description = stringResource(Res.string.settings_restricted_mode_description),
                            checked = uiState.restrictedModeEnabled,
                            onCheckedChange = onRestrictedModeChanged,
                            shapes = shapes,
                        )
                    }
                    add { shapes ->
                        SettingsSwitchRow(
                            label = stringResource(Res.string.settings_trending_auto_scroll_label),
                            description = stringResource(Res.string.settings_trending_auto_scroll_description),
                            checked = uiState.trendingAutoScrollEnabled,
                            onCheckedChange = onTrendingAutoScrollChanged,
                            shapes = shapes,
                        )
                    }
                    if (visibility.dynamicColor) {
                        add { shapes ->
                            SettingsSwitchRow(
                                label = stringResource(Res.string.settings_dynamic_color_label),
                                description = stringResource(Res.string.settings_dynamic_color_description),
                                checked = uiState.dynamicColorEnabled,
                                onCheckedChange = onDynamicColorChanged,
                                shapes = shapes,
                            )
                        }
                    }
                },
        )
        SettingsGroup(
            title = stringResource(Res.string.settings_group_notifications),
            rows =
                buildList {
                    add { shapes ->
                        SettingsSwitchRow(
                            label = stringResource(Res.string.settings_episode_notifications_title),
                            description = stringResource(Res.string.settings_episode_notifications_description),
                            checked = uiState.episodeNotificationsEnabled,
                            onCheckedChange = onEpisodeNotificationsChanged,
                            shapes = shapes,
                        )
                    }
                    if (visibility.releaseReminders) {
                        add { shapes ->
                            SettingsSwitchRow(
                                label = stringResource(Res.string.settings_release_reminders_title),
                                description = stringResource(Res.string.settings_release_reminders_description),
                                checked = uiState.reminderPreference.enabled,
                                onCheckedChange = onReleaseRemindersChanged,
                                shapes = shapes,
                            )
                        }
                        add { shapes ->
                            SettingsRow(
                                label = stringResource(Res.string.settings_reminder_time_label),
                                description = stringResource(Res.string.settings_reminder_time_description),
                                value = uiState.reminderTimeText,
                                onClick = onReminderTimeClicked,
                                shapes = shapes,
                            )
                        }
                    }
                },
        )
        if (visibility.backup) {
            SettingsGroup(
                title = stringResource(Res.string.settings_group_data),
                rows =
                    listOf { shapes ->
                        SettingsRow(
                            label = stringResource(Res.string.settings_backup_label),
                            description = stringResource(Res.string.settings_backup_description),
                            onClick = onBackupClicked,
                            shapes = shapes,
                        )
                    },
            )
        }
        if (visibility.debug) {
            SettingsGroup(
                title = stringResource(Res.string.settings_group_debug),
                rows = debugRows(showReleaseReminderRows = visibility.releaseReminders, callbacks = debugCallbacks),
            )
        }
        SettingsGroup(
            title = stringResource(Res.string.settings_group_account),
            rows =
                buildList {
                    onLogoutClicked?.let { onLogout ->
                        add { shapes ->
                            SettingsRow(
                                label = stringResource(Res.string.auth_logout),
                                onClick = onLogout,
                                labelColor = MaterialTheme.colorScheme.error,
                                shapes = shapes,
                            )
                        }
                    }
                    add { shapes ->
                        SettingsRow(
                            label = stringResource(Res.string.settings_privacy_policy_label),
                            onClick = onPrivacyPolicyClicked,
                            shapes = shapes,
                        )
                    }
                },
        )
        Text(
            text = stringResource(Res.string.tmdb_attribution_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
        )
    }
}

/** The debug-build rows, as [SettingsGroup] rows - one [SettingsRow] per debug action. */
private fun debugRows(
    showReleaseReminderRows: Boolean,
    callbacks: SettingsDebugCallbacks,
): List<SettingsGroupRow> =
    buildList {
        add(
            debugRow(
                Res.string.debug_poll_notifications_now_label,
                Res.string.debug_poll_notifications_now_description,
                callbacks.onPollEpisodeNotificationsClicked,
            ),
        )
        add(
            debugRow(
                Res.string.debug_poll_person_notifications_now_label,
                Res.string.debug_poll_person_notifications_now_description,
                callbacks.onPollPersonNotificationsClicked,
            ),
        )
        add(
            debugRow(
                Res.string.debug_poll_collection_notifications_now_label,
                Res.string.debug_poll_collection_notifications_now_description,
                callbacks.onPollCollectionNotificationsClicked,
            ),
        )
        add(
            debugRow(
                Res.string.debug_reset_episode_alert_prompt_label,
                Res.string.debug_reset_episode_alert_prompt_description,
                callbacks.onResetEpisodeAlertPromptClicked,
            ),
        )
        if (showReleaseReminderRows) {
            add(
                debugRow(
                    Res.string.debug_fire_test_reminder_label,
                    Res.string.debug_fire_test_reminder_description,
                    callbacks.onFireTestReminderClicked,
                ),
            )
            add(
                debugRow(
                    Res.string.debug_poll_release_reminders_label,
                    Res.string.debug_poll_release_reminders_description,
                    callbacks.onPollReleaseRemindersClicked,
                ),
            )
            add(
                debugRow(
                    Res.string.debug_show_pending_reminders_label,
                    Res.string.debug_show_pending_reminders_description,
                    callbacks.onShowPendingRemindersClicked,
                ),
            )
            add(
                debugRow(
                    Res.string.debug_clear_reminders_label,
                    Res.string.debug_clear_reminders_description,
                    callbacks.onClearRemindersClicked,
                ),
            )
        }
    }

private fun debugRow(
    label: StringResource,
    description: StringResource,
    onClick: () -> Unit,
): SettingsGroupRow =
    { shapes ->
        SettingsRow(
            label = stringResource(label),
            description = stringResource(description),
            onClick = onClick,
            shapes = shapes,
        )
    }
