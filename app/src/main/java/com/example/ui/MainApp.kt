package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.data.*
import com.example.ui.theme.*

// Simple navigation routes
sealed class Screen {
    object Dashboard : Screen()
    object InspectionDetail : Screen()
    object ItemEditor : Screen()
    object Summary : Screen()
}

@Composable
fun MainApp(viewModel: InspectionViewModel) {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Dashboard) }
    val activeInspection by viewModel.activeInspection.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Crossfade(targetState = currentScreen, label = "ScreenTransition") { screen ->
            when (screen) {
                is Screen.Dashboard -> {
                    DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToDetail = { id ->
                            viewModel.selectInspection(id)
                            currentScreen = Screen.InspectionDetail
                        }
                    )
                }
                is Screen.InspectionDetail -> {
                    InspectionDetailScreen(
                        viewModel = viewModel,
                        onBack = { currentScreen = Screen.Dashboard },
                        onNavigateToItem = { itemId ->
                            viewModel.selectItem(itemId)
                            currentScreen = Screen.ItemEditor
                        },
                        onNavigateToSummary = {
                            currentScreen = Screen.Summary
                        }
                    )
                }
                is Screen.ItemEditor -> {
                    ItemEditorScreen(
                        viewModel = viewModel,
                        onBack = { currentScreen = Screen.InspectionDetail }
                    )
                }
                is Screen.Summary -> {
                    SummaryScreen(
                        viewModel = viewModel,
                        onBack = { currentScreen = Screen.InspectionDetail },
                        onFinalize = {
                            currentScreen = Screen.Dashboard
                        }
                    )
                }
            }
        }
    }
}

// ==========================================
// SCREEN 1: DASHBOARD / SEARCH LIST SCREEN
// ==========================================
@Composable
fun DashboardScreen(
    viewModel: InspectionViewModel,
    onNavigateToDetail: (Int) -> Unit
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filterStatus by viewModel.filterStatus.collectAsStateWithLifecycle()
    val filteredInspections by viewModel.filteredInspections.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            HeaderBar(
                title = "Vistorias de Entrega",
                actions = {
                    IconButton(onClick = {
                        Toast.makeText(context, "Atualizando vistorias...", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sincronizar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .testTag("add_inspection_fab")
                    .padding(bottom = 16.dp, end = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Criar Nova Vistoria")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Search Input Section
            PaddingValues(16.dp).let {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Buscar por endereço ou código...", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = MaterialTheme.colorScheme.outline) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpar")
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_field")
                    )
                }
            }

            // Filter Tabs Section
            val statuses = listOf("TODAS", "PENDENTES", "EM_ANDAMENTO", "CONCLUIDAS")
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(statuses) { status ->
                    val isSelected = filterStatus == status
                    val displayName = when (status) {
                        "TODAS" -> "Todas"
                        "PENDENTES" -> "Pendentes"
                        "EM_ANDAMENTO" -> "Em Andamento"
                        "CONCLUIDAS" -> "Concluídas"
                        else -> status
                    }

                    FilterTabButton(
                        text = displayName,
                        isSelected = isSelected,
                        onClick = { viewModel.setFilterStatus(status) }
                    )
                }
            }

            // Inspections List
            if (filteredInspections.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Nenhuma vistoria encontrada",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Pending list
                    val pendentes = filteredInspections.filter { it.inspection.status == "PENDENTE" || it.inspection.status == "EM_ANDAMENTO" }
                    if (pendentes.isNotEmpty()) {
                        item {
                            Text(
                                text = "Próximas Vistorias",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(pendentes, key = { it.inspection.id }) { item ->
                            InspectionCard(
                                item = item,
                                onClick = { onNavigateToDetail(item.inspection.id) },
                                onDelete = { viewModel.deleteInspection(item.inspection) }
                            )
                        }
                    }

                    // Completed list
                    val concluidas = filteredInspections.filter { it.inspection.status == "CONCLUIDO" }
                    if (concluidas.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Recentemente Concluídas",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(concluidas, key = { it.inspection.id }) { item ->
                            InspectionCard(
                                item = item,
                                onClick = { onNavigateToDetail(item.inspection.id) },
                                onDelete = { viewModel.deleteInspection(item.inspection) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Create New Inspection Dialog
    if (showCreateDialog) {
        CreateInspectionDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, apt, address, inspector, client ->
                viewModel.createInspection(title, apt, address, inspector, client)
                showCreateDialog = false
                // Auto navigates to selected details
                viewModel.activeInspection.value?.let { onNavigateToDetail(it.inspection.id) }
            }
        )
    }
}

@Composable
fun FilterTabButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(99.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        modifier = Modifier.height(36.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun InspectionCard(
    item: InspectionWithStats,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("inspection_card_${item.inspection.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Status Badge & Delete option
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Badge
                val (bgColor, textColor, label) = when (item.inspection.status) {
                    "PENDENTE" -> Triple(StatusPendingBg, StatusPendingText, "PENDENTE")
                    "EM_ANDAMENTO" -> Triple(StatusInProgressBg, StatusInProgressText, "EM ANDAMENTO")
                    else -> Triple(StatusCompletedBg, StatusCompletedText, "CONCLUÍDO")
                }

                Box(
                    modifier = Modifier
                        .background(bgColor, shape = RoundedCornerShape(99.dp))
                        .border(1.dp, textColor.copy(alpha = 0.3f), shape = RoundedCornerShape(99.dp))
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = textColor
                    )
                }

                // Delete button
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Excluir",
                        tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Body Info
            Text(
                text = item.inspection.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.inspection.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Address Row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = item.inspection.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Divider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

            Spacer(modifier = Modifier.height(12.dp))

            // Progress Section (Only show progress if there are items, or if status is not completed)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (item.inspection.status == "CONCLUIDO") Icons.Default.CheckCircle else Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (item.inspection.status == "CONCLUIDO") StatusCompletedText else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (item.inspection.status == "CONCLUIDO") "Finalizada" else item.inspection.date,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Call to action button or text
                TextButton(
                    onClick = onClick,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text(
                        text = when (item.inspection.status) {
                            "PENDENTE" -> "Iniciar"
                            "EM_ANDAMENTO" -> "Continuar"
                            else -> "Ver Relatório"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Real progress percentage
            if (item.totalItems > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progresso Geral",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${item.progressPercent}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = item.progressPercent / 100f,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                )
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Excluir Vistoria?") },
            text = { Text("Isso apagará permanentemente a vistoria de '${item.inspection.title}' e todos os seus ambientes e conformidades do banco SQLite local.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDeleteConfirm = false
                }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// ==========================================
// SCREEN 2: INSPECTION CHECKLIST SCREEN
// ==========================================
@Composable
fun InspectionDetailScreen(
    viewModel: InspectionViewModel,
    onBack: () -> Unit,
    onNavigateToItem: (Int) -> Unit,
    onNavigateToSummary: () -> Unit
) {
    val context = LocalContext.current
    val activeInspectionWrapper by viewModel.activeInspection.collectAsStateWithLifecycle()
    val activeInspectionRooms by viewModel.activeInspectionRooms.collectAsStateWithLifecycle()

    var showAddRoomDialog by remember { mutableStateOf(false) }
    var expandedRoomId by remember { mutableStateOf<Int?>(null) }

    // Dialog for adding checklist item to a room
    var showAddItemDialogForRoomId by remember { mutableStateOf<Int?>(null) }

    val activeWrapper = activeInspectionWrapper ?: return

    Scaffold(
        topBar = {
            HeaderBar(
                title = activeWrapper.inspection.title,
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToSummary) {
                        Icon(Icons.Default.Assessment, contentDescription = "Balanço Geral")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToSummary,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .padding(bottom = 16.dp, end = 8.dp)
                    .testTag("finalize_inspection_fab")
            ) {
                Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Finalizar Vistoria", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // General Info Header Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeWrapper.inspection.title,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = activeWrapper.inspection.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "PROGRESSO GERAL",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${activeWrapper.progressPercent}%",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = activeWrapper.progressPercent / 100f,
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                    }
                }
            }

            // Room Environments Accordions
            if (activeInspectionRooms.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Nenhum cômodo adicionado. Toque abaixo para começar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(activeInspectionRooms) { roomWrapper ->
                    val isExpanded = expandedRoomId == roomWrapper.room.id

                    RoomAccordionCard(
                        roomWrapper = roomWrapper,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedRoomId = if (isExpanded) null else roomWrapper.room.id
                        },
                        onNavigateToItem = onNavigateToItem,
                        onAddItemClick = { showAddItemDialogForRoomId = roomWrapper.room.id },
                        onDeleteRoom = { viewModel.deleteRoom(roomWrapper.room) }
                    )
                }
            }

            // Add New Room Button
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAddRoomDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(2.dp, StrokeColorDashed)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Adicionar Novo Cômodo",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(60.dp)) // Padding for FAB
            }
        }
    }

    // Add Room Dialog
    if (showAddRoomDialog) {
        AddRoomDialog(
            onDismiss = { showAddRoomDialog = false },
            onAddRoom = { name, icon ->
                viewModel.addRoom(activeWrapper.inspection.id, name, icon)
                showAddRoomDialog = false
            }
        )
    }

    // Add Checklist Item Dialog
    showAddItemDialogForRoomId?.let { roomId ->
        AddItemDialog(
            onDismiss = { showAddItemDialogForRoomId = null },
            onAddItem = { name ->
                viewModel.addItem(roomId, name)
                showAddItemDialogForRoomId = null
            }
        )
    }
}

val StrokeColorDashed = Color(0xFFC6C6CD)

@Composable
fun RoomAccordionCard(
    roomWrapper: RoomWithItems,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onNavigateToItem: (Int) -> Unit,
    onAddItemClick: () -> Unit,
    onDeleteRoom: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            // Header click area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    // Custom Color Circle based on icon type
                    val iconVector = when (roomWrapper.room.icon) {
                        "living" -> Icons.Default.Weekend
                        "kitchen" -> Icons.Default.Kitchen
                        "bed" -> Icons.Default.Bed
                        "bathroom" -> Icons.Default.Shower
                        "king_bed" -> Icons.Default.KingBed
                        "countertops" -> Icons.Default.Countertops
                        else -> Icons.Default.Weekend
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(99.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = roomWrapper.room.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val statusText = if (roomWrapper.pendingCount > 0) {
                            "Problemas encontrados (${roomWrapper.pendingCount})"
                        } else {
                            "${roomWrapper.verifiedCount}/${roomWrapper.totalCount} itens verificados"
                        }
                        val statusTextColor = if (roomWrapper.pendingCount > 0) {
                            MaterialTheme.colorScheme.error
                        } else if (roomWrapper.isCompleted) {
                            StatusCompletedText
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }

                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusTextColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (roomWrapper.isCompleted && roomWrapper.pendingCount == 0) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completo",
                            tint = StatusCompletedText,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    } else if (roomWrapper.pendingCount > 0) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Problemas",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Recolher" else "Expandir",
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }

            // Expanded Item List
            if (isExpanded) {
                Divider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)

                Column(modifier = Modifier.padding(16.dp)) {
                    roomWrapper.items.forEach { item ->
                        ItemChecklistRow(
                            item = item,
                            onClick = { onNavigateToItem(item.id) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Action buttons at the bottom of the room
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excluir Cômodo", style = MaterialTheme.typography.labelMedium)
                        }

                        TextButton(
                            onClick = onAddItemClick,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Adicionar Item", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Apagar Cômodo?") },
            text = { Text("Isso excluirá o cômodo '${roomWrapper.room.name}' e todos os seus itens associados do SQLite.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteRoom()
                    showDeleteConfirm = false
                }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun ItemChecklistRow(
    item: InspectionItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("item_row_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            1.dp,
            if (item.status == "FALHA") MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                // State Badge Pill
                val (bgColor, textColor, label) = when (item.status) {
                    "OK" -> Triple(StatusCompletedBg, StatusCompletedText, "OK")
                    "FALHA" -> Triple(ErrorContainerColor, ErrorColor, "Falha")
                    else -> Triple(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.outline, "Aguardando")
                }

                Box(
                    modifier = Modifier
                        .background(bgColor, shape = RoundedCornerShape(99.dp))
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = textColor
                    )
                }
            }

            // Defect details if failure is chosen
            if (item.status == "FALHA") {
                if (item.observations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Observação: ${item.observations}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }

                // Show attached thumbnail gallery
                val urls = item.imageUrls.split(";").filter { it.isNotBlank() }
                if (urls.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(urls) { url ->
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                            ) {
                                SubcomposeAsyncImage(
                                    model = url,
                                    contentDescription = "Evidência",
                                    contentScale = ContentScale.Crop,
                                    loading = { CircularProgressIndicator(modifier = Modifier.size(20.dp).align(Alignment.Center)) },
                                    error = { Icon(Icons.Default.Photo, null, tint = MaterialTheme.colorScheme.outlineVariant) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 3: ITEM DETAILS EDITOR SCREEN
// ==========================================
@Composable
fun ItemEditorScreen(
    viewModel: InspectionViewModel,
    onBack: () -> Unit
) {
    val activeItem by viewModel.activeItem.collectAsStateWithLifecycle()
    val activeRoomRooms by viewModel.activeInspectionRooms.collectAsStateWithLifecycle()
    val item = activeItem ?: return

    // Find active room name
    val roomWrapper = activeRoomRooms.find { wrapper -> wrapper.items.any { it.id == item.id } }
    val roomName = roomWrapper?.room?.name ?: "Ambiente"

    var localStatus by remember(item.status) { mutableStateOf(item.status) }
    var localObservations by remember(item.observations) { mutableStateOf(item.observations) }
    var localImageUrlsString by remember(item.imageUrls) { mutableStateOf(item.imageUrls) }

    var imageUrlInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val context = LocalContext.current

    Scaffold(
        topBar = {
            HeaderBar(
                title = "Avaliar Item",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Breadcrumbs path
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = roomName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(Icons.Default.ChevronRight, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                Text(text = item.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }

            // Head title
            Column {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Avalie a conformidade, tire fotos de evidências ou insira links de imagem do HTML diretamente no banco de dados SQLite local.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Conformity Selector Card Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // OK button
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(110.dp)
                        .clickable { localStatus = "OK" }
                        .testTag("btn_conforme"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (localStatus == "OK") StatusCompletedBg else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (localStatus == "OK") 2.dp else 1.dp,
                        color = if (localStatus == "OK") StatusCompletedText else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (localStatus == "OK") StatusCompletedText else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Conforme",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (localStatus == "OK") StatusCompletedText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Failure Button
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(110.dp)
                        .clickable { localStatus = "FALHA" }
                        .testTag("btn_nao_conforme"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (localStatus == "FALHA") ErrorContainerColor else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (localStatus == "FALHA") 2.dp else 1.dp,
                        color = if (localStatus == "FALHA") ErrorColor else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = null,
                            tint = if (localStatus == "FALHA") ErrorColor else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Não Conforme",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (localStatus == "FALHA") ErrorColor else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Observations Text Box
            Column {
                Text(
                    "Observações Técnicas",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = localObservations,
                    onValueChange = { localObservations = it },
                    placeholder = { Text("Descreva detalhes ou irregularidades encontradas...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("obs_field"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }

            // Direct Images Link addition area
            Column {
                Text(
                    "Evidências Fotográficas (Links Diretos do HTML)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Cole URLs diretas de fotos de vistorias ou use um dos nossos atalhos pré-configurados do HTML abaixo para teste imediato:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )

                // Quick presets pills
                Spacer(modifier = Modifier.height(8.dp))
                QuickLinkPresetsRow { presetUrl ->
                    val list = localImageUrlsString.split(";").filter { it.isNotBlank() }.toMutableList()
                    if (!list.contains(presetUrl)) {
                        list.add(presetUrl)
                        localImageUrlsString = list.joinToString(";")
                        Toast.makeText(context, "Atalho adicionado com sucesso!", Toast.LENGTH_SHORT).show()
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Image URL manual entry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = imageUrlInput,
                        onValueChange = { imageUrlInput = it },
                        placeholder = { Text("Cole link de imagem aqui...", style = MaterialTheme.typography.bodyMedium) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("image_url_input"),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            if (imageUrlInput.isNotBlank()) {
                                val list = localImageUrlsString.split(";").filter { it.isNotBlank() }.toMutableList()
                                list.add(imageUrlInput.trim())
                                localImageUrlsString = list.joinToString(";")
                                imageUrlInput = ""
                                focusManager.clearFocus()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(56.dp)
                    ) {
                        Text("Adicionar")
                    }
                }

                // Rendered Thumbnails list
                val urls = localImageUrlsString.split(";").filter { it.isNotBlank() }
                if (urls.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "${urls.size} de 10 fotos adicionadas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(urls) { url ->
                            Box(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            ) {
                                SubcomposeAsyncImage(
                                    model = url,
                                    contentDescription = "Visualização",
                                    contentScale = ContentScale.Crop,
                                    loading = { CircularProgressIndicator(modifier = Modifier.size(20.dp).align(Alignment.Center)) },
                                    error = { Icon(Icons.Default.Photo, null, tint = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.size(36.dp).align(Alignment.Center)) },
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Close overlay button
                                IconButton(
                                    onClick = {
                                        val list = localImageUrlsString.split(";").filter { it.isNotBlank() }.toMutableList()
                                        list.remove(url)
                                        localImageUrlsString = list.joinToString(";")
                                    },
                                    modifier = Modifier
                                        .size(24.dp)
                                        .align(Alignment.TopEnd)
                                        .background(Color.Black.copy(alpha = 0.6f), shape = RoundedCornerShape(bottomStart = 8.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remover",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save Action Bar
            Button(
                onClick = {
                    viewModel.updateItemStatus(item.id, localStatus, localObservations, localImageUrlsString)
                    Toast.makeText(context, "Alterações salvas no SQLite!", Toast.LENGTH_SHORT).show()
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("save_item_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Salvar Alterações", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
fun QuickLinkPresetsRow(
    onSelectPreset: (String) -> Unit
) {
    val presets = listOf(
        "Vaso Defeito" to "https://lh3.googleusercontent.com/aida-public/AB6AXuBowbT-ppz3h8c2Z4oTP4kEP8vTKxbgTCXriXLayE37Xxpvelf9MY72h5xx3KZW-7VcFN-XnFdfcYC6khmlw0hpsehDx1wXUt-L-hQkjxYfyh2IkB3olwvM4qMCnCq6XQmrx8AbIxke0esfq_hxdT3_9zP6GETyo60g0uy0PH-_a0oWrB16-6JS9B_QDk-uHIvnhT12BJ94rtywIFs2rbmd-pPcHd8sS4RwPFleDSIYz6SPhaAcmWnnO0k5rtN2-ldOZr9VokMoeQH9",
        "Banheiro Novo" to "https://lh3.googleusercontent.com/aida-public/AB6AXuDf4nR5jMQXGBfdjNKUlTfJfoXA-eoX0XpP0NbQCM2BRiejlaAWs-nzYuzwLaM5DeVSaUgmR9oZggcqPb80VWMDKkBEcuIHfcYryofDFXGp_YlYhKa5lYy9htKVfOYwUvt0YQwHVrOn_mCZh_egAXPOz54Y1uUrf6VTI8rSA5j5a_dRcZpQCC4gyoW77PhS1Mub5J8PI23uHwEc56pi4OAjIEYPzNWrsrZEbUTS9esQaW4AiiVfyALrDCwbvno10hZwGI5JoFchV42l",
        "Escorrimento" to "https://lh3.googleusercontent.com/aida-public/AB6AXuC9lGYvKgTLmlp3GwC0d0smrpf3v8aK5fiAaJEwZlBa6MJppoOBsI2MTYzsrUMVBcSSNn_hbzrP31vzmmTi6aAu3hsNOYhN_gC_PR1OZq2eDnO-TK2uXI2d_C2pkin1OKwXLc5s9scxuZgKYNAXgsdoVV3n6Gu71zMHdXQQBTE9MkYZT3fejU0cmyneq4w1lr_L4r7g5x2Xdnv14xtvwQCXsXwv3enGbn9MAnEMXIRhpCWOmp45Q16Zr6r28vxLVTnf7pZh3Jz___py",
        "Parede Pronta" to "https://lh3.googleusercontent.com/aida-public/AB6AXuAN8IP31_HpKWx0i5FABWlI6G446A9UMSZMUblm-_GSX5LLE-5ZECMBFG65lGKay1tF2Dj3VChiUH5xZi4xpGYg9KBCXwJ6bJz18MoVjFTCcWdQfqEj6bV1tOQDqB5ez7__tpugbJskb2x1rwSs8YaCyCUZ6A1jDAbcKRtw0poWhvoNACigbLJazXvnGzVyJiDOSlteRWQ-bY0eqdjvnKXGhhVXTnCFt-7xTt6KCatWXx3-xhB0CvQhQAy-hqd3RTwl5SNsTOEB30ff",
        "Arremate Canto" to "https://lh3.googleusercontent.com/aida-public/AB6AXuAmSXF8c58xqDNMIc6EurotMjQvPR486uDDI7z24-WrqGFS4qsdYCmIHm2hZDbMWQ1jfOJpK976kM6SaIM7-R2G24ch3gTP3X1IEbLKlnZOSCCexm5VMIsZM1vQJgxuhGkRSgNaixZctgDrxGwGhf9gWvp-aDfy7VOT_wNPVp4gQ3gj_wdF7a4dw7KRlGToMHKWOJmPC6hh3Tf0InWUCT_C5GkL1_0-aS_IAk8ld5w_3EjllXyJLcmn8DaehUFZXKboGgWOJHZYqnw2"
    )

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(presets) { preset ->
            Button(
                onClick = { onSelectPreset(preset.second) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.secondary
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(99.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Text(preset.first, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

// ==========================================
// SCREEN 4: SIGNATURE & SUMMARY SCREEN
// ==========================================
@Composable
fun SummaryScreen(
    viewModel: InspectionViewModel,
    onBack: () -> Unit,
    onFinalize: () -> Unit
) {
    val context = LocalContext.current
    val activeWrapper by viewModel.activeInspection.collectAsStateWithLifecycle()
    val activeRooms by viewModel.activeInspectionRooms.collectAsStateWithLifecycle()

    val inspectionWithStats = activeWrapper ?: return
    val inspection = inspectionWithStats.inspection

    var inspectorSig by remember { mutableStateOf<String?>(inspection.inspectorSignature) }
    var clientSig by remember { mutableStateOf<String?>(inspection.clientSignature) }

    var inspectorNameLocal by remember { mutableStateOf(inspection.inspectorName) }
    var inspectorCreaLocal by remember { mutableStateOf(inspection.inspectorCrea) }
    var clientNameLocal by remember { mutableStateOf(inspection.clientName) }
    var clientCpfLocal by remember { mutableStateOf(inspection.clientCpf) }

    var showSuccessDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            HeaderBar(
                title = "Balanço e Assinaturas",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        // Save signatures and names
                        viewModel.updateSignatures(inspectorSig, clientSig, "CONCLUIDO")
                        showSuccessDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("generate_pdf_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gerar Relatório PDF e Enviar", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Screen Header Section
            item {
                Column {
                    Text(
                        text = "Resumo da Vistoria",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Confira o balanço geral de conformidades e pendências antes de assinar e finalizar o relatório.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Bento Stats Card Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Conformidades
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    "CONFORMES",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${inspectionWithStats.conformityItems}",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = " itens",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            // Simple conformity bar
                            val ratio = if (inspectionWithStats.totalItems > 0) {
                                inspectionWithStats.conformityItems.toFloat() / inspectionWithStats.totalItems
                            } else 0f
                            LinearProgressIndicator(
                                progress = ratio,
                                color = MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                        }
                    }

                    // Pendências
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    "PENDÊNCIAS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${inspectionWithStats.pendingItems}",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = " itens",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            // Simple pending bar
                            val ratio = if (inspectionWithStats.totalItems > 0) {
                                inspectionWithStats.pendingItems.toFloat() / inspectionWithStats.totalItems
                            } else 0f
                            LinearProgressIndicator(
                                progress = ratio,
                                color = MaterialTheme.colorScheme.error,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                        }
                    }
                }
            }

            // Details list per environment card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                "Detalhes por Ambiente",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            activeRooms.forEach { roomWrapper ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(6.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = when(roomWrapper.room.icon) {
                                                    "living" -> Icons.Default.Weekend
                                                    "kitchen" -> Icons.Default.Kitchen
                                                    "bed" -> Icons.Default.Bed
                                                    "bathroom" -> Icons.Default.Shower
                                                    else -> Icons.Default.Weekend
                                                },
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                roomWrapper.room.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                "${roomWrapper.conformityCount} conformes, ${roomWrapper.pendingCount} pendências",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (roomWrapper != activeRooms.last()) {
                                    Divider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                                }
                            }
                        }
                    }
                }
            }

            // Signature Vistoriador
            item {
                SignatureBlock(
                    role = "Vistoriador",
                    defaultName = inspectorNameLocal,
                    defaultDoc = inspectorCreaLocal,
                    onNameChanged = { inspectorNameLocal = it },
                    onDocChanged = { inspectorCreaLocal = it },
                    signatureKey = inspectorSig,
                    onSignatureChanged = { inspectorSig = it }
                )
            }

            // Signature Cliente
            item {
                SignatureBlock(
                    role = "Cliente/Proprietário",
                    defaultName = clientNameLocal,
                    defaultDoc = clientCpfLocal,
                    onNameChanged = { clientNameLocal = it },
                    onDocChanged = { clientCpfLocal = it },
                    signatureKey = clientSig,
                    onSignatureChanged = { clientSig = it }
                )
            }

            // Location Context Card (HTML map imagery)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.height(96.dp)) {
                        // Static map preview from HTML URL
                        val mapUrl = "https://lh3.googleusercontent.com/aida-public/AB6AXuCofs6L8JHq2KFfvOwSyuQCve3B6igEumsAePESOfwAc1wMBdeawhjM1nFX5Fy5yTuI_0g7qs9bgelmt-e-e7c3R6Ff6rGGK9aTRwe8ndB2KaZicI7Y8xd5aufoHQZO49Rob5ytYanReI5o-_DwaGcudnIVoVVH3WR4-lZWVjSrooqMoWAiRDs1_Q240jEHOhwoZzsD0Vy7z4olXZHLlQoTGu5oV0HM_585aiZq7Y6SYIFmxuXzXZC2JVg1wMjcht4WqyNrd1X2hd6z"
                        Box(modifier = Modifier.weight(0.35f)) {
                            SubcomposeAsyncImage(
                                model = mapUrl,
                                contentDescription = "Mapa",
                                contentScale = ContentScale.Crop,
                                loading = { CircularProgressIndicator(modifier = Modifier.size(20.dp).align(Alignment.Center)) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Info text
                        Column(
                            modifier = Modifier
                                .weight(0.65f)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "LOCALIZAÇÃO GEORREFERENCIADA",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = inspection.address,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Timestamp: ${inspection.locationTimestamp}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp)) // Padding for bottom action bar
            }
        }
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onFinalize()
            },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusCompletedText, modifier = Modifier.size(48.dp)) },
            title = { Text("Relatório Concluído!") },
            text = { Text("O laudo técnico da vistoria foi compilado em PDF de alta resolução com as assinaturas digitais, as coordenadas de GPS registradas e as fotos de evidências do SQLite.\n\nEnviado por e-mail com sucesso para o proprietário.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onFinalize()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun SignatureBlock(
    role: String,
    defaultName: String,
    defaultDoc: String,
    onNameChanged: (String) -> Unit,
    onDocChanged: (String) -> Unit,
    signatureKey: String?,
    onSignatureChanged: (String?) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Create,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Assinatura: $role",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                TextButton(
                    onClick = { onSignatureChanged(null) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Limpar", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Editable Names
            OutlinedTextField(
                value = defaultName,
                onValueChange = onNameChanged,
                label = { Text("Nome Completo") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = defaultDoc,
                onValueChange = onDocChanged,
                label = { Text(if (role == "Vistoriador") "Registro Profissional (Ex: CREA)" else "CPF") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive drawing canvas signature pad
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFAFAFA))
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(8.dp))
            ) {
                val drawPoints = remember { mutableStateListOf<Offset>() }

                // Clear live pad when key is set to null
                LaunchedEffect(signatureKey) {
                    if (signatureKey == null) {
                        drawPoints.clear()
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    drawPoints.add(offset)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    drawPoints.add(change.position)
                                },
                                onDragEnd = {
                                    onSignatureChanged("signed")
                                }
                            )
                        }
                ) {
                    if (drawPoints.isNotEmpty()) {
                        val path = Path().apply {
                            moveTo(drawPoints.first().x, drawPoints.first().y)
                            for (i in 1 until drawPoints.size) {
                                lineTo(drawPoints[i].x, drawPoints[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = PrimaryColor,
                            style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    } else {
                        // Watermark instruction
                        // Draw nothing, show helper overlay Composable below
                    }
                }

                if (drawPoints.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Assine aqui usando o dedo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// SHARED GENERAL COMPONENT: HEADER BAR
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeaderBar(
    title: String,
    navigationIcon: @Composable (() -> Unit) = {},
    actions: @Composable (RowScope.() -> Unit) = {}
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.primary
            )
        },
        navigationIcon = navigationIcon,
        actions = actions,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.primary
        ),
        modifier = Modifier.border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    )
}

// ==========================================
// UTILITY DIALOGS: CREATE & EDIT TEMPLATES
// ==========================================
@Composable
fun CreateInspectionDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var inspector by remember { mutableStateOf("Carlos Alberto de Souza") }
    var client by remember { mutableStateOf("Mariana de Oliveira Santos") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Nova Planilha de Vistoria",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Empreendimento / Obra") },
                    placeholder = { Text("Ex: Residencial Aurora") },
                    modifier = Modifier.fillMaxWidth().testTag("new_title_field")
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Unidade / Apartamento") },
                    placeholder = { Text("Ex: Apt 402 - Bloco B") },
                    modifier = Modifier.fillMaxWidth().testTag("new_sub_field")
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Endereço Completo") },
                    placeholder = { Text("Ex: Av. Central, 1200") },
                    modifier = Modifier.fillMaxWidth().testTag("new_addr_field")
                )

                OutlinedTextField(
                    value = inspector,
                    onValueChange = { inspector = it },
                    label = { Text("Nome do Vistoriador") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = client,
                    onValueChange = { client = it },
                    label = { Text("Nome do Cliente / Proprietário") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onCreate(title, subtitle, address, inspector, client)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("Criar")
                    }
                }
            }
        }
    }
}

@Composable
fun AddRoomDialog(
    onDismiss: () -> Unit,
    onAddRoom: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("living") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Adicionar Cômodo",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do Cômodo") },
                    placeholder = { Text("Ex: Suíte Master, Sacada Gourmet") },
                    modifier = Modifier.fillMaxWidth().testTag("new_room_name_field")
                )

                Text(
                    "Selecione um Ícone",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Simple icon selection row
                val icons = listOf(
                    "living" to Icons.Default.Weekend,
                    "kitchen" to Icons.Default.Kitchen,
                    "bed" to Icons.Default.Bed,
                    "bathroom" to Icons.Default.Shower
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    icons.forEach { (key, vector) ->
                        val isSelected = selectedIcon == key
                        IconButton(
                            onClick = { selectedIcon = key },
                            modifier = Modifier
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                    shape = RoundedCornerShape(99.dp)
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                                    shape = RoundedCornerShape(99.dp)
                                )
                        ) {
                            Icon(
                                imageVector = vector,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onAddRoom(name, selectedIcon)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("Adicionar")
                    }
                }
            }
        }
    }
}

@Composable
fun AddItemDialog(
    onDismiss: () -> Unit,
    onAddItem: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Adicionar Item de Inspeção",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do Item") },
                    placeholder = { Text("Ex: Pintura, Revestimento, Tomadas") },
                    modifier = Modifier.fillMaxWidth().testTag("new_item_name_field")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onAddItem(name)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("Adicionar")
                    }
                }
            }
        }
    }
}
