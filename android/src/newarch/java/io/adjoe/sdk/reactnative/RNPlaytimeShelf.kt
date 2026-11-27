package io.adjoe.sdk.reactnative

import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.module.annotations.ReactModule

@ReactModule(name = PlaytimeShelfImpl.NAME)
class RNPlaytimeShelf(
    reactContext: ReactApplicationContext
) : NativePlaytimeShelfSpec(reactContext) {

    private val implementation = PlaytimeShelfImpl(reactContext)

    override fun getName(): String = PlaytimeShelfImpl.NAME

    override fun createShelfController(options: ReadableMap?, promise: Promise) {
        implementation.createShelfController(options, promise)
    }

    override fun refreshShelfController(controllerId: String) {
        implementation.refreshShelfController(controllerId)
    }

    override fun prefetchShelfController(controllerId: String) {
        implementation.prefetchShelfController(controllerId)
    }

    override fun releaseShelfController(controllerId: String, promise: Promise) {
        implementation.releaseShelfController(controllerId, promise)
    }

    override fun addListener(eventName: String) {
        // Required by the generated spec so the NativeEventEmitter has a native counterpart.
    }

    override fun removeListeners(count: Double) {
        // Required by the generated spec; see addListener.
    }

    companion object {
        const val NAME = PlaytimeShelfImpl.NAME
    }
}
