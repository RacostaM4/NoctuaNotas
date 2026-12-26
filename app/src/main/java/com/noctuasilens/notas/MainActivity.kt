package com.noctuasilens.notas

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.noctuasilens.core.design.NoctuaTheme
import com.noctuasilens.core.design.branding.NoctuaAppBrand
import com.noctuasilens.core.design.branding.NoctuaBrandShowcase
import com.noctuasilens.core.design.designsystem.NoctuaAboutConfig
import com.noctuasilens.core.design.designsystem.NoctuaAboutScreen
import com.noctuasilens.core.design.designsystem.NoctuaFaqItem
import com.noctuasilens.core.design.designsystem.NoctuaHalftoneBackground
import com.noctuasilens.core.design.designsystem.NoctuaHaptics
import com.noctuasilens.core.security.AuthResult
import com.noctuasilens.core.security.BiometricLockHelper
import com.noctuasilens.core.security.SecureScreenEffect
import com.noctuasilens.notas.data.security.AntiPeepingMonitor
import com.noctuasilens.notas.ui.editor.NoteEditorScreen
import com.noctuasilens.notas.ui.home.NotesHomeScreen
import com.noctuasilens.notas.ui.lock.VaultLockScreen
import com.noctuasilens.notas.ui.onboarding.NotesOnboardingScreen
import com.noctuasilens.notas.ui.settings.NotesSettingsScreen
import com.noctuasilens.notas.ui.splash.NotesSplashScreen
import com.noctuasilens.notas.ui.viewmodel.ActiveScreen
import com.noctuasilens.notas.ui.viewmodel.NotesViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: NotesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsState()
            var showSplash by rememberSaveable { mutableStateOf(true) }
            var isPeepingDetected by remember { mutableStateOf(false) }
            var manuallyDismissedUntilClear by remember { mutableStateOf(false) }

            val shouldMonitorAntiPeeping = uiState.settings.antiPeepingEnabled &&
                !uiState.isLocked &&
                uiState.settings.onboardingCompleted &&
                !uiState.isReplayingOnboarding

            DisposableEffect(shouldMonitorAntiPeeping) {
                if (!shouldMonitorAntiPeeping) {
                    isPeepingDetected = false
                    manuallyDismissedUntilClear = false
                    return@DisposableEffect onDispose {}
                }

                val monitor = AntiPeepingMonitor(this@MainActivity) { peeping ->
                    runOnUiThread {
                        if (peeping) {
                            if (!manuallyDismissedUntilClear) {
                                isPeepingDetected = true
                            }
                        } else {
                            manuallyDismissedUntilClear = false
                            isPeepingDetected = false
                        }
                    }
                }

                var isMonitorRunning = false
                fun ensureStarted() {
                    if (!isMonitorRunning) {
                        isMonitorRunning = monitor.start()
                    }
                }

                fun ensureStopped() {
                    if (isMonitorRunning) {
                        monitor.stop()
                        isMonitorRunning = false
                    }
                    isPeepingDetected = false
                    manuallyDismissedUntilClear = false
                }

                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    ensureStarted()
                }

                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> ensureStarted()
                        Lifecycle.Event.ON_PAUSE,
                        Lifecycle.Event.ON_STOP -> ensureStopped()
                        else -> Unit
                    }
                }

                lifecycle.addObserver(observer)
                onDispose {
                    lifecycle.removeObserver(observer)
                    ensureStopped()
                }
            }

            NoctuaTheme(
                mode = uiState.settings.themeMode,
                personality = uiState.settings.personality
            ) {
                SecureScreenEffect(enabled = uiState.settings.flagSecureEnabled)

                NoctuaHalftoneBackground(modifier = Modifier.fillMaxSize()) {
                    when {
                        showSplash -> {
                            NotesSplashScreen(
                                onTimeout = { showSplash = false }
                            )
                        }

                        uiState.isLocked -> {
                            var lockStatusMessage by remember { mutableStateOf<String?>(null) }

                            val requestBiometricUnlock = {
                                lockStatusMessage = null
                                BiometricLockHelper.authenticate(
                                    activity = this@MainActivity,
                                    title = "Desbloquear Pluma",
                                    subtitle = "Autentícate para acceder a tu bóveda cifrada"
                                ) { result ->
                                    when (result) {
                                        AuthResult.Success -> {
                                            NoctuaHaptics.securityConfirm(this@MainActivity)
                                            viewModel.unlockVault()
                                        }
                                        AuthResult.Cancelled -> {
                                            NoctuaHaptics.caution(this@MainActivity)
                                            lockStatusMessage = "Autenticación cancelada"
                                        }
                                        is AuthResult.Error -> {
                                            NoctuaHaptics.caution(this@MainActivity)
                                            lockStatusMessage = result.message
                                        }
                                    }
                                }
                            }

                            LaunchedEffect(Unit) {
                                requestBiometricUnlock()
                            }

                            VaultLockScreen(
                                onRequestUnlock = requestBiometricUnlock,
                                statusMessage = lockStatusMessage
                            )
                        }

                        !uiState.settings.onboardingCompleted || uiState.isReplayingOnboarding -> {
                            NotesOnboardingScreen(
                                settings = uiState.settings,
                                onThemeSelected = viewModel::updateTheme,
                                onBiometricChanged = viewModel::updateBiometricLock,
                                onAutoLockChanged = viewModel::updateAutoLockTimeout,
                                onFlagSecureChanged = viewModel::updateFlagSecure,
                                onAntiPeepingChanged = viewModel::updateAntiPeeping,
                                onFinish = viewModel::completeOnboarding
                            )
                        }

                        else -> {
                            when (uiState.activeScreen) {
                                ActiveScreen.HOME -> {
                                    NotesHomeScreen(
                                        uiState = uiState,
                                        onSearchQueryChange = viewModel::setSearchQuery,
                                        onSelectCategory = viewModel::selectCategory,
                                        onCreateCategory = viewModel::createCategory,
                                        onRenameCategory = viewModel::renameCategory,
                                        onDeleteCategory = viewModel::deleteCategory,
                                        onCreateNote = viewModel::openNewNote,
                                        onOpenNote = viewModel::openNote,
                                        onTogglePinNote = viewModel::togglePinNote,
                                        onDeleteNote = viewModel::deleteNote,
                                        onLockNow = viewModel::lockVaultNow,
                                        onOpenSettings = viewModel::openSettings,
                                        onClearStatusMessage = viewModel::clearStatusMessage
                                    )
                                }

                                ActiveScreen.EDITOR -> {
                                    BackHandler { viewModel.closeEditor() }
                                    val editingNote = uiState.editingNote
                                    if (editingNote != null) {
                                        NoteEditorScreen(
                                            note = editingNote,
                                            categories = uiState.categories,
                                            mediaStore = viewModel.mediaStore,
                                            isRecordingVoice = uiState.isRecordingVoice,
                                            recordingElapsedMs = uiState.recordingElapsedMs,
                                            onUpdateNote = viewModel::updateEditingNote,
                                            onCreateCategory = viewModel::createCategory,
                                            onAttachImage = viewModel::attachImage,
                                            onRemoveImage = viewModel::removeImage,
                                            onStartVoiceRecording = viewModel::startVoiceRecording,
                                            onStopVoiceRecording = viewModel::stopVoiceRecording,
                                            onCancelVoiceRecording = viewModel::cancelVoiceRecording,
                                            onRemoveVoiceNote = viewModel::removeVoiceNote,
                                            onDeleteNote = { viewModel.deleteNote(editingNote.id) },
                                            onBack = viewModel::closeEditor,
                                            flagSecureEnabled = uiState.settings.flagSecureEnabled
                                        )
                                    } else {
                                        LaunchedEffect(Unit) {
                                            viewModel.closeEditor()
                                        }
                                    }
                                }

                                ActiveScreen.SETTINGS -> {
                                    BackHandler { viewModel.closeSettings() }
                                    NotesSettingsScreen(
                                        settings = uiState.settings,
                                        statusMessage = uiState.statusMessage,
                                        onClearStatusMessage = viewModel::clearStatusMessage,
                                        onThemeSelected = viewModel::updateTheme,
                                        onPersonalitySelected = viewModel::updatePersonality,
                                        onBiometricChanged = viewModel::updateBiometricLock,
                                        onAutoLockChanged = viewModel::updateAutoLockTimeout,
                                        onFlagSecureChanged = viewModel::updateFlagSecure,
                                        onAntiPeepingChanged = viewModel::updateAntiPeeping,
                                        onExportBackup = viewModel::exportBackupBytes,
                                        onImportBackup = viewModel::importBackupBytes,
                                        onReplayOnboarding = viewModel::replayOnboarding,
                                        onOpenBrandStudio = viewModel::openBrandStudio,
                                        onOpenAbout = viewModel::openAbout,
                                        onBack = viewModel::closeSettings
                                    )
                                }

                                ActiveScreen.BRAND_STUDIO -> {
                                    BackHandler { viewModel.closeBrandStudio() }
                                    NoctuaBrandShowcase(
                                        initialBrand = NoctuaAppBrand.PLUMA,
                                        onClose = viewModel::closeBrandStudio
                                    )
                                }

                                ActiveScreen.ABOUT -> {
                                    BackHandler { viewModel.closeAbout() }
                                    val aboutConfig = remember {
                                        NoctuaAboutConfig(
                                            brand = NoctuaAppBrand.PLUMA,
                                            appName = "Pluma",
                                            versionName = "0.1.1-alpha",
                                            versionCode = 2,
                                            securityBadgeEs = "Nivel 1 · 100% Offline · AES-256-GCM · 0 red",
                                            securityBadgeEn = "Level 1 · 100% Offline · AES-256-GCM · 0 network",
                                            supportEmail = "soporte@noctuasecurity.org",
                                            privacyPolicyUrl = "https://racostam4.github.io/NoctuaNotas/privacy.html",
                                            repositoryUrl = "https://github.com/RacostaM4/NoctuaNotas",
                                            faqsEs = listOf(
                                                NoctuaFaqItem(
                                                    "¿Cómo se protegen mis notas e imágenes?",
                                                    "Cada nota, foto y nota de voz se cifra localmente con AES-256-GCM usando llaves protegidas por Android Keystore. Nada sale de tu teléfono."
                                                ),
                                                NoctuaFaqItem(
                                                    "¿Cómo funciona el Modo Anti-Miradas?",
                                                    "Usa la cámara frontal de forma 100% local en RAM para detectar si hay más de un rostro mirando la pantalla y la oscurece al instante. No guarda ni envía fotos."
                                                ),
                                                NoctuaFaqItem(
                                                    "¿Qué pasa si olvido la contraseña de un respaldo .noctuanotes?",
                                                    "Los respaldos usan PBKDF2-HMAC-SHA256 (310,000 iteraciones) y AES-256-GCM sin llaves maestras. Si pierdes tu contraseña, no es posible recuperar el archivo."
                                                ),
                                                NoctuaFaqItem(
                                                    "¿Por qué no existe sincronización automática?",
                                                    "Pluma no declara el permiso INTERNET para eliminar el riesgo de filtraciones en servidores externos."
                                                )
                                            ),
                                            faqsEn = listOf(
                                                NoctuaFaqItem(
                                                    "How are my notes and images protected?",
                                                    "Every note, photo, and voice memo is encrypted locally with AES-256-GCM using Android Keystore keys. Nothing leaves your phone."
                                                ),
                                                NoctuaFaqItem(
                                                    "How does Anti-Peeping Mode work?",
                                                    "It runs 100% locally in RAM with the front camera to detect multiple faces looking at your screen and blanks the view instantly. No photos are stored or sent."
                                                ),
                                                NoctuaFaqItem(
                                                    "What if I forget a .noctuanotes backup password?",
                                                    "Backups use PBKDF2-HMAC-SHA256 (310,000 iterations) and AES-256-GCM with no backdoor. If you lose the password, the file cannot be recovered."
                                                ),
                                                NoctuaFaqItem(
                                                    "Why is there no automatic cloud sync?",
                                                    "Pluma does not declare the INTERNET permission, eliminating cloud leak exposure."
                                                )
                                            )
                                        )
                                    }
                                    NoctuaAboutScreen(
                                        config = aboutConfig,
                                        isEnglish = java.util.Locale.getDefault().language.equals("en", ignoreCase = true),
                                        onBack = viewModel::closeAbout,
                                        onReplayGuide = viewModel::replayOnboarding,
                                        onOpenBrandStudio = viewModel::openBrandStudio
                                    )
                                }
                            }
                        }
                    }

                    if (isPeepingDetected && !uiState.isLocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    manuallyDismissedUntilClear = true
                                    isPeepingDetected = false
                                }
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "Modo Anti-Miradas activo",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF1F5F9),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Se detectó más de un rostro mirando la pantalla",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFCBD5E1),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Se restaurará automáticamente al quedar solo (o toca para continuar)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackground()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        viewModel.onUserInteraction()
    }
}
