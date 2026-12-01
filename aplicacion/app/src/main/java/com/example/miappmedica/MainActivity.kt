package com.example.miappmedica

 // Imports necesarios para el código :P

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.miappmedica.ui.AdminSessionScreen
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
    val dosisDiariasTotal: Int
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
    val fueTomada: Boolean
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
            MaterialTheme {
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
                                    navController.navigate("contenedor_principal/${paciente.nombre}/${paciente.edad}/${paciente.tipoSangre}/${paciente.alergias}/${paciente.telefonoPropio}/${paciente.contactoEmergencia}") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                },
                                onIrARegistro = {
                                    navController.navigate("registro")
                                },
                                onIrAAdmin = {
                                    navController.navigate("admin_session")
                                }
                            )
                        }

                        // RUTA 2: REGISTRO DE NUEVO USUARIO
                        composable("registro") {
                            PantallaRegistro(
                                onRegistroExitoso = { paciente ->
                                    navController.navigate("contenedor_principal/${paciente.nombre}/${paciente.edad}/${paciente.tipoSangre}/${paciente.alergias}/${paciente.telefonoPropio}/${paciente.contactoEmergencia}") {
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
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // RUTA 4: MÓDULO DE ADMINISTRADOR
                        composable("admin_session") {
                            AdminSessionScreen(
                                onCerrarSesion = {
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

// ==========================================
// PANTALLA 1: LOGIN
// ==========================================
@Composable
fun PantallaLogin(
    onLoginExitoso: (DatosPaciente) -> Unit,
    onIrARegistro: () -> Unit,
    onIrAAdmin: () -> Unit
) {
    val context = LocalContext.current
    val sharedPref = remember { context.getSharedPreferences("datos_medicos_pref", Context.MODE_PRIVATE) }

    var usuarioInput by remember { mutableStateOf("") }
    var contrasenaInput by remember { mutableStateOf("") }
    var mensajeError by remember { mutableStateOf("") }
    var usuarioNoExiste by remember { mutableStateOf(false) }

    var mostrarDialogoAdminClave by remember { mutableStateOf(false) }
    var claveAdminInput by remember { mutableStateOf("") }
    var errorClaveAdmin by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AzulSuperficie)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Banner principal con imagen de farmacia (sin círculo)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.farmacia),
                    contentDescription = "Farmacia y atención médica",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Capa oscura sutil para que el texto blanco resalte y se lea bien
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Tu salud al día",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Control de medicamentos y ficha médica",
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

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
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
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
                        usuarioNoExiste = false
                        mensajeError = ""
                    },
                    label = { Text("Nombre de Usuario") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = contrasenaInput,
                    onValueChange = {
                        contrasenaInput = it
                        usuarioNoExiste = false
                        mensajeError = ""
                    },
                    label = { Text("Contraseña") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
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
                            mensajeError = "Por favor completa ambos campos"
                            usuarioNoExiste = false
                        } else {
                            val guardadoExiste = sharedPref.contains("nombre")
                            val nombreGuardado = sharedPref.getString("nombre", "") ?: ""
                            val contrasenaGuardada = sharedPref.getString("contrasena", "") ?: ""

                            if (guardadoExiste && (usuarioInput.equals(nombreGuardado, ignoreCase = true)) && contrasenaInput == contrasenaGuardada) {
                                val pacienteCargado = DatosPaciente(
                                    nombre = nombreGuardado,
                                    edad = sharedPref.getString("edad", "No especificada") ?: "No especificada",
                                    tipoSangre = sharedPref.getString("tipoSangre", "No especificado") ?: "No especificado",
                                    alergias = sharedPref.getString("alergias", "Ninguna") ?: "Ninguna",
                                    telefonoPropio = sharedPref.getString("telefonoPropio", "Sin registro") ?: "Sin registro",
                                    contactoEmergencia = sharedPref.getString("contactoEmergencia", "Sin registro") ?: "Sin registro"
                                )
                                onLoginExitoso(pacienteCargado)
                            } else {
                                mensajeError = "Usuario no registrado o credenciales incorrectas."
                                usuarioNoExiste = true
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal)
                ) {
                    Text("Iniciar Sesión", fontWeight = FontWeight.Bold)
                }

                if (usuarioNoExiste) {
                    Button(
                        onClick = onIrARegistro,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(45.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VerdeExito)
                    ) {
                        Text("Ir a Registrarse Ahora")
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

        TextButton(onClick = { mostrarDialogoAdminClave = true }) {
            Text("Acceso Administrador", color = TextoGris)
        }
    }

    if (mostrarDialogoAdminClave) {
        AlertDialog(
            onDismissRequest = {
                mostrarDialogoAdminClave = false
                errorClaveAdmin = false
                claveAdminInput = ""
            },
            title = { Text("Acceso Administrador") },
            text = {
                Column {
                    Text("Ingresa la clave secreta de administrador:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = claveAdminInput,
                        onValueChange = {
                            claveAdminInput = it
                            errorClaveAdmin = false
                        },
                        label = { Text("Contraseña Admin") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = errorClaveAdmin
                    )
                    if (errorClaveAdmin) {
                        Text(
                            text = "Clave incorrecta",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (claveAdminInput == "admin123") {
                            mostrarDialogoAdminClave = false
                            claveAdminInput = ""
                            onIrAAdmin()
                        } else {
                            errorClaveAdmin = true
                        }
                    }
                ) {
                    Text("Ingresar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        mostrarDialogoAdminClave = false
                        claveAdminInput = ""
                        errorClaveAdmin = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// ==========================================
// PANTALLA 2: REGISTRO DE PACIENTE
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaRegistro(
    onRegistroExitoso: (DatosPaciente) -> Unit,
    onVolverALogin: () -> Unit
) {
    val context = LocalContext.current
    val sharedPref = remember { context.getSharedPreferences("datos_medicos_pref", Context.MODE_PRIVATE) }

    val opcionesSangre = remember {
        listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "No lo sé")
    }

    var nombreCompleto by remember { mutableStateOf("") }
    var edad by remember { mutableStateOf("") }
    var tipoSangre by remember { mutableStateOf("") }
    var menuSangreExpandido by remember { mutableStateOf(false) }
    var alergias by remember { mutableStateOf("") }
    var telefonoPropio by remember { mutableStateOf("") }
    var contactoEmergencia by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var mostrarContrasena by remember { mutableStateOf(false) }
    var mensajeError by remember { mutableStateOf("") }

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
            // Encabezado con ícono médico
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

            // Tarjeta 1: Datos personales y clínicos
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
                        onValueChange = { input ->
                            if (input.all { char -> char.isLetter() || char.isWhitespace() }) {
                                nombreCompleto = input
                                mensajeError = ""
                            }
                        },
                        label = { Text("Nombre completo") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFF486581))
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = edad,
                            onValueChange = { input ->
                                if (input.all { char -> char.isDigit() } && input.length <= 3) {
                                    edad = input
                                    mensajeError = ""
                                }
                            },
                            label = { Text("Edad") },
                            placeholder = { Text("5 - 100") },
                            supportingText = { Text("5 a 100 años") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Cake, contentDescription = null, tint = Color(0xFF486581))
                            },
                            shape = formaCampo,
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        ExposedDropdownMenuBox(
                            expanded = menuSangreExpandido,
                            onExpandedChange = { menuSangreExpandido = !menuSangreExpandido },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = tipoSangre,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Sangre") },
                                placeholder = { Text("Elegir") },
                                supportingText = { Text("8 tipos o No sé") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuSangreExpandido)
                                },
                                shape = formaCampo,
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                                singleLine = true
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
                                            mensajeError = ""
                                        }
                                    )
                                }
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
                        singleLine = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tarjeta 2: Contacto y acceso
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
                        onValueChange = { input ->
                            if (input.all { char -> char.isDigit() } && input.length <= 9) {
                                telefonoPropio = input
                                mensajeError = ""
                            }
                        },
                        label = { Text("Tu teléfono") },
                        prefix = { Text("+56 ") },
                        supportingText = { Text("Solo números, sin código de país") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = Color(0xFF486581))
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    OutlinedTextField(
                        value = contactoEmergencia,
                        onValueChange = { input ->
                            if (input.all { char -> char.isDigit() } && input.length <= 9) {
                                contactoEmergencia = input
                                mensajeError = ""
                            }
                        },
                        label = { Text("Contacto de emergencia") },
                        prefix = { Text("+56 ") },
                        supportingText = { Text("Solo números, sin código de país") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Emergency, contentDescription = null, tint = Color(0xFF486581))
                        },
                        shape = formaCampo,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = { input ->
                            if (input.length <= 5) {
                                contrasena = input
                                mensajeError = ""
                            }
                        },
                        label = { Text("Contraseña") },
                        supportingText = { Text("${contrasena.length}/5 caracteres") },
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
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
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
                    val edadNumero = edad.toIntOrNull()

                    when {
                        nombreCompleto.isBlank() -> {
                            mensajeError = "Por favor ingresa tu nombre completo"
                        }
                        edad.isNotBlank() && (edadNumero == null || edadNumero !in 5..100) -> {
                            mensajeError = "La edad debe estar entre 5 y 100 años"
                        }
                        contrasena.length != 5 -> {
                            mensajeError = "La contraseña debe tener exactamente 5 caracteres"
                        }
                        else -> {
                            val edadTexto = if (edadNumero != null) "$edadNumero años" else "No especificada"
                            val sangreTexto = if (tipoSangre.isNotBlank()) tipoSangre else "No lo sé"
                            val alergiasTexto = if (alergias.isNotBlank()) alergias else "Ninguna"

                            val telPropioLimpio = telefonoPropio.removePrefix("+56").trim()
                            val telEmergenciaLimpio = contactoEmergencia.removePrefix("+56").trim()

                            val telPropioTexto = if (telPropioLimpio.isNotBlank()) "+56 $telPropioLimpio" else "Sin registro"
                            val telEmergenciaTexto = if (telEmergenciaLimpio.isNotBlank()) "+56 $telEmergenciaLimpio" else "Sin registro"

                            sharedPref.edit().apply {
                                putString("nombre", nombreCompleto.trim())
                                putString("edad", edadTexto)
                                putString("tipoSangre", sangreTexto)
                                putString("alergias", alergiasTexto)
                                putString("telefonoPropio", telPropioTexto)
                                putString("contactoEmergencia", telEmergenciaTexto)
                                putString("contrasena", contrasena)
                                apply()
                            }

                            val nuevoPaciente = DatosPaciente(
                                nombre = nombreCompleto.trim(),
                                edad = edadTexto,
                                tipoSangre = sangreTexto,
                                alergias = alergiasTexto,
                                telefonoPropio = telPropioTexto,
                                contactoEmergencia = telEmergenciaTexto
                            )
                            onRegistroExitoso(nuevoPaciente)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal)
            ) {
                Text(
                    text = "Registrar y Guardar Ficha",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            TextButton(onClick = onVolverALogin) {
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
// ==========================================
// CONTENEDOR PRINCIPAL
// ==========================================
@Composable
fun ContenedorPrincipal(
    datosPaciente: DatosPaciente,
    onCerrarSesion: () -> Unit
) {
    val context = LocalContext.current
    val sharedPref = remember { context.getSharedPreferences("datos_medicos_pref", Context.MODE_PRIVATE) }
    val gson = remember { Gson() }

    val navControllerInterno = rememberNavController()
    val itemsNavegacion = listOf(
        PantallaNavegacion.Medicamentos,
        PantallaNavegacion.Perfil,
        PantallaNavegacion.Historial
    )

    var listaMedicamentos by remember {
        val jsonMed = sharedPref.getString("lista_medicamentos", null)
        val tipoLista = object : TypeToken<List<Medicamento>>() {}.type
        val medicamentosGuardados: List<Medicamento> = if (jsonMed != null) {
            gson.fromJson(jsonMed, tipoLista)
        } else emptyList()

        mutableStateOf(medicamentosGuardados)
    }

    var historialDosis by remember {
        val jsonHist = sharedPref.getString("lista_historial", null)
        val tipoLista = object : TypeToken<List<RegistroHistorial>>() {}.type
        val historialGuardado: List<RegistroHistorial> = if (jsonHist != null) {
            gson.fromJson(jsonHist, tipoLista)
        } else emptyList()

        mutableStateOf(historialGuardado)
    }

    fun guardarListasEnDisco(meds: List<Medicamento>, hist: List<RegistroHistorial>) {
        val jsonMeds = gson.toJson(meds)
        val jsonHist = gson.toJson(hist)
        sharedPref.edit().apply {
            putString("lista_medicamentos", jsonMeds)
            putString("lista_historial", jsonHist)
            apply()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navControllerInterno.currentBackStackEntryAsState()
                val rutaActual = navBackStackEntry?.destination?.route

                itemsNavegacion.forEach { pantalla ->
                    NavigationBarItem(
                        icon = { Icon(pantalla.icono, contentDescription = pantalla.titulo) },
                        label = { Text(pantalla.titulo) },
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
                        }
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
                    onAgregarMedicamento = { nuevo ->
                        val nuevaLista = listaMedicamentos + nuevo
                        listaMedicamentos = nuevaLista
                        guardarListasEnDisco(nuevaLista, historialDosis)
                    },
                    onRegistrarDosis = { medId ->
                        var medEncontrado: Medicamento? = null
                        val nuevaListaMeds = listaMedicamentos.map {
                            if (it.id == medId && it.tomadasHoy < it.dosisDiariasTotal) {
                                medEncontrado = it
                                it.copy(tomadasHoy = it.tomadasHoy + 1)
                            } else it
                        }
                        listaMedicamentos = nuevaListaMeds

                        var nuevoHistorial = historialDosis
                        medEncontrado?.let { med ->
                            val horaActual = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                            val nuevoRegistro = RegistroHistorial(
                                id = (historialDosis.maxOfOrNull { h -> h.id } ?: 0) + 1,
                                fecha = "Hoy",
                                medicamento = "${med.nombre} ${med.dosis}",
                                dosis = "1 Dosis",
                                horaRegistrada = horaActual,
                                fueTomada = true
                            )
                            nuevoHistorial = listOf(nuevoRegistro) + historialDosis
                            historialDosis = nuevoHistorial
                        }

                        guardarListasEnDisco(nuevaListaMeds, nuevoHistorial)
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

                    ItemPerfil(label = "Teléfono Personal", valor = datosPaciente.telefonoPropio)
                    HorizontalDivider(color = Color(0xFFF0F4F8))
                    ItemPerfil(label = "Contacto Emergencia", valor = datosPaciente.contactoEmergencia)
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Historial de Dosis Tomadas",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        if (historialDosis.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aún no hay registros en el historial.\nMarca tus dosis en la pantalla principal para verlas reflejadas aquí.",
                    textAlign = TextAlign.Center,
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(historialDosis) { registro ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = registro.medicamento, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${registro.fecha} • ${registro.horaRegistrada}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                            Text(text = registro.dosis, color = VerdeExito, fontWeight = FontWeight.Bold)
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
    onAgregarMedicamento: (Medicamento) -> Unit,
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
            1 -> listaMedicamentos.filter { it.tomadasHoy < it.dosisDiariasTotal }
            2 -> listaMedicamentos.filter { it.tomadasHoy >= it.dosisDiariasTotal }
            else -> listaMedicamentos
        }
    }

    val pendientesCount = listaMedicamentos.count { it.tomadasHoy < it.dosisDiariasTotal }
    val completadosCount = listaMedicamentos.count { it.tomadasHoy >= it.dosisDiariasTotal }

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
                bottom = 100.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Tarjeta de adherencia
            item(key = "adherencia") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Adherencia de Hoy",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF102A43)
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (progresoObjetivo >= 1f && totalDosisDelDia > 0) {
                                    VerdeExito.copy(alpha = 0.14f)
                                } else {
                                    AzulPrincipal.copy(alpha = 0.12f)
                                }
                            ) {
                                Text(
                                    text = "$porcentajeMostrado%",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (progresoObjetivo >= 1f && totalDosisDelDia > 0) {
                                        VerdeExito
                                    } else {
                                        AzulPrincipal
                                    }
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progresoAnimado },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape),
                            color = VerdeExito,
                            trackColor = Color(0xFFE4E7EB)
                        )

                        Text(
                            text = if (totalDosisDelDia > 0) {
                                "$totalTomadas de $totalDosisDelDia dosis registradas hoy"
                            } else {
                                "Agrega un medicamento para comenzar tu seguimiento"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF486581)
                        )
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
                onDismiss = { mostrarDialogo = false },
                onGuardar = { nuevoNombre, nuevaDosis, nuevoHorario, totalDosis ->
                    val nuevoId = (listaMedicamentos.maxOfOrNull { it.id } ?: 0) + 1
                    val nuevoMed = Medicamento(
                        id = nuevoId,
                        nombre = nuevoNombre,
                        dosis = nuevaDosis,
                        horario = nuevoHorario,
                        tomadasHoy = 0,
                        dosisDiariasTotal = totalDosis
                    )
                    onAgregarMedicamento(nuevoMed)
                    mostrarDialogo = false
                }
            )
        }
    }
}
@Composable
fun DialogoAgregarMedicamento(
    onDismiss: () -> Unit,
    onGuardar: (String, String, String, Int) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var dosis by remember { mutableStateOf("") }
    var horario by remember { mutableStateOf("") }
    var totalDosisStr by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar Medicamento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre (ej. Paracetamol)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = dosis,
                    onValueChange = { dosis = it },
                    label = { Text("Dosis (ej. 500mg)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = horario,
                    onValueChange = { horario = it },
                    label = { Text("Horario (ej. Cada 8 hrs)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = totalDosisStr,
                    onValueChange = { input ->
                        if (input.all { char -> char.isDigit() }) {
                            totalDosisStr = input
                        }
                    },
                    label = { Text("Dosis por día (ej. 3)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nombre.isNotBlank() && dosis.isNotBlank()) {
                        val total = totalDosisStr.toIntOrNull() ?: 1
                        onGuardar(nombre, dosis, horario, total)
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
    onRegistrarDosis: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val completado = medicamento.tomadasHoy >= medicamento.dosisDiariasTotal
    val colorEstado = if (completado) VerdeExito else AzulPrincipal

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (completado) Color(0xFFF3FBF6) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Borde lateral izquierdo indicador de estado
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(colorEstado)
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Contenedor de ícono con fondo suave
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(colorEstado.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Medication,
                        contentDescription = null,
                        tint = colorEstado,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Información del medicamento
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = medicamento.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1A1C1E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "${medicamento.dosis} mg • Cada ${medicamento.horario} h",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF5A6068),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = if (completado) {
                            "Completado hoy (${medicamento.tomadasHoy}/${medicamento.dosisDiariasTotal})"
                        } else {
                            "Dosis hoy: ${medicamento.tomadasHoy} de ${medicamento.dosisDiariasTotal}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colorEstado,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Acción para registrar dosis
                IconButton(
                    onClick = { onRegistrarDosis(medicamento.id) },
                    enabled = !completado
                ) {
                    Icon(
                        imageVector = if (completado) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (completado) "Dosis completada" else "Registrar dosis",
                        tint = colorEstado,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}