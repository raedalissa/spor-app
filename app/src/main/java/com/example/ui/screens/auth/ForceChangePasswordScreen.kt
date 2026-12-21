package com.example.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.repository.AuthFailureReason
import com.example.domain.PasswordSecurity
import com.example.localization.AppStrings
import com.example.model.Academy
import com.example.model.AppLanguage
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer

@Composable
fun ForceChangePasswordScreen(
  profile: Academy,
  username: String,
  language: AppLanguage,
  strings: AppStrings,
  isSubmitting: Boolean,
  authError: AuthFailureReason?,
  onClearError: () -> Unit,
  onToggleLanguage: () -> Unit,
  onChangePassword: (String, String) -> Unit,
  onLogout: () -> Unit,
) {
  // Prevent system back button from bypassing mandatory password change
  BackHandler { onLogout() }

  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

  val displayedError = localError ?: authError?.let { mapAuthFailureToMessage(it, strings) }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .imePadding()
          .verticalScroll(rememberScrollState()),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 540.dp)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AcademyLogoAvatar(profile = profile, size = 38.dp)
            Text(
              text = profile.displayName(language),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          LanguageTogglePill(language = language, onToggle = onToggleLanguage)
        }

        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.LockReset,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
              )
              Column {
                Text(
                  text = strings.forceChangePasswordTitle,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                )
                if (username.isNotBlank()) {
                  Text(
                    text = "${strings.usernameNationalIdLabel}: $username",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            Text(
              text = strings.forceChangePasswordSubtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = strings.passwordRequirementsHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(12.dp),
              )
            }

            if (displayedError != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusAbsentContainer,
                border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("force_change_error_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = StatusAbsent,
                  )
                  Text(
                    text = displayedError,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusAbsent,
                  )
                }
              }
            }

            OutlinedTextField(
              value = newPassword,
              onValueChange = {
                newPassword = it
                localError = null
                onClearError()
              },
              label = { Text(strings.newPasswordLabel) },
              trailingIcon = {
                IconButton(
                  onClick = { passwordVisible = !passwordVisible },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector =
                      if (passwordVisible) Icons.Rounded.VisibilityOff
                      else Icons.Rounded.Visibility,
                    contentDescription = strings.newPasswordLabel,
                  )
                }
              },
              visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("force_new_password_input"),
            )

            OutlinedTextField(
              value = confirmPassword,
              onValueChange = {
                confirmPassword = it
                localError = null
                onClearError()
              },
              label = { Text(strings.confirmNewPasswordLabel) },
              visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("force_confirm_password_input"),
            )

            Button(
              enabled = !isSubmitting,
              onClick = {
                localError = null
                when {
                  !PasswordSecurity.isValidPassword(newPassword) ->
                    localError = strings.passwordFormatError
                  newPassword != confirmPassword ->
                    localError = strings.passwordMismatchError
                  else -> onChangePassword(newPassword, confirmPassword)
                }
              },
              modifier =
                Modifier.fillMaxWidth()
                  .height(50.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("force_change_submit_button"),
              shape = MaterialTheme.shapes.medium,
            ) {
              if (isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
              }
              Text(strings.updatePasswordAndEnterLabel, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
              onClick = onLogout,
              modifier =
                Modifier.fillMaxWidth()
                  .height(48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("force_change_logout_button"),
              shape = MaterialTheme.shapes.medium,
            ) {
              Icon(
                imageVector = Icons.Rounded.Logout,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.logoutLabel)
            }
          }
        }
      }
    }
  }
}
