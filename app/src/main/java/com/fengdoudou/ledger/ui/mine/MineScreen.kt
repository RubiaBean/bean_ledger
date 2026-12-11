package com.fengdoudou.ledger.ui.mine

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.BuildConfig
import com.fengdoudou.ledger.R
import com.fengdoudou.ledger.ai.AiPersonality
import com.fengdoudou.ledger.ai.GeminiClient
import com.fengdoudou.ledger.data.AppearanceMode
import com.fengdoudou.ledger.data.LedgerSkin
import com.fengdoudou.ledger.reminder.ReminderGate
import com.fengdoudou.ledger.reminder.ReminderNotifier
import com.fengdoudou.ledger.reminder.ReminderScheduler
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosConfirmDialog
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosFilledTextField
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGreenSoft
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.IosSectionHeader
import com.fengdoudou.ledger.ui.theme.IosTimePickerDialog
import com.fengdoudou.ledger.ui.theme.LineGray
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.PageBanner
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.ui.theme.swatch
import com.fengdoudou.ledger.util.CsvExporter
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.yuanToCents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MineScreen(
    onCategories: () -> Unit,
    onTimeRules: () -> Unit,
    onAccounts: () -> Unit = {},
    onRecurring: () -> Unit = {},
    viewModel: LedgerViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val home by viewModel.homeState.collectAsStateWithLifecycle()
    val theme by viewModel.themeState.collectAsStateWithLifecycle()
    val bookkeepingDays by viewModel.bookkeepingDays.collectAsStateWithLifecycle()
    val totalRecordCount by viewModel.totalRecordCount.collectAsStateWithLifecycle()
    val reminder by viewModel.reminderState.collectAsStateWithLifecycle()
    val geminiKey by viewModel.geminiApiKeyState.collectAsStateWithLifecycle()
    val geminiEndpoint by viewModel.geminiEndpointState.collectAsStateWithLifecycle()
    val personality by viewModel.aiPersonalityState.collectAsStateWithLifecycle()
    val geminiModel by viewModel.geminiModelState.collectAsStateWithLifecycle()

    var permStatus by remember { mutableStateOf(ReminderGate.status(context)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permStatus = ReminderGate.status(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showApiKeyDialog by remember { mutableStateOf(false) }
    var apiKeyText by remember { mutableStateOf("") }
    var showEndpointDialog by remember { mutableStateOf(false) }
    var endpointText by remember { mutableStateOf("") }
    var showPersonalityDialog by remember { mutableStateOf(false) }
    var showModelDialog by remember { mutableStateOf(false) }
    var customModelText by remember { mutableStateOf("") }
    var isTestingAi by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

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
        permStatus = ReminderGate.status(context)
        if (granted) {
            viewModel.setReminderEnabled(true)
            ReminderScheduler.apply(context, true, reminder.hour, reminder.minute)
        } else {
            Toast.makeText(context, "未授予通知权限，可在下方点「通知权限」去设置开启", Toast.LENGTH_SHORT).show()
        }
    }
    val testPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permStatus = ReminderGate.status(context)
        if (granted) {
            ReminderNotifier.show(context)
            Toast.makeText(context, "已发送测试通知", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "需要通知权限才能测试，请先在设置中允许通知", Toast.LENGTH_SHORT).show()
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
                            .size(60.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        Text("绿豆小账本", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text("本地记账 · 纯净私密", fontSize = 12.sp, color = MuteGray, modifier = Modifier.padding(top = 2.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        StatBadge("$bookkeepingDays", "记账天数")
                        StatBadge("$totalRecordCount", "累计笔数")
                    }
                }
            }

            IosSectionHeader("账本")
            IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
                MineRow(Icons.Outlined.Category, "分类管理", onClick = onCategories)
                IosRowDivider(startInset = 50.dp)
                MineRow(Icons.Outlined.AccountBalance, "账户与转账", onClick = onAccounts)
                IosRowDivider(startInset = 50.dp)
                MineRow(Icons.Outlined.Repeat, "周期记账", onClick = onRecurring)
                IosRowDivider(startInset = 50.dp)
                MineRow(Icons.Outlined.Schedule, "按时默认分类", onClick = onTimeRules)
                IosRowDivider(startInset = 50.dp)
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
                IosRowDivider(startInset = 50.dp)
                MineRow(Icons.Outlined.FileDownload, "导出账单") {
                    scope.launch {
                        val records = withContext(Dispatchers.IO) { viewModel.exportRecords() }
                        if (records.isEmpty()) {
                            Toast.makeText(context, "还没有可导出的账单", Toast.LENGTH_SHORT).show()
                        } else {
                            val file = CsvExporter.writeExportFile(context, records)
                            CsvExporter.share(context, file)
                        }
                    }
                }
                IosRowDivider(startInset = 50.dp)
                MineRow(Icons.Outlined.FileUpload, "导入账单") {
                    importFile.launch(arrayOf("text/*", "text/csv", "text/comma-separated-values", "application/vnd.ms-excel"))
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
                        if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && permStatus.missingNotification) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setReminderEnabled(on)
                            ReminderScheduler.apply(context, on, reminder.hour, reminder.minute)
                        }
                    },
                )
                IosRowDivider(startInset = 50.dp)
                MineRow(
                    Icons.Outlined.Schedule,
                    "提醒时间",
                    trailing = reminder.timeLabel(),
                ) {
                    showTimePicker = true
                }
                if (permStatus.missingNotification) {
                    IosRowDivider(startInset = 50.dp)
                    MineRow(
                        Icons.Outlined.NotificationsOff,
                        "通知权限",
                        trailing = "去开启",
                    ) {
                        ReminderGate.openNotificationSettings(context)
                    }
                }
                if (reminder.enabled && permStatus.missingExactAlarm) {
                    IosRowDivider(startInset = 50.dp)
                    MineRow(
                        Icons.Outlined.Alarm,
                        "闹钟和提醒权限",
                        trailing = "去开启",
                    ) {
                        ReminderGate.openExactAlarmSettings(context)
                    }
                }
                if (reminder.enabled && permStatus.showXiaomiBackgroundTip) {
                    IosRowDivider(startInset = 50.dp)
                    MineRow(
                        Icons.Outlined.BatterySaver,
                        "澎湃后台运行建议",
                        subtitle = "开启自启动并将省电策略设为无限制，提醒更准时",
                        trailing = "去开启",
                    ) {
                        ReminderGate.openXiaomiBackgroundSettings(context)
                    }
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
                        .padding(start = 50.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    LedgerSkin.entries.forEach { option ->
                        SkinSwatch(
                            title = option.title,
                            color = option.swatch(),
                            selected = option == theme.skin,
                            onClick = { viewModel.setSkin(option) },
                        )
                    }
                }
                IosRowDivider(startInset = 50.dp)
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
                IosRowDivider(startInset = 50.dp)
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
                IosRowDivider(startInset = 50.dp)
                MineRow(
                    Icons.Outlined.Dns,
                    "API 端点 / 反代",
                    trailing = if (geminiEndpoint.isNotBlank()) "自定义端点" else "官方默认",
                ) {
                    endpointText = geminiEndpoint
                    showEndpointDialog = true
                }
                IosRowDivider(startInset = 50.dp)
                MineRow(
                    Icons.Outlined.Psychology,
                    "AI 模型",
                    trailing = geminiModel,
                ) {
                    customModelText = geminiModel
                    showModelDialog = true
                }
                IosRowDivider(startInset = 50.dp)
                MineRow(
                    Icons.Outlined.Mood,
                    "绿豆管家性格",
                    trailing = personality.label,
                ) {
                    showPersonalityDialog = true
                }
                IosRowDivider(startInset = 50.dp)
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
                            },
                        )
                    }
                }
            }

            IosSectionHeader("关于")
            IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
                MineRow(Icons.Outlined.Info, "版本", trailing = BuildConfig.VERSION_NAME)
            }

            IosGroupedCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp)) {
                MineRow(
                    icon = Icons.Outlined.DeleteForever,
                    title = "清除全部账单",
                    iconTint = ExpenseRed,
                    titleColor = ExpenseRed,
                    showChevron = false,
                ) {
                    showClearConfirm = true
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showTimePicker) {
        IosTimePickerDialog(
            initialHour = reminder.hour,
            initialMinute = reminder.minute,
            title = "提醒时间",
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                viewModel.setReminderTime(hour, minute)
                if (reminder.enabled) {
                    ReminderScheduler.apply(context, true, hour, minute)
                }
                showTimePicker = false
            },
        )
    }

    if (showClearConfirm) {
        IosConfirmDialog(
            title = "清除全部账单？",
            message = "会删除所有历史账单和照片。账户、分类、周期规则和预算会保留，此操作不能撤销。",
            confirmLabel = "继续",
            destructive = true,
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                showClearConfirm = false
                showClearAgain = true
            },
        )
    }
    if (showClearAgain) {
        IosConfirmDialog(
            title = "再次确认",
            message = "确定清空全部账单吗？清空后无法恢复。",
            confirmLabel = "清除",
            destructive = true,
            onDismiss = { showClearAgain = false },
            onConfirm = {
                showClearAgain = false
                viewModel.clearAllRecords {
                    Toast.makeText(context, "已清除全部账单", Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
    if (showBudget) {
        IosConfirmDialog(
            title = "月度预算",
            confirmLabel = "保存",
            onDismiss = { showBudget = false },
            onConfirm = {
                val cents = budgetText.yuanToCents() ?: 0L
                viewModel.setMonthlyBudget(cents)
                showBudget = false
            },
            content = {
                IosFilledTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                    placeholder = "每月支出预算（元），留空不设",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            },
        )
    }

    if (showApiKeyDialog) {
        IosConfirmDialog(
            title = "配置 Gemini API Key",
            confirmLabel = "保存",
            onDismiss = { showApiKeyDialog = false },
            onConfirm = {
                viewModel.setGeminiApiKey(apiKeyText)
                showApiKeyDialog = false
                Toast.makeText(context, "API Key 已保存", Toast.LENGTH_SHORT).show()
            },
            content = {
                Column {
                    Text("用于小票拍照识别、大白话记账与管家锐评：", fontSize = 13.sp, color = MuteGray)
                    Spacer(Modifier.height(10.dp))
                    IosFilledTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it.trim() },
                        placeholder = "输入以 AIza 开头的 Key",
                    )
                }
            },
        )
    }

    if (showEndpointDialog) {
        IosConfirmDialog(
            title = "API 请求端点",
            confirmLabel = "保存",
            onDismiss = { showEndpointDialog = false },
            onConfirm = {
                viewModel.setGeminiEndpoint(endpointText)
                showEndpointDialog = false
                Toast.makeText(context, "端点配置已保存", Toast.LENGTH_SHORT).show()
            },
            content = {
                Column {
                    Text("国内使用可配置反代地址，留空则默认直连官方端点：", fontSize = 13.sp, color = MuteGray)
                    Spacer(Modifier.height(10.dp))
                    IosFilledTextField(
                        value = endpointText,
                        onValueChange = { endpointText = it.trim() },
                        placeholder = "https://generativelanguage.googleapis.com",
                    )
                }
            },
        )
    }

    if (showModelDialog) {
        AlertDialog(
            onDismissRequest = { showModelDialog = false },
            containerColor = CardWhite,
            title = { Text("选择 AI 模型", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("选择或自定义用于记账与分析的 Gemini 模型：", fontSize = 13.sp, color = MuteGray)
                    GeminiClient.AVAILABLE_MODELS.forEach { modelOption ->
                        val selected = modelOption == geminiModel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) IosGreenSoft else IosFill)
                                .clickable {
                                    viewModel.setGeminiModel(modelOption)
                                    showModelDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                modelOption,
                                modifier = Modifier.weight(1f),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) SharkGreenDark else Ink,
                                fontSize = 14.sp,
                            )
                            when (modelOption) {
                                "gemini-3.6-flash" -> Text("推荐", fontSize = 12.sp, color = SharkGreenDark, fontWeight = FontWeight.SemiBold)
                                "gemini-3.5-flash" -> Text("稳定", fontSize = 12.sp, color = MuteGray)
                                "gemini-3.8-flash" -> Text("尝鲜", fontSize = 12.sp, color = MuteGray)
                                "gemini-3.5-flash-lite" -> Text("轻量", fontSize = 12.sp, color = MuteGray)
                            }
                        }
                    }
                    IosFilledTextField(
                        value = customModelText,
                        onValueChange = { customModelText = it.trim() },
                        placeholder = "自定义模型名称（如 gemini-3.6-flash）",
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
                    Text("取消", color = SharkGreenDark)
                }
            },
        )
    }

    if (showPersonalityDialog) {
        AlertDialog(
            onDismissRequest = { showPersonalityDialog = false },
            containerColor = CardWhite,
            title = { Text("绿豆管家性格设定", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AiPersonality.entries.forEach { option ->
                        val selected = option == personality
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) IosGreenSoft else IosFill)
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
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) SharkGreenDark else Ink,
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
                    Text("关闭", color = SharkGreenDark, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}

@Composable
private fun StatBadge(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Spacer(Modifier.height(2.dp))
        Text(label, color = MuteGray, fontSize = 12.sp)
    }
}

@Composable
private fun MineRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: String? = null,
    iconTint: Color = IosGreen,
    titleColor: Color = Ink,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                title,
                color = titleColor,
                fontSize = 16.sp,
                maxLines = 1,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = MuteGray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (trailing != null) {
            Text(trailing, color = MuteGray, fontSize = 14.sp)
        }
        if (onClick != null && showChevron) {
            Spacer(Modifier.width(4.dp))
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
            .heightIn(min = 50.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = IosGreen, modifier = Modifier.size(22.dp))
        Text(
            title,
            modifier = Modifier.padding(start = 12.dp).weight(1f),
            color = if (enabled) Ink else MuteGray,
            fontSize = 16.sp,
            maxLines = 1,
        )
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                color = SharkGreenDark,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
    title: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = title }
            .padding(6.dp)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Ink else LineGray,
                shape = CircleShape,
            )
            .padding(3.dp)
            .clip(CircleShape)
            .background(color),
    )
}