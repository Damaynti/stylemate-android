package app.stylemate.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import app.stylemate.domain.ClothingColor
import app.stylemate.domain.ClothingItem
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette

/** Фото вещи: локальный файл через Coil или демо-drawable; если фото нет — цветная заглушка. */
@Composable
fun ItemImage(
    item: ClothingItem,
    modifier: Modifier = Modifier,
    corner: Int = 16
) {
    val shape = RoundedCornerShape(corner.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(item.color.hex))
    ) {
        when {
            !item.imageUri.isNullOrBlank() -> AsyncImage(
                model = item.imageUri,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            !item.demoImage.isNullOrBlank() -> {
                val context = LocalContext.current
                val resId = remember(item.demoImage) {
                    context.resources.getIdentifier(item.demoImage, "drawable", context.packageName)
                }
                if (resId != 0) {
                    Image(
                        painter = painterResource(resId),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    NoPhotoPlaceholder(item)
                }
            }
            else -> NoPhotoPlaceholder(item)
        }
    }
}

@Composable
private fun NoPhotoPlaceholder(item: ClothingItem) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(item.category.labelRes),
            color = if (item.color == ClothingColor.BLACK) Color.White else Palette.Ink,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(6.dp)
        )
    }
}

/** Заголовок раздела с необязательным действием справа. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = Palette.Ink
        )
        trailing?.invoke()
    }
}

/** Белая карточка с мягкой тенью — базовый контейнер интерфейса. */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    padding: Int = 14,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.CardRadius),
        color = Palette.Surface,
        shadowElevation = 2.dp
    ) {
        Box(Modifier.padding(padding.dp)) { content() }
    }
}

/** Чип-переключатель (фильтры, категории, сезоны). */
@Composable
fun SelectChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Palette.Ink else Palette.Surface,
        border = BorderStroke(1.dp, if (selected) Palette.Ink else Palette.Line)
    ) {
        Text(
            text = text,
            color = if (selected) Color(0xFFFBF9F5) else Palette.InkSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

/** Пустое состояние с иконкой и подсказкой. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Palette.AccentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Palette.AccentInk, modifier = Modifier.size(26.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Palette.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.InkTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
        action?.let {
            Box(Modifier.padding(top = 14.dp)) { it() }
        }
    }
}

/** Маленький бейдж (например, «Соответствие 82%»). */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (accent) Palette.AccentSoft else Palette.SurfaceSoft
    ) {
        Text(
            text = text,
            color = if (accent) Palette.AccentInk else Palette.InkSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

/** Карточка вещи в сетке гардероба. */
@Composable
fun WardrobeCard(item: ClothingItem, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Dimens.CardRadius),
        color = Palette.Surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            ItemImage(
                item = item,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.92f)
                    .clip(RoundedCornerShape(topStart = Dimens.CardRadius, topEnd = Dimens.CardRadius)),
                corner = 0
            )
            Column(Modifier.padding(10.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${stringResource(item.category.labelRes)} · ${stringResource(item.color.labelRes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.InkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    item.seasons.take(2).forEach { season ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Palette.SurfaceSoft)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(stringResource(season.labelRes), fontSize = 9.5.sp, color = Palette.InkSecondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/** Горизонтальный ряд-разделитель. */

/** Небольшая цветная точка для выбора цвета. */
@Composable
fun ColorDot(color: ClothingColor, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(if (selected) 34.dp else 30.dp)
            .clip(CircleShape)
            .background(Color(color.hex))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Palette.Ink else Palette.LineStrong,
                shape = CircleShape
            )
            .clip(CircleShape)
            .clickable(onClick = onClick)
    )
}
