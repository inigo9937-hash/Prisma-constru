package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.LicenseEntity
import com.example.data.SecurityEventEntity
import com.example.data.StudyInfoEntity
import com.example.domain.Catalogs
import com.example.ui.components.PrismaCard
import com.example.ui.components.SelectorDropdown
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SemGreen
import com.example.ui.theme.SemRed
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateLine

@Composable
fun AdminScreen(
    study: StudyInfoEntity,
    activeLicense: LicenseEntity?,
    allLicenses: List<LicenseEntity>,
    securityEvents: List<SecurityEventEntity>,
    hasCustomPassword: Boolean,
    onUpdateStudy: (String, String, String, String, String, Int) -> Unit,
    onIssueLicense: (String, String, Int, String, () -> Unit) -> Unit,
    onToggleLicense: (LicenseEntity) -> Unit,
    onSetCustomPassword: (String, () -> Unit) -> Unit,
    onClearCustomPassword: () -> Unit,
) {
    var company by remember(study) { mutableStateOf(study.companyName) }
    var cifSector by remember(study) { mutableStateOf(study.cifSector) }
    var workCenter by remember(study) { mutableStateOf(study.workCenter) }
    var evaluator by remember(study) { mutableStateOf(study.evaluatorName) }
    var credential by remember(study) { mutableStateOf(study.evaluatorCredential) }
    var minAnon by remember(study) { mutableStateOf(study.minAnonResponses.toString()) }

    var orgName by remember { mutableStateOf("") }
    var planTier by remember { mutableStateOf("PRO") }
    var maxSeats by remember { mutableStateOf("3") }
    var expiresYmd by remember { mutableStateOf("2027-12-31") }

    var newPassword by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PrismaCard {
            Text("Datos del estudio", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Empresa") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = cifSector, onValueChange = { cifSector = it }, label = { Text("CIF / sector") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = workCenter, onValueChange = { workCenter = it }, label = { Text("Obra / centro") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = evaluator, onValueChange = { evaluator = it }, label = { Text("Evaluador") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = credential, onValueChange = { credential = it }, label = { Text("Acreditación") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = minAnon,
                    onValueChange = { minAnon = it },
                    label = { Text("Mínimo de respuestas anónimas (2–100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onUpdateStudy(company, cifSector, workCenter, evaluator, credential, minAnon.toIntOrNull() ?: 3)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_study_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyAmber, contentColor = Color(0xFF1C1917)),
                ) {
                    Text("Guardar datos del estudio", fontWeight = FontWeight.Bold)
                }
            }
        }

        PrismaCard {
            Text("Licencia y protección", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            if (activeLicense != null) {
                Text("Licencia activa", style = MaterialTheme.typography.titleMedium, color = SemGreen)
                Text(
                    "${activeLicense.orgName} · Plan ${activeLicense.planTier} · ${activeLicense.maxSeats} puestos · Vence ${activeLicense.expiresYmd}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text("Sin licencia activa", style = MaterialTheme.typography.titleMedium, color = SemRed)
                Text(
                    "Emite o reactiva una licencia para habilitar el sello criptográfico en informes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SemRed,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text("• Sellado de informes: HMAC-SHA256 con clave local segura", style = MaterialTheme.typography.bodySmall)
            Text("• Escudo RGPD: agregación condicionada al mínimo de respuestas", style = MaterialTheme.typography.bodySmall)
        }

        PrismaCard {
            Text("Acceso técnico (Contraseña)", style = MaterialTheme.typography.titleLarge)
            Text(
                if (hasCustomPassword) "Contraseña personalizada activa." else "Modo acceso rápido de demostración activo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it },
                label = { Text("Nueva contraseña (mín. 8 caracteres)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSetCustomPassword(newPassword) { newPassword = "" } },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = Color.White),
                ) {
                    Text("Fijar contraseña", fontWeight = FontWeight.Bold)
                }
                if (hasCustomPassword) {
                    OutlinedButton(onClick = onClearCustomPassword) {
                        Text("Modo demo")
                    }
                }
            }
        }

        PrismaCard {
            Text("Emitir licencia firmada", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = orgName, onValueChange = { orgName = it }, label = { Text("Entidad") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectorDropdown(
                        label = "Plan",
                        selectedText = planTier,
                        options = Catalogs.PLAN_TIERS.map { it to it },
                        onSelected = { planTier = it },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = maxSeats,
                        onValueChange = { maxSeats = it },
                        label = { Text("Puestos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(value = expiresYmd, onValueChange = { expiresYmd = it }, label = { Text("Vencimiento (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onIssueLicense(orgName, planTier, maxSeats.toIntOrNull() ?: 3, expiresYmd) {
                            orgName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SlateInk, contentColor = Color.White),
                ) {
                    Text("Emitir licencia firmada", fontWeight = FontWeight.Bold)
                }
            }
        }

        PrismaCard {
            Text("Licencias registradas", style = MaterialTheme.typography.titleLarge)
            Text("Las claves se muestran enmascaradas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            allLicenses.forEachIndexed { idx, lic ->
                val masked = if (lic.licenseKey.length > 18) "${lic.licenseKey.take(14)}…${lic.licenseKey.takeLast(4)}" else lic.licenseKey
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(lic.orgName, style = MaterialTheme.typography.titleMedium)
                        Text(masked, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${lic.planTier} · ${lic.maxSeats} puestos · Vence ${lic.expiresYmd} · ${if (lic.isActive) "Activa" else "Revocada"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lic.isActive) SemGreen else SemRed,
                        )
                    }
                    OutlinedButton(
                        onClick = { onToggleLicense(lic) },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(if (lic.isActive) "Revocar" else "Reactivar")
                    }
                }
                if (idx < allLicenses.lastIndex) HorizontalDivider(color = SlateLine)
            }
        }

        PrismaCard {
            Text("Eventos de seguridad", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            securityEvents.forEachIndexed { idx, ev ->
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Text("${ev.createdAt} · ${ev.eventType}", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text(ev.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (idx < securityEvents.lastIndex) HorizontalDivider(color = SlateLine)
            }
        }
    }
}
