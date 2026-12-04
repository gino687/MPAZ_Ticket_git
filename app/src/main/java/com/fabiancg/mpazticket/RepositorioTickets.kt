package com.fabiancg.mpazticket

import android.content.Context
import android.widget.Toast
import com.fabiancg.mpazticket.red.Apis
import com.fabiancg.mpazticket.red.FotosRemotas
import com.fabiancg.mpazticket.red.LoginSolicitud
import com.fabiancg.mpazticket.red.MigradorLocal
import com.fabiancg.mpazticket.red.SesionApi
import com.fabiancg.mpazticket.red.SolicitudAsignacion
import com.fabiancg.mpazticket.red.SolicitudAvance
import com.fabiancg.mpazticket.red.SolicitudComentario
import com.fabiancg.mpazticket.red.SolicitudCrear
import com.fabiancg.mpazticket.red.SolicitudEstado
import com.fabiancg.mpazticket.red.SolicitudEvidencia
import com.fabiancg.mpazticket.red.SolicitudPrioridad
import com.fabiancg.mpazticket.red.crearApis
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.File
import java.io.IOException

/**
 * Repositorio de tickets conectado a los microservicios Spring Boot (API REST con Retrofit).
 *
 * Ya NO guarda los datos en el teléfono: la base de datos central (Neon) es la única fuente. La lista de tickets vive
 * en memoria (StateFlow) para que las pantallas se actualicen al instante; cada acción se envía al servidor y la
 * respuesta reemplaza al ticket. Las reglas de negocio y los permisos por rol los aplica el servidor.
 *
 * Las acciones (priorizar, asignar, etc.) se envían una tras otra, en el mismo orden en que ocurren.
 * Si una falla se muestra un aviso (Toast) y se vuelve a cargar la lista desde el servidor.
 */
object RepositorioTickets {
    /** Usuarios del sistema (se cargan al iniciar sesión). */
    var usuarios: List<Usuario> = emptyList()
        private set

    private val _tickets = MutableStateFlow<List<Ticket>>(emptyList())
    val tickets: StateFlow<List<Ticket>> = _tickets

    private var apis: Apis? = null
    private var contexto: Context? = null
    private var alcance: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var sincronizar = true
    private var sincronizacion: Job? = null
    private val cola = Mutex()

    /** Último aviso mostrado al usuario (lo leen las pruebas). */
    internal var ultimoAviso: String? = null

    private const val SEGUNDOS_ENTRE_ACTUALIZACIONES = 30L

    /** Prepara los clientes Retrofit. Se llama una vez al abrir la app (ver MainActivity). No hace llamadas de red. */
    fun iniciar(contexto: Context) {
        if (apis != null) return
        this.contexto = contexto.applicationContext
        this.alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        this.sincronizar = true
        this.apis = crearApis()
    }

    /** Igual que [iniciar] pero con clientes entregados desde afuera (las pruebas usan un servidor falso en memoria). */
    internal fun iniciarCon(apis: Apis, alcance: CoroutineScope, contexto: Context? = null, sincronizar: Boolean = false) {
        this.apis = apis
        this.alcance = alcance
        this.contexto = contexto
        this.sincronizar = sincronizar
    }

    internal fun reiniciarParaPruebas() {
        sincronizacion?.cancel(); sincronizacion = null
        apis = null; contexto = null
        usuarios = emptyList(); _tickets.value = emptyList()
        SesionApi.token = null; ultimoAviso = null
    }

    // ------------------------------------------------------------------ sesión
    fun usuario(id: Int?): Usuario? = usuarios.firstOrNull { it.id == id }

    /**
     * Inicia sesión en el servidor. Devuelve el usuario, o null si usuario o clave son incorrectos.
     * Si no hay conexión lanza IOException. Al entrar descarga los usuarios y los tickets.
     */
    suspend fun autenticar(usuario: String, clave: String): Usuario? {
        val a = apis ?: throw IllegalStateException("RepositorioTickets no fue iniciado")
        val sesion = try {
            a.usuarios.login(LoginSolicitud(usuario.trim().lowercase(), clave))
        } catch (e: HttpException) {
            if (e.code() == 401) return null else throw e
        }
        SesionApi.token = sesion.token
        try {
            usuarios = a.usuarios.usuarios().map { it.aUsuario() }
            _tickets.value = a.tickets.listar()
        } catch (e: Exception) {
            SesionApi.token = null
            throw e
        }
        iniciarSincronizacion()
        if (sesion.usuario.rol == Rol.ADMINISTRADOR) migrarDatosLocales()
        return sesion.usuario.aUsuario()
    }

    fun cerrarSesion() {
        sincronizacion?.cancel(); sincronizacion = null
        SesionApi.token = null
        _tickets.value = emptyList()
        usuarios = emptyList()
    }

    /** Vuelve a pedir los tickets al servidor. */
    suspend fun refrescar() {
        val a = apis ?: return
        cola.withLock { _tickets.value = a.tickets.listar() }
    }

    private fun iniciarSincronizacion() {
        if (!sincronizar) return
        sincronizacion?.cancel()
        sincronizacion = alcance.launch {
            while (isActive) {
                delay(SEGUNDOS_ENTRE_ACTUALIZACIONES * 1000)
                try { refrescar() } catch (e: CancellationException) { throw e } catch (e: Exception) { /* se reintenta */ }
            }
        }
    }

    private fun migrarDatosLocales() {
        val a = apis ?: return
        val c = contexto ?: return
        alcance.launch {
            try {
                MigradorLocal.ejecutar(c, a)?.let { avisar(it); refrescar() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar("No se pudieron migrar los datos locales: ${mensajeDe(e)}")
            }
        }
    }

    // ------------------------------------------------------------------ operaciones
    /** Crea el ticket en el servidor (sube antes las fotos). Lanza excepción si falla. */
    suspend fun crear(
        titulo: String, desc: String, cat: Categoria, sub: String, ubic: String, fotos: List<String>
    ): Ticket = cola.withLock {
        val a = apis ?: throw IllegalStateException("RepositorioTickets no fue iniciado")
        val refs = fotos.map { FotosRemotas.subir(a.archivos, it) }
        val t = a.tickets.crear(SolicitudCrear(titulo, desc, cat, sub, ubic, refs))
        reemplazar(t)
        t
    }

    fun priorizar(id: Int, cat: Categoria, prio: Prioridad) =
        ejecutar { it.tickets.priorizar(id, SolicitudPrioridad(cat, prio)) }

    fun asignar(id: Int, resp: Usuario) =
        ejecutar { it.tickets.asignar(id, SolicitudAsignacion(resp.id)) }

    fun cambiarEstado(id: Int, nuevo: Estado) =
        ejecutar { it.tickets.cambiarEstado(id, SolicitudEstado(nuevo)) }

    fun comentar(id: Int, texto: String) =
        ejecutar { it.tickets.comentar(id, SolicitudComentario(texto)) }

    fun registrarAvance(id: Int, acciones: String, materiales: String) =
        ejecutar { it.tickets.registrarAvance(id, SolicitudAvance(acciones, materiales)) }

    fun agregarEvidencia(id: Int, ruta: String) =
        ejecutar { a -> a.tickets.agregarEvidencia(id, SolicitudEvidencia(FotosRemotas.subir(a.archivos, ruta))) }

    /** Archivo para mostrar una foto (local, o descargado del servidor si es una referencia "archivo:<id>"). */
    suspend fun archivoLocal(ref: String): File? = FotosRemotas.archivoLocal(contexto, apis?.archivos, ref)

    // ------------------------------------------------------------------ internos
    private fun ejecutar(bloque: suspend (Apis) -> Ticket) {
        val a = apis ?: return
        alcance.launch {
            cola.withLock {
                try {
                    reemplazar(bloque(a))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    avisar(mensajeDe(e))
                    try { _tickets.value = a.tickets.listar() } catch (x: CancellationException) { throw x } catch (x: Exception) { }
                }
            }
        }
    }

    private fun reemplazar(t: Ticket) {
        _tickets.update { lista -> if (lista.any { it.id == t.id }) lista.map { if (it.id == t.id) t else it } else lista + t }
    }

    private fun avisar(texto: String) {
        ultimoAviso = texto
        contexto?.let { Toast.makeText(it, texto, Toast.LENGTH_LONG).show() }
    }

    /** Mensaje para el usuario según el tipo de error. */
    internal fun mensajeDe(e: Throwable): String = when (e) {
        is HttpException -> mensajeDelServidor(e)
        is IOException -> "Sin conexión con el servidor. Revise su internet e intente de nuevo."
        else -> "Ocurrió un error inesperado."
    }

    private fun mensajeDelServidor(e: HttpException): String {
        if (e.code() == 401) return "Su sesión venció. Cierre sesión y vuelva a ingresar."
        val cuerpo = try { e.response()?.errorBody()?.string() } catch (x: Exception) { null }
        val mensaje = try { JsonParser.parseString(cuerpo).asJsonObject.get("message")?.asString } catch (x: Exception) { null }
        return mensaje?.takeIf { it.isNotBlank() } ?: "El servidor respondió con error (${e.code()})."
    }
}
