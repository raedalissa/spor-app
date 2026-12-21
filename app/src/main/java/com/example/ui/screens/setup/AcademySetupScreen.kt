package com.example.ui.screens.setup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.AuthFailureReason
import com.example.domain.PasswordSecurity
import com.example.domain.RegistrationValidator
import com.example.localization.AppStrings
import com.example.model.AcademyProfile
import com.example.model.AppLanguage
import com.example.model.LogoPreset
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.LanguageTogglePill
import com.example.ui.screens.auth.mapAuthFailureToMessage
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusAbsentContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademySetupScreen(
  initialProfile: AcademyProfile,
  language: AppLanguage,
  strings: AppStrings,
  isSubmitting: Boolean,
  authError: AuthFailureReason?,
  onClearError: () -> Unit,
  onToggleLanguage: () -> Unit,
  onCompleteSetup: (AcademyProfile, String, String, String) -> Unit,
) {
  var nameAr by remember(initialProfile) { mutableStateOf(initialProfile.nameAr) }
  var nameTr by remember(initialProfile) { mutableStateOf(initialProfile.nameTr) }
  var taglineAr by remember(initialProfile) { mutableStateOf(initialProfile.taglineAr) }
  var taglineTr by remember(initialProfile) { mutableStateOf(initialProfile.taglineTr) }
  var cityAr by remember(initialProfile) { mutableStateOf(initialProfile.cityAr) }
  var cityTr by remember(initialProfile) { mutableStateOf(initialProfile.cityTr) }
  var phone by remember(initialProfile) {
    mutableStateOf(RegistrationValidator.filterDigits(initialProfile.phone, maxLength = 11))
  }
  var currency by remember(initialProfile) { mutableStateOf(initialProfile.currencySymbol) }
  var logoPreset by remember(initialProfile) { mutableStateOf(initialProfile.logoPreset) }
  var customLogoUri by remember(initialProfile) { mutableStateOf(initialProfile.customLogoUri) }

  var managerUsername by remember { mutableStateOf("") }
  var managerPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var localError by remember { mutableStateOf<String?>(null) }

  val displayedError = localError ?: authError?.let { mapAuthFailureToMessage(it, strings) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          customLogoUri = uri.toString()
        }
      },
    )

  val draftProfile =
    AcademyProfile(
      centerId = initialProfile.centerId,
      nameAr = nameAr.ifBlank { initialProfile.nameAr },
      nameTr = nameTr.ifBlank { initialProfile.nameTr },
      taglineAr = taglineAr.ifBlank { initialProfile.taglineAr },
      taglineTr = taglineTr.ifBlank { initialProfile.taglineTr },
      cityAr = cityAr.ifBlank { initialProfile.cityAr },
      cityTr = cityTr.ifBlank { initialProfile.cityTr },
      phone = phone,
      currencySymbol = currency,
      logoPreset = logoPreset,
      customLogoUri = customLogoUri,
    )

  fun submitSetup() {
    localError = null
    val trimmedUser = managerUsername.trim()
    when {
      !RegistrationValidator.isValidPhone(phone) ->
        localError = strings.academyPhoneLengthError
      trimmedUser.length < 3 || trimmedUser.any { it.isWhitespace() } ->
        localError = strings.usernameRequiredError
      !PasswordSecurity.isValidPassword(managerPassword) ->
        localError = strings.passwordFormatError
      managerPassword != confirmPassword ->
        localError = strings.passwordMismatchError
      else ->
        onCompleteSetup(draftProfile, trimmedUser, managerPassword, confirmPassword)
    }
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .imePadding()
          .verticalScroll(rememberScrollState()),
    ) {
      val isWide = maxWidth >= 800.dp
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 960.dp)
            .align(Alignment.TopCenter)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Top Bar: Badge + Language Switch
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.SportsMma,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = strings.setupWelcomeBadge,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
          LanguageTogglePill(language = language, onToggle = onToggleLanguage)
        }

        // Hero Welcome Banner
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(id = R.drawable.img_hero_gym_1796346403162),
              contentDescription = strings.setupTitle,
              contentScale = ContentScale.Crop,
              alpha = 0.25f,
              modifier = Modifier.matchParentSize(),
            )
            Box(
              modifier =
                Modifier.matchParentSize()
                  .background(
                    Brush.horizontalGradient(
                      listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                      ),
                    ),
                  ),
            )
            Row(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              AcademyLogoAvatar(profile = draftProfile, size = 68.dp)
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = draftProfile.displayName(language),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = strings.setupSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.88f),
                )
              }
            }
          }
        }

        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            SetupBrandingFormCard(
              language = language,
              strings = strings,
              nameAr = nameAr,
              onNameArChange = { nameAr = it },
              nameTr = nameTr,
              onNameTrChange = { nameTr = it },
              tagline = if (language == AppLanguage.AR) taglineAr else taglineTr,
              onTaglineChange = {
                if (language == AppLanguage.AR) taglineAr = it else taglineTr = it
              },
              city = if (language == AppLanguage.AR) cityAr else cityTr,
              onCityChange = { if (language == AppLanguage.AR) cityAr = it else cityTr = it },
              phone = phone,
              onPhoneChange = {
                phone = RegistrationValidator.filterDigits(it, maxLength = 11)
                localError = null
                onClearError()
              },
              currency = currency,
              onCurrencyChange = { currency = it },
              logoPreset = logoPreset,
              onLogoPresetChange = {
                logoPreset = it
                customLogoUri = null
              },
              onPickFromGallery = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              modifier = Modifier.weight(1.25f),
            )
            ManagerAccountSetupCard(
              strings = strings,
              username = managerUsername,
              onUsernameChange = {
                managerUsername = it.filter { ch -> !ch.isWhitespace() }
                localError = null
                onClearError()
              },
              password = managerPassword,
              onPasswordChange = {
                managerPassword = it
                localError = null
                onClearError()
              },
              confirmPassword = confirmPassword,
              onConfirmPasswordChange = {
                confirmPassword = it
                localError = null
                onClearError()
              },
              isSubmitting = isSubmitting,
              errorText = displayedError,
              onLaunch = ::submitSetup,
              modifier = Modifier.weight(1f),
            )
          }
        } else {
          SetupBrandingFormCard(
            language = language,
            strings = strings,
            nameAr = nameAr,
            onNameArChange = { nameAr = it },
            nameTr = nameTr,
            onNameTrChange = { nameTr = it },
            tagline = if (language == AppLanguage.AR) taglineAr else taglineTr,
            onTaglineChange = {
              if (language == AppLanguage.AR) taglineAr = it else taglineTr = it
            },
            city = if (language == AppLanguage.AR) cityAr else cityTr,
            onCityChange = { if (language == AppLanguage.AR) cityAr = it else cityTr = it },
            phone = phone,
            onPhoneChange = {
              phone = RegistrationValidator.filterDigits(it, maxLength = 11)
              localError = null
              onClearError()
            },
            currency = currency,
            onCurrencyChange = { currency = it },
            logoPreset = logoPreset,
            onLogoPresetChange = {
              logoPreset = it
              customLogoUri = null
            },
            onPickFromGallery = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
          )
          ManagerAccountSetupCard(
            strings = strings,
            username = managerUsername,
            onUsernameChange = {
              managerUsername = it.filter { ch -> !ch.isWhitespace() }
              localError = null
              onClearError()
            },
            password = managerPassword,
            onPasswordChange = {
              managerPassword = it
              localError = null
              onClearError()
            },
            confirmPassword = confirmPassword,
            onConfirmPasswordChange = {
              confirmPassword = it
              localError = null
              onClearError()
            },
            isSubmitting = isSubmitting,
            errorText = displayedError,
            onLaunch = ::submitSetup,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetupBrandingFormCard(
  language: AppLanguage,
  strings: AppStrings,
  nameAr: String,
  onNameArChange: (String) -> Unit,
  nameTr: String,
  onNameTrChange: (String) -> Unit,
  tagline: String,
  onTaglineChange: (String) -> Unit,
  city: String,
  onCityChange: (String) -> Unit,
  phone: String,
  onPhoneChange: (String) -> Unit,
  currency: String,
  onCurrencyChange: (String) -> Unit,
  logoPreset: LogoPreset,
  onLogoPresetChange: (LogoPreset) -> Unit,
  onPickFromGallery: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = strings.academyBrandingSection,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )

      OutlinedTextField(
        value = if (language == AppLanguage.AR) nameAr else nameTr,
        onValueChange = if (language == AppLanguage.AR) onNameArChange else onNameTrChange,
        label = {
          Text(
            if (language == AppLanguage.AR) strings.academyNameArLabel else strings.academyNameTrLabel,
          )
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("setup_academy_name_input"),
      )

      OutlinedTextField(
        value = tagline,
        onValueChange = onTaglineChange,
        label = { Text(strings.taglineLabel) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = city,
          onValueChange = onCityChange,
          label = { Text(strings.cityLabel) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = onPhoneChange,
          label = { Text(strings.phoneLabel) },
          supportingText = { Text("${phone.length} / 10-11") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          isError = phone.isNotEmpty() && !RegistrationValidator.isValidPhone(phone),
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("setup_academy_phone_input"),
        )
      }

      Text(
        text = strings.currencyLabel,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("₺", "$", "€", "ر.س").forEach { sym ->
          FilterChip(
            selected = currency == sym,
            onClick = { onCurrencyChange(sym) },
            label = { Text(sym, fontWeight = FontWeight.Bold) },
          )
        }
      }

      Text(
        text = strings.chooseLogoLabel,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val presets =
          listOf(
            LogoPreset.EMBLEM_CREST to strings.logoPresetCrest,
            LogoPreset.BOXING_SHIELD to strings.logoPresetShield,
            LogoPreset.SLATE_RING to strings.logoPresetRing,
            LogoPreset.GOLD_GLOVE to strings.logoPresetGlove,
          )
        presets.forEach { (preset, label) ->
          FilterChip(
            selected = logoPreset == preset,
            onClick = { onLogoPresetChange(preset) },
            label = { Text(label) },
          )
        }
      }

      OutlinedButton(
        onClick = onPickFromGallery,
        modifier = Modifier.fillMaxWidth().testTag("pick_logo_gallery_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.PhotoLibrary,
          contentDescription = strings.pickFromGallery,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(strings.pickFromGallery)
      }
    }
  }
}

@Composable
private fun ManagerAccountSetupCard(
  strings: AppStrings,
  username: String,
  onUsernameChange: (String) -> Unit,
  password: String,
  onPasswordChange: (String) -> Unit,
  confirmPassword: String,
  onConfirmPasswordChange: (String) -> Unit,
  isSubmitting: Boolean,
  errorText: String?,
  onLaunch: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var passwordVisible by remember { mutableStateOf(false) }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.AdminPanelSettings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = strings.managerAccountSectionTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      Text(
        text = strings.managerSetupNotice,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (errorText != null) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = StatusAbsentContainer,
          border = BorderStroke(1.dp, StatusAbsent.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().testTag("setup_error_banner"),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = StatusAbsent,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = errorText,
              style = MaterialTheme.typography.bodySmall,
              color = StatusAbsent,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      OutlinedTextField(
        value = username,
        onValueChange = onUsernameChange,
        label = { Text(strings.managerUsernameLabel) },
        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("setup_manager_username_input"),
      )

      OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(strings.managerPasswordLabel) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(
            onClick = { passwordVisible = !passwordVisible },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector =
                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = strings.managerPasswordLabel,
            )
          }
        },
        visualTransformation =
          if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("setup_manager_password_input"),
      )

      OutlinedTextField(
        value = confirmPassword,
        onValueChange = onConfirmPasswordChange,
        label = { Text(strings.confirmPasswordLabel) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        visualTransformation =
          if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("setup_manager_confirm_input"),
      )

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        enabled = !isSubmitting,
        onClick = onLaunch,
        modifier =
          Modifier.fillMaxWidth()
            .height(50.dp)
            .minimumInteractiveComponentSize()
            .testTag("setup_launch_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(strings.saveAndLaunch, fontWeight = FontWeight.Bold)
      }
    }
  }
}
