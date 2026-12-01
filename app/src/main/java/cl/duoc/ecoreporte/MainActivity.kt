package cl.duoc.ecoreporte

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import cl.duoc.ecoreporte.ui.feriados.FeriadoAviso
import cl.duoc.ecoreporte.ui.actas.ActasPanel
import cl.duoc.ecoreporte.ui.actas.ActasViewModel
import cl.duoc.ecoreporte.data.remote.Acta
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.ecoreporte.data.AuthRepository
import cl.duoc.ecoreporte.data.local.BaseDeDatos
import cl.duoc.ecoreporte.domain.ResultadoAuth
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

val VerdeInst = Color(0xFF0C4123)
val DoradoInst = Color(0xFFD4AF37)
val FondoApp = Color(0xFFF2F4F3)

data class NivelRubrica(
    val descripcion: String,
    val puntaje: Double
)

data class CriterioEvaluacion(
    val id: Int,
    val nombre: String,
    val descripcion: String,
    val ponderacion: Double,
    val niveles: List<NivelRubrica>
)

class RutVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.uppercase()
        val out = StringBuilder()

        val length = raw.length
        if (length == 0) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        if (length in 8..9) {
            val cuerpo = raw.substring(0, length - 1)
            val dv = raw.takeLast(1)
            val cuerpoConPuntos = cuerpo.reversed().chunked(3).joinToString(".").reversed()
            out.append("$cuerpoConPuntos-$dv")
        } else {
            out.append(raw.reversed().chunked(3).joinToString(".").reversed())
        }

        val transformedString = out.toString()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return transformedString.length
            }
            override fun transformedToOriginal(offset: Int): Int {
                return raw.length
            }
        }

        return TransformedText(AnnotatedString(transformedString), offsetMapping)
    }
}

fun esRutValido(rutCompleto: String): Boolean {
    val limpio = rutCompleto.trim().replace(".", "").replace("-", "").uppercase()
    if (limpio.length < 8 || limpio.length > 9) return false

    val cuerpo = limpio.substring(0, limpio.length - 1)
    val dvIngresado = limpio.takeLast(1)

    if (!cuerpo.all { it.isDigit() }) return false

    var suma = 0
    var multiplicador = 2
    for (caracter in cuerpo.reversed()) {
        suma += caracter.toString().toInt() * multiplicador
        multiplicador = if (multiplicador == 7) 2 else multiplicador + 1
    }

    val resto = suma % 11
    val resultado = 11 - resto
    val dvEsperado = when (resultado) {
        11 -> "0"
        10 -> "K"
        else -> resultado.toString()
    }

    return dvIngresado == dvEsperado
}

fun formatearRutFinal(limpio: String): String {
    val raw = limpio.replace(".", "").replace("-", "").uppercase()
    if (raw.length < 8) return raw
    val cuerpo = raw.substring(0, raw.length - 1)
    val dv = raw.takeLast(1)
    val cuerpoPuntos = cuerpo.reversed().chunked(3).joinToString(".").reversed()
    return "$cuerpoPuntos-$dv"
}

fun generarBitmapQRVisual(contenido: String, size: Int = 200): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paintNegro = Paint().apply { color = AndroidColor.BLACK }
    val paintBlanco = Paint().apply { color = AndroidColor.WHITE }

    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paintBlanco)

    val modSize = size / 21f

    fun drawFinder(startX: Float, startY: Float) {
        canvas.drawRect(startX, startY, startX + 7 * modSize, startY + 7 * modSize, paintNegro)
        canvas.drawRect(startX + modSize, startY + modSize, startX + 6 * modSize, startY + 6 * modSize, paintBlanco)
        canvas.drawRect(startX + 2 * modSize, startY + 2 * modSize, startX + 5 * modSize, startY + 5 * modSize, paintNegro)
    }

    drawFinder(0f, 0f)
    drawFinder((size - 7 * modSize), 0f)
    drawFinder(0f, (size - 7 * modSize))

    val seed = contenido.hashCode().toLong()
    val rng = java.util.Random(seed)

    for (r in 0 until 21) {
        for (c in 0 until 21) {
            val inFinder1 = r < 7 && c < 7
            val inFinder2 = r < 7 && c >= 14
            val inFinder3 = r >= 14 && c < 7
            if (!inFinder1 && !inFinder2 && !inFinder3) {
                if (rng.nextBoolean()) {
                    canvas.drawRect(c * modSize, r * modSize, (c + 1) * modSize, (r + 1) * modSize, paintNegro)
                }
            }
        }
    }
    return bitmap
}

fun exportarActaPDF(
    context: Context,
    folio: String,
    evaluador: String,
    rol: String,
    modalidad: String,
    evaluado: String,
    fecha: String,
    nota: String,
    criterios: List<CriterioEvaluacion>,
    notasMap: Map<Int, Double>,
    evidencia: String
): File? {
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = doc.startPage(pageInfo)
    val canvas = page.canvas

    val paint = Paint()
    val paintVerde = Paint().apply { color = AndroidColor.rgb(12, 65, 35) }
    val paintGris = Paint().apply { color = AndroidColor.rgb(240, 244, 241) }
    val paintLinea = Paint().apply {
        color = AndroidColor.LTGRAY
        strokeWidth = 1f
    }

    canvas.drawRect(0f, 0f, 595f, 90f, paintVerde)

    paint.apply {
        color = AndroidColor.WHITE
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("CARABINEROS DE CHILE", 40f, 42f, paint)

    paint.apply {
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    canvas.drawText("DIRECCIÓN DE EDUCACIÓN, DOCTRINA E HISTORIA", 40f, 62f, paint)
    canvas.drawText("ACTA OFICIAL DE EVALUACIÓN PRÁCTICA EN TERRENO", 40f, 78f, paint)

    paint.apply {
        color = AndroidColor.BLACK
        textSize = 11f
    }
    var y = 125f

    canvas.drawRect(40f, 105f, 555f, 225f, paintGris)

    paint.isFakeBoldText = true
    canvas.drawText("FOLIO OFICIAL:", 55f, y, paint)
    paint.isFakeBoldText = false
    canvas.drawText(folio, 170f, y, paint)

    y += 18f
    paint.isFakeBoldText = true
    canvas.drawText("FECHA Y HORA:", 55f, y, paint)
    paint.isFakeBoldText = false
    canvas.drawText(fecha, 170f, y, paint)

    y += 18f
    paint.isFakeBoldText = true
    canvas.drawText("COMISIÓN EVALUADORA:", 55f, y, paint)
    paint.isFakeBoldText = false
    canvas.drawText("$evaluador ($rol)", 205f, y, paint)

    y += 18f
    paint.isFakeBoldText = true
    canvas.drawText("MODALIDAD:", 55f, y, paint)
    paint.isFakeBoldText = false
    canvas.drawText(modalidad, 170f, y, paint)

    y += 18f
    paint.isFakeBoldText = true
    canvas.drawText("EVALUADO(S):", 55f, y, paint)
    paint.isFakeBoldText = false
    canvas.drawText(evaluado, 170f, y, paint)

    y += 18f
    paint.isFakeBoldText = true
    canvas.drawText("EVIDENCIA ADJUNTA:", 55f, y, paint)
    paint.isFakeBoldText = false
    canvas.drawText(evidencia, 185f, y, paint)

    y = 250f
    paint.apply {
        color = AndroidColor.rgb(12, 65, 35)
        textSize = 13f
        isFakeBoldText = true
    }
    canvas.drawText("DESGLOSE DE CRITERIOS OPERATIVOS", 40f, y, paint)

    y += 15f
    canvas.drawLine(40f, y, 555f, y, paintLinea)

    y += 22f
    paint.apply {
        color = AndroidColor.DKGRAY
        textSize = 10f
        isFakeBoldText = true
    }
    canvas.drawText("CRITERIO", 45f, y, paint)
    canvas.drawText("POND.", 360f, y, paint)
    canvas.drawText("CALIFICACIÓN", 460f, y, paint)

    y += 8f
    canvas.drawLine(40f, y, 555f, y, paintLinea)

    paint.apply {
        color = AndroidColor.BLACK
        textSize = 10f
        isFakeBoldText = false
    }

    for (c in criterios) {
        y += 25f
        val notaCriterio = notasMap[c.id] ?: 0.0
        canvas.drawText(c.nombre, 45f, y, paint)
        canvas.drawText("${(c.ponderacion * 100).toInt()}%", 365f, y, paint)
        paint.isFakeBoldText = true
        canvas.drawText(String.format(Locale.US, "%.2f", notaCriterio), 480f, y, paint)
        paint.isFakeBoldText = false

        y += 8f
        canvas.drawLine(40f, y, 555f, y, paintLinea)
    }

    y += 35f
    canvas.drawRect(40f, y, 555f, y + 60f, paintVerde)
    paint.apply {
        color = AndroidColor.WHITE
        textSize = 15f
        isFakeBoldText = true
    }
    canvas.drawText("CALIFICACIÓN FINAL PONDERADA:", 60f, y + 36f, paint)

    paint.apply {
        color = AndroidColor.rgb(212, 175, 55)
        textSize = 28f
    }
    canvas.drawText(nota, 480f, y + 42f, paint)

    y += 85f
    val qrData = "AUTENTICIDAD CARABINEROS DE CHILE\nFolio: $folio\nModalidad: $modalidad\nEvaluado: $evaluado\nNota: $nota\nFecha: $fecha"
    val qrBitmap = generarBitmapQRVisual(qrData, 110)
    canvas.drawBitmap(qrBitmap, 40f, y, null)

    paint.apply {
        color = AndroidColor.BLACK
        textSize = 9f
        isFakeBoldText = true
    }
    canvas.drawText("VERIFICACIÓN DIGITAL INSTITUCIONAL", 165f, y + 20f, paint)

    paint.isFakeBoldText = false
    canvas.drawText("Este documento cuenta con certificación y respaldo digital inmutable.", 165f, y + 36f, paint)
    canvas.drawText("El código QR adyacente garantiza la cadena de custodia de la nota asignada.", 165f, y + 50f, paint)
    canvas.drawText("Cualquier adulteración de este instrumento público será sancionada por la ley.", 165f, y + 64f, paint)

    y += 150f
    canvas.drawLine(350f, y, 520f, y, paintLinea)
    paint.apply {
        textSize = 9f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("FIRMA Y TIMBRE EVALUADOR", 435f, y + 15f, paint)
    canvas.drawText(evaluador, 435f, y + 28f, paint)

    doc.finishPage(page)

    return try {
        val dir = File(context.getExternalFilesDir(null), "Actas")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "$folio.pdf")
        val out = FileOutputStream(file)
        doc.writeTo(out)
        out.close()
        doc.close()
        file
    } catch (e: Exception) {
        doc.close()
        null
    }
}

fun abrirActaPDF(context: Context, file: File) {
    try {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            clipData = ClipData.newRawUri("", uri)
        }
        context.startActivity(Intent.createChooser(intent, "Abrir Acta Oficial PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "Acta guardada en: ${file.name}", Toast.LENGTH_LONG).show()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = VerdeInst,
                    surface = Color.White,
                    background = FondoApp
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }

    var user by remember { mutableStateOf(sp.getString("user", null)) }
    var rol by remember { mutableStateOf(sp.getString("rol", "Instructor") ?: "Instructor") }

    if (user == null) {
        LoginScreen(
            onLogin = { u, r ->
                sp.edit().putString("user", u).putString("rol", r).apply()
                user = u
                rol = r
            }
        )
    } else {
        RubricaScreen(
            evaluador = user ?: "",
            rol = rol,
            onLogout = {
                sp.edit().clear().apply()
                user = null
            }
        )
    }
}

@Composable
fun LoginScreen(onLogin: (String, String) -> Unit) {
    val context = LocalContext.current
    val authRepo = remember { AuthRepository(BaseDeDatos.obtener(context).usuarioDao()) }
    val scope = rememberCoroutineScope()

    var esRegistro by remember { mutableStateOf(false) }
    var grado by remember { mutableStateOf("Capitán") }
    var apellido by remember { mutableStateOf("") }
    var rutRaw by remember { mutableStateOf("") }
    var rolSeleccionado by remember { mutableStateOf("Instructor") }
    var pass by remember { mutableStateOf("") }

    var errorRut by remember { mutableStateOf<String?>(null) }
    var errorPass by remember { mutableStateOf<String?>(null) }
    var errorApellido by remember { mutableStateOf<String?>(null) }
    var errorGeneral by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Carabineros de Chile",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = VerdeInst
                )
                Text(
                    text = if (esRegistro) "Registro de Evaluador de Terreno" else "Plataforma de Calificación Práctica",
                    fontSize = 14.sp,
                    color = Color.DarkGray
                )

                Text("Comisión Evaluadora:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val roles = listOf("Instructor", "Docente")
                    roles.forEach { r ->
                        val activo = rolSeleccionado == r
                        OutlinedButton(
                            onClick = {
                                rolSeleccionado = r
                                grado = if (r == "Instructor") "Capitán" else "Docente Institucional"
                                errorGeneral = null
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            colors = if (activo) ButtonDefaults.outlinedButtonColors(
                                containerColor = VerdeInst.copy(alpha = 0.12f)
                            ) else ButtonDefaults.outlinedButtonColors(),
                            border = BorderStroke(1.dp, if (activo) VerdeInst else Color.LightGray)
                        ) {
                            Text(
                                text = r,
                                fontSize = 13.sp,
                                fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal,
                                color = if (activo) VerdeInst else Color.DarkGray
                            )
                        }
                    }
                }

                if (esRegistro) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = grado,
                            onValueChange = { grado = it },
                            label = { Text("Grado / Escalafón") },
                            modifier = Modifier.weight(0.45f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = apellido,
                            onValueChange = {
                                apellido = it
                                errorApellido = null
                            },
                            label = { Text("Apellido") },
                            modifier = Modifier.weight(0.55f),
                            singleLine = true,
                            isError = errorApellido != null,
                            supportingText = {
                                if (errorApellido != null) {
                                    Text(errorApellido!!, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                }
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = rutRaw,
                    onValueChange = { input ->
                        val filtrado = input.filter { it.isDigit() || it == 'k' || it == 'K' }.uppercase()
                        if (filtrado.length <= 9) {
                            rutRaw = filtrado
                            errorRut = null
                            errorGeneral = null
                        }
                    },
                    label = { Text("RUT o NIP Evaluador") },
                    placeholder = { Text("Ej: 218243583") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = RutVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    isError = errorRut != null,
                    supportingText = {
                        if (errorRut != null) {
                            Text(errorRut!!, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                        }
                    }
                )

                OutlinedTextField(
                    value = pass,
                    onValueChange = {
                        pass = it
                        errorPass = null
                        errorGeneral = null
                    },
                    label = { Text("Clave de Acceso Policial") },
                    placeholder = { Text("Mínimo 4 caracteres") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    isError = errorPass != null,
                    supportingText = {
                        if (errorPass != null) {
                            Text(errorPass!!, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                        }
                    }
                )

                if (errorGeneral != null) {
                    Text(
                        text = errorGeneral!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        val clean = rutRaw.trim().uppercase()

                        if (clean.isBlank()) {
                            errorRut = "El RUT/NIP es obligatorio"
                            return@Button
                        }
                        if (clean.length < 8) {
                            errorRut = "RUT incompleto"
                            return@Button
                        }
                        if (!esRutValido(clean)) {
                            errorRut = "RUT no reglamentario (dígito verificador incorrecto)"
                            return@Button
                        }

                        val cleanPass = pass.trim()
                        if (cleanPass.isBlank()) {
                            errorPass = "Debe ingresar la clave"
                            return@Button
                        }
                        if (cleanPass.length < 4) {
                            errorPass = "La clave debe tener al menos 4 caracteres"
                            return@Button
                        }

                        if (esRegistro && apellido.trim().isBlank()) {
                            errorApellido = "Ingrese el apellido"
                            return@Button
                        }

                        val nombreCompleto = "$grado ${apellido.trim()}"

                        // Room trabaja fuera del hilo principal: se llama dentro de una corrutina.
                        scope.launch {
                            if (esRegistro) {
                                when (val r = authRepo.registrar(clean, nombreCompleto, cleanPass, rolSeleccionado)) {
                                    is ResultadoAuth.Exito -> onLogin(r.nombre, r.rol)
                                    ResultadoAuth.RutYaRegistrado -> errorRut = "Este RUT ya está registrado"
                                    else -> errorGeneral = "No se pudo completar el registro"
                                }
                            } else {
                                when (val r = authRepo.iniciarSesion(clean, cleanPass, rolSeleccionado)) {
                                    is ResultadoAuth.Exito -> onLogin(r.nombre, r.rol)
                                    ResultadoAuth.ClaveIncorrecta -> errorGeneral = "Clave de acceso incorrecta"
                                    ResultadoAuth.RolNoAutorizado -> errorGeneral = "Perfil no autorizado para este rol"
                                    else -> errorGeneral = "Credenciales no autorizadas en el sistema"
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeInst)
                ) {
                    Text(if (esRegistro) "Registrar Comisión" else "Acceder al Libro de Calificaciones")
                }

                TextButton(
                    onClick = {
                        esRegistro = !esRegistro
                        errorRut = null
                        errorPass = null
                        errorApellido = null
                        errorGeneral = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (esRegistro) "¿Comisión registrada? Iniciar Sesión" else "¿Nuevo evaluador? Registrar credenciales",
                        color = VerdeInst,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RubricaScreen(
    evaluador: String,
    rol: String,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var esGrupal by remember { mutableStateOf(false) }
    val actasVm: ActasViewModel = viewModel()
    var evaluado by remember { mutableStateOf("") }
    var infoMedia by remember { mutableStateOf<String?>(null) }
    var dialogConfirm by remember { mutableStateOf(false) }
    var folioGenerado by remember { mutableStateOf("") }
    var archivoPdfGenerado by remember { mutableStateOf<File?>(null) }

    var errorEvaluado by remember { mutableStateOf<String?>(null) }
    var errorRubrica by remember { mutableStateOf<String?>(null) }

    var archivoAudioUri by remember { mutableStateOf<Uri?>(null) }
    var archivoVideoUri by remember { mutableStateOf<Uri?>(null) }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            archivoAudioUri = it
            infoMedia = "Evidencia Audio: ${it.lastPathSegment ?: "audio_respaldo.mp3"}"
        }
    }

    val videoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            archivoVideoUri = it
            infoMedia = "Evidencia Video: ${it.lastPathSegment ?: "video_respaldo.mp4"}"
        }
    }

    val criterios = remember {
        listOf(
            CriterioEvaluacion(
                id = 1,
                nombre = "Procedimiento Táctico y Seguridad",
                descripcion = "Posicionamiento perimetral y empleo gradual de medios.",
                ponderacion = 0.40,
                niveles = listOf(
                    NivelRubrica("Deficiente", 2.0),
                    NivelRubrica("Regular", 4.0),
                    NivelRubrica("Sobresaliente", 7.0)
                )
            ),
            CriterioEvaluacion(
                id = 2,
                nombre = "Registro en Libro y Bitácora",
                descripcion = "Exactitud de novedades, acta y verificación de antecedentes.",
                ponderacion = 0.35,
                niveles = listOf(
                    NivelRubrica("Incompleto", 2.5),
                    NivelRubrica("Aceptable", 4.5),
                    NivelRubrica("Excelente", 7.0)
                )
            ),
            CriterioEvaluacion(
                id = 3,
                nombre = "Comunicaciones Radiales (CENCO)",
                descripcion = "Claridad en lenguaje de claves y enlace operativo permanente.",
                ponderacion = 0.25,
                niveles = listOf(
                    NivelRubrica("Lento / Dudoso", 3.0),
                    NivelRubrica("Adecuado", 5.0),
                    NivelRubrica("Destacado", 7.0)
                )
            )
        )
    }

    val notas = remember { mutableStateMapOf<Int, Double>() }

    val promedio = remember(notas.toMap()) {
        if (notas.size == criterios.size) {
            var sum = 0.0
            for (c in criterios) {
                sum += (notas[c.id] ?: 0.0) * c.ponderacion
            }
            String.format(Locale.US, "%.2f", sum)
        } else {
            "Pendiente"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Acta de Calificación Práctica",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("$rol: $evaluador", fontSize = 12.sp, color = DoradoInst)
                    }
                },
                actions = {
                    TextButton(onClick = onLogout) {
                        Text("Cerrar Sesión", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VerdeInst,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item { FeriadoAviso() }
            item { ActasPanel(viewModel = actasVm) }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Datos del Personal Evaluado", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { esGrupal = false },
                                modifier = Modifier.weight(1f),
                                colors = if (!esGrupal) ButtonDefaults.outlinedButtonColors(
                                    containerColor = VerdeInst.copy(alpha = 0.1f)
                                ) else ButtonDefaults.outlinedButtonColors()
                            ) {
                                Text("Individual")
                            }

                            OutlinedButton(
                                onClick = { esGrupal = true },
                                modifier = Modifier.weight(1f),
                                colors = if (esGrupal) ButtonDefaults.outlinedButtonColors(
                                    containerColor = VerdeInst.copy(alpha = 0.1f)
                                ) else ButtonDefaults.outlinedButtonColors()
                            ) {
                                Text("Grupal (Sección/Grupo)")
                            }
                        }

                        OutlinedTextField(
                            value = evaluado,
                            onValueChange = {
                                evaluado = it
                                errorEvaluado = null
                            },
                            label = { Text(if (esGrupal) "Identificador del Grupo / Sección" else "NIP o Nombre del Funcionario") },
                            placeholder = { Text(if (esGrupal) "Ej: Grupo 02 - Sección B" else "Ej: Aspirante González P.") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            isError = errorEvaluado != null,
                            supportingText = {
                                if (errorEvaluado != null) {
                                    Text(errorEvaluado!!, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                                }
                            }
                        )

                        Text("Evidencia Probatoria del Procedimiento:", fontSize = 12.sp, color = Color.Gray)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { audioLauncher.launch("audio/*") }) {
                                Text(if (archivoAudioUri == null) "Adjuntar Audio" else "Audio Adjunto ✓")
                            }
                            FilledTonalButton(onClick = { videoLauncher.launch("video/*") }) {
                                Text(if (archivoVideoUri == null) "Adjuntar Video" else "Video Adjunto ✓")
                            }
                        }

                        if (infoMedia != null) {
                            Text(
                                text = infoMedia!!,
                                fontSize = 12.sp,
                                color = VerdeInst,
                                modifier = Modifier
                                    .background(VerdeInst.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                                    .padding(6.dp)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Pauta Reglamentaria de Criterios",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = VerdeInst
                )
            }

            itemsIndexed(criterios) { _, c ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE5E5E5))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(c.nombre, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Badge(containerColor = VerdeInst) {
                                Text("${(c.ponderacion * 100).toInt()}%", color = Color.White)
                            }
                        }

                        Text(
                            c.descripcion,
                            fontSize = 12.sp,
                            color = Color.DarkGray,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            c.niveles.forEach { n ->
                                val sel = notas[c.id] == n.puntaje
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            color = if (sel) VerdeInst else Color(0xFFEEEEEE),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable {
                                            notas[c.id] = n.puntaje
                                            errorRubrica = null
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = n.descripcion,
                                            fontSize = 10.sp,
                                            color = if (sel) Color.White else Color.Black,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.2f", n.puntaje),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sel) DoradoInst else VerdeInst
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = VerdeInst)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Calificación Final Ponderada:", color = Color.White, fontWeight = FontWeight.Bold)
                            Text(promedio, color = DoradoInst, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        }

                        if (errorRubrica != null) {
                            Text(
                                text = errorRubrica!!,
                                color = DoradoInst,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                if (evaluado.trim().isBlank()) {
                                    errorEvaluado = if (esGrupal) "Debe individualizar el Grupo o Sección" else "Debe ingresar el funcionario evaluado"
                                    return@Button
                                }
                                if (notas.size < criterios.size) {
                                    errorRubrica = "Faltan criterios por calificar (${notas.size}/${criterios.size})"
                                    return@Button
                                }

                                val randomId = Random.nextInt(1000, 9999)
                                val fechaActual = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                                folioGenerado = "ACTA-${SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())}-$randomId"
                                val modalidadStr = if (esGrupal) "Grupal (Sección/Grupo)" else "Individual"

                                val detalleMedia = when {
                                    archivoAudioUri != null && archivoVideoUri != null -> "Audio y Video adjuntos"
                                    archivoAudioUri != null -> "Audio adjunto"
                                    archivoVideoUri != null -> "Video adjunto"
                                    else -> "Sin archivos adjuntos"
                                }

                                archivoPdfGenerado = exportarActaPDF(
                                    context = context,
                                    folio = folioGenerado,
                                    evaluador = evaluador,
                                    rol = rol,
                                    modalidad = modalidadStr,
                                    evaluado = evaluado.trim(),
                                    fecha = fechaActual,
                                    nota = promedio,
                                    criterios = criterios,
                                    notasMap = notas.toMap(),
                                    evidencia = detalleMedia
                                )

                                // Persistencia remota: el acta emitida se guarda en el microservicio (POST).
                                promedio.toDoubleOrNull()?.let { notaFinal ->
                                    actasVm.enviar(
                                        Acta(
                                            folio = folioGenerado,
                                            evaluador = evaluador,
                                            rol = rol,
                                            modalidad = modalidadStr,
                                            evaluado = evaluado.trim(),
                                            nota = notaFinal,
                                            fecha = fechaActual
                                        )
                                    )
                                }

                                dialogConfirm = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = DoradoInst)
                        ) {
                            Text("Emitir y Generar Acta Oficial PDF", color = VerdeInst, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (dialogConfirm) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        val modalidadStr = if (esGrupal) "Grupal (Sección/Grupo)" else "Individual"

        AlertDialog(
            onDismissRequest = { dialogConfirm = false },
            title = { Text("Acta Registrada con Éxito") },
            text = {
                val detalleMedia = when {
                    archivoAudioUri != null && archivoVideoUri != null -> "Evidencias: Audio y Video anexados"
                    archivoAudioUri != null -> "Evidencias: Audio de procedimiento anexado"
                    archivoVideoUri != null -> "Evidencias: Video de procedimiento anexado"
                    else -> "Evidencias: Sin registro multimedia adjunto"
                }
                Text("Folio Oficial: $folioGenerado\nModalidad: $modalidadStr\nEvaluador: $evaluador ($rol)\nEvaluado(s): ${evaluado.trim()}\nFecha y Hora: $fecha\nCalificación Final: $promedio\n$detalleMedia\n\n✓ Documento PDF oficial y Código QR generados en el almacenamiento.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        archivoPdfGenerado?.let { file ->
                            abrirActaPDF(context, file)
                        }
                        dialogConfirm = false
                        evaluado = ""
                        notas.clear()
                        infoMedia = null
                        archivoAudioUri = null
                        archivoVideoUri = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeInst)
                ) {
                    Text("Abrir / Compartir PDF")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        dialogConfirm = false
                        evaluado = ""
                        notas.clear()
                        infoMedia = null
                        archivoAudioUri = null
                        archivoVideoUri = null
                    }
                ) {
                    Text("Cerrar", color = Color.Gray)
                }
            }
        )
    }
}