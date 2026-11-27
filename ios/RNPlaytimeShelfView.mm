#import <UIKit/UIKit.h>
#import <React/RCTBridgeModule.h>

#if __has_include(<react_native_adjoe_sdk/react_native_adjoe_sdk-Swift.h>)
#import <react_native_adjoe_sdk/react_native_adjoe_sdk-Swift.h>
#else
#import "react_native_adjoe_sdk-Swift.h"
#endif

#ifdef RCT_NEW_ARCH_ENABLED

// MARK: - New Architecture (Fabric component view)

#import <React/RCTViewComponentView.h>
#import <react/renderer/components/RNPlaytimeSdkSpec/ComponentDescriptors.h>
#import <react/renderer/components/RNPlaytimeSdkSpec/EventEmitters.h>
#import <react/renderer/components/RNPlaytimeSdkSpec/Props.h>
#import <react/renderer/components/RNPlaytimeSdkSpec/RCTComponentViewHelpers.h>

using namespace facebook::react;

// Registered for the `PlaytimeShelfView` component through `ios.componentProvider` in
// package.json.
@interface RNPlaytimeShelfView : RCTViewComponentView
@end

@implementation RNPlaytimeShelfView {
  PlaytimeShelfHostView *_hostView;
}

+ (ComponentDescriptorProvider)componentDescriptorProvider
{
  return concreteComponentDescriptorProvider<PlaytimeShelfViewComponentDescriptor>();
}

// A recycled view would keep the SDK shelf view alive, which blocks `Playtime.teardown()`.
+ (BOOL)shouldBeRecycled
{
  return NO;
}

- (instancetype)initWithFrame:(CGRect)frame
{
  if (self = [super initWithFrame:frame]) {
    static const auto defaultProps = std::make_shared<const PlaytimeShelfViewProps>();
    _props = defaultProps;

    _hostView = [[PlaytimeShelfHostView alloc] initWithFrame:self.bounds];
    __weak __typeof(self) weakSelf = self;
    _hostView.onContentSizeChange = ^(CGSize size) {
      [weakSelf emitContentSize:size];
    };
    self.contentView = _hostView;
  }
  return self;
}

- (void)updateProps:(Props::Shared const &)props oldProps:(Props::Shared const &)oldProps
{
  const auto &newProps = *std::static_pointer_cast<const PlaytimeShelfViewProps>(props);
  _hostView.controllerId = newProps.controllerId.empty()
      ? nil
      : [NSString stringWithUTF8String:newProps.controllerId.c_str()];

  [super updateProps:props oldProps:oldProps];
}

- (void)updateEventEmitter:(EventEmitter::Shared const &)eventEmitter
{
  [super updateEventEmitter:eventEmitter];
  [_hostView resendContentSize];
}

- (void)prepareForRecycle
{
  [super prepareForRecycle];
  [_hostView detachShelf];
}

- (void)emitContentSize:(CGSize)size
{
  if (!_eventEmitter) {
    return;
  }
  std::static_pointer_cast<const PlaytimeShelfViewEventEmitter>(_eventEmitter)
      ->onShelfSizeChange({.width = size.width, .height = size.height});
}

@end

#else

// MARK: - Old Architecture (legacy view manager)

#import <React/RCTComponent.h>
#import <React/RCTViewManager.h>

@interface RNPlaytimeShelfLegacyView : UIView
@property (nonatomic, copy) NSString *controllerId;
@property (nonatomic, copy) RCTDirectEventBlock onShelfSizeChange;
@end

@implementation RNPlaytimeShelfLegacyView {
  PlaytimeShelfHostView *_hostView;
}

- (instancetype)initWithFrame:(CGRect)frame
{
  if (self = [super initWithFrame:frame]) {
    _hostView = [[PlaytimeShelfHostView alloc] initWithFrame:self.bounds];
    _hostView.autoresizingMask = UIViewAutoresizingFlexibleWidth | UIViewAutoresizingFlexibleHeight;
    __weak __typeof(self) weakSelf = self;
    _hostView.onContentSizeChange = ^(CGSize size) {
      __strong __typeof(weakSelf) strongSelf = weakSelf;
      if (strongSelf != nil && strongSelf.onShelfSizeChange != nil) {
        strongSelf.onShelfSizeChange(@{ @"width" : @(size.width), @"height" : @(size.height) });
      }
    };
    [self addSubview:_hostView];
  }
  return self;
}

- (void)setControllerId:(NSString *)controllerId
{
  _controllerId = [controllerId copy];
  _hostView.controllerId = controllerId.length > 0 ? controllerId : nil;
}

- (void)setOnShelfSizeChange:(RCTDirectEventBlock)onShelfSizeChange
{
  _onShelfSizeChange = [onShelfSizeChange copy];
  [_hostView resendContentSize];
}

@end

@interface RNPlaytimeShelfViewManager : RCTViewManager
@end

@implementation RNPlaytimeShelfViewManager

RCT_EXPORT_MODULE(PlaytimeShelfViewManager)

- (UIView *)view
{
  return [RNPlaytimeShelfLegacyView new];
}

RCT_EXPORT_VIEW_PROPERTY(controllerId, NSString)
RCT_EXPORT_VIEW_PROPERTY(onShelfSizeChange, RCTDirectEventBlock)

@end

#endif
