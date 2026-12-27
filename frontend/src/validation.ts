import type { Range } from "./api"

/*
 * Early feedback only: the server validates everything again. The limits themselves come from the server
 * (Limits.java). If they have not loaded, these checks pass and the server decides.
 */

export function checkLength(label: string, value: string, limit?: Range): string {
  const length = value.trim().length
  if (!length) return limit?.min === 0 ? "" : `Enter a ${label}`
  if (limit && length < limit.min) return `Use at least ${limit.min} characters`
  if (limit && length > limit.max) return `Use at most ${limit.max} characters`
  return ""
}

export function checkNumber(label: string, value: string, limit?: Range): string {
  if (!value.trim()) return `Enter a value for ${label}`
  const number = Number(value)
  if (!Number.isInteger(number)) return "Enter a whole number"
  if (limit && number < limit.min) return `Enter ${limit.min.toLocaleString()} or more`
  if (limit && number > limit.max) return `Enter ${limit.max.toLocaleString()} or less`
  return ""
}

export function checkUsername(value: string, limit?: Range): string {
  if (value.trim() && !/^[a-z0-9]+$/i.test(value.trim())) return "Use only letters and numbers"
  return checkLength("username", value, limit)
}

export function checkEmail(value: string): string {
  return /^\S+@\S+$/.test(value.trim()) ? "" : "Enter a valid email address"
}

export function checkPassword(value: string, limit?: Range): string {
  // Not trimmed: spaces are part of a password
  if (!value) return "Enter a password"
  if (limit && value.length < limit.min) return `Use at least ${limit.min} characters`
  if (limit && value.length > limit.max) return `Use at most ${limit.max} characters`
  return ""
}
