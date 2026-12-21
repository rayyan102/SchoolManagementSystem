// ==========================================
// AHSS TEACHER DASHBOARD
// All data comes from Oracle through /teacher/api.
// The teacher is identified by the login session on the server.
// ==========================================
(function () {
  "use strict";

  console.info("teacher.js build 2026-12-21");

  const { $, $$, esc, table, toast, confirmBox, api, post, initShell, busy,
          today, statusBadge, percentText, openEdit, weekTable, dayLabel } = window.AHSS;

  const API = "teacher/api";
  const get = (action, params = {}) => api(API, { action, ...params });
  const send = (action, params = {}) => post(API, { action, ...params });

  let classes = [];
  let exams = [];
  let openExam = null;     // exam whose results are being entered
  let timetable = [];
  let reportRows = [];

  const fail = error => { console.error(error); toast(error.message || "Something went wrong.", "danger"); };

  const classById = id => classes.find(c => String(c.classId) === String(id));

  // ==========================================
  // CLASSES
  // ==========================================
  function renderClasses() {
    $("#classesTable").innerHTML = table(
      ["Class", "Students", "My Role", "Subjects I Teach"],
      classes.map(c => [
        esc(c.className), c.studentCount,
        c.isClassTeacher ? `<span class="badge bg-label-primary">Class teacher</span>` : "",
        c.subjects.length
          ? c.subjects.map(s => `<span class="badge bg-label-info me-1">${esc(s.subjectName)}</span>`).join("")
          : "—"
      ]));

    const options = first => (first ? `<option value="">${first}</option>` : "") +
      classes.map(c => `<option value="${c.classId}">${esc(c.className)}</option>`).join("");
    const keep = ["#attClass", "#exClass", "#repClass"].map(s => $(s).value);
    $("#attClass").innerHTML = options("");
    $("#exClass").innerHTML = options("");
    $("#repClass").innerHTML = options("");
    ["#attClass", "#exClass", "#repClass"].forEach((s, i) => { if (keep[i]) $(s).value = keep[i]; });
    fillExamSubjects();
  }

  async function loadClasses() {
    classes = await get("classes");
    renderClasses();
  }

  async function loadDashboard() {
    const d = await get("dashboard");
    $("#tClasses").textContent = d.classes;
    $("#tStudents").textContent = d.students;
    $("#tMarked").textContent = d.attendanceMarkedToday;
    $("#tPeriods").textContent = d.periodsPerWeek;
  }

  // ==========================================
  // TIMETABLE (only this teacher's own periods)
  // ==========================================
  async function loadTimetable() {
    timetable = await get("timetable");
    $("#ttTable").innerHTML = weekTable(timetable, true, false);

    const names = ["SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"];
    const day = names[new Date().getDay()];
    const todays = timetable.filter(t => t.dayOfWeek === day)
      .sort((a, b) => a.startTime.localeCompare(b.startTime));
    $("#todayTable").innerHTML = table(
      ["Time", "Subject", "Class"],
      todays.map(t => [`${esc(t.startTime)} – ${esc(t.endTime)}`, esc(t.subjectName), esc(t.className)]));
  }

  // ==========================================
  // STUDENT ATTENDANCE
  // ==========================================
  async function loadSheet() {
    const classId = $("#attClass").value;
    const date = $("#attDate").value || today();
    if (!classId) {
      $("#attTable").innerHTML = table(["ID", "Student", "Status"], []);
      return updateCounts();
    }
    try {
      const rows = await get("getAttendance", { classId, date });
      $("#attTable").innerHTML = table(
        ["ID", "Student", "Status"],
        rows.map(s => [
          s.studentId, esc(s.fullName),
          `<select class="form-select form-select-sm att-select" style="max-width:160px"
                   data-student="${s.studentId}">
             ${[["P", "Present"], ["A", "Absent"], ["L", "Leave"]].map(([v, l]) =>
               `<option value="${v}" ${(s.status || "P") === v ? "selected" : ""}>${l}</option>`).join("")}
           </select>
           ${s.status ? "" : `<span class="mini-note ms-2">not marked</span>`}`
        ]));
      updateCounts();
    } catch (error) { fail(error); }
  }

  function updateCounts() {
    const v = $$(".att-select").map(s => s.value);
    $("#aPresent").textContent = v.filter(x => x === "P").length;
    $("#aAbsent").textContent = v.filter(x => x === "A").length;
    $("#aLeave").textContent = v.filter(x => x === "L").length;
    $("#aTotal").textContent = v.length;
  }

  $("#attDate").value = today();
  $("#attDate").max = today();
  $("#attClass").addEventListener("change", loadSheet);
  $("#attDate").addEventListener("change", loadSheet);
  $("#attTable").addEventListener("change", updateCounts);
  $("#attAllPresent").addEventListener("click", () => {
    $$(".att-select").forEach(s => { s.value = "P"; });
    updateCounts();
  });
  $("#attSave").addEventListener("click", async event => {
    const entries = $$(".att-select").map(s => ({ studentId: Number(s.dataset.student), status: s.value }));
    if (!entries.length) return toast("There is no student to save.", "warning");
    await busy(event.currentTarget, async () => {
      try {
        const result = await send("saveAttendance", {
          classId: $("#attClass").value, date: $("#attDate").value || today(),
          entries: JSON.stringify(entries)
        });
        toast(result.message);
        loadDashboard();
        loadSheet();
      } catch (error) { fail(error); }
    });
  });

  // ==========================================
  // EXAMS AND RESULTS
  // ==========================================
  function fillExamSubjects() {
    const c = classById($("#exClass").value);
    const subjects = c ? c.subjects : [];
    $("#exSubject").innerHTML = subjects.length
      ? subjects.map(s => `<option value="${s.subjectId}">${esc(s.subjectName)}</option>`).join("")
      : `<option value="">No subject assigned in this class</option>`;
  }
  $("#exClass").addEventListener("change", fillExamSubjects);

  async function loadExams() {
    exams = await get("getExams");
    $("#examTable").innerHTML = table(
      ["Class", "Subject", "Exam", "Date", "Total", "Results", "Action"],
      exams.map(e => [
        esc(e.className), esc(e.subjectName), esc(e.examName), esc(e.examDate),
        e.totalMarks, e.resultsCount,
        `<div class="d-flex gap-1 flex-wrap">
           <button class="btn btn-sm btn-primary" data-act="results" data-id="${e.examId}">
             <i class="ti ti-writing me-1"></i>Results</button>
           <button class="btn btn-sm btn-outline-primary" data-act="edit-exam" data-id="${e.examId}">
             <i class="ti ti-edit me-1"></i>Edit</button>
           <button class="btn btn-sm btn-outline-danger" data-act="delete-exam" data-id="${e.examId}">
             <i class="ti ti-trash me-1"></i>Delete</button>
         </div>`
      ]));
  }

  $("#examForm").addEventListener("submit", async event => {
    event.preventDefault();
    const params = {
      classId: $("#exClass").value, subjectId: $("#exSubject").value,
      examName: $("#exName").value.trim(), examDate: $("#exDate").value,
      totalMarks: $("#exTotal").value
    };
    if (Object.values(params).some(v => !v))
      return toast("Please select the class and subject and fill in the exam name, date and total marks.", "danger");
    await busy(event.submitter, async () => {
      try {
        const result = await send("saveExam", params);
        $("#exName").value = "";
        await loadExams();
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  async function showResults(examId) {
    try {
      const data = await get("getResults", { examId });
      openExam = data.exam;
      $("#resultCard").classList.remove("d-none");
      $("#resultTitle").textContent =
        `${data.exam.examName} – ${data.exam.subjectName} (${data.exam.className})`;
      $("#resultNote").textContent = `Total marks: ${data.exam.totalMarks}`;
      $("#resultTable").innerHTML = table(
        ["ID", "Student", `Marks (max ${data.exam.totalMarks})`, "Grade"],
        data.students.map(s => [
          s.studentId, esc(s.fullName),
          `<input type="number" class="form-control form-control-sm result-input"
                  style="max-width:140px" min="0" max="${data.exam.totalMarks}" step="0.01"
                  data-student="${s.studentId}" value="${s.obtainedMarks ?? ""}">`,
          esc(s.grade || "—")
        ]));
      $("#resultCard").scrollIntoView({ behavior: "smooth" });
    } catch (error) { fail(error); }
  }

  $("#resultSave").addEventListener("click", async event => {
    if (!openExam) return;
    const entries = $$(".result-input").map(i => ({
      studentId: Number(i.dataset.student), marks: i.value
    }));
    await busy(event.currentTarget, async () => {
      try {
        const result = await send("saveResults",
          { examId: openExam.examId, entries: JSON.stringify(entries) });
        toast(result.message);
        await Promise.all([loadExams(), showResults(openExam.examId)]);
      } catch (error) { fail(error); }
    });
  });

  document.addEventListener("click", event => {
    const button = event.target.closest("[data-act]");
    if (!button) return;
    const id = Number(button.dataset.id);
    const exam = exams.find(e => e.examId === id);

    if (button.dataset.act === "results") showResults(id);

    if (button.dataset.act === "edit-exam" && exam) {
      openEdit(`Edit exam "${exam.examName}"`, [
        { name: "examName", label: "Exam name", value: exam.examName },
        { name: "examDate", label: "Exam date", type: "date", value: exam.examDate },
        { name: "totalMarks", label: "Total marks", type: "number", value: exam.totalMarks }
      ], async v => {
        await send("saveExam", { examId: id, ...v });
        await loadExams();
        if (openExam && openExam.examId === id) showResults(id);
        toast("Exam updated.");
      });
    }

    if (button.dataset.act === "delete-exam" && exam) {
      confirmBox(`Delete exam <b>${esc(exam.examName)}</b> (${esc(exam.className)} –
        ${esc(exam.subjectName)}) and its ${exam.resultsCount} saved result(s)?`, async () => {
        try {
          const result = await send("deleteExam", { examId: id });
          if (openExam && openExam.examId === id) {
            openExam = null;
            $("#resultCard").classList.add("d-none");
          }
          await loadExams();
          toast(result.message);
        } catch (error) { fail(error); }
      });
    }

    if (button.dataset.act === "view-student") showStudentReport(Number(button.dataset.id));
  });

  // ==========================================
  // REPORTS
  // ==========================================
  async function loadReport() {
    const classId = $("#repClass").value;
    if (!classId) { reportRows = []; return renderReport(); }
    try {
      reportRows = await get("report", { classId, period: $("#repPeriod").value });
      renderReport();
    } catch (error) { fail(error); }
  }

  function renderReport() {
    const q = $("#repSearch").value.trim().toLowerCase();
    const rows = reportRows.filter(r => `${r.studentId} ${r.fullName}`.toLowerCase().includes(q));
    $("#repTable").innerHTML = table(
      ["ID", "Student", "Present", "Absent", "Leave", "Attendance", "Exams", "Avg Result", "Report"],
      rows.map(r => [
        r.studentId, esc(r.fullName), r.presentDays, r.absentDays, r.leaveDays,
        percentText(r.attendancePercent), r.exams, percentText(r.avgPercent),
        `<button class="btn btn-sm btn-outline-primary" data-act="view-student"
                 data-id="${r.studentId}"><i class="ti ti-eye me-1"></i>View</button>`
      ]));
  }

  async function showStudentReport(studentId) {
    try {
      const d = await get("studentReport", { studentId, period: $("#repPeriod").value });
      $("#detailTitle").textContent = `${d.student.fullName} – ${d.student.className}`;
      const a = d.attendance;
      $("#detailBody").innerHTML = `
        <div class="row g-3 mb-3">
          <div class="col-6 col-md-3"><div class="report-total">Present: <b>${a.presentDays}</b></div></div>
          <div class="col-6 col-md-3"><div class="report-total">Absent: <b>${a.absentDays}</b></div></div>
          <div class="col-6 col-md-3"><div class="report-total">Leave: <b>${a.leaveDays}</b></div></div>
          <div class="col-6 col-md-3"><div class="report-total">Rate: <b>${percentText(a.attendancePercent)}</b></div></div>
        </div>
        <h6>Results</h6>
        <div class="table-responsive mb-3">${table(
          ["Subject", "Exam", "Date", "Marks", "Percent", "Grade"],
          d.results.map(r => [esc(r.subjectName), esc(r.examName), esc(r.examDate),
            `${r.obtainedMarks} / ${r.totalMarks}`, percentText(r.percent), esc(r.grade || "—")]))}</div>
        <h6>Attendance records</h6>
        <div class="table-responsive">${table(
          ["Date", "Status", "Marked by"],
          d.attendanceList.map(r => [esc(r.attendanceDate), statusBadge(r.status), esc(r.markedBy)]))}</div>`;
      bootstrap.Modal.getOrCreateInstance($("#detailModal")).show();
    } catch (error) { fail(error); }
  }

  $("#repClass").addEventListener("change", loadReport);
  $("#repPeriod").addEventListener("change", loadReport);
  $("#repSearch").addEventListener("input", renderReport);

  // ==========================================
  // START
  // ==========================================
  const showSection = initShell(id => {
    if (id === "s-home") { loadDashboard().catch(fail); loadTimetable().catch(fail); }
    if (id === "s-classes") loadClasses().catch(fail);
    if (id === "s-att") loadSheet();
    if (id === "s-tt") loadTimetable().catch(fail);
    if (id === "s-res") loadExams().catch(fail);
    if (id === "s-rep") loadReport();
  });

  async function start() {
    try {
      const me = await get("me");
      $("#userName").textContent = me.name;
      $("#userId").textContent = me.id;
      $$("[data-name]").forEach(el => { el.textContent = me.name; });
      await loadClasses();
    } catch (error) { fail(error); }
    showSection("s-home");
  }
  start();
})();
