export type User = {
  id: string;
  email: string;
};

export type DocumentFile = {
  id: string;
  originalFilename: string;
  contentType: string;
  sizeBytes: number;
  sortOrder: number;
  createdAt: string;
};

export type Document = {
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string;
  files: DocumentFile[];
};

export type DocumentPage = {
  content: Document[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export class ApiError extends Error {
  code: string;
  status: number;

  constructor(code: string, message: string, status: number) {
    super(message);
    this.code = code;
    this.status = status;
  }
}

function readCookie(name: string): string | null {
  const prefix = `${name}=`;
  const parts = document.cookie.split(";").map((part) => part.trim());
  const match = parts.find((part) => part.startsWith(prefix));
  if (!match) {
    return null;
  }
  return decodeURIComponent(match.slice(prefix.length));
}

async function ensureCsrf(): Promise<string | null> {
  const existing = readCookie("XSRF-TOKEN");
  if (existing) {
    return existing;
  }
  await fetch("/api/v1/auth/csrf", { credentials: "include" });
  return readCookie("XSRF-TOKEN");
}

async function parseError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as { code?: string; message?: string };
    return new ApiError(body.code ?? "ERROR", body.message ?? response.statusText, response.status);
  } catch {
    return new ApiError("ERROR", response.statusText, response.status);
  }
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? "GET").toUpperCase();
  const headers = new Headers(init.headers);
  if (method !== "GET" && method !== "HEAD") {
    const csrf = await ensureCsrf();
    if (csrf) {
      headers.set("X-XSRF-TOKEN", csrf);
    }
  }
  if (init.body && !(init.body instanceof FormData) && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  const response = await fetch(path, {
    ...init,
    headers,
    credentials: "include",
  });
  if (response.status === 204) {
    return undefined as T;
  }
  if (!response.ok) {
    throw await parseError(response);
  }
  if (response.headers.get("content-type")?.includes("application/json")) {
    return (await response.json()) as T;
  }
  return undefined as T;
}

export const api = {
  csrf: () => request<{ headerName: string; cookieName: string }>("/api/v1/auth/csrf"),
  registration: () => request<{ open: boolean }>("/api/v1/auth/registration"),
  me: () => request<User>("/api/v1/auth/me"),
  register: (email: string, password: string) =>
    request<User>("/api/v1/auth/register", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),
  login: (email: string, password: string) =>
    request<User>("/api/v1/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),
  logout: () => request<void>("/api/v1/auth/logout", { method: "POST" }),
  listDocuments: (query = "", page = 0) =>
    request<DocumentPage>(`/api/v1/documents?q=${encodeURIComponent(query)}&page=${page}&size=50`),
  getDocument: (id: string) => request<Document>(`/api/v1/documents/${id}`),
  createDocument: (title: string, files: File[]) => {
    const body = new FormData();
    body.set("title", title);
    files.forEach((file) => body.append("files", file));
    return request<Document>("/api/v1/documents", { method: "POST", body });
  },
  deleteDocument: (id: string) => request<void>(`/api/v1/documents/${id}`, { method: "DELETE" }),
  fileUrl: (documentId: string, fileId: string) => `/api/v1/documents/${documentId}/files/${fileId}`,
};
