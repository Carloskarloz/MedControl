package com.example.miappmedica

 // Imports necesarios para el código :P

import android.content.Context
import android.widget.Toast
import android.net.Uri
import kotlinx.coroutines.launch
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.miappmedica.ui.theme.MiAppMedicaTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.style.TextOverflow
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Definición de colores

val AzulPrincipal = Color(0xFF1E64B4)       // Azul primario médico sofisticado
val AzulSuperficie = Color(0xFFF4F7FB)     // Fondo grisáceo/azulado suave
val VerdeExito = Color(0xFF2E8B57)         // Verde esmeralda para adherencia y completado
val VerdeFondo = Color(0xFFE8F5E9)         // Fondo suave para chips tomados
val TextoGris = Color(0xFF5A6068)          // Gris neutro para subtítulos
val FondoTarjeta = Color(0xFFFFFFFF)        // Blanco puro para tarjetas
// Modelo de datos para un medicamento
data class Medicamento(
    val id: Int,
    val nombre: String,
    val dosis: String,
    val horario: String,
    var tomadasHoy: Int,
    val dosisDiariasTotal: Int,
    val registroDosisId: Long? = null,
    val horaProgramada: String? = null,
    val unidadDosis: String? = null,
    val estado: String = "PENDIENTE",
    val tratamientoMedicamentoId: Long? = null
)

// Modelo de datos para el Perfil Clínico del Paciente
data class DatosPaciente(
    val nombre: String,
    val edad: String,
    val tipoSangre: String,
    val alergias: String,
    val telefonoPropio: String,
    val contactoEmergencia: String
)

// Modelo de datos para un registro del historial
data class RegistroHistorial(
    val id: Int,
    val fecha: String,
    val medicamento: String,
    val dosis: String,
    val horaRegistrada: String,
    val fueTomada: Boolean,
    val estado: String = if (fueTomada) "TOMADA" else "OMITIDA"
)

// Elementos de la barra inferior
sealed class PantallaNavegacion(val ruta: String, val titulo: String, val icono: ImageVector) {
    object Medicamentos : PantallaNavegacion("medicamentos", "Remedios", Icons.Default.Home)
    object Perfil : PantallaNavegacion("perfil", "Perfil", Icons.Default.Person)
    object Historial : PantallaNavegacion("historial", "Historial", Icons.Default.DateRange)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MiAppMedicaTheme(darkTheme = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = "login"
                    ) {
                        // RUTA 1: LOGIN
                        composable("login") {
                            PantallaLogin(
                                onLoginExitoso = { paciente ->
                                    navController.navigate("contenedor_principal/${Uri.encode(paciente.nombre)}/${Uri.encode(paciente.edad)}/${Uri.encode(paciente.tipoSangre)}/${Uri.encode(paciente.alergias)}/${Uri.encode(paciente.telefonoPropio)}/${Uri.encode(paciente.contactoEmergencia)}") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onIrARegistro = {
                                    navController.navigate("registro")
                                }
                            )
                        }

                        // RUTA 2: REGISTRO DE NUEVO USUARIO
                        composable("registro") {
                            PantallaRegistro(
                                onRegistroExitoso = { paciente ->
                                    navController.navigate("contenedor_principal/${Uri.encode(paciente.nombre)}/${Uri.encode(paciente.edad)}/${Uri.encode(paciente.tipoSangre)}/${Uri.encode(paciente.alergias)}/${Uri.encode(paciente.telefonoPropio)}/${Uri.encode(paciente.contactoEmergencia)}") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onVolverALogin = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        // RUTA 3: CONTENEDOR PRINCIPAL CON DATOS DEL PACIENTE
                        composable("contenedor_principal/{nombre}/{edad}/{tipoSangre}/{alergias}/{telefonoPropio}/{contactoEmergencia}") { backStackEntry ->
                            val paciente = DatosPaciente(
                                nombre = backStackEntry.arguments?.getString("nombre") ?: "Usuario",
                                edad = backStackEntry.arguments?.getString("edad") ?: "No especificada",
                                tipoSangre = backStackEntry.arguments?.getString("tipoSangre") ?: "No especificado",
                                alergias = backStackEntry.arguments?.getString("alergias") ?: "Ninguna",
                                telefonoPropio = backStackEntry.arguments?.getString("telefonoPropio") ?: "Sin registro",
                                contactoEmergencia = backStackEntry.arguments?.getString("contactoEmergencia") ?: "Sin registro"
                            )
                            ContenedorPrincipal(
                                datosPaciente = paciente,
                                onCerrarSesion = {
                                    TokenManager.eliminar(this@MainActivity)
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }

                    }
                }
            }
        }
    }
}

@Composable
private fun EncabezadoMarcaMedControl() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0866E8),
                            Color(0xFF08D3C2)
                        )
                    )
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_medcontrol_login_foreground),
                contentDescription = "Logo de MedControl",
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column {
            Text(
                text = "MedControl",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF092C4D)
            )
            Text(
                text = "TU SALUD, SIEMPRE BAJO CONTROL",
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF45617F)
            )
        }
    }
}
// ==========================================
// PANTALLA 1: LOGIN
// ==========================================
@Composable
fun PantallaLogin(
    onLoginExitoso: (DatosPaciente) -> Unit,
    onIrARegistro: () -> Unit
) {
    val context = LocalContext.current
    val sharedPref = remember {
        context.getSharedPreferences("datos_medicos_pref", Context.MODE_PRIVATE)
    }
    val api = remember { MedControlApiClient.crear(context) }
    val scope = rememberCoroutineScope()

    var usuarioInput by remember { mutableStateOf("") }
    var contrasenaInput by remember { mutableStateOf("") }
    var mensajeError by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AzulSuperficie)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EncabezadoMarcaMedControl()

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "¡Bienvenido!",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = AzulPrincipal
        )
        Text(
            text = "Acceso a tu App Médica",
            style = MaterialTheme.typography.bodyMedium,
            color = TextoGris,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = FondoTarjeta),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = usuarioInput,
                    onValueChange = {
                        usuarioInput = it
                        mensajeError = ""
                    },
                    label = { Text("Correo electrónico") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !cargando
                )

                OutlinedTextField(
                    value = contrasenaInput,
                    onValueChange = {
                        contrasenaInput = it
                        mensajeError = ""
                    },
                    label = { Text("Contraseña") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !cargando
                )

                if (mensajeError.isNotEmpty()) {
                    Text(
                        text = mensajeError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = {
                        if (usuarioInput.isBlank() || contrasenaInput.isBlank()) {
                            mensajeError = "Ingresa tu correo y contraseña."
                        } else {
                            scope.launch {
                                cargando = true
                                mensajeError = ""

                                try {
                                    val respuesta = api.iniciarSesion(
                                        LoginRequestApi(
                                            email = usuarioInput.trim(),
                                            password = contrasenaInput
                                        )
                                    )

                                    if (!respuesta.isSuccessful || respuesta.body() == null) {
                                        mensajeError = when (respuesta.code()) {
                                            401 -> "Correo o contraseña incorrectos, o cuenta inactiva."
                                            403 -> "No tienes autorización para ingresar."
                                            else -> "No se pudo iniciar sesión. Código: ${respuesta.code()}"
                                        }
                                    } else {
                                        val sesion = respuesta.body()!!

                                        if (sesion.rol != "PACIENTE") {
                                            TokenManager.eliminar(context)
                                            mensajeError = "Esta aplicación es exclusiva para pacientes. Ingresa desde la plataforma web de MedControl."
                                            return@launch
                                        }
                                        TokenManager.guardar(context, sesion.token)

                                        val ficha = api.obtenerMiFicha()

                                        if (ficha.isSuccessful && ficha.body() != null) {
                                            val datosFicha = ficha.body()!!
                                            val nombre = sharedPref.getString(
                                                "nombre",
                                                usuarioInput.substringBefore("@")
                                            ) ?: "Paciente"

                                            val fecha = sharedPref.getString(
                                                "fechaNacimiento",
                                                datosFicha.fechaNacimiento ?: ""
                                            ) ?: ""

                                            val edadCalculada = try {
                                                if (fecha.isNotBlank()) {
                                                    val nacimiento = java.time.LocalDate.parse(fecha)
                                                    "${java.time.Period.between(nacimiento, java.time.LocalDate.now()).years} años"
                                                } else {
                                                    "No especificada"
                                                }
                                            } catch (_: Exception) {
                                                "No especificada"
                                            }

                                            val paciente = DatosPaciente(
                                                nombre = nombre,
                                                edad = edadCalculada,
                                                tipoSangre = sharedPref.getString(
                                                    "tipoSangre",
                                                    "No especificado"
                                                ) ?: "No especificado",
                                                alergias = datosFicha.alergias ?: "Ninguna",
                                                telefonoPropio = datosFicha.telefono
                                                    ?: sharedPref.getString("telefonoPropio", "Sin registro")
                                                    ?: "Sin registro",
                                                contactoEmergencia = sharedPref.getString(
                                                    "contactoEmergencia",
                                                    "Sin registro"
                                                ) ?: "Sin registro"
                                            )

                                            onLoginExitoso(paciente)
                                        } else {
                                            TokenManager.eliminar(context)
                                            mensajeError = if (ficha.code() == 404) {
                                                "Tu cuenta existe, pero todavía no tiene ficha de paciente. Completa tu registro."
                                            } else {
                                                "No se pudo recuperar tu ficha médica. Código: ${ficha.code()}"
                                            }
                                        }
                                    }
                                } catch (e: Exception) {
                                    mensajeError = "No se pudo conectar con MedControl. Comprueba que el servidor esté iniciado."
                                } finally {
                                    cargando = false
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal),
                    enabled = !cargando
                ) {
                    if (cargando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Iniciar Sesión", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "¿No tienes una cuenta? Regístrate aquí",
            color = AzulPrincipal,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.clickable { onIrARegistro() }
        )

        Spacer(modifier = Modifier.height(8.dp))
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaRegistro(
    onRegistroExitoso: (DatosPaciente) -> Unit,
    onVolverALogin: () -> Unit
) {
    val context = LocalContext.current
    val sharedPref = remember {
        context.getSharedPreferences("datos_medicos_pref", Context.MODE_PRIVATE)
    }
    val api = remember { MedControlApiClient.crear(context) }
    val scope = rememberCoroutineScope()

    val opcionesSangre = remember {
        listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "No lo sé")
    }

    var nombreCompleto by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var fechaNacimiento by remember { mutableStateOf("") }
    var tipoSangre by remember { mutableStateOf("") }
    var menuSangreExpandido by remember { mutableStateOf(false) }
    var alergias by remember { mutableStateOf("") }
    var telefonoPropio by remember { mutableStateOf("") }
    var contactoEmergencia by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var mostrarContrasena by remember { mutableStateOf(false) }
    var mensajeError by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val formaCampo = RoundedCornerShape(14.dp)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF7F9FC)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(AzulPrincipal.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HealthAndSafety,
                    contentDescription = null,
                    tint = AzulPrincipal,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Ficha del Paciente",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF102A43),
                textAlign = TextAlign.Center
            )

            Text(
                text = "Completa tus datos personales y médicos básicos",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF486581),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Datos personales y médicos",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AzulPrincipal
                    )

                    OutlinedTextField(
                        value = nombreCompleto,
                        onValueChange = {
                            nombreCompleto = it
                            mensajeError = ""
                        },
                        label = { Text("Nombre completo") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFF486581))
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !cargando
                    )

                    OutlinedTextField(
                        value = correo,
                        onValueChange = {
                            correo = it
                            mensajeError = ""
                        },
                        label = { Text("Correo electrónico") },
                        placeholder = { Text("ejemplo@correo.com") },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        enabled = !cargando
                    )

                    OutlinedTextField(
                        value = fechaNacimiento,
                        onValueChange = {
                            fechaNacimiento = it
                            mensajeError = ""
                        },
                        label = { Text("Fecha de nacimiento") },
                        placeholder = { Text("AAAA-MM-DD") },
                        supportingText = { Text("Formato requerido: año-mes-día") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Cake, contentDescription = null, tint = Color(0xFF486581))
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !cargando
                    )

                    ExposedDropdownMenuBox(
                        expanded = menuSangreExpandido,
                        onExpandedChange = {
                            if (!cargando) menuSangreExpandido = !menuSangreExpandido
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = tipoSangre,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Grupo sanguíneo") },
                            placeholder = { Text("Elegir") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuSangreExpandido)
                            },
                            shape = formaCampo,
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            singleLine = true,
                            enabled = !cargando
                        )

                        ExposedDropdownMenu(
                            expanded = menuSangreExpandido,
                            onDismissRequest = { menuSangreExpandido = false }
                        ) {
                            opcionesSangre.forEach { opcion ->
                                DropdownMenuItem(
                                    text = { Text(opcion) },
                                    onClick = {
                                        tipoSangre = opcion
                                        menuSangreExpandido = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = alergias,
                        onValueChange = { alergias = it },
                        label = { Text("Alergias conocidas") },
                        placeholder = { Text("Ej. Penicilina, Ninguna") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Medication, contentDescription = null, tint = Color(0xFF486581))
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !cargando
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Contacto y contraseña",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AzulPrincipal
                    )

                    OutlinedTextField(
                        value = telefonoPropio,
                        onValueChange = {
                            if (it.all(Char::isDigit) && it.length <= 9) {
                                telefonoPropio = it
                            }
                        },
                        label = { Text("Tu teléfono") },
                        prefix = { Text("+56 ") },
                        supportingText = { Text("9 dígitos, sin código de país") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = Color(0xFF486581))
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !cargando
                    )

                    OutlinedTextField(
                        value = contactoEmergencia,
                        onValueChange = {
                            if (it.all(Char::isDigit) && it.length <= 9) {
                                contactoEmergencia = it
                            }
                        },
                        label = { Text("Contacto de emergencia") },
                        prefix = { Text("+56 ") },
                        supportingText = { Text("9 dígitos, sin código de país") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Emergency, contentDescription = null, tint = Color(0xFF486581))
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !cargando
                    )

                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = {
                            if (it.length <= 255) {
                                contrasena = it
                                mensajeError = ""
                            }
                        },
                        label = { Text("Contraseña") },
                        supportingText = { Text("Mínimo 8 caracteres") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF486581))
                        },
                        trailingIcon = {
                            IconButton(onClick = { mostrarContrasena = !mostrarContrasena }) {
                                Icon(
                                    imageVector = if (mostrarContrasena) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (mostrarContrasena) "Ocultar contraseña" else "Mostrar contraseña",
                                    tint = Color(0xFF486581)
                                )
                            }
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (mostrarContrasena) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !cargando
                    )
                }
            }

            if (mensajeError.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = mensajeError,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val fechaValida = try {
                        val fecha = java.time.LocalDate.parse(fechaNacimiento.trim())
                        !fecha.isAfter(java.time.LocalDate.now()) &&
                            fecha.isAfter(java.time.LocalDate.now().minusYears(120))
                    } catch (_: Exception) {
                        false
                    }

                    when {
                        nombreCompleto.isBlank() ->
                            mensajeError = "Por favor ingresa tu nombre completo."

                        !android.util.Patterns.EMAIL_ADDRESS.matcher(correo.trim()).matches() ->
                            mensajeError = "Ingresa un correo electrónico válido."

                        !fechaValida ->
                            mensajeError = "Ingresa una fecha válida con formato AAAA-MM-DD."

                        telefonoPropio.length != 9 ->
                            mensajeError = "Ingresa tu teléfono con sus 9 dígitos."

                        contrasena.length < 8 ->
                            mensajeError = "La contraseña debe tener al menos 8 caracteres."

                        else -> {
                            scope.launch {
                                cargando = true
                                mensajeError = ""

                                try {
                                    val creacion = api.registrarUsuario(
                                        RegistroUsuarioRequest(
                                            nombre = nombreCompleto.trim(),
                                            email = correo.trim(),
                                            password = contrasena
                                        )
                                    )

                                    if (!creacion.isSuccessful) {
                                        mensajeError = when (creacion.code()) {
                                            400, 409 -> "No se pudo crear la cuenta. Revisa los datos o verifica si el correo ya está registrado."
                                            else -> "Error al crear la cuenta. Código: ${creacion.code()}"
                                        }
                                    } else {
                                        val login = api.iniciarSesion(
                                            LoginRequestApi(
                                                email = correo.trim(),
                                                password = contrasena
                                            )
                                        )

                                        if (!login.isSuccessful || login.body() == null) {
                                            mensajeError = "La cuenta se creó, pero no se pudo iniciar sesión. Vuelve a ingresar desde la pantalla de acceso."
                                        } else {
                                            TokenManager.guardar(context, login.body()!!.token)

                                            val telefonoApi = "+56$telefonoPropio"
                                            val ficha = api.registrarPaciente(
                                                RegistroPacienteRequest(
                                                    fechaNacimiento = fechaNacimiento.trim(),
                                                    telefono = telefonoApi,
                                                    alergias = alergias.trim().ifBlank { "Ninguna" }
                                                )
                                            )

                                            if (!ficha.isSuccessful) {
                                                TokenManager.eliminar(context)
                                                mensajeError = "La cuenta se creó, pero no se pudo guardar la ficha médica. Código: ${ficha.code()}. Intenta iniciar sesión o contacta al equipo."
                                            } else {
                                                val sangreTexto = tipoSangre.ifBlank { "No lo sé" }
                                                val alergiasTexto = alergias.trim().ifBlank { "Ninguna" }
                                                val telPropioTexto = "+56 $telefonoPropio"
                                                val telEmergenciaTexto = contactoEmergencia
                                                    .takeIf { it.isNotBlank() }
                                                    ?.let { "+56 $it" } ?: "Sin registro"

                                                sharedPref.edit().apply {
                                                    putString("nombre", nombreCompleto.trim())
                                                    putString("email", correo.trim())
                                                    putString("fechaNacimiento", fechaNacimiento.trim())
                                                    putString("tipoSangre", sangreTexto)
                                                    putString("alergias", alergiasTexto)
                                                    putString("telefonoPropio", telPropioTexto)
                                                    putString("contactoEmergencia", telEmergenciaTexto)
                                                    remove("contrasena")
                                                    apply()
                                                }

                                                val edad = java.time.Period.between(
                                                    java.time.LocalDate.parse(fechaNacimiento.trim()),
                                                    java.time.LocalDate.now()
                                                ).years.toString() + " años"

                                                onRegistroExitoso(
                                                    DatosPaciente(
                                                        nombre = nombreCompleto.trim(),
                                                        edad = edad,
                                                        tipoSangre = sangreTexto,
                                                        alergias = alergiasTexto,
                                                        telefonoPropio = telPropioTexto,
                                                        contactoEmergencia = telEmergenciaTexto
                                                    )
                                                )
                                            }
                                        }
                                    }
                                } catch (e: Exception) {
                                    TokenManager.eliminar(context)
                                    mensajeError = "No se pudo conectar con MedControl. Comprueba que el servidor esté iniciado."
                                } finally {
                                    cargando = false
                                }
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal),
                enabled = !cargando
            ) {
                if (cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Registrar y Guardar Ficha",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            TextButton(
                onClick = onVolverALogin,
                enabled = !cargando
            ) {
                Text(
                    text = "¿Ya tienes cuenta? Inicia sesión",
                    color = AzulPrincipal,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun ContenedorPrincipal(
    datosPaciente: DatosPaciente,
    onCerrarSesion: () -> Unit
) {
    val context = LocalContext.current
    val api = remember { MedControlApiClient.crear(context) }
    val scope = rememberCoroutineScope()

    val navControllerInterno = rememberNavController()
    val itemsNavegacion = listOf(
        PantallaNavegacion.Medicamentos,
        PantallaNavegacion.Perfil,
        PantallaNavegacion.Historial
    )

    var listaMedicamentos by remember { mutableStateOf<List<Medicamento>>(emptyList()) }
    var historialDosis by remember { mutableStateOf<List<RegistroHistorial>>(emptyList()) }
    var medicamentosDisponibles by remember { mutableStateOf<List<MedicamentoApi>>(emptyList()) }

    suspend fun cargarDatosDesdeApi() {
        try {
            val respuestaHistorial = api.obtenerHistorialDosis()

            if (!respuestaHistorial.isSuccessful) {
                Toast.makeText(
                    context,
                    "No se pudo cargar el historial (${respuestaHistorial.code()})",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            val registros = respuestaHistorial.body().orEmpty()
            val fechaHoy = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

            historialDosis = registros.filter { registro ->
                registro.estado == "TOMADA" || registro.estado == "OMITIDA"
            }.map { registro ->
                val tratamientoMedicamento =
                    registro.horarioDosis?.tratamientoMedicamento
                val medicamento = tratamientoMedicamento?.medicamento
                val fechaHora = registro.fechaHoraReal
                    ?: registro.fechaHoraProgramada
                    ?: ""

                val cantidad = tratamientoMedicamento?.dosis
                    ?.toString()
                    ?.removeSuffix(".0")
                    ?: "1"

                val unidad = tratamientoMedicamento?.unidadDosis.orEmpty()
                val estado = registro.estado ?: "PENDIENTE"

                RegistroHistorial(
                    id = registro.id.toInt(),
                    fecha = (registro.fechaHoraProgramada ?: fechaHora)
                        .substringBefore("T")
                        .ifBlank { "Sin fecha" },
                    medicamento = medicamento?.nombre ?: "Medicamento",
                    dosis = "$cantidad ${formatearUnidadDosis(cantidad, unidad)}".trim(),
                    horaRegistrada = fechaHora.substringAfter("T", ""),
                    fueTomada = estado == "TOMADA",
                    estado = estado
                )
            }

            listaMedicamentos = registros
                .filter { registro ->
                    registro.fechaHoraProgramada
                        ?.substringBefore("T") == fechaHoy &&
                    registro.horarioDosis?.activo == true &&
                    registro.estado != "CANCELADA"
                }
                .mapNotNull { registro ->
                    val tratamientoMedicamento =
                        registro.horarioDosis?.tratamientoMedicamento
                    val medicamento = tratamientoMedicamento?.medicamento

                    if (medicamento == null) {
                        null
                    } else {
                        val estado = registro.estado ?: "PENDIENTE"

                        Medicamento(
                            id = registro.id.toInt(),
                            nombre = medicamento.nombre ?: "Medicamento",
                            dosis = tratamientoMedicamento.dosis
                                ?.toString()
                                ?.removeSuffix(".0")
                                ?: "1",
                            horario = tratamientoMedicamento.frecuencia
                                ?: "Según indicación",
                            tomadasHoy = if (estado == "TOMADA") 1 else 0,
                            dosisDiariasTotal = 1,
                            registroDosisId = registro.id,
                            horaProgramada = registro.horarioDosis?.horaProgramada,
                            unidadDosis = tratamientoMedicamento.unidadDosis,
                            tratamientoMedicamentoId = tratamientoMedicamento.id,
                            estado = estado
                        )
                    }
                }

        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Error al conectar con MedControl. Comprueba que el backend esté iniciado.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
    LaunchedEffect(Unit) {
        cargarDatosDesdeApi()

        try {
            val respuestaCatalogo = api.obtenerMedicamentosDisponibles()

            if (respuestaCatalogo.isSuccessful) {
                medicamentosDisponibles = respuestaCatalogo.body().orEmpty()
            } else {
                Toast.makeText(
                    context,
                    "No se pudo cargar el catálogo (${respuestaCatalogo.code()})",
                    Toast.LENGTH_LONG
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "No se pudo conectar con el catálogo de medicamentos",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 8.dp
            ) {
                val navBackStackEntry by navControllerInterno.currentBackStackEntryAsState()
                val rutaActual = navBackStackEntry?.destination?.route

                itemsNavegacion.forEach { pantalla ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                imageVector = pantalla.icono,
                                contentDescription = pantalla.titulo
                            )
                        },
                        label = {
                            Text(
                                text = pantalla.titulo,
                                fontWeight = if (rutaActual == pantalla.ruta) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                }
                            )
                        },
                        selected = rutaActual == pantalla.ruta,
                        onClick = {
                            if (rutaActual != pantalla.ruta) {
                                navControllerInterno.navigate(pantalla.ruta) {
                                    popUpTo(navControllerInterno.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = Color(0xFFE5F0FF),
                            unselectedIconColor = Color(0xFF8191A2),
                            unselectedTextColor = Color(0xFF8191A2)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navControllerInterno,
            startDestination = PantallaNavegacion.Medicamentos.ruta,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(PantallaNavegacion.Medicamentos.ruta) {
                PantallaListaMedicamentos(
                    listaMedicamentos = listaMedicamentos,
                    medicamentosDisponibles = medicamentosDisponibles,
                    onAgregarMedicamento = agregar@{ medicamentoId, nombre, cantidad, unidad, frecuencia, horaInicial ->

                        val alergias = datosPaciente.alergias
                            .split(',', ';', '\n')
                            .map { it.trim() }
                            .filter { it.length >= 3 }

                        if (alergias.any { nombre.contains(it, ignoreCase = true) }) {
                            Toast.makeText(
                                context,
                                "Posible alergia a este medicamento. Consulta con un profesional de salud antes de agregarlo.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@agregar
                        }
                        scope.launch {
                            try {
                                val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                                val formatoFechaHora = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                                val ahora = Date()

                                val respuestaTratamiento = api.crearTratamiento(
                                    CrearTratamientoRequest(
                                        nombre = "Tratamiento de $nombre",
                                        indicaciones = null,
                                        fechaInicio = formatoFecha.format(ahora),
                                        estado = "ACTIVO"
                                    )
                                )

                                if (!respuestaTratamiento.isSuccessful) {
                                    throw IllegalStateException(
                                        "No se pudo crear el tratamiento (${respuestaTratamiento.code()})"
                                    )
                                }

                                val tratamientoId = respuestaTratamiento.body()?.id
                                    ?: throw IllegalStateException("El servidor no devolvió el ID del tratamiento.")

                                val respuestaAsociacion = api.agregarMedicamentoTratamiento(
                                    tratamientoId,
                                    CrearTratamientoMedicamentoRequest(
                                        medicamento = MedicamentoReferenciaApi(id = medicamentoId),
                                        dosis = cantidad,
                                        unidadDosis = unidad,
                                        frecuencia = "Cada $frecuencia horas"
                                    )
                                )

                                if (!respuestaAsociacion.isSuccessful) {
                                    throw IllegalStateException(
                                        "No se pudo asociar el medicamento (${respuestaAsociacion.code()})"
                                    )
                                }

                                val tratamientoMedicamentoId = respuestaAsociacion.body()?.id
                                    ?: throw IllegalStateException("No se recibió el ID de la asociación.")

                                val partesHora = horaInicial.split(":")
                                val horaBase = partesHora[0].toInt()
                                val minutoBase = partesHora[1].toInt()

                                var totalDosisCreadas = 0

                                for (minutos in 0 until 1440 step (frecuencia * 60)) {
                                    val minutoDia = (horaBase * 60 + minutoBase + minutos) % 1440
                                    val hora = minutoDia / 60
                                    val minuto = minutoDia % 60

                                    val horaProgramada = String.format(
                                        Locale.US,
                                        "%02d:%02d:00",
                                        hora,
                                        minuto
                                    )

                                    val respuestaHorario = api.crearHorario(
                                        tratamientoMedicamentoId,
                                        CrearHorarioDosisRequest(
                                            horaProgramada = horaProgramada,
                                            diasSemana = "TODOS",
                                            activo = true
                                        )
                                    )

                                    if (!respuestaHorario.isSuccessful) {
                                        throw IllegalStateException(
                                            "Error al crear el horario $horaProgramada (${respuestaHorario.code()})."
                                        )
                                    }

                                    val horarioId = respuestaHorario.body()?.id
                                        ?: throw IllegalStateException("No se recibió el ID del horario.")

                                    for (dia in 0 until 30) {
                                        val calendario = java.util.Calendar.getInstance()
                                        calendario.add(java.util.Calendar.DAY_OF_YEAR, dia)
                                        calendario.set(java.util.Calendar.HOUR_OF_DAY, hora)
                                        calendario.set(java.util.Calendar.MINUTE, minuto)
                                        calendario.set(java.util.Calendar.SECOND, 0)
                                        calendario.set(java.util.Calendar.MILLISECOND, 0)

                                        val fechaDosis = calendario.time

                                        if (fechaDosis.before(Date())) {
                                            continue
                                        }

                                        val respuestaDosis = api.crearDosis(
                                            horarioId,
                                            CrearDosisRequest(
                                                fechaHoraProgramada = formatoFechaHora.format(fechaDosis)
                                            )
                                        )

                                        if (!respuestaDosis.isSuccessful) {
                                            throw IllegalStateException(
                                                "Error al generar una dosis (${respuestaDosis.code()})."
                                            )
                                        }

                                        totalDosisCreadas++
                                    }
                                }

                                Toast.makeText(
                                    context,
                                    "Medicamento agregado. Se programaron $totalDosisCreadas dosis.",
                                    Toast.LENGTH_LONG
                                ).show()

                                cargarDatosDesdeApi()

                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "No se pudo completar el registro: ${e.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    onFinalizar = { id ->
                        scope.launch {
                            try {
                                val respuesta = api.finalizarSeguimiento(id)
                                if (respuesta.isSuccessful) {
                                    listaMedicamentos = listaMedicamentos.filterNot {
                                        it.tratamientoMedicamentoId == id
                                    }
                                    cargarDatosDesdeApi()
                                    Toast.makeText(context, "Seguimiento finalizado correctamente", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No se pudo finalizar (${respuesta.code()})", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "Error de conexión", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onRegistrarDosis = { medId ->
                        val registroId = listaMedicamentos
                            .firstOrNull { it.id == medId }
                            ?.registroDosisId

                        if (registroId != null) {
                            scope.launch {
                                try {
                                    val respuesta = api.registrarDosisTomada(registroId)

                                    if (respuesta.isSuccessful) {
                                        Toast.makeText(
                                            context,
                                            "Dosis registrada correctamente",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        cargarDatosDesdeApi()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "No se pudo registrar la dosis (${respuesta.code()})",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        cargarDatosDesdeApi()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "No se pudo conectar con el servidor",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                )
            }

            composable(PantallaNavegacion.Perfil.ruta) {
                PantallaPerfil(
                    datosPaciente = datosPaciente,
                    onCerrarSesion = onCerrarSesion
                )
            }

            composable(PantallaNavegacion.Historial.ruta) {
                PantallaHistorial(
                    historialDosis = historialDosis
                )
            }
        }
    }
}
@Composable
fun ItemPerfil(label: String, valor: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .background(AzulSuperficie)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = TextoGris,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = valor,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Black
        )
    }
}
@Composable
fun PantallaPerfil(
    datosPaciente: DatosPaciente,
    onCerrarSesion: () -> Unit
) {
    val scrollState = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF7F9FC)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Avatar superior
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(AzulPrincipal.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "Avatar del paciente",
                    tint = AzulPrincipal,
                    modifier = Modifier.size(50.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = datosPaciente.nombre.ifBlank { "Paciente" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF102A43),
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = CircleShape,
                    color = AzulPrincipal.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Ficha Médica Activa",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AzulPrincipal
                    )
                }
            }

            // Tarjeta 1: Información médica clave
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HealthAndSafety,
                            contentDescription = null,
                            tint = AzulPrincipal,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Información Médica",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF102A43)
                        )
                    }

                    HorizontalDivider(color = Color(0xFFE4E7EB))

                    ItemPerfil(label = "Edad", valor = datosPaciente.edad)
                    HorizontalDivider(color = Color(0xFFF0F4F8))
                    ItemPerfil(label = "Grupo Sanguíneo", valor = datosPaciente.tipoSangre)
                    HorizontalDivider(color = Color(0xFFF0F4F8))
                    ItemPerfil(label = "Alergias", valor = datosPaciente.alergias)
                }
            }

            // Tarjeta 2: Contactos y emergencia
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = AzulPrincipal,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Contactos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF102A43)
                        )
                    }

                    HorizontalDivider(color = Color(0xFFE4E7EB))

                    ItemPerfil(label = "Teléfono", valor = formatearTelefono(datosPaciente.telefonoPropio))
                    HorizontalDivider(color = Color(0xFFF0F4F8))
                    ItemPerfil(label = "Emergencia", valor = formatearTelefono(datosPaciente.contactoEmergencia))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Botón de cerrar sesión
            OutlinedButton(
                onClick = onCerrarSesion,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cerrar Sesión",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
@Composable
fun PantallaHistorial(historialDosis: List<RegistroHistorial>) {

    var filtro by remember { mutableStateOf(0) }

    val registros = remember(historialDosis) {
        historialDosis.filter {
            it.estado == "TOMADA" || it.estado == "OMITIDA"
        }
    }

    val tomadas = registros.count { it.estado == "TOMADA" }
    val omitidas = registros.count { it.estado == "OMITIDA" }

    val registrosVisibles = remember(registros, filtro) {
        when (filtro) {
            1 -> registros.filter { it.estado == "TOMADA" }
            2 -> registros.filter { it.estado == "OMITIDA" }
            else -> registros
        }
    }

    val grupos = remember(registrosVisibles) {
        registrosVisibles.groupBy { it.fecha }
            .toSortedMap(compareByDescending<String> { it })
    }

    val hoy = java.time.LocalDate.now().toString()
    val ayer = java.time.LocalDate.now().minusDays(1).toString()

    var fechasAbiertas by remember {
        mutableStateOf(setOf(hoy))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "titulo_historial") {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Historial de dosis",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF102A43)
                )

                Text(
                    text = "Consulta las dosis que has tomado u omitido.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B)
                )
            }
        }

        item(key = "resumen_historial") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF092C4D)
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "RESUMEN DEL HISTORIAL",
                        color = Color(0xFF08D3C2),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf(
                            Triple("Registradas", registros.size, Color.White),
                            Triple("Tomadas", tomadas, Color(0xFF08D3C2)),
                            Triple("Omitidas", omitidas, Color(0xFFFFC078))
                        ).forEach { dato ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = dato.second.toString(),
                                    color = dato.third,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = dato.first,
                                    color = Color(0xFFCAD8E5),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "filtros_historial") {
            val opciones = listOf(
                "Todos (${registros.size})",
                "Tomadas ($tomadas)",
                "Omitidas ($omitidas)"
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(opciones.size) { indice ->
                    FilterChip(
                        selected = filtro == indice,
                        onClick = { filtro = indice },
                        label = { Text(opciones[indice]) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AzulPrincipal.copy(alpha = 0.14f),
                            selectedLabelColor = AzulPrincipal
                        )
                    )
                }
            }
        }

        if (registrosVisibles.isEmpty()) {
            item(key = "historial_vacio") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (registros.isEmpty()) {
                                "Aún no hay dosis registradas en tu historial."
                            } else {
                                "No hay registros para este filtro."
                            },
                            textAlign = TextAlign.Center,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        }

        grupos.forEach { (fecha, registrosDia) ->

            val partes = fecha.split("-")
            val fechaFormateada = if (partes.size == 3) {
                "${partes[2]}-${partes[1]}-${partes[0]}"
            } else {
                fecha
            }

            val tituloFecha = when (fecha) {
                hoy -> "Hoy, $fechaFormateada"
                ayer -> "Ayer, $fechaFormateada"
                else -> fechaFormateada
            }

            val abierto = fecha in fechasAbiertas

            item(key = "fecha_$fecha") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    border = BorderStroke(1.dp, Color(0xFFE3EAF1))
                ) {
                    TextButton(
                        onClick = {
                            fechasAbiertas = if (abierto) {
                                fechasAbiertas - fecha
                            } else {
                                fechasAbiertas + fecha
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = tituloFecha,
                                    color = Color(0xFF102A43),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text(
                                    text = "${registrosDia.size} dosis registradas",
                                    color = Color(0xFF64748B),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Text(
                                text = if (abierto) "▲" else "▼",
                                color = AzulPrincipal
                            )
                        }
                    }
                }
            }

            if (abierto) {
                items(registrosDia, key = { "registro_${it.id}" }) { registro ->

                    val tomada = registro.estado == "TOMADA"

                    val colorEstado = if (tomada) {
                        Color(0xFF16834A)
                    } else {
                        Color(0xFFB96A12)
                    }

                    val fondoTarjeta = if (tomada) {
                        Color(0xFFEAF7F0)
                    } else {
                        Color(0xFFFFF4E5)
                    }

                    val hora = registro.horaRegistrada
                        .take(5)
                        .ifBlank { "No disponible" }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = fondoTarjeta
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = registro.medicamento,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF102A43),
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text(
                                    text = "Dosis: ${registro.dosis}",
                                    color = Color(0xFF45617F),
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                Text(
                                    text = "Hora: $hora",
                                    color = Color(0xFF64748B),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = if (tomada) "TOMADA" else "OMITIDA",
                                color = colorEstado,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// PANTALLA 3: LISTA DE MEDICAMENTOS
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaListaMedicamentos(
    listaMedicamentos: List<Medicamento>,
    medicamentosDisponibles: List<MedicamentoApi>,
    onAgregarMedicamento: (Long, String, Double, String, Int, String) -> Unit,
    onFinalizar: (Long) -> Unit,
    onRegistrarDosis: (Int) -> Unit
) {
    var mostrarDialogo by remember { mutableStateOf(false) }
    var filtroSeleccionado by remember { mutableStateOf(0) } // 0: Todos, 1: Pendientes, 2: Listos
    val haptic = LocalHapticFeedback.current

    val totalDosisDelDia = listaMedicamentos.sumOf { it.dosisDiariasTotal }
    val totalTomadas = listaMedicamentos.sumOf { it.tomadasHoy }
    val progresoObjetivo = if (totalDosisDelDia > 0) {
        (totalTomadas.toFloat() / totalDosisDelDia.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val progresoAnimado by animateFloatAsState(
        targetValue = progresoObjetivo,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "progresoAdherencia"
    )
    val porcentajeMostrado = (progresoAnimado * 100).toInt()

    val medicamentosFiltrados = remember(listaMedicamentos, filtroSeleccionado) {
        when (filtroSeleccionado) {
            1 -> listaMedicamentos.filter { it.estado == "PENDIENTE" }
            2 -> listaMedicamentos.filter { it.estado == "TOMADA" }
            else -> listaMedicamentos
        }
    }

    val pendientesCount = listaMedicamentos.count { it.estado == "PENDIENTE" }
    val completadosCount = listaMedicamentos.count { it.estado == "TOMADA" }
    Scaffold(
        containerColor = Color(0xFFF7F9FC),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Tratamientos y Dosis",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF102A43)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    mostrarDialogo = true
                },
                containerColor = AzulPrincipal,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                icon = {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                },
                text = {
                    Text(
                        text = "Nuevo remedio",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Tarjeta de adherencia
            item(key = "adherencia") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF092C4D)
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 3.dp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "SEGUIMIENTO DIARIO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF08D3C2),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Adherencia de hoy",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )

                                Text(
                                    text = "Tu progreso con los tratamientos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCAD8E5)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "$porcentajeMostrado%",
                                    modifier = Modifier.padding(
                                        horizontal = 13.dp,
                                        vertical = 9.dp
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF08D3C2)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progresoAnimado },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(9.dp)
                                .clip(CircleShape),
                            color = Color(0xFF08D3C2),
                            trackColor = Color.White.copy(alpha = 0.16f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (totalDosisDelDia > 0) {
                                    "$totalTomadas de $totalDosisDelDia dosis registradas"
                                } else {
                                    "Aún no tienes dosis registradas"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE0EAF3)
                            )

                            if (totalDosisDelDia > 0 && progresoObjetivo >= 1f) {
                                Text(
                                    text = "¡Completado!",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF08D3C2)
                                )
                            }
                        }
                    }
                }
            }
// 2. Chips desplazables (no se cortan en pantallas angostas)
            item(key = "filtros") {
                val opciones = listOf(
                    "Todos (${listaMedicamentos.size})",
                    "Pendientes ($pendientesCount)",
                    "Listos ($completadosCount)"
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(opciones.size) { index ->
                        FilterChip(
                            selected = filtroSeleccionado == index,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filtroSeleccionado = index
                            },
                            label = {
                                Text(
                                    text = opciones[index],
                                    fontWeight = if (filtroSeleccionado == index) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AzulPrincipal.copy(alpha = 0.14f),
                                selectedLabelColor = AzulPrincipal
                            )
                        )
                    }
                }
            }

            // 3. Lista de tarjetas o estado vacío
            if (medicamentosFiltrados.isEmpty()) {
                item(key = "vacio") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (filtroSeleccionado == 1 && listaMedicamentos.isNotEmpty()) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Medication
                                },
                                contentDescription = null,
                                tint = if (filtroSeleccionado == 1 && listaMedicamentos.isNotEmpty()) {
                                    VerdeExito
                                } else {
                                    AzulPrincipal
                                },
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = when {
                                    listaMedicamentos.isEmpty() -> "Aún no tienes medicamentos"
                                    filtroSeleccionado == 1 -> "¡No te quedan dosis pendientes hoy!"
                                    else -> "Aún no has completado dosis hoy"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF102A43),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (listaMedicamentos.isEmpty()) {
                                    "Toca \"Nuevo remedio\" para crear tu primer recordatorio."
                                } else {
                                    "Cambia el filtro o registra una toma para ver el avance."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF486581),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(medicamentosFiltrados, key = { it.id }) { med ->
                    TarjetaMedicamento(
                        medicamento = med,
                        mostrarMenuFinalizar =
                            med.tratamientoMedicamentoId != null &&
                            medicamentosFiltrados.firstOrNull {
                                it.tratamientoMedicamentoId == med.tratamientoMedicamentoId
                            }?.id == med.id,
                        onFinalizar = onFinalizar,
                        onRegistrarDosis = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRegistrarDosis(id)
                        }
                    )
                }
            }
        }

        if (mostrarDialogo) {
            DialogoAgregarMedicamento(
                medicamentosDisponibles = medicamentosDisponibles,
                onDismiss = { mostrarDialogo = false },
                onGuardar = { medicamentoId, nombre, cantidad, unidad, frecuencia, horaInicial ->
                    onAgregarMedicamento(
                        medicamentoId,
                        nombre,
                        cantidad,
                        unidad,
                        frecuencia,
                        horaInicial
                    )
                    mostrarDialogo = false
                }
            )
        }
    }
}
@Composable
fun DialogoAgregarMedicamento(
    medicamentosDisponibles: List<MedicamentoApi>,
    onDismiss: () -> Unit,
    onGuardar: (Long, String, Double, String, Int, String) -> Unit
) {
    var medicamentoSeleccionadoId by remember { mutableStateOf<Long?>(null) }
    var mostrarMenuMedicamentos by remember { mutableStateOf(false) }
    var dosis by remember { mutableStateOf("") }
    var unidad by remember { mutableStateOf("mg") }
    var horaInicial by remember { mutableStateOf("08:00") }
    var frecuencia by remember { mutableStateOf(8) }
    var mostrarMenuFrecuencia by remember { mutableStateOf(false) }

    val medicamentoSeleccionado = medicamentosDisponibles.firstOrNull {
        it.id == medicamentoSeleccionadoId
    }

    val cantidadDosis = dosis.toDoubleOrNull()
    val dosisValida = cantidadDosis != null && cantidadDosis > 0
    val horaValida = Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(horaInicial)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar Medicamento") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Selecciona un medicamento del catálogo",
                    style = MaterialTheme.typography.bodyMedium
                )

                Box {
                    OutlinedButton(
                        onClick = { mostrarMenuMedicamentos = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            medicamentoSeleccionado?.let {
                                listOfNotNull(
                                    it.nombre,
                                    it.concentracion,
                                    it.presentacion
                                ).filter { dato -> dato.isNotBlank() }
                                    .joinToString(" • ")
                            } ?: "Seleccionar medicamento"
                        )
                    }

                    DropdownMenu(
                        expanded = mostrarMenuMedicamentos,
                        onDismissRequest = { mostrarMenuMedicamentos = false }
                    ) {
                        medicamentosDisponibles.forEach { medicamento ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        listOfNotNull(
                                            medicamento.nombre,
                                            medicamento.concentracion,
                                            medicamento.presentacion
                                        ).filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                    )
                                },
                                onClick = {
                                    medicamentoSeleccionadoId = medicamento.id
                                    mostrarMenuMedicamentos = false
                                }
                            )
                        }
                    }
                }

                if (medicamentosDisponibles.isEmpty()) {
                    Text(
                        text = "No hay medicamentos disponibles en el catálogo.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedTextField(
                    value = dosis,
                    onValueChange = { entrada ->
                        if (entrada.matches(Regex("^\\d{0,6}(\\.\\d{0,2})?$"))) {
                            dosis = entrada
                        }
                    },
                    label = { Text("Cantidad de dosis") },
                    placeholder = { Text("Ej. 500") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = unidad,
                    onValueChange = { unidad = it },
                    label = { Text("Unidad de dosis") },
                    placeholder = { Text("Ej. mg, ml, comprimidos") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Frecuencia",
                    style = MaterialTheme.typography.bodyMedium
                )

                Box {
                    OutlinedButton(
                        onClick = { mostrarMenuFrecuencia = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cada $frecuencia horas")
                    }

                    DropdownMenu(
                        expanded = mostrarMenuFrecuencia,
                        onDismissRequest = { mostrarMenuFrecuencia = false }
                    ) {
                        listOf(4, 6, 8, 12, 24).forEach { horas ->
                            DropdownMenuItem(
                                text = { Text("Cada $horas horas") },
                                onClick = {
                                    frecuencia = horas
                                    mostrarMenuFrecuencia = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = horaInicial,
                    onValueChange = { entrada ->
                        if (entrada.length <= 5 &&
                            entrada.matches(Regex("^[0-9:]*$"))
                        ) {
                            horaInicial = entrada
                        }
                    },
                    label = { Text("Hora de la primera dosis (HH:mm)") },
                    placeholder = { Text("08:00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (dosis.isNotBlank() && !dosisValida) {
                    Text(
                        text = "Ingresa una cantidad mayor que cero.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (!horaValida && horaInicial.length == 5) {
                    Text(
                        text = "Ingresa una hora válida entre 00:00 y 23:59.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = medicamentoSeleccionado != null &&
                    dosisValida &&
                    unidad.isNotBlank() &&
                    horaValida,
                onClick = {
                    val medicamento = medicamentoSeleccionado
                    val cantidad = cantidadDosis

                    if (medicamento != null && cantidad != null) {
                        onGuardar(
                            medicamento.id,
                            medicamento.nombre ?: "Medicamento",
                            cantidad,
                            unidad.trim(),
                            frecuencia,
                            horaInicial
                        )
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
@Composable
fun TarjetaMedicamento(
    medicamento: Medicamento,
    mostrarMenuFinalizar: Boolean = false,
    onFinalizar: (Long) -> Unit,
    onRegistrarDosis: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmarFinalizacion by remember { mutableStateOf(false) }
    var menuFinalizarAbierto by remember { mutableStateOf(false) }
    val tomada = medicamento.estado == "TOMADA"
    val omitida = medicamento.estado == "OMITIDA"
    val pendiente = medicamento.estado == "PENDIENTE"

    val colorEstado = when {
        tomada -> Color(0xFF16865B)
        omitida -> Color(0xFFD64545)
        else -> Color(0xFF0866E8)
    }

    val progreso = if (medicamento.dosisDiariasTotal > 0) {
        (medicamento.tomadasHoy.toFloat() / medicamento.dosisDiariasTotal.toFloat())
            .coerceIn(0f, 1f)
    } else {
        0f
    }

    val textoEstado = when {
        tomada -> "Tomada"
        omitida -> "Omitida"
        else -> "Pendiente"
    }

    val textoBoton = when {
        tomada -> "Dosis registrada"
        omitida -> "Dosis omitida"
        else -> "Registrar dosis"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = BorderStroke(1.dp, Color(0xFFE3EAF1)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colorEstado.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Medication,
                        contentDescription = null,
                        tint = colorEstado,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = medicamento.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "${medicamento.dosis} ${formatearUnidadDosis(medicamento.dosis, medicamento.unidadDosis.orEmpty())} · ${medicamento.horario}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF647586),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = colorEstado.copy(alpha = 0.10f)
                ) {
                    Text(
                        text = textoEstado,
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorEstado
                    )
                }
                if (mostrarMenuFinalizar) {
                    Box {
                        IconButton(
                            onClick = { menuFinalizarAbierto = true },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Opciones del medicamento",
                                tint = Color(0xFF647586)
                            )
                        }

                        DropdownMenu(
                            expanded = menuFinalizarAbierto,
                            onDismissRequest = { menuFinalizarAbierto = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Finalizar seguimiento",
                                        color = Color(0xFFD64545)
                                    )
                                },
                                onClick = {
                                    menuFinalizarAbierto = false
                                    confirmarFinalizacion = true
                                }
                            )
                        }
                    }
                }

            }

            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progreso de hoy",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF647586)
                    )

                    Text(
                        text = "${medicamento.tomadasHoy} de ${medicamento.dosisDiariasTotal} dosis",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colorEstado
                    )
                }

                LinearProgressIndicator(
                    progress = { progreso },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = colorEstado,
                    trackColor = Color(0xFFEAF0F5)
                )
            }


            if (confirmarFinalizacion) {
                AlertDialog(
                    onDismissRequest = { confirmarFinalizacion = false },
                    title = { Text("Finalizar seguimiento") },
                    text = {
                        Text("¿Deseas finalizar el seguimiento de ${medicamento.nombre}? Se cancelarán sus dosis pendientes y se conservará el historial. No suspendas medicamentos prescritos sin consultar a un profesional de salud.")
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            confirmarFinalizacion = false
                            medicamento.tratamientoMedicamentoId?.let {
                                onFinalizar(it)
                            }
                        }) {
                            Text("Finalizar", color = Color(0xFFD64545))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            confirmarFinalizacion = false
                        }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            Button(
                onClick = { onRegistrarDosis(medicamento.id) },
                enabled = pendiente,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0866E8),
                    contentColor = Color.White,
                    disabledContainerColor = colorEstado.copy(alpha = 0.10f),
                    disabledContentColor = colorEstado
                )
            ) {
                Icon(
                    imageVector = when {
                        tomada -> Icons.Rounded.CheckCircle
                        omitida -> Icons.Rounded.Warning
                        else -> Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = textoBoton,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}


private fun formatearUnidadDosis(cantidad: String, unidad: String): String {
    val singular = cantidad.toDoubleOrNull() == 1.0

    return when (unidad.trim().lowercase()) {
        "comprimido", "comprimidos" ->
            if (singular) "comprimido" else "comprimidos"
        "capsula", "capsulas", "cápsula", "cápsulas" ->
            if (singular) "cápsula" else "cápsulas"
        "tableta", "tabletas" ->
            if (singular) "tableta" else "tabletas"
        else -> unidad
    }
}

private fun formatearTelefono(telefono: String): String {
    val limpio = telefono.trim().replace(Regex("[\\s()-]"), "")

    val numero = when {
        limpio.matches(Regex("9[0-9]{8}")) -> limpio
        limpio.matches(Regex("\\+569[0-9]{8}")) -> limpio.removePrefix("+56")
        limpio.matches(Regex("569[0-9]{8}")) -> limpio.removePrefix("56")
        else -> return telefono
    }

    return "+56 ${numero.take(1)} ${numero.substring(1, 5)} ${numero.substring(5)}"
}
