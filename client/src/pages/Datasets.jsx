
import React, {
  useRef,
  useState,
  useContext,
  useEffect
} from "react";

import {
  Upload,
  UploadCloud,
  FileSpreadsheet,
  Search,
  Trash2,
  X,
  CheckCircle2,
  AlertCircle,
  Database,
  Eye
} from "lucide-react";

import { DatasetContext } from "../context/DatasetContext";
import { PageHeading } from "../components/Navigation";

import {
  uploadedDatasetService,
  workspaceService
} from "../services/api";

import "./Datasets.css";

function formatSize(bytes) {
  if (bytes < 1024) return `${bytes} B`;

  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(1)} KB`;
  }

  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export default function Datasets() {

  const {
    datasets,
    setDatasets,
    workspaces,
    setWorkspaces,
    dashboards,
    metrics
  } = useContext(DatasetContext);

  const [workspaceId, setWorkspaceId] = useState("");
  const [selectedDataset, setSelectedDataset] = useState(null);
  const [searchTerm, setSearchTerm] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [loading, setLoading] = useState(true);
  const [uploading, setUploading] = useState(false);
  const [isDragging, setIsDragging] = useState(false);
  const [retry, setRetry] = useState(0);

  const fileInputRef = useRef(null);

  const activeWorkspaceId = workspaces.some(
    workspace => String(workspace.id) === workspaceId
  )
    ? workspaceId
    : String(workspaces[0]?.id ?? "");

  // Load workspaces and previously saved datasets
  useEffect(() => {

    let active = true;

    async function loadSavedData() {

      setLoading(true);
      setError("");

      try {

        const savedWorkspaces =
          await workspaceService.getWorkspaces();

        const savedDatasets = await Promise.all(
          savedWorkspaces.map(workspace =>
            uploadedDatasetService.getDatasets(workspace.id)
          )
        );

        if (active) {
          setWorkspaces(savedWorkspaces);
          setDatasets(savedDatasets.flat());
        }

      } catch (err) {

        if (active) {
          setError(
            err.response?.data?.message ||
            "Unable to load saved datasets."
          );

          setDatasets([]);
          setWorkspaces([]);
        }

      } finally {

        if (active) setLoading(false);
      }
    }

    loadSavedData();

    return () => {
      active = false;
    };

  }, [setDatasets, setWorkspaces, retry]);

  // Upload CSV to Spring Boot
  async function handleFile(file) {

    setError("");
    setSuccess("");

    if (!file || uploading || loading) return;

    if (!activeWorkspaceId) {
      setError("Please create or select a workspace first.");
      return;
    }

    if (!file.name.toLowerCase().endsWith(".csv")) {
      setError("Please select a CSV file.");
      return;
    }

    if (file.size > 10 * 1024 * 1024) {
      setError("File size must not exceed 10 MB.");
      return;
    }

    setUploading(true);

    try {

      const savedDataset =
        await uploadedDatasetService.uploadCSV(
          activeWorkspaceId,
          file
        );

      setDatasets(previous => [
        savedDataset,
        ...previous
      ]);

      setSelectedDataset(savedDataset);

      setSuccess(
        `Dataset saved successfully in PostgreSQL. ` +
        `${savedDataset.rows.length} rows imported.`
      );

    } catch (err) {

      setError(
        err.response?.data?.message ||
        err.message ||
        "Dataset upload failed."
      );

    } finally {

      setUploading(false);

      if (fileInputRef.current) {
        fileInputRef.current.value = "";
      }
    }
  }

  function handleFileChange(event) {
    handleFile(event.target.files?.[0]);
  }

  function handleDrop(event) {

    event.preventDefault();
    setIsDragging(false);

    handleFile(event.dataTransfer.files?.[0]);
  }

  // Delete dataset from PostgreSQL
  async function deleteDataset(dataset) {

    if (uploading || loading) return;

    const referencedByMetric = metrics?.some(
      metric => metric.datasetId === dataset.id
    );

    const referencedByDashboard = dashboards?.some(
      dashboard => dashboard.widgets?.some(
        widget => widget.datasetId === dataset.id
      )
    );

    if (referencedByMetric || referencedByDashboard) {

      setError(
        "Remove the metrics or dashboard widgets " +
        "using this dataset before deleting it."
      );

      return;
    }

    if (!window.confirm(
      `Delete ${dataset.name} permanently?`
    )) return;

    setError("");
    setSuccess("");
    setUploading(true);

    try {

      await uploadedDatasetService.deleteDataset(
        dataset.workspaceId,
        dataset.id
      );

      setDatasets(previous =>
        previous.filter(item => item.id !== dataset.id)
      );

      if (selectedDataset?.id === dataset.id) {
        setSelectedDataset(null);
      }

      setSuccess("Dataset deleted from PostgreSQL.");

    } catch (err) {

      setError(
        err.response?.data?.message ||
        "Unable to delete the dataset."
      );

    } finally {
      setUploading(false);
    }
  }

  const filteredDatasets = datasets.filter(dataset =>
    dataset.name.toLowerCase()
      .includes(searchTerm.toLowerCase())
  );

  return (
    <div className="datasets-page">

      <PageHeading
        title="Datasets"
        description="Upload and manage your saved CSV datasets."
        action={
          <button
            className="ds-upload-button"
            disabled={loading || uploading || !activeWorkspaceId}
            onClick={() => fileInputRef.current?.click()}
          >
            <Upload size={17} />
            {uploading ? "Please wait..." : "Upload dataset"}
          </button>
        }
      />

      {/* Workspace selection */}
      <div style={{ marginBottom: 20 }}>

        <label htmlFor="dataset-workspace">
          Save dataset to workspace:
        </label>

        <select
          id="dataset-workspace"
          value={activeWorkspaceId}
          onChange={event => setWorkspaceId(event.target.value)}
          disabled={loading || uploading}
          style={{ marginLeft: 12, padding: 8 }}
        >
          {workspaces.length === 0 && (
            <option value="">No workspace available</option>
          )}

          {workspaces.map(workspace => (
            <option
              key={workspace.id}
              value={String(workspace.id)}
            >
              {workspace.name}
            </option>
          ))}
        </select>

      </div>

      <input
        ref={fileInputRef}
        type="file"
        accept=".csv,text/csv"
        hidden
        onChange={handleFileChange}
      />

      {loading && (
        <p role="status">Loading saved data from PostgreSQL...</p>
      )}

      {error && (
        <div className="ds-error" role="alert">
          <AlertCircle size={18} />
          <span>{error}</span>

          <button onClick={() => setRetry(value => value + 1)}>
            Retry
          </button>

          <button onClick={() => setError("")}>
            <X size={16} />
          </button>
        </div>
      )}

      {success && (
        <div
          role="status"
          style={{ color: "green", marginBottom: 16 }}
        >
          <CheckCircle2 size={18} />
          {" "}{success}
        </div>
      )}

      {/* CSV drop zone */}
      <div
        className={`ds-dropzone ${
          isDragging ? "ds-dropzone-active" : ""
        }`}
        onDragOver={event => {
          event.preventDefault();
          if (!loading && !uploading) setIsDragging(true);
        }}
        onDragLeave={() => setIsDragging(false)}
        onDrop={handleDrop}
      >

        <div className="ds-upload-icon">
          <UploadCloud size={27} />
        </div>

        <h2>Upload your CSV dataset</h2>

        <p>
          Drag and drop a CSV file or browse your computer.
        </p>

        <button
          className="ds-browse-button"
          disabled={loading || uploading || !activeWorkspaceId}
          onClick={() => fileInputRef.current?.click()}
        >
          {uploading ? "Processing..." : "Browse files"}
        </button>

        <span className="ds-file-hint">
          CSV files only · Maximum file size: 10 MB
        </span>

      </div>

      {/* Saved datasets */}
      <div className="ds-list-heading">

        <div>
          <h2>Your datasets</h2>
          <p>{datasets.length} datasets saved in PostgreSQL</p>
        </div>

        <label className="ds-search">

          <Search size={16} />

          <input
            type="search"
            placeholder="Search datasets..."
            value={searchTerm}
            onChange={event => setSearchTerm(event.target.value)}
          />

        </label>

      </div>

      {!loading && filteredDatasets.length === 0 ? (

        <div className="ds-empty">

          <Database size={32} />

          <h3>No datasets found</h3>

          <p>Upload a CSV file to get started.</p>

        </div>

      ) : (

        <div className="ds-table-wrap">

          <table className="ds-list-table">

            <thead>
              <tr>
                <th>Dataset</th>
                <th>Rows</th>
                <th>Columns</th>
                <th>File size</th>
                <th>Actions</th>
              </tr>
            </thead>

            <tbody>

              {filteredDatasets.map(dataset => (

                <tr key={dataset.id}>

                  <td>
                    <div className="ds-file-cell">

                      <div className="ds-file-icon">
                        <FileSpreadsheet size={19} />
                      </div>

                      <div>
                        <strong>{dataset.name}</strong>
                        <small>
                          {workspaces.find(
                            workspace =>
                              String(workspace.id) ===
                              String(dataset.workspaceId)
                          )?.name}
                        </small>

                        <small>
                          {new Date(dataset.uploadedAt)
                            .toLocaleString()}
                        </small>
                      </div>

                    </div>
                  </td>

                  <td>{dataset.rows.length}</td>
                  <td>{dataset.headers.length}</td>
                  <td>{formatSize(dataset.size)}</td>

                  <td>
                    <div className="ds-actions">

                      <button
                        title="Preview dataset"
                        onClick={() => setSelectedDataset(dataset)}
                      >
                        <Eye size={17} />
                      </button>

                      <button
                        className="ds-delete"
                        title="Delete dataset"
                        disabled={uploading}
                        onClick={() => deleteDataset(dataset)}
                      >
                        <Trash2 size={17} />
                      </button>

                    </div>
                  </td>

                </tr>

              ))}

            </tbody>

          </table>

        </div>

      )}

      {/* Dataset preview */}
      {selectedDataset && (

        <section className="ds-preview">

          <div className="ds-preview-heading">

            <div>
              <div className="ds-preview-title">

                <FileSpreadsheet size={19} />

                <h2>{selectedDataset.name}</h2>

                <span className="ds-loaded">
                  <CheckCircle2 size={13} />
                  Saved
                </span>

              </div>

              <p>
                Previewing the first{" "}
                {Math.min(8, selectedDataset.rows.length)}
                {" "}of{" "}
                {selectedDataset.rows.length} rows
              </p>
            </div>

            <button
              className="ds-close-preview"
              onClick={() => setSelectedDataset(null)}
            >
              <X size={18} />
            </button>

          </div>

          <div className="ds-preview-table-wrap">

            <table className="ds-preview-table">

              <thead>
                <tr>

                  <th>#</th>

                  {selectedDataset.headers.map((header, index) => (
                    <th key={index}>{header}</th>
                  ))}

                </tr>
              </thead>

              <tbody>

                {selectedDataset.rows.slice(0, 8).map(
                  (row, rowIndex) => (

                    <tr key={rowIndex}>

                      <td>{rowIndex + 1}</td>

                      {row.map((cell, cellIndex) => (

                        <td key={cellIndex}>
                          {cell === "" || cell == null ? "—" : cell}
                        </td>

                      ))}

                    </tr>

                  )
                )}

              </tbody>

            </table>

          </div>

          <div className="ds-preview-footer">

            <span>
              {selectedDataset.headers.length} columns
            </span>

            <span>
              {selectedDataset.rows.length} rows
            </span>

            <span>
              {formatSize(selectedDataset.size)}
            </span>

          </div>

        </section>

      )}

    </div>
  );
}
