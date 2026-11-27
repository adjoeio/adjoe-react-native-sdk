package io.adjoe.sdk.reactnative

import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.WritableMap
import com.facebook.react.uimanager.events.Event

/** Reports the content size of a shelf view in density-independent pixels. */
class ShelfSizeChangeEvent(
    surfaceId: Int,
    viewId: Int,
    private val width: Double,
    private val height: Double,
) : Event<ShelfSizeChangeEvent>(surfaceId, viewId) {

    override fun getEventName(): String = EVENT_NAME

    override fun getEventData(): WritableMap = Arguments.createMap().apply {
        putDouble("width", width)
        putDouble("height", height)
    }

    companion object {
        const val EVENT_NAME = "topShelfSizeChange"
        const val REGISTRATION_NAME = "onShelfSizeChange"
    }
}
