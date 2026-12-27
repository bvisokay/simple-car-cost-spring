import { HiOutlineClock, HiOutlineExternalLink } from "react-icons/hi"
import { IoMdCash } from "react-icons/io"
import { MdOutlineDelete, MdOutlineEdit, MdOutlinePriceChange, MdSpeed } from "react-icons/md"
import { Link } from "react-router"
import type { Estimate } from "../api"
import styles from "./CarCard.module.css"

export function formatTimeLeft(months: number | null): string {
  if (!months || months < 1) return "n/a"
  if (months > 12) return `~${(months / 12).toFixed(1)} years`
  return months === 1 ? "1 month" : `${months} months`
}

type Props = {
  car: Estimate & { createdAt: string }
  editPath?: string
  compact?: boolean
  onDelete: () => void
}

export function CarCard({ car, editPath, compact, onDelete }: Props) {
  const specs = [
    { title: "Price", Icon: IoMdCash, value: `$${car.price.toLocaleString()}` },
    { title: "Time Left", Icon: HiOutlineClock, value: formatTimeLeft(car.remainingMonths) },
    { title: "Miles", Icon: MdSpeed, value: car.miles <= 10 ? "New" : car.miles.toLocaleString() },
    {
      title: "CPRM",
      Icon: MdOutlinePriceChange,
      value: car.costPerRemainingMonth === null ? "n/a" : `$${Math.round(car.costPerRemainingMonth).toLocaleString()}`
    }
  ]
  return (
    <li className={`${styles.card} ${compact ? styles.compact : ""}`}>
      <div className={styles.header}>
        <h3>{car.description}</h3>
        <div className={styles.actions}>
          {editPath && (
            <Link to={editPath} className="icon-button" aria-label={`Edit ${car.description}`}><MdOutlineEdit /></Link>
          )}
          <button type="button" className="icon-button" aria-label={`Delete ${car.description}`} onClick={onDelete}>
            <MdOutlineDelete />
          </button>
        </div>
      </div>
      <div className={styles.specs}>
        {specs.map(({ title, Icon, value }) => (
          <div key={title} className={styles.spec}>
            <div className={styles.title}>{title}</div>
            <Icon aria-hidden />
            <p>{value}</p>
          </div>
        ))}
      </div>
      <div className={styles.footer}>
        <p>Car Added: {new Date(car.createdAt).toLocaleDateString()}</p>
        {car.link && (
          <a href={car.link} target="_blank" rel="noopener noreferrer">
            Visit Link <HiOutlineExternalLink aria-hidden />
          </a>
        )}
      </div>
    </li>
  )
}
