package com.fittrack.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.fittrack.FitTrackApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as FitTrackApplication
    val settingsManager = app.settingsManager
    val repository = app.repository
    val scope = rememberCoroutineScope()

    var bodyweightKg by remember { mutableStateOf("75") }
    var userGoal by remember { mutableStateOf("肌肥大") }
    var aiProvider by remember { mutableStateOf("gemini") }
    var aiApiKey by remember { mutableStateOf("") }
    var aiModel by remember { mutableStateOf("gemini-1.5-flash") }
    var aiBaseUrl by remember { mutableStateOf("") }
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var apiKeyVisible by remember { mutableStateOf(false) }
    var lastExportDate by remember { mutableStateOf<String?>(null) }

    // Status messages
    var exportMessage by remember { mutableStateOf<String?>(null) }
    var importMessage by remember { mutableStateOf<String?>(null) }

    // Detect provider from model name (for backward compat migration)
    fun detectProviderFromModel(model: String): String? {
        return when {
            model.contains("deepseek", ignoreCase = true) -> "deepseek"
            model.contains("qwen", ignoreCase = true) -> "qwen"
            model.contains("glm", ignoreCase = true) -> "zhipu"
            model.contains("moonshot", ignoreCase = true) -> "moonshot"
            else -> null
        }
    }

    LaunchedEffect(Unit) {
        bodyweightKg = settingsManager.bodyweightKg.first()
        userGoal = settingsManager.userGoal.first()
        aiProvider = settingsManager.aiProvider.first()
        aiApiKey = settingsManager.aiApiKey.first()
        aiModel = settingsManager.aiModel.first()
        aiBaseUrl = settingsManager.aiBaseUrl.first()

        // Backward compat: migrate "openai" to proper provider if model suggests a specific vendor
        if (aiProvider == "openai" && aiBaseUrl.isEmpty()) {
            val detected = detectProviderFromModel(aiModel)
            if (detected != null && detected != "openai") {
                aiProvider = detected
            }
        }
    }

    // Auto-fill baseUrl when provider changes
    fun baseUrlForProvider(prov: String): String {
        return when (prov) {
            "openai" -> "https://api.openai.com"
            "deepseek" -> "https://api.deepseek.com"
            "qwen" -> "https://dashscope.aliyuncs.com/compatible-mode/v1"
            "zhipu" -> "https://open.bigmodel.cn/api/paas/v4"
            "moonshot" -> "https://api.moonshot.cn/v1"
            "ollama" -> "http://localhost:11434"
            else -> ""
        }
    }

    // Get placeholder hint for model field
    fun modelPlaceholder(prov: String): String {
        return when (prov) {
            "gemini" -> "例如：gemini-3.1-pro-preview"
            "openai" -> "例如：gpt-5.5"
            "deepseek" -> "例如：deepseek-v4-pro"
            "qwen" -> "例如：qwen3.6-max-preview"
            "zhipu" -> "例如：GLM-5.1"
            "moonshot" -> "例如：kimi-k2.6"
            "ollama" -> "例如：llama3:8b"
            else -> ""
        }
    }

    val providerOptions = listOf(
        "Gemini" to "gemini",
        "ChatGPT (OpenAI)" to "openai",
        "DeepSeek" to "deepseek",
        "通义千问 (阿里)" to "qwen",
        "智谱 GLM" to "zhipu",
        "Kimi" to "moonshot",
        "Ollama (本地)" to "ollama",
        "自定义" to "custom"
    )
    var providerDropdownExpanded by remember { mutableStateOf(false) }

    // Export: SAF CreateDocument
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    repository.exportAllData(
                        bodyweightKg = bodyweightKg,
                        userGoal = userGoal,
                        aiProvider = aiProvider,
                        aiModel = aiModel
                    )
                }
                context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: throw Exception("无法创建文件")
                val today = LocalDate.now().toString()
                lastExportDate = today
                exportMessage = "导出成功"
                Toast.makeText(context, "数据已导出", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                exportMessage = "导出失败: ${e.message}"
                Toast.makeText(context, "导出失败: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Import: SAF OpenDocument
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                        ?: throw Exception("无法读取文件")
                }
                withContext(Dispatchers.IO) { repository.importAllData(json) }
                // Restore settings from backup
                try {
                    val root = org.json.JSONObject(json)
                    val settings = root.optJSONObject("settings")
                    if (settings != null) {
                        bodyweightKg = settings.optString("bodyweight_kg", bodyweightKg)
                        userGoal = settings.optString("user_goal", userGoal)
                        aiProvider = settings.optString("ai_provider", aiProvider)
                        aiModel = settings.optString("ai_model", aiModel)
                        // Save settings to DataStore
                        settingsManager.updateBodyweightKg(bodyweightKg)
                        settingsManager.updateUserGoal(userGoal)
                        settingsManager.updateAiConfig(aiProvider, aiApiKey, aiModel, aiBaseUrl)
                    }
                } catch (_: Exception) {}
                importMessage = "导入成功"
                Toast.makeText(context, "数据已导入", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                importMessage = "导入失败: ${e.message}"
                Toast.makeText(context, "导入失败: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                actions = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                settingsManager.updateBodyweightKg(bodyweightKg)
                                settingsManager.updateUserGoal(userGoal)
                                settingsManager.updateAiConfig(aiProvider, aiApiKey, aiModel, aiBaseUrl)
                                savedMessage = "已保存"
                            }
                        }
                    ) { Text("保存", color = MaterialTheme.colorScheme.primary) }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "personal_header") {
                Text(
                    text = "个人信息",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            item(key = "bodyweight") {
                OutlinedTextField(
                    value = bodyweightKg,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) bodyweightKg = v },
                    label = { Text("体重 (kg)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }

            item(key = "user_goal") {
                var goalExpanded by remember { mutableStateOf(false) }
                val goalOptions = listOf("肌肥大", "增力", "减脂")
                val density = LocalDensity.current
                var goalFieldWidth by remember { mutableStateOf(0) }
                Box {
                    OutlinedTextField(
                        value = userGoal,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("个人目标") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { goalFieldWidth = it.width }
                    )
                    // Transparent click overlay — captures taps to toggle dropdown
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { goalExpanded = !goalExpanded }
                    )
                    DropdownMenu(
                        expanded = goalExpanded,
                        onDismissRequest = { goalExpanded = false },
                        modifier = Modifier.width(with(density) { goalFieldWidth.toDp() })
                    ) {
                        goalOptions.forEach { goal ->
                            DropdownMenuItem(
                                text = { Text(goal) },
                                onClick = {
                                    userGoal = goal
                                    goalExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            item(key = "div1") { Divider() }

            item(key = "ai_header") {
                Text(
                    text = "AI 分析",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            item(key = "ai_provider") {
                val density = LocalDensity.current
                var providerFieldWidth by remember { mutableStateOf(0) }
                Box {
                    OutlinedTextField(
                        value = providerOptions.find { it.second == aiProvider }?.first ?: "Gemini",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("厂商") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { providerFieldWidth = it.width }
                    )
                    // Transparent click overlay
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { providerDropdownExpanded = !providerDropdownExpanded }
                    )
                    DropdownMenu(
                        expanded = providerDropdownExpanded,
                        onDismissRequest = { providerDropdownExpanded = false },
                        modifier = Modifier.width(with(density) { providerFieldWidth.toDp() })
                    ) {
                        providerOptions.forEach { (label, key) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    if (aiProvider != key) {
                                        aiModel = ""  // Clear model when switching providers
                                    }
                                    aiProvider = key
                                    aiBaseUrl = baseUrlForProvider(key)
                                    providerDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            item(key = "ai_api_key") {
                OutlinedTextField(
                    value = aiApiKey,
                    onValueChange = { aiApiKey = it },
                    label = { Text("API Key") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        androidx.compose.material3.TextButton(
                            onClick = { apiKeyVisible = !apiKeyVisible }
                        ) { Text(if (apiKeyVisible) "隐藏" else "显示") }
                    }
                )
            }

            item(key = "ai_model") {
                OutlinedTextField(
                    value = aiModel,
                    onValueChange = { aiModel = it },
                    label = { Text("Model") },
                    placeholder = {
                        val hint = modelPlaceholder(aiProvider)
                        if (hint.isNotEmpty()) Text(hint) else Text("请输入模型名称")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            item(key = "ai_base_url") {
                OutlinedTextField(
                    value = aiBaseUrl,
                    onValueChange = { aiBaseUrl = it },
                    label = { Text("Base URL") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = aiProvider != "gemini"
                )
            }

            item(key = "ai_test") {
                var testing by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = {
                        if (aiApiKey.isBlank()) {
                            Toast.makeText(context, "请先填写 API Key", Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        testing = true
                        scope.launch {
                            try {
                                // Save AI config before testing
                                settingsManager.updateAiConfig(aiProvider, aiApiKey, aiModel, aiBaseUrl)
                                val testProvider = com.fittrack.data.ai.AiProvider.create(aiProvider, aiApiKey, aiModel, aiBaseUrl)
                                val result = testProvider.generate("回复一个字：好")
                                result.onSuccess {
                                    Toast.makeText(context, "连接成功 ✓", Toast.LENGTH_SHORT).show()
                                }.onFailure { e ->
                                    Toast.makeText(context, "连接失败: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "错误: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                            testing = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !testing
                ) {
                    Text(if (testing) "测试中..." else "测试连接")
                }
                if (savedMessage != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = savedMessage!!,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item(key = "div2") { Divider() }

            item(key = "data_header") {
                Text(
                    text = "数据管理",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            item(key = "export_button") {
                    Button(
                        onClick = {
                            val filename = "fittrack_backup_${LocalDate.now()}_${System.nanoTime()}.json"
                            exportLauncher.launch(filename)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("导出数据")
                    }
            }

            item(key = "import_button") {
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("导入数据")
                }
            }

            item(key = "export_status") {
                val status = when {
                    lastExportDate != null -> "上次导出: $lastExportDate"
                    else -> "上次导出: 无"
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (exportMessage != null) {
                item(key = "export_msg") {
                    Text(
                        text = exportMessage!!,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (importMessage != null) {
                item(key = "import_msg") {
                    Text(
                        text = importMessage!!,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item(key = "div3") { Divider() }

            item(key = "about") {
                Text(
                    text = "版本 1.2.0",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (savedMessage != null) {
                item(key = "saved_msg") {
                    Text(
                        text = savedMessage!!,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    // Dialogs remain below...
}
