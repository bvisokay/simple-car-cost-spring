import { Link } from "react-router"
import styles from "./pages.module.css"

export function NotFoundPage() {
  return (
    <div className={styles.notFound}>
      <title>Not Found | Simple Car Cost</title>
      <h1 className="display">Not Found</h1>
      <div>
        Head back to the <Link to="/">homepage</Link> for a fresh start.
      </div>
    </div>
  )
}
