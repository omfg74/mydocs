import { FormEvent, useEffect, useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ApiError, api, type Document } from "../api";
import { useAuth } from "../auth";

export function DocumentListPage() {
  const { user, setUser } = useAuth();
  const navigate = useNavigate();
  const [query, setQuery] = useState("");
  const [documents, setDocuments] = useState<Document[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  async function load(search = query) {
    setLoading(true);
    setError(null);
    try {
      const page = await api.listDocuments(search);
      setDocuments(page.content);
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        setUser(null);
        navigate("/login");
        return;
      }
      setError(err instanceof ApiError ? err.message : "Не удалось загрузить документы");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void load("");
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function onSearch(event: FormEvent) {
    event.preventDefault();
    await load(query);
  }

  async function logout() {
    await api.logout();
    setUser(null);
    navigate("/login");
  }

  const empty = useMemo(() => !loading && documents.length === 0, [loading, documents]);

  return (
    <main className="page">
      <header className="topbar">
        <div>
          <h1>Документы</h1>
          <p className="muted">{user?.email}</p>
        </div>
        <button type="button" onClick={() => void logout()}>
          Выйти
        </button>
      </header>
      <form className="search" onSubmit={onSearch}>
        <input
          type="search"
          placeholder="Найти по названию"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
        <button className="primary" type="submit">
          Найти
        </button>
      </form>
      {error ? <p className="error">{error}</p> : null}
      {loading ? <p className="muted">Загрузка…</p> : null}
      {empty ? <p className="muted">Документов пока нет. Добавьте паспорт, диплом или другой скан.</p> : null}
      <ul className="doc-list">
        {documents.map((document) => (
          <li key={document.id}>
            <Link className="doc-card" to={`/documents/${document.id}`}>
              <strong>{document.title}</strong>
              <span className="muted">
                {document.files.length} файл(ов) · {new Date(document.createdAt).toLocaleString()}
              </span>
            </Link>
          </li>
        ))}
      </ul>
      <Link className="fab" to="/documents/new">
        Добавить
      </Link>
    </main>
  );
}
