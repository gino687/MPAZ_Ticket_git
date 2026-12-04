package com.fabiancg.mpazticket

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.fabiancg.mpazticket.ui.theme.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// -----------------Colores y formatos-------------------------------------------
// Estilo retro celeste. MoradoMPAZ conserva su nombre para no tocar las demás pantallas, pero ahora es azul.
val MoradoMPAZ = AzulMPAZ
val FondoBarraMPAZ = Brush.verticalGradient(listOf(AzulClaroMPAZ, AzulMPAZ))
val BordeMPAZ = BorderStroke(2.dp, AzulOscuroMPAZ)
val GrisSalir = Color(0xFF757575)

/** Único formato de fecha y hora */
fun fecha(ms: Long?): String =
    if (ms == null) "—" else SimpleDateFormat("dd-MM-yyyy [HH:mm]", Locale("es", "CL")).format(Date(ms))

const val AVISO_EMERGENCIA =
    "Esta aplicación no reemplaza los procedimientos de emergencia. Ante un riesgo inmediato, " +
            "avise por los canales que defina la escuela."

fun colorEstado(e: Estado) = when (e) {
    Estado.PENDIENTE -> Color(0xFF757575)
    Estado.REVISADO -> Color(0xFF0AB6FF)
    Estado.ASIGNADO -> Color(0xFFF85D07)
    Estado.EN_PROCESO -> Color(0xFFF5C000)
    Estado.SOLUCIONADO -> Color(0xFF2E7D32)
    Estado.CERRADO -> Color(0xFF455A64)
    Estado.CANCELADO -> Color(0xFFC62828)
}

fun colorPrioridad(p: Prioridad) = when (p) {
    Prioridad.SIN_DEFINIR -> Color(0xFFEEEEEE)
    Prioridad.BAJA -> Color(0xFFE8F5E9)
    Prioridad.MEDIA -> Color(0xFFFFF8E1)
    Prioridad.ALTA -> Color(0xFFFFE0B2)
    Prioridad.URGENTE -> Color(0xFFFFCDD2)
}

// ----------------- Barra superior -------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraMPAZ(
    titulo: String,
    subtitulo: String? = null,
    onVolver: (() -> Unit)? = null,
    onSalir: (() -> Unit)? = null
) {
    TopAppBar(
        modifier = Modifier.background(FondoBarraMPAZ),
        title = {
            Column {
                Text(titulo, fontWeight = FontWeight.Bold)
                if (subtitulo != null) Text(subtitulo, style = MaterialTheme.typography.labelSmall)
            }
        },
        navigationIcon = {
            if (onVolver != null) {
                TextButton(onClick = onVolver, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                    Text("Volver")
                }
            }
        },
        actions = {
            if (onSalir != null) {
                Button(
                    onClick = onSalir,
                    colors = ButtonDefaults.buttonColors(containerColor = GrisSalir, contentColor = Color.White),
                    modifier = Modifier.padding(end = 8.dp)
                ) { Text("Salir") }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White
        )
    )
}

/** flecha de retroceso (pantallas Detalle y Nuevo ticket). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSoloVolver(onVolver: () -> Unit) {
    TopAppBar(
        modifier = Modifier.background(FondoBarraMPAZ),
        title = {},
        navigationIcon = {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White
        )
    )
}

/** Título principal debajo del header */
@Composable
fun TituloPantalla(texto: String, modifier: Modifier = Modifier) {
    // Letra gruesa amarilla (#FFD35A) con contorno azul oscuro (la capa del contorno se oculta para los lectores y las pruebas).
    val estilo = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black)
    Box(modifier) {
        Text(
            texto, color = AzulOscuroMPAZ,
            style = estilo.copy(drawStyle = Stroke(width = 8f, join = StrokeJoin.Round)),
            modifier = Modifier.clearAndSetSemantics { }
        )
        Text(texto, color = AmarilloTituloMPAZ, style = estilo)
    }
}

// ---------------------Animaciones---------------------------------------
/** Aparece al componerse (fundido + expansión vertical) **/
@Composable
fun Aparecer(indice: Int = 0, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val retraso = minOf(indice, 8) * 70
    val estado = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = estado,
        modifier = modifier,
        enter = fadeIn(tween(500, delayMillis = retraso)) +
                expandVertically(tween(500, delayMillis = retraso), expandFrom = Alignment.Top),
        exit = fadeOut() + shrinkVertically()
    ) { content() }
}

/** Sección que de "Ver más y Ver menos" */
@Composable
fun Desplegable(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(600), expandFrom = Alignment.Top) + fadeIn(tween(600)),
        exit = shrinkVertically(tween(600), shrinkTowards = Alignment.Top) + fadeOut(tween(300))
    ) { content() }
}

@Composable
fun ChipEstado(e: Estado) {
    val color by animateColorAsState(colorEstado(e), tween(600), label = "Color del estado")
    Surface(color = color, shape = RoundedCornerShape(50)) {
        Text(
            e.etiqueta, color = Color.White, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Línea de avance: el marcador se desplaza (animateIntOffsetAsState) según el estado. */
@Composable
fun IndicadorAvance(estado: Estado) {
    val pasos = listOf(
        Estado.PENDIENTE, Estado.REVISADO, Estado.ASIGNADO,
        Estado.EN_PROCESO, Estado.SOLUCIONADO, Estado.CERRADO
    )
    if (estado == Estado.CANCELADO) {
        Text("Solicitud cancelada", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
        return
    }
    var listo by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { listo = true }
    val indice = if (listo) pasos.indexOf(estado).coerceAtLeast(0) else 0
    val color by animateColorAsState(colorEstado(estado), tween(600), label = "Color del avance")

    BoxWithConstraints(Modifier.fillMaxWidth().height(24.dp)) {
        val marcador = 20.dp
        val recorrido = with(LocalDensity.current) { (maxWidth - marcador).roundToPx() }
        val desplazamiento by animateIntOffsetAsState(
            targetValue = IntOffset(recorrido * indice / (pasos.size - 1), 0),
            animationSpec = tween(800),
            label = "Avance del ticket"
        )
        Box(
            Modifier.align(Alignment.CenterStart).fillMaxWidth().height(4.dp)
                .background(Color.LightGray, RoundedCornerShape(2.dp))
        )
        Box(
            Modifier.align(Alignment.CenterStart).offset { desplazamiento }
                .size(marcador).background(color, CircleShape)
        )
    }
}

// --------------------- Selectores ---------------------------------------
@Composable
fun <T> SelectorBase(
    etiqueta: String, opciones: List<T>, textoActual: String,
    texto: (T) -> String, conEtiqueta: Boolean = true, onSelect: (T) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { abierto = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (conEtiqueta) "$etiqueta: $textoActual" else textoActual)
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { op ->
                DropdownMenuItem(text = { Text(texto(op)) }, onClick = { onSelect(op); abierto = false })
            }
        }
    }
}

@Composable
fun <T> Selector(
    etiqueta: String, opciones: List<T>, seleccionado: T, texto: (T) -> String,
    conEtiqueta: Boolean = true, onSelect: (T) -> Unit
) = SelectorBase(etiqueta, opciones, texto(seleccionado), texto, conEtiqueta, onSelect)

/** Selector para filtros: incluye la opción "Todos" (null). */
@Composable
fun <T> SelectorFiltro(etiqueta: String, opciones: List<T>, seleccionado: T?, texto: (T) -> String, onSelect: (T?) -> Unit) =
    SelectorBase<T?>(
        etiqueta, listOf<T?>(null) + opciones,
        if (seleccionado == null) "Todos" else texto(seleccionado),
        { x -> if (x == null) "Todos" else texto(x) }, onSelect = onSelect
    )

// -------------------- Fotografías ----------------------------------------



/** TIBIO - esto es para las miniaturas de como se vera en la app**/
@Composable
fun Miniaturas(rutas: List<String>) {
    if (rutas.isEmpty()) return
    // Foto abierta a pantalla completa (null = ninguna). Se abre al tocar una miniatura.
    var visor by remember { mutableStateOf<Int?>(null) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        rutas.forEachIndexed { indice, ruta ->
            // La foto puede ser local (ruta del teléfono) o del servidor ("archivo:<id>"): se carga en segundo plano.
            val img by produceState<ImageBitmap?>(null, ruta) {
                value = RepositorioTickets.archivoLocal(ruta)?.let { f ->
                    withContext(Dispatchers.IO) {
                        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
                    }
                }
            }
            val visible = remember(ruta) { MutableTransitionState(false).apply { targetState = true } }
            val imagen = img
            if (imagen != null) {
                AnimatedVisibility(
                    visibleState = visible,
                    enter = expandHorizontally(tween(500)) + fadeIn(tween(500)),
                    exit = shrinkHorizontally(tween(300)) + fadeOut(tween(300))
                ) {
                    Image(
                        bitmap = imagen, contentDescription = "Fotografía adjunta",
                        modifier = Modifier.size(96.dp).clip(RoundedCornerShape(8.dp)).clickable { visor = indice },
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
    visor?.let { VisorFotos(rutas, it) { visor = null } }
}

// --------------------- Visor de fotos a pantalla completa (estilo Twitter) ---------------------
/**
 * Visor a pantalla completa: fondo negro, deslizar a los lados para ver las otras fotos, pellizcar o doble toque
 * para ampliar, y botón X (o el botón Atrás del teléfono) para cerrar.
 * CÓMO VERIFICAR: abra un ticket con fotos (o cree uno con fotos), toque una miniatura y compruebe que se abre en
 * pantalla completa. Pruebe: pellizcar para acercar, doble toque para acercar/alejar y deslizar para cambiar de foto.
 */
@Composable
fun VisorFotos(rutas: List<String>, inicio: Int, onCerrar: () -> Unit) {
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pagina = rememberPagerState(initialPage = inicio, pageCount = { rutas.size })
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pagina, Modifier.fillMaxSize()) { i -> FotoAmpliable(rutas[i]) }
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCerrar) { Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = Color.White) }
                if (rutas.size > 1) Text("${pagina.currentPage + 1} / ${rutas.size}", color = Color.White)
            }
        }
    }
}

/** Una foto con zoom: con un dedo (sin zoom) deja pasar el gesto para cambiar de foto; con dos dedos amplía. */
@Composable
private fun FotoAmpliable(ruta: String) {
    val imagen by produceState<ImageBitmap?>(null, ruta) { value = RepositorioTickets.archivoLocal(ruta)?.let { f -> withContext(Dispatchers.IO) { cargarBitmap(f.path, 2048) } } }
    var escala by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(Offset.Zero) }
    var tamano by remember { mutableStateOf(IntSize.Zero) }

    fun limitar(o: Offset, e: Float): Offset {
        val maxX = tamano.width * (e - 1f) / 2f
        val maxY = tamano.height * (e - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    Box(
        Modifier.fillMaxSize()
            .onSizeChanged { tamano = it }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    if (escala > 1f) { escala = 1f; desplazamiento = Offset.Zero } else escala = 2.5f
                })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val evento = awaitPointerEvent()
                        val dosDedos = evento.changes.count { it.pressed } >= 2
                        if (dosDedos || escala > 1f) {
                            val nueva = (escala * evento.calculateZoom()).coerceIn(1f, 5f)
                            desplazamiento = if (nueva <= 1f) Offset.Zero else limitar(desplazamiento + evento.calculatePan(), nueva)
                            escala = nueva
                            evento.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (evento.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val img = imagen
        if (img == null) CircularProgressIndicator(color = Color.White)
        else Image(
            bitmap = img, contentDescription = "Fotografía ampliada", contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = escala; scaleY = escala
                translationX = desplazamiento.x; translationY = desplazamiento.y
            }
        )
    }
}

/** Carga la foto reducida para que no pase de [maxLado] píxeles (evita gastar demasiada memoria). */
private fun cargarBitmap(ruta: String, maxLado: Int): ImageBitmap? {
    val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(ruta, medidas)
    var muestreo = 1
    while (maxOf(medidas.outWidth, medidas.outHeight) / muestreo > maxLado) muestreo *= 2
    return BitmapFactory.decodeFile(ruta, BitmapFactory.Options().apply { inSampleSize = muestreo })?.asImageBitmap()
}

private fun guardarBitmap(ctx: Context, bmp: Bitmap): String {
    val f = File(ctx.filesDir, "foto_${System.currentTimeMillis()}.jpg")
    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
    return f.absolutePath
}

private fun guardarUri(ctx: Context, uri: Uri): String? = try {
    val f = File(ctx.filesDir, "foto_${System.currentTimeMillis()}.jpg")
    ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
    f.absolutePath
} catch (e: Exception) { null }





/** ESTA ES LA PARTE PARA PODER USAR LA CAMARA **/
/** cámara o galería. No requiere permisos ni GPS. **/

/** ES EN LA CAMARA**/
@Composable
fun BotonesFoto(onFoto: (String) -> Unit) {
    val ctx = LocalContext.current
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        bmp?.let { onFoto(guardarBitmap(ctx, it)) }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { guardarUri(ctx, it)?.let(onFoto) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { camara.launch(null) }) { Text("Tomar foto") }
        OutlinedButton(onClick = {
            galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) { Text("Galería") }
    }
    Text("Evite fotografiar rostros, documentos o datos personales.", style = MaterialTheme.typography.bodySmall)
}
