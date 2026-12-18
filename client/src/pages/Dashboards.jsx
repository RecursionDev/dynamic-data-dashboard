import React, {
  useContext,
  useState
} from "react";

import {
  Link,
  useNavigate
} from "react-router-dom";

import {
  Plus,
  PanelsTopLeft,
  Trash2
} from "lucide-react";

import { DatasetContext } from "../context/DatasetContext";

import { dashboardService } from "../services/dashboardService";

import {
  PageHeading,
  EmptyState
} from "../components/Navigation";

export default function Dashboards() {

  const {
    dashboards,
    setDashboards,
    setServerDashboards,
    dashboardError
  } = useContext(DatasetContext);

  const navigate = useNavigate();

  const [deletingId, setDeletingId] = useState(null);

  const [error, setError] = useState("");

  // ========================================
  // CREATE DASHBOARD
  // ========================================

  function createDashboard() {
    navigate("/builder");
  }

  // ========================================
  // DELETE DASHBOARD
  // ========================================

  async function deleteDashboard(item) {

    if (deletingId !== null) return;

    const confirmed = window.confirm(

      item.persisted

        ? "Delete this saved dashboard and all its widgets?"

        : "Delete this browser draft?"

    );

    if (!confirmed) return;

    setError("");

    setDeletingId(item.id);

    try {

      if (item.persisted) {

        // Delete saved dashboard from PostgreSQL.

        await dashboardService.deleteDashboard(item.id);

        setServerDashboards(previous =>

          previous.filter(
            dashboard =>
              String(dashboard.id) !== String(item.id)
          )

        );

      } else {

        // Delete local dashboard draft.

        setDashboards(previous =>

          previous.filter(
            dashboard =>
              String(dashboard.id) !== String(item.id)
          )

        );

      }

    } catch (error) {

      console.error("Dashboard deletion failed:", error);

      setError(

        (
          error.response?.data?.message ||
          "Unable to delete dashboard."
        ) +

        " Some changes may already have been saved. Refresh before retrying."

      );

    } finally {

      setDeletingId(null);

    }
  }

  // ========================================
  // DASHBOARDS PAGE
  // ========================================

  return (

    <>

      <PageHeading

        title="Dashboards"

        description="Create, open and manage your saved dashboards and browser drafts."

        action={

          <button

            className="primary-button"

            onClick={createDashboard}

            disabled={
              deletingId !== null ||
              Boolean(dashboardError)
            }

          >

            <Plus size={17} />

            New dashboard

          </button>

        }

      />

      {dashboardError && (

        <div className="ds-error" role="alert">
          {dashboardError}
        </div>

      )}

      {error && (

        <div className="ds-error" role="alert">
          {error}
        </div>

      )}

      {dashboards.length === 0 ? (

        <EmptyState

          icon={PanelsTopLeft}

          title={
            dashboardError
              ? "Dashboard loading failed"
              : "No dashboards created"
          }

          description={
            dashboardError

              ? "Refresh the page to load your dashboards."

              : "Create your first dashboard and save it to see it here."
          }

        />

      ) : (

        <div className="data-list">

          {dashboards.map(item => (

            <div
              className="data-row"
              key={item.id}
            >

              <PanelsTopLeft />

              <div className="dashboard-row-info">

                <strong>{item.name}</strong>

                <small>

                  {item.persisted
                    ? "Saved in PostgreSQL"
                    : "Browser draft"}

                  {" · "}

                  {item.widgets?.length || 0} components

                  {item.updatedAt && (

                    <>

                      {" · Updated "}

                      {new Date(
                        item.updatedAt
                      ).toLocaleString()}

                    </>

                  )}

                </small>

              </div>

              {deletingId === item.id ? (

                <span>Deleting...</span>

              ) : (

                <Link to={`/builder/${item.id}`}>

                  Open dashboard

                </Link>

              )}

              <button

                className="dashboard-delete"

                onClick={() => deleteDashboard(item)}

                disabled={
                  deletingId !== null ||
                  Boolean(dashboardError && item.persisted)
                }

                aria-label={`Delete ${item.name}`}

                title="Delete dashboard"

              >

                <Trash2 size={16} />

              </button>

            </div>

          ))}

        </div>

      )}

    </>

  );

}