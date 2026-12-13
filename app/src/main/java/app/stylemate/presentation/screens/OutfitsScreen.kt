package app.stylemate.presentation.screens

import app.stylemate.R

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.stylemate.domain.Outfit
import app.stylemate.presentation.outfits.OutfitViewModel
import app.stylemate.presentation.components.EmptyState
import app.stylemate.presentation.components.ItemImage
import app.stylemate.presentation.components.PrimaryButton
import app.stylemate.presentation.components.SoftCard
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette

/** Список образов: готовые комплекты и переход к созданию нового. */

@Composable
fun OutfitsScreen(
    vm: OutfitViewModel,
    onCreate: () -> Unit,
    onOpenOutfit: (Long) -> Unit
) {
    val outfits by vm.outfits.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Palette.Bg,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreate,
                containerColor = Palette.Ink,
                contentColor = Color(0xFFFBF9F5),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.outfits_create), fontWeight = FontWeight.Bold) }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = inner.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = 12.dp,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(stringResource(R.string.outfits_title), style = MaterialTheme.typography.headlineLarge, color = Palette.Ink)
                    Text(
                        pluralStringResource(R.plurals.outfits_count, outfits.size, outfits.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkTertiary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            if (outfits.isEmpty()) {
                item {
                    SoftCard {
                        EmptyState(
                            icon = Icons.Outlined.Style,
                            title = stringResource(R.string.outfits_empty_title),
                            subtitle = stringResource(R.string.outfits_empty_subtitle)
                        )
                    }
                }
                item {
                    PrimaryButton(text = stringResource(R.string.outfits_create_first), onClick = onCreate)
                }
            } else {
                items(outfits, key = { it.id }) { outfit ->
                    OutfitCard(outfit = outfit, onClick = { onOpenOutfit(outfit.id) })
                }
            }
        }
    }
}

/** Карточка образа: обложка из первой вещи и миниатюры остальных. */

@Composable
fun OutfitCard(outfit: Outfit, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Dimens.CardRadius),
        color = Palette.Surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box {
                val first = outfit.items.firstOrNull()
                if (first != null) {
                    ItemImage(
                        item = first,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.5f),
                        corner = 22
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        pluralStringResource(R.plurals.items_count, outfit.items.size, outfit.items.size),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Palette.Ink,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Column(Modifier.padding(12.dp)) {
                Text(
                    outfit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.Ink,
                    maxLines = 1
                )
                Text(
                    outfit.items.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.InkTertiary,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 3.dp)
                )
                LazyRow(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(outfit.items, key = { it.id }) { item ->
                        ItemImage(
                            item = item,
                            modifier = Modifier.size(44.dp),
                            corner = 12
                        )
                    }
                }
            }
        }
    }
}

/** Экран одного образа: крупные фото всех вещей комплекта. */

@Composable
fun OutfitDetailScreen(
    vm: OutfitViewModel,
    outfitId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val outfits by vm.outfits.collectAsStateWithLifecycle()
    val outfit = outfits.firstOrNull { it.id == outfitId }

    Scaffold(
        containerColor = Palette.Bg,
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text(stringResource(R.string.outfit_title), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    androidx.compose.material3.TextButton(onClick = { onEdit(outfitId) }) {
                        Text(stringResource(R.string.outfit_edit), color = Palette.AccentInk, fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = Palette.Bg)
            )
        }
    ) { inner ->
        if (outfit == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.outfit_not_found), color = Palette.InkTertiary)
            }
        } else {
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(inner),
                contentPadding = PaddingValues(
                    start = Dimens.ScreenPadding,
                    end = Dimens.ScreenPadding,
                    bottom = 40.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column {
                        Text(outfit.name, style = MaterialTheme.typography.headlineLarge, color = Palette.Ink)
                        Text(
                            outfit.description.ifBlank { stringResource(R.string.outfit_default_description, outfit.items.size) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.InkTertiary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                items(outfit.items, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Palette.Surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            ItemImage(item = item, modifier = Modifier.size(66.dp), corner = 14)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                                Text(
                                    "${stringResource(item.category.labelRes)} · ${stringResource(item.color.labelRes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Palette.InkTertiary
                                )
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    PrimaryButton(text = stringResource(R.string.outfit_edit_button), onClick = { onEdit(outfitId) })
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.material3.TextButton(
                        onClick = { vm.deleteOutfit(outfitId); onBack() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.outfit_delete), color = Palette.Danger, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

