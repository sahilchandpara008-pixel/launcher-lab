import { useCallback, useEffect, useRef, useState } from "react";
import { api, errorText } from "./api";

/** Loads data. Keeps the last good data when a refresh fails, and records when it last succeeded. */
export function useApi<T = any>(path: string | null, deps: unknown[] = []) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(!!path);
  const [lastOk, setLastOk] = useState<number | null>(null);
  const seq = useRef(0);
  const load = useCallback(async () => {
    if (!path) { setLoading(false); return; }
    const n = ++seq.current;
    setLoading(true);
    try {
      const d = await api.get<T>(path);
      if (n === seq.current) { setData(d); setError(null); setLastOk(Date.now()); }
    } catch (e) {
      if (n === seq.current) setError(errorText(e));
    } finally {
      if (n === seq.current) setLoading(false);
    }
  }, [path]);
  useEffect(() => { load(); }, [load, ...deps]);
  return { data, error, loading, reload: load, setData, lastOk };
}

/** Polls only while the tab is visible. */
export function useVisiblePoll(fn: () => void, seconds: number, enabled = true) {
  useEffect(() => {
    if (!enabled) return;
    let timer: number | undefined;
    const tick = () => { if (document.visibilityState === "visible") fn(); };
    const start = () => { stop(); timer = window.setInterval(tick, seconds * 1000); };
    const stop = () => { if (timer) window.clearInterval(timer); };
    const onVis = () => { if (document.visibilityState === "visible") { fn(); start(); } else stop(); };
    start();
    document.addEventListener("visibilitychange", onVis);
    return () => { stop(); document.removeEventListener("visibilitychange", onVis); };
  }, [fn, seconds, enabled]);
}

/** Remembers a small UI choice (like the last Ads tab) on this device. */
export function useRemembered<T extends string>(key: string, initial: T, allowed: readonly T[]) {
  const [v, setV] = useState<T>(() => {
    try { const s = localStorage.getItem(key) as T | null; return s && allowed.includes(s) ? s : initial; } catch { return initial; }
  });
  const set = useCallback((n: T) => { setV(n); try { localStorage.setItem(key, n); } catch { /* storage may be blocked */ } }, [key]);
  return [v, set] as const;
}
