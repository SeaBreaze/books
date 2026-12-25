import { useEffect } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { Button } from "react-bootstrap";
import makeRequest from "../api/makeRequest";
import { SERVER_URLS } from "../routes/serverLink";
import ThemeToggle from "../ThemeToggle";

const Library = () => {
  const navigate = useNavigate();
  const [params] = useSearchParams();

  useEffect(() => {
    const token = params.get("token");
    if (token) localStorage.setItem("token", token);
    if (!localStorage.getItem("token")) navigate("/");
  }, [navigate, params]);

  const logout = () => {
    localStorage.removeItem("token");
    navigate("/");
  };

  const removeAccount = async () => {
    await makeRequest({ url: SERVER_URLS.AUTH.ME, method: "DELETE" });
    localStorage.removeItem("token");
    navigate("/");
  };

  return (
    <main className="container py-4">
      <h1>Библиотека</h1>
      <p>Вы вошли. Книги синхронизируются с этим аккаунтом.</p>
      <div className="mb-3">
        <ThemeToggle id="library-theme-switch" />
      </div>
      <Button className="me-2" variant="secondary" onClick={logout}>
        Выйти
      </Button>
      <Button variant="outline-danger" onClick={removeAccount}>
        Удалить аккаунт и данные
      </Button>
    </main>
  );
};

export default Library;
