package com.fittrack.ui.screens.train

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fittrack.data.repository.TrainingRepository
import com.fittrack.domain.model.Exercise
import com.fittrack.domain.model.PlanExercise
import com.fittrack.domain.model.PlanTemplate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ManagePlansDialog(
    repository: TrainingRepository,
    onDismiss: () -> Unit
) {
    val templates by repository.observeTemplates().collectAsState(initial = emptyList())
    val exercises by repository.getExercises().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var newTemplateName by remember { mutableStateOf("") }
    var expandedTemplateId by remember { mutableStateOf<Int?>(null) }
    var editingTemplate by remember { mutableStateOf<PlanTemplate?>(null) }
    var editingName by remember { mutableStateOf("") }
    var deletingTemplate by remember { mutableStateOf<PlanTemplate?>(null) }

    var showAddExerciseFor by remember { mutableStateOf<Int?>(null) }
    var editingPlanExercise by remember { mutableStateOf<PlanExercise?>(null) }
    var deletingPlanExercise by remember { mutableStateOf<PlanExercise?>(null) }

    // Draft mode: templates created locally, committed on ✓
    var pendingTemplateNames = remember { mutableStateListOf<String>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("管理计划", style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "关闭")
                        }
                    },
                    actions = {
                        if (pendingTemplateNames.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        val names = pendingTemplateNames.toList()
                                        for (name in names) {
                                            repository.createTemplate(name)
                                        }
                                        pendingTemplateNames.clear()
                                    }
                                },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("保存(${pendingTemplateNames.size})", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                    }
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "add_template") {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "新建计划",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = newTemplateName,
                                onValueChange = { newTemplateName = it },
                                label = { Text("计划名称") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    if (newTemplateName.isNotBlank()) {
                                        pendingTemplateNames.add(newTemplateName)
                                        newTemplateName = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("创建")
                            }
                        }
                    }
                }

                // Show pending (unsaved) templates
                items(pendingTemplateNames.size, key = { "pending_${pendingTemplateNames[it]}" }) { index ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pendingTemplateNames[index],
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "待保存",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            TextButton(onClick = {
                                pendingTemplateNames.removeAt(index)
                            }) {
                                Text("移除", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                items(templates, key = { it.id }) { template ->
                    val isExpanded = expandedTemplateId == template.id

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { expandedTemplateId = if (isExpanded) null else template.id },
                                onLongClick = { deletingTemplate = template }
                            )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = template.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(onClick = {
                                        editingTemplate = template
                                        editingName = template.name
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "编辑名称", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = {
                                        expandedTemplateId = if (isExpanded) null else template.id
                                    }) {
                                        Icon(
                                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "展开"
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "${template.exercises.size}个动作",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (isExpanded) {
                                Spacer(modifier = Modifier.height(12.dp))

                                template.exercises.forEach { exercise ->
                                    PlanExerciseRow(
                                        exercise = exercise,
                                        onEdit = { editingPlanExercise = exercise },
                                        onDelete = { deletingPlanExercise = exercise }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                TextButton(
                                    onClick = { showAddExerciseFor = template.id }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                                    Text("添加动作")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingTemplate?.let { template ->
        AlertDialog(
            onDismissRequest = { editingTemplate = null },
            title = { Text("编辑计划名称") },
            text = {
                OutlinedTextField(
                    value = editingName,
                    onValueChange = { editingName = it },
                    label = { Text("计划名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (editingName.isNotBlank()) {
                        scope.launch { repository.renameTemplate(template.id, editingName) }
                    }
                    editingTemplate = null
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTemplate = null }) { Text("取消") }
            }
        )
    }

    deletingTemplate?.let { template ->
        AlertDialog(
            onDismissRequest = { deletingTemplate = null },
            title = { Text("确认删除", fontWeight = FontWeight.Bold) },
            text = { Text("确定要删除「${template.name}」这个计划吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch { repository.deleteTemplate(template.id) }
                        deletingTemplate = null
                        expandedTemplateId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deletingTemplate = null }) { Text("取消") }
            }
        )
    }

    showAddExerciseFor?.let { templateId ->
        AddExerciseToTemplateDialog(
            exercises = exercises,
            onDismiss = { showAddExerciseFor = null },
            onAdd = { name, exerciseId, sets, reps, weight ->
                val orderIndex = templates.find { it.id == templateId }?.exercises?.size ?: 0
                val exercise = exercises.find { it.name == name }
                scope.launch {
                    repository.addExerciseToTemplate(
                        templateId,
                        PlanExercise(
                            template_id = templateId,
                            exercise_id = exerciseId,
                            order_index = orderIndex,
                            target_sets = sets.takeIf { it > 0 },
                            target_reps = reps.ifEmpty { null },
                            target_weight = weight.ifEmpty { null },
                            exercise_name = name,
                            muscle_group = exercise?.muscle_group ?: "",
                            default_sets = exercise?.default_sets ?: 3,
                            default_reps = exercise?.default_reps ?: "8",
                            default_rest_seconds = exercise?.default_rest_seconds ?: 60,
                            is_warmup = exercise?.is_warmup ?: false,
                            is_per_side = exercise?.is_per_side ?: false
                        )
                    )
                }
                showAddExerciseFor = null
            }
        )
    }

    editingPlanExercise?.let { exercise ->
        EditPlanExerciseDialog(
            exercise = exercise,
            onDismiss = { editingPlanExercise = null },
            onSave = { updated ->
                scope.launch { repository.updatePlanExercise(updated) }
                editingPlanExercise = null
            }
        )
    }

    deletingPlanExercise?.let { exercise ->
        AlertDialog(
            onDismissRequest = { deletingPlanExercise = null },
            title = { Text("确认删除", fontWeight = FontWeight.Bold) },
            text = { Text("确定要删除「${exercise.exercise_name.replace("（热身）", "").replace("（正式）", "")}」吗？") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch { repository.deletePlanExercise(exercise.id) }
                        deletingPlanExercise = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { deletingPlanExercise = null }) { Text("取消") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlanExerciseRow(
    exercise: PlanExercise,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onEdit,
                onLongClick = onDelete
            ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.exercise_name.replace("（热身）", "").replace("（正式）", ""),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${exercise.target_sets ?: exercise.default_sets}组 × ${exercise.target_reps ?: exercise.default_reps}" +
                        if (exercise.target_weight != null) "  ${exercise.target_weight}kg" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "编辑", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(0.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExerciseToTemplateDialog(
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onAdd: (name: String, exerciseId: Int, sets: Int, reps: String, weight: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedExercise by remember { mutableStateOf<Exercise?>(null) }
    var sets by remember { mutableStateOf("3") }
    var reps by remember { mutableStateOf("8") }
    var weight by remember { mutableStateOf("") }

    val filteredExercises = remember(searchQuery, exercises) {
        if (searchQuery.isBlank()) {
            exercises.take(30) // default: show first 30
        } else {
            val q = searchQuery.lowercase()
            exercises.filter {
                it.name.lowercase().contains(q) ||
                it.muscle_group.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加动作", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Search field
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { v ->
                                searchQuery = v
                                selectedExercise = null
                            },
                            label = { Text("搜索动作") },
                            placeholder = { Text("搜索动作名或肌群") },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = ""; selectedExercise = null }) {
                                        Icon(Icons.Default.Close, contentDescription = "清除")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Filtered results
                        if (selectedExercise == null && (searchQuery.isNotEmpty() || exercises.size > 0)) {
                            androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(filteredExercises.size, key = { filteredExercises[it].id }) { index ->
                                    val ex = filteredExercises[index]
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedExercise = ex
                                                searchQuery = ex.name
                                                sets = ex.default_sets.toString()
                                                reps = ex.default_reps
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (searchQuery.isNotEmpty())
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ) {
                                        Text(
                                            text = "${ex.name}  (${ex.muscle_group})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                    if (index < filteredExercises.size - 1) {
                                        Divider(modifier = Modifier.padding(horizontal = 8.dp), thickness = 0.5.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Selection indicator
                if (selectedExercise != null) {
                    Text(
                        text = "已选: ${selectedExercise!!.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Target inputs
                val isCardio = selectedExercise?.muscle_group == "cardio"
                if (isCardio) {
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) reps = v },
                        label = { Text("目标时间 (分钟)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = sets,
                        onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) sets = v },
                        label = { Text("目标组数") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) reps = v },
                        label = { Text("目标次数") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) weight = v },
                        label = { Text("目标重量 (kg, 可选)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ex = selectedExercise ?: return@Button
                    val isCardio = ex.muscle_group == "cardio"
                    val setsInt = if (isCardio) 1 else (sets.toIntOrNull() ?: 3)
                    val repsVal = reps.ifEmpty { if (isCardio) "30" else "8" }
                    val weightVal = if (isCardio) "" else weight.ifEmpty { "" }
                    onAdd(ex.name, ex.id, setsInt, repsVal, weightVal)
                }
            ) { Text("添加") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPlanExerciseDialog(
    exercise: PlanExercise,
    onDismiss: () -> Unit,
    onSave: (PlanExercise) -> Unit
) {
    var targetSets by remember { mutableStateOf((exercise.target_sets ?: exercise.default_sets).toString()) }
    var targetReps by remember { mutableStateOf(exercise.target_reps ?: exercise.default_reps) }
    var targetWeight by remember { mutableStateOf(exercise.target_weight ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑动作", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "动作: ${exercise.exercise_name.replace("（热身）", "").replace("（正式）", "")}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                OutlinedTextField(
                    value = targetSets,
                    onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) targetSets = v },
                    label = { Text("目标组数") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetReps,
                    onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) targetReps = v },
                    label = { Text("目标次数") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetWeight,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) targetWeight = v },
                    label = { Text("目标重量 (kg, 可选)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        exercise.copy(
                            target_sets = targetSets.toIntOrNull(),
                            target_reps = targetReps.ifEmpty { null },
                            target_weight = targetWeight.ifEmpty { null }
                        )
                    )
                }
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
