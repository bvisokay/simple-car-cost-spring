import { useRef, useState, type FormEvent } from "react"
import { ApiError, type CarInput } from "../api"
import { useApp } from "../app-context"
import { checkLength, checkNumber } from "../validation"
import { Field } from "./Field"

type Values = Record<keyof CarInput, string>
type Errors = Partial<Record<string, string>>
const EMPTY: Values = { description: "", price: "", miles: "", link: "" }

type Props = {
  submitLabel: string
  submitClass?: string
  initial?: Values
  /** Clear the form after a successful submit */
  reset?: boolean
  onSubmit: (car: CarInput) => Promise<void>
}

/** The one car form, shared by add, edit and test drive so they cannot drift apart. */
export function CarForm({ submitLabel, submitClass = "", initial = EMPTY, reset, onSubmit }: Props) {
  const { limits, flash } = useApp()
  const [values, setValues] = useState(initial)
  const [errors, setErrors] = useState<Errors>({})
  const [saving, setSaving] = useState(false)
  const form = useRef<HTMLFormElement>(null)

  function check(name: keyof Values, value: string): string {
    if (name === "description") return checkLength("description", value, limits?.description)
    if (name === "link") return checkLength("link", value, limits?.link ?? { min: 0, max: Infinity })
    return checkNumber(name, value, limits?.[name])
  }

  function field(name: keyof Values) {
    return {
      name,
      value: values[name],
      error: errors[name],
      onChange: (e: { target: { value: string } }) => {
        const { value } = e.target
        setValues(v => ({ ...v, [name]: value }))
        setErrors(v => ({ ...v, [name]: check(name, value) }))
      }
    }
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    const found: Errors = {}
    for (const name of Object.keys(values) as (keyof Values)[]) found[name] = check(name, values[name])
    setErrors(found)
    if (Object.values(found).some(Boolean)) return

    setSaving(true)
    try {
      await onSubmit({
        description: values.description,
        price: Number(values.price),
        miles: Number(values.miles),
        link: values.link
      })
      if (reset) {
        setValues(EMPTY)
        setErrors({})
        form.current?.querySelector("input")?.focus()
      }
    } catch (error) {
      if (error instanceof ApiError) setErrors(error.fields)
      flash(error instanceof ApiError ? error.message : "Something went wrong")
    } finally {
      setSaving(false)
    }
  }

  return (
    <form ref={form} onSubmit={e => void submit(e)} noValidate>
      <Field label="Description" placeholder={`${new Date().getFullYear()} Jeep Wrangler`} {...field("description")} />
      <Field label="Price" type="number" placeholder="Enter a price" {...field("price")} />
      <Field label="Miles" type="number" placeholder="Enter miles" {...field("miles")} />
      <Field label="Link (optional)" inputMode="url" placeholder="Paste URL here" {...field("link")} />
      <button className={`btn-wide ${submitClass}`} disabled={saving}>{submitLabel}</button>
    </form>
  )
}
