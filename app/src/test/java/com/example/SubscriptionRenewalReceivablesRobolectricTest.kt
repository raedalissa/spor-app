package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.domain.RegistrationDateCalculator
import com.example.domain.SubscriptionErrorCode
import com.example.domain.SubscriptionOperationException
import com.example.model.PaymentMethod
import com.example.model.ReceivableReferenceType
import com.example.model.RenewalType
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.computeStandaloneReceivables
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubscriptionRenewalReceivablesRobolectricTest {

  private lateinit var context: Context
  private lateinit var dbFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var repo: OfflineFirstAcademyRepository
  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    dbFile = File(context.cacheDir, "renewal_receivables_test_${System.nanoTime()}.db")
    db =
      Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
        .allowMainThreadQueries()
        .build()
    repo = OfflineFirstAcademyRepository(database = db, appFilesDir = context.filesDir)
    runBlocking { repo.ensureSeeded(centerId) }
  }

  @After
  fun tearDown() {
    if (::db.isInitialized && db.isOpen) db.close()
    if (::dbFile.isInitialized) {
      dbFile.delete()
      File("${dbFile.path}-wal").delete()
      File("${dbFile.path}-shm").delete()
    }
  }

  @Test
  fun partialRenewal_5000Total_2000Paid_recordsReceivedAndRemainingIsolatedToCourse() = runBlocking {
    val initial = repo.observeCenterSnapshot(centerId, "").first()
    val subA = initial.subscriptions.first()
    val otherSub = initial.subscriptions.firstOrNull { it.subscriptionId != subA.subscriptionId }
    val beforePaid = subA.paidAmount
    val beforeRemaining = subA.remainingAmount
    val beforeTxIds = initial.transactions.map { it.transactionId }.toSet()
    val today = RegistrationDateCalculator.todayIso()

    val renewed =
      repo.renewSubscriptionComplete(
        centerId = centerId,
        subscriptionId = subA.subscriptionId,
        renewalType = RenewalType.PARTIAL,
        durationMonths = 1,
        customAmount = 5000,
        startDateIso = today,
        paymentMethod = PaymentMethod.BANK_TRANSFER,
        reasonOrNotes = "تجديد دفعة جزئية للاختبار",
        performedBy = "manager_test",
        paidNowAmount = 2000,
        allowOverpayment = false,
      ).getOrThrow()

    assertEquals(beforePaid + 2000, renewed.paidAmount)
    assertEquals(beforeRemaining + 3000, renewed.remainingAmount)

    val after = repo.observeCenterSnapshot(centerId, "").first()
    val newTxs = after.transactions.filter { it.transactionId !in beforeTxIds }
    val receivedTx = newTxs.single { it.status == TransactionStatus.RECEIVED }
    val remainingTx = newTxs.single { it.status == TransactionStatus.ON_ACCOUNT }

    assertEquals(2000, receivedTx.amount)
    assertEquals(subA.courseId, receivedTx.courseId)
    assertEquals(PaymentMethod.BANK_TRANSFER, receivedTx.paymentMethod)
    assertEquals(centerId, receivedTx.centerId)
    assertEquals(subA.subscriptionId, receivedTx.subscriptionId)

    assertEquals(3000, remainingTx.amount)
    assertEquals(subA.courseId, remainingTx.courseId)
    assertEquals(centerId, remainingTx.centerId)
    assertEquals(subA.subscriptionId, remainingTx.subscriptionId)
    // Ensure down payment does not point to the remaining-only ON_ACCOUNT row
    assertNull(receivedTx.sourceTransactionId)

    val latestRenewal =
      after.renewals
        .filter { it.subscriptionId == subA.subscriptionId }
        .maxByOrNull { it.createdAtEpochMs }
    assertNotNull(latestRenewal)
    assertEquals(RenewalType.PARTIAL, latestRenewal!!.renewalType)
    assertEquals(5000, latestRenewal.amount)
    assertEquals(2000, latestRenewal.paidAmount)

    if (otherSub != null) {
      val refreshedOther = after.subscriptions.first { it.subscriptionId == otherSub.subscriptionId }
      assertEquals(otherSub.paidAmount, refreshedOther.paidAmount)
      assertEquals(otherSub.remainingAmount, refreshedOther.remainingAmount)
    }
  }

  @Test
  fun partialRenewal_overpayment_blockedWithoutConfirmation_allowedWithAuditNote() = runBlocking {
    val initial = repo.observeCenterSnapshot(centerId, "").first()
    val sub = initial.subscriptions.first()
    val today = RegistrationDateCalculator.todayIso()

    val blocked =
      repo.renewSubscriptionComplete(
        centerId = centerId,
        subscriptionId = sub.subscriptionId,
        renewalType = RenewalType.PARTIAL,
        durationMonths = 1,
        customAmount = 5000,
        startDateIso = today,
        paymentMethod = PaymentMethod.CASH,
        reasonOrNotes = "محاولة دفع زائد",
        performedBy = "manager_test",
        paidNowAmount = 6000,
        allowOverpayment = false,
      )
    assertTrue(blocked.isFailure)
    assertEquals(
      SubscriptionErrorCode.AMOUNT_EXCEEDS_REMAINING,
      (blocked.exceptionOrNull() as SubscriptionOperationException).code,
    )

    val confirmed =
      repo.renewSubscriptionComplete(
        centerId = centerId,
        subscriptionId = sub.subscriptionId,
        renewalType = RenewalType.PARTIAL,
        durationMonths = 1,
        customAmount = 5000,
        startDateIso = today,
        paymentMethod = PaymentMethod.CARD,
        reasonOrNotes = "رصيد مقدم",
        performedBy = "manager_test",
        paidNowAmount = 6000,
        allowOverpayment = true,
      )
    assertTrue(confirmed.isSuccess)
    assertTrue(confirmed.getOrThrow().notes.contains("تأكيد إداري: دفع زائد 1000"))
  }

  @Test
  fun legacyDebtAndGeneralStoreItem_excludedFromIncome_separatedInReports_andPreservesHistory() = runBlocking {
    val before = repo.observeCenterSnapshot(centerId, "").first()
    val student = before.students.first().student
    val today = RegistrationDateCalculator.todayIso()

    val legacyDebtTx =
      repo.recordStudentDebtOrCharge(
        centerId = centerId,
        studentId = student.studentId,
        referenceType = ReceivableReferenceType.GENERAL,
        courseId = null,
        description = "رصيد من النظام القديم",
        totalAmount = 800,
        paidNowAmount = 0,
        allowOverpayment = false,
        paymentMethod = null,
        dateIso = "2026-01-10",
        reasonOrNotes = "ترحيل يدوي",
        isLegacyDebt = true,
        performedBy = "manager_test",
      ).getOrThrow()

    assertNull(legacyDebtTx.courseId)
    assertNull(legacyDebtTx.subscriptionId)
    assertEquals(TransactionStatus.ON_ACCOUNT, legacyDebtTx.status)

    val shirtDebtTx =
      repo.recordStudentDebtOrCharge(
        centerId = centerId,
        studentId = student.studentId,
        referenceType = ReceivableReferenceType.GENERAL,
        courseId = null,
        description = "قميص النادي",
        totalAmount = 500,
        paidNowAmount = 200,
        allowOverpayment = false,
        paymentMethod = PaymentMethod.CASH,
        dateIso = today,
        reasonOrNotes = "تسليم من المتجر",
        isLegacyDebt = false,
        performedBy = "manager_test",
      ).getOrThrow()

    val mid = repo.observeCenterSnapshot(centerId, "").first()
    assertEquals(before.financialSummary.courseIncome, mid.financialSummary.courseIncome)
    assertEquals(before.financialSummary.generalIncome + 200, mid.financialSummary.generalIncome)
    assertEquals(before.financialSummary.courseReceivables, mid.financialSummary.courseReceivables)
    assertEquals(before.financialSummary.generalReceivables + 1100, mid.financialSummary.generalReceivables)

    // Collect 300 against the legacy debt and confirm original row is untouched
    val receipt =
      repo.collectStandaloneDebtPayment(
        centerId = centerId,
        sourceTransactionId = legacyDebtTx.transactionId,
        amount = 300,
        paymentMethod = PaymentMethod.BANK_TRANSFER,
        receiptDateIso = today,
        notes = "دفعة من المديونية القديمة",
        performedBy = "manager_test",
      ).getOrThrow()

    assertEquals(legacyDebtTx.transactionId, receipt.sourceTransactionId)
    assertEquals(TransactionType.INCOME, receipt.type)
    assertEquals(TransactionStatus.RECEIVED, receipt.status)

    val after = repo.observeCenterSnapshot(centerId, "").first()
    val originalLegacyAfter = after.transactions.single { it.transactionId == legacyDebtTx.transactionId }
    assertEquals(800, originalLegacyAfter.amount)
    assertEquals(TransactionStatus.ON_ACCOUNT, originalLegacyAfter.status)

    val standalone = computeStandaloneReceivables(after.transactions, student.studentId)
    val legacySummary = standalone.single { it.transaction.transactionId == legacyDebtTx.transactionId }
    val shirtSummary = standalone.single { it.transaction.transactionId == shirtDebtTx.transactionId }
    assertEquals(300, legacySummary.collectedAmount)
    assertEquals(500, legacySummary.remainingAmount)
    assertEquals(200, shirtSummary.collectedAmount)
    assertEquals(300, shirtSummary.remainingAmount)
    assertEquals(before.financialSummary.generalIncome + 500, after.financialSummary.generalIncome)
    assertEquals(before.financialSummary.generalReceivables + 800, after.financialSummary.generalReceivables)
  }

  @Test
  fun crossCenterIsolation_rejectsForeignCenterDebtAndCollection() = runBlocking {
    val initial = repo.observeCenterSnapshot(centerId, "").first()
    val student = initial.students.first().student
    val today = RegistrationDateCalculator.todayIso()

    val legacyDebtTx =
      repo.recordStudentDebtOrCharge(
        centerId = centerId,
        studentId = student.studentId,
        referenceType = ReceivableReferenceType.GENERAL,
        courseId = null,
        description = "دين عام",
        totalAmount = 400,
        paidNowAmount = 0,
        dateIso = today,
        reasonOrNotes = "اختبار عزل",
        isLegacyDebt = true,
        performedBy = "manager_test",
      ).getOrThrow()

    val foreignRecord =
      repo.recordStudentDebtOrCharge(
        centerId = "ctr_foreign_other",
        studentId = student.studentId,
        referenceType = ReceivableReferenceType.GENERAL,
        courseId = null,
        description = "دين خاطئ",
        totalAmount = 100,
        paidNowAmount = 0,
        dateIso = today,
        reasonOrNotes = "اختبار عزل",
        isLegacyDebt = true,
        performedBy = "manager_foreign",
      )
    assertTrue(foreignRecord.isFailure)

    val foreignCollect =
      repo.collectStandaloneDebtPayment(
        centerId = "ctr_foreign_other",
        sourceTransactionId = legacyDebtTx.transactionId,
        amount = 100,
        paymentMethod = PaymentMethod.CASH,
        receiptDateIso = today,
        notes = "تحصيل خاطئ",
        performedBy = "manager_foreign",
      )
    assertTrue(foreignCollect.isFailure)
  }
}
