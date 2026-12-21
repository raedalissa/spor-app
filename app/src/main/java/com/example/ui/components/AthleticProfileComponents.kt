package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldOnPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianGoldBorder
import com.example.ui.theme.ObsidianOnSurface
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated

data class ProfileKpiStat(
  val icon: ImageVector,
  val value: String,
  val label: String,
  val accentColor: Color = GoldPrimary,
  val testTag: String? = null,
)

fun buildProfileInitials(displayName: String): String {
  val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
  if (parts.isEmpty()) return "Y"
  if (parts.size == 1) return parts[0].take(2).uppercase()
  return (parts[0].take(1) + parts[1].take(1)).uppercase()
}

@Composable
fun AthleticProfileCurvedHeader(
  title: String,
  modifier: Modifier = Modifier,
  showBrandEmblem: Boolean = true,
  navigationIcon: ImageVector = Icons.Rounded.Home,
  navigationContentDescription: String,
  navigationTestTag: String? = null,
  onNavigationClick: () -> Unit,
  trailingAction: (@Composable () -> Unit)? = null,
) {
  val surfaceBg = MaterialTheme.colorScheme.background
  val safeInsets = rememberSafeScreenInsets()

  Box(
    modifier = modifier.fillMaxWidth().background(surfaceBg),
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val w = size.width
      val h = size.height
      val curveDrop = 24.dp.toPx()

      val darkPath =
        Path().apply {
          moveTo(0f, 0f)
          lineTo(w, 0f)
          lineTo(w, h - curveDrop * 0.45f)
          cubicTo(
            w * 0.72f,
            h + curveDrop * 0.15f,
            w * 0.34f,
            h - curveDrop * 1.45f,
            0f,
            h - curveDrop * 0.2f,
          )
          close()
        }

      drawPath(
        path = darkPath,
        brush =
          Brush.linearGradient(
            colors = listOf(ObsidianBackground, ObsidianSurfaceElevated, ObsidianSurface),
          ),
      )

      val ribbonPath =
        Path().apply {
          moveTo(0f, h - curveDrop * 0.2f)
          cubicTo(
            w * 0.34f,
            h - curveDrop * 1.45f,
            w * 0.72f,
            h + curveDrop * 0.15f,
            w,
            h - curveDrop * 0.45f,
          )
        }

      drawPath(
        path = ribbonPath,
        brush =
          Brush.horizontalGradient(
            colors = listOf(GoldDeep, GoldBright, GoldPrimary, GoldDeep),
          ),
        style = Stroke(width = 6.dp.toPx()),
      )
    }

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
          .statusBarsPadding()
          .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 24.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (showBrandEmblem) {
        Surface(
          shape = CircleShape,
          color = ObsidianBackground,
          border = BorderStroke(1.5.dp, GoldPrimary),
          modifier = Modifier.size(44.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_academy_emblem_1796346403213),
            contentDescription = "YAVUZ27",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        if (showBrandEmblem) {
          Text(
            text = "YAVUZ27",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = GoldBright,
            maxLines = 1,
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = ObsidianOnSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (trailingAction != null) {
        trailingAction()
      }

      IconButton(
        onClick = onNavigationClick,
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .then(if (navigationTestTag != null) Modifier.testTag(navigationTestTag) else Modifier),
      ) {
        Icon(
          imageVector = navigationIcon,
          contentDescription = navigationContentDescription,
          tint = ObsidianOnSurface,
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }
}

@Composable
fun AthleticGoldAvatar(
  photoUri: String?,
  displayName: String,
  size: Dp = 96.dp,
  borderWidth: Dp = 3.5.dp,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(
          Brush.linearGradient(colors = listOf(GoldBright, GoldPrimary, GoldDeep)),
        )
        .padding(borderWidth)
        .clip(CircleShape)
        .background(ObsidianSurfaceElevated),
    contentAlignment = Alignment.Center,
  ) {
    if (!photoUri.isNullOrBlank()) {
      AsyncImage(
        model = photoUri,
        contentDescription = displayName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape),
      )
    } else {
      Text(
        text = buildProfileInitials(displayName),
        style =
          if (size >= 84.dp) MaterialTheme.typography.headlineMedium
          else MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = GoldBright,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AthleticProfileHeroSection(
  name: String,
  subtitle: String,
  statusText: String,
  statusColor: Color,
  statusBackground: Color,
  photoUri: String?,
  modifier: Modifier = Modifier,
  avatarTestTag: String? = null,
  statusBadgeTestTag: String? = null,
  secondaryIdText: String? = null,
  secondaryIdTestTag: String? = null,
  extraBadges: List<Pair<String, Pair<Color, Color>>> = emptyList(),
  isReadOnly: Boolean = false,
  readOnlyBadgeText: String? = null,
  readOnlyBadgeTestTag: String? = null,
  readOnlyNotice: String? = null,
  editButtonText: String? = null,
  editButtonTestTag: String? = null,
  onEditClick: (() -> Unit)? = null,
  inlineActionBesideEdit: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
  footerContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        AthleticGoldAvatar(
          photoUri = photoUri,
          displayName = name,
          size = 86.dp,
          modifier =
            if (avatarTestTag != null) Modifier.testTag(avatarTestTag) else Modifier,
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Text(
            text = name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (subtitle.isNotBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = GoldDeep,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (!secondaryIdText.isNullOrBlank()) {
            Text(
              text = secondaryIdText,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier =
                if (secondaryIdTestTag != null) Modifier.testTag(secondaryIdTestTag) else Modifier,
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = statusBackground,
              modifier =
                if (statusBadgeTestTag != null) Modifier.testTag(statusBadgeTestTag) else Modifier,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = statusColor,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = statusText,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = statusColor,
                )
              }
            }

            if (isReadOnly && !readOnlyBadgeText.isNullOrBlank()) {
              StatusBadge(
                text = readOnlyBadgeText,
                textColor = MaterialTheme.colorScheme.secondary,
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                modifier =
                  if (readOnlyBadgeTestTag != null) Modifier.testTag(readOnlyBadgeTestTag)
                  else Modifier,
              )
            }

            extraBadges.forEach { (label, colors) ->
              StatusBadge(
                text = label,
                textColor = colors.first,
                backgroundColor = colors.second,
              )
            }
          }

          if (!isReadOnly && onEditClick != null && !editButtonText.isNullOrBlank() && inlineActionBesideEdit == null) {
            OutlinedButton(
              onClick = onEditClick,
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.2.dp, GoldPrimary),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .minimumInteractiveComponentSize()
                  .then(if (editButtonTestTag != null) Modifier.testTag(editButtonTestTag) else Modifier),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = editButtonText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }

      if (inlineActionBesideEdit != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!isReadOnly && onEditClick != null && !editButtonText.isNullOrBlank()) {
            OutlinedButton(
              onClick = onEditClick,
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.2.dp, GoldPrimary),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
              modifier =
                Modifier.heightIn(min = 48.dp)
                  .minimumInteractiveComponentSize()
                  .then(if (editButtonTestTag != null) Modifier.testTag(editButtonTestTag) else Modifier),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = editButtonText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
          inlineActionBesideEdit()
        }
      }

      if (isReadOnly && !readOnlyNotice.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = readOnlyNotice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }

      if (footerContent != null) {
        footerContent()
      }
    }
  }
}

@Composable
fun AthleticProfileKpiRow(
  items: List<ProfileKpiStat>,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items.forEach { stat ->
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
        modifier =
          Modifier.weight(1f)
            .then(if (stat.testTag != null) Modifier.testTag(stat.testTag) else Modifier),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = stat.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stat.value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = stat.accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = stat.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun AthleticProfileSummaryCard(
  title: String,
  body: String,
  expanded: Boolean,
  expandLabel: String,
  collapseLabel: String,
  onToggleExpand: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (body.isBlank()) return

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Star,
          contentDescription = null,
          tint = GoldPrimary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = if (expanded) Int.MAX_VALUE else 3,
        overflow = TextOverflow.Ellipsis,
      )
      if (body.length > 90 || body.contains('\n')) {
        TextButton(
          onClick = onToggleExpand,
          contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(
            text = if (expanded) collapseLabel else expandLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = GoldDeep,
          )
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = GoldDeep,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
fun AthleticProfileSectionRowCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  countBadgeText: String? = null,
  expanded: Boolean = false,
  onToggleOrClick: () -> Unit,
  content: (@Composable ColumnScope.() -> Unit)? = null,
) {
  val rotation by animateFloatAsState(
    targetValue = if (expanded) 180f else 0f,
    animationSpec = spring(),
    label = "section_chevron",
  )

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (expanded) GoldPrimary.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (expanded) 2.dp else 0.5.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onToggleOrClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (!countBadgeText.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = countBadgeText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              maxLines = 1,
            )
          }
        }

        Icon(
          imageVector =
            if (content != null) Icons.Rounded.KeyboardArrowDown
            else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier =
            Modifier.size(22.dp).then(if (content != null) Modifier.rotate(rotation) else Modifier),
        )
      }

      if (content != null) {
        AnimatedVisibility(visible = expanded) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
          )
        }
      }
    }
  }
}

@Composable
fun AthleticProfileBottomPdfBar(
  issueDateIso: String,
  issueDateLabel: String,
  exportLabel: String,
  onExportClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val safeInsets = rememberSafeScreenInsets()

  Surface(
    color = ObsidianBackground,
    contentColor = ObsidianOnSurface,
    shadowElevation = 8.dp,
    modifier = modifier.fillMaxWidth().then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(safeInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
          .navigationBarsPadding(),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(2.5.dp)
            .background(Brush.horizontalGradient(listOf(GoldDeep, GoldBright, GoldPrimary, GoldDeep))),
      )
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "$issueDateLabel: $issueDateIso",
          style = MaterialTheme.typography.labelMedium,
          color = ObsidianOnSurface.copy(alpha = 0.85f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        Box(
          modifier =
            Modifier.padding(horizontal = 12.dp)
              .width(1.dp)
              .height(24.dp)
              .background(ObsidianGoldBorder),
        )

        Row(
          modifier =
            Modifier.heightIn(min = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onExportClick)
              .padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = exportLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = GoldBright,
            maxLines = 1,
          )
          Icon(
            imageVector = Icons.Rounded.PictureAsPdf,
            contentDescription = exportLabel,
            tint = GoldBright,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
fun AthleticGoldSaveButton(
  text: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(18.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = GoldPrimary,
        contentColor = GoldOnPrimary,
        disabledContainerColor = GoldPrimary.copy(alpha = 0.4f),
        disabledContentColor = GoldOnPrimary.copy(alpha = 0.6f),
      ),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).minimumInteractiveComponentSize(),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    if (icon != null) {
      Spacer(modifier = Modifier.width(8.dp))
      Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
    }
  }
}

@Composable
fun AthleticAvatarPickerBadge(
  photoUri: String?,
  displayName: String,
  changePhotoLabel: String,
  cameraIcon: ImageVector,
  onPickClick: () -> Unit,
  modifier: Modifier = Modifier,
  buttonTestTag: String? = null,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier,
  ) {
    Box(contentAlignment = Alignment.BottomEnd) {
      AthleticGoldAvatar(photoUri = photoUri, displayName = displayName, size = 100.dp)
      Surface(
        shape = CircleShape,
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.5.dp, GoldPrimary),
        modifier = Modifier.offset(x = 2.dp, y = 2.dp).size(34.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = cameraIcon,
            contentDescription = null,
            tint = GoldBright,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
    Button(
      onClick = onPickClick,
      shape = RoundedCornerShape(50),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = GoldPrimary,
          contentColor = GoldOnPrimary,
        ),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      modifier =
        Modifier.heightIn(min = 48.dp)
          .minimumInteractiveComponentSize()
          .then(if (buttonTestTag != null) Modifier.testTag(buttonTestTag) else Modifier),
    ) {
      Text(
        text = changePhotoLabel,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

fun isolateBidiLtrText(value: String): String = "\u2066$value\u2069"

@Composable
fun MaskedUsernameSecurityRow(
  username: String,
  label: String,
  revealContentDescription: String,
  hideContentDescription: String,
  copyContentDescription: String,
  copiedNotice: String,
  passwordProtectedNotice: String,
  modifier: Modifier = Modifier,
  testTagPrefix: String = "credentials_username",
) {
  val clipboardManager = LocalClipboardManager.current
  var isRevealed by remember(username) { mutableStateOf(false) }
  var copiedFeedback by remember(username) { mutableStateOf(false) }
  val cleanUsername = username.trim()
  val displayText = if (isRevealed) cleanUsername.ifBlank { "—" } else "••••••••"

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth().testTag("${testTagPrefix}_container"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
              text = displayText,
              style = MaterialTheme.typography.titleSmall,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("${testTagPrefix}_value"),
            )
          }
        }
        IconButton(
          onClick = { isRevealed = !isRevealed },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTagPrefix}_toggle_btn"),
        ) {
          Icon(
            imageVector = if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = if (isRevealed) hideContentDescription else revealContentDescription,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          enabled = cleanUsername.isNotEmpty(),
          onClick = {
            clipboardManager.setText(AnnotatedString(cleanUsername))
            copiedFeedback = true
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTagPrefix}_copy_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = copyContentDescription,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
      if (copiedFeedback) {
        Text(
          text = copiedNotice,
          style = MaterialTheme.typography.labelSmall,
          color = GoldPrimary,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.testTag("${testTagPrefix}_copied_notice"),
        )
      }
      Text(
        text = passwordProtectedNotice,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
