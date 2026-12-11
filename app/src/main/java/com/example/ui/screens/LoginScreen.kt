package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CohortEntity
import com.example.ui.components.EyebrowText
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberBright
import com.example.ui.theme.SlateDeep
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMidnight

@Composable
fun LoginScreen(
    hasCustomPassword: Boolean,
    errorMessage: String?,
    availableCohorts: List<CohortEntity>,
    onDemoLogin: () -> Unit,
    onPasswordLogin: (String) -> Unit,
    onOpenSurveyByToken: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var surveyToken by remember { mutableStateOf(availableCohorts.firstOrNull()?.surveyToken ?: "PRISMA-EST-01") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1E293B), SlateDeep, SlateMidnight),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            color = SlateInk,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF334155)),
            shadowElevation = 12.dp,
        ) {
            Column(modifier = Modifier.padding(28.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_art_1796849143521),
                    contentDescription = "PRISMA-ERGO Construcción",
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Spacer(Modifier.height(16.dp))
                EyebrowText(
                    text = stringResource(R.string.login_eyebrow),
                    color = SafetyAmberBright,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "PRISMA-ERGO",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                )
                Text(
                    text = "Construcción",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SafetyAmber,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.login_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8),
                )
                Spacer(Modifier.height(22.dp))

                if (hasCustomPassword) {
                    Text(
                        text = stringResource(R.string.login_password_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFCBD5E1),
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input"),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { onPasswordLogin(password) }),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Mostrar u ocultar contraseña",
                                    tint = Color(0xFF94A3B8),
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SlateMidnight,
                            unfocusedContainerColor = SlateMidnight,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SafetyAmber,
                            unfocusedBorderColor = Color(0xFF334155),
                        ),
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onPasswordLogin(password) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("login_submit_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafetyAmber,
                            contentColor = Color(0xFF1C1917),
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.login_submit_button),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Button(
                        onClick = onDemoLogin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("login_demo_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafetyAmber,
                            contentColor = Color(0xFF1C1917),
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.login_demo_button),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Acceso directo al estudio de demostración. Puedes fijar una contraseña técnica desde Administración.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFCA5A5),
                    )
                }

                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = Color(0xFF1E293B))
                Spacer(Modifier.height(16.dp))

                Text(
                    text = "ACCESO PARTICIPATIVO TRABAJADORES",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = surveyToken,
                        onValueChange = { surveyToken = it },
                        singleLine = true,
                        label = { Text("Código QR / Token", color = Color(0xFF94A3B8)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("survey_token_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SlateMidnight,
                            unfocusedContainerColor = SlateMidnight,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SafetyAmber,
                            unfocusedBorderColor = Color(0xFF334155),
                        ),
                    )
                    OutlinedButton(
                        onClick = { onOpenSurveyByToken(surveyToken) },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("open_public_survey_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SafetyAmber),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SafetyAmberBright),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "Abrir encuesta",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Encuesta", fontWeight = FontWeight.Bold)
                    }
                }
                if (availableCohorts.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        availableCohorts.take(3).forEach { c ->
                            TextButton(
                                onClick = {
                                    surveyToken = c.surveyToken
                                    onOpenSurveyByToken(c.surveyToken)
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = c.code,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Surface(
                    color = Color(0x14F59E0B),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF854D0E)),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Aviso importante",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFDE68A),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Esta herramienta no sustituye la formación en prevención, la evaluación de riesgos, la vigilancia de la salud, la supervisión técnica, el uso de EPI ni las obligaciones legales de la obra.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFDE68A),
                        )
                    }
                }
            }
        }
    }
}
