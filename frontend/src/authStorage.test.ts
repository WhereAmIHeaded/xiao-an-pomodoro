import { afterEach, expect, it, vi } from "vitest";
import { expiresAt, rememberLogin, restoreLogin } from "./authStorage";
import type { Login } from "./services/api";
afterEach(() => vi.unstubAllGlobals());
const token = (exp: number) => `header.${btoa(JSON.stringify({exp}))}.signature`;
it("restores a valid login across page initialization and clears it on logout", () => {
  const values = new Map<string, string>();
  vi.stubGlobal("sessionStorage", { getItem: (key: string) => values.get(key), setItem: (key: string, value: string) => values.set(key, value), removeItem: (key: string) => values.delete(key) });
  const login = {user: {userId: 1}, jwtToken: token(Date.now()/1000 + 3600)} as Login;
  rememberLogin(login); expect(restoreLogin()).toEqual(login);
  rememberLogin(null); expect(restoreLogin()).toBeNull();
  rememberLogin({...login, jwtToken: token(Date.now()/1000 - 1)});
  expect(restoreLogin()).toBeNull(); expect(values.size).toBe(0);
});
it("rejects malformed or missing expiry claims", () => {
  expect(expiresAt("bad")).toBe(0); expect(expiresAt("header.e30.signature")).toBe(0);
  expect(expiresAt(token(123))).toBe(123000);
});
