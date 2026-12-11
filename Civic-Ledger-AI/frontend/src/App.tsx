import { Route, Routes } from "react-router-dom";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { Login } from "./pages/Login";
import { ExecutiveOverview } from "./pages/ExecutiveOverview";
import { Budgets } from "./pages/Budgets";
import { Departments } from "./pages/Departments";
import { Expenditures } from "./pages/Expenditures";
import { Procurement } from "./pages/Procurement";
import { Anomalies } from "./pages/Anomalies";
import { Projects } from "./pages/Projects";
import { Audit } from "./pages/Audit";
import { PublicPortal } from "./pages/PublicPortal";
import { NotFound } from "./pages/NotFound";

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/portal" element={<PublicPortal />} />
      <Route element={<ProtectedRoute />}>
        <Route path="/" element={<ExecutiveOverview />} />
        <Route path="/budgets" element={<Budgets />} />
        <Route path="/departments" element={<Departments />} />
        <Route path="/expenditures" element={<Expenditures />} />
        <Route path="/procurement" element={<Procurement />} />
        <Route path="/anomalies" element={<Anomalies />} />
        <Route path="/projects" element={<Projects />} />
        <Route path="/audit" element={<Audit />} />
      </Route>
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
