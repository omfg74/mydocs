import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { AuthContext } from "./auth";
import { AuthPage } from "./pages/AuthPage";
import { ApiError } from "./api";

describe("AuthPage", () => {
  it("renders login form", () => {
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
  });
});

describe("ApiError", () => {
  it("keeps server error details", () => {
    const error = new ApiError("CONFLICT", "Email is already registered", 409);
    expect(error.status).toBe(409);
    expect(error.message).toBe("Email is already registered");
  });
});
