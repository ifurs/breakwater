package com.astraedus.nudge.ui.overlay

import android.content.Context
import com.astraedus.nudge.R
import com.astraedus.nudge.domain.apps.InAppFeature
import com.astraedus.nudge.ui.text.withAppLocale

/**
 * The full name of an in-app surface for a block screen or the tab cover ("Instagram Reels"), in
 * the app's language. Reels and Shorts are brand names and keep [InAppFeature.displayName]; Explore
 * and the TikTok feed are ordinary words and come from resources.
 */
internal fun InAppFeature.localizedDisplayName(context: Context): String = when (this) {
    InAppFeature.EXPLORE -> context.withAppLocale().getString(R.string.overlay_feature_instagram_explore)
    InAppFeature.TIKTOK_FEED -> context.withAppLocale().getString(R.string.overlay_feature_tiktok_feed)
    else -> displayName
}
