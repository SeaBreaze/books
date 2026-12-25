import Login from "../pages/Login";
import Register from "../pages/Register";
import Privacy from "../pages/Privacy";
import Consent from "../pages/Consent";
import Library from "../pages/Library";

export const publicRoutes = [
  { path: "/", Component: Login },
  { path: "/register", Component: Register },
  { path: "/privacy", Component: Privacy },
  { path: "/consent", Component: Consent },
  { path: "/library", Component: Library },
];
