package com.noctuasilens.notas.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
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
import com.noctuasilens.core.design.NoctuaCard
import com.noctuasilens.core.design.NoctuaPrimaryButton
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.noctuaColorsFor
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotesSettingsScreen(
    settings: NotesSettings,
    statusMessage: String? = null,
    onClearStatusMessage: () -> Unit = {},
    onThemeSelected: (NoctuaThemeMode) -> Unit,
    onBiometricChanged: (Boolean) -> Unit,
    onAutoLockChanged: (Long) -> Unit,
    onFlagSecureChanged: (Boolean) -> Unit,
    onAntiPeepingChanged: (Boolean) -> Unit = {},
    onExportBackup: (CharArray) -> Result<ByteArray>,
    onImportBackup: (ByteArray, CharArray) -> Result<Int>,
    onReplayOnboarding: () -> Unit,
    onOpenBrandStudio: () -> Unit = {},
    onBack: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val biometricCapability = remember(context) { BiometricLockHelper.checkCapability(context) }
    val biometricReady = biometricCapability == BiometricCapability.AVAILABLE
    val antiPeepingSupported = remember(context) { AntiPeepingMonitor.isSupported(context) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onAntiPeepingChanged(true)
        } else {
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
                snackbarHostState.showSnackbar("Respaldo cifrado exportado correctamente")
            } else {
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
                    snackbarHostState.showSnackbar("El archivo de respaldo supera el límite de 25 MB")
                }
                BackupReadOutcome.Failed -> {
                    snackbarHostState.showSnackbar("No se pudo leer el archivo de respaldo")
                }
            }
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentColor = colors.textPrimary,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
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
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsSectionLabel(title = "Apariencia")

            NoctuaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = colors.primary
                    )
                    Text(
                        text = "Tema visual",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                val themes = listOf(
                    NoctuaThemeMode.DARK to "Oscuro",
                    NoctuaThemeMode.LIGHT to "Claro",
                    NoctuaThemeMode.AMOLED to "AMOLED",
                    NoctuaThemeMode.EMERALD to "Esmeralda"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    themes.forEach { (mode, label) ->
                        val selected = settings.themeMode == mode
                        val palette = noctuaColorsFor(mode)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onThemeSelected(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.primary.copy(alpha = 0.16f) else colors.surfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.primary else colors.border
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = colors.textPrimary
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSectionLabel(title = "Seguridad de la bóveda")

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
                            text = "Exige huella, rostro o PIN del sistema al abrir o reanudar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = settings.biometricLockEnabled,
                        onCheckedChange = { wantEnable ->
                            if (!wantEnable || biometricReady) {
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

                if (!biometricReady) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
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

                val timeoutOptions = listOf(
                    0L to "Inmediato",
                    60_000L to "1 min",
                    300_000L to "5 min",
                    NotesUiState.AUTO_LOCK_DISABLED_MS to "Desactivado"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timeoutOptions.forEach { (timeoutMs, label) ->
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
                            text = "Impide capturas de pantalla, grabación y miniaturas en apps recientes.",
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
                            text = "Modo Anti-Miradas",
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

            SettingsSectionLabel(title = "Modo Discreto (Ocultar ícono)")

            NoctuaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = colors.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Camuflar ícono y nombre de la app",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "El lanzador de Android puede tardar 1 a 2 segundos en refrescar el nuevo ícono y nombre.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DiscreetIconMode.entries.forEach { mode ->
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
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (discreetMode != mode) {
                                        DiscreetIconManager.applyMode(context, mode)
                                        discreetMode = mode
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Ícono cambiado a ${mode.label}"
                                            )
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                colors.primary.copy(alpha = 0.14f)
                            } else {
                                colors.surfaceElevated
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.primary else colors.border
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = optionIcon,
                                    contentDescription = null,
                                    tint = if (selected) colors.primary else colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Seleccionado",
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSectionLabel(title = "Respaldo cifrado (.noctuanotes)")

            NoctuaCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Exporta o restaura tus notas y categorías protegidas con contraseña mediante PBKDF2-HMAC-SHA256 y AES-256-GCM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                NoctuaPrimaryButton(
                    text = "Exportar respaldo cifrado",
                    onClick = { showExportPassphraseDialog = true },
                    enabled = !isProcessingBackup,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                    },
                    enabled = !isProcessingBackup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Importar respaldo (.noctuanotes)",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            SettingsSectionLabel(title = "Acerca de")

            NoctuaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = colors.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pluma · 100% Offline",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Sin permiso INTERNET, sin analítica y sin respaldo en la nube automático.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    NoctuaBadge(text = "AES-256")
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onReplayOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Volver a ver recorrido guiado",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenBrandStudio,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Estudio de Intros Noctua (8 apps)",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Previsualiza y graba las 8 animaciones de marca del ecosistema Noctua para tus videos y presentaciones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "by Noctua Security · soporte@noctuasecurity.org",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                }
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
                        snackbarHostState.showSnackbar("Respaldo importado: $count nota(s)")
                    }.onFailure {
                        snackbarHostState.showSnackbar("Contraseña incorrecta o archivo inválido")
                    }
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionLabel(title: String) {
    val colors = NoctuaThemeTokens.colors
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = colors.primary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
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
