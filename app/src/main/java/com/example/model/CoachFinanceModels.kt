package com.example.model

enum class CoachPaymentType {
  MONTHLY_FIXED,
  PERCENT_OF_RECEIVED,
  PER_EXECUTED_SESSION,
  MIXED,
}

enum class CoachAgreementEditMode {
  KEEP_OLD_START_NEW_PERIOD,
  RECALCULATE_PRIOR_PERIOD,
}

enum class CoachAccrualStatus {
  DRAFT,
  APPROVED,
  LOCKED,
  PARTIALLY_PAID,
  PAID,
}

enum class CoachAccrualSourceType {
  FIXED,
  PERCENT_INCOME,
  EXECUTED_SESSION,
  CASH_BONUS,
}

enum class CoachRewardType {
  FINANCIAL_INCENTIVE,
  FINANCIAL_BONUS,
  HONORARY_AWARD,
  IN_KIND_GIFT;

  val isCashAffecting: Boolean
    get() = this == FINANCIAL_INCENTIVE || this == FINANCIAL_BONUS
}

enum class RewardDeliveryStatus {
  PENDING,
  DELIVERED,
}

data class CoachFinancialAgreement(
  val agreementId: String,
  val centerId: String,
  val coachId: String,
  val paymentType: CoachPaymentType,
  val monthlyFixedAmount: Int = 0,
  val percentageBps: Int = 0, // Basis points: 2500 = 25.00%
  val perSessionAmount: Int = 0,
  val eligibleCourseIds: List<String> = emptyList(), // empty = all courses assigned to coach
  val startDateIso: String,
  val endDateIso: String = "",
  val notes: String = "",
  val isActive: Boolean = true,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
) {
  val percentageDisplay: Double
    get() = percentageBps / 100.0
}

data class CoachAccrual(
  val accrualId: String,
  val centerId: String,
  val coachId: String,
  val agreementId: String,
  val periodKey: String,
  val sourceType: CoachAccrualSourceType,
  val sourceRefId: String,
  val courseId: String? = null,
  val description: BilingualText,
  val grossAmount: Int,
  val adjustedNetAmount: Int = 0,
  val paidAmount: Int = 0,
  val status: CoachAccrualStatus = CoachAccrualStatus.DRAFT,
  val notes: String = "",
  val lockedAtEpochMs: Long? = null,
  val lockedBy: String? = null,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
) {
  val netPayableAmount: Int
    get() = (grossAmount + adjustedNetAmount).coerceAtLeast(0)

  val remainingAmount: Int
    get() = (netPayableAmount - paidAmount).coerceAtLeast(0)
}

data class CoachFinancialAdjustment(
  val adjustmentId: String,
  val centerId: String,
  val coachId: String,
  val accrualId: String,
  val periodKey: String,
  val deltaAmount: Int,
  val reason: String,
  val performedBy: String,
  val createdAtEpochMs: Long = 0L,
)

data class CoachPayout(
  val payoutId: String,
  val centerId: String,
  val coachId: String,
  val accrualId: String? = null,
  val periodKey: String,
  val amount: Int,
  val paymentMethod: PaymentMethod = PaymentMethod.CASH,
  val payoutDateIso: String,
  val idempotencyKey: String,
  val transactionId: String,
  val notes: String = "",
  val performedBy: String,
  val createdAtEpochMs: Long = 0L,
)

data class CoachRewardOrGift(
  val rewardId: String,
  val centerId: String,
  val coachId: String,
  val rewardType: CoachRewardType,
  val title: String,
  val description: String = "",
  val estimatedValue: Int? = null,
  val awardDateIso: String,
  val reason: String = "",
  val notes: String = "",
  val deliveryStatus: RewardDeliveryStatus = RewardDeliveryStatus.PENDING,
  val deliveredDateIso: String? = null,
  val linkedAccrualId: String? = null,
  val recordedBy: String,
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
)

data class CoachFinanceSummary(
  val coachId: String,
  val totalGrossEarned: Int = 0,
  val totalAdjustments: Int = 0,
  val totalNetPayable: Int = 0,
  val totalPaidOut: Int = 0,
  val totalUnpaidPayables: Int = 0,
  val executedSessionsCount: Int = 0,
  val cashRewardsCount: Int = 0,
  val honoraryOrGiftsCount: Int = 0,
)

enum class CoachFinanceErrorCode {
  PERMISSION_DENIED,
  COACH_NOT_FOUND,
  AGREEMENT_NOT_FOUND,
  ACCRUAL_NOT_FOUND,
  INVALID_AMOUNT,
  INVALID_PERCENTAGE,
  INVALID_DATE_RANGE,
  EXCEEDS_REMAINING,
  REASON_REQUIRED,
  INVALID_TRANSITION,
  DUPLICATE_PAYOUT,
  REWARD_NOT_FOUND,
}

class CoachFinanceException(
  val code: CoachFinanceErrorCode,
  message: String = code.name,
) : IllegalArgumentException(message)
