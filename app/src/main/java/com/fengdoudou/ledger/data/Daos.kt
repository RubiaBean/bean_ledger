package com.fengdoudou.ledger.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE type = :type ORDER BY sortOrder ASC, id ASC")
    fun observeByType(type: RecordType): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY sortOrder ASC, id ASC")
    suspend fun getByType(type: RecordType): List<CategoryEntity>

    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, id ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert
    suspend fun insert(entity: CategoryEntity): Long

    @Insert
    suspend fun insertAll(entities: List<CategoryEntity>)

    @Update
    suspend fun update(entity: CategoryEntity)

    @Delete
    suspend fun delete(entity: CategoryEntity)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): AccountEntity?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Insert
    suspend fun insert(entity: AccountEntity): Long

    @Insert
    suspend fun insertAll(entities: List<AccountEntity>)

    @Update
    suspend fun update(entity: AccountEntity)

    @Delete
    suspend fun delete(entity: AccountEntity)
}

@Dao
interface RecurringDao {
    @Transaction
    @Query("SELECT * FROM recurring ORDER BY id DESC")
    fun observeAll(): Flow<List<RecurringWithRefs>>

    @Query("SELECT * FROM recurring WHERE enabled = 1")
    suspend fun getEnabled(): List<RecurringEntity>

    @Query("SELECT COUNT(*) FROM recurring WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM recurring WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun countByAccount(accountId: Long): Int

    @Query("UPDATE recurring SET accountId = :newId WHERE accountId = :oldId")
    suspend fun reassignAccount(oldId: Long, newId: Long)

    @Query("UPDATE recurring SET toAccountId = :newId WHERE toAccountId = :oldId")
    suspend fun reassignToAccount(oldId: Long, newId: Long)

    @Query("SELECT * FROM recurring WHERE id = :id")
    suspend fun getById(id: Long): RecurringEntity?

    @Query("UPDATE recurring SET enabled = :enabled WHERE id = :id")
    suspend fun updateEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM recurring WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert
    suspend fun insert(entity: RecurringEntity): Long

    @Update
    suspend fun update(entity: RecurringEntity)

    @Delete
    suspend fun delete(entity: RecurringEntity)
}

@Dao
interface RecordDao {
    @Transaction
    @Query("SELECT * FROM records WHERE happenedAt >= :start AND happenedAt < :endExclusive ORDER BY happenedAt DESC, id DESC")
    fun observeInRange(start: Long, endExclusive: Long): Flow<List<RecordWithCategory>>

    @Transaction
    @Query("SELECT * FROM records ORDER BY happenedAt DESC, id DESC")
    fun observeAll(): Flow<List<RecordWithCategory>>

    @Transaction
    @Query("SELECT * FROM records ORDER BY happenedAt DESC, id DESC")
    suspend fun getAll(): List<RecordWithCategory>

    @Transaction
    @Query("SELECT * FROM records WHERE id = :id")
    suspend fun getById(id: Long): RecordWithCategory?

    @Transaction
    @Query(
        """
        SELECT records.* FROM records
        INNER JOIN categories ON records.categoryId = categories.id
        WHERE records.note LIKE :query OR categories.name LIKE :query OR records.coffeeNo LIKE :query
        ORDER BY happenedAt DESC, id DESC
        LIMIT 200
        """,
    )
    fun search(query: String): Flow<List<RecordWithCategory>>

    @Query("SELECT COUNT(*) FROM records WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM records WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun countByAccount(accountId: Long): Int

    @Query("SELECT COUNT(DISTINCT date(happenedAt / 1000, 'unixepoch', 'localtime')) FROM records")
    fun observeBookkeepingDays(): Flow<Int>

    @Query(
        """
        SELECT note FROM records
        WHERE categoryId = :categoryId AND note != ''
        GROUP BY note
        ORDER BY COUNT(*) DESC, MAX(happenedAt) DESC
        LIMIT 6
        """,
    )
    suspend fun frequentNotesForCategory(categoryId: Long): List<String>

    @Query("SELECT COUNT(*) FROM records")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM records WHERE happenedAt >= :start AND happenedAt < :endExclusive")
    suspend fun countInRange(start: Long, endExclusive: Long): Int

    @Transaction
    @Query("SELECT * FROM records WHERE type = :type ORDER BY happenedAt DESC, id DESC LIMIT 1")
    suspend fun getLatestByType(type: RecordType): RecordWithCategory?

    @Transaction
    @Query("SELECT * FROM records ORDER BY happenedAt DESC, id DESC LIMIT 1")
    suspend fun getLatest(): RecordWithCategory?

    @Query("UPDATE records SET accountId = :newId WHERE accountId = :oldId")
    suspend fun reassignAccount(oldId: Long, newId: Long)

    @Query("UPDATE records SET toAccountId = :newId WHERE toAccountId = :oldId")
    suspend fun reassignToAccount(oldId: Long, newId: Long)

    @Query("SELECT photoPath FROM records WHERE photoPath != ''")
    suspend fun allPhotoPaths(): List<String>

    @Query("DELETE FROM records")
    suspend fun deleteAll()

    @Insert
    suspend fun insert(entity: RecordEntity): Long

    @Update
    suspend fun update(entity: RecordEntity)

    @Delete
    suspend fun delete(entity: RecordEntity)
}
