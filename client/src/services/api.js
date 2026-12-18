import axios from "axios";

const BASE_URL = "http://localhost:8080/api";

// Axios configuration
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

// Clear stored authentication information
const clearAuth = () => {
  localStorage.removeItem("token");
  localStorage.removeItem("accessToken");
  localStorage.removeItem("user");
};

// Request interceptor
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

// Response interceptor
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

    // Initialize CSRF token
    await api.get("/auth/csrf");

    const response = await api.post("/auth/login", {
      email,
      password,
    });

    const token =
      response.data?.token ||
      response.data?.accessToken;

    if (typeof token === "string" && token) {
      localStorage.setItem("token", token);
      localStorage.setItem("accessToken", token);
    }

    localStorage.setItem(
      "user",
      JSON.stringify(response.data?.user || { email })
    );

    // Obtain CSRF token after login
    await api.get("/auth/csrf");

    return response.data;
  },

  // Signup
  signup: async (name, email, password) => {

    clearAuth();

    await api.get("/auth/csrf");

    const response = await api.post("/auth/signup", {
      username: name,
      email,
      password,
    });

    const token =
      response.data?.token ||
      response.data?.accessToken;

    if (typeof token === "string" && token) {
      localStorage.setItem("token", token);
      localStorage.setItem("accessToken", token);

      localStorage.setItem(
        "user",
        JSON.stringify({ name, email })
      );
    }

    await api.get("/auth/csrf");

    return response.data;
  },

  // Validate authentication with backend
  validate: async () => {
    const response = await api.get("/auth/validate");

    return response.data;
  },

  // Logout
  logout: async () => {
    try {
      await api.post("/auth/logout");
    } finally {
      clearAuth();
    }
  },

  // Local authentication indicator
  // Use validate() for actual server verification
  isAuthenticated: () => {
    return !!(
      localStorage.getItem("token") ||
      localStorage.getItem("accessToken") ||
      localStorage.getItem("user")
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
// DATASET API
// ========================================

export const datasetService = {

  // Upload CSV to Spring Boot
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

  // Get records from a dataset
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

    const response = await api.get(`/workspaces/${id}`);

    return response.data;
  },

  // Update workspace
  updateWorkspace: async (id, name, description = "") => {

    const response = await api.put(`/workspaces/${id}`, {
      name,
      description,
    });

    return response.data;
  },

  // Delete workspace
  deleteWorkspace: async (id) => {

    await api.delete(`/workspaces/${id}`);
  },
};

export const uploadedDatasetService = {

  uploadCSV: async (workspaceId, file) => {

    const formData = new FormData();

    formData.append("file", file);

    const response = await api.post(
      `/workspaces/${workspaceId}/uploads`,
      formData,
      {
        headers: {
          "Content-Type": undefined
        },
        timeout: 60000
      }
    );

    return response.data;
  },

  getDatasets: async (workspaceId) => {

    const response = await api.get(
      `/workspaces/${workspaceId}/uploads`
    );

    return response.data;
  },

  getDatasetById: async (workspaceId, datasetId) => {

    const response = await api.get(
      `/workspaces/${workspaceId}/uploads/${encodeURIComponent(datasetId)}`
    );

    return response.data;
  },

  deleteDataset: async (workspaceId, datasetId) => {

    await api.delete(
      `/workspaces/${workspaceId}/uploads/${encodeURIComponent(datasetId)}`
    );
  }

};

export default api;