package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CoachFinanceDao {
  // Agreements
  @Query("SELECT * FROM coach_financial_agreements WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeAgreements(centerId: String): Flow<List<CoachFinancialAgreementEntity>>

  @Query("SELECT * FROM coach_financial_agreements WHERE centerId = :centerId AND coachId = :coachId ORDER BY createdAtEpochMs DESC")
  suspend fun getAgreementsForCoach(centerId: String, coachId: String): List<CoachFinancialAgreementEntity>

  @Query("SELECT * FROM coach_financial_agreements WHERE centerId = :centerId AND agreementId = :agreementId LIMIT 1")
  suspend fun getAgreement(centerId: String, agreementId: String): CoachFinancialAgreementEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAgreement(item: CoachFinancialAgreementEntity)

  @Update
  suspend fun updateAgreement(item: CoachFinancialAgreementEntity)

  @Query("DELETE FROM coach_financial_agreements WHERE centerId = :centerId")
  suspend fun deleteAgreementsByCenter(centerId: String)

  // Accruals
  @Query("SELECT * FROM coach_accruals WHERE centerId = :centerId ORDER BY periodKey DESC, createdAtEpochMs DESC")
  fun observeAccruals(centerId: String): Flow<List<CoachAccrualEntity>>

  @Query("SELECT * FROM coach_accruals WHERE centerId = :centerId AND accrualId = :accrualId LIMIT 1")
  suspend fun getAccrual(centerId: String, accrualId: String): CoachAccrualEntity?

  @Query("SELECT * FROM coach_accruals WHERE centerId = :centerId AND agreementId = :agreementId")
  suspend fun getAccrualsForAgreement(centerId: String, agreementId: String): List<CoachAccrualEntity>

  @Query("SELECT * FROM coach_accruals WHERE centerId = :centerId AND coachId = :coachId AND periodKey = :periodKey")
  suspend fun getAccrualsForCoachPeriod(
    centerId: String,
    coachId: String,
    periodKey: String,
  ): List<CoachAccrualEntity>

  @Query(
    "SELECT * FROM coach_accruals WHERE centerId = :centerId AND coachId = :coachId AND periodKey = :periodKey AND sourceType = :sourceType AND sourceRefId = :sourceRefId LIMIT 1",
  )
  suspend fun findAccrualByUniqueKey(
    centerId: String,
    coachId: String,
    periodKey: String,
    sourceType: com.example.model.CoachAccrualSourceType,
    sourceRefId: String,
  ): CoachAccrualEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAccrual(item: CoachAccrualEntity)

  @Update
  suspend fun updateAccrual(item: CoachAccrualEntity)

  @Query("DELETE FROM coach_accruals WHERE centerId = :centerId AND accrualId = :accrualId")
  suspend fun deleteAccrualById(centerId: String, accrualId: String)

  @Query("DELETE FROM coach_accruals WHERE centerId = :centerId")
  suspend fun deleteAccrualsByCenter(centerId: String)

  // Post-lock adjustments
  @Query("SELECT * FROM coach_financial_adjustments WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observeAdjustments(centerId: String): Flow<List<CoachFinancialAdjustmentEntity>>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAdjustment(item: CoachFinancialAdjustmentEntity)

  @Query("DELETE FROM coach_financial_adjustments WHERE centerId = :centerId AND accrualId = :accrualId")
  suspend fun deleteAdjustmentsForAccrual(centerId: String, accrualId: String)

  @Query("DELETE FROM coach_financial_adjustments WHERE centerId = :centerId")
  suspend fun deleteAdjustmentsByCenter(centerId: String)

  // Payouts
  @Query("SELECT * FROM coach_payouts WHERE centerId = :centerId ORDER BY createdAtEpochMs DESC")
  fun observePayouts(centerId: String): Flow<List<CoachPayoutEntity>>

  @Query("SELECT * FROM coach_payouts WHERE centerId = :centerId AND accrualId = :accrualId")
  suspend fun getPayoutsForAccrual(centerId: String, accrualId: String): List<CoachPayoutEntity>

  @Query("SELECT * FROM coach_payouts WHERE centerId = :centerId AND idempotencyKey = :idempotencyKey LIMIT 1")
  suspend fun findPayoutByIdempotencyKey(centerId: String, idempotencyKey: String): CoachPayoutEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertPayout(item: CoachPayoutEntity)

  @Query("DELETE FROM coach_payouts WHERE centerId = :centerId AND accrualId = :accrualId")
  suspend fun deletePayoutsForAccrual(centerId: String, accrualId: String)

  @Query("DELETE FROM coach_payouts WHERE centerId = :centerId")
  suspend fun deletePayoutsByCenter(centerId: String)

  // Rewards, Awards & Gifts
  @Query("SELECT * FROM coach_rewards_gifts WHERE centerId = :centerId ORDER BY awardDateIso DESC, createdAtEpochMs DESC")
  fun observeRewards(centerId: String): Flow<List<CoachRewardOrGiftEntity>>

  @Query("SELECT * FROM coach_rewards_gifts WHERE centerId = :centerId AND rewardId = :rewardId LIMIT 1")
  suspend fun getReward(centerId: String, rewardId: String): CoachRewardOrGiftEntity?

  @Query("SELECT * FROM coach_rewards_gifts WHERE centerId = :centerId AND coachId = :coachId ORDER BY awardDateIso DESC")
  suspend fun getRewardsForCoach(centerId: String, coachId: String): List<CoachRewardOrGiftEntity>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertReward(item: CoachRewardOrGiftEntity)

  @Update
  suspend fun updateReward(item: CoachRewardOrGiftEntity)

  @Query("DELETE FROM coach_rewards_gifts WHERE centerId = :centerId AND rewardId = :rewardId")
  suspend fun deleteRewardById(centerId: String, rewardId: String)

  @Query("DELETE FROM coach_rewards_gifts WHERE centerId = :centerId")
  suspend fun deleteRewardsByCenter(centerId: String)
}
