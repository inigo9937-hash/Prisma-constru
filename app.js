(() => {
  "use strict";

  const TOKEN_KEY = "prisma_construction_token";
  const state = {
    data: null,
    view: "dashboard",
    selectedCohortId: null,
    techMethod: "REBA",
    techResult: null,
    adminData: null,
    publicCohort: null,
    publicToken: "",
  };

  const VIEW_TITLES = {
    dashboard: "Panel de obra",
    cohorts: "Colectivos y tareas",
    surveys: "Encuestas QR",
    technical: "Evaluación técnica",
    actions: "Plan de mejora",
    reports: "Informes",
    admin: "Administración",
  };

  const TECH_FIELDS = {
    REBA: [
      { name: "trunk", label: "Tronco", options: [[1, "1 — Neutro"], [2, "2 — Flexión 0–20°"], [3, "3 — Flexión 20–60°"], [4, "4 — Flexión >60°"], [5, "5 — Con torsión"]] },
      { name: "neck", label: "Cuello", options: [[1, "1 — 0–20°"], [2, "2 — >20° o extensión"], [3, "3 — Con giro o inclinación"]] },
      { name: "legs", label: "Piernas", options: [[1, "1 — Apoyo bilateral"], [2, "2 — Unilateral / 30–60°"], [3, "3 — Flexión >60°"], [4, "4 — Cuclillas o inestable"]] },
      { name: "upper_arm", label: "Brazo", options: [[1, "1 — 0–20°"], [2, "2 — 20–45°"], [3, "3 — 45–90°"], [4, "4 — >90°"], [5, "5 — Con abducción"], [6, "6 — Hombro elevado"]] },
      { name: "lower_arm", label: "Antebrazo", options: [[1, "1 — 60–100°"], [2, "2 — Fuera de rango"]] },
      { name: "wrist", label: "Muñeca", options: [[1, "1 — 0–15°"], [2, "2 — >15°"], [3, "3 — Con desviación"]] },
      { name: "load", label: "Carga / fuerza", options: [[0, "0 — <5 kg"], [1, "1 — 5–10 kg"], [2, "2 — >10 kg"], [3, "3 — Brusca o repetida"]] },
      { name: "coupling", label: "Calidad del agarre", options: [[0, "0 — Bueno"], [1, "1 — Regular"], [2, "2 — Malo"], [3, "3 — Inaceptable"]] },
      { name: "activity", label: "Actividad", options: [[0, "0 — Sin adición"], [1, "1 — Estática >1 min"], [2, "2 — Repetitiva"], [3, "3 — Cambio brusco"]] },
    ],
    OWAS: [
      { name: "back", label: "Espalda", options: [[1, "1 — Recta"], [2, "2 — 10–20°"], [3, "3 — >20°"], [4, "4 — Con torsión"]] },
      { name: "arms", label: "Brazos", options: [[1, "1 — Junto al cuerpo"], [2, "2 — Elevados"], [3, "3 — Sobre hombros"]] },
      { name: "legs", label: "Piernas", options: [[1, "1 — Apoyo bilateral"], [2, "2 — Peso uniforme"], [3, "3 — Apoyo unilateral"], [4, "4 — Rodilla 30–60°"], [5, "5 — Rodilla >60°"], [6, "6 — Arrodillado"], [7, "7 — Sentado"]] },
      { name: "load", label: "Carga", options: [[1, "1 — <10 kg"], [2, "2 — 10–20 kg"], [3, "3 — >20 kg"]] },
    ],
    NIOSH: [
      { name: "weight", label: "Peso manipulado (kg)", type: "number", min: 0.5, max: 200, step: 0.1, default: 15 },
      { name: "h", label: "Distancia horizontal H (cm)", type: "number", min: 25, max: 80, step: 1, default: 35 },
      { name: "v", label: "Altura vertical V (cm)", type: "number", min: 0, max: 175, step: 1, default: 75 },
      { name: "d", label: "Desplazamiento vertical D (cm)", type: "number", min: 25, max: 175, step: 1, default: 30 },
      { name: "a", label: "Asimetría A (grados)", type: "number", min: 0, max: 135, step: 1, default: 0 },
      { name: "freq", label: "Frecuencia (levant./min)", type: "number", min: 0.1, max: 15, step: 0.1, default: 1 },
      { name: "duration", label: "Duración", options: [["<=1h", "≤1 hora"], ["1-2h", "1–2 horas"], ["2-8h", "2–8 horas"]] },
      { name: "coupling", label: "Agarre", options: [["bueno", "Bueno"], ["regular", "Regular"], ["malo", "Malo"]] },
      { name: "team", label: "Manipulación", options: [["1_persona", "Individual"], ["2_personas", "Dos personas"]] },
    ],
    RULA: [
      { name: "upper_arm", label: "Brazo / hombro", options: [[1, "1 — Neutro"], [2, "2 — 20–45°"], [3, "3 — 45–90°"], [4, "4 — >90°"], [5, "5 — Con abducción"], [6, "6 — Hombro elevado"]] },
      { name: "lower_arm", label: "Antebrazo", options: [[1, "1 — 60–100°"], [2, "2 — Fuera de rango"], [3, "3 — Cruza línea media"]] },
      { name: "wrist", label: "Muñeca", options: [[1, "1 — Neutra"], [2, "2 — 0–15°"], [3, "3 — >15°"], [4, "4 — Con desviación"]] },
      { name: "wrist_twist", label: "Pronosupinación", options: [[1, "1 — Rango medio"], [2, "2 — Giro extremo"]] },
      { name: "neck", label: "Cuello", options: [[1, "1 — 0–10°"], [2, "2 — 10–20°"], [3, "3 — >20°"], [4, "4 — Extensión"], [5, "5 — Con giro"], [6, "6 — Inclinación lateral"]] },
      { name: "trunk", label: "Tronco", options: [[1, "1 — Apoyado"], [2, "2 — 0–20°"], [3, "3 — 20–60°"], [4, "4 — >60°"], [5, "5 — Con giro"], [6, "6 — Inclinación lateral"]] },
      { name: "legs", label: "Piernas", options: [[1, "1 — Apoyo estable"], [2, "2 — Apoyo inestable"]] },
      { name: "muscle", label: "Uso muscular", options: [[0, "0 — No"], [1, "1 — Sí"]] },
      { name: "force", label: "Fuerza / carga", options: [[0, "0 — <2 kg"], [1, "1 — 2–10 kg"], [2, "2 — 10–100 kg"], [3, "3 — Brusca o repetida"]] },
    ],
    EPR: [
      { name: "posture", label: "Postura", options: Object.entries(window.PrismaAlgorithms.EPR_POSTURES).map(([key, value]) => [key, value.label]) },
      { name: "duration_idx", label: "Duración mantenida", options: [[0, "<30 min"], [1, "30–60 min"], [2, "1–2 horas"], [3, "2–4 horas"], [4, ">4 horas"]] },
      { name: "micro_pauses", label: "Existen micro-pausas reales", type: "checkbox" },
    ],
  };

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));

  function esc(value) {
    return String(value ?? "").replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[char]));
  }

  function badge(score) {
    const label = score || "VERDE";
    return `<span class="badge badge-${esc(label)}">${esc(label)}</span>`;
  }

  function toast(message) {
    const node = $("#toast");
    node.textContent = message;
    node.classList.add("show");
    clearTimeout(toast._timer);
    toast._timer = setTimeout(() => node.classList.remove("show"), 3600);
  }

  function token() {
    return sessionStorage.getItem(TOKEN_KEY) || "";
  }

  async function api(path, options = {}) {
    const headers = { ...(options.headers || {}) };
    if (token()) headers.Authorization = `Bearer ${token()}`;
    if (options.body && !headers["Content-Type"]) headers["Content-Type"] = "application/json";
    const response = await fetch(`api/${String(path).replace(/^\/+/, "")}`, { ...options, headers });
    let payload = {};
    try { payload = await response.json(); } catch (_) { /* respuesta no JSON */ }
    if (response.status === 401) {
      logout();
      throw new Error(payload.error || "Sesión caducada. Vuelve a entrar.");
    }
    if (!response.ok) throw new Error(payload.error || `Error HTTP ${response.status}`);
    return payload;
  }

  function showLogin() {
    $("#loginScreen").hidden = false;
    $("#appShell").hidden = true;
    $("#publicSurveyScreen").hidden = true;
    setTimeout(() => $("#password")?.focus(), 30);
  }

  function showApp() {
    $("#loginScreen").hidden = true;
    $("#publicSurveyScreen").hidden = true;
    $("#appShell").hidden = false;
  }

  function logout() {
    sessionStorage.removeItem(TOKEN_KEY);
    state.data = null;
    showLogin();
  }

  function activeCohort() {
    return state.data?.cohorts.find((cohort) => cohort.id === state.selectedCohortId) || state.data?.cohorts[0] || null;
  }

  function selectCohort(id) {
    state.selectedCohortId = Number(id);
    $("#globalCohortSelect").value = String(state.selectedCohortId);
    if (state.view === "technical") state.techResult = null;
    renderView();
  }

  function renderCohortSelect() {
    const select = $("#globalCohortSelect");
    select.innerHTML = (state.data?.cohorts || []).map((cohort) => `<option value="${cohort.id}">${esc(cohort.code)} · ${esc(cohort.name)}</option>`).join("");
    if (state.selectedCohortId && state.data?.cohorts.some((cohort) => cohort.id === state.selectedCohortId)) {
      select.value = String(state.selectedCohortId);
    } else {
      state.selectedCohortId = state.data?.cohorts[0]?.id || null;
    }
  }

  async function loadState() {
    state.data = await api("state");
    if (!state.selectedCohortId) state.selectedCohortId = state.data.cohorts[0]?.id || null;
    renderCohortSelect();
    renderView();
  }

  function renderView() {
    if (!state.data) return;
    $("#viewTitle").textContent = VIEW_TITLES[state.view] || "Panel de obra";
    $$("#mainNav .nav-btn").forEach((button) => button.classList.toggle("active", button.dataset.view === state.view));
    const renderers = {
      dashboard: renderDashboard,
      cohorts: renderCohorts,
      surveys: renderSurveys,
      technical: renderTechnical,
      actions: renderActions,
      reports: renderReports,
      admin: renderAdmin,
    };
    (renderers[state.view] || renderDashboard)();
  }

  function renderDashboard() {
    const summary = state.data.summary;
    const cohorts = state.data.cohorts;
    $("#view").innerHTML = `
      <section class="grid grid-4">
        <article class="kpi"><div class="kpi-label">Colectivos</div><div class="kpi-value">${summary.cohorts_count}</div><div class="kpi-sub">Grupos homogéneos de obra</div></article>
        <article class="kpi"><div class="kpi-label">Plantilla analizada</div><div class="kpi-value">${summary.total_headcount}</div><div class="kpi-sub">Personas en los colectivos</div></article>
        <article class="kpi"><div class="kpi-label">Participación</div><div class="kpi-value">${summary.global_participation_pct}%</div><div class="kpi-sub">${summary.total_surveys} encuestas registradas</div></article>
        <article class="kpi"><div class="kpi-label">ICPE medio</div><div class="kpi-value">${summary.avg_icpe}</div><div class="kpi-sub">${badge(summary.global_semaphore)}</div></article>
      </section>
      <section class="card" style="margin-top:16px">
        <div class="card-header"><div><h3>Colectivos de obra</h3><p class="muted">Seguimiento de tareas, encuestas, evaluación técnica y medidas.</p></div><button class="btn btn-primary" data-action="go" data-view="cohorts">Añadir colectivo</button></div>
        <div class="table-wrap"><table>
          <thead><tr><th>Colectivo</th><th>Plantilla</th><th>Participación</th><th>ICPE</th><th>Evaluaciones</th><th>Medidas</th></tr></thead>
          <tbody>${cohorts.map((cohort) => `<tr>
            <td><strong>${esc(cohort.code)}</strong><span class="cell-sub">${esc(cohort.name)} · ${esc(cohort.department)}</span></td>
            <td>${cohort.headcount}</td>
            <td>${cohort.analytics.participation_pct}%<span class="cell-sub">${cohort.analytics.n_responses} respuestas</span></td>
            <td><strong>${cohort.analytics.icpe_global}</strong> ${badge(cohort.analytics.semaphore)}</td>
            <td>${cohort.technical_evals.length}</td>
            <td>${cohort.action_plans.length}</td>
          </tr>`).join("")}</tbody>
        </table></div>
      </section>
      <section class="grid grid-3" style="margin-top:16px">
        <article class="card"><p class="eyebrow">PASO 1</p><h3>Define la obra</h3><p class="muted">Crea colectivos homogéneos por oficio, fase o tarea y registra duración, posturas y rotación.</p></article>
        <article class="card"><p class="eyebrow">PASO 2</p><h3>Escucha y evalúa</h3><p class="muted">Difunde la encuesta QR y aplica REBA, OWAS, NIOSH, RULA o EPR a las tareas prioritarias.</p></article>
        <article class="card"><p class="eyebrow">PASO 3</p><h3>Actúa y verifica</h3><p class="muted">Registra medidas de mejora, responsable y fecha, y reevalúa después de implantarlas.</p></article>
      </section>`;
  }

  function renderExposureChecks(selected = []) {
    return (state.data?.catalogs?.exposures || []).map((exposure) => `
      <label class="check-chip"><input type="checkbox" name="exposure_keys" value="${esc(exposure.key)}" ${selected.includes(exposure.key) ? "checked" : ""} /> ${esc(exposure.label)}</label>
    `).join("");
  }

  function renderCohorts() {
    const cohort = activeCohort();
    if (!cohort) {
      $("#view").innerHTML = `<section class="card"><h3>No hay colectivos</h3><p>Crea el primer colectivo homogéneo de obra.</p></section>`;
      return;
    }
    $("#view").innerHTML = `
      <section class="grid grid-2">
        <form class="card" data-form="create-cohort">
          <div class="card-header"><div><h3>Nuevo colectivo de obra</h3><p class="muted">Agrupa por oficio, fase o exposición similar.</p></div></div>
          <div class="form-grid">
            <div class="field"><label for="cohortName">Nombre</label><input id="cohortName" name="name" required maxlength="160" placeholder="Ej. Encofrado de losa" /></div>
            <div class="field"><label for="cohortCode">Código</label><input id="cohortCode" name="code" maxlength="40" placeholder="Ej. GES-EST-04" /></div>
            <div class="field"><label for="department">Oficio / área</label><input id="department" name="department" maxlength="80" placeholder="Estructuras, albañilería…" /></div>
            <div class="field"><label for="headcount">Plantilla</label><input id="headcount" name="headcount" type="number" min="1" max="10000" value="10" required /></div>
            <div class="field"><label for="shiftPattern">Turno</label><input id="shiftPattern" name="shift_pattern" maxlength="120" placeholder="Mañana 07:00–15:00" /></div>
            <div class="field"><label for="rotationLevel">Rotación</label><input id="rotationLevel" name="rotation_level" maxlength="160" placeholder="Alternancia real de tareas" /></div>
            <div class="field field-full"><label for="description">Descripción</label><textarea id="description" name="description" maxlength="1000" placeholder="Tareas y condiciones del colectivo"></textarea></div>
          </div>
          <div class="form-actions"><button class="btn btn-primary" type="submit">Crear colectivo</button></div>
        </form>
        <section class="card">
          <div class="card-header"><div><p class="eyebrow">COLECTIVO ACTIVO</p><h3>${esc(cohort.name)}</h3><p class="muted">${esc(cohort.code)} · ${esc(cohort.department)} · ${cohort.headcount} personas</p></div>${badge(cohort.analytics.semaphore)}</div>
          <p>${esc(cohort.description)}</p>
          <div class="form-grid">
            <div><span class="muted">Turno</span><p><strong>${esc(cohort.shift_pattern)}</strong></p></div>
            <div><span class="muted">Rotación</span><p><strong>${esc(cohort.rotation_level)}</strong></p></div>
          </div>
        </section>
      </section>
      <section class="card" style="margin-top:16px">
        <div class="card-header"><div><h3>Tareas de ${esc(cohort.name)}</h3><p class="muted">Duración, posturas y rotación para priorizar la evaluación.</p></div></div>
        <div class="table-wrap"><table>
          <thead><tr><th>Tarea</th><th>Min/día</th><th>Frecuencia</th><th>Postura</th><th>Rotación</th><th>Exposiciones</th><th></th></tr></thead>
          <tbody>${cohort.tasks.map((task) => {
            const labels = (task.exposure_keys || []).map((key) => state.data.catalogs.exposures.find((item) => item.key === key)?.label || key);
            return `<tr>
              <td><strong>${esc(task.name)}</strong></td><td>${task.duration_min}</td><td>${esc(task.frequency_desc)}</td><td>${esc(task.posture_summary)}</td><td>${esc(task.rotation_notes)}</td>
              <td>${labels.length ? labels.map((label) => `<span class="cell-sub">${esc(label)}</span>`).join("") : '<span class="muted">Sin asignar</span>'}
                <details style="margin-top:8px"><summary class="muted" style="cursor:pointer">Editar exposiciones</summary>
                  <form data-form="update-task" data-id="${task.id}" style="margin-top:8px;min-width:280px">
                    <div class="check-grid">${renderExposureChecks(task.exposure_keys || [])}</div>
                    <div class="form-actions"><button class="btn btn-sm btn-primary" type="submit">Guardar</button></div>
                  </form>
                </details>
              </td>
              <td><button class="btn btn-danger btn-sm" data-action="delete-task" data-id="${task.id}">Eliminar</button></td>
            </tr>`;
          }).join("") || `<tr><td colspan="7" class="muted">Sin tareas registradas.</td></tr>`}</tbody>
        </table></div>
      </section>
      <form class="card" style="margin-top:16px" data-form="create-task">
        <h3>Añadir tarea</h3>
        <input type="hidden" name="cohort_id" value="${cohort.id}" />
        <input type="hidden" name="survey_token" value="${esc(cohort.survey_token)}" />
        <div class="form-grid">
          <div class="field field-full"><label for="taskName">Tarea</label><input id="taskName" name="name" required maxlength="200" placeholder="Ej. Hormigonado desde bomba" /></div>
          <div class="field"><label for="duration">Duración (min/día)</label><input id="duration" name="duration_min" type="number" min="5" max="720" value="60" required /></div>
          <div class="field"><label for="frequency">Frecuencia</label><input id="frequency" name="frequency_desc" maxlength="160" placeholder="Ej. 2–3 vertidos/día" /></div>
          <div class="field"><label for="posture">Postura principal</label><input id="posture" name="posture_summary" maxlength="500" placeholder="Ej. Tronco inclinado y vibración manual" /></div>
          <div class="field"><label for="rotation">Rotación / pausas</label><input id="rotation" name="rotation_notes" maxlength="500" placeholder="Ej. Alterna con maquinista de bomba" /></div>
          <div class="field field-full"><label>Exposiciones asociadas a esta tarea</label><div class="check-grid">${renderExposureChecks()}</div><p class="muted">Sólo estas exposiciones recibirán la carga técnica de las evaluaciones de la tarea.</p></div>
        </div>
        <div class="form-actions"><button class="btn btn-primary" type="submit">Guardar tarea</button></div>
      </form>`;
  }

  function surveyUrl(cohort) {
    return `${location.origin}${location.pathname}?survey=${encodeURIComponent(cohort.survey_token)}`;
  }

  function renderSurveys() {
    const cohort = activeCohort();
    if (!cohort) return;
    const analytics = cohort.analytics;
    const url = surveyUrl(cohort);
    $("#view").innerHTML = `
      <section class="card">
        <div class="qr-layout">
          <div class="qr-card">
            <img src="api/qr?text=${encodeURIComponent(url)}" alt="Código QR de encuesta" />
            <strong>${esc(cohort.code)}</strong>
            <code class="code-box">${esc(cohort.survey_token)}</code>
            <button class="btn btn-outline btn-block btn-sm" data-action="copy-survey" data-url="${esc(url)}">Copiar enlace</button>
          </div>
          <div>
            <p class="eyebrow">ENCUESTA PARTICIPATIVA</p>
            <h3>${esc(cohort.name)}</h3>
            <p class="muted">Comparte el QR o el enlace con el colectivo. La encuesta no solicita nombre, DNI ni correo electrónico.</p>
            <div class="grid grid-3">
              <div class="kpi"><div class="kpi-label">Respuestas</div><div class="kpi-value">${analytics.n_responses}</div><div class="kpi-sub">Mínimo de anonimato: ${state.data.study.min_anon_responses}</div></div>
              <div class="kpi"><div class="kpi-label">Participación</div><div class="kpi-value">${analytics.participation_pct}%</div><div class="kpi-sub">${cohort.headcount} personas</div></div>
              <div class="kpi"><div class="kpi-label">ICPE</div><div class="kpi-value">${analytics.icpe_global}</div><div class="kpi-sub">${badge(analytics.semaphore)}</div></div>
            </div>
          </div>
        </div>
      </section>
      <section class="grid grid-2" style="margin-top:16px">
        <article class="card">
          <div class="card-header"><div><h3>Molestias por región</h3><p class="muted">PPS y prevalencia agregada del colectivo.</p></div></div>
          <div class="table-wrap"><table>
            <thead><tr><th>Región</th><th>PPS</th><th>Prevalencia</th><th>Semáforo</th></tr></thead>
            <tbody>${analytics.regions.map((region) => `<tr><td><strong>${esc(region.label)}</strong></td><td>${region.pps}</td><td>${region.prevalence_pct}%</td><td>${badge(region.semaphore)}</td></tr>`).join("")}</tbody>
          </table></div>
        </article>
        <article class="card">
          <div class="card-header"><div><h3>Prioridades de exposición</h3><p class="muted">IDEC, carga técnica asociada e ICPE por factor.</p></div></div>
          <div class="table-wrap"><table>
            <thead><tr><th>Factor</th><th>IDEC</th><th>CBT</th><th>ICPE</th></tr></thead>
            <tbody>${analytics.priorities.map((priority) => `<tr><td><strong>${esc(priority.label)}</strong><span class="cell-sub">${priority.high_dose_pct}% en dosis alta</span></td><td>${priority.idec}</td><td>${priority.matched_cbt ?? "—"}</td><td>${priority.icpe} ${badge(priority.semaphore)}</td></tr>`).join("")}</tbody>
          </table></div>
        </article>
      </section>
      <section class="card" style="margin-top:16px">
        <div class="card-header"><div><h3>Comentarios de participantes</h3><p class="muted">Texto libre aportado voluntariamente en las encuestas.</p></div></div>
        ${analytics.open_comments.length ? analytics.open_comments.map((comment) => `<div class="comment">${comment.pain ? `<strong>Molestias expresadas</strong><p>${esc(comment.pain)}</p>` : ""}${comment.proposal ? `<strong style="display:block;margin-top:8px">Propuestas</strong><p>${esc(comment.proposal)}</p>` : ""}</div>`).join("") : `<p class="muted">Sin comentarios registrados.</p>`}
      </section>`;
  }

  function renderTechField(field) {
    if (field.type === "checkbox") {
      return `<div class="field"><label style="display:flex;align-items:center;gap:8px"><input type="checkbox" name="${field.name}" /> ${esc(field.label)}</label></div>`;
    }
    if (field.type === "number") {
      return `<div class="field"><label for="tech_${field.name}">${esc(field.label)}</label><input id="tech_${field.name}" name="${field.name}" type="number" min="${field.min}" max="${field.max}" step="${field.step}" value="${field.default}" required /></div>`;
    }
    return `<div class="field"><label for="tech_${field.name}">${esc(field.label)}</label><select id="tech_${field.name}" name="${field.name}">${field.options.map(([value, label]) => `<option value="${esc(value)}">${esc(label)}</option>`).join("")}</select></div>`;
  }

  function renderTechnical() {
    const cohort = activeCohort();
    if (!cohort) return;
    const fields = TECH_FIELDS[state.techMethod];
    const result = state.techResult;
    $("#view").innerHTML = `
      <section class="card">
        <div class="card-header"><div><h3>Selecciona el método</h3><p class="muted">REBA y OWAS para cuerpo entero; NIOSH para cargas; RULA para miembro superior; EPR como cribado rápido.</p></div></div>
        <div class="method-grid">${Object.keys(TECH_FIELDS).map((method) => `<button class="method-btn ${state.techMethod === method ? "active" : ""}" data-action="select-method" data-method="${method}">${method}</button>`).join("")}</div>
      </section>
      <form class="card" style="margin-top:16px" data-form="technical">
        <input type="hidden" name="cohort_id" value="${cohort.id}" />
        <input type="hidden" name="method" value="${state.techMethod}" />
        <div class="card-header"><div><h3>Evaluación ${state.techMethod}</h3><p class="muted">${esc(cohort.name)} · registra una tarea concreta.</p></div>${result ? badge(result.semaphore) : ""}</div>
        <div class="field" style="margin-bottom:14px"><label for="techTask">Tarea evaluada</label>
          <select id="techTask" name="task_id" required>
            <option value="">Selecciona una tarea registrada</option>
            ${cohort.tasks.map((task) => `<option value="${task.id}">${esc(task.name)}</option>`).join("")}
          </select>
          ${cohort.tasks.length ? "" : '<p class="muted">Registra primero una tarea en Colectivos y tareas.</p>'}
        </div>
        <div class="form-grid-3">${fields.map(renderTechField).join("")}</div>
        <div class="form-actions"><button class="btn btn-dark" type="submit">Calcular resultado</button>${result ? `<button class="btn btn-primary" type="button" data-action="save-technical">Guardar evaluación</button>` : ""}</div>
      </form>
      ${result ? `<section class="result-box"><h3>Resultado ${state.techMethod}</h3><p><strong>${esc(result.summary)}</strong></p>${result.interpretation ? `<p>${esc(result.interpretation)}</p>` : ""}${result.actionText ? `<p>${esc(result.actionText)}</p>` : ""}${result.riskLabel ? `<p>${esc(result.riskLabel)}</p>` : ""}<pre>${esc(JSON.stringify(result, null, 2))}</pre></section>` : ""}
      <section class="card" style="margin-top:16px">
        <div class="card-header"><div><h3>Evaluaciones registradas</h3><p class="muted">Historial técnico del colectivo. Las evaluaciones heredadas sin tarea vinculada no influyen en el ICPE hasta que se revisan.</p></div></div>
        <div class="table-wrap"><table>
          <thead><tr><th>Fecha</th><th>Tarea</th><th>Método</th><th>Resultado</th><th>CBT</th><th></th></tr></thead>
          <tbody>${cohort.technical_evals.map((evaluation) => `<tr>
            <td>${esc(evaluation.evaluated_at)}</td>
            <td><strong>${esc(evaluation.task_name)}</strong>${evaluation.task_id ? "" : '<span class="cell-sub">Sin tarea vinculada</span>'}
              ${evaluation.task_id ? "" : `<form data-form="relink-technical" data-id="${evaluation.id}" style="margin-top:8px;min-width:260px">
                <select name="task_id" required aria-label="Vincular evaluación a una tarea"><option value="">Selecciona una tarea</option>${cohort.tasks.map((task) => `<option value="${task.id}">${esc(task.name)}</option>`).join("")}</select>
                <div class="form-actions"><button class="btn btn-sm btn-primary" type="submit">Vincular</button></div>
              </form>`}
            </td>
            <td>${esc(evaluation.method)}</td><td>${esc(evaluation.result_summary)}</td><td>${evaluation.normalized_cbt} ${badge(evaluation.semaphore)}</td><td><button class="btn btn-danger btn-sm" data-action="delete-tech" data-id="${evaluation.id}">Eliminar</button></td></tr>`).join("") || `<tr><td colspan="6" class="muted">Sin evaluaciones registradas.</td></tr>`}</tbody>
        </table></div>
      </section>`;
  }

  function renderActions() {
    const cohort = activeCohort();
    if (!cohort) return;
    $("#view").innerHTML = `
      <form class="card" data-form="create-action">
        <input type="hidden" name="cohort_id" value="${cohort.id}" />
        <div class="card-header"><div><h3>Nueva medida de mejora</h3><p class="muted">Define una acción concreta, responsable y verificación.</p></div></div>
        <div class="form-grid">
          <div class="field field-full"><label for="measureTitle">Medida</label><input id="measureTitle" name="measure_title" required maxlength="300" placeholder="Ej. Incorporar mesa elevadora y limitar sacos a 15 kg" /></div>
          <div class="field"><label for="causeRef">Causa / factor asociado</label><input id="causeRef" name="cause_ref" maxlength="300" placeholder="Ej. Carga manual a ras de suelo" /></div>
          <div class="field"><label for="stopLevel">Nivel de intervención</label><select id="stopLevel" name="stop_level"><option>E — Eliminación</option><option>S — Sustitución</option><option>T - Ingeniería</option><option>O — Organización</option><option>P — Protección</option></select></div>
          <div class="field"><label for="reduction">Reducción estimada (%)</label><input id="reduction" name="estimated_reduction_pct" type="number" min="0" max="100" value="60" /></div>
          <div class="field"><label for="viability">Viabilidad</label><select id="viability" name="viability"><option>Alta</option><option>Media</option><option>Baja</option></select></div>
          <div class="field"><label for="cost">Coste estimado</label><input id="cost" name="cost_estimate" maxlength="80" placeholder="Ej. 8.500 €" /></div>
          <div class="field"><label for="responsible">Responsable</label><input id="responsible" name="responsible" maxlength="160" placeholder="Jefatura de obra / PRL" /></div>
          <div class="field"><label for="dueDate">Fecha objetivo</label><input id="dueDate" name="due_date" type="date" /></div>
          <div class="field"><label for="icpePre">ICPE previo</label><input id="icpePre" name="icpe_pre" type="number" min="0" max="100" step="0.1" value="${cohort.analytics.icpe_global}" /></div>
          <div class="field field-full"><label for="actionNotes">Notas</label><textarea id="actionNotes" name="notes" maxlength="1500"></textarea></div>
        </div>
        <div class="form-actions"><button class="btn btn-primary" type="submit">Crear medida</button></div>
      </form>
      <section class="stack" style="margin-top:16px">
        ${cohort.action_plans.map((action) => `<article class="card">
          <div class="card-header"><div><p class="eyebrow">${esc(action.status)} · ${esc(action.stop_level)}</p><h3>${esc(action.measure_title)}</h3><p class="muted">${esc(action.cause_ref)}</p></div><strong style="font-size:24px">${action.delta_rr_pct !== null ? `−${action.delta_rr_pct}%` : "Pend."}</strong></div>
          <div class="grid grid-3">
            <div><span class="muted">Responsable</span><p><strong>${esc(action.responsible)}</strong></p></div>
            <div><span class="muted">Fecha objetivo</span><p><strong>${esc(action.due_date)}</strong></p></div>
            <div><span class="muted">Coste</span><p><strong>${esc(action.cost_estimate)}</strong></p></div>
          </div>
          <form class="form-grid" style="margin-top:14px" data-form="update-action" data-id="${action.id}">
            <div class="field"><label>Estado</label><select name="status">${["Propuesta", "Aprobada", "En curso", "Implantada", "Verificada"].map((status) => `<option ${action.status === status ? "selected" : ""}>${status}</option>`).join("")}</select></div>
            <div class="field"><label>ICPE posterior</label><input name="icpe_post" type="number" min="0" max="100" step="0.1" value="${action.icpe_post ?? ""}" /></div>
            <div class="field"><label>Validación trabajadores (%)</label><input name="worker_validation_pct" type="number" min="0" max="100" value="${action.worker_validation_pct ?? ""}" /></div>
            <div class="field"><label>Sin nuevos riesgos</label><select name="no_new_risks"><option value="1" ${action.no_new_risks ? "selected" : ""}>Sí</option><option value="0" ${!action.no_new_risks ? "selected" : ""}>No / revisar</option></select></div>
            <div class="field field-full"><label>Notas de verificación</label><textarea name="notes" maxlength="1500">${esc(action.notes)}</textarea></div>
            <div class="field-full form-actions"><button class="btn btn-primary" type="submit">Guardar seguimiento</button><button class="btn btn-danger" type="button" data-action="delete-action" data-id="${action.id}">Eliminar medida</button></div>
          </form>
        </article>`).join("") || `<div class="card muted">Sin medidas registradas.</div>`}
      </section>`;
  }

  function renderReports() {
    const cohort = activeCohort();
    if (!cohort) return;
    const analytics = cohort.analytics;
    const seal = cohort.report_seal;
    $("#view").innerHTML = `
      <div class="no-print form-actions" style="margin:0 0 16px">
        <button class="btn btn-dark" data-action="print-report">Imprimir / PDF</button>
        <button class="btn btn-outline" data-action="export-report">Exportar JSON</button>
      </div>
      <article class="report-sheet" id="reportSheet">
        <header class="report-head">
          <div><p class="eyebrow">INFORME ERGONÓMICO DE OBRA</p><h1>${esc(cohort.name)}</h1><p class="muted">${esc(cohort.code)} · ${esc(cohort.department)}</p></div>
          <div style="text-align:right"><strong>PRISMA-ERGO</strong><br /><span class="muted">Construcción · v2.2.1</span><br /><span class="muted">${esc(seal?.issued_date || new Date().toISOString().slice(0, 10))}</span></div>
        </header>
        <div class="report-meta">
          <div><span>Empresa</span><strong>${esc(state.data.study.company_name)}</strong></div>
          <div><span>Obra / centro</span><strong>${esc(state.data.study.work_center)}</strong></div>
          <div><span>Evaluador</span><strong>${esc(state.data.study.evaluator_name)}</strong></div>
          <div><span>Plantilla</span><strong>${cohort.headcount} personas</strong></div>
          <div><span>Respuestas</span><strong>${analytics.n_responses} (${analytics.participation_pct}%)</strong></div>
          <div><span>ICPE global</span><strong>${analytics.icpe_global} / 100 ${badge(analytics.semaphore)}</strong></div>
        </div>
        <section>
          <h3>1. Tareas evaluadas</h3>
          <div class="table-wrap"><table><thead><tr><th>Tarea</th><th>Min/día</th><th>Postura</th><th>Rotación</th></tr></thead><tbody>${cohort.tasks.map((task) => `<tr><td>${esc(task.name)}</td><td>${task.duration_min}</td><td>${esc(task.posture_summary)}</td><td>${esc(task.rotation_notes)}</td></tr>`).join("")}</tbody></table></div>
        </section>
        <section style="margin-top:22px">
          <h3>2. Evaluación técnica</h3>
          <div class="table-wrap"><table><thead><tr><th>Método</th><th>Tarea</th><th>Resultado</th><th>CBT</th></tr></thead><tbody>${cohort.technical_evals.map((evaluation) => `<tr><td>${esc(evaluation.method)}</td><td>${esc(evaluation.task_name)}</td><td>${esc(evaluation.result_summary)}</td><td>${evaluation.normalized_cbt}</td></tr>`).join("") || `<tr><td colspan="4">Sin evaluaciones técnicas registradas.</td></tr>`}</tbody></table></div>
        </section>
        <section style="margin-top:22px">
          <h3>3. Plan de mejora</h3>
          <div class="table-wrap"><table><thead><tr><th>Medida</th><th>Responsable</th><th>Fecha</th><th>Estado</th></tr></thead><tbody>${cohort.action_plans.map((action) => `<tr><td>${esc(action.measure_title)}</td><td>${esc(action.responsible)}</td><td>${esc(action.due_date)}</td><td>${esc(action.status)}</td></tr>`).join("") || `<tr><td colspan="4">Sin medidas registradas.</td></tr>`}</tbody></table></div>
        </section>
        <div class="report-disclaimer"><strong>Alcance y límites.</strong> Este informe es una herramienta de apoyo a la prevención de riesgos laborales. No sustituye la formación en prevención, la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI, los permisos de trabajo ni las obligaciones legales aplicables a la obra. No constituye un diagnóstico médico ni certifica el cumplimiento normativo. Las decisiones deben validarse por el profesional de PRL competente y con participación de los trabajadores.</div>
        ${seal ? `<div class="seal"><strong>Sello de integridad:</strong> ${esc(seal.seal_code)}<br /><strong>Referencia de licencia:</strong> ${esc(seal.canonical_summary.split("|")[3] || "")}<br /><strong>Fecha de emisión:</strong> ${esc(seal.issued_date)}</div>` : `<div class="seal">Sin sello: no hay licencia activa vigente.</div>`}
      </article>`;
  }

  async function loadAdminData() {
    state.adminData = await api("admin/security");
  }

  async function renderAdmin() {
    $("#view").innerHTML = `<section class="card"><h3>Cargando administración…</h3></section>`;
    try {
      if (!state.adminData) await loadAdminData();
    } catch (error) {
      $("#view").innerHTML = `<section class="card error">${esc(error.message)}</section>`;
      return;
    }
    const study = state.data.study;
    const license = state.data.license;
    const admin = state.adminData;
    $("#view").innerHTML = `
      <section class="grid grid-2">
        <form class="card" data-form="study">
          <h3>Datos del estudio</h3>
          <div class="form-grid">
            <div class="field field-full"><label>Empresa</label><input name="company_name" value="${esc(study.company_name)}" maxlength="160" required /></div>
            <div class="field field-full"><label>CIF / sector</label><input name="cif_sector" value="${esc(study.cif_sector)}" maxlength="160" /></div>
            <div class="field field-full"><label>Obra / centro</label><input name="work_center" value="${esc(study.work_center)}" maxlength="200" /></div>
            <div class="field"><label>Evaluador</label><input name="evaluator_name" value="${esc(study.evaluator_name)}" maxlength="160" /></div>
            <div class="field"><label>Acreditación</label><input name="evaluator_credential" value="${esc(study.evaluator_credential)}" maxlength="300" /></div>
            <div class="field"><label>Mínimo de respuestas anónimas</label><input name="min_anon_responses" type="number" min="2" max="100" value="${study.min_anon_responses}" /></div>
          </div>
          <div class="form-actions"><button class="btn btn-primary" type="submit">Guardar datos</button></div>
        </form>
        <section class="card">
          <h3>Licencia y protección</h3>
          <p><strong>${license.valid ? "Licencia activa" : "Sin licencia activa"}</strong></p>
          ${license.valid ? `<p class="muted">${esc(license.org_name)} · Plan ${esc(license.plan_tier)} · ${license.max_seats} puestos · Vence ${esc(license.expires_ymd)}</p>` : `<p class="error">Las funciones administrativas permanecen bloqueadas hasta disponer de una licencia vigente.</p>`}
          <div class="stack">
            <div><span class="muted">Sesión</span><p><strong>Token HMAC con caducidad de 8 horas</strong></p></div>
            <div><span class="muted">API</span><p><strong>Autenticación, licencia y rate limiting por ruta</strong></p></div>
            <div><span class="muted">Datos</span><p><strong>Validación de encuestas y límites de petición</strong></p></div>
          </div>
        </section>
      </section>
      <form class="card" style="margin-top:16px" data-form="create-license">
        <h3>Emitir licencia</h3>
        <div class="form-grid-3">
          <div class="field"><label>Entidad</label><input name="org_name" required maxlength="160" /></div>
          <div class="field"><label>Plan</label><select name="plan_tier"><option>PRO</option><option>CORP</option><option>OWNR</option></select></div>
          <div class="field"><label>Puestos</label><input name="max_seats" type="number" min="1" max="999" value="3" /></div>
          <div class="field"><label>Vencimiento</label><input name="expires_ymd" type="date" value="2027-12-31" /></div>
        </div>
        <div class="form-actions"><button class="btn btn-dark" type="submit">Emitir licencia firmada</button></div>
      </form>
      <section class="card" style="margin-top:16px">
        <div class="card-header"><div><h3>Licencias registradas</h3><p class="muted">Las claves se muestran enmascaradas.</p></div></div>
        <div class="table-wrap"><table><thead><tr><th>Entidad</th><th>Clave</th><th>Plan</th><th>Puestos</th><th>Vence</th><th>Estado</th><th></th></tr></thead><tbody>${admin.licenses.map((item) => `<tr><td>${esc(item.org_name)}</td><td><code>${esc(item.license_key)}</code></td><td>${esc(item.plan_tier)}</td><td>${item.max_seats}</td><td>${esc(item.expires_ymd)}</td><td>${item.is_active ? "Activa" : "Revocada"}</td><td><button class="btn btn-sm ${item.is_active ? "btn-danger" : "btn-outline"}" data-action="toggle-license" data-id="${item.id}">${item.is_active ? "Revocar" : "Reactivar"}</button></td></tr>`).join("")}</tbody></table></div>
      </section>
      <section class="card" style="margin-top:16px">
        <h3>Eventos de seguridad</h3>
        <div class="table-wrap"><table><thead><tr><th>Fecha</th><th>Evento</th><th>IP</th><th>Detalle</th></tr></thead><tbody>${admin.events.map((event) => `<tr><td>${esc(event.created_at)}</td><td>${esc(event.event_type)}</td><td>${esc(event.client_ip)}</td><td>${esc(event.detail)}</td></tr>`).join("")}</tbody></table></div>
      </section>`;
  }

  function renderPublicSurvey() {
    const { study, cohort } = state.publicCohort;
    const regions = state.publicCohort.catalogs?.regions || [
      ["cervical", "Cuello"], ["hombros", "Hombros"], ["dorsal", "Espalda dorsal"], ["lumbar", "Espalda lumbar"],
      ["codos", "Codos / antebrazos"], ["munecas", "Muñecas / manos"], ["caderas", "Caderas / muslos"], ["rodillas", "Rodillas"], ["pies", "Tobillos / pies"],
    ].map(([key, label]) => ({ key, label }));
    const exposures = state.publicCohort.catalogs?.exposures || [
      ["E1", "Sedestación estática prolongada"], ["E2", "Bipedestación, rodilla flexionada o cuclillas"], ["E3", "Posturas forzadas de cuello"],
      ["E4", "Flexión o torsión de tronco"], ["E5", "Brazos sobre hombros o alcances lejanos"], ["E6", "Repetitividad, agarre o vibraciones"],
      ["E7", "Manipulación de cargas"], ["E8", "Uso intensivo de pantallas"], ["E9", "Disconfort ambiental"], ["E10", "Ritmo o presión de tiempos"],
    ].map(([key, label]) => ({ key, label }));
    $("#publicSurveyContent").innerHTML = `
      <header class="public-hero">
        <img src="icon.svg" alt="" width="58" height="58" />
        <div><p class="eyebrow" style="color:#fbbf24">ENCUESTA ANÓNIMA · CONSTRUCCIÓN</p><h1>${esc(cohort.name)}</h1><p>${esc(study.company_name)} · ${esc(study.work_center)}</p></div>
      </header>
      <aside class="disclaimer"><strong>Tu participación es voluntaria y no solicita identidad.</strong><p>No incluyas nombres, DNI ni datos que puedan identificar a otras personas. Esta encuesta es una herramienta de apoyo y no sustituye la formación, la evaluación de riesgos, la vigilancia de la salud ni la supervisión técnica.</p></aside>
      <form class="card" data-form="public-survey">
        <input type="hidden" name="cohort_id" value="${cohort.id}" />
        <input type="hidden" name="survey_token" value="${esc(state.publicToken)}" />
        <h3>1. Datos generales</h3>
        <div class="form-grid-3">
          <div class="field"><label>Antigüedad en la tarea</label><select name="tenure"><option value="&lt; 6 meses">&lt; 6 meses</option><option value="6–24 meses">6–24 meses</option><option value="2–5 años" selected>2–5 años</option><option value="&gt; 5 años">&gt; 5 años</option></select></div>
          <div class="field"><label>Turno</label><select name="shift"><option>Mañana</option><option>Tarde</option><option>Noche</option><option>Rotativo</option></select></div>
          <div class="field"><label>Horas diarias aproximadas</label><input name="daily_hours" type="number" min="0.5" max="24" step="0.5" value="8" /></div>
          <div class="field"><label style="display:flex;align-items:center;gap:8px"><input type="checkbox" name="effective_rotation" value="1" /> Alterno tareas que cambian realmente el esfuerzo muscular</label></div>
        </div>
        <h3 class="survey-section">2. Molestias o dolor</h3>
        <p class="muted">Valora intensidad, frecuencia e impacto en tu actividad habitual.</p>
        ${regions.map((region) => `<div class="survey-region">
          <strong>${esc(region.label)}</strong>
          <div class="field"><label>Intensidad (0–3)</label><select name="sym_${region.key}_s"><option value="0">0 — Sin molestia</option><option value="1">1 — Leve</option><option value="2">2 — Moderada</option><option value="3">3 — Intensa</option></select></div>
          <div class="field"><label>Frecuencia (0–3)</label><select name="sym_${region.key}_f"><option value="0">0 — Nunca</option><option value="1">1 — Ocasional</option><option value="2">2 — Frecuente</option><option value="3">3 — Diaria</option></select></div>
          <div class="field"><label>Impacto (0–2)</label><select name="sym_${region.key}_i"><option value="0">0 — No limita</option><option value="1">1 — Modifica tarea</option><option value="2">2 — Impide tarea</option></select></div>
        </div>`).join("")}
        <h3 class="survey-section">3. Exposición durante la jornada</h3>
        <p class="muted">Indica el porcentaje aproximado de tu jornada en el que aparece cada factor.</p>
        ${exposures.map((exposure) => `<div class="exposure-row"><label for="exp_${exposure.key}">${esc(exposure.label)}</label><input id="exp_${exposure.key}" name="exp_${exposure.key}" type="range" min="0" max="100" step="5" value="0" data-range-output="out_${exposure.key}" /><output id="out_${exposure.key}" for="exp_${exposure.key}">0%</output></div>`).join("")}
        <h3 class="survey-section">4. Comentarios voluntarios</h3>
        <div class="form-grid">
          <div class="field"><label>¿Qué tareas te provocan más molestias?</label><textarea name="open_pain_tasks" maxlength="2000"></textarea></div>
          <div class="field"><label>¿Qué cambiarías para mejorar?</label><textarea name="open_proposals" maxlength="2000"></textarea></div>
        </div>
        <div class="form-actions"><button class="btn btn-primary" type="submit">Enviar encuesta anónima</button></div>
      </form>`;
  }

  async function initPublicSurvey(rawToken) {
    const tokenValue = (rawToken || "").trim().toUpperCase();
    if (!tokenValue) return showLogin();
    try {
      const cohortData = await api(`public-cohort?token=${encodeURIComponent(tokenValue)}`);
      state.publicToken = tokenValue;
      state.publicCohort = { ...cohortData };
      // Los catálogos no se exponen en el endpoint público; se usan catálogos locales del navegador.
      $("#loginScreen").hidden = true;
      $("#appShell").hidden = true;
      $("#publicSurveyScreen").hidden = false;
      renderPublicSurvey();
      window.scrollTo(0, 0);
    } catch (error) {
      $("#loginScreen").hidden = false;
      $("#appShell").hidden = true;
      $("#publicSurveyScreen").hidden = true;
      $("#loginError").textContent = error.message;
    }
  }

  async function handleSubmit(event) {
    const form = event.target.closest("form[data-form]");
    if (!form) return;
    event.preventDefault();
    const kind = form.dataset.form;
    const formData = new FormData(form);
    const data = Object.fromEntries(formData.entries());
    try {
      if (kind === "create-cohort") {
        data.headcount = Number(data.headcount);
        await api("cohorts", { method: "POST", body: JSON.stringify(data) });
        toast("Colectivo creado");
        await loadState();
      } else if (kind === "create-task") {
        data.cohort_id = Number(data.cohort_id);
        data.duration_min = Number(data.duration_min);
        data.exposure_keys = formData.getAll("exposure_keys");
        await api("tasks", { method: "POST", body: JSON.stringify(data) });
        toast("Tarea guardada");
        await loadState();
      } else if (kind === "update-task") {
        data.exposure_keys = formData.getAll("exposure_keys");
        await api(`tasks/${form.dataset.id}`, { method: "PUT", body: JSON.stringify(data) });
        toast("Exposiciones de la tarea actualizadas");
        await loadState();
      } else if (kind === "relink-technical") {
        data.task_id = Number(data.task_id);
        await api(`technical-evals/${form.dataset.id}`, { method: "PUT", body: JSON.stringify(data) });
        toast("Evaluación vinculada a la tarea");
        await loadState();
      } else if (kind === "technical") {
        const fields = TECH_FIELDS[state.techMethod];
        const inputs = {};
        for (const field of fields) {
          if (field.type === "checkbox") inputs[field.name] = form.elements[field.name].checked;
          else if (field.type === "number") inputs[field.name] = Number(form.elements[field.name].value);
          else inputs[field.name] = form.elements[field.name].value;
        }
        const result = window.PrismaAlgorithms[`calc${state.techMethod}`](inputs);
        const taskSelect = form.elements.task_id;
        state.techResult = { ...result, inputs, taskId: Number(taskSelect.value), taskName: taskSelect.options[taskSelect.selectedIndex].text };
        renderTechnical();
      } else if (kind === "create-action") {
        data.cohort_id = Number(data.cohort_id);
        data.icpe_pre = Number(data.icpe_pre);
        data.estimated_reduction_pct = Number(data.estimated_reduction_pct);
        await api("actions", { method: "POST", body: JSON.stringify(data) });
        toast("Medida creada");
        await loadState();
      } else if (kind === "update-action") {
        const payload = {
          status: data.status,
          icpe_post: data.icpe_post === "" ? null : Number(data.icpe_post),
          worker_validation_pct: data.worker_validation_pct === "" ? null : Number(data.worker_validation_pct),
          no_new_risks: data.no_new_risks === "1",
          notes: data.notes,
        };
        await api(`actions/${form.dataset.id}`, { method: "PATCH", body: JSON.stringify(payload) });
        toast("Seguimiento actualizado");
        await loadState();
      } else if (kind === "study") {
        data.min_anon_responses = Number(data.min_anon_responses);
        await api("study", { method: "PUT", body: JSON.stringify(data) });
        toast("Datos del estudio guardados");
        await loadState();
      } else if (kind === "create-license") {
        data.max_seats = Number(data.max_seats);
        await api("licenses", { method: "POST", body: JSON.stringify(data) });
        state.adminData = null;
        toast("Licencia emitida");
        await loadState();
      } else if (kind === "public-survey") {
        const symptoms = {};
        const exposures = {};
        for (const [key, value] of Object.entries(data)) {
          if (key.startsWith("sym_")) {
            const [, region, field] = key.split("_");
            symptoms[region] = symptoms[region] || {};
            symptoms[region][field] = Number(value);
          } else if (key.startsWith("exp_")) {
            exposures[key.slice(4)] = Number(value);
          }
        }
        const payload = {
          cohort_id: Number(data.cohort_id),
          survey_token: data.survey_token,
          tenure: data.tenure,
          shift: data.shift,
          daily_hours: Number(data.daily_hours),
          effective_rotation: data.effective_rotation === "1",
          symptoms,
          exposures,
          open_pain_tasks: data.open_pain_tasks,
          open_proposals: data.open_proposals,
        };
        await api("surveys", { method: "POST", body: JSON.stringify(payload) });
        $("#publicSurveyContent").innerHTML = `<section class="card" style="text-align:center;padding:44px 24px"><p class="eyebrow">ENCUESTA REGISTRADA</p><h1>Gracias por participar</h1><p class="muted">Tu respuesta se ha incorporado de forma agregada al colectivo.</p><div class="report-disclaimer" style="text-align:left">Recuerda: esta herramienta no sustituye la formación ni las obligaciones de prevención. Si tienes dolor persistente o una limitación importante, comunícalo por los cauces sanitarios y de PRL de tu empresa.</div></section>`;
      }
    } catch (error) {
      toast(error.message);
      if (kind === "public-survey") $("#publicSurveyContent").insertAdjacentHTML("afterbegin", `<div class="disclaimer error">${esc(error.message)}</div>`);
    }
  }

  async function handleClick(event) {
    const nav = event.target.closest("[data-view]");
    if (nav) {
      state.view = nav.dataset.view;
      state.techResult = null;
      renderView();
      return;
    }
    const button = event.target.closest("[data-action]");
    if (!button) return;
    const action = button.dataset.action;
    try {
      if (action === "go") {
        state.view = button.dataset.view;
        renderView();
      } else if (action === "select-method") {
        state.techMethod = button.dataset.method;
        state.techResult = null;
        renderTechnical();
      } else if (action === "save-technical") {
        if (!state.techResult) return;
        const cohort = activeCohort();
        await api("technical-evals", {
          method: "POST",
          body: JSON.stringify({
            cohort_id: cohort.id,
            task_id: state.techResult.taskId,
            method: state.techMethod,
            inputs: state.techResult.inputs,
            evaluator: state.data.study.evaluator_name,
          }),
        });
        state.techResult = null;
        toast("Evaluación guardada");
        await loadState();
      } else if (action === "copy-survey") {
        await navigator.clipboard.writeText(button.dataset.url);
        toast("Enlace de encuesta copiado");
      } else if (action === "delete-task") {
        if (!confirm("¿Eliminar esta tarea?")) return;
        await api(`tasks/${button.dataset.id}`, { method: "DELETE" });
        await loadState();
      } else if (action === "delete-tech") {
        if (!confirm("¿Eliminar esta evaluación técnica?")) return;
        await api(`technical-evals/${button.dataset.id}`, { method: "DELETE" });
        await loadState();
      } else if (action === "delete-action") {
        if (!confirm("¿Eliminar esta medida?")) return;
        await api(`actions/${button.dataset.id}`, { method: "DELETE" });
        await loadState();
      } else if (action === "print-report") {
        window.print();
      } else if (action === "export-report") {
        const cohort = activeCohort();
        const payload = {
          product: state.data.product,
          study: state.data.study,
          cohort,
          exported_at: new Date().toISOString(),
        };
        const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
        const link = document.createElement("a");
        link.href = URL.createObjectURL(blob);
        link.download = `PRISMA-ERGO_Construccion_${cohort.code}_${new Date().toISOString().slice(0, 10)}.json`;
        link.click();
        setTimeout(() => URL.revokeObjectURL(link.href), 1000);
      } else if (action === "toggle-license") {
        await api("licenses/toggle", { method: "POST", body: JSON.stringify({ id: Number(button.dataset.id) }) });
        state.adminData = null;
        toast("Estado de licencia actualizado");
        await loadState();
      }
    } catch (error) {
      toast(error.message);
    }
  }

  function handleInput(event) {
    const input = event.target;
    if (input.matches("[data-range-output]")) {
      const output = document.getElementById(input.dataset.rangeOutput);
      if (output) output.textContent = `${input.value}%`;
    }
  }

  async function init() {
    document.addEventListener("submit", handleSubmit);
    document.addEventListener("click", handleClick);
    document.addEventListener("input", handleInput);
    $("#globalCohortSelect").addEventListener("change", (event) => selectCohort(event.target.value));
    $("#logoutBtn").addEventListener("click", logout);
    $("#loginForm").addEventListener("submit", async (event) => {
      event.preventDefault();
      const password = $("#password").value;
      try {
        const result = await api("login", { method: "POST", body: JSON.stringify({ password }) });
        sessionStorage.setItem(TOKEN_KEY, result.token);
        $("#password").value = "";
        $("#loginError").textContent = "";
        showApp();
        await loadState();
      } catch (error) {
        $("#loginError").textContent = error.message;
      }
    });

    let deferredPrompt = null;
    $("#installBtn").addEventListener("click", async () => {
      if (!deferredPrompt) return;
      deferredPrompt.prompt();
      await deferredPrompt.userChoice;
      deferredPrompt = null;
      $("#installBtn").hidden = true;
    });
    window.addEventListener("beforeinstallprompt", (event) => {
      event.preventDefault();
      deferredPrompt = event;
      $("#installBtn").hidden = false;
    });

    const params = new URLSearchParams(location.search);
    const surveyToken = params.get("survey");
    if (surveyToken) {
      await initPublicSurvey(surveyToken);
    } else if (token()) {
      showApp();
      try { await loadState(); } catch (_) { showLogin(); }
    } else {
      showLogin();
    }
  }

  init();
})();
