package com.fabiancg.mpazticket.clima

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pruebas de condicionDe (decide el color de la tarjeta).
 * CÓMO VERIFICAR: en ClimaRepositorio.condicionDe cambie "nubosidad >= 50.0" por "nubosidad >= 90.0":
 * conMuchaNubosidadEsNublado debe fallar. Revierta el cambio.
 */
class ClimaCondicionTest {
    /* Comprueba que, si hay lluvia, la condición sea Lluvioso (tarjeta azul). */
    @Test fun conPrecipitacionEsLluvioso() {
        assertEquals(CondicionClima.LLUVIOSO, condicionDe(0.2, 10.0))
    }

    /* Comprueba que la lluvia gane sobre la nubosidad: con lluvia y cielo cubierto sigue siendo Lluvioso. */
    @Test fun lluviaTienePrioridadSobreLaNubosidad() {
        assertEquals(CondicionClima.LLUVIOSO, condicionDe(1.0, 100.0))
    }

    /* Comprueba que, sin lluvia y con 50 % o más de nubosidad, la condición sea Nublado (tarjeta gris). */
    @Test fun conMuchaNubosidadEsNublado() {
        assertEquals(CondicionClima.NUBLADO, condicionDe(0.0, 50.0))
    }

    /* Comprueba que, sin lluvia y con poca nubosidad, la condición sea Soleado (tarjeta rosada-naranja). */
    @Test fun sinLluviaYConPocaNubosidadEsSoleado() {
        assertEquals(CondicionClima.SOLEADO, condicionDe(0.0, 20.0))
    }

    /* Comprueba que el resultado de la API calcule solo su condición a partir de lluvia y nubosidad. */
    @Test fun elExitoCalculaSuCondicion() {
        assertEquals(CondicionClima.NUBLADO, ResultadoClima.Exito(18.0, 0.0, 5.0, "", 80.0).condicion)
    }
}
