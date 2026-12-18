import axios from "axios";

const BASE_URL = "/api";

// ========================================
// AXIOS CONFIGURATION
// ========================================

const api = axios.create({
  baseURL: BASE_URL,

  headers: {
    "Content-Type": "application/json",
  },

  timeout: 15000,

  withCredentials: true,
  withXSRFToken: true,

  xsrfCookieName: "XSRF-TOKEN",
  xsrfHeaderName: "X-XSRF-TOKEN",
});

// ========================================
// AUTHENTICATION HELPERS
// ========================================

const clearAuth = () => {
  localStorage.removeItem("token");
  localStorage.removeItem("accessToken");
  localStorage.removeItem("user");
};

const saveAuth = (data, fallbackUser) => {
  const token = data?.token || data?.accessToken;

  if (typeof token !== "string" || !token.trim()) {
    clearAuth();
    throw new Error("Authentication token not received from backend.");
  }

  localStorage.setItem("token", token);
  localStorage.setItem("accessToken", token);

  localStorage.setItem(
    "user",
    JSON.stringify(data?.user || fallbackUser)
  );
};

// ========================================
// REQUEST INTERCEPTOR
// ========================================

api.interceptors.request.use(
  (config) => {
    const token =
      localStorage.getItem("token") ||
      localStorage.getItem("accessToken");

    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    return config;
  },

  (error) => Promise.reject(error)
);

// ========================================
// RESPONSE INTERCEPTOR
// ========================================

api.interceptors.response.use(
  (response) => response,

  (error) => {
    if (error.response?.status === 401) {
      clearAuth();
    }

    return Promise.reject(error);
  }
);

// ========================================
// AUTHENTICATION API
// ========================================

export const authService = {

  // Login
  login: async (email, password) => {

    clearAuth();

    const response = await api.post("/auth/login", {
      email: email.trim(),
      password,
    });

    saveAuth(response.data, {
      email: email.trim(),
    });

    return response.data;
  },

  // Signup
  signup: async (name, email, password) => {

    clearAuth();

    const response = await api.post("/auth/signup", {
      username: name.trim(),
      email: email.trim(),
      password,
    });

    saveAuth(response.data, {
      name: name.trim(),
      email: email.trim(),
    });

    return response.data;
  },

  // Validate token with backend
  validate: async () => {

    const response = await api.get("/auth/validate");

    if (response.data?.valid === false) {
      clearAuth();
    }

    return response.data;
  },

  // Logout
  logout: async () => {
    clearAuth();
  },

  // Check whether a token exists
  isAuthenticated: () => {
    return !!(
      localStorage.getItem("token") ||
      localStorage.getItem("accessToken")
    );
  },

  // Get current user
  getCurrentUser: () => {
    try {
      const user = localStorage.getItem("user");

      return user ? JSON.parse(user) : null;

    } catch {
      return null;
    }
  },
};

// ========================================
// EXISTING DATASET API
// ========================================

export const datasetService = {

  // Upload CSV
  uploadCSV: async (datasetId, workspaceId, file) => {

    const formData = new FormData();

    formData.append("file", file);

    const response = await api.post(
      `/datasets/${encodeURIComponent(datasetId)}/import-csv`,
      formData,
      {
        params: {
          workspaceId,
        },

        headers: {
          "Content-Type": undefined,
        },

        timeout: 60000,
      }
    );

    return response.data;
  },

  // Get saved datasets
  getDatasets: async (workspaceId) => {

    const response = await api.get("/datasets", {
      params: {
        workspaceId,
      },
    });

    return response.data;
  },

  // Get dataset records
  getRecords: async (datasetId, workspaceId) => {

    const response = await api.get(
      `/datasets/${encodeURIComponent(datasetId)}/records`,
      {
        params: {
          workspaceId,
        },
      }
    );

    return response.data;
  },
};

// ========================================
// WORKSPACE API
// ========================================

export const workspaceService = {

  // Create workspace
  createWorkspace: async (name, description = "") => {

    const response = await api.post("/workspaces", {
      name,
      description,
    });

    return response.data;
  },

  // Get all workspaces
  getWorkspaces: async () => {

    const response = await api.get("/workspaces");

    return response.data;
  },

  // Get workspace by ID
  getWorkspaceById: async (id) => {

    const response = await api.get(
      `/workspaces/${id}`
    );

    return response.data;
  },

  // Update workspace
  updateWorkspace: async (id, name, description = "") => {

    const response = await api.put(
      `/workspaces/${id}`,
      {
        name,
        description,
      }
    );

    return response.data;
  },

  // Delete workspace
  deleteWorkspace: async (id) => {

    await api.delete(`/workspaces/${id}`);
  },
};

// ========================================
// POSTGRESQL UPLOADED DATASET API
// ========================================

export const uploadedDatasetService = {

  // Upload CSV to PostgreSQL
  uploadCSV: async (workspaceId, file) => {

    const formData = new FormData();

    formData.append("file", file);

    const response = await api.post(
      `/workspaces/${workspaceId}/uploads`,
      formData,
      {
        headers: {
          "Content-Type": undefined,
        },

        timeout: 60000,
      }
    );

    return response.data;
  },

  // Retrieve saved datasets
  getDatasets: async (workspaceId) => {

    const response = await api.get(
      `/workspaces/${workspaceId}/uploads`
    );

    return response.data;
  },

  // Retrieve dataset with rows
  getDatasetById: async (workspaceId, datasetId) => {

    const response = await api.get(
      `/workspaces/${workspaceId}/uploads/${encodeURIComponent(datasetId)}`
    );

    return response.data;
  },

  // Delete uploaded dataset
  deleteDataset: async (workspaceId, datasetId) => {

    await api.delete(
      `/workspaces/${workspaceId}/uploads/${encodeURIComponent(datasetId)}`
    );
  },
};

export default api;