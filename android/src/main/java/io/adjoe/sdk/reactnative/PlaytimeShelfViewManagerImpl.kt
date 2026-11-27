package io.adjoe.sdk.reactnative

import com.facebook.react.uimanager.ThemedReactContext

/** Shared logic of the per-architecture `PlaytimeShelfViewManager` classes. */
object PlaytimeShelfViewManagerImpl {

    const val NAME = "PlaytimeShelfView"

    fun createViewInstance(context: ThemedReactContext): PlaytimeShelfHostView {
        return PlaytimeShelfHostView(context)
    }

    fun setControllerId(view: PlaytimeShelfHostView, controllerId: String?) {
        view.controllerId = controllerId
    }

    fun onDropViewInstance(view: PlaytimeShelfHostView) {
        PlaytimeShelfStore.unregisterHost(view)
    }

    fun exportedCustomDirectEventTypeConstants(): Map<String, Any> {
        return mapOf(
            ShelfSizeChangeEvent.EVENT_NAME to mapOf(
                "registrationName" to ShelfSizeChangeEvent.REGISTRATION_NAME
            )
        )
    }
}
