import Foundation
import UIKit
@_spi(Experimental) import PlaytimeSDK

/// Holds every Drop-In Shelf controller created from JavaScript, by id, and the shelf
/// views that render them.
@MainActor
final class PlaytimeShelfStore {

  static let shared = PlaytimeShelfStore()

  private var controllers: [String: PlaytimeShelfController] = [:]
  private var latestStatus: [String: [String: Any]] = [:]
  private let hosts = NSHashTable<PlaytimeShelfHostView>.weakObjects()

  /// Forwards shelf events to JavaScript. Set by the bridge module.
  var eventSink: ((NSDictionary) -> Void)?

  func controller(for id: String) -> PlaytimeShelfController? {
    return controllers[id]
  }

  /// Creates a new controller.
  func create(options: [String: Any]) async throws -> NSDictionary {
    let id = UUID().uuidString
    let controller = try await PlaytimeStudio.makeShelfController(options: makeOptions(from: options, id: id))
    controllers[id] = controller

    hostsDidChange()

    return [
      "id": id,
      "status": latestStatus[id] ?? ["type": "idle"]
    ]
  }

  func refresh(id: String) {
    controller(for: id)?.refresh()
  }

  func prefetch(id: String) {
    controller(for: id)?.prefetch()
  }

  /// Drops the controller. Its host views remove their shelf view, so the controller and
  /// its views are deallocated.
  func release(id: String) {
    guard controllers.removeValue(forKey: id) != nil else { return }
    latestStatus[id] = nil
    hostsDidChange()
  }

  // MARK: - Views

  func register(_ host: PlaytimeShelfHostView) {
    hosts.add(host)
  }

  func unregister(_ host: PlaytimeShelfHostView) {
    hosts.remove(host)
  }

  private func hostsDidChange() {
    hosts.allObjects.forEach { $0.reloadShelf() }
  }

  private func contentSizeMayHaveChanged() {
    hosts.allObjects.forEach { $0.setNeedsLayout() }
  }

  // MARK: - Payloads

  private func makeOptions(from options: [String: Any], id: String) -> PlaytimeShelfOptions {
    let placement = (options["placement"] as? String).flatMap { $0.isEmpty ? nil : $0 } ?? "shelf"
    let category = ((options["category"] as? [String: Any])?["value"] as? String)

    return PlaytimeShelfOptions(
      placement: PlaytimeShelfPlacement(rawValue: placement),
      requestedVariant: options["requestedVariant"] as? String,
      category: Self.appCategory(from: category),
      actionObserver: { action in
        Task { @MainActor in
          PlaytimeShelfStore.shared.emit(id: id, kind: "action", fields: [
            "action": [
              "campaignId": action.campaignId.map { $0 as Any } ?? NSNull(),
              "actionName": action.actionName
            ]
          ])
        }
      },
      onStatusChanged: { status in
        Task { @MainActor in
          PlaytimeShelfStore.shared.handleStatus(id: id, status: status)
        }
      },
      onSizeChanged: { _ in
        Task { @MainActor in
          PlaytimeShelfStore.shared.contentSizeMayHaveChanged()
        }
      }
    )
  }

  private func handleStatus(id: String, status: PlaytimeShelfStatus) {
    let statusPayload = Self.statusPayload(status)
    latestStatus[id] = statusPayload
    emit(id: id, kind: "status", fields: ["status": statusPayload])
    contentSizeMayHaveChanged()
  }

  private func emit(id: String, kind: String, fields: [String: Any]) {
    guard let eventSink = eventSink else { return }
    var payload = fields
    payload["id"] = id
    payload["kind"] = kind
    eventSink(payload as NSDictionary)
  }

  private static func appCategory(from value: String?) -> AppCategory {
    switch value {
    case "non-gaming":
      return .nonGaming
    case "both":
      return .both
    default:
      return .gaming
    }
  }

  /// The wire format must stay in sync with `sources/js/PlaytimeShelf.js` and the Android
  /// `ShelfUtil`. Reasons use the Android enum names.
  static func statusPayload(_ status: PlaytimeShelfStatus) -> [String: Any] {
    switch status {
    case .idle:
      return ["type": "idle"]
    case .loading:
      return ["type": "loading"]
    case let .ready(availableCampaigns, installedCampaigns):
      return [
        "type": "ready",
        "availableCampaigns": availableCampaigns,
        "installedCampaigns": installedCampaigns
      ]
    case let .empty(reason):
      return ["type": "empty", "reason": emptyReasonName(reason)]
    case let .unavailable(reason, retryable, message):
      return [
        "type": "unavailable",
        "reason": unavailableReasonName(reason),
        "retryable": retryable,
        "message": message.map { $0 as Any } ?? NSNull()
      ]
    @unknown default:
      return ["type": "unavailable", "reason": "UNKNOWN", "retryable": false, "message": NSNull()]
    }
  }

  private static func emptyReasonName(_ reason: PlaytimeShelfEmptyReason) -> String {
    switch reason {
    case .noCampaigns:
      return "NO_CAMPAIGNS"
    case .allCampaignsSkipped:
      return "ALL_CAMPAIGNS_SKIPPED"
    case .unknown:
      return "UNKNOWN"
    @unknown default:
      return "UNKNOWN"
    }
  }

  private static func unavailableReasonName(_ reason: PlaytimeShelfUnavailableReason) -> String {
    switch reason {
    case .notConfigured:
      return "NOT_CONFIGURED"
    case .unsupportedSdkVersion:
      return "UNSUPPORTED_SDK_VERSION"
    case .network:
      return "NETWORK"
    case .invalidConfiguration:
      return "INVALID_CONFIGURATION"
    case .sdkNotInitialized:
      return "SDK_NOT_INITIALIZED"
    case .tosNotAccepted:
      return "TOS_NOT_ACCEPTED"
    case .unknown:
      return "UNKNOWN"
    @unknown default:
      return "UNKNOWN"
    }
  }
}
