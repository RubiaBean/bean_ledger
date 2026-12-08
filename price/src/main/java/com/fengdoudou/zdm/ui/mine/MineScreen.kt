package com.fengdoudou.zdm.ui.mine

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.components.SoftCard
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.util.CsvExporter

private val times = listOf(8 to 30, 12 to 30, 21 to 0)

@Composable
fun MineScreen(vm: ZdmViewModel, onCalc: () -> Unit, onCoupons: () -> Unit, onBundle: () -> Unit) {
    val context = LocalContext.current
    val cards by vm.allCards.collectAsStateWithLifecycle()
    val reminder by vm.reminder.collectAsStateWithLifecycle()
    var rules by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val quotes = cards.sumOf { it.quotes.size }
    val watching = cards.count { it.product.watching }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            vm.setReminder(reminder.copy(enabled = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("我的", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("只存在这台手机上，不登录", color = ZdmColors.Muted, fontSize = 13.sp)
        }
        item {
            SoftCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("商品", cards.size.toString())
                    Stat("价格", quotes.toString())
                    Stat("关注", watching.toString())
                }
            }
        }
        item {
            SoftCard(onClick = onCoupons) {
                Text("券夹", fontWeight = FontWeight.SemiBold)
                Text("记下店铺券、品类券、红包和国补，算进到手价", color = ZdmColors.Muted, fontSize = 13.sp)
            }
        }
        item {
            SoftCard(onClick = onBundle) {
                Text("凑单", fontWeight = FontWeight.SemiBold)
                Text("几件一起算满减，看还差多少", color = ZdmColors.Muted, fontSize = 13.sp)
            }
        }
        item {
            SoftCard(onClick = onCalc) {
                Text("到手价计算器", fontWeight = FontWeight.SemiBold)
                Text("满减、券、红包叠完还剩多少", color = ZdmColors.Muted, fontSize = 13.sp)
            }
        }
        item {
            SoftCard(onClick = {
                if (quotes == 0) return@SoftCard
                CsvExporter.share(context, cards)
            }) {
                Text("导出价格 CSV", fontWeight = FontWeight.SemiBold)
                Text("系统分享，Excel 可以直接打开", color = ZdmColors.Muted, fontSize = 13.sp)
            }
        }
        item {
            SoftCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("每天提醒我对一下价", fontWeight = FontWeight.SemiBold)
                            Text("不会自动爬价格，只提醒你自己去看", color = ZdmColors.Muted, fontSize = 13.sp)
                        }
                        Switch(
                            checked = reminder.enabled,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    vm.setReminder(reminder.copy(enabled = false))
                                    return@Switch
                                }
                                val need = Build.VERSION.SDK_INT >= 33 &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                if (need) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else vm.setReminder(reminder.copy(enabled = true))
                            },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        times.forEach { (hour, minute) ->
                            val label = "%02d:%02d".format(hour, minute)
                            FilterChip(
                                selected = reminder.hour == hour && reminder.minute == minute,
                                onClick = { vm.setReminder(reminder.copy(hour = hour, minute = minute)) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }
        item {
            SoftCard(onClick = { rules = true }) {
                Text("怎么判断值不值得买", fontWeight = FontWeight.SemiBold)
                Text("好价指数只根据你自己的记录", color = ZdmColors.Muted, fontSize = 13.sp)
            }
        }
        item {
            SoftCard {
                Column {
                    Text("示例商品", fontWeight = FontWeight.SemiBold)
                    Text("第一次打开放进来的，用来看曲线。可以清掉。", color = ZdmColors.Muted, fontSize = 13.sp)
                    Row {
                        TextButton(onClick = { confirmClear = true }) { Text("清掉示例", color = ZdmColors.Red) }
                        TextButton(onClick = vm::restoreSamples) { Text("重新放入", color = ZdmColors.Red) }
                    }
                }
            }
        }
        item {
            Text(
                "绿豆好价 · 给自己用的比价本",
                color = ZdmColors.Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }

    if (rules) {
        AlertDialog(
            onDismissRequest = { rules = false },
            confirmButton = { TextButton(onClick = { rules = false }) { Text("知道了", color = ZdmColors.Red) } },
            title = { Text("判断规则") },
            text = {
                Text(
                    "当前价取每个店铺最后一次记下的到手价，再挑最便宜的那个。\n\n" +
                        "史低：不超过你记过的最低价。\n" +
                        "近史低：比历史最低高出不到 3%。\n" +
                        "好价：比大多数记录便宜，而且离最低价不远。\n" +
                        "偏贵 / 等等党：比均价贵，或离历史低价还差一截。双11、618 前 21 天会更倾向让你再等等。\n\n" +
                        "不到 3 笔记不判断。价格都要你自己记，示例只是演示。",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    vm.clearSamples()
                }) { Text("清掉", color = ZdmColors.Red) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("取消") } },
            title = { Text("清掉示例商品？") },
            text = { Text("你自己加的商品会留下。") },
        )
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = ZdmColors.Red)
        Text(label, color = ZdmColors.Muted, fontSize = 12.sp)
    }
}
