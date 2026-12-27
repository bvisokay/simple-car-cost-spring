import { useEffect, useState } from "react"
import { api, type Activity } from "../api"
import styles from "./pages.module.css"

const REFRESH_MS = 5000
const LABELS: Record<string, string> = {
  REGISTERED: "Registered",
  SIGNED_IN: "Signed in",
  PASSWORD_CHANGED: "Changed password",
  SETTINGS_UPDATED: "Updated settings",
  CAR_ADDED: "Added car",
  CAR_UPDATED: "Edited car",
  CAR_REMOVED: "Removed car"
}
const label = (type: string) => LABELS[type] ?? type

/** New compared with the old app: the activity log that insights-service builds from Kafka. */
export function InsightsPage() {
  const [activity, setActivity] = useState<Activity>()
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    let current = true
    const load = () =>
      api.activity().then(
        a => {
          if (!current) return
          setActivity(a)
          setFailed(false)
        },
        () => current && setFailed(true)
      )
    void load()
    // Events arrive through Kafka a moment after they happen
    const timer = setInterval(() => void load(), REFRESH_MS)
    return () => {
      current = false
      clearInterval(timer)
    }
  }, [])

  return (
    <div className="section">
      <title>Recent Activity | Simple Car Cost</title>
      <h1>Recent Activity</h1>
      <hr />
      {failed && <p role="alert">Activity is not available right now. The rest of the app is not affected.</p>}
      {activity && !activity.enabled && <p>Activity logging is turned off.</p>}
      {activity?.enabled && activity.recent.length === 0 && <p>Nothing yet. New activity shows up here after a few seconds.</p>}
      {!!activity?.counts.length && (
        <ul className={styles.counts}>
          {activity.counts.map(({ type, count }) => <li key={type}><strong>{count.toLocaleString()}</strong> {label(type)}</li>)}
        </ul>
      )}
      <ul className={styles.activity}>
        {activity?.recent.map(({ id, type, detail, occurredAt }) => (
          <li key={id}>
            <span>{label(type)}{detail && <>: <strong>{detail}</strong></>}</span>
            <time dateTime={occurredAt}>{new Date(occurredAt).toLocaleString()}</time>
          </li>
        ))}
      </ul>
    </div>
  )
}
