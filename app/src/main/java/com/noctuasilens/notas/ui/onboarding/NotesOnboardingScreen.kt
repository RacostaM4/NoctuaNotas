package com.noctuasilens.notas.ui.onboarding

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.noctuasilens.core.design.NoctuaBadge
import com.noctuasilens.core.design.NoctuaPrimaryButton
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaGroupedSurface
import com.noctuasilens.core.design.designsystem.NoctuaListRow
import com.noctuasilens.core.design.designsystem.NoctuaSegmentedFilter
import com.noctuasilens.core.design.designsystem.NoctuaSurfaceDivider
import com.noctuasilens.core.design.designsystem.NoctuaThinProgressBar
import com.noctuasilens.core.design.designsystem.noctuaPressScale
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics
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
    val haptics = rememberNoctuaHaptics()
    var currentStep by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = colors.textPrimary
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(
                    horizontal = NoctuaThemeTokens.spacing.screenHorizontal,
                    vertical = 12.dp
                )
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Paso ${currentStep + 1} de $TOTAL_STEPS",
                        style = NoctuaThemeTokens.typography.tabularMeta,
                        color = colors.textMuted
                    )

                    TextButton(
                        onClick = {
                            haptics.subtlePress()
                            onFinish()
                        },
                        modifier = Modifier.noctuaPressScale()
                    ) {
                        Text(
                            text = "Omitir",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary
                        )
                    }
                }

                NoctuaThinProgressBar(
                    progress = (currentStep + 1) / TOTAL_STEPS.toFloat()
                )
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
                        onClick = {
                            haptics.subtlePress()
                            currentStep -= 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .noctuaPressScale(),
                        shape = NoctuaThemeTokens.shapes.control,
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
                    hapticOnClick = true,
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
        text = "Pluma está diseñada desde cero para proteger tu información sin servidores ni telemetría.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary
    )

    NoctuaGroupedSurface(modifier = Modifier.fillMaxWidth()) {
        NoctuaListRow(
            title = "Cero permiso de Internet",
            subtitle = "Sin acceso a red. Ningún dato o nota sale de tu teléfono.",
            icon = Icons.Rounded.WifiOff,
            iconTint = colors.primary
        )
        NoctuaSurfaceDivider(startIndent = 50.dp)
        NoctuaListRow(
            title = "Cifrado AES-256-GCM en Keystore",
            subtitle = "Bóveda y adjuntos cifrados localmente con claves hardware-backed.",
            icon = Icons.Rounded.Key,
            iconTint = colors.primary
        )
        NoctuaSurfaceDivider(startIndent = 50.dp)
        NoctuaListRow(
            title = "Fotos sin metadatos EXIF",
            subtitle = "Las imágenes se recomprimen limpiando GPS, cámara y fechas.",
            icon = Icons.Rounded.Image,
            iconTint = colors.primary
        )
        NoctuaSurfaceDivider(startIndent = 50.dp)
        NoctuaListRow(
            title = "Audio descifrado solo en RAM",
            subtitle = "Las notas de voz se reproducen desde memoria sin copias en disco.",
            icon = Icons.Rounded.GraphicEq,
            iconTint = colors.primary
        )
    }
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

    NoctuaGroupedSurface(modifier = Modifier.fillMaxWidth()) {
        NoctuaListRow(
            title = "Tipografía y colores personalizados",
            subtitle = "Estilos Moderna, Editorial o Código, tres tamaños y 6 acentos.",
            icon = Icons.Rounded.EditNote,
            iconTint = colors.primary
        )
        NoctuaSurfaceDivider(startIndent = 50.dp)
        NoctuaListRow(
            title = "Checklists, imágenes y notas de voz",
            subtitle = "Combina texto, listas interactivas, fotos privadas y grabaciones.",
            icon = Icons.Rounded.CheckCircle,
            iconTint = colors.primary
        )
        NoctuaSurfaceDivider(startIndent = 50.dp)
        NoctuaListRow(
            title = "Categorías personalizadas",
            subtitle = "Crea, renombra y asigna colores para filtrar y fijar al instante.",
            icon = Icons.Rounded.Category,
            iconTint = colors.primary
        )
    }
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

    NoctuaGroupedSurface(modifier = Modifier.fillMaxWidth()) {
        themes.forEachIndexed { index, (mode, label, subtitle) ->
            if (index > 0) {
                NoctuaSurfaceDivider(startIndent = 58.dp)
            }
            val palette = noctuaColorsFor(mode)
            val isSelected = selectedTheme == mode
            NoctuaListRow(
                title = label,
                subtitle = subtitle,
                leadingContent = {
                    Surface(
                        modifier = Modifier.size(28.dp),
                        shape = NoctuaThemeTokens.shapes.indicator,
                        color = palette.background,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) colors.primary else palette.border
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary)
                            )
                        }
                    }
                },
                trailingControl = if (isSelected) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Tema seleccionado",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    null
                },
                onClick = { onThemeSelected(mode) }
            )
        }
    }
}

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
    val haptics = rememberNoctuaHaptics()
    val biometricCapability = remember(context) { BiometricLockHelper.checkCapability(context) }
    val biometricReady = biometricCapability == BiometricCapability.AVAILABLE
    val antiPeepingSupported = remember(context) { AntiPeepingMonitor.isSupported(context) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            haptics.securityConfirm()
            onAntiPeepingChanged(true)
        } else {
            haptics.caution()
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

    NoctuaGroupedSurface(modifier = Modifier.fillMaxWidth()) {
        NoctuaListRow(
            title = "Bloqueo biométrico / PIN",
            subtitle = if (biometricReady) {
                "Solicita tu huella, rostro o PIN del sistema para abrir la bóveda."
            } else {
                "Configura un bloqueo de pantalla en los ajustes de Android para activarlo."
            },
            icon = Icons.Rounded.Fingerprint,
            iconTint = colors.primary,
            trailingControl = {
                Switch(
                    checked = settings.biometricLockEnabled && biometricReady,
                    onCheckedChange = { enabled ->
                        haptics.subtlePress()
                        onBiometricChanged(enabled)
                    },
                    enabled = biometricReady,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimary,
                        checkedTrackColor = colors.primary
                    )
                )
            }
        )

        NoctuaSurfaceDivider(startIndent = 16.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Auto-bloqueo por inactividad",
                    style = NoctuaThemeTokens.typography.rowTitle,
                    color = colors.textPrimary
                )
            }

            val timeoutValues = listOf(
                0L,
                60_000L,
                300_000L,
                NotesUiState.AUTO_LOCK_DISABLED_MS
            )
            val timeoutLabels = listOf("Inmediato", "1 min", "5 min", "Off")
            val selectedTimeoutIndex = timeoutValues.indexOf(settings.autoLockTimeoutMs)
                .let { if (it >= 0) it else 0 }
            NoctuaSegmentedFilter(
                options = timeoutLabels,
                selectedIndex = selectedTimeoutIndex,
                onOptionSelected = { index -> onAutoLockChanged(timeoutValues[index]) }
            )
        }

        NoctuaSurfaceDivider(startIndent = 16.dp)

        NoctuaListRow(
            title = "Anti-capturas (FLAG_SECURE)",
            subtitle = "Bloquea capturas, grabación y oculta la vista previa en apps recientes.",
            icon = Icons.Rounded.Screenshot,
            iconTint = colors.primary,
            trailingControl = {
                Switch(
                    checked = settings.flagSecureEnabled,
                    onCheckedChange = { enabled ->
                        haptics.subtlePress()
                        onFlagSecureChanged(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onPrimary,
                        checkedTrackColor = colors.primary
                    )
                )
            }
        )

        NoctuaSurfaceDivider(startIndent = 16.dp)

        NoctuaListRow(
            title = "Modo Anti-Miradas (Opcional)",
            subtitle = if (antiPeepingSupported) {
                "Detecta 100% offline con la cámara frontal si hay 2 o más rostros mirando tu pantalla y la oscurece al instante."
            } else {
                "Requiere cámara frontal compatible en este dispositivo."
            },
            icon = Icons.Rounded.VisibilityOff,
            iconTint = colors.primary,
            trailingControl = {
                Switch(
                    checked = settings.antiPeepingEnabled && antiPeepingSupported,
                    onCheckedChange = { wantEnable ->
                        if (!wantEnable) {
                            haptics.subtlePress()
                            onAntiPeepingChanged(false)
                        } else if (antiPeepingSupported) {
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                haptics.securityConfirm()
                                onAntiPeepingChanged(true)
                            } else {
                                haptics.subtlePress()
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
        )
        if (antiPeepingSupported) {
            Text(
                text = "Nota: al activarlo consume un poco más de batería y muestra el indicador verde de cámara.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                modifier = Modifier.padding(start = 50.dp, end = 16.dp, bottom = 12.dp)
            )
        }
    }
}
