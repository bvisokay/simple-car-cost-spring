import { createContext, use, useCallback, useEffect, useMemo, useState, type ReactNode } from "react"
import { api, setSignedOutHandler, type Limits, type User } from "./api"

type AppContextValue = {
  /** undefined while the first check is running, null when signed out */
  user: User | null | undefined
  setUser: (user: User | null) => void
  limits: Limits | undefined
  flash: (message: string) => void
}

export const AppContext = createContext<AppContextValue | null>(null)

export function useApp(): AppContextValue {
  const value = use(AppContext)
  if (!value) throw new Error("useApp must be used inside AppProvider")
  return value
}

export function AppProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>()
  const [limits, setLimits] = useState<Limits>()
  const [message, setMessage] = useState({ id: 0, text: "" })

  const flash = useCallback((text: string) => setMessage(previous => ({ id: previous.id + 1, text })), [])

  useEffect(() => {
    setSignedOutHandler(() => setUser(null))
    // This first request also sets the CSRF cookie that later requests need.
    api.me().then(setUser, () => setUser(null))
    api.limits().then(setLimits, () => {})
  }, [])

  const value = useMemo(() => ({ user, setUser, limits, flash }), [user, limits, flash])

  return (
    <AppContext value={value}>
      {children}
      <div role="status">
        {message.text && (
          <div key={message.id} className="floating-alert">
            {message.text}
          </div>
        )}
      </div>
    </AppContext>
  )
}
