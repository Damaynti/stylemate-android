package app.stylemate.domain

/**
 * Демо-гардероб: показывается один раз при первом запуске, чтобы приложение
 * не открывалось пустым на защите. Фотографии лежат в res/drawable.
 */
object DemoData {

    val items: List<ClothingItem> = listOf(
        ClothingItem(name = "Белая футболка", demoImage = "tee_white", category = Category.TOP,
            color = ClothingColor.WHITE, seasons = listOf(Season.SUMMER, Season.SPRING), style = Style.CASUAL),
        ClothingItem(name = "Кашемировый свитшот", demoImage = "sweatshirt_white", category = Category.TOP,
            color = ClothingColor.WHITE, seasons = listOf(Season.AUTUMN, Season.WINTER), style = Style.MINIMAL),
        ClothingItem(name = "Чёрная футболка", demoImage = "tee_black", category = Category.TOP,
            color = ClothingColor.BLACK, seasons = listOf(Season.SUMMER), style = Style.CASUAL),
        ClothingItem(name = "Белая рубашка оверсайз", demoImage = "shirt_white", category = Category.TOP,
            color = ClothingColor.WHITE, seasons = listOf(Season.SPRING, Season.AUTUMN), style = Style.BUSINESS),
        ClothingItem(name = "Тёмная джинсовая куртка", demoImage = "jacket_denim_dark", category = Category.OUTER,
            color = ClothingColor.DENIM, seasons = listOf(Season.AUTUMN, Season.SPRING), style = Style.CASUAL),
        ClothingItem(name = "Бежевое пончо", demoImage = "coat_camel", category = Category.OUTER,
            color = ClothingColor.BEIGE, seasons = listOf(Season.AUTUMN, Season.WINTER), style = Style.MINIMAL),
        ClothingItem(name = "Голубое пальто", demoImage = "coat_blue", category = Category.OUTER,
            color = ClothingColor.BLUE, seasons = listOf(Season.AUTUMN, Season.WINTER), style = Style.BUSINESS),
        ClothingItem(name = "Терракотовый бомбер", demoImage = "bomber", category = Category.OUTER,
            color = ClothingColor.RED, seasons = listOf(Season.SPRING, Season.AUTUMN), style = Style.SPORT),
        // Джинсы, брюки и белые кроссовки специально всесезонные: иначе зимой
        // в демо-гардеробе не нашлось бы ни низа, ни обуви для комплекта.
        ClothingItem(name = "Светлые джинсы", demoImage = "jeans_denim", category = Category.BOTTOM,
            color = ClothingColor.DENIM, seasons = listOf(Season.SPRING, Season.SUMMER, Season.WINTER), style = Style.CASUAL),
        ClothingItem(name = "Бежевые брюки", demoImage = "trousers_beige", category = Category.BOTTOM,
            color = ClothingColor.BEIGE, seasons = listOf(Season.SPRING, Season.AUTUMN, Season.WINTER), style = Style.BUSINESS),
        ClothingItem(name = "Белые кроссовки", demoImage = "sneaker_white", category = Category.SHOES,
            color = ClothingColor.WHITE, seasons = listOf(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.WINTER), style = Style.CASUAL),
        ClothingItem(name = "Красные кроссовки", demoImage = "sneaker_red", category = Category.SHOES,
            color = ClothingColor.RED, seasons = listOf(Season.SUMMER, Season.AUTUMN), style = Style.SPORT),
        ClothingItem(name = "Туфли с принтом", demoImage = "heels_print", category = Category.SHOES,
            color = ClothingColor.BLUE, seasons = listOf(Season.SPRING, Season.SUMMER), style = Style.BUSINESS),
        ClothingItem(name = "Чёрная сумка", demoImage = "bag_black", category = Category.ACCESSORY,
            color = ClothingColor.BLACK, seasons = listOf(Season.AUTUMN, Season.WINTER), style = Style.MINIMAL),
        ClothingItem(name = "Красная сумка", demoImage = "bag_red", category = Category.ACCESSORY,
            color = ClothingColor.RED, seasons = listOf(Season.SPRING, Season.SUMMER), style = Style.CASUAL),
        ClothingItem(name = "Шерстяной шарф", demoImage = "winter_scarf", category = Category.ACCESSORY,
            color = ClothingColor.GREY, seasons = listOf(Season.AUTUMN, Season.WINTER), style = Style.CASUAL),
        ClothingItem(name = "Платье в цветах", demoImage = "dress_floral", category = Category.TOP,
            color = ClothingColor.PINK, seasons = listOf(Season.SUMMER), style = Style.CASUAL),
        ClothingItem(name = "Красное платье", demoImage = "dress_red", category = Category.TOP,
            color = ClothingColor.RED, seasons = listOf(Season.SUMMER, Season.AUTUMN), style = Style.MINIMAL)
    )

    /** Индексы вещей в [items] для демо-образов. */
    private val cozy = listOf(5, 8, 10, 13)      // пончо, джинсы, кроссовки, сумка
    private val office = listOf(3, 9, 10, 13)    // рубашка, брюки, кроссовки, сумка
    private val walk = listOf(7, 0, 8, 11)       // бомбер, футболка, джинсы, красные кроссовки

    val outfits: List<Pair<String, List<Int>>> = listOf(
        "Тёплый минимализм" to cozy,
        "Белая рубашка и бежевые брюки" to office,
        "Бомбер и джинсы" to walk
    )
}
