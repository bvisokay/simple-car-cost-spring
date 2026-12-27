import { useEffect, useState, type FormEvent } from "react"
import { Link } from "react-router"
import { api, ApiError } from "../api"
import { useApp } from "../app-context"
import { Field } from "../components/Field"
import { checkEmail, checkPassword, checkUsername } from "../validation"

const CHECK_DELAY_MS = 800
const TAKEN = { username: "That username is already taken", email: "That email is already registered" }
type Name = "username" | "email" | "password"

export function RegisterPage() {
  const { limits, setUser, flash } = useApp()
  const [values, setValues] = useState({ username: "", email: "", password: "" })
  const [errors, setErrors] = useState<Partial<Record<string, string>>>({})
  const [busy, setBusy] = useState(false)
  const { username, email, password } = values

  const checks: Record<Name, () => string> = {
    username: () => checkUsername(username, limits?.username),
    email: () => checkEmail(email),
    password: () => checkPassword(password, limits?.password)
  }

  // Once typing stops, check the field. For username and email, also ask the server whether it is taken.
  function useDelayedCheck(name: Name) {
    useEffect(() => {
      if (!values[name]) return
      let current = true
      const timer = setTimeout(async () => {
        let error = checks[name]()
        if (!error && name !== "password") {
          // If this check fails, registering still reports a duplicate
          const available = await api.isAvailable(name, values[name]).catch(() => true)
          if (!available) error = TAKEN[name]
        }
        if (current) setErrors(e => ({ ...e, [name]: error }))
      }, CHECK_DELAY_MS)
      return () => {
        current = false
        clearTimeout(timer)
      }
    }, [values[name], limits])
  }
  useDelayedCheck("username")
  useDelayedCheck("email")
  useDelayedCheck("password")

  function field(name: Name) {
    return {
      name,
      value: values[name],
      error: errors[name],
      onChange: (e: { target: { value: string } }) => {
        const { value } = e.target
        setValues(v => ({ ...v, [name]: value }))
        setErrors(v => ({ ...v, [name]: "" }))
      }
    }
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    const found = { username: checks.username(), email: checks.email(), password: checks.password() }
    setErrors(found)
    if (Object.values(found).some(Boolean)) return
    setBusy(true)
    try {
      const user = await api.register(values)
      await api.login(username, password)
      flash("Welcome!")
      setUser(user)
    } catch (error) {
      if (error instanceof ApiError) setErrors(error.fields)
      flash(error instanceof ApiError ? error.message : "Something went wrong")
      setBusy(false)
    }
  }

  return (
    <section className="panel">
      <title>Register | Simple Car Cost</title>
      <h1>Register for a Free Account</h1>
      <form onSubmit={e => void submit(e)} noValidate>
        <Field label="Username" autoComplete="username" placeholder="Pick a username" {...field("username")} />
        <Field label="Email" type="email" autoComplete="email" placeholder="you@example.com" {...field("email")} />
        <Field label="Password" type="password" autoComplete="new-password" placeholder="Create a password" {...field("password")} />
        <button className="btn-wide teal" disabled={busy}>Sign Up</button>
      </form>
      <p>Already have an account? <Link to="/login">Log In</Link></p>
    </section>
  )
}
