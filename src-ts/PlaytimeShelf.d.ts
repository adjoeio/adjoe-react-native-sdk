import type * as React from 'react';
import type { ViewProps } from 'react-native';
import { AppCategory } from './Playtime';

/**
 * The placement of a Drop-In Shelf. Use one of the predefined placements or any other
 * string for a custom placement.
 */
export type PlaytimeShelfPlacement = string;

/**
 * The predefined Drop-In Shelf placements.
 */
export const PlaytimeShelfPlacement: {
    /**
     * The default shelf placement.
     */
    readonly DEFAULT: 'shelf';
};

/**
 * Options used to create the Drop-In Shelf controller.
 *
 * **Experimental:** the Drop-In Shelf API may change or be removed in minor releases.
 */
export interface PlaytimeShelfOptions {
    /**
     * The placement of the shelf.
     *
     * @defaultValue PlaytimeShelfPlacement.DEFAULT
     */
    placement?: PlaytimeShelfPlacement | null;

    /**
     * An optional shelf variant to request from the backend.
     *
     * @defaultValue null
     */
    requestedVariant?: string | null;

    /**
     * The app category filter.
     *
     * @defaultValue AppCategory.GAMING
     */
    category?: AppCategory | null;
}

/**
 * Why a shelf has no content.
 */
export type PlaytimeShelfEmptyReason = 'NO_CAMPAIGNS' | 'ALL_CAMPAIGNS_SKIPPED' | 'UNKNOWN';

export const PlaytimeShelfEmptyReason: {
    readonly NO_CAMPAIGNS: 'NO_CAMPAIGNS';
    readonly ALL_CAMPAIGNS_SKIPPED: 'ALL_CAMPAIGNS_SKIPPED';
    readonly UNKNOWN: 'UNKNOWN';
};

/**
 * Why a shelf cannot be shown.
 */
export type PlaytimeShelfUnavailableReason =
    | 'NOT_CONFIGURED'
    | 'UNSUPPORTED_SDK_VERSION'
    | 'NETWORK'
    | 'INVALID_CONFIGURATION'
    | 'SDK_NOT_INITIALIZED'
    | 'TOS_NOT_ACCEPTED'
    | 'UNKNOWN';

export const PlaytimeShelfUnavailableReason: {
    readonly NOT_CONFIGURED: 'NOT_CONFIGURED';
    readonly UNSUPPORTED_SDK_VERSION: 'UNSUPPORTED_SDK_VERSION';
    readonly NETWORK: 'NETWORK';
    readonly INVALID_CONFIGURATION: 'INVALID_CONFIGURATION';
    readonly SDK_NOT_INITIALIZED: 'SDK_NOT_INITIALIZED';
    readonly TOS_NOT_ACCEPTED: 'TOS_NOT_ACCEPTED';
    readonly UNKNOWN: 'UNKNOWN';
};

/**
 * The status of the Drop-In Shelf.
 *
 * On Android `installedCampaigns` is currently always `0`.
 */
export type PlaytimeShelfStatus =
    | { readonly type: 'idle' }
    | { readonly type: 'loading' }
    | {
          readonly type: 'ready';
          readonly availableCampaigns: number;
          readonly installedCampaigns: number;
      }
    | { readonly type: 'empty'; readonly reason: PlaytimeShelfEmptyReason }
    | {
          readonly type: 'unavailable';
          readonly reason: PlaytimeShelfUnavailableReason;
          /** Whether `refresh()` may succeed. */
          readonly retryable: boolean;
          readonly message: string | null;
      };

/**
 * The values of `PlaytimeShelfStatus.type`.
 */
export const PlaytimeShelfStatus: {
    readonly IDLE: 'idle';
    readonly LOADING: 'loading';
    readonly READY: 'ready';
    readonly EMPTY: 'empty';
    readonly UNAVAILABLE: 'unavailable';
};

/**
 * An action the SDK performed after a shelf interaction.
 */
export interface PlaytimeShelfActionContext {
    readonly campaignId: string | null;
    /** The performed action, e.g. `OpenInStoreInline` or `DetailsDeeplink`. */
    readonly actionName: string;
}

export interface PlaytimeShelfSize {
    /** Width in density-independent pixels. */
    readonly width: number;
    /** Height in density-independent pixels. */
    readonly height: number;
}

export interface PlaytimeShelfSubscription {
    remove(): void;
}

/**
 * Owns the Drop-In Shelf data lifecycle. Obtain it with `createShelfController` and
 * render it with `PlaytimeShelfView`.
 *
 * **Experimental:** the Drop-In Shelf API may change or be removed in minor releases.
 */
export class PlaytimeShelfController {
    private constructor();

    /** The native identifier of the controller. */
    readonly id: string;

    /** The options the controller was created with. */
    readonly options: PlaytimeShelfOptions;

    /** The latest known status. */
    readonly status: PlaytimeShelfStatus;

    /** Whether the controller has been released. A released controller does nothing. */
    readonly isReleased: boolean;

    /** Reloads the shelf content, e.g. for pull-to-refresh or to retry a retryable failure. */
    refresh(): void;

    /** Starts loading the shelf content before a `PlaytimeShelfView` is mounted. */
    prefetch(): void;

    /**
     * Releases the controller and every shelf view bound to it. `Playtime.teardown()`
     * fails while any controller is alive.
     */
    release(): Promise<void>;

    /** Called whenever the status changes. */
    addStatusListener(listener: (status: PlaytimeShelfStatus) => void): PlaytimeShelfSubscription;

    /** Called after the SDK performed an action for a shelf interaction. */
    addActionListener(listener: (action: PlaytimeShelfActionContext) => void): PlaytimeShelfSubscription;
}

/**
 * Creates a new Drop-In Shelf controller. The SDK must be initialized and the terms of
 * service must be accepted.
 *
 * Every call creates an independent controller, so an app can show several shelves, e.g.
 * with different placements. Release each controller when it is no longer needed.
 *
 * **Experimental:** the Drop-In Shelf API may change or be removed in minor releases.
 *
 * Supported on Android, iOS and wrappers.
 * @param options Options for the shelf.
 */
export function createShelfController(options?: PlaytimeShelfOptions): Promise<PlaytimeShelfController>;

export interface UsePlaytimeShelfResult {
    /** The controller, once created. */
    controller: PlaytimeShelfController | null;
    /** The latest status, once the controller is created. */
    status: PlaytimeShelfStatus | null;
    /** The creation error, if any. */
    error: unknown;
    /** Releases the current controller and creates a new one, e.g. after an error. */
    recreate(): void;
}

/**
 * React hook that creates a shelf controller for the calling component and tracks its
 * status. The controller is released when the component unmounts. Use
 * `createShelfController` directly for a controller that must outlive the component.
 *
 * @param options Options for the shelf. Read when the controller is created.
 */
export function usePlaytimeShelf(options?: PlaytimeShelfOptions): UsePlaytimeShelfResult;

export interface PlaytimeShelfViewProps extends ViewProps {
    /** The controller whose shelf is rendered. Nothing is rendered while it is null or released. */
    controller: PlaytimeShelfController | null | undefined;

    /** Called whenever the shelf status changes. */
    onStatusChange?: (status: PlaytimeShelfStatus) => void;

    /** Called after the SDK performed an action for a shelf interaction. */
    onAction?: (action: PlaytimeShelfActionContext) => void;

    /** Called when the shelf content size changes. The height is applied automatically. */
    onSizeChange?: (size: PlaytimeShelfSize) => void;
}

/**
 * Renders the Drop-In Shelf of a `PlaytimeShelfController`. The view sizes its height to
 * the shelf content. Render a single `PlaytimeShelfView` per controller at a time.
 *
 * **Experimental:** the Drop-In Shelf API may change or be removed in minor releases.
 */
export const PlaytimeShelfView: React.FC<PlaytimeShelfViewProps>;
