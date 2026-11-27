package io.adjoe.sdk.reactnative

import androidx.fragment.app.FragmentActivity
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.UiThreadUtil
import com.facebook.react.bridge.WritableMap
import com.facebook.react.modules.core.DeviceEventManagerModule

class PlaytimeShelfImpl(
    private val reactContext: ReactApplicationContext
) {

    init {
        UiThreadUtil.runOnUiThread {
            PlaytimeShelfStore.eventSink = { payload -> emitShelfEvent(payload) }
        }
    }

    fun createShelfController(options: ReadableMap?, promise: Promise) {
        UiThreadUtil.runOnUiThread {
            try {
                val activity = reactContext.currentActivity
                if (activity == null) {
                    ErrorsUtil.reject(promise, ErrorsUtil.getActivityIsNullError())
                    return@runOnUiThread
                }
                if (activity !is FragmentActivity) {
                    ErrorsUtil.reject(promise, ShelfUtil.activityIsNotFragmentActivityError())
                    return@runOnUiThread
                }
                PlaytimeShelfStore.create(activity, options) { result ->
                    result.fold(
                        onSuccess = { entry ->
                            val payload = Arguments.createMap()
                            payload.putString("id", entry.id)
                            payload.putMap("status", PlaytimeShelfStore.statusMap(entry))
                            promise.resolve(payload)
                        },
                        onFailure = { error -> ErrorsUtil.reject(promise, error) },
                    )
                }
            } catch (e: Exception) {
                ErrorsUtil.reject(promise, e)
            }
        }
    }

    fun refreshShelfController(controllerId: String) {
        UiThreadUtil.runOnUiThread { PlaytimeShelfStore.refresh(controllerId) }
    }

    fun prefetchShelfController(controllerId: String) {
        UiThreadUtil.runOnUiThread { PlaytimeShelfStore.refresh(controllerId) }
    }

    fun releaseShelfController(controllerId: String, promise: Promise) {
        UiThreadUtil.runOnUiThread {
            try {
                PlaytimeShelfStore.release(controllerId)
                promise.resolve(null)
            } catch (e: Exception) {
                ErrorsUtil.reject(promise, e)
            }
        }
    }

    private fun emitShelfEvent(payload: WritableMap) {
        try {
            if (!reactContext.hasActiveReactInstance()) return
            reactContext
                .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
                .emit(EVENT_PLAYTIME_SHELF_EVENT, payload)
        } catch (e: Exception) {
            // The JS context may already be gone; dropping the event is the only option here.
        }
    }

    companion object {
        const val NAME = "PlaytimeShelf"

        /** The device event name under which shelf events are delivered to JavaScript. */
        const val EVENT_PLAYTIME_SHELF_EVENT = "onPlaytimeShelfEvent"
    }
}
