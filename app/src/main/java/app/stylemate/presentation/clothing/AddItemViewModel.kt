package app.stylemate.presentation.clothing

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.stylemate.R
import app.stylemate.ai.ClothingRecognizer
import app.stylemate.ai.RecognitionResult
import app.stylemate.data.WardrobeRepository
import app.stylemate.domain.Category
import app.stylemate.domain.ClothingColor
import app.stylemate.domain.ClothingItem
import app.stylemate.domain.Messages
import app.stylemate.domain.Season
import app.stylemate.domain.Style
import app.stylemate.presentation.common.MessageBus
import app.stylemate.util.CameraSupport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Состояние формы вещи. Все поля переживают поворот экрана:
 * раньше это были 15 отдельных `mutableStateOf` внутри Composable.
 */
data class AddItemUiState(
    val isEditing: Boolean = false,
    val editingId: Long = 0,
    /** Дата добавления: при редактировании сохраняем исходную, а не «сейчас». */
    val createdAt: Long = System.currentTimeMillis(),
    val isLoading: Boolean = false,
    val imageUri: String? = null,
    val name: String = "",
    val category: Category = Category.TOP,
    val color: ClothingColor = ClothingColor.WHITE,
    val seasons: Set<Season> = setOf(Season.DEMI),
    val style: Style = Style.CASUAL,
    val isRecognizing: Boolean = false,
    val recognition: RecognitionResult? = null,
    val isSaving: Boolean = false,
    /** Картинка из ресурсов (демо-вещь). Нужна, чтобы фото не пропало после сохранения. */
    val demoImage: String? = null,
    /** Ошибка — ссылка на строковый ресурс: ViewModel не хранит русский текст. */
    @androidx.annotation.StringRes val errorRes: Int? = null
)

/**
 * Добавление и редактирование вещи.
 *
 * Экран не обращается к репозиторию и не открывает камеру сам:
 * камера — через [cameraTarget], копирование фото — здесь.
 */
class AddItemViewModel(
    private val repo: WardrobeRepository,
    private val recognizer: ClothingRecognizer,
    private val messages: MessageBus,
    /** Application нужен только для файлов (filesDir) и проверки камеры. */
    private val app: Application
) : ViewModel() {

    private val _state = MutableStateFlow(AddItemUiState())
    val state: StateFlow<AddItemUiState> = _state.asStateFlow()

    /** Какую форму уже загрузили (0 — новая вещь), чтобы поворот экрана не сбрасывал черновик. */
    private var loadedKey: Long? = null

    /** Открыть форму: либо новая вещь, либо существующая по id. */
    fun load(itemId: Long?) {
        val key = itemId?.takeIf { it > 0 } ?: 0L
        // LaunchedEffect перезапускается при повороте экрана, а ViewModel — нет.
        // Повторный load того же id не должен затирать несохранённые поля.
        if (loadedKey == key) return
        loadedKey = key
        if (key == 0L) {
            _state.value = AddItemUiState()
            return
        }
        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val existing = repo.itemById(key)
            _state.value = if (existing == null) {
                AddItemUiState(errorRes = R.string.error_item_not_found)
            } else {
                AddItemUiState(
                    isEditing = true,
                    editingId = existing.id,
                    createdAt = existing.createdAt,
                    imageUri = existing.imageUri,
                    name = existing.name,
                    category = existing.category,
                    color = existing.color,
                    seasons = existing.seasons.toSet(),
                    style = existing.style,
                    demoImage = existing.demoImage
                )
            }
        }
    }

    // ---------- поля формы ----------

    fun onNameChange(value: String) = _state.update { it.copy(name = value) }

    fun onCategoryChange(value: Category) = _state.update { it.copy(category = value) }

    fun onColorChange(value: ClothingColor) = _state.update { it.copy(color = value) }

    fun onStyleChange(value: Style) = _state.update { it.copy(style = value) }

    fun onSeasonToggle(value: Season) = _state.update { state ->
        val next = if (value in state.seasons) state.seasons - value else state.seasons + value
        state.copy(seasons = next)
    }

    fun onImagePicked(rawUri: String) {
        viewModelScope.launch {
            val saved = repo.copyImageToInternal(android.net.Uri.parse(rawUri))
            if (saved == null) {
                _state.update { it.copy(errorRes = R.string.error_photo_save) }
            } else {
                _state.update { it.copy(imageUri = saved) }
            }
        }
    }

    fun onCameraCancelled() {
        _state.update { it.copy(errorRes = R.string.error_camera_cancelled) }
    }

    /** Создаёт файл и URI для системной камеры; null — камеры нет или ошибка. */
    fun createCameraTarget(): Pair<java.io.File, android.net.Uri>? =
        try {
            CameraSupport.createImageTarget(app)
        } catch (e: Exception) {
            _state.update { it.copy(errorRes = R.string.error_camera_open) }
            null
        }

    fun isCameraAvailable(): Boolean = CameraSupport.isAvailable(app)

    fun onCameraError(@androidx.annotation.StringRes messageRes: Int) = _state.update { it.copy(errorRes = messageRes) }

    fun onErrorShown() = _state.update { it.copy(errorRes = null) }

    // ---------- распознавание ----------

    fun onRecognizeClick() {
        val current = _state.value
        if (current.imageUri == null) {
            _state.update { it.copy(errorRes = R.string.error_add_photo_first) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isRecognizing = true) }
            val result = recognizer.recognize(current.imageUri, current.name)
            _state.update { state ->
                if (result == null) {
                    state.copy(isRecognizing = false, errorRes = R.string.error_photo_processing)
                } else {
                    state.copy(
                        isRecognizing = false,
                        recognition = result,
                        category = result.category,
                        color = result.color
                    )
                }
            }
        }
    }

    // ---------- сохранение ----------

    fun onSave(onDone: () -> Unit) {
        val s = _state.value
        if (s.name.isBlank()) {
            _state.update { it.copy(errorRes = Messages.NAME_REQUIRED) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val item = ClothingItem(
                id = s.editingId,
                createdAt = s.createdAt,
                name = s.name.trim(),
                imageUri = s.imageUri,
                category = s.category,
                color = s.color,
                seasons = if (s.seasons.isEmpty()) listOf(Season.DEMI) else s.seasons.toList(),
                style = s.style,
                demoImage = s.demoImage
            )
            if (item.id == 0L) {
                repo.addItem(item)
                messages.show(Messages.ITEM_SAVED)
            } else {
                repo.updateItem(item)
                messages.show(Messages.ITEM_UPDATED)
            }
            _state.update { it.copy(isSaving = false) }
            loadedKey = null
            onDone()
        }
    }
}
