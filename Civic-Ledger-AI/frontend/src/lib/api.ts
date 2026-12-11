import axios from "axios";

export const TOKEN_KEY = "civicledger.token";
export const USER_KEY = "civicledger.user";

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || "/api",
  timeout: 30000,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const url = String(error?.config?.url || "");
    if (status === 401 && !url.includes("/auth/login")) {
      window.dispatchEvent(new Event("civicledger:unauthorized"));
    }
    return Promise.reject(error);
  }
);

export function errorMessage(error: unknown): string {
  const anyError = error as any;
  const response = anyError?.response;
  if (response?.data) {
    const data = response.data;
    if (typeof data === "string") return data;
    if (data.message) return data.message;
    if (data.detail) return data.detail;
    if (data.error) return data.error;
    if (data.errors && typeof data.errors === "object") {
      return Object.values(data.errors).join("; ");
    }
  }
  if (anyError?.message) return anyError.message;
  return "Something went wrong. Please try again.";
}
