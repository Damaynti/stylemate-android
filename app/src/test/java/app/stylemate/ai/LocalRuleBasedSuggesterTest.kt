package app.stylemate.ai

import app.stylemate.domain.ClothingItem
import app.stylemate.domain.DemoData
import app.stylemate.domain.ItemKind
import app.stylemate.domain.Occasion
import app.stylemate.domain.Season
import app.stylemate.domain.Style
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

/** Проверка правил сборки комплекта: верх + низ, платье, без конфликта «платье + джинсы». */
class LocalRuleBasedSuggesterTest {

    private val suggester = LocalRuleBasedSuggester()

    private fun kinds(items: List<ClothingItem>) = items.map { ItemKind.detect(it) }

    @Test
    fun `каждый комплект полный - верх и низ либо платье, и обувь`() = runBlocking {
        var looks = 0
        var topBottomLooks = 0
        var dressLooks = 0
        for (occasion in Occasion.entries) {
            for (style in Style.entries) {
                for (attempt in 0..9) {
                    val s = suggester.suggest(
                        SuggestRequest(occasion, style, "", Season.AUTUMN),
                        DemoData.items, attempt
                    ) ?: continue
                    looks++
                    val names = s.slots.map { it.item.name }
                    val k = kinds(s.slots.map { it.item })

                    val hasTop = k.contains(ItemKind.TOP)
                    val hasBottom = k.contains(ItemKind.BOTTOM)
                    val hasDress = k.contains(ItemKind.DRESS)

                    // отдельно ловим обрывок «только из низа»: низ + обувь без верха и без платья
                    assertTrue(
                        "образ без верха и без платья: $names",
                        hasTop || hasDress
                    )
                    assertTrue(
                        "образ без низа и без платья: $names",
                        hasBottom || hasDress
                    )
                    if (hasDress) {
                        dressLooks++
                        assertTrue("платье и низ вместе: $names", !hasBottom)
                    } else {
                        topBottomLooks++
                        assertTrue("нет верха при собранном низе: $names", hasTop)
                    }
                    assertTrue("нет обуви: $names", k.contains(ItemKind.SHOES))
                }
            }
        }
        // демо-гардероб должен давать оба каркаса, иначе проверки выше прошли вхолостую
        assertTrue("ни одного комплекта", looks > 0)
        assertTrue("нет ни одного образа «верх + низ»", topBottomLooks > 0)
        assertTrue("нет ни одного образа с платьем", dressLooks > 0)
    }

    @Test
    fun `зимой в комплект не попадают летние вещи`() = runBlocking {
        for (occasion in Occasion.entries) {
            for (style in Style.entries) {
                for (attempt in 0..9) {
                    val s = suggester.suggest(
                        SuggestRequest(occasion, style, "", Season.WINTER),
                        DemoData.items, attempt
                    ) ?: continue
                    s.slots.forEach { slot ->
                        val item = slot.item
                        assertTrue(
                            "летняя вещь зимой: ${item.name} (${item.seasons})",
                            item.seasons.isEmpty() ||
                                Season.DEMI in item.seasons ||
                                Season.WINTER in item.seasons
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `платье и низ не встречаются в одном комплекте`() = runBlocking {
        for (attempt in 0..20) {
            val s = suggester.suggest(
                SuggestRequest(Occasion.PARTY, Style.MINIMAL, "", Season.SUMMER),
                DemoData.items, attempt
            ) ?: continue
            val k = kinds(s.slots.map { it.item })
            assertTrue(
                "платье и низ вместе: ${s.slots.map { it.item.name }}",
                !(k.contains(ItemKind.DRESS) && k.contains(ItemKind.BOTTOM))
            )
        }
    }
}
