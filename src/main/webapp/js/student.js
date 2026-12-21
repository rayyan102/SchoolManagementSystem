// ==========================================
// AHSS STUDENT DASHBOARD (read-only)
// All data comes from Oracle through /student/api.
// The student and the class come from the login session on the server.
// ==========================================
(function () {
  "use strict";

  console.info("student.js build 2026-12-21");

  const { $, esc, table, toast, api, initShell, statusBadge, percentText, weekTable } = window.AHSS;

  const get = (action, params = {}) => api("student/api", { action, ...params });
  const fail = error => { console.error(error); toast(error.message || "Something went wrong.", "danger"); };
  const dash = value => (value === null || value === undefined || value === "") ? "—" : value;

  // ---------- profile (read-only) ----------
  async function loadProfile() {
    const me = await get("me");
    $("#userName").textContent = me.name;
    $("#userId").textContent = me.id;
    document.querySelectorAll("[data-name]").forEach(el => { el.textContent = me.name; });
    $("#studentWelcomeId").textContent = me.id;
    $("#studentWelcomeClass").textContent = me.className;
    $("#menuName").textContent = me.name;
    $("#menuId").textContent = me.id;
    $("#menuClass").textContent = me.className;
    $("#menuGender").textContent = me.gender;
    $("#menuDob").textContent = dash(me.dateOfBirth);
    $("#menuAdmission").textContent = dash(me.admissionDate);
    $("#menuEmail").textContent = dash(me.email);
  }

  const menu = $("#studentProfileMenu");
  $("#profileMenuButton").addEventListener("click", event => {
    event.stopPropagation();
    const open = menu.classList.toggle("d-none") === false;
    $("#profileMenuButton").setAttribute("aria-expanded", String(open));
  });
  document.addEventListener("click", event => {
    if (!menu.contains(event.target)) menu.classList.add("d-none");
  });

  // ---------- attendance ----------
  async function loadDashboardStats() {
    const data = await get("attendance", { period: "all" });
    $("#sPresent").textContent = data.totals.presentDays;
    $("#sAbsent").textContent = data.totals.absentDays;
    $("#sLeave").textContent = data.totals.leaveDays;
    $("#sPercent").textContent = percentText(data.totals.attendancePercent);
  }

  async function loadAttendance() {
    try {
      const data = await get("attendance", { period: $("#attPeriod").value });
      $("#stPresentTotal").textContent = data.totals.presentDays;
      $("#stAbsentTotal").textContent = data.totals.absentDays;
      $("#stLeaveTotal").textContent = data.totals.leaveDays;
      $("#stRateTotal").textContent = percentText(data.totals.attendancePercent);
      $("#attTable").innerHTML = table(
        ["Date", "Status", "Marked by"],
        data.records.map(r => [esc(r.attendanceDate), statusBadge(r.status), esc(r.markedBy)]));
    } catch (error) { fail(error); }
  }
  $("#attPeriod").addEventListener("change", loadAttendance);

  // ---------- class ----------
  async function loadClass() {
    try {
      const c = await get("classInfo");
      $("#clName").textContent = c.className;
      $("#clTeacher").textContent = dash(c.classTeacherName);
      $("#clStudentId").textContent = c.studentId;
      $("#subjectTable").innerHTML = table(
        ["Subject", "Teacher"],
        c.subjects.map(s => [esc(s.subjectName), esc(s.teacherName)]));
    } catch (error) { fail(error); }
  }

  // ---------- timetable (own class only) ----------
  async function loadTimetable() {
    try {
      $("#ttTable").innerHTML = weekTable(await get("timetable"), false, true);
    } catch (error) { fail(error); }
  }

  // ---------- results ----------
  async function loadResults() {
    try {
      const rows = await get("results", { period: $("#resPeriod").value });
      $("#resTable").innerHTML = table(
        ["Subject", "Exam", "Date", "Marks", "Percent", "Grade"],
        rows.map(r => [esc(r.subjectName), esc(r.examName), esc(r.examDate),
          `${r.obtainedMarks} / ${r.totalMarks}`, percentText(r.percent), esc(r.grade || "—")]));
    } catch (error) { fail(error); }
  }
  $("#resPeriod").addEventListener("change", loadResults);

  // ---------- report ----------
  async function loadReport() {
    try {
      const d = await get("report", { period: $("#repPeriod").value });
      $("#repRate").textContent = percentText(d.attendance.attendancePercent);
      $("#repPresent").textContent = d.attendance.presentDays;
      $("#repAbsent").textContent = `${d.attendance.absentDays} / ${d.attendance.leaveDays}`;
      $("#repAvg").textContent = percentText(d.averagePercent);

      // average per subject
      const bySubject = new Map();
      d.results.forEach(r => {
        const item = bySubject.get(r.subjectName) || { sum: 0, count: 0 };
        item.sum += r.percent;
        item.count += 1;
        bySubject.set(r.subjectName, item);
      });
      $("#repResults").innerHTML = table(
        ["Subject", "Exams", "Average"],
        [...bySubject].map(([name, v]) =>
          [esc(name), v.count, percentText(Math.round(v.sum * 10 / v.count) / 10)]));
    } catch (error) { fail(error); }
  }
  $("#repPeriod").addEventListener("change", loadReport);

  const showSection = initShell(id => {
    if (id === "s-home") loadDashboardStats().catch(fail);
    if (id === "s-att") loadAttendance();
    if (id === "s-class") loadClass();
    if (id === "s-tt") loadTimetable();
    if (id === "s-res") loadResults();
    if (id === "s-rep") loadReport();
  });

  async function start() {
    try { await loadProfile(); } catch (error) { fail(error); }
    showSection("s-home");
  }
  start();
})();
