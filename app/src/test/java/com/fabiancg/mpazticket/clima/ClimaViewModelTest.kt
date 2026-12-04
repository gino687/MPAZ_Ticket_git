package com.fabiancg.mpazticket.clima

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * Pruebas de ClimaViewModel (init/cargar).
 * CÓMO VERIFICAR: en ClimaViewModel.cargar quite la línea "_estado.value = EstadoClima.Fallo..." cambiando
 * Fallo por Cargando: estadoEsFalloCuandoLaApiFalla debe fallar. Revierta el cambio.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ClimaViewModelTest {
    private val actual = ClimaActual("2026-11-25T10:00", 21.5, 0.0, 5.0)

    @Before fun preparar() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun limpiar() { Dispatchers.resetMain() }

    /* Comprueba que al crearse el ViewModel consulte el clima y quede en estado Listo con la temperatura recibida. */
    @Test fun alCrearseCargaElClimaYQuedaListo() {
        val vm = ClimaViewModel(ClimaRepositorio(FakeClimaApi(RespuestaClima(actual))))
        assertEquals(21.5, (vm.estado.value as EstadoClima.Listo).datos.temperatura, 0.0)
    }

    /* Comprueba que, si la API falla, el estado sea Fallo (para mostrar el mensaje en rojo). */
    @Test fun estadoEsFalloCuandoLaApiFalla() {
        val vm = ClimaViewModel(ClimaRepositorio(FakeClimaApi(error = IOException())))
        assertTrue(vm.estado.value is EstadoClima.Fallo)
    }

    /* Comprueba que el botón Actualizar clima (cargar) vuelva a llamar a la API. */
    @Test fun cargarVuelveAConsultarLaApi() {
        val api = FakeClimaApi(RespuestaClima(actual))
        val vm = ClimaViewModel(ClimaRepositorio(api))
        vm.cargar()
        assertEquals(2, api.llamadas)
    }
}
