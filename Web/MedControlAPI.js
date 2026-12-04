const MedControlAPI = (() => {
    const API_BASE_URL = 'http://localhost:8080';

    const TOKEN_KEY = 'medcontrol-token';
    const ROLE_KEY = 'medcontrol-role';
    const EMAIL_KEY = 'medcontrol-email';

    const DEMO_EMAILS = [
        'usuario@medcontrol.demo',
        'admin@medcontrol.demo',
        'farmaciaa@medcontrol.demo',
        'farmaciab@medcontrol.demo'
    ];

    async function request(endpoint, options = {}) {
        const response = await fetch(`${API_BASE_URL}${endpoint}`, {
            ...options,
            headers: {
                'Content-Type': 'application/json',
                ...(options.headers || {})
            }
        });

        const text = await response.text();
        let data = null;

        try {
            data = text ? JSON.parse(text) : null;
        } catch {
            data = text;
        }

        if (!response.ok) {
            const message = typeof data === 'string'
                ? data
                : data?.message || data?.error || `Error HTTP ${response.status}`;

            const error = new Error(message);
            error.status = response.status;
            throw error;
        }

        return data;
    }

    function showError(id, message) {
        const element = document.getElementById(id);
        if (!element) return;

        element.textContent = message;
        element.hidden = false;
    }

    function hideError(id) {
        const element = document.getElementById(id);
        if (!element) return;

        element.textContent = '';
        element.hidden = true;
    }

    function saveSession(token, role, email) {
        localStorage.setItem(TOKEN_KEY, token);
        localStorage.setItem(ROLE_KEY, role);
        localStorage.setItem(EMAIL_KEY, email);
    }

    function clearSession() {
        window.medControlAdminData = null;
        institutions = loadStoredArray(INSTITUTION_STORAGE_KEY, defaultInstitutions);
        inventoryLots = loadStoredArray(LOT_STORAGE_KEY, defaultLots);
        pharmacyInstitutionId = null;
        selectedInventoryInstitutionId = null;
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(ROLE_KEY);
        localStorage.removeItem(EMAIL_KEY);
    }

    function formatPhone(value) {
        let digits = value.replace(/\D/g, '');

        if (digits.startsWith('56') && digits.length === 11) {
            digits = digits.slice(2);
        }

        if (digits.length !== 9 || !digits.startsWith('9')) {
            return null;
        }

        return `${digits[0]} ${digits.slice(1, 5)} ${digits.slice(5)}`;
    }

    function formatRut(value) {
        const cleaned = value.replace(/[^0-9kK]/g, '').toUpperCase();

        if (cleaned.length < 2) return null;

        const body = cleaned.slice(0, -1);
        const verifier = cleaned.slice(-1);

        if (!/^\d{7,8}$/.test(body) || !/^[0-9K]$/.test(verifier)) {
            return null;
        }

        const groupedBody = body.replace(/\B(?=(\d{3})+(?!\d))/g, '.');

        return `${groupedBody}-${verifier}`;
    }

    function getAllergies() {
        const choice = document.querySelector(
            '#register-form input[name="allergies-known"]:checked'
        );

        if (!choice) {
            throw new Error('Indica si tienes alergias conocidas.');
        }

        if (choice.value === 'no') {
            return 'Ninguna';
        }

        const names = Array.from(
            document.querySelectorAll('#register-allergy-list [name="allergy-name"]')
        );

        const types = Array.from(
            document.querySelectorAll('#register-allergy-list [name="allergy-type"]')
        );

        const severities = Array.from(
            document.querySelectorAll('#register-allergy-list [name="allergy-severity"]')
        );

        const reactions = Array.from(
            document.querySelectorAll('#register-allergy-list [name="allergy-reaction"]')
        );

        if (names.length === 0) {
            throw new Error(
                'Agrega al menos una alergia o indica que no conoces alergias.'
            );
        }

        return names.map((field, index) => {
            const name = field.value.trim();
            const type = types[index]?.value || 'No especificado';
            const severity = severities[index]?.value || 'No especificada';
            const reaction = reactions[index]?.value.trim() || '';

            if (!name) {
                throw new Error(
                    `Debes ingresar el nombre de la alergia ${index + 1}.`
                );
            }

            return [
                `Alérgeno: ${name}`,
                `Tipo: ${type}`,
                `Severidad: ${severity}`,
                reaction ? `Reacción: ${reaction}` : null
            ].filter(Boolean).join(' | ');
        }).join('\n');
    }

    async function getPatientProfile(token) {
        return request('/api/pacientes/me', {
            method: 'GET',
            headers: {
                Authorization: `Bearer ${token}`
            }
        });
    }

    async function createPatientProfile(token, phone, allergies) {
        return request('/api/pacientes', {
            method: 'POST',
            headers: {
                Authorization: `Bearer ${token}`
            },
            body: JSON.stringify({
                telefono: phone,
                alergias: allergies
            })
        });
    }

    function updatePatientGreeting(name) {
        if (!name || typeof name !== 'string') return;

        const firstName = name.trim().split(/\s+/)[0];

        if (!firstName) return;

        if (
            typeof VIEW_TITLES !== 'undefined' &&
            VIEW_TITLES['Resumen']
        ) {
            VIEW_TITLES['Resumen'][0] = `Buenos días, ${firstName}.`;
        }
    }

    function openApplication(role, name, email, institucionId = null) {
        if (typeof window.showApplication !== 'function') {
            throw new Error('No se pudo abrir la aplicación MedControl.');
        }

        const frontendRole = {
            PACIENTE: 'usuario',
            FARMACIA: 'farmacia',
            ADMIN: 'administrador'
        }[role];

        if (!frontendRole) {
            throw new Error(`El rol ${role} no está reconocido.`);
        }

        if (role === 'PACIENTE') {
            updatePatientGreeting(name);
        }

        window.showApplication(frontendRole, name, institucionId, email);
    }


    window.MedControlLotes = {

        esFarmaciaReal() {
            return localStorage.getItem(ROLE_KEY) === 'FARMACIA' &&
                Boolean(localStorage.getItem(TOKEN_KEY));
        },

        async refrescar(token) {
            const lotes = await request('/api/lotes', {
                method: 'GET',
                headers: { Authorization: `Bearer ${token}` }
            });

            if (localStorage.getItem(TOKEN_KEY) !== token) return false;

            if (!Array.isArray(lotes) ||
                lotes.some(lote =>
                    Number(lote.institucionId) !== Number(pharmacyInstitutionId))) {
                throw new Error('Inventario institucional incorrecto. Inicia sesion nuevamente.');
            }

            inventoryLots = lotes.map(lote => ({
                id: String(lote.id),
                institutionId: Number(lote.institucionId),
                medicine: lote.medicamentoNombre,
                medicamentoId: lote.medicamentoId,
                lot: lote.codigoLote,
                stock: lote.cantidadDisponible,
                expiry: lote.fechaVencimiento,
                fechaIngreso: lote.fechaIngreso,
                estado: lote.estado
            }));

            return true;
        },

        async abrir(lot, panel, button) {
            const token = localStorage.getItem(TOKEN_KEY);

            if (!this.esFarmaciaReal() || button.disabled) return;

            button.disabled = true;

            try {
                const catalogo = await request('/api/medicamentos', {
                    method: 'GET',
                    headers: { Authorization: `Bearer ${token}` }
                });

                if (localStorage.getItem(TOKEN_KEY) !== token) return;

                if (!Array.isArray(catalogo)) {
                    throw new Error('Catalogo no valido.');
                }

                const activos = catalogo.filter(item =>
                    String(item.estado).toUpperCase() === 'ACTIVO'
                );

                panel.dataset.type = 'lots';
                panel.innerHTML = renderLotForm(lot);

                const form = panel.querySelector('[data-lot-form]');
                const campo = form.querySelector('[name="medicine"]');

                const selector = document.createElement('select');
                selector.name = 'medicamentoId';
                selector.required = true;

                selector.add(new Option('Seleccionar medicamento', ''));

                activos.forEach(item => {
                    selector.add(new Option(item.nombre, String(item.id)));
                });

                selector.value = lot ? String(lot.medicamentoId) : '';
                campo.replaceWith(selector);

                const ahora = new Date();
                const hoy = [
                    ahora.getFullYear(),
                    String(ahora.getMonth() + 1).padStart(2, '0'),
                    String(ahora.getDate()).padStart(2, '0')
                ].join('-');

                const guardar = form.querySelector('[type="submit"]');

                guardar.insertAdjacentHTML('beforebegin', `
                    <label>Fecha de ingreso
                        <input name="fechaIngreso" type="date" required>
                    </label>
                    <label>Estado
                        <select name="estado">
                            <option value="DISPONIBLE">Disponible</option>
                            <option value="AGOTADO">Agotado</option>
                            <option value="VENCIDO">Vencido</option>
                            <option value="INACTIVO">Inactivo</option>
                        </select>
                    </label>
                    <button type="button" class="link" data-cancel-lot>Cancelar</button>
                `);

                form.elements.fechaIngreso.value = lot?.fechaIngreso || hoy;
                form.elements.estado.value = lot?.estado || 'DISPONIBLE';

                form.querySelector('[data-cancel-lot]').onclick = () => {
                    panel.hidden = true;
                };

                panel.hidden = false;

            } catch (error) {
                window.alert('No se pudo cargar el catalogo: ' + error.message);
            } finally {
                button.disabled = false;
            }
        },

        async guardar(form) {
            if (!this.esFarmaciaReal()) return;

            const token = localStorage.getItem(TOKEN_KEY);
            const data = new FormData(form);
            const id = form.dataset.lotForm;
            const button = form.querySelector('[type="submit"]');

            if (button.disabled) return;

            const datos = {
                medicamentoId: Number(data.get('medicamentoId')),
                codigoLote: String(data.get('lot') || '').trim(),
                cantidadDisponible: Number(data.get('stock')),
                fechaIngreso: data.get('fechaIngreso'),
                fechaVencimiento: data.get('expiry'),
                estado: data.get('estado')
            };

            if (!Number.isSafeInteger(datos.medicamentoId) ||
                datos.medicamentoId <= 0 ||
                !datos.codigoLote ||
                !Number.isInteger(datos.cantidadDisponible) ||
                datos.cantidadDisponible < 0 ||
                datos.cantidadDisponible > 2147483647 ||
                !datos.fechaIngreso ||
                !datos.fechaVencimiento ||
                datos.fechaVencimiento < datos.fechaIngreso) {

                window.alert('Revisa el medicamento, stock y fechas del lote.');
                return;
            }

            if (id && !/^[1-9]\d*$/.test(id)) return;

            button.disabled = true;
            let guardado = false;

            try {
                await request(id ? `/api/lotes/${id}` : '/api/lotes', {
                    method: id ? 'PUT' : 'POST',
                    headers: { Authorization: `Bearer ${token}` },
                    body: JSON.stringify(datos)
                });

                guardado = true;

                if (localStorage.getItem(TOKEN_KEY) !== token) return;

                if (!await this.refrescar(token)) return;

                document.querySelector('#utility-panel').hidden = true;
                window.updateView('Inventario farmacia');

                window.alert(id
                    ? 'Lote actualizado correctamente.'
                    : 'Lote registrado correctamente.');

            } catch (error) {
                window.alert(guardado
                    ? 'Lote guardado. Vuelve a iniciar sesion para actualizar el inventario.'
                    : 'No se pudo guardar el lote: ' + error.message);

                if (guardado) {
                    document.querySelector('#utility-panel').hidden = true;
                }
            } finally {
                button.disabled = false;
            }
        },

        async eliminar(lot, button) {
            if (!this.esFarmaciaReal() || button.disabled) return;

            if (!/^[1-9]\d*$/.test(String(lot.id))) return;

            if (!window.confirm(`Eliminar el lote ${lot.lot}?`)) return;

            const token = localStorage.getItem(TOKEN_KEY);
            button.disabled = true;
            let eliminado = false;

            try {
                await request(`/api/lotes/${lot.id}`, {
                    method: 'DELETE',
                    headers: { Authorization: `Bearer ${token}` }
                });

                eliminado = true;

                if (localStorage.getItem(TOKEN_KEY) !== token) return;

                if (!await this.refrescar(token)) return;

                window.updateView('Inventario farmacia');
                window.alert('Lote eliminado correctamente.');

            } catch (error) {
                window.alert(eliminado
                    ? 'Lote eliminado. Vuelve a iniciar sesion para actualizar el inventario.'
                    : 'No se pudo eliminar: ' + error.message);
            } finally {
                button.disabled = false;
            }
        }
    };


    window.MedControlAlertasFarmacia = {

        vigente(token) {
            return localStorage.getItem(TOKEN_KEY) === token &&
                localStorage.getItem(ROLE_KEY) === 'FARMACIA' &&
                currentRole === 'farmacia' &&
                currentView === 'Alertas';
        },

        escapar(valor) {
            const elemento = document.createElement('span');
            elemento.textContent = String(valor ?? '');
            return elemento.innerHTML;
        },

        fecha(valor) {
            return String(valor ?? '').replace(
                /(\d{4})-(\d{2})-(\d{2})/g,
                '$3-$2-$1'
            ).replace('T', ' ').slice(0, 16);
        },

        async cargar() {
            const token = localStorage.getItem(TOKEN_KEY);

            if (!token || !this.vigente(token)) return;

            DOM.content.stats.innerHTML = '';
            DOM.content.grid.innerHTML =
                '<section class="card"><p>Cargando alertas...</p></section>';

            try {
                const alertas = await request('/api/alertas/farmacia/me', {
                    method: 'GET',
                    headers: { Authorization: `Bearer ${token}` }
                });

                if (!this.vigente(token)) return;

                if (!Array.isArray(alertas)) {
                    throw new Error('Respuesta de alertas no válida.');
                }

                const pendientes = alertas.filter(x => !x.leida);

                const stock = pendientes.filter(x =>
                    x.tipo === 'STOCK_BAJO').length;

                const proximos = pendientes.filter(x =>
                    x.tipo === 'PROXIMO_VENCIMIENTO').length;

                const vencidos = pendientes.filter(x =>
                    x.tipo === 'LOTE_VENCIDO').length;

                DOM.content.stats.innerHTML = `
                    <div class="stat">
                        <label>Alertas pendientes</label>
                        <strong>${pendientes.length}</strong>
                    </div>
                    <div class="stat">
                        <label>Stock bajo</label>
                        <strong>${stock}</strong>
                    </div>
                    <div class="stat">
                        <label>Próximos vencimientos</label>
                        <strong>${proximos}</strong>
                    </div>
                    <div class="stat">
                        <label>Lotes vencidos</label>
                        <strong>${vencidos}</strong>
                    </div>
                `;

                const nombres = {
                    STOCK_BAJO: 'Stock bajo',
                    PROXIMO_VENCIMIENTO: 'Próximo vencimiento',
                    LOTE_VENCIDO: 'Lote vencido'
                };

                const filas = alertas.map(alerta => {
                    const mensaje = String(alerta.mensaje ?? '').replace(
                        /(\d{4})-(\d{2})-(\d{2})/g,
                        '$3-$2-$1'
                    );

                    const id = Number(alerta.id);

                    return `
                        <div class="institution-row">
                            <div>
                                <b>${this.escapar(nombres[alerta.tipo] || alerta.tipo)}</b>
                                <small>${this.escapar(mensaje)}</small>
                                <small>${this.escapar(this.fecha(alerta.fechaCreacion))}</small>
                            </div>
                            <span class="status ${!alerta.leida && alerta.tipo === 'LOTE_VENCIDO' ? 'expired' : ''}">
                                ${alerta.leida ? 'Leída' : 'Pendiente'}
                            </span>
                            ${!alerta.leida && Number.isSafeInteger(id) && id > 0
                                ? `<button class="link" data-farmacia-alerta="${id}">Marcar como leída</button>`
                                : ''}
                        </div>
                    `;
                }).join('');

                DOM.content.grid.innerHTML = `
                    <section class="card institution-card" style="grid-column:1/-1">
                        <div class="card-header">
                            <div>
                                <h2>Alertas de inventario</h2>
                                <p>Avisos de tu institución</p>
                            </div>
                            <button class="link" data-refresh-farmacia-alertas>
                                Actualizar
                            </button>
                        </div>
                        <div class="institution-list">
                            ${filas || '<p class="empty-state">No hay alertas registradas para esta institución.</p>'}
                        </div>
                    </section>
                `;

            } catch (error) {
                if (!this.vigente(token)) return;

                DOM.content.grid.innerHTML = `
                    <section class="card">
                        <p>${this.escapar(error.message)}</p>
                        <button class="link" data-refresh-farmacia-alertas>
                            Reintentar
                        </button>
                    </section>
                `;
            }
        }
    };

    document.addEventListener('click', async event => {
        const actualizar = event.target.closest('[data-refresh-farmacia-alertas]');
        const button = event.target.closest('[data-farmacia-alerta]');
        const token = localStorage.getItem(TOKEN_KEY);

        if (!window.MedControlAlertasFarmacia.vigente(token)) return;

        if (actualizar) {
            window.MedControlAlertasFarmacia.cargar();
            return;
        }

        if (!button || button.disabled) return;

        const id = button.dataset.farmaciaAlerta;

        if (!/^[1-9]\d*$/.test(id)) return;

        button.disabled = true;

        try {
            await request(`/api/alertas/farmacia/${id}/leida`, {
                method: 'PUT',
                headers: { Authorization: `Bearer ${token}` }
            });

            if (window.MedControlAlertasFarmacia.vigente(token)) {
                await window.MedControlAlertasFarmacia.cargar();
            }

        } catch (error) {
            window.alert('No se pudo actualizar la alerta: ' + error.message);
        } finally {
            button.disabled = false;
        }
    });

    async function cargarInventarioFarmacia(result) {
        if (result.rol !== 'FARMACIA') return;

        const lotes = await request('/api/lotes', {
            method: 'GET',
            headers: {
                Authorization: `Bearer ${result.token}`
            }
        });

        if (!Array.isArray(lotes)) {
            throw new Error('Respuesta de inventario no valida.');
        }

        if (result.institucionId == null) {
            throw new Error('La farmacia no tiene una institucion asociada.');
        }

        const id = Number(result.institucionId);

        if (lotes.some(lote => Number(lote.institucionId) !== id)) {
            throw new Error('El inventario contiene una institucion incorrecta.');
        }

        institutions = [{
            id: id,
            name: result.institucionNombre,
            type: 'Farmacia',
            active: true
        }];

        inventoryLots = lotes.map(lote => ({
            id: String(lote.id),
            institutionId: Number(lote.institucionId),
            medicine: lote.medicamentoNombre,
            medicamentoId: lote.medicamentoId,
            lot: lote.codigoLote,
            stock: lote.cantidadDisponible,
            expiry: lote.fechaVencimiento,
            fechaIngreso: lote.fechaIngreso,
            estado: lote.estado
        }));
    }


    document.addEventListener('click', async event => {
        const button = event.target.closest('[data-save-assignment]');
        if (!button || button.disabled) return;

        event.preventDefault();

        if (localStorage.getItem(ROLE_KEY) !== 'ADMIN') return;

        const row = button.closest('.institution-user');
        const select = row?.querySelector('[data-user-assignment]');
        const adminData = window.medControlAdminData;
        const token = localStorage.getItem(TOKEN_KEY);

        if (!select || !adminData || !token) return;

        const user = adminData.farmacias.find(
            item => item.email === select.dataset.userAssignment
        );

        if (!user) return;

        const institutionId = select.value;

        if (institutionId !== '' &&
            (!/^[1-9]\d*$/.test(institutionId) ||
             !Number.isSafeInteger(Number(institutionId)) ||
             !institutions.some(item =>
                 String(item.id) === institutionId &&
                 item.active &&
                 String(item.type).toUpperCase() === 'FARMACIA'))) {
            window.alert('Selecciona una farmacia activa y registrada.');
            return;
        }
        const institutionName =
            select.options[select.selectedIndex].textContent;

        if (institutionId === user.institutionId) return;

        if (!window.confirm(
            `¿Confirmas asignar a ${user.name} a ${institutionName}?`
        )) return;

        button.disabled = true;
        select.disabled = true;
        button.textContent = 'Guardando...';

        try {
            await request(`/api/usuarios/${user.id}/institucion`, {
                method: 'PUT',
                headers: { Authorization: `Bearer ${token}` },
                body: JSON.stringify({
                    institucionId: institutionId ? Number(institutionId) : null
                })
            });

            if (localStorage.getItem(TOKEN_KEY) !== token ||
                window.medControlAdminData !== adminData) return;

            user.institutionId = institutionId;

            if (button.isConnected) {
                window.updateView('Instituciones');
            }

            window.alert('Asignación guardada correctamente.');

        } catch (error) {
            window.alert('No se pudo guardar la asignación: ' + error.message);
        } finally {
            select.disabled = false;
            button.disabled = select.value === user.institutionId;
            button.textContent = 'Guardar asignación';
        }
    });


    window.MedControlInstituciones = {
        async guardar(form) {
            const token = localStorage.getItem(TOKEN_KEY);
            if (!token || localStorage.getItem(ROLE_KEY) !== 'ADMIN') return;

            const data = new FormData(form);
            const id = form.dataset.institutionForm;
            const anterior = institutions.find(item => item.id === id);
            const button = form.querySelector('[type="submit"]');

            if (id && (!/^[1-9]\d*$/.test(id) || !anterior)) {
                window.alert('Identificador de institucion no valido.');
                return;
            }

            if (button?.disabled) return;
            if (button) button.disabled = true;

            const headers = { Authorization: `Bearer ${token}` };

            const datos = {
                nombre: String(data.get('name') || '').trim(),
                rut: String(data.get('rut') ?? anterior?.rut ?? '').trim() || null,
                direccion: String(data.get('address') || '').trim() || null,
                telefono: String(data.get('phone') || '').trim() || null,
                email: String(data.get('email') || '').trim() || null
            };

            let guardado = false;

            try {
                await request(id ? `/api/instituciones/${id}` : '/api/instituciones', {
                    method: id ? 'PUT' : 'POST',
                    headers,
                    body: JSON.stringify(datos)
                });

                guardado = true;

                if (localStorage.getItem(TOKEN_KEY) !== token) return;

                await cargarDatosAdministrador({ rol: 'ADMIN', token });

                document.querySelector('#utility-panel').hidden = true;
                window.updateView('Instituciones');

                window.alert(id
                    ? 'Institucion actualizada correctamente.'
                    : 'Institucion creada correctamente.');

            } catch (error) {
                window.alert(guardado
                    ? 'Los datos fueron guardados. Recarga la pagina para actualizar la vista.'
                    : 'No se pudo guardar: ' + error.message);
            } finally {
                if (button) button.disabled = false;
            }
        },

        async cambiarEstado(institution, button) {
            const token = localStorage.getItem(TOKEN_KEY);
            if (!token || localStorage.getItem(ROLE_KEY) !== 'ADMIN') return;

            if (!/^[1-9]\d*$/.test(String(institution.id))) return;

            const activo = !institution.active;
            const accion = activo ? 'activar' : 'desactivar';

            if (!window.confirm(`Confirmas ${accion} ${institution.name}?`)) return;

            if (button.disabled) return;
            button.disabled = true;

            let guardado = false;

            try {
                await request(`/api/instituciones/${institution.id}/estado`, {
                    method: 'PUT',
                    headers: { Authorization: `Bearer ${token}` },
                    body: JSON.stringify({ activo })
                });

                guardado = true;

                if (localStorage.getItem(TOKEN_KEY) !== token) return;

                await cargarDatosAdministrador({ rol: 'ADMIN', token });
                window.updateView('Instituciones');

                window.alert('Estado actualizado correctamente.');

            } catch (error) {
                window.alert(guardado
                    ? 'El estado fue guardado. Recarga la pagina.'
                    : 'No se pudo actualizar: ' + error.message);
            } finally {
                button.disabled = false;
            }
        }
    };

    async function cargarDatosAdministrador(result) {
        if (result.rol !== 'ADMIN') return;

        const options = {
            method: 'GET',
            headers: {
                Authorization: `Bearer ${result.token}`
            }
        };

        const [instituciones, usuarios, lotes, tratamientos] =
            await Promise.all([
                request('/api/instituciones', options),
                request('/api/usuarios', options),
                request('/api/lotes', options),
                request('/api/tratamientos', options)
            ]);

        if (![instituciones, usuarios, lotes, tratamientos].every(Array.isArray)) {
            throw new Error('Respuesta administrativa no valida.');
        }

        institutions = instituciones.map(item => ({
            id: String(item.id),
            name: item.nombre,
            type: item.tipo,
            address: item.direccion || 'Sin direccion',
            phone: item.telefono || 'Sin telefono',
            email: item.email || 'Sin correo',
            rut: item.rut || '',
            active: item.activo === true
        }));

        inventoryLots = lotes.map(lote => ({
            id: String(lote.id),
            institutionId: String(lote.institucionId),
            medicine: lote.medicamentoNombre,
            medicamentoId: lote.medicamentoId,
            lot: lote.codigoLote,
            stock: lote.cantidadDisponible,
            expiry: lote.fechaVencimiento,
            fechaIngreso: lote.fechaIngreso,
            estado: lote.estado
        }));

        window.medControlAdminData = {
            usuarios: usuarios.length,
            usuariosActivos: usuarios.filter(u => u.activo).length,
            administradores: usuarios.filter(u =>
                u.rol === 'ADMIN' && u.activo
            ).length,
            tratamientosActivos: tratamientos.filter(t =>
                t.estado === 'ACTIVO'
            ).length,
            alertasPendientes: null,
            farmacias: usuarios.filter(u => u.rol === 'FARMACIA')
                .map(u => ({
                    id: String(u.id),
                    name: u.nombre,
                    email: u.email,
                    institutionId: u.institucion?.id != null
                        ? String(u.institucion.id)
                        : '',
                    active: u.activo === true
                }))
        };

        selectedInventoryInstitutionId = institutions[0]?.id ?? null;
    }

    async function login(email, password) {
        const result = await request('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({ email, password })
        });

        if (!result?.token || !result?.rol) {
            throw new Error(
                'El backend no devolvió un token o rol válido.'
            );
        }

        let name = result.nombre || email;

        if (result.rol === 'PACIENTE') {
            try {
                const profile = await getPatientProfile(result.token);
                name = profile?.usuario?.nombre || email;
            } catch (error) {
                if (error.status === 404) {
                    throw new Error(
                        'Tu cuenta existe, pero todavía no tiene una ficha de paciente. Completa el registro para crearla.'
                    );
                }

                throw new Error(
                    `No se pudo recuperar tu ficha de paciente: ${error.message}`
                );
            }
        }

        await cargarInventarioFarmacia(result);
        await cargarDatosAdministrador(result);
        saveSession(result.token, result.rol, email);
        openApplication(result.rol, name, email, result.institucionId ?? null);
    }

    async function register() {
        const name = document.getElementById('register-name').value.trim();
        const email = document.getElementById('register-email').value.trim().toLowerCase();
        const phone = formatPhone(
            document.getElementById('register-phone').value
        );
        const rut = formatRut(
            document.getElementById('register-rut').value
        );
        const password = document.getElementById('register-password').value;
        const passwordConfirm = document.getElementById('register-password-confirm').value;

        if (!name) throw new Error('Ingresa tu nombre completo.');
        if (!email) throw new Error('Ingresa tu correo electrónico.');
        if (!phone) throw new Error('Ingresa un teléfono celular chileno válido.');
        if (!rut) throw new Error('Ingresa un RUT válido en formato chileno.');
        if (!password) throw new Error('Ingresa una contraseña.');

        if (password !== passwordConfirm) {
            throw new Error('Las contraseñas no coinciden.');
        }

        if (DEMO_EMAILS.includes(email)) {
            throw new Error(
                'Ese correo está reservado para una cuenta de demostración.'
            );
        }

        const allergies = getAllergies();

        try {
            await request('/api/usuarios', {
                method: 'POST',
                body: JSON.stringify({
                    nombre: name,
                    email,
                    rut,
                    password
                })
            });
        } catch (error) {
            if (error.status !== 409) {
                throw new Error(
                    `No se pudo crear la cuenta: ${error.message}`
                );
            }
        }

        const session = await request('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({
                email,
                password
            })
        });

        if (!session?.token || session.rol !== 'PACIENTE') {
            throw new Error(
                'No se recibió una sesión válida de paciente.'
            );
        }

        let profile;

        try {
            profile = await getPatientProfile(session.token);
        } catch (error) {
            if (error.status !== 404) {
                throw new Error(
                    `No se pudo comprobar la ficha del paciente: ${error.message}`
                );
            }

            try {
                profile = await createPatientProfile(
                    session.token,
                    phone,
                    allergies
                );
            } catch (createError) {
                throw new Error(
                    `La cuenta está creada, pero no se pudo crear la ficha de paciente: ${createError.message}`
                );
            }
        }

        const patientName = profile?.usuario?.nombre || name;

        saveSession(session.token, session.rol, email);

        document.getElementById('register-form').reset();
        document.getElementById('register-allergy-list').replaceChildren();

        openApplication('PACIENTE', patientName, email);
    }

    function initialize() {
        const loginForm = document.getElementById('login-form');
        const registerForm = document.getElementById('register-form');

        if (!loginForm || !registerForm) return;

        document.addEventListener('submit', async event => {
            if (event.target !== loginForm) return;

            const email = document.getElementById('login-email')
                .value.trim().toLowerCase();

            if (DEMO_EMAILS.includes(email)) return;

            event.preventDefault();
            event.stopImmediatePropagation();

            hideError('login-error');

            const password = document.getElementById('login-password').value;
            const button = loginForm.querySelector('[type="submit"]');

            if (button) button.disabled = true;

            try {
                await login(email, password);
                loginForm.reset();
            } catch (error) {
                showError('login-error', error.message);
            } finally {
                if (button) button.disabled = false;
            }
        }, true);

        document.addEventListener('submit', async event => {
            if (event.target !== registerForm) return;

            event.preventDefault();
            event.stopImmediatePropagation();

            hideError('register-error');

            const button = registerForm.querySelector('[type="submit"]');

            if (button) button.disabled = true;

            try {
                await register();
            } catch (error) {
                showError('register-error', error.message);
            } finally {
                if (button) button.disabled = false;
            }
        }, true);

        document.addEventListener('click', event => {
            if (event.target.closest('#logout-button')) {
                clearSession();
            }
        }, true);
    }

    return { initialize };
})();

MedControlAPI.initialize();

// ============================================================
// INTEGRACION DE TRATAMIENTOS Y DOSIS REALES DE MEDCONTROL
// No modifica MedControl.js ni reemplaza la autenticacion.
// ============================================================

(() => {
    const API_URL = 'http://localhost:8080';
    const TOKEN_KEY = 'medcontrol-token';
    const ROLE_KEY = 'medcontrol-role';

    let tratamientosReales = [];
    let dosisReales = [];
    let alertasReales = [];
    let cargandoDatos = false;
    let errorCarga = null;
    let errorAlertas = null;

    function obtenerToken() {
        return localStorage.getItem(TOKEN_KEY);
    }

    function esPacienteBackend() {
        return localStorage.getItem(ROLE_KEY) === 'PACIENTE'
            && Boolean(obtenerToken());
    }

    async function api(endpoint, options = {}) {
        const response = await fetch(`${API_URL}${endpoint}`, {
            ...options,
            headers: {
                'Content-Type': 'application/json',
                Authorization: `Bearer ${obtenerToken()}`,
                ...(options.headers || {})
            }
        });

        const contenido = await response.text();
        let resultado = null;

        try {
            resultado = contenido ? JSON.parse(contenido) : null;
        } catch {
            resultado = contenido;
        }

        if (!response.ok) {
            const mensaje = typeof resultado === 'string'
                ? resultado
                : resultado?.message
                    || resultado?.error
                    || `Error HTTP ${response.status}`;

            const error = new Error(mensaje);
            error.status = response.status;
            throw error;
        }

        return resultado;
    }

    function escapar(valor) {
        return String(valor ?? '').replace(/[&<>"']/g, caracter => ({
            '&': '&amp;',
            '<': '&lt;',
            '>': '&gt;',
            '"': '&quot;',
            "'": '&#39;'
        })[caracter]);
    }

    function fechaLocal(valor) {
        if (!valor) return null;

        const coincidencia = String(valor).match(
            /^(\d{4})-(\d{2})-(\d{2})/
        );

        if (!coincidencia) return null;

        return new Date(
            Number(coincidencia[1]),
            Number(coincidencia[2]) - 1,
            Number(coincidencia[3])
        );
    }

    function mostrarFecha(valor) {
        const fecha = fechaLocal(valor);

        if (!fecha || Number.isNaN(fecha.getTime())) {
            return 'Fecha no disponible';
        }

        return fecha.toLocaleDateString('es-CL', {
            day: '2-digit',
            month: 'long',
            year: 'numeric'
        });
    }

    function mostrarHora(valor) {
        if (!valor) return 'Sin horario';

        return String(valor).slice(0, 5);
    }

    function obtenerDatosDosis(registro) {
        const horario = registro?.horarioDosis;
        const asociacion = horario?.tratamientoMedicamento;
        const medicamento = asociacion?.medicamento;
        const tratamiento = asociacion?.tratamiento;

        return {
            id: registro?.id,
            estado: registro?.estado || 'SIN ESTADO',
            fecha: registro?.fechaHoraProgramada,
            hora: horario?.horaProgramada,
            medicamento: medicamento?.nombre || 'Medicamento',
            concentracion: medicamento?.concentracion || '',
            dosis: asociacion?.dosis ?? '',
            unidad: (() => {
                const unidad = asociacion?.unidadDosis || '';
                const singular = Number(asociacion?.dosis) === 1;

                switch (unidad.trim().toLowerCase()) {
                    case 'comprimido':
                    case 'comprimidos':
                        return singular ? 'comprimido' : 'comprimidos';
                    case 'capsula':
                    case 'capsulas':
                    case 'cápsula':
                    case 'cápsulas':
                        return singular ? 'cápsula' : 'cápsulas';
                    case 'tableta':
                    case 'tabletas':
                        return singular ? 'tableta' : 'tabletas';
                    default:
                        return unidad;
                }
            })(),
            tratamiento: tratamiento?.nombre || 'Tratamiento'
        };
    }

    // Solo permite resolver dosis cuya fecha programada sea hoy.
    function esFechaDeHoy(fechaProgramada) {
        const fecha = String(fechaProgramada || '').slice(0, 10);
        const ahora = new Date();

        const hoy = [
            ahora.getFullYear(),
            String(ahora.getMonth() + 1).padStart(2, '0'),
            String(ahora.getDate()).padStart(2, '0')
        ].join('-');

        return /^\d{4}-\d{2}-\d{2}$/.test(fecha)
            && fecha === hoy;
    }
    async function cargarDatos() {
        if (!esPacienteBackend()) return;

        cargandoDatos = true;
        errorCarga = null;
        errorAlertas = null;

        try {
            const resultados = await Promise.allSettled([
                api('/api/tratamientos/me'),
                api('/api/dosis/me'),
                api('/api/alertas/me')
            ]);

            if (resultados[0].status === 'rejected') {
                throw resultados[0].reason;
            }

            if (resultados[1].status === 'rejected') {
                throw resultados[1].reason;
            }

            tratamientosReales = Array.isArray(resultados[0].value)
                ? resultados[0].value
                : [];

            dosisReales = Array.isArray(resultados[1].value)
                ? resultados[1].value
                : [];

            if (resultados[2].status === 'fulfilled') {
                alertasReales = Array.isArray(resultados[2].value)
                    ? resultados[2].value
                    : [];
            } else {
                alertasReales = [];
                errorAlertas = resultados[2].reason?.message
                    || 'No se pudieron consultar las alertas.';
                console.error(
                    'MedControl: no se pudieron cargar las alertas.',
                    resultados[2].reason
                );
            }

        } catch (error) {
            errorCarga = error.message;
            console.error(
                'MedControl: no se pudieron cargar los datos del paciente.',
                error
            );
        } finally {
            cargandoDatos = false;
        }
    }

    function mostrarError(mensaje) {
        return `
            <div class="mc-api-message" role="alert">
                <strong>No se pudo cargar la información.</strong>
                <p>${escapar(mensaje)}</p>
                <button type="button" class="primary"
                    data-mc-retry>
                    Reintentar
                </button>
            </div>
        `;
    }

    function mostrarVacio(titulo, descripcion) {
        return `
            <div class="mc-api-empty">
                <h3>${escapar(titulo)}</h3>
                <p>${escapar(descripcion)}</p>
            </div>
        `;
    }

    function renderizarTratamientos() {
        const stats = document.querySelector('.stats');
        const grid = document.querySelector('.grid');

        if (!stats || !grid) return;

        if (errorCarga) {
            stats.innerHTML = '';
            grid.innerHTML = mostrarError(errorCarga);
            return;
        }

        if (cargandoDatos) {
            stats.innerHTML = '';
            grid.innerHTML = '<p>Cargando tratamientos...</p>';
            return;
        }

        const activos = tratamientosReales.filter(
            item => item.estado === 'ACTIVO'
        );

        stats.innerHTML = `
            <div class="stat-card">
                <span>Tratamientos registrados</span>
                <strong>${tratamientosReales.length}</strong>
            </div>
            <div class="stat-card">
                <span>Tratamientos activos</span>
                <strong>${activos.length}</strong>
            </div>
        `;

        if (tratamientosReales.length === 0) {
            grid.innerHTML = mostrarVacio(
                'Todavía no tienes tratamientos registrados',
                'Cuando tengas un tratamiento asociado a tu cuenta, aparecerá aquí.'
            );
            return;
        }

        grid.innerHTML = tratamientosReales.map(tratamiento => {
            const estado = String(tratamiento.estado || 'SIN ESTADO')
                .toUpperCase();

            const clasesEstado = {
                'ACTIVO': 'active',
                'FINALIZADO': 'finished',
                'INACTIVO': 'inactive',
                'SUSPENDIDO': 'suspended'
            };

            const claseEstado = clasesEstado[estado] || 'neutral';

            const fechaInicio = tratamiento.fechaInicio
                ? mostrarFecha(tratamiento.fechaInicio)
                : 'No definida';

            const fechaFin = tratamiento.fechaFin
                ? mostrarFecha(tratamiento.fechaFin)
                : 'Sin fecha definida';

            let vigencia = estado === 'ACTIVO' && !tratamiento.fechaFin
                ? 'Tratamiento activo, sin fecha de término establecida.'
                : 'No hay información suficiente para determinar la vigencia.';

            const coincidencia = String(tratamiento.fechaFin || '')
                .slice(0, 10)
                .match(/^(\d{4})-(\d{2})-(\d{2})$/);

            if (estado === 'ACTIVO' && coincidencia) {
                const fechaFinalUTC = Date.UTC(
                    Number(coincidencia[1]),
                    Number(coincidencia[2]) - 1,
                    Number(coincidencia[3])
                );

                const ahora = new Date();

                const hoyUTC = Date.UTC(
                    ahora.getFullYear(),
                    ahora.getMonth(),
                    ahora.getDate()
                );

                const diasRestantes = Math.round(
                    (fechaFinalUTC - hoyUTC) / 86400000
                );

                if (diasRestantes > 0) {
                    vigencia = `Quedan ${diasRestantes} días de vigencia`;
                } else if (diasRestantes === 0) {
                    vigencia = 'El término está programado para hoy';
                } else {
                    vigencia = 'La fecha de término ya pasó';
                }
            }

            const indicaciones = String(
                tratamiento.indicaciones || ''
            ).trim();

            return `
                <article class="mc-api-card mc-treatment-card">

                    <div class="mc-treatment-header">
                        <div class="mc-treatment-heading">
                            <span class="mc-treatment-overline">
                                TRATAMIENTO
                            </span>
                            <h3>${escapar(tratamiento.nombre || 'Sin nombre')}</h3>
                        </div>

                        <span class="mc-treatment-status ${claseEstado}">
                            ${escapar(estado)}
                        </span>
                    </div>

                    <div class="mc-treatment-dates">
                        <div class="mc-treatment-date">
                            <span>Fecha de inicio</span>
                            <strong>${escapar(fechaInicio)}</strong>
                        </div>

                        <div class="mc-treatment-date">
                            <span>Fecha de término</span>
                            <strong>${escapar(fechaFin)}</strong>
                        </div>
                    </div>

                    <div class="mc-treatment-validity">
                        <span class="mc-treatment-validity-label">
                            <span class="mc-treatment-dot"></span>
                            Vigencia del tratamiento
                        </span>
                        <strong>${escapar(vigencia)}</strong>
                    </div>

                    <div class="mc-treatment-indications">
                        <span>Indicaciones médicas</span>
                        <p>${escapar(
                            indicaciones || 'No se han registrado indicaciones para este tratamiento.'
                        )}</p>
                    </div>

                </article>
            `;
        }).join('');
    }
    function renderizarDosis() {
        const stats = document.querySelector('.stats');
        const grid = document.querySelector('.grid');

        if (!stats || !grid) return;

        if (errorCarga) {
            stats.innerHTML = '';
            grid.innerHTML = mostrarError(errorCarga);
            return;
        }

        if (cargandoDatos) {
            stats.innerHTML = '';
            grid.innerHTML = '<p>Cargando dosis...</p>';
            return;
        }

        const dosis = dosisReales.map(obtenerDatosDosis)
            .filter(item => item.estado !== 'CANCELADA');

        const pendientes = dosis.filter(
            item => item.estado === 'PENDIENTE'
        );

        const tomadas = dosis.filter(
            item => item.estado === 'TOMADA'
        );

        const omitidas = dosis.filter(
            item => item.estado === 'OMITIDA'
        );

        stats.innerHTML = `
            <div class="stat-card">
                <span>Dosis registradas</span>
                <strong>${dosis.length}</strong>
            </div>
            <div class="stat-card">
                <span>Pendientes</span>
                <strong>${pendientes.length}</strong>
            </div>
            <div class="stat-card">
                <span>Tomadas</span>
                <strong>${tomadas.length}</strong>
            </div>
            <div class="stat-card">
                <span>Omitidas</span>
                <strong>${omitidas.length}</strong>
            </div>
        `;

        if (dosis.length === 0) {
            grid.innerHTML = mostrarVacio(
                'Todavía no tienes dosis registradas',
                'Tus dosis programadas aparecerán aquí cuando tengas horarios asociados a tus tratamientos.'
            );
            return;
        }

        const filtroActual =
            document.querySelector('[data-mc-dose-filter]')?.value || 'TODAS';

        // Orden cronológico: primero las dosis más próximas.
        const dosisOrdenadas = [...dosis].sort((a, b) =>
            String(a.fecha || '').localeCompare(String(b.fecha || ''))
        );

        const dosisFiltradas = filtroActual === 'TODAS'
            ? dosisOrdenadas
            : dosisOrdenadas.filter(
                item => item.estado === filtroActual
            );

        grid.innerHTML = `
            <section class="mc-api-dose-list">
                <div class="mc-api-dose-header">
                    <h3>Historial de dosis</h3>

                    <label class="mc-api-dose-filter">
                        <span>Filtrar por estado</span>
                        <select
                            class="field"
                            data-mc-dose-filter
                            aria-label="Filtrar dosis por estado">
                            <option value="TODAS"
                                ${filtroActual === 'TODAS' ? 'selected' : ''}>
                                Todas las dosis
                            </option>
                            <option value="PENDIENTE"
                                ${filtroActual === 'PENDIENTE' ? 'selected' : ''}>
                                Pendientes
                            </option>
                            <option value="TOMADA"
                                ${filtroActual === 'TOMADA' ? 'selected' : ''}>
                                Tomadas
                            </option>
                            <option value="OMITIDA"
                                ${filtroActual === 'OMITIDA' ? 'selected' : ''}>
                                Omitidas
                            </option>
                        </select>
                    </label>
                </div>

                ${dosisFiltradas.length === 0 ? `
                    <div class="mc-api-empty">
                        <strong>No hay dosis en esta categoría</strong>
                        <p>No se encontraron registros con el estado seleccionado.</p>
                    </div>
                ` : dosisFiltradas.map(item => {
                    const puedeResolver = item.estado === 'PENDIENTE' && esFechaDeHoy(item.fecha);

                    const estadoClase = {
                        PENDIENTE: 'pending',
                        TOMADA: 'taken',
                        OMITIDA: 'omitted'
                    }[item.estado] || 'unknown';

                    const estadoTexto = {
                        PENDIENTE: 'Pendiente',
                        TOMADA: 'Tomada',
                        OMITIDA: 'Omitida'
                    }[item.estado] || item.estado;

                    return `
                        <article class="mc-api-card mc-dose-professional">
                            <div class="mc-dose-card-heading">
                                <div class="mc-dose-title">
                                    <span class="mc-dose-eyebrow">MEDICAMENTO</span>
                                    <h4>${escapar(item.medicamento)}</h4>
                                    <span class="mc-dose-concentration">
                                        ${escapar(item.concentracion || 'Concentración no especificada')}
                                    </span>
                                </div>

                                <span class="mc-dose-status ${estadoClase}">
                                    ${escapar(estadoTexto)}
                                </span>
                            </div>

                            <div class="mc-dose-details">
                                <div class="mc-dose-detail">
                                    <span>Dosis</span>
                                    <strong>
                                        ${escapar(item.dosis)} ${escapar(item.unidad)}
                                    </strong>
                                </div>

                                <div class="mc-dose-detail">
                                    <span>Horario</span>
                                    <strong>${escapar(mostrarHora(item.hora))}</strong>
                                </div>

                                <div class="mc-dose-detail">
                                    <span>Fecha programada</span>
                                    <strong>${escapar(mostrarFecha(item.fecha))}</strong>
                                </div>

                                <div class="mc-dose-detail">
                                    <span>Tratamiento</span>
                                    <strong>${escapar(item.tratamiento)}</strong>
                                </div>
                            </div>

                            ${puedeResolver ? `
                                <div class="mc-api-actions mc-dose-professional-actions">
                                    <button type="button"
                                        class="primary"
                                        data-mc-dose-action="tomar"
                                        data-mc-dose-id="${Number(item.id)}">
                                        Marcar como tomada
                                    </button>

                                    <button type="button"
                                        class="link"
                                        data-mc-dose-action="omitir"
                                        data-mc-dose-id="${Number(item.id)}">
                                        Omitir dosis
                                    </button>
                                </div>
                            ` : ''}
                        </article>
                    `;                }).join('')}
            </section>
        `;
    }
    function renderizarResumen() {
        const stats = document.querySelector('.stats');
        const grid = document.querySelector('.grid');

        if (!stats || !grid) return;

        if (errorCarga) {
            stats.innerHTML = '';
            grid.innerHTML = mostrarError(errorCarga);
            return;
        }

        if (cargandoDatos) {
            stats.innerHTML = '';
            grid.innerHTML = '<p>Cargando tu información...</p>';
            return;
        }

        const ahora = new Date();
        const hoy = [
            ahora.getFullYear(),
            String(ahora.getMonth() + 1).padStart(2, '0'),
            String(ahora.getDate()).padStart(2, '0')
        ].join('-');

        const dosis = dosisReales.map(obtenerDatosDosis)
            .filter(item => item.estado !== 'CANCELADA');

        const dosisHoy = dosis.filter(item =>
            String(item.fecha || '').slice(0, 10) === hoy
        );

        const activas = tratamientosReales.filter(item =>
            item.estado === 'ACTIVO'
        );

        const alertasPendientes = alertasReales.filter(item =>
            item.leida === false
        );

        const dosisResueltas = dosis.filter(item => {
            const fecha = String(item.fecha || '').slice(0, 10);

            return fecha <= hoy
                && (item.estado === 'TOMADA' || item.estado === 'OMITIDA');
        });

        const tomadas = dosisResueltas.filter(item =>
            item.estado === 'TOMADA'
        ).length;

        const adherencia = dosisResueltas.length > 0
            ? Math.round((tomadas / dosisResueltas.length) * 100)
            : null;

        stats.innerHTML = `
            <div class="stat-card">
                <span>Tratamientos activos</span>
                <strong>${activas.length}</strong>
            </div>

            <div class="stat-card">
                <span>Dosis programadas hoy</span>
                <strong>${dosisHoy.length}</strong>
            </div>

            <div class="stat-card">
                <span>Alertas pendientes</span>
                <strong>${alertasPendientes.length}</strong>
            </div>

            <div class="stat-card">
                <span>Adherencia registrada</span>
                <strong>${adherencia === null ? '—' : `${adherencia}%`}</strong>
            </div>
        `;


        // Grafico de adherencia basado en dosis resueltas de los ultimos 30 dias.
        const fechaInicioGrafico = new Date(
            ahora.getFullYear(),
            ahora.getMonth(),
            ahora.getDate() - 29
        );

        const fechaInicioTexto = [
            fechaInicioGrafico.getFullYear(),
            String(fechaInicioGrafico.getMonth() + 1).padStart(2, '0'),
            String(fechaInicioGrafico.getDate()).padStart(2, '0')
        ].join('-');

        const datosDiarios = new Map();

        dosisResueltas.forEach(item => {
            const fecha = String(item.fecha || '').slice(0, 10);

            if (fecha < fechaInicioTexto || fecha > hoy) return;

            if (!datosDiarios.has(fecha)) {
                datosDiarios.set(fecha, { tomadas: 0, total: 0 });
            }

            const dato = datosDiarios.get(fecha);
            dato.total++;

            if (item.estado === 'TOMADA') {
                dato.tomadas++;
            }
        });

        // Adherencia global de las dosis resueltas en los últimos 30 días.
        const totalesGrafico = Array.from(datosDiarios.values()).reduce(
            (acumulado, dato) => ({
                tomadas: acumulado.tomadas + dato.tomadas,
                total: acumulado.total + dato.total
            }),
            { tomadas: 0, total: 0 }
        );

        const adherenciaGrafico = totalesGrafico.total > 0
            ? Math.round((totalesGrafico.tomadas / totalesGrafico.total) * 100)
            : null;

        const diasGrafico = Array.from({ length: 30 }, (_, indice) => {
            const fecha = new Date(
                fechaInicioGrafico.getFullYear(),
                fechaInicioGrafico.getMonth(),
                fechaInicioGrafico.getDate() + indice
            );

            const clave = [
                fecha.getFullYear(),
                String(fecha.getMonth() + 1).padStart(2, '0'),
                String(fecha.getDate()).padStart(2, '0')
            ].join('-');

            const dato = datosDiarios.get(clave);

            return {
                etiqueta: fecha.toLocaleDateString('es-CL', {
                    day: '2-digit',
                    month: '2-digit'
                }),
                tomadas: dato?.tomadas || 0,
                total: dato?.total || 0,
                porcentaje: dato
                    ? Math.round((dato.tomadas / dato.total) * 100)
                    : null
            };
        });

        const lineasGrafico = [35, 102.5, 170].map((y, indice) => {
            const porcentaje = 100 - (indice * 50);

            return `
                <line
                    x1="35" y1="${y}" x2="875" y2="${y}"
                    stroke="#E7EEF6" stroke-width="1"
                    stroke-dasharray="4 5"
                />
                <text
                    x="25" y="${y + 4}"
                    text-anchor="end"
                    fill="#71869B" font-size="12"
                >${porcentaje}%</text>
            `;
        }).join('');

        const barrasGrafico = diasGrafico.map((dia, indice) => {
            if (dia.porcentaje === null) return '';

            const x = 39 + indice * 28;
            const altura = dia.porcentaje * 1.35;
            const y = 170 - altura;
            const color = dia.porcentaje >= 80 ? '#08AFAE' : '#E99A35';

            return `
                <rect
                    x="${x}" y="${y}"
                    width="15" height="${Math.max(altura, 2)}"
                    rx="4" fill="${color}"
                >
                    <title>${dia.etiqueta}: ${dia.porcentaje}% (${dia.tomadas}/${dia.total})</title>
                </rect>
            `;
        }).join('');

        const etiquetasGrafico = [0, 7, 14, 21, 29].map(indice => {
            const dia = diasGrafico[indice];
            const x = 46 + indice * 28;

            return `
                <text
                    x="${x}" y="198"
                    text-anchor="middle"
                    fill="#71869B" font-size="12"
                >${dia.etiqueta}</text>
            `;
        }).join('');

        const contenidoGrafico = `
            <section class="adherence-chart">
                <div class="adherence-chart-header">
                    <div>
                        <h3>Adherencia de los últimos 30 días</h3>
                        <p>Porcentaje diario de dosis tomadas sobre dosis resueltas</p>
                    </div>
                    <strong>${adherenciaGrafico === null ? '—' : `${adherenciaGrafico}%`}</strong>
                </div>

                ${datosDiarios.size > 0 ? `
                    <svg
                        viewBox="0 0 900 215"
                        role="img"
                        aria-label="Gráfico diario de adherencia de los últimos 30 días"
                    >
                        ${lineasGrafico}
                        <line
                            x1="35" y1="170" x2="875" y2="170"
                            stroke="#C9D9E9" stroke-width="1"
                        />
                        ${barrasGrafico}
                        ${etiquetasGrafico}
                    </svg>
                    <p class="adherence-chart-note">
                        Los días sin dosis resueltas no se contabilizan como incumplimiento.
                    </p>
                ` : `
                    <p class="adherence-chart-empty">
                        Todavía no hay dosis resueltas para mostrar en este período.
                    </p>
                `}
            </section>
        `;

        // Interpretar LocalDateTime como hora local, sin conversión UTC.
        const obtenerInstanteProgramado = item => {
            const coincidencia = String(item.fecha || '').match(
                /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?/
            );

            if (!coincidencia) return null;

            return new Date(
                Number(coincidencia[1]),
                Number(coincidencia[2]) - 1,
                Number(coincidencia[3]),
                Number(coincidencia[4]),
                Number(coincidencia[5]),
                Number(coincidencia[6] || 0)
            ).getTime();
        };

        // Incluir todas las dosis pendientes y clasificarlas.
        const dosisPendientes = dosis
            .filter(item => item.estado === 'PENDIENTE')
            .map(item => {
                const instante = obtenerInstanteProgramado(item);

                return {
                    ...item,
                    instanteProgramado: instante,
                    atrasada: instante !== null && instante < ahora.getTime()
                };
            })
            .sort((a, b) => {
                // Primero las atrasadas.
                if (a.atrasada !== b.atrasada) {
                    return a.atrasada ? -1 : 1;
                }

                // Entre las atrasadas, primero la más recientemente vencida.
                if (a.atrasada && b.atrasada) {
                    return b.instanteProgramado - a.instanteProgramado;
                }

                // Entre las futuras, primero la más próxima.
                if (a.instanteProgramado === null) return 1;
                if (b.instanteProgramado === null) return -1;

                return a.instanteProgramado - b.instanteProgramado;
            })
            .slice(0, 3);

        const contenidoDosis = dosisPendientes.length
            ? dosisPendientes.map(item => {
                const estadoVisual = item.atrasada
                    ? '<span style="color: #B42318; font-weight: 700;">Atrasada</span>'
                    : '<span style="color: #0866E8; font-weight: 700;">Pendiente</span>';

                return `
                    <article class="mc-api-card">
                        <h4>${escapar(item.medicamento)}</h4>
                        <p><strong>Tratamiento:</strong> ${escapar(item.tratamiento)}</p>
                        <p><strong>Fecha:</strong> ${escapar(mostrarFecha(item.fecha))}</p>
                        <p><strong>Hora:</strong> ${escapar(mostrarHora(item.hora))}</p>
                        <p><strong>Estado:</strong> ${estadoVisual}</p>
                    </article>
                `;
            }).join('')
            : mostrarVacio(
                'No tienes dosis pendientes',
                'Cuando tengas dosis programadas pendientes, aparecerán aquí.'
            );

        const contenidoAlertas = errorAlertas
            ? `<p class="mc-api-message">${escapar(errorAlertas)}</p>`
            : alertasPendientes.length
                ? alertasPendientes.slice(0, 5).map(alerta => `
                    <article class="mc-api-card">
                        <h4>${escapar(alerta.tipo || 'Alerta')}</h4>
                        <p>${escapar(alerta.mensaje || 'Sin descripción')}</p>
                        <p>
                            <strong>Fecha:</strong>
                            ${escapar(mostrarFecha(alerta.fechaCreacion))}
                        </p>
                    </article>
                `).join('')
                : mostrarVacio(
                    'No tienes alertas pendientes',
                    'Cuando se genere una alerta para tu cuenta, aparecerá aquí.'
                );

        grid.innerHTML = `
            <section class="mc-api-dose-list">
                <h3>Dosis pendientes</h3>
                ${contenidoDosis}
            </section>

            <section class="mc-api-dose-list">
                <h3>Alertas pendientes</h3>
                ${contenidoAlertas}
            </section>
        `;
        grid.insertAdjacentHTML('afterbegin', contenidoGrafico);
    }
    function renderizarAlertas() {
        const stats = document.querySelector('.stats');
        const grid = document.querySelector('.grid');

        if (!stats || !grid) return;

        if (errorAlertas) {
            stats.innerHTML = '';
            grid.innerHTML = mostrarError(errorAlertas);
            return;
        }

        if (cargandoDatos) {
            stats.innerHTML = '';
            grid.innerHTML = '<p>Cargando alertas...</p>';
            return;
        }

        const noLeidas = alertasReales.filter(alerta =>
            alerta.leida === false
        );

        const dosisAtrasadas = noLeidas.filter(alerta =>
            alerta.tipo === 'DOSIS_ATRASADA'
        );

        const stockBajo = noLeidas.filter(alerta =>
            alerta.tipo === 'STOCK_BAJO'
        );

        const vencimientos = noLeidas.filter(alerta =>
            alerta.tipo === 'PROXIMO_VENCIMIENTO'
            || alerta.tipo === 'LOTE_VENCIDO'
        );

        stats.innerHTML = `
            <div class="stat">
                <label>Alertas sin leer</label>
                <strong>${noLeidas.length}</strong>
            </div>

            <div class="stat">
                <label>Dosis atrasadas</label>
                <strong>${dosisAtrasadas.length}</strong>
            </div>

            <div class="stat">
                <label>Stock bajo</label>
                <strong>${stockBajo.length}</strong>
            </div>

            <div class="stat">
                <label>Vencimientos</label>
                <strong>${vencimientos.length}</strong>
            </div>
        `;

        const contenido = alertasReales.length
            ? alertasReales.map(alerta => {
                const registro = alerta.registroDosis;
                const asociacion = registro
                    ?.horarioDosis
                    ?.tratamientoMedicamento;

                const medicamento = asociacion?.medicamento;

                const nombreMedicamento = medicamento
                    ? `${medicamento.nombre || 'Medicamento'} ${medicamento.concentracion || ''}`.trim()
                    : alerta.loteMedicamento?.medicamento?.nombre
                        || 'Sin medicamento asociado';

                const fechaProgramada = registro?.fechaHoraProgramada;
                const fechaAlerta = alerta.fechaCreacion;

                const fechaMostrar = fechaProgramada
                    ? mostrarFecha(fechaProgramada)
                    : mostrarFecha(fechaAlerta);

                const horaMostrar = fechaProgramada
                    ? mostrarHora(String(fechaProgramada).slice(11, 16))
                    : '';

                const titulo = {
                    DOSIS_ATRASADA: 'Dosis atrasada',
                    STOCK_BAJO: 'Stock bajo',
                    PROXIMO_VENCIMIENTO: 'Próximo vencimiento',
                    LOTE_VENCIDO: 'Lote vencido'
                }[alerta.tipo] || alerta.tipo || 'Alerta';

                return `
                    <article class="alert ${alerta.leida ? 'alert-resolved' : ''}">
                        <i class="dot ${alerta.leida ? 'green' : 'red'}"></i>

                        <div>
                            <b>${escapar(titulo)}</b>
                            <small>${escapar(nombreMedicamento)}</small>
                            <small>${escapar(alerta.mensaje || 'Sin descripción')}</small>
                            <small>
                                Fecha: ${escapar(fechaMostrar)}
                                ${horaMostrar ? ` · Hora: ${escapar(horaMostrar)}` : ''}
                            </small>
                            <small>${alerta.leida ? 'Leída' : 'Pendiente de lectura'}</small>
                        </div>

                        ${
                            alerta.leida
                                ? '<button class="link" disabled>✓ Leída</button>'
                                : `<button class="link" data-mc-alert-read="${Number(alerta.id)}">Marcar como leída</button>`
                        }
                    </article>
                `;
            }).join('')
            : `
                <div class="mc-api-card">
                    <h3>No tienes alertas registradas</h3>
                    <p>Cuando se genere una alerta para tu cuenta, aparecerá aquí.</p>
                </div>
            `;

        grid.innerHTML = `
            <section class="card">
                <div class="card-header">
                    <div>
                        <h2>Centro de alertas</h2>
                        <p>Avisos registrados por el sistema MedControl</p>
                    </div>
                </div>

                <div class="alert-list">
                    ${contenido}
                </div>
            </section>
        `;
    }

    async function marcarAlertaComoLeida(id, boton) {
        if (!esPacienteBackend()) return;

        if (!Number.isInteger(id) || id <= 0) return;

        boton.disabled = true;

        try {
            await api(`/api/alertas/${id}/leida`, {
                method: 'PUT'
            });

            await refrescarDatos();

        } catch (error) {
            console.error(
                'MedControl: no se pudo marcar la alerta como leída.',
                error
            );

            alert(
                `No se pudo actualizar la alerta: ${error.message}`
            );

            boton.disabled = false;
        }
    }
    function actualizarVistaReal() {
        if (!esPacienteBackend()) return;

        if (currentView === 'Resumen') {
            renderizarResumen();
        }

        if (currentView === 'Mis tratamientos') {
            renderizarTratamientos();
        }

        if (currentView === 'Dosis') {
            renderizarDosis();
        }

        if (currentView === 'Alertas') {
            renderizarAlertas();
        }
    }

    async function refrescarDatos() {
        await cargarDatos();
        actualizarVistaReal();
    }

    async function resolverDosis(id, accion, boton) {
        if (!esPacienteBackend()) return;

        if (!Number.isInteger(id) || id <= 0) return;
        if (!['tomar', 'omitir'].includes(accion)) return;

        const registro = dosisReales.find(
            item => Number(item?.id) === id
        );

        if (!registro) {
            alert('No se encontró la dosis. Actualiza la información e inténtalo nuevamente.');
            return;
        }

        const dosisActual = obtenerDatosDosis(registro);

        if (dosisActual.estado !== 'PENDIENTE') {
            alert('Esta dosis ya fue resuelta o no está pendiente.');
            await refrescarDatos();
            return;
        }

        if (!esFechaDeHoy(dosisActual.fecha)) {
            alert('Solo puedes registrar u omitir dosis correspondientes al día actual.');
            await refrescarDatos();
            return;
        }

        const botones = document.querySelectorAll(
            `[data-mc-dose-id="${id}"]`
        );

        botones.forEach(elemento => {
            elemento.disabled = true;
        });

        try {
            await api(`/api/dosis/${id}/${accion}`, {
                method: 'POST'
            });

            await refrescarDatos();

        } catch (error) {
            console.error('MedControl: error al actualizar dosis.', error);

            alert(
                `No se pudo actualizar la dosis: ${error.message}`
            );

            botones.forEach(elemento => {
                elemento.disabled = false;
            });
        }
    }

    // Conserva la navegación original y reemplaza solamente
    // el contenido de las vistas del paciente autenticado.
    const actualizarVistaOriginal = window.updateView;

    if (typeof actualizarVistaOriginal === 'function') {
        window.updateView = function(viewName) {
            actualizarVistaOriginal.apply(this, arguments);
            actualizarVistaReal();
        };
    }

    // Espera a que showApplication termine de abrir el panel.
    const abrirAplicacionOriginal = window.showApplication;

    if (typeof abrirAplicacionOriginal === 'function') {
        window.showApplication = function(role) {
            const resultado = abrirAplicacionOriginal.apply(this, arguments);

            if (role === 'usuario' && esPacienteBackend()) {
                refrescarDatos();
            }

            return resultado;
        };
    }

    // Permite filtrar el historial de dosis por estado.
    document.addEventListener('change', event => {
        if (!event.target.matches('[data-mc-dose-filter]')) {
            return;
        }

        if (!esPacienteBackend()) return;

        renderizarDosis();
    });
    // Intercepta los botones propios de esta integración.
    document.addEventListener('click', async event => {
        const botonAlerta = event.target.closest('[data-mc-alert-read]');

        if (botonAlerta) {
            event.preventDefault();
            event.stopImmediatePropagation();

            const idAlerta = Number(botonAlerta.dataset.mcAlertRead);

            await marcarAlertaComoLeida(idAlerta, botonAlerta);
            return;
        }

        const boton = event.target.closest('[data-mc-dose-action]');

        if (boton) {
            event.preventDefault();
            event.stopImmediatePropagation();

            const id = Number(boton.dataset.mcDoseId);
            const accion = boton.dataset.mcDoseAction;

            if (!['tomar', 'omitir'].includes(accion)) return;

            await resolverDosis(id, accion, boton);
            return;
        }

        if (event.target.closest('[data-mc-retry]')) {
            event.preventDefault();
            event.stopImmediatePropagation();
            await refrescarDatos();
        }
    }, true);

    // Permite refrescar los datos cuando el paciente vuelve
    // a abrir una sección después de cargar la aplicación.
    window.addEventListener('focus', () => {
        if (
            esPacienteBackend()
            && document.querySelector('#app:not([hidden])')
        ) {
            refrescarDatos();
        }
    });

    // Exposición limitada para diagnóstico desde la consola.
    window.MedControlDatos = {
        refrescar: refrescarDatos,
        obtenerTratamientos: () => tratamientosReales,
        obtenerDosis: () => dosisReales,
        obtenerAlertas: () => alertasReales
    };

})();
