package com.example.miappmedica.model

data class MetricItem(
    val titulo: String,
    val valor: String,
    val descripcion: String
)

data class UsuarioAdmin(
    val id: String,
    val nombre: String,
    val rol: String,
    val email: String,
    val activo: Boolean
)