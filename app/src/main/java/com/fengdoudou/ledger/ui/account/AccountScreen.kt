package com.fengdoudou.ledger.ui.account

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.AccountBalance
import com.fengdoudou.ledger.data.AccountEntity
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.AccountGlyph
import com.fengdoudou.ledger.ui.theme.AccountIcons
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.LineGray
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.OnGreen
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.yuanToCents

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
) {
    val balances by viewModel.accountBalances.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editing by remember { mutableStateOf<AccountEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AccountEntity?>(null) }
    val total = balances.sumOf { it.balanceCents }

    Scaffold(
        containerColor = SoftBg,
        topBar = {
            TopAppBar(
                title = { Text("账户", fontWeight = FontWeight.SemiBold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回", tint = OnGreen)
                    }
                },
                actions = {
                    IconButton(onClick = { creating = true }) {
                        Icon(Icons.Outlined.Add, "新增", tint = OnGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SharkGreen,
                    titleContentColor = OnGreen,
                    navigationIconContentColor = OnGreen,
                    actionIconContentColor = OnGreen,
                ),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            IosGroupedCard(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("总资产", color = MuteGray, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(total.toDisplayYuan(), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
                if (balances.isEmpty()) {
                    Text("还没有账户", color = MuteGray, modifier = Modifier.padding(20.dp))
                } else {
                    LazyColumn {
                        itemsIndexed(balances, key = { _, item -> item.account.id }) { index, item ->
                            if (index > 0) IosRowDivider()
                            AccountRow(
                                item = item,
                                onClick = { editing = item.account },
                                onDelete = { deleting = item.account },
                            )
                        }
                    }
                }
            }
            Text(
                "记账时可选账户。转账会从一边转到另一边，不影响总支出。",
                color = MuteGray,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
        }
    }

    if (creating) {
        AccountEditorDialog(
            title = "新账户",
            initial = null,
            onDismiss = { creating = false },
            onSave = { name, icon, initial ->
                viewModel.addAccount(name, icon, initial)
                creating = false
            },
        )
    }
    editing?.let { account ->
        AccountEditorDialog(
            title = "编辑账户",
            initial = account,
            onDismiss = { editing = null },
            onSave = { name, icon, initial ->
                viewModel.updateAccount(account.id, name, icon, initial)
                editing = null
            },
        )
    }
    deleting?.let { account ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除账户？") },
            text = { Text("有账单的账户不能删。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAccount(account.id) { error ->
                        if (error != null) Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                        deleting = null
                    }
                }) { Text("删除", color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消", color = IosGreen) } },
        )
    }
}

@Composable
private fun AccountRow(
    item: AccountBalance,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccountGlyph(item.account, size = 36.dp)
        Text(
            item.account.name,
            modifier = Modifier
                .padding(start = 12.dp)
                .weight(1f),
            color = Ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(item.balanceCents.toDisplayYuan(), color = Ink, fontSize = 15.sp)
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Delete, "删除", tint = ExpenseRed, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AccountEditorDialog(
    title: String,
    initial: AccountEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, initialCents: Long) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var icon by remember { mutableStateOf(initial?.icon ?: "bank") }
    var initialText by remember {
        mutableStateOf(
            initial?.initialCents?.takeIf { it != 0L }?.let { cents ->
                if (cents % 100 == 0L) "${cents / 100}" else "%.2f".format(cents / 100.0)
            }.orEmpty(),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(12) },
                    label = { Text("账户名") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IosGreen,
                        focusedLabelColor = IosGreen,
                        cursorColor = IosGreen,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                Text("图标", color = MuteGray, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccountIcons.catalog.forEach { spec ->
                        val selected = spec.key == icon
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(IosFill)
                                .then(
                                    if (selected) Modifier.border(2.dp, Ink, CircleShape) else Modifier,
                                )
                                .clickable { icon = spec.key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(spec.icon, spec.title, tint = if (selected) IosGreen else Ink, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = initialText,
                    onValueChange = { initialText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' }.take(10) },
                    label = { Text("初始余额（元）") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IosGreen,
                        focusedLabelColor = IosGreen,
                        cursorColor = IosGreen,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = initialText.yuanToCents() ?: 0L
                onSave(name.trim().ifBlank { "账户" }, icon, cents)
            }) { Text("保存", color = IosGreen, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = IosGreen) } },
    )
}
