package com.fabiancg.mpazticket.clima

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Prueba la configuración REAL de Retrofit (crearClimaApi, anotaciones y conversor JSON) contra un servidor falso
 * local (MockWebServer), sin usar internet.
 * CÓMO VERIFICAR: en ClimaApi cambie @GET("v1/forecast") por @GET("v2/forecast"):
 * peticionUsaElEndpointYLasCoordenadas debe fallar. Revierta el cambio.
 */
class ClimaRetrofitTest {
    private lateinit var servidor: MockWebServer

    private val json = """{"current":{"time":"2026-11-25T10:00","temperature_2m":21.5,"precipitation":0.2,"wind_speed_10m":12.3}}"""

    @Before fun iniciar() { servidor = MockWebServer().apply { start() } }
    @After fun detener() { runCatching { servidor.shutdown() } }

    private fun api() = crearClimaApi(servidor.url("/").toString())

    /* Comprueba que Retrofit convierta el JSON de Open-Meteo en objetos Kotlin (temperatura y viento correctos). */
    @Test fun convierteElJsonEnObjetosKotlin() = runBlocking {
        servidor.enqueue(MockResponse().setBody(json).setHeader("Content-Type", "application/json"))
        val c = api().clima(ClimaConfig.LATITUD, ClimaConfig.LONGITUD, ClimaConfig.CAMPOS_ACTUALES, ClimaConfig.ZONA_HORARIA).current!!
        assertEquals(21.5, c.temperatura!!, 0.0)
        assertEquals(12.3, c.viento!!, 0.0)
    }

    /* Comprueba que la petición vaya a /v1/forecast e incluya la latitud configurada. */
    @Test fun peticionUsaElEndpointYLasCoordenadas() = runBlocking {
        servidor.enqueue(MockResponse().setBody(json).setHeader("Content-Type", "application/json"))
        api().clima(-33.45, -70.66, ClimaConfig.CAMPOS_ACTUALES, ClimaConfig.ZONA_HORARIA)
        val ruta = servidor.takeRequest().path!!
        assertTrue(ruta.startsWith("/v1/forecast?"))
        assertTrue(ruta.contains("latitude=-33.45"))
    }

    /* Comprueba que, si el servidor no responde, Retrofit lance un error de red (IOException). */
    @Test(expected = IOException::class)
    fun servidorCaidoProduceErrorDeRed() {
        val cliente = api()
        servidor.shutdown()
        runBlocking { cliente.clima(0.0, 0.0, "x", "y") }
    }
}
