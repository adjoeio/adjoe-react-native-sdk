import Foundation
import React

@objc public class PlaytimeShelfImpl: NSObject {

  /// Set by the Objective-C module to forward shelf events to JavaScript.
  @objc public func setEventHandler(_ handler: @escaping (NSDictionary) -> Void) {
    Task { @MainActor in
      PlaytimeShelfStore.shared.eventSink = handler
    }
  }

  /// Create the Drop-In Shelf controller, or hand out the live one.
  @objc public func createShelfController(_ options: NSDictionary,
                                          resolve: @escaping RCTPromiseResolveBlock,
                                          reject: @escaping RCTPromiseRejectBlock) {
    let shelfOptions = options as? [String: Any] ?? [:]
    Task { @MainActor in
      do {
        let result = try await PlaytimeShelfStore.shared.create(options: shelfOptions)
        resolve(result)
      } catch {
        ErrorsUtil.reject(reject, context: "Error creating the shelf controller", error)
      }
    }
  }

  @objc public func refreshShelfController(_ controllerId: String) {
    Task { @MainActor in
      PlaytimeShelfStore.shared.refresh(id: controllerId)
    }
  }

  @objc public func prefetchShelfController(_ controllerId: String) {
    Task { @MainActor in
      PlaytimeShelfStore.shared.prefetch(id: controllerId)
    }
  }

  /// Release the controller and remove its shelf from every host view.
  @objc public func releaseShelfController(_ controllerId: String,
                                           resolve: @escaping RCTPromiseResolveBlock,
                                           reject: @escaping RCTPromiseRejectBlock) {
    Task { @MainActor in
      PlaytimeShelfStore.shared.release(id: controllerId)
      resolve(nil)
    }
  }
}
