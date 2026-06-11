package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Task
import com.example.location.LocationUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskAppScreen(viewModel: TaskViewModel) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val currentLat by viewModel.currentLatitude.collectAsStateWithLifecycle()
    val currentLng by viewModel.currentLongitude.collectAsStateWithLifecycle()
    val isSimulatedMode by viewModel.isSimulatedMode.collectAsStateWithLifecycle()
    val taskDistanceMap by viewModel.taskDistanceMap.collectAsStateWithLifecycle()
    val activeAlert by viewModel.activeAlert.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Local UI states
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Toutes, 1 = À proximité, 2 = Complétées

    // Theme Custom Colors (Obsidian Slate & Geo Emerald Leaf)
    val obsidianDark = Color(0xFF0F172A)
    val cardBg = Color(0xFF1E293B)
    val emeraldAccent = Color(0xFF10B981)
    val emeraldLight = Color(0xFFD1FAE5)
    val sageBg = Color(0xFF065F46)
    val muteText = Color(0xFF94A3B8)
    val borderLight = Color(0xFF334155)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = obsidianDark,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = emeraldAccent,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Aera Rappels",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 22.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = obsidianDark,
                    titleContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddTaskDialog = true },
                containerColor = emeraldAccent,
                contentColor = obsidianDark,
                modifier = Modifier
                    .padding(8.dp)
                    .testTag("add_task_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Ajouter une tâche")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rappel", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Notification / Alert Banner if active
            AnimatedVisibility(
                visible = activeAlert != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                activeAlert?.let { message ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("alert_banner"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = emeraldAccent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Alerte",
                                tint = obsidianDark,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = message,
                                color = obsidianDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp
                            )
                            IconButton(onClick = { viewModel.clearAlertBanner() }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Fermer l'alerte",
                                    tint = obsidianDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // HUD HUD CARD: Location status
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Title and toggle mode
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Votre position actuelle",
                                color = muteText,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = LocationUtils.formatCoordinates(currentLat, currentLng),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                modifier = Modifier.testTag("current_coordinates")
                            )
                        }

                        // Mode selector pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(borderLight)
                                .clickable { viewModel.toggleSimulationMode(!isSimulatedMode) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isSimulatedMode) Icons.Filled.Map else Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = if (isSimulatedMode) emeraldAccent else Color.Cyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSimulatedMode) "Simulateur" else "GPS Réel",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!isSimulatedMode) {
                        Surface(
                            color = borderLight,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = Color.Cyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Le GPS écoute la position réelle de l'appareil. Activez le simulateur pour tester les rappels n'importe où !",
                                    color = muteText,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    } else {
                        // Simulation Preset selector
                        Text(
                            text = "📍 Téléportation Simulée (Paris) :",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            viewModel.presets.forEach { preset ->
                                val isSelected = LocationUtils.calculateDistance(
                                    currentLat, currentLng, preset.latitude, preset.longitude
                                ) < 10.0 // Near preset

                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.setSimulatedLocation(preset.latitude, preset.longitude)
                                    },
                                    label = {
                                        Text(preset.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when {
                                                preset.name.contains("Maison") -> Icons.Filled.Home
                                                preset.name.contains("Bureau") -> Icons.Filled.Work
                                                preset.name.contains("Supermarché") -> Icons.Filled.ShoppingCart
                                                preset.name.contains("Sport") -> Icons.Filled.FitnessCenter
                                                else -> Icons.Filled.Storefront
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = borderLight,
                                        labelColor = muteText,
                                        selectedContainerColor = emeraldAccent,
                                        selectedLabelColor = obsidianDark,
                                        selectedLeadingIconColor = obsidianDark
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Tab bar filter
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = obsidianDark,
                contentColor = emeraldAccent,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Toutes", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("À proximité", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Complétées", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                )
            }

            // Filtering based on tab selection
            val filteredTasks = when (selectedTab) {
                1 -> tasks.filter { task ->
                    val dist = taskDistanceMap[task.id] ?: Float.MAX_VALUE
                    !task.isCompleted && dist <= task.radiusMeters
                }
                2 -> tasks.filter { it.isCompleted }
                else -> tasks
            }.sortedWith(compareBy<Task> { it.isCompleted }
                .thenBy { taskDistanceMap[it.id] ?: Float.MAX_VALUE })

            // Tasks List
            if (filteredTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 40.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = when (selectedTab) {
                                1 -> Icons.Outlined.NearMeDisabled
                                2 -> Icons.Outlined.CheckCircle
                                else -> Icons.Outlined.AssignmentLate
                            },
                            contentDescription = null,
                            tint = muteText.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when (selectedTab) {
                                1 -> "Aucune tâche à proximité active."
                                2 -> "Aucune tâche complétée pour l'instant."
                                else -> "Aucun rappel géo enregistré."
                            },
                            color = muteText,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        if (selectedTab == 1 && tasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Téléportez-vous à un lieu prédéfini ou créez plus de tâches pour tester !",
                                color = muteText,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredTasks, key = { it.id }) { task ->
                        val distance = taskDistanceMap[task.id] ?: Float.MAX_VALUE
                        val isInside = distance <= task.radiusMeters

                        TaskItemCard(
                            task = task,
                            distance = distance,
                            isInside = isInside,
                            onToggleComplete = { viewModel.toggleTaskCompletion(task) },
                            onDelete = { viewModel.deleteTask(task) }
                        )
                    }
                }
            }
        }
    }

    // Modal Add Task Bottom-Sheet / Dialog
    if (showAddTaskDialog) {
        AddTaskDialog(
            presets = viewModel.presets,
            onDismiss = { showAddTaskDialog = false },
            onSave = { title, desc, locName, lat, lng, radius ->
                viewModel.addTask(title, desc, locName, lat, lng, radius)
                showAddTaskDialog = false
            }
        )
    }
}

@Composable
fun TaskItemCard(
    task: Task,
    distance: Float,
    isInside: Boolean,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val emeraldAccent = Color(0xFF10B981)
    val cardBg = Color(0xFF1E293B)
    val borderLight = Color(0xFF334155)
    val muteText = Color(0xFF94A3B8)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_${task.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isInside && !task.isCompleted) Color(0xFF0F2D24) else cardBg
        ),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isInside && !task.isCompleted) emeraldAccent else borderLight
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggleComplete() },
                colors = CheckboxDefaults.colors(
                    checkedColor = emeraldAccent,
                    uncheckedColor = muteText
                ),
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Text Info
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = task.title,
                        fontWeight = FontWeight.Bold,
                        color = if (task.isCompleted) muteText else Color.White,
                        fontSize = 15.sp,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1
                    )
                }

                if (task.description.isNotEmpty()) {
                    Text(
                        text = task.description,
                        color = muteText,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Location Subheader row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = if (isInside && !task.isCompleted) emeraldAccent else muteText,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = task.locationName,
                        color = if (isInside && !task.isCompleted) emeraldAccent else muteText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "•",
                        color = muteText,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "Rayon : ${task.radiusMeters.toInt()}m",
                        color = muteText,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Distance details indicator or alert badge
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                if (task.isCompleted) {
                    Text(
                        text = "Fait",
                        color = emeraldAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                } else {
                    val formattedDist = if (distance < 1000f) {
                        "${distance.toInt()} m"
                    } else {
                        String.format("%.1f km", distance / 1000f)
                    }

                    Surface(
                        color = if (isInside) emeraldAccent else borderLight,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = formattedDist,
                            color = if (isInside) Color.Black else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (isInside) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "A proximité !",
                            color = emeraldAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(24.dp).testTag("delete_task_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Supprimer la tâche",
                        tint = Color.Red.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskDialog(
    presets: List<LocationPreset>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Double, Double, Double) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var locName by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    var radius by remember { mutableStateOf("200") }

    val bottomSheetBg = Color(0xFF1E293B)
    val inputContainer = Color(0xFF0F172A)
    val emeraldAccent = Color(0xFF10B981)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "📍 Nouveau géotâche",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 18.sp
            )
        },
        containerColor = bottomSheetBg,
        confirmButton = {
            Button(
                onClick = {
                    val finalLat = lat.toDoubleOrNull() ?: 48.8530
                    val finalLng = lng.toDoubleOrNull() ?: 2.3499
                    val finalRadius = radius.toDoubleOrNull() ?: 200.0
                    val finalLocName = if (locName.trim().isEmpty()) "Lieu personnalisé" else locName

                    if (title.trim().isNotEmpty()) {
                        onSave(title, desc, finalLocName, finalLat, finalLng, finalRadius)
                    }
                },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = emeraldAccent,
                    contentColor = Color.Black
                ),
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text("Enregistrer", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = Color.White)
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Titre de la tâche (ex: Acheter du pain)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = emeraldAccent,
                            focusedLabelColor = emeraldAccent,
                            unfocusedLabelColor = Color.LightGray,
                            unfocusedTextColor = Color.White,
                            focusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("add_task_title")
                    )
                }

                item {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (Notes complémentaires)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = emeraldAccent,
                            focusedLabelColor = emeraldAccent,
                            unfocusedLabelColor = Color.LightGray,
                            unfocusedTextColor = Color.White,
                            focusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Text(
                        text = "S'associer à un modèle de lieu :",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF334155))
                                    .clickable {
                                        locName = preset.name.split(" ")[0] + " " + preset.name.split(" ").getOrNull(1).orEmpty()
                                        lat = preset.latitude.toString()
                                        lng = preset.longitude.toString()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset.name,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = locName,
                        onValueChange = { locName = it },
                        label = { Text("Nom du lieu (ex: Boulangerie, Maison)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = emeraldAccent,
                            focusedLabelColor = emeraldAccent,
                            unfocusedLabelColor = Color.LightGray,
                            unfocusedTextColor = Color.White,
                            focusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = lat,
                            onValueChange = { lat = it },
                            label = { Text("Latitude") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = emeraldAccent,
                                focusedLabelColor = emeraldAccent,
                                unfocusedLabelColor = Color.LightGray,
                                unfocusedTextColor = Color.White,
                                focusedTextColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lng,
                            onValueChange = { lng = it },
                            label = { Text("Longitude") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = emeraldAccent,
                                focusedLabelColor = emeraldAccent,
                                unfocusedLabelColor = Color.LightGray,
                                unfocusedTextColor = Color.White,
                                focusedTextColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = radius,
                        onValueChange = { radius = it },
                        label = { Text("Rayon d'action (en mètres)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = emeraldAccent,
                            focusedLabelColor = emeraldAccent,
                            unfocusedLabelColor = Color.LightGray,
                            unfocusedTextColor = Color.White,
                            focusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    )
}
