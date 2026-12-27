import { render, screen } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { MemoryRouter } from "react-router"
import { expect, test, vi } from "vitest"
import { AppProvider } from "./app-context"
import { AppRoutes } from "./routes"

type Answer = [status: number, body?: unknown]

function open(path: string, answers: Record<string, Answer>) {
  const fetch = vi.fn(async (url: string, init: RequestInit) => {
    const [status, body] = answers[`${init.method} ${url}`] ?? [404, { detail: "no mock" }]
    return new Response(body === undefined ? null : JSON.stringify(body), { status })
  })
  vi.stubGlobal("fetch", fetch)
  render(<MemoryRouter initialEntries={[path]}><AppProvider><AppRoutes /></AppProvider></MemoryRouter>)
  return fetch
}

const ME: Answer = [200, { id: "1", username: "brad" }]
const SETTINGS: Answer = [200, { annualMiles: 15000, usefulMiles: 150000 }]

test("a signed-out visitor to a protected page lands on the home page", async () => {
  open("/list", { "GET /api/v1/users/me": [401, {}] })
  expect(await screen.findByText(/Take it for a Spin/i)).toBeInTheDocument()
})

test("a signed-in visitor skips the login page", async () => {
  open("/login", { "GET /api/v1/users/me": ME })
  expect(await screen.findByText("Welcome Brad")).toBeInTheDocument()
})

test("an empty list invites the user to add a car", async () => {
  open("/list", { "GET /api/v1/users/me": ME, "GET /api/v1/cars": [200, []], "GET /api/v1/users/me/settings": SETTINGS })
  expect(await screen.findByText(/You have no cars in your list/)).toBeInTheDocument()
})

test("an expired session sends the user home", async () => {
  open("/list", { "GET /api/v1/users/me": ME, "GET /api/v1/cars": [401, {}], "GET /api/v1/users/me/settings": [401, {}] })
  expect(await screen.findByText(/Take it for a Spin/i)).toBeInTheDocument()
})

test("deletes a car, sending the CSRF token", async () => {
  document.cookie = "XSRF-TOKEN=abc"
  const car = { id: "c1", description: "Jeep", price: 1000, miles: 5, link: null, createdAt: "2026-12-27T00:00:00Z", remainingMonths: null, costPerRemainingMonth: null }
  const fetch = open("/list", {
    "GET /api/v1/users/me": ME,
    "GET /api/v1/cars": [200, [car]],
    "GET /api/v1/users/me/settings": SETTINGS,
    "DELETE /api/v1/cars/c1": [204]
  })
  expect(await screen.findByText("You have 1 car in your list")).toBeInTheDocument()
  await userEvent.click(screen.getByRole("button", { name: "Delete Jeep" }))
  expect(await screen.findByText(/You have no cars/)).toBeInTheDocument()
  expect(fetch).toHaveBeenCalledWith("/api/v1/cars/c1", expect.objectContaining({ headers: { "X-XSRF-TOKEN": "abc" } }))
})

test("the test drive keeps cars in this browser", async () => {
  const estimate = { description: "Jeep", price: 20000, miles: 50000, link: null, remainingMonths: 80, costPerRemainingMonth: 250 }
  open("/", { "GET /api/v1/users/me": [401, {}], "POST /api/v1/estimates": [200, estimate] })
  await userEvent.type(await screen.findByLabelText("Description"), "Jeep")
  await userEvent.type(screen.getByLabelText("Price"), "20000")
  await userEvent.type(screen.getByLabelText("Miles"), "50000")
  await userEvent.click(screen.getByRole("button", { name: "Calculate" }))
  expect(await screen.findByText("~6.7 years")).toBeInTheDocument()
  expect(screen.getByText("$250")).toBeInTheDocument()
  expect(JSON.parse(localStorage.getItem("tdCars")!)).toHaveLength(1)
})

test("unknown addresses show the not found page", async () => {
  open("/nope", { "GET /api/v1/users/me": [401, {}] })
  expect(await screen.findByText("Not Found")).toBeInTheDocument()
})
