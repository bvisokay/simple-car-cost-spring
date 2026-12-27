import { useState, type FormEvent } from "react"
import { Link } from "react-router"
import { api, ApiError } from "../api"
import { useApp } from "../app-context"
import { Field } from "../components/Field"

export function LoginPage() {
  const { setUser, flash } = useApp()
  const [username, setUsername] = useState("")
  const [password, setPassword] = useState("")
  const [submitted, setSubmitted] = useState(false)
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    setSubmitted(true)
    if (!username.trim() || !password) return
    setBusy(true)
    try {
      await api.login(username, password)
      flash("Welcome Back")
      // The route guard now sends the user to the dashboard
      setUser(await api.me())
    } catch (error) {
      flash(error instanceof ApiError ? error.message : "Something went wrong")
      setBusy(false)
    }
  }

  return (
    <section className="panel">
      <title>Log In | Simple Car Cost</title>
      <h1>Sign In</h1>
      <form onSubmit={e => void submit(e)} noValidate>
        <Field label="Username" autoComplete="username" autoFocus value={username} onChange={e => setUsername(e.target.value)}
          error={submitted && !username.trim() ? "Enter a username" : ""} />
        <Field label="Password" type="password" autoComplete="current-password" value={password} onChange={e => setPassword(e.target.value)}
          error={submitted && !password ? "Enter a password" : ""} />
        <button className="btn-wide" disabled={busy}>Sign In</button>
      </form>
      <p>Don&apos;t have an account? <Link to="/register">Sign up</Link></p>
    </section>
  )
}
