import { useEffect, useState } from "react";
import { BrowserRouter, Route, Routes } from "react-router-dom";
import { ApiError, api, type User } from "./api";
import { AuthContext } from "./auth";
import { AuthPage } from "./pages/AuthPage";
import { DocumentDetailPage } from "./pages/DocumentDetailPage";
import { DocumentListPage } from "./pages/DocumentListPage";
import { NewDocumentPage } from "./pages/NewDocumentPage";
import { GuestRoute, ProtectedRoute } from "./routes";

export function App() {
  const [user, setUser] = useState<User | null>(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    void api
      .csrf()
      .then(() => api.me())
      .then(setUser)
      .catch((err: unknown) => {
        if (!(err instanceof ApiError && err.status === 401)) {
          console.error(err);
        }
        setUser(null);
      })
      .finally(() => setReady(true));
  }, []);

  return (
    <AuthContext.Provider value={{ user, ready, setUser }}>
      <BrowserRouter>
        <Routes>
          <Route element={<GuestRoute />}>
            <Route path="/login" element={<AuthPage mode="login" />} />
            <Route path="/register" element={<AuthPage mode="register" />} />
          </Route>
          <Route element={<ProtectedRoute />}>
            <Route path="/" element={<DocumentListPage />} />
            <Route path="/documents/new" element={<NewDocumentPage />} />
            <Route path="/documents/:id" element={<DocumentDetailPage />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AuthContext.Provider>
  );
}
