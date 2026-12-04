package com.fabiancg.mpazticket.clima

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/*
 * API EXTERNA: Open-Meteo (https://open-meteo.com). Gratuita y sin clave.
 * Se usa para mostrar el clima actual en la bandeja de tickets (útil para filtraciones, techumbre, etc.).
 * No toca Room ni los tickets: es un flujo totalmente aparte.
 *
 * CÓMO VERIFICAR QUE FUNCIONA (cambios temporales, recuerde revertirlos):
 *  1) Funcionamiento normal: abra la app, inicie sesión y mire la parte superior de la bandeja:
 *     debe aparecer una tarjeta de color con la temperatura (ej. "21.5 °C"), lluvia y viento.
 *  2) Probar la conexión rota: cambie BASE_URL de "https://api.open-meteo.com/" a "https://api.open-meteo.co/"
 *     (le falta la "m"). Debe aparecer en rojo "Sin conexión con el servicio de clima..." y el resto de la app
 *     (tickets, login, detalle) debe seguir funcionando igual.
 *  3) Probar que los datos son reales: cambie LATITUD a 40.71 y LONGITUD a -74.00 (Nueva York) y pulse
 *     "Actualizar clima": la temperatura debe cambiar respecto a Santiago.
 *  4) Modo avión: active el modo avión y pulse "Actualizar clima": debe verse el mismo mensaje de error del punto 2.
 */
object ClimaConfig {
    const val BASE_URL = "https://api.open-meteo.com/"
    const val LATITUD = -33.45                            // Santiago de Chile
    const val LONGITUD = -70.66
    const val LUGAR = "Santiago"
    const val CAMPOS_ACTUALES = "temperature_2m,precipitation,wind_speed_10m,cloud_cover"
    const val ZONA_HORARIA = "America/Santiago"
}

/** Endpoint: GET https://api.open-meteo.com/v1/forecast?latitude=..&longitude=..&current=..&timezone=.. */
interface ClimaApi {
    @GET("v1/forecast")
    suspend fun clima(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") actual: String,
        @Query("timezone") zona: String
    ): RespuestaClima
}

data class RespuestaClima(val current: ClimaActual?)

data class ClimaActual(
    val time: String?,
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("precipitation") val precipitacion: Double?,
    @SerializedName("wind_speed_10m") val viento: Double?,
    @SerializedName("cloud_cover") val nubosidad: Double? = null
)

/** Crea el cliente Retrofit. [baseUrl] se puede cambiar (las pruebas usan un servidor falso). */
fun crearClimaApi(baseUrl: String = ClimaConfig.BASE_URL): ClimaApi =
    Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ClimaApi::class.java)
