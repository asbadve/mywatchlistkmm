package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButtonColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.ajinkyabadve.kmmmywatchlist.core.notification.NotificationScheduler
import com.ajinkyabadve.kmmmywatchlist.core.notification.rememberNotificationPermissionRequester
import com.ajinkyabadve.kmmmywatchlist.design.util.addShimmerLoadingAnimation
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.ListsRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.ListsRepositoryImpl
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AddToListDialog
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.AuthRepository
import com.ajinkyabadve.kmmmywatchlist.features.auth.screen.AuthScreenModel
import com.ajinkyabadve.kmmmywatchlist.features.auth.screen.AuthUiState
import com.ajinkyabadve.kmmmywatchlist.features.auth.viewmodel.sharedAuthScreenModel
import com.ajinkyabadve.kmmmywatchlist.features.settings.repository.NotificationSettingsRepository
import com.ajinkyabadve.kmmmywatchlist.features.settings.repository.NotificationSettingsRepositoryImpl
import kotlinx.coroutines.launch
import mywatchlist.composeapp.generated.resources.Res
import mywatchlist.composeapp.generated.resources.action_add_to_list
import mywatchlist.composeapp.generated.resources.episode_alert_prompt_body
import mywatchlist.composeapp.generated.resources.episode_alert_prompt_title
import mywatchlist.composeapp.generated.resources.favorite_content_description
import mywatchlist.composeapp.generated.resources.watchlist_content_description
import org.jetbrains.compose.resources.stringResource

private object MediaActionButtonsConstant {
    val BUTTON_SPACING = 10.dp
}

/**
 * Favorite/Watchlist/Add-to-list for a movie or TV hero - the detail screen's M3 Expressive "hero
 * moment": a Material [ButtonGroup] of icon buttons on the hero artwork.
 *
 * - Favorite and Watchlist are [OutlinedIconToggleButton]s, so their state is real semantics
 *   (checked / not checked) that TalkBack, VoiceOver and Maestro can read - the hand-drawn boxes
 *   they replace only swapped the icon. Checked, they fill with the theme's primary color, the
 *   Expressive "rich color for the key action" tactic.
 * - [ButtonGroup] gives the Expressive press feedback (the pressed button widens and its neighbours
 *   give way, via [ButtonGroupScope.animateWidth]) and moves a button into its overflow menu if the
 *   row is ever too narrow, so each item also has a menu entry.
 * - Outlined over the artwork, in [HeroColors]' theme-aware surface/outline/foreground, so they keep
 *   the contrast `HeroColorsTest` guards on both light and dark heroes.
 *
 * Pure presentational component: no repository, no `ViewModel`, no `uiState` read here - every
 * value it draws ([isFavorite], [isInWatchlist], [isLoading]) and every action it can trigger
 * ([onFavoriteClick]/[onWatchlistClick]/[onAddToListClick]) is a plain parameter. The caller (see
 * [MediaActionButtonsSection] below, called from each hero section) is the one that owns a
 * `ViewModel` instance, reads its `StateFlow`, and decides what each callback does - this
 * composable only renders what it's told and reports what was clicked, per code-conventions §7.
 *
 * [isLoading] swaps every button for a shimmer placeholder of the same size
 * ([Modifier.addShimmerLoadingAnimation]) until the `account_states` pre-check resolves, rather
 * than guessing "not favorited" for a heartbeat and popping to checked if it actually was. That
 * fetch runs on the screen's own `ViewModel` alongside, not before, the rest of the detail load
 * (see `MovieDetailScreenModel`'s `init` block), so this only ever gates the buttons themselves.
 *
 * Watchlist uses [Icons.AutoMirrored.Filled.List]/[Icons.Filled.CheckCircle] rather than a bookmark glyph:
 * `material-icons-core` (the dependency this project uses, not `-extended`) ships a small, fixed
 * icon set with no `Bookmark`/`BookmarkBorder`/`PlaylistAdd` - confirmed by listing
 * `material-icons-core-1.7.3-sources.jar`'s `filled/` package rather than assuming from memory.
 */
@Composable
internal fun MediaActionButtons(
    isFavorite: Boolean,
    isInWatchlist: Boolean,
    showAddToList: Boolean,
    isLoading: Boolean,
    colors: HeroColors,
    onFavoriteClick: () -> Unit,
    onWatchlistClick: () -> Unit,
    onAddToListClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonSize = HeroIconButtonDefaults.Size
    if (isLoading) {
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(MediaActionButtonsConstant.BUTTON_SPACING)) {
            repeat(if (showAddToList) 3 else 2) { MediaActionShimmerButton(buttonSize) }
        }
        return
    }
    val favoriteLabel = stringResource(Res.string.favorite_content_description)
    val watchlistLabel = stringResource(Res.string.watchlist_content_description)
    val addToListLabel = stringResource(Res.string.action_add_to_list)
    val toggleColors =
        IconButtonDefaults.outlinedIconToggleButtonColors(
            containerColor = colors.buttonSurface,
            contentColor = colors.onHero,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        )
    val border = BorderStroke(HeroIconButtonDefaults.BorderWidth, colors.buttonOutline)

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(MediaActionButtonsConstant.BUTTON_SPACING),
    ) {
        mediaToggleItem(
            checked = isFavorite,
            label = favoriteLabel,
            icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            size = buttonSize,
            colors = toggleColors,
            border = border,
            onClick = onFavoriteClick,
        )
        mediaToggleItem(
            checked = isInWatchlist,
            label = watchlistLabel,
            icon = if (isInWatchlist) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.List,
            size = buttonSize,
            colors = toggleColors,
            border = border,
            onClick = onWatchlistClick,
        )
        if (showAddToList) {
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    HeroIconButton(
                        icon = Icons.Filled.Add,
                        contentDescription = addToListLabel,
                        colors = colors,
                        onClick = onAddToListClick,
                        modifier = Modifier.animateWidth(interactionSource),
                        interactionSource = interactionSource,
                    )
                },
                menuContent = { menuState ->
                    DropdownMenuItem(
                        text = { Text(addToListLabel) },
                        onClick = {
                            menuState.dismiss()
                            onAddToListClick()
                        },
                    )
                },
            )
        }
    }
}

/** One checkable icon button of [MediaActionButtons], plus its overflow-menu twin. */
private fun ButtonGroupScope.mediaToggleItem(
    checked: Boolean,
    label: String,
    icon: ImageVector,
    size: DpSize,
    colors: IconToggleButtonColors,
    border: BorderStroke,
    onClick: () -> Unit,
) {
    customItem(
        buttonGroupContent = {
            val interactionSource = remember { MutableInteractionSource() }
            OutlinedIconToggleButton(
                checked = checked,
                onCheckedChange = { onClick() },
                shapes = IconButtonDefaults.toggleableShapes(),
                modifier = Modifier.size(size).animateWidth(interactionSource),
                colors = colors,
                border = border,
                interactionSource = interactionSource,
            ) {
                Icon(imageVector = icon, contentDescription = label)
            }
        },
        menuContent = { menuState ->
            DropdownMenuItem(
                text = { Text(label) },
                leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
                onClick = {
                    menuState.dismiss()
                    onClick()
                },
            )
        },
    )
}

/**
 * The wiring layer between a screen's `ViewModel` and the pure [MediaActionButtons] above - the
 * one piece every hero section (`HeroActionRow`, `TvActionRow`) would otherwise have to duplicate
 * identically (see code-conventions §2c): resolve the signed-in session via the shared
 * [AuthScreenModel], hide the row entirely when signed out, collect [mediaActionsState]'s
 * `StateFlow` into plain booleans, and turn each click into a call on [mediaActionsState] - the
 * `ViewModel`-owned state holder built by `MovieDetailScreenModel`/`TvDetailScreenModel` (see
 * [MediaActionsState]'s kdoc). [MediaActionButtons] itself never sees [mediaActionsState] or any
 * repository.
 *
 * [tvShowName] is only ever passed for TV callers (see `TvDetailScreen`'s two call sites) - it
 * doubles as the gate for [EpisodeAlertOptInDialog]: `null` for movies means the prompt can never
 * show there, matching [MediaActionsState.shouldPromptForEpisodeAlerts] only ever going true for
 * `MediaTypeConstant.TV`.
 *
 * [scheduleNotificationJob] is a seam for UI tests, the same shape as `NotificationJobSync`'s
 * `scheduleJob`: on iOS the real `NotificationScheduler` registers with `BGTaskScheduler`, which
 * aborts a test binary that isn't an app bundle.
 */
@Composable
internal fun MediaActionButtonsSection(
    mediaId: Long,
    colors: HeroColors,
    showAddToList: Boolean,
    authRepository: AuthRepository,
    mediaActionsState: MediaActionsState,
    modifier: Modifier = Modifier,
    tvShowName: String? = null,
    listsRepository: ListsRepository = ListsRepositoryImpl(),
    notificationSettingsRepository: NotificationSettingsRepository = NotificationSettingsRepositoryImpl(),
    scheduleNotificationJob: () -> Unit = { NotificationScheduler.schedule() },
) {
    val authScreenModel =
        sharedAuthScreenModel(authRepository)
    val authUiState by authScreenModel.uiState.collectAsState()
    val session = (authUiState as? AuthUiState.LoggedIn)?.session ?: return

    val actionsUiState by mediaActionsState.uiState.collectAsState()
    var showAddToListDialog by remember { mutableStateOf(false) }

    MediaActionButtons(
        isFavorite = actionsUiState.isFavorite,
        isInWatchlist = actionsUiState.isInWatchlist,
        showAddToList = showAddToList,
        isLoading = actionsUiState.isLoading,
        colors = colors,
        onFavoriteClick = { mediaActionsState.toggleFavorite(session.accountId, session.sessionId) },
        onWatchlistClick = { mediaActionsState.toggleWatchlist(session.accountId, session.sessionId) },
        onAddToListClick = { showAddToListDialog = true },
        modifier = modifier,
    )

    if (showAddToListDialog) {
        AddToListDialog(
            session = session,
            movieId = mediaId,
            listsRepository = listsRepository,
            onDismiss = { showAddToListDialog = false },
        )
    }

    // `tvShowName != null` is the single gate for this whole block, and is fixed for the entire
    // life of a given detail screen (movie callers never pass it, TV callers always do) - unlike
    // shouldPromptForEpisodeAlerts below, which toggles. That's why notificationPermissionRequester/
    // notificationCoroutineScope are declared at this level rather than inside the inner `if`:
    // EpisodeAlertOptInDialog's onConfirm calls mediaActionsState.consumeEpisodeAlertPrompt() to
    // close the dialog, which flips shouldPromptForEpisodeAlerts to false and tears down the inner
    // `if` on the next recomposition. If the requester/scope lived inside that inner block, the
    // teardown would cancel the in-flight permission request (and its underlying
    // ActivityResultLauncher on Android) before the OS's grant/deny callback ever resolves -
    // exactly the bug where granting the permission never flipped Account's toggle on. Gating this
    // outer block on tvShowName instead means it never tears itself down mid-request, and a movie
    // detail screen never registers an unused permission launcher in the first place.
    if (tvShowName != null) {
        val shouldPromptForEpisodeAlerts by mediaActionsState.shouldPromptForEpisodeAlerts.collectAsState()
        val notificationPermissionRequester = rememberNotificationPermissionRequester()
        val notificationCoroutineScope = rememberCoroutineScope()

        if (shouldPromptForEpisodeAlerts &&
            !notificationSettingsRepository.isEpisodeNotificationsEnabled() &&
            !notificationSettingsRepository.hasSeenEpisodeAlertOptInPrompt()
        ) {
            NotificationOptInDialog(
                title = stringResource(Res.string.episode_alert_prompt_title, tvShowName),
                body = stringResource(Res.string.episode_alert_prompt_body),
                onConfirm = {
                    mediaActionsState.consumeEpisodeAlertPrompt()
                    notificationCoroutineScope.launch {
                        // Only marked "seen" once the OS permission is actually granted - an
                        // outright denial (as opposed to "Not now") leaves nothing enabled, so the
                        // next TV favorite/watchlist gets another chance to ask instead of being
                        // permanently silenced by a tap the OS itself rejected.
                        if (notificationPermissionRequester.request()) {
                            notificationSettingsRepository.setEpisodeNotificationsEnabled(true)
                            notificationSettingsRepository.markEpisodeAlertOptInPromptSeen()
                            scheduleNotificationJob()
                        }
                    }
                },
                onDismiss = {
                    notificationSettingsRepository.markEpisodeAlertOptInPromptSeen()
                    mediaActionsState.consumeEpisodeAlertPrompt()
                },
            )
        }
    }
}

/** One button's worth of shimmer, shown in place of each [MediaActionButtons] button while loading. */
@Composable
private fun MediaActionShimmerButton(size: DpSize) {
    Box(
        modifier =
            Modifier
                .size(size)
                .clip(CircleShape)
                .addShimmerLoadingAnimation(),
    )
}
