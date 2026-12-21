// ==========================================
// AHSS shared helpers (used by Admin, Teacher and Student dashboards)
// No business data is stored in the browser: everything comes from
// the Java servlets and the Oracle database.
// ==========================================
(function (w) {
  "use strict";

  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];

  const esc = value =>
    String(value ?? "").replace(/[&<>"']/g, character => ({
      "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);

  const pad = n => String(n).padStart(2, "0");

  // local date as yyyy-mm-dd (not UTC, so the day is right in every timezone)
  const toDateString = d =>
    `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
  const today = () => toDateString(new Date());
  const thisMonth = () => today().slice(0, 7);

  const DAY_LABEL = {
    MONDAY: "Monday", TUESDAY: "Tuesday", WEDNESDAY: "Wednesday",
    THURSDAY: "Thursday", FRIDAY: "Friday", SATURDAY: "Saturday"
  };
  const dayLabel = day => DAY_LABEL[day] || day || "—";

  function table(headers, rows) {
    return `
      <table class="table table-hover">
        <thead>
          <tr>${headers.map(header => `<th>${header}</th>`).join("")}</tr>
        </thead>
        <tbody>
          ${rows.length
            ? rows.map(row =>
                `<tr>${row.map(cell => `<td>${cell}</td>`).join("")}</tr>`
              ).join("")
            : `<tr><td colspan="${headers.length}"
                   class="text-center text-muted py-4">No records found</td></tr>`}
        </tbody>
      </table>`;
  }

  function toast(message, type = "success") {
    const box = $("#toastBox");
    if (!box) return;
    box.innerHTML = `
      <div class="alert alert-${type} alert-dismissible" role="alert">
        ${esc(message)}
        <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
      </div>`;
    window.scrollTo({ top: 0, behavior: "smooth" });
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => { box.innerHTML = ""; }, 5000);
  }

  function confirmBox(message, onYes) {
    $("#confirmText").innerHTML = message;
    const modal = bootstrap.Modal.getOrCreateInstance($("#confirmModal"));
    const yes = $("#confirmYes");
    const fresh = yes.cloneNode(true);
    yes.replaceWith(fresh);
    fresh.addEventListener("click", () => { modal.hide(); onYes(); });
    modal.show();
  }

  // GET sends the parameters in the URL, POST sends them as a form body.
  async function api(url, params = {}, method = "GET") {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null) qs.append(key, value);
    });

    const options = {
      credentials: "same-origin",
      cache: "no-store",
      headers: { Accept: "application/json" }
    };
    let target = url;
    if (method === "GET") {
      target += (url.includes("?") ? "&" : "?") + qs.toString();
    } else {
      options.method = "POST";
      options.headers["Content-Type"] = "application/x-www-form-urlencoded";
      options.body = qs.toString();
    }

    const response = await fetch(target, options);
    let data = null;
    try { data = await response.json(); } catch (e) { data = null; }

    if (response.status === 401) {
      location.replace("Login.html?error=session");
      throw new Error("Please sign in first.");
    }
    if (!response.ok) {
      throw new Error((data && (data.message || data.error)) || "Server request failed.");
    }
    return data;
  }

  const post = (url, params) => api(url, params, "POST");

  // ---------- page shell: menu, quick links, password toggles ----------
  function initShell(onShow) {
    function showSection(id) {
      $$(".section").forEach(section =>
        section.classList.toggle("d-none", section.id !== id));
      $$(".menu-link[data-section]").forEach(link => {
        const active = link.dataset.section === id;
        link.parentElement.classList.toggle("active", active);
        if (active && $("#pageTitle")) {
          $("#pageTitle").textContent = link.textContent.trim();
        }
      });
      window.scrollTo(0, 0);
      if (onShow) onShow(id);
    }
    $$(".menu-link[data-section]").forEach(link =>
      link.addEventListener("click", event => {
        event.preventDefault();
        showSection(link.dataset.section);
      }));
    document.addEventListener("click", event => {
      const go = event.target.closest("[data-goto]");
      if (go) showSection(go.dataset.goto);
    });
    $$(".pw-toggle").forEach(toggle =>
      toggle.addEventListener("click", () => {
        const input = toggle.parentElement.querySelector("input");
        const show = input.type === "password";
        input.type = show ? "text" : "password";
        const icon = toggle.querySelector("i");
        if (icon) icon.className = show ? "ti ti-eye" : "ti ti-eye-off";
      }));
    return showSection;
  }

  // disables a button while an async action is running
  async function busy(button, work) {
    if (button) button.disabled = true;
    try { return await work(); }
    finally { if (button) button.disabled = false; }
  }

  const statusBadge = (status, labels = {}) => {
    const map = {
      P: ["success", "Present"], A: ["danger", "Absent"], L: ["warning", "Leave"],
      PAID: ["success", "Paid"], UNPAID: ["warning", "Unpaid"],
      ACTIVE: ["success", "Active"], LEFT: ["secondary", "Left"]
    };
    const [color, text] = map[status] || ["secondary", status || "—"];
    return `<span class="badge bg-label-${color}">${esc(labels[status] || text)}</span>`;
  };

  const percentText = value => value === null || value === undefined ? "—" : `${value}%`;


  // generic edit dialog: needs the #editModal markup of the page
  function openEdit(title, fields, onSave) {
    $("#editTitle").textContent = title;
    $("#editError").classList.add("d-none");
    $("#editBody").innerHTML = fields.map(f => `
      <div class="mb-3">
        <label class="form-label" for="ef_${f.name}">${esc(f.label)}</label>
        ${f.options
          ? `<select class="form-select" id="ef_${f.name}">
               ${f.options.map(o => `
                 <option value="${esc(o.value)}"
                   ${String(o.value) === String(f.value) ? "selected" : ""}>
                   ${esc(o.label)}</option>`).join("")}
             </select>`
          : `<input class="form-control" id="ef_${f.name}"
                    type="${f.type || "text"}" value="${esc(f.value)}">`}
      </div>`).join("");
    const modal = bootstrap.Modal.getOrCreateInstance($("#editModal"));
    const old = $("#editSave");
    const fresh = old.cloneNode(true);
    old.replaceWith(fresh);
    fresh.addEventListener("click", async () => {
      const values = {};
      fields.forEach(f => { values[f.name] = $("#ef_" + f.name).value.trim(); });
      await busy(fresh, async () => {
        try { await onSave(values); modal.hide(); }
        catch (error) {
          $("#editError").textContent = error.message;
          $("#editError").classList.remove("d-none");
        }
      });
    });
    modal.show();
  }

  // timetable rows grouped by day (Monday..Saturday) as one table
  function weekTable(rows, showClass, showTeacher) {
    const order = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
    const headers = ["Day", "Time", "Subject"];
    if (showClass) headers.push("Class");
    if (showTeacher) headers.push("Teacher");
    const sorted = [...rows].sort((a, b) =>
      order.indexOf(a.dayOfWeek) - order.indexOf(b.dayOfWeek) ||
      String(a.startTime).localeCompare(String(b.startTime)));
    return table(headers, sorted.map(r => {
      const cells = [dayLabel(r.dayOfWeek), `${esc(r.startTime)} – ${esc(r.endTime)}`, esc(r.subjectName)];
      if (showClass) cells.push(esc(r.className));
      if (showTeacher) cells.push(esc(r.teacherName));
      return cells;
    }));
  }

  w.AHSS = {
    $, $$, esc, table, toast, confirmBox, api, post, initShell, busy,
    today, thisMonth, dayLabel, statusBadge, percentText, openEdit, weekTable
  };
})(window);
