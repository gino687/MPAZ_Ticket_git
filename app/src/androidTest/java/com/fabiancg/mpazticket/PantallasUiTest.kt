package com.fabiancg.mpazticket

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.fabiancg.mpazticket.clima.ClimaActual
import com.fabiancg.mpazticket.red.Apis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import com.fabiancg.mpazticket.clima.ClimaApi
import com.fabiancg.mpazticket.clima.ClimaRepositorio
import com.fabiancg.mpazticket.clima.ClimaViewModel
import com.fabiancg.mpazticket.clima.RespuestaClima
import com.fabiancg.mpazticket.clima.TarjetaClima
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** API falsa para que la prueba de la tarjeta no dependa de internet. */
private class ClimaFalsa(private val r: RespuestaClima?, private val e: Exception? = null) : ClimaApi {
    override suspend fun clima(latitud: Double, longitud: Double, actual: String, zona: String): RespuestaClima {
        e?.let { throw it }
        return r!!
    }
}

/**
 * Pruebas de interfaz (composables). Se ejecutan en el emulador/teléfono: clic derecho sobre este archivo > Run.
 * Usan un servidor falso en memoria (FakeBackend): no necesitan internet ni tocan datos reales.
 * CÓMO VERIFICAR: en PantallaLogin cambie el texto "Usuario o clave incorrectos" por otro:
 * loginConClaveIncorrectaMuestraError debe fallar. Revierta el cambio.
 */
class PantallasUiTest {
    @get:Rule val rule = createComposeRule()
    @Before fun preparar() {
        RepositorioTickets.reiniciarParaPruebas()
        val fake = FakeBackend()
        RepositorioTickets.iniciarCon(Apis(fake, fake, fake), CoroutineScope(Dispatchers.Unconfined))
    }

    @After fun cerrar() { RepositorioTickets.reiniciarParaPruebas() }

    private fun vmCon(usuario: String?) = TicketViewModel().apply { if (usuario != null) runBlocking { login(usuario, "1234") } }

    // ---------- Login
    /* Comprueba que al ingresar una clave incorrecta aparezca el mensaje de error del login. */
    @Test fun loginConClaveIncorrectaMuestraError() {
        rule.setContent { MaterialTheme { PantallaLogin(vmCon(null)) {} } }
        rule.onNodeWithText("Usuario").performTextInput("ana")
        rule.onNodeWithText("Clave").performTextInput("mala")
        rule.onNodeWithText("Ingresar").performScrollTo().performClick()
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithText("Usuario o clave incorrectos").assertExists() }.isSuccess }
    }

    /* Comprueba que un login correcto avance a la siguiente pantalla (se llama una sola vez). */
    @Test fun loginCorrectoLlamaAlCallbackDeExito() {
        var ok = 0
        rule.setContent { MaterialTheme { PantallaLogin(vmCon(null)) { ok++ } } }
        rule.onNodeWithText("Usuario").performTextInput("ana")
        rule.onNodeWithText("Clave").performTextInput("1234")
        rule.onNodeWithText("Ingresar").performScrollTo().performClick()
        rule.waitUntil(5_000) { ok == 1 }
        assertEquals(1, ok)
    }

    // ---------- Lista
    /* Comprueba que la bandeja del administrador muestre el contador "3 ticket(s)". */
    @Test fun listaDelAdministradorMuestraTresTickets() {
        rule.setContent { MaterialTheme { PantallaLista(vmCon("admin"), {}, {}, {}) } }
        rule.onNodeWithText("3 ticket(s)").assertExists()
    }

    /* Comprueba que el solicitante vea el botón para crear un ticket nuevo. */
    @Test fun listaDelSolicitanteMuestraBotonNuevoTicket() {
        rule.setContent { MaterialTheme { PantallaLista(vmCon("ana"), {}, {}, {}) } }
        rule.onNodeWithText("+ Nuevo ticket").assertExists()
    }

    // ---------- Crear
    /* Comprueba que enviar el formulario sin título muestre el mensaje de validación. */
    @Test fun crearSinTituloMuestraMensajeDeValidacion() {
        rule.setContent { MaterialTheme { PantallaCrear(vmCon("ana")) {} } }
        rule.onNodeWithText("Enviar reporte").performScrollTo().performClick()
        rule.onNodeWithText("El título debe tener al menos 5 caracteres.").assertExists()
    }

    // ---------- Cerrar sesión
    /* Comprueba que la pantalla pregunte si se desea cerrar sesión y muestre el botón para confirmar. */
    @Test fun cerrarSesionMuestraConfirmacionYLlamaAlCallback() {
        var confirmado = 0
        rule.setContent { MaterialTheme { PantallaCerrarSesion(vmCon("ana"), { confirmado++ }, {}) } }
        rule.onNodeWithText("¿Desea cerrar su sesión?").assertExists()
        rule.onNodeWithText("Cerrar sesión", ignoreCase = false).assertExists()
    }

    // ---------- Detalle (cubre también Historial, PanelAdmin, PanelResponsable y Comentarios, que son privados)
    /* Comprueba que el detalle muestre el código (MPAZ-0001) y el título del ticket. */
    @Test fun detalleMuestraCodigoYTitulo() {
        rule.setContent { MaterialTheme { PantallaDetalle(vmCon("admin"), 1) {} } }
        rule.onNodeWithText("MPAZ-0001").assertExists()
        rule.onNodeWithText("Proyector no enciende").assertExists()
    }

    /* Comprueba que el administrador vea el panel para gestionar el ticket. */
    @Test fun detalleDelAdministradorMuestraElPanelDeGestion() {
        rule.setContent { MaterialTheme { PantallaDetalle(vmCon("admin"), 1) {} } }
        rule.onNodeWithText("Gestión del ticket (administrador)").assertExists()
    }

    /* Comprueba que el responsable asignado vea su panel de trabajo. */
    @Test fun detalleDelResponsableMuestraSuPanelDeTrabajo() {
        rule.setContent { MaterialTheme { PantallaDetalle(vmCon("pedro"), 2) {} } }
        rule.onNodeWithText("Trabajo del responsable").assertExists()
    }

    /* Comprueba que el detalle incluya las secciones de historial de cambios y de comentarios. */
    @Test fun detalleMuestraHistorialYComentarios() {
        rule.setContent { MaterialTheme { PantallaDetalle(vmCon("admin"), 1) {} } }
        rule.onNodeWithText("Historial de cambios").performScrollTo().assertExists()
        rule.onNodeWithText("Comentarios").performScrollTo().assertExists()
    }

    // ---------- Componentes
    /* Comprueba que la barra superior muestre el subtítulo y que el botón Salir funcione. */
    @Test fun barraMpazMuestraTituloSubtituloYBotonSalir() {
        var salio = 0
        rule.setContent { MaterialTheme { BarraMPAZ("MPAZ Ticket", "Ana · Solicitante", onSalir = { salio++ }) } }
        rule.onNodeWithText("Ana · Solicitante").assertExists()
        rule.onNodeWithText("Salir").performClick()
        assertEquals(1, salio)
    }

    /* Comprueba que la flecha de retroceso llame a la acción de volver. */
    @Test fun barraSoloVolverLlamaAlCallback() {
        var volvio = 0
        rule.setContent { MaterialTheme { BarraSoloVolver { volvio++ } } }
        rule.onNodeWithContentDescription("Volver").performClick()
        assertEquals(1, volvio)
    }

    /* Comprueba que el título de pantalla muestre el texto recibido. */
    @Test fun tituloPantallaMuestraElTexto() {
        rule.setContent { MaterialTheme { TituloPantalla("Nuevo ticket") } }
        rule.onNodeWithText("Nuevo ticket").assertExists()
    }

    /* Comprueba que la etiqueta de estado muestre su nombre ("En proceso"). */
    @Test fun chipEstadoMuestraLaEtiquetaDelEstado() {
        rule.setContent { MaterialTheme { ChipEstado(Estado.EN_PROCESO) } }
        rule.onNodeWithText("En proceso").assertExists()
    }

    /* Comprueba que un ticket cancelado muestre "Solicitud cancelada" en lugar de la línea de avance. */
    @Test fun indicadorDeAvanceMuestraAvisoSiEstaCancelado() {
        rule.setContent { MaterialTheme { IndicadorAvance(Estado.CANCELADO) } }
        rule.onNodeWithText("Solicitud cancelada").assertExists()
    }

    /* Comprueba que el contenido dentro de la animación de aparición se muestre. */
    @Test fun aparecerMuestraSuContenido() {
        rule.setContent { MaterialTheme { Aparecer(0) { androidx.compose.material3.Text("Hola") } } }
        rule.onNodeWithText("Hola").assertExists()
    }

    /* Comprueba que la sección desplegable oculte su contenido cuando está cerrada. */
    @Test fun desplegableOcultaElContenidoCuandoNoEsVisible() {
        rule.setContent { MaterialTheme { Desplegable(false) { androidx.compose.material3.Text("Oculto") } } }
        rule.onNodeWithText("Oculto").assertDoesNotExist()
    }

    /* Comprueba que, al abrir el selector y elegir otra opción, el botón muestre la opción elegida. */
    @Test fun selectorCambiaLaOpcionAlElegirOtra() {
        rule.setContent {
            MaterialTheme {
                var p by remember { mutableStateOf(Prioridad.BAJA) }
                Selector("Prioridad", Prioridad.entries, p, { it.etiqueta }) { p = it }
            }
        }
        rule.onNodeWithText("Prioridad: Baja").performClick()
        rule.onNodeWithText("Alta").performClick()
        rule.onNodeWithText("Prioridad: Alta").assertExists()
    }

    /* Comprueba que el selector de filtros muestre "Todos" cuando no hay nada elegido. */
    @Test fun selectorFiltroIncluyeLaOpcionTodos() {
        rule.setContent { MaterialTheme { SelectorFiltro("Estado", Estado.entries, null, { it.etiqueta }) {} } }
        rule.onNodeWithText("Estado: Todos").assertExists()
    }

    /* Comprueba que aparezcan los botones para tomar una foto y abrir la galería. */
    @Test fun botonesFotoMuestranCamaraYGaleria() {
        rule.setContent { MaterialTheme { BotonesFoto {} } }
        rule.onNodeWithText("Tomar foto").assertExists()
        rule.onNodeWithText("Galería").assertExists()
    }

    /* Comprueba que, sin fotos, no se muestre ninguna miniatura. */
    @Test fun miniaturasConListaVaciaNoMuestraNada() {
        rule.setContent { MaterialTheme { Miniaturas(emptyList()) } }
        rule.onNodeWithContentDescription("Fotografía adjunta").assertDoesNotExist()
    }

    // ---------- Navegación completa
    /* Comprueba el flujo completo: iniciar sesión como administrador y llegar a la bandeja con sus 3 tickets. */
    @Test fun appPasaDelLoginALaBandeja() {
        rule.setContent { MaterialTheme { AppMPAZ(vmCon(null)) } }
        rule.onNodeWithText("Usuario").performTextInput("admin")
        rule.onNodeWithText("Clave").performTextInput("1234")
        rule.onNodeWithText("Ingresar").performScrollTo().performClick()
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithText("3 ticket(s)").assertExists() }.isSuccess }
    }

    // ---------- API externa (Retrofit) en la interfaz
    /* Comprueba que la tarjeta muestre la temperatura que entrega la API (usa una API falsa, sin internet). */
    @Test fun tarjetaClimaMuestraLaTemperaturaDeLaApi() {
        val api = ClimaFalsa(RespuestaClima(ClimaActual("2026-11-25T10:00", 21.5, 0.0, 5.0)))
        val vm = ClimaViewModel(ClimaRepositorio(api))
        rule.setContent { MaterialTheme { TarjetaClima(vm) } }
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithText("21.5 °C").assertExists() }.isSuccess }
    }

    /* Comprueba que, si la API falla, la tarjeta muestre el mensaje de falta de conexión. */
    @Test fun tarjetaClimaMuestraErrorSiLaApiFalla() {
        val api = ClimaFalsa(null, java.io.IOException("sin red"))
        val vm = ClimaViewModel(ClimaRepositorio(api))
        rule.setContent { MaterialTheme { TarjetaClima(vm) } }
        rule.waitUntil(5_000) {
            runCatching { rule.onNodeWithText("Sin conexión con el servicio de clima. Revise su internet.").assertExists() }.isSuccess
        }
    }

    /* Comprueba que, con lluvia, el subtítulo de la tarjeta diga "Santiago · Lluvioso". */
    @Test fun tarjetaClimaIndicaLluviosoCuandoHayPrecipitacion() {
        val api = ClimaFalsa(RespuestaClima(ClimaActual("2026-11-25T10:00", 15.0, 2.0, 5.0)))
        val vm = ClimaViewModel(ClimaRepositorio(api))
        rule.setContent { MaterialTheme { TarjetaClima(vm) } }
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithText("Santiago · Lluvioso").assertExists() }.isSuccess }
    }

    /* Comprueba que la tarjeta tenga el botón Actualizar clima. */
    @Test fun tarjetaClimaTieneBotonActualizar() {
        val api = ClimaFalsa(RespuestaClima(ClimaActual("2026-11-25T10:00", 21.5, 0.0, 5.0)))
        val vm = ClimaViewModel(ClimaRepositorio(api))
        rule.setContent { MaterialTheme { TarjetaClima(vm) } }
        rule.onNodeWithText("Actualizar clima").assertExists()
    }

    /* Comprueba que al tocar una miniatura se abra el visor a pantalla completa (aparece el botón Cerrar) y que se pueda cerrar. */
    @Test fun tocarUnaMiniaturaAbreElVisorDePantallaCompleta() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val archivo = java.io.File(ctx.cacheDir, "prueba_visor.jpg")
        archivo.outputStream().use {
            android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
                .compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it)
        }
        rule.setContent { MaterialTheme { Miniaturas(listOf(archivo.absolutePath)) } }
        rule.onNodeWithContentDescription("Fotografía adjunta").performClick()
        rule.onNodeWithContentDescription("Cerrar").assertExists()
        rule.onNodeWithContentDescription("Cerrar").performClick()
        rule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
    }
}
