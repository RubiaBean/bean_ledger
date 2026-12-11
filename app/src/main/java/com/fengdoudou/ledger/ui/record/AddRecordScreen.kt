package com.fengdoudou.ledger.ui.record

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.AccountEntity
import com.fengdoudou.ledger.data.CategoryEntity
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.data.isCoffee
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.AccountGlyph
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.CategoryGlyph
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosConfirmDialog
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosGreenSoft
import com.fengdoudou.ledger.ui.theme.IosHairline
import com.fengdoudou.ledger.ui.theme.LineGray
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.OnGreen
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.RecordPhotos
import com.fengdoudou.ledger.util.evaluateAmountExpression
import com.fengdoudou.ledger.util.hasMathOperator
import com.fengdoudou.ledger.util.toIso
import com.fengdoudou.ledger.util.toLocalDate
import com.fengdoudou.ledger.util.toYuanString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRecordScreen(
    viewModel: LedgerViewModel,
    recordId: Long?,
    onClose: () -> Unit,
    onManageCategories: () -> Unit = {},
) {
    val expenseCats by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCats by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val accounts by viewModel.accountBalances.collectAsStateWithLifecycle()
    val accountList = remember(accounts) {
        accounts.map { it.account }.filter { it.name != "现金" && it.icon != "cash" }
    }
    val context = LocalContext.current

    var type by rememberSaveable { mutableStateOf(RecordType.EXPENSE) }
    var categoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var accountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var toAccountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var coffeeNo by rememberSaveable { mutableStateOf("") }
    var photoPath by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var originalHappenedAt by rememberSaveable { mutableStateOf<Long?>(null) }
    var originalEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var keepGoing by rememberSaveable { mutableStateOf(false) }
    var initialized by rememberSaveable(recordId) { mutableStateOf(false) }
    var captureFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    var showDate by remember { mutableStateOf(false) }
    var showPhotoPreview by remember { mutableStateOf(false) }
    var isAiAnalyzing by remember { mutableStateOf(false) }
    var showAdvisorDialog by remember { mutableStateOf(false) }
    var showAiImageSourceDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var frequentNotes by remember { mutableStateOf<List<String>>(emptyList()) }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = isAiAnalyzing) {}

    fun formatAmountInput(cents: Long): String =
        if (cents % 100 == 0L) "${cents / 100}" else cents.toYuanString()

    fun triggerAiParse(path: String) {
        isAiAnalyzing = true
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { RecordPhotos.decodePreview(path, 1024) }
            if (bitmap == null) {
                isAiAnalyzing = false
                Toast.makeText(context, "无法读取这张图片", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val res = viewModel.parseReceiptImage(bitmap)
            isAiAnalyzing = false
            res.fold(
                onSuccess = { parsed ->
                    amount = formatAmountInput(parsed.amountCents)
                    type = parsed.type
                    val cats = if (parsed.type == RecordType.EXPENSE) expenseCats else incomeCats
                    val matched = cats.firstOrNull {
                        it.name == parsed.suggestedCategory ||
                            parsed.suggestedCategory.contains(it.name) ||
                            it.name.contains(parsed.suggestedCategory)
                    } ?: cats.firstOrNull()
                    if (matched != null) categoryId = matched.id
                    if (parsed.note.isNotBlank()) note = parsed.note
                    parsed.happenedAt?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                    }
                    photoPath = path
                    Toast.makeText(context, "绿豆已自动填好表单 🌱", Toast.LENGTH_SHORT).show()
                },
                onFailure = { err ->
                    Toast.makeText(context, "识别失败：${err.message}", Toast.LENGTH_LONG).show()
                },
            )
        }
    }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) { RecordPhotos.import(context, uri) }
                if (imported != null) {
                    photoPath = imported
                } else {
                    Toast.makeText(context, "导入照片失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) captureFilePath?.let { photoPath = it }
    }

    fun startCamera() {
        val file = RecordPhotos.newCaptureFile(context)
        captureFilePath = file.absolutePath
        takePhoto.launch(RecordPhotos.uriFor(context, file))
    }

    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else Toast.makeText(context, "需要相机权限", Toast.LENGTH_SHORT).show()
    }

    val pickPhotoForAi = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val imported = withContext(Dispatchers.IO) { RecordPhotos.import(context, uri) }
                if (imported != null) {
                    triggerAiParse(imported)
                } else {
                    Toast.makeText(context, "导入图片失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val takePhotoForAi = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) captureFilePath?.let { triggerAiParse(it) }
    }

    fun startAiCamera() {
        val file = RecordPhotos.newCaptureFile(context)
        captureFilePath = file.absolutePath
        takePhotoForAi.launch(RecordPhotos.uriFor(context, file))
    }

    val aiCameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startAiCamera() else Toast.makeText(context, "需要相机权限", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(recordId) {
        if (recordId != null && !initialized) {
            viewModel.loadRecord(recordId)?.let { item ->
                type = item.record.type
                categoryId = item.record.categoryId
                accountId = item.record.accountId
                toAccountId = item.record.toAccountId
                amount = formatAmountInput(item.record.amountCents)
                note = item.record.note
                coffeeNo = item.record.coffeeNo
                photoPath = item.record.photoPath
                val localDate = item.record.happenedAt.toLocalDate()
                date = localDate
                originalHappenedAt = item.record.happenedAt
                originalEpochDay = localDate.toEpochDay()
            }
            initialized = true
        }
    }
    LaunchedEffect(accountList) {
        if (accountList.isEmpty()) return@LaunchedEffect
        if (accountId == null || accountList.none { it.id == accountId }) {
            val last = viewModel.lastAccountId()
            accountId = accountList.firstOrNull { it.id == last }?.id ?: accountList.first().id
        }
        if (toAccountId == null || toAccountId == accountId || accountList.none { it.id == toAccountId }) {
            toAccountId = accountList.firstOrNull { it.id != accountId }?.id
        }
    }

    val categories = if (type == RecordType.EXPENSE) expenseCats else incomeCats
    LaunchedEffect(recordId, expenseCats) {
        if (recordId != null || initialized || expenseCats.isEmpty()) return@LaunchedEffect
        val suggested = viewModel.suggestedExpenseCategory(expenseCats)
        type = RecordType.EXPENSE
        categoryId = suggested?.id ?: expenseCats.first().id
        initialized = true
    }
    LaunchedEffect(type, categories, initialized) {
        if (!initialized) return@LaunchedEffect
        if (type != RecordType.TRANSFER && (categoryId == null || categories.none { it.id == categoryId })) {
            categoryId = categories.firstOrNull()?.id
        }
    }
    LaunchedEffect(categoryId, type) {
        val catId = categoryId
        frequentNotes = if (type == RecordType.TRANSFER || catId == null) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) { viewModel.frequentNotesForCategory(catId) }
        }
    }

    fun persist(thenClose: Boolean, asNewCopy: Boolean = false) {
        val cents = evaluateAmountExpression(amount)
        if (cents == null) {
            val msg = if (hasMathOperator(amount)) "算式格式有误" else "请输入有效的金额"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }
        if (cents <= 0L) {
            Toast.makeText(context, "金额要大于 0", Toast.LENGTH_SHORT).show()
            return
        }
        val from = accountId
        if (from == null) {
            Toast.makeText(context, "请先选择账户", Toast.LENGTH_SHORT).show()
            return
        }
        if (type == RecordType.TRANSFER) {
            val to = toAccountId
            if (to == null || from == to) {
                Toast.makeText(context, "请选择不同的转入账户", Toast.LENGTH_SHORT).show()
                return
            }
        }
        val cat = if (type == RecordType.TRANSFER) 0L else (categoryId ?: run {
            Toast.makeText(context, "请选择分类", Toast.LENGTH_SHORT).show()
            return
        })
        val targetId = if (asNewCopy) null else recordId
        val timestamp = when {
            targetId != null && originalHappenedAt != null && originalEpochDay == date.toEpochDay() ->
                originalHappenedAt!!
            date == LocalDate.now() -> System.currentTimeMillis()
            else -> viewModel.startOfDay(date)
        }
        viewModel.saveRecord(
            id = targetId,
            amountCents = cents,
            type = type,
            categoryId = cat,
            note = note,
            happenedAt = timestamp,
            accountId = from,
            toAccountId = toAccountId,
            photoPath = if (asNewCopy) "" else photoPath,
            coffeeNo = if (type == RecordType.EXPENSE) coffeeNo else "",
            onDone = {
                if (asNewCopy) {
                    Toast.makeText(context, "已再记一笔同款账单", Toast.LENGTH_SHORT).show()
                    onClose()
                } else if (thenClose) {
                    onClose()
                } else {
                    amount = ""
                    note = ""
                    coffeeNo = ""
                    photoPath = ""
                }
            },
        )
    }

    val focusManager = LocalFocusManager.current
    val selectedCat = categories.firstOrNull { it.id == categoryId }
    val evaluatedPreview = evaluateAmountExpression(amount)
    val hasExpr = hasMathOperator(amount)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SharkGreen)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { showAiImageSourceDialog = true }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(OnGreen.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = "AI识图",
                                    tint = OnGreen,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    "AI识图",
                                    color = OnGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        HeaderTab("支出", type == RecordType.EXPENSE) { type = RecordType.EXPENSE }
                        HeaderTab("收入", type == RecordType.INCOME) { type = RecordType.INCOME }
                        HeaderTab("转账", type == RecordType.TRANSFER) { type = RecordType.TRANSFER }
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onClose)
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("取消", color = OnGreen, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            if (type == RecordType.TRANSFER) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(SoftBg)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    Text("转出账户", color = MuteGray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    AccountChipRow(accounts = accountList, selectedId = accountId, onSelect = { accountId = it })
                    Spacer(Modifier.height(20.dp))
                    Text("转入账户", color = MuteGray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    AccountChipRow(accounts = accountList, selectedId = toAccountId, onSelect = { toAccountId = it })
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .weight(1f)
                        .background(SoftBg),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categories, key = { it.id }) { cat ->
                        CategoryCell(
                            category = cat,
                            selected = cat.id == categoryId,
                            onClick = {
                                categoryId = cat.id
                                focusManager.clearFocus()
                            },
                        )
                    }
                    item {
                        Column(
                            modifier = Modifier.clickable(onClick = onManageCategories),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CategoryGlyph(Icons.Outlined.Settings, size = 40.dp)
                            Spacer(Modifier.height(6.dp))
                            Text("设置", fontSize = 14.sp, color = Ink)
                        }
                    }
                }
            }

            IosHairline()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardWhite)
                    .imePadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { showDate = true },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MuteGray, modifier = Modifier.size(18.dp))
                        Text(
                            if (date == LocalDate.now()) "今天" else date.toIso(),
                            color = Ink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    if (type != RecordType.TRANSFER) {
                        AccountMenuChip(
                            accounts = accountList,
                            selectedId = accountId,
                            onSelect = { accountId = it },
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (type == RecordType.EXPENSE && (evaluatedPreview ?: 0L) > 0L) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { showAdvisorDialog = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(IosFill)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.Psychology,
                                    contentDescription = "拔草参谋",
                                    tint = SharkGreenDark,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    "拔草参谋",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SharkGreenDark,
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    AppleAmountRow(
                        value = amount,
                        onValueChange = { next ->
                            val filtered = next.filter { ch -> ch.isDigit() || ch == '.' || ch == '+' || ch == '-' }
                            if (isValidAmountInput(filtered)) {
                                amount = filtered.take(24)
                            }
                        },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        MathKey("+") {
                            if (amount.isNotEmpty() && amount.last() != '+' && amount.last() != '-' && amount.last() != '.') {
                                amount = (amount + "+").take(24)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        MathKey("-") {
                            if (amount.isNotEmpty() && amount.last() != '+' && amount.last() != '-' && amount.last() != '.') {
                                amount = (amount + "-").take(24)
                            }
                        }
                        if (hasExpr) {
                            Spacer(Modifier.width(8.dp))
                            MathKey("=", highlighted = true) {
                                evaluatedPreview?.takeIf { it > 0L }?.let { cents ->
                                    amount = formatAmountInput(cents)
                                } ?: Toast.makeText(context, "算式需大于 0", Toast.LENGTH_SHORT).show()
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = evaluatedPreview?.let { "= ¥${it.toYuanString()}" } ?: "算式未完成",
                                fontSize = 13.sp,
                                color = if (evaluatedPreview != null && evaluatedPreview > 0L) SharkGreenDark else MuteGray,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }

                    if (frequentNotes.isNotEmpty() && type != RecordType.TRANSFER) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            frequentNotes.forEach { preset ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(IosFill)
                                        .clickable { note = preset }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(preset, fontSize = 12.sp, color = MuteGray, maxLines = 1)
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (type == RecordType.EXPENSE && selectedCat?.isCoffee() == true) {
                            AppleLineField(
                                value = coffeeNo,
                                onValueChange = { coffeeNo = it.take(20) },
                                placeholder = "咖啡编号",
                            )
                        }
                        AppleLineField(
                            value = note,
                            onValueChange = { note = it.take(40) },
                            placeholder = "备注",
                        )
                    }
                }

                if (photoPath.isNotBlank()) {
                    val thumb by produceState<Bitmap?>(initialValue = null, photoPath) {
                        value = withContext(Dispatchers.IO) { RecordPhotos.decodeThumb(photoPath) }
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showPhotoPreview = true },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            thumb?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "附件",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                            Text("已附照片，点开查看", color = MuteGray, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                        }
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "去掉照片",
                            tint = MuteGray,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable {
                                    if (photoPath != captureFilePath) RecordPhotos.delete(photoPath)
                                    photoPath = ""
                                },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniAction("相册", Icons.Outlined.PhotoLibrary) {
                        pickPhoto.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    }
                    MiniAction("拍照", Icons.Outlined.PhotoCamera) {
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    }
                    if (recordId == null) {
                        MiniAction("再记一笔", Icons.Outlined.Replay, selected = keepGoing) {
                            keepGoing = !keepGoing
                        }
                    } else {
                        MiniAction("再记同款", Icons.Outlined.ContentCopy) {
                            persist(thenClose = true, asNewCopy = true)
                        }
                        MiniAction("删除", Icons.Outlined.DeleteOutline, destructive = true) {
                            showDeleteConfirm = true
                        }
                    }
                }

                Button(
                    onClick = { persist(thenClose = recordId != null || !keepGoing) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SharkGreen, contentColor = OnGreen),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Text(if (recordId == null) "完成" else "保存", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
        }

        if (isAiAnalyzing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardWhite)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        color = SharkGreenDark,
                        strokeWidth = 3.dp,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "绿豆正在识图记账...",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Ink,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "自动提取金额、分类与商家备注",
                        fontSize = 12.sp,
                        color = MuteGray,
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && recordId != null) {
        IosConfirmDialog(
            title = "删除这笔账？",
            message = "删除后无法恢复，附件照片也会一并移除。",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteRecord(recordId)
                onClose()
            },
        )
    }

    if (showPhotoPreview && photoPath.isNotBlank()) {
        PhotoPreviewDialog(path = photoPath, onDismiss = { showPhotoPreview = false })
    }

    if (showDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDate = false
                }) { Text("确定", color = SharkGreenDark, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text("取消", color = SharkGreenDark) }
            },
        ) {
            DatePicker(state = picker)
        }
    }

    if (showAiImageSourceDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAiImageSourceDialog = false },
            containerColor = CardWhite,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = SharkGreenDark,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(" AI 识图记账", fontWeight = FontWeight.SemiBold, color = Ink)
                }
            },
            text = {
                Text(
                    "拍摄实体小票，或从相册选取微信/支付宝支付截图，绿豆 AI 自动识别入账：",
                    fontSize = 14.sp,
                    color = MuteGray,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showAiImageSourceDialog = false
                    pickPhotoForAi.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                }) {
                    Text("相册选取", color = SharkGreenDark, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAiImageSourceDialog = false
                    if (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA,
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {
                        startAiCamera()
                    } else {
                        aiCameraPermission.launch(Manifest.permission.CAMERA)
                    }
                }) {
                    Text("拍照", color = SharkGreenDark)
                }
            },
        )
    }

    if (showAdvisorDialog) {
        AiSpendingAdvisorDialog(
            amountYuan = (evaluatedPreview ?: 0L) / 100.0,
            onDismiss = { showAdvisorDialog = false },
            onGiveUp = {
                amount = ""
                showAdvisorDialog = false
            },
            viewModel = viewModel,
        )
    }
}

private fun isValidAmountInput(input: String): Boolean {
    if (input.isEmpty()) return true
    if (input.first() == '+' || input.first() == '-') return false
    var hasDot = false
    var decimals = 0
    for (i in input.indices) {
        val ch = input[i]
        when {
            ch.isDigit() -> if (hasDot) {
                decimals++
                if (decimals > 2) return false
            }
            ch == '.' -> {
                if (hasDot) return false
                hasDot = true
                decimals = 0
            }
            ch == '+' || ch == '-' -> {
                val prev = input[i - 1]
                if (prev == '+' || prev == '-' || prev == '.') return false
                hasDot = false
                decimals = 0
            }
            else -> return false
        }
    }
    return true
}

@Composable
private fun MathKey(
    symbol: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) IosGreenSoft else IosFill)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) SharkGreenDark else Ink,
        )
    }
}

@Composable
private fun PhotoPreviewDialog(
    path: String,
    onDismiss: () -> Unit,
) {
    val preview by produceState<Bitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) { RecordPhotos.decodePreview(path) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            val bmp = preview
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "照片预览",
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offset = if (scale <= 1f) Offset.Zero else offset + pan
                            }
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                    contentScale = ContentScale.Fit,
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White,
                )
            }
            Icon(
                Icons.Outlined.Close,
                contentDescription = "关闭",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(32.dp)
                    .clickable(onClick = onDismiss),
            )
        }
    }
}

@Composable
private fun MiniAction(
    label: String,
    icon: ImageVector,
    selected: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = when {
        selected -> SharkGreen
        else -> IosFill
    }
    val iconTint = when {
        destructive -> ExpenseRed
        selected -> OnGreen
        else -> SharkGreenDark
    }
    val textColor = when {
        destructive -> ExpenseRed
        selected -> OnGreen
        else -> Ink
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            label,
            color = textColor,
            fontSize = 12.sp,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun HeaderTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            fontSize = 17.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) OnGreen else OnGreen.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(width = 28.dp, height = 3.dp)
                .background(if (selected) OnGreen else Color.Transparent),
        )
    }
}

@Composable
private fun AppleAmountRow(
    value: String,
    onValueChange: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val fontSize = if (value.length > 10) 28.sp else 36.sp
    val amountStyle = TextStyle(
        fontSize = fontSize,
        fontWeight = FontWeight.SemiBold,
        color = Ink,
        lineHeight = fontSize,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val sample = if (value.isEmpty()) "0.00" else value
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val measured = measurer.measure(sample, amountStyle)
    val textWidth = with(density) { measured.size.width.toDp() + 4.dp }
    val textHeight = with(density) { measured.size.height.toDp().coerceAtLeast(36.dp) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp)
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focusRequester.requestFocus() },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "¥",
                modifier = Modifier.padding(end = 2.dp, bottom = 3.dp),
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = MuteGray,
                style = TextStyle(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Box(
                modifier = Modifier
                    .width(textWidth)
                    .height(textHeight),
            ) {
                if (value.isEmpty()) {
                    Text(
                        "0.00",
                        style = amountStyle.copy(color = MuteGray),
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(focusRequester),
                    textStyle = amountStyle,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    cursorBrush = SolidColor(Ink),
                )
            }
        }
    }
}

@Composable
private fun AppleLineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(IosFill),
        textStyle = TextStyle(
            fontSize = 16.sp,
            color = Ink,
        ),
        singleLine = true,
        cursorBrush = SolidColor(Ink),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = 16.sp, color = MuteGray)
                }
                inner()
            }
        },
    )
}

@Composable
private fun AccountMenuChip(
    accounts: List<AccountEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = accounts.firstOrNull { it.id == selectedId } ?: return
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .semantics(mergeDescendants = true) {
                    contentDescription = "当前账户${selected.name}，点按更换"
                }
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(IosFill)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccountGlyph(selected, size = 18.dp)
                Text(
                    selected.name,
                    modifier = Modifier.padding(start = 4.dp),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Ink,
                )
                Icon(
                    Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MuteGray,
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .size(16.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = CardWhite,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.5.dp, LineGray),
        ) {
            accounts.forEach { account ->
                val picked = account.id == selected.id
                DropdownMenuItem(
                    text = {
                        Text(
                            account.name,
                            color = if (picked) SharkGreenDark else Ink,
                            fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 15.sp,
                        )
                    },
                    leadingIcon = { AccountGlyph(account, size = 22.dp) },
                    onClick = {
                        onSelect(account.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun AccountChipRow(
    accounts: List<AccountEntity>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        accounts.forEach { account ->
            val selected = account.id == selectedId
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) SharkGreen else CardWhite)
                    .border(1.dp, if (selected) SharkGreen else LineGray, RoundedCornerShape(10.dp))
                    .clickable { onSelect(account.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccountGlyph(account, size = 22.dp, selected = selected)
                Text(
                    account.name,
                    modifier = Modifier.padding(start = 6.dp),
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) OnGreen else Ink,
                )
            }
        }
    }
}

@Composable
private fun CategoryCell(
    category: CategoryEntity,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CategoryGlyph(category, size = 40.dp, selected = selected)
        Spacer(Modifier.height(6.dp))
        Text(category.name, fontSize = 14.sp, color = Ink, maxLines = 1)
    }
}