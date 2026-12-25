import "bootstrap/dist/css/bootstrap.min.css";
import "./index.css";
import { BrowserRouter } from "react-router-dom";
import AppRouter from "./routes/AppRouter";
import { ThemeProvider } from "./theme";
import ThemeToggle from "./ThemeToggle";

function App() {
  return (
    <ThemeProvider>
      <BrowserRouter>
        <header className="app-header">
          <span className="app-header-title">Домашняя библиотека</span>
          <ThemeToggle />
        </header>
        <AppRouter />
      </BrowserRouter>
    </ThemeProvider>
  );
}

export default App;
