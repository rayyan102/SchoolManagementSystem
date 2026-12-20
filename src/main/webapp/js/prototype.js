if(location.protocol==='file:'&&document.body.dataset.role&&sessionStorage.getItem('ahss_role')!==document.body.dataset.role){location.replace('login.html?error=session')}
document.querySelectorAll('.logout-link').forEach(a=>a.addEventListener('click',()=>sessionStorage.removeItem('ahss_role')));
const qs = s => document.querySelector(s);
const today = new Date().toISOString().slice(0,10);
const seedStudents = [
 {id:201,name:'Student One',className:'Class 1'}, {id:202,name:'Ayesha Khan',className:'Class 1'}, {id:203,name:'Ali Ahmed',className:'Class 1'}, {id:204,name:'Fatima Noor',className:'Class 1'},
 {id:205,name:'Hamza Malik',className:'Class 2'}, {id:206,name:'Zainab Ali',className:'Class 2'}, {id:207,name:'Usman Raza',className:'Class 2'}, {id:208,name:'Hira Shah',className:'Class 2'}
];
const timetableRows=[['Monday','Mathematics','English','Urdu','Science'],['Tuesday','English','Mathematics','Islamiat','Computer'],['Wednesday','Urdu','Science','Mathematics','English'],['Thursday','Mathematics','Islamiat','English','Urdu'],['Friday','Science','Mathematics','Computer','English'],['Saturday','English','Urdu','Mathematics','Art']];
const defaultResults=[{studentId:201,subject:'Mathematics',exam:'Mid Term',total:100,marks:85},{studentId:201,subject:'English',exam:'Mid Term',total:100,marks:78},{studentId:201,subject:'Urdu',exam:'Mid Term',total:100,marks:87},{studentId:202,subject:'Mathematics',exam:'Mid Term',total:100,marks:72},{studentId:203,subject:'Mathematics',exam:'Mid Term',total:100,marks:91}];
const read=(k,d)=>{try{return JSON.parse(localStorage.getItem('ahss_'+k))??d}catch{return d}};
const write=(k,v)=>localStorage.setItem('ahss_'+k,JSON.stringify(v));
const students=read('students',seedStudents), results=read('results',defaultResults), attendance=read('attendance',{});
function esc(v){return String(v).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function grade(m,t){let p=t?m/t*100:0;return p>=80?'A':p>=70?'B':p>=60?'C':p>=50?'D':'F'}
function badgeStatus(s){return `<span class="status-pill status-${s.toLowerCase()}">${s}</span>`}
function session(){
 const role=document.body.dataset.role;
 if(role==='TEACHER') return {role:'TEACHER',name:'Teacher One',id:101};
 return {role:'STUDENT',name:'Student One',id:201};
}
function showSection(id){document.querySelectorAll('.section').forEach(s=>s.classList.toggle('d-none',s.id!==id));document.querySelectorAll('.menu-link[data-section]').forEach(a=>{let active=a.dataset.section===id;a.parentElement.classList.toggle('active',active);if(active&&qs('#pageTitle'))qs('#pageTitle').textContent=a.textContent.trim()})}
function setupShell(){const role=document.body.dataset.role;if(!role)return;const u=session();qs('#userName').textContent=u.name;qs('#userId').textContent=u.id;document.querySelectorAll('[data-name]').forEach(x=>x.textContent=u.name);document.querySelectorAll('.menu-link[data-section]').forEach(a=>a.addEventListener('click',e=>{e.preventDefault();showSection(a.dataset.section)}));showSection('s-home');if(role==='TEACHER')initTeacher();else initStudent()}
function table(headers,rows){return `<table class="table table-hover"><thead><tr>${headers.map(h=>`<th>${h}</th>`).join('')}</tr></thead><tbody>${rows.length?rows.map(r=>`<tr>${r.map(c=>`<td>${c}</td>`).join('')}</tr>`).join(''):`<tr><td colspan="${headers.length}" class="text-center text-muted py-4">No records found</td></tr>`}</tbody></table>`}
function initTeacher(){renderTeacherClasses();renderAttendanceEditor();renderTimetable();renderResultEditor();renderTeacherReports();qs('#attendanceDate').value=today;qs('#attendanceDate').addEventListener('change',renderAttendanceEditor);qs('#attendanceClass').addEventListener('change',renderAttendanceEditor);qs('#resultClass').addEventListener('change',renderResultEditor);qs('#reportClass').addEventListener('change',renderTeacherReports);qs('#tStudents').textContent=students.length;qs('#tMarked').textContent=Object.keys(attendance).filter(k=>k.endsWith('_'+today)).length}
function renderTeacherClasses(){qs('[data-render="teacherClasses"]').innerHTML=table(['Class','Subject','Students','Class Teacher'],[['Class 1','Mathematics, English, Urdu, Science',4,'Teacher One'],['Class 2','Mathematics, English, Urdu, Science',4,'Teacher One']])}
function renderTimetable(){document.querySelectorAll('[data-render="timetable"]').forEach(el=>el.innerHTML=table(['Day','08:00 - 08:40','08:40 - 09:20','09:40 - 10:20','10:20 - 11:00'],timetableRows))}
function attendanceKey(className,date){return className+'_'+date}
function renderAttendanceEditor(){
 const cls=qs('#attendanceClass').value;
 const date=qs('#attendanceDate').value||today;
 const key=attendanceKey(cls,date);
 const saved=attendance[key]||{};
 const list=students.filter(s=>s.className===cls);
 qs('#attendanceTable').innerHTML=table(['Student ID','Student Name','Present','Total Absences','Total Leaves'],list.map(s=>{
  const status=saved[s.id]||'P';
  const counts=countAttendance(s.id);
  return [s.id,esc(s.name),`<label class="simple-attendance"><input class="attendance-checkbox" type="checkbox" data-student="${s.id}" ${status==='P'?'checked':''} onchange="updateAttendanceCounts()"><span>Present</span></label>`,counts.A,counts.L];
 }));
 updateAttendanceCounts();
}
function countAttendance(id){
 const c={P:0,A:0,L:0};
 Object.entries(attendance).forEach(([key,items])=>{if(items[id])c[items[id]]++});
 return c;
}
function markAllPresent(){
 document.querySelectorAll('.attendance-checkbox').forEach(box=>box.checked=true);
 updateAttendanceCounts();
}
function updateAttendanceCounts(){
 const boxes=[...document.querySelectorAll('.attendance-checkbox')];
 const present=boxes.filter(box=>box.checked).length;
 qs('#presentCount').textContent=present;
 qs('#absentCount').textContent=boxes.length-present;
 qs('#totalCount').textContent=boxes.length;
}
function saveAttendance(){
 const cls=qs('#attendanceClass').value;
 const date=qs('#attendanceDate').value||today;
 const key=attendanceKey(cls,date);
 const record={};
 document.querySelectorAll('.attendance-checkbox').forEach(box=>{
  record[box.dataset.student]=box.checked?'P':'A';
 });
 attendance[key]=record;
 write('attendance',attendance);
 qs('#attendanceSaved').textContent='Attendance saved successfully!';
 qs('#attendanceSaved').className='ms-3 text-success';
 renderAttendanceEditor();
 qs('#tMarked').textContent=Object.keys(attendance).filter(k=>k.endsWith('_'+today)).length;
}
function renderResultEditor(){const cls=qs('#resultClass').value,list=students.filter(s=>s.className===cls);qs('#resultEntryTable').innerHTML=table(['Student ID','Student Name','Obtained Marks'],list.map(s=>{let r=results.find(x=>x.studentId===s.id&&x.subject===qs('#resultSubject').value&&x.exam===qs('#resultExam').value);return [s.id,esc(s.name),`<input class="form-control form-control-sm result-mark" data-student="${s.id}" type="number" min="0" max="${qs('#totalMarks').value||100}" value="${r?r.marks:''}" style="max-width:120px">`]}))}
function saveResults(){const subject=qs('#resultSubject').value,exam=qs('#resultExam').value,total=Number(qs('#totalMarks').value)||100;let invalid=false;document.querySelectorAll('.result-mark').forEach(inp=>{let marks=Number(inp.value);if(inp.value===''||marks<0||marks>total){invalid=true;return}const id=Number(inp.dataset.student);let old=results.find(r=>r.studentId===id&&r.subject===subject&&r.exam===exam);if(old){old.total=total;old.marks=marks}else results.push({studentId:id,subject,exam,total,marks})});if(invalid){qs('#resultSaved').textContent='Enter marks between 0 and total marks for every student.';qs('#resultSaved').className='ms-3 text-danger';return}write('results',results);qs('#resultSaved').textContent='Results saved successfully!';qs('#resultSaved').className='ms-3 text-success';renderTeacherReports()}
function renderTeacherReports(){const cls=qs('#reportClass').value,search=(qs('#reportSearch')?.value||'').toLowerCase();const rows=students.filter(s=>(cls==='All Classes'||s.className===cls)&&(`${s.id} ${s.name}`).toLowerCase().includes(search)).map(s=>{let r=results.filter(x=>x.studentId===s.id),got=r.reduce((a,x)=>a+x.marks,0),tot=r.reduce((a,x)=>a+x.total,0),p=tot?Math.round(got/tot*100):0;let c=countAttendance(s.id);return [s.id,esc(s.name),s.className,`${p}%`,r.length?grade(got,tot):'—',`Absent: ${c.A} · Leave: ${c.L}`]});qs('#teacherReportsTable').innerHTML=table(['ID','Student','Class','Result %','Grade','Attendance Summary'],rows)}
function studentAttendanceRecords(id){let out=[];Object.entries(attendance).forEach(([key,items])=>{if(items[id]){let [cls,date]=key.split('_');out.push({cls,date,status:items[id]})}});if(!out.length)return [{cls:'Class 1',date:'2026-11-20',status:'P'},{cls:'Class 1',date:'2026-11-21',status:'P'},{cls:'Class 1',date:'2026-11-22',status:'A'},{cls:'Class 1',date:'2026-11-23',status:'L'}];return out.sort((a,b)=>a.date.localeCompare(b.date))}
function getStudentProfile(){
 const defaults={name:'Student One',phone:'0300-1234567',email:'student1@ahss.edu',address:'Karachi, Pakistan'};
 return read('studentProfile',defaults);
}
function loadStudentPhoto(){
 const photo=localStorage.getItem('ahss_studentPhoto');
 if(photo){['studentProfilePhoto','navbarProfilePhoto','menuProfilePhoto','editProfilePhotoPreview'].forEach(id=>{const el=document.getElementById(id);if(el)el.src=photo})}
}
function updateProfileDisplay(){
 const profile=getStudentProfile();
 const name=profile.name||'Student One';
 const navbarName=document.getElementById('userName');if(navbarName)navbarName.textContent=name;
 ['studentProfileName','reportStudentName','menuProfileName'].forEach(id=>{const el=document.getElementById(id);if(el)el.textContent=name});
 const phone=document.getElementById('menuProfilePhone');if(phone)phone.textContent=profile.phone||'Not added';
 const email=document.getElementById('menuProfileEmail');if(email)email.textContent=profile.email||'Not added';
 const address=document.getElementById('menuProfileAddress');if(address)address.textContent=profile.address||'Not added';
 const id=document.getElementById('menuProfileId');if(id)id.textContent=session().id;
}
function closeProfileMenu(){const menu=qs('#studentProfileMenu'),button=qs('#profileMenuButton');if(menu)menu.classList.add('d-none');if(button)button.setAttribute('aria-expanded','false')}
function openProfileEditor(){
 const profile=getStudentProfile();
 qs('#editStudentName').value=profile.name||'';qs('#editStudentPhone').value=profile.phone||'';qs('#editStudentEmail').value=profile.email||'';qs('#editStudentAddress').value=profile.address||'';
 qs('#profileEditBackdrop').classList.remove('d-none');qs('#profileSaveMessage').classList.add('d-none');loadStudentPhoto();
}
function setupStudentProfile(){
 const menu=qs('#studentProfileMenu'),button=qs('#profileMenuButton');
 button.addEventListener('click',function(e){e.stopPropagation();menu.classList.toggle('d-none');button.setAttribute('aria-expanded',String(!menu.classList.contains('d-none')))});
 menu.addEventListener('click',e=>e.stopPropagation());document.addEventListener('click',closeProfileMenu);
 qs('#editProfileButton').addEventListener('click',function(){closeProfileMenu();openProfileEditor()});
 qs('#closeProfileEdit').addEventListener('click',()=>qs('#profileEditBackdrop').classList.add('d-none'));
 qs('#cancelProfileEdit').addEventListener('click',()=>qs('#profileEditBackdrop').classList.add('d-none'));
 qs('#chooseProfilePhoto').addEventListener('click',()=>qs('#profilePhotoInput').click());
 qs('#profilePhotoInput').addEventListener('change',function(){const file=this.files[0];if(!file)return;if(!file.type.startsWith('image/')){alert('Please choose an image file.');return}if(file.size>3*1024*1024){alert('Please choose an image smaller than 3 MB.');this.value='';return}const reader=new FileReader();reader.onload=function(){localStorage.setItem('ahss_studentPhoto',reader.result);loadStudentPhoto()};reader.readAsDataURL(file)});
 qs('#studentProfileForm').addEventListener('submit',function(e){e.preventDefault();const profile={name:qs('#editStudentName').value.trim(),phone:qs('#editStudentPhone').value.trim(),email:qs('#editStudentEmail').value.trim(),address:qs('#editStudentAddress').value.trim()};if(!profile.name){alert('Please enter your name.');return}write('studentProfile',profile);updateProfileDisplay();qs('#userName').textContent=profile.name;document.querySelectorAll('[data-name]').forEach(el=>el.textContent=profile.name);qs('#profileSaveMessage').classList.remove('d-none');setTimeout(()=>qs('#profileEditBackdrop').classList.add('d-none'),700)});
}
function initStudent(){const u=session(),id=u.id,s=students.find(x=>x.id===id)||students[0],profile=getStudentProfile();['studentWelcomeId','studentProfileId','studentClassId','reportStudentId','menuProfileId'].forEach(k=>{const el=document.getElementById(k);if(el)el.textContent=s.id});['studentProfileName','reportStudentName'].forEach(k=>{const el=document.getElementById(k);if(el)el.textContent=profile.name||s.name});qs('#studentInitial').textContent=(profile.name||s.name).split(' ').map(x=>x[0]).join('').slice(0,2);qs('#menuProfileClass').textContent=s.className;if(qs('#reportClass'))qs('#reportClass').textContent=s.className;loadStudentPhoto();updateProfileDisplay();setupStudentProfile();renderTimetable();renderStudentAttendance();renderStudentResults()}
function renderStudentAttendance(){const u=session(),id=u.id,records=studentAttendanceRecords(id),c={P:0,A:0,L:0};records.forEach(r=>c[r.status]++);const total=c.P+c.A+c.L;const percent=Math.round((c.P/Math.max(1,c.P+c.A+c.L))*100);qs('#studentPresentTotal').textContent=c.P;qs('#studentAbsentTotal').textContent=c.A;qs('#studentLeaveTotal').textContent=c.L;qs('#sPresent').textContent=c.P;qs('#sAbsent').textContent=c.A;qs('#sLeave').textContent=c.L;qs('#sPercent').textContent=percent+'%';qs('#studentAttendanceTable').innerHTML=table(['Date','Class','Status'],records.map(r=>[r.date,r.cls,badgeStatus(r.status==='P'?'Present':r.status==='A'?'Absent':'Leave')]));}
function gradeInfo(p){return p>=80?['A','Excellent']:p>=70?['B','Very Good']:p>=60?['C','Good']:p>=50?['D','Satisfactory']:['F','Fail']}
function gradeBadge(g){const cls=g==='A'?'present':g==='F'?'absent':'leave';return `<span class="status-pill status-${cls}">${g}</span>`}
function renderStudentResults(){
 const id=session().id,rows=results.filter(r=>r.studentId===id);
 qs('#studentResults').innerHTML=table(['Subject','Exam','Total Marks','Obtained Marks','Percentage','Grade'],rows.map(r=>{const p=r.total?Math.round(r.marks/r.total*100):0;return [esc(r.subject),esc(r.exam),r.total,r.marks,p+'%',gradeBadge(grade(r.marks,r.total))]}));
 renderMarksheet();
}
function renderMarksheet(){
 const id=session().id,exam=qs('#reportExam').value,rows=results.filter(r=>r.studentId===id&&(exam==='All Exams'||r.exam===exam));
 const bySubject={};rows.forEach(r=>{const s=bySubject[r.subject]||(bySubject[r.subject]={total:0,got:0});s.total+=r.total;s.got+=r.marks});
 const list=Object.entries(bySubject);let got=0,tot=0,failed=false;
 const body=list.map(([sub,v])=>{got+=v.got;tot+=v.total;const p=Math.round(v.got/v.total*100),[g,remark]=gradeInfo(p);if(g==='F')failed=true;return [esc(sub),v.total,v.got,p+'%',gradeBadge(g),remark]});
 qs('#studentReportTable').innerHTML=table(['Subject','Total Marks','Obtained Marks','Percentage','Grade','Remarks'],body);
 const pct=tot?Math.round(got/tot*100):0;
 qs('#reportExamName').textContent=exam==='All Exams'?'All Exams (Combined)':exam;
 qs('#reportMarks').textContent=`${got} / ${tot}`;qs('#reportPercentage').textContent=pct+'%';
 qs('#reportGrade').textContent=tot?gradeInfo(pct)[0]:'—';
 const res=qs('#reportResult');res.textContent=!tot?'—':failed?'Fail':'Pass';res.className=failed?'text-danger':'text-success';
}
setupShell();
