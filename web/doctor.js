(() => {
  const $ = (selector) => document.querySelector(selector);
  const queueArea = $('#queueArea');
  let pending = [];
  let toastTimer;

  function notify(message, success = true) {
    const toast = $('#toast');
    toast.textContent = message;
    toast.className = 'toast show ' + (success ? 'success' : 'error');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { toast.className = 'toast'; }, 3500);
  }

  function render() {
    $('#pendingCount').textContent = String(pending.length);
    queueArea.replaceChildren();
    if (!pending.length) {
      const empty = document.createElement('div');
      empty.className = 'empty queue-empty';
      const title = document.createElement('strong');
      title.textContent = 'All caught up — no pending patients.';
      const note = document.createElement('span');
      note.textContent = 'New patients added at reception will appear here.';
      empty.append(title, note);
      queueArea.append(empty);
      return;
    }

    const table = document.createElement('table');
    table.className = 'data-table';
    const head = document.createElement('thead');
    const headerRow = document.createElement('tr');
    ['Patient ID', 'Name', 'Age / Gender', 'Assigned doctor', 'Symptoms / Notes', 'Status', 'Action'].forEach((label) => {
      const th = document.createElement('th');
      th.textContent = label;
      headerRow.append(th);
    });
    head.append(headerRow);
    const body = document.createElement('tbody');
    pending.forEach((patient) => {
      const row = document.createElement('tr');
      [patient.id, patient.name, `${patient.age}${patient.gender ? ' / ' + patient.gender : ''}`, patient.assignedDoctorId || 'Unassigned', patient.ailment || '—'].forEach((value) => {
        const td = document.createElement('td');
        td.textContent = value == null ? '—' : String(value);
        row.append(td);
      });
      const statusCell = document.createElement('td');
      const badge = document.createElement('span');
      badge.className = 'badge pending';
      badge.textContent = patient.status || 'PENDING';
      statusCell.append(badge);
      row.append(statusCell);
      const actionCell = document.createElement('td');
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'action';
      button.textContent = 'Mark complete';
      button.dataset.patientId = patient.id;
      actionCell.append(button);
      row.append(actionCell);
      body.append(row);
    });
    table.append(head, body);
    queueArea.append(table);
  }

  async function load() {
    try {
      const response = await fetch('api/patients/pending');
      const result = await response.json();
      if (!response.ok) throw new Error(result.error || 'Could not load pending patients');
      pending = result;
      render();
    } catch (error) {
      notify(error.message, false);
    }
  }

  async function complete(id, button) {
    button.disabled = true;
    try {
      const response = await fetch('api/patients/complete', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
        body: new URLSearchParams({ id })
      });
      const result = await response.json();
      if (!response.ok) throw new Error(result.error || 'Could not complete patient');
      pending = pending.filter((patient) => patient.id !== id);
      render();
      notify(`${result.name || id} marked complete.`);
    } catch (error) {
      button.disabled = false;
      notify(error.message, false);
    }
  }

  queueArea.addEventListener('click', (event) => {
    const button = event.target.closest('button[data-patient-id]');
    if (button) complete(button.dataset.patientId, button);
  });
  $('#today').textContent = new Intl.DateTimeFormat(undefined, { weekday: 'short', month: 'short', day: 'numeric', year: 'numeric' }).format(new Date());
  load();
})();
