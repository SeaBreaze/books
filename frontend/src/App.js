import "bootstrap/dist/css/bootstrap.min.css";
import "./index.css";
import { BrowserRouter } from "react-router-dom";
import { Navbar } from "react-bootstrap";
import AppRouter from "./routes/AppRouter";
import { ThemeProvider } from "./theme";
import ThemeToggle from "./ThemeToggle";

function App() {
  return (
    <ThemeProvider>
      <BrowserRouter>
        <Navbar className="app-header px-3 d-flex justify-content-between align-items-center">
          <Navbar.Brand href="/" className="app-header-title">
            Домашняя библиотека
          </Navbar.Brand>
          <ThemeToggle />
        </Navbar>
        <AppRouter />
      </BrowserRouter>
    </ThemeProvider>
  );
}

export default App;
