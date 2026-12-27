export type Range = { min: number; max: number }
export type Limits = Record<"username" | "password" | "description" | "price" | "miles" | "link" | "annualMiles" | "usefulMiles", Range>
export type User = { id: string; username: string }
export type Settings = { annualMiles: number; usefulMiles: number }
export type CarInput = { description: string; price: number; miles: number; link: string }
export type Estimate = {
  description: string
  price: number
  miles: number
  link: string | null
  remainingMonths: number | null
  costPerRemainingMonth: number | null
}
export type Car = Estimate & { id: string; createdAt: string }
export type Activity = {
  enabled: boolean
  counts: { type: string; count: number }[]
  recent: { id: string; type: string; detail: string | null; occurredAt: string }[]
}

/** An error answer from the API (RFC 9457 problem details). */
export class ApiError extends Error {
  readonly status: number
  readonly fields: Record<string, string>

  constructor(status: number, detail: string, errors: { field: string; message: string }[] = []) {
    super(detail)
    this.status = status
    this.fields = Object.fromEntries(errors.map(e => [e.field, e.message]))
  }
}

let onSignedOut = () => {}
/** Called when a signed-in page gets a 401, e.g. because the 24-hour cookie expired. */
export function setSignedOutHandler(handler: () => void) {
  onSignedOut = handler
}

function csrfToken(): string {
  const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)
  return match ? decodeURIComponent(match[1]) : ""
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api/v1${path}`, {
      method,
      headers: {
        ...(body !== undefined && { "Content-Type": "application/json" }),
        ...(method !== "GET" && { "X-XSRF-TOKEN": csrfToken() })
      },
      body: body === undefined ? undefined : JSON.stringify(body)
    })
  } catch {
    throw new ApiError(0, "Could not reach the server. Try again.")
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}))
    if (response.status === 401 && path !== "/auth/login" && path !== "/users/me") onSignedOut()
    throw new ApiError(response.status, problem.detail ?? "Something went wrong", problem.errors)
  }
  return (response.status === 204 ? undefined : await response.json()) as T
}

export const api = {
  limits: () => request<Limits>("GET", "/limits"),
  me: () => request<User>("GET", "/users/me"),
  register: (body: { username: string; email: string; password: string }) => request<User>("POST", "/users", body),
  isAvailable: (field: "username" | "email", value: string) =>
    request<{ available: boolean }>("GET", `/users/availability?${field}=${encodeURIComponent(value)}`).then(r => r.available),
  login: (username: string, password: string) => request<void>("POST", "/auth/login", { username, password }),
  logout: () => request<void>("POST", "/auth/logout"),
  changePassword: (oldPassword: string, newPassword: string) => request<void>("PUT", "/users/me/password", { oldPassword, newPassword }),
  settings: () => request<Settings>("GET", "/users/me/settings"),
  saveSettings: (settings: Settings) => request<Settings>("PUT", "/users/me/settings", settings),
  estimate: (car: CarInput) => request<Estimate>("POST", "/estimates", car),
  cars: () => request<Car[]>("GET", "/cars"),
  car: (id: string) => request<Car>("GET", `/cars/${encodeURIComponent(id)}`),
  addCar: (car: CarInput) => request<Car>("POST", "/cars", car),
  updateCar: (id: string, car: CarInput) => request<Car>("PUT", `/cars/${encodeURIComponent(id)}`, car),
  deleteCar: (id: string) => request<void>("DELETE", `/cars/${encodeURIComponent(id)}`),
  importCar: (line: string) => request<Car>("POST", "/cars/import", { line }),
  activity: () => request<Activity>("GET", "/insights/activity")
}
