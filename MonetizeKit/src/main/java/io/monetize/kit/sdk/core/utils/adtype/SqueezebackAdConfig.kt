package io.monetize.kit.sdk.core.utils.adtype

import androidx.annotation.ColorInt

/**
 * How long a squeezeback ad stays on screen.
 * SCREEN: only on the activity it was shown on; it is hidden when that activity is destroyed.
 * APPLICATION: stays while the user moves between screens (the SDK default), until
 * [io.monetize.kit.sdk.ads.squeezeback.AdKitSqueezebackAdHelper.hide] or the user closes it.
 */
enum class SqueezebackAdScope { SCREEN, APPLICATION }

/**
 * One squeezeback ad placement: the app content is shrunk into a smaller view and a native ad is shown around it.
 *
 * @param placementKey drives Remote Config: `{placementKey}_isAdEnable`.
 * @param adIdKey key of the ad unit id in `mapOfSqueezebackAdIds` (or Remote Config `{adIdKey}_adId`).
 *   Placements with the same [adIdKey] share the ready ads. Squeezeback uses a native ad unit.
 * @param fallbackBackgroundColor color behind the shrunk app content and the ad; null = SDK default (dark gray).
 * @param scope SCREEN or APPLICATION, see [SqueezebackAdScope].
 */
data class SqueezebackAdConfig(
    val placementKey: String,
    val adIdKey: String = placementKey,
    @ColorInt val fallbackBackgroundColor: Int? = null,
    val scope: SqueezebackAdScope = SqueezebackAdScope.SCREEN,
)
