
import React, { useState, useEffect, useMemo } from "react";

import {
  Routes,
  Route,
  Link,
  Navigate,
  useLocation
} from "react-router-dom";

import { PanelsTopLeft } from "lucide-react";

import { DatasetContext } from "./context/DatasetContext";

import {
  authService,
  workspaceService,
  uploadedDatasetService
} from "./services/api";

import { dashboardService } from "./services/dashboardService";

import {
  Sidebar,
  Header,
  EmptyState
} from "./components/Navigation";

import AuthPage from "./pages/Auth";
import Overview from "./pages/Overview";
import Dashboards from "./pages/Dashboards";
import Datasets from "./pages/Datasets";
import Metrics from "./pages/Metrics";
import Workspaces from "./pages/Workspaces";
import Builder from "./pages/Builder";
import SettingsPage from "./pages/Settings";
import LegalPage from "./pages/Legal";

import "./App.css";
import "./pages/Datasets.css";
import "./pages/Workspaces.css";
import "./pages/Settings.css";

// ========================================
// APPLICATION AUTHENTICATION
// ========================================

export default function App() {

  const location = useLocation();

  const [session, setSession] = useState({
    status: "checking",
    user: null
  });

  const [retry, setRetry] = useState(0);

  const isAuthPage = [
    "/login",
    "/register",
    "/forgot-password"
  ].includes(location.pathname);

  const isLegalPage = [
    "/privacy",
    "/terms"
  ].includes(location.pathname);

  useEffect(() => {

    let active = true;

    async function checkAuthentication() {

      if (isAuthPage || isLegalPage) {

        setSession({
          status: "anonymous",
          user: null
        });

        return;
      }

      setSession({
        status: "checking",
        user: null
      });

      if (!authService.isAuthenticated()) {

        setSession({
          status: "anonymous",
          user: null
        });

        return;
      }

      try {

        const result = await authService.validate();

        if (!active) return;

        if (!result.valid || !result.email) {

          localStorage.removeItem("token");
          localStorage.removeItem("accessToken");
          localStorage.removeItem("user");

          setSession({
            status: "anonymous",
            user: null
          });

          return;
        }

        setSession({
          status: "authenticated",
          user: {
            email: result.email
          }
        });

      } catch (error) {

        if (!active) return;

        if (
          error.response?.status === 401 ||
          error.response?.status === 403
        ) {

          localStorage.removeItem("token");
          localStorage.removeItem("accessToken");
          localStorage.removeItem("user");

          setSession({
            status: "anonymous",
            user: null
          });

        } else {

          setSession({
            status: "error",
            user: null
          });

        }
      }
    }

    checkAuthentication();

    return () => {
      active = false;
    };

  }, [isAuthPage, isLegalPage, retry]);

  // Public authentication pages

  if (isAuthPage) {
    return <AuthPage key={location.pathname} />;
  }

  // Public legal pages

  if (isLegalPage) {

    return (
      <LegalPage
        privacy={location.pathname === "/privacy"}
      />
    );
  }

  // Authentication loading

  if (session.status === "checking") {

    return (
      <div style={{ padding: 30 }}>
        Checking authentication...
      </div>
    );
  }

  // Backend connection error

  if (session.status === "error") {

    return (
      <div style={{ padding: 30 }}>

        <p>Unable to verify your session.</p>

        <button
          onClick={() => setRetry(value => value + 1)}
        >
          Retry
        </button>

        {" "}

        <Link to="/login">
          Return to Login
        </Link>

      </div>
    );
  }

  // Protect dashboard routes

  if (session.status !== "authenticated") {

    if (authService.isAuthenticated()) {
      return <p>Checking authentication...</p>;
    }

    return <Navigate to="/login" replace />;
  }

  return (
    <DashboardLayout
      key={session.user.email}
      user={session.user}
    />
  );
}

// ========================================
// DASHBOARD LAYOUT
// ========================================

function DashboardLayout({ user }) {

  const [menuOpen, setMenuOpen] = useState(false);

  const [datasets, setDatasets] = useState([]);

  const [workspaces, setWorkspaces] = useState([]);

  const [loading, setLoading] = useState(true);

  const [error, setError] = useState("");

  const [retry, setRetry] = useState(0);

  // ========================================
  // USER-SPECIFIC LOCAL STORAGE
  // ========================================

  const dashboardKey =
    `databoard_dashboards_${user.email}`;

  const metricKey =
    `databoard_metrics_${user.email}`;

  // Existing local dashboard drafts

  const [dashboardDrafts, setDashboards] = useState(() => {

    try {

      const stored = JSON.parse(
        localStorage.getItem(dashboardKey) || "[]"
      );

      return Array.isArray(stored) ? stored : [];

    } catch {

      return [];

    }

  });

  // Dashboards saved in PostgreSQL

  const [serverDashboards, setServerDashboards] =
    useState([]);

  const [dashboardError, setDashboardError] =
    useState("");

  // Combine PostgreSQL dashboards and browser drafts

  const dashboards = useMemo(() => {

    return [
      ...serverDashboards,
      ...dashboardDrafts
    ];

  }, [serverDashboards, dashboardDrafts]);

  // Existing local metric drafts

  const [metrics, setMetrics] = useState(() => {

    try {

      const stored = JSON.parse(
        localStorage.getItem(metricKey) || "[]"
      );

      return Array.isArray(stored) ? stored : [];

    } catch {

      return [];

    }

  });

  // ========================================
  // PRESERVE LOCAL DASHBOARD DRAFTS
  // ========================================

  useEffect(() => {

    try {

      localStorage.setItem(
        dashboardKey,
        JSON.stringify(dashboardDrafts)
      );

    } catch (error) {

      console.error(
        "Unable to save dashboard drafts:",
        error
      );

    }

  }, [dashboardDrafts, dashboardKey]);

  // ========================================
  // PRESERVE LOCAL METRIC DRAFTS
  // ========================================

  useEffect(() => {

    try {

      localStorage.setItem(
        metricKey,
        JSON.stringify(metrics)
      );

    } catch (error) {

      console.error(
        "Unable to save metric drafts:",
        error
      );

    }

  }, [metrics, metricKey]);

  // ========================================
  // RESTORE POSTGRESQL DATA AFTER LOGIN
  // ========================================

  useEffect(() => {

    let active = true;

    async function loadApplicationData() {

      setLoading(true);
      setError("");
      setDashboardError("");

      try {

        // 1. Restore user's workspaces

        const savedWorkspaces =
          await workspaceService.getWorkspaces();

        // 2. Restore uploaded datasets

        const savedDatasets = await Promise.all(

          savedWorkspaces.map(workspace =>

            uploadedDatasetService.getDatasets(
              workspace.id
            )

          )

        );

        // 3. Restore dashboards and their widgets

        let restoredDashboards = [];

        try {

          const dashboardGroups = await Promise.all(

            savedWorkspaces.map(workspace =>

              dashboardService.getDashboards(
                workspace.id
              )

            )

          );

          restoredDashboards = dashboardGroups.flat();

        } catch (dashboardLoadError) {

          if (active) {

            setDashboardError(
              dashboardLoadError.response?.data?.message ||
              "Unable to load saved dashboards. Refresh and retry."
            );

          }

          console.error(
            "Dashboard loading failed:",
            dashboardLoadError
          );
        }

        // 4. Update application state

        if (active) {

          setWorkspaces(savedWorkspaces);

          setDatasets(savedDatasets.flat());

          setServerDashboards(restoredDashboards);

        }

      } catch (error) {

        if (active) {

          setError(
            error.response?.data?.message ||
            "Unable to restore saved data."
          );

        }

      } finally {

        if (active) {
          setLoading(false);
        }

      }
    }

    loadApplicationData();

    return () => {
      active = false;
    };

  }, [retry]);

  // ========================================
  // LOADING SCREEN
  // ========================================

  if (loading) {

    return (
      <div style={{ padding: 30 }}>
        Loading saved workspaces, datasets and dashboards...
      </div>
    );

  }

  // ========================================
  // ERROR SCREEN
  // ========================================

  if (error) {

    return (
      <div style={{ padding: 30 }}>

        <p>{error}</p>

        <button
          onClick={() => setRetry(value => value + 1)}
        >
          Retry
        </button>

        {" "}

        <Link to="/login">
          Return to Login
        </Link>

      </div>
    );

  }

  // ========================================
  // APPLICATION INTERFACE
  // ========================================

  return (

    <div className="app-shell">

      {menuOpen && (

        <button
          className="sidebar-backdrop"
          onClick={() => setMenuOpen(false)}
          aria-label="Close menu"
        />

      )}

      <div
        className={`sidebar-wrap ${
          menuOpen ? "sidebar-open" : ""
        }`}
      >

        <Sidebar
          close={() => setMenuOpen(false)}
        />

      </div>

      <div className="main-area">

        <Header
          onMenu={() => setMenuOpen(true)}
        />

        <DatasetContext.Provider

          value={{

            datasets,
            setDatasets,

            dashboards,
            setDashboards,

            serverDashboards,
            setServerDashboards,

            dashboardError,

            metrics,
            setMetrics,

            workspaces,
            setWorkspaces

          }}

        >

          <Routes>

            <Route
              path="/"
              element={<Overview />}
            />

            <Route
              path="/overview"
              element={<Overview />}
            />

            <Route
              path="/dashboards"
              element={<Dashboards />}
            />

            <Route
              path="/datasets"
              element={<Datasets />}
            />

            <Route
              path="/metrics"
              element={<Metrics />}
            />

            <Route
              path="/workspaces"
              element={<Workspaces />}
            />

            <Route
              path="/builder"
              element={<Builder />}
            />

            <Route
              path="/builder/:dashboardId"
              element={<Builder />}
            />

            <Route
              path="/settings"
              element={<SettingsPage />}
            />

            <Route
              path="*"
              element={

                <EmptyState
                  icon={PanelsTopLeft}
                  title="Page not found"
                  description="The requested page does not exist."
                />

              }
            />

          </Routes>

        </DatasetContext.Provider>

        <footer className="footer">

          <span>
            Dynamic Data Dashboard Builder
          </span>

          <div>

            <Link to="/privacy">
              Privacy Policy
            </Link>

            <Link to="/terms">
              Terms &amp; Conditions
            </Link>

          </div>

        </footer>

      </div>

    </div>

  );

}
