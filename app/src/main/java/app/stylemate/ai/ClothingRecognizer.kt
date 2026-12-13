package app.stylemate.ai

import app.stylemate.domain.ClothingColor
import app.stylemate.domain.Category

/** Предположение распознавания: категория, цвет и уверенность. */
data class RecognitionResult(
    val category: Category,
    val color: ClothingColor,
    /** 0..100 */
    val confidence: Int,
    /** Откуда получен результат — для честной подписи в интерфейсе. */
    @androidx.annotation.StringRes val sourceRes: Int
)

/**
 * Распознавание вещи по фотографии.
 *
 * Сейчас реализация — [LocalHeuristicRecognizer]: она НЕ нейросеть, а подсказка
 * по среднему цвету снимка и по названию. Интерфейс отдельный, поэтому сюда можно
 * поставить ML Kit, TFLite-модель или запрос к серверу, не трогая экран.
 */
interface ClothingRecognizer {
    /** true — подсказка без ИИ; экран так и подписывает результат. */
    val isHeuristic: Boolean
    suspend fun recognize(imageUri: String, nameHint: String): RecognitionResult?
}

/**
 * Простая эвристика: категория — по словам в названии, цвет — по среднему тону фото.
 * Никакой нейросети здесь нет.
 */
class LocalHeuristicRecognizer(
    private val averageColorOf: (String) -> Int?
) : ClothingRecognizer {

    override val isHeuristic: Boolean = true

    private val categoryWords = mapOf(
        Category.TOP to listOf("футболк", "рубашк", "блуз", "свитшот", "худи", "лонгслив", "платье", "топ", "свитер"),
        Category.BOTTOM to listOf("джинс", "брюки", "шорты", "юбка", "штаны", "костюм"),
        Category.SHOES to listOf("кроссовк", "туфли", "ботинк", "сапог", "сандал", "кеды"),
        Category.OUTER to listOf("куртк", "пальто", "пончо", "бомбер", "плащ", "пуховик", "ветровк"),
        Category.ACCESSORY to listOf("сумк", "шарф", "шапк", "ремень", "очки", "перчатк")
    )

    override suspend fun recognize(imageUri: String, nameHint: String): RecognitionResult? {
        val lower = nameHint.lowercase()

        val category = categoryWords.entries
            .firstOrNull { entry -> entry.value.any { lower.contains(it) } }
            ?.key ?: Category.TOP
        val categoryKnown = categoryWords.values.any { words -> words.any { lower.contains(it) } }

        val rgb = averageColorOf(imageUri)
        val color = rgb?.let { guessColor(it) } ?: ClothingColor.WHITE
        val colorKnown = rgb != null

        val confidence = when {
            categoryKnown && colorKnown -> 70
            categoryKnown || colorKnown -> 55
            else -> 40
        }

        return RecognitionResult(
            category = category,
            color = color,
            confidence = confidence,
            sourceRes = app.stylemate.R.string.recognizer_source
        )
    }

    /** Грубая классификация среднего цвета в палитру приложения. */
    private fun guessColor(rgb: Int): ClothingColor {
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val brightness = (r + g + b) / 3
        val saturation = if (max == 0) 0 else (max - min) * 100 / max

        return when {
            brightness > 215 -> ClothingColor.WHITE
            brightness < 60 -> ClothingColor.BLACK
            saturation < 12 -> ClothingColor.GREY
            saturation < 22 && brightness > 170 -> ClothingColor.BEIGE
            r > b + 30 && r > g + 20 && brightness > 150 -> ClothingColor.BROWN
            r > g && r > b && saturation > 35 -> ClothingColor.RED
            b > r + 25 && brightness > 170 -> ClothingColor.DENIM
            b > r && b > g -> ClothingColor.BLUE
            g > r && g > b -> ClothingColor.GREEN
            r > 180 && b > 150 -> ClothingColor.PINK
            else -> ClothingColor.BEIGE
        }
    }
}
