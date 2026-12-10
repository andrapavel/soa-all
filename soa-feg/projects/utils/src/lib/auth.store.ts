export interface AuthSession {
  token: string;
  username: string;
  roles: string[];
  expiresAt: string;
}

// Dispatched on window whenever the user logs in or out, so every micro frontend can react
export const AUTH_CHANGED_EVENT = 'soa-auth-changed';

const STORAGE_KEY = 'soa_auth';

/**
 * JWT session kept in localStorage so it is shared by the shell and all remote apps
 * (they run on the same origin once loaded into the shell).
 */
export class AuthStore {

  static save(session: AuthSession): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
    window.dispatchEvent(new Event(AUTH_CHANGED_EVENT));
  }

  static clear(): void {
    if (localStorage.getItem(STORAGE_KEY) !== null) {
      localStorage.removeItem(STORAGE_KEY);
      window.dispatchEvent(new Event(AUTH_CHANGED_EVENT));
    }
  }

  static session(): AuthSession | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return null;
    }
    try {
      const session = JSON.parse(raw) as AuthSession;
      if (!session.token || new Date(session.expiresAt).getTime() <= Date.now()) {
        AuthStore.clear();
        return null;
      }
      return session;
    } catch {
      AuthStore.clear();
      return null;
    }
  }

  static token(): string | null {
    return AuthStore.session()?.token ?? null;
  }

  static isLoggedIn(): boolean {
    return AuthStore.session() !== null;
  }

  static hasRole(role: string): boolean {
    return AuthStore.session()?.roles?.includes(role) ?? false;
  }
}
