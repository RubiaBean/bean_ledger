package com.fengdoudou.ledger.reminder

import java.time.LocalDate

data class ReminderLine(
    val title: String,
    val body: String,
)

object ReminderCopy {
    private val lines = listOf(
        ReminderLine("绿豆来敲门了", "今天花没花，记一笔心里才踏实。"),
        ReminderLine("钱包在问你", "今天的钱去哪了？给它报个到吧。"),
        ReminderLine("一分钟就够", "比刷短视频短，比月底算账爽。"),
        ReminderLine("别让钱偷偷溜走", "随手记一笔，月底才不会傻眼。"),
        ReminderLine("绿豆盯上你了", "不是催债，是催你对账本负责。"),
        ReminderLine("今天也值得记一笔", "奶茶也行，公交也行，空白最亏。"),
        ReminderLine("账本有点想你", "打开记一下，它就不孤单了。"),
        ReminderLine("钱会说话", "你不记，它就装失踪。"),
        ReminderLine("晚记不如现记", "记忆会淡，账单不会。"),
        ReminderLine("小钱也要有姓名", "几块钱积起来，也是一顿火锅。"),
        ReminderLine("对得起今天的自己", "花了就记，花得明白才痛快。"),
        ReminderLine("绿豆提醒到", "不是唠叨，是怕你月底抓头发。"),
        ReminderLine("口袋检查完毕了吗", "微信、支付宝、现金，挨个点个名。"),
        ReminderLine("记账像刷牙", "每天一次，比突击洗牙舒服。"),
        ReminderLine("今天的故事写了吗", "账本也是日记，只不过主角是钱。"),
        ReminderLine("别等月光来了再后悔", "现在记一笔，未来少一声唉。"),
        ReminderLine("绿豆节能模式", "你记一笔，它就安静一晚上。"),
        ReminderLine("钱不是大风刮来的", "刮走了也请留个字条。"),
        ReminderLine("三秒钟点一下", "打开、记下、关掉，比纠结更省事。"),
        ReminderLine("今天有没有善待钱包", "善待的方式很简单：如实记账。"),
        ReminderLine("账单不会自己长腿跑回来", "你得把它请回账本里。"),
        ReminderLine("绿豆值班中", "值班内容：提醒你别当甩手掌柜。"),
        ReminderLine("记一笔，睡得香", "心里有数，枕头才软。"),
        ReminderLine("小账本求投喂", "投喂方式：任意一笔真实花费。"),
        ReminderLine("别让明天的你骂今天的你", "尤其是对不上账的时候。"),
        ReminderLine("咖啡记了吗", "没喝也行，喝了更要记。"),
        ReminderLine("转账不是隐身术", "转出去的钱，也请在账本露个脸。"),
        ReminderLine("今天的支出想被点名", "点名很简单：分类、金额、搞定。"),
        ReminderLine("绿豆不催命，只催笔", "一笔就好，不用写成年报。"),
        ReminderLine("有进有出才像生活", "收入也记，支出也记，别偏心。"),
        ReminderLine("月底对账现场能少点戏剧吗", "能。从今晚这一笔开始。"),
        ReminderLine("钱走了，字留下", "这叫有始有终。"),
        ReminderLine("你的未来在看流水", "给它一份清楚的今天。"),
        ReminderLine("绿豆碎碎念", "记了吗？记了吗？真的没记？"),
        ReminderLine("别把脑子当硬盘", "金额这种事，交给账本更稳。"),
        ReminderLine("今日份诚实练习", "花了多少写多少，不准美化。"),
        ReminderLine("外卖盒子走了", "账单留下没？"),
        ReminderLine("红包来了也要记", "高兴归高兴，账本归账本。"),
        ReminderLine("存钱从记清楚开始", "连花哪儿都不知道，谈何攒。"),
        ReminderLine("绿豆今日台词", "打开我，比打开购物车更有出息。"),
        ReminderLine("一笔账，一份轻", "记完就能把今天放下了。"),
        ReminderLine("别让零钱在夹缝里失踪", "地铁、停车、零食，都算数。"),
        ReminderLine("账本在线等", "不等情书，等你的金额。"),
        ReminderLine("今天不是空白页吧", "哪怕只写：午饭 18 元。"),
        ReminderLine("花得开心，记得清楚", "这两件事可以同时成立。"),
        ReminderLine("绿豆的职业素养", "每天准时戳你一下，然后闭嘴。"),
        ReminderLine("省钱的第一步不是忍", "是先看见钱去了哪。"),
        ReminderLine("和昨天的账单打个招呼", "漏了就补，补了就轻松。"),
        ReminderLine("别让支付宝单方面了解你", "账本也有知情权。"),
        ReminderLine("今日打卡：对钱诚实", "比早起打卡简单，也更有用。"),
        ReminderLine("绿豆说晚安之前", "先问一句：今天的账，入了吗？"),
        ReminderLine("小钱不记，大钱糊涂", "这是宇宙定律，建议遵守。"),
        ReminderLine("给你的自制力加鸡腿", "记完再刷手机，赏你。"),
        ReminderLine("账本不是监工", "它是你未来发脾气时的证据。"),
        ReminderLine("今天也请善待绿豆", "善待方式：喂它一笔账。"),
    )

    fun forToday(date: LocalDate = LocalDate.now()): ReminderLine {
        val index = kotlin.math.abs(date.toEpochDay().toInt()) % lines.size
        return lines[index]
    }
}
