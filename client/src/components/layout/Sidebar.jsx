import React, { useContext } from "react";
import { NavLink } from "react-router-dom";
import {
  LayoutDashboard,
  PanelsTopLeft,
  Database,
  ChartNoAxesCombined,
  BriefcaseBusiness,
  Settings,
  X,
  LogOut
} from "lucide-react";

import { DatasetContext } from "../../context/DatasetContext";

export default function Sidebar({ close, onLogout }) {
  const { workspaces, selectedWorkspaceId } = useContext(DatasetContext);

  const selectedWorkspace = workspaces.find(
    workspace => String(workspace.id) === String(selectedWorkspaceId)
  );

  const links = [
    { name: "Overview", path: "/overview", icon: LayoutDashboard },
    { name: "Dashboards", path: "/dashboards", icon: PanelsTopLeft },
    { name: "Datasets", path: "/datasets", icon: Database },
    { name: "Metrics", path: "/metrics", icon: ChartNoAxesCombined },
    { name: "Workspaces", path: "/workspaces", icon: BriefcaseBusiness },
    { name: "Settings", path: "/settings", icon: Settings }
  ];

  return (
    <aside className="sidebar">
      <div className="brand">
        <div className="brand-icon">D</div>
        <span>DataBoard</span>
        <button className="mobile-close" onClick={close}>
          <X />
        </button>
      </div>

      <div className="workspace">
        <div className="workspace-avatar">W</div>
        <div>
          <strong>{selectedWorkspace?.name || "No workspace selected"}</strong>
          <small>
            {selectedWorkspace ? "Active workspace" : "Select a workspace"}
          </small>
        </div>
      </div>

      <p className="nav-heading">WORKSPACE</p>

      <nav>
        {links.map(({ name, path, icon: Icon }) => (
          <NavLink
            key={path}
            to={path}
            end={path === "/overview"}
            className={({ isActive }) =>
              `nav-link ${isActive ? "active" : ""}`
            }
            onClick={close}
          >
            <Icon size={18} />
            <span>{name}</span>
          </NavLink>
        ))}
      </nav>

      <div className="sidebar-footer">
        <div className="profile-avatar">U</div>
        <div>
          <strong>Your Account</strong>
          <small>Workspace member</small>
        </div>
        <button
          type="button"
          className="logout-button"
          onClick={onLogout}
          aria-label="Sign out"
          title="Sign out"
        >
          <LogOut size={18} />
        </button>
      </div>
    </aside>
  );
}
