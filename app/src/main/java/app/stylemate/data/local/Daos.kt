package app.stylemate.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClothingDao {

    /** Вещи одного аккаунта: у каждого пользователя свой гардероб. */
    @Query("SELECT * FROM clothing_items WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeAll(userId: Long): Flow<List<ClothingItemEntity>>

    @Query("SELECT * FROM clothing_items WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun getAllOnce(userId: Long): List<ClothingItemEntity>

    @Query("SELECT * FROM clothing_items WHERE id = :id AND userId = :userId")
    suspend fun byId(id: Long, userId: Long): ClothingItemEntity?

    @Query("SELECT COUNT(*) FROM clothing_items WHERE userId = :userId")
    suspend fun count(userId: Long): Int

    /** Все вещи без разделения по аккаунтам — нужно только для переноса старых данных. */
    @Query("SELECT * FROM clothing_items")
    suspend fun getAllForMigration(): List<ClothingItemEntity>

    @Query("UPDATE clothing_items SET userId = :userId WHERE id = :id")
    suspend fun assignOwner(id: Long, userId: Long)

    // ABORT, а не REPLACE: REPLACE удаляет строку и каскадом уносит связи
    // из outfit_items, даже если мы просто хотели обновить вещь.
    @Insert
    suspend fun insert(item: ClothingItemEntity): Long

    @Update
    suspend fun update(item: ClothingItemEntity)

    @Delete
    suspend fun delete(item: ClothingItemEntity)
}

@Dao
interface OutfitDao {

    @Query("SELECT * FROM outfits WHERE userId = :userId ORDER BY creationDate DESC")
    fun observeAll(userId: Long): Flow<List<OutfitEntity>>

    @Query("SELECT * FROM outfits WHERE id = :id AND userId = :userId")
    suspend fun byId(id: Long, userId: Long): OutfitEntity?

    @Query("SELECT * FROM outfits")
    suspend fun getAllForMigration(): List<OutfitEntity>

    @Query("UPDATE outfits SET userId = :userId WHERE id = :id")
    suspend fun assignOwner(id: Long, userId: Long)

    @Insert
    suspend fun insert(outfit: OutfitEntity): Long

    @Query("UPDATE outfits SET name = :name, description = :description WHERE id = :id")
    suspend fun update(id: Long, name: String, description: String)

    @Query("DELETE FROM outfits WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT clothingItemId FROM outfit_items WHERE outfitId = :outfitId")
    suspend fun itemIdsFor(outfitId: Long): List<Long>

    @Insert
    suspend fun insertLinks(links: List<OutfitItemEntity>)

    @Query("DELETE FROM outfit_items WHERE outfitId = :outfitId")
    suspend fun clearLinks(outfitId: Long)

    /** Собрать образ: шапка + связи. Всё в одной транзакции, чтобы не было «полуобразов». */
    @Transaction
    suspend fun saveOutfit(outfit: OutfitEntity, itemIds: List<Long>): Long {
        val id = if (outfit.id == 0L) {
            insert(outfit)
        } else {
            update(outfit.id, outfit.name, outfit.description)
            clearLinks(outfit.id)
            outfit.id
        }
        insertLinks(itemIds.map { OutfitItemEntity(outfitId = id, clothingItemId = it) })
        return id
    }
}

@Dao
interface LinkDao {
    @Query("SELECT * FROM outfit_items")
    fun observeAll(): Flow<List<OutfitItemEntity>>

    /**
     * Убирает вещь из всех образов.
     *
     * Внешний ключ в базе и так удалил бы связи каскадом, но это происходит
     * неявно и только в настоящей базе. Явный запрос делает поведение
     * одинаковым везде — и его проверяет тест.
     */
    @Query("DELETE FROM outfit_items WHERE clothingItemId = :itemId")
    suspend fun deleteForItem(itemId: Long)
}

@Dao
interface UserDao {

    /** Логин занят? Сравнение идёт по нормализованному (нижний регистр) значению. */
    @Query("SELECT COUNT(*) FROM users WHERE login = :login")
    suspend fun countByLogin(login: String): Int

    /** Поиск пользователя для входа. */
    @Query("SELECT * FROM users WHERE login = :login LIMIT 1")
    suspend fun byLogin(login: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int
}
