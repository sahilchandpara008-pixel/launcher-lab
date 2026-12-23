import { Children, cloneElement, createContext, isValidElement, useCallback, useContext, useEffect, useRef, useState, type ReactNode, type ButtonHTMLAttributes, type InputHTMLAttributes, type ReactElement } from "react";
import { Link } from "react-router-dom";
import { AlertTriangle, CheckCircle2, ExternalLink, ChevronDown, ChevronLeft, ChevronRight, CircleDashed, Info, Loader2, X, XCircle, MinusCircle, Download, Database, HelpCircle } from "lucide-react";

export const cx = (...c: (string | false | null | undefined)[]) => c.filter(Boolean).join(" ");

// ---- Layout ---------------------------------------------------------------------------------------
export function PageHeader({ title, description, actions, eyebrow, back }: { title: string; description?: ReactNode; actions?: ReactNode; eyebrow?: string; back?: { to: string; label: string } }) {
  return (
    <div className="mb-6">
      {back && <BackLink to={back.to} label={back.label} />}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div className="min-w-0">
          {eyebrow && !back && <div className="mb-1 text-xs font-medium text-muted">{eyebrow}</div>}
          <h1 className="text-2xl font-semibold tracking-tight">{title}</h1>
          {description && <p className="mt-1 max-w-2xl text-sm text-muted">{description}</p>}
        </div>
        {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
      </div>
    </div>
  );
}

export function BackLink({ to, label }: { to: string; label: string }) {
  return <Link to={to} className="focus-ring -ml-2 mb-2 inline-flex min-h-[44px] items-center gap-1 rounded-lg px-2 text-sm text-muted hover:text-ink"><ChevronLeft className="h-5 w-5" />{label}</Link>;
}

export function Card({ title, description, actions, children, className, padded = true }: { title?: ReactNode; description?: ReactNode; actions?: ReactNode; children?: ReactNode; className?: string; padded?: boolean }) {
  return (
    <section className={cx("rounded-2xl border border-line bg-surface", className)}>
      {(title || actions) && (
        <header className="flex items-start justify-between gap-3 px-4 pb-1 pt-4 sm:px-5">
          <div className="min-w-0">
            {title && <h2 className="text-base font-semibold">{title}</h2>}
            {description && <p className="mt-0.5 text-xs text-muted">{description}</p>}
          </div>
          {actions && <div className="flex shrink-0 items-center gap-2">{actions}</div>}
        </header>
      )}
      <div className={padded ? "p-4 sm:p-5" : ""}>{children}</div>
    </section>
  );
}

export function Stat({ label, value, hint, icon }: { label: string; value: ReactNode; hint?: ReactNode; icon?: ReactNode; tone?: "accent" }) {
  return (
    <div className="rounded-2xl border border-line bg-surface p-4">
      <div className="flex items-center justify-between text-xs text-muted">{label}{icon}</div>
      <div className="num mt-1 text-2xl font-semibold tracking-tight">{value}</div>
      {hint && <div className="mt-1 text-xs text-muted">{hint}</div>}
    </div>
  );
}

/** A tappable row with a chevron, used for drill-down lists. */
export function ListRow({ to, href, onClick, title, detail, status, icon, trailing }: { to?: string; href?: string; onClick?: () => void; title: ReactNode; detail?: ReactNode; status?: ReactNode; icon?: ReactNode; trailing?: ReactNode }) {
  const inner = (
    <>
      {icon && <span className="grid h-10 w-10 shrink-0 place-items-center rounded-xl bg-raised text-muted [&_svg]:h-5 [&_svg]:w-5">{icon}</span>}
      <span className="min-w-0 flex-1">
        <span className="flex flex-wrap items-center gap-x-2 gap-y-1"><span className="font-medium">{title}</span>{status}</span>
        {detail && <span className="mt-0.5 block text-xs text-muted">{detail}</span>}
      </span>
      {trailing ?? (href ? <ExternalLink className="h-5 w-5 shrink-0 text-muted" /> : (to || onClick) && <ChevronRight className="h-5 w-5 shrink-0 text-muted" />)}
    </>
  );
  const cls = "focus-ring flex min-h-[56px] w-full items-center gap-3 px-4 py-3 text-left transition-colors hover:bg-raised/60 sm:px-5";
  if (to) return <Link to={to} className={cls}>{inner}</Link>;
  if (href) return <a href={href} target="_blank" rel="noreferrer noopener" className={cls}>{inner}</a>;
  if (onClick) return <button type="button" onClick={onClick} className={cls}>{inner}</button>;
  return <div className={cls.replace("hover:bg-raised/60", "")}>{inner}</div>;
}

export function List({ children, className }: { children: ReactNode; className?: string }) {
  return <div className={cx("divide-y divide-line overflow-hidden rounded-2xl border border-line bg-surface", className)}>{children}</div>;
}

export function Disclosure({ title, children, defaultOpen = false, id }: { title: ReactNode; children: ReactNode; defaultOpen?: boolean; id?: string }) {
  const [open, setOpen] = useState(defaultOpen);
  useEffect(() => setOpen(defaultOpen), [defaultOpen]);
  return (
    <div id={id} className="rounded-2xl border border-line bg-surface">
      <button type="button" aria-expanded={open} onClick={() => setOpen((o) => !o)} className="focus-ring flex min-h-[52px] w-full items-center justify-between gap-3 rounded-2xl px-4 py-3 text-left font-medium sm:px-5">
        <span className="flex items-center gap-2">{title}</span>
        <ChevronDown className={cx("h-5 w-5 shrink-0 text-muted transition-transform", open && "rotate-180")} />
      </button>
      {open && <div className="border-t border-line px-4 py-4 sm:px-5">{children}</div>}
    </div>
  );
}

export function LearnMore({ children, label = "Learn more" }: { children: ReactNode; label?: string }) {
  const [open, setOpen] = useState(false);
  return (
    <span className="block">
      <button type="button" aria-expanded={open} onClick={() => setOpen((o) => !o)} className="focus-ring -mx-1 inline-flex min-h-[44px] items-center gap-1 rounded px-1 text-xs font-medium text-coral"><HelpCircle className="h-4 w-4" />{open ? "Hide details" : label}</button>
      {open && <span className="block pb-2 text-xs text-muted">{children}</span>}
    </span>
  );
}

export function Segmented<T extends string>({ value, onChange, options, label }: { value: T; onChange: (v: T) => void; options: { value: T; label: string }[]; label: string }) {
  return (
    <div role="radiogroup" aria-label={label} className="inline-flex rounded-xl border border-line bg-surface p-1">
      {options.map((o) => (
        <button key={o.value} type="button" role="radio" aria-checked={value === o.value} onClick={() => onChange(o.value)}
          className={cx("focus-ring min-h-[40px] rounded-lg px-3 text-sm transition-colors", value === o.value ? "bg-raised font-semibold text-ink" : "text-muted hover:text-ink")}>{o.label}</button>
      ))}
    </div>
  );
}

// ---- Controls ---------------------------------------------------------------------------------------
type BtnProps = ButtonHTMLAttributes<HTMLButtonElement> & { variant?: "primary" | "secondary" | "ghost" | "danger"; size?: "sm" | "md"; loading?: boolean; icon?: ReactNode };
export function Button({ variant = "secondary", size = "md", loading, icon, className, children, disabled, type = "button", ...p }: BtnProps) {
  const v = {
    primary: "bg-coral text-on-accent hover:opacity-90",
    secondary: "border border-line bg-surface text-ink hover:bg-raised",
    ghost: "text-ink hover:bg-raised",
    danger: "border border-red-600/40 bg-surface text-red-700 hover:bg-red-50 dark:text-red-300 dark:hover:bg-red-500/10",
  }[variant];
  return (
    <button {...p} type={type} disabled={disabled || loading} className={cx("focus-ring inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl font-medium transition-colors disabled:cursor-not-allowed disabled:opacity-50", size === "sm" ? "px-3 text-xs lg:min-h-[36px]" : "px-4 text-sm", v, className)}>
      {loading ? <Loader2 className="h-4 w-4 animate-spin" /> : icon}
      {children}
    </button>
  );
}

export function Field({ label, hint, error, children, className }: { label: string; hint?: ReactNode; error?: string | null; children: ReactNode; className?: string }) {
  return (
    <label className={cx("block", className)}>
      <span className="mb-1.5 block text-xs font-medium">{label}</span>
      {children}
      {error ? <span className="mt-1 block text-xs text-red-700 dark:text-red-300" role="alert">{error}</span> : hint ? <span className="mt-1 block text-xs text-muted">{hint}</span> : null}
    </label>
  );
}

export function Input({ className, ...p }: InputHTMLAttributes<HTMLInputElement>) {
  return <input {...p} className={cx("focus-ring h-11 w-full rounded-xl border border-line bg-surface px-3 text-base placeholder:text-muted disabled:opacity-60", className)} />;
}

export function Select({ value, onChange, options, className, disabled, label }: { value: string; onChange: (v: string) => void; options: { value: string; label: string }[]; className?: string; disabled?: boolean; label?: string }) {
  return (
    <select aria-label={label} disabled={disabled} value={value} onChange={(e) => onChange(e.target.value)} className={cx("focus-ring h-11 max-w-full rounded-xl border border-line bg-surface px-3 text-base disabled:opacity-60", className)}>
      {options.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
    </select>
  );
}

export function Switch({ checked, onChange, disabled, label }: { checked: boolean; onChange: (v: boolean) => void; disabled?: boolean; label?: string }) {
  return (
    <button type="button" role="switch" aria-checked={checked} aria-label={label} disabled={disabled} onClick={() => onChange(!checked)}
      className="focus-ring group -m-2 inline-flex min-h-[44px] min-w-[44px] shrink-0 items-center justify-center rounded-full p-2 disabled:cursor-not-allowed disabled:opacity-50">
      <span className={cx("relative inline-flex h-7 w-12 items-center rounded-full transition-colors", checked ? "bg-coral" : "bg-line")}>
        <span className={cx("inline-block h-5 w-5 rounded-full bg-white shadow transition-transform", checked ? "translate-x-6" : "translate-x-1")} />
      </span>
    </button>
  );
}

export function Tabs({ tabs, value, onChange }: { tabs: { id: string; label: string }[]; value: string; onChange: (id: string) => void }) {
  return (
    <div className="mb-5 flex gap-1 overflow-x-auto rounded-xl border border-line bg-surface p-1" role="tablist">
      {tabs.map((t) => (
        <button key={t.id} role="tab" type="button" aria-selected={value === t.id} onClick={() => onChange(t.id)}
          className={cx("focus-ring min-h-[40px] flex-1 whitespace-nowrap rounded-lg px-3 text-sm transition-colors", value === t.id ? "bg-raised font-semibold text-ink" : "text-muted hover:text-ink")}>{t.label}</button>
      ))}
    </div>
  );
}

// ---- Status --------------------------------------------------------------------------------------------
const OK = "text-emerald-700 dark:text-emerald-300", BAD = "text-red-700 dark:text-red-300", WARN = "text-amber-700 dark:text-amber-300", NEU = "text-muted";
const STATUS: Record<string, { cls: string; icon: ReactNode; label: string }> = {
  ok: { cls: OK, icon: <CheckCircle2 className="h-4 w-4" />, label: "Working" },
  error: { cls: BAD, icon: <XCircle className="h-4 w-4" />, label: "Problem" },
  warning: { cls: WARN, icon: <AlertTriangle className="h-4 w-4" />, label: "Needs attention" },
  pending: { cls: WARN, icon: <CircleDashed className="h-4 w-4" />, label: "Pending" },
  not_configured: { cls: NEU, icon: <CircleDashed className="h-4 w-4" />, label: "Not set up" },
  not_checked: { cls: NEU, icon: <CircleDashed className="h-4 w-4" />, label: "Not checked" },
  unknown: { cls: NEU, icon: <HelpCircle className="h-4 w-4" />, label: "Unknown" },
  not_present: { cls: NEU, icon: <MinusCircle className="h-4 w-4" />, label: "Not present" },
  disabled: { cls: NEU, icon: <MinusCircle className="h-4 w-4" />, label: "Off" },
  delivered: { cls: OK, icon: <CheckCircle2 className="h-4 w-4" />, label: "Delivered" },
  failed: { cls: BAD, icon: <XCircle className="h-4 w-4" />, label: "Failed" },
  cancelled: { cls: NEU, icon: <MinusCircle className="h-4 w-4" />, label: "Cancelled" },
  draft: { cls: NEU, icon: <CircleDashed className="h-4 w-4" />, label: "Draft" },
  published: { cls: OK, icon: <CheckCircle2 className="h-4 w-4" />, label: "Published" },
  active: { cls: OK, icon: <CheckCircle2 className="h-4 w-4" />, label: "Active" },
};
/** Status shown as an icon and words (no coloured pill background). */
export function StatusPill({ status, label }: { status: string; label?: string }) {
  const s = STATUS[status] || STATUS.unknown;
  return <span className={cx("inline-flex items-center gap-1 whitespace-nowrap text-xs font-medium", s.cls)}>{s.icon}{label ?? s.label}</span>;
}

export function Badge({ children, tone = "neutral" }: { children: ReactNode; tone?: "neutral" | "accent" | "warn" }) {
  return <span className={cx("inline-flex items-center rounded-md px-1.5 py-0.5 text-2xs font-medium", tone === "accent" ? "bg-coral/10 text-coral" : tone === "warn" ? "bg-amber-500/15 text-amber-800 dark:text-amber-300" : "bg-raised text-muted")}>{children}</span>;
}

export function Notice({ tone = "info", title, children, action }: { tone?: "info" | "warn" | "error" | "ok"; title?: string; children?: ReactNode; action?: ReactNode }) {
  const t = { info: ["border-line bg-surface", <Info key="i" className="h-5 w-5 text-muted" />], warn: ["border-amber-500/40 bg-amber-50 dark:bg-amber-500/10", <AlertTriangle key="w" className="h-5 w-5 text-amber-700 dark:text-amber-300" />], error: ["border-red-600/40 bg-red-50 dark:bg-red-500/10", <XCircle key="e" className="h-5 w-5 text-red-700 dark:text-red-300" />], ok: ["border-line bg-surface", <CheckCircle2 key="o" className="h-5 w-5 text-emerald-700 dark:text-emerald-300" />] }[tone];
  return (
    <div className={cx("flex gap-3 rounded-2xl border p-4 text-sm", t[0] as string)} role={tone === "error" ? "alert" : undefined}>
      <div className="mt-0.5 shrink-0">{t[1]}</div>
      <div className="min-w-0 flex-1">{title && <div className="font-medium">{title}</div>}{children && <div className="text-muted">{children}</div>}{action && <div className="mt-3">{action}</div>}</div>
    </div>
  );
}

export function SourceNote({ children }: { children: ReactNode }) {
  return <p className="mt-3 flex items-start gap-1.5 text-2xs text-muted"><Database className="mt-0.5 h-3.5 w-3.5 shrink-0" />{children}</p>;
}

export function Skeleton({ className }: { className?: string }) {
  return <div className={cx("rounded-lg bg-raised motion-safe:animate-pulse", className)} />;
}

export function LoadingBlock({ rows = 3 }: { rows?: number }) {
  return <div className="space-y-3" aria-busy="true" aria-label="Loading">{Array.from({ length: rows }).map((_, i) => <Skeleton key={i} className="h-11 w-full" />)}</div>;
}

export function Empty({ icon, title, children, action }: { icon?: ReactNode; title: string; children?: ReactNode; action?: ReactNode }) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-10 text-center">
      {icon && <div className="mb-3 grid h-11 w-11 place-items-center rounded-xl bg-raised text-muted">{icon}</div>}
      <div className="font-medium">{title}</div>
      {children && <div className="mt-1 max-w-md text-xs text-muted">{children}</div>}
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}

export function ErrorState({ message, onRetry, lastOk }: { message: string; onRetry?: () => void; lastOk?: number | null }) {
  return (
    <Empty icon={<XCircle className="h-5 w-5 text-red-700 dark:text-red-300" />} title="Couldn’t load data" action={onRetry && <Button size="sm" onClick={onRetry}>Try again</Button>}>
      {message}{lastOk ? ` Last loaded ${new Date(lastOk).toLocaleTimeString("en-IN", { timeStyle: "short" })}.` : ""}
    </Empty>
  );
}

const textOf = (n: ReactNode): string => (typeof n === "string" || typeof n === "number" ? String(n) : "");
export function Table({ head, children, empty }: { head: ReactNode[]; children: ReactNode; empty?: ReactNode }) {
  const labels = head.map(textOf);
  const rows = Children.map(children, (tr) => {
    if (!isValidElement(tr)) return tr;
    const el = tr as ReactElement<{ children?: ReactNode }>;
    let i = 0;
    return cloneElement(el, {}, Children.map(el.props.children, (td) => (isValidElement(td) ? cloneElement(td as ReactElement<any>, { "data-label": labels[i++] ?? "" }) : td)));
  });
  return (
    <div className="sm:overflow-x-auto">
      <table className="rh-table w-full text-left text-sm">
        <thead><tr className="border-b border-line text-xs text-muted">{head.map((h, i) => <th key={i} scope="col" className="whitespace-nowrap px-4 py-2.5 font-medium">{h}</th>)}</tr></thead>
        <tbody className="divide-y divide-line">{rows}</tbody>
      </table>
      {empty}
    </div>
  );
}
export const Td = ({ children, className, ...rest }: { children?: ReactNode; className?: string; [k: string]: unknown }) => <td {...rest} className={cx("px-4 py-3 align-middle", className)}>{children}</td>;

export function KV({ items }: { items: [string, ReactNode][] }) {
  return <dl className="grid gap-x-6 gap-y-3 sm:grid-cols-2">{items.map(([k, v]) => <div key={k} className="min-w-0"><dt className="text-xs text-muted">{k}</dt><dd className="mt-0.5 break-words text-sm">{v}</dd></div>)}</dl>;
}

export function Mono({ children, copy }: { children: string; copy?: boolean }) {
  const toast = useToast();
  return (
    <span className="inline-flex max-w-full items-center gap-1.5 rounded-md bg-raised px-2 py-1 font-mono text-xs">
      <span className="break-all">{children}</span>
      {copy && <button type="button" className="focus-ring -my-2 min-h-[36px] rounded px-1 text-muted hover:text-ink" onClick={() => { navigator.clipboard?.writeText(children).then(() => toast.ok("Copied"), () => toast.error("Couldn’t copy")); }} aria-label="Copy">Copy</button>}
    </span>
  );
}

export function CsvButton({ href }: { href: string }) {
  return <a href={href} className="focus-ring inline-flex min-h-[44px] items-center gap-2 rounded-xl border border-line bg-surface px-4 text-sm font-medium hover:bg-raised"><Download className="h-4 w-4" />CSV</a>;
}

// ---- Dialog -----------------------------------------------------------------------------------------------
export function Dialog({ open, onClose, title, children, footer, wide }: { open: boolean; onClose: () => void; title: string; children: ReactNode; footer?: ReactNode; wide?: boolean }) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!open) return;
    const prev = document.activeElement as HTMLElement | null;
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    ref.current?.querySelector<HTMLElement>("input,select,textarea,button:not([aria-label=Close])")?.focus();
    return () => { window.removeEventListener("keydown", onKey); prev?.focus?.(); };
  }, [open, onClose]);
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/50 sm:items-center sm:p-4" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div ref={ref} role="dialog" aria-modal="true" aria-label={title} className={cx("flex max-h-[92svh] w-full flex-col rounded-t-2xl border border-line bg-surface shadow-xl sm:rounded-2xl", wide ? "sm:max-w-3xl" : "sm:max-w-md")}>
        <div className="flex items-center justify-between gap-3 border-b border-line px-4 py-3 sm:px-5"><h3 className="font-semibold">{title}</h3><button type="button" onClick={onClose} className="focus-ring -mr-2 grid h-11 w-11 place-items-center rounded-lg text-muted hover:text-ink" aria-label="Close"><X className="h-5 w-5" /></button></div>
        <div className="flex-1 overflow-y-auto px-4 py-4 text-sm sm:px-5">{children}</div>
        {footer && <div className="flex flex-col-reverse gap-2 border-t border-line px-4 py-3 pb-[calc(0.75rem+env(safe-area-inset-bottom))] sm:flex-row sm:justify-end sm:px-5 sm:pb-3">{footer}</div>}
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
        {state?.typeToConfirm && <div className="mt-4"><Field label={`Type ${state.typeToConfirm} to confirm`}><Input value={typed} onChange={(e) => setTyped(e.target.value)} autoCapitalize="characters" /></Field></div>}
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
    setList((l) => [...l.slice(-2), { id, tone, text }]);
    setTimeout(() => setList((l) => l.filter((t) => t.id !== id)), tone === "error" ? 8000 : 4000);
  }, []);
  const value = { ok: (t: string) => push("ok", t), error: (t: string) => push("error", t), info: (t: string) => push("info", t) };
  return (
    <ToastCtx.Provider value={value}>
      {children}
      <div className="pointer-events-none fixed inset-x-4 bottom-[calc(5.5rem+env(safe-area-inset-bottom))] z-[60] flex flex-col items-center gap-2 lg:inset-x-auto lg:bottom-6 lg:right-6 lg:w-[380px]" aria-live="polite">
        {list.map((t) => (
          <div key={t.id} className="pointer-events-auto flex w-full items-start gap-2 rounded-xl border border-line bg-surface p-3 text-sm shadow-lg">
            {t.tone === "ok" ? <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-emerald-700 dark:text-emerald-300" /> : t.tone === "error" ? <XCircle className="mt-0.5 h-5 w-5 shrink-0 text-red-700 dark:text-red-300" /> : <Info className="mt-0.5 h-5 w-5 shrink-0 text-muted" />}
            <span className="min-w-0 flex-1">{t.text}</span>
            <button type="button" onClick={() => setList((l) => l.filter((x) => x.id !== t.id))} className="focus-ring -my-2 -mr-2 grid h-10 w-10 place-items-center rounded-lg text-muted hover:text-ink" aria-label="Dismiss"><X className="h-4 w-4" /></button>
          </div>
        ))}
      </div>
    </ToastCtx.Provider>
  );
}
