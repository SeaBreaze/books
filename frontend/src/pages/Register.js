import { useEffect, useMemo, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { Button, Card, Form } from "react-bootstrap";
import makeRequest from "../api/makeRequest";
import { validateRegister } from "../authValidation";
import { SERVER_URLS } from "../routes/serverLink";

const DRAFT_KEY = "homeLibraryRegisterDraft";
const EMPTY_FORM = {
  firstName: "",
  lastName: "",
  email: "",
  password: "",
  repeatPassword: "",
  profileOpen: false,
  consent: false,
  ageConfirmed: false,
};

const readDraft = () => {
  try {
    const raw = sessionStorage.getItem(DRAFT_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" ? parsed : null;
  } catch (e) {
    return null;
  }
};

const writeDraft = (draft) => {
  try {
    sessionStorage.setItem(DRAFT_KEY, JSON.stringify(draft));
  } catch (e) {}
};

const Register = () => {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const yandexTicket = useMemo(() => params.get("yandexTicket") || "", [params]);
  const draft = useMemo(() => readDraft(), []);
  const [form, setForm] = useState(() => ({ ...EMPTY_FORM, ...(draft && draft.form) }));
  const [errors, setErrors] = useState(() => (draft && draft.errors) || {});
  const [error, setError] = useState(() => (draft && draft.error) || "");

  useEffect(() => {
    writeDraft({ form, errors, error });
  }, [form, errors, error]);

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
    const nextErrors = validateRegister(form, { yandexTicket });
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) return;
    try {
      const payload = {
        ...form,
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        email: form.email.trim(),
      };
      const response = yandexTicket
        ? await makeRequest({
            url: SERVER_URLS.AUTH.YANDEX_COMPLETE,
            method: "POST",
            data: { ...payload, yandexTicket },
          })
        : await makeRequest({ url: SERVER_URLS.AUTH.REGISTER, method: "POST", data: payload });
      localStorage.setItem("token", response.data.token);
      try {
        sessionStorage.removeItem(DRAFT_KEY);
      } catch (e) {}
      navigate("/library");
    } catch (e) {
      setError((e.response && e.response.data && e.response.data.message) || "Не удалось зарегистрироваться");
    }
  };

  return (
    <main className="container py-4" style={{ maxWidth: 520 }}>
      <Card className="app-card">
        <Card.Body>
          <h1 className="mb-3">Регистрация</h1>
          <Form noValidate onSubmit={handleSubmit}>
            <Form.Group className="mb-3">
              <Form.Label>Имя</Form.Label>
              <Form.Control name="firstName" value={form.firstName} isInvalid={Boolean(errors.firstName)} onChange={change} />
              <Form.Control.Feedback type="invalid">{errors.firstName}</Form.Control.Feedback>
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Фамилия</Form.Label>
              <Form.Control name="lastName" value={form.lastName} isInvalid={Boolean(errors.lastName)} onChange={change} />
              <Form.Control.Feedback type="invalid">{errors.lastName}</Form.Control.Feedback>
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Почта</Form.Label>
              <Form.Control type="email" name="email" value={form.email} isInvalid={Boolean(errors.email)} onChange={change} />
              <Form.Control.Feedback type="invalid">{errors.email}</Form.Control.Feedback>
            </Form.Group>
            {yandexTicket ? null : (
              <>
                <Form.Group className="mb-3">
                  <Form.Label>Пароль</Form.Label>
                  <Form.Control type="password" name="password" value={form.password} isInvalid={Boolean(errors.password)} onChange={change} />
                  <Form.Control.Feedback type="invalid">{errors.password}</Form.Control.Feedback>
                </Form.Group>
                <Form.Group className="mb-3">
                  <Form.Label>Повторите пароль</Form.Label>
                  <Form.Control
                    type="password"
                    name="repeatPassword"
                    value={form.repeatPassword}
                    isInvalid={Boolean(errors.repeatPassword)}
                    onChange={change}
                  />
                  <Form.Control.Feedback type="invalid">{errors.repeatPassword}</Form.Control.Feedback>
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
              name="ageConfirmed"
              checked={form.ageConfirmed}
              isInvalid={Boolean(errors.ageConfirmed)}
              onChange={change}
              label="Мне есть 14 лет, либо согласие даёт законный представитель"
              feedback={errors.ageConfirmed}
              feedbackType="invalid"
            />
            <Form.Check
              className="mb-3"
              name="consent"
              checked={form.consent}
              isInvalid={Boolean(errors.consent)}
              onChange={change}
              label="Даю согласие на обработку персональных данных"
              feedback={errors.consent}
              feedbackType="invalid"
            />
            {error ? <p className="text-danger">{error}</p> : null}
            <Button type="submit">Зарегистрироваться</Button>
            <div className="auth-legal-links mt-4 pt-3 border-top">
              <Link to="/consent">Согласие на обработку персональных данных</Link>
              <Link to="/privacy">Политика конфиденциальности</Link>
            </div>
          </Form>
        </Card.Body>
      </Card>
    </main>
  );
};

export default Register;
