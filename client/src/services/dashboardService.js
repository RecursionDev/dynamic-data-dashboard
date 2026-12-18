import api from "./api";

const TYPES = {
  "Bar chart": "BAR_CHART",
  "Line chart": "LINE_CHART",
  "Pie chart": "PIE_CHART",
  "Data table": "TABLE"
};

function mapWidget(widget) {
  return {
    id: String(widget.id),
    persisted: true,
    name: Object.keys(TYPES).find(
      name => TYPES[name] === widget.widgetType
    ) || widget.title,
    title: widget.title,
    datasetId: widget.datasetId,
    xColumn: widget.groupByField || "",
    yColumn: widget.metricField || "",
    aggregationType: widget.aggregationType
  };
}

async function getWidgets(dashboardId) {
  const response = await api.get(
    `/widgets/dashboard/${dashboardId}`
  );

  return response.data.data;
}

function mapDashboard(dashboard, widgets) {
  return {
    id: String(dashboard.id),
    persisted: true,
    name: dashboard.title,
    description: dashboard.description,
    workspaceId: dashboard.workspaceId,
    createdAt: dashboard.createdAt,
    updatedAt: dashboard.updatedAt,
    widgets: widgets.map(mapWidget)
  };
}

function sameWidget(widget, payload) {
  return (
    widget.title === payload.title &&
    widget.widgetType === payload.widgetType &&
    widget.datasetId === payload.datasetId &&
    (widget.groupByField || "") ===
      (payload.groupByField || "") &&
    (widget.metricField || "") ===
      (payload.metricField || "") &&
    widget.aggregationType === payload.aggregationType
  );
}

export const dashboardService = {

  async getDashboards(workspaceId) {
    const response = await api.get(
      `/dashboards/workspace/${workspaceId}`
    );

    return Promise.all(
      response.data.map(async dashboard =>
        mapDashboard(
          dashboard,
          await getWidgets(dashboard.id)
        )
      )
    );
  },

  async saveDashboard(current, title, workspaceId, widgets) {

    const payload = {
      title,
      description:
        current?.description || "Dynamic data dashboard"
    };

    // Validate widget types before writing.
    for (const widget of widgets) {
      if (!TYPES[widget.name]) {
        throw new Error("Unsupported widget type.");
      }
    }

    const response = await api.get(
      `/dashboards/workspace/${workspaceId}`
    );

    const dashboards = response.data;

    let target;

    if (current?.persisted) {
      target = dashboards.find(
        d => String(d.id) === current.id
      );

      if (!target) {
        throw new Error("Saved dashboard not found.");
      }
    } else {
      const matches = dashboards.filter(
        d => d.title.trim().toLowerCase() ===
          title.trim().toLowerCase()
      );

      if (matches.length > 1) {
        throw new Error(
          "Multiple dashboards have this name. Open the correct dashboard first."
        );
      }

      target = matches[0];

      if (target && !window.confirm(
        "A dashboard with this name already exists. Save this draft as its layout?"
      )) {
        return null;
      }
    }

    const saved = target
      ? await api.put(`/dashboards/${target.id}`, payload)
      : await api.post(
          `/dashboards/workspace/${workspaceId}`,
          payload
        );

    const dashboard = saved.data;
    const existing = await getWidgets(dashboard.id);
    const used = new Set();

    for (const widget of widgets) {

      const isTable = widget.name === "Data table";
      const isCount =
        widget.name === "Pie chart" && !widget.yColumn;

      const request = {
        title: widget.title || widget.name,
        widgetType: TYPES[widget.name],
        dashboardId: dashboard.id,
        datasetId: widget.datasetId,
        groupByField: isTable ? null : widget.xColumn,
        metricField:
          isTable || isCount ? null : widget.yColumn,
        aggregationType:
          isTable || isCount
            ? "COUNT"
            : widget.aggregationType || "SUM"
      };

      let match = widget.persisted
        ? existing.find(
            item => String(item.id) === widget.id &&
              !used.has(item.id)
          )
        : null;

      if (!match) {
        match = existing.find(
          item =>
            !used.has(item.id) &&
            sameWidget(item, request)
        );
      }

      if (match) {
        if (!sameWidget(match, request)) {
          await api.put(`/widgets/${match.id}`, request);
        }

        used.add(match.id);

      } else {
        const created = await api.post("/widgets", request);
        used.add(created.data.data.id);
      }
    }

    // Remove obsolete widgets after saving the desired ones.
    for (const widget of existing) {
      if (!used.has(widget.id)) {
        await api.delete(`/widgets/${widget.id}`);
      }
    }

    return mapDashboard(
      dashboard,
      await getWidgets(dashboard.id)
    );
  },

  async deleteDashboard(id) {
    await api.delete(`/widgets/dashboard/${id}`);
    await api.delete(`/dashboards/${id}`);
  }
};