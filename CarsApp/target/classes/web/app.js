'use strict';

/* Cars Manager - web frontend.
   Talks to the Java server (WebServer.java) through the REST API:
     GET /api/cars?q=   POST /api/cars   PUT /api/cars/{id}   DELETE /api/cars/{id} */

const API = '/api/cars';

let cars = [];                       // rows currently shown (from the last SELECT)
let sort = { key: 'id', dir: 1 };    // dir: 1 = ascending, -1 = descending
let editingId = null;                // null = "add" mode, otherwise the id being edited
let toastTimer = null;

const $ = (id) => document.getElementById(id);

const el = {
  rows: $('rows'), empty: $('empty'), count: $('count'), status: $('status'),
  q: $('q'), searchForm: $('searchForm'), clearBtn: $('clearBtn'), addBtn: $('addBtn'),
  dialog: $('carDialog'), form: $('carForm'), title: $('dialogTitle'),
  formError: $('formError'), saveBtn: $('saveBtn'), cancelBtn: $('cancelBtn'),
  toast: $('toast'),
  brand: $('f-brand'), model: $('f-model'), year: $('f-year'), color: $('f-color'),
  fuel: $('f-fuel'), mileage: $('f-mileage'), price: $('f-price'),
};

/* ------------------------------------------------------------------ API */

async function api(method, url, params) {
  const options = {
    method,
    // custom header: the server rejects changes without it (protection against forged requests)
    headers: { 'X-Requested-With': 'cars-ui' },
  };
  if (params) {
    options.body = new URLSearchParams(params);   // sent as application/x-www-form-urlencoded
  }

  let response;
  try {
    response = await fetch(url, options);
  } catch (err) {
    throw new Error('Cannot reach the server. Is WebMain still running?');
  }

  let data = null;
  try {
    data = await response.json();
  } catch (err) {
    /* no JSON body */
  }
  if (!response.ok) {
    throw new Error((data && data.error) || 'Request failed (HTTP ' + response.status + ').');
  }
  return data;
}

/* ------------------------------------------------------------------ SELECT */

async function loadCars() {
  const q = el.q.value.trim();
  const url = q ? API + '?q=' + encodeURIComponent(q) : API;
  try {
    cars = await api('GET', url);
    hideStatus();
  } catch (err) {
    cars = [];
    showStatus(err.message);
  }
  render();
}

function render() {
  const sorted = cars.slice().sort(compareCars);

  el.rows.replaceChildren();
  for (const car of sorted) {
    el.rows.appendChild(buildRow(car));
  }

  el.empty.hidden = cars.length > 0 || !el.status.hidden;
  el.count.textContent = cars.length === 1 ? '1 car' : cars.length + ' cars';

  // show the sort direction in the header
  document.querySelectorAll('th[data-key]').forEach((th) => {
    if (th.dataset.key === sort.key) {
      th.setAttribute('aria-sort', sort.dir === 1 ? 'ascending' : 'descending');
    } else {
      th.removeAttribute('aria-sort');
    }
  });
}

function compareCars(a, b) {
  const x = a[sort.key];
  const y = b[sort.key];
  let result;
  if (typeof x === 'number' && typeof y === 'number') {
    result = x - y;
  } else {
    result = String(x == null ? '' : x).localeCompare(String(y == null ? '' : y), undefined, { sensitivity: 'base' });
  }
  return (result || a.id - b.id) * sort.dir;
}

function buildRow(car) {
  const tr = document.createElement('tr');
  tr.dataset.id = car.id;

  tr.appendChild(cell(car.id));
  tr.appendChild(cell(car.brand));
  tr.appendChild(cell(car.model));
  tr.appendChild(cell(car.year, 'num'));
  tr.appendChild(cell(car.color || ''));

  const fuelCell = document.createElement('td');
  const badge = document.createElement('span');
  badge.className = 'badge';
  badge.dataset.fuel = car.fuel;
  badge.textContent = car.fuel;
  fuelCell.appendChild(badge);
  tr.appendChild(fuelCell);

  tr.appendChild(cell(car.mileage.toLocaleString('en-US'), 'num'));
  tr.appendChild(cell(car.price.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }), 'num'));

  const actions = document.createElement('td');
  actions.className = 'actions';
  actions.appendChild(actionButton('Edit', 'edit', car));
  actions.appendChild(actionButton('Delete', 'delete', car, 'danger'));
  tr.appendChild(actions);
  return tr;
}

function cell(text, className) {
  const td = document.createElement('td');
  td.textContent = text;          // textContent (not innerHTML): data can never inject HTML
  if (className) {
    td.className = className;
  }
  return td;
}

function actionButton(label, action, car, className) {
  const b = document.createElement('button');
  b.type = 'button';
  b.textContent = label;
  b.dataset.action = action;
  b.setAttribute('aria-label', label + ' ' + car.brand + ' ' + car.model);
  if (className) {
    b.className = className;
  }
  return b;
}

/* ------------------------------------------------------------------ INSERT / UPDATE */

function openDialog(car) {
  editingId = car ? car.id : null;
  el.title.textContent = car ? 'Edit car #' + car.id : 'Add car';

  el.brand.value = car ? car.brand : '';
  el.model.value = car ? car.model : '';
  el.year.value = car ? car.year : new Date().getFullYear();
  el.color.value = car && car.color ? car.color : '';
  el.fuel.value = car ? car.fuel : 'Petrol';
  el.mileage.value = car ? car.mileage : 0;
  el.price.value = car ? car.price.toFixed(2) : '';

  el.year.max = new Date().getFullYear() + 1;
  el.formError.hidden = true;
  el.dialog.showModal();
  el.brand.focus();
}

async function saveCar(event) {
  event.preventDefault();
  if (!el.form.reportValidity()) {
    return;
  }

  const params = {
    brand: el.brand.value, model: el.model.value, year: el.year.value, color: el.color.value,
    fuel: el.fuel.value, mileage: el.mileage.value, price: el.price.value,
  };
  const isEdit = editingId !== null;

  el.saveBtn.disabled = true;
  try {
    await api(isEdit ? 'PUT' : 'POST', isEdit ? API + '/' + editingId : API, params);
    el.dialog.close();
    showToast(isEdit ? 'Car updated.' : 'Car added.');
    await loadCars();
  } catch (err) {
    el.formError.textContent = err.message;      // server-side validation / database error
    el.formError.hidden = false;
  } finally {
    el.saveBtn.disabled = false;
  }
}

/* ------------------------------------------------------------------ DELETE */

async function deleteCar(car) {
  if (!confirm('Delete car #' + car.id + ' (' + car.brand + ' ' + car.model + ')?')) {
    return;
  }
  try {
    await api('DELETE', API + '/' + car.id);
    showToast('Car deleted.');
  } catch (err) {
    showToast(err.message, true);
  }
  await loadCars();
}

/* ------------------------------------------------------------------ UI helpers */

function showStatus(message) {
  el.status.textContent = message;
  el.status.hidden = false;
}

function hideStatus() {
  el.status.hidden = true;
}

function showToast(message, isError) {
  el.toast.textContent = message;
  el.toast.className = 'toast' + (isError ? ' error' : '');
  el.toast.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.toast.hidden = true; }, isError ? 6000 : 3000);
}

/* ------------------------------------------------------------------ events */

el.searchForm.addEventListener('submit', (e) => { e.preventDefault(); loadCars(); });
el.clearBtn.addEventListener('click', () => { el.q.value = ''; loadCars(); el.q.focus(); });
el.addBtn.addEventListener('click', () => openDialog(null));
el.cancelBtn.addEventListener('click', () => el.dialog.close());
el.form.addEventListener('submit', saveCar);

// one listener for all Edit / Delete buttons (event delegation)
el.rows.addEventListener('click', (e) => {
  const button = e.target.closest('button[data-action]');
  if (!button) {
    return;
  }
  const id = Number(button.closest('tr').dataset.id);
  const car = cars.find((c) => c.id === id);
  if (!car) {
    return;
  }
  if (button.dataset.action === 'edit') {
    openDialog(car);
  } else {
    deleteCar(car);
  }
});

el.rows.addEventListener('dblclick', (e) => {
  const tr = e.target.closest('tr');
  const car = tr && cars.find((c) => c.id === Number(tr.dataset.id));
  if (car) {
    openDialog(car);
  }
});

// click on a column header = sort by that column (second click reverses)
document.querySelectorAll('th[data-key]').forEach((th) => {
  th.querySelector('button').addEventListener('click', () => {
    const key = th.dataset.key;
    sort = { key, dir: sort.key === key ? -sort.dir : 1 };
    render();
  });
});

loadCars();
