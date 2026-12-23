package io.monetize.kit.sdk.core.utils.adtype

/** Corner the picture-in-picture ad floats in when it is first shown. DEFAULT = SDK default (bottom right, or where the user last moved it). */
enum class PipAdPosition { DEFAULT, BOTTOM_RIGHT, BOTTOM_LEFT, TOP_LEFT, TOP_RIGHT }

/**
 * How long a picture-in-picture ad stays on screen.
 * SCREEN: only on the activity it was shown on; it is hidden when that activity is destroyed.
 * APPLICATION: stays while the user moves between screens, until [io.monetize.kit.sdk.ads.pip.AdKitPipAdHelper.hide] or the user closes it.
 */
enum class PipAdScope { SCREEN, APPLICATION }

/**
 * One picture-in-picture (floating) ad placement.
 *
 * @param placementKey drives Remote Config: `{placementKey}_isAdEnable` and `{placementKey}_pipPosition`.
 * @param adIdKey key of the ad unit id in `mapOfPipAdIds` (or Remote Config `{adIdKey}_adId`).
 *   Placements with the same [adIdKey] share the ready ads.
 * @param position used when Remote Config has no valid `{placementKey}_pipPosition`.
 * @param scope SCREEN or APPLICATION, see [PipAdScope].
 */
data class PipAdConfig(
    val placementKey: String,
    val adIdKey: String = placementKey,
    val position: PipAdPosition = PipAdPosition.DEFAULT,
    val scope: PipAdScope = PipAdScope.SCREEN,
)
