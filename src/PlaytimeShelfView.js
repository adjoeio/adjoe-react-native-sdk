import React, { useCallback, useEffect, useRef, useState } from 'react';
import NativePlaytimeShelfView from './specs/PlaytimeShelfViewNativeComponent';

/**
 * Renders the Drop-In Shelf of a `PlaytimeShelfController`.
 *
 * The shelf is content-sized: its height follows the native content and is applied to
 * the view automatically once the shelf reports its first size.
 * Render a single `PlaytimeShelfView` per controller at a time.
 */
const PlaytimeShelfView = ({
  controller,
  style,
  onStatusChange,
  onAction,
  onSizeChange,
  ...rest
}) => {
  const [height, setHeight] = useState(null);

  const callbacks = useRef({ onStatusChange, onAction, onSizeChange });
  callbacks.current = { onStatusChange, onAction, onSizeChange };

  const isLive = controller != null && !controller.isReleased;
  const controllerId = isLive ? controller.id : undefined;

  useEffect(() => {
    setHeight(null);

    if (!isLive) {
      return undefined;
    }

    const subscriptions = [
      controller.addStatusListener((status) => callbacks.current.onStatusChange?.(status)),
      controller.addActionListener((action) => callbacks.current.onAction?.(action)),
    ];

    return () => subscriptions.forEach((subscription) => subscription.remove());
  }, [controller, isLive]);

  const handleSizeChange = useCallback((event) => {
    const { width, height: contentHeight } = event.nativeEvent;
    setHeight(contentHeight);
    callbacks.current.onSizeChange?.({ width, height: contentHeight });
  }, []);

  return (
    <NativePlaytimeShelfView
      {...rest}
      style={height === null ? style : [style, { height }]}
      controllerId={controllerId}
      onShelfSizeChange={handleSizeChange}
    />
  );
};

export default PlaytimeShelfView;
