
const state = { auth: sessionStorage.getItem('auth'), batchId: null, categories: [], conditions: [] };
const $ = (id) => document.getElementById(id);

async function api(method, path, body) {
    const response = await fetch(path, {
        method,
        headers: { 'Content-Type': 'application/json', 'Authorization': state.auth },
        body: body ? JSON.stringify(body) : undefined,
    });
    if (response.status === 204) return null;
    const data = await response.json();
    if (!response.ok) throw new Error(data.error || `Klaida ${response.status}`);
    return data;
}

function showError(message) {
    $('error').textContent = message;
    $('error').hidden = !message;
}

const eur = (value) => value == null ? '' : Number(value).toFixed(2).replace('.', ',') + ' €';
const today = () => new Date().toISOString().slice(0, 10);
const daysAgo = (days) => new Date(Date.now() - days * 86400000).toISOString().slice(0, 10);
const flags = (list) => list.map((f) => `<span class="flag">${f}</span>`).join(' ');

async function login(event) {
    event.preventDefault();
    const form = $('login-form');
    state.auth = 'Basic ' + btoa(form.elements.username.value + ':' + form.elements.password.value);
    await startApp();
}

function logout() {
    state.auth = null;
    sessionStorage.removeItem('auth');
    $('app').hidden = true;
    $('login').hidden = false;
    $('settings-btn').hidden = true;
    $('logout-btn').hidden = true;
    $('who').textContent = '';
}

async function startApp() {
    showError('');
    try {
        const me = await api('GET', '/api/me');
        sessionStorage.setItem('auth', state.auth);
        $('who').textContent = `${me.username} (${me.role}) · ${me.tenantName}`;
        $('login').hidden = true;
        $('app').hidden = false;
        $('settings-btn').hidden = false;
        $('logout-btn').hidden = false;
        state.categories = await api('GET', '/api/categories');
        state.conditions = await api('GET', '/api/conditions');
        await loadBatches();
    } catch (e) {
        logout();
        showError(e.message);
    }
}

function hideSections() {
    $('details').hidden = true;
    $('create').hidden = true;
    $('settings').hidden = true;
}

async function showSettings() {
    showError('');
    hideSections();
    const strategies = await api('GET', '/api/strategies');
    const settings = await api('GET', '/api/settings');
    const form = $('settings-form');
    const options = (list, selected) => list.map((name) =>
        `<option ${name === selected ? 'selected' : ''}>${name}</option>`).join('');
    form.elements.targetMarkup.value = Math.round(settings.targetMarkup * 100);
    form.elements.minMarkup.value = Math.round(settings.minMarkup * 100);
    form.elements.channelFee.value = Math.round(settings.channelFee * 100);
    form.elements.costAllocation.innerHTML = options(strategies.costAllocation, settings.costAllocation);
    form.elements.markdown.innerHTML = options(strategies.markdown, settings.markdown);
    $('settings').hidden = false;
}

async function saveSettings(event) {
    event.preventDefault();
    showError('');
    const form = $('settings-form');
    try {
        await api('PUT', '/api/settings', {
            targetMarkup: form.elements.targetMarkup.value / 100,
            minMarkup: form.elements.minMarkup.value / 100,
            channelFee: form.elements.channelFee.value / 100,
            costAllocation: form.elements.costAllocation.value,
            markdown: form.elements.markdown.value,
        });
        showError('');
        alert('Nustatymai išsaugoti. Naujos partijos bus skaičiuojamos pagal juos.');
    } catch (e) {
        showError(e.message);
    }
}

async function loadBatches() {
    const batches = await api('GET', '/api/batches');
    $('batch-list').innerHTML = batches.map((b) =>
        `<li data-id="${b.id}" class="${b.id === state.batchId ? 'active' : ''}">
            <strong>#${b.id} ${b.name}</strong><br>
            <span class="muted">${b.itemCount} prek., S = ${eur(b.totalCost)}</span></li>`).join('')
        || '<li class="muted">Partijų nėra</li>';
    document.querySelectorAll('#batch-list li[data-id]').forEach((li) =>
        li.onclick = () => openBatch(Number(li.dataset.id)));
}

async function openBatch(id) {
    showError('');
    try {
        const batch = await api('GET', `/api/batches/${id}`);
        state.batchId = batch.id;
        hideSections();
        $('details').hidden = false;
        $('batch-title').textContent = `#${batch.id} ${batch.name}`;
        $('batch-summary').textContent = `Pirkimas ${eur(batch.purchasePrice)} + pristatymas ${eur(batch.shippingCost)} `
            + `+ kitos ${eur(batch.otherCosts)} = savikaina S ${eur(batch.totalCost)}`;
        $('items').innerHTML = batch.items.map((item, i) => `<tr>
            <td>${i + 1}</td><td>${item.category}</td><td>${item.condition}</td>
            <td class="num">${eur(item.manualCost)}</td><td class="num">${eur(item.marketPrice)}</td>
            <td class="num"><strong>${eur(item.cost)}</strong></td>
            <td class="num"><strong>${eur(item.recommendedPrice)}</strong></td>
            <td class="num">${eur(item.minPrice)}</td><td>${item.listedOn || ''}</td>
            <td>${flags(item.flags)}</td></tr>`).join('');
        await loadRepricing();
        await loadBatches();
    } catch (e) {
        $('details').hidden = true;
        showError(e.message);
    }
}

async function loadRepricing() {
    const date = $('repricing-date').value || today();
    const rows = await api('GET', `/api/batches/${state.batchId}/repricing?date=${date}`);
    $('repricing').innerHTML = rows.map((r, i) => `<tr>
        <td>${i + 1}</td><td>${r.category}</td><td>${r.listedOn}</td>
        <td class="num">${eur(r.listedPrice)}</td><td class="num"><strong>${eur(r.newPrice)}</strong></td>
        <td class="num">${eur(r.minPrice)}</td>
        <td>${r.steps.map((s) => Number(s.price)).join(' → ')}</td>
        <td>${r.needsReview ? flags(['reikia peržiūrėti']) : ''}</td></tr>`).join('')
        || '<tr><td colspan="8" class="muted">Šią dieną perkainoti nereikia</td></tr>';
}

async function deleteBatch() {
    if (!confirm('Ištrinti partiją?')) return;
    try {
        await api('DELETE', `/api/batches/${state.batchId}`);
        state.batchId = null;
        $('details').hidden = true;
        await loadBatches();
    } catch (e) {
        showError(e.message);
    }
}

function addItemRow(item = {}) {
    const categoryOptions = state.categories.map((c) =>
        `<option ${c.name === item.category ? 'selected' : ''}>${c.name}</option>`).join('');
    const conditionOptions = state.conditions.map((c) =>
        `<option value="${c.code}" ${c.code === (item.condition || 'LABAI_GERA') ? 'selected' : ''}>${c.label}</option>`)
        .join('');
    const row = document.createElement('tr');
    row.innerHTML = `
        <td><select name="category">${categoryOptions}</select></td>
        <td><select name="condition">${conditionOptions}</select></td>
        <td><input name="quantity" type="number" min="1" value="${item.quantity || 1}"></td>
        <td><input name="manualCost" type="number" step="0.01" min="0" value="${item.manualCost ?? ''}"></td>
        <td><input name="marketPrice" type="number" step="0.01" min="0" value="${item.marketPrice ?? ''}"></td>
        <td><input name="listedOn" type="date" value="${item.listedOn || ''}"></td>
        <td><button type="button" title="Pašalinti">✕</button></td>`;
    row.querySelector('button').onclick = () => row.remove();
    $('item-rows').appendChild(row);
}

function fillForm(batch) {
    const form = $('batch-form');
    for (const key of ['name', 'purchasePrice', 'shippingCost', 'otherCosts']) {
        form.elements[key].value = batch[key] ?? '';
    }
    $('item-rows').innerHTML = '';
    batch.items.forEach(addItemRow);
}

const exampleBatch = () => ({
    name: 'Outlet dėžė #2', purchasePrice: 180, shippingCost: 20, otherCosts: 0,
    items: [
        { category: 'striukė', manualCost: 50, listedOn: today() },
        { category: 'džinsai', quantity: 3, listedOn: daysAgo(28) },
        { category: 'marškinėliai', quantity: 9, listedOn: today() },
    ],
});

const errorBatch = () => ({
    name: 'Bloga partija', purchasePrice: 200, shippingCost: 0, otherCosts: 0,
    items: [
        { category: 'striukė', manualCost: 120 },
        { category: 'striukė', manualCost: 90 },
    ],
});

function readForm() {
    const form = $('batch-form');
    const number = (value) => value === '' ? null : Number(value);
    return {
        name: form.elements.name.value,
        purchasePrice: number(form.elements.purchasePrice.value),
        shippingCost: number(form.elements.shippingCost.value),
        otherCosts: number(form.elements.otherCosts.value),
        items: [...$('item-rows').rows].map((row) => {
            const field = (name) => row.querySelector(`[name=${name}]`).value;
            return {
                category: field('category'),
                condition: field('condition'),
                quantity: number(field('quantity')),
                manualCost: number(field('manualCost')),
                marketPrice: number(field('marketPrice')),
                listedOn: field('listedOn') || null,
            };
        }),
    };
}

async function submitBatch(event) {
    event.preventDefault();
    showError('');
    try {
        const batch = await api('POST', '/api/batches', readForm());
        await openBatch(batch.id);
    } catch (e) {
        showError(e.message);
    }
}

function showCreateForm() {
    showError('');
    hideSections();
    $('create').hidden = false;
    fillForm({ name: '', items: [{}] });
}

async function init() {
    $('repricing-date').value = today();
    $('repricing-date').onchange = loadRepricing;
    $('new-batch-btn').onclick = showCreateForm;
    $('delete-btn').onclick = deleteBatch;
    $('add-row').onclick = () => addItemRow();
    $('fill-example').onclick = () => fillForm(exampleBatch());
    $('fill-error').onclick = () => fillForm(errorBatch());
    $('batch-form').onsubmit = submitBatch;
    $('open-by-id').onsubmit = (event) => {
        event.preventDefault();
        openBatch(Number($('batch-id').value));
    };
    $('login-form').onsubmit = login;
    $('logout-btn').onclick = logout;
    $('settings-btn').onclick = showSettings;
    $('settings-form').onsubmit = saveSettings;
    if (state.auth) await startApp();
}

init().catch((e) => showError(e.message));
