package app.homelibrary.ui

private val EMAIL_RE = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/** Проверяет почту и пароль на форме входа. */
fun validateLogin(email: String, password: String): String? {
    val mail = email.trim()
    if (mail.isEmpty()) return "Укажите почту"
    if (!EMAIL_RE.matches(mail)) return "Почта указана неверно"
    if (password.isEmpty()) return "Укажите пароль"
    return null
}

/** Проверяет поля регистрации, возраст и согласие. */
fun validateRegister(
    firstName: String,
    lastName: String,
    email: String,
    password: String,
    repeat: String,
    ageConfirmed: Boolean,
    consent: Boolean,
    yandex: Boolean,
): String? {
    if (firstName.trim().isEmpty()) return "Укажите имя"
    if (lastName.trim().isEmpty()) return "Укажите фамилию"
    val mail = email.trim()
    if (mail.isEmpty()) return "Укажите почту"
    if (!EMAIL_RE.matches(mail)) return "Почта указана неверно"
    if (!yandex) {
        if (password.isEmpty()) return "Укажите пароль"
        if (password.length < 8) return "Пароль должен быть не короче 8 символов"
        if (repeat.isEmpty()) return "Повторите пароль"
        if (password != repeat) return "Пароли не совпадают"
    }
    if (!ageConfirmed) return "Подтвердите возраст или согласие представителя"
    if (!consent) return "Нужно согласие на обработку персональных данных"
    return null
}
