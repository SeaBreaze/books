import { Route, Routes } from "react-router-dom";
import { publicRoutes } from "./routes";

const AppRouter = () => {
  return (
    <Routes>
      {publicRoutes.map(({ path, Component }) => (
        <Route exact path={path} element={<Component />} key={path} />
      ))}
    </Routes>
  );
};

export default AppRouter;
