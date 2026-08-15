import { createContext, useContext } from "react";
import type { User } from "./api";

export type AuthState = {
  user: User | null;
  ready: boolean;
  setUser: (user: User | null) => void;
};

export const AuthContext = createContext<AuthState>({
  user: null,
  ready: false,
  setUser: () => undefined,
});

export function useAuth() {
  return useContext(AuthContext);
}
