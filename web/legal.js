(function () {
  var GITHUB = {
    privacy: "https://raw.githubusercontent.com/SeaBreaze/books/main/docs/privacy.md",
    consent: "https://raw.githubusercontent.com/SeaBreaze/books/main/docs/consent.md",
  };

  function escapeHtml(value) {
    return String(value)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function inline(value, linkMap) {
    var html = escapeHtml(value);
    html = html.replace(/\[([^\]]+)\]\(([^)]+)\)/g, function (_, text, href) {
      var mapped = linkMap[href] || href;
      return '<a href="' + escapeHtml(mapped) + '">' + text + "</a>";
    });
    html = html.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
    return html;
  }

  function renderMarkdown(source, linkMap) {
    var lines = String(source || "").replace(/\r\n/g, "\n").split("\n");
    var html = [];
    var list = false;
    function closeList() {
      if (list) {
        html.push("</ul>");
        list = false;
      }
    }
    lines.forEach(function (line) {
      if (/^\s*[-*]\s+/.test(line)) {
        if (!list) {
          html.push("<ul>");
          list = true;
        }
        html.push("<li>" + inline(line.replace(/^\s*[-*]\s+/, ""), linkMap) + "</li>");
        return;
      }
      closeList();
      if (!line.trim()) return;
      if (line.indexOf("### ") === 0) html.push("<h3>" + inline(line.slice(4), linkMap) + "</h3>");
      else if (line.indexOf("## ") === 0) html.push("<h2>" + inline(line.slice(3), linkMap) + "</h2>");
      else if (line.indexOf("# ") === 0) html.push("<h1>" + inline(line.slice(2), linkMap) + "</h1>");
      else html.push("<p>" + inline(line, linkMap) + "</p>");
    });
    closeList();
    return html.join("");
  }

  function load(kind) {
    var target = document.getElementById("legal-doc");
    var status = document.getElementById("legal-status");
    var localUrl = "/docs/" + kind + ".md";
    fetch(GITHUB[kind], { cache: "no-store" })
      .then(function (response) {
        if (!response.ok) throw new Error("github");
        return response.text();
      })
      .catch(function () {
        return fetch(localUrl, { cache: "no-store" }).then(function (response) {
          if (!response.ok) throw new Error("local");
          return response.text();
        });
      })
      .then(function (text) {
        status.hidden = true;
        target.innerHTML = renderMarkdown(text, {
          privacy: "/privacy.html",
          consent: "/consent.html",
        });
      })
      .catch(function () {
        status.textContent = "Не удалось загрузить документ с GitHub.";
      });
  }

  window.loadLegalDocument = load;
})();
