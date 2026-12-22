import { requireAdmin } from "@/lib/admin";
import { Sidebar } from "@/components/Sidebar";

/** Wraps every admin page; the admin check runs on the server for each request. */
export async function Shell({ children }: { children: React.ReactNode }) {
  const { user } = await requireAdmin();
  return (
    <div className="layout">
      <Sidebar email={user.email ?? "admin"} />
      <main>{children}</main>
    </div>
  );
}
