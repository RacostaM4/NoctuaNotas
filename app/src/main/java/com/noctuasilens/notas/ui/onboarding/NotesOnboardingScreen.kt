package com.noctuasilens.notas.ui.onboarding

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.noctuasilens.core.design.NoctuaBadge
import com.noctuasilens.core.design.NoctuaCard
import com.noctuasilens.core.design.NoctuaPrimaryButton
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.noctuaColorsFor
import com.noctuasilens.core.security.BiometricCapability
import com.noctuasilens.core.security.BiometricLockHelper
import com.noctuasilens.notas.data.security.AntiPeepingMonitor
import com.noctuasilens.notas.domain.model.NotesSettings
import com.noctuasilens.notas.ui.viewmodel.NotesUiState

private const val TOTAL_STEPS = 4

@Composable
fun NotesOnboardingScreen(
    settings: NotesSettings,
    onThemeSelected: (NoctuaThemeMode) -> Unit,
    onBiometricChanged: (Boolean) -> Unit,
    onAutoLockChanged: (Long) -> Unit,
    onFlagSecureChanged: (Boolean) -> Unit,
    onAntiPeepingChanged: (Boolean) -> Unit = {},
    onFinish: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    var currentStep by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = colors.background,
        contentColor = colors.textPrimary
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(TOTAL_STEPS) { index ->
                        val active = index == currentStep
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (active) colors.primary else colors.border)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Paso ${currentStep + 1} de $TOTAL_STEPS",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted
                    )
                }

                TextButton(onClick = onFinish) {
                    Text(
                        text = "Omitir",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = currentStep,
                modifier = Modifier.weight(1f),
                label = "onboarding_step"
            ) { step ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (step) {
                        0 -> PrivacyStepContent()
                        1 -> RichNotesStepContent()
                        2 -> ThemeStepContent(
                            selectedTheme = settings.themeMode,
                            onThemeSelected = onThemeSelected
                        )
                        else -> SecurityStepContent(
                            settings = settings,
                            onBiometricChanged = onBiometricChanged,
                            onAutoLockChanged = onAutoLockChanged,
                            onFlagSecureChanged = onFlagSecureChanged,
                            onAntiPeepingChanged = onAntiPeepingChanged
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep -= 1 },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text(
                            text = "Atrás",
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                NoctuaPrimaryButton(
                    text = if (currentStep == TOTAL_STEPS - 1) "Comenzar" else "Siguiente",
                    onClick = {
                        if (currentStep < TOTAL_STEPS - 1) {
                            currentStep += 1
                        } else {
                            onFinish()
                        }
                    },
                    modifier = Modifier.weight(if (currentStep > 0) 1.4f else 1f)
                )
            }
        }
    }
}

@Composable
private fun PrivacyStepContent() {
    val colors = NoctuaThemeTokens.colors
    NoctuaBadge(text = "Privacidad 100% On-Device")

    Text(
        text = "Tus notas, solo en tu dispositivo",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary
    )

    Text(
        text = "Noctua Notas está diseñada desde cero para proteger tu información sin servidores ni telemetría.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary
    )

    OnboardingFeatureCard(
        icon = Icons.Rounded.WifiOff,
        title = "Cero permiso de Internet",
        description = "La aplicación no declara acceso a red. Ningún dato, diagnóstico o nota puede salir de tu teléfono."
    )
    OnboardingFeatureCard(
        icon = Icons.Rounded.Key,
        title = "Cifrado AES-256-GCM en Keystore",
        description = "Tu bóveda y archivos adjuntos se cifran localmente con claves hardware-backed en Android Keystore."
    )
    OnboardingFeatureCard(
        icon = Icons.Rounded.Image,
        title = "Fotos sin metadatos EXIF",
        description = "Las imágenes importadas se recomprimen limpiando ubicación GPS, modelo de cámara y fechas."
    )
    OnboardingFeatureCard(
        icon = Icons.Rounded.GraphicEq,
        title = "Audio descifrado solo en RAM",
        description = "Las notas de voz nunca dejan archivos sin cifrar permanentes en almacenamiento y se reproducen desde memoria."
    )
}

@Composable
private fun RichNotesStepContent() {
    val colors = NoctuaThemeTokens.colors
    NoctuaBadge(text = "Productividad segura", accentColor = colors.secondary)

    Text(
        text = "Notas amplias y categorías a tu medida",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary
    )

    Text(
        text = "Organiza ideas privadas, listas de verificación y adjuntos multimedia con total libertad visual.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary
    )

    OnboardingFeatureCard(
        icon = Icons.Rounded.EditNote,
        title = "Tipografía y colores personalizados",
        description = "Elige entre estilos de letra Moderna, Editorial o Código, tres tamaños de texto y 6 acentos de color."
    )
    OnboardingFeatureCard(
        icon = Icons.Rounded.CheckCircle,
        title = "Checklists, imágenes y notas de voz",
        description = "Combina texto enriquecido con listas interactivas, fotos privadas y grabaciones rápidas en una misma nota."
    )
    OnboardingFeatureCard(
        icon = Icons.Rounded.Category,
        title = "Categorías personalizadas",
        description = "Crea, renombra y asigna colores a tus propias categorías para filtrar y fijar tus notas al instante."
    )
}

@Composable
private fun ThemeStepContent(
    selectedTheme: NoctuaThemeMode,
    onThemeSelected: (NoctuaThemeMode) -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    NoctuaBadge(text = "Apariencia en vivo")

    Text(
        text = "Elige tu tema visual",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary
    )

    Text(
        text = "Toca una opción para previsualizarla al instante. Podrás cambiarla cuando quieras desde Ajustes.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary
    )

    val themes = listOf(
        Triple(NoctuaThemeMode.DARK, "Oscuro", "Obsidiana Noctua equilibrado con contraste WCAG AA"),
        Triple(NoctuaThemeMode.LIGHT, "Claro", "Fondo luminoso limpio para lectura diurna"),
        Triple(NoctuaThemeMode.AMOLED, "AMOLED", "Negro puro ideal para pantallas OLED y ahorro energético"),
        Triple(NoctuaThemeMode.EMERALD, "Esmeralda", "Tonos bosque nocturno con acentos verde esmeralda")
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        themes.forEach { (mode, label, subtitle) ->
            val palette = noctuaColorsFor(mode)
            val isSelected = selectedTheme == mode
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onThemeSelected(mode) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) colors.surfaceElevated else colors.surface,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) colors.primary else colors.border
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = palette.background,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }

                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Tema seleccionado",
                            tint = colors.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecurityStepContent(
    settings: NotesSettings,
    onBiometricChanged: (Boolean) -> Unit,
    onAutoLockChanged: (Long) -> Unit,
    onFlagSecureChanged: (Boolean) -> Unit,
    onAntiPeepingChanged: (Boolean) -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val context = LocalContext.current
    val biometricCapability = remember(context) { BiometricLockHelper.checkCapability(context) }
    val biometricReady = biometricCapability == BiometricCapability.AVAILABLE
    val antiPeepingSupported = remember(context) { AntiPeepingMonitor.isSupported(context) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onAntiPeepingChanged(true)
        }
    }

    NoctuaBadge(text = "Blindaje inicial")

    Text(
        text = "Protege el acceso a tu bóveda",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = colors.textPrimary
    )

    Text(
        text = "Ajusta tus preferencias de bloqueo y privacidad en pantalla antes de comenzar.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary
    )

    NoctuaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = colors.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bloqueo biométrico / PIN",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = if (biometricReady) {
                        "Solicita tu huella, rostro o PIN del sistema para abrir la bóveda."
                    } else {
                        "Configura un bloqueo de pantalla en los ajustes de Android para activarlo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Switch(
                checked = settings.biometricLockEnabled && biometricReady,
                onCheckedChange = onBiometricChanged,
                enabled = biometricReady,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary
                )
            )
        }
    }

    NoctuaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = colors.primary
            )
            Text(
                text = "Auto-bloqueo por inactividad",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        val options = listOf(
            0L to "Inmediato",
            60_000L to "1 min",
            300_000L to "5 min",
            NotesUiState.AUTO_LOCK_DISABLED_MS to "Desactivado"
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (timeoutMs, label) ->
                val selected = settings.autoLockTimeoutMs == timeoutMs
                FilterChip(
                    selected = selected,
                    onClick = { onAutoLockChanged(timeoutMs) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primary.copy(alpha = 0.18f),
                        selectedLabelColor = colors.textPrimary,
                        labelColor = colors.textSecondary
                    )
                )
            }
        }
    }

    NoctuaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Screenshot,
                contentDescription = null,
                tint = colors.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Anti-capturas (FLAG_SECURE)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Bloquea capturas, grabación de pantalla y oculta la vista previa en apps recientes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Switch(
                checked = settings.flagSecureEnabled,
                onCheckedChange = onFlagSecureChanged,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary
                )
            )
        }
    }

    NoctuaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = colors.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Modo Anti-Miradas (Opcional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = if (antiPeepingSupported) {
                        "Detecta 100% offline con la cámara frontal si hay 2 o más rostros mirando tu pantalla y la oscurece al instante. Nota: al activarlo consume un poco más de batería y muestra el indicador verde de cámara."
                    } else {
                        "Requiere cámara frontal compatible en este dispositivo."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Switch(
                checked = settings.antiPeepingEnabled && antiPeepingSupported,
                onCheckedChange = { wantEnable ->
                    if (!wantEnable) {
                        onAntiPeepingChanged(false)
                    } else if (antiPeepingSupported) {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            onAntiPeepingChanged(true)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                },
                enabled = antiPeepingSupported || settings.antiPeepingEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary
                )
            )
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    val colors = NoctuaThemeTokens.colors
    NoctuaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(10.dp),
                color = colors.primary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
    }
}
