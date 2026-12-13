package app.stylemate.ai

import androidx.annotation.StringRes
import app.stylemate.R
import app.stylemate.domain.Category
import app.stylemate.domain.ClothingColor
import app.stylemate.domain.ClothingItem
import app.stylemate.domain.ItemKind
import app.stylemate.domain.Occasion
import app.stylemate.domain.Season
import app.stylemate.domain.Style
import java.time.LocalDate
import kotlin.random.Random

/**
 * Запрос к стилисту. Собирается экраном и передаётся в [OutfitSuggester].
 * Свободный текст учитывается простыми правилами (см. [LocalRuleBasedSuggester]),
 * но интерфейс уже готов принять его как prompt для настоящей модели.
 */
data class SuggestRequest(
    val occasion: Occasion,
    val style: Style,
    val note: String = "",
    /** Сезон, для которого собираем образ; по умолчанию — текущий по календарю. */
    val season: Season = Season.ofDate(LocalDate.now())
)

/** Одна вещь в предложенном комплекте. */
data class SuggestedSlot(val category: Category, val item: ClothingItem)

/** Одна причина выбора: ссылка на строковый ресурс и аргументы подстановки. */
data class Reason(@StringRes val resId: Int, val args: List<Any> = emptyList())

/**
 * Аргумент причины, который сам является строковым ресурсом
 * (название сезона, стиля, цвета). UI переводит его перед подстановкой,
 * поэтому в русскую фразу не попадают имена enum вроде `AUTUMN`.
 */
data class ResArg(@StringRes val resId: Int)

/** Список строковых ресурсов, которые UI склеит через запятую. */
data class ResListArg(val ids: List<Int>)

/** Результат подбора: комплект, оценка и честное объяснение. */
data class Suggestion(
    /** Название комплекта — ссылка на строковый ресурс и аргументы. */
    @StringRes val nameRes: Int,
    val nameArgs: List<Any> = emptyList(),
    val slots: List<SuggestedSlot>,
    /** 0..100 — насколько набор соответствует запросу (повод, стиль, цвета, сезон). */
    val matchPercent: Int,
    /**
     * Причины выбора — по реальным свойствам вещей, без выдуманных аргументов.
     * Каждая причина — пара «ресурс строки + аргументы»: алгоритм не хранит
     * готовый русский текст, его собирает интерфейс.
     */
    val reasons: List<Reason>
)

/**
 * Абстракция подбора образов.
 *
 * Реализаций может быть несколько: сейчас — правила по гардеробу ([LocalRuleBasedSuggester]).
 * Позже сюда добавляется [RemoteAiSuggester], который обращается к внешней модели через
 * собственный backend. Ключи API никогда не хранятся в приложении: Android-клиент знает
 * только адрес своего сервера-прокси.
 */
interface OutfitSuggester {
    /** true, если подбор идёт без нейросети (для честной подписи в интерфейсе). */
    val isLocal: Boolean
    suspend fun suggest(request: SuggestRequest, wardrobe: List<ClothingItem>, attempt: Int = 0): Suggestion?
}

/**
 * Локальный алгоритм: стиль вещи, повод, сезонность и сочетание цветов.
 * Это НЕ генеративная модель — интерфейс так и подписывает результат.
 *
 * Правила сборки комплекта (главное, что даёт «нормальные» образы):
 * 1. Комплект всегда строится по схеме: [верх + низ] ИЛИ [платье] + обувь
 *    + необязательные верхняя одежда и аксессуар.
 * 2. Платье и низ вместе не ставятся: если выбран вариант с платьем,
 *    категория «Низ» из комплекта исключается, и наоборот.
 * 3. Обувь обязательна: без неё комплект не предлагается.
 * 4. Нет ни платья, ни низа с верхом — комплект не предлагается (лучше
 *    честное «не хватает вещей», чем образ из кофты, кед и шапки).
 * 5. Верхняя одежда добавляется, только если её сезон совпадает с сезоном образа.
 * 6. Все вещи в комплекте должны подходить к сезону (или быть «Межсезоньем»).
 */
class LocalRuleBasedSuggester(private val random: Random = Random.Default) : OutfitSuggester {

    override val isLocal: Boolean = true

    /** Насколько стиль вещи уместен для выбранного стиля образа (0..1). */
    private val styleWeight: Map<Style, Map<Style, Double>> = mapOf(
        Style.CASUAL to mapOf(Style.CASUAL to 1.0, Style.SPORT to 0.5, Style.MINIMAL to 0.6, Style.BUSINESS to 0.3),
        Style.BUSINESS to mapOf(Style.BUSINESS to 1.0, Style.MINIMAL to 0.7, Style.CASUAL to 0.3, Style.SPORT to 0.0),
        Style.SPORT to mapOf(Style.SPORT to 1.0, Style.CASUAL to 0.6, Style.MINIMAL to 0.3, Style.BUSINESS to 0.0),
        Style.MINIMAL to mapOf(Style.MINIMAL to 1.0, Style.BUSINESS to 0.6, Style.CASUAL to 0.5, Style.SPORT to 0.2)
    )

    /** Нужная «торжественность» вещи под повод. */
    private val occasionWeight: Map<Occasion, Map<Style, Double>> = mapOf(
        Occasion.EVERYDAY to mapOf(Style.CASUAL to 1.0, Style.MINIMAL to 0.8, Style.SPORT to 0.6, Style.BUSINESS to 0.5),
        Occasion.WORK to mapOf(Style.BUSINESS to 1.0, Style.MINIMAL to 0.8, Style.CASUAL to 0.4, Style.SPORT to 0.1),
        Occasion.WALK to mapOf(Style.SPORT to 1.0, Style.CASUAL to 0.9, Style.MINIMAL to 0.5, Style.BUSINESS to 0.2),
        Occasion.PARTY to mapOf(Style.MINIMAL to 0.9, Style.BUSINESS to 0.8, Style.CASUAL to 0.4, Style.SPORT to 0.1)
    )

    private val neutralColors = setOf(ClothingColor.WHITE, ClothingColor.BEIGE, ClothingColor.GREY, ClothingColor.BLACK)

    override suspend fun suggest(request: SuggestRequest, wardrobe: List<ClothingItem>, attempt: Int): Suggestion? {
        if (wardrobe.size < 2) return null

        // ---------- 1. раскладываем гардероб по типам и отбрасываем неподходящий сезон ----------
        val byKind = wardrobe.groupBy { ItemKind.detect(it) }
            .mapValues { (_, list) -> list.filter { fitsSeason(it, request.season) } }

        val tops = byKind[ItemKind.TOP].orEmpty()
        val bottoms = byKind[ItemKind.BOTTOM].orEmpty()
        val dresses = byKind[ItemKind.DRESS].orEmpty()
        val shoes = byKind[ItemKind.SHOES].orEmpty()


        // ---------- 2. без обуви комплект не собираем ----------
        if (shoes.isEmpty()) return null

        // ---------- 3. два взаимоисключающих каркаса: «верх + низ» или «платье» ----------
        // Варианты перебираем по кругу от attempt, поэтому «Другой вариант» показывает
        // то комплект с низом, то комплект с платьем, но никогда не оба сразу.
        val hasTopBottom = tops.isNotEmpty() && bottoms.isNotEmpty()
        val hasDress = dresses.isNotEmpty()
        if (!hasTopBottom && !hasDress) return null

        val useDress: Boolean
        val frames: List<Pair<ItemKind, ClothingItem>>
        if (hasTopBottom && hasDress) {
            useDress = attempt % 2 == 1
        } else {
            useDress = hasDress
        }
        frames = if (useDress) {
            listOf(ItemKind.DRESS to pick(dresses, request, attempt)!!)
        } else {
            listOf(
                ItemKind.TOP to pick(tops, request, attempt)!!,
                ItemKind.BOTTOM to pick(bottoms, request, attempt + 1)!!
            )
        }


        val isDressLook = useDress
        val chosen = frames.map { it.second }.toMutableList()

        // ---------- 4. обувь: обязательна, но не должна спорить с платьем ----------
        val shoesCandidates = shoes.filter { item ->
            // спортивные кроссовки к вечернему платью — плохой вариант
            !(isDressLook && request.occasion == Occasion.PARTY && item.style == Style.SPORT)
        }.ifEmpty { shoes }
        pick(shoesCandidates, request, attempt + 2)?.let { chosen += it }

        // ---------- 5. верхняя одежда: только если подходит по сезону ----------
        val outer = byKind[ItemKind.OUTER].orEmpty()
        if (outer.isNotEmpty() && needsOuter(request.season)) {
            pick(outer, request, attempt)?.let { chosen += it }
        }

        // ---------- 6. аксессуар: один, необязателен ----------
        val accessories = byKind[ItemKind.ACCESSORY].orEmpty()
        if (accessories.isNotEmpty()) {
            pick(accessories, request, attempt)?.let { chosen += it }
        }

        // ---------- 7. страховка: платье и низ в одном комплекте невозможны ----------
        val kinds = chosen.map { ItemKind.detect(it) }
        if (kinds.count { it == ItemKind.DRESS } > 1) return null
        if (kinds.contains(ItemKind.DRESS) && kinds.contains(ItemKind.BOTTOM)) return null

        val ordered = chosen.sortedBy { slotOrder(ItemKind.detect(it)) }

        val nameRes: Int
        val nameArgs: List<Any>
        val shoesName = ordered.firstOrNull { ItemKind.detect(it) == ItemKind.SHOES }?.name?.lowercase() ?: ""
        when {
            isDressLook -> {
                nameRes = R.string.suggestion_name_dress
                nameArgs = listOf(shoesName)
            }
            request.occasion == Occasion.WORK -> {
                nameRes = R.string.suggestion_name_work
                nameArgs = listOf(ordered.first().name.lowercase())
            }
            request.occasion == Occasion.PARTY -> {
                nameRes = R.string.suggestion_name_party
                nameArgs = listOf(ordered.first().name.lowercase())
            }
            request.occasion == Occasion.WALK -> {
                nameRes = R.string.suggestion_name_walk
                nameArgs = listOf(ordered.first().name.lowercase())
            }
            else -> {
                nameRes = R.string.suggestion_name_everyday
                nameArgs = listOf(ordered.first().name.lowercase())
            }
        }

        return Suggestion(
            nameRes = nameRes,
            nameArgs = nameArgs,
            slots = ordered.map { SuggestedSlot(it.category, it) },
            matchPercent = matchPercent(ordered, request),
            reasons = reasons(ordered, request, isDressLook)
        )
    }

    /** Вещь подходит сезону, если совпадает хотя бы один сезон или вещь межсезонная. */
    private fun fitsSeason(item: ClothingItem, season: Season): Boolean {
        // пустой список сезонов трактуем как «всесезонная вещь»
        if (item.seasons.isEmpty() || Season.DEMI in item.seasons) return true
        // иначе вещь должна быть явно помечена нужным сезоном
        return season in item.seasons
    }

    /** Верхняя одежда нужна осенью и зимой; летом и в межсезонье — необязательна. */
    private fun needsOuter(season: Season): Boolean =
        season == Season.AUTUMN || season == Season.WINTER

    /** Порядок вещей в карточке образа: сверху вниз, как надевается. */
    private fun slotOrder(kind: ItemKind): Int = when (kind) {
        ItemKind.OUTER -> 0
        ItemKind.DRESS -> 1
        ItemKind.TOP -> 1
        ItemKind.BOTTOM -> 2
        ItemKind.SHOES -> 3
        ItemKind.ACCESSORY -> 4
    }

    /** Берёт вещь из списка: лучшую по очкам, а при повторных нажатиях — следующую. */
    private fun pick(candidates: List<ClothingItem>, request: SuggestRequest, attempt: Int): ClothingItem? {
        if (candidates.isEmpty()) return null
        val scored = candidates
            .map { it to score(it, request) }
            .sortedByDescending { it.second }
        return scored[attempt.mod(scored.size)].first
    }

    private fun score(item: ClothingItem, request: SuggestRequest): Double {
        val styleFit = styleWeight[request.style]?.get(item.style) ?: 0.3
        val occasionFit = occasionWeight[request.occasion]?.get(item.style) ?: 0.3
        val colorBonus = if (item.color in neutralColors) 0.4 else 0.0
        val seasonBonus = if (request.season in item.seasons) 0.5 else 0.0
        val noteBonus = if (request.note.isNotBlank() &&
            (item.name.contains(request.note.trim(), ignoreCase = true) ||
                item.color.name.contains(request.note.trim(), ignoreCase = true))
        ) 1.0 else 0.0
        return styleFit * 1.0 + occasionFit * 0.8 + colorBonus + seasonBonus + noteBonus
    }

    private fun matchPercent(items: List<ClothingItem>, request: SuggestRequest): Int {
        val avg = items.map { score(it, request) }.average().coerceAtLeast(0.0)
        return (avg / 3.1 * 96).toInt().coerceIn(35, 96)
    }

    private fun reasons(items: List<ClothingItem>, request: SuggestRequest, isDressLook: Boolean): List<Reason> {
        val out = mutableListOf<Reason>()

        out += if (isDressLook) {
            Reason(R.string.reason_dress_look)
        } else {
            Reason(R.string.reason_top_bottom_look)
        }

        out += Reason(R.string.reason_season, listOf(ResArg(request.season.labelRes)))

        val sameStyle = items.count { it.style == request.style }
        out += Reason(
            R.string.reason_style,
            listOf(ResArg(request.style.labelRes), sameStyle, items.size)
        )

        val colors = items.map { it.color }.distinct()
        val colorLabels = ResListArg(colors.map { it.labelRes })
        val neutralShare = colors.count { it in neutralColors } * 100 / colors.size
        out += if (neutralShare >= 50) {
            Reason(R.string.reason_colors_neutral, listOf(neutralShare, colorLabels))
        } else {
            Reason(R.string.reason_colors_contrast, listOf(colorLabels))
        }

        return out.take(4)
    }
}

/**
 * Заготовка для настоящей генеративной модели.
 *
 * Как подключать (без ключей в приложении):
 * 1. Поднять собственный backend (например, Cloud Function), который хранит ключ модели.
 * 2. В приложении оставить только адрес backend и обычный HTTPS-запрос.
 * 3. Реализовать здесь вызов и вернуть [Suggestion] из ответа модели.
 *
 * Пока класс не используется: в интерфейсе стоит [LocalRuleBasedSuggester],
 * поэтому нигде не написано, что работает ИИ.
 */
class RemoteAiSuggester(
    private val endpoint: String,
    private val tokenProvider: suspend () -> String?
) : OutfitSuggester {

    override val isLocal: Boolean = false

    override suspend fun suggest(request: SuggestRequest, wardrobe: List<ClothingItem>, attempt: Int): Suggestion? {
        // Пример будущей реализации:
        // val body = buildJsonObject {
        //     put("occasion", request.occasion.name)
        //     put("style", request.style.name)
        //     put("season", request.season.name)
        //     put("note", request.note)
        //     putJsonArray("wardrobe") { wardrobe.forEach { add(it.toJson()) } }
        // }
        // val token = tokenProvider() ?: return null
        // val response = httpClient.post(endpoint) { header("Authorization", "Bearer $token"); setBody(body) }
        // return parseSuggestion(response.bodyAsText(), wardrobe)
        return null
    }
}
