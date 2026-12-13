package app.stylemate.presentation.screens

import app.stylemate.R
import app.stylemate.presentation.common.messageBus

import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.clickable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import app.stylemate.domain.Category
import app.stylemate.domain.ClothingColor
import app.stylemate.domain.Season
import app.stylemate.domain.Style
import app.stylemate.presentation.clothing.AddItemViewModel
import app.stylemate.presentation.components.ColorDot
import app.stylemate.presentation.components.PhotoPreview
import app.stylemate.presentation.components.PrimaryButton
import app.stylemate.presentation.components.SelectChip
import app.stylemate.presentation.components.SoftCard
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette

/**
 * Добавление и редактирование вещи.
 *
 * Экран только рисует [AddItemViewModel.state] и отправляет события:
 * все поля формы, распознавание и сохранение живут в ViewModel,
 * поэтому переживают поворот экрана. Камера и галерея — системные приложения.
 */
@Composable
fun AddItemScreen(
    vm: AddItemViewModel,
    itemId: Long?,
    onBack: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()

    // при входе на экран: загружаем вещь, если редактируем
    LaunchedEffect(itemId) { vm.load(itemId) }

    // Ошибки показываем один раз. В состоянии лежит ссылка на строковый ресурс,
    // поэтому текст собирает UI через MessageBus (общий снекбар на уровне NavHost).
    val messageBus = LocalContext.current.messageBus()
    LaunchedEffect(state.errorRes) {
        state.errorRes?.let { res ->
            messageBus.show(res)
            vm.onErrorShown()
        }
    }

    var pendingCameraFile by remember { mutableStateOf<java.io.File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val pickFromGallery = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { vm.onImagePicked(it.toString()) }
    }

    val takePhoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            vm.onImagePicked(uri.toString())
        } else {
            vm.onCameraCancelled()
        }
        pendingCameraFile?.delete()
        pendingCameraFile = null
        pendingCameraUri = null
    }

    fun openCamera() {
        if (!vm.isCameraAvailable()) {
            vm.onCameraError(R.string.error_no_camera_app)
            return
        }
        val target = vm.createCameraTarget() ?: return
        pendingCameraFile = target.first
        pendingCameraUri = target.second
        takePhoto.launch(target.second)
    }

    Scaffold(
        containerColor = Palette.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.isEditing) stringResource(R.string.add_title_edit) else stringResource(R.string.add_title_new),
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
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Palette.AccentInk)
            }
            return@Scaffold
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
        ) {
            // ---------- фото ----------
            Box(Modifier.fillMaxWidth()) {
                // Своё фото — файл, у демо-вещи — картинка из ресурсов:
                // без второй ветки при редактировании демо-вещи превью было пустым.
                val previewModel: Any? = state.imageUri
                    ?: state.demoImage?.let { name ->
                        LocalContext.current.resources.getIdentifier(name, "drawable", LocalContext.current.packageName)
                            .takeIf { it != 0 }
                    }
                PhotoPreview(
                    model = previewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.15f),
                    contentDescription = state.name
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallAction(stringResource(R.string.add_camera), Icons.Outlined.PhotoCamera) { openCamera() }
                    SmallAction(stringResource(R.string.add_gallery), Icons.Outlined.PhotoLibrary) {
                        pickFromGallery.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---------- подсказка по фото ----------
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                // Карточка «подсказка по фото» свёрнута: она нужна редко,
                // а на экране телефона занимала пол-экрана над полями.
                var hintExpanded by rememberSaveable { mutableStateOf(false) }
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { hintExpanded = !hintExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.add_ai_button),
                            style = MaterialTheme.typography.titleMedium,
                            color = Palette.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (hintExpanded) "−" else "+",
                            style = MaterialTheme.typography.titleMedium,
                            color = Palette.InkSecondary
                        )
                    }
                    if (!hintExpanded) return@Column
                    Text(
                        stringResource(R.string.add_ai_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.InkTertiary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { vm.onRecognizeClick() },
                            shape = RoundedCornerShape(14.dp),
                            color = Palette.AccentSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (state.isRecognizing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = Palette.AccentInk
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Palette.AccentInk,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    stringResource(R.string.add_ai_detect),
                                    color = Palette.AccentInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(start = 7.dp)
                                )
                            }
                        }
                    }
                    state.recognition?.let { result ->
                        Text(
                            stringResource(
                                R.string.add_ai_result,
                                stringResource(result.category.labelRes),
                                stringResource(result.color.labelRes).lowercase(),
                                result.confidence,
                                stringResource(result.sourceRes)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.InkSecondary,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            FieldLabel(stringResource(R.string.add_field_name))
            OutlinedTextField(
                value = state.name,
                onValueChange = vm::onNameChange,
                placeholder = { Text(stringResource(R.string.add_name_hint), color = Palette.InkTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            FieldLabel(stringResource(R.string.add_field_category))
            ChipFlow {
                Category.entries.forEach { value ->
                    SelectChip(
                        text = stringResource(value.labelRes),
                        selected = state.category == value,
                        onClick = { vm.onCategoryChange(value) }
                    )
                }
            }

            FieldLabel(stringResource(R.string.add_field_color))
            // Раскладываем цвета по 8 в ряд: при добавлении цвета вёрстка не поедет.
            ClothingColor.entries.chunked(8).forEachIndexed { index, rowColors ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowColors.forEach { value ->
                        ColorDot(color = value, selected = state.color == value, onClick = { vm.onColorChange(value) })
                    }
                }
            }
            Text(
                stringResource(R.string.add_color_selected, stringResource(state.color.labelRes)),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.InkTertiary,
                modifier = Modifier.padding(top = 8.dp)
            )

            FieldLabel(stringResource(R.string.add_field_season))
            ChipFlow {
                Season.entries.forEach { value ->
                    SelectChip(
                        text = stringResource(value.labelRes),
                        selected = value in state.seasons,
                        onClick = { vm.onSeasonToggle(value) }
                    )
                }
            }

            FieldLabel(stringResource(R.string.add_field_style))
            ChipFlow {
                Style.entries.forEach { value ->
                    SelectChip(
                        text = stringResource(value.labelRes),
                        selected = state.style == value,
                        onClick = { vm.onStyleChange(value) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = if (state.isEditing) stringResource(R.string.add_save_changes) else stringResource(R.string.add_save),
                onClick = { vm.onSave(onBack) }
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}


@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = Palette.InkTertiary,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}


@Composable
private fun ChipFlow(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) { content() }
}


@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Palette.Surface,
    unfocusedContainerColor = Palette.Surface,
    focusedBorderColor = Palette.AccentInk,
    unfocusedBorderColor = Palette.Line,
    focusedTextColor = Palette.Ink,
    unfocusedTextColor = Palette.Ink
)


@Composable
private fun SmallAction(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Palette.Ink, modifier = Modifier.size(16.dp))
            Text(
                text,
                color = Palette.Ink,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}
