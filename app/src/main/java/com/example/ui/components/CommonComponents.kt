package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AcademyProfile
import com.example.model.AppLanguage
import com.example.model.LogoPreset
import com.example.model.MonthlyFinancePoint
import com.example.ui.theme.LocalAcademyThemeTokens

@Composable
fun AcademyLogoAvatar(
  profile: AcademyProfile,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalAcademyThemeTokens.current
  val shape = RoundedCornerShape(size * 0.28f)
  Surface(
    modifier = modifier.size(size),
    shape = shape,
    color = if (tokens.isBlackGold) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
    border =
      BorderStroke(
        width = if (tokens.isBlackGold) 1.5.dp else 1.5.dp,
        color = if (tokens.isBlackGold) tokens.accentGold else MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
      ),
  ) {
    if (!profile.customLogoUri.isNullOrBlank()) {
      AsyncImage(
        model = profile.customLogoUri,
        contentDescription = profile.nameAr,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(shape),
      )
    } else {
      when (profile.logoPreset) {
        LogoPreset.EMBLEM_CREST -> {
          Image(
            painter = painterResource(id = R.drawable.img_academy_emblem_1796346403213),
            contentDescription = profile.nameAr,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(shape),
          )
        }
        LogoPreset.BOXING_SHIELD -> {
          Image(
            painter = painterResource(id = R.drawable.app_icon_akademim),
            contentDescription = profile.nameAr,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(shape),
          )
        }
        LogoPreset.SLATE_RING -> {
          Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(size * 0.55f),
            )
          }
        }
        LogoPreset.GOLD_GLOVE -> {
          Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.SportsMma,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondary,
              modifier = Modifier.size(size * 0.55f),
            )
          }
        }
      }
    }
  }
}

@Composable
fun CoachAvatarBadge(
  coach: com.example.model.Coach?,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.size(size),
    shape = CircleShape,
    color = MaterialTheme.colorScheme.secondaryContainer,
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
  ) {
    if (!coach?.photoUri.isNullOrBlank()) {
      AsyncImage(
        model = coach?.photoUri,
        contentDescription = coach?.name?.ar,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape),
      )
    } else {
      Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.SportsMma,
          contentDescription = coach?.name?.ar,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(size * 0.52f),
        )
      }
    }
  }
}

@Composable
fun CourseBannerImage(
  imageUri: String?,
  discipline: com.example.model.CourseDiscipline,
  contentDescription: String,
  height: Dp = 140.dp,
  modifier: Modifier = Modifier,
) {
  val fallbackRes =
    when (discipline) {
      com.example.model.CourseDiscipline.KICKBOXING,
      com.example.model.CourseDiscipline.CONDITIONING -> R.drawable.img_hero_gym_1796346403162
      com.example.model.CourseDiscipline.BOXING,
      com.example.model.CourseDiscipline.KIDS -> R.drawable.img_story_sparring_1796346404239
    }
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(height)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.primaryContainer),
  ) {
    if (!imageUri.isNullOrBlank()) {
      AsyncImage(
        model = imageUri,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Image(
        painter = painterResource(id = fallbackRes),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun LanguageTogglePill(
  language: AppLanguage,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalAcademyThemeTokens.current
  Surface(
    onClick = onToggle,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border =
      BorderStroke(
        1.dp,
        if (tokens.isBlackGold) tokens.subtleGoldBorderColor else MaterialTheme.colorScheme.outline,
      ),
    modifier = modifier.minimumInteractiveComponentSize().testTag("language_toggle_pill"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Language,
        contentDescription = language.displayLabel,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = if (language == AppLanguage.AR) "AR | TR" else "TR | AR",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun LanguageDropdownButton(
  language: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
  testTagPrefix: String = "header_lang",
) {
  val tokens = LocalAcademyThemeTokens.current
  var expanded by remember { mutableStateOf(false) }
  Box(modifier = modifier) {
    Surface(
      onClick = { expanded = true },
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceVariant,
      border =
        BorderStroke(
          1.dp,
          if (tokens.isBlackGold) tokens.subtleGoldBorderColor else MaterialTheme.colorScheme.outline,
        ),
      modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTagPrefix}_dropdown"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Language,
          contentDescription = language.displayLabel,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = if (language == AppLanguage.AR) "AR" else "TR",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
        Icon(
          imageVector = Icons.Rounded.ArrowDropDown,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
      }
    }
    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      DropdownMenuItem(
        text = { Text("العربية (RTL)") },
        onClick = {
          onSelectLanguage(AppLanguage.AR)
          expanded = false
        },
        modifier = Modifier.testTag("${testTagPrefix}_ar"),
      )
      DropdownMenuItem(
        text = { Text("Türkçe (LTR)") },
        onClick = {
          onSelectLanguage(AppLanguage.TR)
          expanded = false
        },
        modifier = Modifier.testTag("${testTagPrefix}_tr"),
      )
    }
  }
}

@Composable
fun KpiMetricCard(
  title: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  containerColor: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val tokens = LocalAcademyThemeTokens.current
  Card(
    modifier =
      modifier.then(
        if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
      ),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, tokens.cardBorderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isBlackGold) 3.dp else 0.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().background(tokens.cardGradientBrush).padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(containerColor),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = value,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun StatusBadge(
  text: String,
  textColor: Color,
  backgroundColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.semantics(mergeDescendants = true) {},
    shape = RoundedCornerShape(8.dp),
    color = backgroundColor,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = textColor,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  actionText: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionText != null && onAction != null) {
      Text(
        text = actionText,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier =
          Modifier.clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onAction)
            .padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}

@Composable
fun IncomeExpenseChart(
  points: List<MonthlyFinancePoint>,
  language: AppLanguage,
  incomeColor: Color,
  expenseColor: Color,
  modifier: Modifier = Modifier,
) {
  val maxVal = (points.maxOfOrNull { maxOf(it.income, it.expense) } ?: 1).coerceAtLeast(1)
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
      val count = points.size.coerceAtLeast(1)
      val groupWidth = size.width / count
      val barWidth = (groupWidth * 0.28f).coerceAtLeast(8f)
      val gap = barWidth * 0.35f

      // Subtle horizontal guide lines
      for (i in 1..3) {
        val y = size.height * (i / 4f)
        drawLine(
          color = gridColor,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1.5f,
        )
      }

      points.forEachIndexed { index, point ->
        val centerX = groupWidth * index + groupWidth / 2f
        val incomeHeight = (point.income.toFloat() / maxVal) * (size.height - 12f)
        val expenseHeight = (point.expense.toFloat() / maxVal) * (size.height - 12f)

        drawRoundRect(
          color = incomeColor,
          topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incomeHeight),
          size = Size(barWidth, incomeHeight),
          cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
          color = expenseColor,
          topLeft = Offset(centerX + gap / 2f, size.height - expenseHeight),
          size = Size(barWidth, expenseHeight),
          cornerRadius = CornerRadius(6f, 6f),
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
      points.forEach { point ->
        Text(
          text = point.month.get(language),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun WeeklyAttendanceChart(
  points: List<Pair<String, Int>>,
  barColor: Color,
  modifier: Modifier = Modifier,
) {
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
      val count = points.size.coerceAtLeast(1)
      val slotWidth = size.width / count
      val barWidth = (slotWidth * 0.42f).coerceAtLeast(12f)
      points.forEachIndexed { idx, (_, pct) ->
        val left = slotWidth * idx + (slotWidth - barWidth) / 2f
        val fillHeight = (pct.coerceIn(0, 100) / 100f) * size.height
        drawRoundRect(
          color = trackColor,
          topLeft = Offset(left, 0f),
          size = Size(barWidth, size.height),
          cornerRadius = CornerRadius(10f, 10f),
        )
        drawRoundRect(
          color = barColor,
          topLeft = Offset(left, size.height - fillHeight),
          size = Size(barWidth, fillHeight),
          cornerRadius = CornerRadius(10f, 10f),
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
      points.forEach { (label, pct) ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "$pct%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun CurrencyRowLegend(
  label: String,
  amountText: String,
  dotColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = amountText,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

fun formatMoney(amount: Int, currencySymbol: String): String {
  val formatted = "%,d".format(amount)
  return "$formatted $currencySymbol"
}

private tailrec fun Context.findHostActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
  }

private fun readActivitySafeWindowInsets(activity: Activity?): WindowInsets {
  val decorView = activity?.window?.decorView ?: return WindowInsets(0, 0, 0, 0)
  val rootInsets = ViewCompat.getRootWindowInsets(decorView) ?: return WindowInsets(0, 0, 0, 0)
  val visibleBars =
    rootInsets.getInsets(
      WindowInsetsCompat.Type.systemBars() or
        WindowInsetsCompat.Type.displayCutout() or
        WindowInsetsCompat.Type.tappableElement(),
    )
  val persistentNav =
    rootInsets.getInsetsIgnoringVisibility(
      WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.tappableElement(),
    )
  val barsAndCutout = Insets.max(visibleBars, persistentNav)
  return WindowInsets(
    left = barsAndCutout.left,
    top = barsAndCutout.top,
    right = barsAndCutout.right,
    bottom = barsAndCutout.bottom,
  )
}

@Composable
private fun rememberHostActivitySafeInsets(): WindowInsets {
  val context = LocalContext.current
  val activity = remember(context) { context.findHostActivity() }
  var activitySafeInsets by remember(activity) {
    mutableStateOf(readActivitySafeWindowInsets(activity))
  }

  DisposableEffect(activity) {
    val decorView = activity?.window?.decorView
    if (decorView == null) {
      onDispose {}
    } else {
      activitySafeInsets = readActivitySafeWindowInsets(activity)
      val listener =
        ViewTreeObserver.OnGlobalLayoutListener {
          val updated = readActivitySafeWindowInsets(activity)
          if (updated != activitySafeInsets) {
            activitySafeInsets = updated
          }
        }
      decorView.viewTreeObserver.addOnGlobalLayoutListener(listener)
      onDispose {
        if (decorView.viewTreeObserver.isAlive) {
          decorView.viewTreeObserver.removeOnGlobalLayoutListener(listener)
        }
      }
    }
  }
  return activitySafeInsets
}

private val LocalSafeScreenInsets = compositionLocalOf<WindowInsets?> { null }

@Composable
fun rememberSafeScreenInsets(): WindowInsets {
  val provided = LocalSafeScreenInsets.current
  if (provided != null) return provided
  val hostInsets = rememberHostActivitySafeInsets()
  return WindowInsets.safeDrawing.union(hostInsets)
}

@Composable
private fun ConfigureModalDialogWindow(
  fullScreen: Boolean = false,
  darkStatusBarIcons: Boolean = false,
  darkNavigationBarIcons: Boolean = true,
) {
  val dialogView = LocalView.current
  val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
  SideEffect {
    dialogWindow?.let { win ->
      WindowCompat.setDecorFitsSystemWindows(win, false)
      win.setLayout(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
      if (fullScreen) {
        @Suppress("DEPRECATION")
        win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        win.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        win.addFlags(
          WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        )
        win.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val attrs = win.attributes
          if (
            attrs.layoutInDisplayCutoutMode !=
              WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
          ) {
            attrs.layoutInDisplayCutoutMode =
              WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            win.attributes = attrs
          }
        }
        @Suppress("DEPRECATION")
        run {
          win.statusBarColor = android.graphics.Color.TRANSPARENT
          win.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
        val controller = WindowCompat.getInsetsController(win, win.decorView)
        controller.isAppearanceLightStatusBars = darkStatusBarIcons
        controller.isAppearanceLightNavigationBars = darkNavigationBarIcons
      }
      ViewCompat.requestApplyInsets(win.decorView)
    }
  }
}

@Composable
fun SafeFullScreenModal(
  onDismissRequest: () -> Unit,
  maxWidth: Dp = 720.dp,
  fillHeight: Boolean = true,
  containerColor: Color = MaterialTheme.colorScheme.background,
  darkStatusBarIcons: Boolean = false,
  darkNavigationBarIcons: Boolean = true,
  content: @Composable ColumnScope.() -> Unit,
) {
  val outerSafeDrawing = WindowInsets.safeDrawing
  val outerTappable = WindowInsets.tappableElement
  val hostActivitySafeInsets = rememberHostActivitySafeInsets()

  Dialog(
    onDismissRequest = onDismissRequest,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    ConfigureModalDialogWindow(
      fullScreen = true,
      darkStatusBarIcons = darkStatusBarIcons,
      darkNavigationBarIcons = darkNavigationBarIcons,
    )
    val effectiveSafeInsets =
      outerSafeDrawing
        .union(outerTappable)
        .union(WindowInsets.safeDrawing)
        .union(WindowInsets.tappableElement)
        .union(hostActivitySafeInsets)

    CompositionLocalProvider(LocalSafeScreenInsets provides effectiveSafeInsets) {
      Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RectangleShape,
        color = containerColor,
        shadowElevation = 0.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          content = content,
        )
      }
    }
  }
}

@Composable
fun SafeFormDialog(
  onDismissRequest: () -> Unit,
  title: String,
  maxWidth: Dp = 540.dp,
  dialogTestTag: String? = null,
  icon: (@Composable () -> Unit)? = null,
  stickyFooterHeader: (@Composable () -> Unit)? = null,
  footer: @Composable RowScope.() -> Unit,
  content: @Composable ColumnScope.() -> Unit,
) {
  val outerSafeDrawing = WindowInsets.safeDrawing
  val hostActivitySafeInsets = rememberHostActivitySafeInsets()

  Dialog(
    onDismissRequest = onDismissRequest,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    ConfigureModalDialogWindow()
    val effectiveSafeInsets =
      outerSafeDrawing
        .union(WindowInsets.safeDrawing)
        .union(hostActivitySafeInsets)
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.45f))
          .windowInsetsPadding(effectiveSafeInsets)
          .navigationBarsPadding()
          .imePadding()
          .padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = maxWidth)
            .let { base -> if (dialogTestTag != null) base.testTag(dialogTestTag) else base },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier =
              Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (icon != null) {
              icon()
            }
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
          }
          Column(
            modifier =
              Modifier.weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
          )
          if (stickyFooterHeader != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            Box(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
              stickyFooterHeader()
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
            content = footer,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> UnifiedGoldDropdownField(
  label: String,
  selectedValueText: String,
  options: List<T>,
  optionLabel: (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  enabled: Boolean = true,
  isError: Boolean = false,
  errorText: String? = null,
  emptyStateText: String? = null,
  isOptionSelected: ((T) -> Boolean)? = null,
  leadingIcon: (@Composable () -> Unit)? = null,
  fieldTestTag: String? = null,
  optionTestTagPrefix: String? = null,
) {
  var expanded by remember { mutableStateOf(false) }
  val tokens = LocalAcademyThemeTokens.current
  val canExpand = enabled && options.isNotEmpty()

  ExposedDropdownMenuBox(
    expanded = expanded && canExpand,
    onExpandedChange = { next ->
      if (canExpand) expanded = next
    },
    modifier = modifier.fillMaxWidth(),
  ) {
    OutlinedTextField(
      value = selectedValueText,
      onValueChange = {},
      readOnly = true,
      enabled = enabled,
      singleLine = true,
      label = {
        Text(
          text = label,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      placeholder =
        if (placeholder.isNotBlank()) {
          {
            Text(
              text = placeholder,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
          }
        } else {
          null
        },
      leadingIcon = leadingIcon,
      trailingIcon = {
        ExposedDropdownMenuDefaults.TrailingIcon(
          expanded = expanded && canExpand,
        )
      },
      isError = isError,
      supportingText =
        when {
          isError && !errorText.isNullOrBlank() -> {
            { Text(text = errorText, color = MaterialTheme.colorScheme.error) }
          }
          options.isEmpty() && !emptyStateText.isNullOrBlank() -> {
            { Text(text = emptyStateText, color = MaterialTheme.colorScheme.onSurfaceVariant) }
          }
          else -> null
        },
      shape = RoundedCornerShape(12.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor =
            if (tokens.isBlackGold) tokens.subtleGoldBorderColor
            else MaterialTheme.colorScheme.outline,
          errorBorderColor = MaterialTheme.colorScheme.error,
          focusedLabelColor = MaterialTheme.colorScheme.primary,
          focusedTrailingIconColor = MaterialTheme.colorScheme.primary,
          unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
      modifier =
        Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = canExpand)
          .fillMaxWidth()
          .heightIn(min = 56.dp)
          .let { base -> if (fieldTestTag != null) base.testTag(fieldTestTag) else base },
    )
    ExposedDropdownMenu(
      expanded = expanded && canExpand,
      onDismissRequest = { expanded = false },
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      options.forEachIndexed { index, option ->
        val selected = isOptionSelected?.invoke(option) == true
        DropdownMenuItem(
          text = {
            Text(
              text = optionLabel(option),
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          },
          trailingIcon =
            if (selected) {
              {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
            } else {
              null
            },
          onClick = {
            onSelect(option)
            expanded = false
          },
          modifier =
            Modifier.heightIn(min = 48.dp)
              .let { base ->
                if (optionTestTagPrefix != null) base.testTag("${optionTestTagPrefix}_$index")
                else base
              },
        )
      }
    }
  }
}

