import Link from "next/link";
import { signOut } from "@/app/actions";

export function Sidebar({ email }: { email: string }) {
  return (
    <nav className="sidebar">
      <div className="brand">Reel<span>Home</span> admin</div>
      <Link href="/">Overview</Link>
      <Link href="/banners">Banners</Link>
      <Link href="/collections">Collections</Link>
      <Link href="/ads">Ad frequency</Link>
      <Link href="/config">App configuration</Link>
      <Link href="/notifications">Notifications</Link>
      <div style={{ flex: 1 }} />
      <div className="muted" style={{ fontSize: 13, padding: "0 12px" }}>{email}</div>
      <form action={signOut}><button className="secondary" style={{ width: "100%", marginTop: 8 }}>Sign out</button></form>
    </nav>
  );
}
