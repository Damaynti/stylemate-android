package app.stylemate.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Таблица вещей.
 *
 * `userId` — чей это гардероб. Без него все аккаунты видели одни и те же вещи.
 */
@Entity(tableName = "clothing_items", indices = [Index("userId")])
data class ClothingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long = 0,
    val name: String,
    /** URI фотографии из Photo Picker; копия файла лежит в filesDir/images. */
    val imageUri: String?,
    val category: String,
    val color: String,
    /** Сезоны через запятую: "SPRING,SUMMER". */
    val seasons: String,
    val style: String,
    /** Имя drawable для демо-вещей. */
    val demoImage: String?,
    val createdAt: Long
)

/** Таблица образов. `userId` — чей это образ. */
@Entity(tableName = "outfits", indices = [Index("userId")])
data class OutfitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long = 0,
    val name: String,
    val description: String,
    val creationDate: Long
)

/** Связь «образ — вещь». При удалении образа или вещи связи уходят автоматически. */
@Entity(
    tableName = "outfit_items",
    foreignKeys = [
        ForeignKey(
            entity = OutfitEntity::class,
            parentColumns = ["id"],
            childColumns = ["outfitId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ClothingItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["clothingItemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("outfitId"), Index("clothingItemId")]
)
data class OutfitItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val outfitId: Long,
    val clothingItemId: Long
)

/** Таблица пользователей: локальная регистрация без сервера. */
@Entity(
    tableName = "users",
    indices = [Index(value = ["login"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Логин в нормализованном виде: без пробелов по краям, в нижнем регистре. */
    val login: String,
    /** Пароль хранится хешем SHA-256 с солью, а не открытым текстом. */
    val passwordHash: String,
    val salt: String,
    val createdAt: Long
)
