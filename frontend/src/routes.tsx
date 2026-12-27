import { Navigate, Outlet, Route, Routes } from "react-router"
import { useApp } from "./app-context"
import { Layout } from "./components/Layout"
import { AddCarPage } from "./pages/AddCarPage"
import { ChangePasswordPage } from "./pages/ChangePasswordPage"
import { DashboardPage } from "./pages/DashboardPage"
import { EditCarPage } from "./pages/EditCarPage"
import { HomePage } from "./pages/HomePage"
import { InsightsPage } from "./pages/InsightsPage"
import { ListPage } from "./pages/ListPage"
import { LoginPage } from "./pages/LoginPage"
import { NotFoundPage } from "./pages/NotFoundPage"
import { OverviewPage } from "./pages/OverviewPage"
import { QuickImportPage } from "./pages/QuickImportPage"
import { RegisterPage } from "./pages/RegisterPage"
import { SettingsPage } from "./pages/SettingsPage"

function SignedIn() {
  const { user } = useApp()
  if (user === undefined) return null
  return user ? <Outlet /> : <Navigate to="/" replace />
}

function SignedOut() {
  const { user } = useApp()
  if (user === undefined) return null
  return user ? <Navigate to="/dashboard" replace /> : <Outlet />
}

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<HomePage />} />
        <Route path="overview" element={<OverviewPage />} />
        <Route element={<SignedOut />}>
          <Route path="login" element={<LoginPage />} />
          <Route path="register" element={<RegisterPage />} />
        </Route>
        <Route element={<SignedIn />}>
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="list" element={<ListPage />} />
          <Route path="create-item" element={<AddCarPage />} />
          <Route path="edit/:id" element={<EditCarPage />} />
          <Route path="quick-import" element={<QuickImportPage />} />
          <Route path="settings" element={<SettingsPage />} />
          <Route path="change-password" element={<ChangePasswordPage />} />
          <Route path="insights" element={<InsightsPage />} />
        </Route>
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
