package cxt.robertytocerva.crpn

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val neo4jService = remember { Neo4jService() }
    val scope = rememberCoroutineScope()

    MaterialTheme {
        var certificados by remember { mutableStateOf(listOf<CertificadoSSL>()) }
        var relaciones by remember { mutableStateOf(mapOf<String, List<RelacionCertificado>>()) }
        var dominio by remember { mutableStateOf("") }
        var emisor by remember { mutableStateOf("") }
        var fechaEmision by remember { mutableStateOf("") }
        var fechaExpiracion by remember { mutableStateOf("") }
        var clavePublica by remember { mutableStateOf("") }
        var revocado by remember { mutableStateOf(false) }
        var editingCertificado by remember { mutableStateOf<CertificadoSSL?>(null) }
        var showEmisionPicker by remember { mutableStateOf(false) }
        var showExpiracionPicker by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(false) }
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var showRelacionDialog by remember { mutableStateOf(false) }
        var currentRelaciones by remember { mutableStateOf(listOf<RelacionCertificado>()) }
        var tipoRelacion by remember { mutableStateOf("") }
        var selectedCertificadoDestino by remember { mutableStateOf<CertificadoSSL?>(null) }

        LaunchedEffect(Unit) {
            scope.launch {
                isLoading = true
                try {
                    certificados = withContext(Dispatchers.IO) {
                        neo4jService.getAllCertificados()
                    }
                    val relacionesMap = mutableMapOf<String, List<RelacionCertificado>>()
                    certificados.forEach { cert ->
                        relacionesMap[cert.id] = withContext(Dispatchers.IO) {
                            neo4jService.getRelacionesCertificado(cert.id)
                        }
                    }
                    relaciones = relacionesMap
                } catch (e: Exception) {
                    errorMessage = "Error al conectar con Neo4j: ${e.message}"
                }
                isLoading = false
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("CRUD de Certificados SSL", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = dominio,
                        onValueChange = { dominio = it },
                        label = { Text("Dominio") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emisor,
                        onValueChange = { emisor = it },
                        label = { Text("Emisor") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = fechaEmision,
                        onValueChange = { fechaEmision = it },
                        label = { Text("Fecha Emision (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { showEmisionPicker = true }) {
                                Text("📅")
                            }
                        }
                    )

                    OutlinedTextField(
                        value = fechaExpiracion,
                        onValueChange = { fechaExpiracion = it },
                        label = { Text("Fecha Expiracion (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { showExpiracionPicker = true }) {
                                Text("📅")
                            }
                        }
                    )

                    OutlinedTextField(
                        value = clavePublica,
                        onValueChange = { clavePublica = it },
                        label = { Text("Clave Publica") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = revocado,
                            onCheckedChange = { revocado = it }
                        )
                        Text("Revocado")
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (dominio.isNotBlank()) {
                                val nuevoCertificado = CertificadoSSL(
                                    id = if (editingCertificado != null) editingCertificado!!.id else "",
                                    dominio = dominio,
                                    emisor = emisor,
                                    fechaEmision = parseDate(fechaEmision),
                                    fechaExpiracion = parseDate(fechaExpiracion),
                                    clavePublica = clavePublica,
                                    revocado = revocado
                                )
                                scope.launch {
                                    try {
val savedCertificado = withContext(Dispatchers.IO) {
                                                neo4jService.saveCertificado(nuevoCertificado)
                                            }
                                            val relacionesConOrigenId = currentRelaciones.map { it.copy(certificadoOrigenId = savedCertificado.id) }
                                            relacionesConOrigenId.forEach { rel ->
                                                withContext(Dispatchers.IO) {
                                                    neo4jService.saveRelacion(rel)
                                                }
                                            }
                                            val nuevasRelaciones = relaciones.toMutableMap()
                                            nuevasRelaciones[savedCertificado.id] = relacionesConOrigenId
                                            relaciones = nuevasRelaciones
                                        certificados = if (editingCertificado == null) {
                                            certificados + savedCertificado
                                        } else {
                                            certificados.map {
                                                if (it.id == editingCertificado?.id) savedCertificado else it
                                            }
                                        }
                                        editingCertificado = null
                                        currentRelaciones = emptyList()
                                        dominio = ""
                                        emisor = ""
                                        fechaEmision = ""
                                        fechaExpiracion = ""
                                        clavePublica = ""
                                        revocado = false
                                    } catch (e: Exception) {
                                        errorMessage = "Error al guardar: ${e.message}"
                                    }
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(if (editingCertificado == null) "Agregar" else "Actualizar")
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Relaciones con otros certificados", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = tipoRelacion,
                            onValueChange = { tipoRelacion = it },
                            label = { Text("Tipo relación") },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedCertificadoDestino?.dominio ?: "Seleccionar",
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                certificados.forEach { cert ->
                                    if (editingCertificado == null || cert.id != editingCertificado!!.id) {
                                        DropdownMenuItem(
                                            text = { Text(cert.dominio) },
                                            onClick = {
                                                if (tipoRelacion.isNotBlank()) {
                                                    val nuevaRelacion = RelacionCertificado(
                                                        tipo = tipoRelacion,
                                                        certificadoOrigenId = editingCertificado?.id ?: "",
                                                        certificadoDestinoId = cert.id
                                                    )
                                                    currentRelaciones = currentRelaciones + nuevaRelacion
                                                    tipoRelacion = ""
                                                }
                                                selectedCertificadoDestino = cert
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (currentRelaciones.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        currentRelaciones.forEachIndexed { index, rel ->
                            val destino = certificados.find { it.id == rel.certificadoDestinoId }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${rel.tipo} -> ${destino?.dominio ?: "Desconocido"}", modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    currentRelaciones = currentRelaciones.filterIndexed { i, _ -> i != index }
                                }) {
                                    Text("X")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(certificados) { certificado ->
                    val certRelaciones = relaciones[certificado.id] ?: emptyList()
                    ListItem(
                        headlineContent = { Text(certificado.dominio) },
                        supportingContent = {
                            Column {
                                Text("Emisor: ${certificado.emisor} | Emision: ${fechaToString(certificado.fechaEmision)} | Expira: ${fechaToString(certificado.fechaExpiracion)} | Revocado: ${certificado.revocado}")
                                if (certRelaciones.isNotEmpty()) {
                                    Text("Relaciones: ${certRelaciones.joinToString(", ") { it.tipo }}", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = {
                                    editingCertificado = certificado
                                    dominio = certificado.dominio
                                    emisor = certificado.emisor
                                    fechaEmision = fechaToString(certificado.fechaEmision)
                                    fechaExpiracion = fechaToString(certificado.fechaExpiracion)
                                    clavePublica = certificado.clavePublica
                                    revocado = certificado.revocado
                                    currentRelaciones = relaciones[certificado.id] ?: emptyList()
                                }) {
                                    Text("✏️")
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) {
                                                neo4jService.deleteCertificado(certificado.id)
                                            }
                                            certificados = certificados.filter { it.id != certificado.id }
                                            relaciones = relaciones.filterKeys { it != certificado.id }
                                        } catch (e: Exception) {
                                            errorMessage = "Error al eliminar: ${e.message}"
                                        }
                                    }
                                }) {
                                    Text("🗑️")
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }

        if (showEmisionPicker) {
            val datePickerState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showEmisionPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            fechaEmision = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        }
                        showEmisionPicker = false
                    }) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEmisionPicker = false }) {
                        Text("Cancelar")
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }

        if (showExpiracionPicker) {
            val datePickerState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showExpiracionPicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            fechaExpiracion = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        }
                        showExpiracionPicker = false
                    }) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExpiracionPicker = false }) {
                        Text("Cancelar")
                    }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }
    }
}

private fun parseDate(dateStr: String): LocalDate? {
    return try {
        if (dateStr.isNotBlank()) LocalDate.parse(dateStr) else null
    } catch (e: Exception) {
        null
    }
}

private fun fechaToString(date: LocalDate?): String {
    return date?.format(DateTimeFormatter.ISO_LOCAL_DATE) ?: "N/A"
}
