import { useMemo, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { Button, Form } from "react-bootstrap";
import makeRequest from "../api/makeRequest";
import { SERVER_URLS } from "../routes/serverLink";

const Register = () => {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const yandexTicket = useMemo(() => params.get("yandexTicket") || "", [params]);
  const [form, setForm] = useState({
    firstName: "",
    lastName: "",
    email: "",
    password: "",
    repeatPassword: "",
    profileOpen: false,
    consent: false,
    ageConfirmed: false,
  });
  const [error, setError] = useState("");

  const change = (event) => {
    const { name, value, type, checked } = event.target;
    setForm((prev) => ({
      ...prev,
      [name]: type === "checkbox" ? checked : value,
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError("");
    try {
      const response = yandexTicket
        ? await makeRequest({
            url: SERVER_URLS.AUTH.YANDEX_COMPLETE,
            method: "POST",
            data: { ...form, yandexTicket },
          })
        : await makeRequest({ url: SERVER_URLS.AUTH.REGISTER, method: "POST", data: form });
      localStorage.setItem("token", response.data.token);
      navigate("/library");
    } catch (e) {
      setError((e.response && e.response.data && e.response.data.message) || "Не удалось зарегистрироваться");
    }
  };

  return (
    <main className="container py-4" style={{ maxWidth: 520 }}>
      <h1 className="mb-3">Регистрация</h1>
      <Form onSubmit={handleSubmit}>
        <Form.Group className="mb-3">
          <Form.Label>Имя</Form.Label>
          <Form.Control required name="firstName" value={form.firstName} onChange={change} />
        </Form.Group>
        <Form.Group className="mb-3">
          <Form.Label>Фамилия</Form.Label>
          <Form.Control required name="lastName" value={form.lastName} onChange={change} />
        </Form.Group>
        <Form.Group className="mb-3">
          <Form.Label>Почта</Form.Label>
          <Form.Control required type="email" name="email" value={form.email} onChange={change} />
        </Form.Group>
        {yandexTicket ? null : (
          <>
            <Form.Group className="mb-3">
              <Form.Label>Пароль</Form.Label>
              <Form.Control required type="password" name="password" value={form.password} onChange={change} />
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Повторите пароль</Form.Label>
              <Form.Control required type="password" name="repeatPassword" value={form.repeatPassword} onChange={change} />
            </Form.Group>
          </>
        )}
        <Form.Group className="mb-3">
          <Form.Check
            type="switch"
            id="profile-open"
            name="profileOpen"
            checked={form.profileOpen}
            onChange={change}
            label={form.profileOpen ? "Открытый профиль" : "Закрытый профиль"}
          />
        </Form.Group>
        <Form.Check
          className="mb-2"
          required
          name="ageConfirmed"
          checked={form.ageConfirmed}
          onChange={change}
          label="Мне есть 14 лет, либо согласие даёт законный представитель"
        />
        <Form.Check
          className="mb-3"
          required
          name="consent"
          checked={form.consent}
          onChange={change}
          label={
            <span>
              Даю согласие на обработку персональных данных.{" "}
              <Link to="/consent">Открыть согласие</Link>
            </span>
          }
        />
        {error ? <p className="text-danger">{error}</p> : null}
        <Button type="submit">Зарегистрироваться</Button>
      </Form>
    </main>
  );
};

export default Register;
