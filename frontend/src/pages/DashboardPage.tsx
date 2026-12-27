import { IoIosBulb, IoIosCog, IoIosList, IoIosPulse, IoIosRefreshCircle, IoMdAddCircle } from "react-icons/io"
import { Link } from "react-router"
import { useApp } from "../app-context"
import { capitalize } from "../text"
import styles from "./pages.module.css"

const ITEMS = [
  { to: "/create-item", text: "Add Car", Icon: IoMdAddCircle },
  { to: "/list", text: "View your list", Icon: IoIosList },
  { to: "/settings", text: "Update your settings", Icon: IoIosCog },
  { to: "/change-password", text: "Update your password", Icon: IoIosRefreshCircle },
  { to: "/insights", text: "Recent activity", Icon: IoIosPulse },
  { to: "/overview", text: "Learn More", Icon: IoIosBulb }
]

export function DashboardPage() {
  const { user } = useApp()
  return (
    <div className="section">
      <title>Dashboard | Simple Car Cost</title>
      <h1>Welcome {capitalize(user!.username)}</h1>
      <hr />
      {ITEMS.map(({ to, text, Icon }) => (
        <Link key={to} to={to} className={styles.dashboardItem}>
          <Icon aria-hidden /> {text}
        </Link>
      ))}
    </div>
  )
}
