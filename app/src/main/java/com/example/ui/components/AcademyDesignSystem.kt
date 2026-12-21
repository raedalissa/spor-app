package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAcademyThemeTokens

/**
 * Unified Academy Luxury Card that automatically adapts between:
 * - Black & Gold Royal Theme (dark gradient surface + thin gold/neutral border)
 * - Classic Light / Dark Themes (clean flat M3 card surface + neutral outline)
 */
@Composable
fun AcademyLuxuryCard(
  modifier: Modifier = Modifier,
  shape: Shape = MaterialTheme.shapes.large,
  goldBorder: Boolean = false,
  elevation: Dp? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalAcademyThemeTokens.current
  val borderColor = if (goldBorder) tokens.subtleGoldBorderColor else tokens.cardBorderColor
  val resolvedElevation = elevation ?: if (tokens.isBlackGold) 4.dp else 0.dp
  val clickMod =
    if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

  Card(
    modifier = modifier.clip(shape).then(clickMod),
    shape = shape,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = resolvedElevation),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().background(tokens.cardGradientBrush),
      content = content,
    )
  }
}

/**
 * Section header with a refined vertical accent bar (automatically mirrors in RTL / LTR).
 */
@Composable
fun AcademySectionTitle(
  title: String,
  modifier: Modifier = Modifier,
  actionText: String? = null,
  onAction: (() -> Unit)? = null,
) {
  val tokens = LocalAcademyThemeTokens.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.width(4.dp)
            .height(18.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(tokens.goldBrush),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (actionText != null && onAction != null) {
      Text(
        text = actionText,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier =
          Modifier.clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onAction)
            .padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}

/**
 * Compact, balanced dashboard hub tile representing a real Academy module.
 * Displays real DB counts and optional pending alert badges without hardcoded values.
 */
@Composable
fun AcademyHubTileCard(
  title: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  valueText: String? = null,
  badgeCount: Int = 0,
  badgeLabel: String? = null,
  highlighted: Boolean = false,
) {
  val tokens = LocalAcademyThemeTokens.current
  val iconTint = if (tokens.isBlackGold) tokens.accentGold else MaterialTheme.colorScheme.primary
  val iconBg = if (tokens.isBlackGold) tokens.iconBadgeBg else MaterialTheme.colorScheme.primaryContainer

  AcademyLuxuryCard(
    modifier = modifier.minimumInteractiveComponentSize().heightIn(min = 96.dp),
    shape = MaterialTheme.shapes.medium,
    goldBorder = highlighted || badgeCount > 0,
    onClick = onClick,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(iconBg)
              .then(
                if (tokens.isBlackGold) {
                  Modifier.border(
                    width = 1.dp,
                    color = tokens.subtleGoldBorderColor,
                    shape = RoundedCornerShape(12.dp),
                  )
                } else {
                  Modifier
                },
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(21.dp),
          )
        }

        if (badgeCount > 0) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.error,
          ) {
            Text(
              text = if (badgeCount > 99) "99+" else badgeCount.toString(),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onError,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        } else if (!valueText.isNullOrBlank()) {
          Text(
            text = valueText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (tokens.isBlackGold) tokens.accentGoldSoft else MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (badgeCount > 0 && !badgeLabel.isNullOrBlank()) {
          Text(
            text = "$badgeCount $badgeLabel",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

/**
 * Gold-accented icon badge used across headers, cards, and modals.
 */
@Composable
fun AcademyAccentIconBadge(
  icon: ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  size: Dp = 42.dp,
  tint: Color? = null,
) {
  val tokens = LocalAcademyThemeTokens.current
  val resolvedTint = tint ?: tokens.iconBadgeTint
  Box(
    modifier =
      modifier
        .size(size)
        .clip(RoundedCornerShape(12.dp))
        .background(tokens.iconBadgeBg)
        .then(
          if (tokens.isBlackGold) {
            Modifier.border(1.dp, tokens.subtleGoldBorderColor, RoundedCornerShape(12.dp))
          } else {
            Modifier
          },
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = resolvedTint,
      modifier = Modifier.size(size * 0.52f),
    )
  }
}
