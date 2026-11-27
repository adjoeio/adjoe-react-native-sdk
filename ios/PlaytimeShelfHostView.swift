import Foundation
import UIKit
@_spi(Experimental) import PlaytimeSDK

/// Hosts the SDK's `PlaytimeShelfView` inside the React Native view hierarchy.
///
/// The shelf is content-sized. React Native owns the frame of this view, so the natural
/// content size of the shelf is reported through `onContentSizeChange` and applied by the
/// JavaScript component.
@objc(PlaytimeShelfHostView)
public final class PlaytimeShelfHostView: UIView {

  @objc public var controllerId: String? {
    didSet {
      if oldValue != controllerId {
        reloadShelf()
      }
    }
  }

  /// Called with the content size of the shelf in points.
  @objc public var onContentSizeChange: ((CGSize) -> Void)?

  private var shelfView: UIView?
  private weak var attachedController: PlaytimeShelfController?
  private var reportedSize: CGSize?

  @objc public override init(frame: CGRect) {
    super.init(frame: frame)
    clipsToBounds = true
    PlaytimeShelfStore.shared.register(self)
  }

  @available(*, unavailable)
  required init?(coder: NSCoder) {
    fatalError("init(coder:) is not supported")
  }

  /// Re-sends the current content size, e.g. once an event emitter becomes available.
  @objc public func resendContentSize() {
    guard let size = reportedSize else { return }
    onContentSizeChange?(size)
  }

  /// Removes the shelf. Used when the React view is recycled or removed.
  @objc public func detachShelf() {
    controllerId = nil
    removeShelfView()
  }

  /// Attaches the shelf of the referenced controller, or removes it when there is none.
  func reloadShelf() {
    let controller = controllerId.flatMap { PlaytimeShelfStore.shared.controller(for: $0) }
    if let controller = controller, controller === attachedController, shelfView != nil {
      return
    }
    removeShelfView()
    guard let controller = controller else { return }

    let view = controller.makeShelfView()
    view.translatesAutoresizingMaskIntoConstraints = false
    addSubview(view)
    NSLayoutConstraint.activate([
      view.topAnchor.constraint(equalTo: topAnchor),
      view.leadingAnchor.constraint(equalTo: leadingAnchor),
      view.trailingAnchor.constraint(equalTo: trailingAnchor)
    ])
    shelfView = view
    attachedController = controller
    setNeedsLayout()
  }

  private func removeShelfView() {
    guard let view = shelfView else { return }
    view.removeFromSuperview()
    shelfView = nil
    attachedController = nil
    report(.zero)
  }

  public override func layoutSubviews() {
    super.layoutSubviews()
    guard let view = shelfView, bounds.width > 0 else { return }
    let fitting = view.systemLayoutSizeFitting(
      CGSize(width: bounds.width, height: UIView.layoutFittingCompressedSize.height),
      withHorizontalFittingPriority: .required,
      verticalFittingPriority: .fittingSizeLevel
    )
    report(CGSize(width: bounds.width, height: ceil(fitting.height)))
  }

  private func report(_ size: CGSize) {
    if reportedSize == size { return }
    reportedSize = size
    onContentSizeChange?(size)
  }
}
