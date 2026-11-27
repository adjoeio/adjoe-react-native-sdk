#import <React/RCTBridgeModule.h>
#import <React/RCTEventEmitter.h>

#ifdef RCT_NEW_ARCH_ENABLED
#import "RNPlaytimeSdkSpec.h"
#endif

#if __has_include(<react_native_adjoe_sdk/react_native_adjoe_sdk-Swift.h>)
#import <react_native_adjoe_sdk/react_native_adjoe_sdk-Swift.h>
#else
#import "react_native_adjoe_sdk-Swift.h"
#endif

// Subclasses RCTEventEmitter so events reach JavaScript on the legacy bridge as well as in
// bridgeless mode, where the module has no bridge to enqueue JS calls on.
@interface RNPlaytimeShelf : RCTEventEmitter <RCTBridgeModule>
@end

#ifdef RCT_NEW_ARCH_ENABLED
@interface RNPlaytimeShelf () <NativePlaytimeShelfSpec>
@end
#endif

// The device event name under which shelf events are delivered to JavaScript. Mirrors the
// Android constant and the JS NativeEventEmitter subscription.
static NSString *const kPlaytimeShelfEventName = @"onPlaytimeShelfEvent";

@implementation RNPlaytimeShelf {
  PlaytimeShelfImpl *_impl;
  BOOL _hasListeners;
}

RCT_EXPORT_MODULE(PlaytimeShelf)

- (instancetype)init
{
  if (self = [super init]) {
    _impl = [PlaytimeShelfImpl new];

    __weak __typeof(self) weakSelf = self;
    [_impl setEventHandler:^(NSDictionary *payload) {
      __strong __typeof(weakSelf) strongSelf = weakSelf;
      if (strongSelf != nil && strongSelf->_hasListeners) {
        [strongSelf sendEventWithName:kPlaytimeShelfEventName body:payload ?: @{}];
      }
    }];
  }
  return self;
}

+ (BOOL)requiresMainQueueSetup
{
  return YES;
}

- (NSArray<NSString *> *)supportedEvents
{
  return @[ kPlaytimeShelfEventName ];
}

- (void)startObserving
{
  _hasListeners = YES;
}

- (void)stopObserving
{
  _hasListeners = NO;
}

#ifdef RCT_NEW_ARCH_ENABLED

- (void)createShelfController:(NSDictionary *)options
                      resolve:(RCTPromiseResolveBlock)resolve
                       reject:(RCTPromiseRejectBlock)reject
{
  [_impl createShelfController:options resolve:resolve reject:reject];
}

- (void)refreshShelfController:(NSString *)controllerId
{
  [_impl refreshShelfController:controllerId];
}

- (void)prefetchShelfController:(NSString *)controllerId
{
  [_impl prefetchShelfController:controllerId];
}

- (void)releaseShelfController:(NSString *)controllerId
                       resolve:(RCTPromiseResolveBlock)resolve
                        reject:(RCTPromiseRejectBlock)reject
{
  [_impl releaseShelfController:controllerId resolve:resolve reject:reject];
}

// addListener: and removeListeners: are implemented by RCTEventEmitter.

// MARK: - TurboModule

- (std::shared_ptr<facebook::react::TurboModule>)getTurboModule:
    (const facebook::react::ObjCTurboModule::InitParams &)params
{
  return std::make_shared<facebook::react::NativePlaytimeShelfSpecJSI>(params);
}

#else // RCT_NEW_ARCH_ENABLED not defined -> Old Architecture (legacy bridge)

RCT_EXPORT_METHOD(createShelfController:(NSDictionary *)options
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject)
{
  [_impl createShelfController:options resolve:resolve reject:reject];
}

RCT_EXPORT_METHOD(refreshShelfController:(NSString *)controllerId)
{
  [_impl refreshShelfController:controllerId];
}

RCT_EXPORT_METHOD(prefetchShelfController:(NSString *)controllerId)
{
  [_impl prefetchShelfController:controllerId];
}

RCT_EXPORT_METHOD(releaseShelfController:(NSString *)controllerId
                  resolve:(RCTPromiseResolveBlock)resolve
                  reject:(RCTPromiseRejectBlock)reject)
{
  [_impl releaseShelfController:controllerId resolve:resolve reject:reject];
}

#endif

@end
