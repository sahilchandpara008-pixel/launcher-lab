import { useCallback, useEffect, useRef, useState } from "react";
import { api, errorText } from "./api";

export function useApi<T = any>(path: string | null, deps: unknown[] = []) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(!!path);
  const seq = useRef(0);
  const load = useCallback(async () => {
    if (!path) return;
    const n = ++seq.current;
    setLoading(true);
    try {
      const d = await api.get<T>(path);
      if (n === seq.current) { setData(d); setError(null); }
    } catch (e) {
      if (n === seq.current) setError(errorText(e));
    } finally {
      if (n === seq.current) setLoading(false);
    }
  }, [path]);
  useEffect(() => { load(); }, [load, ...deps]);
  return { data, error, loading, reload: load, setData };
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
