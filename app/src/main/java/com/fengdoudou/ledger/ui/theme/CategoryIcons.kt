package com.fengdoudou.ledger.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Icecream
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fengdoudou.ledger.data.AccountEntity
import com.fengdoudou.ledger.data.CategoryEntity

data class CategoryIconSpec(
    val key: String,
    val icon: ImageVector,
    val names: Set<String> = emptySet(),
    val emojis: Set<String> = emptySet(),
)

object CategoryIcons {
    val catalog: List<CategoryIconSpec> = listOf(
        CategoryIconSpec("restaurant", Icons.Outlined.Restaurant, setOf("餐饮", "吃饭", "午餐", "晚餐"), setOf("🍜", "🍱", "🍚")),
        CategoryIconSpec("bus", Icons.Outlined.DirectionsBus, setOf("交通"), setOf("🚌", "🚇")),
        CategoryIconSpec("taxi", Icons.Outlined.LocalTaxi, setOf("打车"), setOf("🚕")),
        CategoryIconSpec("car", Icons.Outlined.DirectionsCar, setOf("汽车"), setOf("🚗")),
        CategoryIconSpec("shopping", Icons.Outlined.ShoppingBag, setOf("购物"), setOf("🛍️")),
        CategoryIconSpec("clothes", Icons.Outlined.Checkroom, setOf("服饰", "衣服"), setOf("👕")),
        CategoryIconSpec("daily", Icons.Outlined.ShoppingBasket, setOf("日用"), setOf("🧻")),
        CategoryIconSpec("game", Icons.Outlined.SportsEsports, setOf("娱乐", "游戏"), setOf("🎮")),
        CategoryIconSpec("coffee", Icons.Outlined.Coffee, setOf("咖啡"), setOf("☕")),
        CategoryIconSpec("snack", Icons.Outlined.Icecream, setOf("零食"), setOf("🧁", "🍦")),
        CategoryIconSpec("drink", Icons.Outlined.LocalBar, setOf("饮料", "酒水"), setOf("🍻", "🥤")),
        CategoryIconSpec("phone", Icons.Outlined.Phone, setOf("通讯"), setOf("📶", "📱")),
        CategoryIconSpec("digital", Icons.Outlined.Smartphone, setOf("数码"), setOf("💻")),
        CategoryIconSpec("medical", Icons.Outlined.MedicalServices, setOf("医疗"), setOf("💊")),
        CategoryIconSpec("home", Icons.Outlined.Home, setOf("住房", "亲友"), setOf("🏠")),
        CategoryIconSpec("utility", Icons.Outlined.Lightbulb, setOf("水电"), setOf("💡")),
        CategoryIconSpec("social", Icons.Outlined.Groups, setOf("社交"), setOf("👥")),
        CategoryIconSpec("study", Icons.Outlined.MenuBook, setOf("学习"), setOf("📚")),
        CategoryIconSpec("pet", Icons.Outlined.Pets, setOf("宠物"), setOf("🐱", "🐶")),
        CategoryIconSpec("sport", Icons.Outlined.DirectionsRun, setOf("运动"), setOf("🏃")),
        CategoryIconSpec("travel", Icons.Outlined.Flight, setOf("旅行"), setOf("✈️")),
        CategoryIconSpec("gift", Icons.Outlined.CardGiftcard, setOf("红包", "奖金"), setOf("🧧", "🎁")),
        CategoryIconSpec("transfer", Icons.Outlined.SwapHoriz, setOf("转账"), setOf("💸")),
        CategoryIconSpec("salary", Icons.Outlined.Payments, setOf("工资"), setOf("💰")),
        CategoryIconSpec("job", Icons.Outlined.WorkOutline, setOf("兼职"), setOf("🧑‍💻")),
        CategoryIconSpec("invest", Icons.Outlined.TrendingUp, setOf("理财"), setOf("📈")),
        CategoryIconSpec("reimburse", Icons.Outlined.ReceiptLong, setOf("报销"), setOf("🧾")),
        CategoryIconSpec("wallet", Icons.Outlined.AccountBalanceWallet, setOf("收入"), emptySet()),
        CategoryIconSpec("more", Icons.Outlined.MoreHoriz, setOf("其他"), setOf("📦", "📥", "🏷️")),
        CategoryIconSpec("category", Icons.Outlined.Category, emptySet(), emptySet()),
    )

    fun specFor(token: String, name: String = ""): CategoryIconSpec {
        val trimmed = token.trim()
        return catalog.firstOrNull { it.key == trimmed }
            ?: catalog.firstOrNull { name in it.names }
            ?: catalog.firstOrNull { trimmed in it.emojis }
            ?: catalog.first { it.key == "more" }
    }

    fun specFor(category: CategoryEntity): CategoryIconSpec = specFor(category.emoji, category.name)

    fun vector(category: CategoryEntity): ImageVector = specFor(category).icon
}

@Composable
fun CategoryGlyph(
    category: CategoryEntity,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    selected: Boolean = false,
) {
    CategoryGlyph(
        icon = CategoryIcons.vector(category),
        selected = selected,
        modifier = modifier,
        size = size,
    )
}

@Composable
fun CategoryGlyph(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    selected: Boolean = false,
) {
    val iconSize = size * 0.52f
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (selected) SharkGreen else IosFill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) OnGreen else Ink,
            modifier = Modifier.size(iconSize),
        )
    }
}

data class AccountIconSpec(
    val key: String,
    val title: String,
    val icon: ImageVector,
)

object AccountIcons {
    val catalog: List<AccountIconSpec> = listOf(
        AccountIconSpec("bank", "银行卡", Icons.Outlined.AccountBalance),
        AccountIconSpec("wechat", "微信", Icons.Outlined.ChatBubbleOutline),
        AccountIconSpec("alipay", "支付宝", Icons.Outlined.AccountBalanceWallet),
        AccountIconSpec("other", "其他", Icons.Outlined.MoreHoriz),
    )

    fun spec(key: String): AccountIconSpec =
        catalog.firstOrNull { it.key == key }
            ?: catalog.firstOrNull { it.key == "bank" }
            ?: catalog.last()
}

@Composable
fun AccountGlyph(
    account: AccountEntity,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    selected: Boolean = false,
) {
    CategoryGlyph(icon = AccountIcons.spec(account.icon).icon, modifier = modifier, size = size, selected = selected)
}
