import { useState, type FormEvent } from "react"
import { useNavigate } from "react-router"
import { api, ApiError } from "../api"
import { useApp } from "../app-context"
import { Field } from "../components/Field"
import { checkPassword } from "../validation"

export function ChangePasswordPage() {
  const { limits, flash } = useApp()
  const navigate = useNavigate()
  const [oldPassword, setOld] = useState("")
  const [newPassword, setNew] = useState("")
  const [errors, setErrors] = useState<Partial<Record<string, string>>>({})
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    const found = {
      oldPassword: oldPassword ? "" : "Enter your old password",
      newPassword: checkPassword(newPassword, limits?.password) || (newPassword === oldPassword ? "New and old password cannot match" : "")
    }
    setErrors(found)
    if (found.oldPassword || found.newPassword) return
    setBusy(true)
    try {
      await api.changePassword(oldPassword, newPassword)
      flash("Password updated")
      navigate("/dashboard")
    } catch (error) {
      if (error instanceof ApiError) setErrors(error.fields)
      flash("Password was not updated")
      setBusy(false)
    }
  }

  return (
    <section className="panel">
      <title>Change Password | Simple Car Cost</title>
      <h1>Update Password</h1>
      <form onSubmit={e => void submit(e)} noValidate>
        <Field label="Old Password" type="password" autoComplete="current-password" value={oldPassword} error={errors.oldPassword}
          onChange={e => setOld(e.target.value)} />
        <Field label="New Password" type="password" autoComplete="new-password" value={newPassword} error={errors.newPassword}
          onChange={e => setNew(e.target.value)} />
        <button className="btn-wide green" disabled={busy}>Update</button>
      </form>
    </section>
  )
}
