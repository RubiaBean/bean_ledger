package com.fengdoudou.ledger.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CategoryEntity::class, AccountEntity::class, RecordEntity::class, RecurringEntity::class],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun recordDao(): RecordDao
    abstract fun recurringDao(): RecurringDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `accounts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `icon` TEXT NOT NULL,
                        `initialCents` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                val now = System.currentTimeMillis()
                db.execSQL("INSERT INTO `accounts` (`name`,`icon`,`initialCents`,`sortOrder`,`createdAt`) VALUES ('银行卡','bank',0,0,$now)")
                db.execSQL("INSERT INTO `accounts` (`name`,`icon`,`initialCents`,`sortOrder`,`createdAt`) VALUES ('微信','wechat',0,1,$now)")
                db.execSQL("INSERT INTO `accounts` (`name`,`icon`,`initialCents`,`sortOrder`,`createdAt`) VALUES ('支付宝','alipay',0,2,$now)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `records_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `amountCents` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `toAccountId` INTEGER,
                        `note` TEXT NOT NULL,
                        `happenedAt` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `records_new` (`id`,`amountCents`,`type`,`categoryId`,`accountId`,`toAccountId`,`note`,`happenedAt`,`createdAt`,`updatedAt`)
                    SELECT `id`,`amountCents`,`type`,`categoryId`,1,NULL,`note`,`happenedAt`,`createdAt`,`updatedAt` FROM `records`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `records`")
                db.execSQL("ALTER TABLE `records_new` RENAME TO `records`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_categoryId` ON `records` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_happenedAt` ON `records` (`happenedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_records_accountId` ON `records` (`accountId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `amountCents` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `toAccountId` INTEGER,
                        `note` TEXT NOT NULL,
                        `frequency` TEXT NOT NULL,
                        `nextAt` INTEGER NOT NULL,
                        `enabled` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_categoryId` ON `recurring` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_accountId` ON `recurring` (`accountId`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `recurring`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `amountCents` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `categoryId` INTEGER NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `toAccountId` INTEGER,
                        `note` TEXT NOT NULL,
                        `frequency` TEXT NOT NULL,
                        `nextAt` INTEGER NOT NULL,
                        `enabled` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_categoryId` ON `recurring` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_accountId` ON `recurring` (`accountId`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `records` ADD COLUMN `photoPath` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `records` ADD COLUMN `coffeeNo` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ledger.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                    .also { instance = it }
            }
        }
    }
}

object DefaultCategories {
    fun all(): List<CategoryEntity> {
        val expense = listOf(
            "餐饮" to "restaurant",
            "咖啡" to "coffee",
            "交通" to "bus",
            "购物" to "shopping",
            "服饰" to "clothes",
            "日用" to "daily",
            "娱乐" to "game",
            "数码" to "digital",
            "医疗" to "medical",
            "住房" to "home",
            "水电" to "utility",
            "通讯" to "phone",
            "社交" to "social",
            "学习" to "study",
            "宠物" to "pet",
            "运动" to "sport",
            "旅行" to "travel",
            "红包" to "gift",
            "转账" to "transfer",
            "其他" to "more",
        )
        val income = listOf(
            "工资" to "salary",
            "兼职" to "job",
            "理财" to "invest",
            "红包" to "gift",
            "奖金" to "gift",
            "报销" to "reimburse",
            "其他" to "more",
        )
        return expense.mapIndexed { index, (name, emoji) ->
            CategoryEntity(name = name, emoji = emoji, type = RecordType.EXPENSE, sortOrder = index)
        } + income.mapIndexed { index, (name, emoji) ->
            CategoryEntity(name = name, emoji = emoji, type = RecordType.INCOME, sortOrder = index)
        }
    }
}

object DefaultAccounts {
    val preferredNames: List<String> = listOf("银行卡", "微信", "支付宝")

    fun all(): List<AccountEntity> = listOf(
        AccountEntity(name = "银行卡", icon = "bank", sortOrder = 0),
        AccountEntity(name = "微信", icon = "wechat", sortOrder = 1),
        AccountEntity(name = "支付宝", icon = "alipay", sortOrder = 2),
    )
}
