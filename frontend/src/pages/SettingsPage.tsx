import { useEffect, useState, type FormEvent } from "react"
import { useNavigate } from "react-router"
import { api, ApiError, type Settings } from "../api"
import { useApp } from "../app-context"
import { Field } from "../components/Field"
import { checkNumber } from "../validation"
import styles from "./pages.module.css"

export function SettingsPage() {
  const { limits, flash } = useApp()
  const navigate = useNavigate()
  const [saved, setSaved] = useState<Settings>()
  const [annual, setAnnual] = useState("")
  const [useful, setUseful] = useState("")
  const [errors, setErrors] = useState<Partial<Record<string, string>>>({})
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let current = true
    api.settings().then(
      s => {
        if (!current) return
        setSaved(s)
        setAnnual(String(s.annualMiles))
        setUseful(String(s.usefulMiles))
      },
      () => current && flash("Could not load your settings")
    )
    return () => {
      current = false
    }
  }, [flash])

  async function submit(e: FormEvent) {
    e.preventDefault()
    const found = {
      annualMiles: checkNumber("annual miles", annual, limits?.annualMiles),
      usefulMiles: checkNumber("useful miles", useful, limits?.usefulMiles)
    }
    setErrors(found)
    if (found.annualMiles || found.usefulMiles) return
    const next = { annualMiles: Number(annual), usefulMiles: Number(useful) }
    if (next.annualMiles === saved?.annualMiles && next.usefulMiles === saved.usefulMiles) {
      flash("Nothing to update at this time")
      return
    }
    setBusy(true)
    try {
      await api.saveSettings(next)
      flash("Settings updated")
      navigate("/dashboard")
    } catch (error) {
      if (error instanceof ApiError) setErrors(error.fields)
      flash("Could not update settings")
      setBusy(false)
    }
  }

  return (
    <section className="panel">
      <title>Settings | Simple Car Cost</title>
      <h1>Update Settings</h1>
      <div className={styles.warning}>Caution: Updated settings will apply to all existing cars in your list.</div>
      <form onSubmit={e => void submit(e)} noValidate>
        <Field label="Annual Driving (Miles)" type="number" placeholder="Default: 15000" value={annual} error={errors.annualMiles}
          onChange={e => setAnnual(e.target.value)} />
        <Field label="Expected Useful Life (Miles)" type="number" placeholder="Default: 150000" value={useful} error={errors.usefulMiles}
          onChange={e => setUseful(e.target.value)} />
        <button className="btn-wide green" disabled={busy || !saved}>Save Updates</button>
      </form>
    </section>
  )
}
