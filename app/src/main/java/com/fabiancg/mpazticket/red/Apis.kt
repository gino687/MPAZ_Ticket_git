package com.fabiancg.mpazticket.red

import com.fabiancg.mpazticket.Ticket
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Streaming
import java.util.concurrent.TimeUnit

/** Token de la sesión actual (lo entrega el login y se envía en cada petición). */
object SesionApi {
    @Volatile var token: String? = null
}

/** Microservicio de usuarios (usuarios-service). */
interface UsuariosApi {
    @POST("api/auth/login") suspend fun login(@Body datos: LoginSolicitud): SesionDto
    @GET("api/usuarios") suspend fun usuarios(): List<UsuarioDto>
    @POST("api/usuarios/importar") suspend fun importarUsuarios(@Body lista: List<UsuarioImportar>): ResultadoImportacion
}

/** Microservicio de tickets (tickets-service). Las reglas de negocio y los permisos se aplican en el servidor. */
interface TicketsApi {
    @GET("api/tickets") suspend fun listar(): List<Ticket>
    @POST("api/tickets") suspend fun crear(@Body datos: SolicitudCrear): Ticket
    @PATCH("api/tickets/{id}/prioridad") suspend fun priorizar(@Path("id") id: Int, @Body datos: SolicitudPrioridad): Ticket
    @PATCH("api/tickets/{id}/asignacion") suspend fun asignar(@Path("id") id: Int, @Body datos: SolicitudAsignacion): Ticket
    @PATCH("api/tickets/{id}/estado") suspend fun cambiarEstado(@Path("id") id: Int, @Body datos: SolicitudEstado): Ticket
    @POST("api/tickets/{id}/comentarios") suspend fun comentar(@Path("id") id: Int, @Body datos: SolicitudComentario): Ticket
    @PUT("api/tickets/{id}/avance") suspend fun registrarAvance(@Path("id") id: Int, @Body datos: SolicitudAvance): Ticket
    @POST("api/tickets/{id}/evidencias") suspend fun agregarEvidencia(@Path("id") id: Int, @Body datos: SolicitudEvidencia): Ticket
    @POST("api/tickets/importar") suspend fun importarTickets(@Body lista: List<Ticket>): ResultadoImportacion
}

/** Fotografías (se guardan en la base de datos del servidor). */
interface ArchivosApi {
    @POST("api/archivos") suspend fun subir(@Body cuerpo: RequestBody): RefArchivo
    @Streaming @GET("api/archivos/{id}") suspend fun descargar(@Path("id") id: Long): ResponseBody
}

class Apis(val usuarios: UsuariosApi, val tickets: TicketsApi, val archivos: ArchivosApi)

/** Crea los clientes Retrofit. Los tiempos son largos porque el plan gratuito de Render "despierta" lento. */
fun crearApis(): Apis {
    val cliente = OkHttpClient.Builder()
        .connectTimeout(40, TimeUnit.SECONDS)
        .readTimeout(70, TimeUnit.SECONDS)
        .writeTimeout(70, TimeUnit.SECONDS)
        .addInterceptor { cadena ->
            val token = SesionApi.token
            val pedido = if (token == null) cadena.request()
            else cadena.request().newBuilder().header("Authorization", "Bearer $token").build()
            cadena.proceed(pedido)
        }
        .build()

    fun retrofit(url: String) = Retrofit.Builder()
        .baseUrl(url).client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val usuarios = retrofit(ApiConfig.URL_USUARIOS)
    val tickets = retrofit(ApiConfig.URL_TICKETS)
    return Apis(usuarios.create(UsuariosApi::class.java), tickets.create(TicketsApi::class.java), tickets.create(ArchivosApi::class.java))
}
