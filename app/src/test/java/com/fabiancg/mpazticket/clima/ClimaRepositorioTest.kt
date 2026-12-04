package com.fabiancg.mpazticket.clima

import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** API falsa: devuelve lo que se le indique o lanza el error indicado. Solo para pruebas. */
class FakeClimaApi(
    var respuesta: RespuestaClima? = null,
    var error: Exception? = null
) : ClimaApi {
    var llamadas = 0
    override suspend fun clima(latitud: Double, longitud: Double, actual: String, zona: String): RespuestaClima {
        llamadas++
        error?.let { throw it }
        return respuesta!!
    }
}

/**
 * Pruebas de ClimaRepositorio.obtener (sin internet, con FakeClimaApi).
 * CÓMO VERIFICAR: en ClimaRepositorio cambie "c.precipitacion ?: 0.0" por "c.precipitacion ?: 5.0":
 * sinPrecipitacionSeAsumeCero debe fallar. Revierta el cambio.
 */
class ClimaRepositorioTest {
    private val actual = ClimaActual("2026-11-25T10:00", 21.5, 0.2, 12.3)

    /* Comprueba que, si la API entrega todos los datos, se obtengan temperatura, lluvia, viento y hora correctos. */
    @Test fun respuestaCompletaDevuelveExito() = runBlocking {
        val r = ClimaRepositorio(FakeClimaApi(RespuestaClima(actual))).obtener()
        assertEquals(ResultadoClima.Exito(21.5, 0.2, 12.3, "2026-11-25T10:00"), r)
    }

    /* Comprueba que, si la API no informa lluvia, se asuma 0 mm en vez de fallar. */
    @Test fun sinPrecipitacionSeAsumeCero() = runBlocking {
        val r = ClimaRepositorio(FakeClimaApi(RespuestaClima(actual.copy(precipitacion = null)))).obtener()
        assertEquals(0.0, (r as ResultadoClima.Exito).precipitacion, 0.0)
    }

    /* Comprueba que, si la API responde sin datos del clima actual, se muestre un error y no una tarjeta vacía. */
    @Test fun respuestaSinDatosActualesDevuelveError() = runBlocking {
        val r = ClimaRepositorio(FakeClimaApi(RespuestaClima(null))).obtener()
        assertTrue(r is ResultadoClima.Error)
    }

    /* Comprueba que, si no hay internet, se muestre el mensaje "Sin conexión...". */
    @Test fun fallaDeRedDevuelveMensajeDeSinConexion() = runBlocking {
        val r = ClimaRepositorio(FakeClimaApi(error = IOException("sin red"))).obtener()
        assertTrue((r as ResultadoClima.Error).mensaje.startsWith("Sin conexión"))
    }

    /* Comprueba que, si el servidor responde con error (por ejemplo 500), el mensaje incluya ese código. */
    @Test fun errorHttpIncluyeElCodigo() = runBlocking {
        val http = HttpException(Response.error<Any>(500, "".toResponseBody(null)))
        val r = ClimaRepositorio(FakeClimaApi(error = http)).obtener()
        assertTrue((r as ResultadoClima.Error).mensaje.contains("500"))
    }
}
