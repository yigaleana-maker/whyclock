package com.yehu.whyclock

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/* La letra de los números elegida en la barra (Original, Concert o Condensada) */
@Composable
fun familiaDigitos(): FontFamily = remember(Ajustes.letra) {
    FontFamily(Font(when (Ajustes.letra) { "concert" -> R.font.concert_one; "oswald" -> R.font.oswald_700; else -> R.font.bruno_ace }))
}
private val JOST = FontFamily(Font(R.font.jost_300, FontWeight.Light))
private val INTER = FontFamily(Font(R.font.inter_700, FontWeight.Bold), Font(R.font.inter_900, FontWeight.Black), Font(R.font.inter_400, FontWeight.Normal))
private val ES = Locale("es", "MX")

private fun cal(ahora: Long) = Calendar.getInstance().apply { timeInMillis = ahora }

/* ——— Pantalla 4: Fecha. A la izquierda el día de la semana, el mes, el día enorme y el mes chiquito;
   a la derecha el reloj digital con su regla ——— */
@Composable
fun PantallaFecha(ahora: Long) {
    val c = Ajustes.colores()
    val f = familiaDigitos()
    val ca = cal(ahora)
    val semana = SimpleDateFormat("EEE", ES).format(ahora).replace(".", "").replaceFirstChar { it.uppercase() }
    val mes = SimpleDateFormat("MMM", ES).format(ahora).replace(".", "").replaceFirstChar { it.uppercase() }
    val tf = Letras.digitos(LocalContext.current)
    BoxWithConstraints(Modifier.fillMaxSize().background(if (Ajustes.oscuro) Color(0xFF111111) else Color(0xFFF6F3EC))) {
        val horizontal = maxWidth > maxHeight
        val lado = if (horizontal) maxWidth / 2 else maxWidth
        val izquierda: @Composable (Modifier) -> Unit = { m ->
            /* En horizontal: el día enorme y junto a él el calendario, centrados a lo alto para que nada
               quede pegado abajo; en vertical, uno debajo del otro */
            BoxWithConstraints(m.padding(horizontal = 28.dp, vertical = 20.dp), contentAlignment = Alignment.Center) {
                val anchoCal = if (horizontal) min(maxWidth.value * 0.56f, maxHeight.value * 0.92f) else min(maxWidth.value * 0.7f, maxHeight.value * 0.55f)
                val tamDia = if (horizontal) min(maxWidth.value * 0.26f, maxHeight.value * 0.42f) else lado.value * 0.27f
                val fecha: @Composable () -> Unit = {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(semana, color = Color(0xFFF2B233), fontFamily = f, fontSize = (tamDia * 0.28f).sp * Letras.factor())
                            Spacer(Modifier.width(10.dp))
                            Text(mes, color = c.dTinta, fontFamily = f, fontSize = (tamDia * 0.28f).sp * Letras.factor())
                        }
                        Text("${ca.get(Calendar.DAY_OF_MONTH)}", color = c.dTinta, fontFamily = f, fontSize = tamDia.sp * Letras.factor(), lineHeight = tamDia.sp * Letras.factor())
                        Text(SimpleDateFormat("MMMM yyyy", ES).format(ahora).uppercase(), color = Color(0xFFF2B233), fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
                val calendario: @Composable () -> Unit = {
                    Box(Modifier.width(anchoCal.dp)) { CalendarioMes(ahora, c.copy(calendario = c.dTinta)) }
                }
                if (horizontal) Row(verticalAlignment = Alignment.CenterVertically) {
                    fecha()
                    Spacer(Modifier.width(28.dp))
                    calendario()
                } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    fecha()
                    calendario()
                }
            }
        }
        /* A la derecha la cara grande o la regla digital; se cambia tocando el reloj o con el chip, como la original */
        val ctxF = LocalContext.current
        val derecha: @Composable (Modifier) -> Unit = { m ->
            BoxWithConstraints(m, contentAlignment = Alignment.Center) {
                val ladoR = min(maxWidth.value * 0.82f, maxHeight.value * 0.74f).dp
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RelojCambiable(ahora, Variantes.fechaDigital, ladoR, { Variantes.fechaDigital = !Variantes.fechaDigital; Variantes.guardar(ctxF) }, pista = false)
                    BotonExpresivo(c.dTinta.copy(alpha = 0.08f), Modifier.padding(top = 8.dp).height(36.dp), onClick = { Variantes.fechaDigital = !Variantes.fechaDigital; Variantes.guardar(ctxF) }) {
                        Cambiante(if (Variantes.fechaDigital) "Analógico" else "Digital") {
                            Text(it, color = c.dTinta, fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp))
                        }
                    }
                }
            }
        }
        if (horizontal) Row(Modifier.fillMaxSize()) {
            izquierda(Modifier.weight(1f).fillMaxHeight())
            derecha(Modifier.weight(1f).fillMaxHeight())
        } else Column(Modifier.fillMaxSize()) {
            izquierda(Modifier.weight(1f).fillMaxWidth())
            derecha(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/* ——— Pantalla 6: Calendario grande. Blanco, el mes en rojo, la hora arriba y el día gigante detrás ——— */
@Composable
fun PantallaCalendario(ahora: Long) {
    val f = familiaDigitos()
    val ca = cal(ahora)
    val rojo = Color(0xFFE53935)
    val fondo = if (Ajustes.oscuro) Color(0xFF111111) else Color.White
    val tinta = if (Ajustes.oscuro) Color(0xFFF2B233) else Color(0xFF2A2522)
    val hoy = ca.get(Calendar.DAY_OF_MONTH)
    BoxWithConstraints(Modifier.fillMaxSize().background(fondo)) {
        val alto = maxHeight.value
        val ancho = maxWidth.value
        /* El día enorme, detrás de todo */
        Text(
            "$hoy", color = rojo, fontFamily = f, fontSize = (min(alto * 0.95f, ancho * 0.55f)).sp * Letras.factor(), lineHeight = (alto).sp * Letras.factor(),
            textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center)
        )
        Column(
            Modifier.align(Alignment.Center).width((min(ancho * 0.62f, alto * 1.15f)).dp).padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(SimpleDateFormat("MMMM yyyy", ES).format(ahora).replaceFirstChar { it.uppercase() }, color = rojo, fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                val h = (ca.get(Calendar.HOUR) .let { if (it == 0) 12 else it })
                TextoRodillo("$h:%02d".format(ca.get(Calendar.MINUTE)), TextStyle(fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 18.sp), rojo)
            }
            Spacer(Modifier.height(6.dp))
            /* El mes encima del número: domingo primero, como el original */
            val primero = (ca.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
            val inicio = primero.get(Calendar.DAY_OF_WEEK) - 1
            val dias = ca.getActualMaximum(Calendar.DAY_OF_MONTH)
            val anterior = (primero.clone() as Calendar).apply { add(Calendar.MONTH, -1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
            val celdas = ceil((inicio + dias) / 7f).toInt() * 7
            Row { listOf("D", "L", "M", "X", "J", "V", "S").forEach { Text(it, color = rojo, fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
            for (fila in 0 until celdas / 7) Row(Modifier.padding(top = 4.dp)) {
                for (col in 0 until 7) {
                    val k = fila * 7 + col
                    val (n, tenue) = when { k < inicio -> (anterior - inicio + k + 1) to true; k >= inicio + dias -> (k - inicio - dias + 1) to true; else -> (k - inicio + 1) to false }
                    val esHoy = !tenue && n == hoy
                    Box(Modifier.weight(1f).aspectRatio(1.35f), contentAlignment = Alignment.Center) {
                        if (esHoy) Box(Modifier.fillMaxHeight(0.95f).aspectRatio(1f).clip(CircleShape).background(Color(0xFFF2B233)))
                        Text("$n", fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = if (esHoy) Color(0xFF2A2522) else tinta.copy(alpha = if (tenue) 0.3f else 0.85f))
                    }
                }
            }
        }
    }
}

/* ——— Pantalla 8: la hora enorme en rojo, la fecha y la próxima alarma ——— */
@Composable
fun PantallaHoraGrande(ahora: Long) {
    val f = familiaDigitos()
    val ca = cal(ahora)
    val ctx = LocalContext.current
    val fondo = if (Ajustes.oscuro) Color(0xFF0A0908) else Color(0xFFEFEEE9)
    val proxima = remember(ahora / 30000) { Alarmas.proximaTexto(ctx) }
    /* Tocar la hora cambia su color (Rojo, Ámbar, Azul, Coral, Tinta), como la original */
    val pal = PALETA_GRANDE[Variantes.colorGrande.coerceIn(0, PALETA_GRANDE.size - 1)]
    val c1 by androidx.compose.animation.animateColorAsState(if (Ajustes.oscuro) pal.c1.second else pal.c1.first, tween(500), label = "c1")
    val c2 by androidx.compose.animation.animateColorAsState(if (Ajustes.oscuro) pal.c2.second else pal.c2.first, tween(500), label = "c2")
    BoxWithConstraints(Modifier.fillMaxSize().background(fondo)) {
        val tam = min(maxWidth.value * 0.3f, maxHeight.value * 0.62f)
        /* La hora gira como rodillo cada minuto */
        TextoRodillo(
            "%02d:%02d".format(ca.get(Calendar.HOUR_OF_DAY), ca.get(Calendar.MINUTE)),
            TextStyle(fontFamily = f, fontSize = tam.sp * Letras.factor(), lineHeight = tam.sp * Letras.factor()), c1, tabular = false,
            modifier = Modifier.align(Alignment.Center).pulsable(hundir = 0.96f) {
                Variantes.colorGrande = (Variantes.colorGrande + 1) % PALETA_GRANDE.size; Variantes.guardar(ctx)
            }
        )
        Text("Toca la hora para cambiar su color", color = c1.copy(alpha = 0.4f), fontFamily = INTER, fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 26.dp, bottom = 22.dp))
        Row(Modifier.align(Alignment.TopEnd).padding(top = 22.dp, end = 34.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(SimpleDateFormat("EEE d", ES).format(ahora).replace(".", "").uppercase(), color = c2, fontFamily = f, fontSize = 22.sp * Letras.factor())
            Spacer(Modifier.width(12.dp))
            /* Un anillito que se llena con los segundos */
            Canvas(Modifier.size(24.dp)) {
                val g = 3.dp.toPx()
                drawCircle(c2.copy(alpha = 0.2f), radius = size.minDimension / 2 - g / 2, style = Stroke(g))
                drawArc(c2, -90f, 360f * (ca.get(Calendar.SECOND) / 60f), false,
                    topLeft = Offset(g / 2, g / 2), size = Size(size.width - g, size.height - g), style = Stroke(g, cap = StrokeCap.Round))
            }
        }
        if (proxima != null) Text(
            "⏰ $proxima", color = c2.copy(alpha = 0.8f), fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 15.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp)
        )
    }
}

/* ——— Pantalla 4: Clima. A la izquierda tu ciudad, la temperatura y los próximos días; a la derecha la hora ——— */
object Clima {
    data class Dia(val nombre: String, val max: Int, val min: Int, val codigo: Int)
    data class Estado(val ciudad: String, val temp: Int, val humedad: Int, val codigo: Int, val max: Int, val min: Int, val dias: List<Dia>)

    var estado by mutableStateOf<Estado?>(null)
    /* Se abre desde la barra (chip "Ciudad") o la primera vez */
    var pedir by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun ciudad(ctx: Context): Triple<String, Double, Double>? {
        val p = ctx.getSharedPreferences("whyclock", Context.MODE_PRIVATE)
        val n = p.getString("ciudad", null) ?: return null
        return Triple(n, p.getFloat("lat", 0f).toDouble(), p.getFloat("lon", 0f).toDouble())
    }

    /* Busca la ciudad por su nombre (open-meteo, gratis y sin cuenta) y la guarda */
    fun buscarYGuardar(ctx: Context, nombre: String): Boolean {
        val q = URLEncoder.encode(nombre.trim(), "UTF-8")
        val r = JSONObject(URL("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=1&language=es").readText()).optJSONArray("results") ?: return false
        if (r.length() == 0) return false
        val o = r.getJSONObject(0)
        ctx.getSharedPreferences("whyclock", Context.MODE_PRIVATE).edit()
            .putString("ciudad", o.optString("name")).putFloat("lat", o.optDouble("latitude").toFloat()).putFloat("lon", o.optDouble("longitude").toFloat()).apply()
        return true
    }

    fun cargar(ctx: Context) {
        val (n, lat, lon) = ciudad(ctx) ?: return
        runCatching {
            val o = JSONObject(URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=4").readText())
            val cur = o.getJSONObject("current")
            val d = o.getJSONObject("daily")
            val fechas = d.getJSONArray("time")
            val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dias = (1 until fechas.length()).map { i ->
                Dia(SimpleDateFormat("EEE", ES).format(f.parse(fechas.getString(i))!!).replace(".", "").replaceFirstChar { it.uppercase() },
                    d.getJSONArray("temperature_2m_max").getDouble(i).toInt(), d.getJSONArray("temperature_2m_min").getDouble(i).toInt(), d.getJSONArray("weather_code").getInt(i))
            }
            estado = Estado(n, cur.getDouble("temperature_2m").toInt(), cur.getInt("relative_humidity_2m"), cur.getInt("weather_code"),
                d.getJSONArray("temperature_2m_max").getDouble(0).toInt(), d.getJSONArray("temperature_2m_min").getDouble(0).toInt(), dias)
            error = null
        }.onFailure { error = "Sin conexión" }
    }

    fun texto(codigo: Int) = when (codigo) {
        0 -> "Despejado"; 1, 2 -> "Poco nublado"; 3 -> "Nublado"; 45, 48 -> "Niebla"
        51, 53, 55, 56, 57 -> "Llovizna"; 61, 63, 65, 66, 67, 80, 81, 82 -> "Lluvia"
        71, 73, 75, 77, 85, 86 -> "Nieve"; 95, 96, 99 -> "Tormenta"; else -> ""
    }
    fun icono(codigo: Int) = when (codigo) {
        0 -> "☀️"; 1, 2 -> "🌤️"; 3 -> "☁️"; 45, 48 -> "🌫️"; in 51..67, in 80..82 -> "🌧️"; in 71..86 -> "❄️"; in 95..99 -> "⛈️"; else -> "·"
    }
}

@Composable
fun PantallaClima(ahora: Long) {
    val ctx = LocalContext.current
    val f = familiaDigitos()
    LaunchedEffect(Unit) { if (Clima.ciudad(ctx) == null) Clima.pedir = true }
    LaunchedEffect(Unit) { while (true) { withContext(Dispatchers.IO) { Clima.cargar(ctx) }; delay(30 * 60_000L) } }
    val oscuro = Ajustes.oscuro
    val fondo = if (oscuro) Color(0xFF111111) else Color(0xFFEFEEE9)
    val tinta = if (oscuro) Color(0xFFFFC23A) else Color(0xFF1C1C1E)
    val rojo = if (oscuro) Color(0xFFFF453A) else Color(0xFFE0392B)
    val ca = cal(ahora)
    BoxWithConstraints(Modifier.fillMaxSize().background(fondo)) {
        val horizontal = maxWidth > maxHeight
        val h = maxHeight.value
        val w = maxWidth.value
        val clima: @Composable (Modifier) -> Unit = { m ->
            Column(m.clickable { Clima.pedir = true }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                val e = Clima.estado
                Text(e?.ciudad ?: "Elige tu ciudad", color = tinta, fontFamily = f, fontSize = (h * 0.06f).sp * Letras.factor())
                if (e != null) {
                    Text("Humedad ${e.humedad}%", color = tinta.copy(alpha = 0.6f), fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("${e.temp}°", color = rojo, fontFamily = f, fontSize = (h * 0.24f).sp * Letras.factor(), lineHeight = (h * 0.26f).sp * Letras.factor())
                    Text("${Clima.icono(e.codigo)} ${Clima.texto(e.codigo)}", color = tinta, fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("↓ ${e.min}°   ↑ ${e.max}°", color = tinta.copy(alpha = 0.7f), fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        e.dias.forEach { d ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(d.nombre, color = tinta, fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(Clima.icono(d.codigo), fontSize = 20.sp)
                                Text("${d.max}° ${d.min}°", color = tinta.copy(alpha = 0.7f), fontFamily = INTER, fontSize = 11.sp)
                            }
                        }
                    }
                } else Text(Clima.error ?: "Toca para elegir", color = tinta.copy(alpha = 0.6f), fontFamily = INTER, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
        val hora: @Composable (Modifier) -> Unit = { m ->
            Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                val hh = ca.get(Calendar.HOUR).let { if (it == 0) 12 else it }
                val t = min(w * (if (horizontal) 0.2f else 0.32f), h * (if (horizontal) 0.34f else 0.2f))
                TextoRodillo("%02d".format(hh), TextStyle(fontFamily = f, fontSize = t.sp * Letras.factor(), lineHeight = t.sp * Letras.factor()), tinta)
                TextoRodillo("%02d".format(ca.get(Calendar.MINUTE)), TextStyle(fontFamily = f, fontSize = t.sp * Letras.factor(), lineHeight = t.sp * Letras.factor()), tinta)
                Text(if (ca.get(Calendar.HOUR_OF_DAY) >= 12) "PM" else "AM", color = tinta.copy(alpha = 0.7f), fontFamily = f, fontSize = 18.sp * Letras.factor())
            }
        }
        if (horizontal) Row(Modifier.fillMaxSize()) { clima(Modifier.weight(1f).fillMaxHeight()); hora(Modifier.weight(1f).fillMaxHeight()) }
        else Column(Modifier.fillMaxSize()) { clima(Modifier.weight(1f).fillMaxWidth()); hora(Modifier.weight(1f).fillMaxWidth()) }
    }
}

/* El cuadro para elegir tu ciudad (se abre desde cualquier pantalla) */
@Composable
fun DialogoCiudad() {
    val ctx = LocalContext.current
    val alcance = rememberCoroutineScope()
    if (Clima.pedir) {
        var texto by remember { mutableStateOf(Clima.ciudad(ctx)?.first ?: "") }
        var buscando by remember { mutableStateOf(false) }
        var falla by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { Clima.pedir = false },
            title = { Text("Tu ciudad") },
            text = {
                Column {
                    BasicTextField(texto, { texto = it; falla = false }, singleLine = true, textStyle = TextStyle(fontSize = 18.sp, color = Color(0xFF1C1C1E)),
                        modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF9A927F), RoundedCornerShape(12.dp)).padding(12.dp))
                    if (falla) Text("No la encontré. Prueba con otro nombre.", color = Color(0xFFE0392B), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                }
            },
            confirmButton = {
                TextButton(enabled = !buscando && texto.isNotBlank(), onClick = {
                    buscando = true
                    alcance.launch {
                        val ok = withContext(Dispatchers.IO) { runCatching { Clima.buscarYGuardar(ctx, texto) }.getOrDefault(false) }
                        buscando = false
                        if (ok) { Clima.pedir = false; withContext(Dispatchers.IO) { Clima.cargar(ctx) } } else falla = true
                    }
                }) { Text(if (buscando) "Buscando…" else "Listo") }
            },
            dismissButton = { TextButton(onClick = { Clima.pedir = false }) { Text("Cancelar") } }
        )
    }
}
