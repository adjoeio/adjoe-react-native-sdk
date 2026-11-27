package io.adjoe.sdk.reactnative

import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.ReadableType
import com.facebook.react.bridge.WritableMap
import io.adjoe.sdk.PlaytimeErrorType
import io.adjoe.sdk.PlaytimeException
import io.adjoe.sdk.dropui.PlaytimeShelfActionContext
import io.adjoe.sdk.dropui.PlaytimeShelfOptions
import io.adjoe.sdk.dropui.PlaytimeShelfPlacement
import io.adjoe.sdk.dropui.PlaytimeShelfStatus

/**
 * Converts between the Drop-In Shelf SDK types and the bridge payloads. The wire format
 * must stay in sync with `sources/js/PlaytimeShelf.js` and the iOS `PlaytimeShelfStore`.
 */
object ShelfUtil {

    fun constructShelfOptionsFrom(
        map: ReadableMap?,
        onStatusChanged: (PlaytimeShelfStatus) -> Unit,
        onAction: (PlaytimeShelfActionContext) -> Unit,
    ): PlaytimeShelfOptions {
        val placement = stringOrNull(map, JsonKey.PLACEMENT)?.takeIf { it.isNotEmpty() }
        return PlaytimeShelfOptions(
            placement = if (placement == null) PlaytimeShelfPlacement.DEFAULT else PlaytimeShelfPlacement.of(placement),
            requestedVariant = stringOrNull(map, JsonKey.REQUESTED_VARIANT),
            category = StudioUtil.constructAppCategoryFrom(map, JsonKey.CATEGORY),
            actionObserver = onAction,
            onStatusChanged = onStatusChanged,
        )
    }

    fun idleStatus(): PlaytimeShelfStatus = PlaytimeShelfStatus.Idle

    fun statusToWritableMap(status: PlaytimeShelfStatus): WritableMap {
        val map = Arguments.createMap()
        when (status) {
            is PlaytimeShelfStatus.Idle -> map.putString(JsonKey.TYPE, "idle")
            is PlaytimeShelfStatus.Loading -> map.putString(JsonKey.TYPE, "loading")
            is PlaytimeShelfStatus.Ready -> {
                map.putString(JsonKey.TYPE, "ready")
                map.putInt(JsonKey.AVAILABLE_CAMPAIGNS, status.availableCampaigns)
                map.putInt(JsonKey.INSTALLED_CAMPAIGNS, status.installedCampaigns)
            }
            is PlaytimeShelfStatus.Empty -> {
                map.putString(JsonKey.TYPE, "empty")
                map.putString(JsonKey.REASON, status.reason.name)
            }
            is PlaytimeShelfStatus.Unavailable -> {
                map.putString(JsonKey.TYPE, "unavailable")
                map.putString(JsonKey.REASON, status.reason.name)
                map.putBoolean(JsonKey.RETRYABLE, status.retryable)
                val message = status.message
                if (message == null) map.putNull(JsonKey.MESSAGE) else map.putString(JsonKey.MESSAGE, message)
            }
        }
        return map
    }

    fun actionToWritableMap(action: PlaytimeShelfActionContext): WritableMap {
        val map = Arguments.createMap()
        val campaignId = action.campaignId
        if (campaignId == null) map.putNull(JsonKey.CAMPAIGN_ID) else map.putString(JsonKey.CAMPAIGN_ID, campaignId)
        map.putString(JsonKey.ACTION_NAME, action.actionName)
        return map
    }

    /** The Drop-In Shelf needs the current activity to be a FragmentActivity. */
    fun activityIsNotFragmentActivityError(): PlaytimeException {
        return PlaytimeException(
            message = "The Drop-In Shelf requires the current activity to be a FragmentActivity (e.g. ReactActivity).",
            cause = null,
            errorType = PlaytimeErrorType.SDK_CONFIG,
            isRetryable = false
        )
    }

    private fun stringOrNull(map: ReadableMap?, key: String): String? {
        if (map == null || !map.hasKey(key) || map.isNull(key)) return null
        if (map.getType(key) != ReadableType.String) return null
        return map.getString(key)
    }

    object JsonKey {
        const val PLACEMENT = "placement"
        const val REQUESTED_VARIANT = "requestedVariant"
        const val CATEGORY = "category"

        const val TYPE = "type"
        const val AVAILABLE_CAMPAIGNS = "availableCampaigns"
        const val INSTALLED_CAMPAIGNS = "installedCampaigns"
        const val REASON = "reason"
        const val RETRYABLE = "retryable"
        const val MESSAGE = "message"

        const val CAMPAIGN_ID = "campaignId"
        const val ACTION_NAME = "actionName"
    }
}
