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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.stylemate.presentation.outfits.OutfitViewModel
import app.stylemate.presentation.wardrobe.WardrobeViewModel
import app.stylemate.presentation.components.SoftCard
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette

/**
 * Профиль: аккаунт, статистика гардероба и информация о приложении.
 *
 * @param accountLogin логин вошедшего пользователя (null — гость)
 * @param onLogout выход из аккаунта
 */
@Composable
fun ProfileScreen(
    wardrobeVm: WardrobeViewModel,
    outfitVm: OutfitViewModel,
    accountLogin: String? = null,
    onLogout: () -> Unit = {}
) {
    val items by wardrobeVm.items.collectAsStateWithLifecycle()
    val outfits by outfitVm.outfits.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding)
    ) {
        Text(
            stringResource(R.string.profile_title),
            style = MaterialTheme.typography.headlineLarge,
            color = Palette.Ink,
            modifier = Modifier.padding(top = 12.dp)
        )

        Spacer(Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(Dimens.CardRadius),
            color = Palette.Surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Palette.AccentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Checkroom, contentDescription = null, tint = Palette.AccentInk)
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text(stringResource(R.string.profile_my_wardrobe), style = MaterialTheme.typography.titleMedium, color = Palette.Ink)
                    Text(
                        stringResource(R.string.profile_stats, pluralStringResource(R.plurals.items_count, items.size, items.size), pluralStringResource(R.plurals.outfits_count, outfits.size, outfits.size)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkTertiary
                    )
                }
            }
        }

        // ---------- аккаунт ----------
        Spacer(Modifier.height(14.dp))

        SoftCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Palette.AccentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = Palette.AccentInk, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(
                        stringResource(R.string.profile_account),
                        fontSize = 11.sp,
                        color = Palette.InkTertiary
                    )
                    Text(
                        accountLogin ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        color = Palette.Ink
                    )
                }
                TextButton(onClick = onLogout) {
                    Text(
                        stringResource(R.string.profile_logout),
                        color = Palette.Danger,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(
                value = items.size.toString(),
                label = stringResource(R.string.profile_stat_items),
                icon = Icons.Outlined.Checkroom,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = outfits.size.toString(),
                label = stringResource(R.string.profile_stat_outfits),
                icon = Icons.Outlined.Style,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                value = items.map { it.category }.distinct().size.toString(),
                label = stringResource(R.string.profile_stat_categories),
                icon = Icons.Outlined.AutoAwesome,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.profile_about), style = MaterialTheme.typography.headlineSmall, color = Palette.Ink)
        Spacer(Modifier.height(10.dp))

        SoftCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                InfoLine(stringResource(R.string.profile_app_name), "StyleMate")
                InfoLine(stringResource(R.string.profile_app_version), "1.0 (MVP)")
                InfoLine(stringResource(R.string.profile_app_platform), "Android, API 26+")
                InfoLine(stringResource(R.string.profile_app_storage), stringResource(R.string.profile_storage_value))
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        tint = Palette.InkTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        stringResource(R.string.profile_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkSecondary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun StatCard(value: String, label: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = Palette.Surface, modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = null, tint = Palette.AccentInk, modifier = Modifier.size(18.dp))
            Text(
                value,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Palette.Ink,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(label, fontSize = 11.sp, color = Palette.InkTertiary)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Palette.InkTertiary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Palette.Ink, fontWeight = FontWeight.SemiBold)
    }
}
