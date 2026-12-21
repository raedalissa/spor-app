package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.CatalogAndScheduleDao
import com.example.data.local.CoachAccrualEntity
import com.example.data.local.CoachDao
import com.example.data.local.CoachFinanceDao
import com.example.data.local.CoachFinancialAdjustmentEntity
import com.example.data.local.CoachFinancialAgreementEntity
import com.example.data.local.CoachPayoutEntity
import com.example.data.local.CoachRewardOrGiftEntity
import com.example.data.local.CoreAcademyDao
import com.example.data.local.FinancialTransactionEntity
import com.example.data.local.OperationsDao
import com.example.data.local.toDomain
import com.example.domain.RegistrationDateCalculator
import com.example.domain.ScheduledSessionExecutionResolver
import com.example.model.ActualClassSessionStatus
import com.example.model.CoachAccrual
import com.example.model.CoachAccrualSourceType
import com.example.model.CoachAccrualStatus
import com.example.model.CoachAgreementEditMode
import com.example.model.CoachFinanceErrorCode
import com.example.model.CoachFinanceException
import com.example.model.CoachFinancialAgreement
import com.example.model.CoachPaymentType
import com.example.model.CoachPayout
import com.example.model.CoachRewardOrGift
import com.example.model.CoachRewardType
import com.example.model.PaymentMethod
import com.example.model.RewardDeliveryStatus
import com.example.model.TransactionStatus
import com.example.model.TransactionType
import com.example.model.generateOpaqueId
import java.time.LocalDate
import java.time.YearMonth

internal class CoachFinanceOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val opsDao: OperationsDao,
  private val coachDao: CoachDao,
  private val catDao: CatalogAndScheduleDao,
  private val cfDao: CoachFinanceDao,
) {
  suspend fun saveAgreement(
    centerId: String,
    existingAgreementId: String? = null,
    coachId: String,
    paymentType: CoachPaymentType,
    monthlyFixedAmount: Int,
    percentageBps: Int,
    perSessionAmount: Int,
    eligibleCourseIds: List<String> = emptyList(),
    startDateIso: String,
    endDateIso: String = "",
    notes: String = "",
    canManageFinance: Boolean = true,
    editMode: CoachAgreementEditMode = CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD,
    confirmRecalculate: Boolean = false,
    recalculatePeriodKey: String? = null,
  ): Result<CoachFinancialAgreement> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      if (monthlyFixedAmount < 0 || perSessionAmount < 0) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_AMOUNT)
      }
      if (percentageBps !in 0..10_000) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_PERCENTAGE)
      }
      val cleanStart = startDateIso.trim()
      val cleanEnd = endDateIso.trim()
      if (!RegistrationDateCalculator.isValidIsoDate(cleanStart)) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_DATE_RANGE)
      }
      if (cleanEnd.isNotEmpty() &&
        (!RegistrationDateCalculator.isValidIsoDate(cleanEnd) || cleanEnd < cleanStart)
      ) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_DATE_RANGE)
      }

      val now = System.currentTimeMillis()
      val cleanCourseIds = eligibleCourseIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
      database.withTransaction {
        val coach =
          coachDao.getCoachById(centerId, coachId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.COACH_NOT_FOUND)
        if (coach.centerId != centerId) {
          throw CoachFinanceException(CoachFinanceErrorCode.COACH_NOT_FOUND)
        }

        // Validate eligible course IDs belong strictly to the active centerId
        if (cleanCourseIds.isNotEmpty()) {
          val centerCourseIds = coreDao.getCourses(centerId).map { it.courseId }.toSet()
          if (cleanCourseIds.any { it !in centerCourseIds }) {
            throw CoachFinanceException(CoachFinanceErrorCode.AGREEMENT_NOT_FOUND)
          }
        }

        // Preserve historical accruals: retire previous active agreement(s) cleanly rather than deleting/overwriting locked terms
        val existingAgreements = cfDao.getAgreementsForCoach(centerId, coachId)
        val targetExisting =
          existingAgreementId?.takeIf { it.isNotBlank() }?.let { id ->
            existingAgreements.firstOrNull { it.agreementId == id && it.centerId == centerId && it.coachId == coachId }
              ?: throw CoachFinanceException(CoachFinanceErrorCode.AGREEMENT_NOT_FOUND)
          }

        if (targetExisting == null) {
          existingAgreements.filter { it.isActive }.forEach { prior ->
            val priorEnd = prior.endDateIso.ifBlank { cleanStart }
            cfDao.updateAgreement(
              prior.copy(
                isActive = false,
                endDateIso = priorEnd,
                updatedAtEpochMs = now,
              ),
            )
          }
          val created =
            CoachFinancialAgreementEntity(
              agreementId = generateOpaqueId("agr"),
              centerId = centerId,
              coachId = coachId,
              paymentType = paymentType,
              monthlyFixedAmount = monthlyFixedAmount,
              percentageBps = percentageBps,
              perSessionAmount = perSessionAmount,
              eligibleCourseIdsCsv = cleanCourseIds.joinToString(","),
              startDateIso = cleanStart,
              endDateIso = cleanEnd,
              notes = notes.trim(),
              isActive = true,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            )
          cfDao.insertAgreement(created)
          created.toDomain()
        } else if (editMode == CoachAgreementEditMode.KEEP_OLD_START_NEW_PERIOD) {
          // Mode 1 (safe default): preserve all prior accruals as unpaid payables, retire old agreement, start a new active one
          val linkedAccruals = cfDao.getAccrualsForAgreement(centerId, targetExisting.agreementId)
          linkedAccruals
            .filter { it.status == CoachAccrualStatus.DRAFT && it.sourceType != CoachAccrualSourceType.CASH_BONUS }
            .forEach { draft ->
              cfDao.updateAccrual(
                draft.copy(
                  status = CoachAccrualStatus.APPROVED,
                  notes = draft.notes.ifBlank { "ذمة محفوظة قبل تعديل الاتفاقية" },
                  updatedAtEpochMs = now,
                ),
              )
            }
          val priorEnd =
            if (cleanStart > targetExisting.startDateIso) dayBeforeIso(cleanStart) else cleanStart
          cfDao.updateAgreement(
            targetExisting.copy(
              isActive = false,
              endDateIso = priorEnd,
              updatedAtEpochMs = now,
            ),
          )
          val created =
            CoachFinancialAgreementEntity(
              agreementId = generateOpaqueId("agr"),
              centerId = centerId,
              coachId = coachId,
              paymentType = paymentType,
              monthlyFixedAmount = monthlyFixedAmount,
              percentageBps = percentageBps,
              perSessionAmount = perSessionAmount,
              eligibleCourseIdsCsv = cleanCourseIds.joinToString(","),
              startDateIso = cleanStart,
              endDateIso = cleanEnd,
              notes = notes.trim(),
              isActive = true,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            )
          cfDao.insertAgreement(created)
          created.toDomain()
        } else {
          // Mode 2: explicitly confirmed recalculation of prior unpaid non-bonus accruals under the new agreement terms
          if (!confirmRecalculate) {
            throw CoachFinanceException(CoachFinanceErrorCode.INVALID_TRANSITION)
          }
          val linkedAccruals = cfDao.getAccrualsForAgreement(centerId, targetExisting.agreementId)
          val updated =
            targetExisting.copy(
              paymentType = paymentType,
              monthlyFixedAmount = monthlyFixedAmount,
              percentageBps = percentageBps,
              perSessionAmount = perSessionAmount,
              eligibleCourseIdsCsv = cleanCourseIds.joinToString(","),
              startDateIso = cleanStart,
              endDateIso = cleanEnd,
              notes = notes.trim(),
              isActive = true,
              updatedAtEpochMs = now,
            )
          cfDao.updateAgreement(updated)

          val targetPeriodKeys =
            buildSet {
              if (!recalculatePeriodKey.isNullOrBlank()) {
                add(recalculatePeriodKey.trim())
              } else {
                linkedAccruals
                  .filter { it.sourceType != CoachAccrualSourceType.CASH_BONUS && it.paidAmount == 0 }
                  .forEach { add(it.periodKey) }
              }
            }

          // Delete ONLY unpaid non-bonus accruals for targeted periods; NEVER touch PAID/PARTIALLY_PAID or CASH_BONUS rewards
          linkedAccruals
            .filter { acc ->
              acc.sourceType != CoachAccrualSourceType.CASH_BONUS &&
                acc.paidAmount == 0 &&
                acc.periodKey in targetPeriodKeys
            }
            .forEach { acc ->
              cfDao.deleteAdjustmentsForAccrual(centerId, acc.accrualId)
              cfDao.deleteAccrualById(centerId, acc.accrualId)
            }

          for (pKey in targetPeriodKeys) {
            val ym = runCatching { YearMonth.parse(pKey) }.getOrNull() ?: continue
            calculatePeriodAccrualsInTx(
              centerId = centerId,
              periodKey = pKey,
              periodStartIso = ym.atDay(1).toString(),
              periodEndIso = ym.atEndOfMonth().toString(),
              coachIdFilter = coachId,
              now = now,
              forceAgreementId = updated.agreementId,
            )
          }
          updated.toDomain()
        }
      }
    }

  /**
   * Preserves the old coach's prior-period dues for [courseId] up to the day before [handoverDateIso]
   * as APPROVED unpaid payables so a mid-month course handover never deletes or overwrites prior dues.
   */
  suspend fun handleCourseCoachReassignmentInTx(
    centerId: String,
    courseId: String,
    previousCoachId: String,
    newCoachId: String?,
    handoverDateIso: String = RegistrationDateCalculator.todayIso(),
    now: Long = System.currentTimeMillis(),
  ) {
    val oldCoachId = previousCoachId.trim()
    if (oldCoachId.isEmpty() || oldCoachId == newCoachId?.trim()) return
    val cleanHandover = handoverDateIso.trim().ifBlank { RegistrationDateCalculator.todayIso() }
    val periodKey = cleanHandover.take(7)
    val periodStart = "$periodKey-01"
    val priorEnd = dayBeforeIso(cleanHandover)
    if (priorEnd < periodStart) return

    val preserved =
      calculatePeriodAccrualsInTx(
        centerId = centerId,
        periodKey = periodKey,
        periodStartIso = periodStart,
        periodEndIso = priorEnd,
        coachIdFilter = oldCoachId,
        now = now,
        onlyCourseId = courseId,
        preserveAsApprovedNote = "ذمة محفوظة حتى تاريخ تغيير مدرب الكورس ($cleanHandover)",
      )
    // Also ensure any pre-existing DRAFT accrual for this coach+course+period is promoted to APPROVED
    cfDao.getAccrualsForCoachPeriod(centerId, oldCoachId, periodKey)
      .filter { acc ->
        acc.courseId == courseId &&
          acc.status == CoachAccrualStatus.DRAFT &&
          preserved.none { it.accrualId == acc.accrualId && it.status != CoachAccrualStatus.DRAFT }
      }
      .forEach { acc ->
        cfDao.updateAccrual(
          acc.copy(
            status = CoachAccrualStatus.APPROVED,
            notes = acc.notes.ifBlank { "ذمة محفوظة حتى تاريخ تغيير مدرب الكورس ($cleanHandover)" },
            updatedAtEpochMs = now,
          ),
        )
      }
  }

  /**
   * Computes draft accruals idempotently for [periodKey] over [periodStartIso]..[periodEndIso].
   * - Multiple coaches on the same course are evaluated strictly independently from each coach's own agreement.
   * - Percentage income ONLY sums actually received INCOME transactions (`TransactionStatus.RECEIVED`),
   *   strictly ignoring ON_ACCOUNT, unpaid student balances, and VOIDED transactions.
   * - Executed sessions count active scheduled occurrences automatically unless CANCELLED or
   *   explicitly marked EXECUTED with approvedForPay == false (respects manual pay holds).
   * - Respects course handover windows from `coach_assignment_history` so mid-month coach changes
   *   split dues cleanly with zero overlap and zero lost prior dues.
   * - Locked/approved/paid accruals are NEVER mutated.
   */
  suspend fun calculatePeriodAccruals(
    centerId: String,
    periodKey: String,
    periodStartIso: String,
    periodEndIso: String,
    coachIdFilter: String? = null,
    canManageFinance: Boolean = true,
  ): Result<List<CoachAccrual>> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      val cleanStart = periodStartIso.trim()
      val cleanEnd = periodEndIso.trim()
      val cleanPeriod = periodKey.trim().ifBlank { cleanStart.take(7) }
      if (!RegistrationDateCalculator.isValidIsoDate(cleanStart) ||
        !RegistrationDateCalculator.isValidIsoDate(cleanEnd) ||
        cleanEnd < cleanStart
      ) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_DATE_RANGE)
      }

      val now = System.currentTimeMillis()
      database.withTransaction {
        calculatePeriodAccrualsInTx(
          centerId = centerId,
          periodKey = cleanPeriod,
          periodStartIso = cleanStart,
          periodEndIso = cleanEnd,
          coachIdFilter = coachIdFilter,
          now = now,
        )
      }
    }
  private suspend fun calculatePeriodAccrualsInTx(
    centerId: String,
    periodKey: String,
    periodStartIso: String,
    periodEndIso: String,
    coachIdFilter: String? = null,
    now: Long = System.currentTimeMillis(),
    forceAgreementId: String? = null,
    onlyCourseId: String? = null,
    preserveAsApprovedNote: String? = null,
  ): List<CoachAccrual> {
    val cleanStart = periodStartIso.trim()
    val cleanEnd = periodEndIso.trim()
    val cleanPeriod = periodKey.trim().ifBlank { cleanStart.take(7) }
    val coaches =
      if (!coachIdFilter.isNullOrBlank()) {
        val targetCoach =
          coachDao.getCoachById(centerId, coachIdFilter)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.COACH_NOT_FOUND)
        if (targetCoach.centerId != centerId) {
          throw CoachFinanceException(CoachFinanceErrorCode.COACH_NOT_FOUND)
        }
        listOf(targetCoach)
      } else {
        coachDao.getCoaches(centerId)
      }
    val courses = coreDao.getCourses(centerId)
    val receivedTransactions =
      opsDao.getAllTransactionsForCenter(centerId).filter { tx ->
        if (tx.type != TransactionType.INCOME || tx.status != TransactionStatus.RECEIVED) {
          false
        } else {
          val effDate =
            tx.receivedDateIso.trim().ifBlank {
              RegistrationDateCalculator.epochMsToIso(tx.receivedAtEpochMs ?: tx.occurredAtEpochMs)
            }
          effDate in cleanStart..cleanEnd
        }
      }
    val weeklySlots = courses.flatMap { catDao.getWeeklySlotsForCourse(centerId, it.courseId) }
    val weeklySlotModels = weeklySlots.map { it.toDomain() }
    val periodActualSessions =
      catDao.getActualSessionsTouchingPeriod(
        centerId = centerId,
        startDateIso = cleanStart,
        endDateIso = cleanEnd,
      ).map { it.toDomain() }
    val courseHistoryCache = HashMap<String, List<com.example.data.local.CoachAssignmentHistoryEntity>>()
    val resulting = ArrayList<CoachAccrual>()

    suspend fun getCourseHistory(courseId: String) =
      courseHistoryCache.getOrPut(courseId) {
        coachDao.getCourseAssignmentHistory(centerId, courseId)
      }

    for (coach in coaches) {
      val agreements = cfDao.getAgreementsForCoach(centerId, coach.coachId)
      val effectiveAgreement =
        if (!forceAgreementId.isNullOrBlank()) {
          agreements.firstOrNull { it.agreementId == forceAgreementId }
        } else {
          agreements.firstOrNull { agr ->
            agr.isActive &&
              agr.startDateIso <= cleanEnd &&
              (agr.endDateIso.isBlank() || agr.endDateIso >= cleanStart)
          }
            ?: agreements.firstOrNull { agr ->
              agr.startDateIso <= cleanEnd &&
                (agr.endDateIso.isBlank() || agr.endDateIso >= cleanStart) &&
                (agr.monthlyFixedAmount > 0 || agr.percentageBps > 0 || agr.perSessionAmount > 0)
            }
        }
          ?: continue

      val eligibleCourseSet =
        effectiveAgreement.eligibleCourseIdsCsv
          .split(",")
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .toSet()

      val baseAssignedCourses =
        if (eligibleCourseSet.isNotEmpty()) {
          eligibleCourseSet
        } else {
          buildSet {
            courses.filter { it.coachId == coach.coachId }.forEach { add(it.courseId) }
            weeklySlots.filter { it.coachId == coach.coachId }.forEach { add(it.courseId) }
            // Also include any course the coach previously owned in history (for mid-month handover splits)
            courses.forEach { c ->
              val hist = getCourseHistory(c.courseId)
              if (hist.any { it.previousCoachId == coach.coachId || it.newCoachId == coach.coachId }) {
                add(c.courseId)
              }
            }
          }
        }

      val coachAssignedCourses =
        if (!onlyCourseId.isNullOrBlank()) {
          baseAssignedCourses.filter { it == onlyCourseId }.toSet()
        } else {
          baseAssignedCourses
        }

      // 1. Fixed monthly component (skip when scoping a course-specific handover snapshot)
      val includesFixed =
        onlyCourseId.isNullOrBlank() &&
          (effectiveAgreement.paymentType == CoachPaymentType.MONTHLY_FIXED ||
            effectiveAgreement.paymentType == CoachPaymentType.MIXED)
      if (includesFixed && effectiveAgreement.monthlyFixedAmount > 0) {
        val saved =
          upsertAccrualLineInTx(
            centerId = centerId,
            coachId = coach.coachId,
            agreementId = effectiveAgreement.agreementId,
            periodKey = cleanPeriod,
            sourceType = CoachAccrualSourceType.FIXED,
            sourceRefId = "fixed_${effectiveAgreement.agreementId}",
            courseId = null,
            descriptionAr = "راتب شهري ثابت ($cleanPeriod)",
            descriptionTr = "Sabit Aylık Ücret ($cleanPeriod)",
            grossAmount = effectiveAgreement.monthlyFixedAmount,
            now = now,
            preserveAsApprovedNote = preserveAsApprovedNote,
          )
        resulting += saved
      }

      // 2. Percentage of actually RECEIVED income on eligible courses (respecting handover windows)
      val includesPercent =
        effectiveAgreement.paymentType == CoachPaymentType.PERCENT_OF_RECEIVED ||
          effectiveAgreement.paymentType == CoachPaymentType.MIXED
      if (includesPercent && effectiveAgreement.percentageBps > 0) {
        for (courseId in coachAssignedCourses) {
          val courseHistory = getCourseHistory(courseId)
          val activeWindows =
            resolveCourseHandoverWindows(
              coachId = coach.coachId,
              periodStartIso = cleanStart,
              periodEndIso = cleanEnd,
              history = courseHistory,
            )
          if (activeWindows.isEmpty()) continue
          val courseTxs =
            receivedTransactions.filter { tx ->
              if (tx.courseId != courseId) return@filter false
              val effDate =
                tx.receivedDateIso.trim().ifBlank {
                  RegistrationDateCalculator.epochMsToIso(tx.receivedAtEpochMs ?: tx.occurredAtEpochMs)
                }
              activeWindows.any { (wStart, wEnd) -> effDate in wStart..wEnd }
            }
          val receivedSum = courseTxs.sumOf { it.amount }
          val gross = ((receivedSum.toLong() * effectiveAgreement.percentageBps) / 10_000L).toInt()
          if (gross > 0) {
            val courseTitle = courses.firstOrNull { it.courseId == courseId }
            val pctDisplay = String.format(java.util.Locale.US, "%.2f", effectiveAgreement.percentageBps / 100.0)
            val saved =
              upsertAccrualLineInTx(
                centerId = centerId,
                coachId = coach.coachId,
                agreementId = effectiveAgreement.agreementId,
                periodKey = cleanPeriod,
                sourceType = CoachAccrualSourceType.PERCENT_INCOME,
                sourceRefId = "pct_${effectiveAgreement.agreementId}_$courseId",
                courseId = courseId,
                descriptionAr = "نسبة $pctDisplay% من المقبوض الفعلي - ${courseTitle?.titleAr ?: courseId}",
                descriptionTr = "%$pctDisplay Tahsilat Payı - ${courseTitle?.titleTr ?: courseId}",
                grossAmount = gross,
                now = now,
                preserveAsApprovedNote = preserveAsApprovedNote,
              )
            resulting += saved
          }
        }
      }

      // 3. Per executed session — computed per course respecting course handover windows
      val includesSessions =
        effectiveAgreement.paymentType == CoachPaymentType.PER_EXECUTED_SESSION ||
          effectiveAgreement.paymentType == CoachPaymentType.MIXED
      if (includesSessions && effectiveAgreement.perSessionAmount > 0) {
        if (coachAssignedCourses.isEmpty() && onlyCourseId.isNullOrBlank()) {
          val count =
            ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
              centerId = centerId,
              coachId = coach.coachId,
              startDateIso = cleanStart,
              endDateIso = cleanEnd,
              weeklySlots = weeklySlotModels,
              actualSessions = periodActualSessions,
              eligibleCourseIds = eligibleCourseSet,
            )
          val gross = count * effectiveAgreement.perSessionAmount
          if (gross > 0) {
            val saved =
              upsertAccrualLineInTx(
                centerId = centerId,
                coachId = coach.coachId,
                agreementId = effectiveAgreement.agreementId,
                periodKey = cleanPeriod,
                sourceType = CoachAccrualSourceType.EXECUTED_SESSION,
                sourceRefId = "ses_${effectiveAgreement.agreementId}",
                courseId = null,
                descriptionAr = "بدل $count حصة منفذة ($cleanPeriod)",
                descriptionTr = "$count İşlenen Ders Ücreti ($cleanPeriod)",
                grossAmount = gross,
                now = now,
                preserveAsApprovedNote = preserveAsApprovedNote,
              )
            resulting += saved
          }
        } else {
          for (courseId in coachAssignedCourses) {
            val courseHistory = getCourseHistory(courseId)
            val hasHandoverHistory =
              courseHistory.any { it.previousCoachId == coach.coachId || it.newCoachId == coach.coachId }
            val activeWindows =
              resolveCourseHandoverWindows(
                coachId = coach.coachId,
                periodStartIso = cleanStart,
                periodEndIso = cleanEnd,
                history = courseHistory,
              )
            if (activeWindows.isEmpty()) continue
            val courseSlots =
              weeklySlotModels.filter { it.courseId == courseId }.map { slot ->
                if (hasHandoverHistory) slot.copy(coachId = coach.coachId) else slot
              }
            val courseActuals =
              periodActualSessions.filter { it.courseId == courseId }.map { act ->
                if (hasHandoverHistory && act.coachId != coach.coachId) act.copy(coachId = coach.coachId) else act
              }
            val count =
              activeWindows.sumOf { (wStart, wEnd) ->
                ScheduledSessionExecutionResolver.countEffectiveExecutedSessionsForCoach(
                  centerId = centerId,
                  coachId = coach.coachId,
                  startDateIso = wStart,
                  endDateIso = wEnd,
                  weeklySlots = courseSlots,
                  actualSessions = courseActuals,
                  eligibleCourseIds = setOf(courseId),
                )
              }
            val gross = count * effectiveAgreement.perSessionAmount
            if (gross > 0) {
              val courseTitle = courses.firstOrNull { it.courseId == courseId }
              val saved =
                upsertAccrualLineInTx(
                  centerId = centerId,
                  coachId = coach.coachId,
                  agreementId = effectiveAgreement.agreementId,
                  periodKey = cleanPeriod,
                  sourceType = CoachAccrualSourceType.EXECUTED_SESSION,
                  sourceRefId = "ses_${effectiveAgreement.agreementId}_$courseId",
                  courseId = courseId,
                  descriptionAr = "بدل $count حصة منفذة - ${courseTitle?.titleAr ?: courseId} ($cleanPeriod)",
                  descriptionTr = "$count İşlenen Ders Ücreti - ${courseTitle?.titleTr ?: courseId} ($cleanPeriod)",
                  grossAmount = gross,
                  now = now,
                  preserveAsApprovedNote = preserveAsApprovedNote,
                )
              resulting += saved
            }
          }
        }
      }
    }
    return resulting
  }

  private fun dayBeforeIso(isoDate: String): String =
    runCatching { LocalDate.parse(isoDate.trim()).minusDays(1).toString() }.getOrElse { isoDate.trim() }

  /**
   * Computes date sub-windows inside [periodStartIso]..[periodEndIso] during which [coachId]
   * was responsible for a course according to its chronological `coach_assignment_history`.
   * If the coach never appears in handover history for the course, returns the full period window.
   */
  private fun resolveCourseHandoverWindows(
    coachId: String,
    periodStartIso: String,
    periodEndIso: String,
    history: List<com.example.data.local.CoachAssignmentHistoryEntity>,
  ): List<Pair<String, String>> {
    val relevant =
      history
        .filter { it.previousCoachId == coachId || it.newCoachId == coachId }
        .sortedBy { it.createdAtEpochMs }
    if (relevant.isEmpty()) {
      return listOf(periodStartIso to periodEndIso)
    }

    val segments = ArrayList<Pair<String, String>>()
    var activeFrom: String? =
      if (relevant.first().previousCoachId == coachId) "0000-01-01" else null

    for (entry in relevant) {
      val changeDate = RegistrationDateCalculator.epochMsToIso(entry.createdAtEpochMs)
      if (entry.previousCoachId == coachId && activeFrom != null) {
        val segEnd = dayBeforeIso(changeDate)
        if (segEnd >= activeFrom) {
          segments.add(activeFrom to segEnd)
        }
        activeFrom = null
      }
      if (entry.newCoachId == coachId && activeFrom == null) {
        activeFrom = changeDate
      }
    }
    if (activeFrom != null) {
      segments.add(activeFrom to "9999-12-31")
    }

    return segments.mapNotNull { (sStart, sEnd) ->
      val clippedStart = maxOf(sStart, periodStartIso)
      val clippedEnd = minOf(sEnd, periodEndIso)
      if (clippedStart <= clippedEnd) clippedStart to clippedEnd else null
    }
  }

  private suspend fun upsertAccrualLineInTx(
    centerId: String,
    coachId: String,
    agreementId: String,
    periodKey: String,
    sourceType: CoachAccrualSourceType,
    sourceRefId: String,
    courseId: String?,
    descriptionAr: String,
    descriptionTr: String,
    grossAmount: Int,
    now: Long,
    preserveAsApprovedNote: String? = null,
  ): CoachAccrual {
    val existing =
      cfDao.findAccrualByUniqueKey(
        centerId = centerId,
        coachId = coachId,
        periodKey = periodKey,
        sourceType = sourceType,
        sourceRefId = sourceRefId,
      )
    val initialStatus =
      if (!preserveAsApprovedNote.isNullOrBlank()) CoachAccrualStatus.APPROVED
      else CoachAccrualStatus.DRAFT
    if (existing == null) {
      val entity =
        CoachAccrualEntity(
          accrualId = generateOpaqueId("acc"),
          centerId = centerId,
          coachId = coachId,
          agreementId = agreementId,
          periodKey = periodKey,
          sourceType = sourceType,
          sourceRefId = sourceRefId,
          courseId = courseId,
          descriptionAr = descriptionAr,
          descriptionTr = descriptionTr,
          grossAmount = grossAmount,
          adjustedNetAmount = 0,
          paidAmount = 0,
          status = initialStatus,
          notes = preserveAsApprovedNote.orEmpty(),
          lockedAtEpochMs = null,
          lockedBy = null,
          createdAtEpochMs = now,
          updatedAtEpochMs = now,
        )
      cfDao.insertAccrual(entity)
      return entity.toDomain()
    }

    // Never overwrite approved / locked / paid accruals
    if (existing.status != CoachAccrualStatus.DRAFT) {
      return existing.toDomain()
    }

    val updated =
      existing.copy(
        grossAmount = grossAmount,
        descriptionAr = descriptionAr,
        descriptionTr = descriptionTr,
        status = initialStatus,
        notes = preserveAsApprovedNote?.takeIf { it.isNotBlank() } ?: existing.notes,
        updatedAtEpochMs = now,
      )
    cfDao.updateAccrual(updated)
    return updated.toDomain()
  }

  suspend fun approveAccrual(
    centerId: String,
    accrualId: String,
    canManageFinance: Boolean = true,
  ): Result<CoachAccrual> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      val now = System.currentTimeMillis()
      database.withTransaction {
        val existing =
          cfDao.getAccrual(centerId, accrualId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.ACCRUAL_NOT_FOUND)
        if (existing.status != CoachAccrualStatus.DRAFT) {
          throw CoachFinanceException(CoachFinanceErrorCode.INVALID_TRANSITION)
        }
        val updated = existing.copy(status = CoachAccrualStatus.APPROVED, updatedAtEpochMs = now)
        cfDao.updateAccrual(updated)
        updated.toDomain()
      }
    }

  suspend fun lockAccrual(
    centerId: String,
    accrualId: String,
    performedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachAccrual> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }
      database.withTransaction {
        val existing =
          cfDao.getAccrual(centerId, accrualId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.ACCRUAL_NOT_FOUND)
        if (existing.status != CoachAccrualStatus.DRAFT &&
          existing.status != CoachAccrualStatus.APPROVED
        ) {
          throw CoachFinanceException(CoachFinanceErrorCode.INVALID_TRANSITION)
        }
        val updated =
          existing.copy(
            status = CoachAccrualStatus.LOCKED,
            lockedAtEpochMs = now,
            lockedBy = actor,
            updatedAtEpochMs = now,
          )
        cfDao.updateAccrual(updated)
        updated.toDomain()
      }
    }

  suspend fun addPostLockAdjustment(
    centerId: String,
    accrualId: String,
    deltaAmount: Int,
    reason: String,
    performedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachAccrual> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      val cleanReason = reason.trim()
      if (cleanReason.isEmpty()) throw CoachFinanceException(CoachFinanceErrorCode.REASON_REQUIRED)
      if (deltaAmount == 0) throw CoachFinanceException(CoachFinanceErrorCode.INVALID_AMOUNT)
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }

      database.withTransaction {
        val existing =
          cfDao.getAccrual(centerId, accrualId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.ACCRUAL_NOT_FOUND)
        val newAdjusted = existing.adjustedNetAmount + deltaAmount
        val newNet = existing.grossAmount + newAdjusted
        if (newNet < existing.paidAmount || newNet < 0) {
          throw CoachFinanceException(CoachFinanceErrorCode.INVALID_AMOUNT)
        }
        cfDao.insertAdjustment(
          CoachFinancialAdjustmentEntity(
            adjustmentId = generateOpaqueId("cadj"),
            centerId = centerId,
            coachId = existing.coachId,
            accrualId = accrualId,
            periodKey = existing.periodKey,
            deltaAmount = deltaAmount,
            reason = cleanReason,
            performedBy = actor,
            createdAtEpochMs = now,
          ),
        )
        val remainingAfter = newNet - existing.paidAmount
        val newStatus =
          when {
            existing.paidAmount > 0 && remainingAfter == 0 -> CoachAccrualStatus.PAID
            existing.paidAmount > 0 && remainingAfter > 0 -> CoachAccrualStatus.PARTIALLY_PAID
            else -> existing.status
          }
        val updated =
          existing.copy(
            adjustedNetAmount = newAdjusted,
            status = newStatus,
            updatedAtEpochMs = now,
          )
        cfDao.updateAccrual(updated)
        updated.toDomain()
      }
    }

  /**
   * Records a real cash payout (full or partial) against an accrual and atomically inserts
   * an actual `EXPENSE + RECEIVED` transaction in the academy ledger ONLY for [amount] paid.
   */
  suspend fun recordCoachPayout(
    centerId: String,
    accrualId: String,
    amount: Int,
    paymentMethod: PaymentMethod = PaymentMethod.CASH,
    payoutDateIso: String,
    idempotencyKey: String,
    notes: String = "",
    performedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachPayout> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      if (amount <= 0) throw CoachFinanceException(CoachFinanceErrorCode.INVALID_AMOUNT)
      val cleanDate = payoutDateIso.trim()
      if (!RegistrationDateCalculator.isValidIsoDate(cleanDate)) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_DATE_RANGE)
      }
      val cleanKey = idempotencyKey.trim().ifBlank { generateOpaqueId("ikey") }
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }

      database.withTransaction {
        val dup = cfDao.findPayoutByIdempotencyKey(centerId, cleanKey)
        if (dup != null) throw CoachFinanceException(CoachFinanceErrorCode.DUPLICATE_PAYOUT)

        val accrual =
          cfDao.getAccrual(centerId, accrualId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.ACCRUAL_NOT_FOUND)
        val remaining = (accrual.grossAmount + accrual.adjustedNetAmount - accrual.paidAmount).coerceAtLeast(0)
        if (amount > remaining) {
          throw CoachFinanceException(CoachFinanceErrorCode.EXCEEDS_REMAINING)
        }

        val coach =
          coachDao.getCoachById(centerId, accrual.coachId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.COACH_NOT_FOUND)
        val currency = coreDao.getAcademy(centerId)?.currencySymbol ?: "₺"

        val txId = generateOpaqueId("fin")
        val txEntity =
          FinancialTransactionEntity(
            transactionId = txId,
            centerId = centerId,
            studentId = null,
            subscriptionId = null,
            courseId = accrual.courseId,
            enrollmentId = null,
            titleAr = "دفعة مستحقات مدرب - ${coach.nameAr} (${accrual.periodKey})",
            titleTr = "Antrenör Hakediş Ödemesi - ${coach.nameTr} (${accrual.periodKey})",
            categoryAr = "مستحقات المدربين",
            categoryTr = "Antrenör Ödemeleri",
            type = TransactionType.EXPENSE,
            status = TransactionStatus.RECEIVED,
            amount = amount,
            currencySymbol = currency,
            paymentMethod = paymentMethod,
            notes = notes.trim(),
            dateLabelAr = cleanDate,
            dateLabelTr = cleanDate,
            receivedDateIso = cleanDate,
            occurredAtEpochMs = now,
            receivedAtEpochMs = now,
            studentNameSnapshotAr = null,
            studentNameSnapshotTr = null,
            sourceTransactionId = null,
            voidReason = null,
            voidedAtEpochMs = null,
            voidedBy = null,
            updatedAtEpochMs = now,
            updatedBy = actor,
          )
        opsDao.upsertTransaction(txEntity)

        val newPaid = accrual.paidAmount + amount
        val newRemaining = (accrual.grossAmount + accrual.adjustedNetAmount - newPaid).coerceAtLeast(0)
        val newStatus =
          if (newRemaining == 0) CoachAccrualStatus.PAID else CoachAccrualStatus.PARTIALLY_PAID

        cfDao.updateAccrual(
          accrual.copy(
            paidAmount = newPaid,
            status = newStatus,
            updatedAtEpochMs = now,
          ),
        )

        val payout =
          CoachPayoutEntity(
            payoutId = generateOpaqueId("cpay"),
            centerId = centerId,
            coachId = accrual.coachId,
            accrualId = accrual.accrualId,
            periodKey = accrual.periodKey,
            amount = amount,
            paymentMethod = paymentMethod,
            payoutDateIso = cleanDate,
            idempotencyKey = cleanKey,
            transactionId = txId,
            notes = notes.trim(),
            performedBy = actor,
            createdAtEpochMs = now,
          )
        cfDao.insertPayout(payout)
        payout.toDomain()
      }
    }

  suspend fun saveRewardOrGift(
    centerId: String,
    coachId: String,
    rewardType: CoachRewardType,
    title: String,
    description: String = "",
    estimatedValue: Int? = null,
    awardDateIso: String,
    reason: String = "",
    notes: String = "",
    markDeliveredNow: Boolean = false,
    recordedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachRewardOrGift> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      val cleanTitle = title.trim()
      if (cleanTitle.isEmpty()) throw CoachFinanceException(CoachFinanceErrorCode.INVALID_AMOUNT)
      val cleanDate = awardDateIso.trim()
      if (!RegistrationDateCalculator.isValidIsoDate(cleanDate)) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_DATE_RANGE)
      }
      if (rewardType.isCashAffecting && (estimatedValue == null || estimatedValue <= 0)) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_AMOUNT)
      }
      if (!rewardType.isCashAffecting && estimatedValue != null && estimatedValue < 0) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_AMOUNT)
      }

      val now = System.currentTimeMillis()
      val actor = recordedBy.ifBlank { "manager" }
      val rewardId = generateOpaqueId("rew")

      database.withTransaction {
        val targetCoach =
          coachDao.getCoachById(centerId, coachId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.COACH_NOT_FOUND)
        if (targetCoach.centerId != centerId) {
          throw CoachFinanceException(CoachFinanceErrorCode.COACH_NOT_FOUND)
        }

        var linkedAccrualId: String? = null
        if (rewardType.isCashAffecting) {
          val agreementId = ensureCoachAgreementIdInTx(centerId, coachId, cleanDate, now)
          val periodKey = cleanDate.take(7)
          val accrualId = generateOpaqueId("acc")
          cfDao.insertAccrual(
            CoachAccrualEntity(
              accrualId = accrualId,
              centerId = centerId,
              coachId = coachId,
              agreementId = agreementId,
              periodKey = periodKey,
              sourceType = CoachAccrualSourceType.CASH_BONUS,
              sourceRefId = "rew_$rewardId",
              courseId = null,
              descriptionAr = cleanTitle,
              descriptionTr = cleanTitle,
              grossAmount = estimatedValue!!,
              adjustedNetAmount = 0,
              paidAmount = 0,
              status = CoachAccrualStatus.APPROVED,
              notes = reason.trim(),
              lockedAtEpochMs = null,
              lockedBy = null,
              createdAtEpochMs = now,
              updatedAtEpochMs = now,
            ),
          )
          linkedAccrualId = accrualId
        }

        val deliveryStatus =
          if (markDeliveredNow) RewardDeliveryStatus.DELIVERED else RewardDeliveryStatus.PENDING
        val deliveredDate = if (markDeliveredNow) cleanDate else null

        val entity =
          CoachRewardOrGiftEntity(
            rewardId = rewardId,
            centerId = centerId,
            coachId = coachId,
            rewardType = rewardType,
            title = cleanTitle,
            description = description.trim(),
            estimatedValue = estimatedValue,
            awardDateIso = cleanDate,
            reason = reason.trim(),
            notes = notes.trim(),
            deliveryStatus = deliveryStatus,
            deliveredDateIso = deliveredDate,
            linkedAccrualId = linkedAccrualId,
            recordedBy = actor,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
          )
        cfDao.insertReward(entity)
        if (markDeliveredNow && rewardType.isCashAffecting && linkedAccrualId != null) {
          deliverCashRewardInTx(
            centerId = centerId,
            reward = entity,
            accrualId = linkedAccrualId,
            deliveredDateIso = cleanDate,
            performedBy = actor,
            now = now,
          )
        }
        entity.toDomain()
      }
    }

  suspend fun markRewardDelivered(
    centerId: String,
    rewardId: String,
    deliveredDateIso: String,
    performedBy: String = "manager",
    canManageFinance: Boolean = true,
  ): Result<CoachRewardOrGift> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      val cleanDate = deliveredDateIso.trim()
      if (!RegistrationDateCalculator.isValidIsoDate(cleanDate)) {
        throw CoachFinanceException(CoachFinanceErrorCode.INVALID_DATE_RANGE)
      }
      val now = System.currentTimeMillis()
      val actor = performedBy.ifBlank { "manager" }
      database.withTransaction {
        val existing =
          cfDao.getReward(centerId, rewardId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.REWARD_NOT_FOUND)
        val updated =
          existing.copy(
            deliveryStatus = RewardDeliveryStatus.DELIVERED,
            deliveredDateIso = cleanDate,
            updatedAtEpochMs = now,
          )
        cfDao.updateReward(updated)
        if (updated.rewardType.isCashAffecting && !updated.linkedAccrualId.isNullOrBlank()) {
          deliverCashRewardInTx(
            centerId = centerId,
            reward = updated,
            accrualId = updated.linkedAccrualId,
            deliveredDateIso = cleanDate,
            performedBy = actor,
            now = now,
          )
        }
        updated.toDomain()
      }
    }

  private suspend fun deliverCashRewardInTx(
    centerId: String,
    reward: CoachRewardOrGiftEntity,
    accrualId: String,
    deliveredDateIso: String,
    performedBy: String,
    now: Long,
  ) {
    val accrual = cfDao.getAccrual(centerId, accrualId) ?: return
    val remaining = (accrual.grossAmount + accrual.adjustedNetAmount - accrual.paidAmount).coerceAtLeast(0)
    if (remaining <= 0) return

    val coach =
      coachDao.getCoachById(centerId, reward.coachId)
        ?: throw CoachFinanceException(CoachFinanceErrorCode.COACH_NOT_FOUND)
    val currency = coreDao.getAcademy(centerId)?.currencySymbol ?: "₺"
    val txId = generateOpaqueId("fin")
    val txEntity =
      FinancialTransactionEntity(
        transactionId = txId,
        centerId = centerId,
        studentId = null,
        subscriptionId = null,
        courseId = null,
        enrollmentId = null,
        titleAr = "صرف مكافأة/حافز مدرب - ${reward.title} (${coach.nameAr})",
        titleTr = "Antrenör Ödül/Teşvik Ödemesi - ${reward.title} (${coach.nameTr})",
        categoryAr = "مكافآت وحوافز المدربين",
        categoryTr = "Antrenör Ödül ve Teşvikleri",
        type = TransactionType.EXPENSE,
        status = TransactionStatus.RECEIVED,
        amount = remaining,
        currencySymbol = currency,
        paymentMethod = PaymentMethod.CASH,
        notes = reward.reason.ifBlank { reward.notes },
        dateLabelAr = deliveredDateIso,
        dateLabelTr = deliveredDateIso,
        receivedDateIso = deliveredDateIso,
        occurredAtEpochMs = now,
        receivedAtEpochMs = now,
        studentNameSnapshotAr = null,
        studentNameSnapshotTr = null,
        sourceTransactionId = null,
        voidReason = null,
        voidedAtEpochMs = null,
        voidedBy = null,
        updatedAtEpochMs = now,
        updatedBy = performedBy,
      )
    opsDao.upsertTransaction(txEntity)

    cfDao.updateAccrual(
      accrual.copy(
        paidAmount = accrual.paidAmount + remaining,
        status = CoachAccrualStatus.PAID,
        updatedAtEpochMs = now,
      ),
    )

    cfDao.insertPayout(
      CoachPayoutEntity(
        payoutId = generateOpaqueId("cpay"),
        centerId = centerId,
        coachId = reward.coachId,
        accrualId = accrual.accrualId,
        periodKey = accrual.periodKey,
        amount = remaining,
        paymentMethod = PaymentMethod.CASH,
        payoutDateIso = deliveredDateIso,
        idempotencyKey = "rew_deliver_${reward.rewardId}_${accrual.paidAmount}",
        transactionId = txId,
        notes = "صرف مكافأة مستقلة عن الراتب والمستحقات (${reward.title})",
        performedBy = performedBy,
        createdAtEpochMs = now,
      ),
    )
  }

  /**
   * Permanently deletes a reward/incentive/gift and removes its linked CASH_BONUS accrual,
   * payouts, adjustments, and reward expense transactions atomically so payables & expenses
   * update immediately without touching monthly salaries or course dues.
   */
  suspend fun cancelAndDeleteReward(
    centerId: String,
    rewardId: String,
    reason: String = "",
    canManageFinance: Boolean = true,
  ): Result<Unit> =
    runCatching {
      if (!canManageFinance) throw CoachFinanceException(CoachFinanceErrorCode.PERMISSION_DENIED)
      database.withTransaction {
        val existing =
          cfDao.getReward(centerId, rewardId)
            ?: throw CoachFinanceException(CoachFinanceErrorCode.REWARD_NOT_FOUND)
        val linkedAccrualId = existing.linkedAccrualId
        // Delete reward row first (safe FK order)
        cfDao.deleteRewardById(centerId, rewardId)
        if (!linkedAccrualId.isNullOrBlank()) {
          val payouts = cfDao.getPayoutsForAccrual(centerId, linkedAccrualId)
          // Delete payouts before deleting their referenced financial transactions (FK RESTRICT)
          cfDao.deletePayoutsForAccrual(centerId, linkedAccrualId)
          payouts.forEach { pay ->
            opsDao.deleteTransactionById(centerId, pay.transactionId)
          }
          // Delete adjustments before deleting their referenced accrual (FK RESTRICT)
          cfDao.deleteAdjustmentsForAccrual(centerId, linkedAccrualId)
          cfDao.deleteAccrualById(centerId, linkedAccrualId)
        }
        Unit
      }
    }

  private suspend fun ensureCoachAgreementIdInTx(
    centerId: String,
    coachId: String,
    startDateIso: String,
    now: Long,
  ): String {
    val existing = cfDao.getAgreementsForCoach(centerId, coachId)
    val active = existing.firstOrNull { it.isActive } ?: existing.firstOrNull()
    if (active != null) return active.agreementId
    val fallback =
      CoachFinancialAgreementEntity(
        agreementId = generateOpaqueId("agr"),
        centerId = centerId,
        coachId = coachId,
        paymentType = CoachPaymentType.MONTHLY_FIXED,
        monthlyFixedAmount = 0,
        percentageBps = 0,
        perSessionAmount = 0,
        eligibleCourseIdsCsv = "",
        startDateIso = startDateIso,
        endDateIso = "",
        notes = "Default agreement for incentive/bonus accrual",
        isActive = true,
        createdAtEpochMs = now,
        updatedAtEpochMs = now,
      )
    cfDao.insertAgreement(fallback)
    return fallback.agreementId
  }
}
