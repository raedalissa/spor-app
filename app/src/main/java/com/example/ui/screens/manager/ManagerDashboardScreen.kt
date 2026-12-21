package com.example.ui.screens.manager

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DailyAcademySummaryCalculator
import com.example.domain.RegistrationDateCalculator
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.ManagerDestination
import com.example.model.StudentListItem
import com.example.ui.components.AcademyLogoAvatar
import com.example.ui.components.AcademyLuxuryCard
import com.example.ui.components.UnifiedDatePickerDialog
import com.example.ui.components.formatMoney
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalAcademyThemeTokens
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusExpiring
import com.example.ui.theme.StatusPresent
import com.example.ui.viewmodel.AcademyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class OverviewKpiSpec(
  val destination: ManagerDestination,
  val label: String,
  val value: String,
  val icon: ImageVector,
  val pendingTag: String? = null,
)

private data class QuickLinkSpec(
  val destination: ManagerDestination,
  val title: String,
  val icon: ImageVector,
  val testTag: String,
)

@Composable
fun ManagerDashboardScreen(
  state: AcademyUiState,
  strings: AppStrings,
  onNavigate: (ManagerDestination) -> Unit,
  onRenewSubscription: (String) -> Unit,
  modifier: Modifier = Modifier,
  onToggleLanguage: (() -> Unit)? = null,
  onOpenMenu: (() -> Unit)? = null,
  onMarkNotificationRead: (String) -> Unit = {},
  onMarkAllNotificationsRead: () -> Unit = {},
  onOpenDailySummary: (String) -> Unit = {},
) {
  val tokens = LocalAcademyThemeTokens.current
  val permissions = state.permissions
  val currency = state.profile.currencySymbol
  var showNotificationsDialog by remember { mutableStateOf(false) }
  var showSummaryDatePicker by remember { mutableStateOf(false) }
  val todayIso = remember { RegistrationDateCalculator.todayIso() }
  val centerNotifications =
    remember(state.sectionNotifications, state.activeCenterId) {
      if (state.activeCenterId.isBlank()) {
        state.sectionNotifications
      } else {
        state.sectionNotifications.filter { it.centerId == state.activeCenterId }
      }
    }
  val unreadCenterNotificationsCount =
    remember(centerNotifications) { centerNotifications.count { !it.isRead } }
  val unreadMessagesTotal = state.totalUnreadMessagesAndConversationsCount
  val totalUnreadNotifications = unreadCenterNotificationsCount + unreadMessagesTotal

  val managerName =
    state.activeUser?.displayName?.get(state.language)?.trim()?.takeIf { it.isNotEmpty() }

  val todayFormatted =
    remember(state.language) {
      val locale =
        if (state.language == AppLanguage.AR) Locale("ar")
        else Locale("tr", "TR")
      SimpleDateFormat("EEEE d MMMM yyyy", locale).format(Date())
    }

  val sectionAccent =
    if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary

  BoxWithConstraints(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).testTag("manager_dashboard_screen"),
  ) {
    val isNarrowPhone = maxWidth < 340.dp
    val isTablet = maxWidth >= 780.dp

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("dashboard_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // ============================================================
      // 1. Slim Brand Header + Compact Welcome Banner
      // ============================================================
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          // Single slim top header row (NO duplicate TopAppBar!)
          Row(
            modifier = Modifier.fillMaxWidth().testTag("dashboard_identity_header"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AcademyLogoAvatar(profile = state.profile, size = 48.dp)

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = state.profile.nameAr.ifBlank { state.profile.displayName(state.language) },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (tokens.isBlackGold) GoldBright else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (state.profile.nameTr.isNotBlank() && state.profile.nameTr != state.profile.nameAr) {
                Text(
                  text = state.profile.nameTr,
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            // Notification Bell with Real Unread Badge
            IconButton(
              onClick = { showNotificationsDialog = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_notifications_button"),
            ) {
              BadgedBox(
                badge = {
                  if (totalUnreadNotifications > 0) {
                    Badge(
                      containerColor = Color(0xFFD9382E),
                      contentColor = Color.White,
                    ) {
                      Text(
                        text = if (totalUnreadNotifications > 99) "99+" else totalUnreadNotifications.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                },
              ) {
                Icon(
                  imageVector = Icons.Rounded.Notifications,
                  contentDescription = strings.dashboardNotificationsLabel,
                  tint = sectionAccent,
                  modifier = Modifier.size(26.dp),
                )
              }
            }

            // Settings Gear Button (replaces removed navigation drawer button)
            IconButton(
              onClick = { onNavigate(ManagerDestination.SETTINGS) },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("manager_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = strings.navSettings,
                tint = sectionAccent,
                modifier = Modifier.size(26.dp),
              )
            }
          }

          // Compact Horizontal Welcome Banner (fighter/gym image blended at end)
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border =
              BorderStroke(
                width = 1.dp,
                color = if (tokens.isBlackGold) tokens.subtleGoldBorderColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              ),
            modifier = Modifier.fillMaxWidth().testTag("dashboard_welcome_card"),
          ) {
            Box(modifier = Modifier.fillMaxWidth()) {
              Image(
                painter = painterResource(id = R.drawable.img_hero_gym_1796346403162),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.CenterEnd,
                alpha = if (tokens.isBlackGold) 0.55f else 0.30f,
                modifier = Modifier.matchParentSize(),
              )
              Box(
                modifier =
                  Modifier.matchParentSize()
                    .background(
                      if (tokens.isBlackGold) {
                        Brush.horizontalGradient(
                          0.0f to Color(0xF50B0B0E),
                          0.58f to Color(0xDE0E0E12),
                          1.0f to Color(0x450A0A0D),
                        )
                      } else {
                        tokens.heroGradientBrush
                      },
                    ),
              )
              Column(
                modifier = Modifier.fillMaxWidth(0.76f).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text =
                    if (managerName != null) {
                      val sep = if (state.language == AppLanguage.AR) "، " else ", "
                      "${strings.dashboardGreeting}$sep$managerName"
                    } else {
                      strings.dashboardGreeting
                    },
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = strings.dashboardWelcomeSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.85f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                // Clickable solid gold date pill -> opens DatePickerDialog for Daily Summary
                Surface(
                  onClick = { showSummaryDatePicker = true },
                  shape = RoundedCornerShape(20.dp),
                  color = if (tokens.isBlackGold) GoldPrimary else Color.White,
                  modifier =
                    Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("dashboard_date_badge"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DateRange,
                      contentDescription = strings.pickSummaryDateTitle,
                      tint = if (tokens.isBlackGold) Color(0xFF0A0A0D) else MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = todayFormatted,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = if (tokens.isBlackGold) Color(0xFF0A0A0D) else MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // ============================================================
      // 2. Academy Overview — ONLY 4 Equal KPI Cards (Numbers Only!)
      // ============================================================
      item {
        val kpis =
          listOf(
            OverviewKpiSpec(
              destination = ManagerDestination.STUDENTS,
              label = strings.navStudents,
              value = state.totalStudentsCount.toString(),
              icon = Icons.Rounded.Groups,
            ),
            OverviewKpiSpec(
              destination = ManagerDestination.COACHES,
              label = strings.navCoaches,
              value = state.coaches.size.toString(),
              icon = Icons.Rounded.Person,
            ),
            OverviewKpiSpec(
              destination = ManagerDestination.COURSES,
              label = strings.navCourses,
              value = state.courses.size.toString(),
              icon = Icons.Rounded.School,
            ),
            OverviewKpiSpec(
              destination = ManagerDestination.ENROLLMENT_REQUESTS,
              label = strings.navEnrollmentRequests,
              value = state.openEnrollmentRequestsCount.toString(),
              icon = Icons.Rounded.Assignment,
              pendingTag =
                if (state.openEnrollmentRequestsCount > 0) strings.dashboardPendingBadge
                else null,
            ),
          )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          DashboardRuleHeader(
            title = strings.dashboardOverviewTitle,
            icon = Icons.Rounded.BarChart,
          )
          val cols = if (isNarrowPhone) 2 else 4
          kpis.chunked(cols).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowItems.forEach { kpi ->
                OverviewKpiTile(
                  spec = kpi,
                  onClick = { onNavigate(kpi.destination) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      // ============================================================
      // 3. Quick Access — 6 Focused Shortcuts Without Duplicates
      // ============================================================
      item {
        val links =
          buildList {
            add(
              QuickLinkSpec(
                destination = ManagerDestination.STORIES,
                title = strings.navStories,
                icon = Icons.Rounded.AutoStories,
                testTag = "dashboard_hub_STORIES",
              ),
            )
            add(
              QuickLinkSpec(
                destination = ManagerDestination.ACHIEVEMENTS,
                title = strings.navAchievements,
                icon = Icons.Rounded.EmojiEvents,
                testTag = "dashboard_hub_ACHIEVEMENTS",
              ),
            )
            add(
              QuickLinkSpec(
                destination = ManagerDestination.COURSES,
                title = strings.navCourses,
                icon = Icons.Rounded.MenuBook,
                testTag = "dashboard_hub_COURSES",
              ),
            )
            add(
              QuickLinkSpec(
                destination = ManagerDestination.SCHEDULE,
                title = strings.navSchedule,
                icon = Icons.Rounded.CalendarMonth,
                testTag = "dashboard_hub_SCHEDULE",
              ),
            )
            if (permissions.canViewFinance) {
              add(
                QuickLinkSpec(
                  destination = ManagerDestination.FINANCE,
                  title = strings.navFinance,
                  icon = Icons.Rounded.AccountBalanceWallet,
                  testTag = "dashboard_hub_FINANCE",
                ),
              )
              add(
                QuickLinkSpec(
                  destination = ManagerDestination.COACH_FINANCE,
                  title = strings.navCoachFinance,
                  icon = Icons.Rounded.Payments,
                  testTag = "dashboard_hub_COACH_FINANCE",
                ),
              )
            }
          }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          DashboardRuleHeader(
            title = strings.dashboardQuickManagementTitle,
            icon = Icons.Rounded.Bolt,
          )
          val cols = if (isNarrowPhone) 1 else 2
          links.chunked(cols).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              rowItems.forEach { link ->
                QuickLinkRow(
                  spec = link,
                  onClick = { onNavigate(link.destination) },
                  modifier = Modifier.weight(1f),
                )
              }
              if (rowItems.size < cols) {
                repeat(cols - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
              }
            }
          }
        }
      }

      // ============================================================
      // 4. Notifications — Compact Stacked Alert List (Directly above Finance Summary)
      // ============================================================
      item {
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.testTag("dashboard_notifications_section"),
        ) {
          DashboardRuleHeader(
            title = strings.dashboardNeedsAttentionTitle,
            icon = Icons.Rounded.Notifications,
          )
          CompactAttentionCard(
            state = state,
            strings = strings,
            onNavigate = onNavigate,
            onRenew = onRenewSubscription,
          )
        }
      }

      // ============================================================
      // 5. Financial Summary — Compact Numbers First + Mini Gold Bars
      // ============================================================
      if (permissions.canViewFinance) {
        item {
          Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("dashboard_finance_summary_section"),
          ) {
            DashboardRuleHeader(
              title = strings.financeSummaryTitle,
              icon = Icons.Rounded.AccountBalanceWallet,
            )
            CompactFinanceSummaryCard(
              state = state,
              strings = strings,
              currency = currency,
              isWide = isTablet || !isNarrowPhone,
              onOpenFinance = { onNavigate(ManagerDestination.FINANCE) },
            )
          }
        }
      }

      item { Spacer(modifier = Modifier.height(6.dp)) }
    }
  }

  if (showNotificationsDialog) {
    AlertDialog(
      onDismissRequest = { showNotificationsDialog = false },
      modifier = Modifier.testTag("dashboard_notifications_dialog"),
      title = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.dashboardNotificationsLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          if (unreadCenterNotificationsCount > 0) {
            TextButton(
              onClick = onMarkAllNotificationsRead,
              modifier = Modifier.testTag("dashboard_notifications_mark_all_btn"),
            ) {
              Text(strings.markAllReadAction)
            }
          }
        }
      },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Optional explicit shortcut to Messages (never forced automatically on bell tap)
          if (unreadMessagesTotal > 0) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    showNotificationsDialog = false
                    onNavigate(ManagerDestination.MESSAGES)
                  }
                  .testTag("dashboard_notifications_messages_row"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Mail,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Text(
                    text = "${strings.navMessages} ($unreadMessagesTotal)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }

          if (permissions.canManageEnrollmentRequests && state.openEnrollmentRequestsCount > 0) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    showNotificationsDialog = false
                    onNavigate(ManagerDestination.ENROLLMENT_REQUESTS)
                  }
                  .testTag("dashboard_notifications_requests_row"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Assignment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = "${strings.navEnrollmentRequests} (${state.openEnrollmentRequestsCount})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }

          if (centerNotifications.isEmpty() && unreadMessagesTotal == 0) {
            Text(
              text = strings.noNotificationsYet,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 12.dp).testTag("dashboard_notifications_empty"),
            )
          } else if (centerNotifications.isNotEmpty()) {
            LazyColumn(
              modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(centerNotifications, key = { it.notificationId }) { notif ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color =
                    if (notif.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable {
                        if (!notif.isRead) onMarkNotificationRead(notif.notificationId)
                        if (permissions.canManageEnrollmentRequests) {
                          showNotificationsDialog = false
                          onNavigate(ManagerDestination.ENROLLMENT_REQUESTS)
                        }
                      }
                      .testTag("dashboard_notification_item_${notif.notificationId}"),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = notif.title.get(state.language),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (notif.isRead) FontWeight.Medium else FontWeight.Bold,
                    )
                    Text(
                      text = notif.body.get(state.language),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = { showNotificationsDialog = false },
          modifier = Modifier.testTag("dashboard_notifications_close_btn"),
        ) {
          Text(strings.closeLabel)
        }
      },
    )
  }

  if (showSummaryDatePicker) {
    UnifiedDatePickerDialog(
      initialDateIso = todayIso,
      maxDateIso = todayIso,
      language = state.language,
      strings = strings,
      title = strings.pickSummaryDateTitle,
      confirmText = strings.searchShowSummaryAction,
      onDismiss = { showSummaryDatePicker = false },
      onConfirm = { pickedIso ->
        showSummaryDatePicker = false
        onOpenDailySummary(DailyAcademySummaryCalculator.clampToTodayIso(pickedIso, todayIso))
      },
    )
  }
}

@Composable
private fun DashboardRuleHeader(
  title: String,
  icon: ImageVector,
) {
  val tokens = LocalAcademyThemeTokens.current
  val accent = if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = accent,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    HorizontalDivider(
      modifier = Modifier.weight(1f),
      thickness = 1.dp,
      color = if (tokens.isBlackGold) GoldPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
    )
  }
}

@Composable
private fun OverviewKpiTile(
  spec: OverviewKpiSpec,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalAcademyThemeTokens.current
  val accent = if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary

  AcademyLuxuryCard(
    shape = RoundedCornerShape(14.dp),
    goldBorder = spec.pendingTag != null || tokens.isBlackGold,
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize().testTag("dashboard_kpi_${spec.destination.name}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = spec.icon,
        contentDescription = spec.label,
        tint = accent,
        modifier = Modifier.size(24.dp),
      )
      Text(
        text = spec.value,
        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = spec.label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (spec.pendingTag != null) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (tokens.isBlackGold) GoldPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = spec.pendingTag,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.Bold,
            color = if (tokens.isBlackGold) GoldBright else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun QuickLinkRow(
  spec: QuickLinkSpec,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalAcademyThemeTokens.current
  val accent = if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (tokens.isBlackGold) tokens.cardBorderColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(spec.testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = spec.icon,
        contentDescription = spec.title,
        tint = accent,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = spec.title,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun CompactFinanceSummaryCard(
  state: AcademyUiState,
  strings: AppStrings,
  currency: String,
  isWide: Boolean,
  onOpenFinance: () -> Unit,
) {
  val tokens = LocalAcademyThemeTokens.current
  val dividerColor =
    if (tokens.isBlackGold) tokens.cardBorderColor.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

  AcademyLuxuryCard(
    shape = RoundedCornerShape(16.dp),
    goldBorder = tokens.isBlackGold,
    onClick = onOpenFinance,
    modifier = Modifier.fillMaxWidth().testTag("dashboard_finance_summary_card"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FinanceMetricColumn(
            label = strings.netBalanceLabel,
            amount = formatMoney(state.netBalance, currency),
            icon = Icons.Rounded.AccountBalanceWallet,
            iconColor = if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1.1f),
          )
          VerticalDivider(modifier = Modifier.height(48.dp), color = dividerColor)
          FinanceMetricColumn(
            label = strings.totalExpensesLabel,
            amount = formatMoney(state.totalExpenses, currency),
            icon = Icons.Rounded.ArrowDownward,
            iconColor = StatusAbsent,
            modifier = Modifier.weight(1f),
          )
          VerticalDivider(modifier = Modifier.height(48.dp), color = dividerColor)
          FinanceMetricColumn(
            label = strings.totalIncomeLabel,
            amount = formatMoney(state.totalIncome, currency),
            icon = Icons.Rounded.ArrowUpward,
            iconColor = StatusPresent,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = dividerColor)
        Spacer(modifier = Modifier.height(10.dp))
        MiniGoldBarChart(
          values = state.monthlyFinance.takeLast(4).map { (it.income + it.expense).coerceAtLeast(0) },
          labels = state.monthlyFinance.takeLast(4).map { it.month.get(state.language) },
          barColorStart = if (tokens.isBlackGold) GoldBright else MaterialTheme.colorScheme.primary,
          barColorEnd = if (tokens.isBlackGold) GoldDeep else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
          labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.fillMaxWidth().height(64.dp),
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            FinanceMetricColumn(
              label = strings.netBalanceLabel,
              amount = formatMoney(state.netBalance, currency),
              icon = Icons.Rounded.AccountBalanceWallet,
              iconColor = if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            FinanceMetricColumn(
              label = strings.totalIncomeLabel,
              amount = formatMoney(state.totalIncome, currency),
              icon = Icons.Rounded.ArrowUpward,
              iconColor = StatusPresent,
              modifier = Modifier.weight(1f),
            )
          }
          FinanceMetricColumn(
            label = strings.totalExpensesLabel,
            amount = formatMoney(state.totalExpenses, currency),
            icon = Icons.Rounded.ArrowDownward,
            iconColor = StatusAbsent,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun FinanceMetricColumn(
  label: String,
  amount: String,
  icon: ImageVector,
  iconColor: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalAcademyThemeTokens.current
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconColor,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Text(
      text = amount,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = if (tokens.isBlackGold) GoldBright else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun MiniGoldBarChart(
  values: List<Int>,
  labels: List<String>,
  barColorStart: Color,
  barColorEnd: Color,
  labelColor: Color,
  modifier: Modifier = Modifier,
) {
  if (values.isEmpty()) return
  val maxVal = (values.maxOrNull() ?: 1).coerceAtLeast(1)

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
      val count = values.size
      val spacing = size.width / (count * 2f + 1f)
      val barWidth = spacing.coerceAtLeast(12.dp.toPx()).coerceAtMost(28.dp.toPx())
      val totalUsed = count * barWidth + (count - 1) * spacing
      var startX = (size.width - totalUsed) / 2f

      values.forEach { v ->
        val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0.18f, 1f)
        val barHeight = size.height * ratio
        val topY = size.height - barHeight
        drawRoundRect(
          brush =
            Brush.verticalGradient(
              colors = listOf(barColorStart, barColorEnd),
              startY = topY,
              endY = size.height,
            ),
          topLeft = Offset(startX, topY),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
        startX += barWidth + spacing
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      labels.forEach { lbl ->
        Text(
          text = lbl,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
          color = labelColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun CompactAttentionCard(
  state: AcademyUiState,
  strings: AppStrings,
  onNavigate: (ManagerDestination) -> Unit,
  onRenew: (String) -> Unit,
) {
  val tokens = LocalAcademyThemeTokens.current
  val accent = if (tokens.isBlackGold) GoldPrimary else MaterialTheme.colorScheme.primary
  val dividerColor =
    if (tokens.isBlackGold) tokens.cardBorderColor.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

  val unreadMessages = state.totalUnreadMessagesAndConversationsCount
  val pendingRequests =
    if (state.permissions.canManageEnrollmentRequests) state.openEnrollmentRequestsCount else 0
  val upcomingCount = state.schedule.size
  val expiringStudents = state.expiringStudents
  val expiringCount = expiringStudents.size
  var showExpiringListDialog by remember { mutableStateOf(false) }
  var studentPendingRenewal by remember { mutableStateOf<StudentListItem?>(null) }

  AcademyLuxuryCard(
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      AttentionRowItem(
        icon = Icons.Rounded.Mail,
        iconTint = accent,
        text = "$unreadMessages ${strings.dashboardUnreadRepliesHint}",
        onClick = { onNavigate(ManagerDestination.MESSAGES) },
      )
      HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
      AttentionRowItem(
        icon = Icons.Rounded.PersonAdd,
        iconTint = if (pendingRequests > 0) StatusExpiring else accent,
        text = "$pendingRequests ${strings.navEnrollmentRequests}",
        onClick = { onNavigate(ManagerDestination.ENROLLMENT_REQUESTS) },
      )
      HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
      AttentionRowItem(
        icon = Icons.Rounded.CalendarMonth,
        iconTint = accent,
        text = "$upcomingCount ${strings.dashboardUpcomingClassesHint}",
        onClick = { onNavigate(ManagerDestination.SCHEDULE) },
      )
      if (expiringCount > 0) {
        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 14.dp))
        AttentionRowItem(
          icon = Icons.Rounded.WarningAmber,
          iconTint = StatusExpiring,
          text = "$expiringCount ${strings.dashboardExpiringHint}",
          onClick = { showExpiringListDialog = true },
          modifier = Modifier.testTag("attention_expiring_subscriptions_row"),
        )
      }
    }
  }

  if (showExpiringListDialog) {
    AlertDialog(
      onDismissRequest = { showExpiringListDialog = false },
      modifier = Modifier.testTag("expiring_subscriptions_dialog"),
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = StatusExpiring,
          )
          Text(
            text = "${strings.expiringSubscriptionsDialogTitle} ($expiringCount)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      },
      text = {
        if (expiringStudents.isEmpty()) {
          Text(
            text = strings.dashboardAllQuietNotice,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(expiringStudents, key = { it.id }) { item ->
              val endDate = item.latestSubscription?.endDateIso ?: "-"
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("expiring_student_card_${item.id}"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = item.name.get(state.language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = item.enrolledCourseTitle.get(state.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text =
                      "${strings.subscriptionEndDateLabel}: $endDate • ${strings.daysRemainingLabel}: ${item.daysRemaining}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = formatMoney(item.monthlyFee, state.profile.currencySymbol),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.SemiBold,
                      color = accent,
                    )
                    if (state.permissions.canRenewSubscriptions) {
                      Button(
                        onClick = { studentPendingRenewal = item },
                        modifier = Modifier.testTag("renew_${item.id}_button"),
                      ) {
                        Text(strings.renewAction)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = { showExpiringListDialog = false },
          modifier = Modifier.testTag("close_expiring_subscriptions_dialog_btn"),
        ) {
          Text(strings.closeLabel)
        }
      },
    )
  }

  val pendingStudent = studentPendingRenewal
  if (pendingStudent != null) {
    val endDate = pendingStudent.latestSubscription?.endDateIso ?: "-"
    AlertDialog(
      onDismissRequest = { studentPendingRenewal = null },
      modifier = Modifier.testTag("confirm_renew_subscription_dialog"),
      title = {
        Text(
          text = strings.confirmRenewTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = pendingStudent.name.get(state.language),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = pendingStudent.enrolledCourseTitle.get(state.language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text =
              "${strings.subscriptionEndDateLabel}: $endDate • ${strings.daysRemainingLabel}: ${pendingStudent.daysRemaining}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = formatMoney(pendingStudent.monthlyFee, state.profile.currencySymbol),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val targetStudentId = pendingStudent.id
            studentPendingRenewal = null
            onRenew(targetStudentId)
          },
          modifier = Modifier.testTag("confirm_renew_subscription_btn"),
        ) {
          Text(strings.confirmRenewAction)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { studentPendingRenewal = null },
          modifier = Modifier.testTag("cancel_renew_subscription_btn"),
        ) {
          Text(strings.cancelLabel)
        }
      },
    )
  }
}

@Composable
private fun AttentionRowItem(
  icon: ImageVector,
  iconTint: Color,
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(18.dp),
    )
  }
}
