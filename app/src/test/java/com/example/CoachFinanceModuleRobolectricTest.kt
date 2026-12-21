package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.CoachAssignmentHistoryEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.CoachAccrualSourceType
import com.example.model.CoachAccrualStatus
import com.example.model.CoachAgreementEditMode
import com.example.model.CoachAssignmentTargetType
import com.example.model.CoachFinanceErrorCode
import com.example.model.CoachFinanceException
import com.example.model.CoachPaymentType
import com.example.model.CoachRewardType
import com.example.model.CourseDiscipline
import com.example.model.PaymentMethod
import com.example.model.RewardDeliveryStatus
import com.example.model.SessionActor
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.UserRole
import com.example.ui.screens.manager.CoachFinanceScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoachFinanceModuleRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var prefsScope: CoroutineScope
  private lateinit var db: AcademyDatabase
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var coachRepo: LocalCoachRepository

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID
  private val managerActor = SessionActor("usr_mgr_cf", UserRole.MANAGER, centerId, null, "المدير")

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "cf_mod_test_${System.nanoTime()}").apply { mkdirs() }
    val dbFile = File(tempDir, "cf_mod.db")
    val prefsFile = File(tempDir, "cf_mod.preferences_pb")
    db =
      Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
        .addMigrations(
          AcademyDatabase.MIGRATION_1_2,
          AcademyDatabase.MIGRATION_2_3,
          AcademyDatabase.MIGRATION_3_4,
          AcademyDatabase.MIGRATION_4_5,
          AcademyDatabase.MIGRATION_5_6,
          AcademyDatabase.MIGRATION_6_7,
          AcademyDatabase.MIGRATION_7_8,
          AcademyDatabase.MIGRATION_8_9,
        )
        .allowMainThreadQueries()
        .build()
    prefsScope = CoroutineScope(Dispatchers.IO + Job())
    prefsRepo =
      AppPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = prefsScope, produceFile = { prefsFile }),
      )
    academyRepo = OfflineFirstAcademyRepository(db, prefsRepo)
    coachRepo = LocalCoachRepository(db)
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    prefsScope.cancel()
    tempDir.deleteRecursively()
  }

  @Test
  fun courseHandover_stopsOldCoach_preservesPriorDues_andStartsNewCoachFromHandoverDate(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)
      val oldCoach =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب قديم", "Eski Antrenör"),
            username = "old_handover_coach",
            rawPassword = "Password#123",
            specialty = CourseDiscipline.KICKBOXING,
            phone = "05351110001",
          )
          .getOrThrow()
      val newCoach =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب جديد", "Yeni Antrenör"),
            username = "new_handover_coach",
            rawPassword = "Password#123",
            specialty = CourseDiscipline.KICKBOXING,
            phone = "05351110002",
          )
          .getOrThrow()

      // Creating a coach profile must NEVER auto-create agreements or accruals
      val afterCreate = academyRepo.observeCenterSnapshot(centerId, "").first()
      assertTrue(afterCreate.coachAgreements.none { it.coachId == oldCoach.coachId })
      assertTrue(afterCreate.coachAccruals.none { it.coachId == oldCoach.coachId })

      val course =
        academyRepo
          .saveCourseFull(
            centerId = centerId,
            existingCourseId = null,
            title = BilingualText("كورس تسليم", "Devir Kursu"),
            discipline = CourseDiscipline.KICKBOXING,
            coachId = oldCoach.coachId,
            level = BilingualText("مبتدئ", "Başlangıç"),
            scheduleSummary = BilingualText("إثنين", "Pzt"),
            capacity = 20,
            monthlyPrice = 1000,
            description = BilingualText("وصف", "Açıklama"),
            imageUri = null,
            durationMonths = 3,
            ageGroup = BilingualText("كبار", "Yetişkin"),
            status = com.example.model.CourseStatus.ACTIVE,
            isPublishedForEnrollment = true,
            allowWaitlist = false,
            primaryGroupName = null,
            primarySessionDayIndex = 0,
            primarySessionTimeRange = "18:00 - 19:00",
            primarySessionHall = BilingualText("صالة 1", "Salon 1"),
            reasonForCoachChange = "",
            performedBy = "mgr",
            canManageCourses = true,
          )
          .getOrThrow()

      // Both coaches get 50% of received income on this course
      academyRepo.saveCoachAgreement(
        centerId = centerId,
        coachId = oldCoach.coachId,
        paymentType = CoachPaymentType.PERCENT_OF_RECEIVED,
        monthlyFixedAmount = 0,
        percentageBps = 5000,
        perSessionAmount = 0,
        eligibleCourseIds = listOf(course.courseId),
        startDateIso = "2027-06-01",
      ).getOrThrow()
      academyRepo.saveCoachAgreement(
        centerId = centerId,
        coachId = newCoach.coachId,
        paymentType = CoachPaymentType.PERCENT_OF_RECEIVED,
        monthlyFixedAmount = 0,
        percentageBps = 5000,
        perSessionAmount = 0,
        eligibleCourseIds = listOf(course.courseId),
        startDateIso = "2027-06-01",
      ).getOrThrow()

      // Received income before handover (2027-06-10: 2000) and on/after handover (2027-06-20: 4000)
      val ops = db.operationsDao()
      ops.upsertTransaction(
        FinancialTransactionEntity(
          transactionId = "fin_ho_before",
          centerId = centerId,
          studentId = null,
          subscriptionId = null,
          courseId = course.courseId,
          enrollmentId = null,
          titleAr = "دفعة قبل التغيير",
          titleTr = "Devir öncesi ödeme",
          categoryAr = "اشتراكات",
          categoryTr = "Aidat",
          type = TransactionType.INCOME,
          status = TransactionStatus.RECEIVED,
          amount = 2_000,
          currencySymbol = "₺",
          paymentMethod = PaymentMethod.CASH,
          notes = "",
          dateLabelAr = "2027-06-10",
          dateLabelTr = "2027-06-10",
          receivedDateIso = "2027-06-10",
          occurredAtEpochMs = LocalDate.parse("2027-06-10").atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
          receivedAtEpochMs = LocalDate.parse("2027-06-10").atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
          studentNameSnapshotAr = null,
          studentNameSnapshotTr = null,
        ),
      )
      ops.upsertTransaction(
        FinancialTransactionEntity(
          transactionId = "fin_ho_after",
          centerId = centerId,
          studentId = null,
          subscriptionId = null,
          courseId = course.courseId,
          enrollmentId = null,
          titleAr = "دفعة بعد التغيير",
          titleTr = "Devir sonrası ödeme",
          categoryAr = "اشتراكات",
          categoryTr = "Aidat",
          type = TransactionType.INCOME,
          status = TransactionStatus.RECEIVED,
          amount = 4_000,
          currencySymbol = "₺",
          paymentMethod = PaymentMethod.CASH,
          notes = "",
          dateLabelAr = "2027-06-20",
          dateLabelTr = "2027-06-20",
          receivedDateIso = "2027-06-20",
          occurredAtEpochMs = LocalDate.parse("2027-06-20").atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
          receivedAtEpochMs = LocalDate.parse("2027-06-20").atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
          studentNameSnapshotAr = null,
          studentNameSnapshotTr = null,
        ),
      )

      // Insert handover history on 2027-06-15 (oldCoach -> newCoach)
      val handoverEpoch = LocalDate.parse("2027-06-15").atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
      db.coachDao().insertAssignmentHistory(
        CoachAssignmentHistoryEntity(
          historyId = "cah_ho_test",
          centerId = centerId,
          targetType = CoachAssignmentTargetType.COURSE,
          targetId = course.courseId,
          previousCoachId = oldCoach.coachId,
          newCoachId = newCoach.coachId,
          reason = "تبديل المدرب",
          performedBy = "mgr",
          createdAtEpochMs = handoverEpoch,
        ),
      )

      academyRepo.calculateCoachAccruals(centerId, "2027-06", "2027-06-01", "2027-06-30").getOrThrow()
      val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
      val oldDue = snap.coachAccruals.filter { it.coachId == oldCoach.coachId && it.periodKey == "2027-06" }.sumOf { it.grossAmount }
      val newDue = snap.coachAccruals.filter { it.coachId == newCoach.coachId && it.periodKey == "2027-06" }.sumOf { it.grossAmount }

      // Old coach gets 50% of 2,000 = 1,000 (stops on 2027-06-15); new coach gets 50% of 4,000 = 2,000
      assertEquals(1_000, oldDue)
      assertEquals(2_000, newDue)
    }

  @Test
  fun agreementEditModes_keepOldPreservesPriorPayable_andRecalculateRequiresConfirmation(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)
      val coach =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب اتفاقية", "Sözleşme Koç"),
            username = "agr_mode_coach",
            rawPassword = "Password#123",
            specialty = CourseDiscipline.BOXING,
            phone = "05351110003",
          )
          .getOrThrow()

      val agr =
        academyRepo.saveCoachAgreement(
          centerId = centerId,
          coachId = coach.coachId,
          paymentType = CoachPaymentType.MONTHLY_FIXED,
          monthlyFixedAmount = 3_000,
          percentageBps = 0,
          perSessionAmount = 0,
          startDateIso = "2027-07-01",
        ).getOrThrow()

      academyRepo.calculateCoachAccruals(centerId, "2027-07", "2027-07-01", "2027-07-31", coach.coachId).getOrThrow()

      // Mode 1: KEEP_OLD_START_NEW_PERIOD preserves 3,000 as APPROVED payable & creates new active agreement
      val newAgr =
        academyRepo.saveCoachAgreement(
          centerId = centerId,
          existingAgreementId = agr.agreementId,
          coachId = coach.coachId,
          paymentType = CoachPaymentType.MONTHLY_FIXED,
          monthlyFixedAmount = 5_000,
          percentageBps = 0,
          perSessionAmount = 0,
          startDateIso = "2027-08-01",
          editMode = CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD,
        ).getOrThrow()

      assertTrue(newAgr.agreementId != agr.agreementId)
      val afterKeepOld = academyRepo.observeCenterSnapshot(centerId, "").first()
      val julyAcc = afterKeepOld.coachAccruals.first { it.coachId == coach.coachId && it.periodKey == "2027-07" }
      assertEquals(3_000, julyAcc.grossAmount)
      assertEquals(CoachAccrualStatus.APPROVED, julyAcc.status)

      // Mode 2 without confirmRecalculate must fail
      val unconfirmed =
        academyRepo.saveCoachAgreement(
          centerId = centerId,
          existingAgreementId = newAgr.agreementId,
          coachId = coach.coachId,
          paymentType = CoachPaymentType.MONTHLY_FIXED,
          monthlyFixedAmount = 6_000,
          percentageBps = 0,
          perSessionAmount = 0,
          startDateIso = "2027-08-01",
          editMode = CoachAgreementEditMode.RECALCULATE_PRIOR_PERIOD,
          confirmRecalculate = false,
          recalculatePeriodKey = "2027-08",
        )
      assertEquals(CoachFinanceErrorCode.INVALID_TRANSITION, (unconfirmed.exceptionOrNull() as? CoachFinanceException)?.code)

      // Mode 2 with confirmRecalculate=true updates & recalculates target period immediately
      academyRepo.calculateCoachAccruals(centerId, "2027-08", "2027-08-01", "2027-08-31", coach.coachId).getOrThrow()
      academyRepo.saveCoachAgreement(
        centerId = centerId,
        existingAgreementId = newAgr.agreementId,
        coachId = coach.coachId,
        paymentType = CoachPaymentType.MONTHLY_FIXED,
        monthlyFixedAmount = 6_000,
        percentageBps = 0,
        perSessionAmount = 0,
        startDateIso = "2027-08-01",
        editMode = CoachAgreementEditMode.RECALCULATE_PRIOR_PERIOD,
        confirmRecalculate = true,
        recalculatePeriodKey = "2027-08",
      ).getOrThrow()

      val afterRecalc = academyRepo.observeCenterSnapshot(centerId, "").first()
      val augAcc = afterRecalc.coachAccruals.first { it.coachId == coach.coachId && it.periodKey == "2027-08" }
      assertEquals(6_000, augAcc.grossAmount)
      // Prior preserved July accrual remains untouched
      assertEquals(3_000, afterRecalc.coachAccruals.first { it.coachId == coach.coachId && it.periodKey == "2027-07" }.grossAmount)
    }

  @Test
  fun cashReward_pendingIsPayableOnly_deliveredIsSeparateExpense_andCancelDeletesCompletely(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)
      val coach =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب مكافأة", "Ödül Koç"),
            username = "reward_life_coach",
            rawPassword = "Password#123",
            specialty = CourseDiscipline.CONDITIONING,
            phone = "05351110004",
          )
          .getOrThrow()

      val initSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
      val initExpenses =
        initSnap.transactions.filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }.sumOf { it.amount }

      // 1. Create pending cash reward -> adds unpaid payable ONLY, NO expense transaction
      val reward =
        academyRepo.saveCoachRewardOrGift(
          centerId = centerId,
          coachId = coach.coachId,
          rewardType = CoachRewardType.FINANCIAL_INCENTIVE,
          title = "حافز التزام",
          estimatedValue = 900,
          awardDateIso = "2027-09-01",
          reason = "انضباط عالٍ",
          markDeliveredNow = false,
        ).getOrThrow()

      val pendingSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
      val pendingAccrual = pendingSnap.coachAccruals.firstOrNull { it.accrualId == reward.linkedAccrualId }
      assertNotNull(pendingAccrual)
      assertEquals(CoachAccrualSourceType.CASH_BONUS, pendingAccrual!!.sourceType)
      assertEquals(900, pendingAccrual.remainingAmount)
      assertEquals(
        initExpenses,
        pendingSnap.transactions.filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }.sumOf { it.amount },
      )

      // 2. Confirm delivery -> marks DELIVERED, marks accrual PAID, records EXPENSE+RECEIVED in separate reward category
      val delivered = academyRepo.markCoachRewardDelivered(centerId, reward.rewardId, "2027-09-05").getOrThrow()
      assertEquals(RewardDeliveryStatus.DELIVERED, delivered.deliveryStatus)

      val deliveredSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
      val paidAccrual = deliveredSnap.coachAccruals.first { it.accrualId == reward.linkedAccrualId }
      assertEquals(CoachAccrualStatus.PAID, paidAccrual.status)
      assertEquals(0, paidAccrual.remainingAmount)
      val rewardTx = deliveredSnap.transactions.firstOrNull { it.category.ar == "مكافآت وحوافز المدربين" && it.amount == 900 }
      assertNotNull(rewardTx)
      assertEquals(TransactionType.EXPENSE, rewardTx!!.type)
      assertEquals(TransactionStatus.RECEIVED, rewardTx.status)
      assertEquals(
        initExpenses + 900,
        deliveredSnap.transactions.filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }.sumOf { it.amount },
      )

      // 3. Cancel & permanently delete -> removes reward, accrual, payout, and expense transaction immediately
      academyRepo.cancelAndDeleteCoachReward(centerId, reward.rewardId, "خطأ إدخال").getOrThrow()
      val deletedSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
      assertTrue(deletedSnap.coachRewards.none { it.rewardId == reward.rewardId })
      assertNull(deletedSnap.coachAccruals.firstOrNull { it.accrualId == reward.linkedAccrualId })
      assertEquals(
        initExpenses,
        deletedSnap.transactions.filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }.sumOf { it.amount },
      )
    }

  @Test
  fun ui_coachFinanceScreen_singleRowTabsAndMonthYearPicker_renderCleanlyInRtl(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)
      val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
      val state =
        AcademyUiState(
          activeCenterId = centerId,
          activeUserId = "usr_mgr",
          currentRole = UserRole.MANAGER,
          isLoggedIn = true,
          language = AppLanguage.AR,
          profile = snap.profile,
          coaches = snap.coaches,
          courses = emptyList(),
          coachAccruals = snap.coachAccruals,
          coachAgreements = snap.coachAgreements,
          coachRewards = snap.coachRewards,
          isLoaded = true,
        )
      composeRule.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          RingFlowTheme(darkTheme = true) {
            CoachFinanceScreen(
              state = state,
              strings = localizedStrings(AppLanguage.AR),
            )
          }
        }
      }
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("coach_finance_screen").performScrollToNode(androidx.compose.ui.test.hasTestTag("coach_finance_period_input"))
      composeRule.onNodeWithTag("coach_finance_period_input").assertIsDisplayed()
      composeRule.onNodeWithTag("coach_finance_screen").performScrollToNode(androidx.compose.ui.test.hasTestTag("coach_finance_current_month_btn"))
      composeRule.onNodeWithTag("coach_finance_current_month_btn").assertIsDisplayed()
      composeRule.onNodeWithTag("coach_finance_screen").performScrollToNode(androidx.compose.ui.test.hasTestTag("coach_finance_tab_accruals"))
      composeRule.onNodeWithTag("coach_finance_tab_accruals").assertIsDisplayed()
      composeRule.onNodeWithTag("coach_finance_tab_agreements").assertIsDisplayed()
      composeRule.onNodeWithTag("coach_finance_tab_rewards").assertIsDisplayed()
      composeRule.onNodeWithTag("coach_finance_tab_rewards").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("coach_finance_screen").performScrollToNode(androidx.compose.ui.test.hasTestTag("coach_finance_grant_reward_btn"))
      composeRule.onNodeWithTag("coach_finance_grant_reward_btn").assertIsDisplayed()
    }
}
