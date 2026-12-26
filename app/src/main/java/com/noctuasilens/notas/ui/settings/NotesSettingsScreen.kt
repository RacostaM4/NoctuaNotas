package com.noctuasilens.notas.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import com.noctuasilens.core.design.NoctuaBadge
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaGroupedSurface
import com.noctuasilens.core.design.designsystem.NoctuaListRow
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import com.noctuasilens.core.design.designsystem.NoctuaPersonalitySelector
import com.noctuasilens.core.design.designsystem.NoctuaSectionHeader
import com.noctuasilens.core.design.designsystem.NoctuaSegmentedFilter
import com.noctuasilens.core.design.designsystem.NoctuaSurfaceDivider
import com.noctuasilens.core.design.designsystem.noctuaPressScale
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics
import com.noctuasilens.core.security.BiometricCapability
import com.noctuasilens.core.security.BiometricLockHelper
import com.noctuasilens.notas.data.discreet.DiscreetIconManager
import com.noctuasilens.notas.data.discreet.DiscreetIconMode
import com.noctuasilens.notas.data.security.AntiPeepingMonitor
import com.noctuasilens.notas.domain.model.NotesSettings
import com.noctuasilens.notas.ui.viewmodel.NotesUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MIN_BACKUP_PASSPHRASE_LENGTH = 8
private const val MAX_BACKUP_BYTES = 25 * 1024 * 1024

private sealed class BackupReadOutcome {
    data class Success(val bytes: ByteArray) : BackupReadOutcome()
    data object TooLarge : BackupReadOutcome()
    data object Failed : BackupReadOutcome()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesSettingsScreen(
    settings: NotesSettings,
    statusMessage: String? = null,
    onClearStatusMessage: () -> Unit = {},
    onThemeSelected: (NoctuaThemeMode) -> Unit,
    onPersonalitySelected: (NoctuaPersonality) -> Unit,
    onBiometricChanged: (Boolean) -> Unit,
    onAutoLockChanged: (Long) -> Unit,
    onFlagSecureChanged: (Boolean) -> Unit,
    onAntiPeepingChanged: (Boolean) -> Unit = {},
    onExportBackup: (CharArray) -> Result<ByteArray>,
    onImportBackup: (ByteArray, CharArray) -> Result<Int>,
    onReplayOnboarding: () -> Unit,
    onOpenBrandStudio: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onBack: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberNoctuaHaptics()
    val snackbarHostState = remember { SnackbarHostState() }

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
            scope.launch {
                snackbarHostState.showSnackbar("Permiso de cámara requerido para el Modo Anti-Miradas")
            }
        }
    }

    var discreetMode by remember { mutableStateOf(DiscreetIconManager.getCurrentMode(context)) }
    var showExportPassphraseDialog by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<CharArray?>(null) }
    var pendingImportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var isProcessingBackup by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            pendingExportPassphrase?.fill('\u0000')
            pendingExportPassphrase = null
            pendingImportBytes?.fill(0)
            pendingImportBytes = null
        }
    }

    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onClearStatusMessage()
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val passphraseChars = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri == null || passphraseChars == null) {
            passphraseChars?.fill('\u0000')
            return@rememberLauncherForActivityResult
        }

        isProcessingBackup = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val encryptedResult = onExportBackup(passphraseChars)
                    encryptedResult.mapCatching { bytes ->
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(bytes)
                            stream.flush()
                        } ?: error("No se pudo abrir el destino seleccionado")
                    }
                } finally {
                    passphraseChars.fill('\u0000')
                }
            }
            isProcessingBackup = false
            if (result.isSuccess) {
                haptics.securityConfirm()
                snackbarHostState.showSnackbar("Respaldo cifrado exportado correctamente")
            } else {
                haptics.caution()
                snackbarHostState.showSnackbar("Error al exportar el respaldo cifrado")
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isProcessingBackup = true
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArray(8192)
                        val output = ByteArrayOutputStream()
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count <= 0) break
                            total += count
                            if (total > MAX_BACKUP_BYTES) {
                                return@use BackupReadOutcome.TooLarge
                            }
                            output.write(buffer, 0, count)
                        }
                        val bytes = output.toByteArray()
                        if (bytes.isEmpty()) BackupReadOutcome.Failed else BackupReadOutcome.Success(bytes)
                    } ?: BackupReadOutcome.Failed
                }.getOrDefault(BackupReadOutcome.Failed)
            }
            isProcessingBackup = false
            when (outcome) {
                is BackupReadOutcome.Success -> {
                    pendingImportBytes?.fill(0)
                    pendingImportBytes = outcome.bytes
                }
                BackupReadOutcome.TooLarge -> {
                    haptics.caution()
                    snackbarHostState.showSnackbar("El archivo de respaldo supera el límite de 25 MB")
                }
                BackupReadOutcome.Failed -> {
                    haptics.caution()
                    snackbarHostState.showSnackbar("No se pudo leer el archivo de respaldo")
                }
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = colors.textPrimary,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = colors.textPrimary,
                        navigationIconContentColor = colors.textPrimary
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    },
                    title = {
                        Text(
                            text = "Ajustes",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
                HorizontalDivider(
                    color = colors.subtleDivider,
                    thickness = NoctuaThemeTokens.surfaceStyle.dividerThickness
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = NoctuaThemeTokens.spacing.screenHorizontal,
                    vertical = 12.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NoctuaSectionHeader(title = "Personalidad")

            NoctuaPersonalitySelector(
                selectedPersonality = settings.personality,
                onSelectPersonality = onPersonalitySelected,
                classicTitle = "Clásica",
                classicSubtitle = "Obsidiana sobria",
                mangaTitle = "Manga",
                mangaSubtitle = "Tinta y trama",
                tacticalTitle = "Táctico",
                tacticalSubtitle = "HUD oscuro"
            )

            NoctuaSectionHeader(title = "Apariencia")

            val themeModes = listOf(
                NoctuaThemeMode.DARK,
                NoctuaThemeMode.LIGHT,
                NoctuaThemeMode.AMOLED,
                NoctuaThemeMode.EMERALD
            )
            val themeLabels = listOf("Oscuro", "Claro", "AMOLED", "Esmeralda")
            val selectedThemeIndex = themeModes.indexOf(settings.themeMode).let { if (it >= 0) it else 0 }

            NoctuaSegmentedFilter(
                options = themeLabels,
                selectedIndex = selectedThemeIndex,
                onOptionSelected = { index -> onThemeSelected(themeModes[index]) }
            )

            NoctuaSectionHeader(title = "Seguridad de la bóveda")

            NoctuaGroupedSurface(modifier = Modifier.fillMaxWidth()) {
                NoctuaListRow(
                    title = "Bloqueo biométrico / PIN",
                    subtitle = "Exige huella, rostro o PIN del sistema al abrir o reanudar.",
                    icon = Icons.Rounded.Fingerprint,
                    iconTint = colors.primary,
                    trailingControl = {
                        Switch(
                            checked = settings.biometricLockEnabled,
                            onCheckedChange = { wantEnable ->
                                if (!wantEnable || biometricReady) {
                                    haptics.subtlePress()
                                    onBiometricChanged(wantEnable)
                                }
                            },
                            enabled = biometricReady || settings.biometricLockEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimary,
                                checkedTrackColor = colors.primary
                            )
                        )
                    }
                )

                if (!biometricReady) {
                    Surface(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        shape = NoctuaThemeTokens.shapes.control,
                        color = colors.warning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (biometricCapability) {
                                    BiometricCapability.NONE_ENROLLED ->
                                        "No hay bloqueo de pantalla o biometría registrada. Configúralo en Ajustes de Android."
                                    else ->
                                        "Autenticación biométrica o credencial no disponible en este dispositivo."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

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
                    subtitle = "Impide capturas de pantalla, grabación y miniaturas en apps recientes.",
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
                    title = "Modo Anti-Miradas",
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

            NoctuaSectionHeader(title = "Modo Discreto (Ocultar ícono)")

            Text(
                text = "El lanzador de Android puede tardar 1 a 2 segundos en refrescar el nuevo ícono y nombre.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            NoctuaGroupedSurface(modifier = Modifier.fillMaxWidth()) {
                DiscreetIconMode.entries.forEachIndexed { index, mode ->
                    if (index > 0) {
                        NoctuaSurfaceDivider(startIndent = 50.dp)
                    }
                    val selected = discreetMode == mode
                    val optionIcon = when (mode) {
                        DiscreetIconMode.DEFAULT -> Icons.Rounded.Shield
                        DiscreetIconMode.CALCULATOR -> Icons.Rounded.Calculate
                        DiscreetIconMode.UTILITY -> Icons.Rounded.Schedule
                    }
                    val subtitle = when (mode) {
                        DiscreetIconMode.DEFAULT -> "Muestra el escudo y pluma oficial de Pluma."
                        DiscreetIconMode.CALCULATOR -> "Aparece en tu pantalla como 'Calculadora' con ícono gris neutro."
                        DiscreetIconMode.UTILITY -> "Aparece en tu pantalla como 'Utilidades' con ícono de reloj neutro."
                    }
                    NoctuaListRow(
                        title = mode.label,
                        subtitle = subtitle,
                        icon = optionIcon,
                        iconTint = if (selected) colors.primary else colors.textSecondary,
                        trailingControl = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Seleccionado",
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            if (discreetMode != mode) {
                                haptics.subtlePress()
                                DiscreetIconManager.applyMode(context, mode)
                                discreetMode = mode
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Ícono cambiado a ${mode.label}"
                                    )
                                }
                            }
                        }
                    )
                }
            }

            NoctuaSectionHeader(title = "Respaldo cifrado (.noctuanotes)")

            NoctuaGroupedSurface(modifier = Modifier.fillMaxWidth()) {
                NoctuaListRow(
                    title = "Exportar respaldo cifrado",
                    subtitle = "Protegido con PBKDF2-HMAC-SHA256 y AES-256-GCM.",
                    icon = Icons.Rounded.FileUpload,
                    iconTint = colors.primary,
                    onClick = {
                        if (!isProcessingBackup) {
                            showExportPassphraseDialog = true
                        }
                    }
                )
                NoctuaSurfaceDivider(startIndent = 50.dp)
                NoctuaListRow(
                    title = "Importar respaldo (.noctuanotes)",
                    subtitle = "Restaura notas y categorías desde un archivo cifrado.",
                    icon = Icons.Rounded.FileDownload,
                    iconTint = colors.primary,
                    onClick = {
                        if (!isProcessingBackup) {
                            openDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        }
                    }
                )
            }

            NoctuaSectionHeader(title = "Acerca de")

            NoctuaGroupedSurface(modifier = Modifier.fillMaxWidth()) {
                NoctuaListRow(
                    title = "Pluma · 100% Offline",
                    subtitle = "Sin permiso INTERNET, sin analítica ni nube automática.",
                    icon = Icons.Rounded.CloudOff,
                    iconTint = colors.primary,
                    trailingControl = { NoctuaBadge(text = "AES-256") }
                )
                NoctuaSurfaceDivider(startIndent = 50.dp)
                NoctuaListRow(
                    title = "Volver a ver recorrido guiado",
                    icon = Icons.Rounded.Replay,
                    iconTint = colors.primary,
                    onClick = onReplayOnboarding
                )
                NoctuaSurfaceDivider(startIndent = 50.dp)
                NoctuaListRow(
                    title = "Estudio de Intros Noctua (9 apps)",
                    subtitle = "Previsualiza y graba las animaciones de marca del ecosistema.",
                    icon = Icons.Rounded.PlayArrow,
                    iconTint = colors.primary,
                    onClick = onOpenBrandStudio
                )
                NoctuaSurfaceDivider(startIndent = 50.dp)
                NoctuaListRow(
                    title = "Acerca de y Soporte",
                    subtitle = "Diagnóstico local, FAQ, privacidad y contacto.",
                    icon = Icons.Rounded.Info,
                    iconTint = colors.primary,
                    hapticOnClick = true,
                    onClick = onOpenAbout
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showExportPassphraseDialog) {
        BackupPassphraseDialog(
            isExport = true,
            flagSecureEnabled = settings.flagSecureEnabled,
            onDismiss = { showExportPassphraseDialog = false },
            onConfirm = { passphraseChars ->
                showExportPassphraseDialog = false
                pendingExportPassphrase?.fill('\u0000')
                pendingExportPassphrase = passphraseChars
                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                createDocumentLauncher.launch("noctua-notas-$stamp.noctuanotes")
            }
        )
    }

    val importBytes = pendingImportBytes
    if (importBytes != null) {
        BackupPassphraseDialog(
            isExport = false,
            flagSecureEnabled = settings.flagSecureEnabled,
            onDismiss = {
                importBytes.fill(0)
                pendingImportBytes = null
            },
            onConfirm = { passphraseChars ->
                pendingImportBytes = null
                isProcessingBackup = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        try {
                            onImportBackup(importBytes, passphraseChars)
                        } finally {
                            passphraseChars.fill('\u0000')
                            importBytes.fill(0)
                        }
                    }
                    isProcessingBackup = false
                    result.onSuccess { count ->
                        haptics.securityConfirm()
                        snackbarHostState.showSnackbar("Respaldo importado: $count nota(s)")
                    }.onFailure {
                        haptics.caution()
                        snackbarHostState.showSnackbar("Contraseña incorrecta o archivo inválido")
                    }
                }
            }
        )
    }
}


@Composable
private fun BackupPassphraseDialog(
    isExport: Boolean,
    flagSecureEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (CharArray) -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var showPassphrase by remember { mutableStateOf(false) }

    val minLenValid = passphrase.length >= MIN_BACKUP_PASSPHRASE_LENGTH
    val matches = !isExport || passphrase == confirmPassphrase
    val canSubmit = passphrase.isNotEmpty() && (!isExport || (minLenValid && matches))

    AlertDialog(
        onDismissRequest = {
            passphrase = ""
            confirmPassphrase = ""
            onDismiss()
        },
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isExport) Icons.Rounded.FileUpload else Icons.Rounded.FileDownload,
                    contentDescription = null,
                    tint = colors.primary
                )
                Text(
                    text = if (isExport) "Cifrar respaldo" else "Descifrar respaldo",
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect {
                if (flagSecureEnabled) {
                    dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isExport) {
                        "Elige una contraseña fuerte (mínimo $MIN_BACKUP_PASSPHRASE_LENGTH caracteres). Si la pierdes, el respaldo no podrá recuperarse."
                    } else {
                        "Ingresa la contraseña con la que cifraste el archivo .noctuanotes."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )

                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    singleLine = true,
                    label = { Text("Contraseña") },
                    visualTransformation = if (showPassphrase) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassphrase = !showPassphrase }) {
                            Icon(
                                imageVector = if (showPassphrase) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (showPassphrase) "Ocultar" else "Mostrar",
                                tint = colors.textMuted
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedLabelColor = colors.primary,
                        unfocusedLabelColor = colors.textMuted,
                        cursorColor = colors.primary
                    )
                )

                if (isExport) {
                    OutlinedTextField(
                        value = confirmPassphrase,
                        onValueChange = { confirmPassphrase = it },
                        singleLine = true,
                        label = { Text("Confirmar contraseña") },
                        visualTransformation = if (showPassphrase) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = confirmPassphrase.isNotEmpty() && !matches,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedLabelColor = colors.primary,
                            unfocusedLabelColor = colors.textMuted,
                            errorBorderColor = colors.danger,
                            cursorColor = colors.primary
                        )
                    )
                    if (passphrase.isNotEmpty() && !minLenValid) {
                        Text(
                            text = "Usa al menos $MIN_BACKUP_PASSPHRASE_LENGTH caracteres.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.warning
                        )
                    } else if (confirmPassphrase.isNotEmpty() && !matches) {
                        Text(
                            text = "Las contraseñas no coinciden.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.danger
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSubmit,
                modifier = Modifier.noctuaPressScale(enabled = canSubmit),
                onClick = {
                    val chars = passphrase.toCharArray()
                    passphrase = ""
                    confirmPassphrase = ""
                    onConfirm(chars)
                }
            ) {
                Text(
                    text = if (isExport) "Continuar" else "Importar",
                    color = if (canSubmit) colors.primary else colors.textMuted,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    passphrase = ""
                    confirmPassphrase = ""
                    onDismiss()
                }
            ) {
                Text("Cancelar", color = colors.textSecondary)
            }
        }
    )
}
