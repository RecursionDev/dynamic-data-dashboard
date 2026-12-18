import React, {
  useState,
  useEffect,
  useContext,
  useRef
} from "react";

import {
  useParams,
  useNavigate,
  useLocation
} from "react-router-dom";

import {
  BarChart3,
  LineChart,
  PieChart,
  Table2,
  Plus,
  X,
  Database,
  ChartNoAxesCombined,
  CheckCircle2,
  AlertCircle,
  PanelsTopLeft
} from "lucide-react";

import { DatasetContext } from "../context/DatasetContext";
import { dashboardService } from "../services/dashboardService";
import { PageHeading, EmptyState } from "../components/Navigation";

// ========================================
// DATASET AND CHART HELPERS
// ========================================

function rowValue(dataset, row, columnIndex) {
  return Array.isArray(row)
    ? row[columnIndex]
    : row?.[dataset.headers[columnIndex]];
}

function getNumericColumns(dataset) {
  if (!dataset) return [];

  return dataset.headers.filter((header, columnIndex) => {
    const values = dataset.rows
      .map(row => rowValue(dataset, row, columnIndex))
      .filter(
        raw =>
          String(raw ?? "").trim() !== "" &&
          Number.isFinite(Number(raw))
      );

    return (
      values.length > 0 &&
      values.length >= Math.ceil(dataset.rows.length * 0.5)
    );
  });
}

function chartPoints(dataset, xColumn, yColumn, type) {
  if (!dataset || !xColumn) return [];

  const xIndex = dataset.headers.indexOf(xColumn);
  const yIndex = dataset.headers.indexOf(yColumn);

  if (xIndex < 0) return [];

  // Pie chart using category counts

  if (type === "Pie chart" && yIndex < 0) {
    const counts = new Map();

    dataset.rows.forEach(row => {
      const label = String(
        rowValue(dataset, row, xIndex) ?? "(blank)"
      );

      counts.set(label, (counts.get(label) || 0) + 1);
    });

    return [...counts.entries()].map(([label, value]) => ({
      label,
      value
    }));
  }

  if (yIndex < 0) return [];

  // Pie chart using numeric totals

  if (type === "Pie chart") {
    const totals = new Map();

    dataset.rows.forEach(row => {
      const label = String(
        rowValue(dataset, row, xIndex) ?? "(blank)"
      );

      const value = Number(
        rowValue(dataset, row, yIndex)
      );

      if (Number.isFinite(value)) {
        totals.set(label, (totals.get(label) || 0) + value);
      }
    });

    return [...totals.entries()]
      .map(([label, value]) => ({ label, value }))
      .filter(item => item.value >= 0);
  }

  // Bar and line chart preview

  return dataset.rows
    .map((row, index) => ({
      label: String(
        rowValue(dataset, row, xIndex) ?? `Row ${index + 1}`
      ),
      value: Number(rowValue(dataset, row, yIndex))
    }))
    .filter(item => Number.isFinite(item.value))
    .slice(0, 40);
}

// ========================================
// CHART PREVIEW
// ========================================

function ChartPreview({ widget, dataset }) {

  if (!dataset) {
    return (
      <div className="widget-placeholder">
        <Database size={32} />
        <strong>Select a dataset</strong>
        <p>Choose an uploaded CSV dataset.</p>
      </div>
    );
  }

  // ========================================
  // DATA TABLE
  // ========================================

  if (widget.name === "Data table") {
    return (
      <div className="real-table-wrap">

        <table className="real-data-table">
          <thead>
            <tr>
              {dataset.headers.map((header, index) => (
                <th key={`${header}-${index}`}>
                  {header}
                </th>
              ))}
            </tr>
          </thead>

          <tbody>
            {dataset.rows.slice(0, 8).map((row, rowIndex) => (
              <tr key={rowIndex}>
                {dataset.headers.map((header, columnIndex) => (
                  <td key={`${header}-${columnIndex}`}>
                    {String(
                      rowValue(dataset, row, columnIndex) ?? ""
                    ) || "—"}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>

        <p className="chart-footnote">
          Showing {Math.min(8, dataset.rows.length)} of{" "}
          {dataset.rows.length.toLocaleString()} rows.
        </p>

      </div>
    );
  }

  const points = chartPoints(
    dataset,
    widget.xColumn,
    widget.yColumn,
    widget.name
  );

  if (
    !widget.xColumn ||
    (widget.name !== "Pie chart" && !widget.yColumn) ||
    points.length === 0
  ) {
    return (
      <div className="widget-placeholder">
        <ChartNoAxesCombined size={32} />
        <strong>Choose chart columns</strong>
        <p>Select the required columns to display your data.</p>
      </div>
    );
  }

  // ========================================
  // PIE CHART
  // ========================================

  if (widget.name === "Pie chart") {

    const total = points.reduce(
      (sum, point) => sum + point.value,
      0
    );

    if (total <= 0) {
      return (
        <div className="widget-placeholder">
          <strong>No positive values to chart</strong>
          <p>Choose positive numeric values or category counts.</p>
        </div>
      );
    }

    const colors = [
      "#2563eb",
      "#0f766e",
      "#d97706",
      "#64748b",
      "#0891b2",
      "#4f46e5",
      "#65a30d",
      "#c2410c"
    ];

    let offset = 0;

    const segments = points.slice(0, 8).map((point, index) => {
      const fraction = point.value / total;

      const segment = {
        ...point,
        fraction,
        offset,
        color: colors[index % colors.length]
      };

      offset += fraction;

      return segment;
    });

    return (
      <div className="pie-preview-layout">

        <svg
          viewBox="0 0 220 220"
          role="img"
          aria-label="Pie chart"
        >
          {segments.map((segment, index) => (
            <circle
              key={`${segment.label}-${index}`}
              cx="110"
              cy="110"
              r="78"
              fill="none"
              stroke={segment.color}
              strokeWidth="34"
              strokeDasharray={
                `${segment.fraction * 490.09} 490.09`
              }
              strokeDashoffset={-segment.offset * 490.09}
              transform="rotate(-90 110 110)"
            />
          ))}
        </svg>

        <div className="pie-legend">

          {segments.map((segment, index) => (
            <div key={`${segment.label}-${index}`}>
              <span style={{ background: segment.color }} />
              <span title={segment.label}>
                {segment.label}
              </span>
              <strong>
                {((segment.value / total) * 100).toFixed(1)}%
              </strong>
            </div>
          ))}

          {points.length > 8 && (
            <small>Showing the first 8 categories.</small>
          )}

        </div>

      </div>
    );
  }

  // ========================================
  // BAR AND LINE CHART
  // ========================================

  const width = 620;
  const height = 210;

  const padding = {
    top: 12,
    right: 14,
    bottom: 42,
    left: 42
  };

  const values = points.map(point => point.value);

  const minValue = Math.min(0, ...values);
  const maxValue = Math.max(0, ...values);
  const range = maxValue - minValue || 1;

  const xAt = index =>
    padding.left +
    (
      points.length === 1
        ? (width - padding.left - padding.right) / 2
        : (
            index * (width - padding.left - padding.right)
          ) / (points.length - 1)
    );

  const yAt = value =>
    padding.top +
    (
      (maxValue - value) *
      (height - padding.top - padding.bottom)
    ) / range;

  const barWidth = Math.max(
    5,
    Math.min(
      28,
      (
        (width - padding.left - padding.right) /
        points.length
      ) * 0.58
    )
  );

  const linePath = points
    .map(
      (point, index) =>
        `${index === 0 ? "M" : "L"} ${xAt(index)} ${yAt(point.value)}`
    )
    .join(" ");

  return (
    <div className="chart-svg-wrap">

      <svg
        viewBox={`0 0 ${width} ${height}`}
        role="img"
        aria-label={`${widget.name} preview`}
      >

        {[0, 1, 2, 3].map(index => {

          const y =
            padding.top +
            (
              index *
              (height - padding.top - padding.bottom)
            ) / 3;

          const value = maxValue - (index * range) / 3;

          return (
            <g key={index}>

              <line
                x1={padding.left}
                x2={width - padding.right}
                y1={y}
                y2={y}
                stroke="#e7edf5"
                strokeDasharray="4 4"
              />

              <text
                x={padding.left - 8}
                y={y + 4}
                textAnchor="end"
                fontSize="10"
                fill="#7b8798"
              >
                {value.toLocaleString(undefined, {
                  maximumFractionDigits: 1
                })}
              </text>

            </g>
          );
        })}

        {widget.name === "Bar chart" ? (

          points.map((point, index) => {

            const valueY = yAt(point.value);
            const zeroY = yAt(0);

            return (
              <rect
                key={index}
                x={xAt(index) - barWidth / 2}
                y={Math.min(valueY, zeroY)}
                width={barWidth}
                height={Math.max(1, Math.abs(zeroY - valueY))}
                rx="2"
                fill="#2563eb"
              >
                <title>
                  {point.label}: {point.value}
                </title>
              </rect>
            );
          })

        ) : (

          <>

            <path
              d={linePath}
              fill="none"
              stroke="#2563eb"
              strokeWidth="3"
              strokeLinecap="round"
              strokeLinejoin="round"
            />

            {points.map((point, index) => (
              <circle
                key={index}
                cx={xAt(index)}
                cy={yAt(point.value)}
                r="3.5"
                fill="#ffffff"
                stroke="#2563eb"
                strokeWidth="2"
              >
                <title>
                  {point.label}: {point.value}
                </title>
              </circle>
            ))}

          </>
        )}

        {points.map((point, index) => {

          if (
            points.length > 10 &&
            index % Math.ceil(points.length / 10) !== 0
          ) {
            return null;
          }

          return (
            <text
              key={index}
              x={xAt(index)}
              y={height - 13}
              textAnchor="middle"
              fontSize="10"
              fill="#718096"
            >
              {point.label.length > 11
                ? `${point.label.slice(0, 10)}…`
                : point.label}
            </text>
          );
        })}

      </svg>

      <p className="chart-footnote">
        Based on {points.length} rows with numeric values.
      </p>

    </div>
  );
}

// ========================================
// DASHBOARD BUILDER
// ========================================

export default function Builder() {

  const {
    dashboards,
    dashboardError
  } = useContext(DatasetContext);

  const { dashboardId } = useParams();

  const existingDashboard = dashboardId
    ? dashboards.find(
        item => String(item.id) === String(dashboardId)
      )
    : null;

  if (dashboardId && !existingDashboard) {
    return (
      <EmptyState
        icon={PanelsTopLeft}
        title={
          dashboardError
            ? "Unable to load dashboard"
            : "Dashboard not found"
        }
        description={
          dashboardError ||
          "Open an existing dashboard from the Dashboards page."
        }
      />
    );
  }

  return (
    <BuilderEditor
      key={dashboardId || "new"}
      existingDashboard={existingDashboard}
    />
  );
}

// ========================================
// DASHBOARD EDITOR
// ========================================

function BuilderEditor({ existingDashboard }) {

  const {
    datasets,
    workspaces,
    setDashboards,
    setServerDashboards,
    dashboardError
  } = useContext(DatasetContext);

  const navigate = useNavigate();

  const location = useLocation();

  const [title, setTitle] = useState(
    existingDashboard?.name || "Untitled dashboard"
  );

  const [widgets, setWidgets] = useState(
    () =>
      (existingDashboard?.widgets || []).map(widget => ({
        ...widget
      }))
  );

  const [saveMessage, setSaveMessage] = useState(
    location.state?.dashboardSaveMessage || ""
  );

  const [saveError, setSaveError] = useState("");

  const [saving, setSaving] = useState(false);

  const mounted = useRef(true);

  useEffect(() => {
    mounted.current = true;

    return () => {
      mounted.current = false;
    };
  }, []);

  // Saved dashboards use their own workspace datasets.

  const availableDatasets = existingDashboard?.persisted

    ? datasets.filter(
        dataset =>
          String(dataset.workspaceId) ===
          String(existingDashboard.workspaceId)
      )

    : datasets;

  const components = [
    { name: "Bar chart", icon: BarChart3 },
    { name: "Line chart", icon: LineChart },
    { name: "Pie chart", icon: PieChart },
    { name: "Data table", icon: Table2 }
  ];

  // ========================================
  // ADD WIDGET
  // ========================================

  function addWidget(name) {

    if (saving) return;

    const currentDataset = availableDatasets.find(
      dataset => dataset.id === widgets[0]?.datasetId
    );

    const firstDataset =
      currentDataset || availableDatasets[0];

    const numericColumns =
      getNumericColumns(firstDataset);

    const firstTextColumn =
      firstDataset?.headers?.find(
        header => !numericColumns.includes(header)
      );

    setWidgets(previous => [
      ...previous,
      {
        id: `${Date.now()}-${Math.random()}`,
        name,
        datasetId: firstDataset?.id || "",
        xColumn:
          firstTextColumn ||
          firstDataset?.headers?.[0] ||
          "",
        yColumn: numericColumns[0] || "",
        aggregationType:
          name === "Data table" ? "COUNT" : "SUM"
      }
    ]);

    setSaveMessage("");
  }

  // ========================================
  // UPDATE WIDGET
  // ========================================

  function updateWidget(id, changes) {

    if (saving) return;

    setWidgets(previous =>
      previous.map(widget =>
        widget.id === id
          ? { ...widget, ...changes }
          : widget
      )
    );

    setSaveMessage("");
  }

  // ========================================
  // REMOVE WIDGET
  // ========================================

  function removeWidget(id) {

    if (saving) return;

    setWidgets(previous =>
      previous.filter(item => item.id !== id)
    );

    setSaveMessage("");
  }

  // ========================================
  // SAVE DASHBOARD TO POSTGRESQL
  // ========================================

  async function saveDashboard() {

    if (saving || dashboardError) return;

    setSaveError("");
    setSaveMessage("");

    const cleanTitle = title.trim();

    if (!cleanTitle) {
      setSaveError("Enter a dashboard name.");
      return;
    }

    if (cleanTitle.length > 255) {
      setSaveError("Dashboard name is too long.");
      return;
    }

    if (widgets.length === 0) {
      setSaveError("Add at least one component.");
      return;
    }

    const selectedDatasets = widgets.map(widget =>
      availableDatasets.find(
        dataset => dataset.id === widget.datasetId
      )
    );

    if (
      selectedDatasets.some(
        dataset => !dataset || !dataset.workspaceId
      )
    ) {
      setSaveError(
        "Select an available dataset for every component."
      );
      return;
    }

    const workspaceId =
      Number(selectedDatasets[0].workspaceId);

    if (
      !Number.isSafeInteger(workspaceId) ||
      workspaceId <= 0 ||
      !workspaces.some(
        workspace => Number(workspace.id) === workspaceId
      )
    ) {
      setSaveError("The selected workspace is not available.");
      return;
    }

    if (
      selectedDatasets.some(
        dataset => Number(dataset.workspaceId) !== workspaceId
      )
    ) {
      setSaveError(
        "All widgets must use datasets from the same workspace."
      );
      return;
    }

    if (
      existingDashboard?.persisted &&
      Number(existingDashboard.workspaceId) !== workspaceId
    ) {
      setSaveError(
        "A saved dashboard cannot be moved to another workspace."
      );
      return;
    }

    // Validate all chart configurations.

    for (let index = 0; index < widgets.length; index++) {

      const widget = widgets[index];
      const dataset = selectedDatasets[index];

      if (
        !components.some(
          component => component.name === widget.name
        )
      ) {
        setSaveError("Unsupported widget type.");
        return;
      }

      if (widget.name === "Data table") continue;

      if (!dataset.headers.includes(widget.xColumn)) {
        setSaveError("Choose a valid X-axis for every chart.");
        return;
      }

      const pieCount =
        widget.name === "Pie chart" && !widget.yColumn;

      if (
        !pieCount &&
        !getNumericColumns(dataset).includes(widget.yColumn)
      ) {
        setSaveError("Choose a valid numeric column.");
        return;
      }

      if (
        widget.xColumn.length > 100 ||
        (widget.yColumn || "").length > 100
      ) {
        setSaveError("Chart column names are too long.");
        return;
      }
    }

    const normalizedWidgets = widgets.map(widget => ({
      ...widget,

      aggregationType:
        widget.name === "Data table" ||
        (widget.name === "Pie chart" && !widget.yColumn)

          ? "COUNT"

          : widget.aggregationType === "COUNT" &&
            widget.name === "Pie chart"

            ? "SUM"

            : widget.aggregationType || "SUM"
    }));

    setSaving(true);

    try {

      const record = await dashboardService.saveDashboard(
        existingDashboard,
        cleanTitle,
        workspaceId,
        normalizedWidgets
      );

      if (!record) return;

      // Update PostgreSQL-backed dashboards.

      setServerDashboards(previous => [
        record,

        ...previous.filter(
          item => String(item.id) !== String(record.id)
        )
      ]);

      // Remove the existing local draft only after success.

      if (
        existingDashboard &&
        !existingDashboard.persisted
      ) {

        setDashboards(previous =>
          previous.filter(
            item =>
              String(item.id) !==
              String(existingDashboard.id)
          )
        );

      }

      if (!mounted.current) return;

      setTitle(record.name);

      setWidgets(record.widgets || []);

      setSaveMessage("Dashboard saved in PostgreSQL.");

      if (
        String(existingDashboard?.id) !== String(record.id)
      ) {

        navigate(`/builder/${record.id}`, {
          replace: true,
          state: {
            dashboardSaveMessage:
              "Dashboard saved in PostgreSQL."
          }
        });

      }

    } catch (error) {

      console.error("Dashboard save failed:", error);

      if (mounted.current) {

        const detail =
          error.response?.data?.message ||
          error.message ||
          "Unable to save dashboard.";

        setSaveError(
          detail +
          " Some changes may already be saved. Review before retrying."
        );

      }

    } finally {

      if (mounted.current) {
        setSaving(false);
      }

    }
  }

  // ========================================
  // BUILDER INTERFACE
  // ========================================

  return (

    <>

      <PageHeading

        title="Dashboard Builder"

        description="Design charts and tables using your uploaded CSV datasets."

        action={

          <button
            className="primary-button"
            onClick={saveDashboard}
            disabled={saving || Boolean(dashboardError)}
          >
            {saving ? "Saving..." : "Save dashboard"}
          </button>

        }

      />

      {dashboardError && (
        <div className="ds-error" role="alert">
          <AlertCircle size={17} />
          {dashboardError}
        </div>
      )}

      {saveError && (
        <div className="ds-error" role="alert">
          <AlertCircle size={17} />
          {saveError}
        </div>
      )}

      {saveMessage && (
        <div className="save-success" role="status">
          <CheckCircle2 size={17} />
          {saveMessage}
        </div>
      )}

      <div className="builder">

        <aside className="builder-sidebar">

          <h3>Components</h3>

          <p>Click a component to add it to your dashboard.</p>

          {components.map(({ name, icon: Icon }) => (

            <button
              className="builder-component"
              key={name}
              disabled={saving}
              onClick={() => addWidget(name)}
            >
              <Icon size={18} />
              {name}
              <Plus size={15} />
            </button>

          ))}

          {availableDatasets.length === 0 && (
            <p className="builder-help">
              Upload a CSV file before adding charts.
            </p>
          )}

        </aside>

        <section className="builder-canvas">

          <input
            value={title}
            disabled={saving}
            aria-label="Dashboard title"
            onChange={event => {
              setTitle(event.target.value);
              setSaveMessage("");
            }}
          />

          {widgets.length === 0 ? (

            <EmptyState
              icon={PanelsTopLeft}
              title="Your dashboard is empty"
              description="Choose a component from the left panel."
            />

          ) : (

            <div className="widget-grid">

              {widgets.map(widget => {

                const Component =
                  components.find(
                    item => item.name === widget.name
                  )?.icon || Table2;

                const dataset =
                  availableDatasets.find(
                    item => item.id === widget.datasetId
                  );

                const numericColumns =
                  getNumericColumns(dataset);

                const isTable =
                  widget.name === "Data table";

                const isPie =
                  widget.name === "Pie chart";

                return (

                  <div
                    className="dashboard-widget"
                    key={widget.id}
                  >

                    <div className="widget-header">

                      <div>
                        <Component size={18} />
                        <strong>{widget.name}</strong>
                      </div>

                      <button
                        className="remove-widget"
                        disabled={saving}
                        aria-label={`Remove ${widget.name}`}
                        onClick={() => removeWidget(widget.id)}
                      >
                        <X size={17} />
                      </button>

                    </div>

                    <div className="widget-config">

                      <label>

                        Dataset

                        <select

                          value={widget.datasetId}

                          disabled={saving}

                          onChange={event => {

                            const nextDataset =
                              availableDatasets.find(
                                item =>
                                  item.id === event.target.value
                              );

                            const nextNumeric =
                              getNumericColumns(nextDataset);

                            const nextText =
                              nextDataset?.headers?.find(
                                header =>
                                  !nextNumeric.includes(header)
                              );

                            updateWidget(widget.id, {
                              datasetId: event.target.value,

                              xColumn:
                                nextText ||
                                nextDataset?.headers?.[0] ||
                                "",

                              yColumn: nextNumeric[0] || "",

                              aggregationType:
                                isTable ? "COUNT" : "SUM"
                            });

                          }}

                        >

                          <option value="">
                            Select dataset
                          </option>

                          {availableDatasets.map(item => (

                            <option
                              key={item.id}
                              value={item.id}
                            >
                              {item.name}
                            </option>

                          ))}

                        </select>

                      </label>

                      {dataset && !isTable && (

                        <div className="widget-axis-controls">

                          <label>

                            {isPie ? "Category" : "X-axis"}

                            <select

                              value={widget.xColumn}

                              disabled={saving}

                              onChange={event =>
                                updateWidget(widget.id, {
                                  xColumn: event.target.value
                                })
                              }

                            >

                              <option value="">
                                Select column
                              </option>

                              {dataset.headers.map(
                                (header, index) => (

                                  <option
                                    key={`${header}-${index}`}
                                    value={header}
                                  >
                                    {header}
                                  </option>

                                )
                              )}

                            </select>

                          </label>

                          <label>

                            {isPie
                              ? "Values (optional)"
                              : "Y-axis"}

                            <select

                              value={widget.yColumn}

                              disabled={saving}

                              onChange={event =>

                                updateWidget(widget.id, {

                                  yColumn: event.target.value,

                                  ...(isPie
                                    ? {
                                        aggregationType:
                                          event.target.value
                                            ? "SUM"
                                            : "COUNT"
                                      }
                                    : {})

                                })

                              }

                            >

                              <option value="">
                                {isPie
                                  ? "Count categories"
                                  : "Select numeric column"}
                              </option>

                              {numericColumns.map(header => (

                                <option
                                  key={header}
                                  value={header}
                                >
                                  {header}
                                </option>

                              ))}

                            </select>

                          </label>

                        </div>

                      )}

                    </div>

                    <ChartPreview
                      widget={widget}
                      dataset={dataset}
                    />

                  </div>

                );

              })}

            </div>

          )}

        </section>

      </div>

    </>

  );
}