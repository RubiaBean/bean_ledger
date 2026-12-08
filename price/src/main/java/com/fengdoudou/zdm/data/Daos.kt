package com.fengdoudou.zdm.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products")
    suspend fun snapshot(): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun count(): Int

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun get(id: Long): ProductEntity?

    @Insert
    suspend fun insert(entity: ProductEntity): Long

    @Update
    suspend fun update(entity: ProductEntity)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM products WHERE sample = 1")
    suspend fun deleteSamples()
}

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes")
    fun observeAll(): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes")
    suspend fun snapshot(): List<QuoteEntity>

    @Insert
    suspend fun insert(entity: QuoteEntity): Long

    @Insert
    suspend fun insertAll(entities: List<QuoteEntity>)

    @Update
    suspend fun update(entity: QuoteEntity)

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM quotes WHERE productId = :productId")
    suspend fun deleteForProduct(productId: Long)

    @Query("DELETE FROM quotes WHERE productId IN (SELECT id FROM products WHERE sample = 1)")
    suspend fun deleteSampleQuotes()
}

@Dao
interface CouponDao {
    @Query("SELECT * FROM coupons")
    fun observeAll(): Flow<List<CouponEntity>>

    @Query("SELECT * FROM coupons")
    suspend fun snapshot(): List<CouponEntity>

    @Insert
    suspend fun insert(entity: CouponEntity): Long

    @Query("DELETE FROM coupons WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM coupons WHERE productId IN (SELECT id FROM products WHERE sample = 1)")
    suspend fun deleteSampleCoupons()
}
