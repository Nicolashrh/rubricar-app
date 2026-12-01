package cl.duoc.ecoreporte.ui.actas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.ecoreporte.VerdeInst
import cl.duoc.ecoreporte.domain.parsearIdActa
import cl.duoc.ecoreporte.domain.parsearNota

/**
 * Tarjeta de persistencia remota: operaciones sobre las actas guardadas en el microservicio.
 * El POST ocurre solo al emitir un acta; aquí se listan, consultan, actualizan y eliminan.
 */
@Composable
fun ActasPanel(viewModel: ActasViewModel = viewModel()) {
    val estado by viewModel.estado.collectAsState()
    val pendiente by viewModel.pendiente.collectAsState()
    var id by remember { mutableStateOf("") }
    var nota by remember { mutableStateOf("") }
    var errorId by remember { mutableStateOf<String?>(null) }
    var errorNota by remember { mutableStateOf<String?>(null) }
    val ocupado = estado is ActasUiState.Cargando

    // Validaciones del formulario: devuelven el valor o null (y muestran el error en el campo).
    fun idValido(): Long? {
        val numero = parsearIdActa(id)
        errorId = if (numero == null) "Ingrese un ID numérico mayor a 0" else null
        return numero
    }

    fun notaValida(): Double? {
        val valor = parsearNota(nota)
        errorNota = if (valor == null) "La nota debe estar entre 1.0 y 7.0" else null
        return valor
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Actas en el microservicio (Spring Boot)",
                color = VerdeInst,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )

            pendiente?.let { acta ->
                Button(
                    onClick = { viewModel.enviar(acta) },
                    enabled = !ocupado,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = VerdeInst)
                ) {
                    Text("Reintentar envío de ${acta.folio} (POST)")
                }
            }

            OutlinedButton(
                onClick = { viewModel.listar() },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Listar actas (GET)")
            }

            OutlinedTextField(
                value = id,
                onValueChange = {
                    id = it.filter { c -> c.isDigit() }.take(9)
                    errorId = null
                },
                label = { Text("ID de acta") },
                singleLine = true,
                isError = errorId != null,
                supportingText = { errorId?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { idValido()?.let { viewModel.consultar(it) } },
                    enabled = !ocupado,
                    modifier = Modifier.weight(1f)
                ) { Text("Consultar (GET)") }

                OutlinedButton(
                    onClick = { idValido()?.let { viewModel.eliminar(it) } },
                    enabled = !ocupado,
                    modifier = Modifier.weight(1f)
                ) { Text("Eliminar (DELETE)") }
            }

            OutlinedTextField(
                value = nota,
                onValueChange = {
                    nota = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(4)
                    errorNota = null
                },
                label = { Text("Nueva nota (1.0 - 7.0)") },
                singleLine = true,
                isError = errorNota != null,
                supportingText = { errorNota?.let { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val idActa = idValido()
                    val notaNueva = notaValida()
                    if (idActa != null && notaNueva != null) viewModel.actualizarNota(idActa, notaNueva)
                },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = VerdeInst)
            ) {
                Text("Actualizar nota (PUT)")
            }

            when (val e = estado) {
                ActasUiState.Inactivo -> {}
                ActasUiState.Cargando -> CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = VerdeInst
                )
                is ActasUiState.Exito -> Column {
                    Text(e.titulo, color = VerdeInst, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(e.detalle, fontSize = 12.sp)
                }
                is ActasUiState.Lista -> Column {
                    Text(
                        if (e.actas.isEmpty()) "No hay actas registradas." else "${e.actas.size} acta(s) en el servidor",
                        color = VerdeInst,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    e.actas.take(20).forEach {
                        Text("#${it.id} · ${it.folio} · ${it.evaluado} · nota ${it.nota}", fontSize = 12.sp)
                    }
                }
                is ActasUiState.Error -> Text(e.mensaje, color = Color(0xFFB3261E), fontSize = 12.sp)
            }
        }
    }
}
