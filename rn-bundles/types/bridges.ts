/**
 * Type declarations for the three native bridges exposed to RN bundles.
 *
 * Native side:
 *   - lib/rn-bridge/.../NetworkRequestBridge.kt       (NetworkBridge)
 *   - lib/rn-bridge/.../NativeCallbackBridge.kt       (NativeCallback)
 *   - lib/rn-bridge/.../TickBridge.kt                 (TickBridge)
 *
 * In production these are Turbo Modules. For the demo, we type the contracts
 * here and import this module from each bundle. Phase 12 wires the actual
 * NativeModules registration; until then, bundles may use these types against
 * a Metro-injected mock.
 */

export type Priority = 'CRITICAL' | 'HIGH' | 'NORMAL' | 'LOW';

export interface NetworkRequestParams {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  path: string;
  query?: Record<string, string | number | boolean | undefined>;
  body?: unknown;
  priority?: Priority;
}

export interface NetworkResponse<T = unknown> {
  status: number;
  body: T;
}

export interface NetworkBridge {
  request<T = unknown>(params: NetworkRequestParams): Promise<NetworkResponse<T>>;
}

/**
 * Native callback bridge — JS emits an event string keyed to the screen name;
 * native side has registered a listener for that screen and dispatches it.
 *
 * The event payload is a JSON-serialized object whose `action` field names
 * the action; the rest of the fields are action-specific. Examples:
 *   { action: 'confirm' }
 *   { action: 'cancel' }
 *   { action: 'addToCart', productId: 'p5', quantity: 1 }
 *   { action: 'checkout', merchantId: 'm-shop', cartId: 'c-uuid' }
 *   { action: 'trade', symbol: 'ARCH', side: 'BUY', quantity: 10 }
 */
export interface NativeCallback {
  emit(screenName: string, event: string): void;
}

export interface StockTick {
  symbol: string;
  price: number;
  timestamp: number;
}

/**
 * Tick bridge — `register(screenName, listener)` returns an unsubscribe
 * function. The listener receives a JSON-serialized array of [StockTick]
 * snapshots, one per known symbol, batched at the native bridge's interval
 * (default 200ms). Use `JSON.parse` on the payload.
 */
export interface TickBridge {
  register(screenName: string, listener: (jsonPayload: string) => void): () => void;
}

declare global {
  // Bound by the native React Native instance; available to every bundle.
  // eslint-disable-next-line no-var
  var NetworkBridge: NetworkBridge;
  // eslint-disable-next-line no-var
  var NativeCallback: NativeCallback;
  // eslint-disable-next-line no-var
  var TickBridge: TickBridge;
}

/**
 * Convenience: emit a structured action payload. The native side's
 * NativeCallbackBridge listener parses the event string as JSON.
 */
export function emitAction(screenName: string, payload: Record<string, unknown>): void {
  globalThis.NativeCallback.emit(screenName, JSON.stringify(payload));
}

/** Format an integer cents amount as `$X.XX`. */
export function formatCents(cents: number | undefined): string {
  if (cents == null) return '—';
  return `$${(cents / 100).toFixed(2)}`;
}
