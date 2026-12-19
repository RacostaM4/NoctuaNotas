package com.noctuasilens.notas.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaDataSource
import android.media.MediaPlayer
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.noctuasilens.core.design.NoctuaCard
import com.noctuasilens.core.design.NoctuaPrimaryButton
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.notas.data.media.EncryptedMediaStore
import com.noctuasilens.notas.domain.model.ChecklistItem
import com.noctuasilens.notas.domain.model.ImageAttachment
import com.noctuasilens.notas.domain.model.NoteAccentColor
import com.noctuasilens.notas.domain.model.NoteCategory
import com.noctuasilens.notas.domain.model.NoteDocument
import com.noctuasilens.notas.domain.model.NoteFontStyle
import com.noctuasilens.notas.domain.model.NoteTextSize
import com.noctuasilens.notas.domain.model.VoiceAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    note: NoteDocument,
    categories: List<NoteCategory>,
    mediaStore: EncryptedMediaStore,
    isRecordingVoice: Boolean,
    recordingElapsedMs: Long,
    onUpdateNote: ((NoteDocument) -> NoteDocument) -> Unit,
    onCreateCategory: (String, NoteAccentColor) -> Unit,
    onAttachImage: (Uri) -> Unit,
    onRemoveImage: (String) -> Unit,
    onStartVoiceRecording: () -> Unit,
    onStopVoiceRecording: () -> Unit,
    onCancelVoiceRecording: () -> Unit,
    onRemoveVoiceNote: (String) -> Unit,
    onDeleteNote: () -> Unit,
    onBack: () -> Unit,
    flagSecureEnabled: Boolean = true
) {
    val colors = NoctuaThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val noteAccentColor = remember(note.accent) { Color(note.accent.hexArgb) }
    val selectedFontFamily = remember(note.fontStyle) { note.fontStyle.toComposeFontFamily() }
    val selectedCategory = remember(categories, note.categoryId) {
        categories.firstOrNull { it.id == note.categoryId }
    }

    var isPreviewMode by remember(note.id) { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var zoomedImageId by remember { mutableStateOf<String?>(null) }

    var bodyFieldValue by remember(note.id) {
        mutableStateOf(TextFieldValue(text = note.body, selection = TextRange(note.body.length)))
    }
    LaunchedEffect(note.id, note.body) {
        if (bodyFieldValue.text != note.body) {
            val clampedEnd = bodyFieldValue.selection.end.coerceAtMost(note.body.length)
            val clampedStart = bodyFieldValue.selection.start.coerceAtMost(clampedEnd)
            bodyFieldValue = TextFieldValue(
                text = note.body,
                selection = TextRange(clampedStart, clampedEnd)
            )
        }
    }

    // In-memory MediaPlayer state for encrypted voice playback (zero plaintext files on disk)
    var activeVoiceId by remember { mutableStateOf<String?>(null) }
    var activeMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeDataSource by remember { mutableStateOf<MediaDataSource?>(null) }
    var playbackGeneration by remember { mutableIntStateOf(0) }

    fun releaseVoicePlayback() {
        playbackGeneration++
        runCatching { activeMediaPlayer?.stop() }
        runCatching { activeMediaPlayer?.release() }
        runCatching { activeDataSource?.close() }
        activeMediaPlayer = null
        activeDataSource = null
        activeVoiceId = null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                releaseVoicePlayback()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(note.id) {
        onDispose {
            releaseVoicePlayback()
        }
    }

    fun toggleVoicePlayback(voiceId: String) {
        if (activeVoiceId == voiceId) {
            releaseVoicePlayback()
            return
        }
        releaseVoicePlayback()
        val requestGeneration = ++playbackGeneration
        activeVoiceId = voiceId
        scope.launch {
            val dataSource = withContext(Dispatchers.IO) {
                mediaStore.createInMemoryVoiceDataSource(note.id, voiceId)
            }
            if (dataSource == null) {
                if (playbackGeneration == requestGeneration) {
                    activeVoiceId = null
                    snackbarHostState.showSnackbar("No se pudo descifrar la nota de voz")
                }
                return@launch
            }
            if (playbackGeneration != requestGeneration) {
                runCatching { dataSource.close() }
                return@launch
            }
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(dataSource)
                    setOnCompletionListener {
                        if (playbackGeneration == requestGeneration) {
                            releaseVoicePlayback()
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        if (playbackGeneration == requestGeneration) {
                            releaseVoicePlayback()
                        }
                        true
                    }
                    prepare()
                    if (playbackGeneration != requestGeneration) {
                        runCatching { release() }
                        runCatching { dataSource.close() }
                        return@launch
                    }
                    start()
                }
                activeDataSource = dataSource
                activeMediaPlayer = player
            } catch (_: Exception) {
                runCatching { dataSource.close() }
                if (playbackGeneration == requestGeneration) {
                    releaseVoicePlayback()
                    snackbarHostState.showSnackbar("Error al reproducir la nota de voz")
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachImage(uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceRecording()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Se requiere permiso de micrófono para grabar notas de voz")
            }
        }
    }

    fun applyFormatting(transform: (TextFieldValue) -> TextFieldValue) {
        if (isPreviewMode) {
            isPreviewMode = false
        }
        val updated = transform(bodyFieldValue)
        bodyFieldValue = updated
        onUpdateNote { it.copy(body = updated.text) }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.textPrimary,
                    navigationIconContentColor = colors.textPrimary,
                    actionIconContentColor = colors.textPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        releaseVoicePlayback()
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(noteAccentColor)
                        )
                        Text(
                            text = if (isPreviewMode) "Vista previa" else "Editor",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textSecondary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { isPreviewMode = !isPreviewMode }) {
                        Icon(
                            imageVector = if (isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                            contentDescription = if (isPreviewMode) "Editar nota" else "Vista previa",
                            tint = if (isPreviewMode) noteAccentColor else colors.textSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            onUpdateNote { current -> current.copy(isPinned = !current.isPinned) }
                        }
                    ) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (note.isPinned) "Desfijar nota" else "Fijar nota",
                            tint = if (note.isPinned) noteAccentColor else colors.textSecondary
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Eliminar nota",
                            tint = colors.danger
                        )
                    }
                }
            )
        },
        bottomBar = {
            QuickFormattingToolbar(
                isRecordingVoice = isRecordingVoice,
                accentColor = noteAccentColor,
                onBold = { applyFormatting { wrapOrInsertInline(it, "**", "negrita") } },
                onItalic = { applyFormatting { wrapOrInsertInline(it, "*", "cursiva") } },
                onHeading = { applyFormatting { insertLinePrefix(it, "# ", "Título") } },
                onBullet = { applyFormatting { insertLinePrefix(it, "• ", "") } },
                onAddChecklist = {
                    val newItem = ChecklistItem(
                        id = UUID.randomUUID().toString(),
                        text = "",
                        checked = false
                    )
                    onUpdateNote { current ->
                        current.copy(checklist = current.checklist + newItem)
                    }
                },
                onPickImage = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onToggleVoice = {
                    if (isRecordingVoice) {
                        onStopVoiceRecording()
                    } else {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            onStartVoiceRecording()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CategoryAndStyleBar(
                selectedCategory = selectedCategory,
                fontStyle = note.fontStyle,
                textSize = note.textSize,
                accent = note.accent,
                onOpenCategoryPicker = { showCategorySheet = true },
                onSelectFontStyle = { style ->
                    onUpdateNote { it.copy(fontStyle = style) }
                },
                onSelectTextSize = { size ->
                    onUpdateNote { it.copy(textSize = size) }
                },
                onSelectAccent = { accent ->
                    onUpdateNote { it.copy(accent = accent) }
                }
            )

            // Title input
            BasicTextField(
                value = note.title,
                onValueChange = { newTitle ->
                    onUpdateNote { it.copy(title = newTitle) }
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = selectedFontFamily
                ),
                cursorBrush = SolidColor(noteAccentColor),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (note.title.isEmpty()) {
                            Text(
                                text = "Título de la nota",
                                color = colors.textMuted,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = selectedFontFamily
                            )
                        }
                        innerTextField()
                    }
                }
            )

            HorizontalDivider(color = noteAccentColor.copy(alpha = 0.25f))

            // Voice recording active banner
            AnimatedVisibility(visible = isRecordingVoice) {
                VoiceRecordingBanner(
                    elapsedMs = recordingElapsedMs,
                    onSave = onStopVoiceRecording,
                    onCancel = onCancelVoiceRecording
                )
            }

            // Rich body editor / preview
            if (isPreviewMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isPreviewMode = false },
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    val renderedBody = remember(note.body, noteAccentColor, colors.textPrimary) {
                        parseFormattedNoteBody(
                            raw = note.body,
                            headingColor = noteAccentColor,
                            baseColor = colors.textPrimary
                        )
                    }
                    Text(
                        text = if (note.body.isBlank()) {
                            AnnotatedString("Sin contenido todavía. Toca para escribir…")
                        } else {
                            renderedBody
                        },
                        modifier = Modifier.padding(14.dp),
                        style = TextStyle(
                            color = if (note.body.isBlank()) colors.textMuted else colors.textPrimary,
                            fontSize = note.textSize.bodySp.sp,
                            lineHeight = (note.textSize.bodySp * 1.48f).sp,
                            fontFamily = selectedFontFamily
                        )
                    )
                }
            } else {
                BasicTextField(
                    value = bodyFieldValue,
                    onValueChange = { updated ->
                        bodyFieldValue = updated
                        if (updated.text != note.body) {
                            onUpdateNote { it.copy(body = updated.text) }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp),
                    textStyle = TextStyle(
                        color = colors.textPrimary,
                        fontSize = note.textSize.bodySp.sp,
                        lineHeight = (note.textSize.bodySp * 1.48f).sp,
                        fontFamily = selectedFontFamily
                    ),
                    cursorBrush = SolidColor(noteAccentColor),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (bodyFieldValue.text.isEmpty()) {
                                Text(
                                    text = "Escribe tu nota cifrada… Usa **negrita**, *cursiva* o # Título.",
                                    color = colors.textMuted,
                                    fontSize = note.textSize.bodySp.sp,
                                    lineHeight = (note.textSize.bodySp * 1.48f).sp,
                                    fontFamily = selectedFontFamily
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            // Interactive Checklists section
            if (note.checklist.isNotEmpty()) {
                ChecklistSection(
                    items = note.checklist,
                    accentColor = noteAccentColor,
                    fontFamily = selectedFontFamily,
                    textSizeSp = note.textSize.bodySp,
                    onToggleItem = { itemId ->
                        onUpdateNote { current ->
                            current.copy(
                                checklist = current.checklist.map { item ->
                                    if (item.id == itemId) item.copy(checked = !item.checked) else item
                                }
                            )
                        }
                    },
                    onEditItem = { itemId, newText ->
                        onUpdateNote { current ->
                            current.copy(
                                checklist = current.checklist.map { item ->
                                    if (item.id == itemId) item.copy(text = newText) else item
                                }
                            )
                        }
                    },
                    onRemoveItem = { itemId ->
                        onUpdateNote { current ->
                            current.copy(checklist = current.checklist.filterNot { it.id == itemId })
                        }
                    },
                    onAddItem = {
                        val newItem = ChecklistItem(id = UUID.randomUUID().toString(), text = "")
                        onUpdateNote { current ->
                            current.copy(checklist = current.checklist + newItem)
                        }
                    }
                )
            }

            // Encrypted Images gallery strip
            if (note.images.isNotEmpty()) {
                EncryptedImagesSection(
                    noteId = note.id,
                    images = note.images,
                    mediaStore = mediaStore,
                    onZoomImage = { zoomedImageId = it },
                    onRemoveImage = onRemoveImage
                )
            }

            // Encrypted Voice Notes section
            if (note.voiceNotes.isNotEmpty()) {
                EncryptedVoiceNotesSection(
                    voiceNotes = note.voiceNotes,
                    activeVoiceId = activeVoiceId,
                    accentColor = noteAccentColor,
                    onTogglePlay = { toggleVoicePlayback(it) },
                    onRemoveVoice = { voiceId ->
                        if (activeVoiceId == voiceId) {
                            releaseVoicePlayback()
                        }
                        onRemoveVoiceNote(voiceId)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Eliminar nota") },
            text = {
                Text("Se borrará permanentemente la nota y todos sus archivos multimedia cifrados de esta bóveda.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        releaseVoicePlayback()
                        onDeleteNote()
                    }
                ) {
                    Text("Eliminar", color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }

    if (showCategorySheet) {
        CategoryPickerSheet(
            categories = categories,
            selectedCategoryId = note.categoryId,
            onSelectCategory = { categoryId ->
                onUpdateNote { it.copy(categoryId = categoryId) }
                showCategorySheet = false
            },
            onCreateCategory = onCreateCategory,
            onDismiss = { showCategorySheet = false }
        )
    }

    zoomedImageId?.let { imageId ->
        FullScreenEncryptedImageDialog(
            noteId = note.id,
            imageId = imageId,
            mediaStore = mediaStore,
            flagSecureEnabled = flagSecureEnabled,
            onDismiss = { zoomedImageId = null }
        )
    }
}

@Composable
private fun CategoryAndStyleBar(
    selectedCategory: NoteCategory?,
    fontStyle: NoteFontStyle,
    textSize: NoteTextSize,
    accent: NoteAccentColor,
    onOpenCategoryPicker: () -> Unit,
    onSelectFontStyle: (NoteFontStyle) -> Unit,
    onSelectTextSize: (NoteTextSize) -> Unit,
    onSelectAccent: (NoteAccentColor) -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val activeAccentColor = Color(accent.hexArgb)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Category chip
            Surface(
                modifier = Modifier.clickable(onClick = onOpenCategoryPicker),
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceElevated,
                border = BorderStroke(
                    1.dp,
                    selectedCategory?.let { Color(it.accent.hexArgb).copy(alpha = 0.6f) } ?: colors.border
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedCategory != null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(selectedCategory.accent.hexArgb))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Label,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = selectedCategory?.name ?: "Sin categoría",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Font style chips
            NoteFontStyle.entries.forEach { style ->
                val selected = style == fontStyle
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFontStyle(style) },
                    label = {
                        Text(
                            text = style.label,
                            fontFamily = style.toComposeFontFamily(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colors.surface,
                        labelColor = colors.textSecondary,
                        selectedContainerColor = activeAccentColor.copy(alpha = 0.18f),
                        selectedLabelColor = colors.textPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = colors.border,
                        selectedBorderColor = activeAccentColor
                    )
                )
            }

            // Text size chips
            NoteTextSize.entries.forEach { size ->
                val selected = size == textSize
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTextSize(size) },
                    label = {
                        Text(
                            text = size.label,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colors.surface,
                        labelColor = colors.textSecondary,
                        selectedContainerColor = activeAccentColor.copy(alpha = 0.18f),
                        selectedLabelColor = colors.textPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = colors.border,
                        selectedBorderColor = activeAccentColor
                    )
                )
            }
        }

        // 6 NoteAccentColor dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Acento",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
            NoteAccentColor.entries.forEach { candidate ->
                val dotColor = Color(candidate.hexArgb)
                val selected = candidate == accent
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) colors.textPrimary else colors.border,
                            shape = CircleShape
                        )
                        .clickable { onSelectAccent(candidate) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = candidate.label,
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickFormattingToolbar(
    isRecordingVoice: Boolean,
    accentColor: Color,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onHeading: () -> Unit,
    onBullet: () -> Unit,
    onAddChecklist: () -> Unit,
    onPickImage: () -> Unit,
    onToggleVoice: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    Surface(
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ToolbarTextChip(label = "B", bold = true, onClick = onBold)
            ToolbarTextChip(label = "I", italic = true, onClick = onItalic)
            ToolbarTextChip(label = "H", bold = true, onClick = onHeading)
            ToolbarIconChip(
                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                label = "Lista",
                onClick = onBullet
            )
            ToolbarIconChip(
                icon = Icons.Outlined.CheckBox,
                label = "+ Checklist",
                onClick = onAddChecklist
            )
            ToolbarIconChip(
                icon = Icons.Outlined.Image,
                label = "Foto",
                onClick = onPickImage
            )
            ToolbarIconChip(
                icon = if (isRecordingVoice) Icons.Filled.Stop else Icons.Outlined.Mic,
                label = if (isRecordingVoice) "Parar" else "Voz",
                tint = if (isRecordingVoice) colors.danger else accentColor,
                highlighted = isRecordingVoice,
                onClick = onToggleVoice
            )
        }
    }
}

@Composable
private fun ToolbarTextChip(
    label: String,
    bold: Boolean = false,
    italic: Boolean = false,
    onClick: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = colors.textPrimary,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun ToolbarIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = NoctuaThemeTokens.colors.textPrimary,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) tint.copy(alpha = 0.16f) else colors.surfaceElevated,
        border = BorderStroke(1.dp, if (highlighted) tint else colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (highlighted) tint else colors.textPrimary,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun ChecklistSection(
    items: List<ChecklistItem>,
    accentColor: Color,
    fontFamily: FontFamily,
    textSizeSp: Float,
    onToggleItem: (String) -> Unit,
    onEditItem: (String, String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddItem: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    NoctuaCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Lista de tareas",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                TextButton(onClick = onAddItem) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Agregar")
                }
            }

            items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = item.checked,
                        onCheckedChange = { onToggleItem(item.id) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = accentColor,
                            uncheckedColor = colors.textMuted,
                            checkmarkColor = Color.Black
                        )
                    )
                    BasicTextField(
                        value = item.text,
                        onValueChange = { onEditItem(item.id, it) },
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(
                            color = if (item.checked) colors.textMuted else colors.textPrimary,
                            fontSize = textSizeSp.sp,
                            fontFamily = fontFamily,
                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        cursorBrush = SolidColor(accentColor),
                        decorationBox = { inner ->
                            Box {
                                if (item.text.isEmpty()) {
                                    Text(
                                        text = "Tarea…",
                                        color = colors.textMuted,
                                        fontSize = textSizeSp.sp,
                                        fontFamily = fontFamily
                                    )
                                }
                                inner()
                            }
                        }
                    )
                    IconButton(onClick = { onRemoveItem(item.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Quitar elemento",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EncryptedImagesSection(
    noteId: String,
    images: List<ImageAttachment>,
    mediaStore: EncryptedMediaStore,
    onZoomImage: (String) -> Unit,
    onRemoveImage: (String) -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Imágenes cifradas (${images.size})",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(images, key = { it.id }) { img ->
                EncryptedImageThumbnail(
                    noteId = noteId,
                    image = img,
                    mediaStore = mediaStore,
                    onClick = { onZoomImage(img.id) },
                    onRemove = { onRemoveImage(img.id) }
                )
            }
        }
    }
}

@Composable
private fun EncryptedImageThumbnail(
    noteId: String,
    image: ImageAttachment,
    mediaStore: EncryptedMediaStore,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    var bitmap by remember(noteId, image.id) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(noteId, image.id) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                mediaStore.loadDecryptedImageBitmap(noteId, image.id)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(112.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = "Imagen cifrada adjunta",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Descifrando…",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(24.dp)
                .clickable(onClick = onRemove),
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.65f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Eliminar imagen",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun FullScreenEncryptedImageDialog(
    noteId: String,
    imageId: String,
    mediaStore: EncryptedMediaStore,
    flagSecureEnabled: Boolean,
    onDismiss: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    var bitmap by remember(noteId, imageId) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(noteId, imageId) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                mediaStore.loadDecryptedImageBitmap(noteId, imageId)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { window ->
                if (flagSecureEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = "Vista completa",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
            } else {
                Text(
                    text = "Cargando imagen cifrada…",
                    color = colors.textMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Cerrar vista previa",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun VoiceRecordingBanner(
    elapsedMs: Long,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val pulseTransition = rememberInfiniteTransition(label = "voice_rec_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    NoctuaCard(
        elevated = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(colors.danger)
                )
                Column {
                    Text(
                        text = "Grabando nota de voz…",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = formatDurationMmSs(elapsedMs),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = colors.danger
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textSecondary)
                ) {
                    Text("Cancelar")
                }
                NoctuaPrimaryButton(
                    text = "Guardar",
                    onClick = onSave
                )
            }
        }
    }
}

@Composable
private fun EncryptedVoiceNotesSection(
    voiceNotes: List<VoiceAttachment>,
    activeVoiceId: String?,
    accentColor: Color,
    onTogglePlay: (String) -> Unit,
    onRemoveVoice: (String) -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Notas de voz cifradas (${voiceNotes.size})",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary
        )
        voiceNotes.forEachIndexed { index, voice ->
            val isPlaying = activeVoiceId == voice.id
            NoctuaCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clickable { onTogglePlay(voice.id) },
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Detener reproducción" else "Reproducir nota de voz",
                                    tint = accentColor
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Nota de voz #${index + 1}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = formatDurationMmSs(voice.durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = colors.textMuted
                            )
                        }
                    }

                    IconButton(onClick = { onRemoveVoice(voice.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Eliminar nota de voz",
                            tint = colors.danger
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryPickerSheet(
    categories: List<NoteCategory>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    onCreateCategory: (String, NoteAccentColor) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newCategoryName by remember { mutableStateOf("") }
    var newCategoryAccent by remember { mutableStateOf(NoteAccentColor.EMERALD) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Categoría de la nota",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            // Unassign option
            CategoryOptionRow(
                label = "Sin categoría",
                dotColor = colors.textMuted,
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) }
            )

            categories.forEach { category ->
                CategoryOptionRow(
                    label = category.name,
                    dotColor = Color(category.accent.hexArgb),
                    selected = category.id == selectedCategoryId,
                    onClick = { onSelectCategory(category.id) }
                )
            }

            HorizontalDivider(color = colors.border)

            Text(
                text = "Crear categoría nueva",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )

            OutlinedTextField(
                value = newCategoryName,
                onValueChange = { newCategoryName = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Ej. Trabajo, Claves, Personal", color = colors.textMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(newCategoryAccent.hexArgb),
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoteAccentColor.entries.forEach { accent ->
                        val selected = accent == newCategoryAccent
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(accent.hexArgb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) colors.textPrimary else colors.border,
                                    shape = CircleShape
                                )
                                .clickable { newCategoryAccent = accent },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = accent.label,
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                NoctuaPrimaryButton(
                    text = "Crear",
                    enabled = newCategoryName.isNotBlank(),
                    onClick = {
                        val trimmed = newCategoryName.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreateCategory(trimmed, newCategoryAccent)
                            newCategoryName = ""
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CategoryOptionRow(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.surfaceElevated else colors.background,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Seleccionada",
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun NoteFontStyle.toComposeFontFamily(): FontFamily = when (this) {
    NoteFontStyle.SANS -> FontFamily.SansSerif
    NoteFontStyle.SERIF -> FontFamily.Serif
    NoteFontStyle.MONO -> FontFamily.Monospace
}

private fun formatDurationMmSs(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

private fun wrapOrInsertInline(
    value: TextFieldValue,
    delimiter: String,
    placeholder: String
): TextFieldValue {
    val text = value.text
    val start = value.selection.min
    val end = value.selection.max
    return if (start < end) {
        val selected = text.substring(start, end)
        val wrapped = "$delimiter$selected$delimiter"
        val updatedText = text.replaceRange(start, end, wrapped)
        TextFieldValue(
            text = updatedText,
            selection = TextRange(start + wrapped.length)
        )
    } else {
        val inserted = "$delimiter$placeholder$delimiter"
        val updatedText = text.replaceRange(start, start, inserted)
        val placeholderStart = start + delimiter.length
        TextFieldValue(
            text = updatedText,
            selection = TextRange(placeholderStart, placeholderStart + placeholder.length)
        )
    }
}

private fun insertLinePrefix(
    value: TextFieldValue,
    prefix: String,
    placeholder: String
): TextFieldValue {
    val text = value.text
    val cursor = value.selection.start.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', startIndex = (cursor - 1).coerceAtLeast(0))
        .let { if (cursor == 0 || it == -1) 0 else it + 1 }

    val lineEmpty = lineStart == text.length || text.getOrNull(lineStart) == '\n'
    return if (lineEmpty && placeholder.isNotEmpty()) {
        val inserted = "$prefix$placeholder"
        val updatedText = text.replaceRange(lineStart, lineStart, inserted)
        val selectStart = lineStart + prefix.length
        TextFieldValue(
            text = updatedText,
            selection = TextRange(selectStart, selectStart + placeholder.length)
        )
    } else if (text.startsWith(prefix, startIndex = lineStart)) {
        val updatedText = text.removeRange(lineStart, lineStart + prefix.length)
        val newCursor = (cursor - prefix.length).coerceAtLeast(lineStart)
        TextFieldValue(text = updatedText, selection = TextRange(newCursor))
    } else {
        val updatedText = text.replaceRange(lineStart, lineStart, prefix)
        TextFieldValue(text = updatedText, selection = TextRange(cursor + prefix.length))
    }
}

private fun parseFormattedNoteBody(
    raw: String,
    headingColor: Color,
    baseColor: Color
): AnnotatedString = buildAnnotatedString {
    val lines = raw.split('\n')
    lines.forEachIndexed { lineIdx, line ->
        when {
            line.startsWith("# ") -> {
                withStyle(
                    SpanStyle(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = headingColor
                    )
                ) {
                    appendInlineMarkdown(line.removePrefix("# "))
                }
            }
            line.startsWith("## ") -> {
                withStyle(
                    SpanStyle(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = headingColor
                    )
                ) {
                    appendInlineMarkdown(line.removePrefix("## "))
                }
            }
            line.startsWith("- ") -> {
                withStyle(SpanStyle(color = headingColor, fontWeight = FontWeight.Bold)) {
                    append("• ")
                }
                withStyle(SpanStyle(color = baseColor)) {
                    appendInlineMarkdown(line.removePrefix("- "))
                }
            }
            line.startsWith("• ") -> {
                withStyle(SpanStyle(color = headingColor, fontWeight = FontWeight.Bold)) {
                    append("• ")
                }
                withStyle(SpanStyle(color = baseColor)) {
                    appendInlineMarkdown(line.removePrefix("• "))
                }
            }
            else -> {
                appendInlineMarkdown(line)
            }
        }
        if (lineIdx < lines.lastIndex) {
            append('\n')
        }
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(line: String) {
    var i = 0
    while (i < line.length) {
        if (line.startsWith("**", i)) {
            val close = line.indexOf("**", i + 2)
            if (close != -1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(line.substring(i + 2, close))
                }
                i = close + 2
                continue
            }
        }
        if (line[i] == '*') {
            val close = line.indexOf('*', i + 1)
            if (close != -1) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(line.substring(i + 1, close))
                }
                i = close + 1
                continue
            }
        }
        append(line[i])
        i++
    }
}
