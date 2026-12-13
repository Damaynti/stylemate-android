package app.stylemate.presentation.screens

import app.stylemate.R

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.stylemate.ai.Reason
import app.stylemate.ai.ResArg
import app.stylemate.ai.ResListArg
import app.stylemate.domain.Occasion
import app.stylemate.domain.Season
import app.stylemate.domain.Style
import app.stylemate.presentation.components.Badge
import app.stylemate.presentation.components.ItemImage
import app.stylemate.presentation.components.PrimaryButton
import app.stylemate.presentation.components.RulesBadge
import app.stylemate.presentation.components.SelectChip
import app.stylemate.presentation.components.SoftCard
import app.stylemate.presentation.stylist.StylistViewModel
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette

/**
 * ИИ-стилист.
 *
 * Экран не хранит состояние и не запускает корутины: он рисует
 * [StylistViewModel.state] и отправляет события. Подбор идёт локальными
 * правилами — экран так и подписывает.
 */
@Composable
fun StylistScreen(
    vm: StylistViewModel,
    itemCount: Int,
    onOpenWardrobe: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding)
    ) {
        Text(
            stringResource(R.string.stylist_title),
            style = MaterialTheme.typography.headlineLarge,
            color = Palette.Ink,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            stringResource(R.string.stylist_subtitle, pluralStringResource(R.plurals.items_count, itemCount, itemCount)),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.InkTertiary,
            modifier = Modifier.padding(top = 4.dp)
        )
        RulesBadge(modifier = Modifier.padding(top = 12.dp))

        Spacer(Modifier.height(18.dp))
        Label(stringResource(R.string.stylist_occasion))
        FlowChips {
            Occasion.entries.forEach { value ->
                SelectChip(
                    text = stringResource(value.labelRes),
                    selected = state.occasion == value,
                    onClick = { vm.onOccasionChange(value) }
                )
            }
        }

        Label(stringResource(R.string.stylist_style))
        FlowChips {
            Style.entries.forEach { value ->
                SelectChip(
                    text = stringResource(value.labelRes),
                    selected = state.style == value,
                    onClick = { vm.onStyleChange(value) }
                )
            }
        }

        Label(stringResource(R.string.stylist_season))
        FlowChips {
            Season.entries.forEach { value ->
                SelectChip(
                    text = stringResource(value.labelRes),
                    selected = state.season == value,
                    onClick = { vm.onSeasonChange(value) }
                )
            }
        }

        Label(stringResource(R.string.stylist_note))
        OutlinedTextField(
            value = state.note,
            onValueChange = vm::onNoteChange,
            placeholder = { Text(stringResource(R.string.stylist_note_hint), color = Palette.InkTertiary) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Palette.Surface,
                unfocusedContainerColor = Palette.Surface,
                focusedBorderColor = Palette.AccentInk,
                unfocusedBorderColor = Palette.Line
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = stringResource(R.string.stylist_suggest),
            onClick = { vm.onSuggestClick() },
            icon = Icons.Filled.AutoAwesome
        )

        state.errorRes?.let { res ->
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Palette.Danger.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(res),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.Danger,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        when {
            state.isLoading -> Box(
                Modifier.fillMaxWidth().padding(30.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Palette.AccentInk)
            }

            itemCount < 2 -> SoftCard(Modifier.fillMaxWidth()) {
                Column {
                    Text(stringResource(R.string.stylist_few_items_title), style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                    Text(
                        stringResource(R.string.stylist_few_items_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkTertiary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(stringResource(R.string.stylist_go_wardrobe), onClick = onOpenWardrobe)
                }
            }

            state.suggestion != null -> {
                val suggestion = state.suggestion!!
                // Строки собираем в composable-области, а не внутри onClick: там нет @Composable.
                val suggestionName = stringResource(
                    suggestion.nameRes,
                    *suggestion.nameArgs.toTypedArray()
                )
                val suggestionDescription = stringResource(R.string.stylist_saved_description)
                SoftCard(Modifier.fillMaxWidth()) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(suggestion.nameRes, *suggestion.nameArgs.toTypedArray()),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Palette.Ink,
                                modifier = Modifier.weight(1f)
                            )
                            Badge(stringResource(R.string.stylist_match_percent, suggestion.matchPercent), accent = true)
                        }
                        LazyRow(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(suggestion.slots, key = { it.item.id }) { slot ->
                                ItemImage(item = slot.item, modifier = Modifier.size(84.dp), corner = 16)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(R.string.stylist_why), style = MaterialTheme.typography.labelSmall, color = Palette.InkTertiary)
                        suggestion.reasons.forEach { reason ->
                            Row(Modifier.padding(top = 6.dp)) {
                                Box(
                                    Modifier
                                        .padding(top = 6.dp)
                                        .size(4.dp)
                                        .background(Palette.Accent, RoundedCornerShape(2.dp))
                                )
                                Text(
                                    reasonText(reason),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Palette.InkSecondary,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { vm.onNextVariantClick() },
                                shape = RoundedCornerShape(14.dp),
                                color = Palette.SurfaceSoft,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    stringResource(R.string.stylist_another),
                                    color = Palette.Ink,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                            Surface(
                                onClick = {
                                    vm.onSaveSuggestion(suggestionName, suggestionDescription)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (state.isSaved) Palette.AccentSoft else Palette.Ink,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (state.isSaved) stringResource(R.string.stylist_saved) else stringResource(R.string.stylist_save_outfit),
                                    color = if (state.isSaved) Palette.AccentInk else Color(0xFFFBF9F5),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Palette.SurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(R.string.stylist_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(110.dp))
    }
}


/**
 * Собирает текст причины. Строковые аргументы переводим здесь,
 * чтобы в русскую фразу не попадали английские имена enum.
 */
@Composable
private fun reasonText(reason: Reason): String {
    val args = reason.args.map { arg ->
        when (arg) {
            is ResArg -> stringResource(arg.resId)
            is ResListArg -> arg.ids.map { stringResource(it) }.joinToString(", ")
            else -> arg
        }
    }
    return stringResource(reason.resId, *args.toTypedArray())
}


@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = Palette.InkTertiary,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}


@Composable
private fun FlowChips(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) { content() }
}
