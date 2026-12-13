package app.stylemate.data

import app.stylemate.data.local.ClothingDao
import app.stylemate.data.local.ClothingItemEntity
import app.stylemate.data.local.OutfitDao
import app.stylemate.data.local.OutfitEntity
import app.stylemate.data.local.LinkDao
import app.stylemate.data.local.OutfitItemEntity
import app.stylemate.data.local.UserDao
import app.stylemate.data.local.UserEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/*
 * Хранилища в памяти для тестов.
 *
 * Почему не Room: настоящая база в unit-тесте требует Android (Robolectric или
 * эмулятор), а проверяем мы логику — вход, регистрацию, добавление вещей и образов.
 * Поэтому тесты подставляют те же самые методы DAO, только списком в памяти.
 * Сами DAO при этом не меняются: если добавить в них метод, компилятор сразу
 * укажет на фейк, который надо обновить.
 */

/** Замена ClothingDao: вещи в списке, id выдаётся по счётчику. */
class FakeClothingDao : ClothingDao {
    private val state = MutableStateFlow<List<ClothingItemEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(userId: Long): Flow<List<ClothingItemEntity>> =
        state.map { list -> list.filter { it.userId == userId }.sortedByDescending { it.createdAt } }

    override suspend fun getAllOnce(userId: Long): List<ClothingItemEntity> =
        state.value.filter { it.userId == userId }.sortedByDescending { it.createdAt }

    override suspend fun byId(id: Long, userId: Long): ClothingItemEntity? =
        state.value.firstOrNull { it.id == id && it.userId == userId }

    override suspend fun count(userId: Long): Int = state.value.count { it.userId == userId }

    override suspend fun getAllForMigration(): List<ClothingItemEntity> = state.value

    override suspend fun assignOwner(id: Long, userId: Long) {
        state.value = state.value.map { if (it.id == id) it.copy(userId = userId) else it }
    }

    override suspend fun insert(item: ClothingItemEntity): Long {
        val id = nextId++
        state.value = state.value + item.copy(id = id)
        return id
    }

    override suspend fun update(item: ClothingItemEntity) {
        state.value = state.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun delete(item: ClothingItemEntity) {
        state.value = state.value.filterNot { it.id == item.id }
    }
}

/**
 * Замена OutfitDao: образы и связи «образ — вещь» в памяти.
 *
 * В настоящей базе образы и связи лежат в разных DAO, а в тесте они делят один
 * список связей: так удаление вещи видно и со стороны образа, и со стороны LinkDao.
 */
class FakeOutfitDao(private val links: FakeLinkDao = FakeLinkDao()) : OutfitDao {
    private val outfits = MutableStateFlow<List<OutfitEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(userId: Long): Flow<List<OutfitEntity>> =
        outfits.map { list -> list.filter { it.userId == userId } }

    override suspend fun byId(id: Long, userId: Long): OutfitEntity? =
        outfits.value.firstOrNull { it.id == id && it.userId == userId }

    override suspend fun getAllForMigration(): List<OutfitEntity> = outfits.value

    override suspend fun assignOwner(id: Long, userId: Long) {
        outfits.value = outfits.value.map { if (it.id == id) it.copy(userId = userId) else it }
    }

    override suspend fun insert(outfit: OutfitEntity): Long {
        val id = nextId++
        outfits.value = outfits.value + outfit.copy(id = id)
        return id
    }

    override suspend fun update(id: Long, name: String, description: String) {
        outfits.value = outfits.value.map {
            if (it.id == id) it.copy(name = name, description = description) else it
        }
    }

    override suspend fun deleteById(id: Long) {
        outfits.value = outfits.value.filterNot { it.id == id }
        links.removeOutfit(id)
    }

    override suspend fun itemIdsFor(outfitId: Long): List<Long> = links.itemIdsFor(outfitId)

    override suspend fun insertLinks(links: List<OutfitItemEntity>) {
        this.links.add(links)
    }

    override suspend fun clearLinks(outfitId: Long) = links.removeOutfit(outfitId)
}

/** Замена UserDao: пользователи в памяти. */
class FakeUserDao : UserDao {
    private val users = mutableListOf<UserEntity>()
    private var nextId = 1L

    override suspend fun countByLogin(login: String): Int = users.count { it.login == login }

    override suspend fun byLogin(login: String): UserEntity? = users.firstOrNull { it.login == login }

    override suspend fun insert(user: UserEntity): Long {
        // как и уникальный индекс в базе: второй такой логин не записывается
        if (users.any { it.login == user.login }) error("login already exists: ${user.login}")
        val id = nextId++
        users += user.copy(id = id)
        return id
    }

    override suspend fun count(): Int = users.size
}

/**
 * Замена LinkDao: связи «образ — вещь» в памяти.
 *
 * Тест «удалённая вещь исчезает из образов» проверяет, что репозиторий сам
 * убирает связи, а не полагается на каскадное удаление внутри SQLite.
 */
class FakeLinkDao : LinkDao {
    private val links = MutableStateFlow<List<OutfitItemEntity>>(emptyList())

    override fun observeAll(): Flow<List<OutfitItemEntity>> = links

    override suspend fun deleteForItem(itemId: Long) {
        links.value = links.value.filterNot { it.clothingItemId == itemId }
    }

    /** Сколько связей всего — для проверок в тестах. */
    val count: Int get() = links.value.size

    suspend fun add(newLinks: List<OutfitItemEntity>) {
        links.value = links.value + newLinks
    }

    suspend fun itemIdsFor(outfitId: Long): List<Long> =
        links.value.filter { it.outfitId == outfitId }.map { it.clothingItemId }

    suspend fun removeOutfit(outfitId: Long) {
        links.value = links.value.filterNot { it.outfitId == outfitId }
    }
}

/**
 * Контекст, который нужен репозиторию только для SharedPreferences.
 *
 * Настоящий Context в unit-тесте недоступен, а демо-данные в этих тестах
 * не засеваются, поэтому достаточно пустой заглушки.
 */
object ContextForTests : android.content.ContextWrapper(null)

/** Аккаунт, от имени которого работают тесты гардероба и образов. */
const val TEST_USER_ID: Long = 1L
