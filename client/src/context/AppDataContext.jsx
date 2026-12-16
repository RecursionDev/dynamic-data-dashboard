import React, { createContext, useEffect, useState } from "react";

export const DatasetContext = createContext(null);

function loadFromStorage(key) {
  try {
    return JSON.parse(localStorage.getItem(key) || "[]");
  } catch (error) {
    console.error(`Unable to load ${key}`, error);
    return [];
  }
}

export function AppDataProvider({ children }) {
  const [datasets, setDatasets] = useState(() =>
    loadFromStorage("databoard_saved_datasets")
  );

  const [dashboards, setDashboards] = useState(() =>
    loadFromStorage("databoard_saved_dashboards")
  );

  const [metrics, setMetrics] = useState(() =>
    loadFromStorage("databoard_saved_metrics")
  );

  const [workspaces, setWorkspaces] = useState(() =>
    loadFromStorage("databoard_saved_workspaces")
  );

  const [selectedWorkspaceId, setSelectedWorkspaceId] = useState(null);

  useEffect(() => {
    const records = {
      databoard_saved_datasets: datasets,
      databoard_saved_dashboards: dashboards,
      databoard_saved_metrics: metrics,
      databoard_saved_workspaces: workspaces
    };

    Object.entries(records).forEach(([key, value]) => {
      try {
        localStorage.setItem(key, JSON.stringify(value));
      } catch (error) {
        console.error(`Unable to persist ${key}`, error);
      }
    });
  }, [datasets, dashboards, metrics, workspaces]);

  const value = {
    datasets,
    setDatasets,
    dashboards,
    setDashboards,
    metrics,
    setMetrics,
    workspaces,
    setWorkspaces,
    selectedWorkspaceId,
    setSelectedWorkspaceId
  };

  return (
    <DatasetContext.Provider value={value}>
      {children}
    </DatasetContext.Provider>
  );
}
