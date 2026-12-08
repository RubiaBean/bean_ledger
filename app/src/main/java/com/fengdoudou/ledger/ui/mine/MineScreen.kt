package com.fengdoudou.ledger.ui.mine

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.CheckCircle
import com.fengdoudou.ledger.ai.AiPersonality
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.BuildConfig
import com.fengdoudou.ledger.R
import com.fengdoudou.ledger.data.AppearanceMode
import com.fengdoudou.ledger.data.LedgerSkin
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.IosSectionHeader
import com.fengdoudou.ledger.ui.theme.LineGray
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.PageBanner
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.ui.theme.swatch
import com.fengdoudou.ledger.reminder.ReminderNotifier
import com.fengdoudou.ledger.reminder.ReminderScheduler
import com.fengdoudou.ledger.util.CsvExporter
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.toYuanString
import com.fengdoudou.ledger.util.yuanToCents
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MineScreen(
    onCategories: () -> Unit,
    onTimeRules: () -> Unit,
    onAccounts: () -> Unit = {},
    viewModel: LedgerViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val home by viewModel.homeState.collectAsStateWithLifecycle()
    val theme by viewModel.themeState.collectAsStateWithLifecycle()
    val hideAmounts by viewModel.hideAmountsState.collectAsStateWithLifecycle()
    val bookkeepingDays by viewModel.bookkeepingDays.collectAsStateWithLifecycle()
    val reminder by viewModel.reminderState.collectAsStateWithLifecycle()
    val geminiKey by viewModel.geminiApiKeyState.collectAsStateWithLifecycle()
    val geminiEndpoint by viewModel.geminiEndpointState.collectAsStateWithLifecycle()
    val personality by viewModel.aiPersonalityState.collectAsStateWithLifecycle()
    val geminiModel by viewModel.geminiModelState.collectAsStateWithLifecycle()

    var showApiKeyDialog by remember { mutableStateOf(false) }
    var apiKeyText by remember { mutableStateOf("") }
    var showEndpointDialog by remember { mutableStateOf(false) }
    var endpointText by remember { mutableStateOf("") }
    var showPersonalityDialog by remember { mutableStateOf(false) }
    var showModelDialog by remember { mutableStateOf(false) }
    var customModelText by remember { mutableStateOf("") }
    var isTestingAi by remember { mutableStateOf(false) }

    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }?.let { bytes ->
                    val utf8 = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
                    if (utf8.contains("日期") || utf8.contains("金额")) {
                        utf8
                    } else {
                        runCatching { bytes.toString(charset("GBK")) }.getOrDefault(utf8)
                    }
                }
            }
            if (text.isNullOrBlank()) {
                Toast.makeText(context, "读不到这个文件", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val result = withContext(Dispatchers.IO) { viewModel.importCsv(text) }
            val parts = buildList {
                if (result.imported > 0) add("导入 ${result.imported} 条")
                if (result.skipped > 0) add("跳过 ${result.skipped} 条重复")
                if (result.failed > 0) add("${result.failed} 条无法识别")
            }
            Toast.makeText(
                context,
                parts.joinToString("，").ifBlank { "没有可导入的账单" },
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            viewModel.setReminderEnabled(true)
            ReminderScheduler.apply(context, true, reminder.hour, reminder.minute)
        } else {
            Toast.makeText(context, "需要通知权限才能提醒", Toast.LENGTH_SHORT).show()
        }
    }
    val testPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            ReminderNotifier.show(context)
            Toast.makeText(context, "已发送测试通知", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "需要通知权限才能测试", Toast.LENGTH_SHORT).show()
        }
    }
    fun sendTestReminder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            testPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ReminderNotifier.show(context)
            Toast.makeText(context, "已发送测试通知", Toast.LENGTH_SHORT).show()
        }
    }
    val systemDark = isSystemInDarkTheme()
    val followSystem = theme.appearance == AppearanceMode.FOLLOW_SYSTEM
    val nightOn = when (theme.appearance) {
        AppearanceMode.FOLLOW_SYSTEM -> systemDark
        AppearanceMode.DARK -> true
        AppearanceMode.LIGHT -> false
    }
    var showBudget by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showClearAgain by remember { mutableStateOf(false) }
    var budgetText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg),
    ) {
        PageBanner("我的")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            IosGroupedCard(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.brand_cover),
                    contentDescription = "绿豆小账本",
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Text("绿豆小账本", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "$bookkeepingDays",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("记账天数", color = MuteGray, fontSize = 12.sp)
                }
            }
        }

        IosSectionHeader("账本")
        IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
            MineRow(Icons.Outlined.Category, "分类管理", onClick = onCategories)
            IosRowDivider()
            MineRow(Icons.Outlined.AccountBalance, "账户与转账", onClick = onAccounts)
            IosRowDivider()
            MineRow(Icons.Outlined.Schedule, "按时默认分类", onClick = onTimeRules)
            IosRowDivider()
            MineRow(
                Icons.Outlined.AccountBalanceWallet,
                "月度预算",
                trailing = if (home.budgetCents > 0) home.budgetCents.toDisplayYuan() else "未设置",
            ) {
                budgetText = if (home.budgetCents > 0) {
                    val yuan = home.budgetCents / 100
                    val cents = home.budgetCents % 100
                    if (cents == 0L) yuan.toString() else "%.2f".format(home.budgetCents / 100.0)
                } else {
                    ""
                }
                showBudget = true
            }
            IosRowDivider()
            MineRow(Icons.Outlined.FileDownload, "导出账单") {
                scope.launch {
                    val records = viewModel.exportRecords()
                    if (records.isEmpty()) {
                        Toast.makeText(context, "还没有可导出的账单", Toast.LENGTH_SHORT).show()
                    } else {
                        CsvExporter.share(context, records)
                    }
                }
            }
            IosRowDivider()
            MineRow(Icons.Outlined.FileUpload, "导入账单") {
                importFile.launch(arrayOf("text/*", "text/csv", "text/comma-separated-values", "application/vnd.ms-excel"))
            }
            IosRowDivider()
            MineRow(Icons.Outlined.DeleteForever, "清除全部账单") {
                showClearConfirm = true
            }
        }

        IosSectionHeader("提醒")
        IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
            MineSwitchRow(
                icon = Icons.Outlined.Notifications,
                title = "每天记账提醒",
                checked = reminder.enabled,
                actionLabel = "测试",
                onAction = { sendTestReminder() },
                onCheckedChange = { on ->
                    if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.setReminderEnabled(on)
                        ReminderScheduler.apply(context, on, reminder.hour, reminder.minute)
                    }
                },
            )
            IosRowDivider()
            MineRow(
                Icons.Outlined.Schedule,
                "提醒时间",
                trailing = reminder.timeLabel(),
            ) {
                TimePickerDialog(context, { _, hour, minute ->
                    viewModel.setReminderTime(hour, minute)
                    if (reminder.enabled) {
                        ReminderScheduler.apply(context, true, hour, minute)
                    }
                }, reminder.hour, reminder.minute, true).show()
            }
        }

        IosSectionHeader("外观")
        IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
            MineRow(
                Icons.Outlined.Palette,
                "一键换肤",
                trailing = theme.skin.title,
            ) {
                viewModel.cycleSkin()
            }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 50.dp, end = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LedgerSkin.entries.forEach { option ->
                    SkinSwatch(
                        color = option.swatch(),
                        selected = option == theme.skin,
                        onClick = { viewModel.setSkin(option) },
                    )
                }
            }
            IosRowDivider()
            MineSwitchRow(
                icon = Icons.Outlined.BrightnessAuto,
                title = "跟随系统夜间模式",
                checked = followSystem,
                onCheckedChange = { on ->
                    if (on) {
                        viewModel.setAppearance(AppearanceMode.FOLLOW_SYSTEM)
                    } else {
                        viewModel.setAppearance(
                            if (systemDark) AppearanceMode.DARK else AppearanceMode.LIGHT,
                        )
                    }
                },
            )
            IosRowDivider()
            MineSwitchRow(
                icon = Icons.Outlined.DarkMode,
                title = "夜间模式",
                checked = nightOn,
                enabled = !followSystem,
                onCheckedChange = { on ->
                    viewModel.setAppearance(if (on) AppearanceMode.DARK else AppearanceMode.LIGHT)
                },
            )
        }

        IosSectionHeader("AI 绿豆实验室")
        IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
            MineRow(
                Icons.Outlined.Key,
                "Gemini API Key",
                trailing = if (geminiKey.isNotBlank()) "已配置 (••••${geminiKey.takeLast(4)})" else "未配置",
            ) {
                apiKeyText = geminiKey
                showApiKeyDialog = true
            }
            IosRowDivider()
            MineRow(
                Icons.Outlined.Dns,
                "API 端点 / 反代",
                trailing = if (geminiEndpoint.isNotBlank()) "自定义端点" else "官方默认",
            ) {
                endpointText = geminiEndpoint
                showEndpointDialog = true
            }
            IosRowDivider()
            MineRow(
                Icons.Outlined.Psychology,
                "AI 模型",
                trailing = geminiModel,
            ) {
                customModelText = geminiModel
                showModelDialog = true
            }
            IosRowDivider()
            MineRow(
                Icons.Outlined.Mood,
                "绿豆管家性格",
                trailing = personality.label,
            ) {
                showPersonalityDialog = true
            }
            IosRowDivider()
            MineRow(
                Icons.Outlined.AutoAwesome,
                "测试 AI 连通性",
                trailing = if (isTestingAi) "测试中..." else "点击测试",
            ) {
                if (isTestingAi) return@MineRow
                if (geminiKey.isBlank()) {
                    Toast.makeText(context, "请先设置 Gemini API Key", Toast.LENGTH_SHORT).show()
                    return@MineRow
                }
                isTestingAi = true
                scope.launch {
                    val result = viewModel.testAiConnection()
                    isTestingAi = false
                    result.fold(
                        onSuccess = { reply ->
                            Toast.makeText(context, "连接成功：$reply", Toast.LENGTH_LONG).show()
                        },
                        onFailure = { err ->
                            Toast.makeText(context, "连接失败：${err.message}", Toast.LENGTH_LONG).show()
                        }
                    )
                }
            }
        }

        IosSectionHeader("关于")
        IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
            MineRow(Icons.Outlined.Info, "版本", trailing = BuildConfig.VERSION_NAME)
        }
        Spacer(Modifier.height(80.dp))
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清除全部账单？", fontWeight = FontWeight.SemiBold) },
            text = { Text("会删除所有历史账单和照片。账户、分类和预算会保留，此操作不能撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    showClearAgain = true
                }) { Text("继续", color = ExpenseRed, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消", color = SharkGreenDark) }
            },
        )
    }
    if (showClearAgain) {
        AlertDialog(
            onDismissRequest = { showClearAgain = false },
            title = { Text("再次确认", fontWeight = FontWeight.SemiBold) },
            text = { Text("确定清空全部账单吗？清空后无法恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showClearAgain = false
                    viewModel.clearAllRecords {
                        Toast.makeText(context, "已清除全部账单", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("清除", color = ExpenseRed, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearAgain = false }) { Text("取消", color = SharkGreenDark) }
            },
        )
    }
    if (showBudget) {
        AlertDialog(
            onDismissRequest = { showBudget = false },
            title = { Text("月度预算", fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                    label = { Text("每月支出预算（元）") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IosGreen,
                        focusedLabelColor = IosGreen,
                        cursorColor = IosGreen,
                        focusedContainerColor = IosFill,
                        unfocusedContainerColor = IosFill,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val cents = budgetText.yuanToCents() ?: 0L
                    viewModel.setMonthlyBudget(cents)
                    showBudget = false
                }) { Text("保存", color = SharkGreenDark, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showBudget = false }) { Text("取消", color = SharkGreenDark) }
            },
        )
    }

    if (showApiKeyDialog) {
        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = { Text("配置 Gemini API Key", fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text("用于小票拍照识别、大白话记账与管家锐评：", fontSize = 13.sp, color = MuteGray)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it.trim() },
                        label = { Text("API Key (以 AIza 开头)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IosGreen,
                            focusedLabelColor = IosGreen,
                            cursorColor = IosGreen,
                            focusedContainerColor = IosFill,
                            unfocusedContainerColor = IosFill,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setGeminiApiKey(apiKeyText)
                    showApiKeyDialog = false
                    Toast.makeText(context, "API Key 已保存", Toast.LENGTH_SHORT).show()
                }) {
                    Text("保存", color = SharkGreenDark, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApiKeyDialog = false }) {
                    Text("取消", color = MuteGray)
                }
            },
        )
    }

    if (showEndpointDialog) {
        AlertDialog(
            onDismissRequest = { showEndpointDialog = false },
            title = { Text("API 请求端点", fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text("国内使用可配置反代地址，留空则默认直连官方端点：", fontSize = 13.sp, color = MuteGray)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = endpointText,
                        onValueChange = { endpointText = it.trim() },
                        label = { Text("留空或 https://...") },
                        singleLine = true,
                        placeholder = { Text("https://generativelanguage.googleapis.com") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IosGreen,
                            focusedLabelColor = IosGreen,
                            cursorColor = IosGreen,
                            focusedContainerColor = IosFill,
                            unfocusedContainerColor = IosFill,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setGeminiEndpoint(endpointText)
                    showEndpointDialog = false
                    Toast.makeText(context, "端点配置已保存", Toast.LENGTH_SHORT).show()
                }) {
                    Text("保存", color = SharkGreenDark, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndpointDialog = false }) {
                    Text("取消", color = MuteGray)
                }
            },
        )
    }

    if (showModelDialog) {
        AlertDialog(
            onDismissRequest = { showModelDialog = false },
            title = { Text("选择 AI 模型", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("选择或自定义用于记账与分析的 Gemini 模型：", fontSize = 13.sp, color = MuteGray)
                    com.fengdoudou.ledger.ai.GeminiClient.AVAILABLE_MODELS.forEach { modelOption ->
                        val selected = modelOption == geminiModel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) IosGreen.copy(alpha = 0.12f) else IosFill)
                                .clickable {
                                    viewModel.setGeminiModel(modelOption)
                                    showModelDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                modelOption,
                                modifier = Modifier.weight(1f),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) IosGreen else Ink,
                                fontSize = 15.sp,
                            )
                            when (modelOption) {
                                "gemini-3.6-flash" -> Text("✨ 推荐 (官方主力稳定)", fontSize = 12.sp, color = IosGreen, fontWeight = FontWeight.SemiBold)
                                "gemini-3.5-flash" -> Text("⚡ 经典成熟稳定", fontSize = 12.sp, color = MuteGray, fontWeight = FontWeight.Normal)
                                "gemini-3.8-flash" -> Text("🔥 最新尝鲜 (高峰易拥堵)", fontSize = 12.sp, color = MuteGray, fontWeight = FontWeight.Normal)
                                "gemini-3.5-flash-lite" -> Text("🚀 极速轻量", fontSize = 12.sp, color = MuteGray, fontWeight = FontWeight.Normal)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = customModelText,
                        onValueChange = { customModelText = it.trim() },
                        label = { Text("自定义其他模型") },
                        singleLine = true,
                        placeholder = { Text("例如 gemini-3.6-flash") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IosGreen,
                            focusedLabelColor = IosGreen,
                            cursorColor = IosGreen,
                            focusedContainerColor = IosFill,
                            unfocusedContainerColor = IosFill,
                        ),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (customModelText.isNotBlank()) {
                        viewModel.setGeminiModel(customModelText)
                    }
                    showModelDialog = false
                }) {
                    Text("使用自定义", color = SharkGreenDark, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showModelDialog = false }) {
                    Text("取消", color = MuteGray)
                }
            },
        )
    }

    if (showPersonalityDialog) {
        AlertDialog(
            onDismissRequest = { showPersonalityDialog = false },
            title = { Text("绿豆管家性格设定", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AiPersonality.entries.forEach { option ->
                        val selected = option == personality
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) IosGreen.copy(alpha = 0.12f) else IosFill)
                                .clickable {
                                    viewModel.setAiPersonality(option)
                                    showPersonalityDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    option.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) IosGreen else Ink,
                                    fontSize = 15.sp,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    option.description,
                                    fontSize = 12.sp,
                                    color = MuteGray,
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = IosGreen,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPersonalityDialog = false }) {
                    Text("关闭", color = SharkGreenDark)
                }
            },
        )
    }
}

@Composable
private fun MineRow(
    icon: ImageVector,
    title: String,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = IosGreen, modifier = Modifier.size(22.dp))
        Text(
            title,
            modifier = Modifier.padding(start = 12.dp).weight(1f),
            fontWeight = FontWeight.Medium,
            color = Ink,
            fontSize = 15.sp,
            maxLines = 1,
        )
        if (trailing != null) {
            Text(trailing, color = MuteGray, fontSize = 13.sp)
        }
        if (onClick != null) {
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MuteGray, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MineSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = IosGreen, modifier = Modifier.size(22.dp))
        Text(
            title,
            modifier = Modifier.padding(start = 12.dp).weight(1f),
            fontWeight = FontWeight.Medium,
            color = if (enabled) Ink else MuteGray,
            fontSize = 15.sp,
            maxLines = 1,
        )
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                color = SharkGreenDark,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CardWhite,
                checkedTrackColor = SharkGreen,
                uncheckedTrackColor = LineGray,
            ),
        )
    }
}

@Composable
private fun SkinSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Ink else LineGray,
                shape = CircleShape,
            )
            .padding(3.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
    )
}
