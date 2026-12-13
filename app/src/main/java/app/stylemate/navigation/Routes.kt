package app.stylemate.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Style
import androidx.compose.ui.graphics.vector.ImageVector

/** Маршруты навигации в одном месте: строки не разъезжаются по экранам. */
object Routes {
    const val AUTH = "auth"
    const val HOME = "home"
    const val WARDROBE = "wardrobe"
    const val OUTFITS = "outfits"
    const val STYLIST = "stylist"
    const val PROFILE = "profile"

    // Вложенные экраны
    const val ITEM_DETAIL = "item/{itemId}"
    const val ADD_ITEM = "addItem?itemId={itemId}"
    const val CREATE_OUTFIT = "createOutfit?outfitId={outfitId}"

    fun itemDetail(id: Long) = "item/$id"
    fun addItem(itemId: Long? = null) = "addItem?itemId=${itemId ?: -1}"
    fun createOutfit(outfitId: Long? = null) = "createOutfit?outfitId=${outfitId ?: -1}"
}

/** Пункт нижней панели. */
data class TabItem(
    val route: String,
    /** Подпись вкладки — ссылка на строковый ресурс, а не русский текст в коде. */
    @androidx.annotation.StringRes val labelRes: Int,
    val icon: ImageVector
)

val bottomTabs = listOf(
    TabItem(Routes.HOME, app.stylemate.R.string.tab_home, Icons.Outlined.Home),
    TabItem(Routes.WARDROBE, app.stylemate.R.string.tab_wardrobe, Icons.Outlined.Checkroom),
    TabItem(Routes.OUTFITS, app.stylemate.R.string.tab_outfits, Icons.Outlined.Style),
    TabItem(Routes.STYLIST, app.stylemate.R.string.tab_stylist, Icons.Outlined.AutoAwesome),
    TabItem(Routes.PROFILE, app.stylemate.R.string.tab_profile, Icons.Outlined.Person)
)
