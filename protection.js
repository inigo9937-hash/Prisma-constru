/* PRISMA-ERGO Construcción — aviso de uso y protección de marca.
   La seguridad real se aplica en el servidor; este módulo solo aporta trazabilidad y disuasión ligera. */
(function () {
  const shield = {
    product: "PRISMA-ERGO Construcción",
    version: "2.2.1",
    notice: "Uso profesional autorizado. Prohibida la redistribución no autorizada del software y de sus informes.",
  };

  function notify(reason) {
    fetch("api/security-event", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ event_type: "CLIENT_NOTICE", detail: reason }),
    }).catch(() => {});
  }

  document.addEventListener("contextmenu", (event) => {
    const tag = (event.target && event.target.tagName) || "";
    if (!["INPUT", "TEXTAREA", "SELECT"].includes(tag)) {
      notify("Menú contextual fuera de campo de formulario");
    }
  });

  window.PrismaShield = shield;
  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => navigator.serviceWorker.register("./sw.js").catch(() => {}));
  }
})();
