import { Link } from "react-router"
import { api } from "../api"
import { useApp } from "../app-context"
import { CarForm } from "../components/CarForm"
import styles from "./pages.module.css"

export function AddCarPage() {
  const { flash } = useApp()
  return (
    <div className="section">
      <title>Add Car | Simple Car Cost</title>
      <h1>Add Car</h1>
      <CarForm submitLabel="Add Car" reset onSubmit={async car => {
        await api.addCar(car)
        flash("Car Added")
      }} />
      <Link to="/list">&laquo; Go to list</Link>
      <div className={styles.quickImport}>
        Using the chrome extension? Visit the quick import page <Link to="/quick-import">here</Link>
      </div>
    </div>
  )
}
