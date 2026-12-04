const DOM = {
    login: {
        screen: document.querySelector('#login-screen'),
        form: document.querySelector('#login-form'),
        email: document.querySelector('#login-email'),
        password: document.querySelector('#login-password'),
        error: document.querySelector('#login-error'),
        intro: document.querySelector('#login-intro'),
        registerToggle: document.querySelector('#show-register-button'),
        registerForm: document.querySelector('#register-form'),
        registerName: document.querySelector('#register-name'),
        registerEmail: document.querySelector('#register-email'),
        registerPhone: document.querySelector('#register-phone'),
        registerRut: document.querySelector('#register-rut'),
        registerPassword: document.querySelector('#register-password'),
        registerPasswordConfirm: document.querySelector('#register-password-confirm'),
        registerError: document.querySelector('#register-error'),
        loginToggle: document.querySelector('#show-login-button'),
        demoCredentials: document.querySelector('.demo-credentials'),
        logoutButton: document.querySelector('#logout-button'),
        profileAvatar: document.querySelector('#profile-avatar'),
        profileName: document.querySelector('#profile-name'),
        profileRole: document.querySelector('#profile-role'),
        adminNav: document.querySelector('.nav[data-role="admin"]'),
    },
    nav: {
        items: document.querySelectorAll('.nav'),
    },
    header: {
        crumb: document.querySelector('.crumb'),
        settingsBtn: document.querySelector('#settings-button'),
        utilityPanel: document.querySelector('#utility-panel'),
        medicineDetailTooltip: document.querySelector('#medicine-detail-tooltip'),
    },
    welcome: {
        title: document.querySelector('.welcome h1'),
        text: document.querySelector('.welcome p'),
        date: document.querySelector('.date'),
    },
    content: {
        stats: document.querySelector('.stats'),
        grid: document.querySelector('.grid'),
    }
};

let currentRole = null;
let currentView = 'Resumen';
let currentUserEmail = null;
let medicineTooltipHideTimer = null;
const dailyDoses = {
    taken: 3,
    total: 4,
    metforminTaken: false
};
const alertState = {
    doseResolved: false
};

const MEDICINE_STORAGE_KEY = 'medcontrol-medicines';
const defaultMedicines = [
    { id: 'losartan', name: 'Losartán', dose: '50 mg', form: 'Comprimidos', stock: 24, expiry: '2027-12-31', active: true },
    { id: 'metformin', name: 'Metformina', dose: '850 mg', form: 'Comprimidos', stock: 12, expiry: '2027-06-30', active: true },
    { id: 'aspirin', name: 'Aspirina', dose: '100 mg', form: 'Comprimidos', stock: 8, expiry: '2025-10-15', active: true },
    { id: 'insulin', name: 'Insulina', dose: '100 UI/ml', form: 'Ampollas', stock: 0, expiry: '2028-03-31', active: false }
];

function loadMedicines() {
    try {
        const saved = JSON.parse(localStorage.getItem(MEDICINE_STORAGE_KEY));
        if (Array.isArray(saved) && saved.length) {
            return saved;
        }
    } catch (error) {
        console.warn('No se pudo cargar el catálogo de medicamentos.', error);
    }
    return defaultMedicines.map(medicine => ({ ...medicine }));
}

let medicines = loadMedicines();

const ALLERGY_STORAGE_KEY = 'medcontrol-patient-allergies';
const defaultAllergies = [
    { id: 'allergy-penicillin', email: 'usuario@medcontrol.demo', name: 'Penicilina', type: 'Medicamento', severity: 'Alta', reaction: 'Urticaria y dificultad respiratoria', notes: 'Evitar todos los derivados de penicilina.', active: true },
    { id: 'allergy-peanuts', email: 'usuario@medcontrol.demo', name: 'Cacahuates', type: 'Alimento', severity: 'Media', reaction: 'Hinchazón facial', notes: 'Consultar ante exposición accidental.', active: true }
];

function loadAllergies() {
    try {
        const saved = JSON.parse(localStorage.getItem(ALLERGY_STORAGE_KEY));
        if (Array.isArray(saved)) return saved;
    } catch (error) {
        console.warn('No se pudieron cargar las alergias.', error);
    }
    return defaultAllergies.map(allergy => ({ ...allergy }));
}

let patientAllergies = loadAllergies();

function saveAllergies() {
    localStorage.setItem(ALLERGY_STORAGE_KEY, JSON.stringify(patientAllergies));
}

function getCurrentUserAllergies() {
    if (!currentUserEmail) return [];
    return patientAllergies.filter(allergy => allergy.email === currentUserEmail && allergy.active);
}

const INSTITUTION_STORAGE_KEY = 'medcontrol-institutions';
const LOT_STORAGE_KEY = 'medcontrol-inventory-lots';
const PHARMACY_ASSIGNMENT_STORAGE_KEY = 'medcontrol-pharmacy-associations';
const defaultInstitutions = [
    { id: 'farmacia-a', name: 'Farmacia Central', type: 'Farmacia', address: 'Av. Libertad 1250', phone: '9 6123 4501', email: 'central@medcontrol.demo', active: true },
    { id: 'farmacia-b', name: 'Instituto San Lucas', type: 'Institución de salud', address: 'Los Alerces 840', phone: '9 6234 5602', email: 'sanlucas@medcontrol.demo', active: true }
];
const defaultLots = [
    { id: 'lot-a1', institutionId: 'farmacia-a', medicine: 'Paracetamol', lot: 'A001', stock: 50, expiry: '2027-08-31' },
    { id: 'lot-a2', institutionId: 'farmacia-a', medicine: 'Ibuprofeno', lot: 'A002', stock: 20, expiry: '2027-05-15' },
    { id: 'lot-b1', institutionId: 'farmacia-b', medicine: 'Paracetamol', lot: 'B001', stock: 100, expiry: '2027-11-30' },
    { id: 'lot-b2', institutionId: 'farmacia-b', medicine: 'Ibuprofeno', lot: 'B002', stock: 10, expiry: '2026-12-20' }
];
let institutions = loadStoredArray(INSTITUTION_STORAGE_KEY, defaultInstitutions);
let inventoryLots = loadStoredArray(LOT_STORAGE_KEY, defaultLots);
let pharmacyInstitutionId = null;
let selectedInventoryInstitutionId = null;
let inventoryFromInstitutions = false;

function loadStoredArray(key, fallback) {
    try {
        const saved = JSON.parse(localStorage.getItem(key));
        if (Array.isArray(saved)) return saved;
    } catch (error) {
        console.warn(`No se pudo cargar ${key}.`, error);
    }
    return fallback.map(item => ({ ...item }));
}

function saveInstitutions() {
    localStorage.setItem(INSTITUTION_STORAGE_KEY, JSON.stringify(institutions));
}

function saveLots() {
    localStorage.setItem(LOT_STORAGE_KEY, JSON.stringify(inventoryLots));
}

function isMedicineExpired(medicine) {
    const expiryDate = new Date(`${medicine.expiry}T23:59:59`);
    return !Number.isNaN(expiryDate.getTime()) && expiryDate < new Date();
}

function getMedicineStatus(medicine) {
    if (isMedicineExpired(medicine)) return 'Vencido';
    return medicine.active ? 'Activo' : 'Inactivo';
}

function saveMedicines() {
    localStorage.setItem(MEDICINE_STORAGE_KEY, JSON.stringify(medicines));
}

function formatExpiryDate(expiry) {
    const date = new Date(`${expiry}T00:00:00`);
    if (Number.isNaN(date.getTime())) return 'Sin fecha';
    return new Intl.DateTimeFormat('es-CL', { day: '2-digit', month: '2-digit', year: 'numeric' }).format(date);
}

function renderRoleNotifications() {
    if (currentRole === 'usuario') {
        const notifications = [];
        getCurrentUserAllergies().slice(0, 2).forEach(allergy => {
            notifications.push(`<p><b>Alergia ${allergy.severity.toLowerCase()}</b><br><small>${allergy.name} · ${allergy.reaction || 'Reacción no especificada'}</small></p>`);
        });
        notifications.push(`<p><b>${alertState.doseResolved ? 'Dosis registrada' : 'Dosis atrasada'}</b><br><small>Metformina · 20:00 · ${alertState.doseResolved ? 'Resuelta hoy' : 'Pendiente'}</small></p>`);
        notifications.push('<p><b>Stock bajo</b><br><small>Losartán · quedan 12 días</small></p>');

        return `<h3>Alertas de hoy</h3>${notifications.join('')}`;
    }

    return `
        <h3>Notificaciones administrativas</h3>
        <p><b>Alertas pendientes</b><br><small>${window.medControlAdminData ? "Consulta global de alertas pendiente" : "12 avisos esperan revisión del equipo"}.</small></p>
        <p><b>Seguimiento de tratamientos</b><br><small>${window.medControlAdminData?.tratamientosActivos ?? 86} tratamientos activos en el sistema.</small></p>
    `;
}

/**
 * @returns {string} Formato: "30 de agosto"
 */
function formatDateLabel() {
    const now = new Date();
    const day = now.getDate();
    const month = new Intl.DateTimeFormat('es-ES', { month: 'long' }).format(now);
    return `${day} de ${month.charAt(0).toUpperCase() + month.slice(1)}`;
}

/**
 * Actualiza la fecha en el encabezado
 */
function updateTodayDate() {
    if (DOM.welcome.date) {
        DOM.welcome.date.textContent = `${formatDateLabel()} · HOY`;
    }
}

const VIEW_TITLES = {
    'Resumen': ['Buenos días, Juan.', 'Aquí tienes el estado de tus tratamientos.'],
    'Mis tratamientos': ['Tus tratamientos', 'Consulta tus medicamentos, horarios y duración.'],
    'Dosis': ['Seguimiento de dosis', 'Registra cada toma y mejora tu adherencia.'],
    'Medicamentos': ['Tus medicamentos', 'Consulta disponibilidad y stock del inventario.'],
    'Alergias': ['Mis alergias', 'Registra sustancias, medicamentos y reacciones conocidas.'],
    'Alertas': ['Alertas y recordatorios', 'Revisa los avisos importantes de tu tratamiento.'],
    'Administración': ['Panel de administración', 'Gestiona usuarios, instituciones y alertas del sistema.'],
    'Instituciones': ['Gestión de instituciones', 'Administra farmacias e instituciones y sus usuarios.'],
    'Inventario farmacia': ['Mi inventario', 'Gestiona únicamente los lotes de tu institución.']
};

function generateTreatmentsStats() {
    return `
        <div class="stat"><label>Tratamientos activos</label><strong>02 <em>estables</em></strong></div>
        <div class="stat"><label>Dosis diarias</label><strong>04 <em>programadas</em></strong></div>
        <div class="stat"><label>Seguimiento</label><strong>Activo <em>sin alertas</em></strong></div>
        <div class="stat"><label>Adherencia</label><strong>90% <em>+4.2%</em></strong></div>
    `.trim();
}

function generateTreatmentsContent() {
    return `
        <section class="card">
            <div class="card-header">
                <div><h2>Tratamientos activos</h2><p>Medicamentos asociados a tu plan actual</p></div>
            </div>
            <div class="treatment-list">
                <div class="treatment">
                    <div class="medicine"><span class="medicine-icon">L</span>Losartán 50 mg</div>
                    <div class="dose">1 comprimido · cada 24 h</div>
                    <div class="status">Tomada</div>
                    <button class="link" data-detail="Losartán · 50 mg">Detalle</button>
                </div>
                <div class="treatment">
                    <div class="medicine"><span class="medicine-icon" style="background:#fff1d9;color:#be7a10">M</span>Metformina 850 mg</div>
                    <div class="dose">1 comprimido · cada 24 h</div>
                    <div class="status ${dailyDoses.metforminTaken ? '' : 'warning'}" data-dose-status="Metformina">${dailyDoses.metforminTaken ? 'Tomada' : 'Pendiente'}</div>
                    <button class="link" data-detail="Metformina · 850 mg">Detalle</button>
                </div>
            </div>
        </section>
        <div class="side">
            <section class="card">
                <div class="card-header"><div><h2>Seguimiento</h2><p>Estado general del tratamiento</p></div></div>
                <div class="alert-list">
                    <div class="alert"><i class="dot green"></i><div><b>Losartán</b><small>Control activo y estable</small></div></div>
                    <div class="alert"><i class="dot ${dailyDoses.metforminTaken ? 'green' : ''}"></i><div><b>Metformina</b><small>${dailyDoses.metforminTaken ? 'Dosis registrada hoy' : 'Requiere revisión de dosis'}</small></div></div>
                </div>
            </section>
        </div>
    `.trim();
}

function generateDosisStats() {
    return `
        <div class="stat"><label>Dosis programadas</label><strong>${String(dailyDoses.total).padStart(2, '0')} <em>hoy</em></strong></div>
        <div class="stat"><label>Dosis tomadas</label><strong>${String(dailyDoses.taken).padStart(2, '0')} <em>correctas</em></strong></div>
        <div class="stat"><label>Dosis retrasadas</label><strong>${String(dailyDoses.total - dailyDoses.taken).padStart(2, '0')} <em style="color:var(--orange)">revisar</em></strong></div>
        <div class="stat"><label>Dosis omitidas</label><strong>00 <em>excelente</em></strong></div>
    `.trim();
}

function generateDosisContent() {
    return `
        <section class="card">
            <div class="card-header">
                <div><h2>Registro de dosis · ${formatDateLabel()}</h2><p>Marca cada toma según el momento en que la realizaste</p></div>
            </div>
            <div class="treatment-list">
                <div class="treatment">
                    <div class="medicine"><span class="medicine-icon">L</span>Losartán 50 mg</div>
                    <div class="dose">08:00 · 1 comprimido</div>
                    <div class="status">Tomada</div>
                    <button class="link">Ver</button>
                </div>
                <div class="treatment">
                    <div class="medicine"><span class="medicine-icon" style="background:#fff1d9;color:#be7a10">M</span>Metformina 850 mg</div>
                    <div class="dose">20:00 · 1 comprimido</div>
                    <div class="status ${dailyDoses.metforminTaken ? '' : 'warning'}" data-dose-status="Metformina">${dailyDoses.metforminTaken ? 'Tomada' : 'Pendiente'}</div>
                    <button class="primary" data-action="register-dose" ${dailyDoses.metforminTaken ? 'disabled' : ''}>${dailyDoses.metforminTaken ? '✓ Registrada' : 'Registrar'}</button>
                </div>
            </div>
        </section>
        <div class="side">
            <section class="card adherence">
                <div class="card-header"><div><h2>Historial reciente</h2><p>Estado de tus últimas dosis</p></div></div>
                <div class="weeks">
                    <div class="week"><span>Ayer</span><b style="color:var(--green)">4 de 4</b></div>
                    <div class="week"><span>23 AGO</span><b style="color:var(--green)">4 de 4</b></div>
                    <div class="week"><span>22 AGO</span><b style="color:var(--orange)">3 de 4</b></div>
                </div>
            </section>
        </div>
    `.trim();
}

function generateMedicamentosStats() {
    const activeCount = medicines.filter(medicine => getMedicineStatus(medicine) === 'Activo').length;
    const inactiveCount = medicines.filter(medicine => getMedicineStatus(medicine) === 'Inactivo').length;
    const expiredCount = medicines.filter(medicine => getMedicineStatus(medicine) === 'Vencido').length;
    const stockCount = medicines
        .filter(medicine => getMedicineStatus(medicine) === 'Activo')
        .reduce((total, medicine) => total + Number(medicine.stock || 0), 0);
    return `
        <div class="stat"><label>Medicamentos activos</label><strong>${String(activeCount).padStart(2, '0')} <em>disponibles</em></strong></div>
        <div class="stat"><label>Medicamentos inactivos</label><strong>${String(inactiveCount).padStart(2, '0')} <em>deshabilitados</em></strong></div>
        <div class="stat"><label>Medicamentos vencidos</label><strong>${String(expiredCount).padStart(2, '0')} <em style="color:var(--red)">por fecha</em></strong></div>
        <div class="stat"><label>Stock disponible</label><strong>${stockCount} <em>unidades</em></strong></div>
    `.trim();
}

function generateMedicamentosContent() {
    const medicineRows = medicines.map(medicine => {
        const status = getMedicineStatus(medicine);
        const statusClass = status === 'Vencido'
            ? 'expired'
            : status === 'Inactivo'
                ? 'inactive'
                : '';
        const initial = medicine.name.charAt(0);
        const canToggle = status !== 'Vencido';
        const detailName = `${medicine.name} · ${medicine.dose}`;

        return `
            <div class="treatment medicine-row" data-medicine-id="${medicine.id}">
                <div class="medicine"><span class="medicine-icon">${initial}</span>${detailName}</div>
                <div class="dose">${medicine.form} · stock ${medicine.stock}<br><small>Vence: ${formatExpiryDate(medicine.expiry)}</small></div>
                <div class="status ${statusClass}">${status}</div>
                <div class="medicine-actions">
                    <button class="link" data-detail="${detailName}">Detalle</button>
                    ${canToggle ? `<button class="link medicine-toggle" data-medicine-toggle="${medicine.id}">${medicine.active ? 'Inactivar' : 'Activar'}</button>` : ''}
                </div>
            </div>
        `;
    }).join('');

    return `
        <section class="card">
            <div class="card-header">
                <div><h2>Catálogo de medicamentos</h2><p>Existencias y stock disponible</p></div>
                <select class="field medicine-filter" id="medicine-filter" aria-label="Filtrar medicamentos">
                    <option value="Todos">Todos</option>
                    <option value="Activo">Activos</option>
                    <option value="Inactivo">Inactivos</option>
                    <option value="Vencido">Vencidos</option>
                </select>
            </div>
            <div class="treatment-list">
                ${medicineRows}
            </div>
        </section>
        <div class="side">
            <section class="card">
                <div class="card-header"><div><h2>Estimación de stock</h2><p>Consumo previsto de tu tratamiento</p></div></div>
                <div class="alert-list">
                    <div class="alert"><i class="dot"></i><div><b>Losartán</b><small>24 unidades · 12 días estimados</small></div></div>
                    <div class="alert"><i class="dot red"></i><div><b>Metformina</b><small>12 unidades · 12 días estimados</small></div></div>
                </div>
            </section>
        </div>
    `.trim();
}

function generateAllergyStats() {
    const allergies = patientAllergies.filter(allergy => allergy.email === currentUserEmail);
    const activeAllergies = allergies.filter(allergy => allergy.active);
    const medications = activeAllergies.filter(allergy => allergy.type === 'Medicamento').length;
    return `
        <div class="stat"><label>Alergias registradas</label><strong>${String(allergies.length).padStart(2, '0')} <em>en ficha</em></strong></div>
        <div class="stat"><label>Medicamentos</label><strong>${String(medications).padStart(2, '0')} <em>contraindicados</em></strong></div>
    `.trim();
}

function generateAllergyContent() {
    const allergies = patientAllergies.filter(allergy => allergy.email === currentUserEmail);
    const rows = allergies.map(allergy => `
        <div class="allergy-row" data-allergy-id="${allergy.id}">
            <div>
                <b>${allergy.name}</b>
                <small>${allergy.type} · Severidad ${allergy.severity}</small>
                <small>Reacción: ${allergy.reaction || 'No especificada'}</small>
                ${allergy.notes ? `<small>Notas: ${allergy.notes}</small>` : ''}
            </div>
        </div>
    `).join('');

    return `
        <section class="card institution-card">
            <div class="card-header">
                <div><h2>Historial de alergias</h2><p>Medicamentos, alimentos, sustancias y otras condiciones alergénicas</p></div>
                <button class="primary" data-allergy-action="new">+ Registrar alergia</button>
            </div>
            <div class="institution-list">${rows || '<p class="empty-state">No hay alergias registradas.</p>'}</div>
        </section>
        <div class="side">
            <section class="card">
                <div class="card-header"><div><h2>Control de seguridad</h2><p>Alertas al administrar o registrar medicamentos</p></div></div>
                <div class="institution-users">
                    ${getCurrentUserAllergies().length
                        ? getCurrentUserAllergies().map(allergy => `<div class="week"><span>${allergy.name}</span><b style="color:${allergy.severity === 'Alta' ? 'var(--red)' : 'var(--orange)'}">${allergy.severity}</b></div>`).join('')
                        : '<p class="empty-state">Sin alertas activas.</p>'}
                </div>
            </section>
        </div>
    `.trim();
}

function generateAlertasStats() {
    const activeAlerts = Number(!alertState.doseResolved);
    return `
        <div class="stat"><label>Alertas pendientes</label><strong>${String(activeAlerts).padStart(2, '0')} <em style="color:var(--orange)">por resolver</em></strong></div>
        <div class="stat"><label>Stock bajo</label><strong>01 <em>medicamento</em></strong></div>
        <div class="stat"><label>Dosis atrasadas</label><strong>${alertState.doseResolved ? '00' : '01'} <em style="color:var(--red)">revisar</em></strong></div>
        <div class="stat"><label>Todo en orden</label><strong>06 <em>reglas</em></strong></div>
    `.trim();
}

function generateAlertasContent() {
    const doseResolved = alertState.doseResolved;
    return `
        <section class="card">
            <div class="card-header">
                <div><h2>Centro de alertas</h2><p>Avisos generados por tu seguimiento</p></div>
                <button class="link" data-action="go-to-dose-alert" ${doseResolved ? 'disabled' : ''}>${doseResolved ? '✓ Dosis registrada' : 'Ir a dosis pendiente'}</button>
            </div>
            <div class="alert-list">
                <div class="alert ${doseResolved ? 'alert-resolved' : ''}" data-alert="dose"><i class="dot ${doseResolved ? 'green' : 'red'}"></i><div><b>Dosis atrasada</b><small>${doseResolved ? 'Metformina 850 mg · dosis registrada' : 'Metformina 850 mg · no registrada ayer a las 20:00'}</small></div><button class="link" data-action="resolve-alert" data-alert="dose" ${doseResolved ? 'disabled' : ''}>${doseResolved ? '✓ Resuelta' : 'Resolver'}</button></div>
                <div class="alert" data-alert="stock"><i class="dot red"></i><div><b>Stock bajo</b><small>Losartán 50 mg · quedan 12 días de tratamiento</small></div></div>
                <div class="alert"><i class="dot green"></i><div><b>Sin nuevas incidencias</b><small>La sincronización se completó hace 2 horas</small></div></div>
            </div>
        </section>
        <div class="side">
            <section class="card">
                <div class="card-header"><div><h2>Reglas de alerta</h2><p>Configuración de avisos</p></div></div>
                <div class="weeks">
                    <div class="week"><span>Recordatorios</span><b style="color:var(--green)">Activos</b></div>
                    <div class="week"><span>Stock mínimo</span><b>14 días</b></div>
                    <div class="week"><span>Revisión</span><b>Semanal</b></div>
                </div>
            </section>
        </div>
    `.trim();
}

function generateAdminStats() {
    return `
        <div class="stat"><label>Usuarios registrados</label><strong>${window.medControlAdminData?.usuarios ?? 128} <em>en sistema</em></strong></div>
        <div class="stat"><label>Tratamientos activos</label><strong>${window.medControlAdminData?.tratamientosActivos ?? 86} <em>en seguimiento</em></strong></div>
        <div class="stat"><label>Alertas pendientes</label><strong>${window.medControlAdminData ? (window.medControlAdminData.alertasPendientes ?? "—") : 12} <em style="color:var(--orange)">revisar</em></strong></div>
        <div class="stat"><label>Administradores</label><strong>${String(window.medControlAdminData?.administradores ?? 3).padStart(2, "0")} <em>autorizados</em></strong></div>
    `.trim();
}

function generateAdminContent() {
    return `
        <section class="card">
            <div class="card-header">
                <div><h2>Actividad del sistema</h2><p>Resumen de la plataforma · ${window.medControlAdminData ? "Datos reales" : "Datos de demostración"}</p></div>
            </div>
            <div class="alert-list">
                <div class="alert"><i class="dot green"></i><div><b>Usuarios</b><small>${window.medControlAdminData?.usuarios ?? 128} cuentas registradas · ${window.medControlAdminData?.usuariosActivos ?? 114} habilitadas</small></div></div>
                <div class="alert"><i class="dot"></i><div><b>Tratamientos</b><small>${window.medControlAdminData?.tratamientosActivos ?? 86} tratamientos activos requieren seguimiento</small></div></div>
                <div class="alert"><i class="dot red"></i><div><b>Alertas pendientes</b><small>${window.medControlAdminData ? "Consulta global de alertas pendiente" : "12 avisos esperan revisión del equipo"}</small></div></div>
            </div>
        </section>
        <div class="side">
            <section class="card">
                <div class="card-header"><div><h2>Acceso administrativo</h2><p>Sesión activa</p></div></div>
                <div class="weeks">
                    <div class="week"><span>Rol</span><b>Administrador</b></div>
                    <div class="week"><span>Permisos</span><b style="color:var(--green)">Gestión completa</b></div>
                </div>
            </section>
        </div>
    `.trim();
}

function getPharmacyUsers() {
    if (currentRole === "administrador" && window.medControlAdminData) {
        return window.medControlAdminData.farmacias;
    }
    const users = [
        { name: 'Farmacia Central', email: 'farmaciaa@medcontrol.demo', institutionId: 'farmacia-a', active: true },
        { name: 'Instituto San Lucas', email: 'farmaciab@medcontrol.demo', institutionId: 'farmacia-b', active: true }
    ];
    let associations = {};
    try {
        associations = JSON.parse(localStorage.getItem(PHARMACY_ASSIGNMENT_STORAGE_KEY) || '{}');
    } catch (error) {
        associations = {};
    }
    users.forEach(user => {
        if (associations[user.email]) user.institutionId = associations[user.email];
    });
    try {
        const saved = JSON.parse(localStorage.getItem('medcontrol-users') || '[]');
        saved.filter(account => account.role === 'farmacia').forEach(account => {
            users.push({
                name: account.name,
                email: account.email,
                institutionId: account.institutionId || '',
                active: account.active !== false
            });
        });
    } catch (error) {
        console.warn('No se pudieron cargar los usuarios de farmacia.', error);
    }
    return users;
}

function generateInstitutionStats() {
    const active = institutions.filter(item => item.active).length;
    const inactive = institutions.length - active;
    const pharmacyUsers = getPharmacyUsers();
    return `
        <div class="stat"><label>Instituciones</label><strong>${String(institutions.length).padStart(2, '0')} <em>registradas</em></strong></div>
        <div class="stat"><label>Activas</label><strong>${String(active).padStart(2, '0')} <em>habilitadas</em></strong></div>
        <div class="stat"><label>Inactivas</label><strong>${String(inactive).padStart(2, '0')} <em>deshabilitadas</em></strong></div>
        <div class="stat"><label>Usuarios FARMACIA</label><strong>${String(pharmacyUsers.length).padStart(2, '0')} <em>asociados</em></strong></div>
    `.trim();
}

function generateInstitutionContent() {
    const institutionRows = institutions.map(institution => {
        const users = getPharmacyUsers().filter(user => user.institutionId === institution.id);
        const lots = inventoryLots.filter(lot => lot.institutionId === institution.id);
        return `
            <div class="institution-row" data-institution-id="${institution.id}">
                <div>
                    <b>${institution.name}</b>
                    <small>${institution.type} · ${institution.address}</small>
                    <small>${institution.phone} · ${institution.email}</small>
                    <small>${users.length} usuario(s) FARMACIA · ${lots.length} lote(s)</small>
                </div>
                <span class="status ${institution.active ? '' : 'inactive'}">${institution.active ? 'Activa' : 'Inactiva'}</span>
                <div class="institution-actions">
                    <button class="link" data-institution-action="edit" data-institution-id="${institution.id}">Editar</button>
                    <button class="link" data-institution-action="toggle" data-institution-id="${institution.id}">${institution.active ? 'Desactivar' : 'Activar'}</button>
                    <button class="link" data-institution-action="inventory" data-institution-id="${institution.id}">Inventario</button>
                </div>
            </div>
        `;
    }).join('');

    const userRows = getPharmacyUsers().map(user => `
        <div class="institution-user">
            <div><b>${user.name}</b><small>${user.email}</small></div>
            <select class="field" data-user-assignment="${user.email}" data-original-institution="${user.institutionId || ''}" aria-label="Institución de ${user.email}">
                <option value="">Sin institución</option>
                ${institutions.map(item => `<option value="${item.id}" ${item.id === user.institutionId ? 'selected' : ''}>${item.name}</option>`).join('')}
            </select>
            ${window.medControlAdminData ? '<button type="button" class="primary" data-save-assignment disabled>Guardar asignación</button>' : ''}
        </div>
    `).join('');

    return `
        <section class="card institution-card">
            <div class="card-header">
                <div><h2>Instituciones registradas</h2><p>Datos, estado, usuarios e inventarios asociados</p></div>
                <button class="primary" data-institution-action="new">+ Nueva institución</button>
            </div>
            <div class="institution-list">${institutionRows}</div>
        </section>
        <div class="side">
            <section class="card">
                <div class="card-header"><div><h2>Usuarios FARMACIA</h2><p>Gestión de institución asociada</p></div></div>
                <div class="institution-users">${userRows}</div>
            </section>
        </div>
    `.trim();
}

function generateInventoryStats(institutionId = (currentRole === 'administrador' ? selectedInventoryInstitutionId : pharmacyInstitutionId)) {
    const institutionLots = inventoryLots.filter(lot => lot.institutionId === institutionId);
    const stock = institutionLots.reduce((total, lot) => total + Number(lot.stock || 0), 0);
    const expired = institutionLots.filter(lot => new Date(`${lot.expiry}T23:59:59`) < new Date()).length;
    return `
        <div class="stat"><label>Lotes registrados</label><strong>${String(institutionLots.length).padStart(2, '0')} <em>lotes</em></strong></div>
        <div class="stat"><label>Stock total</label><strong>${stock} <em>unidades</em></strong></div>
        <div class="stat"><label>Lotes vencidos</label><strong>${String(expired).padStart(2, '0')} <em style="color:var(--red)">revisar</em></strong></div>
        <div class="stat"><label>Administración</label><strong>Local <em>por institución</em></strong></div>
    `.trim();
}

function generateInventoryContent(institutionId = (currentRole === 'administrador' ? selectedInventoryInstitutionId : pharmacyInstitutionId)) {
    const institution = institutions.find(item => item.id === institutionId);
    if (!institution) {
        return `<section class="card"><div class="card-header"><div><h2>Sin institución asociada</h2><p>Solicita al administrador la asignación de una institución.</p></div></div></section>`;
    }

    const rows = inventoryLots
        .filter(lot => lot.institutionId === institutionId)
        .map(lot => {
            const expired = new Date(`${lot.expiry}T23:59:59`) < new Date();
            return `
                <div class="institution-row inventory-row" data-lot-id="${lot.id}">
                    <div><b>${lot.medicine}</b><small>Lote ${lot.lot} · vence ${formatExpiryDate(lot.expiry)}</small></div>
                    <span class="status ${expired ? 'expired' : ''}">${expired ? 'Vencido' : `${lot.stock} unidades`}</span>
                    ${currentRole === 'farmacia' ? `
                        <div class="institution-actions">
                            <button class="link" data-lot-action="edit" data-lot-id="${lot.id}">Editar</button>
                            <button class="link" data-lot-action="delete" data-lot-id="${lot.id}">Eliminar</button>
                        </div>
                    ` : (expired ? `<span class="status">${lot.stock} unidades</span>` : "")}
                </div>
            `;
        }).join('');

    return `
        <section class="card institution-card">
            <div class="card-header">
                <div><h2>${institution.name}</h2><p>${institution.type} · Inventario exclusivo</p></div>
                ${currentRole === 'farmacia' ? '<button class="primary" data-lot-action="new">+ Nuevo lote</button>' : currentRole === 'administrador' && inventoryFromInstitutions ? '<button class="link mc-back-institutions" data-back-institutions="true">&larr; Volver a instituciones</button>' : ''}
            </div>
            <div class="institution-list">${rows || '<p class="empty-state">No hay lotes registrados para esta institución.</p>'}</div>
        </section>
        ${currentRole === 'administrador' ? `
            <div class="side"><section class="card"><div class="card-header"><div><h2>Instituciones</h2><p>Seleccione un inventario</p></div></div><div class="institution-users">
                ${institutions.map(item => `<button class="link institution-inventory-link" data-institution-inventory="${item.id}">${item.name}</button>`).join('')}
            </div></section></div>
        ` : ''}
    `.trim();
}

const PANEL_CONTENT = {
    'Mis tratamientos': {
        stats: generateTreatmentsStats(),
        content: generateTreatmentsContent()
    },
    'Dosis': {
        stats: generateDosisStats(),
        content: generateDosisContent()
    },
    'Medicamentos': {
        stats: generateMedicamentosStats(),
        content: generateMedicamentosContent()
    },
    'Alertas': {
        stats: generateAlertasStats(),
        content: generateAlertasContent()
    },
    'Alergias': {
        stats: generateAllergyStats(),
        content: generateAllergyContent()
    },
    'Administración': {
        stats: generateAdminStats(),
        content: generateAdminContent()
    },
    'Instituciones': {
        stats: generateInstitutionStats(),
        content: generateInstitutionContent()
    }
};

// Guardar el estado original del resumen
const ORIGINAL_STATE = {
    stats: DOM.content.stats.innerHTML,
    content: DOM.content.grid.innerHTML
};

/**
 * Actualiza la vista cuando se selecciona una sección
 * @param {string} viewName - Nombre de la sección
 */
function updateView(viewName) {
    if (currentRole === 'administrador' && !['Administración', 'Instituciones', 'Inventario farmacia'].includes(viewName)) return;
    if (currentRole === 'farmacia' && !['Inventario farmacia', 'Alertas'].includes(viewName)) return;
    if (currentRole === 'usuario' && ['Administración', 'Instituciones', 'Inventario farmacia'].includes(viewName)) return;

    currentView = viewName;
    DOM.content.stats.classList.toggle('allergy-stats', viewName === 'Alergias');

    // Actualizar encabezado de navegación
    DOM.header.crumb.innerHTML = `MEDCONTROL / <strong>${viewName.toUpperCase()}</strong>`;
    
    // Actualizar títulos y descripciones
    DOM.welcome.title.textContent = VIEW_TITLES[viewName][0];
    DOM.welcome.text.textContent = VIEW_TITLES[viewName][1];
    
    // Actualizar contenido de la sección
    if (viewName === 'Resumen') {
        DOM.content.stats.innerHTML = ORIGINAL_STATE.stats;
        DOM.content.grid.innerHTML = ORIGINAL_STATE.content;
        updateSummaryDoseUI();
        updateSummaryAlertUI();
    } else if (viewName === 'Mis tratamientos') {
        DOM.content.stats.innerHTML = generateTreatmentsStats();
        DOM.content.grid.innerHTML = generateTreatmentsContent();
    } else if (viewName === 'Dosis') {
        DOM.content.stats.innerHTML = generateDosisStats();
        DOM.content.grid.innerHTML = generateDosisContent();
    } else if (viewName === 'Alertas' && currentRole === 'farmacia') {
        DOM.welcome.title.textContent = 'Alertas de farmacia';
        DOM.welcome.text.textContent = 'Control de stock y vencimientos de tu institución.';
        window.MedControlAlertasFarmacia.cargar();
    } else if (viewName === 'Alertas') {
        DOM.content.stats.innerHTML = generateAlertasStats();
        DOM.content.grid.innerHTML = generateAlertasContent();
    } else if (viewName === 'Alergias') {
        DOM.content.stats.innerHTML = generateAllergyStats();
        DOM.content.grid.innerHTML = generateAllergyContent();
    } else if (viewName === 'Medicamentos') {
        DOM.content.stats.innerHTML = generateMedicamentosStats();
        DOM.content.grid.innerHTML = generateMedicamentosContent();
    } else if (viewName === 'Administración') {
        DOM.content.stats.innerHTML = generateAdminStats();
        DOM.content.grid.innerHTML = generateAdminContent();
    } else if (viewName === 'Instituciones') {
        DOM.content.stats.innerHTML = generateInstitutionStats();
        DOM.content.grid.innerHTML = generateInstitutionContent();
    } else if (viewName === 'Inventario farmacia') {
        if (currentRole === 'administrador' && !selectedInventoryInstitutionId) {
            selectedInventoryInstitutionId = institutions[0]?.id || null;
        }
        DOM.content.stats.innerHTML = generateInventoryStats();
        DOM.content.grid.innerHTML = generateInventoryContent();
    } else {
        DOM.content.stats.innerHTML = PANEL_CONTENT[viewName].stats;
        DOM.content.grid.innerHTML = PANEL_CONTENT[viewName].content;
    }

}

function updateSummaryAlertUI() {
    const alertCount = document.querySelector('#summary-alert-count');
    if (alertCount) {
        const activeAlerts = Number(!alertState.doseResolved);
        alertCount.innerHTML = `${String(activeAlerts).padStart(2, '0')} <em style="color:var(--orange)">${activeAlerts ? 'revisar' : 'resueltas'}</em>`;
    }

    [
        { id: 'dose', resolved: alertState.doseResolved },
        { id: 'stock', resolved: false }
    ].forEach(({ id, resolved }) => {
        const alert = document.querySelector(`[data-summary-alert="${id}"]`);
        if (!alert) return;

        alert.classList.toggle('alert-resolved', resolved);
        alert.querySelector('.dot').classList.toggle('green', resolved);
        alert.querySelector('.dot').classList.toggle('red', id === 'dose' && !resolved);
        alert.querySelector('b').textContent = id === 'dose' ? 'Dosis atrasada' : 'Stock bajo';
        alert.querySelector('small').textContent = resolved
            ? 'Alerta resuelta'
            : id === 'dose'
                ? 'Metformina · ayer a las 20:00'
                : 'Losartán · quedan 12 días';
        if (resolved) {
            alert.querySelector('b').textContent += ' · Resuelta';
        }
    });
}

function updateSummaryDoseUI() {
    const count = document.querySelector('#doses-today-count');
    if (count) {
        count.innerHTML = `${dailyDoses.taken} <em>de ${dailyDoses.total}</em>`;
    }

    const status = document.querySelector('.treatment [data-dose-status="Metformina"]');
    if (status) {
        status.textContent = dailyDoses.metforminTaken ? 'Tomada' : 'Pendiente';
        status.classList.toggle('warning', !dailyDoses.metforminTaken);
    }

    const button = document.querySelector('#dose-button');
    if (button && dailyDoses.metforminTaken) {
        button.textContent = '✓ Dosis registrada';
        button.disabled = true;
    }
}

function registerScheduledDose() {
    if (currentRole !== 'usuario' || dailyDoses.metforminTaken || dailyDoses.taken >= dailyDoses.total) return;

    dailyDoses.metforminTaken = true;
    dailyDoses.taken += 1;
    alertState.doseResolved = true;
    updateView(currentView);
    refreshNotificationPanel();
}

function resolveAlert(alertId) {
    if (alertId !== 'dose') return;
    navigateToView('Dosis');
}

function navigateToView(viewName) {
    inventoryFromInstitutions = false;
    const navItem = Array.from(DOM.nav.items).find(item => item.dataset.view === viewName);
    if (!navItem || navItem.hidden) return;

    DOM.nav.items.forEach(item => item.classList.remove('active'));
    navItem.classList.add('active');
    updateView(viewName);
}

function createRegistrationAllergyRow() {
    const row = document.createElement('div');
    row.className = 'register-allergy-row';
    row.innerHTML = `
        <label>Alérgeno<input name="allergy-name" type="text" placeholder="Ej: penicilina, látex o maní" required></label>
        <label>Tipo
            <select name="allergy-type" required>
                <option value="Medicamento">Medicamento</option>
                <option value="Alimento">Alimento</option>
                <option value="Sustancia">Sustancia</option>
                <option value="Otro">Otro</option>
            </select>
        </label>
        <label>Severidad
            <select name="allergy-severity" required>
                <option value="Leve">Leve</option>
                <option value="Media" selected>Media</option>
                <option value="Alta">Alta</option>
            </select>
        </label>
        <label>Reacción o síntomas<textarea name="allergy-reaction" rows="2" placeholder="Opcional"></textarea></label>
        <button class="link" data-remove-registration-allergy type="button">Quitar alergia</button>
    `;
    return row;
}

function refreshNotificationPanel() {
    const { utilityPanel } = DOM.header;
    if (!utilityPanel.hidden && utilityPanel.dataset.type === 'notifications') {
        utilityPanel.innerHTML = renderRoleNotifications();
    }
}

/**
 * Click en los botones de navegación
 */
function setupNavigation() {
    DOM.nav.items.forEach(item => {
        item.addEventListener('click', () => {
            // Actualizar estado activo
            DOM.nav.items.forEach(nav => nav.classList.remove('active'));
            item.classList.add('active');
            
            // Actualizar vista
            const viewName = item.dataset.view;
            updateView(viewName);
        });
    });
}

function showApplication(role, userName = null, institutionId = null, userEmail = null) {
    currentRole = role;
    currentUserEmail = role === 'usuario' ? userEmail : null;
    pharmacyInstitutionId = role === 'farmacia'
        ? institutionId || null
        : pharmacyInstitutionId;
    DOM.header.utilityPanel.hidden = true;
    DOM.header.utilityPanel.replaceChildren();
    hideMedicineDetailTooltip();
    delete DOM.header.utilityPanel.dataset.type;
    DOM.login.screen.hidden = true;
    document.querySelector('#app').hidden = false;
    DOM.nav.items.forEach(item => {
        if (role === 'administrador') {
            item.hidden = !item.dataset.role?.includes('admin');
        } else if (role === 'farmacia') {
            item.hidden = !(item.dataset.role?.includes('farmacia') || (item.dataset.view === 'Alertas' && window.MedControlLotes?.esFarmaciaReal()));
        } else {
            item.hidden = item.dataset.role !== undefined;
        }
    });
    const profileName = role === 'administrador'
        ? 'Administrador'
        : role === 'farmacia'
            ? (userName || 'Usuario FARMACIA')
            : (userName || 'Juan Carlos');
    DOM.login.profileAvatar.textContent = profileName.split(/\s+/).slice(0, 2).map(part => part.charAt(0)).join('').toUpperCase();
    DOM.login.profileName.textContent = profileName;
    DOM.login.profileRole.textContent = role === 'administrador'
        ? 'Administrador'
        : role === 'farmacia'
            ? 'FARMACIA'
            : 'Usuario';

    const initialView = role === 'administrador'
        ? 'Administración'
        : role === 'farmacia'
            ? 'Inventario farmacia'
            : 'Resumen';
    const initialNav = document.querySelector(`.nav[data-view="${initialView}"]`);
    if (initialNav) {
        initialNav.click();
    }
}

function setupLogin() {
    const demoAccounts = {
        'usuario@medcontrol.demo': { password: 'usuario123', role: 'usuario', name: 'Juan Carlos' },
        'admin@medcontrol.demo': { password: 'admin123', role: 'administrador' },
        'farmaciaa@medcontrol.demo': { password: 'farmacia123', role: 'farmacia', name: 'Farmacia Central', institutionId: 'farmacia-a' },
        'farmaciab@medcontrol.demo': { password: 'farmacia123', role: 'farmacia', name: 'Instituto San Lucas', institutionId: 'farmacia-b' }
    };

    const readRegisteredAccounts = () => {
        const savedAccounts = localStorage.getItem('medcontrol-users');
        if (!savedAccounts) return [];

        const accounts = JSON.parse(savedAccounts);
        if (!Array.isArray(accounts)) {
            throw new Error('El registro de usuarios guardado no tiene un formato válido.');
        }
        return accounts;
    };

    const showLoginError = (element, message) => {
        element.textContent = message;
        element.hidden = false;
    };
    const registrationAllergyFields = DOM.login.registerForm.querySelector('#register-allergy-fields');
    const registrationAllergyList = DOM.login.registerForm.querySelector('#register-allergy-list');
    const addRegistrationAllergyButton = DOM.login.registerForm.querySelector('#add-register-allergy');

    const updateRegistrationAllergyFields = () => {
        const hasAllergies = DOM.login.registerForm.querySelector('input[name="allergies-known"]:checked')?.value === 'yes';
        registrationAllergyFields.hidden = !hasAllergies;
        registrationAllergyFields.querySelectorAll('input, select, textarea, button').forEach(control => {
            control.disabled = !hasAllergies;
        });
        if (hasAllergies && registrationAllergyList.childElementCount === 0) {
            registrationAllergyList.appendChild(createRegistrationAllergyRow());
        }
    };

    const formatPhone = value => {
        let digits = value.replace(/\D/g, '');
        if (digits.startsWith('56') && digits.length === 11) {
            digits = digits.slice(2);
        }
        if (digits.length !== 9 || !digits.startsWith('9')) return null;
        return `${digits[0]} ${digits.slice(1, 5)} ${digits.slice(5)}`;
    };

    const formatRut = value => {
        const cleaned = value.replace(/[^0-9kK]/g, '').toUpperCase();
        if (cleaned.length < 2) return null;

        const body = cleaned.slice(0, -1);
        const verifier = cleaned.slice(-1);
        if (!/^\d{7,8}$/.test(body) || !/^[0-9K]$/.test(verifier)) return null;

        const groupedBody = body.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
        return `${groupedBody}-${verifier}`;
    };

    const showLoginForm = () => {
        DOM.login.intro.hidden = false;
        DOM.login.form.hidden = false;
        DOM.login.registerToggle.hidden = false;
        DOM.login.registerForm.hidden = true;
        DOM.login.demoCredentials.hidden = false;
        DOM.login.error.hidden = true;
        DOM.login.registerError.hidden = true;
    };

    DOM.login.registerToggle.addEventListener('click', () => {
        DOM.login.intro.hidden = true;
        DOM.login.form.hidden = true;
        DOM.login.registerToggle.hidden = true;
        DOM.login.registerForm.hidden = false;
        DOM.login.demoCredentials.hidden = true;
        DOM.login.registerError.hidden = true;
    });

    DOM.login.registerForm.querySelectorAll('input[name="allergies-known"]').forEach(radio => {
        radio.addEventListener('change', updateRegistrationAllergyFields);
    });
    addRegistrationAllergyButton.addEventListener('click', () => {
        registrationAllergyList.appendChild(createRegistrationAllergyRow());
    });
    registrationAllergyList.addEventListener('click', event => {
        if (!event.target.closest('[data-remove-registration-allergy]')) return;
        event.target.closest('.register-allergy-row').remove();
        if (registrationAllergyList.childElementCount === 0) {
            registrationAllergyList.appendChild(createRegistrationAllergyRow());
        }
    });

    DOM.login.loginToggle.addEventListener('click', showLoginForm);
    DOM.login.registerPhone.addEventListener('blur', () => {
        const formattedPhone = formatPhone(DOM.login.registerPhone.value);
        if (formattedPhone) DOM.login.registerPhone.value = formattedPhone;
    });
    DOM.login.registerRut.addEventListener('blur', () => {
        const formattedRut = formatRut(DOM.login.registerRut.value);
        if (formattedRut) DOM.login.registerRut.value = formattedRut;
    });
    DOM.login.registerForm.addEventListener('input', () => {
        DOM.login.registerError.hidden = true;
    });

    DOM.login.form.addEventListener('submit', event => {
        event.preventDefault();

        const email = DOM.login.email.value.trim().toLowerCase();
        const password = DOM.login.password.value;
        let account = demoAccounts[email];

        try {
            const registeredAccount = readRegisteredAccounts().find(item => item.email === email);
            if (!account && registeredAccount) {
                account = { ...registeredAccount, role: 'usuario' };
            }
        } catch (error) {
            showLoginError(DOM.login.error, `No se pudieron leer las cuentas guardadas: ${error.message}`);
            return;
        }

        if (!account || account.password !== password) {
            showLoginError(DOM.login.error, 'El correo o la contraseña son incorrectos.');
            return;
        }

        DOM.login.error.hidden = true;
        DOM.login.password.value = '';
        const pharmacyUser = account.role === 'farmacia'
            ? getPharmacyUsers().find(user => user.email === email)
            : null;
        showApplication(account.role, account.name, pharmacyUser?.institutionId || account.institutionId, email);
    });

    DOM.login.registerForm.addEventListener('submit', event => {
        event.preventDefault();

        const name = DOM.login.registerName.value.trim();
        const email = DOM.login.registerEmail.value.trim().toLowerCase();
        const phone = formatPhone(DOM.login.registerPhone.value);
        const rut = formatRut(DOM.login.registerRut.value);
        const password = DOM.login.registerPassword.value;
        const passwordConfirm = DOM.login.registerPasswordConfirm.value;
        const allergyChoice = DOM.login.registerForm.querySelector('input[name="allergies-known"]:checked');

        if (!allergyChoice) {
            showLoginError(DOM.login.registerError, 'Indica si tienes alergias conocidas.');
            return;
        }

        const newAllergies = allergyChoice.value === 'yes'
            ? Array.from(registrationAllergyList.querySelectorAll('.register-allergy-row')).map((row, index) => ({
                id: `allergy-${Date.now()}-${index}`,
                email,
                name: row.querySelector('[name="allergy-name"]').value.trim(),
                type: row.querySelector('[name="allergy-type"]').value,
                severity: row.querySelector('[name="allergy-severity"]').value,
                reaction: row.querySelector('[name="allergy-reaction"]').value.trim(),
                notes: '',
                active: true
            }))
            : [];

        if (!name) {
            showLoginError(DOM.login.registerError, 'Ingresa tu nombre completo.');
            return;
        }

        if (!phone) {
            showLoginError(DOM.login.registerError, 'Ingresa un teléfono celular chileno válido, por ejemplo 9 7556 8821.');
            return;
        }

        if (!rut) {
            showLoginError(DOM.login.registerError, 'Ingresa un RUT válido en formato chileno, por ejemplo 12.893.969-K.');
            return;
        }

        if (password !== passwordConfirm) {
            showLoginError(DOM.login.registerError, 'Las contraseñas no coinciden.');
            return;
        }

        if (demoAccounts[email]) {
            showLoginError(DOM.login.registerError, 'Ese correo ya está reservado para una cuenta de demostración.');
            return;
        }

        try {
            const accounts = readRegisteredAccounts();
            if (accounts.some(account => account.email === email)) {
                showLoginError(DOM.login.registerError, 'Ya existe una cuenta registrada con ese correo.');
                return;
            }

            DOM.login.registerPhone.value = phone;
            DOM.login.registerRut.value = rut;
            accounts.push({ name, email, phone, rut, password, allergiesKnown: allergyChoice.value === 'yes' });
            localStorage.setItem('medcontrol-users', JSON.stringify(accounts));
            if (newAllergies.length) {
                patientAllergies.push(...newAllergies);
                saveAllergies();
            }
        } catch (error) {
            showLoginError(DOM.login.registerError, `No se pudo guardar la cuenta: ${error.message}`);
            return;
        }

        DOM.login.registerForm.reset();
        registrationAllergyList.replaceChildren();
        updateRegistrationAllergyFields();
        DOM.login.registerError.hidden = true;
        showApplication('usuario', name, null, email);
    });

    DOM.login.form.addEventListener('input', () => {
        DOM.login.error.hidden = true;
    });

    DOM.login.logoutButton.addEventListener('click', () => {
        window.medControlAdminData = null;
        institutions = loadStoredArray(INSTITUTION_STORAGE_KEY, defaultInstitutions);
        inventoryLots = loadStoredArray(LOT_STORAGE_KEY, defaultLots);
        currentRole = null;
        currentUserEmail = null;
        pharmacyInstitutionId = null;
        selectedInventoryInstitutionId = null;
        inventoryFromInstitutions = false;
        DOM.header.utilityPanel.hidden = true;
        DOM.header.utilityPanel.replaceChildren();
        hideMedicineDetailTooltip();
        delete DOM.header.utilityPanel.dataset.type;
        DOM.login.form.reset();
        DOM.login.registerForm.reset();
        showLoginForm();
        DOM.login.error.hidden = true;
        DOM.login.screen.hidden = false;
        document.querySelector('#app').hidden = true;
        DOM.login.adminNav.hidden = true;
    });
}

/**
 * Visibilidad del panel de utilidades
 * @param {string} type - Tipo de panel ('notifications' o 'settings')
 */
function toggleUtilityPanel(type) {
    const { utilityPanel } = DOM.header;
    
    if (!utilityPanel) return; // Salir si el panel no existe
    if (type === 'notifications' && currentRole !== 'usuario' && currentRole !== 'administrador') return;
    
    const isSamePanel = !utilityPanel.hidden && utilityPanel.dataset.type === type;
    
    if (isSamePanel) {
        utilityPanel.hidden = true;
        return;
    }

    utilityPanel.dataset.type = type;
    utilityPanel.innerHTML = type === 'notifications'
        ? renderRoleNotifications()
        : '<h3>Configuración</h3><label><input type="checkbox" checked> Recordatorios de dosis</label><label><input type="checkbox" checked> Alertas de stock</label>';
    
    utilityPanel.hidden = false;
}

/**
 * Configura los eventos del panel de utilidades
 */
function setupUtilityPanel() {
    const { settingsBtn, utilityPanel } = DOM.header;
    
    if (settingsBtn) {
        settingsBtn.addEventListener('click', () => toggleUtilityPanel('settings'));
    }
    
    if (utilityPanel) {
        // Cerrar panel al hacer click fuera
        document.addEventListener('click', event => {
            const openedMedicineDetail = event.target.closest('[data-detail], #medicine-detail-tooltip');
            if (!utilityPanel.hidden && !utilityPanel.contains(event.target) && !event.target.closest('.icon-button') && !openedMedicineDetail) {
                utilityPanel.hidden = true;
            }
        });
    }
}

function renderMedicineDetail(detailName) {
    const medicine = medicines.find(item => `${item.name} · ${item.dose}` === detailName);
    if (!medicine) {
        return `<h3>${detailName || 'Detalle'}</h3><p><b>Información</b><br><small>Sin datos adicionales</small></p>`;
    }
    const status = getMedicineStatus(medicine);
    const statusDescription = status === 'Activo'
        ? 'Disponible y habilitado para su gestión'
        : status === 'Vencido'
            ? 'No disponible: la fecha de vencimiento ya pasó'
            : 'No disponible o deshabilitado';
    const matchingAllergy = getCurrentUserAllergies().find(allergy =>
        allergy.type === 'Medicamento' &&
        medicine.name.toLowerCase().includes(allergy.name.toLowerCase())
    );

    return `
        <h3>${medicine.name} ${medicine.dose}</h3>
        <p><b>Presentación</b><br><small>${medicine.form} · ${medicine.stock} unidades</small></p>
        <p><b>Estado</b><br><small>${status} · ${statusDescription}</small></p>
        <p><b>Fecha de vencimiento</b><br><small>${formatExpiryDate(medicine.expiry)}</small></p>
        <p><b>Stock</b><br><small>${medicine.stock} unidades disponibles</small></p>
        ${matchingAllergy ? `<p><b>Alerta de alergia</b><br><small style="color:var(--red)">Contraindicación: ${matchingAllergy.name}. Reacción registrada: ${matchingAllergy.reaction || 'No especificada'}.</small></p>` : ''}
    `;
}

function renderInstitutionForm(institution = null) {
    return `
        <h3>${institution ? 'Editar institución' : 'Nueva institución'}</h3>
        <form class="institution-form" data-institution-form="${institution?.id || ''}">
            <label>Nombre<input name="name" value="${institution?.name || ''}" required></label>
            <label>Tipo<select name="type"><option value="Farmacia">Farmacia</option></select></label>
            <label>RUT<input name="rut" maxlength="12" value="${institution?.rut || ''}" placeholder="Opcional"></label>
            <label>Dirección<input name="address" value="${institution?.address || ''}" required></label>
            <label>Teléfono<input name="phone" value="${(institution?.phone === 'Sin telefono' ? '' : institution?.phone) || ''}" required></label>
            <label>Correo electrónico<input name="email" type="email" value="${(institution?.email === 'Sin correo' ? '' : institution?.email) || ''}" required></label>
            <label>Estado<input value="${institution?.active === false ? 'Inactiva' : 'Activa'}" readonly></label>
            <input type="hidden" name="active" value="${institution?.active !== false}">
            <button class="primary" type="submit">Guardar</button>
        </form>
    `;
}

function renderLotForm(lot = null) {
    const institutionId = currentRole === 'administrador' ? selectedInventoryInstitutionId : pharmacyInstitutionId;
    return `
        <h3>${lot ? 'Editar lote' : 'Nuevo lote'}</h3>
        <form class="institution-form" data-lot-form="${lot?.id || ''}" data-institution-id="${institutionId || ''}">
            <label>Medicamento<input name="medicine" value="${lot?.medicine || ''}" required></label>
            <label>Lote<input name="lot" value="${lot?.lot || ''}" required></label>
            <label>Stock<input name="stock" type="number" min="0" value="${lot?.stock ?? 0}" required></label>
            <label>Fecha de vencimiento<input name="expiry" type="date" value="${lot?.expiry || ''}" required></label>
            <button class="primary" type="submit">Guardar lote</button>
        </form>
    `;
}

function renderAllergyForm() {
    return `
        <h3>Registrar alergia</h3>
        <form class="institution-form" data-allergy-form>
            <label>Nombre o agente alergénico<input name="name" placeholder="Ej: Penicilina, látex, cacahuates" required></label>
            <label>Tipo
                <select name="type">
                    ${['Medicamento', 'Alimento', 'Sustancia', 'Otro'].map(type => `<option>${type}</option>`).join('')}
                </select>
            </label>
            <label>Severidad
                <select name="severity">
                    ${['Leve', 'Media', 'Alta'].map(severity => `<option>${severity}</option>`).join('')}
                </select>
            </label>
            <label>Reacción o síntomas<textarea name="reaction" rows="3"></textarea></label>
            <label>Notas clínicas o precauciones<textarea name="notes" rows="3"></textarea></label>
            <button class="primary" type="submit">Guardar alergia</button>
        </form>
    `;
}

function resolveDetailName(button) {
    if (button.dataset.detail) {
        return button.dataset.detail;
    }

    const medicineNode = button.closest('.treatment')?.querySelector('.medicine');
    if (medicineNode) {
        const value = medicineNode.textContent.replace(/\s+/g, ' ').trim();
        return value.replace(/^[A-Z]\s*/, '').trim();
    }

    return 'Losartán · 50 mg';
}

function showMedicineDetailTooltip(button) {
    window.clearTimeout(medicineTooltipHideTimer);
    const tooltip = DOM.header.medicineDetailTooltip;
    tooltip.innerHTML = renderMedicineDetail(resolveDetailName(button));
    tooltip.hidden = false;
    document.querySelectorAll('[aria-describedby="medicine-detail-tooltip"]').forEach(trigger => {
        trigger.removeAttribute('aria-describedby');
    });
    button.setAttribute('aria-describedby', 'medicine-detail-tooltip');

    const buttonRect = button.getBoundingClientRect();
    const tooltipRect = tooltip.getBoundingClientRect();
    const margin = 12;
    let left = buttonRect.left;
    if (left + tooltipRect.width > window.innerWidth - margin) {
        left = window.innerWidth - tooltipRect.width - margin;
    }
    left = Math.max(margin, left);

    let top = buttonRect.bottom + 8;
    if (top + tooltipRect.height > window.innerHeight - margin) {
        top = buttonRect.top - tooltipRect.height - 8;
    }
    top = Math.max(margin, top);
    tooltip.style.left = `${left}px`;
    tooltip.style.top = `${top}px`;
}

function hideMedicineDetailTooltip() {
    window.clearTimeout(medicineTooltipHideTimer);
    DOM.header.medicineDetailTooltip.hidden = true;
    DOM.header.medicineDetailTooltip.replaceChildren();
    document.querySelectorAll('[aria-describedby="medicine-detail-tooltip"]').forEach(button => {
        button.removeAttribute('aria-describedby');
    });
}

function scheduleHideMedicineDetailTooltip() {
    window.clearTimeout(medicineTooltipHideTimer);
    medicineTooltipHideTimer = window.setTimeout(hideMedicineDetailTooltip, 120);
}

function setupMedicineTooltips() {
    const tooltip = DOM.header.medicineDetailTooltip;
    document.addEventListener('mouseover', event => {
        const button = event.target.closest('button[data-detail]');
        if (!button || button.contains(event.relatedTarget)) return;
        showMedicineDetailTooltip(button);
    });
    document.addEventListener('mouseout', event => {
        const button = event.target.closest('button[data-detail]');
        if (!button || button.contains(event.relatedTarget)) return;
        scheduleHideMedicineDetailTooltip();
    });
    document.addEventListener('focusin', event => {
        const button = event.target.closest('button[data-detail]');
        if (button) showMedicineDetailTooltip(button);
    });
    document.addEventListener('focusout', event => {
        if (event.target.closest('button[data-detail]')) scheduleHideMedicineDetailTooltip();
    });
    tooltip.addEventListener('mouseenter', () => window.clearTimeout(medicineTooltipHideTimer));
    tooltip.addEventListener('mouseleave', scheduleHideMedicineDetailTooltip);
    document.addEventListener('click', event => {
        if (event.target.closest('button[data-detail]') || tooltip.contains(event.target)) return;
        hideMedicineDetailTooltip();
    });
}

function handleActionButtonClick(event) {
    const button = event.target.closest('.link, .primary');
    if (!button) return;
    if (button.classList.contains('login-register-toggle')) return;

    if (button.dataset.medicineToggle) {
        const medicine = medicines.find(item => item.id === button.dataset.medicineToggle);
        if (medicine && !isMedicineExpired(medicine)) {
            medicine.active = !medicine.active;
            saveMedicines();
            updateView('Medicamentos');
        }
        return;
    }

    if (button.dataset.institutionAction) {
        const action = button.dataset.institutionAction;
        const institutionId = button.dataset.institutionId;
        const institution = institutions.find(item => item.id === institutionId);
        const panel = document.querySelector('#utility-panel');

        if (action === 'new' || action === 'edit') {
            if (panel) {
                panel.dataset.type = 'institutions';
                panel.innerHTML = renderInstitutionForm(action === 'edit' ? institution : null);
                panel.hidden = false;
            }
        } else if (action === 'toggle' && institution) {
            if (currentRole === 'administrador' && window.medControlAdminData) {
                window.MedControlInstituciones.cambiarEstado(institution, button);
                return;
            }
            institution.active = !institution.active;
            saveInstitutions();
            updateView('Instituciones');
        } else if (action === 'inventory' && institution) {
            inventoryFromInstitutions = true;
            selectedInventoryInstitutionId = institution.id;
            updateView('Inventario farmacia');
        }
        return;
    }

    if (button.dataset.backInstitutions) {
        navigateToView("Instituciones");
        return;
    }

    if (button.dataset.institutionInventory) {
        selectedInventoryInstitutionId = button.dataset.institutionInventory;
        updateView('Inventario farmacia');
        return;
    }

    if (button.dataset.lotAction) {
        const action = button.dataset.lotAction;
        const lot = inventoryLots.find(item => item.id === button.dataset.lotId);
        const panel = document.querySelector('#utility-panel');

        if (action === 'new' || action === 'edit') {
            if (panel) {
                panel.dataset.type = 'lots';
                if (window.MedControlLotes?.esFarmaciaReal()) {
                    window.MedControlLotes.abrir(
                        action === 'edit' ? lot : null,
                        panel,
                        button
                    );
                    return;
                }

                panel.innerHTML = renderLotForm(action === 'edit' ? lot : null);
                panel.hidden = false;
            }
        } else if (action === 'delete' && lot) {
            if (window.MedControlLotes?.esFarmaciaReal()) {
                window.MedControlLotes.eliminar(lot, button);
                return;
            }
            inventoryLots = inventoryLots.filter(item => item.id !== lot.id);
            saveLots();
            updateView('Inventario farmacia');
        }
        return;
    }

    if (button.dataset.allergyAction) {
        const panel = document.querySelector('#utility-panel');
        if (button.dataset.allergyAction === 'new' && panel) {
            panel.dataset.type = 'allergies';
            panel.innerHTML = renderAllergyForm();
            panel.hidden = false;
        }
        return;
    }

    if (button.dataset.action === 'register-dose') {
        registerScheduledDose();
        return;
    }
    if (button.dataset.action === 'resolve-alert') {
        resolveAlert(button.dataset.alert);
        return;
    }
    if (button.dataset.action === 'go-to-dose-alert') {
        navigateToView('Dosis');
        return;
    }
    const label = button.textContent.trim().toLowerCase();

    if (label.includes('ver todas')) {
        const alertsButton = document.querySelector('.nav[data-view="Alertas"]');
        if (alertsButton) {
            alertsButton.click();
        }
        return;
    }

    if (label.includes('ver todos')) {
        const treatmentsButton = document.querySelector('.nav[data-view="Mis tratamientos"]');
        if (treatmentsButton) {
            treatmentsButton.click();
        }
        return;
    }

    if (button.dataset.detail) {
        showMedicineDetailTooltip(button);
        return;
    }

    if (label.includes('nuevo tratamiento') || label.includes('registrar')) {
        button.textContent = '✓ Enviado';
        button.style.opacity = '0.9';
    }
}

let actionHandlersBound = false;

function handleTreatmentFilterChange(event) {
    const filter = event.target;
    if (!(filter instanceof HTMLSelectElement)) return;

    if (filter.dataset.userAssignment) {
        if (window.medControlAdminData) {
            const button = filter.closest(".institution-user")?.querySelector("[data-save-assignment]");
            if (button) {
                button.disabled = filter.value === filter.dataset.originalInstitution;
            }
            return;
        }
        let associations = {};
        try {
            associations = JSON.parse(localStorage.getItem(PHARMACY_ASSIGNMENT_STORAGE_KEY) || '{}');
        } catch (error) {
            associations = {};
        }
        associations[filter.dataset.userAssignment] = filter.value;
        localStorage.setItem(PHARMACY_ASSIGNMENT_STORAGE_KEY, JSON.stringify(associations));

        try {
            const accounts = JSON.parse(localStorage.getItem('medcontrol-users') || '[]');
            const account = accounts.find(item => item.email === filter.dataset.userAssignment);
            if (account) {
                account.institutionId = filter.value;
                localStorage.setItem('medcontrol-users', JSON.stringify(accounts));
            }
        } catch (error) {
            console.warn('No se pudo actualizar la asociación del usuario.', error);
        }
        updateView('Instituciones');
        return;
    }

    if (filter.id === 'medicine-filter') {
        const card = filter.closest('.card');
        card?.querySelectorAll('.medicine-row').forEach(row => {
            const medicine = medicines.find(item => item.id === row.dataset.medicineId);
            row.hidden = filter.value !== 'Todos' && (!medicine || getMedicineStatus(medicine) !== filter.value);
        });
        return;
    }

    if (filter.id !== 'filter') return;

    const card = filter.closest('.card');
    const treatmentList = card?.querySelector('.treatment-list');
    if (!card || !treatmentList) return;

    const pendingOnly = filter.value === 'Pendiente';
    const treatments = treatmentList.querySelectorAll('.treatment');
    treatments.forEach(treatment => {
        const status = treatment.querySelector('.status')?.textContent.trim();
        treatment.hidden = pendingOnly && status !== 'Pendiente';
    });

    const cardTitle = card.querySelector('h2');
    if (cardTitle) {
        cardTitle.textContent = filter.value === 'Todos los tratamientos'
            ? 'Mis tratamientos'
            : filter.value;
    }
}

function handleInstitutionSubmit(event) {
    const institutionForm = event.target.matches('[data-institution-form]')
        ? event.target
        : null;
    const lotForm = event.target.matches('[data-lot-form]')
        ? event.target
        : null;
    const allergyForm = event.target.matches('[data-allergy-form]')
        ? event.target
        : null;
    if (!institutionForm && !lotForm && !allergyForm) return;

    event.preventDefault();
    const data = new FormData(event.target);

    if (institutionForm) {
        if (currentRole === 'administrador' && window.medControlAdminData) {
            window.MedControlInstituciones.guardar(institutionForm);
            return;
        }
        const institutionId = institutionForm.dataset.institutionForm;
        const institutionData = {
            id: institutionId || `institution-${Date.now()}`,
            name: data.get('name').trim(),
            type: data.get('type'),
            address: data.get('address').trim(),
            phone: data.get('phone').trim(),
            email: data.get('email').trim(),
            active: data.get('active') === 'true'
        };
        if (institutionId) {
            institutions = institutions.map(item => item.id === institutionId ? institutionData : item);
        } else {
            institutions.push(institutionData);
        }
        saveInstitutions();
        DOM.header.utilityPanel.hidden = true;
        updateView('Instituciones');
    }

    if (lotForm) {
        if (window.MedControlLotes?.esFarmaciaReal()) {
            window.MedControlLotes.guardar(lotForm);
            return;
        }
        const institutionId = lotForm.dataset.institutionId;
        if (!institutionId) return;
        const lotId = lotForm.dataset.lotForm;
        const lotData = {
            id: lotId || `lot-${Date.now()}`,
            institutionId,
            medicine: data.get('medicine').trim(),
            lot: data.get('lot').trim(),
            stock: Number(data.get('stock')),
            expiry: data.get('expiry')
        };
        if (lotId) {
            inventoryLots = inventoryLots.map(item => item.id === lotId ? lotData : item);
        } else {
            inventoryLots.push(lotData);
        }
        saveLots();
        DOM.header.utilityPanel.hidden = true;
        updateView('Inventario farmacia');
    }

    if (allergyForm) {
        const allergyData = {
            id: `allergy-${Date.now()}`,
            email: currentUserEmail,
            name: data.get('name').trim(),
            type: data.get('type'),
            severity: data.get('severity'),
            reaction: data.get('reaction').trim(),
            notes: data.get('notes').trim(),
            active: true
        };
        patientAllergies.push(allergyData);
        saveAllergies();
        DOM.header.utilityPanel.hidden = true;
        updateView('Alergias');
    }
}

function setupSpecialButtons() {
    if (!actionHandlersBound) {
        setupMedicineTooltips();
        document.addEventListener('click', handleActionButtonClick);
        document.addEventListener('change', handleTreatmentFilterChange);
        document.addEventListener('submit', handleInstitutionSubmit);
        actionHandlersBound = true;
    }
}

/**
 * Inicializa la aplicación
*/
function initializeApp() {
    updateTodayDate();
    setupLogin();
    setupNavigation();
    setupUtilityPanel();
    setupSpecialButtons();
}

if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initializeApp);
} else {
    initializeApp();
}
