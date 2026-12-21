package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.localization.AppStrings
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusExpiringContainer
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusPresentContainer
import com.example.ui.viewmodel.AcademyUiState

@Composable
fun AboutScreen(
  state: AcademyUiState,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val appName = context.getString(R.string.app_name)
  val qrReady = state.academyQrPair != null

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("about_screen_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AcademyLogoAvatar(profile = state.profile, size = 72.dp)
          Text(
            text = appName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = state.profile.displayName(state.language),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
          StatusBadge(
            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            textColor = MaterialTheme.colorScheme.onPrimaryContainer,
            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.testTag("about_version_badge"),
          )
          Text(
            text = strings.aboutDescription,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = strings.aboutAppTitle,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.aboutAppTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

          AboutInfoRow(
            icon = Icons.Rounded.Apps,
            label = strings.aboutVersionNameLabel,
            value = BuildConfig.VERSION_NAME,
            valueTag = "about_version_name",
          )
          AboutInfoRow(
            icon = Icons.Rounded.Build,
            label = strings.aboutVersionCodeLabel,
            value = BuildConfig.VERSION_CODE.toString(),
            valueTag = "about_version_code",
          )
          AboutInfoRow(
            icon = Icons.Rounded.Info,
            label = strings.aboutPackageIdLabel,
            value = BuildConfig.APPLICATION_ID,
            valueTag = "about_package_id",
          )
          AboutInfoRow(
            icon = Icons.Rounded.Build,
            label = strings.aboutBuildTypeLabel,
            value = BuildConfig.BUILD_TYPE,
            valueTag = "about_build_type",
          )
          AboutInfoRow(
            icon = Icons.Rounded.Domain,
            label = strings.aboutAcademyCenterLabel,
            value = state.activeCenterId,
            valueTag = "about_center_id",
          )
          AboutInfoRow(
            icon = Icons.Rounded.VerifiedUser,
            label = strings.aboutCurrentRoleLabel,
            value = state.currentRole.name,
            valueTag = "about_current_role",
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.QrCode2,
                contentDescription = strings.aboutQrStatusLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.aboutQrStatusLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusBadge(
              text = if (qrReady) strings.aboutQrReadyValue else strings.aboutQrPendingValue,
              textColor = if (qrReady) StatusPresent else StatusExpiring,
              backgroundColor = if (qrReady) StatusPresentContainer else StatusExpiringContainer,
              modifier = Modifier.testTag("about_qr_status"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AboutInfoRow(
  icon: ImageVector,
  label: String,
  value: String,
  valueTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.testTag(valueTag),
    )
  }
}
