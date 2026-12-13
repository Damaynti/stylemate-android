package app.stylemate.presentation.screens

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
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.stylemate.R
import app.stylemate.presentation.auth.AuthMode
import app.stylemate.presentation.auth.AuthViewModel
import app.stylemate.presentation.components.PrimaryButton
import app.stylemate.presentation.theme.Dimens
import app.stylemate.presentation.theme.Palette

/**
 * Вход и регистрация.
 *
 * Одна форма на два режима: переключатель меняет только подписи и лишнее поле
 * с повтором пароля. Вся проверка (в том числе «такой логин уже есть») —
 * в [AuthViewModel] и `AuthRepository`, экран ничего не решает.
 */
@Composable
fun AuthScreen(vm: AuthViewModel, onLoggedIn: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val isRegister = state.mode == AuthMode.REGISTER

    // Успешный вход: сообщаем навигации, что можно показывать гардероб.
    LaunchedEffect(state.loggedInAs) {
        if (state.loggedInAs != null) onLoggedIn()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding)
    ) {
        Spacer(Modifier.height(48.dp))

        // ---------- шапка ----------
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Palette.AccentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Checkroom,
                contentDescription = null,
                tint = Palette.AccentInk,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "StyleMate",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Palette.AccentInk
        )
        Text(
            stringResource(if (isRegister) R.string.auth_register_title else R.string.auth_login_title),
            style = MaterialTheme.typography.headlineLarge,
            color = Palette.Ink,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (isRegister) R.string.auth_register_subtitle else R.string.auth_login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.InkSecondary
        )

        Spacer(Modifier.height(22.dp))

        // ---------- форма ----------
        Surface(
            shape = RoundedCornerShape(Dimens.CardRadius),
            color = Palette.Surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                AuthField(
                    value = state.login,
                    onValueChange = vm::onLoginChange,
                    label = stringResource(R.string.auth_login_label),
                    hint = stringResource(R.string.auth_login_hint)
                )

                Spacer(Modifier.height(12.dp))

                AuthField(
                    value = state.password,
                    onValueChange = vm::onPasswordChange,
                    label = stringResource(R.string.auth_password_label),
                    hint = if (isRegister) stringResource(R.string.auth_password_hint_register)
                    else stringResource(R.string.auth_password_hint_login),
                    password = true
                )

                if (isRegister) {
                    Spacer(Modifier.height(12.dp))
                    AuthField(
                        value = state.passwordRepeat,
                        onValueChange = vm::onPasswordRepeatChange,
                        label = stringResource(R.string.auth_password_repeat_label),
                        hint = stringResource(R.string.auth_password_repeat_hint),
                        password = true
                    )
                }

                // ---------- ошибка ----------
                state.errorRes?.let { res ->
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Palette.Danger.copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = Palette.Danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            stringResource(res),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.Danger,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (state.isBusy) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = Palette.AccentInk,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    PrimaryButton(
                        text = stringResource(
                            if (isRegister) R.string.auth_register_button else R.string.auth_login_button
                        ),
                        onClick = vm::onSubmit,
                        enabled = state.canSubmit
                    )
                }
            }
        }

        // ---------- переключатель режима ----------
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(
                    if (isRegister) R.string.auth_have_account else R.string.auth_no_account
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.InkTertiary
            )
            TextButton(
                onClick = { vm.onModeChange(if (isRegister) AuthMode.LOGIN else AuthMode.REGISTER) }
            ) {
                Text(
                    stringResource(
                        if (isRegister) R.string.auth_go_login else R.string.auth_go_register
                    ),
                    color = Palette.AccentInk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }

        if (!state.hasUsers && !isRegister) {
            Text(
                stringResource(R.string.auth_first_run_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.InkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.auth_local_note),
            style = MaterialTheme.typography.labelSmall,
            color = Palette.InkTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )
        Spacer(Modifier.height(40.dp))
    }
}

/** Поле формы: белая поверхность, как в остальных экранах приложения. */
@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
    password: Boolean = false
) {
    Column {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Palette.InkTertiary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = { Text(hint, color = Palette.InkTertiary, fontSize = 13.sp) },
            visualTransformation = if (password) PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Palette.Surface,
                unfocusedContainerColor = Palette.Surface,
                focusedBorderColor = Palette.AccentInk,
                unfocusedBorderColor = Palette.Line,
                focusedTextColor = Palette.Ink,
                unfocusedTextColor = Palette.Ink,
                cursorColor = Palette.AccentInk
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
