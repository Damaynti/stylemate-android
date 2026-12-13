package app.stylemate.data

import android.content.Context
import android.net.Uri
import app.stylemate.data.local.ClothingDao
import app.stylemate.data.local.ClothingItemEntity
import app.stylemate.data.local.LinkDao
import app.stylemate.data.local.OutfitDao
import app.stylemate.data.local.OutfitEntity
import app.stylemate.data.local.StyleMateDatabase
import app.stylemate.domain.ClothingColor
import app.stylemate.domain.ClothingItem
import app.stylemate.domain.Category
import app.stylemate.domain.DemoData
import app.stylemate.domain.Outfit
import app.stylemate.domain.Season
import app.stylemate.domain.Style
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File

/**
 * Единственное место, где данные превращаются из сущностей Room в доменные модели.
 * ViewModel работает только с репозиторием, а не с DAO напрямую.
 */
class WardrobeRepository(
    private val context: Context,
    /** Хранилища можно подменить в тесте: тогда ни Android, ни Room не нужны. */
    private val clothingDao: ClothingDao = StyleMateDatabase.get(context).clothingDao(),
    private val outfitDao: OutfitDao = StyleMateDatabase.get(context).outfitDao(),
    private val linkDao: LinkDao = StyleMateDatabase.get(context).linkDao()
) {

    /**
     * Флаг «демо-данные уже показывали»: не даёт засеять гардероб повторно.
     *
     * Читается лениво: репозиторий можно создать в тесте без Android,
     * если демо-данные в этом тесте не нужны.
     */
    private val prefs by lazy { context.getSharedPreferences("stylemate_prefs", Context.MODE_PRIVATE) }

    // ---------- вещи ----------

    val items: Flow<List<ClothingItem>> = clothingDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun itemById(id: Long): ClothingItem? = clothingDao.byId(id)?.toDomain()

    /** Одноразовое чтение всего гардероба — для подбора образа, когда Flow ещё не отдал значение. */
    suspend fun allItemsOnce(): List<ClothingItem> = clothingDao.getAllOnce().map { it.toDomain() }

    /**
     * Первый запуск: заполняем гардероб демо-вещами и образами.
     *
     * Флаг в SharedPreferences важен: гардероб засевается один раз. Без него
     * после удаления всех вещей демо-данные появлялись бы при следующем запуске.
     */
    suspend fun seedIfEmpty() {
        if (prefs.getBoolean(KEY_DEMO_SEEDED, false)) return
        if (clothingDao.count() > 0) {
            prefs.edit().putBoolean(KEY_DEMO_SEEDED, true).apply()
            return
        }
        val ids = DemoData.items.map { clothingDao.insert(it.toEntity()) }
        DemoData.outfits.forEach { (name, positions) ->
            val itemIds = positions.mapNotNull { ids.getOrNull(it) }
            if (itemIds.isNotEmpty()) {
                outfitDao.saveOutfit(
                    OutfitEntity(name = name, description = context.getString(app.stylemate.R.string.demo_outfit_description), creationDate = System.currentTimeMillis()),
                    itemIds
                )
            }
        }
        prefs.edit().putBoolean(KEY_DEMO_SEEDED, true).apply()
    }

    suspend fun addItem(item: ClothingItem): Long = clothingDao.insert(item.toEntity())

    /** Обновляет вещь и удаляет старый файл фото, если он был заменён. */
    suspend fun updateItem(item: ClothingItem) {
        val oldImage = clothingDao.byId(item.id)?.imageUri
        clothingDao.update(item.toEntity())
        if (oldImage != null && oldImage != item.imageUri) deleteImageFile(oldImage)
    }

    suspend fun deleteItem(id: Long) {
        clothingDao.byId(id)?.let { entity ->
            // удаляем и скопированный файл фото, чтобы не копить мусор
            entity.imageUri?.let { uri -> deleteImageFile(uri) }
            // и убираем вещь из образов, где она стояла
            linkDao.deleteForItem(id)
            clothingDao.delete(entity)
        }
    }

    // ---------- образы ----------

    val outfits: Flow<List<Outfit>> = combine(
        outfitDao.observeAll(),
        linkDao.observeAll(),
        clothingDao.observeAll()
    ) { outfitList, links, itemList ->
        val byId = itemList.map { it.toDomain() }.associateBy { it.id }
        val linksByOutfit = links.groupBy({ it.outfitId }, { it.clothingItemId })
        outfitList.map { outfit ->
            Outfit(
                id = outfit.id,
                name = outfit.name,
                description = outfit.description,
                creationDate = outfit.creationDate,
                items = linksByOutfit[outfit.id].orEmpty().mapNotNull { byId[it] }
            )
        }
    }

    suspend fun outfitById(id: Long): Outfit? {
        val entity = outfitDao.byId(id) ?: return null
        val items = outfitDao.itemIdsFor(id).mapNotNull { clothingDao.byId(it)?.toDomain() }
        return Outfit(entity.id, entity.name, entity.description, entity.creationDate, items)
    }

    suspend fun saveOutfit(name: String, description: String, itemIds: List<Long>, existingId: Long = 0): Long {
        val entity = OutfitEntity(
            id = existingId,
            name = name,
            description = description,
            creationDate = System.currentTimeMillis()
        )
        return outfitDao.saveOutfit(entity, itemIds)
    }

    suspend fun deleteOutfit(id: Long) = outfitDao.deleteById(id)

    suspend fun firstOutfit(): Outfit? = outfits.first().firstOrNull()

    // ---------- фотографии ----------

    /**
     * Копирует выбранное фото во внутреннее хранилище приложения.
     * Так URI не «ломается», когда Photo Picker закрывается, и фото
     * остаётся доступным после перезапуска приложения.
     */
    suspend fun copyImageToInternal(uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "images").apply { mkdirs() }
            val target = File(dir, "item_${System.currentTimeMillis()}.jpg")
            val copied = context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
                true
            } ?: false
            if (!copied || target.length() == 0L) {
                // пустой файл (камера отменена или не записала данные) не сохраняем
                target.delete()
                return null
            }
            Uri.fromFile(target).toString()
        } catch (e: Exception) {
            null
        }
    }

    private fun deleteImageFile(uriString: String) {
        try {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") File(uri.path ?: return).delete()
        } catch (_: Exception) {
            // файла нет — ничего страшного
        }
    }

    private companion object {
        const val KEY_DEMO_SEEDED = "demo_seeded"
    }
}

// ---------- преобразования ----------

private fun ClothingItemEntity.toDomain() = ClothingItem(
    id = id,
    name = name,
    imageUri = imageUri,
    category = Category.fromKey(category),
    color = ClothingColor.fromKey(color),
    seasons = if (seasons.isBlank()) emptyList() else seasons.split(",").map { Season.fromKey(it.trim()) },
    style = Style.fromKey(style),
    demoImage = demoImage,
    createdAt = createdAt
)

private fun ClothingItem.toEntity() = ClothingItemEntity(
    id = id,
    name = name,
    imageUri = imageUri,
    category = category.name,
    color = color.name,
    seasons = seasons.joinToString(",") { it.name },
    style = style.name,
    demoImage = demoImage,
    createdAt = createdAt
)
