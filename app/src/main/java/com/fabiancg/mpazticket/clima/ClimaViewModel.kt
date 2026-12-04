package com.fabiancg.mpazticket.clima

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface EstadoClima {
    data object Cargando : EstadoClima
    data class Listo(val datos: ResultadoClima.Exito) : EstadoClima
    data class Fallo(val mensaje: String) : EstadoClima
}

/** ViewModel propio del clima: no depende de TicketViewModel ni de RepositorioTickets. */
class ClimaViewModel(private val repo: ClimaRepositorio = ClimaRepositorio()) : ViewModel() {
    private val _estado = MutableStateFlow<EstadoClima>(EstadoClima.Cargando)
    val estado: StateFlow<EstadoClima> = _estado

    init { cargar() }

    fun cargar() {
        _estado.value = EstadoClima.Cargando
        viewModelScope.launch {
            _estado.value = when (val r = repo.obtener()) {
                is ResultadoClima.Exito -> EstadoClima.Listo(r)
                is ResultadoClima.Error -> EstadoClima.Fallo(r.mensaje)
            }
        }
    }
}
