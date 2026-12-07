import { Navigate, Outlet } from "react-router"

import { useIsAuthenticated } from "@/lib/auth/token-store"

/** Bao ve cac trang con: chua co token (hoac token bi xoa do 401) thi ve /login. */
export function RequireAuth() {
  const authenticated = useIsAuthenticated()

  return authenticated ? <Outlet /> : <Navigate to="/login" replace />
}
