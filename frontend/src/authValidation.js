const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export const isEmail = (value) => EMAIL_RE.test(String(value || "").trim());

export const validateLogin = ({ email, password }) => {
  const errors = {};
  if (!String(email || "").trim()) errors.email = "Укажите почту";
  else if (!isEmail(email)) errors.email = "Почта указана неверно";
  if (!password) errors.password = "Укажите пароль";
  return errors;
};

export const validateRegister = (form, { yandexTicket } = {}) => {
  const errors = {};
  if (!String(form.firstName || "").trim()) errors.firstName = "Укажите имя";
  if (!String(form.lastName || "").trim()) errors.lastName = "Укажите фамилию";
  if (!String(form.email || "").trim()) errors.email = "Укажите почту";
  else if (!isEmail(form.email)) errors.email = "Почта указана неверно";
  if (!yandexTicket) {
    if (!form.password) errors.password = "Укажите пароль";
    else if (form.password.length < 8) errors.password = "Пароль должен быть не короче 8 символов";
    if (!form.repeatPassword) errors.repeatPassword = "Повторите пароль";
    else if (form.password !== form.repeatPassword) errors.repeatPassword = "Пароли не совпадают";
  }
  if (!form.ageConfirmed) errors.ageConfirmed = "Подтвердите возраст или согласие представителя";
  if (!form.consent) errors.consent = "Нужно согласие на обработку персональных данных";
  return errors;
};
