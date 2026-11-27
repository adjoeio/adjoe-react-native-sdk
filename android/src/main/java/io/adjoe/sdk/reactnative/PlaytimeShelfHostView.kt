package io.adjoe.sdk.reactnative

import android.annotation.SuppressLint
import android.content.Context
import android.widget.FrameLayout
import com.facebook.react.bridge.ReactContext
import com.facebook.react.uimanager.PixelUtil
import com.facebook.react.uimanager.UIManagerHelper
import io.adjoe.sdk.dropui.PlaytimeShelfController
import io.adjoe.sdk.dropui.PlaytimeShelfView

/**
 * Hosts the SDK's [PlaytimeShelfView] inside the React Native view hierarchy.
 *
 * React Native lays out native views itself and ignores layout requests from their
 * children, so this view measures the shelf on its own: the width follows the React
 * layout, the height is unbounded so the shelf reports its natural content height, which
 * is forwarded to JavaScript to size the React view.
 */
@SuppressLint("ViewConstructor")
class PlaytimeShelfHostView(context: Context) : FrameLayout(context) {

    var controllerId: String? = null
        set(value) {
            if (field == value) return
            field = value
            PlaytimeShelfStore.bindHost(this)
        }

    internal var boundController: PlaytimeShelfController? = null

    private var shelfView: PlaytimeShelfView? = null
    private var layoutPending = false
    private var reportedWidth = -1
    private var reportedHeight = -1

    internal fun attachShelf(activity: Context): PlaytimeShelfView {
        shelfView?.let { return it }
        val view = PlaytimeShelfView(activity)
        shelfView = view
        addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        return view
    }

    internal fun detachShelf() {
        boundController = null
        val view = shelfView ?: return
        shelfView = null
        removeView(view)
        reportSize(0, 0)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        PlaytimeShelfStore.registerHost(this)
    }

    override fun requestLayout() {
        super.requestLayout()
        // Called from the super constructor as well, before the fields are initialized;
        // `layoutPending` is false then, which is the desired state.
        if (!layoutPending) {
            layoutPending = true
            post { measureAndLayout() }
        }
    }

    // React Native never lays this view out again on its own, so it has to measure and lay
    // out itself. Doing so clears its pending-layout flag; while that flag is set, layout
    // requests from the shelf (state changes, tab switches) stop propagating to this view.
    private fun measureAndLayout() {
        layoutPending = false
        measure(
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
        )
        layout(left, top, right, bottom)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val measuredWidth = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(measuredWidth, MeasureSpec.getSize(heightMeasureSpec))
        // The shelf is content-sized: the width follows the React layout, the height is
        // unbounded so the natural content height can be reported to JavaScript.
        shelfView?.measure(
            MeasureSpec.makeMeasureSpec(measuredWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val view = shelfView ?: return
        if (width <= 0) return
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        reportSize(view.measuredWidth, view.measuredHeight)
    }

    private fun reportSize(widthPx: Int, heightPx: Int) {
        if (widthPx == reportedWidth && heightPx == reportedHeight) return
        reportedWidth = widthPx
        reportedHeight = heightPx

        val reactContext = context as? ReactContext ?: return
        if (id == NO_ID) return
        val dispatcher = UIManagerHelper.getEventDispatcherForReactTag(reactContext, id) ?: return
        dispatcher.dispatchEvent(
            ShelfSizeChangeEvent(
                UIManagerHelper.getSurfaceId(reactContext),
                id,
                PixelUtil.toDIPFromPixel(widthPx.toFloat()).toDouble(),
                PixelUtil.toDIPFromPixel(heightPx.toFloat()).toDouble(),
            )
        )
    }
}
