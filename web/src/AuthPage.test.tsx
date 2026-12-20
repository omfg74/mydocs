import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { AuthContext } from "./auth";
import { AuthPage } from "./pages/AuthPage";
import { ApiError } from "./api";

vi.stubGlobal(
  "fetch",
  vi.fn(async () => ({
    ok: true,
    status: 200,
    headers: { get: () => "application/json" },
    json: async () => ({ open: false }),
  })),
);

describe("AuthPage", () => {
  it("renders login form", async () => {
    render(
      <AuthContext.Provider value={{ user: null, ready: true, setUser: () => undefined }}>
        <MemoryRouter>
          <AuthPage mode="login" />
        </MemoryRouter>
      </AuthContext.Provider>,
    );
    expect(screen.getByRole("heading", { name: "Вход" })).toBeInTheDocument();
    expect(screen.getByLabelText("Email")).toBeInTheDocument();
    expect(screen.getByLabelText("Пароль")).toBeInTheDocument();
    expect(await screen.findByText("Регистрация закрыта. Войдите существующим аккаунтом.")).toBeInTheDocument();
  });
});

describe("ApiError", () => {
  it("keeps server error details", () => {
    const error = new ApiError("CONFLICT", "Этот email уже зарегистрирован", 409);
    expect(error.status).toBe(409);
    expect(error.message).toBe("Этот email уже зарегистрирован");
  });
});
