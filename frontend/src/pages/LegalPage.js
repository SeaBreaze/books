import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Card } from "react-bootstrap";
import { LEGAL_GITHUB } from "../routes/serverLink";
import { loadLegalMarkdown, renderMarkdown } from "../legalMarkdown";

const LegalPage = ({ kind }) => {
  const [html, setHtml] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    setHtml("");
    setError("");
    loadLegalMarkdown(LEGAL_GITHUB[kind], `/docs/${kind}.md`)
      .then((text) => {
        if (!cancelled) {
          setHtml(
            renderMarkdown(text, {
              privacy: "/privacy",
              consent: "/consent",
            }),
          );
        }
      })
      .catch(() => {
        if (!cancelled) setError("Не удалось загрузить документ с GitHub.");
      });
    return () => {
      cancelled = true;
    };
  }, [kind]);

  return (
    <main className="container py-4" style={{ maxWidth: 720 }}>
      <Card className="app-card">
        <Card.Body>
          {error ? <p className="text-danger">{error}</p> : null}
          {!html && !error ? <p>Загружаем документ…</p> : null}
          {html ? <div className="legal-doc" dangerouslySetInnerHTML={{ __html: html }} /> : null}
          <Link className="btn btn-outline-secondary mt-3" to="/register">
            Вернуться к регистрации
          </Link>
        </Card.Body>
      </Card>
    </main>
  );
};

export default LegalPage;
