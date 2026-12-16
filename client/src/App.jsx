import React, { useState, useEffect } from "react";
import { Routes, Route, Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import { PanelsTopLeft } from "lucide-react";

import Sidebar from "./components/layout/Sidebar";
import Header from "./components/layout/Header";
import EmptyState from "./components/layout/EmptyState";

import Overview from "./pages/overview/Overview";
import Dashboards from "./pages/dashboards/Dashboards";
import Datasets from "./pages/datasets/Datasets";
import Metrics from "./pages/metrics/Metrics";
import Workspaces from "./pages/workspaces/Workspaces";
import Builder from "./pages/builder/Builder";
import SettingsPage from "./pages/settings/SettingsPage";
import LegalPage from "./pages/legal/LegalPage";
import AuthPage from "./pages/auth/Auth";

import api from "./services/api";

function NotFound() {
  return (
    <EmptyState
      icon={PanelsTopLeft}
      title="Page not found"
      description="The requested page does not exist."
    />
  );
}

export default function App() {
  const location = useLocation();
  const navigate = useNavigate();

  const [authStatus, setAuthStatus] = useState("checking");
  const [menuOpen, setMenuOpen] = useState(false);

  useEffect(() => {
    let active = true;

    api.get("/auth/validate")
      .then(({ data }) => {
        if (active) {
          setAuthStatus(
            data?.valid === true ? "authenticated" : "unauthenticated"
          );
        }
      })
      .catch(() => {
        if (active) {
          setAuthStatus("unauthenticated");
        }
      });

    return () => {
      active = false;
    };
  }, []);

  async function handleLogout() {
    try {
      await api.get("/auth/csrf");
      await api.post("/auth/logout");
      setAuthStatus("unauthenticated");
      navigate("/login", { replace: true });
    } catch (error) {
      console.error("Logout failed:", error);
    }
  }

  const isAuthPage = [
    "/login",
    "/register",
    "/forgot-password"
  ].includes(location.pathname);

  if (authStatus === "checking") {
    return <div className="auth-loading">Checking your session...</div>;
  }

  if (isAuthPage) {
    return authStatus === "authenticated"
      ? <Navigate to="/overview" replace />
      : <AuthPage onAuthenticated={() => setAuthStatus("authenticated")} />;
  }

  if (location.pathname === "/") {
    return (
      <Navigate
        to={authStatus === "authenticated" ? "/overview" : "/register"}
        replace
      />
    );
  }

  if (authStatus !== "authenticated") {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  return (
    <div className="app-shell">
      {menuOpen && (
        <button
          className="sidebar-backdrop"
          onClick={() => setMenuOpen(false)}
          aria-label="Close menu"
        />
      )}

      <div className={`sidebar-wrap ${menuOpen ? "sidebar-open" : ""}`}>
        <Sidebar close={() => setMenuOpen(false)} onLogout={handleLogout} />
      </div>

      <div className="main-area">
        <Header onMenu={() => setMenuOpen(true)} />

        <Routes>
          <Route path="/" element={<Navigate to="/register" replace />} />
          <Route path="/overview" element={<Overview />} />
          <Route path="/dashboards" element={<Dashboards />} />
          <Route path="/datasets" element={<Datasets />} />
          <Route path="/metrics" element={<Metrics />} />
          <Route path="/workspaces" element={<Workspaces />} />
          <Route path="/builder" element={<Builder />} />
          <Route path="/builder/:dashboardId" element={<Builder />} />
          <Route path="/settings" element={<SettingsPage />} />
          <Route path="/privacy" element={<LegalPage privacy />} />
          <Route path="/terms" element={<LegalPage privacy={false} />} />
          <Route path="*" element={<NotFound />} />
        </Routes>

        <footer className="footer">
          <span>Dynamic Data Dashboard Builder</span>
          <div>
            <Link to="/privacy">Privacy Policy</Link>
            <Link to="/terms">Terms & Conditions</Link>
          </div>
        </footer>
      </div>
    </div>
  );
}
