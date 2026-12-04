package com.example.miappmedica

import android.content.Context
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

private const val BASE_URL = "http://127.0.0.1:8080/"
private const val PREFERENCIAS = "datos_medicos_pref"
private const val CLAVE_TOKEN = "jwt_token"

// AUTENTICACION Y REGISTRO

data class RegistroUsuarioRequest(
    val nombre: String,
    val email: String,
    val password: String
)

data class LoginRequestApi(
    val email: String,
    val password: String
)

data class LoginResponseApi(
    val token: String,
    val tipo: String,
    val email: String,
    val rol: String
)

data class RegistroPacienteRequest(
    val fechaNacimiento: String,
    val telefono: String,
    val alergias: String
)

data class UsuarioPacienteApi(
    val id: Long? = null,
    val nombre: String? = null,
    val email: String? = null,
    val rol: String? = null,
    val activo: Boolean? = null
)

data class PacienteResponseApi(
    val id: Long? = null,
    val usuario: UsuarioPacienteApi? = null,
    val fechaNacimiento: String? = null,
    val telefono: String? = null,
    val alergias: String? = null
)

// TRATAMIENTOS

data class TratamientoApi(
    val id: Long = 0,
    val nombre: String? = null,
    val indicaciones: String? = null,
    val fechaInicio: String? = null,
    val fechaFin: String? = null,
    val estado: String? = null
)

data class CrearTratamientoRequest(
    val nombre: String,
    val indicaciones: String? = null,
    val fechaInicio: String,
    val fechaFin: String? = null,
    val estado: String = "ACTIVO"
)

// MEDICAMENTOS

data class MedicamentoApi(
    val id: Long = 0,
    val nombre: String? = null,
    val principioActivo: String? = null,
    val presentacion: String? = null,
    val concentracion: String? = null,
    val stock: Int? = null,
    val fechaVencimiento: String? = null,
    val estado: String? = null
)

data class MedicamentoReferenciaApi(
    val id: Long
)

data class TratamientoMedicamentoApi(
    val id: Long = 0,
    val medicamento: MedicamentoApi? = null,
    val dosis: Double? = null,
    val unidadDosis: String? = null,
    val frecuencia: String? = null,
    val instrucciones: String? = null
)

data class CrearTratamientoMedicamentoRequest(
    val medicamento: MedicamentoReferenciaApi,
    val dosis: Double,
    val unidadDosis: String,
    val frecuencia: String,
    val instrucciones: String? = null
)

// HORARIOS DE DOSIS

data class HorarioDosisApi(
    val id: Long = 0,
    val tratamientoMedicamento: TratamientoMedicamentoApi? = null,
    val horaProgramada: String? = null,
    val diasSemana: String? = null,
    val activo: Boolean = false
)

data class CrearHorarioDosisRequest(
    val horaProgramada: String,
    val diasSemana: String,
    val activo: Boolean = true
)

// REGISTROS DE DOSIS

data class RegistroDosisApi(
    val id: Long = 0,
    val horarioDosis: HorarioDosisApi? = null,
    val fechaHoraProgramada: String? = null,
    val fechaHoraReal: String? = null,
    val estado: String? = null
)

data class CrearDosisRequest(
    val fechaHoraProgramada: String
)

// API REST

interface MedControlApi {

    @POST("api/tratamiento-medicamentos/{id}/finalizar")
    suspend fun finalizarSeguimiento(
        @Path("id") tratamientoMedicamentoId: Long
    ): Response<Unit>

    @POST("api/usuarios")
    suspend fun registrarUsuario(
        @Body solicitud: RegistroUsuarioRequest
    ): Response<Any>

    @POST("api/auth/login")
    suspend fun iniciarSesion(
        @Body solicitud: LoginRequestApi
    ): Response<LoginResponseApi>

    @POST("api/pacientes")
    suspend fun registrarPaciente(
        @Body solicitud: RegistroPacienteRequest
    ): Response<PacienteResponseApi>

    @GET("api/pacientes/me")
    suspend fun obtenerMiFicha(): Response<PacienteResponseApi>

    @GET("api/tratamientos/me")
    suspend fun obtenerMisTratamientos(): Response<List<TratamientoApi>>

    @POST("api/tratamientos")
    suspend fun crearTratamiento(
        @Body solicitud: CrearTratamientoRequest
    ): Response<TratamientoApi>

    @GET("api/medicamentos/disponibles")
    suspend fun obtenerMedicamentosDisponibles(): Response<List<MedicamentoApi>>

    @GET("api/tratamientos/{tratamientoId}/medicamentos")
    suspend fun obtenerMedicamentosTratamiento(
        @Path("tratamientoId") tratamientoId: Long
    ): Response<List<TratamientoMedicamentoApi>>

    @POST("api/tratamientos/{tratamientoId}/medicamentos")
    suspend fun agregarMedicamentoTratamiento(
        @Path("tratamientoId") tratamientoId: Long,
        @Body solicitud: CrearTratamientoMedicamentoRequest
    ): Response<TratamientoMedicamentoApi>

    @GET("api/tratamiento-medicamentos/{id}/horarios")
    suspend fun obtenerHorarios(
        @Path("id") tratamientoMedicamentoId: Long
    ): Response<List<HorarioDosisApi>>

    @POST("api/tratamiento-medicamentos/{id}/horarios")
    suspend fun crearHorario(
        @Path("id") tratamientoMedicamentoId: Long,
        @Body solicitud: CrearHorarioDosisRequest
    ): Response<HorarioDosisApi>

    @GET("api/dosis/me/pendientes")
    suspend fun obtenerDosisPendientes(): Response<List<RegistroDosisApi>>

    @GET("api/dosis/me")
    suspend fun obtenerHistorialDosis(): Response<List<RegistroDosisApi>>

    @POST("api/horarios/{horarioDosisId}/dosis")
    suspend fun crearDosis(
        @Path("horarioDosisId") horarioDosisId: Long,
        @Body solicitud: CrearDosisRequest
    ): Response<RegistroDosisApi>

    @POST("api/dosis/{id}/tomar")
    suspend fun registrarDosisTomada(
        @Path("id") registroDosisId: Long
    ): Response<RegistroDosisApi>

    @POST("api/dosis/{id}/omitir")
    suspend fun registrarDosisOmitida(
        @Path("id") registroDosisId: Long
    ): Response<RegistroDosisApi>
}

// ADMINISTRACION DEL TOKEN JWT

object TokenManager {

    fun guardar(context: Context, token: String) {
        context.applicationContext
            .getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
            .edit()
            .putString(CLAVE_TOKEN, token)
            .apply()
    }

    fun obtener(context: Context): String? {
        return context.applicationContext
            .getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
            .getString(CLAVE_TOKEN, null)
    }

    fun eliminar(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
            .edit()
            .remove(CLAVE_TOKEN)
            .apply()
    }
}

// CLIENTE RETROFIT

object MedControlApiClient {

    fun crear(context: Context): MedControlApi {

        val appContext = context.applicationContext

        val interceptor = Interceptor { chain ->

            val token = TokenManager.obtener(appContext)

            val solicitud = chain.request()
                .newBuilder()
                .apply {
                    if (!token.isNullOrBlank()) {
                        addHeader("Authorization", "Bearer $token")
                    }

                    addHeader("Accept", "application/json")
                }
                .build()

            chain.proceed(solicitud)
        }

        val cliente = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(MedControlApi::class.java)
    }
}
