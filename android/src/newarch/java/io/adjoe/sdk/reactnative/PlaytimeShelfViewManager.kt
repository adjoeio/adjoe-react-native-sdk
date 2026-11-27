package io.adjoe.sdk.reactnative

import com.facebook.react.module.annotations.ReactModule
import com.facebook.react.uimanager.SimpleViewManager
import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.ViewManagerDelegate
import com.facebook.react.uimanager.annotations.ReactProp
import com.facebook.react.viewmanagers.PlaytimeShelfViewManagerDelegate
import com.facebook.react.viewmanagers.PlaytimeShelfViewManagerInterface

@ReactModule(name = PlaytimeShelfViewManagerImpl.NAME)
class PlaytimeShelfViewManager :
    SimpleViewManager<PlaytimeShelfHostView>(),
    PlaytimeShelfViewManagerInterface<PlaytimeShelfHostView> {

    private val delegate: ViewManagerDelegate<PlaytimeShelfHostView> = PlaytimeShelfViewManagerDelegate(this)

    override fun getDelegate(): ViewManagerDelegate<PlaytimeShelfHostView> = delegate

    override fun getName(): String = PlaytimeShelfViewManagerImpl.NAME

    override fun createViewInstance(context: ThemedReactContext): PlaytimeShelfHostView =
        PlaytimeShelfViewManagerImpl.createViewInstance(context)

    @ReactProp(name = "controllerId")
    override fun setControllerId(view: PlaytimeShelfHostView, value: String?) {
        PlaytimeShelfViewManagerImpl.setControllerId(view, value)
    }

    override fun onDropViewInstance(view: PlaytimeShelfHostView) {
        super.onDropViewInstance(view)
        PlaytimeShelfViewManagerImpl.onDropViewInstance(view)
    }

    override fun getExportedCustomDirectEventTypeConstants(): Map<String, Any> =
        PlaytimeShelfViewManagerImpl.exportedCustomDirectEventTypeConstants()
}
