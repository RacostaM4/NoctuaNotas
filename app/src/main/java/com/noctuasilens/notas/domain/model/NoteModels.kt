package com.noctuasilens.notas.domain.model

import androidx.compose.runtime.Immutable
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import kotlinx.serialization.Serializable

@Serializable
enum class NoteFontStyle(val label: String) {
    SANS("Moderna"),
    SERIF("Editorial"),
    MONO("Código")
}

@Serializable
enum class NoteTextSize(val label: String, val bodySp: Float) {
    SMALL("Pequeña", 14f),
    NORMAL("Normal", 16f),
    LARGE("Grande", 19f)
}

@Serializable
enum class NoteAccentColor(val label: String, val hexArgb: Long) {
    DEFAULT("Obsidiana", 0xFF10B981),
    EMERALD("Esmeralda", 0xFF10B981),
    CYAN("Cian", 0xFF38BDF8),
    AMBER("Ámbar", 0xFFF59E0B),
    ROSE("Rubí", 0xFFF43F5E),
    VIOLET("Amatista", 0xFFA78BFA)
}

@Immutable
@Serializable
data class NoteCategory(
    val id: String,
    val name: String,
    val accent: NoteAccentColor = NoteAccentColor.EMERALD,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Immutable
@Serializable
data class ChecklistItem(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

@Immutable
@Serializable
data class ImageAttachment(
    val id: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val widthPx: Int = 0,
    val heightPx: Int = 0
)

@Immutable
@Serializable
data class VoiceAttachment(
    val id: String,
    val durationMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Immutable
@Serializable
data class NoteDocument(
    val id: String,
    val title: String = "",
    val body: String = "",
    val categoryId: String? = null,
    val accent: NoteAccentColor = NoteAccentColor.DEFAULT,
    val fontStyle: NoteFontStyle = NoteFontStyle.SANS,
    val textSize: NoteTextSize = NoteTextSize.NORMAL,
    val isPinned: Boolean = false,
    val checklist: List<ChecklistItem> = emptyList(),
    val images: List<ImageAttachment> = emptyList(),
    val voiceNotes: List<VoiceAttachment> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Immutable
@Serializable
data class VaultSnapshot(
    val schemaVersion: Int = 1,
    val categories: List<NoteCategory> = emptyList(),
    val notes: List<NoteDocument> = emptyList()
)

@Immutable
data class NotesSettings(
    val themeMode: NoctuaThemeMode = NoctuaThemeMode.DARK,
    val personality: NoctuaPersonality = NoctuaPersonality.CLASSIC,
    val biometricLockEnabled: Boolean = false,
    val autoLockTimeoutMs: Long = 60_000L,
    val flagSecureEnabled: Boolean = true,
    val antiPeepingEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false
)
