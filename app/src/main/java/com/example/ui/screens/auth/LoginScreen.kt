package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.AuthFailureReason
import com.example.domain.PasswordSecurity
import com.example.localization.AppStrings
import com.example.model.Academy
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.theme.LocalAcademyThemeTokens
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer
import com.example.ui.theme.StatusPresent

@Composable
fun LoginScreen(
  profile: Academy,
  language: AppLanguage,
  strings: AppStrings,
  managerAccountNeedsSetup: Boolean,
  isSubmitting: Boolean,
  authError: AuthFailureReason?,
  onClearError: () -> Unit,
  onToggleLanguage: () -> Unit = {},
  onSelectLanguage: (AppLanguage) -> Unit = { target ->
    if (target != language) onToggleLanguage()
  },
  onLogin: (UserRole, String, String) -> Unit = { _, _, _ -> },
  onLoginAuto: (String, String) -> Unit = { id, pass -> onLogin(UserRole.MANAGER, id, pass) },
  onClaimManagerAccount: (String, String, String) -> Unit,
) {
  // rememberSaveable preserves entered credentials even across RTL/LTR layout changes
  var identifier by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var confirmPassword by rememberSaveable { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var languageMenuExpanded by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

  val displayedError = localError ?: authError?.let { mapAuthFailureToMessage(it, strings) }
  val activeLanguageLabel =
    if (language == AppLanguage.AR) "العربية (RTL)" else "Türkçe (LTR)"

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
            .widthIn(max = 560.dp)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Header bar with elegant Language Dropdown
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = profile.displayName(language),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )

          Box {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clickable { languageMenuExpanded = true }
                  .testTag("login_language_dropdown"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Language,
                  contentDescription = strings.languageAndDirectionSection,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = activeLanguageLabel,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                  imageVector = Icons.Rounded.ArrowDropDown,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            DropdownMenu(
              expanded = languageMenuExpanded,
              onDismissRequest = { languageMenuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text("العربية (RTL)") },
                onClick = {
                  onSelectLanguage(AppLanguage.AR)
                  languageMenuExpanded = false
                },
                modifier = Modifier.testTag("login_lang_ar"),
              )
              DropdownMenuItem(
                text = { Text("Türkçe (LTR)") },
                onClick = {
                  onSelectLanguage(AppLanguage.TR)
                  languageMenuExpanded = false
                },
                modifier = Modifier.testTag("login_lang_tr"),
              )
            }
          }
        }

        val tokens = LocalAcademyThemeTokens.current
        // Hero Banner
        Card(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(
              containerColor =
                if (tokens.isBlackGold) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
            ),
          border =
            if (tokens.isBlackGold) BorderStroke(1.dp, tokens.subtleGoldBorderColor) else null,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_hero_gym_1796346403162),
              contentDescription = strings.loginTitle,
              contentScale = ContentScale.Crop,
              alpha = if (tokens.isBlackGold) 0.32f else 0.25f,
              modifier = Modifier.matchParentSize(),
            )
            Box(
              modifier = Modifier.matchParentSize().background(tokens.heroGradientBrush),
            )
            Row(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              AcademyLogoAvatar(profile = profile, size = 64.dp)
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = strings.loginTitle,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (tokens.isBlackGold) MaterialTheme.colorScheme.primary else Color.White,
                )
                Text(
                  text = strings.loginSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.88f),
                )
              }
            }
          }
        }

        // Unified Login Form Card (no manual role selector buttons)
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border =
            BorderStroke(
              1.dp,
              if (tokens.isBlackGold) tokens.subtleGoldBorderColor
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (displayedError != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusAbsentContainer,
                border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("login_error_banner"),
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

            if (managerAccountNeedsSetup) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = strings.managerSetupNeededBanner,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }

            val trimmedIdentifier = identifier.trim()
            val showNationalIdCounter =
              trimmedIdentifier.isNotEmpty() && trimmedIdentifier.all { it in '0'..'9' }
            OutlinedTextField(
              value = identifier,
              onValueChange = {
                identifier = it.filter { ch -> !ch.isWhitespace() }
                localError = null
                onClearError()
              },
              label = { Text(strings.loginIdentifierLabel) },
              placeholder = { Text(strings.loginIdentifierPlaceholder) },
              leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
              supportingText =
                if (showNationalIdCounter) {
                  {
                    Row(modifier = Modifier.fillMaxWidth()) {
                      Text(
                        text = "(${trimmedIdentifier.length} / 11)",
                        style =
                          MaterialTheme.typography.labelSmall.copy(
                            textDirection = TextDirection.Ltr,
                            fontWeight = FontWeight.SemiBold,
                          ),
                        color =
                          if (trimmedIdentifier.length == 11) StatusPresent
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("login_national_id_counter"),
                      )
                    }
                  }
                } else {
                  null
                },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("login_username_input"),
            )

            OutlinedTextField(
              value = password,
              onValueChange = {
                password = it
                localError = null
                onClearError()
              },
              label = { Text(strings.passwordLabel) },
              leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
              trailingIcon = {
                IconButton(
                  onClick = { passwordVisible = !passwordVisible },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector =
                      if (passwordVisible) Icons.Rounded.VisibilityOff
                      else Icons.Rounded.Visibility,
                    contentDescription = strings.passwordLabel,
                  )
                }
              },
              visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
            )

            if (managerAccountNeedsSetup) {
              OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                  confirmPassword = it
                  localError = null
                  onClearError()
                },
                label = { Text(strings.confirmPasswordLabel) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                visualTransformation =
                  if (passwordVisible) VisualTransformation.None
                  else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_manager_confirm_input"),
              )
            }

            Button(
              enabled = !isSubmitting,
              onClick = {
                localError = null
                val trimmedUser = identifier.trim()
                if (managerAccountNeedsSetup) {
                  when {
                    trimmedUser.length < 3 || trimmedUser.any { it.isWhitespace() } ->
                      localError = strings.usernameRequiredError
                    !PasswordSecurity.isValidPassword(password) ->
                      localError = strings.passwordFormatError
                    password != confirmPassword ->
                      localError = strings.passwordMismatchError
                    else ->
                      onClaimManagerAccount(trimmedUser, password, confirmPassword)
                  }
                } else {
                  when {
                    trimmedUser.isBlank() || password.isEmpty() ->
                      localError = strings.invalidCredentialsError
                    else -> onLoginAuto(trimmedUser, password)
                  }
                }
              },
              modifier =
                Modifier.fillMaxWidth()
                  .height(50.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("login_submit_button"),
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
              Text(
                text =
                  if (managerAccountNeedsSetup) strings.saveManagerCredentialsLabel
                  else strings.loginButtonLabel,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

fun mapAuthFailureToMessage(reason: AuthFailureReason, strings: AppStrings): String =
  when (reason) {
    AuthFailureReason.INVALID_PHONE -> strings.academyPhoneLengthError
    AuthFailureReason.EMPTY_USERNAME -> strings.usernameRequiredError
    AuthFailureReason.INVALID_PASSWORD_FORMAT -> strings.passwordFormatError
    AuthFailureReason.PASSWORD_MISMATCH -> strings.passwordMismatchError
    AuthFailureReason.SAME_AS_OLD_PASSWORD -> strings.samePasswordError
    AuthFailureReason.INVALID_NATIONAL_ID -> strings.nationalIdExact11Error
    AuthFailureReason.INVALID_CREDENTIALS -> strings.invalidCredentialsError
    AuthFailureReason.USERNAME_ALREADY_EXISTS -> strings.nationalIdDuplicateError
    AuthFailureReason.USER_NOT_FOUND -> strings.invalidCredentialsError
    AuthFailureReason.ACCOUNT_SUSPENDED -> strings.accountSuspendedError
    AuthFailureReason.ACCOUNT_ARCHIVED -> strings.accountArchivedError
    AuthFailureReason.ACCOUNT_INACTIVE -> strings.accountInactiveError
  }
