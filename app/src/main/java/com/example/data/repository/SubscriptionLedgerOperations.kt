package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.CoreAcademyDao
import com.example.data.local.EnrollmentEntity
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.OperationsDao
import com.example.data.local.SubscriptionEntity
import com.example.data.local.SubscriptionRenewalEntity
import com.example.data.local.TransactionAuditLogEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.RegistrationDateCalculator
import com.example.domain.SubscriptionErrorCode
import com.example.domain.SubscriptionOperationException
import com.example.model.BilingualText
import com.example.model.EnrollmentStatus
import com.example.model.FinancialTransaction
import com.example.model.LedgerCategoryKeys
import com.example.model.PaymentMethod
import com.example.model.ReceivableReferenceType
import com.example.model.RenewalType
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.generateOpaqueId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class SubscriptionLedgerOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val opsDao: OperationsDao,
) {
  private val mutationMutex = Mutex()

  suspend fun enrollStudentInAdditionalCourse(
    centerId: String,
    studentId: String,
    courseId: String,
    groupId: String,
    durationMonths: Int,
    customPrice: Int,
    paidNow: Int,
    paymentMethod: PaymentMethod,
    startDateIso: String,
    notes: String,
    performedBy: String,
    referenceDateIso: String,
  ): Result<Subscription> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val student =
            coreDao.getStudent(centerId, studentId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND)
          val course =
            coreDao.getCourse(centerId, courseId)?.toDomain()
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.GROUP_NOT_IN_COURSE)
          val group =
            coreDao.getTrainingGroup(centerId, groupId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.GROUP_NOT_IN_COURSE)

          if (
            course.centerId != centerId ||
              group.centerId != centerId ||
              group.courseId != course.courseId
          ) {
            throw SubscriptionOperationException(SubscriptionErrorCode.GROUP_NOT_IN_COURSE)
          }

          val existingSubForCourse =
            opsDao.getAllSubscriptionsForCenter(centerId).any {
              it.studentId == studentId && it.courseId == courseId
            }
          val existingEnrollment =
            opsDao.getEnrollmentForStudentAndCourse(centerId, studentId, courseId)
          if (existingSubForCourse || existingEnrollment != null) {
            throw SubscriptionOperationException(SubscriptionErrorCode.DUPLICATE_COURSE_ENROLLMENT)
          }

          if (durationMonths < 1 || customPrice <= 0 || paidNow < 0) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
          }
          if (paidNow > customPrice) {
            throw SubscriptionOperationException(SubscriptionErrorCode.AMOUNT_EXCEEDS_REMAINING)
          }

          val endDateIso =
            RegistrationDateCalculator.addMonthsToIso(startDateIso, durationMonths)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_DATE_RANGE)

          val now = System.currentTimeMillis()
          val enrollmentId = generateOpaqueId("enr")
          val subscriptionId = generateOpaqueId("sub")
          if (opsDao.existsSubscriptionForEnrollment(centerId, enrollmentId)) {
            throw SubscriptionOperationException(
              SubscriptionErrorCode.ENROLLMENT_ALREADY_HAS_SUBSCRIPTION,
            )
          }

          val daysRemaining =
            RegistrationDateCalculator.calculateDaysBetween(referenceDateIso, endDateIso)
          val initialStatus = statusFromDays(daysRemaining)
          val startEpoch = RegistrationDateCalculator.isoToEpochMs(startDateIso)
          val endEpoch = RegistrationDateCalculator.isoToEpochMs(endDateIso)
          val nameSnapshot = BilingualText(student.nameAr, student.nameTr)

          val enrollmentEntity =
            EnrollmentEntity(
              enrollmentId = enrollmentId,
              centerId = centerId,
              studentId = studentId,
              courseId = course.courseId,
              groupId = group.groupId,
              status = EnrollmentStatus.ACTIVE,
              enrolledAtEpochMs = now,
            )

          val subscriptionEntity =
            SubscriptionEntity(
              subscriptionId = subscriptionId,
              centerId = centerId,
              studentId = studentId,
              courseId = course.courseId,
              enrollmentId = enrollmentId,
              planTitleAr = "اشتراك $durationMonths شهر - ${course.title.ar}",
              planTitleTr = "$durationMonths Aylık Üyelik - ${course.title.tr}",
              durationMonths = durationMonths,
              amount = customPrice,
              paidAmount = paidNow,
              remainingAmount = customPrice - paidNow,
              currencySymbol = coreDao.getAcademy(centerId)?.currencySymbol ?: "₺",
              paymentMethod = paymentMethod,
              notes = notes.trim(),
              startDateIso = startDateIso.trim(),
              endDateIso = endDateIso,
              startDateEpochMs = startEpoch,
              endDateEpochMs = endEpoch,
              daysRemaining = daysRemaining,
              status = initialStatus,
              studentNameSnapshotAr = nameSnapshot.ar,
              studentNameSnapshotTr = nameSnapshot.tr,
              legacyPaidOffset = 0,
              createdAtEpochMs = now,
            )

          opsDao.upsertEnrollment(enrollmentEntity)
          opsDao.upsertSubscription(subscriptionEntity)

          if (paidNow > 0) {
            val tx =
              FinancialTransactionEntity(
                transactionId = generateOpaqueId("fin"),
                centerId = centerId,
                studentId = studentId,
                subscriptionId = subscriptionId,
                courseId = course.courseId,
                enrollmentId = enrollmentId,
                titleAr = "دفعة تسجيل كورس - ${course.title.ar}",
                titleTr = "Kurs Kayıt Ödemesi - ${course.title.tr}",
                categoryAr = "اشتراكات الطلاب",
                categoryTr = "Üyelik Geliri",
                type = TransactionType.INCOME,
                status = TransactionStatus.RECEIVED,
                amount = paidNow,
                currencySymbol = subscriptionEntity.currencySymbol,
                paymentMethod = paymentMethod,
                notes = notes.trim(),
                dateLabelAr = startDateIso.trim(),
                dateLabelTr = startDateIso.trim(),
                receivedDateIso = startDateIso.trim(),
                occurredAtEpochMs = startEpoch,
                receivedAtEpochMs = startEpoch,
                studentNameSnapshotAr = nameSnapshot.ar,
                studentNameSnapshotTr = nameSnapshot.tr,
              )
            opsDao.upsertTransaction(tx)
          }

          recalculateSubscriptionBalancesLocked(centerId, subscriptionEntity).toDomain()
        }
      }
    }

  suspend fun renewSubscriptionComplete(
    centerId: String,
    subscriptionId: String,
    renewalType: RenewalType,
    durationMonths: Int,
    customAmount: Int,
    startDateIso: String,
    paymentMethod: PaymentMethod?,
    reasonOrNotes: String,
    performedBy: String,
    referenceDateIso: String,
    paidNowAmount: Int? = null,
    allowOverpayment: Boolean = false,
  ): Result<Subscription> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val sub =
            opsDao.getSubscriptionById(centerId, subscriptionId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND)
          if (sub.centerId != centerId) {
            throw SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED)
          }
          if (durationMonths < 1) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
          }
          val trimmedStart = startDateIso.trim()
          val newEndDateIso =
            RegistrationDateCalculator.addMonthsToIso(trimmedStart, durationMonths)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_DATE_RANGE)

          val trimmedReason = reasonOrNotes.trim()
          val effectiveBilled: Int
          val effectiveCollected: Int
          val effectiveRemainingNew: Int
          when (renewalType) {
            RenewalType.PAID -> {
              if (customAmount <= 0) {
                throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
              }
              effectiveBilled = customAmount
              effectiveCollected = customAmount
              effectiveRemainingNew = 0
            }
            RenewalType.PARTIAL -> {
              val paidInput = paidNowAmount ?: 0
              if (customAmount <= 0 || paidInput < 0) {
                throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
              }
              if (paidInput > customAmount && !allowOverpayment) {
                throw SubscriptionOperationException(SubscriptionErrorCode.AMOUNT_EXCEEDS_REMAINING)
              }
              effectiveBilled = customAmount
              effectiveCollected = paidInput
              effectiveRemainingNew = (customAmount - paidInput).coerceAtLeast(0)
            }
            RenewalType.ON_ACCOUNT -> {
              if (customAmount <= 0) {
                throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
              }
              effectiveBilled = customAmount
              effectiveCollected = 0
              effectiveRemainingNew = customAmount
            }
            RenewalType.FREE -> {
              if (trimmedReason.isEmpty()) {
                throw SubscriptionOperationException(SubscriptionErrorCode.REASON_REQUIRED)
              }
              effectiveBilled = 0
              effectiveCollected = 0
              effectiveRemainingNew = 0
            }
          }

          val isOverpaid = renewalType == RenewalType.PARTIAL && effectiveCollected > effectiveBilled
          val auditNote =
            if (isOverpaid) {
              val excess = effectiveCollected - effectiveBilled
              val prefix = "[تأكيد إداري: دفع زائد $excess]"
              if (trimmedReason.isBlank()) prefix else "$trimmedReason — $prefix"
            } else {
              trimmedReason
            }

          val now = System.currentTimeMillis()
          val startEpoch = RegistrationDateCalculator.isoToEpochMs(trimmedStart)
          val endEpoch = RegistrationDateCalculator.isoToEpochMs(newEndDateIso)
          val daysRemaining =
            RegistrationDateCalculator.calculateDaysBetween(referenceDateIso, newEndDateIso)
          val newStatus = statusFromDays(daysRemaining)
          val resolvedMethod = paymentMethod ?: PaymentMethod.CASH

          val updatedSub =
            sub.copy(
              durationMonths = durationMonths,
              amount = sub.amount + effectiveBilled,
              paymentMethod = resolvedMethod,
              notes = auditNote.ifBlank { sub.notes },
              startDateIso = trimmedStart,
              endDateIso = newEndDateIso,
              startDateEpochMs = startEpoch,
              endDateEpochMs = endEpoch,
              daysRemaining = daysRemaining,
              status = newStatus,
              freezeStartDateIso = null,
              freezeEndDateIso = null,
              freezeReason = "",
              suspendedAtIso = null,
              suspendReason = "",
            )
          opsDao.upsertSubscription(updatedSub)

          val course = coreDao.getCourse(centerId, sub.courseId)?.toDomain()
          val courseAr = course?.title?.ar ?: ""
          val courseTr = course?.title?.tr ?: ""
          val currency = sub.currencySymbol.ifBlank { "₺" }

          when (renewalType) {
            RenewalType.PAID -> {
              opsDao.upsertTransaction(
                FinancialTransactionEntity(
                  transactionId = generateOpaqueId("fin"),
                  centerId = centerId,
                  studentId = sub.studentId,
                  subscriptionId = sub.subscriptionId,
                  courseId = sub.courseId,
                  enrollmentId = sub.enrollmentId,
                  titleAr = "تجديد اشتراك${if (courseAr.isNotBlank()) " - $courseAr" else ""}",
                  titleTr = "Üyelik Yenileme${if (courseTr.isNotBlank()) " - $courseTr" else ""}",
                  categoryAr = LedgerCategoryKeys.SUBSCRIPTION_INCOME_AR,
                  categoryTr = LedgerCategoryKeys.SUBSCRIPTION_INCOME_TR,
                  type = TransactionType.INCOME,
                  status = TransactionStatus.RECEIVED,
                  amount = effectiveBilled,
                  currencySymbol = currency,
                  paymentMethod = resolvedMethod,
                  notes = auditNote,
                  dateLabelAr = trimmedStart,
                  dateLabelTr = trimmedStart,
                  receivedDateIso = trimmedStart,
                  occurredAtEpochMs = startEpoch,
                  receivedAtEpochMs = startEpoch,
                  studentNameSnapshotAr = sub.studentNameSnapshotAr,
                  studentNameSnapshotTr = sub.studentNameSnapshotTr,
                ),
              )
            }
            RenewalType.PARTIAL -> {
              if (effectiveRemainingNew > 0) {
                opsDao.upsertTransaction(
                  FinancialTransactionEntity(
                    transactionId = generateOpaqueId("fin"),
                    centerId = centerId,
                    studentId = sub.studentId,
                    subscriptionId = sub.subscriptionId,
                    courseId = sub.courseId,
                    enrollmentId = sub.enrollmentId,
                    titleAr = "متبقي تجديد جزئي${if (courseAr.isNotBlank()) " - $courseAr" else ""}",
                    titleTr = "Kısmi Yenileme Kalanı${if (courseTr.isNotBlank()) " - $courseTr" else ""}",
                    categoryAr = LedgerCategoryKeys.COURSE_DEBT_AR,
                    categoryTr = LedgerCategoryKeys.COURSE_DEBT_TR,
                    type = TransactionType.INCOME,
                    status = TransactionStatus.ON_ACCOUNT,
                    amount = effectiveRemainingNew,
                    currencySymbol = currency,
                    paymentMethod = null,
                    notes = auditNote,
                    dateLabelAr = trimmedStart,
                    dateLabelTr = trimmedStart,
                    receivedDateIso = "",
                    occurredAtEpochMs = now,
                    receivedAtEpochMs = null,
                    studentNameSnapshotAr = sub.studentNameSnapshotAr,
                    studentNameSnapshotTr = sub.studentNameSnapshotTr,
                  ),
                )
              }
              if (effectiveCollected > 0) {
                opsDao.upsertTransaction(
                  FinancialTransactionEntity(
                    transactionId = generateOpaqueId("fin"),
                    centerId = centerId,
                    studentId = sub.studentId,
                    subscriptionId = sub.subscriptionId,
                    courseId = sub.courseId,
                    enrollmentId = sub.enrollmentId,
                    titleAr = "دفعة جزئية - تجديد اشتراك${if (courseAr.isNotBlank()) " - $courseAr" else ""}",
                    titleTr = "Kısmi Ödeme - Yenileme${if (courseTr.isNotBlank()) " - $courseTr" else ""}",
                    categoryAr = LedgerCategoryKeys.SUBSCRIPTION_INCOME_AR,
                    categoryTr = LedgerCategoryKeys.SUBSCRIPTION_INCOME_TR,
                    type = TransactionType.INCOME,
                    status = TransactionStatus.RECEIVED,
                    amount = effectiveCollected,
                    currencySymbol = currency,
                    paymentMethod = resolvedMethod,
                    notes = auditNote,
                    dateLabelAr = trimmedStart,
                    dateLabelTr = trimmedStart,
                    receivedDateIso = trimmedStart,
                    occurredAtEpochMs = startEpoch,
                    receivedAtEpochMs = startEpoch,
                    studentNameSnapshotAr = sub.studentNameSnapshotAr,
                    studentNameSnapshotTr = sub.studentNameSnapshotTr,
                  ),
                )
              }
            }
            RenewalType.ON_ACCOUNT -> {
              opsDao.upsertTransaction(
                FinancialTransactionEntity(
                  transactionId = generateOpaqueId("fin"),
                  centerId = centerId,
                  studentId = sub.studentId,
                  subscriptionId = sub.subscriptionId,
                  courseId = sub.courseId,
                  enrollmentId = sub.enrollmentId,
                  titleAr = "مستحق تجديد على الحساب${if (courseAr.isNotBlank()) " - $courseAr" else ""}",
                  titleTr = "Açık Hesap Yenileme${if (courseTr.isNotBlank()) " - $courseTr" else ""}",
                  categoryAr = LedgerCategoryKeys.COURSE_DEBT_AR,
                  categoryTr = LedgerCategoryKeys.COURSE_DEBT_TR,
                  type = TransactionType.INCOME,
                  status = TransactionStatus.ON_ACCOUNT,
                  amount = effectiveBilled,
                  currencySymbol = currency,
                  paymentMethod = null,
                  notes = auditNote,
                  dateLabelAr = trimmedStart,
                  dateLabelTr = trimmedStart,
                  receivedDateIso = "",
                  occurredAtEpochMs = now,
                  receivedAtEpochMs = null,
                  studentNameSnapshotAr = sub.studentNameSnapshotAr,
                  studentNameSnapshotTr = sub.studentNameSnapshotTr,
                ),
              )
            }
            RenewalType.FREE -> Unit
          }

          opsDao.upsertRenewal(
            SubscriptionRenewalEntity(
              renewalId = generateOpaqueId("rnw"),
              centerId = centerId,
              subscriptionId = sub.subscriptionId,
              studentId = sub.studentId,
              courseId = sub.courseId,
              enrollmentId = sub.enrollmentId,
              renewalType = renewalType,
              durationMonths = durationMonths,
              amount = effectiveBilled,
              paidAmount = effectiveCollected,
              startDateIso = trimmedStart,
              endDateIso = newEndDateIso,
              paymentMethod = if (renewalType == RenewalType.FREE) null else resolvedMethod,
              reasonOrNotes = auditNote,
              performedBy = performedBy.ifBlank { "manager" },
              createdAtEpochMs = now,
            ),
          )

          recalculateSubscriptionBalancesLocked(
            centerId = centerId,
            sub = updatedSub,
            allowOverpaid = isOverpaid,
          ).toDomain()
        }
      }
    }

  /**
   * Records a standalone legacy debt or general/store item charge for a student without
   * modifying/deleting any historical record or mixing into existing course subscription balances.
   */
  suspend fun recordStudentDebtOrCharge(
    centerId: String,
    studentId: String,
    referenceType: ReceivableReferenceType,
    courseId: String?,
    description: String,
    totalAmount: Int,
    paidNowAmount: Int = 0,
    allowOverpayment: Boolean = false,
    paymentMethod: PaymentMethod? = null,
    dateIso: String,
    reasonOrNotes: String,
    isLegacyDebt: Boolean = false,
    performedBy: String,
  ): Result<FinancialTransaction> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val student =
            coreDao.getStudent(centerId, studentId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND)
          if (student.centerId != centerId) {
            throw SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED)
          }
          if (totalAmount <= 0 || paidNowAmount < 0) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
          }
          if (paidNowAmount > totalAmount && !allowOverpayment) {
            throw SubscriptionOperationException(SubscriptionErrorCode.AMOUNT_EXCEEDS_REMAINING)
          }
          val trimmedDate = dateIso.trim()
          if (RegistrationDateCalculator.parseIsoCalendar(trimmedDate) == null) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_DATE_RANGE)
          }
          val trimmedDesc = description.trim()
          val trimmedReason = reasonOrNotes.trim()
          val effectiveTitle =
            trimmedDesc.ifBlank {
              if (isLegacyDebt) trimmedReason else ""
            }
          if (effectiveTitle.isBlank()) {
            throw SubscriptionOperationException(SubscriptionErrorCode.REASON_REQUIRED)
          }

          val resolvedCourseId: String?
          val resolvedEnrollmentId: String?
          val courseSuffixAr: String
          val courseSuffixTr: String
          if (referenceType == ReceivableReferenceType.COURSE) {
            val cid = courseId?.trim().orEmpty()
            if (cid.isBlank()) {
              throw SubscriptionOperationException(SubscriptionErrorCode.GROUP_NOT_IN_COURSE)
            }
            val courseEntity =
              coreDao.getCourse(centerId, cid)
                ?: throw SubscriptionOperationException(SubscriptionErrorCode.GROUP_NOT_IN_COURSE)
            if (courseEntity.centerId != centerId) {
              throw SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED)
            }
            val enrollment = opsDao.getEnrollmentForStudentAndCourse(centerId, studentId, cid)
            val hasSub =
              opsDao.getAllSubscriptionsForCenter(centerId).any {
                it.studentId == studentId && it.courseId == cid
              }
            if (enrollment == null && !hasSub) {
              throw SubscriptionOperationException(SubscriptionErrorCode.GROUP_NOT_IN_COURSE)
            }
            resolvedCourseId = cid
            resolvedEnrollmentId = enrollment?.enrollmentId
            courseSuffixAr = " - ${courseEntity.titleAr}"
            courseSuffixTr = " - ${courseEntity.titleTr}"
          } else {
            resolvedCourseId = null
            resolvedEnrollmentId = null
            courseSuffixAr = ""
            courseSuffixTr = ""
          }

          val now = System.currentTimeMillis()
          val dateEpoch = RegistrationDateCalculator.isoToEpochMs(trimmedDate)
          val currency = coreDao.getAcademy(centerId)?.currencySymbol?.ifBlank { "₺" } ?: "₺"
          val actor = performedBy.ifBlank { "manager" }
          val resolvedMethod = paymentMethod ?: PaymentMethod.CASH
          val isOverpaid = paidNowAmount > totalAmount
          val auditNote =
            if (isOverpaid) {
              val excess = paidNowAmount - totalAmount
              val prefix = "[تأكيد إداري: دفع زائد $excess]"
              if (trimmedReason.isBlank()) prefix else "$trimmedReason — $prefix"
            } else {
              trimmedReason
            }

          val debtCategoryAr =
            when {
              isLegacyDebt -> LedgerCategoryKeys.LEGACY_DEBT_AR
              resolvedCourseId == null -> LedgerCategoryKeys.GENERAL_DEBT_AR
              else -> LedgerCategoryKeys.COURSE_DEBT_AR
            }
          val debtCategoryTr =
            when {
              isLegacyDebt -> LedgerCategoryKeys.LEGACY_DEBT_TR
              resolvedCourseId == null -> LedgerCategoryKeys.GENERAL_DEBT_TR
              else -> LedgerCategoryKeys.COURSE_DEBT_TR
            }
          val incomeCategoryAr =
            if (resolvedCourseId == null) LedgerCategoryKeys.GENERAL_INCOME_AR
            else LedgerCategoryKeys.SUBSCRIPTION_INCOME_AR
          val incomeCategoryTr =
            if (resolvedCourseId == null) LedgerCategoryKeys.GENERAL_INCOME_TR
            else LedgerCategoryKeys.SUBSCRIPTION_INCOME_TR

          val titleAr =
            if (isLegacyDebt) "مديونية قديمة: $effectiveTitle$courseSuffixAr"
            else "$effectiveTitle$courseSuffixAr"
          val titleTr =
            if (isLegacyDebt) "Eski Borç: $effectiveTitle$courseSuffixTr"
            else "$effectiveTitle$courseSuffixTr"

          // If paid in full immediately (or overpaid with explicit admin confirmation), record only RECEIVED INCOME.
          if (paidNowAmount >= totalAmount) {
            val paidTx =
              FinancialTransactionEntity(
                transactionId = generateOpaqueId("fin"),
                centerId = centerId,
                studentId = studentId,
                subscriptionId = null,
                courseId = resolvedCourseId,
                enrollmentId = resolvedEnrollmentId,
                titleAr = titleAr,
                titleTr = titleTr,
                categoryAr = incomeCategoryAr,
                categoryTr = incomeCategoryTr,
                type = TransactionType.INCOME,
                status = TransactionStatus.RECEIVED,
                amount = paidNowAmount,
                currencySymbol = currency,
                paymentMethod = resolvedMethod,
                notes = auditNote,
                dateLabelAr = trimmedDate,
                dateLabelTr = trimmedDate,
                receivedDateIso = trimmedDate,
                occurredAtEpochMs = dateEpoch,
                receivedAtEpochMs = dateEpoch,
                studentNameSnapshotAr = student.nameAr,
                studentNameSnapshotTr = student.nameTr,
                updatedBy = actor,
              )
            opsDao.upsertTransaction(paidTx)
            return@withTransaction paidTx.toDomain()
          }

          // Otherwise record the full ON_ACCOUNT receivable (never mixed into course subscription rows),
          // and if paidNowAmount > 0 record a separate linked RECEIVED payment against it.
          val debtTx =
            FinancialTransactionEntity(
              transactionId = generateOpaqueId("fin"),
              centerId = centerId,
              studentId = studentId,
              subscriptionId = null,
              courseId = resolvedCourseId,
              enrollmentId = resolvedEnrollmentId,
              titleAr = titleAr,
              titleTr = titleTr,
              categoryAr = debtCategoryAr,
              categoryTr = debtCategoryTr,
              type = TransactionType.INCOME,
              status = TransactionStatus.ON_ACCOUNT,
              amount = totalAmount,
              currencySymbol = currency,
              paymentMethod = null,
              notes = auditNote,
              dateLabelAr = trimmedDate,
              dateLabelTr = trimmedDate,
              receivedDateIso = "",
              occurredAtEpochMs = if (isLegacyDebt) dateEpoch else now,
              receivedAtEpochMs = null,
              studentNameSnapshotAr = student.nameAr,
              studentNameSnapshotTr = student.nameTr,
              updatedBy = actor,
            )
          opsDao.upsertTransaction(debtTx)

          if (paidNowAmount > 0) {
            opsDao.upsertTransaction(
              FinancialTransactionEntity(
                transactionId = generateOpaqueId("fin"),
                centerId = centerId,
                studentId = studentId,
                subscriptionId = null,
                courseId = resolvedCourseId,
                enrollmentId = resolvedEnrollmentId,
                titleAr = "دفعة أولى - $titleAr",
                titleTr = "Ön Ödeme - $titleTr",
                categoryAr = incomeCategoryAr,
                categoryTr = incomeCategoryTr,
                type = TransactionType.INCOME,
                status = TransactionStatus.RECEIVED,
                amount = paidNowAmount,
                currencySymbol = currency,
                paymentMethod = resolvedMethod,
                notes = auditNote,
                dateLabelAr = trimmedDate,
                dateLabelTr = trimmedDate,
                receivedDateIso = trimmedDate,
                occurredAtEpochMs = dateEpoch,
                receivedAtEpochMs = dateEpoch,
                studentNameSnapshotAr = student.nameAr,
                studentNameSnapshotTr = student.nameTr,
                sourceTransactionId = debtTx.transactionId,
                updatedBy = actor,
              ),
            )
          }

          debtTx.toDomain()
        }
      }
    }

  suspend fun collectStandaloneDebtPayment(
    centerId: String,
    sourceTransactionId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    receiptDateIso: String,
    notes: String,
    performedBy: String,
  ): Result<FinancialTransaction> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val src =
            opsDao.getTransactionById(centerId, sourceTransactionId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.TRANSACTION_NOT_FOUND)
          if (src.centerId != centerId) {
            throw SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED)
          }
          if (
            !src.subscriptionId.isNullOrBlank() ||
              src.type != TransactionType.INCOME ||
              src.status != TransactionStatus.ON_ACCOUNT
          ) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_STATE_TRANSITION)
          }
          if (amount <= 0) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
          }
          val trimmedDate = receiptDateIso.trim()
          if (RegistrationDateCalculator.parseIsoCalendar(trimmedDate) == null) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_DATE_RANGE)
          }

          val alreadyCollected =
            opsDao
              .getAllTransactionsForCenter(centerId)
              .filter {
                it.sourceTransactionId == src.transactionId &&
                  it.type == TransactionType.INCOME &&
                  it.status == TransactionStatus.RECEIVED
              }
              .sumOf { it.amount }
          val remaining = (src.amount - alreadyCollected).coerceAtLeast(0)
          if (amount > remaining) {
            throw SubscriptionOperationException(SubscriptionErrorCode.AMOUNT_EXCEEDS_REMAINING)
          }

          val receiptEpoch = RegistrationDateCalculator.isoToEpochMs(trimmedDate)
          val incomeCategoryAr =
            if (src.courseId.isNullOrBlank()) LedgerCategoryKeys.GENERAL_INCOME_AR
            else LedgerCategoryKeys.SUBSCRIPTION_INCOME_AR
          val incomeCategoryTr =
            if (src.courseId.isNullOrBlank()) LedgerCategoryKeys.GENERAL_INCOME_TR
            else LedgerCategoryKeys.SUBSCRIPTION_INCOME_TR

          val receiptTx =
            FinancialTransactionEntity(
              transactionId = generateOpaqueId("fin"),
              centerId = centerId,
              studentId = src.studentId,
              subscriptionId = null,
              courseId = src.courseId,
              enrollmentId = src.enrollmentId,
              titleAr = "تحصيل ذمة - ${src.titleAr}",
              titleTr = "Alacak Tahsilatı - ${src.titleTr}",
              categoryAr = incomeCategoryAr,
              categoryTr = incomeCategoryTr,
              type = TransactionType.INCOME,
              status = TransactionStatus.RECEIVED,
              amount = amount,
              currencySymbol = src.currencySymbol.ifBlank { "₺" },
              paymentMethod = paymentMethod,
              notes = notes.trim(),
              dateLabelAr = trimmedDate,
              dateLabelTr = trimmedDate,
              receivedDateIso = trimmedDate,
              occurredAtEpochMs = receiptEpoch,
              receivedAtEpochMs = receiptEpoch,
              studentNameSnapshotAr = src.studentNameSnapshotAr,
              studentNameSnapshotTr = src.studentNameSnapshotTr,
              sourceTransactionId = src.transactionId,
              updatedBy = performedBy.ifBlank { "manager" },
            )
          opsDao.upsertTransaction(receiptTx)
          receiptTx.toDomain()
        }
      }
    }

  suspend fun collectSubscriptionPayment(
    centerId: String,
    subscriptionId: String,
    amount: Int,
    paymentMethod: PaymentMethod,
    receiptDateIso: String,
    notes: String,
    sourceTransactionId: String?,
    performedBy: String,
  ): Result<FinancialTransaction> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val initialSub =
            opsDao.getSubscriptionById(centerId, subscriptionId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND)
          if (initialSub.centerId != centerId) {
            throw SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED)
          }
          val verifiedSub = recalculateSubscriptionBalancesLocked(centerId, initialSub)
          if (amount <= 0) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
          }
          if (amount > verifiedSub.remainingAmount) {
            throw SubscriptionOperationException(SubscriptionErrorCode.AMOUNT_EXCEEDS_REMAINING)
          }
          val trimmedReceiptDate = receiptDateIso.trim()
          if (RegistrationDateCalculator.parseIsoCalendar(trimmedReceiptDate) == null) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_DATE_RANGE)
          }

          if (!sourceTransactionId.isNullOrBlank()) {
            val src =
              opsDao.getTransactionById(centerId, sourceTransactionId)
                ?: throw SubscriptionOperationException(SubscriptionErrorCode.TRANSACTION_NOT_FOUND)
            if (src.centerId != centerId || src.subscriptionId != subscriptionId) {
              throw SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED)
            }
          }

          val course = coreDao.getCourse(centerId, verifiedSub.courseId)?.toDomain()
          val courseSuffixAr = course?.title?.ar?.let { " - $it" }.orEmpty()
          val courseSuffixTr = course?.title?.tr?.let { " - $it" }.orEmpty()
          val receiptEpoch = RegistrationDateCalculator.isoToEpochMs(trimmedReceiptDate)

          val tx =
            FinancialTransactionEntity(
              transactionId = generateOpaqueId("fin"),
              centerId = centerId,
              studentId = verifiedSub.studentId,
              subscriptionId = verifiedSub.subscriptionId,
              courseId = verifiedSub.courseId,
              enrollmentId = verifiedSub.enrollmentId,
              titleAr = "تحصيل دفعة$courseSuffixAr",
              titleTr = "Ödeme Tahsilatı$courseSuffixTr",
              categoryAr = "اشتراكات الطلاب",
              categoryTr = "Üyelik Geliri",
              type = TransactionType.INCOME,
              status = TransactionStatus.RECEIVED,
              amount = amount,
              currencySymbol = verifiedSub.currencySymbol.ifBlank { "₺" },
              paymentMethod = paymentMethod,
              notes = notes.trim(),
              dateLabelAr = trimmedReceiptDate,
              dateLabelTr = trimmedReceiptDate,
              receivedDateIso = trimmedReceiptDate,
              occurredAtEpochMs = receiptEpoch,
              receivedAtEpochMs = receiptEpoch,
              studentNameSnapshotAr = verifiedSub.studentNameSnapshotAr,
              studentNameSnapshotTr = verifiedSub.studentNameSnapshotTr,
              sourceTransactionId = sourceTransactionId,
              updatedBy = performedBy.ifBlank { "manager" },
            )
          opsDao.upsertTransaction(tx)
          recalculateSubscriptionBalancesLocked(centerId, verifiedSub)
          tx.toDomain()
        }
      }
    }

  suspend fun editFinancialTransaction(
    centerId: String,
    transactionId: String,
    newAmount: Int,
    newDateIso: String,
    newMethod: PaymentMethod?,
    newNotes: String,
    reason: String,
    performedBy: String,
  ): Result<FinancialTransaction> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val tx =
            opsDao.getTransactionById(centerId, transactionId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.TRANSACTION_NOT_FOUND)
          if (tx.centerId != centerId) {
            throw SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED)
          }
          if (tx.status == TransactionStatus.VOIDED) {
            throw SubscriptionOperationException(SubscriptionErrorCode.CANNOT_EDIT_VOIDED)
          }
          if (newAmount <= 0) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_AMOUNT)
          }
          val trimmedDate = newDateIso.trim()
          if (RegistrationDateCalculator.parseIsoCalendar(trimmedDate) == null) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_DATE_RANGE)
          }
          val trimmedReason = reason.trim()
          if (trimmedReason.isEmpty()) {
            throw SubscriptionOperationException(SubscriptionErrorCode.REASON_REQUIRED)
          }

          val subId = tx.subscriptionId
          val sub =
            if (!subId.isNullOrBlank()) {
              opsDao.getSubscriptionById(centerId, subId)
                ?: throw SubscriptionOperationException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND)
            } else {
              null
            }

          if (
            sub != null &&
              tx.type == TransactionType.INCOME &&
              tx.status == TransactionStatus.RECEIVED
          ) {
            val otherReceivedSum =
              opsDao
                .getTransactionsForSubscription(centerId, sub.subscriptionId)
                .filter {
                  it.transactionId != tx.transactionId &&
                    it.type == TransactionType.INCOME &&
                    it.status == TransactionStatus.RECEIVED
                }
                .sumOf { it.amount }
            val simulatedPaid = sub.legacyPaidOffset + otherReceivedSum + newAmount
            if (simulatedPaid < 0 || simulatedPaid > sub.amount) {
              throw SubscriptionOperationException(
                SubscriptionErrorCode.NEGATIVE_OR_OVERCOLLECTED_BALANCE,
              )
            }
          }

          val now = System.currentTimeMillis()
          val newEpoch = RegistrationDateCalculator.isoToEpochMs(trimmedDate)
          val oldDateIso =
            tx.receivedDateIso.ifBlank { RegistrationDateCalculator.epochMsToIso(tx.occurredAtEpochMs) }

          opsDao.upsertAuditLog(
            TransactionAuditLogEntity(
              auditId = generateOpaqueId("aud"),
              centerId = centerId,
              transactionId = tx.transactionId,
              subscriptionId = tx.subscriptionId,
              actionType = "EDIT",
              oldAmount = tx.amount,
              newAmount = newAmount,
              oldDateIso = oldDateIso,
              newDateIso = trimmedDate,
              oldMethod = tx.paymentMethod,
              newMethod = newMethod,
              oldStatus = tx.status,
              newStatus = tx.status,
              reason = trimmedReason,
              performedBy = performedBy.ifBlank { "manager" },
              createdAtEpochMs = now,
            ),
          )

          val updatedTx =
            tx.copy(
              amount = newAmount,
              paymentMethod = newMethod,
              notes = newNotes.trim(),
              dateLabelAr = trimmedDate,
              dateLabelTr = trimmedDate,
              receivedDateIso =
                if (tx.status == TransactionStatus.RECEIVED) trimmedDate else tx.receivedDateIso,
              occurredAtEpochMs = newEpoch,
              receivedAtEpochMs =
                if (tx.status == TransactionStatus.RECEIVED) newEpoch else null,
              updatedAtEpochMs = now,
              updatedBy = performedBy.ifBlank { "manager" },
            )
          opsDao.upsertTransaction(updatedTx)

          if (sub != null) {
            recalculateSubscriptionBalancesLocked(centerId, sub)
          }
          updatedTx.toDomain()
        }
      }
    }

  suspend fun voidFinancialTransaction(
    centerId: String,
    transactionId: String,
    reason: String,
    performedBy: String,
  ): Result<FinancialTransaction> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val tx =
            opsDao.getTransactionById(centerId, transactionId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.TRANSACTION_NOT_FOUND)
          if (tx.centerId != centerId) {
            throw SubscriptionOperationException(SubscriptionErrorCode.CROSS_CENTER_DENIED)
          }
          if (tx.status == TransactionStatus.VOIDED) {
            throw SubscriptionOperationException(SubscriptionErrorCode.ALREADY_VOIDED)
          }
          val trimmedReason = reason.trim()
          if (trimmedReason.isEmpty()) {
            throw SubscriptionOperationException(SubscriptionErrorCode.REASON_REQUIRED)
          }

          val now = System.currentTimeMillis()
          val actor = performedBy.ifBlank { "manager" }
          val oldDateIso =
            tx.receivedDateIso.ifBlank { RegistrationDateCalculator.epochMsToIso(tx.occurredAtEpochMs) }

          val voidedTx =
            tx.copy(
              status = TransactionStatus.VOIDED,
              voidReason = trimmedReason,
              voidedAtEpochMs = now,
              voidedBy = actor,
              updatedAtEpochMs = now,
              updatedBy = actor,
            )
          opsDao.upsertTransaction(voidedTx)

          opsDao.upsertAuditLog(
            TransactionAuditLogEntity(
              auditId = generateOpaqueId("aud"),
              centerId = centerId,
              transactionId = tx.transactionId,
              subscriptionId = tx.subscriptionId,
              actionType = "VOID",
              oldAmount = tx.amount,
              newAmount = tx.amount,
              oldDateIso = oldDateIso,
              newDateIso = oldDateIso,
              oldMethod = tx.paymentMethod,
              newMethod = tx.paymentMethod,
              oldStatus = tx.status,
              newStatus = TransactionStatus.VOIDED,
              reason = trimmedReason,
              performedBy = actor,
              createdAtEpochMs = now,
            ),
          )

          if (!tx.subscriptionId.isNullOrBlank()) {
            opsDao.getSubscriptionById(centerId, tx.subscriptionId)?.let { sub ->
              recalculateSubscriptionBalancesLocked(centerId, sub)
            }
          }
          voidedTx.toDomain()
        }
      }
    }

  suspend fun freezeSubscription(
    centerId: String,
    subscriptionId: String,
    startDateIso: String,
    endDateIso: String,
    reason: String,
    performedBy: String,
  ): Result<Subscription> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val sub =
            opsDao.getSubscriptionById(centerId, subscriptionId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND)
          if (sub.status == SubscriptionStatus.SUSPENDED) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_STATE_TRANSITION)
          }
          val trimmedStart = startDateIso.trim()
          val trimmedEnd = endDateIso.trim()
          val trimmedReason = reason.trim()
          if (trimmedReason.isEmpty()) {
            throw SubscriptionOperationException(SubscriptionErrorCode.REASON_REQUIRED)
          }
          if (
            RegistrationDateCalculator.parseIsoCalendar(trimmedStart) == null ||
              RegistrationDateCalculator.parseIsoCalendar(trimmedEnd) == null ||
              RegistrationDateCalculator.calculateDaysBetweenSigned(trimmedStart, trimmedEnd) < 0
          ) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_DATE_RANGE)
          }

          val updated =
            sub.copy(
              status = SubscriptionStatus.FROZEN,
              freezeStartDateIso = trimmedStart,
              freezeEndDateIso = trimmedEnd,
              freezeReason = trimmedReason,
              notes =
                if (sub.notes.isBlank()) "${performedBy.ifBlank { "manager" }}: $trimmedReason"
                else sub.notes,
            )
          opsDao.upsertSubscription(updated)
          updated.toDomain()
        }
      }
    }

  suspend fun reactivateSubscription(
    centerId: String,
    subscriptionId: String,
    referenceDateIso: String,
    performedBy: String,
  ): Result<Subscription> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val sub =
            opsDao.getSubscriptionById(centerId, subscriptionId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND)
          if (
            sub.status != SubscriptionStatus.FROZEN &&
              sub.status != SubscriptionStatus.SUSPENDED
          ) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_STATE_TRANSITION)
          }
          val trimmedRef = referenceDateIso.trim()
          if (RegistrationDateCalculator.parseIsoCalendar(trimmedRef) == null) {
            throw SubscriptionOperationException(SubscriptionErrorCode.INVALID_DATE_RANGE)
          }

          var resolvedEndIso = sub.endDateIso
          var resolvedEndEpoch = sub.endDateEpochMs
          if (sub.status == SubscriptionStatus.FROZEN && !sub.freezeStartDateIso.isNullOrBlank()) {
            val plannedDays =
              if (!sub.freezeEndDateIso.isNullOrBlank()) {
                RegistrationDateCalculator.calculateDaysBetweenSigned(
                  sub.freezeStartDateIso,
                  sub.freezeEndDateIso,
                ).coerceAtLeast(0)
              } else {
                Int.MAX_VALUE
              }
            val elapsedFreezeDays =
              RegistrationDateCalculator.calculateDaysBetweenSigned(
                sub.freezeStartDateIso,
                trimmedRef,
              ).coerceIn(0, plannedDays)

            if (elapsedFreezeDays > 0) {
              if (resolvedEndIso.isNotBlank()) {
                resolvedEndIso =
                  RegistrationDateCalculator.addDaysToIso(resolvedEndIso, elapsedFreezeDays)
                    ?: resolvedEndIso
                resolvedEndEpoch = RegistrationDateCalculator.isoToEpochMs(resolvedEndIso)
              } else {
                resolvedEndEpoch += elapsedFreezeDays * 86_400_000L
              }
            }
          }

          val newDays =
            if (resolvedEndIso.isNotBlank()) {
              RegistrationDateCalculator.calculateDaysBetween(trimmedRef, resolvedEndIso)
            } else {
              sub.daysRemaining.coerceAtLeast(0)
            }

          val updated =
            sub.copy(
              endDateIso = resolvedEndIso,
              endDateEpochMs = resolvedEndEpoch,
              daysRemaining = newDays,
              status = statusFromDays(newDays),
              freezeStartDateIso = null,
              freezeEndDateIso = null,
              freezeReason = "",
              suspendedAtIso = null,
              suspendReason = "",
            )
          opsDao.upsertSubscription(updated)
          updated.toDomain()
        }
      }
    }

  suspend fun suspendSubscription(
    centerId: String,
    subscriptionId: String,
    reason: String,
    performedBy: String,
    referenceDateIso: String,
  ): Result<Subscription> =
    mutationMutex.withLock {
      runCatching {
        database.withTransaction {
          val sub =
            opsDao.getSubscriptionById(centerId, subscriptionId)
              ?: throw SubscriptionOperationException(SubscriptionErrorCode.SUBSCRIPTION_NOT_FOUND)
          val trimmedReason = reason.trim()
          if (trimmedReason.isEmpty()) {
            throw SubscriptionOperationException(SubscriptionErrorCode.REASON_REQUIRED)
          }
          val updated =
            sub.copy(
              status = SubscriptionStatus.SUSPENDED,
              suspendedAtIso = referenceDateIso.trim(),
              suspendReason = trimmedReason,
              freezeStartDateIso = null,
              freezeEndDateIso = null,
              freezeReason = "",
            )
          opsDao.upsertSubscription(updated)
          updated.toDomain()
        }
      }
    }

  internal suspend fun recalculateSubscriptionBalancesLocked(
    centerId: String,
    sub: SubscriptionEntity,
    allowOverpaid: Boolean = false,
  ): SubscriptionEntity {
    val txPaidSum =
      opsDao
        .getTransactionsForSubscription(centerId, sub.subscriptionId)
        .filter { it.type == TransactionType.INCOME && it.status == TransactionStatus.RECEIVED }
        .sumOf { it.amount }
    val newPaid = sub.legacyPaidOffset + txPaidSum
    if (newPaid < 0 || (!allowOverpaid && newPaid > sub.amount)) {
      throw SubscriptionOperationException(SubscriptionErrorCode.NEGATIVE_OR_OVERCOLLECTED_BALANCE)
    }
    val newRemaining = (sub.amount - newPaid).coerceAtLeast(0)
    val updated = sub.copy(paidAmount = newPaid, remainingAmount = newRemaining)
    opsDao.upsertSubscription(updated)
    return updated
  }

  private fun statusFromDays(daysRemaining: Int): SubscriptionStatus =
    when {
      daysRemaining <= 0 -> SubscriptionStatus.EXPIRED
      daysRemaining <= 5 -> SubscriptionStatus.EXPIRING_SOON
      else -> SubscriptionStatus.ACTIVE
    }
}
