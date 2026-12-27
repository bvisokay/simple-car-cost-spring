import { useRef, useState, type FormEvent } from "react"
import { api, ApiError } from "../api"
import { useApp } from "../app-context"
import { Field } from "../components/Field"

export function QuickImportPage() {
  const { flash } = useApp()
  const [line, setLine] = useState("")
  const [error, setError] = useState("")
  const [busy, setBusy] = useState(false)
  const input = useRef<HTMLInputElement>(null)

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!line.trim()) {
      setError("Enter a value")
      return
    }
    setBusy(true)
    try {
      await api.importCar(line)
      flash("Vehicle Added")
      setLine("")
      setError("")
    } catch (e) {
      const [field, message] = (e instanceof ApiError && Object.entries(e.fields)[0]) || []
      setError(!message ? "Could not add vehicle at this time" : field === "line" ? message : `${field} ${message}`)
    } finally {
      setBusy(false)
      input.current?.focus()
    }
  }

  return (
    <section className="panel wide">
      <title>Quick Import | Simple Car Cost</title>
      <h1 className="display">Quick Import</h1>
      <form onSubmit={e => void submit(e)}>
        <Field ref={input} label="Vehicle" placeholder="Description, price, miles, link" value={line} error={error}
          onChange={e => {
            setLine(e.target.value)
            setError("")
          }} />
        <button className="btn-wide" disabled={busy}>Go</button>
      </form>
    </section>
  )
}
