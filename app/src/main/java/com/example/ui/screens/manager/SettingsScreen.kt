package com.example.ui.screens.manager

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.RegistrationValidator
import com.example.localization.AppStrings
import com.example.model.AcademyProfile
import com.example.model.AcademyQrPair
import com.example.model.AppLanguage
import com.example.model.AttendanceSettings
import com.example.model.CourseQrTokenBlueprint
import com.example.model.LogoPreset
import com.example.model.QrTokenType
import com.example.model.ThemePreference
import com.example.model.TimeDisplayFormat
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.QrCodeTools
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onUpdateProfile: (AcademyProfile) -> Unit,
  onClearSettingsFeedback: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onSelectTimeFormat: (TimeDisplayFormat) -> Unit = {},
  onLogout: () -> Unit,
  onOpenAbout: (() -> Unit)? = null,
  onOpenSetupWizard: () -> Unit,
  onResetDemoData: () -> Unit,
  onEnsureQrReady: () -> Unit = {},
  onRegenerateQrToken: suspend (QrTokenType) -> Result<AcademyQrPair> = {
    Result.failure(IllegalStateException("QR regeneration unavailable"))
  },
  onSaveAttendanceSettings: (suspend (AttendanceSettings) -> Result<AttendanceSettings>)? = null,
  onPrepareCourseQr: (suspend (courseId: String, sessionId: String?) -> Result<CourseQrTokenBlueprint>)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var nameAr by remember(state.profile) { mutableStateOf(state.profile.nameAr) }
  var nameTr by remember(state.profile) { mutableStateOf(state.profile.nameTr) }
  var tagline by remember(state.profile, state.language) {
    mutableStateOf(state.profile.displayTagline(state.language))
  }
  var city by remember(state.profile, state.language) {
    mutableStateOf(state.profile.displayCity(state.language))
  }
  var phone by remember(state.profile) {
    mutableStateOf(RegistrationValidator.filterDigits(state.profile.phone, maxLength = 11))
  }
  var phoneError by remember { mutableStateOf<String?>(null) }
  var resetConfirmed by remember { mutableStateOf(false) }

  val permissions = state.permissions

  SideEffect {
    Log.i(
      "SettingsQrDiag",
      "SettingsScreen_COMPOSE: activeUserId=${state.activeUserId}, currentRole=${state.currentRole}, activeCenterId=${state.activeCenterId}, canManageAcademySettings=${permissions.canManageAcademySettings}, canResetDemoData=${permissions.canResetDemoData}, appVersion=${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE})",
    )
  }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          onUpdateProfile(state.profile.copy(customLogoUri = uri.toString()))
        }
      },
    )

  var languageMenuExpanded by remember { mutableStateOf(false) }
  var themeMenuExpanded by remember { mutableStateOf(false) }
  var timeFormatMenuExpanded by remember { mutableStateOf(false) }
  var brandingSectionExpanded by remember { mutableStateOf(false) }
  var advancedSystemExpanded by remember { mutableStateOf(false) }
  var showResetConfirm by remember { mutableStateOf(false) }

  val currentTimeFormatLabel =
    if (state.timeDisplayFormat == TimeDisplayFormat.HOUR_24) strings.timeFormat24h
    else strings.timeFormat12h

  val currentLanguageLabel =
    if (state.language == AppLanguage.AR) "العربية (RTL)" else "Türkçe (LTR)"
  val currentThemeLabel =
    when (state.themePreference) {
      ThemePreference.BLACK_GOLD -> strings.themeBlackGold
      ThemePreference.SYSTEM -> strings.themeSystem
      ThemePreference.LIGHT -> strings.themeLight
      ThemePreference.DARK -> strings.themeDark
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().imePadding().testTag("settings_list"),
    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Appearance, Language (Dropdowns) & Time Format Section
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Language & Direction Dropdown
          ExposedDropdownMenuBox(
            expanded = languageMenuExpanded,
            onExpandedChange = { languageMenuExpanded = !languageMenuExpanded },
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = currentLanguageLabel,
              onValueChange = {},
              readOnly = true,
              label = { Text(strings.languageAndDirectionSection) },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = languageMenuExpanded)
              },
              singleLine = true,
              modifier =
                Modifier.fillMaxWidth()
                  .menuAnchor()
                  .testTag("settings_language_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = languageMenuExpanded,
              onDismissRequest = { languageMenuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text("العربية (RTL)") },
                onClick = {
                  onSelectLanguage(AppLanguage.AR)
                  languageMenuExpanded = false
                },
                modifier = Modifier.testTag("settings_lang_ar"),
              )
              DropdownMenuItem(
                text = { Text("Türkçe (LTR)") },
                onClick = {
                  onSelectLanguage(AppLanguage.TR)
                  languageMenuExpanded = false
                },
                modifier = Modifier.testTag("settings_lang_tr"),
              )
            }
          }

          // Theme Dropdown
          ExposedDropdownMenuBox(
            expanded = themeMenuExpanded,
            onExpandedChange = { themeMenuExpanded = !themeMenuExpanded },
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = currentThemeLabel,
              onValueChange = {},
              readOnly = true,
              label = { Text(strings.appearanceSection) },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = themeMenuExpanded)
              },
              singleLine = true,
              modifier =
                Modifier.fillMaxWidth()
                  .menuAnchor()
                  .testTag("settings_theme_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = themeMenuExpanded,
              onDismissRequest = { themeMenuExpanded = false },
            ) {
              listOf(
                Triple(ThemePreference.BLACK_GOLD, strings.themeBlackGold, "settings_theme_black_gold"),
                Triple(ThemePreference.SYSTEM, strings.themeSystem, "settings_theme_system"),
                Triple(ThemePreference.LIGHT, strings.themeLight, "settings_theme_light"),
                Triple(ThemePreference.DARK, strings.themeDark, "settings_theme_dark"),
              ).forEach { (pref, label, tag) ->
                DropdownMenuItem(
                  text = { Text(label) },
                  onClick = {
                    onSelectTheme(pref)
                    themeMenuExpanded = false
                  },
                  modifier = Modifier.testTag(tag),
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

          ExposedDropdownMenuBox(
            expanded = timeFormatMenuExpanded,
            onExpandedChange = { timeFormatMenuExpanded = !timeFormatMenuExpanded },
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedTextField(
              value = currentTimeFormatLabel,
              onValueChange = {},
              readOnly = true,
              label = { Text(strings.timeDisplayFormatLabel) },
              trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = timeFormatMenuExpanded)
              },
              singleLine = true,
              modifier =
                Modifier.fillMaxWidth()
                  .menuAnchor()
                  .testTag("settings_time_format_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = timeFormatMenuExpanded,
              onDismissRequest = { timeFormatMenuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text(strings.timeFormat24h) },
                onClick = {
                  onSelectTimeFormat(TimeDisplayFormat.HOUR_24)
                  timeFormatMenuExpanded = false
                },
                modifier = Modifier.testTag("settings_time_24h"),
              )
              DropdownMenuItem(
                text = { Text(strings.timeFormat12h) },
                onClick = {
                  onSelectTimeFormat(TimeDisplayFormat.HOUR_12)
                  timeFormatMenuExpanded = false
                },
                modifier = Modifier.testTag("settings_time_12h"),
              )
            }
          }
        }
      }
    }

    // 2. Academy Branding & Logo (Static Gate QR codes now live inside AttendanceScreen)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // 3. Academy Branding & Logo (Collapsible to reduce clutter)
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().testTag("settings_branding_card"),
        ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable { brandingSectionExpanded = !brandingSectionExpanded }
                .testTag("settings_branding_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AcademyLogoAvatar(profile = state.profile, size = 48.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.academyBrandingSection,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = state.profile.displayName(state.language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              imageVector =
                if (brandingSectionExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          AnimatedVisibility(visible = brandingSectionExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          if (!permissions.canManageAcademySettings) {
            Text(
              text = strings.coachReadOnlyNotice,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "${state.profile.displayCity(state.language)} • ${state.profile.phone}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {

          OutlinedTextField(
            value = if (state.language == AppLanguage.AR) nameAr else nameTr,
            onValueChange = {
              if (state.language == AppLanguage.AR) nameAr = it else nameTr = it
              onClearSettingsFeedback()
            },
            label = {
              Text(
                if (state.language == AppLanguage.AR) strings.academyNameArLabel
                else strings.academyNameTrLabel,
              )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          OutlinedTextField(
            value = tagline,
            onValueChange = {
              tagline = it
              onClearSettingsFeedback()
            },
            label = { Text(strings.taglineLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = city,
              onValueChange = {
                city = it
                onClearSettingsFeedback()
              },
              label = { Text(strings.cityLabel) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = phone,
              onValueChange = {
                phone = RegistrationValidator.filterDigits(it, maxLength = 11)
                phoneError = null
                onClearSettingsFeedback()
              },
              label = { Text(strings.phoneLabel) },
              supportingText = { Text("${phone.length} / 10-11") },
              isError = phoneError != null || (phone.isNotEmpty() && !RegistrationValidator.isValidPhone(phone)),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("settings_academy_phone_input"),
            )
          }

          val activePhoneError =
            phoneError ?: if (state.settingsSaveError != null) strings.academyPhoneLengthError else null
          if (activePhoneError != null) {
            Text(
              text = activePhoneError,
              style = MaterialTheme.typography.bodySmall,
              color = StatusAbsent,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.testTag("settings_phone_error"),
            )
          } else if (state.settingsSaveSuccess) {
            Text(
              text = strings.profileSavedNotice,
              style = MaterialTheme.typography.bodySmall,
              color = StatusPresent,
              fontWeight = FontWeight.SemiBold,
            )
          }

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
              LogoPreset.EMBLEM_CREST to strings.logoPresetCrest,
              LogoPreset.BOXING_SHIELD to strings.logoPresetShield,
              LogoPreset.SLATE_RING to strings.logoPresetRing,
              LogoPreset.GOLD_GLOVE to strings.logoPresetGlove,
            ).forEach { (preset, label) ->
              FilterChip(
                selected = state.profile.logoPreset == preset && state.profile.customLogoUri == null,
                onClick = {
                  onUpdateProfile(state.profile.copy(logoPreset = preset, customLogoUri = null))
                },
                label = { Text(label) },
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.pickFromGallery)
            }
            Button(
              onClick = {
                if (!RegistrationValidator.isValidPhone(phone)) {
                  phoneError = strings.academyPhoneLengthError
                  return@Button
                }
                phoneError = null
                onUpdateProfile(
                  state.profile.copy(
                    nameAr = nameAr.ifBlank { state.profile.nameAr },
                    nameTr = nameTr.ifBlank { state.profile.nameTr },
                    taglineAr =
                      if (state.language == AppLanguage.AR) tagline else state.profile.taglineAr,
                    taglineTr =
                      if (state.language == AppLanguage.TR) tagline else state.profile.taglineTr,
                    cityAr = if (state.language == AppLanguage.AR) city else state.profile.cityAr,
                    cityTr = if (state.language == AppLanguage.TR) city else state.profile.cityTr,
                    phone = phone,
                  ),
                )
              },
              modifier = Modifier.weight(0.7f).testTag("settings_save_profile_button"),
            ) {
              Text(strings.saveLabel)
            }
          }
          }
          }
          }
        }
        }
      }
    }

    // Session & Setup Actions (Logout replaces insecure role switch)
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          var showLogoutConfirm by remember { mutableStateOf(false) }

          if (onOpenAbout != null) {
            OutlinedButton(
              onClick = onOpenAbout,
              modifier =
                Modifier.fillMaxWidth()
                  .height(48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("settings_about_button"),
            ) {
              Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.navAbout, fontWeight = FontWeight.SemiBold)
            }
          }

          Button(
            onClick = { showLogoutConfirm = true },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("logout_button"),
          ) {
            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.logoutLabel, fontWeight = FontWeight.Bold)
          }

          if (showLogoutConfirm) {
            AlertDialog(
              onDismissRequest = { showLogoutConfirm = false },
              title = { Text(strings.logoutConfirmTitle, fontWeight = FontWeight.Bold) },
              text = { Text(strings.logoutConfirmMessage) },
              confirmButton = {
                Button(
                  onClick = {
                    showLogoutConfirm = false
                    onLogout()
                  },
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.error,
                      contentColor = MaterialTheme.colorScheme.onError,
                    ),
                  modifier = Modifier.testTag("confirm_logout_btn"),
                ) {
                  Text(strings.logoutLabel, fontWeight = FontWeight.Bold)
                }
              },
              dismissButton = {
                TextButton(
                  onClick = { showLogoutConfirm = false },
                  modifier = Modifier.testTag("cancel_logout_btn"),
                ) {
                  Text(strings.cancelLabel)
                }
              },
              modifier = Modifier.testTag("confirm_logout_dialog"),
            )
          }

          if (permissions.canResetDemoData) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { advancedSystemExpanded = !advancedSystemExpanded }
                  .padding(vertical = 4.dp)
                  .testTag("settings_advanced_toggle"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  if (state.language == AppLanguage.AR) "خيارات النظام المتقدمة"
                  else "Gelişmiş Sistem Seçenekleri",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Icon(
                imageVector =
                  if (advancedSystemExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            AnimatedVisibility(visible = advancedSystemExpanded) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                  onClick = onOpenSetupWizard,
                  modifier = Modifier.fillMaxWidth().testTag("settings_setup_wizard_btn"),
                ) {
                  Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(strings.openSetupWizard)
                }

                OutlinedButton(
                  onClick = { showResetConfirm = true },
                  colors =
                    ButtonDefaults.outlinedButtonColors(
                      contentColor = MaterialTheme.colorScheme.error,
                    ),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                  modifier = Modifier.fillMaxWidth().testTag("settings_reset_demo_btn"),
                ) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(strings.resetDemoData)
                }

                if (resetConfirmed) {
                  Text(
                    text = strings.demoDataResetNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text(strings.resetDemoData, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          if (state.language == AppLanguage.AR)
            "هل أنت متأكد من إعادة ضبط البيانات التجريبية؟ سيتم استبدال البيانات الحالية بالبيانات الافتراضية."
          else
            "Demo verilerini sıfırlamak istediğinizden emin misiniz? Mevcut veriler varsayılan verilerle değiştirilecektir.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showResetConfirm = false
            onResetDemoData()
            resetConfirmed = true
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.testTag("confirm_reset_demo_btn"),
        ) {
          Text(strings.resetDemoData)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text(strings.cancelLabel)
        }
      },
    )
  }
}
