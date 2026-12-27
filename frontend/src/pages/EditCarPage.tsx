import { useEffect, useState } from "react"
import { Link, useNavigate, useParams } from "react-router"
import { api, ApiError, type Car } from "../api"
import { useApp } from "../app-context"
import { CarForm } from "../components/CarForm"
import { NotFoundPage } from "./NotFoundPage"

export function EditCarPage() {
  const { id = "" } = useParams()
  const { flash } = useApp()
  const navigate = useNavigate()
  const [car, setCar] = useState<Car>()
  const [error, setError] = useState<ApiError>()

  useEffect(() => {
    let current = true
    api.car(id).then(loaded => current && setCar(loaded), e => current && setError(e))
    return () => {
      current = false
    }
  }, [id])

  // 400 means the id in the address is not a valid id at all
  if (error?.status === 404 || error?.status === 400) return <NotFoundPage />
  return (
    <div className="section">
      <title>Edit Car | Simple Car Cost</title>
      <Link to="/list">&laquo; Back to list</Link>
      <h1>Edit Car</h1>
      {error && <p role="alert">{error.message}</p>}
      {car && (
        <CarForm
          submitLabel="Submit Changes"
          submitClass="green"
          initial={{ description: car.description, price: String(car.price), miles: String(car.miles), link: car.link ?? "" }}
          onSubmit={async input => {
            if (input.description === car.description && input.price === car.price && input.miles === car.miles && input.link === (car.link ?? "")) {
              flash("Nothing to update")
              return
            }
            await api.updateCar(id, input)
            flash("Car successfully updated")
            navigate("/list")
          }}
        />
      )}
    </div>
  )
}
