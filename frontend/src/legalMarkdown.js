const escapeHtml = (value) =>
  String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");

const inline = (value, linkMap) => {
  let html = escapeHtml(value);
  html = html.replace(/\[([^\]]+)\]\(([^)]+)\)/g, (_, text, href) => {
    const mapped = linkMap[href] || href;
    return `<a href="${escapeHtml(mapped)}">${text}</a>`;
  });
  html = html.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
  return html;
};

export const renderMarkdown = (source, linkMap = {}) => {
  const lines = String(source || "").replace(/\r\n/g, "\n").split("\n");
  const html = [];
  let list = false;

  const closeList = () => {
    if (list) {
      html.push("</ul>");
      list = false;
    }
  };

  lines.forEach((line) => {
    if (/^\s*[-*]\s+/.test(line)) {
      if (!list) {
        html.push("<ul>");
        list = true;
      }
      html.push(`<li>${inline(line.replace(/^\s*[-*]\s+/, ""), linkMap)}</li>`);
      return;
    }
    closeList();
    if (!line.trim()) return;
    if (line.startsWith("### ")) {
      html.push(`<h3>${inline(line.slice(4), linkMap)}</h3>`);
    } else if (line.startsWith("## ")) {
      html.push(`<h2>${inline(line.slice(3), linkMap)}</h2>`);
    } else if (line.startsWith("# ")) {
      html.push(`<h1>${inline(line.slice(2), linkMap)}</h1>`);
    } else {
      html.push(`<p>${inline(line, linkMap)}</p>`);
    }
  });
  closeList();
  return html.join("");
};

export const loadLegalMarkdown = async (githubUrl, localUrl) => {
  const github = await fetch(githubUrl, { cache: "no-store" });
  if (github.ok) return github.text();
  if (localUrl) {
    const local = await fetch(localUrl, { cache: "no-store" });
    if (local.ok) return local.text();
  }
  throw new Error("Не удалось загрузить документ");
};
