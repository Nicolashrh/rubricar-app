package cl.duoc.ecoreporte.ui.feriados

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.ecoreporte.domain.formatearFecha

/**
 * Tarjeta que avisa si hoy es feriado en Chile y cuál es el próximo.
 * Sirve para no programar evaluaciones en días no hábiles.
 */
@Composable
fun FeriadoAviso(viewModel: FeriadosViewModel = viewModel()) {
    val estado by viewModel.estado.collectAsState()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Calendario de feriados (Chile)", fontWeight = FontWeight.Bold, fontSize = 14.sp)

            when (val e = estado) {
                is FeriadosUiState.Cargando -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Consultando feriados...", fontSize = 14.sp)
                }

                is FeriadosUiState.Exito -> {
                    if (e.deHoy != null) {
                        Text(
                            "Hoy es feriado: ${e.deHoy.localName}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text("Hoy no es feriado.", fontSize = 14.sp)
                    }
                    if (e.proximo != null) {
                        Text(
                            "Próximo feriado: ${e.proximo.localName} (${formatearFecha(e.proximo.date)})",
                            fontSize = 14.sp
                        )
                    } else {
                        Text("No quedan feriados este año.", fontSize = 14.sp)
                    }
                }

                is FeriadosUiState.Error -> {
                    Text(e.mensaje, fontSize = 14.sp, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { viewModel.cargar() }) { Text("Reintentar") }
                }
            }
        }
    }
}
