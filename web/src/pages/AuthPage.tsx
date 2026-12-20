import { FormEvent, useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ApiError, api } from "../api";
import { useAuth } from "../auth";

type Mode = "login" | "register";

export function AuthPage({ mode }: { mode: Mode }) {
  const { setUser } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [registrationOpen, setRegistrationOpen] = useState(mode === "register");
  const isRegister = mode === "register";

  useEffect(() => {
    void api
      .registration()
      .then((status) => {
        setRegistrationOpen(status.open);
        if (mode === "register" && !status.open) {
          navigate("/login", { replace: true });
        }
      })
      .catch(() => setRegistrationOpen(false));
  }, [mode, navigate]);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const user = isRegister ? await api.register(email, password) : await api.login(email, password);
      setUser(user);
      navigate("/");
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Не удалось выполнить запрос");
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-page">
      <form className="card auth-card" onSubmit={onSubmit}>
        <h1>{isRegister ? "Регистрация" : "Вход"}</h1>
        <p className="muted">Личное хранилище фото и сканов документов.</p>
        <label>
          Email
          <input
            type="email"
            autoComplete="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            required
          />
        </label>
        <label>
          Пароль
          <input
            type="password"
            autoComplete={isRegister ? "new-password" : "current-password"}
            minLength={isRegister ? 12 : undefined}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            required
          />
        </label>
        {isRegister ? <p className="muted">Минимум 12 символов.</p> : null}
        {error ? <p className="error">{error}</p> : null}
        <button className="primary" type="submit" disabled={busy}>
          {busy ? "Подождите…" : isRegister ? "Создать аккаунт" : "Войти"}
        </button>
        {registrationOpen ? (
          <p className="muted">
            {isRegister ? "Уже есть аккаунт? " : "Нет аккаунта? "}
            <Link to={isRegister ? "/login" : "/register"}>
              {isRegister ? "Войти" : "Зарегистрироваться"}
            </Link>
          </p>
        ) : (
          <p className="muted">Регистрация закрыта. Войдите существующим аккаунтом.</p>
        )}
      </form>
    </main>
  );
}
