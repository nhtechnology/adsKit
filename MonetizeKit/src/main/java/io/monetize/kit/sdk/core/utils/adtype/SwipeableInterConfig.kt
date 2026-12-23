package io.monetize.kit.sdk.core.utils.adtype

/**
 * One swipeable interstitial placement.
 *
 * @param placementKey drives Remote Config: `{placementKey}_isAdEnable` and
 *   `{placementKey}_maxScreenHold`.
 * @param adIdKey key of the ad unit id in `mapOfSwipeableInterIds` (or Remote Config
 *   `{adIdKey}_adId`). Placements with the same [adIdKey] share the ready ads.
 */
data class SwipeableInterConfig(
    val placementKey: String,
    val adIdKey: String = placementKey,
)
