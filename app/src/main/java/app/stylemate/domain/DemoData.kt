package app.stylemate.domain

/**
 * Тестовый аккаунт и его гардероб, которые приложение создаёт при первом запуске.
 *
 * Данные лежат в самом приложении, а не в файле на компьютере: после установки
 * на любом устройстве тестовый вход уже готов и его не нужно ничем наполнять.
 *
 * Картинки вещей — отдельный файл в `res/drawable` на каждую вещь, чтобы
 * фото на экране совпадало с названием.
 */
object DemoData {

    const val LOGIN = "sofi"
    const val PASSWORD = "123456"

    /** Пароль в том же виде, в каком его хранит AuthRepository: SHA-256(соль + пароль). */
    const val SALT = "5f2b9c4e1a7d3e8b6c0f9a2d4b8e7c1a"
    const val PASSWORD_HASH = "d47cf4a7e489085cf6373f5d5a7ab356ae38e1900dc04de6a773c5535fdf765c"

    // ---------- вещи: (название, категория, цвет, сезоны, стиль, файл картинки) ----------
    private data class DemoItem(
        val name: String,
        val category: Category,
        val color: ClothingColor,
        val seasons: List<Season>,
        val style: Style,
        val image: String
    )

    private val demoItems = listOf(
        // --- верх ---
        DemoItem("Белая футболка", Category.TOP, ClothingColor.WHITE,
            listOf(Season.SUMMER, Season.SPRING), Style.CASUAL, "item_tee_white"),
        DemoItem("Чёрная футболка", Category.TOP, ClothingColor.BLACK,
            listOf(Season.SUMMER), Style.CASUAL, "item_tee_black"),
        DemoItem("Свитшот", Category.TOP, ClothingColor.WHITE,
            listOf(Season.AUTUMN, Season.WINTER), Style.MINIMAL, "item_sweatshirt"),
        DemoItem("Белая рубашка оверсайз", Category.TOP, ClothingColor.WHITE,
            listOf(Season.SPRING, Season.AUTUMN), Style.BUSINESS, "item_shirt_white"),
        DemoItem("Синяя рубашка", Category.TOP, ClothingColor.BLUE,
            listOf(Season.SPRING, Season.SUMMER), Style.BUSINESS, "item_shirt_blue"),

        // --- платья ---
        DemoItem("Платье в цветочек", Category.TOP, ClothingColor.PINK,
            listOf(Season.SPRING, Season.SUMMER), Style.CASUAL, "item_dress_floral"),
        DemoItem("Красное платье", Category.TOP, ClothingColor.RED,
            listOf(Season.SUMMER, Season.AUTUMN), Style.MINIMAL, "item_dress_red"),

        // --- низ ---
        DemoItem("Светлые джинсы", Category.BOTTOM, ClothingColor.DENIM,
            listOf(Season.SPRING, Season.SUMMER, Season.WINTER), Style.CASUAL, "item_jeans"),
        DemoItem("Бежевые брюки", Category.BOTTOM, ClothingColor.BEIGE,
            listOf(Season.SPRING, Season.AUTUMN, Season.WINTER), Style.BUSINESS, "item_trousers_beige"),
        DemoItem("Джинсы", Category.BOTTOM, ClothingColor.DENIM,
            listOf(Season.SPRING, Season.SUMMER), Style.CASUAL, "item_jeans_dark"),
        DemoItem("Чёрная юбка-миди", Category.BOTTOM, ClothingColor.BLACK,
            listOf(Season.AUTUMN, Season.WINTER), Style.BUSINESS, "item_skirt_black"),

        // --- верхняя одежда ---
        DemoItem("Тёмная джинсовая куртка", Category.OUTER, ClothingColor.DENIM,
            listOf(Season.AUTUMN, Season.SPRING), Style.CASUAL, "item_jacket_denim"),
        DemoItem("Бежевое пончо", Category.OUTER, ClothingColor.BEIGE,
            listOf(Season.AUTUMN, Season.WINTER), Style.MINIMAL, "item_poncho"),
        DemoItem("Голубое пальто", Category.OUTER, ClothingColor.BLUE,
            listOf(Season.AUTUMN, Season.WINTER), Style.BUSINESS, "item_coat_blue"),
        DemoItem("Терракотовый бомбер", Category.OUTER, ClothingColor.RED,
            listOf(Season.SPRING, Season.AUTUMN), Style.SPORT, "item_bomber"),

        // --- обувь ---
        DemoItem("Белые кроссовки", Category.SHOES, ClothingColor.WHITE,
            listOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), Style.CASUAL, "item_sneaker_white"),
        DemoItem("Красные кроссовки", Category.SHOES, ClothingColor.RED,
            listOf(Season.SUMMER, Season.AUTUMN), Style.SPORT, "item_sneaker_red"),
        DemoItem("Чёрные ботинки", Category.SHOES, ClothingColor.BLACK,
            listOf(Season.AUTUMN, Season.WINTER), Style.CASUAL, "item_boots_black"),
        DemoItem("Туфли с принтом", Category.SHOES, ClothingColor.BLUE,
            listOf(Season.SPRING, Season.SUMMER), Style.BUSINESS, "item_heels_print"),

        // --- аксессуары ---
        DemoItem("Сумка", Category.ACCESSORY, ClothingColor.BROWN,
            listOf(Season.AUTUMN, Season.WINTER), Style.MINIMAL, "item_bag"),
        DemoItem("Красная сумка", Category.ACCESSORY, ClothingColor.RED,
            listOf(Season.SPRING, Season.SUMMER), Style.CASUAL, "item_bag_red"),
        DemoItem("Зимний шарф", Category.ACCESSORY, ClothingColor.GREY,
            listOf(Season.WINTER), Style.CASUAL, "item_scarf")
    )

    val items: List<ClothingItem> = demoItems.map { d ->
        ClothingItem(
            name = d.name,
            category = d.category,
            color = d.color,
            seasons = d.seasons,
            style = d.style,
            demoImage = d.image
        )
    }

    /** Индексы вещей в [items] для демо-образов. */
    private val everyDay = listOf(0, 7, 15)              // футболка, джинсы, белые кроссовки
    private val office = listOf(3, 8, 18)                // рубашка, бежевые брюки, туфли
    private val winterWalk = listOf(2, 10, 13, 21, 15)   // свитшот, юбка-миди, пальто, шарф, кроссовки
    private val summerEvening = listOf(6, 18)            // красное платье, туфли
    private val springCasual = listOf(11, 4, 9, 16)      // джинсовая куртка, рубашка, джинсы, красные кроссовки

    val outfits: List<Triple<String, String, List<Int>>> = listOf(
        Triple("Повседневный день", "Футболка, джинсы и кроссовки — на учёбу и прогулку", everyDay),
        Triple("Офисный образ", "Рубашка, бежевые брюки и туфли — на работу", office),
        Triple("Зимняя прогулка", "Свитшот, юбка-миди, пальто, шарф и кроссовки", winterWalk),
        Triple("Летний вечер", "Красное платье и туфли — на свидание", summerEvening),
        Triple("Весенний casual", "Джинсовая куртка, синяя рубашка, джинсы и красные кроссовки", springCasual)
    )
}
