(function () {
/* AHSS Admin dashboard (demo mode, data kept in localStorage so the
   Teacher and Student dashboards see the same students). */
const $ = s => document.querySelector(s);
const today = new Date().toISOString().slice(0, 10);

// ---------- demo session guard (only when opened as a file) ----------
if (location.protocol === 'file:' && sessionStorage.getItem('ahss_role') !== 'ADMIN') {
  location.replace('login.html?error=session');
}
document.querySelectorAll('.logout-link').forEach(a => a.addEventListener('click', () => sessionStorage.removeItem('ahss_role')));

// ---------- storage ----------
const read = (k, d) => { try { return JSON.parse(localStorage.getItem('ahss_' + k)) ?? d; } catch { return d; } };
const write = (k, v) => localStorage.setItem('ahss_' + k, JSON.stringify(v));

const seedStudents = [
  {id:201,name:'Student One',className:'Class 1'},{id:202,name:'Ayesha Khan',className:'Class 1'},{id:203,name:'Ali Ahmed',className:'Class 1'},{id:204,name:'Fatima Noor',className:'Class 1'},
  {id:205,name:'Hamza Malik',className:'Class 2'},{id:206,name:'Zainab Ali',className:'Class 2'},{id:207,name:'Usman Raza',className:'Class 2'},{id:208,name:'Hira Shah',className:'Class 2'}
];
const seedTeachers = [
  {id:101,name:'Teacher One',phone:'0300-0000000',email:'teacher1@ahss.edu'},
  {id:102,name:'Teacher Two',phone:'0301-1111111',email:'teacher2@ahss.edu'}
];
const seedClasses = [{name:'Class 1',teacher:'Teacher One'},{name:'Class 2',teacher:'Teacher One'}];

let students = read('students', seedStudents);
let teachers = read('teachers', seedTeachers);
let classes = read('classes', seedClasses);
let tAtt = read('teacherAttendance', {});          // { 'YYYY-MM-DD': { teacherId: 'P'|'A'|'L' } }

// ---------- helpers ----------
const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const nextId = (list, start) => list.reduce((m, x) => Math.max(m, x.id), start - 1) + 1;
const emailOk = e => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(e);
const emailTaken = e => [...students, ...teachers].some(x => (x.email || '').toLowerCase() === e.toLowerCase());

function table(headers, rows) {
  return `<table class="table table-hover"><thead><tr>${headers.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${
    rows.length ? rows.map(r => `<tr>${r.map(c => `<td>${c}</td>`).join('')}</tr>`).join('')
    : `<tr><td colspan="${headers.length}" class="text-center text-muted py-4">No records found</td></tr>`}</tbody></table>`;
}
function toast(msg, type = 'success') {
  const box = $('#toastBox');
  box.innerHTML = `<div class="alert alert-${type} alert-dismissible" role="alert">${esc(msg)}<button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>`;
  window.scrollTo({ top: 0, behavior: 'smooth' });
  clearTimeout(toast.t); toast.t = setTimeout(() => { box.innerHTML = ''; }, 4000);
}
function confirmBox(text, onYes) {
  $('#confirmText').innerHTML = text;
  const modal = bootstrap.Modal.getOrCreateInstance($('#confirmModal'));
  const yes = $('#confirmYes'); const fresh = yes.cloneNode(true); yes.replaceWith(fresh);
  fresh.addEventListener('click', () => { modal.hide(); onYes(); });
  modal.show();
}
const classOptions = (first) => (first ? `<option value="">${first}</option>` : '') + classes.map(c => `<option>${esc(c.name)}</option>`).join('');
const teacherOptions = (sel) => `<option value="">Unassigned</option>` + teachers.map(t => `<option ${t.name === sel ? 'selected' : ''}>${esc(t.name)}</option>`).join('');
const genderLabel = g => g === 'M' ? 'Male' : g === 'F' ? 'Female' : '—';
const removeBtn = (kind, id) => `<button class="btn btn-sm btn-outline-danger" data-remove="${kind}" data-id="${id}"><i class="ti ti-trash me-1"></i>Remove</button>`;

// ---------- navigation ----------
function showSection(id) {
  document.querySelectorAll('.section').forEach(s => s.classList.toggle('d-none', s.id !== id));
  document.querySelectorAll('.menu-link[data-section]').forEach(a => {
    const active = a.dataset.section === id;
    a.parentElement.classList.toggle('active', active);
    if (active) $('#pageTitle').textContent = a.textContent.trim();
  });
  if (id === 's-tatt') renderTeacherAttendance();
  window.scrollTo(0, 0);
}
document.querySelectorAll('.menu-link[data-section]').forEach(a => a.addEventListener('click', e => { e.preventDefault(); showSection(a.dataset.section); }));
document.querySelectorAll('[data-goto]').forEach(b => b.addEventListener('click', () => showSection(b.dataset.goto)));
document.querySelectorAll('.pw-toggle').forEach(t => t.addEventListener('click', () => {
  const inp = t.parentElement.querySelector('input'); const show = inp.type === 'password';
  inp.type = show ? 'text' : 'password'; t.querySelector('i').className = show ? 'ti ti-eye' : 'ti ti-eye-off';
}));

// ---------- renderers ----------
function renderStats() {
  $('#statStudents').textContent = students.length;
  $('#statTeachers').textContent = teachers.length;
  $('#statClasses').textContent = classes.length;
  const day = tAtt[today] || {};
  $('#statPresent').textContent = teachers.filter(t => day[t.id] === 'P').length;
  $('#classSummary').innerHTML = table(['Class', 'Class Teacher', 'Students'],
    classes.map(c => [esc(c.name), esc(c.teacher || 'Unassigned'), students.filter(s => s.className === c.name).length]));
}
function renderStudents() {
  const q = $('#stSearch').value.trim().toLowerCase(), cls = $('#stFilter').value;
  const list = students.filter(s => (!cls || s.className === cls) && `${s.id} ${s.name} ${s.email || ''}`.toLowerCase().includes(q));
  $('#studentCount').textContent = students.length;
  $('#studentTable').innerHTML = table(['ID', 'Name', 'Class', 'Gender', 'Date of Birth', 'Email'],
    list.map(s => [s.id, esc(s.name), esc(s.className), genderLabel(s.gender), esc(s.dob || '—'), esc(s.email || '—')]));
}
function renderRemoveStudents() {
  const q = $('#rmStSearch').value.trim().toLowerCase(), cls = $('#rmStClass').value;
  const list = students.filter(s => (!cls || s.className === cls) && `${s.id} ${s.name}`.toLowerCase().includes(q));
  $('#removeStudentTable').innerHTML = table(['ID', 'Name', 'Class', 'Gender', ''],
    list.map(s => [s.id, esc(s.name), esc(s.className), genderLabel(s.gender), removeBtn('student', s.id)]));
}
const classesOf = t => classes.filter(c => c.teacher === t.name).map(c => c.name);
function renderTeachers() {
  const q = $('#thSearch').value.trim().toLowerCase();
  const list = teachers.filter(t => `${t.id} ${t.name} ${t.email || ''}`.toLowerCase().includes(q));
  $('#teacherCount').textContent = teachers.length;
  $('#teacherTable').innerHTML = table(['ID', 'Name', 'Phone', 'Email', 'Classes'],
    list.map(t => [t.id, esc(t.name), esc(t.phone || '—'), esc(t.email || '—'), esc(classesOf(t).join(', ') || '—')]));
}
function renderRemoveTeachers() {
  const q = $('#rmThSearch').value.trim().toLowerCase();
  const list = teachers.filter(t => `${t.id} ${t.name}`.toLowerCase().includes(q));
  $('#removeTeacherTable').innerHTML = table(['ID', 'Name', 'Phone', 'Classes', ''],
    list.map(t => [t.id, esc(t.name), esc(t.phone || '—'), esc(classesOf(t).join(', ') || '—'), removeBtn('teacher', t.id)]));
}
function renderClasses() {
  $('#clTeacher').innerHTML = teacherOptions('');
  $('#classTable').innerHTML = table(['Class', 'Class Teacher', 'Students', ''],
    classes.map((c, i) => [esc(c.name),
      `<select class="form-select form-select-sm" style="max-width:220px" data-class-teacher="${i}">${teacherOptions(c.teacher)}</select>`,
      students.filter(s => s.className === c.name).length,
      removeBtn('class', i)]));
}
function renderTeacherAttendance() {
  const date = $('#tattDate').value || today, saved = tAtt[date] || {};
  $('#tattTable').innerHTML = table(['ID', 'Teacher', 'Status'], teachers.map(t => [t.id, esc(t.name),
    `<select class="form-select form-select-sm tatt-select" style="max-width:160px" data-teacher="${t.id}">
      ${[['P','Present'],['A','Absent'],['L','Leave']].map(([v, l]) => `<option value="${v}" ${(saved[t.id] || 'P') === v ? 'selected' : ''}>${l}</option>`).join('')}</select>`]));
  updateTattCounts();
}
function updateTattCounts() {
  const v = [...document.querySelectorAll('.tatt-select')].map(s => s.value);
  $('#tPresent').textContent = v.filter(x => x === 'P').length;
  $('#tAbsent').textContent = v.filter(x => x === 'A').length;
  $('#tLeave').textContent = v.filter(x => x === 'L').length;
  $('#tTotal').textContent = v.length;
}
function refreshClassSelects() {
  const keep = { st: $('#stClass').value, f: $('#stFilter').value, r: $('#rmStClass').value };
  $('#stClass').innerHTML = classOptions('Select class');
  $('#stFilter').innerHTML = classOptions('All classes');
  $('#rmStClass').innerHTML = classOptions('All classes');
  $('#stClass').value = keep.st; $('#stFilter').value = keep.f; $('#rmStClass').value = keep.r;
}
function refreshAll() {
  refreshClassSelects(); renderStats(); renderStudents(); renderRemoveStudents();
  renderTeachers(); renderRemoveTeachers(); renderClasses(); renderTeacherAttendance();
}

// ---------- add student ----------
$('#studentForm').addEventListener('submit', e => {
  e.preventDefault();
  const name = $('#stName').value.trim(), gender = $('#stGender').value, dob = $('#stDob').value,
        className = $('#stClass').value, email = $('#stEmail').value.trim(), pass = $('#stPass').value;
  if (!name || !gender || !dob || !className || !email || !pass) return toast('Please fill in all student fields.', 'danger');
  if (!emailOk(email)) return toast('Please enter a valid email address.', 'danger');
  if (emailTaken(email)) return toast('This email is already used by another account.', 'danger');
  if (pass.length < 6) return toast('Password must be at least 6 characters.', 'danger');
  students.push({ id: nextId(students, 201), name, className, gender, dob, email, password: pass, status: 'Active' });
  write('students', students); e.target.reset(); refreshAll();
  toast(`Student "${name}" added to ${className}.`);
});

// ---------- add teacher ----------
$('#teacherForm').addEventListener('submit', e => {
  e.preventDefault();
  const name = $('#thName').value.trim(), phone = $('#thPhone').value.trim(), email = $('#thEmail').value.trim(), pass = $('#thPass').value;
  if (!name || !phone || !email || !pass) return toast('Please fill in all teacher fields.', 'danger');
  if (!emailOk(email)) return toast('Please enter a valid email address.', 'danger');
  if (emailTaken(email)) return toast('This email is already used by another account.', 'danger');
  if (pass.length < 6) return toast('Password must be at least 6 characters.', 'danger');
  teachers.push({ id: nextId(teachers, 101), name, phone, email, password: pass, status: 'Active' });
  write('teachers', teachers); e.target.reset(); refreshAll();
  toast(`Teacher "${name}" created.`);
});

// ---------- classes ----------
$('#classForm').addEventListener('submit', e => {
  e.preventDefault();
  const name = $('#clName').value.trim(), teacher = $('#clTeacher').value;
  if (!name) return toast('Please enter a class name.', 'danger');
  if (classes.some(c => c.name.toLowerCase() === name.toLowerCase())) return toast('This class already exists.', 'danger');
  classes.push({ name, teacher }); write('classes', classes); e.target.reset(); refreshAll();
  toast(`${name} created.`);
});
$('#classTable').addEventListener('change', e => {
  const sel = e.target.closest('[data-class-teacher]'); if (!sel) return;
  classes[sel.dataset.classTeacher].teacher = sel.value; write('classes', classes); refreshAll();
  toast('Class teacher updated.');
});

// ---------- remove (students / teachers / classes) ----------
document.addEventListener('click', e => {
  const b = e.target.closest('[data-remove]'); if (!b) return;
  const kind = b.dataset.remove, id = Number(b.dataset.id);
  if (kind === 'student') {
    const s = students.find(x => x.id === id); if (!s) return;
    confirmBox(`Remove student <b>${esc(s.name)}</b> (ID ${s.id}) from ${esc(s.className)}?`, () => {
      students = students.filter(x => x.id !== id); write('students', students);
      write('results', read('results', []).filter(r => r.studentId !== id));
      refreshAll(); toast(`Student "${s.name}" removed.`);
    });
  } else if (kind === 'teacher') {
    const t = teachers.find(x => x.id === id); if (!t) return;
    confirmBox(`Remove teacher <b>${esc(t.name)}</b> (ID ${t.id})?${classesOf(t).length ? ' Their classes will become unassigned.' : ''}`, () => {
      teachers = teachers.filter(x => x.id !== id); write('teachers', teachers);
      classes.forEach(c => { if (c.teacher === t.name) c.teacher = ''; }); write('classes', classes);
      Object.values(tAtt).forEach(day => delete day[id]); write('teacherAttendance', tAtt);
      refreshAll(); toast(`Teacher "${t.name}" removed.`);
    });
  } else if (kind === 'class') {
    const c = classes[id]; if (!c) return;
    const count = students.filter(s => s.className === c.name).length;
    if (count) return toast(`${c.name} still has ${count} student(s). Move or remove them first.`, 'warning');
    confirmBox(`Delete <b>${esc(c.name)}</b>?`, () => { classes.splice(id, 1); write('classes', classes); refreshAll(); toast(`${c.name} deleted.`); });
  }
});

// ---------- teacher attendance ----------
$('#tattDate').value = today;
$('#tattDate').addEventListener('change', renderTeacherAttendance);
$('#tattTable').addEventListener('change', updateTattCounts);
$('#tattAllPresent').addEventListener('click', () => { document.querySelectorAll('.tatt-select').forEach(s => s.value = 'P'); updateTattCounts(); });
$('#tattSave').addEventListener('click', () => {
  const date = $('#tattDate').value || today, rec = {};
  document.querySelectorAll('.tatt-select').forEach(s => rec[s.dataset.teacher] = s.value);
  tAtt[date] = rec; write('teacherAttendance', tAtt); renderStats();
  toast(`Teacher attendance saved for ${date}.`);
});

// ---------- filters ----------
['#stSearch', '#stFilter'].forEach(s => $(s).addEventListener('input', renderStudents));
['#rmStSearch', '#rmStClass'].forEach(s => $(s).addEventListener('input', renderRemoveStudents));
$('#thSearch').addEventListener('input', renderTeachers);
$('#rmThSearch').addEventListener('input', renderRemoveTeachers);

// ---------- start ----------
document.querySelectorAll('[data-name]').forEach(x => x.textContent = 'Admin One');
refreshAll();
showSection('s-home');
})();
