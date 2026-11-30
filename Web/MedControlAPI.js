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

    function openApplication(role, name, email) {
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

        window.showApplication(frontendRole, name, null, email);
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

        let name = email;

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

        saveSession(result.token, result.rol, email);
        openApplication(result.rol, name, email);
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
