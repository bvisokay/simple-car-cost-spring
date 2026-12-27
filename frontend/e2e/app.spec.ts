import { expect, test } from "@playwright/test"

test("register, manage cars, and see the activity arrive through Kafka", async ({ page }) => {
  const errors: string[] = []
  page.on("pageerror", e => errors.push(e.message))
  const username = `e2e${Date.now()}`

  await page.goto("/register")
  await page.getByLabel("Username").fill(username)
  await page.getByLabel("Email").fill(`${username}@example.com`)
  await page.getByLabel("Password").fill("password1")
  await page.getByRole("button", { name: "Sign Up" }).click()
  await expect(page).toHaveURL("/dashboard")

  // A new user has no cars. The old app failed here.
  await page.getByRole("link", { name: "My List", exact: true }).click()
  await expect(page.getByText("You have no cars in your list.")).toBeVisible()

  await page.getByRole("link", { name: "Add Car", exact: true }).click()
  for (const [description, price, miles] of [["2020 Jeep Wrangler", "20000", "50000"], ["Honda Fit", "9000", "60000"]]) {
    await page.getByLabel("Description").fill(description)
    await page.getByLabel("Price").fill(price)
    await page.getByLabel("Miles").fill(miles)
    await page.getByLabel(/^Link/).fill("example.com/car")
    await page.getByRole("button", { name: "Add Car" }).click()
    await expect(page.getByLabel("Description")).toHaveValue("")
  }

  await page.getByRole("link", { name: "My List", exact: true }).click()
  await expect(page.getByText("You have 2 cars in your list")).toBeVisible()
  await expect(page.getByText("$250", { exact: true })).toBeVisible()
  await expect(page.getByRole("img", { name: /Price compared/ })).toBeVisible()
  await page.waitForTimeout(1200) // let the chart animation finish
  await page.screenshot({ path: "test-results/list.png", fullPage: true })

  await page.getByRole("link", { name: "Edit Honda Fit" }).click()
  await page.getByLabel("Price").fill("8000")
  await page.getByRole("button", { name: "Submit Changes" }).click()
  await expect(page.getByText("$8,000", { exact: true })).toBeVisible()
  await page.getByRole("button", { name: "Delete Honda Fit" }).click()
  await expect(page.getByText("You have 1 car in your list")).toBeVisible()

  await page.goto("/quick-import")
  await page.getByLabel("Vehicle").fill("Kia Soul, 7000, 70000, https://example.com/soul")
  await page.getByRole("button", { name: "Go" }).click()
  await expect(page.getByText("Vehicle Added")).toBeVisible()

  await page.goto("/insights")
  await expect(page.getByText("Added car: 2020 Jeep Wrangler")).toBeVisible({ timeout: 20_000 })
  await expect(page.getByText("Removed car: Honda Fit")).toBeVisible({ timeout: 20_000 })
  await page.screenshot({ path: "test-results/insights.png", fullPage: true })

  await page.goto("/settings")
  await expect(page.getByLabel("Annual Driving (Miles)")).toHaveValue("15000")
  await page.getByLabel("Annual Driving (Miles)").fill("12000")
  await page.getByRole("button", { name: "Save Updates" }).click()
  await expect(page).toHaveURL("/dashboard")

  await page.goto("/change-password")
  await page.getByLabel("Old Password").fill("password1")
  await page.getByLabel("New Password").fill("password2")
  await page.getByRole("button", { name: "Update" }).click()
  await expect(page).toHaveURL("/dashboard")

  await page.getByRole("button", { name: "Log Out" }).click()
  await expect(page.getByText(/Take it for a Spin/)).toBeVisible()
  await page.goto("/login")
  await page.getByLabel("Username").fill(username)
  await page.getByLabel("Password").fill("password2")
  await page.getByRole("button", { name: "Sign In" }).click()
  await expect(page).toHaveURL("/dashboard")
  expect(errors).toEqual([])
})

test("test drive works without an account and survives a reload", async ({ page }) => {
  await page.goto("/")
  await page.getByLabel("Description").fill("2020 Jeep Wrangler")
  await page.getByLabel("Price").fill("20000")
  await page.getByLabel("Miles").fill("50000")
  await page.getByRole("button", { name: "Calculate" }).click()
  await expect(page.getByText("~6.7 years")).toBeVisible()
  await page.reload()
  await expect(page.getByText("~6.7 years")).toBeVisible()
  await page.waitForTimeout(1000)
  await page.screenshot({ path: "test-results/home.png", fullPage: true })
  await page.setViewportSize({ width: 375, height: 700 })
  await page.screenshot({ path: "test-results/home-mobile.png", fullPage: true })
})
