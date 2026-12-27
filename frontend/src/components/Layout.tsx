import { FaCar } from "react-icons/fa"
import { IoSettings } from "react-icons/io5"
import { Link, Outlet, useNavigate } from "react-router"
import { api } from "../api"
import { useApp } from "../app-context"
import styles from "./Layout.module.css"

export function Layout() {
  return (
    <div className="layout">
      <title>Simple Car Cost</title>
      <header className={styles.header}>
        <div className={styles.inner}>
          <Link to="/" className={styles.logo}>
            <FaCar aria-hidden /> SimpleCarCost
          </Link>
          <MainNav />
        </div>
      </header>
      <main>
        <Outlet />
      </main>
      <footer className={styles.footer}>
        <p>Copyright &copy; {new Date().getFullYear()} Simple Car Cost | All Rights Reserved</p>
      </footer>
    </div>
  )
}

function MainNav() {
  const { user, setUser, flash } = useApp()
  const navigate = useNavigate()

  async function logOut() {
    try {
      await api.logout()
    } catch {
      flash("Could not log out. Try again.")
      return
    }
    setUser(null)
    navigate("/")
  }

  if (user === undefined) return <nav className={styles.nav} />
  if (!user)
    return (
      <nav className={styles.nav}>
        <Link to="/login" className="btn">Log In</Link>
        <Link to="/register" className="btn teal">Register</Link>
      </nav>
    )
  return (
    <nav className={styles.nav}>
      <Link to="/dashboard" className="btn indigo">Dashboard</Link>
      <Link to="/create-item" className="btn cyan">Add Car</Link>
      <Link to="/list" className="btn teal">My List</Link>
      <button type="button" className="btn" onClick={() => void logOut()}>Log Out</button>
      <Link to="/settings" className={styles.settings} aria-label="Settings"><IoSettings /></Link>
    </nav>
  )
}
