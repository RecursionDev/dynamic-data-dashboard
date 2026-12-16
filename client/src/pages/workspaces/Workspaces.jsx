import React, { useContext, useEffect, useState } from "react";
import {
  BriefcaseBusiness,
  PanelsTopLeft
} from "lucide-react";

import { DatasetContext } from "../../context/DatasetContext";
import api from "../../services/api";
import PageHeading from "../../components/layout/PageHeading";
import "./Workspaces.css";

export default function Workspaces() {
  const { dashboards, workspaces, setWorkspaces, selectedWorkspaceId, setSelectedWorkspaceId } = useContext(DatasetContext);

  const [workspaceName, setWorkspaceName] = useState("");
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deletingId, setDeletingId] = useState(null);

  useEffect(() => {
    let active = true;

    async function loadWorkspaces() {
      setLoading(true);
      setError("");

      try {
        const response = await api.get("/workspaces");
        const records = Array.isArray(response.data) ? response.data : [];

        if (active) {
          setWorkspaces(records);
          setSelectedWorkspaceId(currentId => {
            const stillExists = records.some(item => String(item.id) === String(currentId));
            return stillExists ? currentId : records[0]?.id ?? null;
          });
        }
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
            "Unable to load workspaces. Please check your login and backend connection."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    loadWorkspaces();

    return () => {
      active = false;
    };
  }, [setWorkspaces]);

  const selectedWorkspace = workspaces.find(
    item => String(item.id) === String(selectedWorkspaceId)
  );

  const assignedDashboards = selectedWorkspace
    ? dashboards.filter(
        dashboard =>
          String(dashboard.workspaceId) === String(selectedWorkspace.id)
      )
    : [];

  async function saveWorkspace(event) {
    event.preventDefault();

    const cleanName = workspaceName.trim();

    if (!cleanName) {
      setError("Enter a workspace name.");
      return;
    }

    const duplicate = workspaces.some(
      item =>
        String(item.id) !== String(editingId) &&
        item.name?.toLowerCase() === cleanName.toLowerCase()
    );

    if (duplicate) {
      setError("A workspace with this name already exists.");
      return;
    }

    setSaving(true);
    setError("");

    try {
      const payload = {
        name: cleanName,
        description: ""
      };

      if (editingId !== null) {
        const response = await api.put(`/workspaces/${editingId}`, payload);
        const updatedWorkspace = response.data;

        setWorkspaces(previous =>
          previous.map(item =>
            String(item.id) === String(editingId) ? updatedWorkspace : item
          )
        );

        setSelectedWorkspaceId(updatedWorkspace.id);
      } else {
        const response = await api.post("/workspaces", payload);
        const newWorkspace = response.data;

        setWorkspaces(previous => [...previous, newWorkspace]);
        setSelectedWorkspaceId(newWorkspace.id);
      }

      setWorkspaceName("");
      setEditingId(null);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to save workspace. Please try again."
      );
    } finally {
      setSaving(false);
    }
  }

  function startEdit(workspace) {
    setEditingId(workspace.id);
    setWorkspaceName(workspace.name);
    setError("");
  }

  function cancelEdit() {
    setEditingId(null);
    setWorkspaceName("");
    setError("");
  }

  async function deleteWorkspace(id) {
    if (!window.confirm("Delete this workspace?")) {
      return;
    }

    setDeletingId(id);
    setError("");

    try {
      await api.delete(`/workspaces/${id}`);

      setWorkspaces(previous =>
        previous.filter(item => String(item.id) !== String(id))
      );

      if (String(selectedWorkspaceId) === String(id)) {
        const remaining = workspaces.filter(item => String(item.id) !== String(id));
        setSelectedWorkspaceId(remaining[0]?.id ?? null);
      }

      if (editingId === id) {
        cancelEdit();
      }
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to delete workspace. It may contain dashboards."
      );
    } finally {
      setDeletingId(null);
    }
  }

  return (
    <>
      <PageHeading
        title="Workspaces"
        description="Organize your dashboards into separate workspaces."
      />

      <section className="workspace-create-card">
        <h3>{editingId !== null ? "Rename workspace" : "Create a workspace"}</h3>

        <form className="workspace-create-form" onSubmit={saveWorkspace}>
          <input
            type="text"
            value={workspaceName}
            onChange={event => {
              setWorkspaceName(event.target.value);
              setError("");
            }}
            placeholder="Enter workspace name"
            maxLength={100}
            disabled={saving}
          />

          <button
            type="submit"
            className="primary-button"
            disabled={saving}
          >
            {saving
              ? "Saving..."
              : editingId !== null
                ? "Save changes"
                : "Create workspace"}
          </button>

          {editingId !== null && (
            <button
              type="button"
              className="workspace-cancel-button"
              onClick={cancelEdit}
              disabled={saving}
            >
              Cancel
            </button>
          )}
        </form>

        {error && (
          <p className="workspace-error" role="alert">
            {error}
          </p>
        )}
      </section>

      <div className="workspace-layout">
        <section className="workspace-list-section">
          <div className="workspace-section-heading">
            <h3>Your workspaces</h3>
            <span>{workspaces.length} total</span>
          </div>

          {loading ? (
            <div className="workspace-empty">
              <strong>Loading workspaces...</strong>
            </div>
          ) : workspaces.length === 0 ? (
            <div className="workspace-empty">
              <BriefcaseBusiness size={28} />
              <strong>No workspaces yet</strong>
              <p>Create a workspace to start organizing your dashboards.</p>
            </div>
          ) : (
            <div className="workspace-list">
              {workspaces.map(workspace => {
                const dashboardCount = dashboards.filter(
                  dashboard =>
                    String(dashboard.workspaceId) === String(workspace.id)
                ).length;

                return (
                  <div
                    key={workspace.id}
                    className={`workspace-item ${
                      String(selectedWorkspaceId) === String(workspace.id) ? "active" : ""
                    }`}
                  >
                    <button
                      type="button"
                      className="workspace-select"
                      onClick={() => setSelectedWorkspaceId(workspace.id)}
                    >
                      <BriefcaseBusiness size={19} />
                      <span>
                        <strong>{workspace.name}</strong>
                        <small>{dashboardCount} dashboard(s)</small>
                      </span>
                    </button>

                    <div className="workspace-item-actions">
                      <button
                        type="button"
                        onClick={() => startEdit(workspace)}
                        title="Rename workspace"
                      >
                        Edit
                      </button>

                      <button
                        type="button"
                        className="workspace-delete"
                        onClick={() => deleteWorkspace(workspace.id)}
                        disabled={String(deletingId) === String(workspace.id)}
                        title="Delete workspace"
                      >
                        {String(deletingId) === String(workspace.id) ? "Deleting..." : "Delete"}
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </section>

        <section className="workspace-details-section">
          {!selectedWorkspace ? (
            <div className="workspace-empty workspace-details-empty">
              <BriefcaseBusiness size={28} />
              <strong>Select a workspace</strong>
              <p>Select a workspace to view its dashboards.</p>
            </div>
          ) : (
            <>
              <div className="workspace-section-heading">
                <div>
                  <h3>{selectedWorkspace.name}</h3>
                  <span>
                    {assignedDashboards.length} assigned dashboard(s)
                  </span>
                </div>
              </div>

              {assignedDashboards.length === 0 ? (
                <div className="workspace-empty">
                  <PanelsTopLeft size={28} />
                  <strong>No dashboards in this workspace</strong>
                  <p>
                    Dashboards assigned to this workspace will appear here.
                  </p>
                </div>
              ) : (
                <div className="workspace-dashboard-list">
                  {assignedDashboards.map(dashboard => (
                    <div
                      key={dashboard.id}
                      className="workspace-dashboard-item"
                    >
                      <span className="workspace-dashboard-icon">
                        <PanelsTopLeft size={18} />
                      </span>

                      <span className="workspace-dashboard-info">
                        <strong>{dashboard.name || dashboard.title}</strong>
                        <small>
                          {dashboard.widgets?.length || 0} components
                        </small>
                      </span>

                      <span className="workspace-assignment-status">
                        Assigned
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </>
          )}
        </section>
      </div>
    </>
  );
}
