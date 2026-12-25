import { Form } from "react-bootstrap";
import { useTheme } from "./theme";

const ThemeToggle = ({ id = "theme-switch" }) => {
  const { dark, toggle } = useTheme();
  return (
    <Form.Check
      type="switch"
      id={id}
      className="theme-toggle"
      checked={dark}
      onChange={toggle}
      label={dark ? "Тёмная тема" : "Светлая тема"}
      aria-label={dark ? "Включить светлую тему" : "Включить тёмную тему"}
    />
  );
};

export default ThemeToggle;
