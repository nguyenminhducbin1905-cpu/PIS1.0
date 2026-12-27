import { Navigate, Route, Routes, useLocation } from "react-router"

import { AppLayout } from "@/components/layout/app-layout"
import { AssistantPage } from "@/features/assistant/assistant-page"
import { LoginPage } from "@/features/auth/login-page"
import { RequireAuth } from "@/features/auth/require-auth"
import { DashboardPage } from "@/features/dashboard/dashboard-page"
import { DataPage } from "@/features/data/data-page"
import { AgendaPage } from "@/features/event/agenda-page"
import { GoalPage } from "@/features/goal/goal-page"
import { TagPage } from "@/features/tag/tag-page"
import { TaskPage } from "@/features/task/task-page"
import { TodayPage } from "@/features/today/today-page"

/** Project nam trong trang Goal tu 27/12/2026: duong dan cu /projects?goal=3 (dau trang da luu) van toi dung cho. */
function ProjectsMoved() {
  const { search } = useLocation()
  return <Navigate to={{ pathname: "/goals", search }} replace />
}

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route index element={<TodayPage />} />
          <Route path="/assistant" element={<AssistantPage />} />
          <Route path="/goals" element={<GoalPage />} />
          <Route path="/projects" element={<ProjectsMoved />} />
          <Route path="/tasks" element={<TaskPage />} />
          <Route path="/calendar" element={<AgendaPage />} />
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/tags" element={<TagPage />} />
          <Route path="/data" element={<DataPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default App
