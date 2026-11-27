import { NativeEventEmitter } from 'react-native';
import { useEffect, useRef, useState } from 'react';
import NativePlaytimeShelf from './specs/NativePlaytimeShelf';
import { wrapPlaytimePromise } from './PlaytimeException';

/**
 * Predefined Drop-In Shelf placements. Any other string is sent as a custom placement.
 */
export const PlaytimeShelfPlacement = Object.freeze({
  DEFAULT: 'shelf',
});

export const PlaytimeShelfStatus = Object.freeze({
  IDLE: 'idle',
  LOADING: 'loading',
  READY: 'ready',
  EMPTY: 'empty',
  UNAVAILABLE: 'unavailable',
});

export const PlaytimeShelfEmptyReason = Object.freeze({
  NO_CAMPAIGNS: 'NO_CAMPAIGNS',
  ALL_CAMPAIGNS_SKIPPED: 'ALL_CAMPAIGNS_SKIPPED',
  UNKNOWN: 'UNKNOWN',
});

export const PlaytimeShelfUnavailableReason = Object.freeze({
  NOT_CONFIGURED: 'NOT_CONFIGURED',
  UNSUPPORTED_SDK_VERSION: 'UNSUPPORTED_SDK_VERSION',
  NETWORK: 'NETWORK',
  INVALID_CONFIGURATION: 'INVALID_CONFIGURATION',
  SDK_NOT_INITIALIZED: 'SDK_NOT_INITIALIZED',
  TOS_NOT_ACCEPTED: 'TOS_NOT_ACCEPTED',
  UNKNOWN: 'UNKNOWN',
});

// region Native events
//
// The native layer emits a single device event for every shelf callback. Each payload
// carries the controller `id` and a `kind`:
//   - `status`:   `{ status }` whenever the shelf status changes
//   - `action`:   `{ action: { campaignId, actionName } }` after the SDK performed an action
//   - `released`: the native controller was released outside of JS (e.g. Activity destroyed)

const SHELF_EVENT_NAME = 'onPlaytimeShelfEvent';

const IDLE_STATUS = Object.freeze({ type: PlaytimeShelfStatus.IDLE });

let shelfEventEmitter = null;
let shelfEventSubscription = null;

/** Every live controller, by native id. */
const controllersById = new Map();

/** The latest status per controller id, for events that arrive before `create` resolves. */
const latestStatusById = new Map();

const normalizeStatus = (status) => {
  if (status === null || status === undefined || typeof status !== 'object') {
    return IDLE_STATUS;
  }

  switch (status.type) {
    case PlaytimeShelfStatus.IDLE:
    case PlaytimeShelfStatus.LOADING:
      return Object.freeze({ type: status.type });
    case PlaytimeShelfStatus.READY:
      return Object.freeze({
        type: status.type,
        availableCampaigns: status.availableCampaigns ?? 0,
        installedCampaigns: status.installedCampaigns ?? 0,
      });
    case PlaytimeShelfStatus.EMPTY:
      return Object.freeze({
        type: status.type,
        reason: status.reason ?? PlaytimeShelfEmptyReason.UNKNOWN,
      });
    default:
      return Object.freeze({
        type: PlaytimeShelfStatus.UNAVAILABLE,
        reason: status.reason ?? PlaytimeShelfUnavailableReason.UNKNOWN,
        retryable: status.retryable === true,
        message: status.message ?? null,
      });
  }
};

const handleShelfEvent = (event) => {
  if (!event || typeof event.id !== 'string') {
    return;
  }
  const controller = controllersById.get(event.id);
  if (controller !== undefined) {
    controller._handleEvent(event);
  } else if (event.kind === 'status') {
    latestStatusById.set(event.id, normalizeStatus(event.status));
  }
};

const ensureEventSubscription = () => {
  if (shelfEventSubscription !== null) {
    return;
  }
  if (shelfEventEmitter === null) {
    shelfEventEmitter = new NativeEventEmitter(NativePlaytimeShelf);
  }
  shelfEventSubscription = shelfEventEmitter.addListener(SHELF_EVENT_NAME, handleShelfEvent);
};

// endregion

const normalizeShelfOptions = (options) => {
  const source = options && typeof options === 'object' ? options : {};
  const placement =
    typeof source.placement === 'string' && source.placement.length > 0
      ? source.placement
      : PlaytimeShelfPlacement.DEFAULT;
  return {
    placement,
    requestedVariant: typeof source.requestedVariant === 'string' ? source.requestedVariant : null,
    category: { value: typeof source.category === 'string' ? source.category : 'gaming' },
  };
};

const addToSet = (set, listener) => {
  if (typeof listener !== 'function') {
    throw new TypeError('listener must be a function');
  }
  set.add(listener);
  return { remove: () => set.delete(listener) };
};

const notify = (set, value) => {
  Array.from(set).forEach((listener) => {
    try {
      listener(value);
    } catch (error) {
      console.error('[PlaytimeShelf] listener threw', error);
    }
  });
};

/**
 * Keeps the data lifecycle of one Drop-In Shelf. Obtain one with `createShelfController`
 * and pass it to `<PlaytimeShelfView controller={...} />`.
 */
export class PlaytimeShelfController {
  constructor(id, options, status) {
    this.id = id;
    this.options = options;
    this.status = status;
    this._released = false;
    this._statusListeners = new Set();
    this._actionListeners = new Set();
    this._releaseListeners = new Set();
  }

  get isReleased() {
    return this._released;
  }

  /** Reloads the shelf content, e.g. for pull-to-refresh or to retry a retryable failure. */
  refresh() {
    if (!this._released) {
      NativePlaytimeShelf.refreshShelfController(this.id);
    }
  }

  /** Starts loading the shelf content before a `PlaytimeShelfView` is mounted. */
  prefetch() {
    if (!this._released) {
      NativePlaytimeShelf.prefetchShelfController(this.id);
    }
  }

  /**
   * Releases the native controller and every shelf view bound to it. Every controller
   * must be released before `Playtime.teardown()` can succeed.
   */
  release() {
    if (this._released) {
      return Promise.resolve();
    }
    return wrapPlaytimePromise(NativePlaytimeShelf.releaseShelfController(this.id)).then(() => {
      this._markReleased();
    });
  }

  addStatusListener(listener) {
    return addToSet(this._statusListeners, listener);
  }

  addActionListener(listener) {
    return addToSet(this._actionListeners, listener);
  }

  /** @internal Notified once the controller is released, natively or from JS. */
  _addReleaseListener(listener) {
    return addToSet(this._releaseListeners, listener);
  }

  /** @internal */
  _markReleased() {
    if (this._released) {
      return;
    }
    this._released = true;
    controllersById.delete(this.id);
    latestStatusById.delete(this.id);
    notify(this._releaseListeners, this);
    this._statusListeners.clear();
    this._actionListeners.clear();
    this._releaseListeners.clear();
  }

  /** @internal */
  _handleEvent(event) {
    switch (event.kind) {
      case 'status':
        this.status = normalizeStatus(event.status);
        notify(this._statusListeners, this.status);
        break;
      case 'action':
        if (event.action) {
          notify(this._actionListeners, {
            campaignId: event.action.campaignId ?? null,
            actionName: event.action.actionName,
          });
        }
        break;
      case 'released':
        this._markReleased();
        break;
      default:
        break;
    }
  }
}

/**
 * Creates a new Drop-In Shelf controller. Every call creates an independent controller;
 * release each one when it is no longer needed.
 */
export const createShelfController = (options) => {
  ensureEventSubscription();

  return wrapPlaytimePromise(
    NativePlaytimeShelf.createShelfController(normalizeShelfOptions(options))
  ).then((result) => {
    const id = result.id;
    const status = latestStatusById.get(id) ?? normalizeStatus(result.status);
    latestStatusById.delete(id);
    const controller = new PlaytimeShelfController(id, options ?? {}, status);
    controllersById.set(id, controller);
    return controller;
  });
};

/**
 * React hook that creates a shelf controller for the calling component and tracks its
 * status. The controller is released when the component unmounts.
 *
 * `options` are read when the controller is created.
 */
export const usePlaytimeShelf = (options) => {
  const optionsRef = useRef(options);
  optionsRef.current = options;

  const [attempt, setAttempt] = useState(0);
  const [state, setState] = useState({ controller: null, status: null, error: null });

  useEffect(() => {
    let cancelled = false;
    let owned = null;
    const subscriptions = [];

    createShelfController(optionsRef.current)
      .then((controller) => {
        owned = controller;
        if (cancelled) {
          controller.release().catch(() => {});
          return;
        }
        setState({ controller, status: controller.status, error: null });
        subscriptions.push(
          controller.addStatusListener((status) => {
            setState((previous) =>
              previous.controller === controller ? { ...previous, status } : previous
            );
          }),
          controller._addReleaseListener(() => {
            setState((previous) =>
              previous.controller === controller
                ? { controller: null, status: null, error: null }
                : previous
            );
          })
        );
      })
      .catch((error) => {
        if (!cancelled) {
          setState({ controller: null, status: null, error });
        }
      });

    return () => {
      cancelled = true;
      subscriptions.forEach((subscription) => subscription.remove());
      if (owned !== null) {
        owned.release().catch(() => {});
      }
    };
  }, [attempt]);

  return {
    ...state,
    /** Releases the current controller and creates a new one, e.g. after an error. */
    recreate: () => setAttempt((value) => value + 1),
  };
};

export default {
  createShelfController,
};
