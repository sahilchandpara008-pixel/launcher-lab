import { createContext, useContext } from "react";
export type Me = { email: string; role: "OWNER" | "ADMINISTRATOR" | "MARKETING_MANAGER" | "VIEWER"; permissions: string[]; environment: string; logout_url: string };
export const SessionCtx = createContext<Me | null>(null);
export const useMe = () => useContext(SessionCtx)!;
export const useCan = () => { const me = useMe(); return (p: string) => me.permissions.includes("*") || me.permissions.includes(p); };
