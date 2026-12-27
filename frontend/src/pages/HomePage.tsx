import { Link } from "react-router"
import { CarImage } from "../components/CarImage"
import { TestDrive } from "../components/TestDrive"
import styles from "./pages.module.css"

export function HomePage() {
  return (
    <div className="narrow">
      <title>Home | Simple Car Cost</title>
      <h1 className="display">A Simple Way to Compare Vehicle Prices</h1>
      <div className={styles.lead}>
        <p>
          The typical vehicle listing is missing some very important information. Summarize a vehicle&apos;s price into a simple &ldquo;cost per
          remaining month&rdquo; based on how much driving you do and other basic assumptions.
        </p>
        <Link to="/register" className="btn cyan">Get Started</Link>
        <Link to="/overview" className="btn indigo">Learn More</Link>
      </div>
      <CarImage />
      <TestDrive />
    </div>
  )
}
