package com.fengdoudou.zdm.ui.product

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.zdm.data.GoodsCategory
import com.fengdoudou.zdm.data.ProductEntity
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.components.RedButton
import com.fengdoudou.zdm.ui.components.fieldColors
import com.fengdoudou.zdm.ui.theme.ZdmColors

private val emojiChoices = listOf("📱", "💻", "🎧", "🎮", "📷", "🏠", "❄️", "🧹", "🍳", "💧", "🧴", "💄", "👕", "🍼", "⚽", "🍶", "✨", "📦")

@Composable
fun EditProductScreen(
    productId: Long?,
    vm: ZdmViewModel,
    onBack: () -> Unit,
    onCreated: (Long) -> Unit,
) {
    val ready by vm.ready.collectAsStateWithLifecycle()
    val cards by vm.allCards.collectAsStateWithLifecycle()
    val existing = cards.find { it.product.id == productId }
    val product = existing?.product
    var name by remember(product?.id) { mutableStateOf(product?.name.orEmpty()) }
    var spec by remember(product?.id) { mutableStateOf(product?.spec.orEmpty()) }
    var note by remember(product?.id) { mutableStateOf(product?.note.orEmpty()) }
    var category by remember(product?.id) { mutableStateOf(product?.category ?: GoodsCategory.DIGITAL.name) }
    var emoji by remember(product?.id) { mutableStateOf(product?.emoji ?: GoodsCategory.DIGITAL.emoji) }
    var error by remember { mutableStateOf<String?>(null) }

    if (productId != null && !ready) {
        Column(Modifier.statusBarsPadding().padding(16.dp)) {
            Text("正在读取", color = ZdmColors.Muted)
        }
        return
    }
    if (productId != null && product == null) {
        Column(Modifier.statusBarsPadding().padding(16.dp)) {
            Text("商品不在了", color = ZdmColors.Muted)
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
            Text(if (product == null) "添加商品" else "编辑商品", fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text("名称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
            )
            OutlinedTextField(
                value = spec,
                onValueChange = { spec = it.take(40) },
                label = { Text("规格，比如 128GB 黑色") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
            )
            Text("分类", color = ZdmColors.Muted)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoodsCategory.entries.forEach { item ->
                    FilterChip(
                        selected = category == item.name,
                        onClick = {
                            val previous = GoodsCategory.entries.find { it.name == category }
                            category = item.name
                            if (emoji.isBlank() || emoji == previous?.emoji) emoji = item.emoji
                        },
                        label = { Text("${item.emoji} ${item.label}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ZdmColors.RedSoft,
                            selectedLabelColor = ZdmColors.Red,
                        ),
                    )
                }
            }
            Text("图标", color = ZdmColors.Muted)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                emojiChoices.forEach { item ->
                    FilterChip(
                        selected = emoji == item,
                        onClick = { emoji = item },
                        label = { Text(item) },
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("备注") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                colors = fieldColors(),
            )
            error?.let { Text(it, color = ZdmColors.Red) }
            RedButton(if (product == null) "保存并记价格" else "保存") {
                if (name.isBlank()) {
                    error = "先写个名称"
                    return@RedButton
                }
                val entity = ProductEntity(
                    id = product?.id ?: 0,
                    name = name.trim(),
                    spec = spec.trim(),
                    category = category,
                    emoji = emoji.ifBlank { GoodsCategory.from(category).emoji },
                    note = note.trim(),
                    targetCents = product?.targetCents,
                    watching = product?.watching ?: false,
                    boughtCents = product?.boughtCents,
                    boughtAt = product?.boughtAt,
                    protectDays = product?.protectDays,
                    sample = product?.sample ?: false,
                    createdAt = product?.createdAt ?: 0,
                    updatedAt = product?.updatedAt ?: 0,
                )
                if (product == null) {
                    vm.createProduct(entity, onCreated)
                } else {
                    vm.updateProduct(entity, onBack)
                }
            }
        }
    }
}
