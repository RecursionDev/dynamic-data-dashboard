import React from "react";
import { useLocation } from "react-router-dom";
import { Menu, Search, Bell } from "lucide-react";

const pageNames = {
  "/overview": "Overview",
  "/dashboards": "Dashboards",
  "/datasets": "Datasets",
  "/metrics": "Metrics",
  "/workspaces": "Workspaces",
  "/settings": "Settings",
  "/builder": "Dashboard Builder",
  "/privacy": "Privacy Policy",
  "/terms": "Terms & Conditions"
};

export default function Header({ onMenu }) {
  const location = useLocation();

  const currentPage =
    location.pathname.startsWith("/builder/")
      ? "Dashboard Builder"
      : pageNames[location.pathname] || "Dashboard";

  return (
    <header className="header">
      <button
        type="button"
        className="mobile-menu"
        onClick={onMenu}
        aria-label="Open navigation menu"
      >
        <Menu />
      </button>

      <div className="breadcrumb">
        Workspace <span>/</span> {currentPage}
      </div>

      <div className="header-actions">
        <label className="search-box">
          <Search size={17} aria-hidden="true" />
          <input
            type="search"
            placeholder="Search..."
            aria-label="Search"
          />
        </label>

        <button
          type="button"
          className="notification-button"
          aria-label="Notifications"
          title="Notifications"
        >
          <Bell size={19} />
        </button>

        <div className="profile-avatar" aria-label="User profile">
          U
        </div>
      </div>
    </header>
  );
}
