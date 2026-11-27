import type { HostComponent, ViewProps } from 'react-native';
import codegenNativeComponent from 'react-native/Libraries/Utilities/codegenNativeComponent';
import type { DirectEventHandler, Double } from 'react-native/Libraries/Types/CodegenTypes';

export type ShelfSizeChangeEvent = Readonly<{
  width: Double;
  height: Double;
}>;

export interface NativeProps extends ViewProps {
  controllerId?: string;
  onShelfSizeChange?: DirectEventHandler<ShelfSizeChangeEvent>;
}

export default codegenNativeComponent<NativeProps>('PlaytimeShelfView') as HostComponent<NativeProps>;
