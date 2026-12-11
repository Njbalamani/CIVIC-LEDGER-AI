import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../lib/auth";
import { Layout } from "./Layout";
import { Loader2 } from "lucide-react";

export function ProtectedRoute() {
  const { token, user, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="splash">
        <Loader2 className="spin" size={28} />
        <span>Verifying session…</span>
      </div>
    );
  }

  if (!token) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  if (user?.role === "PUBLIC") {
    return <Navigate to="/portal" replace />;
  }

  return <Layout />;
}
