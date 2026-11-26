const state = {
    token: null,
    user: null,
    expedientes: [],
    selectedId: null,
    catalogos: { usuarios: [], equipos: [], prioridades: [] }
};

async function api(url, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (state.token) {
        headers['X-Session-Token'] = state.token;
    }
    const res = await fetch(url, { ...options, headers });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
        throw new Error(data.mensaje || `Error HTTP ${res.status}`);
    }
    return data;
}

function showAlert(msg, type = 'info') {
    const box = document.getElementById('alertBox');
    box.className = 'rounded-lg px-4 py-3 text-sm font-medium border';
    if (type === 'error') {
        box.classList.add('bg-rose-50', 'border-rose-300', 'text-rose-800');
    } else if (type === 'success') {
        box.classList.add('bg-emerald-50', 'border-emerald-300', 'text-emerald-800');
    } else {
        box.classList.add('bg-blue-50', 'border-blue-300', 'text-blue-800');
    }
    box.textContent = msg;
    box.classList.remove('hidden');
}

function estadoBadge(codigo, nombre) {
    const map = {
        REGISTRADO: 'bg-sky-100 text-sky-800 border-sky-200',
        EN_TRAMITE: 'bg-amber-100 text-amber-800 border-amber-200',
        OBSERVADO: 'bg-rose-100 text-rose-800 border-rose-200',
        RESUELTO: 'bg-emerald-100 text-emerald-800 border-emerald-200'
    };
    const cls = map[codigo] || 'bg-slate-100 text-slate-700';
    return `<span class="text-[11px] font-semibold px-2 py-0.5 rounded border ${cls}">${nombre}</span>`;
}

async function loginAs(username) {
    const data = await api('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ username, clave: 'otigd2026' })
    });
    state.token = data.token;
    state.user = data;
    document.getElementById('sessionUserLabel').textContent = `${data.nombreCompleto} [${data.rol}]`;
    validateFormLive();
    await loadBitacora();
}

async function loadCatalogos() {
    state.catalogos = await api('/api/catalogos');
    renderDestinos();
}

function renderDestinos() {
    const tipo = document.getElementById('tipoDestino').value;
    const sel = document.getElementById('codigoDestino');
    sel.innerHTML = '';
    if (tipo === 'EQUIPO') {
        state.catalogos.equipos.forEach(eq => {
            const opt = document.createElement('option');
            opt.value = eq.codigo;
            opt.textContent = `${eq.nombreEquipo} (${eq.siglas})`;
            sel.appendChild(opt);
        });
    } else {
        state.catalogos.usuarios
            .filter(u => u.rol !== 'UNIDAD_SOLICITANTE')
            .forEach(u => {
                const opt = document.createElement('option');
                opt.value = u.username;
                opt.textContent = u.nombreCompleto;
                sel.appendChild(opt);
            });
        // Seleccionar especialista de sistemas por defecto si existe
        if ([...sel.options].some(o => o.value === 'esp.sistemas')) {
            sel.value = 'esp.sistemas';
        }
    }
    validateFormLive();
}

async function loadExpedientes() {
    state.expedientes = await api('/api/expedientes');
    if (!state.selectedId && state.expedientes.length > 0) {
        state.selectedId = state.expedientes[0].identificador;
    }
    renderExpedientesList();
    if (state.selectedId) {
        await selectExpediente(state.selectedId);
    }
}

function renderExpedientesList() {
    const container = document.getElementById('expedientesList');
    container.innerHTML = state.expedientes.map(e => {
        const active = e.identificador === state.selectedId ? 'ring-2 ring-[#1F3864] bg-blue-50/40' : 'hover:bg-slate-50';
        return `
        <button type="button" onclick="selectExpediente('${e.identificador}')"
            class="w-full text-left border border-slate-200 rounded-lg p-3 transition ${active}">
            <div class="flex items-center justify-between gap-2">
                <span class="font-mono font-bold text-xs text-[#1F3864]">${e.identificador}</span>
                ${estadoBadge(e.estadoCodigo, e.estadoNombre)}
            </div>
            <div class="text-xs font-medium text-slate-800 mt-1 line-clamp-2">${e.asunto}</div>
            <div class="flex flex-wrap items-center justify-between gap-1 text-[11px] text-slate-500 mt-1.5">
                <span>Tipo: ${e.tipoSolicitud}</span>
                <span>Resp: ${e.responsableActual}</span>
            </div>
        </button>`;
    }).join('');
}

async function selectExpediente(id) {
    state.selectedId = id;
    renderExpedientesList();
    const det = await api(`/api/expedientes/${id}`);
    document.getElementById('histExpId').textContent = det.identificador;
    document.getElementById('selectedExpSummary').innerHTML = `
        <div class="flex flex-wrap items-center justify-between gap-2">
            <span class="font-bold text-[#1F3864]">${det.identificador} — ${det.tipoSolicitud}</span>
            ${estadoBadge(det.estadoCodigo, det.estadoNombre)}
        </div>
        <div class="text-slate-700">${det.asunto}</div>
        <div class="flex flex-wrap gap-4 text-slate-500 pt-1">
            <span><strong>Solicitante:</strong> ${det.unidadSolicitante}</span>
            <span><strong>Responsable actual:</strong> ${det.responsableActual}</span>
            <span><strong>Vencimiento actual:</strong> ${det.fechaVencimiento || 'Pendiente de derivar'}</span>
        </div>
        ${det.motivoObservacion ? `<div class="text-rose-700 font-medium">Motivo observación: ${det.motivoObservacion}</div>` : ''}
    `;

    // Ajustar sugerencia de plazo según Strategy
    const prioridad = document.getElementById('prioridad').value;
    const maxDias = calcMaxDias(det, prioridad);
    document.getElementById('plazoDias').value = maxDias;

    const actContainer = document.getElementById('actuacionesList');
    actContainer.innerHTML = det.actuaciones.slice().reverse().map(a => `
        <div class="border-l-2 border-[#2F5597] pl-2.5 py-1 bg-slate-50 rounded-r">
            <div class="font-semibold text-slate-800">${a.descripcionAccion}</div>
            <div class="text-[10px] text-slate-500">${a.estadoResultante} · ${a.usuarioResponsable} · ${a.fechaHora.replace('T', ' ').slice(0, 19)}</div>
        </div>
    `).join('');

    validateFormLive();
}

function calcMaxDias(exp, prioridad) {
    const mapPrioridad = { MUY_URGENTE: 0, URGENTE: 1, NORMAL: 2 };
    const maxP = mapPrioridad[prioridad] ?? 2;
    if (exp && exp.tipoCodigo === 'SEGURIDAD_INFO') {
        return Math.min(maxP, exp.tipoPlazoBaseDias ?? 1);
    }
    return maxP;
}

function validateFormLive() {
    const exp = state.expedientes.find(e => e.identificador === state.selectedId);
    const prioridad = document.getElementById('prioridad').value;
    const plazo = Number(document.getElementById('plazoDias').value);
    const tramite = document.getElementById('tramite').value.trim();
    const indicaciones = document.getElementById('indicaciones').value.trim();
    const conformidad = document.getElementById('conformidadSimulada').checked;
    const msgEl = document.getElementById('validationLiveMsg');
    const hintEl = document.getElementById('plazoHint');
    const btn = document.getElementById('btnDerivar');

    const maxDias = calcMaxDias(exp, prioridad);
    const reglaNombre = exp && exp.tipoCodigo === 'SEGURIDAD_INFO' ? 'ReglaPorTipo' : 'ReglaPorPrioridad';
    hintEl.textContent = `Máximo permitido (${reglaNombre}): ${maxDias} día(s) hábil(es).`;

    let error = null;
    if (!tramite || !indicaciones) {
        error = 'Complete trámite e indicaciones (RNF09).';
    } else if (!conformidad) {
        error = 'Debe confirmar la conformidad del proveído.';
    } else if (Number.isNaN(plazo) || plazo < 0 || plazo > maxDias) {
        error = `Plazo inválido: debe estar entre 0 y ${maxDias} días hábiles (${reglaNombre}).`;
    }

    if (error) {
        msgEl.textContent = error;
        msgEl.className = 'text-xs font-medium text-rose-700';
        btn.disabled = true;
    } else {
        msgEl.textContent = `Validación OK (${reglaNombre})`;
        msgEl.className = 'text-xs font-medium text-emerald-700';
        btn.disabled = false;
    }
}

async function loadNotificaciones() {
    const data = await api('/api/bandeja/TODOS');
    document.getElementById('notifCount').textContent = data.notificaciones.length;
    document.getElementById('chkSimularFallo').checked = data.simularFallo;
    const container = document.getElementById('notificacionesList');
    if (data.notificaciones.length === 0) {
        container.innerHTML = '<div class="text-slate-400 italic">Aún no se han emitido notificaciones en esta sesión.</div>';
        return;
    }
    container.innerHTML = data.notificaciones.map(n => {
        const badgeCls = n.estadoEntrega === 'ENTREGADA'
            ? 'bg-emerald-100 text-emerald-800'
            : 'bg-rose-100 text-rose-800';
        return `
        <div class="border border-slate-200 rounded-lg p-2.5 bg-purple-50/30">
            <div class="flex items-center justify-between gap-1">
                <span class="font-bold text-[#1F3864]">${n.idExpediente} → ${n.destino}</span>
                <span class="px-1.5 py-0.5 rounded text-[10px] font-semibold ${badgeCls}">${n.estadoEntrega} (${n.intentos} int.)</span>
            </div>
            <div class="text-slate-700 mt-1">${n.mensaje}</div>
            <div class="text-[10px] text-slate-500 mt-1">Prioridad: ${n.prioridad} · Emisión: ${n.fechaEmision.replace('T', ' ').slice(0, 19)}</div>
        </div>`;
    }).join('');
}

async function loadBitacora() {
    const rows = await api('/api/bitacora');
    document.getElementById('auditCount').textContent = rows.length;
    document.getElementById('bitacoraList').innerHTML = rows.slice(0, 15).map(r => `
        <div class="border-b border-slate-100 pb-1.5">
            <div class="flex justify-between font-semibold text-slate-700">
                <span>${r.accion} (${r.idExpediente})</span>
                <span class="font-mono text-[10px] text-slate-500">${r.usuario}</span>
            </div>
            <div class="text-slate-600">${r.detalle}</div>
        </div>
    `).join('');
}

async function loadStubs() {
    const stubs = await api('/api/stubs/plataformas');
    document.getElementById('stubsList').innerHTML = stubs.map(s => `
        <span class="bg-slate-100 border border-slate-200 text-slate-700 px-2 py-0.5 rounded" title="${s.normativa}">
            ${s.plataforma}: <strong>${s.estado}</strong>
        </span>
    `).join('');
}

document.getElementById('btnLoginSwitch').addEventListener('click', async () => {
    try {
        const username = document.getElementById('userSwitcher').value;
        await loginAs(username);
        showAlert(`Sesión iniciada como ${state.user.nombreCompleto} (${state.user.rol}).`, 'info');
    } catch (err) {
        showAlert(err.message, 'error');
    }
});

document.getElementById('tipoDestino').addEventListener('change', renderDestinos);
['prioridad', 'plazoDias', 'tramite', 'indicaciones', 'conformidadSimulada'].forEach(id => {
    document.getElementById(id).addEventListener('input', validateFormLive);
    document.getElementById(id).addEventListener('change', validateFormLive);
});

document.getElementById('chkSimularFallo').addEventListener('change', async (ev) => {
    const res = await api(`/api/notificaciones/simular-fallo?activo=${ev.target.checked}`, { method: 'POST' });
    showAlert(res.mensaje, ev.target.checked ? 'info' : 'success');
});

document.getElementById('btnReloadAll').addEventListener('click', async () => {
    await Promise.all([loadExpedientes(), loadNotificaciones(), loadBitacora()]);
});

document.getElementById('derivarForm').addEventListener('submit', async (ev) => {
    ev.preventDefault();
    if (!state.selectedId) return;
    try {
        const payload = {
            tipoDestino: document.getElementById('tipoDestino').value,
            codigoDestino: document.getElementById('codigoDestino').value,
            tramite: document.getElementById('tramite').value,
            prioridad: document.getElementById('prioridad').value,
            indicaciones: document.getElementById('indicaciones').value,
            plazoDias: Number(document.getElementById('plazoDias').value),
            conformidadSimulada: document.getElementById('conformidadSimulada').checked
        };
        const res = await api(`/api/expedientes/${state.selectedId}/derivar`, {
            method: 'POST',
            body: JSON.stringify(payload)
        });
        showAlert(`${res.mensaje} Proveído: ${res.numeroProveido} | Nuevo estado: ${res.estadoActual} | Vence: ${res.fechaVencimiento}`, 'success');
        // Breve espera para que el Notification Worker asíncrono concluya la inserción
        setTimeout(async () => {
            await Promise.all([loadExpedientes(), loadNotificaciones(), loadBitacora()]);
        }, 250);
    } catch (err) {
        showAlert(err.message, 'error');
        await loadBitacora();
    }
});

(async function init() {
    await loadCatalogos();
    await loginAs('mesa.partes');
    await Promise.all([loadExpedientes(), loadNotificaciones(), loadBitacora(), loadStubs()]);
})();
