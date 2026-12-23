package io.monetize.kit.sdk.ads.swipeable

import android.util.Log
import io.monetize.kit.sdk.core.utils.remoteAdIds

class SwipeableInterIdManager private constructor() {

    companion object {
        @Volatile
        private var instance: SwipeableInterIdManager? = null

        internal fun getInstance(): SwipeableInterIdManager {
            return instance ?: synchronized(this) {
                instance ?: SwipeableInterIdManager().also { instance = it }
            }
        }
    }

    private val normalizedMap: MutableMap<String, List<String>> = mutableMapOf()

    private val currentIndexMap: MutableMap<String, Int> = mutableMapOf()

    fun setSwipeableInterIds(map: Map<String, Any>) {
        normalizedMap.clear()
        currentIndexMap.clear()

        map.forEach { (placement, value) ->
            val list = when (value) {
                is String -> listOf(value)
                is List<*> -> value.filterIsInstance<String>()
                else -> emptyList()
            }
            normalizedMap[placement] = list
        }
    }

    // Every swipeable interstitial ID of a placement (each one has its own preloader)
    fun getSwipeableInterIds(placement: String): List<String> =
        remoteAdIds(placement).ifEmpty { normalizedMap[placement].orEmpty() }.filter { it.isNotBlank() }

    // Next swipeable interstitial ID for a placement; a list of IDs is used in turn
    fun getNextSwipeableInterId(placement: String): String? {
        // Remote config "{placement}_adId" overrides the IDs passed to AdKit.init
        val list = remoteAdIds(placement).ifEmpty { normalizedMap[placement].orEmpty() }
        if (list.isEmpty()) return null

        // Modulo keeps the index valid if a remote config update shrinks the list
        val currentIndex = (currentIndexMap[placement] ?: 0) % list.size
        val selectedId = list[currentIndex]

        currentIndexMap[placement] = (currentIndex + 1) % list.size
        Log.d("AdKit_Ad_Id", "${placement}_selectedId: $selectedId")
        return selectedId
    }
}
