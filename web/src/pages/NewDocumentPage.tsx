import { FormEvent, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ApiError, api } from "../api";
import { useAuth } from "../auth";

export function NewDocumentPage() {
  const navigate = useNavigate();
  const { setUser } = useAuth();
  const [title, setTitle] = useState("");
  const [files, setFiles] = useState<File[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (files.length === 0) {
      setError("Добавьте хотя бы одно фото или PDF");
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const created = await api.createDocument(title, files);
      navigate(`/documents/${created.id}`);
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        setUser(null);
        navigate("/login");
        return;
      }
      setError(err instanceof ApiError ? err.message : "Не удалось сохранить документ");
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="page">
      <header className="topbar">
        <Link to="/">Назад</Link>
        <h1>Новый документ</h1>
      </header>
      <form className="card" onSubmit={onSubmit}>
        <label>
          Название
          <input
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            placeholder="Паспорт, диплом…"
            required
            maxLength={255}
          />
        </label>
        <label>
          Файлы
          <input
            type="file"
            accept="image/jpeg,image/png,image/webp,application/pdf"
            multiple
            onChange={(event) => setFiles(Array.from(event.target.files ?? []))}
          />
        </label>
        <label>
          Сфотографировать
          <input
            type="file"
            accept="image/*"
            capture="environment"
            onChange={(event) => {
              const captured = Array.from(event.target.files ?? []);
              if (captured.length > 0) {
                setFiles((current) => [...current, ...captured]);
              }
            }}
          />
        </label>
        {files.length > 0 ? (
          <ul className="file-names">
            {files.map((file) => (
              <li key={`${file.name}-${file.size}`}>{file.name}</li>
            ))}
          </ul>
        ) : null}
        {error ? <p className="error">{error}</p> : null}
        <button className="primary" type="submit" disabled={busy}>
          {busy ? "Загрузка…" : "Сохранить"}
        </button>
      </form>
    </main>
  );
}
