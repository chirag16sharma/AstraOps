(() => {
  const $ = s => document.querySelector(s);
  const selector=$('#doctorSelect'), incoming=$('#incomingArea'), accepted=$('#acceptedArea');
  let doctors=[], patients=[], appointments=[], toastTimer;

  function notify(message,ok=true){const t=$('#toast');t.textContent=message;t.className='toast show '+(ok?'success':'error');clearTimeout(toastTimer);toastTimer=setTimeout(()=>t.className='toast',4000)}
  function isFuture(date){const now=new Date(),today=[now.getFullYear(),String(now.getMonth()+1).padStart(2,'0'),String(now.getDate()).padStart(2,'0')].join('-');return /^\d{4}-\d\d-\d\d$/.test(date)&&date>today}
  function table(rows,type){
    const area=type==='incoming'?incoming:accepted;area.replaceChildren();
    if(!rows.length){const e=document.createElement('div');e.className='empty';e.textContent=type==='incoming'?'No incoming requests.':'No accepted visits or patients awaiting discharge.';area.append(e);return}
    const t=document.createElement('table');t.className='data-table';const h=document.createElement('thead'),hr=document.createElement('tr');
    ['Patient ID','Name','Age / Gender','Symptoms / Notes','Visit','Action'].forEach(v=>{const th=document.createElement('th');th.textContent=v;hr.append(th)});h.append(hr);
    const b=document.createElement('tbody');rows.forEach(p=>{
      const r=document.createElement('tr');[p.id,p.name,`${p.age}${p.gender?' / '+p.gender:''}`,p.ailment||'—',p.visitLabel||'Walk-in'].forEach(v=>{const td=document.createElement('td');td.textContent=v;r.append(td)});
      const td=document.createElement('td');
      if(type==='incoming') ['Accept','Pass'].forEach(label=>{const button=document.createElement('button');button.className='action';button.type='button';button.textContent=label;button.dataset.patient=p.id;button.dataset.action=label.toUpperCase();td.append(button)});
      else if(p.assignmentStatus==='COMPLETED') { const button=document.createElement('button');button.className='action';button.type='button';button.textContent='Discharge';button.dataset.patient=p.id;button.dataset.action='DISCHARGE';td.append(button); }
      else {const button=document.createElement('button');button.className='action';button.type='button';button.textContent=p.futureVisit?'Upcoming':'Complete visit';button.dataset.patient=p.id;button.dataset.action='COMPLETE';if(p.futureVisit)button.disabled=true;if(p.appointmentId)button.dataset.appointment=p.appointmentId;td.append(button)}
      r.append(td);b.append(r);
    });t.append(h,b);area.append(t);
  }
  function queuePatients(id){
    const rows=[];
    for(const p of patients){
      if(p.assignmentStatus==='COMPLETED'&&p.admitted&&p.assignedDoctorId===id){rows.push({...p,appointmentId:'',visitLabel:'Visit completed',futureVisit:false});continue}
      const related=appointments.filter(a=>a.patientId===p.id&&a.doctorId===id),visits=related.filter(a=>String(a.status).toUpperCase()==='PENDING').sort((a,b)=>(a.date+' '+(a.time||'09:00')).localeCompare(b.date+' '+(b.time||'09:00')));
      if(visits.length){for(const visit of visits)rows.push({...p,appointmentId:visit.appointmentId,visitLabel:visit.date+' '+(visit.time||'09:00'),futureVisit:isFuture(visit.date)});continue}
      if(p.assignedDoctorId===id&&p.assignmentStatus==='ACCEPTED'&&related.length===0)rows.push({...p,appointmentId:'',visitLabel:'Walk-in',futureVisit:false});
    }
    return rows;
  }
  async function load(){try{const responses=await Promise.all([fetch('/api/patients'),fetch('/api/appointments')]);if(responses.some(r=>!r.ok))throw new Error('Request failed');[patients,appointments]=await Promise.all(responses.map(r=>r.json()));const id=selector.value;table(id?patients.filter(p=>p.assignmentStatus==='REQUESTED'&&p.assignedDoctorId===id):[],'incoming');table(id?queuePatients(id):[],'accepted');$('#pendingCount').textContent=String(id?patients.filter(p=>p.assignmentStatus==='REQUESTED'&&p.assignedDoctorId===id).length:0)}catch(e){notify('Could not refresh doctor queue.',false)}}
  async function action(button){
    button.disabled=true;
    try{
      const action=button.dataset.action;let endpoint,body;
      if(action==='DISCHARGE'){
        if(!window.confirm('Confirm discharge for this patient?')){button.disabled=false;return}
        endpoint='/api/patients';body=new URLSearchParams({action:'discharge',id:button.dataset.patient});
      } else {
        endpoint=action==='COMPLETE'?'/api/patients/complete':'/api/patients/respond';
        body=new URLSearchParams({patientId:button.dataset.patient,doctorId:selector.value});
        if(action!=='COMPLETE')body.set('action',action);
        if(button.dataset.appointment)body.set('appointmentId',button.dataset.appointment);
      }
      const r=await fetch(endpoint,{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8'},body});const data=await r.json();if(!r.ok)throw new Error(data.error||'Request failed');
      notify(action==='ACCEPT'?'Patient accepted.':action==='PASS'?'Patient passed back to reception.':action==='DISCHARGE'?'Patient discharged.':'Visit completed; appointment updated.');await load();
    }catch(e){button.disabled=false;notify(e.message,false)}
  }
  Promise.all([fetch('/api/doctors'),fetch('/api/patients'),fetch('/api/appointments')]).then(async([dr,pr,ar])=>{if(!dr.ok||!pr.ok||!ar.ok)throw new Error('Request failed');[doctors,patients,appointments]=await Promise.all([dr.json(),pr.json(),ar.json()]);doctors.forEach(x=>selector.append(new Option(x.name+' · '+x.specialization,x.id)));const saved=localStorage.getItem('carepoint-doctor-id');selector.value=doctors.some(x=>x.id===saved)?saved:(doctors[0]?.id||'');selector.addEventListener('change',()=>{localStorage.setItem('carepoint-doctor-id',selector.value);load()});load()}).catch(()=>notify('Could not load doctors.',false));
  document.body.addEventListener('click',e=>{const b=e.target.closest('button[data-patient]');if(b)action(b)});setInterval(load,5000);$('#today').textContent=new Intl.DateTimeFormat(undefined,{weekday:'short',month:'short',day:'numeric',year:'numeric'}).format(new Date());
})();
