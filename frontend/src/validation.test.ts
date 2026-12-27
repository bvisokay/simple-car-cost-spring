import { expect, test } from "vitest"
import { checkLength, checkNumber, checkPassword, checkUsername } from "./validation"

test("numbers must be whole and inside the limit", () => {
  const limit = { min: 1, max: 250000 }
  expect(checkNumber("price", "250000", limit)).toBe("")
  expect(checkNumber("price", "250001", limit)).toBe("Enter 250,000 or less")
  expect(checkNumber("price", "0", limit)).toBe("Enter 1 or more")
  expect(checkNumber("price", "12.5", limit)).toBe("Enter a whole number")
  expect(checkNumber("price", "", limit)).not.toBe("")
})

test("text is measured without surrounding spaces, passwords with them", () => {
  expect(checkLength("description", " ab ", { min: 3, max: 60 })).toBe("Use at least 3 characters")
  expect(checkLength("link", "", { min: 0, max: 299 })).toBe("")
  expect(checkPassword("       x", { min: 8, max: 50 })).toBe("")
})

test("usernames are letters and numbers", () => {
  expect(checkUsername("jeep_fan")).toBe("Use only letters and numbers")
  expect(checkUsername("JeepFan1")).toBe("")
})

test("without limits from the server, only the basics are checked", () => {
  expect(checkNumber("price", "999999999")).toBe("")
})
