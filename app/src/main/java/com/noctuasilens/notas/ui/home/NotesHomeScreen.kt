package com.noctuasilens.notas.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noctuasilens.core.design.NoctuaBadge
import com.noctuasilens.core.design.NoctuaCard
import com.noctuasilens.core.design.NoctuaPrimaryButton
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import com.noctuasilens.core.design.designsystem.noctuaHardShadow
import com.noctuasilens.core.design.designsystem.noctuaPressScale
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics
import com.noctuasilens.notas.domain.model.NoteAccentColor
import com.noctuasilens.notas.domain.model.NoteCategory
import com.noctuasilens.notas.domain.model.NoteDocument
import com.noctuasilens.notas.ui.viewmodel.NotesUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesHomeScreen(
    uiState: NotesUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onCreateCategory: (String, NoteAccentColor) -> Unit,
    onRenameCategory: (String, String, NoteAccentColor) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onCreateNote: () -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePinNote: (String) -> Unit = {},
    onDeleteNote: (String) -> Unit,
    onLockNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onClearStatusMessage: () -> Unit = {}
) {
    val colors = NoctuaThemeTokens.colors
    val haptics = rememberNoctuaHaptics()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var categoryToEdit by remember { mutableStateOf<NoteCategory?>(null) }
    var notePendingDelete by remember { mutableStateOf<NoteDocument?>(null) }

    val statusMessage = uiState.statusMessage
    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onClearStatusMessage()
        }
    }

    val filteredNotes = uiState.filteredNotes
    val pinnedNotes = remember(filteredNotes) { filteredNotes.filter { it.isPinned } }
    val otherNotes = remember(filteredNotes) { filteredNotes.filterNot { it.isPinned } }
    val categoriesById = remember(uiState.categories) {
        uiState.categories.associateBy { it.id }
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
                        actionIconContentColor = colors.textPrimary
                    ),
                    title = {
                        Column {
                            Text(
                                text = "Pluma",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Bóveda cifrada · Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                    },
                    actions = {
                        if (uiState.settings.biometricLockEnabled) {
                            IconButton(onClick = onLockNow) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Bloquear bóveda ahora",
                                    tint = colors.primary
                                )
                            }
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Ajustes",
                                tint = colors.textPrimary
                            )
                        }
                    }
                )
                HorizontalDivider(
                    color = colors.subtleDivider,
                    thickness = NoctuaThemeTokens.surfaceStyle.dividerThickness
                )
            }
        },
        floatingActionButton = {
            val isManga = NoctuaThemeTokens.personality == NoctuaPersonality.MANGA
            val shapes = NoctuaThemeTokens.shapes
            val surfaceStyle = NoctuaThemeTokens.surfaceStyle
            Box(
                modifier = if (surfaceStyle.hasHardShadow) {
                    Modifier.padding(end = surfaceStyle.shadowOffsetX, bottom = surfaceStyle.shadowOffsetY)
                } else {
                    Modifier
                }
            ) {
                FloatingActionButton(
                    onClick = {
                        haptics.subtlePress()
                        onCreateNote()
                    },
                    modifier = Modifier
                        .noctuaHardShadow(
                            offsetX = surfaceStyle.shadowOffsetX,
                            offsetY = surfaceStyle.shadowOffsetY,
                            cornerRadius = shapes.surfaceRadius,
                            color = colors.hardShadow
                        )
                        .then(
                            if (isManga) {
                                Modifier.border(surfaceStyle.borderWidth, colors.border, shapes.surface)
                            } else {
                                Modifier
                            }
                        )
                        .noctuaPressScale(),
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    shape = shapes.surface
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Nueva nota"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NoctuaThemeTokens.spacing.screenHorizontal, vertical = 6.dp),
                singleLine = true,
                shape = NoctuaThemeTokens.shapes.control,
                placeholder = {
                    Text(
                        text = "Buscar en notas y checklists...",
                        color = colors.textMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.textMuted
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Limpiar búsqueda",
                                tint = colors.textMuted
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.primary
                )
            )

            CategoryChipsRow(
                categories = uiState.categories,
                selectedCategoryId = uiState.selectedCategoryId,
                onSelectCategory = onSelectCategory,
                onAddCategoryClick = { showCreateCategoryDialog = true },
                onEditCategoryClick = { categoryToEdit = it }
            )

            if (filteredNotes.isEmpty()) {
                EmptyVaultState(
                    hasAnyNotes = uiState.notes.isNotEmpty(),
                    onCreateNote = onCreateNote,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = NoctuaThemeTokens.spacing.screenHorizontal,
                        end = NoctuaThemeTokens.spacing.screenHorizontal,
                        top = 8.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pinnedNotes.isNotEmpty()) {
                        item(key = "header_pinned") {
                            NotesSectionHeader(
                                title = "Fijadas",
                                icon = Icons.Rounded.PushPin
                            )
                        }
                        items(pinnedNotes, key = { it.id }) { note ->
                            NoteSummaryCard(
                                note = note,
                                category = note.categoryId?.let { categoriesById[it] },
                                onClick = { onOpenNote(note.id) },
                                onTogglePin = { onTogglePinNote(note.id) },
                                onRequestDelete = { notePendingDelete = note }
                            )
                        }
                    }

                    if (otherNotes.isNotEmpty()) {
                        if (pinnedNotes.isNotEmpty()) {
                            item(key = "header_others") {
                                NotesSectionHeader(
                                    title = "Notas",
                                    icon = null,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                        items(otherNotes, key = { it.id }) { note ->
                            NoteSummaryCard(
                                note = note,
                                category = note.categoryId?.let { categoriesById[it] },
                                onClick = { onOpenNote(note.id) },
                                onTogglePin = { onTogglePinNote(note.id) },
                                onRequestDelete = { notePendingDelete = note }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateCategoryDialog) {
        CategoryEditorDialog(
            initialCategory = null,
            onDismiss = { showCreateCategoryDialog = false },
            onSave = { name, accent ->
                onCreateCategory(name, accent)
                showCreateCategoryDialog = false
            },
            onDelete = null
        )
    }

    categoryToEdit?.let { editing ->
        CategoryEditorDialog(
            initialCategory = editing,
            onDismiss = { categoryToEdit = null },
            onSave = { name, accent ->
                onRenameCategory(editing.id, name, accent)
                categoryToEdit = null
            },
            onDelete = {
                onDeleteCategory(editing.id)
                categoryToEdit = null
            }
        )
    }

    notePendingDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { notePendingDelete = null },
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = "Eliminar nota",
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "¿Eliminar \"${note.title.ifBlank { "Nota sin título" }}\" y todos sus adjuntos cifrados de forma permanente?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNote(note.id)
                        notePendingDelete = null
                    }
                ) {
                    Text("Eliminar", color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { notePendingDelete = null }) {
                    Text("Cancelar", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun CategoryChipsRow(
    categories: List<NoteCategory>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    onAddCategoryClick: () -> Unit,
    onEditCategoryClick: (NoteCategory) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = NoctuaThemeTokens.spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "cat_all") {
            CategoryChip(
                label = "Todas",
                selected = selectedCategoryId == null,
                accentColor = null,
                onClick = { onSelectCategory(null) },
                onLongClick = null,
                trailingEditClick = null
            )
        }
        item(key = "cat_uncategorized") {
            CategoryChip(
                label = "Sin categoría",
                selected = selectedCategoryId == NotesUiState.UNCATEGORIZED_CATEGORY_ID,
                accentColor = null,
                onClick = { onSelectCategory(NotesUiState.UNCATEGORIZED_CATEGORY_ID) },
                onLongClick = null,
                trailingEditClick = null
            )
        }
        items(categories, key = { it.id }) { category ->
            val isSelected = selectedCategoryId == category.id
            CategoryChip(
                label = category.name,
                selected = isSelected,
                accentColor = Color(category.accent.hexArgb),
                onClick = { onSelectCategory(category.id) },
                onLongClick = { onEditCategoryClick(category) },
                trailingEditClick = if (isSelected) {
                    { onEditCategoryClick(category) }
                } else {
                    null
                }
            )
        }
        item(key = "cat_add") {
            val colors = NoctuaThemeTokens.colors
            Surface(
                modifier = Modifier
                    .height(40.dp)
                    .noctuaPressScale(pressedScale = 0.96f)
                    .clip(NoctuaThemeTokens.shapes.control)
                    .clickable(onClick = onAddCategoryClick),
                shape = NoctuaThemeTokens.shapes.control,
                color = colors.surfaceElevated,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Categoría",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    accentColor: Color?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    trailingEditClick: (() -> Unit)?
) {
    val colors = NoctuaThemeTokens.colors
    val containerColor = if (selected) {
        (accentColor ?: colors.primary).copy(alpha = 0.18f)
    } else {
        colors.surface
    }
    val borderColor = if (selected) {
        accentColor ?: colors.primary
    } else {
        colors.border
    }

    Surface(
        modifier = Modifier
            .height(40.dp)
            .noctuaPressScale(pressedScale = 0.96f)
            .clip(NoctuaThemeTokens.shapes.control)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = NoctuaThemeTokens.shapes.control,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (accentColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingEditClick != null) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Editar categoría $label",
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = trailingEditClick)
                )
            }
        }
    }
}

@Composable
private fun NotesSectionHeader(
    title: String,
    icon: ImageVector?,
    modifier: Modifier = Modifier
) {
    val colors = NoctuaThemeTokens.colors
    Row(
        modifier = modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteSummaryCard(
    note: NoteDocument,
    category: NoteCategory?,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val accentColor = Color(note.accent.hexArgb)
    val formatter = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }
    var menuExpanded by remember { mutableStateOf(false) }

    NoctuaCard(
        modifier = Modifier
            .fillMaxWidth()
            .noctuaPressScale(pressedScale = 0.985f)
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = note.title.ifBlank { "Nota sin título" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (note.title.isBlank()) colors.textMuted else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Nota fijada",
                            tint = colors.primary,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(16.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Opciones de nota",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(colors.surfaceElevated)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (note.isPinned) "Desfijar" else "Fijar arriba",
                                        color = colors.textPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = colors.primary
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Eliminar",
                                        color = colors.danger
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = colors.danger
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onRequestDelete()
                                }
                            )
                        }
                    }
                }

                val previewText = remember(note.body, note.checklist) {
                    when {
                        note.body.isNotBlank() -> note.body.trim()
                        note.checklist.isNotEmpty() -> note.checklist.take(2).joinToString(" · ") {
                            val mark = if (it.checked) "☑" else "☐"
                            "$mark ${it.text}"
                        }
                        else -> ""
                    }
                }

                if (previewText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (category != null) {
                        NoctuaBadge(
                            text = category.name,
                            modifier = Modifier.align(Alignment.CenterVertically),
                            accentColor = Color(category.accent.hexArgb)
                        )
                    }

                    if (note.checklist.isNotEmpty()) {
                        val done = note.checklist.count { it.checked }
                        AttachmentMetaChip(
                            icon = Icons.Rounded.CheckBox,
                            label = "$done/${note.checklist.size}",
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }

                    if (note.images.isNotEmpty()) {
                        AttachmentMetaChip(
                            icon = Icons.Rounded.Image,
                            label = "${note.images.size}",
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }

                    if (note.voiceNotes.isNotEmpty()) {
                        AttachmentMetaChip(
                            icon = Icons.Rounded.Mic,
                            label = "${note.voiceNotes.size}",
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }

                    Text(
                        text = formatter.format(Date(note.updatedAtMs)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}

@Composable
private fun AttachmentMetaChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = NoctuaThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = NoctuaThemeTokens.shapes.micro,
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun EmptyVaultState(
    hasAnyNotes: Boolean,
    onCreateNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NoctuaThemeTokens.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(72.dp),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.NoteAdd,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (hasAnyNotes) "Sin coincidencias" else "Tu bóveda está vacía",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasAnyNotes) {
                "Prueba otra búsqueda o cambia el filtro de categoría."
            } else {
                "Crea tu primera nota cifrada con AES-256-GCM directamente en tu dispositivo."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        if (!hasAnyNotes) {
            Spacer(modifier = Modifier.height(20.dp))
            NoctuaPrimaryButton(
                text = "Crear primera nota",
                onClick = onCreateNote
            )
        }
    }
}

@Composable
private fun CategoryEditorDialog(
    initialCategory: NoteCategory?,
    onDismiss: () -> Unit,
    onSave: (String, NoteAccentColor) -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = NoctuaThemeTokens.colors
    var name by remember(initialCategory) { mutableStateOf(initialCategory?.name.orEmpty()) }
    var selectedAccent by remember(initialCategory) {
        mutableStateOf(initialCategory?.accent ?: NoteAccentColor.EMERALD)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = {
            Text(
                text = if (initialCategory == null) "Nueva categoría" else "Editar categoría",
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 32) name = it },
                    singleLine = true,
                    label = { Text("Nombre") },
                    placeholder = { Text("Ej. Trabajo, Finanzas, Ideas") },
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

                Text(
                    text = "Color de acento",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NoteAccentColor.entries.forEach { accent ->
                        val isSelected = selectedAccent == accent
                        val dotColor = Color(accent.hexArgb)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) colors.textPrimary else colors.border,
                                    shape = CircleShape
                                )
                                .clickable { selectedAccent = accent },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = accent.label,
                                    tint = Color(0xFF041510),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Eliminar", color = colors.danger)
                    }
                }
                TextButton(
                    onClick = { onSave(name, selectedAccent) },
                    enabled = name.trim().isNotEmpty()
                ) {
                    Text(
                        text = "Guardar",
                        color = if (name.trim().isNotEmpty()) colors.primary else colors.textMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = colors.textSecondary)
            }
        }
    )
}
