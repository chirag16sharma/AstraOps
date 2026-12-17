(() => {
  const $ = (s) => document.querySelector(s);
  const state = { tab: 'patients', rows: [], term: '' };
  const config = {
    patients: { title:'Patients', section:'Patient directory', desc:'View and manage registered patients.', endpoint:'/api/patients', add:'Register patient', columns:['Patient','Age','Contact','Ailment','Doctor allotment','Assignment status','Action'] },
    doctors: { title:'Doctors', section:'Medical team', desc:'Manage your doctors and their availability.', endpoint:'/api/doctors', add:'Add doctor', columns:['Doctor','Specialization','Contact','Consultation fee','Availability','Action'] },
    appointments: { title:'Appointments', section:'Appointment schedule', desc:'Coordinate patient visits with your medical team.', endpoint:'/api/appointments', add:'Book appointment', columns:['Appointment','Patient','Doctor','Date','Status','Action'] },
    billing: { title:'Billing', section:'Billing records', desc:'Review generated bills and patient charges.', endpoint:'/api/bills', add:'Generate bill', columns:['Bill','Patient','Room days','Consultation','Medicine','Total',''] }
  };
  const esc = (s) => String(s ?? '—');
  function cell(text, cls='') { const td=document.createElement('td'); td.textContent=text; if(cls) td.className=cls; return td; }
  function badge(text, type='') { const span=document.createElement('span'); span.className='badge '+type; span.textContent=text; return span; }
  function button(text, action, id) { const b=document.createElement('button'); b.type='button'; b.className='action'; b.textContent=text; b.dataset.action=action; b.dataset.id=id; return b; }
  function person(name,id) { const wrap=document.createElement('div');wrap.className='person';const avatar=document.createElement('span');avatar.className='avatar';avatar.textContent=(name||'?').trim().slice(0,1).toUpperCase();const label=document.createElement('span');label.textContent=name||'—';wrap.append(avatar,label);if(id){const sub=document.createElement('small');sub.className='muted';sub.textContent=' '+id;label.append(document.createElement('br'),sub)}return wrap; }
  function money(n) { return new Intl.NumberFormat(undefined,{style:'currency',currency:'INR',maximumFractionDigits:2}).format(Number(n)||0); }
  function rowFor(item) {
    const tr=document.createElement('tr');
    if(state.tab==='patients') { let td=cell('');td.append(person(item.name,item.id));tr.append(td,cell(item.age+' years'),cell(item.contact),cell(item.ailment||'—'));td=document.createElement('td');if(['UNASSIGNED','PASSED'].includes(item.assignmentStatus)){const sel=document.createElement('select');sel.className='allot-select';sel.dataset.patientId=item.id;sel.append(new Option('Choose doctor…',''));doctors.forEach(d=>sel.append(new Option(d.name+' · '+d.specialization,d.id)));td.append(sel,button('Allot','allot',item.id));}else td.textContent=item.assignedDoctorName||'—';tr.append(td);td=document.createElement('td');const s=item.assignmentStatus||'UNASSIGNED';td.append(badge(s==='REQUESTED'?'REQUESTED → Dr. '+(item.assignedDoctorName||''):s==='ACCEPTED'?'ACCEPTED → Dr. '+(item.assignedDoctorName||''):s==='PASSED'?'PASSED by Dr. '+(item.assignedDoctorName||''):s,s==='PASSED'?'pending':s==='UNASSIGNED'?'off':''));tr.append(td);td=document.createElement('td');if(item.admitted)td.append(button('Discharge','discharge',item.id));tr.append(td); }    if(state.tab==='doctors') { let td=cell('');td.append(person(item.name,item.id));tr.append(td,cell(item.specialization),cell(item.contact),cell(money(item.consultationFee)));td=document.createElement('td');td.append(badge(item.available?'Available':'Off shift',item.available?'':'off'));tr.append(td);td=document.createElement('td');td.append(button(item.available?'Set off shift':'Set available','toggle',item.id));tr.append(td); }
    if(state.tab==='appointments') { const completed=String(item.status).toUpperCase()==='COMPLETED';tr.append(cell(item.appointmentId),cell(item.patientId),cell(item.doctorId),cell(item.date));let td=document.createElement('td');td.append(badge(item.status,completed?'':'pending'));tr.append(td);td=document.createElement('td');if(!completed)td.append(button('Complete','complete',item.appointmentId));tr.append(td); }
    if(state.tab==='billing') tr.append(cell(item.billId),cell(item.patientId),cell(String(item.roomDays)),cell(money(item.consultationFee)),cell(money(item.medicineCost)),cell(money(item.totalAmount)),cell(''));
    return tr;
  }
  function render() {
    const cfg=config[state.tab], area=$('#tableArea'), term=state.term.toLowerCase(); area.replaceChildren();
    const filtered=state.rows.filter(x=>JSON.stringify(x).toLowerCase().includes(term));
    if(!filtered.length){const empty=document.createElement('div');empty.className='empty';const strong=document.createElement('strong');strong.textContent=state.rows.length?'No matching records':'Nothing here yet';const note=document.createElement('span');note.textContent=state.rows.length?'Try a different search.':'Add a record to get started.';empty.append(strong,note);area.append(empty);return;}
    const table=document.createElement('table');table.className='data-table';const thead=document.createElement('thead'),head=document.createElement('tr');cfg.columns.forEach(v=>{const th=document.createElement('th');th.textContent=v;head.append(th)});thead.append(head);const body=document.createElement('tbody');filtered.forEach(x=>body.append(rowFor(x)));table.append(thead,body);area.append(table);
  }
  let doctors=[];
  async function load() { const cfg=config[state.tab];try{const [r,dr]=await Promise.all([fetch(cfg.endpoint),fetch('/api/doctors')]);if(!r.ok)throw new Error('Could not load records');state.rows=await r.json();doctors=await dr.json();$('#patientCount').textContent=state.tab==='patients'?state.rows.length:$('#patientCount').textContent;$('#doctorCount').textContent=doctors.length;const area=$('#tableArea');area.classList.remove('fade-refresh');void area.offsetWidth;area.classList.add('fade-refresh');render();}catch(e){notify(e.message,false)} }
  const toastIcon={success:'<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M8 12.5l2.5 2.5L16 9.5"/></svg>',error:'<svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 7.5v5.5"/><circle cx="12" cy="16.3" r="1.1" fill="currentColor" stroke="none"/></svg>'};
  let toastTimer;function notify(message,ok=true){const el=$('#toast');el.innerHTML=toastIcon[ok?'success':'error'];const span=document.createElement('span');span.textContent=message;el.append(span);el.className='toast show '+(ok?'success':'error');clearTimeout(toastTimer);toastTimer=setTimeout(()=>el.className='toast',4000)}
  function switchTab(tab){state.tab=tab;state.term='';$('#search').value='';const cfg=config[tab];document.querySelectorAll('.nav-item').forEach(b=>b.classList.toggle('active',b.dataset.tab===tab));$('#pageTitle').textContent=cfg.title;$('#sectionTitle').textContent=cfg.section;$('#sectionDescription').textContent=cfg.desc;$('#addLabel').textContent=cfg.add;$('#addButton').hidden=tab==='billing';$('#formPanel').hidden=true;load();}
  function field(label,name,type='text',required=true,placeholder=''){const l=document.createElement('label');l.className='field';l.textContent=label;const input=document.createElement('input');input.name=name;input.type=type;input.required=required;if(placeholder)input.placeholder=placeholder;if(type==='number'){input.min='0';input.step=name==='consultationFee'||name==='medicineCost'?'0.01':'1'}l.append(input);return l;}
  function selectField(label,name,options){const l=document.createElement('label');l.className='field';l.textContent=label;const s=document.createElement('select');s.name=name;s.required=true;const first=document.createElement('option');first.value='';first.textContent='Choose…';s.append(first);options.forEach(o=>{const x=document.createElement('option');x.value=o.value;x.textContent=o.label;s.append(x)});l.append(s);return l;}
  function openForm(){const form=$('#recordForm');form.replaceChildren();const tab=state.tab;$('#formPanel').hidden=false;
    if(tab==='patients'){ $('#formTitle').textContent='Register a patient';form.append(field('Patient ID','id'),field('Full name','name'),field('Age','age','number'),field('Gender','gender','text',false),field('Contact','contact','tel'),field('Ailment or diagnosis','ailment','text',false)); }
    if(tab==='doctors'){ $('#formTitle').textContent='Add a doctor';form.append(field('Doctor ID','id'),field('Full name','name'),field('Age','age','number'),field('Contact','contact','tel'),field('Specialization','specialization'),field('Consultation fee (₹)','consultationFee','number')); }
    if(tab==='appointments'){ $('#formTitle').textContent='Book an appointment';form.append(selectField('Patient','patientId',statePatients().map(x=>({value:x.id,label:x.name+' · '+x.id}))),selectField('Doctor','doctorId',stateDoctors().filter(x=>x.available).map(x=>({value:x.id,label:x.name+' · '+x.specialization}))),field('Date','date','date')); }
    if(tab==='billing'){ $('#formTitle').textContent='Generate a bill';form.append(selectField('Patient','patientId',statePatients().map(x=>({value:x.id,label:x.name+' · '+x.id}))),field('Room days','roomDays','number'),field('Medicine cost (₹)','medicineCost','number')); }
    const submit=document.createElement('button');submit.className='primary form-submit';submit.textContent=tab==='appointments'?'Book appointment':tab==='billing'?'Generate bill':'Save record';const holder=document.createElement('div');holder.append(submit);form.append(holder);
  }
  let cachedPatients=[],cachedDoctors=[];function statePatients(){return cachedPatients}function stateDoctors(){return cachedDoctors}
  async function loadChoices(){try{[cachedPatients,cachedDoctors]=await Promise.all([fetch('/api/patients').then(r=>r.json()),fetch('/api/doctors').then(r=>r.json())])}catch(_){cachedPatients=[];cachedDoctors=[]}}
  async function submitForm(event){event.preventDefault();const form=event.currentTarget,data=new URLSearchParams(new FormData(form));if(state.tab==='appointments')data.set('action','create');
    const submitBtn=form.querySelector('.form-submit');const originalLabel=submitBtn?submitBtn.textContent:'';if(submitBtn){submitBtn.disabled=true;submitBtn.textContent='Saving…'}
    try{const response=await fetch(config[state.tab].endpoint,{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'},body:data});const result=await response.json();if(!response.ok)throw new Error(result.error||'Request failed');$('#formPanel').hidden=true;notify('Changes saved successfully.');if(state.tab==='patients')cachedPatients=[];await load();}catch(e){notify(e.message,false);if(submitBtn){submitBtn.disabled=false;submitBtn.textContent=originalLabel}}
  }
  async function act(action,id,btn){let endpoint=config[state.tab].endpoint;let body=new URLSearchParams({action,id});if(action==='allot'){endpoint='/api/patients/allot';const sel=[...document.querySelectorAll('select[data-patient-id]')].find(x=>x.dataset.patientId===id);if(!sel?.value){notify('Choose a doctor first.',false);return}body=new URLSearchParams({patientId:id,doctorId:sel.value});}
    const originalLabel=btn?btn.textContent:'';if(btn){btn.disabled=true;btn.textContent='Working…'}
    try{const r=await fetch(endpoint,{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'},body});const data=await r.json();if(!r.ok)throw new Error(data.error||'Request failed');notify(action==='allot'?'Patient allotted; awaiting doctor response.':'Changes saved successfully.');await load()}catch(e){notify(e.message,false);if(btn){btn.disabled=false;btn.textContent=originalLabel}} }
  document.querySelectorAll('.nav-item').forEach(b=>b.addEventListener('click',()=>switchTab(b.dataset.tab)));
  $('#addButton').addEventListener('click',async()=>{await loadChoices();openForm()});$('#closeForm').addEventListener('click',()=>$('#formPanel').hidden=true);
  $('#recordForm').addEventListener('submit',submitForm);$('#search').addEventListener('input',e=>{state.term=e.target.value;render()});
  $('#tableArea').addEventListener('click',e=>{const b=e.target.closest('button[data-action]');if(b)act(b.dataset.action,b.dataset.id,b)});
  $('#today').textContent=new Intl.DateTimeFormat(undefined,{weekday:'short',month:'short',day:'numeric',year:'numeric'}).format(new Date());switchTab('patients');
})();











