import { lazy, Suspense, useEffect, useState } from "react"
import { IoSettings } from "react-icons/io5"
import { Link } from "react-router"
import { api, ApiError, type Car, type Settings } from "../api"
import { useApp } from "../app-context"
import { CarCard } from "../components/CarCard"
import { capitalize } from "../text"
import styles from "./pages.module.css"

// Chart.js is large and only needed here
const ScatterPlot = lazy(() => import("../components/ScatterPlot"))

export function ListPage() {
  const { user, flash } = useApp()
  const [data, setData] = useState<{ cars: Car[]; settings: Settings }>()
  const [error, setError] = useState("")

  useEffect(() => {
    let current = true
    Promise.all([api.cars(), api.settings()]).then(
      ([cars, settings]) => current && setData({ cars, settings }),
      e => current && setError(e.message)
    )
    return () => {
      current = false
    }
  }, [])

  async function remove(id: string) {
    try {
      await api.deleteCar(id)
      flash("Car removed")
    } catch (e) {
      // Already gone, e.g. deleted in another tab: just drop it from the list
      if (!(e instanceof ApiError && e.status === 404)) {
        flash("Could not remove car")
        return
      }
    }
    setData(d => d && { ...d, cars: d.cars.filter(car => car.id !== id) })
  }

  const cars = data?.cars
  return (
    <div className="section">
      <title>My List | Simple Car Cost</title>
      <div className={styles.listHeading}>
        <h1>{capitalize(user!.username)}&apos;s List</h1>
        {data && (
          <Link to="/settings" className={styles.badge}>
            <IoSettings aria-hidden />
            <span>
              Annual Miles: {data.settings.annualMiles.toLocaleString()}
              <br />
              Useful Miles: {data.settings.usefulMiles.toLocaleString()}
            </span>
          </Link>
        )}
      </div>
      <hr />
      {error && <p role="alert">{error}</p>}
      {cars?.length === 0 && <p>You have no cars in your list. <Link to="/create-item">Add a car</Link> to get started.</p>}
      {!!cars?.length && <p>You have {cars.length} {cars.length === 1 ? "car" : "cars"} in your list</p>}
      {cars && cars.length > 1 && (
        <Suspense>
          <div className={styles.plot}><ScatterPlot cars={cars} /></div>
          <hr />
        </Suspense>
      )}
      <ul>{cars?.map(car => <CarCard key={car.id} car={car} editPath={`/edit/${car.id}`} onDelete={() => void remove(car.id)} />)}</ul>
    </div>
  )
}
