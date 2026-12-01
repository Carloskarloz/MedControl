package com.example.miappmedica.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.miappmedica.model.MetricItem
import com.example.miappmedica.model.UsuarioAdmin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSessionScreen(
    onCerrarSesion: () -> Unit
) {
    // Datos de prueba para la interfaz
    val metricas = listOf(
        MetricItem("Pacientes Activos", "148", "92% de adherencia global"),
        MetricItem("Alertas de Stock", "5", "Medicamentos bajo el mínimo"),
        MetricItem("Dosis Omitidas", "12", "Registradas hoy")
    )

    val listaUsuarios = remember {
        mutableStateListOf(
            UsuarioAdmin("1", "Carlos Amigo", "Administrador", "carlos@medcontrol.cl", true),
            UsuarioAdmin("2", "Tomás Huerta", "Paciente", "tomas@medcontrol.cl", true),
            UsuarioAdmin("3", "Maximiliano Urzua", "Personal Salud", "max@medcontrol.cl", true)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel de Administración", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sección de Métricas Generales
            item {
                Text(
                    text = "Resumen del Sistema",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(metricas) { metrica ->
                TarjetaMetrica(metrica)
            }

            // Sección de Gestión de Usuarios
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Gestión de Usuarios (RBAC)",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(listaUsuarios) { usuario ->
                TarjetaUsuarioAdmin(usuario)
            }

            // Botón de Cerrar Sesión
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onCerrarSesion,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cerrar Sesión de Administrador")
                }
            }
        }
    }
}

@Composable
fun TarjetaMetrica(metrica: MetricItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = metrica.titulo, fontSize = 14.sp, color = Color.Gray)
            Text(text = metrica.valor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(text = metrica.descripcion, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
fun TarjetaUsuarioAdmin(usuario: UsuarioAdmin) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = usuario.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(text = "${usuario.rol} • ${usuario.email}", fontSize = 12.sp, color = Color.Gray)
            }
            Text(
                text = if (usuario.activo) "Activo" else "Inactivo",
                color = if (usuario.activo) Color(0xFF2E7D32) else Color.Red,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}