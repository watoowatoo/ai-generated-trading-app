const TOKEN_KEY = 'tt_jwt';

let inMemoryToken: string | null = null;

/**
 * The JWT is held in memory for the lifetime of the tab and mirrored to
 * localStorage so a page refresh keeps the user signed in.
 */
export const tokenStore = {
  get(): string | null {
    if (inMemoryToken) return inMemoryToken;
    try {
      inMemoryToken = localStorage.getItem(TOKEN_KEY);
    } catch {
      inMemoryToken = null;
    }
    return inMemoryToken;
  },
  set(token: string): void {
    inMemoryToken = token;
    try {
      localStorage.setItem(TOKEN_KEY, token);
    } catch {
      /* storage unavailable - keep in memory only */
    }
  },
  clear(): void {
    inMemoryToken = null;
    try {
      localStorage.removeItem(TOKEN_KEY);
    } catch {
      /* ignore */
    }
  },
};
