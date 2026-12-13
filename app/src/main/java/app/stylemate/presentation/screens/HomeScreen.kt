package app.stylemate.presentation.screens

import app.stylemate.R

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import app.stylemate.domain.Outfit
import app.stylemate.presentation.outfits.OutfitViewModel
import app.stylemate.presentation.wardrobe.WardrobeViewModel
import app.stylemate.presentation.components.DrawableImage
import app.stylemate.presentation.components.EmptyState
import app.stylemate.presentation.components.ItemImage
import app.stylemate.presentation.components.RulesBadge
import app.stylemate.presentation.components.SecondaryButton
import app.stylemate.presentation.components.SectionHeader
import app.stylemate.presentation.components.SoftCard
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Главная: приветствие, счётчик вещей, образ дня, недавно добавленное
 * и рекомендации. Всё считается по реальным данным из базы.
 */
@Composable
fun HomeScreen(
    wardrobeVm: WardrobeViewModel,
    outfitVm: OutfitViewModel,
    onOpenWardrobe: () -> Unit,
    onOpenOutfits: () -> Unit,
    onOpenStylist: () -> Unit,
    onOpenItem: (Long) -> Unit,
    onOpenOutfit: (Long) -> Unit
) {
    val items by wardrobeVm.items.collectAsStateWithLifecycle()
    val outfits by outfitVm.outfits.collectAsStateWithLifecycle()

    val dayOfYear = SimpleDateFormat("D", Locale.forLanguageTag("ru")).format(Date()).toInt()
    val outfitOfDay: Outfit? = if (outfits.isEmpty()) null else outfits[dayOfYear % outfits.size]
    val recent = items.take(8)
    val recommendations = outfits.filter { it.id != outfitOfDay?.id }.take(4)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Bg),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = Dimens.ScreenPadding, end = Dimens.ScreenPadding,
            top = 12.dp, bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap)
    ) {
        // ---------- приветствие ----------
        item {
            Column {
                Text(
                    text = "StyleMate",
                    color = Palette.AccentInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = stringResource(R.string.home_greeting),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Palette.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    text = stringResource(R.string.home_in_wardrobe, pluralStringResource(R.plurals.items_count, items.size, items.size)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.InkTertiary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // ---------- образ дня ----------
        item {
            SectionHeader(
                title = stringResource(R.string.home_look_of_day),
                trailing = {
                    androidx.compose.material3.TextButton(onClick = onOpenOutfits) {
                        Text(stringResource(R.string.home_all_outfits), color = Palette.AccentInk, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
            if (outfitOfDay == null) {
                SoftCard {
                    EmptyState(
                        icon = Icons.AutoMirrored.Outlined.ArrowForward,
                        title = stringResource(R.string.home_no_outfits_title),
                        subtitle = stringResource(R.string.home_no_outfits_subtitle)
                    )
                }
            } else {
                OutfitHero(outfit = outfitOfDay, onClick = { onOpenOutfit(outfitOfDay.id) })
            }
        }

        // ---------- недавно добавлено ----------
        item {
            SectionHeader(
                title = stringResource(R.string.home_recently_added),
                trailing = {
                    androidx.compose.material3.TextButton(onClick = onOpenWardrobe) {
                        Text(stringResource(R.string.home_wardrobe_link), color = Palette.AccentInk, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
            if (recent.isEmpty()) {
                SoftCard {
                    EmptyState(
                        icon = Icons.AutoMirrored.Outlined.ArrowForward,
                        title = stringResource(R.string.home_wardrobe_empty_title),
                        subtitle = stringResource(R.string.home_wardrobe_empty_subtitle)
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recent, key = { it.id }) { item ->
                        Surface(
                            onClick = { onOpenItem(item.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = Palette.Surface,
                            shadowElevation = 1.dp,
                            modifier = Modifier.size(width = 104.dp, height = 136.dp)
                        ) {
                            Column {
                                ItemImage(
                                    item = item,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(96.dp),
                                    corner = 18
                                )
                                Text(
                                    text = item.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Palette.Ink,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------- рекомендации ----------
        item {
            SectionHeader(title = stringResource(R.string.home_recommendations))
            Spacer(Modifier.height(12.dp))
            if (recommendations.isEmpty()) {
                SoftCard {
                    Text(
                        stringResource(R.string.home_no_recommendations),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkTertiary
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recommendations.forEach { outfit ->
                        Surface(
                            onClick = { onOpenOutfit(outfit.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = Palette.Surface,
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(64.dp)) {
                                    val first = outfit.items.firstOrNull()
                                    if (first != null) {
                                        ItemImage(item = first, modifier = Modifier.fillMaxSize(), corner = 14)
                                    }
                                }
                                Column(Modifier.padding(start = 12.dp)) {
                                    Text(
                                        outfit.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Palette.Ink,
                                        maxLines = 1
                                    )
                                    Text(
                                        pluralStringResource(R.plurals.items_count, outfit.items.size, outfit.items.size),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Palette.InkTertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---------- переход к стилисту ----------
        item {
            Surface(
                shape = RoundedCornerShape(Dimens.CardRadius),
                color = Palette.AccentSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Palette.AccentInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            stringResource(R.string.tab_stylist),
                            style = MaterialTheme.typography.titleMedium,
                            color = Palette.AccentInk,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Text(
                        stringResource(R.string.home_stylist_card_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkSecondary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    RulesBadge(modifier = Modifier.padding(top = 10.dp))
                    Spacer(Modifier.height(14.dp))
                    SecondaryButton(text = stringResource(R.string.home_pick_outfit), onClick = onOpenStylist)
                }
            }
        }
    }
}

/** Большая карточка образа с фото-обложкой и списком вещей. */
@Composable
fun OutfitHero(outfit: Outfit, onClick: () -> Unit) {
    val cover = outfit.items.firstOrNull { it.demoImage != null }?.demoImage
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        color = Palette.Surface,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            if (cover != null) {
                DrawableImage(
                    name = cover,
                    contentDescription = outfit.name,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize().background(Palette.SurfaceSoft))
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to Color(0x33151012),
                            1f to Color(0xE6151012)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp)
            ) {
                Text(
                    text = outfit.name,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 26.sp
                )
                Text(
                    text = outfit.items.joinToString(", ") { it.name },
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.home_view_outfit), color = Palette.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = Palette.Ink,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .size(16.dp)
                    )
                }
            }
        }
    }
}
