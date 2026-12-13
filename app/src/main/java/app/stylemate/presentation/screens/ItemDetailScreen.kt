package app.stylemate.presentation.screens

import app.stylemate.R

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import app.stylemate.presentation.wardrobe.WardrobeViewModel
import app.stylemate.presentation.components.Badge
import app.stylemate.presentation.components.ItemImage
import app.stylemate.presentation.components.SecondaryButton
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette

/** Карточка вещи: фото, характеристики, редактирование и удаление. */

@Composable
fun ItemDetailScreen(
    vm: WardrobeViewModel,
    itemId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    // Берём вещь из уже загруженного списка гардероба: экран обновится
    // после редактирования и не мигает «Вещь не найдена» на первом кадре.
    val items by vm.items.collectAsStateWithLifecycle()
    val item = items.firstOrNull { it.id == itemId }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Palette.Bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.item_title), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(itemId) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.item_edit))
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete), tint = Palette.Danger)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.Bg)
            )
        }
    ) { inner ->
        val current = item
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.item_not_found), color = Palette.InkTertiary)
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.ScreenPadding)
            ) {
                ItemImage(
                    item = current,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.86f),
                    corner = 24
                )
                Text(
                    current.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Palette.Ink,
                    modifier = Modifier.padding(top = 18.dp)
                )
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Badge(stringResource(current.category.labelRes))
                    Badge(stringResource(current.color.labelRes))
                    Badge(stringResource(current.style.labelRes))
                }
                Spacer(Modifier.height(20.dp))
                Surface(
                    shape = RoundedCornerShape(Dimens.CardRadius),
                    color = Palette.Surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        InfoRow(stringResource(R.string.item_label_category), stringResource(current.category.labelRes))
                        InfoRow(stringResource(R.string.item_label_color), stringResource(current.color.labelRes))
                        val seasonText = if (current.seasons.isEmpty()) {
                            stringResource(R.string.season_not_set)
                        } else {
                            // stringResource — @Composable, поэтому вызываем его в области Column, а не в лямбде joinToString
                            current.seasons.map { stringResource(it.labelRes) }.joinToString(", ")
                        }
                        InfoRow(stringResource(R.string.label_season), seasonText)
                        InfoRow(stringResource(R.string.item_label_style), stringResource(current.style.labelRes))
                    }
                }
                Spacer(Modifier.height(20.dp))
                SecondaryButton(text = stringResource(R.string.item_edit), onClick = { onEdit(itemId) })
                Spacer(Modifier.height(10.dp))
                SecondaryButton(text = stringResource(R.string.item_delete), onClick = { confirmDelete = true })
                Spacer(Modifier.height(40.dp))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.item_delete_title)) },
            text = { Text(stringResource(R.string.item_delete_text, item?.name ?: "")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteItem(itemId, onBack)
                }) { Text(stringResource(R.string.action_delete), color = Palette.Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}


@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Palette.InkTertiary, fontSize = 13.sp)
        Text(value, color = Palette.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
