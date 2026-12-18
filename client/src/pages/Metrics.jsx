import React, { useContext, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  Plus,
  X,
  Pencil,
  Trash2,
  Database,
  AlertCircle
} from "lucide-react";

import { DatasetContext } from "../context/DatasetContext";
import api from "../services/api";
import "./Metrics.css";

const OPERATIONS = ["SUM", "COUNT", "AVG", "MIN", "MAX"];

const normalizeOperation = operation =>
  operation === "AVERAGE" ? "AVG" : operation;

const endpoint = workspaceId =>
  `/workspaces/${workspaceId}/saved-metrics`;

const errorMessage = error =>
  error.response?.data?.message ||
  error.message ||
  "Something went wrong.";

async function loadSavedMetrics(workspaceKey) {
  if (!workspaceKey) return [];

  const results = await Promise.all(
    workspaceKey.split(",").map(async id => {
      const response = await api.get(endpoint(id));
      return response.data;
    })
  );

  return results.flat();
}

export default function Metrics() {
  const {
    datasets,
    workspaces = [],
    metrics: drafts,
    setMetrics
  } = useContext(DatasetContext);

  const [savedMetrics, setSavedMetrics] = useState([]);
  const [form, setForm] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [loadError, setLoadError] = useState("");
  const [message, setMessage] = useState("");
  const [retry, setRetry] = useState(0);

  const workspaceKey = [
    ...new Set(
      [
        ...workspaces.map(w => w.id),
        ...datasets.map(d => d.workspaceId)
      ]
        .filter(id => id != null)
        .map(String)
    )
  ].sort().join(",");

  useEffect(() => {
    let active = true;

    setLoading(true);
    setLoadError("");

    loadSavedMetrics(workspaceKey)
      .then(data => {
        if (active) setSavedMetrics(data);
      })
      .catch(error => {
        if (active) setLoadError(errorMessage(error));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [workspaceKey, retry]);

  const selectedDataset = datasets.find(
    d => d.id === form?.datasetId
  );

  const disabled = loading || busy || Boolean(loadError);

  const importableDrafts = (drafts || []).filter(metric =>
    datasets.some(
      d => d.id === metric.datasetId && d.workspaceId != null
    )
  );

  function changeForm(values) {
    setForm(previous => ({ ...previous, ...values }));
  }

  function openCreateForm() {
    setMessage("");
    setForm({
      name: "",
      datasetId: datasets[0]?.id || "",
      column: "",
      operation: "SUM"
    });
  }

  function openEditForm(metric) {
    setMessage("");
    setForm({ ...metric });
  }

  async function saveMetric(event) {
    event.preventDefault();

    if (disabled) return;

    if (!selectedDataset?.workspaceId || !form.name.trim()) {
      setMessage("Enter a name and select a valid dataset.");
      return;
    }

    const payload = {
      name: form.name.trim(),
      datasetId: form.datasetId,
      column: form.column,
      operation: normalizeOperation(form.operation)
    };

    setBusy(true);
    setMessage("");

    try {
      const url = endpoint(selectedDataset.workspaceId);

      const response = form.id
        ? await api.put(`${url}/${form.id}`, payload)
        : await api.post(url, payload);

      setSavedMetrics(previous =>
        form.id
          ? previous.map(metric =>
              metric.id === form.id
                ? response.data
                : metric
            )
          : [response.data, ...previous]
      );

      setForm(null);
      setMessage("Metric saved successfully in PostgreSQL.");
    } catch (error) {
      setMessage(errorMessage(error));
    } finally {
      setBusy(false);
    }
  }

  async function deleteMetric(metric) {
    if (disabled) return;
    if (!window.confirm("Delete this metric?")) return;

    setBusy(true);
    setMessage("");

    try {
      await api.delete(
        `${endpoint(metric.workspaceId)}/${metric.id}`
      );

      setSavedMetrics(previous =>
        previous.filter(item => item.id !== metric.id)
      );

      setMessage("Metric deleted successfully.");
    } catch (error) {
      setMessage(errorMessage(error));
    } finally {
      setBusy(false);
    }
  }

  // Migrate existing browser metrics without duplicating
  // metrics already saved in PostgreSQL.
  async function importDrafts() {
    if (disabled) return;

    setBusy(true);
    setMessage("");

    const completed = [];

    try {
      const existing = await loadSavedMetrics(workspaceKey);
      setSavedMetrics([...existing]);

      for (const draft of importableDrafts) {
        const dataset = datasets.find(
          d => d.id === draft.datasetId
        );

        const payload = {
          name: draft.name.trim(),
          datasetId: draft.datasetId,
          column: draft.column,
          operation: normalizeOperation(draft.operation)
        };

        const duplicate = existing.some(metric =>
          String(metric.workspaceId) ===
            String(dataset.workspaceId) &&
          metric.datasetId === payload.datasetId &&
          metric.name.trim().toLowerCase() ===
            payload.name.toLowerCase() &&
          metric.column === payload.column &&
          metric.operation === payload.operation
        );

        if (!duplicate) {
          const response = await api.post(
            endpoint(dataset.workspaceId),
            payload
          );

          existing.push(response.data);
          setSavedMetrics([...existing]);
        }

        completed.push(draft.id);
      }

      setMessage("Existing metrics saved in PostgreSQL.");
    } catch (error) {
      setMessage(errorMessage(error));
    } finally {
      // Remove only drafts confirmed to exist in the database.
      setMetrics(previous =>
        previous.filter(draft => !completed.includes(draft.id))
      );

      setBusy(false);
    }
  }

  const availableDatasets = form?.id
    ? datasets.filter(
        d => String(d.workspaceId) === String(form.workspaceId)
      )
    : datasets;

  return (
    <div className="metrics-page">
      <div className="page-heading">
        <div>
          <h1>Metrics</h1>
          <p>Define calculations using your uploaded datasets.</p>
        </div>

        <button
          className="metrics-add-button"
          onClick={openCreateForm}
          disabled={disabled || !datasets.length}
        >
          <Plus size={17} />
          Create metric
        </button>
      </div>

      <div className="metrics-notice">
        <Database size={18} />
        <span>
          Metrics are calculated by Spring Boot and their
          definitions are saved in PostgreSQL.
        </span>
      </div>

      {importableDrafts.length > 0 && (
        <div className="metrics-notice">
          <AlertCircle size={18} />
          <div>
            {importableDrafts.length} existing browser metrics
            are available to import.

            <div style={{ marginTop: 10 }}>
              <button
                className="metrics-add-button"
                onClick={importDrafts}
                disabled={disabled}
              >
                Save existing metrics to PostgreSQL
              </button>
            </div>
          </div>
        </div>
      )}

      {loading && <p>Loading saved metrics...</p>}

      {loadError && (
        <div className="metrics-form-error">
          {loadError}
          <button
            className="metrics-cancel-button"
            onClick={() => setRetry(value => value + 1)}
          >
            Retry
          </button>
        </div>
      )}

      {message && (
        <div className="metrics-notice" role="status">
          {message}
        </div>
      )}

      {form && (
        <section className="metrics-form-card">
          <div className="metrics-form-heading">
            <h3>{form.id ? "Edit metric" : "Create a metric"}</h3>

            <button
              className="metrics-form-close"
              onClick={() => setForm(null)}
              disabled={busy}
            >
              <X size={18} />
            </button>
          </div>

          <form onSubmit={saveMetric}>
            <div className="metrics-form-grid">

              <label className="metrics-field metrics-field-full">
                Metric name
                <input
                  value={form.name}
                  maxLength={60}
                  required
                  onChange={e =>
                    changeForm({ name: e.target.value })
                  }
                />
              </label>

              <label className="metrics-field">
                Dataset
                <select
                  value={form.datasetId}
                  required
                  onChange={e => changeForm({
                    datasetId: e.target.value,
                    column: ""
                  })}
                >
                  <option value="">Select dataset</option>

                  {availableDatasets.map(dataset => (
                    <option
                      key={dataset.id}
                      value={dataset.id}
                    >
                      {dataset.name}
                    </option>
                  ))}
                </select>
              </label>

              <label className="metrics-field">
                Calculation
                <select
                  value={form.operation}
                  onChange={e =>
                    changeForm({ operation: e.target.value })
                  }
                >
                  {OPERATIONS.map(operation => (
                    <option key={operation} value={operation}>
                      {operation === "AVG"
                        ? "AVERAGE"
                        : operation}
                    </option>
                  ))}
                </select>
              </label>

              <label className="metrics-field metrics-field-full">
                Column
                <select
                  value={form.column}
                  required
                  onChange={e =>
                    changeForm({ column: e.target.value })
                  }
                >
                  <option value="">Select column</option>

                  {selectedDataset?.headers?.map(header => (
                    <option key={header} value={header}>
                      {header}
                    </option>
                  ))}
                </select>
              </label>

            </div>

            <div className="metrics-form-actions">
              <button
                type="button"
                className="metrics-cancel-button"
                onClick={() => setForm(null)}
                disabled={busy}
              >
                Cancel
              </button>

              <button
                type="submit"
                className="metrics-save-button"
                disabled={disabled}
              >
                {busy ? "Saving..." : "Save metric"}
              </button>
            </div>
          </form>
        </section>
      )}

      <div className="metrics-toolbar">
        <div>
          <h2>Your metrics</h2>
          <p>{savedMetrics.length} saved metric(s)</p>
        </div>
        <span className="metrics-count">
          Calculated by backend
        </span>
      </div>

      {!datasets.length && (
        <div className="metrics-empty">
          <Database size={32} />
          <h3>Upload a dataset first</h3>
          <Link to="/datasets">Go to datasets</Link>
        </div>
      )}

      <div className="metrics-table-wrap">
        <table className="metrics-table">
          <thead>
            <tr>
              <th>Metric</th>
              <th>Dataset</th>
              <th>Column</th>
              <th>Calculation</th>
              <th>Result</th>
              <th>Actions</th>
            </tr>
          </thead>

          <tbody>
            {savedMetrics.map(metric => (
              <tr key={metric.id}>
                <td className="metrics-name-cell">
                  <strong>{metric.name}</strong>
                  <small>
                    Updated {new Date(
                      metric.updatedAt
                    ).toLocaleDateString()}
                  </small>
                </td>

                <td>
                  {datasets.find(
                    d => d.id === metric.datasetId
                  )?.name || "Dataset unavailable"}
                </td>

                <td>{metric.column}</td>

                <td>
                  <span className="metrics-operation">
                    {metric.operation === "AVG"
                      ? "AVERAGE"
                      : metric.operation}
                  </span>
                </td>

                <td className="metrics-result">
                  {metric.value == null
                    ? "—"
                    : Number(metric.value).toLocaleString(
                        undefined,
                        { maximumFractionDigits: 2 }
                      )}
                </td>

                <td>
                  <div className="metrics-row-actions">
                    <button
                      onClick={() => openEditForm(metric)}
                      disabled={disabled}
                      title="Edit metric"
                    >
                      <Pencil size={15} />
                    </button>

                    <button
                      className="metrics-delete"
                      onClick={() => deleteMetric(metric)}
                      disabled={disabled}
                      title="Delete metric"
                    >
                      <Trash2 size={15} />
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}