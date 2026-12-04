import type { Login } from "./services/api";
const key = "xiaoan:auth:v1";
export function expiresAt(token: string): number {
  try {
    const part = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const exp = JSON.parse(atob(part)).exp;
    return typeof exp === "number" && Number.isFinite(exp) ? exp * 1000 : 0;
  } catch { return 0; }
}
export function restoreLogin(): Login | null {
  try {
    const raw = sessionStorage.getItem(key);
    const login = raw ? JSON.parse(raw) as Login : null;
    if (login?.user?.userId && expiresAt(login.jwtToken) > Date.now()) return login;
    sessionStorage.removeItem(key);
  } catch { /* Storage may be disabled; sign in for this page instead. */ }
  return null;
}
export function rememberLogin(login: Login | null) {
  try {
    if (login) sessionStorage.setItem(key, JSON.stringify(login));
    else sessionStorage.removeItem(key);
  } catch { /* Authentication still works in memory when storage is unavailable. */ }
}
