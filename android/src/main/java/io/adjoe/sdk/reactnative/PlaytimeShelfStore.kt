package io.adjoe.sdk.reactnative

import android.util.Log
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReactContext
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.WritableMap
import io.adjoe.sdk.PlaytimeException
import io.adjoe.sdk.dropui.PlaytimeShelfBindListener
import io.adjoe.sdk.dropui.PlaytimeShelfController
import io.adjoe.sdk.dropui.PlaytimeShelfStatus
import io.adjoe.sdk.studio.PlaytimeShelfControllerListener
import io.adjoe.sdk.studio.PlaytimeStudio
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.UUID
import java.util.WeakHashMap

/**
 * Holds every Drop-In Shelf controller created from JavaScript, by id, and binds the
 * shelf views to them. Must only be used on the UI thread.
 *
 * The SDK factory keeps one controller per Activity and hands that same instance out on
 * every call. The factory is still called for each new controller so its checks (SDK
 * initialized, Studio integration enabled, ToS accepted) run; when it returns a
 * controller that is already in use, a new one is built with the public constructor.
 */
internal object PlaytimeShelfStore {

    private const val TAG = "PlaytimeShelf"

    class Entry(
        val id: String,
        val controller: PlaytimeShelfController,
        var activity: WeakReference<FragmentActivity>,
    ) {
        var status: PlaytimeShelfStatus = ShelfUtil.idleStatus()
        var fetched = false
    }

    private val entries = LinkedHashMap<String, Entry>()

    /** Every controller handed to JavaScript so far, live or released. */
    private val adoptedControllers: MutableSet<PlaytimeShelfController> =
        Collections.newSetFromMap(WeakHashMap())

    private val hosts: MutableSet<PlaytimeShelfHostView> = Collections.newSetFromMap(WeakHashMap())

    /** Forwards shelf events to JavaScript. Set by the bridge module. */
    var eventSink: ((WritableMap) -> Unit)? = null

    fun controller(id: String): PlaytimeShelfController? = entries[id]?.controller

    /** Creates a new controller. */
    fun create(
        activity: FragmentActivity,
        options: ReadableMap?,
        callback: (Result<Entry>) -> Unit,
    ) {
        val id = UUID.randomUUID().toString()
        val shelfOptions = ShelfUtil.constructShelfOptionsFrom(
            options,
            onStatusChanged = { status -> handleStatus(id, status) },
            onAction = { action ->
                emit(id, "action") { putMap("action", ShelfUtil.actionToWritableMap(action)) }
            },
        )

        PlaytimeStudio.makeShelfViewController(activity, shelfOptions, object : PlaytimeShelfControllerListener {
            override fun onSuccess(controller: PlaytimeShelfController) {
                // The factory returns its Activity-scoped controller again once it exists;
                // that instance belongs to another id (or was released), so build a new one.
                val newController = if (controller in adoptedControllers) {
                    PlaytimeShelfController(shelfOptions, activity)
                } else {
                    controller
                }
                adoptedControllers.add(newController)

                val entry = Entry(id, newController, WeakReference(activity))
                entries[id] = entry
                observeActivity(activity, entry)
                hosts.toList().forEach { bindHost(it) }
                callback(Result.success(entry))
            }

            override fun onFailure(error: PlaytimeException) {
                callback(Result.failure(error))
            }
        })
    }

    fun refresh(id: String) {
        val entry = entries[id] ?: return
        entry.fetched = true
        entry.controller.fetch()
    }

    fun release(id: String) {
        val entry = entries[id] ?: return
        entry.controller.release()
        forget(entry)
    }

    fun statusMap(entry: Entry): WritableMap = ShelfUtil.statusToWritableMap(entry.status)

    fun registerHost(host: PlaytimeShelfHostView) {
        hosts.add(host)
        bindHost(host)
    }

    fun unregisterHost(host: PlaytimeShelfHostView) {
        hosts.remove(host)
        host.detachShelf()
    }

    /** Binds [host] to the controller it references, or detaches it when there is none. */
    fun bindHost(host: PlaytimeShelfHostView) {
        val entry = host.controllerId?.let { entries[it] }
        if (entry == null) {
            host.detachShelf()
            return
        }
        if (host.boundController === entry.controller) return
        if (host.boundController != null) {
            // The host switched to another controller; it needs a fresh shelf view.
            host.detachShelf()
        }

        val activity = currentActivityOf(host) ?: entry.activity.get() ?: return
        if (entry.activity.get() !== activity) {
            entry.activity = WeakReference(activity)
            observeActivity(activity, entry)
        }
        val shelfView = host.attachShelf(activity)
        if (!entry.fetched) {
            entry.fetched = true
            entry.controller.fetch()
        }
        entry.controller.bind(shelfView, activity, object : PlaytimeShelfBindListener {
            override fun onSuccess() {
                host.boundController = entry.controller
            }

            override fun onFailure(error: PlaytimeException) {
                Log.w(TAG, "Could not bind the shelf view", error)
                host.detachShelf()
            }
        })
    }

    private fun currentActivityOf(host: PlaytimeShelfHostView): FragmentActivity? {
        val activity = (host.context as? ReactContext)?.currentActivity as? FragmentActivity
        return activity?.takeUnless { it.isFinishing || it.isDestroyed }
    }

    private fun handleStatus(id: String, status: PlaytimeShelfStatus) {
        entries[id]?.status = status
        emit(id, "status") { putMap("status", ShelfUtil.statusToWritableMap(status)) }
    }

    private fun observeActivity(activity: FragmentActivity, observed: Entry) {
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                owner.lifecycle.removeObserver(this)
                // On a configuration change the controller survives for the new Activity
                // instance; otherwise it is released together with its Activity.
                if (!activity.isChangingConfigurations &&
                    entries[observed.id] === observed &&
                    observed.activity.get() === activity
                ) {
                    forget(observed)
                    emit(observed.id, "released") {}
                }
            }
        })
    }

    private fun forget(entry: Entry) {
        if (entries[entry.id] === entry) {
            entries.remove(entry.id)
        }
        hosts.filter { it.controllerId == entry.id || it.boundController === entry.controller }
            .forEach { it.detachShelf() }
    }

    private fun emit(id: String, kind: String, fill: WritableMap.() -> Unit) {
        val sink = eventSink ?: return
        val payload = Arguments.createMap()
        payload.putString("id", id)
        payload.putString("kind", kind)
        payload.fill()
        sink(payload)
    }
}
