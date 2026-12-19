package com.noctuasilens.notas

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.noctuasilens.core.design.NoctuaTheme
import com.noctuasilens.core.security.AuthResult
import com.noctuasilens.core.security.BiometricLockHelper
import com.noctuasilens.core.security.SecureScreenEffect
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

            NoctuaTheme(mode = uiState.settings.themeMode) {
                SecureScreenEffect(enabled = uiState.settings.flagSecureEnabled)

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
                                title = "Desbloquear Noctua Notas",
                                subtitle = "Autentícate para acceder a tu bóveda cifrada"
                            ) { result ->
                                when (result) {
                                    AuthResult.Success -> viewModel.unlockVault()
                                    AuthResult.Cancelled -> {
                                        lockStatusMessage = "Autenticación cancelada"
                                    }
                                    is AuthResult.Error -> {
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
                                    onBiometricChanged = viewModel::updateBiometricLock,
                                    onAutoLockChanged = viewModel::updateAutoLockTimeout,
                                    onFlagSecureChanged = viewModel::updateFlagSecure,
                                    onExportBackup = viewModel::exportBackupBytes,
                                    onImportBackup = viewModel::importBackupBytes,
                                    onReplayOnboarding = viewModel::replayOnboarding,
                                    onBack = viewModel::closeSettings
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
