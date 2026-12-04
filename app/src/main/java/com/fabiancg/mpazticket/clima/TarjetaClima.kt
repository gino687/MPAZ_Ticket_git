package com.fabiancg.mpazticket.clima

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabiancg.mpazticket.ui.theme.AzulOscuroMPAZ

/**
 * Tarjeta del clima (API externa Open-Meteo). Su color cambia segun la condicion que entrega la API:
 *  - Soleado: degradado rosado-naranja   - Nublado: grises   - Lluvioso: azul oscuro.
 * Iconos: material-icons-extended (WbSunny, Cloud, WaterDrop, Air, Refresh, CloudOff).
 *
 * CÓMO VERIFICAR: ver las instrucciones en ClimaApi.kt (cambiar BASE_URL, LATITUD o modo avion) y en
 * ClimaRepositorio.condicionDe (forzar los 3 colores).
 */
private class EstiloClima(val inicio: Color, val fin: Color, val texto: Color, val icono: ImageVector)

private fun estiloDe(c: CondicionClima) = when (c) {
    CondicionClima.SOLEADO -> EstiloClima(Color(0xFFF4A093), Color(0xFFF7B26B), Color(0xFF5A2A20), Icons.Outlined.WbSunny)
    CondicionClima.NUBLADO -> EstiloClima(Color(0xFFB4B9C2), Color(0xFF9AA0AB), Color(0xFF2E3440), Icons.Outlined.Cloud)
    CondicionClima.LLUVIOSO -> EstiloClima(Color(0xFF2E5A87), Color(0xFF1F4366), Color.White, Icons.Outlined.WaterDrop)
}

@Composable
fun TarjetaClima(vm: ClimaViewModel = viewModel()) {
    val estado by vm.estado.collectAsState()
    val esquema = MaterialTheme.colorScheme
    val datos = (estado as? EstadoClima.Listo)?.datos

    val estilo = when (val e = estado) {
        is EstadoClima.Listo -> estiloDe(e.datos.condicion)
        is EstadoClima.Fallo -> EstiloClima(esquema.errorContainer, esquema.errorContainer, esquema.onErrorContainer, Icons.Outlined.CloudOff)
        EstadoClima.Cargando -> EstiloClima(esquema.surfaceVariant, esquema.surfaceVariant, esquema.onSurfaceVariant, Icons.Outlined.Cloud)
    }
    val inicio by animateColorAsState(estilo.inicio, tween(600), label = "Clima inicio")
    val fin by animateColorAsState(estilo.fin, tween(600), label = "Clima fin")
    val texto by animateColorAsState(estilo.texto, tween(600), label = "Clima texto")

    val subtitulo = when (val e = estado) {
        is EstadoClima.Listo -> "${ClimaConfig.LUGAR} · ${e.datos.condicion.etiqueta}"
        is EstadoClima.Fallo -> "Sin datos"
        EstadoClima.Cargando -> "Consultando clima…"
    }

    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(inicio, fin)))
            .border(2.dp, AzulOscuroMPAZ, RoundedCornerShape(16.dp))
    ) {
        CompositionLocalProvider(LocalContentColor provides texto) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // ---- Encabezado: icono, titulo y temperatura
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (estado is EstadoClima.Cargando) {
                        CircularProgressIndicator(Modifier.size(32.dp), color = texto, strokeWidth = 3.dp)
                    } else {
                        Icon(estilo.icono, contentDescription = null, modifier = Modifier.size(32.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Clima Actual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(subtitulo, style = MaterialTheme.typography.bodySmall)
                    }
                    if (datos != null) Text("${datos.temperatura} °C", style = MaterialTheme.typography.headlineMedium)
                }

                // ---- Detalle segun el estado
                when (val e = estado) {
                    is EstadoClima.Listo -> {
                        HorizontalDivider(color = texto.copy(alpha = 0.4f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Lluvia: ${e.datos.precipitacion} mm", style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.Air, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Viento: ${e.datos.viento} km/h", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (e.datos.precipitacion > 0.0) {
                            Text("Hay lluvia: conviene revisar filtraciones y techumbre.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is EstadoClima.Fallo -> Text(e.mensaje, style = MaterialTheme.typography.bodyMedium)
                    EstadoClima.Cargando -> {}
                }

                // ---- Boton
                TextButton(onClick = vm::cargar, colors = ButtonDefaults.textButtonColors(contentColor = texto)) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Actualizar clima")
                }
            }
        }
    }
}
