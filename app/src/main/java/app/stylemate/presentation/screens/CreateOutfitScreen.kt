package app.stylemate.presentation.screens

import app.stylemate.R

import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import app.stylemate.domain.Category
import app.stylemate.domain.ClothingItem
import app.stylemate.presentation.outfits.OutfitViewModel
import app.stylemate.presentation.wardrobe.WardrobeViewModel
import app.stylemate.presentation.components.ItemImage
import app.stylemate.presentation.components.PrimaryButton
import app.stylemate.presentation.components.SoftCard
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette
import kotlinx.coroutines.flow.flowOf

/** Set<Long> не сохраняется в Bundle напрямую — переводим его в список. */
private val longSetSaver = listSaver<Set<Long>, Long>(
    save = { it.toList() },
    restore = { it.toSet() }
)

/**
 * Конструктор образа: выбираем вещи по категориям и сохраняем комплект.
 * Один и тот же экран используется для создания и для редактирования.
 */

@Composable
fun CreateOutfitScreen(
    vm: OutfitViewModel,
    wardrobeVm: WardrobeViewModel,
    outfitId: Long?,
    onBack: () -> Unit
) {
    val items by wardrobeVm.items.collectAsStateWithLifecycle()

    // Образ для редактирования берём из Flow и дожидаемся значения.
    // Раньше здесь читался .value у StateFlow, который ещё никто не собирал,
    // поэтому форма редактирования оставалась пустой.
    val existingFlow = remember(outfitId) {
        if (outfitId != null && outfitId > 0) vm.outfitByIdFlow(outfitId) else flowOf(null)
    }
    val existingOutfit by existingFlow.collectAsStateWithLifecycle(initialValue = null)

    // Черновик формы переживает поворот экрана.
    var prefilled by rememberSaveable(outfitId) { mutableStateOf(false) }
    var editingId by rememberSaveable(outfitId) { mutableStateOf(0L) }
    var name by rememberSaveable(outfitId) { mutableStateOf("") }
    var description by rememberSaveable(outfitId) { mutableStateOf("") }
    var selected by rememberSaveable(outfitId, stateSaver = longSetSaver) {
        mutableStateOf(emptySet<Long>())
    }

    LaunchedEffect(existingOutfit?.id) {
        val outfit = existingOutfit ?: return@LaunchedEffect
        if (prefilled) return@LaunchedEffect
        editingId = outfit.id
        name = outfit.name
        description = outfit.description
        selected = outfit.items.map { it.id }.toSet()
        prefilled = true
    }

    val selectedItems = items.filter { it.id in selected }

    Scaffold(
        containerColor = Palette.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (editingId == 0L) stringResource(R.string.create_outfit_new) else stringResource(R.string.create_outfit_edit),
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.Bg)
            )
        }
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(stringResource(R.string.create_outfit_name_hint), color = Palette.InkTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Palette.Surface,
                    unfocusedContainerColor = Palette.Surface,
                    focusedBorderColor = Palette.AccentInk,
                    unfocusedBorderColor = Palette.Line
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                placeholder = { Text(stringResource(R.string.create_outfit_description_hint), color = Palette.InkTertiary) },
                shape = RoundedCornerShape(16.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Palette.Surface,
                    unfocusedContainerColor = Palette.Surface,
                    focusedBorderColor = Palette.AccentInk,
                    unfocusedBorderColor = Palette.Line
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        stringResource(R.string.create_outfit_selected, selectedItems.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = Palette.Ink
                    )
                    if (selectedItems.isEmpty()) {
                        Text(
                            stringResource(R.string.create_outfit_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.InkTertiary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    } else {
                        LazyRow(
                            modifier = Modifier.padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(selectedItems, key = { it.id }) { item ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ItemImage(item = item, modifier = Modifier.size(58.dp), corner = 14)
                                    Text(
                                        item.name,
                                        fontSize = 10.sp,
                                        color = Palette.InkTertiary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Category.entries.forEach { category ->
                val categoryItems = items.filter { it.category == category }
                if (categoryItems.isEmpty()) return@forEach

                Text(
                    stringResource(category.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.InkTertiary,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categoryItems, key = { it.id }) { item ->
                        SelectableItemTile(
                            item = item,
                            selected = item.id in selected,
                            onToggle = {
                                selected = if (item.id in selected) selected - item.id else selected + item.id
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = if (editingId == 0L) stringResource(R.string.create_outfit_save) else stringResource(R.string.create_outfit_save_changes),
                onClick = {
                    // правило «минимум две вещи» проверяет ViewModel и показывает сообщение
                    vm.saveOutfit(
                        name = name.trim(),
                        description = description.trim(),
                        itemIds = selected.toList(),
                        existingId = editingId,
                        onDone = onBack
                    )
                }
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}

/** Миниатюра вещи с галочкой выбора. */

@Composable
private fun SelectableItemTile(item: ClothingItem, selected: Boolean, onToggle: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(RoundedCornerShape(16.dp)),
        ) {
            Surface(
                onClick = onToggle,
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxSize()
            ) {
                ItemImage(item = item, modifier = Modifier.fillMaxSize(), corner = 16)
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Palette.Ink),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Text(
            item.name,
            fontSize = 10.sp,
            color = if (selected) Palette.Ink else Palette.InkTertiary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(width = 82.dp, height = 14.dp)
        )
    }
}
