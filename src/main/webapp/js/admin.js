// ==========================================
// AHSS ADMIN DASHBOARD
// Every module reads and writes Oracle through the Java servlets.
// ==========================================
(function () {
  "use strict";

  const BUILD = "admin.js build 2026-12-21";
  console.info(BUILD);

  const { $, $$, esc, table, toast, confirmBox, api, post, initShell, busy,
          today, thisMonth, dayLabel, statusBadge } = window.AHSS;

  // ---------- state (loaded from the database) ----------
  let classes = [];
  let students = [];
  let teachers = [];
  let assignments = [];
  let subjects = [];
  let ttOptions = { days: [], assignments: [] };
  let timetable = [];
  let fees = [];
  let editingSlot = 0;

  const money = value =>
    "Rs " + Number(value || 0).toLocaleString("en-PK", { maximumFractionDigits: 2 });

  const classNameOf = id =>
    (classes.find(item => item.classId === id) || {}).className;

  const activeTeachers = () => teachers.filter(t => t.status === "ACTIVE");

  const classOptions = first =>
    (first ? `<option value="">${esc(first)}</option>` : "") +
    classes.map(c => `<option value="${c.classId}">${esc(c.className)}</option>`).join("");

  const teacherOptions = (first, list = activeTeachers()) =>
    (first ? `<option value="">${esc(first)}</option>` : "") +
    list.map(t => `<option value="${t.teacherId}">${esc(t.fullName)}</option>`).join("");

  const genderLabel = g =>
    g === "M" || g === "Male" ? "Male" : g === "F" || g === "Female" ? "Female" : "—";

  const emailOk = email => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);

  function fail(error) {
    console.error(error);
    toast(error.message || "Something went wrong.", "danger");
  }

  // ---------- generic edit dialog ----------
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
        try {
          await onSave(values);
          modal.hide();
        } catch (error) {
          $("#editError").textContent = error.message;
          $("#editError").classList.remove("d-none");
        }
      });
    });
    modal.show();
  }

  // ==========================================
  // LOADERS
  // ==========================================
  async function loadBase() {
    const [classData, studentData, teacherData] = await Promise.all([
      api("admin/students", { action: "getClasses" }),
      api("admin/students", { action: "getStudents" }),
      api("admin/teachers", { action: "getTeachers" })
    ]);

    classes = classData;
    teachers = teacherData;
    students = studentData.map(s => ({
      id: s.studentId,
      name: s.fullName,
      gender: s.Gender?.[0] || "",
      dob: s.dob || "",
      admissionDate: s.admissionDate || "",
      classId: s.classId ?? null,
      className: s.className || classNameOf(s.classId) || "—",
      email: s.email || ""
    }));
    refreshAll();
  }

  async function loadStats() {
    try {
      const s = await api("admin/stats", { action: "getStats" });
      $("#statStudents").textContent = s.students;
      $("#statTeachers").textContent = s.teachers;
      $("#statClasses").textContent = s.classes;
      $("#statPresent").textContent = s.teachersPresentToday;
      $("#statFeesPaid").textContent = money(s.feesPaidAmount);
      $("#statFeesUnpaid").textContent = money(s.feesUnpaidAmount);
      $("#statOverdue").textContent = s.feesOverdueCount;
      $("#statSlots").textContent = s.timetableEntries;
      $("#classSummary").innerHTML = table(
        ["Class", "Class Teacher", "Students"],
        s.classSummary.map(c => [
          esc(c.className), esc(c.teacherName || "Unassigned"), c.studentCount
        ]));
    } catch (error) { fail(error); }
  }

  async function loadAssignments() {
    try {
      [assignments, subjects] = await Promise.all([
        api("admin/classes", { action: "getAssignments" }),
        api("admin/classes", { action: "getSubjects" })
      ]);
      renderAssignments();
    } catch (error) { fail(error); }
  }

  async function loadTimetable() {
    try {
      const filter = $("#ttFilter").value;
      [ttOptions, timetable] = await Promise.all([
        api("admin/timetable", { action: "getOptions" }),
        api("admin/timetable", { action: "getTimetable", classId: filter || undefined })
      ]);
      renderTimetableForm();
      renderTimetable();
    } catch (error) { fail(error); }
  }

  async function loadFees() {
    try {
      const data = await api("admin/fees", {
        action: "getFees",
        status: $("#feeStatusFilter").value || undefined,
        classId: $("#feeClassFilter").value || undefined
      });
      fees = data.fees;
      $("#feePaid").textContent = money(data.summary.paidAmount);
      $("#feeUnpaid").textContent = money(data.summary.unpaidAmount);
      $("#feeOverdue").textContent = data.summary.overdueCount;
      renderFees();
    } catch (error) { fail(error); }
  }

  async function loadTeacherAttendance() {
    try {
      const date = $("#tattDate").value || today();
      const rows = await api("admin/attendance", { action: "getAttendance", date });
      $("#tattTable").innerHTML = table(
        ["ID", "Teacher", "Status"],
        rows.map(t => [
          t.teacherId,
          esc(t.fullName),
          `<select class="form-select form-select-sm tatt-select" style="max-width:160px"
                   data-teacher="${t.teacherId}">
             ${[["P", "Present"], ["A", "Absent"], ["L", "Leave"]].map(([v, l]) => `
               <option value="${v}" ${(t.status || "P") === v ? "selected" : ""}>${l}</option>
             `).join("")}
           </select>`
        ]));
      updateTattCounts();
    } catch (error) { fail(error); }
  }

  // ==========================================
  // STUDENTS
  // ==========================================
  function renderStudents() {
    const query = $("#stSearch").value.trim().toLowerCase();
    const selected = $("#stFilter").value;
    const filtered = students.filter(s =>
      (!selected || String(s.classId) === selected) &&
      `${s.id} ${s.name} ${s.email}`.toLowerCase().includes(query));

    $("#studentCount").textContent = students.length;
    $("#studentTable").innerHTML = table(
      ["ID", "Name", "Class", "Gender", "Date of Birth", "Email", "Action"],
      filtered.map(s => [
        s.id, esc(s.name), esc(s.className), genderLabel(s.gender),
        esc(s.dob || "—"), esc(s.email || "—"),
        `<button class="btn btn-sm btn-outline-primary" data-act="edit-student"
                 data-id="${s.id}"><i class="ti ti-edit me-1"></i>Edit</button>`
      ]));
  }

  function renderRemoveStudents() {
    const query = $("#rmStSearch").value.trim().toLowerCase();
    const selected = $("#rmStClass").value;
    const filtered = students.filter(s =>
      (!selected || String(s.classId) === selected) &&
      `${s.id} ${s.name}`.toLowerCase().includes(query));

    $("#removeStudentTable").innerHTML = table(
      ["ID", "Name", "Class", "Gender", "Action"],
      filtered.map(s => [
        s.id, esc(s.name), esc(s.className), genderLabel(s.gender),
        `<button class="btn btn-sm btn-outline-danger" data-act="remove-student"
                 data-id="${s.id}"><i class="ti ti-trash me-1"></i>Remove</button>`
      ]));
  }

  $("#studentForm").addEventListener("submit", async event => {
    event.preventDefault();
    const name = $("#stName").value.trim();
    const gender = $("#stGender").value;
    const dob = $("#stDob").value;
    const classId = $("#stClass").value;
    const email = $("#stEmail").value.trim();
    const password = $("#stPass").value;

    if (!name || !gender || !dob || !classId || !email || !password)
      return toast("Please fill in all student fields.", "danger");
    if (!emailOk(email)) return toast("Please enter a valid email address.", "danger");
    if (password.length < 6) return toast("Password must be at least 6 characters.", "danger");

    await busy(event.submitter, async () => {
      try {
        const result = await post("admin/students", {
          action: "addStudent", fullName: name, gender, dob, classId, email, password
        });
        event.target.reset();
        await loadBase();
        toast(result.message || `Student "${name}" registered successfully.`);
      } catch (error) { fail(error); }
    });
  });

  // ==========================================
  // TEACHERS
  // ==========================================
  function renderTeachers() {
    const query = $("#thSearch").value.trim().toLowerCase();
    const filtered = teachers.filter(t =>
      `${t.teacherId} ${t.fullName} ${t.email}`.toLowerCase().includes(query));

    $("#teacherCount").textContent = teachers.length;
    $("#teacherTable").innerHTML = table(
      ["ID", "Name", "Phone", "Email", "Classes", "Status", "Action"],
      filtered.map(t => [
        t.teacherId, esc(t.fullName), esc(t.phone || "—"), esc(t.email || "—"),
        esc((t.classes || []).join(", ") || "—"), statusBadge(t.status),
        t.status === "ACTIVE"
          ? `<button class="btn btn-sm btn-outline-primary" data-act="edit-teacher"
                     data-id="${t.teacherId}"><i class="ti ti-edit me-1"></i>Edit</button>`
          : ""
      ]));
  }

  function renderRemoveTeachers() {
    const query = $("#rmThSearch").value.trim().toLowerCase();
    const filtered = activeTeachers().filter(t =>
      `${t.teacherId} ${t.fullName}`.toLowerCase().includes(query));

    $("#removeTeacherTable").innerHTML = table(
      ["ID", "Name", "Phone", "Classes", "Action"],
      filtered.map(t => [
        t.teacherId, esc(t.fullName), esc(t.phone || "—"),
        esc((t.classes || []).join(", ") || "—"),
        `<button class="btn btn-sm btn-outline-danger" data-act="remove-teacher"
                 data-id="${t.teacherId}"><i class="ti ti-trash me-1"></i>Remove</button>`
      ]));
  }

  $("#teacherForm").addEventListener("submit", async event => {
    event.preventDefault();
    const fullName = $("#thName").value.trim();
    const phone = $("#thPhone").value.trim();
    const email = $("#thEmail").value.trim();
    const password = $("#thPass").value;

    if (!fullName || !phone || !email || !password)
      return toast("Please fill in all teacher fields.", "danger");
    if (!emailOk(email)) return toast("Please enter a valid email address.", "danger");
    if (password.length < 6) return toast("Password must be at least 6 characters.", "danger");

    await busy(event.submitter, async () => {
      try {
        const result = await post("admin/teachers",
          { action: "addTeacher", fullName, phone, email, password });
        event.target.reset();
        await loadBase();
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  // ==========================================
  // CLASSES
  // ==========================================
  function renderClasses() {
    $("#clTeacher").innerHTML = teacherOptions("No class teacher");
    $("#classTable").innerHTML = table(
      ["Class", "Class Teacher", "Students", "Action"],
      classes.map(c => [
        esc(c.className), esc(c.classTeacherName || "Unassigned"), c.studentCount,
        `<div class="d-flex gap-1">
           <button class="btn btn-sm btn-outline-primary" data-act="edit-class"
                   data-id="${c.classId}"><i class="ti ti-edit me-1"></i>Edit</button>
           <button class="btn btn-sm btn-outline-danger" data-act="delete-class"
                   data-id="${c.classId}"><i class="ti ti-trash me-1"></i>Delete</button>
         </div>`
      ]));
  }

  $("#classForm").addEventListener("submit", async event => {
    event.preventDefault();
    const className = $("#clName").value.trim();
    if (!className) return toast("Please enter a class name.", "danger");

    await busy(event.submitter, async () => {
      try {
        const result = await post("admin/classes", {
          action: "addClass", className, teacherId: $("#clTeacher").value || undefined
        });
        event.target.reset();
        await loadBase();
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  // ==========================================
  // TEACHER ASSIGNMENTS (teacher + class + subject)
  // ==========================================
  function renderAssignments() {
    $("#asTeacher").innerHTML = teacherOptions("Select teacher");
    $("#asClass").innerHTML = classOptions("Select class");
    $("#asSubject").innerHTML = `<option value="">Select subject</option>` +
      subjects.map(s => `<option value="${s.subjectId}">${esc(s.subjectName)}</option>`).join("");

    $("#assignTable").innerHTML = table(
      ["Class", "Subject", "Teacher", "Action"],
      assignments.map(a => [
        esc(a.className), esc(a.subjectName), esc(a.teacherName),
        `<div class="d-flex gap-1">
           <button class="btn btn-sm btn-outline-primary" data-act="change-assignment"
                   data-id="${a.assignmentId}"><i class="ti ti-switch-horizontal me-1"></i>Change teacher</button>
           <button class="btn btn-sm btn-outline-danger" data-act="remove-assignment"
                   data-id="${a.assignmentId}"><i class="ti ti-trash me-1"></i>Remove</button>
         </div>`
      ]));
  }

  $("#assignForm").addEventListener("submit", async event => {
    event.preventDefault();
    const teacherId = $("#asTeacher").value;
    const classId = $("#asClass").value;
    const subjectId = $("#asSubject").value;
    if (!teacherId || !classId || !subjectId)
      return toast("Please select a teacher, a class and a subject.", "danger");

    await busy(event.submitter, async () => {
      try {
        const result = await post("admin/classes",
          { action: "addAssignment", teacherId, classId, subjectId });
        await Promise.all([loadAssignments(), loadBase()]);
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  $("#asAddSubject").addEventListener("click", async event => {
    const subjectName = $("#asNewSubject").value.trim();
    if (!subjectName) return toast("Enter the new subject name first.", "danger");
    await busy(event.currentTarget, async () => {
      try {
        const result = await post("admin/classes", { action: "addSubject", subjectName });
        $("#asNewSubject").value = "";
        await loadAssignments();
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  // ==========================================
  // TIMETABLE
  // ==========================================
  function ttRows() { return ttOptions.assignments; }

  function renderTimetableForm() {
    const classMap = new Map();
    ttRows().forEach(a => classMap.set(a.classId, a.className));
    const keepClass = $("#ttClass").value;

    $("#ttClass").innerHTML = `<option value="">Select class</option>` +
      [...classMap].map(([id, name]) => `<option value="${id}">${esc(name)}</option>`).join("");
    $("#ttClass").value = keepClass;

    $("#ttDay").innerHTML = ttOptions.days
      .map(d => `<option value="${d}">${dayLabel(d)}</option>`).join("");

    const keepFilter = $("#ttFilter").value;
    $("#ttFilter").innerHTML = classOptions("All classes");
    $("#ttFilter").value = keepFilter;
    fillTtTeachers();
  }

  function fillTtTeachers(selectedTeacher, selectedSubject) {
    const classId = Number($("#ttClass").value);
    const seen = new Map();
    ttRows().filter(a => a.classId === classId)
      .forEach(a => seen.set(a.teacherId, a.teacherName));
    $("#ttTeacher").innerHTML = `<option value="">Select teacher</option>` +
      [...seen].map(([id, name]) => `<option value="${id}">${esc(name)}</option>`).join("");
    if (selectedTeacher) $("#ttTeacher").value = String(selectedTeacher);
    fillTtSubjects(selectedSubject);
  }

  function fillTtSubjects(selectedSubject) {
    const classId = Number($("#ttClass").value);
    const teacherId = Number($("#ttTeacher").value);
    const list = ttRows().filter(a => a.classId === classId && a.teacherId === teacherId);
    $("#ttSubject").innerHTML = `<option value="">Select subject</option>` +
      list.map(a => `<option value="${a.subjectId}">${esc(a.subjectName)}</option>`).join("");
    if (selectedSubject) $("#ttSubject").value = String(selectedSubject);
  }

  function renderTimetable() {
    $("#ttCount").textContent = timetable.length;
    $("#ttTable").innerHTML = table(
      ["Day", "Time", "Class", "Subject", "Teacher", "Action"],
      timetable.map(t => [
        dayLabel(t.dayOfWeek), `${esc(t.startTime)} – ${esc(t.endTime)}`,
        esc(t.className), esc(t.subjectName), esc(t.teacherName),
        `<div class="d-flex gap-1">
           <button class="btn btn-sm btn-outline-primary" data-act="edit-slot"
                   data-id="${t.timetableId}"><i class="ti ti-edit me-1"></i>Edit</button>
           <button class="btn btn-sm btn-outline-danger" data-act="delete-slot"
                   data-id="${t.timetableId}"><i class="ti ti-trash me-1"></i>Delete</button>
         </div>`
      ]));
  }

  function resetTtForm() {
    editingSlot = 0;
    $("#ttForm").reset();
    $("#ttCancel").classList.add("d-none");
    $("#ttSave").innerHTML = `<i class="ti ti-device-floppy me-1"></i>Save Timetable Entry`;
    $("#ttFormTitle").textContent = "Create Timetable Entry";
    fillTtTeachers();
  }

  $("#ttClass").addEventListener("change", () => fillTtTeachers());
  $("#ttTeacher").addEventListener("change", () => fillTtSubjects());
  $("#ttFilter").addEventListener("change", loadTimetable);
  $("#ttCancel").addEventListener("click", resetTtForm);

  $("#ttForm").addEventListener("submit", async event => {
    event.preventDefault();
    const params = {
      classId: $("#ttClass").value, teacherId: $("#ttTeacher").value,
      subjectId: $("#ttSubject").value, dayOfWeek: $("#ttDay").value,
      startTime: $("#ttStart").value, endTime: $("#ttEnd").value
    };
    if (Object.values(params).some(v => !v))
      return toast("Please select the class, teacher, subject, day and both times.", "danger");

    await busy(event.submitter, async () => {
      try {
        const result = await post("admin/timetable", editingSlot
          ? { action: "updateEntry", timetableId: editingSlot, ...params }
          : { action: "addEntry", ...params });
        resetTtForm();
        await loadTimetable();
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  // ==========================================
  // FEES
  // ==========================================
  function renderFees() {
    $("#feeTable").innerHTML = table(
      ["Student", "Class", "Month", "Amount", "Due Date", "Paid On", "Status", "Action"],
      fees.map(f => [
        esc(f.studentName), esc(f.className), esc(f.feeMonth), money(f.amount),
        esc(f.dueDate), esc(f.payDate || "—"),
        statusBadge(f.status) + (f.overdue ? ` <span class="badge bg-label-danger">Overdue</span>` : ""),
        f.status === "UNPAID"
          ? `<div class="d-flex gap-1">
               <button class="btn btn-sm btn-success" data-act="pay-fee" data-id="${f.feeId}">
                 <i class="ti ti-check me-1"></i>Mark paid</button>
               <button class="btn btn-sm btn-outline-danger" data-act="delete-fee" data-id="${f.feeId}">
                 <i class="ti ti-trash me-1"></i>Delete</button>
             </div>`
          : `<button class="btn btn-sm btn-outline-secondary" data-act="unpay-fee"
                     data-id="${f.feeId}">Mark unpaid</button>`
      ]));
  }

  function fillFeeSelects() {
    const keepStudent = $("#feeStudent").value;
    $("#feeStudent").innerHTML = `<option value="">Select student</option>` +
      students.map(s => `<option value="${s.id}">${esc(s.name)} (${esc(s.className)})</option>`).join("");
    $("#feeStudent").value = keepStudent;
    $("#fcClass").innerHTML = classOptions("Select class");
    const keepFilter = $("#feeClassFilter").value;
    $("#feeClassFilter").innerHTML = classOptions("All classes");
    $("#feeClassFilter").value = keepFilter;
  }

  $("#feeForm").addEventListener("submit", async event => {
    event.preventDefault();
    const params = {
      studentId: $("#feeStudent").value, month: $("#feeMonth").value,
      amount: $("#feeAmount").value, dueDate: $("#feeDue").value
    };
    if (Object.values(params).some(v => !v))
      return toast("Please select the student, month, amount and due date.", "danger");
    if (Number(params.amount) <= 0) return toast("Amount must be greater than 0.", "danger");

    await busy(event.submitter, async () => {
      try {
        const result = await post("admin/fees", { action: "addFee", ...params });
        $("#feeAmount").value = "";
        await Promise.all([loadFees(), loadStats()]);
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  $("#feeClassForm").addEventListener("submit", async event => {
    event.preventDefault();
    const params = {
      classId: $("#fcClass").value, month: $("#fcMonth").value,
      amount: $("#fcAmount").value, dueDate: $("#fcDue").value
    };
    if (Object.values(params).some(v => !v))
      return toast("Please select the class, month, amount and due date.", "danger");
    if (Number(params.amount) <= 0) return toast("Amount must be greater than 0.", "danger");

    await busy(event.submitter, async () => {
      try {
        const result = await post("admin/fees", { action: "addClassFees", ...params });
        await Promise.all([loadFees(), loadStats()]);
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  ["#feeStatusFilter", "#feeClassFilter"].forEach(s =>
    $(s).addEventListener("change", loadFees));

  // ==========================================
  // TEACHER ATTENDANCE
  // ==========================================
  function updateTattCounts() {
    const values = $$(".tatt-select").map(s => s.value);
    $("#tPresent").textContent = values.filter(v => v === "P").length;
    $("#tAbsent").textContent = values.filter(v => v === "A").length;
    $("#tLeave").textContent = values.filter(v => v === "L").length;
    $("#tTotal").textContent = values.length;
  }

  $("#tattDate").value = today();
  $("#tattDate").max = today();
  $("#tattDate").addEventListener("change", loadTeacherAttendance);
  $("#tattTable").addEventListener("change", updateTattCounts);
  $("#tattAllPresent").addEventListener("click", () => {
    $$(".tatt-select").forEach(s => { s.value = "P"; });
    updateTattCounts();
  });
  $("#tattSave").addEventListener("click", async event => {
    const entries = $$(".tatt-select").map(s => ({
      teacherId: Number(s.dataset.teacher), status: s.value
    }));
    if (!entries.length) return toast("There is no teacher to save.", "warning");
    await busy(event.currentTarget, async () => {
      try {
        const result = await post("admin/attendance", {
          action: "saveAttendance", date: $("#tattDate").value || today(),
          entries: JSON.stringify(entries)
        });
        toast(result.message);
      } catch (error) { fail(error); }
    });
  });

  // ==========================================
  // ROW ACTIONS (edit / remove / pay ...)
  // ==========================================
  document.addEventListener("click", event => {
    const button = event.target.closest("[data-act]");
    if (!button) return;
    const id = Number(button.dataset.id);

    switch (button.dataset.act) {
      case "edit-student": {
        const s = students.find(x => x.id === id);
        if (!s) return;
        openEdit(`Edit student #${s.id}`, [
          { name: "fullName", label: "Full name", value: s.name },
          { name: "gender", label: "Gender", value: s.gender === "Female" || s.gender === "F" ? "F" : "M",
            options: [{ value: "M", label: "Male" }, { value: "F", label: "Female" }] },
          { name: "dob", label: "Date of birth", type: "date", value: s.dob },
          { name: "classId", label: "Class", value: s.classId,
            options: classes.map(c => ({ value: c.classId, label: c.className })) }
        ], async v => {
          await post("admin/students", { action: "updateStudent", studentId: id, ...v });
          await loadBase();
          toast("Student updated successfully.");
        });
        break;
      }
      case "remove-student": {
        const s = students.find(x => x.id === id);
        if (!s) return;
        confirmBox(`Remove student <b>${esc(s.name)}</b> (ID ${id}) and the login account?`,
          async () => {
            try {
              const result = await post("admin/students", { action: "removeStudent", studentId: id });
              await loadBase();
              toast(result.message);
            } catch (error) { fail(error); }
          });
        break;
      }
      case "edit-teacher": {
        const t = teachers.find(x => x.teacherId === id);
        if (!t) return;
        openEdit(`Edit teacher #${t.teacherId}`, [
          { name: "fullName", label: "Full name", value: t.fullName },
          { name: "phone", label: "Phone", value: t.phone }
        ], async v => {
          await post("admin/teachers", { action: "updateTeacher", teacherId: id, ...v });
          await loadBase();
          toast("Teacher updated successfully.");
        });
        break;
      }
      case "remove-teacher": {
        const t = teachers.find(x => x.teacherId === id);
        if (!t) return;
        confirmBox(`Remove teacher <b>${esc(t.fullName)}</b> (ID ${id})?<br>
          <small class="text-muted">The teacher can no longer log in, is removed as class
          teacher, and their class assignments and timetable slots are cleared.
          Attendance and exam records are kept.</small>`,
          async () => {
            try {
              const result = await post("admin/teachers", { action: "removeTeacher", teacherId: id });
              await loadBase();
              toast(result.message);
            } catch (error) { fail(error); }
          });
        break;
      }
      case "edit-class": {
        const c = classes.find(x => x.classId === id);
        if (!c) return;
        openEdit(`Edit class "${c.className}"`, [
          { name: "className", label: "Class name", value: c.className },
          { name: "teacherId", label: "Class teacher", value: c.classTeacherId || "",
            options: [{ value: "", label: "No class teacher" },
              ...activeTeachers().map(t => ({ value: t.teacherId, label: t.fullName }))] }
        ], async v => {
          await post("admin/classes", { action: "updateClass", classId: id, ...v });
          await loadBase();
          toast("Class updated.");
        });
        break;
      }
      case "delete-class": {
        const c = classes.find(x => x.classId === id);
        if (!c) return;
        confirmBox(`Delete class <b>${esc(c.className)}</b>? This only works for a class
          with no students, assignments, timetable, exams or attendance.`, async () => {
          try {
            const result = await post("admin/classes", { action: "deleteClass", classId: id });
            await loadBase();
            toast(result.message);
          } catch (error) { fail(error); }
        });
        break;
      }
      case "change-assignment": {
        const a = assignments.find(x => x.assignmentId === id);
        if (!a) return;
        openEdit(`${a.className} – ${a.subjectName}`, [
          { name: "teacherId", label: "Teacher", value: a.teacherId,
            options: activeTeachers().map(t => ({ value: t.teacherId, label: t.fullName })) }
        ], async v => {
          await post("admin/classes", { action: "updateAssignment", assignmentId: id, ...v });
          await Promise.all([loadAssignments(), loadBase()]);
          toast("Assignment updated.");
        });
        break;
      }
      case "remove-assignment": {
        const a = assignments.find(x => x.assignmentId === id);
        if (!a) return;
        confirmBox(`Remove <b>${esc(a.teacherName)}</b> from <b>${esc(a.className)} –
          ${esc(a.subjectName)}</b>? Matching timetable slots are cleared too.`, async () => {
          try {
            const result = await post("admin/classes", { action: "removeAssignment", assignmentId: id });
            await Promise.all([loadAssignments(), loadBase()]);
            toast(result.message);
          } catch (error) { fail(error); }
        });
        break;
      }
      case "edit-slot": {
        const t = timetable.find(x => x.timetableId === id);
        if (!t) return;
        editingSlot = id;
        $("#ttClass").value = String(t.classId);
        fillTtTeachers(t.teacherId, t.subjectId);
        $("#ttDay").value = t.dayOfWeek;
        $("#ttStart").value = t.startTime;
        $("#ttEnd").value = t.endTime;
        $("#ttCancel").classList.remove("d-none");
        $("#ttSave").innerHTML = `<i class="ti ti-device-floppy me-1"></i>Update Timetable Entry`;
        $("#ttFormTitle").textContent = "Edit Timetable Entry";
        window.scrollTo({ top: 0, behavior: "smooth" });
        break;
      }
      case "delete-slot": {
        const t = timetable.find(x => x.timetableId === id);
        if (!t) return;
        confirmBox(`Delete <b>${esc(t.subjectName)}</b> for <b>${esc(t.className)}</b> on
          ${dayLabel(t.dayOfWeek)} ${esc(t.startTime)}–${esc(t.endTime)}?`, async () => {
          try {
            const result = await post("admin/timetable", { action: "deleteEntry", timetableId: id });
            if (editingSlot === id) resetTtForm();
            await Promise.all([loadTimetable(), loadStats()]);
            toast(result.message);
          } catch (error) { fail(error); }
        });
        break;
      }
      case "pay-fee":
        busy(button, async () => {
          try {
            const result = await post("admin/fees", { action: "markPaid", feeId: id });
            await Promise.all([loadFees(), loadStats()]);
            toast(result.message);
          } catch (error) { fail(error); }
        });
        break;
      case "unpay-fee":
        busy(button, async () => {
          try {
            const result = await post("admin/fees", { action: "markUnpaid", feeId: id });
            await Promise.all([loadFees(), loadStats()]);
            toast(result.message);
          } catch (error) { fail(error); }
        });
        break;
      case "delete-fee":
        confirmBox("Delete this unpaid fee record?", async () => {
          try {
            const result = await post("admin/fees", { action: "deleteFee", feeId: id });
            await Promise.all([loadFees(), loadStats()]);
            toast(result.message);
          } catch (error) { fail(error); }
        });
        break;
      default:
    }
  });

  // ==========================================
  // FILTERS, REFRESH, START
  // ==========================================
  ["#stSearch", "#stFilter"].forEach(s => {
    $(s).addEventListener("input", renderStudents);
    $(s).addEventListener("change", renderStudents);
  });
  ["#rmStSearch", "#rmStClass"].forEach(s => {
    $(s).addEventListener("input", renderRemoveStudents);
    $(s).addEventListener("change", renderRemoveStudents);
  });
  $("#thSearch").addEventListener("input", renderTeachers);
  $("#rmThSearch").addEventListener("input", renderRemoveTeachers);

  function refreshClassSelects() {
    const keep = ["#stClass", "#stFilter", "#rmStClass"].map(s => $(s).value);
    $("#stClass").innerHTML = classOptions("Select class");
    $("#stFilter").innerHTML = classOptions("All classes");
    $("#rmStClass").innerHTML = classOptions("All classes");
    ["#stClass", "#stFilter", "#rmStClass"].forEach((s, i) => { $(s).value = keep[i]; });
  }

  function refreshAll() {
    refreshClassSelects();
    fillFeeSelects();
    renderStudents();
    renderRemoveStudents();
    renderTeachers();
    renderRemoveTeachers();
    renderClasses();
  }

  const showSection = initShell(id => {
    if (id === "s-home") loadStats();
    if (id === "s-assign") loadAssignments();
    if (id === "s-timetable") loadTimetable();
    if (id === "s-fees") loadFees();
    if (id === "s-tatt") loadTeacherAttendance();
    if (id === "s-classes") loadBase().catch(fail);
  });

  $("#feeMonth").value = thisMonth();
  $("#fcMonth").value = thisMonth();
  $("#feeDue").value = today();
  $("#fcDue").value = today();

  async function start() {
    try {
      const me = await api("admin/stats", { action: "me" });
      $("#userName").textContent = me.name;
      $("#userId").textContent = me.id;
      $$("[data-name]").forEach(el => { el.textContent = me.name; });
    } catch (error) { fail(error); }
    showSection("s-home");
    loadBase().catch(fail);
  }
  start();
})();
