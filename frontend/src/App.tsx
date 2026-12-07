import { Navigate, Route, Routes } from "react-router"

import { AppLayout } from "@/components/layout/app-layout"
import { LoginPage } from "@/features/auth/login-page"
import { RequireAuth } from "@/features/auth/require-auth"
import { TagPage } from "@/features/tag/tag-page"

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route path="/tags" element={<TagPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/tags" replace />} />
    </Routes>
  )
}

export default App
