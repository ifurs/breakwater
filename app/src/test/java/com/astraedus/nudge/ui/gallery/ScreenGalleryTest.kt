package com.astraedus.nudge.ui.gallery

import com.astraedus.nudge.testing.XmlTextResolver
import com.astraedus.nudge.testing.uk
import com.astraedus.nudge.ui.components.rule.RuleSummary
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.NightMode
import com.android.resources.ScreenOrientation
import com.astraedus.nudge.ui.components.rule.ScheduleKind
import com.astraedus.nudge.ui.components.rule.WhenSection
import com.astraedus.nudge.ui.overlay.DelayContent
import com.astraedus.nudge.ui.overlay.HardBlockContent
import com.astraedus.nudge.ui.redirect.RedirectAppBubble
import com.astraedus.nudge.ui.redirect.RedirectAppBubbles
import com.astraedus.nudge.ui.redirect.RedirectAppPickerBody
import com.astraedus.nudge.domain.model.BlockMode
import com.astraedus.nudge.ui.screens.allapps.AllAppsForm
import com.astraedus.nudge.ui.screens.allapps.HowAndWhen
import com.astraedus.nudge.ui.screens.apps.AppListContent
import com.astraedus.nudge.ui.navigation.NudgeBottomBar
import com.astraedus.nudge.ui.navigation.NudgeBottomBarScaffold
import com.astraedus.nudge.ui.navigation.Screen
import com.astraedus.nudge.ui.navigation.TopLevelDestination
import com.astraedus.nudge.ui.screens.config.UnifiedAppConfigActions
import com.astraedus.nudge.ui.screens.config.UnifiedAppConfigContent
import com.astraedus.nudge.ui.screens.home.HomeContent
import com.astraedus.nudge.ui.screens.home.ShortVideoState
import com.astraedus.nudge.ui.screens.stats.StatsContent
import com.astraedus.nudge.ui.screens.groups.BlockingFields
import com.astraedus.nudge.ui.screens.groups.GroupRuleForm
import com.astraedus.nudge.ui.screens.nuke.NukeCustomDurationFields
import com.astraedus.nudge.ui.screens.nuke.NukeStatusCard
import com.astraedus.nudge.ui.theme.NudgeTheme
import io.mockk.every
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test

/**
 * Golden images of curated screen states (Paparazzi, JVM-only via layoutlib; no device, no
 * Robolectric). How to add a screen, record and review a diff: `docs/screenshot-tests.md`.
 *
 * Every screen renders from [GalleryFixtures], never from real user data, through the same
 * stateless `XContent(state, callbacks)` entry point its production screen calls.
 *
 * Pixel 3 geometry (393dp wide) because that is the bench device every manual QA run uses, and a
 * narrow screen is where clipped switches and overflowing labels show first.
 *
 * `dynamicColor = false`: the device's wallpaper palette would replace the brand colours on
 * Android 12+, and a golden must not depend on whatever wallpaper layoutlib assumes.
 */
class ScreenGalleryTest {

    /**
     * `maxPercentDifference = 0.0`: any changed pixel fails. Paparazzi's default lets 0.1% through,
     * and #154's lost 12dp switch inset changes only 0.22% of the Home frame, so a 4dp slip would
     * pass unseen. layoutlib renders in software with its own bundled fonts, and the CI goldens
     * were byte-identical to a laptop render, so zero tolerance does not make the gate flaky.
     */
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_3, maxPercentDifference = 0.0)

    /** A 360dp-wide phone at 1.3x font scale, where the reported folding first showed. */
    private val phone360 = DeviceConfig.PIXEL_3.copy(
        screenWidth = 1080,
        screenHeight = 2400,
        xdpi = 480,
        ydpi = 480,
        orientation = ScreenOrientation.PORTRAIT,
        density = Density.XXHIGH,
        fontScale = 1.3f
    )

    @Test
    fun home_light() = snapshot(dark = false) { tab(Screen.Home.route) { home() } }

    @Test
    fun home_dark() = snapshot(dark = true) { tab(Screen.Home.route) { home() } }

    /** The card with the "Nudge can't see Reels yet" notice and its button. */
    @Test
    fun home_accessibilityOff_light() = snapshot(dark = false) {
        tab(Screen.Home.route) { home(GalleryFixtures.shortVideos(accessibilityWorking = false)) }
    }

    @Test
    fun home_uk_light() = snapshot(dark = false, deviceConfig = ukrainian()) {
        tab(Screen.Home.route) { home() }
    }

    @Test
    fun home_uk_dark() = snapshot(dark = true, deviceConfig = ukrainian()) {
        tab(Screen.Home.route) { home() }
    }

    /** Ukrainian at 360dp and 1.3x font: the longest labels, in the narrowest layout. */
    @Test
    fun home_uk_360dp() = snapshot(dark = false, deviceConfig = ukrainian(phone360)) {
        tab(Screen.Home.route) { home() }
    }

    @Test
    fun home_360dp() = snapshot(dark = false, deviceConfig = phone360) {
        tab(Screen.Home.route) { home() }
    }

    /**
     * The whole dashboard top to bottom (a viewport tall enough that nothing scrolls out of the
     * frame), so every card, tile and label is in a golden rather than only the first screenful.
     */
    @Test
    fun home_full_light() = snapshot(dark = false, deviceConfig = tall()) {
        tab(Screen.Home.route) { home() }
    }

    @Test
    fun home_uk_full_light() = snapshot(dark = false, deviceConfig = ukrainian(tall())) {
        tab(Screen.Home.route) { home() }
    }

    @Test
    fun home_uk_full_360dp() = snapshot(dark = false, deviceConfig = ukrainian(tall(phone360))) {
        tab(Screen.Home.route) { home() }
    }

    /** The bar alone, in the longest Ukrainian labels and the narrowest layout. */
    @Test
    fun bottomBar_uk_360dp() = snapshot(dark = false, deviceConfig = ukrainian(phone360)) {
        Column {
            NudgeBottomBar(selected = TopLevelDestination.Apps, onSelect = {})
            NudgeBottomBar(selected = TopLevelDestination.Settings, onSelect = {})
        }
    }

    @Test
    fun manageApps_light() = snapshot(dark = false) { tab(Screen.Apps.route) { manageApps() } }

    @Test
    fun manageApps_uk() = snapshot(dark = false, deviceConfig = ukrainian()) {
        tab(Screen.Apps.route) { manageApps() }
    }

    @Test
    fun stats_light() = snapshot(dark = false) { tab(Screen.Stats.route) { stats() } }

    @Test
    fun stats_uk() = snapshot(dark = false, deviceConfig = ukrainian()) {
        tab(Screen.Stats.route) { stats() }
    }

    @Test
    fun appConfig_instagram_light() = snapshot(dark = false) { appConfig() }

    @Test
    fun appConfig_instagram_uk() = snapshot(dark = false, deviceConfig = ukrainian()) { appConfig() }

    @Test
    fun appConfig_instagram_uk_360dp() = snapshot(
        dark = false,
        deviceConfig = ukrainian(phone360)
    ) { appConfig() }

    @Test
    fun blockOverlay_hardBlock_light() = snapshot(dark = false) {
        HardBlockContent(
            packageName = GalleryFixtures.BLOCKED_PACKAGE,
            appLabel = GalleryFixtures.BLOCKED_LABEL,
            onGoBack = {},
            ruleName = "Evenings",
            untilText = "Until 9:00 PM",
            // One entry, so the screen's random pick is deterministic. The text is a real
            // shipped message (NudgeMessages.hardBlockMessages), not one written for the test.
            messagePool = listOf(GalleryFixtures.hardBlockMessage()),
            canUseEmergencyPass = true,
            redirect = { RedirectAppBubble(target = null, onLaunch = {}, onEdit = {}) }
        )
    }

    /**
     * The DELAY screen with its "You've used Instagram for 1h 12m today" line (#202) beside the
     * daily limit's "X left today". The line is built by the production function from a pinned
     * reading, never read from a clock or the usage service.
     */
    @Test
    fun blockOverlay_delay_todayUsage_light() = snapshot(dark = false) {
        DelayContent(
            delaySeconds = 15,
            onComplete = {},
            onCancel = {},
            ruleName = "Evenings",
            appLabel = GalleryFixtures.BLOCKED_LABEL,
            dailyTimeRemainingMs = GalleryFixtures.DELAY_REMAINING_TODAY_MS,
            dailyLimitMinutes = GalleryFixtures.DELAY_DAILY_LIMIT_MINUTES,
            todayUsage = GalleryFixtures.todayUsageLine(),
            // One entry each, so the screen's random pick is deterministic; real shipped copy.
            titlePool = listOf(GalleryFixtures.delayTitle()),
            subtitlePool = listOf(GalleryFixtures.delaySubtitle()),
            redirect = { RedirectAppBubble(target = null, onLaunch = {}, onEdit = {}) }
        )
    }

    /**
     * #197 at its tightest: the most redirect apps a block screen shows, on a 360dp phone at 1.3x
     * font scale. The cap is four because four bubbles are exactly the width this body leaves.
     */
    @Test
    fun blockOverlay_hardBlock_redirectApps_360dp() = snapshot(
        dark = false,
        deviceConfig = phone360
    ) {
        HardBlockContent(
            packageName = GalleryFixtures.BLOCKED_PACKAGE,
            appLabel = GalleryFixtures.BLOCKED_LABEL,
            onGoBack = {},
            ruleName = "Evenings",
            untilText = "Until 9:00 PM",
            messagePool = listOf(GalleryFixtures.hardBlockMessage()),
            canUseEmergencyPass = true,
            redirect = { RedirectAppBubbles(targets = GalleryFixtures.redirectApps(), onLaunch = {}, onEdit = {}) }
        )
    }

    /** Two redirect apps: the row stays centred, not pushed to one side. */
    @Test
    fun blockOverlay_hardBlock_twoRedirectApps_dark() = snapshot(dark = true) {
        HardBlockContent(
            packageName = GalleryFixtures.BLOCKED_PACKAGE,
            appLabel = GalleryFixtures.BLOCKED_LABEL,
            onGoBack = {},
            ruleName = "Evenings",
            untilText = "Until 9:00 PM",
            messagePool = listOf(GalleryFixtures.hardBlockMessage()),
            canUseEmergencyPass = true,
            redirect = {
                RedirectAppBubbles(targets = GalleryFixtures.redirectApps().take(2), onLaunch = {}, onEdit = {})
            }
        )
    }

    /** The picker at the cap: four ticked in order, the rest disabled until one is unticked. */
    @Test
    fun redirectPicker_full_light() = snapshot(dark = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            RedirectAppPickerBody(
                candidates = GalleryFixtures.redirectPickerCandidates(),
                selected = GalleryFixtures.redirectApps().map { it.packageName },
                onToggle = {},
                onDone = {}
            )
        }
    }

    @Test
    fun whenSection_firstUnlock_360dp() = snapshot(
        dark = false,
        deviceConfig = phone360
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            WhenSection(
                kind = ScheduleKind.FIRST_UNLOCK,
                onKindChange = {},
                days = (1..7).toSet(),
                onDaysChange = {},
                startHour = 9,
                startMinute = 0,
                onStartTimeChange = { _, _ -> },
                endHour = 17,
                endMinute = 0,
                onEndTimeChange = { _, _ -> },
                firstUnlockMinutes = 30,
                onFirstUnlockMinutesChange = {},
                dayStartMinute = 4 * 60,
                onDayStartClick = {},
                startsAtNextUnlock = true
            )
        }
    }

    /** A top-level screen inside the shell the app puts around it: the bottom bar on [route]. */
    @Composable
    private fun tab(route: String, content: @Composable () -> Unit) {
        NudgeBottomBarScaffold(currentRoute = route, onSelect = {}, content = content)
    }

    @Composable
    private fun home(shortVideos: ShortVideoState = GalleryFixtures.shortVideos()) {
        HomeContent(
            state = GalleryFixtures.home(),
            nukeSummary = GalleryFixtures.nukeSummary(),
            lockCard = null,
            shortVideos = shortVideos,
            onToggleGlobalEnabled = {},
            onToggleShortVideo = { _, _ -> },
            onShortVideoOpenApp = {},
            onEnableAccessibility = {},
            onNavigateToApps = {},
            onNavigateToStats = {},
            onNavigateToWillpower = {},
            onNavigateToInterventions = {},
            onNavigateToAppDetail = {},
            onNavigateToNuke = {},
            onOpenAllAppsRule = {}
        )
    }

    @Composable
    private fun stats() {
        StatsContent(
            state = GalleryFixtures.stats(),
            // A bottom-bar tab: no back arrow.
            onNavigateBack = null,
            onPreviousDay = {},
            onNextDay = {},
            onJumpToToday = {},
            onSelectDay = {},
            onOpenUsageAccess = {},
            onNavigateToAppDetail = {},
            onNavigateToWillpower = {},
            onNavigateToInterventions = {}
        )
    }

    @Composable
    private fun manageApps() {
        AppListContent(
            state = GalleryFixtures.manageApps(),
            onSearchQueryChange = {},
            onNavigateToAppConfig = {},
            onOpenGroup = {},
            onOpenAllAppsRule = {},
            onToggleAllApps = {},
            onToggleGroup = {},
            onToggleApp = {},
            onBlockSeveral = {}
        )
    }

    @Composable
    private fun appConfig() {
        // The usage-reminder row asks the notification service whether a reminder could arrive;
        // layoutlib has no such service, so the screen gets a context that answers "yes".
        val context = LocalContext.current
        val notificationsAllowed = remember(context) { NotificationsAllowedContext(context) }
        CompositionLocalProvider(
            LocalContext provides notificationsAllowed,
            LocalActivityResultRegistryOwner provides NoActivityResults
        ) {
            UnifiedAppConfigContent(
                state = GalleryFixtures.appConfig(),
                coveredBy = emptyList(),
                coveredByAllApps = emptyList(),
                actions = object : UnifiedAppConfigActions {},
                onNavigateBack = {},
                onOpenGroup = {},
                onOpenAllAppsRule = {}
            )
        }
    }

    /** #198: the off card's "Lock code for" row showing a custom length. */
    @Test
    fun nukeCard_off_customLock_light() = snapshot(dark = false) {
        nukeCard { NukeStatusCard(GalleryFixtures.nukeOffCustomLock(), hasCamera = true, {}, {}, {}) }
    }

    /** #198: the ON card counting a long code lock down in days. */
    @Test
    fun nukeCard_on_lockedForDays_dark() = snapshot(dark = true) {
        nukeCard {
            NukeStatusCard(
                GalleryFixtures.nukeOn(),
                hasCamera = true,
                onScanToggle = {},
                onNukeNow = {},
                onEmergencyEnd = {},
                timerLeftMs = GalleryFixtures.nukeLongLockLeftMs()
            )
        }
    }

    /**
     * #198: the "Custom" entry's two fields (the dialog around them is a separate window, which
     * layoutlib does not draw).
     */
    @Test
    fun nukeCustomDuration_fields_light() = snapshot(dark = false) {
        nukeCard {
            NukeCustomDurationFields(
                hours = TextFieldValue("12"),
                minutes = TextFieldValue(""),
                onHoursChange = {},
                onMinutesChange = {}
            )
        }
    }

    // Ukrainian versions of the screens the upstream merge added: no English may show on them.

    @Test
    fun blockOverlay_delay_todayUsage_uk_light() = snapshot(dark = false, deviceConfig = ukrainian()) {
        val uk = XmlTextResolver.ukrainian
        DelayContent(
            delaySeconds = 15,
            onComplete = {},
            onCancel = {},
            ruleName = "Evenings",
            appLabel = GalleryFixtures.BLOCKED_LABEL,
            dailyTimeRemainingMs = GalleryFixtures.DELAY_REMAINING_TODAY_MS,
            dailyLimitMinutes = GalleryFixtures.DELAY_DAILY_LIMIT_MINUTES,
            dailyLimitSurface = "Instagram Reels",
            todayUsage = GalleryFixtures.todayUsageLine(),
            titlePool = listOf(GalleryFixtures.delayTitle(uk)),
            subtitlePool = listOf(GalleryFixtures.delaySubtitle(uk)),
            redirect = { RedirectAppBubble(target = null, onLaunch = {}, onEdit = {}) }
        )
    }

    @Test
    fun blockOverlay_hardBlock_redirectApps_uk_360dp() = snapshot(
        dark = false,
        deviceConfig = ukrainian(phone360)
    ) {
        HardBlockContent(
            packageName = GalleryFixtures.BLOCKED_PACKAGE,
            appLabel = GalleryFixtures.BLOCKED_LABEL,
            onGoBack = {},
            ruleName = "Evenings",
            untilText = RuleSummary.untilText("21:00").uk(),
            messagePool = listOf(GalleryFixtures.hardBlockMessage(XmlTextResolver.ukrainian)),
            canUseEmergencyPass = true,
            dailyLimitSurface = "Instagram Reels",
            redirect = { RedirectAppBubbles(targets = GalleryFixtures.redirectApps(), onLaunch = {}, onEdit = {}) }
        )
    }

    @Test
    fun redirectPicker_full_uk_light() = snapshot(dark = false, deviceConfig = ukrainian()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            RedirectAppPickerBody(
                candidates = GalleryFixtures.redirectPickerCandidates(),
                selected = GalleryFixtures.redirectApps().map { it.packageName },
                onToggle = {},
                onDone = {}
            )
        }
    }

    @Test
    fun nukeCard_off_customLock_uk_light() = snapshot(dark = false, deviceConfig = ukrainian()) {
        nukeCard { NukeStatusCard(GalleryFixtures.nukeOffCustomLock(), hasCamera = true, {}, {}, {}) }
    }

    @Test
    fun nukeCard_on_lockedForDays_uk_dark() = snapshot(dark = true, deviceConfig = ukrainian()) {
        nukeCard {
            NukeStatusCard(
                GalleryFixtures.nukeOn(),
                hasCamera = true,
                onScanToggle = {},
                onNukeNow = {},
                onEmergencyEnd = {},
                timerLeftMs = GalleryFixtures.nukeLongLockLeftMs()
            )
        }
    }

    @Test
    fun nukeCustomDuration_fields_uk_light() = snapshot(dark = false, deviceConfig = ukrainian()) {
        nukeCard {
            NukeCustomDurationFields(
                hours = TextFieldValue("12"),
                minutes = TextFieldValue(""),
                onHoursChange = {},
                onMinutesChange = {}
            )
        }
    }

    /** A Nuke component on the screen background, at the screen's 16dp gutter. */
    @Composable
    private fun nukeCard(content: @Composable () -> Unit) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.padding(16.dp)) { content() }
        }
    }

    // The How / When block of the two "many apps" editors. Both are drawn here so that sharing
    // one implementation between them can be proved not to move a pixel in either.

    @Test
    fun allAppsEditor_howAndWhen_delay_daysTimes_light() = snapshot(dark = false) {
        editorSection {
            HowAndWhen(
                form = AllAppsForm(mode = BlockMode.DELAY, waitSeconds = 30, scheduled = true),
                onFormChange = {},
                dayStartMinute = 4 * 60,
                startsAtNextUnlock = false,
                onDayStartMinuteChange = {}
            )
        }
    }

    @Test
    fun allAppsEditor_howAndWhen_hardBlock_allTime_dark() = snapshot(dark = true) {
        editorSection {
            HowAndWhen(
                form = AllAppsForm(mode = BlockMode.HARD_BLOCK),
                onFormChange = {},
                dayStartMinute = 4 * 60,
                startsAtNextUnlock = false,
                onDayStartMinuteChange = {}
            )
        }
    }

    @Test
    fun groupEditor_blockingFields_dailyLimit_firstUnlock_light() = snapshot(dark = false) {
        editorSection {
            BlockingFields(
                form = GroupRuleForm(
                    mode = BlockMode.DELAY,
                    waitSeconds = 15,
                    dailyLimitEnabled = true,
                    dailyLimitMinutes = 30,
                    firstUnlock = true,
                    firstUnlockMinutes = 30,
                    scheduleDays = GroupRuleForm.ALL_DAYS
                ),
                onFormChange = {},
                dayStartMinute = 4 * 60,
                startsAtNextUnlock = true,
                onDayStartMinuteChange = {}
            )
        }
    }

    @Test
    fun groupEditor_blockingFields_hold_daysTimes_dark() = snapshot(dark = true) {
        editorSection {
            BlockingFields(
                form = GroupRuleForm(mode = BlockMode.HOLD, waitSeconds = 5, scheduled = true),
                onFormChange = {},
                dayStartMinute = 4 * 60,
                startsAtNextUnlock = false,
                onDayStartMinuteChange = {}
            )
        }
    }

    /**
     * The mode picker registers a camera-permission launcher (Mirror), which needs an activity's
     * result registry. There is no activity here, so it gets one that launches nothing.
     */
    @Composable
    private fun editorSection(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides NoActivityResults) {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column { content() }
            }
        }
    }

    private object NoActivityResults : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) = Unit
        }
    }

    /** A context whose notification service says notifications are on, for the one row that asks. */
    private class NotificationsAllowedContext(base: Context) : ContextWrapper(base) {
        private val manager = mockk<NotificationManager>(relaxed = true).also {
            every { it.areNotificationsEnabled() } returns true
        }

        override fun getSystemService(name: String): Any? =
            if (name == Context.NOTIFICATION_SERVICE) manager else super.getSystemService(name)

        override fun <T : Any?> getSystemService(serviceClass: Class<T>): T? =
            if (serviceClass == NotificationManager::class.java) {
                serviceClass.cast(manager)
            } else {
                super.getSystemService(serviceClass)
            }
    }

    /** [base] with a viewport about twice as tall, for the full-page goldens. */
    private fun tall(base: DeviceConfig = DeviceConfig.PIXEL_3): DeviceConfig =
        base.copy(screenHeight = base.screenHeight * 2)

    private fun ukrainian(base: DeviceConfig = DeviceConfig.PIXEL_3): DeviceConfig = base.copy(locale = "uk")

    private fun snapshot(
        dark: Boolean,
        deviceConfig: DeviceConfig = DeviceConfig.PIXEL_3,
        content: @Composable () -> Unit
    ) {
        paparazzi.unsafeUpdateConfig(
            deviceConfig = if (dark) {
                deviceConfig.copy(nightMode = NightMode.NIGHT)
            } else {
                deviceConfig
            }
        )
        paparazzi.snapshot {
            NudgeTheme(darkTheme = dark, dynamicColor = false) { content() }
        }
    }
}
