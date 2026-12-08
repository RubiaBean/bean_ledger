package com.fengdoudou.zdm.ui.catalog

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.zdm.data.GoodsCategory
import com.fengdoudou.zdm.ui.CatalogSort
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.components.CompareCard
import com.fengdoudou.zdm.ui.components.EmptyHint
import com.fengdoudou.zdm.ui.components.fieldColors
import com.fengdoudou.zdm.ui.theme.ZdmColors

@Composable
fun CatalogScreen(vm: ZdmViewModel, onOpen: (Long) -> Unit, onCreate: () -> Unit) {
    val cards by vm.catalog.collectAsStateWithLifecycle()
    val query by vm.queryText.collectAsStateWithLifecycle()
    val category by vm.categoryName.collectAsStateWithLifecycle()
    val sort by vm.catalogSort.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("比价", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("同一件东西，各平台最新到手价", color = ZdmColors.Muted, fontSize = 13.sp)
                }
                TextButton(onClick = onCreate) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = ZdmColors.Red)
                    Text("添加", color = ZdmColors.Red, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("搜商品、规格、店铺") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = fieldColors(),
            )
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = category == null,
                    onClick = { vm.setCategory(null) },
                    label = { Text("全部") },
                    colors = chipColors(),
                )
                GoodsCategory.entries.forEach { item ->
                    FilterChip(
                        selected = category == item.name,
                        onClick = { vm.setCategory(item.name) },
                        label = { Text(item.label) },
                        colors = chipColors(),
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CatalogSort.entries.forEach { item ->
                    FilterChip(
                        selected = sort == item,
                        onClick = { vm.setSort(item) },
                        label = { Text(item.label) },
                        colors = chipColors(),
                    )
                }
            }
        }
        if (cards.isEmpty()) {
            item { EmptyHint("没有匹配的商品", "换个词，或者添加一件你正在看的东西") }
        }
        items(cards, key = { it.product.id }) { card ->
            CompareCard(card) { onOpen(card.product.id) }
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = ZdmColors.RedSoft,
    selectedLabelColor = ZdmColors.Red,
)
