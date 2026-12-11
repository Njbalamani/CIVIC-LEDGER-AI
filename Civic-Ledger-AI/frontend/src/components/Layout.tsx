import { useEffect, useState } from "react";
import { NavLink, Outlet, useLocation } from "react-router-dom";
import {
  Building2,
  ClipboardCheck,
  FolderKanban,
  Globe2,
  LayoutDashboard,
  LogOut,
  Menu,
  ReceiptText,
  ShieldAlert,
  Briefcase,
  Wallet,
  X,
} from "lucide-react";
import { useAuth } from "../lib/auth";
import { titleCase, cx } from "../lib/format";
import type { Role } from "../types";

interface NavItem {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
  roles?: Role[];
}

const NAV: NavItem[] = [
  { to: "/", label: "Executive Overview", icon: LayoutDashboard },
  { to: "/budgets", label: "Budgets", icon: Wallet },
  { to: "/departments", label: "Departments", icon: Building2 },
  { to: "/expenditures", label: "Expenditures", icon: ReceiptText },
  { to: "/procurement", label: "Procurement", icon: Briefcase },
  { to: "/anomalies", label: "Anomaly Center", icon: ShieldAlert },
  { to: "/projects", label: "Projects", icon: FolderKanban },
  {
    to: "/audit",
    label: "Audit & Oversight",
    icon: ClipboardCheck,
    roles: ["FINANCE_ADMIN", "AUDITOR"],
  },
];

export function Layout() {
  const { user, logout } = useAuth();
  const location = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  useEffect(() => {
    setSidebarOpen(false);
  }, [location.pathname]);

  const visibleNav = NAV.filter(
    (item) => !item.roles || (user && item.roles.includes(user.role))
  );

  return (
    <div className="app-shell">
      <aside className={cx("sidebar", sidebarOpen && "sidebar-open")}>
        <div className="brand">
          <span className="brand-mark">CL</span>
          <div className="brand-text">
            <strong>CivicLedger</strong>
            <span>AI Fiscal Intelligence</span>
          </div>
          <button
            type="button"
            className="icon-btn sidebar-close"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close navigation"
          >
            <X size={18} />
          </button>
        </div>

        <nav className="nav" aria-label="Primary">
          {visibleNav.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === "/"}
                className={({ isActive }) => cx("nav-link", isActive && "nav-link-active")}
              >
                <Icon size={18} />
                <span>{item.label}</span>
              </NavLink>
            );
          })}
          <NavLink
            to="/portal"
            className={({ isActive }) => cx("nav-link nav-link-public", isActive && "nav-link-active")}
          >
            <Globe2 size={18} />
            <span>Public Portal</span>
          </NavLink>
        </nav>

        <div className="sidebar-foot">
          <div className="user-chip">
            <span className="avatar">{user?.fullName?.slice(0, 2).toUpperCase() || "??"}</span>
            <div className="user-meta">
              <strong>{user?.fullName}</strong>
              <span>{titleCase(user?.role)}</span>
            </div>
          </div>
          <button type="button" className="btn btn-ghost btn-sm btn-block" onClick={logout}>
            <LogOut size={15} /> Sign out
          </button>
        </div>
      </aside>

      {sidebarOpen && (
        <button
          type="button"
          className="sidebar-scrim"
          onClick={() => setSidebarOpen(false)}
          aria-label="Close navigation overlay"
        />
      )}

      <div className="app-main">
        <header className="topbar">
          <button
            type="button"
            className="icon-btn menu-btn"
            onClick={() => setSidebarOpen(true)}
            aria-label="Open navigation"
          >
            <Menu size={20} />
          </button>
          <div className="topbar-context">
            <span className="topbar-eyebrow">Public Financial Management</span>
            <span className="topbar-title">
              {visibleNav.find((item) => item.to === location.pathname)?.label || "CivicLedger AI"}
            </span>
          </div>
          <div className="topbar-right">
            <span className="env-pill">Demo environment · synthetic data</span>
          </div>
        </header>

        <main className="page">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
