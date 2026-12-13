package app.stylemate.presentation.screens

import app.stylemate.R

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.stylemate.domain.Category
import app.stylemate.domain.Messages
import app.stylemate.presentation.wardrobe.WardrobeViewModel
import app.stylemate.presentation.components.EmptyState
import app.stylemate.presentation.components.SelectChip
import app.stylemate.presentation.components.WardrobeCard
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette

/** Гардероб: сетка вещей с фильтрами по категориям. */
@Composable
fun WardrobeScreen(
    vm: WardrobeViewModel,
    onAddItem: () -> Unit,
    onOpenItem: (Long) -> Unit
) {
    val items by vm.items.collectAsStateWithLifecycle()
    val filter by vm.categoryFilter.collectAsStateWithLifecycle()
    val filtered by vm.filteredItems.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Palette.Bg,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddItem,
                containerColor = Palette.Ink,
                contentColor = androidx.compose.ui.graphics.Color(0xFFFBF9F5),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.wardrobe_add), fontWeight = FontWeight.Bold) }
            )
        }
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = inner.calculateTopPadding())
        ) {
            Column(Modifier.padding(horizontal = Dimens.ScreenPadding)) {
                Text(
                    stringResource(R.string.wardrobe_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Palette.Ink,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    pluralStringResource(R.plurals.items_count, items.size, items.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.InkTertiary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = Dimens.ScreenPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    SelectChip(
                        text = stringResource(R.string.wardrobe_filter_all),
                        selected = filter == null,
                        onClick = { vm.onCategorySelected(null) }
                    )
                }
                items(Category.entries) { category ->
                    SelectChip(
                        text = stringResource(category.labelRes),
                        selected = filter == category.name,
                        onClick = {
                            vm.onCategorySelected(if (filter == category.name) null else category.name)
                        }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    EmptyState(
                        icon = Icons.Outlined.Checkroom,
                        title = stringResource(R.string.wardrobe_empty_title),
                        subtitle = stringResource(R.string.wardrobe_empty_subtitle),
                        modifier = Modifier.padding(top = 40.dp)
                    )
                }
            } else if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    EmptyState(
                        icon = Icons.Outlined.Checkroom,
                        title = stringResource(R.string.wardrobe_category_empty_title),
                        subtitle = stringResource(R.string.wardrobe_category_empty_subtitle),
                        modifier = Modifier.padding(top = 40.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = Dimens.ScreenPadding,
                        end = Dimens.ScreenPadding,
                        bottom = 120.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        WardrobeCard(item = item, onClick = { onOpenItem(item.id) })
                    }
                }
            }
        }
    }
}
