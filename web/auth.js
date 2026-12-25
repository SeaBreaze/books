(function () {
  var EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

  function isEmail(value) {
    return EMAIL_RE.test(String(value || "").trim());
  }

  function setFieldError(input, message) {
    var group = input.closest(".mb-3") || input.closest(".form-check") || input.parentElement;
    var feedback = group.querySelector(".invalid-feedback");
    if (!feedback) {
      feedback = document.createElement("div");
      feedback.className = "invalid-feedback";
      group.appendChild(feedback);
    }
    if (message) {
      input.classList.add("is-invalid");
      feedback.textContent = message;
      feedback.style.display = "block";
    } else {
      input.classList.remove("is-invalid");
      feedback.textContent = "";
      feedback.style.display = "";
    }
  }

  function validateLogin(form) {
    var email = form.querySelector("#email");
    var password = form.querySelector("#password");
    var ok = true;
    if (!email.value.trim()) {
      setFieldError(email, "Укажите почту");
      ok = false;
    } else if (!isEmail(email.value)) {
      setFieldError(email, "Почта указана неверно");
      ok = false;
    } else setFieldError(email, "");
    if (!password.value) {
      setFieldError(password, "Укажите пароль");
      ok = false;
    } else setFieldError(password, "");
    return ok;
  }

  function validateRegister(form) {
    var firstName = form.querySelector("#firstName");
    var lastName = form.querySelector("#lastName");
    var email = form.querySelector("#email");
    var password = form.querySelector("#password");
    var repeatPassword = form.querySelector("#repeatPassword");
    var age = form.querySelector("#age");
    var consent = form.querySelector("#consent");
    var ok = true;

    if (!firstName.value.trim()) {
      setFieldError(firstName, "Укажите имя");
      ok = false;
    } else setFieldError(firstName, "");

    if (!lastName.value.trim()) {
      setFieldError(lastName, "Укажите фамилию");
      ok = false;
    } else setFieldError(lastName, "");

    if (!email.value.trim()) {
      setFieldError(email, "Укажите почту");
      ok = false;
    } else if (!isEmail(email.value)) {
      setFieldError(email, "Почта указана неверно");
      ok = false;
    } else setFieldError(email, "");

    if (!password.value) {
      setFieldError(password, "Укажите пароль");
      ok = false;
    } else if (password.value.length < 8) {
      setFieldError(password, "Пароль должен быть не короче 8 символов");
      ok = false;
    } else setFieldError(password, "");

    if (!repeatPassword.value) {
      setFieldError(repeatPassword, "Повторите пароль");
      ok = false;
    } else if (password.value !== repeatPassword.value) {
      setFieldError(repeatPassword, "Пароли не совпадают");
      ok = false;
    } else setFieldError(repeatPassword, "");

    if (!age.checked) {
      setFieldError(age, "Подтвердите возраст или согласие представителя");
      ok = false;
    } else setFieldError(age, "");

    if (!consent.checked) {
      setFieldError(consent, "Нужно согласие на обработку персональных данных");
      ok = false;
    } else setFieldError(consent, "");

    return ok;
  }

  window.HomeLibraryAuth = {
    validateLogin: validateLogin,
    validateRegister: validateRegister,
  };
})();
