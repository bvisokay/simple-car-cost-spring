import { useState } from "react"
import { Link } from "react-router"
import { api, type CarInput, type Estimate } from "../api"
import { useApp } from "../app-context"
import { CarCard } from "./CarCard"
import { CarForm } from "./CarForm"
import styles from "./TestDrive.module.css"

type TestCar = Estimate & { id: string; createdAt: string }
const KEY = "tdCars"

function load(): TestCar[] {
  try {
    const stored: unknown = JSON.parse(localStorage.getItem(KEY) ?? "[]")
    return Array.isArray(stored) ? stored : []
  } catch {
    return []
  }
}

/** Try the calculator without an account. Cars are kept in this browser only. */
export function TestDrive() {
  const { flash } = useApp()
  const [cars, setCars] = useState(load)

  function save(next: TestCar[]) {
    setCars(next)
    localStorage.setItem(KEY, JSON.stringify(next))
  }

  async function add(input: CarInput) {
    const estimate = await api.estimate(input)
    // Not crypto.randomUUID(): browsers only offer it on https or localhost
    const id = `${Date.now()}-${Math.random()}`
    save([...load(), { ...estimate, id, createdAt: new Date().toISOString() }])
    flash("Car added")
  }

  return (
    <section className={styles.box}>
      <h2>Take it for a Spin - Enter Vehicle Details</h2>
      <CarForm submitLabel="Calculate" reset onSubmit={add} />
      <p className="small">
        Assumed driving of 15,000 miles per year and useful life of 150,000 miles. Customize these values by{" "}
        <Link to="/register">signing up</Link> for a free account and also gain the ability to access your listings across multiple devices.
      </p>
      {cars.length > 0 && (
        <ul className={styles.grid}>
          {cars.map(car => (
            <CarCard key={car.id} car={car} compact onDelete={() => save(load().filter(c => c.id !== car.id))} />
          ))}
        </ul>
      )}
    </section>
  )
}
