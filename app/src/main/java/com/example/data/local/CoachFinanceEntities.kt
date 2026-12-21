package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.CoachAccrualSourceType
import com.example.model.CoachAccrualStatus
import com.example.model.CoachPaymentType
import com.example.model.CoachRewardType
import com.example.model.PaymentMethod
import com.example.model.RewardDeliveryStatus

@Entity(
  tableName = "coach_financial_agreements",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["centerId", "coachId", "isActive"]),
    ],
)
data class CoachFinancialAgreementEntity(
  @PrimaryKey val agreementId: String,
  val centerId: String,
  val coachId: String,
  val paymentType: CoachPaymentType,
  val monthlyFixedAmount: Int,
  val percentageBps: Int,
  val perSessionAmount: Int,
  val eligibleCourseIdsCsv: String,
  val startDateIso: String,
  val endDateIso: String,
  val notes: String,
  val isActive: Boolean,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@Entity(
  tableName = "coach_accruals",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = CoachFinancialAgreementEntity::class,
        parentColumns = ["agreementId"],
        childColumns = ["agreementId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["agreementId"]),
      Index(
        value = ["centerId", "coachId", "periodKey", "sourceType", "sourceRefId"],
        unique = true,
      ),
    ],
)
data class CoachAccrualEntity(
  @PrimaryKey val accrualId: String,
  val centerId: String,
  val coachId: String,
  val agreementId: String,
  val periodKey: String,
  val sourceType: CoachAccrualSourceType,
  val sourceRefId: String,
  val courseId: String?,
  val descriptionAr: String,
  val descriptionTr: String,
  val grossAmount: Int,
  val adjustedNetAmount: Int,
  val paidAmount: Int,
  val status: CoachAccrualStatus,
  val notes: String,
  val lockedAtEpochMs: Long?,
  val lockedBy: String?,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@Entity(
  tableName = "coach_financial_adjustments",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = CoachAccrualEntity::class,
        parentColumns = ["accrualId"],
        childColumns = ["accrualId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["accrualId"]),
    ],
)
data class CoachFinancialAdjustmentEntity(
  @PrimaryKey val adjustmentId: String,
  val centerId: String,
  val coachId: String,
  val accrualId: String,
  val periodKey: String,
  val deltaAmount: Int,
  val reason: String,
  val performedBy: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "coach_payouts",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = CoachAccrualEntity::class,
        parentColumns = ["accrualId"],
        childColumns = ["accrualId"],
        onDelete = ForeignKey.SET_NULL,
      ),
      ForeignKey(
        entity = FinancialTransactionEntity::class,
        parentColumns = ["transactionId"],
        childColumns = ["transactionId"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["accrualId"]),
      Index(value = ["transactionId"]),
      Index(value = ["centerId", "idempotencyKey"], unique = true),
    ],
)
data class CoachPayoutEntity(
  @PrimaryKey val payoutId: String,
  val centerId: String,
  val coachId: String,
  val accrualId: String?,
  val periodKey: String,
  val amount: Int,
  val paymentMethod: PaymentMethod,
  val payoutDateIso: String,
  val idempotencyKey: String,
  val transactionId: String,
  val notes: String,
  val performedBy: String,
  val createdAtEpochMs: Long,
)

@Entity(
  tableName = "coach_rewards_gifts",
  foreignKeys =
    [
      ForeignKey(
        entity = AcademyEntity::class,
        parentColumns = ["centerId"],
        childColumns = ["centerId"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = CoachEntity::class,
        parentColumns = ["coachId"],
        childColumns = ["coachId"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = CoachAccrualEntity::class,
        parentColumns = ["accrualId"],
        childColumns = ["linkedAccrualId"],
        onDelete = ForeignKey.SET_NULL,
      ),
    ],
  indices =
    [
      Index(value = ["centerId"]),
      Index(value = ["coachId"]),
      Index(value = ["linkedAccrualId"]),
    ],
)
data class CoachRewardOrGiftEntity(
  @PrimaryKey val rewardId: String,
  val centerId: String,
  val coachId: String,
  val rewardType: CoachRewardType,
  val title: String,
  val description: String,
  val estimatedValue: Int?,
  val awardDateIso: String,
  val reason: String,
  val notes: String,
  val deliveryStatus: RewardDeliveryStatus,
  val deliveredDateIso: String?,
  val linkedAccrualId: String?,
  val recordedBy: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)
