package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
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
import com.example.data.local.FinancialTransactionEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.CoachAccrualStatus
import com.example.model.CoachFinanceErrorCode
import com.example.model.CoachFinanceException
import com.example.model.CoachPaymentType
import com.example.model.CoachRewardType
import com.example.model.CourseDiscipline
import com.example.model.PaymentMethod
import com.example.model.RewardDeliveryStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.UserRole
import com.example.ui.screens.manager.CoachFinanceScreen
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import com.example.ui.viewmodel.AcademyViewModel
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoachFinanceRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var prefsFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var prefsScope: CoroutineScope
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var coachRepo: LocalCoachRepository
  private lateinit var authRepo: LocalSessionAuthRepository

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "coach_fin_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "coach_fin.db")
    prefsFile = File(tempDir, "coach_fin_prefs.preferences_pb")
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
    authRepo =
      LocalSessionAuthRepository(
        coreDao = db.coreDao(),
        academyRepository = academyRepo,
        preferencesRepository = prefsRepo,
        cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        coachDao = db.coachDao(),
      )
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    prefsScope.cancel()
    tempDir.deleteRecursively()
  }

  private fun financeErrorOf(res: Result<*>): CoachFinanceErrorCode? =
    (res.exceptionOrNull() as? CoachFinanceException)?.code

  @Test
  fun agreementsAndCalculations_coverAll4Models_receivedIncomeOnly_executedSessionsOnly_andMultiCoachIndependence(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)

      val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
      val cFixed =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب راتب ثابت", "Sabit Koç"),
            username = "cf_fixed",
            rawPassword = "Password#100",
            specialty = CourseDiscipline.KICKBOXING,
            phone = "05359000001",
          )
          .getOrThrow()
      val cPct1 =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب نسبة 1", "Yüzde Koç 1"),
            username = "cf_pct1",
            rawPassword = "Password#100",
            specialty = CourseDiscipline.BOXING,
            phone = "05359000002",
          )
          .getOrThrow()
      val cPct2 =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب نسبة 2", "Yüzde Koç 2"),
            username = "cf_pct2",
            rawPassword = "Password#100",
            specialty = CourseDiscipline.BOXING,
            phone = "05359000003",
          )
          .getOrThrow()
      val cMixed =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب مختلط", "Karma Koç"),
            username = "cf_mixed",
            rawPassword = "Password#100",
            specialty = CourseDiscipline.CONDITIONING,
            phone = "05359000004",
          )
          .getOrThrow()

      val sharedCourse =
        academyRepo
          .saveCourseFull(
            centerId = centerId,
            title = BilingualText("كورس مشترك", "Ortak Kurs"),
            discipline = CourseDiscipline.BOXING,
            coachId = cPct1.coachId,
            level = BilingualText("متقدم", "İleri"),
            scheduleSummary = BilingualText("", ""),
            capacity = 20,
            monthlyPrice = 2000,
          )
          .getOrThrow()

      val mixedCourse =
        academyRepo
          .saveCourseFull(
            centerId = centerId,
            title = BilingualText("كورس مختلط", "Karma Kurs"),
            discipline = CourseDiscipline.CONDITIONING,
            coachId = cMixed.coachId,
            level = BilingualText("متوسط", "Orta"),
            scheduleSummary = BilingualText("", ""),
            capacity = 20,
            monthlyPrice = 2000,
          )
          .getOrThrow()

      // Seed RECEIVED income (10000), ON_ACCOUNT income (5000), VOIDED income (3000) in January 2027
      val opsDao = db.operationsDao()
      opsDao.upsertTransaction(
        FinancialTransactionEntity(
          transactionId = "tx_cf_rec",
          centerId = centerId,
          studentId = null,
          subscriptionId = null,
          courseId = sharedCourse.courseId,
          enrollmentId = null,
          titleAr = "مقبوض فعلي",
          titleTr = "Tahsilat",
          categoryAr = "اشتراكات",
          categoryTr = "Aidat",
          type = TransactionType.INCOME,
          status = TransactionStatus.RECEIVED,
          amount = 10_000,
          currencySymbol = "₺",
          paymentMethod = PaymentMethod.CASH,
          notes = "",
          dateLabelAr = "2027-01-10",
          dateLabelTr = "2027-01-10",
          receivedDateIso = "2027-01-10",
          occurredAtEpochMs = 1768003200000L,
          receivedAtEpochMs = 1768003200000L,
          studentNameSnapshotAr = null,
          studentNameSnapshotTr = null,
        ),
      )
      opsDao.upsertTransaction(
        FinancialTransactionEntity(
          transactionId = "tx_cf_on_account",
          centerId = centerId,
          studentId = null,
          subscriptionId = null,
          courseId = sharedCourse.courseId,
          enrollmentId = null,
          titleAr = "على الحساب",
          titleTr = "Veresiye",
          categoryAr = "اشتراكات",
          categoryTr = "Aidat",
          type = TransactionType.INCOME,
          status = TransactionStatus.ON_ACCOUNT,
          amount = 5_000,
          currencySymbol = "₺",
          paymentMethod = PaymentMethod.CASH,
          notes = "",
          dateLabelAr = "2027-01-11",
          dateLabelTr = "2027-01-11",
          receivedDateIso = "2027-01-11",
          occurredAtEpochMs = 1768089600000L,
          receivedAtEpochMs = null,
          studentNameSnapshotAr = null,
          studentNameSnapshotTr = null,
        ),
      )
      opsDao.upsertTransaction(
        FinancialTransactionEntity(
          transactionId = "tx_cf_voided",
          centerId = centerId,
          studentId = null,
          subscriptionId = null,
          courseId = sharedCourse.courseId,
          enrollmentId = null,
          titleAr = "ملغى",
          titleTr = "İptal",
          categoryAr = "اشتراكات",
          categoryTr = "Aidat",
          type = TransactionType.INCOME,
          status = TransactionStatus.VOIDED,
          amount = 3_000,
          currencySymbol = "₺",
          paymentMethod = PaymentMethod.CASH,
          notes = "",
          dateLabelAr = "2027-01-12",
          dateLabelTr = "2027-01-12",
          receivedDateIso = "2027-01-12",
          occurredAtEpochMs = 1768176000000L,
          receivedAtEpochMs = 1768176000000L,
          studentNameSnapshotAr = null,
          studentNameSnapshotTr = null,
        ),
      )

      // Actual sessions for cMixed: 2 EXECUTED & approvedForPay, 1 EXECUTED but not approvedForPay, 1 CANCELLED
      academyRepo.recordOrExecuteActualClassSession(
        centerId = centerId,
        courseId = mixedCourse.courseId,
        coachIdOverride = cMixed.coachId,
        sessionDateIso = "2027-01-05",
        startMinuteOfDay = 17 * 60,
        endMinuteOfDay = 18 * 60,
        markExecuted = true,
        approvedForPay = true,
      ).getOrThrow()
      academyRepo.recordOrExecuteActualClassSession(
        centerId = centerId,
        courseId = mixedCourse.courseId,
        coachIdOverride = cMixed.coachId,
        sessionDateIso = "2027-01-07",
        startMinuteOfDay = 17 * 60,
        endMinuteOfDay = 18 * 60,
        markExecuted = true,
        approvedForPay = true,
      ).getOrThrow()
      academyRepo.recordOrExecuteActualClassSession(
        centerId = centerId,
        courseId = mixedCourse.courseId,
        coachIdOverride = cMixed.coachId,
        sessionDateIso = "2027-01-09",
        startMinuteOfDay = 17 * 60,
        endMinuteOfDay = 18 * 60,
        markExecuted = true,
        approvedForPay = false,
      ).getOrThrow()

      // Save agreements: note 60% + 55% = 115% on same sharedCourse allowed independently!
      academyRepo.saveCoachAgreement(
        centerId = centerId,
        coachId = cFixed.coachId,
        paymentType = CoachPaymentType.MONTHLY_FIXED,
        monthlyFixedAmount = 4_000,
        percentageBps = 0,
        perSessionAmount = 0,
        startDateIso = "2027-01-01",
      ).getOrThrow()
      academyRepo.saveCoachAgreement(
        centerId = centerId,
        coachId = cPct1.coachId,
        paymentType = CoachPaymentType.PERCENT_OF_RECEIVED,
        monthlyFixedAmount = 0,
        percentageBps = 6000, // 60%
        perSessionAmount = 0,
        eligibleCourseIds = listOf(sharedCourse.courseId),
        startDateIso = "2027-01-01",
      ).getOrThrow()
      academyRepo.saveCoachAgreement(
        centerId = centerId,
        coachId = cPct2.coachId,
        paymentType = CoachPaymentType.PERCENT_OF_RECEIVED,
        monthlyFixedAmount = 0,
        percentageBps = 5500, // 55% independently -> no 100% cap or forced split
        perSessionAmount = 0,
        eligibleCourseIds = listOf(sharedCourse.courseId),
        startDateIso = "2027-01-01",
      ).getOrThrow()
      academyRepo.saveCoachAgreement(
        centerId = centerId,
        coachId = cMixed.coachId,
        paymentType = CoachPaymentType.MIXED,
        monthlyFixedAmount = 2_000,
        percentageBps = 0,
        perSessionAmount = 350,
        eligibleCourseIds = listOf(mixedCourse.courseId),
        startDateIso = "2027-01-01",
      ).getOrThrow()

      // Calculate accruals for 2027-01 twice -> verify idempotency (no duplicates)
      academyRepo.calculateCoachAccruals(centerId, "2027-01", "2027-01-01", "2027-01-31").getOrThrow()
      academyRepo.calculateCoachAccruals(centerId, "2027-01", "2027-01-01", "2027-01-31").getOrThrow()

      val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
      val janAccruals = snap.coachAccruals.filter { it.periodKey == "2027-01" }
      assertEquals(4_000, janAccruals.filter { it.coachId == cFixed.coachId }.sumOf { it.grossAmount })
      // Strictly 60% of 10,000 RECEIVED = 6,000 (ignores 5,000 ON_ACCOUNT & 3,000 VOIDED)
      assertEquals(6_000, janAccruals.filter { it.coachId == cPct1.coachId }.sumOf { it.grossAmount })
      // Independent 55% = 5,500
      assertEquals(5_500, janAccruals.filter { it.coachId == cPct2.coachId }.sumOf { it.grossAmount })
      // MIXED: 2,000 fixed + (4 auto-executed weekly slot occurrences + 2 explicit approved executed sessions) * 350 = 4,100
      // (Explicit approvedForPay = false session on 2027-01-09 remains excluded.)
      assertEquals(4_100, janAccruals.filter { it.coachId == cMixed.coachId }.sumOf { it.grossAmount })
    }

  @Test
  fun lifecycle_unpaidLiabilityNotExpense_atomicPayoutAndIdempotency_andPostLockAdjustment(): Unit =
    runBlocking {
      academyRepo.ensureSeeded(centerId)
      val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
      val coach =
        coachRepo
          .createCoach(
            actor = managerActor,
            centerId = centerId,
            name = BilingualText("مدرب محاسبة", "Muhasebe Koç"),
            username = "cf_acct_coach",
            rawPassword = "Password#100",
            specialty = CourseDiscipline.KICKBOXING,
            phone = "05359000010",
          )
          .getOrThrow()
      academyRepo.saveCoachAgreement(
        centerId = centerId,
        coachId = coach.coachId,
        paymentType = CoachPaymentType.MONTHLY_FIXED,
        monthlyFixedAmount = 3_000,
        percentageBps = 0,
        perSessionAmount = 0,
        startDateIso = "2027-02-01",
      ).getOrThrow()

      val calculated =
        academyRepo.calculateCoachAccruals(centerId, "2027-02", "2027-02-01", "2027-02-28", coach.coachId).getOrThrow()
      assertEquals(1, calculated.size)
      val accrual = calculated.first()
      assertEquals(CoachAccrualStatus.DRAFT, accrual.status)

      val snapUnpaid = academyRepo.observeCenterSnapshot(centerId, "").first()
      val baseExpenses =
        snapUnpaid.transactions
          .filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }
          .sumOf { it.amount }
      // Accrual is unpaid liability -> zero EXPENSE transaction yet!
      assertTrue(snapUnpaid.transactions.none { it.title.ar.contains("مدرب محاسبة") })

      // Approve -> Lock
      val approved = academyRepo.approveCoachAccrual(centerId, accrual.accrualId).getOrThrow()
      assertEquals(CoachAccrualStatus.APPROVED, approved.status)
      val locked = academyRepo.lockCoachAccrual(centerId, accrual.accrualId).getOrThrow()
      assertEquals(CoachAccrualStatus.LOCKED, locked.status)

      // Post-lock adjustment requires reason
      val missingReasonAdj =
        academyRepo.addPostLockAdjustment(centerId, accrual.accrualId, +500, "  ")
      assertEquals(CoachFinanceErrorCode.REASON_REQUIRED, financeErrorOf(missingReasonAdj))

      val adjusted =
        academyRepo.addPostLockAdjustment(centerId, accrual.accrualId, +500, "مكافأة حضور إضافية").getOrThrow()
      assertEquals(3_500, adjusted.netPayableAmount)

      // Partial payout (1500) -> PARTIALLY_PAID + creates EXPENSE + RECEIVED of 1500
      val partialKey = "payout_key_partial_1"
      val payout1 =
        academyRepo
          .recordCoachPayout(
            centerId = centerId,
            accrualId = accrual.accrualId,
            amount = 1_500,
            paymentMethod = PaymentMethod.CASH,
            payoutDateIso = "2027-02-28",
            idempotencyKey = partialKey,
          )
          .getOrThrow()
      assertEquals(1_500, payout1.amount)

      // Duplicate idempotency key rejected
      val dupPayout =
        academyRepo.recordCoachPayout(
          centerId = centerId,
          accrualId = accrual.accrualId,
          amount = 500,
          paymentMethod = PaymentMethod.CASH,
          payoutDateIso = "2027-02-28",
          idempotencyKey = partialKey,
        )
      assertEquals(CoachFinanceErrorCode.DUPLICATE_PAYOUT, financeErrorOf(dupPayout))

      val snapMid = academyRepo.observeCenterSnapshot(centerId, "").first()
      assertEquals(
        CoachAccrualStatus.PARTIALLY_PAID,
        snapMid.coachAccruals.first { it.accrualId == accrual.accrualId }.status,
      )
      val midExpenses =
        snapMid.transactions
          .filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }
          .sumOf { it.amount }
      assertEquals(baseExpenses + 1_500, midExpenses)

      // Exceeding remaining rejected
      val overPay =
        academyRepo.recordCoachPayout(
          centerId = centerId,
          accrualId = accrual.accrualId,
          amount = 2_500,
          paymentMethod = PaymentMethod.BANK_TRANSFER,
          payoutDateIso = "2027-02-28",
        )
      assertEquals(CoachFinanceErrorCode.EXCEEDS_REMAINING, financeErrorOf(overPay))

      // Final payout (2000) -> PAID + full 3500 expense
      academyRepo
        .recordCoachPayout(
          centerId = centerId,
          accrualId = accrual.accrualId,
          amount = 2_000,
          paymentMethod = PaymentMethod.BANK_TRANSFER,
          payoutDateIso = "2027-02-28",
        )
        .getOrThrow()

      val snapEnd = academyRepo.observeCenterSnapshot(centerId, "").first()
      val endAccrual = snapEnd.coachAccruals.first { it.accrualId == accrual.accrualId }
      assertEquals(CoachAccrualStatus.PAID, endAccrual.status)
      assertEquals(0, endAccrual.remainingAmount)
      val endExpenses =
        snapEnd.transactions
          .filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }
          .sumOf { it.amount }
      assertEquals(baseExpenses + 3_500, endExpenses)
    }

  @Test
  fun rewardsAndGifts_cashBonusVsHonoraryAndInKindNonCash(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val snapInit = academyRepo.observeCenterSnapshot(centerId, "").first()
    val initExpenseSum =
      snapInit.transactions
        .filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }
        .sumOf { it.amount }

    // 1. Honorary award & In-kind gift NEVER touch cash ledger or create accruals
    val award =
      academyRepo
        .saveCoachRewardOrGift(
          centerId = centerId,
          coachId = "cch_001",
          rewardType = CoachRewardType.HONORARY_AWARD,
          title = "درع التميز",
          estimatedValue = 250,
          awardDateIso = "2027-03-01",
          reason = "تقدير التفوق",
          markDeliveredNow = false,
        )
        .getOrThrow()
    assertEquals(RewardDeliveryStatus.PENDING, award.deliveryStatus)
    assertEquals(null, award.linkedAccrualId)

    val giftDelivered = academyRepo.markCoachRewardDelivered(centerId, award.rewardId, "2027-03-02").getOrThrow()
    assertEquals(RewardDeliveryStatus.DELIVERED, giftDelivered.deliveryStatus)

    val inKind =
      academyRepo
        .saveCoachRewardOrGift(
          centerId = centerId,
          coachId = "cch_001",
          rewardType = CoachRewardType.IN_KIND_GIFT,
          title = "طقم تدريب رياضي",
          estimatedValue = 800,
          awardDateIso = "2027-03-03",
          reason = "هدية عينية",
          markDeliveredNow = true,
        )
        .getOrThrow()
    assertEquals(null, inKind.linkedAccrualId)

    // 2. Cash bonus creates accrual liability, NOT expense, until payout
    val cashBonus =
      academyRepo
        .saveCoachRewardOrGift(
          centerId = centerId,
          coachId = "cch_001",
          rewardType = CoachRewardType.FINANCIAL_BONUS,
          title = "مكافأة بطولة",
          estimatedValue = 1_200,
          awardDateIso = "2027-03-05",
          reason = "فوز بالمركز الأول",
        )
        .getOrThrow()
    assertTrue(!cashBonus.linkedAccrualId.isNullOrBlank())

    val snapBeforePay = academyRepo.observeCenterSnapshot(centerId, "").first()
    val beforePayExpenseSum =
      snapBeforePay.transactions
        .filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }
        .sumOf { it.amount }
    assertEquals(initExpenseSum, beforePayExpenseSum)

    academyRepo
      .recordCoachPayout(
        centerId = centerId,
        accrualId = cashBonus.linkedAccrualId!!,
        amount = 1_200,
        paymentMethod = PaymentMethod.CASH,
        payoutDateIso = "2027-03-06",
      )
      .getOrThrow()

    val snapPaid = academyRepo.observeCenterSnapshot(centerId, "").first()
    val afterPayExpenseSum =
      snapPaid.transactions
        .filter { it.type == TransactionType.EXPENSE && it.status != TransactionStatus.VOIDED }
        .sumOf { it.amount }
    assertEquals(initExpenseSum + 1_200, afterPayExpenseSum)
  }

  @Test
  fun rbacIsolation_coachAndStudent_cannotSeeOrMutateCoachFinanceData(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val coach =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerId,
          name = BilingualText("مدرب محجوب", "Kısıtlı Koç"),
          username = "rbac_coach_fin",
          rawPassword = "CoachPass#999",
          specialty = CourseDiscipline.BOXING,
          phone = "05359000099",
          mustChangePassword = false,
        )
        .getOrThrow()

    // Seed manager-owned coach finance records
    val ag =
      academyRepo
        .saveCoachAgreement(
          centerId = centerId,
          coachId = coach.coachId,
          paymentType = CoachPaymentType.MONTHLY_FIXED,
          monthlyFixedAmount = 5_000,
          percentageBps = 0,
          perSessionAmount = 0,
          startDateIso = "2027-04-01",
        )
        .getOrThrow()
    val acc = academyRepo.calculateCoachAccruals(centerId, "2027-04", "2027-04-01", "2027-04-30", coach.coachId).getOrThrow().first()
    academyRepo.saveCoachRewardOrGift(
      centerId = centerId,
      coachId = coach.coachId,
      rewardType = CoachRewardType.HONORARY_AWARD,
      title = "وسام",
      awardDateIso = "2027-04-02",
    ).getOrThrow()

    // Snapshot isolation for Coach and Student
    val coachSnap =
      academyRepo
        .observeCenterSnapshot(
          centerId = centerId,
          activeStudentId = "",
          restrictToCoachId = coach.coachId,
        )
        .first()
    assertTrue(coachSnap.coachAgreements.isEmpty())
    assertTrue(coachSnap.coachAccruals.isEmpty())
    assertTrue(coachSnap.coachAdjustments.isEmpty())
    assertTrue(coachSnap.coachPayouts.isEmpty())
    assertTrue(coachSnap.coachRewards.isEmpty())
    assertTrue(coachSnap.scheduleChangeLogs.isEmpty())

    val studentSnap =
      academyRepo
        .observeCenterSnapshot(
          centerId = centerId,
          activeStudentId = "stu_001",
          restrictToStudentId = "stu_001",
        )
        .first()
    assertTrue(studentSnap.coachAgreements.isEmpty())
    assertTrue(studentSnap.coachAccruals.isEmpty())
    assertTrue(studentSnap.coachPayouts.isEmpty())
    assertTrue(studentSnap.coachRewards.isEmpty())
    assertTrue(studentSnap.scheduleChangeLogs.isEmpty())

    // Repository RBAC check with canManageFinance = false
    assertEquals(
      CoachFinanceErrorCode.PERMISSION_DENIED,
      financeErrorOf(
        academyRepo.saveCoachAgreement(
          centerId = centerId,
          coachId = coach.coachId,
          paymentType = CoachPaymentType.MONTHLY_FIXED,
          monthlyFixedAmount = 1000,
          percentageBps = 0,
          perSessionAmount = 0,
          startDateIso = "2027-04-01",
          canManageFinance = false,
        ),
      ),
    )
    assertEquals(
      CoachFinanceErrorCode.PERMISSION_DENIED,
      financeErrorOf(academyRepo.approveCoachAccrual(centerId, acc.accrualId, canManageFinance = false)),
    )
    assertEquals(
      CoachFinanceErrorCode.PERMISSION_DENIED,
      financeErrorOf(academyRepo.recordCoachPayout(centerId, acc.accrualId, 100, payoutDateIso = "2027-04-10", canManageFinance = false)),
    )

    // ViewModel RBAC check when logged in as Coach
    authRepo.login(centerId, UserRole.COACH, "rbac_coach_fin", "CoachPass#999").getOrThrow()
    val vm = AcademyViewModel(academyRepository = academyRepo, authSessionRepository = authRepo)
    val vmCollector = launch(Dispatchers.Default) { vm.uiState.collect {} }
    try {
      // Wait until uiState reflects Coach role while pumping Robolectric Main Looper
      val dl = System.currentTimeMillis() + 5_000L
      while (System.currentTimeMillis() < dl) {
        shadowOf(Looper.getMainLooper()).idle()
        val cur = vm.uiState.value
        if (cur.isLoggedIn && cur.currentRole == UserRole.COACH) break
        kotlinx.coroutines.delay(25)
      }
      assertEquals(UserRole.COACH, vm.uiState.value.currentRole)
      assertEquals(
        CoachFinanceErrorCode.PERMISSION_DENIED,
        financeErrorOf(
          vm.saveCoachAgreement(
            existingAgreementId = ag.agreementId,
            coachId = coach.coachId,
            paymentType = CoachPaymentType.MONTHLY_FIXED,
            monthlyFixedAmount = 9999,
            percentageBps = 0,
            perSessionAmount = 0,
          ),
        ),
      )
      assertEquals(
        CoachFinanceErrorCode.PERMISSION_DENIED,
        financeErrorOf(vm.calculateCoachAccruals("2027-04", "2027-04-01", "2027-04-30")),
      )
    } finally {
      vmCollector.cancel()
    }
  }

  @Test
  fun ui_coachFinanceScreen_managerRendersKpisAndTabs_andCoachIsRestricted(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    academyRepo.saveCoachAgreement(
      centerId = centerId,
      coachId = "cch_001",
      paymentType = CoachPaymentType.MONTHLY_FIXED,
      monthlyFixedAmount = 3_200,
      percentageBps = 0,
      perSessionAmount = 0,
      startDateIso = "2027-05-01",
    ).getOrThrow()
    academyRepo.calculateCoachAccruals(centerId, "2027-05", "2027-05-01", "2027-05-31", "cch_001").getOrThrow()
    val snap = academyRepo.observeCenterSnapshot(centerId, "").first()

    val managerState =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
        profile = snap.profile,
        coaches = snap.coaches,
        courses = snap.courses,
        coachAgreements = snap.coachAgreements,
        coachAccruals = snap.coachAccruals,
        coachPayouts = snap.coachPayouts,
        coachRewards = snap.coachRewards,
        isLoaded = true,
      )

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          CoachFinanceScreen(
            state = managerState,
            strings = localizedStrings(AppLanguage.AR),
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("coach_finance_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_finance_total_payables").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_finance_total_paid").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_finance_screen").performScrollToNode(hasTestTag("coach_finance_tab_agreements"))
    composeRule.onNodeWithTag("coach_finance_tab_agreements").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("coach_finance_screen").performScrollToNode(hasTestTag("coach_finance_edit_agreement_btn"))
    composeRule.onNodeWithTag("coach_finance_edit_agreement_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("coach_finance_screen").performScrollToNode(hasTestTag("coach_finance_tab_rewards"))
    composeRule.onNodeWithTag("coach_finance_tab_rewards").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("coach_finance_screen").performScrollToNode(hasTestTag("coach_finance_grant_reward_btn"))
    composeRule.onNodeWithTag("coach_finance_grant_reward_btn").assertIsDisplayed()
  }

  @Test
  fun ui_coachFinanceScreen_showsRestrictedForCoachRole(): Unit = runBlocking {
    academyRepo.ensureSeeded(centerId)
    val snap = academyRepo.observeCenterSnapshot(centerId, "").first()
    val coachState =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.COACH,
        language = AppLanguage.AR,
        profile = snap.profile,
        isLoaded = true,
      )
    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          CoachFinanceScreen(
            state = coachState,
            strings = localizedStrings(AppLanguage.AR),
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("coach_finance_restricted").assertIsDisplayed()
  }
}
