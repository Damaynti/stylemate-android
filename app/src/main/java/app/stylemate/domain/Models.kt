package app.stylemate.domain

import androidx.annotation.StringRes
import app.stylemate.R

/**
 * Бизнес-модели приложения. Здесь нет ни Compose, ни Room —
 * только то, с чем работает логика и что видит интерфейс.
 */

/** Категории одежды. Порядок важен: он же порядок фильтров в гардеробе. */
enum class Category(@StringRes val labelRes: Int) {
    TOP(R.string.category_top),
    BOTTOM(R.string.category_bottom),
    SHOES(R.string.category_shoes),
    OUTER(R.string.category_outer),
    ACCESSORY(R.string.category_accessory);

    companion object {
        fun fromKey(key: String): Category = entries.firstOrNull { it.name == key } ?: TOP
    }
}

/**
 * Тип вещи для сборки комплекта.
 *
 * Отдельно от [Category], потому что пользователь раскладывает вещи по пяти
 * категориям-фильтрам, а комплект строится по правилам: платье заменяет
 * верх и низ, но не может стоять рядом с джинсами.
 *
 * В базе не хранится и пользователю не показывается: вычисляется из категории
 * и названия вещи в [ItemKind.detect].
 */
enum class ItemKind(@StringRes val labelRes: Int) {
    TOP(R.string.kind_top),
    DRESS(R.string.kind_dress),
    BOTTOM(R.string.kind_bottom),
    OUTER(R.string.kind_outer),
    SHOES(R.string.kind_shoes),
    ACCESSORY(R.string.kind_accessory);

    companion object {
        /** Слова в названии вещи → тип. Проверяются по порядку, поэтому «платье-рубашка» станет платьем. */
        private val KEYWORDS: List<Pair<ItemKind, List<String>>> = listOf(
            DRESS to listOf("платье", "платьишк", "сарафан", "dress", "комбинезон"),
            OUTER to listOf("куртк", "пальто", "плащ", "пуховик", "бомбер", "пончо", "ветровк",
                "пиджак", "жакет", "тренч", "шуб", "дубленк", "jacket", "coat"),
            BOTTOM to listOf("джинс", "брюки", "шорт", "юбк", "штаны", "чинос", "леггинс", "лосин",
                "pants", "jeans", "trousers", "skirt", "shorts"),
            SHOES to listOf("кроссовк", "туфл", "ботин", "сапог", "сандал", "кед", "лофер", "балетк",
                "мокасин", "шлепанц", "sneaker", "shoe", "boots"),
            ACCESSORY to listOf("сумк", "шарф", "шапк", "кепк", "панам", "ремень", "очки", "перчатк",
                "бейсболк", "украшен", "серьг", "цепочк", "браслет", "часы", "галстук", "bag", "scarf", "hat", "cap")
        )

        /**
         * Определяет тип вещи — только по её собственным данным, без ручных пометок.
         *
         * Категория пользователя — первый фильтр: «Верхняя одежда» и «Обувь»
         * берутся как есть. Внутри «Верх»/«Низ» уточняем по названию, потому что
         * платья в приложении лежат в «Верхе», а пользователь может положить
         * юбку в «Верх» по ошибке.
         */
        fun detect(item: ClothingItem): ItemKind {
            val name = item.name.lowercase()
            val byName = KEYWORDS.firstOrNull { (_, words) -> words.any { name.contains(it) } }?.first

            return when (item.category) {
                Category.OUTER -> OUTER
                Category.SHOES -> SHOES
                Category.ACCESSORY -> ACCESSORY
                Category.BOTTOM -> if (byName == DRESS) DRESS else BOTTOM
                Category.TOP -> when (byName) {
                    // «Верх» с названием платья/юбки — это не верх комплекта
                    DRESS -> DRESS
                    BOTTOM -> BOTTOM
                    SHOES -> SHOES
                    OUTER -> OUTER
                    ACCESSORY -> ACCESSORY
                    else -> TOP
                }
            }
        }
    }
}

/** Сезоны. Вещь может подходить сразу на несколько. */
enum class Season(@StringRes val labelRes: Int) {
    SPRING(R.string.season_spring),
    SUMMER(R.string.season_summer),
    AUTUMN(R.string.season_autumn),
    WINTER(R.string.season_winter),
    DEMI(R.string.season_demi);

    companion object {
        fun fromKey(key: String): Season = entries.firstOrNull { it.name == key } ?: WINTER

        /** Сезон по календарю: март–май весна, июнь–август лето, сентябрь–ноябрь осень, декабрь–февраль зима. */
        fun ofDate(date: java.time.LocalDate): Season = when (date.monthValue) {
            3, 4, 5 -> SPRING
            6, 7, 8 -> SUMMER
            9, 10, 11 -> AUTUMN
            else -> WINTER
        }
    }
}

/** Стили, которые предлагает ИИ-стилист. */
enum class Style(@StringRes val labelRes: Int) {
    CASUAL(R.string.style_casual),
    BUSINESS(R.string.style_business),
    SPORT(R.string.style_sport),
    MINIMAL(R.string.style_minimal);

    companion object {
        fun fromKey(key: String): Style = entries.firstOrNull { it.name == key } ?: CASUAL
    }
}

/** Повод для образа. */
enum class Occasion(@StringRes val labelRes: Int) {
    EVERYDAY(R.string.occasion_everyday),
    WORK(R.string.occasion_work),
    WALK(R.string.occasion_walk),
    PARTY(R.string.occasion_party)
}

/** Цвета: человекочитаемое название и подложка-заглушка, если фото нет. */
enum class ClothingColor(@StringRes val labelRes: Int, val hex: Long) {
    WHITE(R.string.color_white, 0xFFF2EFE9),
    BLACK(R.string.color_black, 0xFF2A2724),
    BEIGE(R.string.color_beige, 0xFFD9C7B0),
    GREY(R.string.color_grey, 0xFFB7B2AC),
    BLUE(R.string.color_blue, 0xFF7C93AE),
    DENIM(R.string.color_denim, 0xFF8CA0BC),
    RED(R.string.color_red, 0xFFB4402F),
    PINK(R.string.color_pink, 0xFFE4B9C4),
    GREEN(R.string.color_green, 0xFF6F7F63),
    BROWN(R.string.color_brown, 0xFF8A6446);

    companion object {
        fun fromKey(key: String): ClothingColor = entries.firstOrNull { it.name == key } ?: WHITE
    }
}

/** Вещь в гардеробе. */
data class ClothingItem(
    val id: Long = 0,
    val name: String,
    /** Локальный URI фотографии; null — фото нет, показываем цветную заглушку. */
    val imageUri: String? = null,
    val category: Category,
    val color: ClothingColor,
    val seasons: List<Season>,
    val style: Style,
    /** Имя drawable из res/drawable для демо-вещей; у пользовательских пусто. */
    val demoImage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** Образ — комплект из вещей. */
data class Outfit(
    val id: Long = 0,
    val name: String,
    val description: String,
    val creationDate: Long = System.currentTimeMillis(),
    /** Заполняется при чтении из базы, для отображения. */
    val items: List<ClothingItem> = emptyList()
)

/** Ошибки и подсказки в одном месте, чтобы UI показывал одинаковый текст. */
/**
 * Тексты сообщений как ссылки на ресурсы (`res/values/strings.xml`).
 *
 * Доменный слой не зависит от Android, поэтому здесь лежат только `@StringRes`
 * идентификаторы — сами слова хранятся в ресурсах, и их можно перевести.
 * Подстановка: `context.getString(Messages.ITEM_SAVED)`.
 */
object Messages {
    @androidx.annotation.StringRes val EMPTY_WARDROBE = app.stylemate.R.string.wardrobe_empty_title
    @androidx.annotation.StringRes val ITEM_SAVED = app.stylemate.R.string.msg_item_saved
    @androidx.annotation.StringRes val ITEM_UPDATED = app.stylemate.R.string.msg_item_updated
    @androidx.annotation.StringRes val ITEM_DELETED = app.stylemate.R.string.msg_item_deleted
    @androidx.annotation.StringRes val OUTFIT_SAVED = app.stylemate.R.string.msg_outfit_saved
    @androidx.annotation.StringRes val OUTFIT_DELETED = app.stylemate.R.string.msg_outfit_deleted
    @androidx.annotation.StringRes val NAME_REQUIRED = app.stylemate.R.string.msg_name_required
    @androidx.annotation.StringRes val NEED_TWO_ITEMS = app.stylemate.R.string.msg_need_two_items
}
