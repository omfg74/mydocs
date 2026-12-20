import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { ApiError, api, type Document } from "../api";
import { useAuth } from "../auth";

export function DocumentDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { setUser } = useAuth();
  const [document, setDocument] = useState<Document | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!id) {
      return;
    }
    void api
      .getDocument(id)
      .then(setDocument)
      .catch((err: unknown) => {
        if (err instanceof ApiError && err.status === 401) {
          setUser(null);
          navigate("/login");
          return;
        }
        setError(err instanceof ApiError ? err.message : "Документ не найден");
      });
  }, [id, navigate, setUser]);

  async function onDelete() {
    if (!id || !window.confirm("Удалить документ и все его файлы?")) {
      return;
    }
    setBusy(true);
    try {
      await api.deleteDocument(id);
      navigate("/");
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Не удалось удалить документ");
    } finally {
      setBusy(false);
    }
  }

  if (error && !document) {
    return (
      <main className="page">
        <p className="error">{error}</p>
        <Link to="/">К списку</Link>
      </main>
    );
  }

  if (!document) {
    return (
      <main className="page">
        <p className="muted">Загрузка…</p>
      </main>
    );
  }

  return (
    <main className="page">
      <header className="topbar">
        <Link to="/">Назад</Link>
        <button type="button" onClick={() => void onDelete()} disabled={busy}>
          Удалить
        </button>
      </header>
      <h1>{document.title}</h1>
      <p className="muted">{new Date(document.createdAt).toLocaleString()}</p>
      {error ? <p className="error">{error}</p> : null}
      <section className="files">
        {document.files.map((file) => {
          const url = api.fileUrl(document.id, file.id);
          const isPdf = file.contentType === "application/pdf";
          return (
            <article className="file-preview" key={file.id}>
              <h2>{file.originalFilename}</h2>
              {isPdf ? (
                <iframe title={file.originalFilename} src={url} sandbox="allow-same-origin" />
              ) : (
                <img alt={file.originalFilename} src={url} />
              )}
              <a className="button" href={url} download={file.originalFilename}>
                Скачать
              </a>
            </article>
          );
        })}
      </section>
    </main>
  );
}
