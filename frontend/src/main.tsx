import "@fontsource/oswald/latin-300.css"
import "@fontsource/oswald/latin-400.css"
import "@fontsource/oswald/latin-600.css"
import "./global.css"
import { StrictMode } from "react"
import { createRoot } from "react-dom/client"
import { BrowserRouter } from "react-router"
import { AppProvider } from "./app-context"
import { AppRoutes } from "./routes"

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <BrowserRouter>
      <AppProvider>
        <AppRoutes />
      </AppProvider>
    </BrowserRouter>
  </StrictMode>
)
