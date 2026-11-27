import type { TurboModule } from 'react-native';
import { TurboModuleRegistry } from 'react-native';
import type { UnsafeObject } from 'react-native/Libraries/Types/CodegenTypes';

export interface Spec extends TurboModule {
  createShelfController(options: UnsafeObject): Promise<UnsafeObject>;
  refreshShelfController(controllerId: string): void;
  prefetchShelfController(controllerId: string): void;
  releaseShelfController(controllerId: string): Promise<void>;
  addListener(eventName: string): void;
  removeListeners(count: number): void;
}

export default TurboModuleRegistry.getEnforcing<Spec>('PlaytimeShelf');
