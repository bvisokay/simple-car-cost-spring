import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { expect, test, vi } from "vitest"
import { ApiError, type Limits } from "../api"
import { AppContext } from "../app-context"
import { CarForm } from "./CarForm"

const limits = {
  description: { min: 3, max: 60 },
  price: { min: 1, max: 250000 },
  miles: { min: 0, max: 350000 },
  link: { min: 0, max: 299 }
} as Limits

function show(onSubmit: () => Promise<void>) {
  const flash = vi.fn()
  render(
    <AppContext value={{ user: null, setUser: () => {}, limits, flash }}>
      <CarForm submitLabel="Add Car" reset onSubmit={onSubmit} />
    </AppContext>
  )
  return flash
}

async function fill(price: string) {
  await userEvent.type(screen.getByLabelText("Description"), "2020 Jeep")
  await userEvent.type(screen.getByLabelText("Price"), price)
  await userEvent.type(screen.getByLabelText("Miles"), "50000")
  await userEvent.click(screen.getByRole("button", { name: "Add Car" }))
}

test("sends numbers, then clears the form", async () => {
  const onSubmit = vi.fn().mockResolvedValue(undefined)
  show(onSubmit)
  await fill("20000")
  expect(onSubmit).toHaveBeenCalledWith({ description: "2020 Jeep", price: 20000, miles: 50000, link: "" })
  expect(screen.getByLabelText("Description")).toHaveValue("")
})

test("does not send values outside the limits", async () => {
  const onSubmit = vi.fn()
  show(onSubmit)
  await fill("250001")
  expect(onSubmit).not.toHaveBeenCalled()
  expect(screen.getByRole("alert")).toHaveTextContent("Enter 250,000 or less")
})

test("shows field errors from the server and keeps the input", async () => {
  const flash = show(vi.fn().mockRejectedValue(new ApiError(400, "Validation failed", [{ field: "link", message: "must be a web address" }])))
  await fill("20000")
  expect(await screen.findByRole("alert")).toHaveTextContent("must be a web address")
  expect(flash).toHaveBeenCalledWith("Validation failed")
  expect(screen.getByLabelText("Description")).toHaveValue("2020 Jeep")
})
