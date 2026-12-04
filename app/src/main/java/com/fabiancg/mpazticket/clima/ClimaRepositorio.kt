package com.fabiancg.mpazticket.clima

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/** Condicion que decide el color e icono de la tarjeta. */
enum class CondicionClima(val etiqueta: String) {
    SOLEADO("Soleado"), NUBLADO("Nublado"), LLUVIOSO("Lluvioso")
}


fun condicionDe(precipitacion: Double, nubosidad: Double): CondicionClima = when {
    precipitacion > 0.0 -> CondicionClima.LLUVIOSO
    nubosidad >= 50.0 -> CondicionClima.NUBLADO
    else -> CondicionClima.SOLEADO
}

sealed interface ResultadoClima {
    data class Exito(
        val temperatura: Double, val precipitacion: Double, val viento: Double, val hora: String,
        val nubosidad: Double = 0.0
    ) : ResultadoClima {
        val condicion: CondicionClima get() = condicionDe(precipitacion, nubosidad)
    }

    data class Error(val mensaje: String) : ResultadoClima
}

/** Llama a la API y convierte la respuesta (o el error) en un resultado simple para la interfaz. */
class ClimaRepositorio(private val api: ClimaApi = crearClimaApi()) {

    suspend fun obtener(): ResultadoClima = try {
        val c = api.clima(ClimaConfig.LATITUD, ClimaConfig.LONGITUD, ClimaConfig.CAMPOS_ACTUALES, ClimaConfig.ZONA_HORARIA).current
        if (c?.temperatura == null) ResultadoClima.Error("El servicio de clima no entregó datos.")
        else ResultadoClima.Exito(c.temperatura, c.precipitacion ?: 0.0, c.viento ?: 0.0, c.time.orEmpty(), c.nubosidad ?: 0.0)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoClima.Error("Sin conexión con el servicio de clima. Revise su internet.")
    } catch (e: HttpException) {
        ResultadoClima.Error("El servicio de clima respondió con error (${e.code()}).")
    } catch (e: Exception) {
        ResultadoClima.Error("No se pudo leer la respuesta del servicio de clima.")
    }
}
