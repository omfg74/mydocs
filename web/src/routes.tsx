import { Navigate, Outlet } from "react-router-dom";
import { useAuth } from "./auth";

export function ProtectedRoute() {
  const { user, ready } = useAuth();
  if (!ready) {
    return <p className="muted page">Загрузка…</p>;
  }
  if (!user) {
    return <Navigate to="/login" replace />;
  }
  return <Outlet />;
}

export function GuestRoute() {
  const { user, ready } = useAuth();
  if (!ready) {
    return <p className="muted page">Загрузка…</p>;
  }
  if (user) {
    return <Navigate to="/" replace />;
  }
  return <Outlet />;
}
