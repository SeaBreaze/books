import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Button, Card, Form } from "react-bootstrap";
import makeRequest from "../api/makeRequest";
import { validateLogin } from "../authValidation";
import { APK_URL, server, SERVER_URLS } from "../routes/serverLink";

const Login = () => {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [errors, setErrors] = useState({});
  const [error, setError] = useState("");

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");
    const nextErrors = validateLogin({ email, password });
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) return;
    try {
      const response = await makeRequest({
        url: SERVER_URLS.AUTH.LOGIN,
        method: "POST",
        data: { email: email.trim(), password },
      });
      localStorage.setItem("token", response.data.token);
      navigate("/library");
    } catch (e) {
      setError("Не удалось войти. Проверьте почту и пароль.");
    }
  };

  return (
    <main className="container py-5" style={{ maxWidth: 420 }}>
      <Card className="app-card">
        <Card.Body>
          <h1 className="mb-4">Вход</h1>
          <Form noValidate onSubmit={handleSubmit}>
            <Form.Group className="mb-3">
              <Form.Label>Почта</Form.Label>
              <Form.Control
                type="email"
                value={email}
                isInvalid={Boolean(errors.email)}
                onChange={(e) => setEmail(e.target.value)}
              />
              <Form.Control.Feedback type="invalid">{errors.email}</Form.Control.Feedback>
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Пароль</Form.Label>
              <Form.Control
                type="password"
                value={password}
                isInvalid={Boolean(errors.password)}
                onChange={(e) => setPassword(e.target.value)}
              />
              <Form.Control.Feedback type="invalid">{errors.password}</Form.Control.Feedback>
            </Form.Group>
            {error ? <p className="text-danger">{error}</p> : null}
            <Button type="submit" className="w-100">
              Войти
            </Button>
          </Form>
          <div className="mt-3">
            <Button variant="outline-secondary" className="w-100" href={server + SERVER_URLS.AUTH.YANDEX}>
              Войти через Яндекс ID
            </Button>
          </div>
          <div className="mt-4 text-center">
            <Button variant="link" as={Link} to="/register">
              Зарегистрироваться
            </Button>
          </div>
          <section className="mt-4 pt-3 border-top">
            <h2 className="h5 mb-3">Скачать APK</h2>
            <p className="text-secondary mb-3">Установите приложение на Android и войдите с той же почтой.</p>
            <Button variant="outline-primary" className="w-100" href={APK_URL}>
              Скачать APK
            </Button>
          </section>
        </Card.Body>
      </Card>
    </main>
  );
};

export default Login;
