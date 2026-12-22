import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode, type ButtonHTMLAttributes, type InputHTMLAttributes } from "react";
import { AlertTriangle, CheckCircle2, CircleDashed, Info, Loader2, X, XCircle, MinusCircle, Download, Database } from "lucide-react";

export const cx = (...c: (string | false | null | undefined)[]) => c.filter(Boolean).join(" ");

// ---- Layout ---------------------------------------------------------------------------------------
export function PageHeader({ title, description, actions, eyebrow }: { title: string; description?: ReactNode; actions?: ReactNode; eyebrow?: string }) {
  return (
    <div className="mb-6 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between animate-in">
      <div className="min-w-0">
        {eyebrow && <div className="mb-1 text-xs font-semibold uppercase tracking-[.14em] text-coral">{eyebrow}</div>}
        <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
        {description && <p className="mt-1 max-w-3xl text-sm text-muted">{description}</p>}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
    </div>
  );
}

export function Card({ title, description, actions, children, className, padded = true }: { title?: ReactNode; description?: ReactNode; actions?: ReactNode; children?: ReactNode; className?: string; padded?: boolean }) {
  return (
    <section className={cx("rounded-2xl border border-line bg-surface shadow-[0_1px_0_rgba(255,255,255,.02)_inset] animate-in", className)}>
      {(title || actions) && (
        <header className="flex items-start justify-between gap-3 border-b border-line px-5 py-4">
          <div className="min-w-0">
            {title && <h2 className="text-sm font-semibold">{title}</h2>}
            {description && <p className="mt-0.5 text-xs text-muted">{description}</p>}
          </div>
          {actions && <div className="flex shrink-0 items-center gap-2">{actions}</div>}
        </header>
      )}
      <div className={padded ? "p-5" : ""}>{children}</div>
    </section>
  );
}

export function Stat({ label, value, hint, icon, tone }: { label: string; value: ReactNode; hint?: ReactNode; icon?: ReactNode; tone?: "accent" }) {
  return (
    <div className="relative overflow-hidden rounded-2xl border border-line bg-surface p-5 animate-in">
      {tone === "accent" && <div className="grad pointer-events-none absolute -right-10 -top-10 h-28 w-28 rounded-full opacity-20 blur-2xl" />}
      <div className="flex items-center justify-between text-xs font-medium text-muted">{label}{icon}</div>
      <div className="num mt-2 text-2xl font-semibold tracking-tight">{value}</div>
      {hint && <div className="mt-1 text-xs text-muted">{hint}</div>}
    </div>
  );
}

// ---- Controls ---------------------------------------------------------------------------------------
type BtnProps = ButtonHTMLAttributes<HTMLButtonElement> & { variant?: "primary" | "secondary" | "ghost" | "danger"; size?: "sm" | "md"; loading?: boolean; icon?: ReactNode };
export function Button({ variant = "secondary", size = "md", loading, icon, className, children, disabled, ...p }: BtnProps) {
  const v = {
    primary: "grad text-white shadow-lg shadow-coral/20 hover:brightness-110",
    secondary: "border border-line bg-raised text-ink hover:bg-line/60",
    ghost: "text-muted hover:bg-raised hover:text-ink",
    danger: "border border-red-500/40 bg-red-500/10 text-red-500 hover:bg-red-500/20 dark:text-red-300",
  }[variant];
  return (
    <button {...p} disabled={disabled || loading} className={cx("focus-ring inline-flex items-center justify-center gap-2 rounded-xl font-medium transition disabled:cursor-not-allowed disabled:opacity-50", size === "sm" ? "h-8 px-3 text-xs" : "h-10 px-4 text-sm", v, className)}>
      {loading ? <Loader2 className="h-4 w-4 animate-spin" /> : icon}
      {children}
    </button>
  );
}

export function Field({ label, hint, error, children, className }: { label: string; hint?: ReactNode; error?: string | null; children: ReactNode; className?: string }) {
  return (
    <label className={cx("block", className)}>
      <span className="mb-1.5 block text-xs font-medium text-muted">{label}</span>
      {children}
      {error ? <span className="mt-1 block text-xs text-red-500">{error}</span> : hint ? <span className="mt-1 block text-xs text-muted">{hint}</span> : null}
    </label>
  );
}

export function Input({ className, ...p }: InputHTMLAttributes<HTMLInputElement>) {
  return <input {...p} className={cx("focus-ring h-10 w-full rounded-xl border border-line bg-bg px-3 text-sm placeholder:text-muted/70 disabled:opacity-60", className)} />;
}

export function Select({ value, onChange, options, className, disabled }: { value: string; onChange: (v: string) => void; options: { value: string; label: string }[]; className?: string; disabled?: boolean }) {
  return (
    <select disabled={disabled} value={value} onChange={(e) => onChange(e.target.value)} className={cx("focus-ring h-10 rounded-xl border border-line bg-bg px-3 text-sm disabled:opacity-60", className)}>
      {options.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
    </select>
  );
}

export function Switch({ checked, onChange, disabled, label }: { checked: boolean; onChange: (v: boolean) => void; disabled?: boolean; label?: string }) {
  return (
    <button type="button" role="switch" aria-checked={checked} aria-label={label} disabled={disabled} onClick={() => onChange(!checked)}
      className={cx("focus-ring relative inline-flex h-6 w-11 shrink-0 items-center rounded-full transition disabled:cursor-not-allowed disabled:opacity-50", checked ? "grad" : "bg-line")}>
      <span className={cx("inline-block h-5 w-5 rounded-full bg-white shadow transition", checked ? "translate-x-5" : "translate-x-0.5")} />
    </button>
  );
}

export function Tabs({ tabs, value, onChange }: { tabs: { id: string; label: string }[]; value: string; onChange: (id: string) => void }) {
  return (
    <div className="mb-5 flex gap-1 overflow-x-auto rounded-xl border border-line bg-surface p-1" role="tablist">
      {tabs.map((t) => (
        <button key={t.id} role="tab" aria-selected={value === t.id} onClick={() => onChange(t.id)}
          className={cx("focus-ring whitespace-nowrap rounded-lg px-3 py-1.5 text-sm transition", value === t.id ? "bg-raised font-medium text-ink shadow-sm" : "text-muted hover:text-ink")}>{t.label}</button>
      ))}
    </div>
  );
}

// ---- Status --------------------------------------------------------------------------------------------
const STATUS: Record<string, { cls: string; icon: ReactNode; label: string }> = {
  ok: { cls: "bg-emerald-500/10 text-emerald-600 dark:text-emerald-300 border-emerald-500/30", icon: <CheckCircle2 className="h-3.5 w-3.5" />, label: "Working" },
  error: { cls: "bg-red-500/10 text-red-600 dark:text-red-300 border-red-500/30", icon: <XCircle className="h-3.5 w-3.5" />, label: "Error" },
  warning: { cls: "bg-amber-500/10 text-amber-600 dark:text-amber-300 border-amber-500/30", icon: <AlertTriangle className="h-3.5 w-3.5" />, label: "Needs attention" },
  pending: { cls: "bg-amber-500/10 text-amber-600 dark:text-amber-300 border-amber-500/30", icon: <CircleDashed className="h-3.5 w-3.5" />, label: "Pending" },
  not_configured: { cls: "bg-raised text-muted border-line", icon: <CircleDashed className="h-3.5 w-3.5" />, label: "Not configured" },
  not_checked: { cls: "bg-raised text-muted border-line", icon: <CircleDashed className="h-3.5 w-3.5" />, label: "Not checked" },
  unknown: { cls: "bg-raised text-muted border-line", icon: <CircleDashed className="h-3.5 w-3.5" />, label: "Unknown" },
  not_present: { cls: "bg-raised text-muted border-line", icon: <MinusCircle className="h-3.5 w-3.5" />, label: "Not present" },
  disabled: { cls: "bg-raised text-muted border-line", icon: <MinusCircle className="h-3.5 w-3.5" />, label: "Disabled" },
  delivered: { cls: "bg-emerald-500/10 text-emerald-600 dark:text-emerald-300 border-emerald-500/30", icon: <CheckCircle2 className="h-3.5 w-3.5" />, label: "Delivered" },
  failed: { cls: "bg-red-500/10 text-red-600 dark:text-red-300 border-red-500/30", icon: <XCircle className="h-3.5 w-3.5" />, label: "Failed" },
  cancelled: { cls: "bg-raised text-muted border-line", icon: <MinusCircle className="h-3.5 w-3.5" />, label: "Cancelled" },
  draft: { cls: "bg-raised text-muted border-line", icon: <CircleDashed className="h-3.5 w-3.5" />, label: "Draft" },
  published: { cls: "bg-emerald-500/10 text-emerald-600 dark:text-emerald-300 border-emerald-500/30", icon: <CheckCircle2 className="h-3.5 w-3.5" />, label: "Published" },
  active: { cls: "bg-emerald-500/10 text-emerald-600 dark:text-emerald-300 border-emerald-500/30", icon: <CheckCircle2 className="h-3.5 w-3.5" />, label: "Active" },
};
export function StatusPill({ status, label }: { status: string; label?: string }) {
  const s = STATUS[status] || STATUS.unknown;
  return <span className={cx("inline-flex items-center gap-1 whitespace-nowrap rounded-full border px-2 py-0.5 text-xs font-medium", s.cls)}>{s.icon}{label ?? s.label}</span>;
}

export function Badge({ children, tone = "neutral" }: { children: ReactNode; tone?: "neutral" | "accent" | "warn" }) {
  return <span className={cx("inline-flex items-center rounded-md px-1.5 py-0.5 text-[11px] font-medium", tone === "accent" ? "bg-coral/15 text-coral" : tone === "warn" ? "bg-amber-500/15 text-amber-600 dark:text-amber-300" : "bg-raised text-muted")}>{children}</span>;
}

export function Notice({ tone = "info", title, children }: { tone?: "info" | "warn" | "error" | "ok"; title?: string; children: ReactNode }) {
  const t = { info: ["border-sky-500/30 bg-sky-500/5", <Info key="i" className="h-4 w-4 text-sky-500" />], warn: ["border-amber-500/30 bg-amber-500/5", <AlertTriangle key="w" className="h-4 w-4 text-amber-500" />], error: ["border-red-500/30 bg-red-500/5", <XCircle key="e" className="h-4 w-4 text-red-500" />], ok: ["border-emerald-500/30 bg-emerald-500/5", <CheckCircle2 key="o" className="h-4 w-4 text-emerald-500" />] }[tone];
  return (
    <div className={cx("flex gap-3 rounded-xl border p-4 text-sm", t[0] as string)}>
      <div className="mt-0.5 shrink-0">{t[1]}</div>
      <div className="min-w-0">{title && <div className="mb-0.5 font-medium">{title}</div>}<div className="text-muted">{children}</div></div>
    </div>
  );
}

export function SourceNote({ children }: { children: ReactNode }) {
  return <p className="mt-3 flex items-start gap-1.5 text-[11px] text-muted"><Database className="mt-px h-3 w-3 shrink-0" />{children}</p>;
}

export function Skeleton({ className }: { className?: string }) {
  return <div className={cx("relative overflow-hidden rounded-lg bg-raised", className)}><div className="absolute inset-0 -translate-x-full animate-[shimmer_1.4s_infinite] bg-gradient-to-r from-transparent via-white/5 to-transparent" /></div>;
}

export function LoadingBlock({ rows = 3 }: { rows?: number }) {
  return <div className="space-y-3">{Array.from({ length: rows }).map((_, i) => <Skeleton key={i} className="h-10 w-full" />)}</div>;
}

export function Empty({ icon, title, children, action }: { icon?: ReactNode; title: string; children?: ReactNode; action?: ReactNode }) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-12 text-center">
      <div className="mb-3 grid h-12 w-12 place-items-center rounded-2xl bg-raised text-muted">{icon ?? <CircleDashed className="h-5 w-5" />}</div>
      <div className="text-sm font-medium">{title}</div>
      {children && <div className="mt-1 max-w-md text-xs text-muted">{children}</div>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}

export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return <Empty icon={<XCircle className="h-5 w-5 text-red-500" />} title="Could not load this" action={onRetry && <Button size="sm" onClick={onRetry}>Try again</Button>}>{message}</Empty>;
}

export function Table({ head, children, empty }: { head: ReactNode[]; children: ReactNode; empty?: ReactNode }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-left text-sm">
        <thead><tr className="border-b border-line text-xs text-muted">{head.map((h, i) => <th key={i} className="whitespace-nowrap px-4 py-2.5 font-medium">{h}</th>)}</tr></thead>
        <tbody className="divide-y divide-line">{children}</tbody>
      </table>
      {empty}
    </div>
  );
}
export const Td = ({ children, className }: { children?: ReactNode; className?: string }) => <td className={cx("px-4 py-2.5 align-middle", className)}>{children}</td>;

export function KV({ items }: { items: [string, ReactNode][] }) {
  return <dl className="grid gap-x-6 gap-y-3 sm:grid-cols-2">{items.map(([k, v]) => <div key={k} className="min-w-0"><dt className="text-xs text-muted">{k}</dt><dd className="mt-0.5 break-words text-sm">{v}</dd></div>)}</dl>;
}

export function Mono({ children, copy }: { children: string; copy?: boolean }) {
  const toast = useToast();
  return (
    <span className="inline-flex max-w-full items-center gap-1.5 rounded-md bg-raised px-1.5 py-0.5 font-mono text-xs">
      <span className="truncate">{children}</span>
      {copy && <button className="text-muted hover:text-ink" onClick={() => { navigator.clipboard.writeText(children); toast.ok("Copied"); }} aria-label="Copy">⧉</button>}
    </span>
  );
}

export function CsvButton({ href }: { href: string }) {
  return <a href={href} className="focus-ring inline-flex h-10 items-center gap-2 rounded-xl border border-line bg-raised px-4 text-sm font-medium hover:bg-line/60"><Download className="h-4 w-4" />CSV</a>;
}

// ---- Dialog -----------------------------------------------------------------------------------------------
export function Dialog({ open, onClose, title, children, footer, wide }: { open: boolean; onClose: () => void; title: string; children: ReactNode; footer?: ReactNode; wide?: boolean }) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    ref.current?.querySelector<HTMLElement>("input,button,select,textarea")?.focus();
    return () => window.removeEventListener("keydown", onKey);
  }, [open, onClose]);
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 grid place-items-center bg-black/60 p-4 backdrop-blur-sm" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div ref={ref} role="dialog" aria-modal="true" aria-label={title} className={cx("w-full animate-in rounded-2xl border border-line bg-surface shadow-2xl", wide ? "max-w-3xl" : "max-w-md")}>
        <div className="flex items-center justify-between border-b border-line px-5 py-4"><h3 className="font-semibold">{title}</h3><button onClick={onClose} className="text-muted hover:text-ink" aria-label="Close"><X className="h-4 w-4" /></button></div>
        <div className="max-h-[70vh] overflow-y-auto px-5 py-4 text-sm">{children}</div>
        {footer && <div className="flex justify-end gap-2 border-t border-line px-5 py-3">{footer}</div>}
      </div>
    </div>
  );
}

type ConfirmOpts = { title: string; body: ReactNode; confirm?: string; danger?: boolean; typeToConfirm?: string };
const ConfirmCtx = createContext<(o: ConfirmOpts) => Promise<boolean>>(async () => false);
export const useConfirm = () => useContext(ConfirmCtx);

export function ConfirmProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<(ConfirmOpts & { resolve: (v: boolean) => void }) | null>(null);
  const [typed, setTyped] = useState("");
  const ask = useCallback((o: ConfirmOpts) => new Promise<boolean>((resolve) => { setTyped(""); setState({ ...o, resolve }); }), []);
  const close = (v: boolean) => { state?.resolve(v); setState(null); };
  return (
    <ConfirmCtx.Provider value={ask}>
      {children}
      <Dialog open={!!state} onClose={() => close(false)} title={state?.title || ""} footer={<>
        <Button variant="ghost" onClick={() => close(false)}>Cancel</Button>
        <Button variant={state?.danger ? "danger" : "primary"} disabled={!!state?.typeToConfirm && typed !== state.typeToConfirm} onClick={() => close(true)}>{state?.confirm || "Confirm"}</Button>
      </>}>
        <div className="space-y-3 text-muted">{state?.body}</div>
        {state?.typeToConfirm && <div className="mt-4"><Field label={`Type ${state.typeToConfirm} to confirm`}><Input value={typed} onChange={(e) => setTyped(e.target.value)} /></Field></div>}
      </Dialog>
    </ConfirmCtx.Provider>
  );
}

// ---- Toasts ---------------------------------------------------------------------------------------------
type Toast = { id: number; tone: "ok" | "error" | "info"; text: string };
const ToastCtx = createContext<{ ok: (t: string) => void; error: (t: string) => void; info: (t: string) => void }>({ ok() {}, error() {}, info() {} });
export const useToast = () => useContext(ToastCtx);
export function ToastProvider({ children }: { children: ReactNode }) {
  const [list, setList] = useState<Toast[]>([]);
  const push = useCallback((tone: Toast["tone"], text: string) => {
    const id = Date.now() + Math.random();
    setList((l) => [...l.slice(-3), { id, tone, text }]);
    setTimeout(() => setList((l) => l.filter((t) => t.id !== id)), tone === "error" ? 8000 : 4000);
  }, []);
  const value = { ok: (t: string) => push("ok", t), error: (t: string) => push("error", t), info: (t: string) => push("info", t) };
  return (
    <ToastCtx.Provider value={value}>
      {children}
      <div className="pointer-events-none fixed bottom-4 right-4 z-[60] flex w-[min(380px,calc(100vw-2rem))] flex-col gap-2" aria-live="polite">
        {list.map((t) => (
          <div key={t.id} className="pointer-events-auto flex animate-in items-start gap-2 rounded-xl border border-line bg-surface p-3 text-sm shadow-xl">
            {t.tone === "ok" ? <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" /> : t.tone === "error" ? <XCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-500" /> : <Info className="mt-0.5 h-4 w-4 shrink-0 text-sky-500" />}
            <span className="min-w-0 flex-1">{t.text}</span>
            <button onClick={() => setList((l) => l.filter((x) => x.id !== t.id))} className="text-muted hover:text-ink" aria-label="Dismiss"><X className="h-3.5 w-3.5" /></button>
          </div>
        ))}
      </div>
    </ToastCtx.Provider>
  );
}
