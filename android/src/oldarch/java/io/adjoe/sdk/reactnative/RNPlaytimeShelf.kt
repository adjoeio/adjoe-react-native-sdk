package io.adjoe.sdk.reactnative

import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.module.annotations.ReactModule

@ReactModule(name = PlaytimeShelfImpl.NAME)
class RNPlaytimeShelf(
    reactContext: ReactApplicationContext
) : ReactContextBaseJavaModule(reactContext) {

    private val implementation = PlaytimeShelfImpl(reactContext)

    override fun getName(): String = PlaytimeShelfImpl.NAME

    @ReactMethod
    fun createShelfController(options: ReadableMap?, promise: Promise) {
        implementation.createShelfController(options, promise)
    }

    @ReactMethod
    fun refreshShelfController(controllerId: String) {
        implementation.refreshShelfController(controllerId)
    }

    @ReactMethod
    fun prefetchShelfController(controllerId: String) {
        implementation.prefetchShelfController(controllerId)
    }

    @ReactMethod
    fun releaseShelfController(controllerId: String, promise: Promise) {
        implementation.releaseShelfController(controllerId, promise)
    }

    @ReactMethod
    fun addListener(eventName: String) {
        // Required so the JS NativeEventEmitter has a native counterpart on the old architecture.
    }

    @ReactMethod
    fun removeListeners(count: Double) {
        // Required by the NativeEventEmitter contract; see addListener.
    }

    companion object {
        const val NAME = PlaytimeShelfImpl.NAME
    }
}
