import type { AuthSession, TokenPair } from '@/types/auth'

const SESSION_KEY = 'shouka.auth.session'

export function readSession(): AuthSession | null {
  const raw = sessionStorage.getItem(SESSION_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as AuthSession
  } catch {
    sessionStorage.removeItem(SESSION_KEY)
    return null
  }
}

export function writeSession(tokens: TokenPair): AuthSession {
  const session: AuthSession = { ...tokens, storedAt: Date.now() }
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(session))
  return session
}

export function clearSession(): void {
  sessionStorage.removeItem(SESSION_KEY)
}
