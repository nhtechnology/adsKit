package io.monetize.kit.sdk.ads.pip

import android.util.Log
import io.monetize.kit.sdk.core.utils.remoteAdIds

class PipAdIdManager private constructor() {

    companion object {
        @Volatile
        private var instance: PipAdIdManager? = null

        internal fun getInstance(): PipAdIdManager {
            return instance ?: synchronized(this) {
                instance ?: PipAdIdManager().also { instance = it }
            }
        }
    }

    private val normalizedMap: MutableMap<String, List<String>> = mutableMapOf()

    private val currentIndexMap: MutableMap<String, Int> = mutableMapOf()

    fun setPipAdIds(map: Map<String, Any>) {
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

    // Next picture-in-picture ad ID for a placement; a list of IDs is used in turn
    fun getNextPipAdId(placement: String): String? {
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
