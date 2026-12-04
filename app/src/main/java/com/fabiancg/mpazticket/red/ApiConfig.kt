package com.fabiancg.mpazticket.red

/**
 * Direcciones de los dos microservicios (Spring Boot).
 *
 * PASO OBLIGATORIO: después de desplegar en Render, reemplace USUARIOS_RENDER y TICKETS_RENDER por las URLs reales
 * de sus servicios (terminan en "/"). Ver backend/README.md.
 *
 * CÓMO VERIFICAR LA CONEXIÓN: con MODO_LOCAL = true la app usa los servicios corriendo en su computador
 * (el emulador ve el PC como 10.0.2.2: usuarios en el puerto 8081 y tickets en el 8082). Si cambia el puerto 8082
 * por 8099 y vuelve a iniciar sesión, el login funciona pero la lista queda vacía y aparece el aviso
 * "Sin conexión con el servidor": eso confirma que la app depende del backend.
 */
object ApiConfig {
    /** true = servicios en su computador (solo emulador). false = servicios en Render. */
    const val MODO_LOCAL = false

    private const val USUARIOS_RENDER = "https://mpaz-usuarios.onrender.com/"
    private const val TICKETS_RENDER = "https://mpaz-tickets.onrender.com/"

    val URL_USUARIOS: String get() = if (MODO_LOCAL) "http://10.0.2.2:8081/" else USUARIOS_RENDER
    val URL_TICKETS: String get() = if (MODO_LOCAL) "http://10.0.2.2:8082/" else TICKETS_RENDER
}
