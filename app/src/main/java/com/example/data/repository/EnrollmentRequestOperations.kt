package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AcademyDatabase
import com.example.data.local.CoreAcademyDao
import com.example.data.local.CourseEnrollmentDao
import com.example.data.local.CourseEnrollmentRequestEntity
import com.example.data.local.EnrollmentEntity
import com.example.data.local.EnrollmentRequestAuditEntity
import com.example.data.local.OperationsDao
import com.example.data.local.SectionNotificationEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.toDomain
import com.example.domain.EnrollmentRequestErrorCode
import com.example.domain.EnrollmentRequestException
import com.example.domain.RegistrationDateCalculator
import com.example.model.CourseEnrollmentRequest
import com.example.model.CourseStatus
import com.example.model.EnrollmentRequestStatus
import com.example.model.EnrollmentStatus
import com.example.model.NotificationSection
import com.example.model.PaymentMethod
import com.example.model.SubscriptionStatus
import com.example.model.UserRole
import com.example.model.generateOpaqueId
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class EnrollmentRequestOperations(
  private val database: AcademyDatabase,
  private val coreDao: CoreAcademyDao,
  private val opsDao: OperationsDao,
  private val requestDao: CourseEnrollmentDao,
) {
  private val requestMutex = Mutex()

  suspend fun submitEnrollmentRequest(
    centerId: String,
    studentId: String,
    courseId: String,
    groupId: String?,
    studentNote: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<CourseEnrollmentRequest> =
    requestMutex.withLock {
      runCatching {
        database.withTransaction {
          val student =
            coreDao.getStudent(centerId, studentId)
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.STUDENT_NOT_FOUND)
          if (student.centerId != centerId) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.CROSS_CENTER_DENIED)
          }

          val course =
            coreDao.getCourse(centerId, courseId)?.toDomain()
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.COURSE_NOT_AVAILABLE)
          if (course.centerId != centerId) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.CROSS_CENTER_DENIED)
          }
          if (course.status != CourseStatus.ACTIVE || !course.isPublishedForEnrollment) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.COURSE_NOT_AVAILABLE)
          }

          val groupsForCourse = coreDao.getGroupsForCourse(centerId, courseId)
          val resolvedGroup =
            if (!groupId.isNullOrBlank()) {
              groupsForCourse.firstOrNull { it.groupId == groupId }
                ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.GROUP_NOT_IN_COURSE)
            } else {
              groupsForCourse.firstOrNull()
            }

          val existingEnrollment =
            opsDao.getEnrollmentForStudentAndCourse(centerId, studentId, courseId)
          if (existingEnrollment != null && existingEnrollment.status == EnrollmentStatus.ACTIVE) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.ALREADY_ENROLLED)
          }

          val priorRequests = requestDao.getRequestsForStudentAndCourse(centerId, studentId, courseId)
          val hasOpenOrApprovedRequest =
            priorRequests.any {
              it.status == EnrollmentRequestStatus.PENDING ||
                it.status == EnrollmentRequestStatus.WAITLISTED ||
                it.status == EnrollmentRequestStatus.APPROVED
            }
          if (hasOpenOrApprovedRequest) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.DUPLICATE_PENDING_REQUEST)
          }

          val groupCap =
            resolvedGroup?.capacity?.takeIf { it > 0 } ?: course.capacity
          val activeCount =
            if (resolvedGroup != null) {
              requestDao.countActiveEnrollmentsInGroup(centerId, resolvedGroup.groupId)
            } else {
              requestDao.countActiveEnrollmentsInCourse(centerId, course.courseId)
            }
          if (groupCap > 0 && activeCount >= groupCap && !course.allowWaitlist) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.GROUP_FULL)
          }

          val requestId = generateOpaqueId("req")
          val entity =
            CourseEnrollmentRequestEntity(
              requestId = requestId,
              centerId = centerId,
              studentId = studentId,
              courseId = courseId,
              groupId = resolvedGroup?.groupId,
              status = EnrollmentRequestStatus.PENDING,
              studentNote = studentNote.trim(),
              adminNote = "",
              rejectionReason = null,
              submittedAtEpochMs = nowEpochMs,
              reviewedAtEpochMs = null,
              reviewedBy = null,
              resultingEnrollmentId = null,
              resultingSubscriptionId = null,
              updatedAtEpochMs = nowEpochMs,
            )
          requestDao.insertRequest(entity)

          requestDao.insertAuditLog(
            EnrollmentRequestAuditEntity(
              auditId = generateOpaqueId("era"),
              centerId = centerId,
              requestId = requestId,
              studentId = studentId,
              courseId = courseId,
              oldStatus = null,
              newStatus = EnrollmentRequestStatus.PENDING,
              note = studentNote.trim(),
              performedBy = studentId,
              createdAtEpochMs = nowEpochMs,
            ),
          )

          requestDao.insertNotification(
            SectionNotificationEntity(
              notificationId = generateOpaqueId("ntf"),
              centerId = centerId,
              section = NotificationSection.ENROLLMENT_REQUESTS,
              recipientRole = UserRole.MANAGER,
              recipientEntityId = null,
              relatedRequestId = requestId,
              titleAr = "طلب تسجيل جديد في ${course.title.ar}",
              titleTr = "${course.title.tr} için yeni kayıt talebi",
              bodyAr = "قدّم الطالب ${student.nameAr} طلباً للتسجيل في الكورس.",
              bodyTr = "${student.nameTr} kurs için kayıt talebi gönderdi.",
              isRead = false,
              createdAtEpochMs = nowEpochMs,
            ),
          )

          entity.toDomain()
        }
      }
    }

  suspend fun approveEnrollmentRequest(
    centerId: String,
    requestId: String,
    groupIdOverride: String?,
    adminNote: String,
    performedBy: String,
    canManage: Boolean,
    referenceDateIso: String = RegistrationDateCalculator.todayIso(),
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<CourseEnrollmentRequest> =
    requestMutex.withLock {
      runCatching {
        if (!canManage) {
          throw EnrollmentRequestException(EnrollmentRequestErrorCode.PERMISSION_DENIED)
        }
        database.withTransaction {
          val req =
            requestDao.getRequestById(centerId, requestId)
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.REQUEST_NOT_FOUND)
          if (req.centerId != centerId) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.CROSS_CENTER_DENIED)
          }
          // Idempotent guard: cannot approve twice or execute after leaving PENDING/WAITLISTED
          if (
            req.status != EnrollmentRequestStatus.PENDING &&
              req.status != EnrollmentRequestStatus.WAITLISTED
          ) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.INVALID_STATUS_TRANSITION)
          }
          if (!req.resultingEnrollmentId.isNullOrBlank() || !req.resultingSubscriptionId.isNullOrBlank()) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.INVALID_STATUS_TRANSITION)
          }

          val student =
            coreDao.getStudent(centerId, req.studentId)
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.STUDENT_NOT_FOUND)
          val course =
            coreDao.getCourse(centerId, req.courseId)?.toDomain()
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.COURSE_NOT_AVAILABLE)
          if (course.status == CourseStatus.ARCHIVED) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.COURSE_NOT_AVAILABLE)
          }

          val existingEnrollment =
            opsDao.getEnrollmentForStudentAndCourse(centerId, req.studentId, req.courseId)
          if (existingEnrollment != null && existingEnrollment.status == EnrollmentStatus.ACTIVE) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.ALREADY_ENROLLED)
          }

          val groups = coreDao.getGroupsForCourse(centerId, course.courseId)
          val chosenGroupId = groupIdOverride?.takeIf { it.isNotBlank() } ?: req.groupId
          val targetGroup =
            if (!chosenGroupId.isNullOrBlank()) {
              groups.firstOrNull { it.groupId == chosenGroupId }
                ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.GROUP_NOT_IN_COURSE)
            } else {
              groups.firstOrNull()
                ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.GROUP_NOT_IN_COURSE)
            }

          val groupCap = targetGroup.capacity.takeIf { it > 0 } ?: course.capacity
          val activeInGroup = requestDao.countActiveEnrollmentsInGroup(centerId, targetGroup.groupId)
          if (groupCap > 0 && activeInGroup >= groupCap) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.GROUP_FULL)
          }

          val startIso = referenceDateIso.trim().ifBlank { RegistrationDateCalculator.todayIso() }
          val durationMonths = course.durationMonths.coerceAtLeast(1)
          val endIso =
            RegistrationDateCalculator.addMonthsToIso(startIso, durationMonths) ?: startIso
          val daysRemaining =
            RegistrationDateCalculator.calculateDaysBetween(startIso, endIso).coerceAtLeast(1)
          val startEpoch = RegistrationDateCalculator.isoToEpochMs(startIso)
          val endEpoch = RegistrationDateCalculator.isoToEpochMs(endIso)
          val currency = coreDao.getAcademy(centerId)?.currencySymbol ?: "₺"

          val enrollmentId = generateOpaqueId("enr")
          val subscriptionId = generateOpaqueId("sub")

          val enrollmentEntity =
            EnrollmentEntity(
              enrollmentId = enrollmentId,
              centerId = centerId,
              studentId = student.studentId,
              courseId = course.courseId,
              groupId = targetGroup.groupId,
              status = EnrollmentStatus.ACTIVE,
              enrolledAtEpochMs = nowEpochMs,
            )

          // Subscription created independently with paidAmount = 0 and ZERO FinancialTransaction income.
          val subscriptionEntity =
            SubscriptionEntity(
              subscriptionId = subscriptionId,
              centerId = centerId,
              studentId = student.studentId,
              courseId = course.courseId,
              enrollmentId = enrollmentId,
              planTitleAr = "اشتراك $durationMonths شهر - ${course.title.ar}",
              planTitleTr = "$durationMonths Aylık Üyelik - ${course.title.tr}",
              durationMonths = durationMonths,
              amount = course.monthlyPrice,
              paidAmount = 0,
              remainingAmount = course.monthlyPrice,
              currencySymbol = currency,
              paymentMethod = PaymentMethod.CASH,
              notes = adminNote.trim().ifBlank { "قبول طلب تسجيل كورس" },
              startDateIso = startIso,
              endDateIso = endIso,
              startDateEpochMs = startEpoch,
              endDateEpochMs = endEpoch,
              daysRemaining = daysRemaining,
              status = SubscriptionStatus.ACTIVE,
              studentNameSnapshotAr = student.nameAr,
              studentNameSnapshotTr = student.nameTr,
              legacyPaidOffset = 0,
              createdAtEpochMs = nowEpochMs,
            )

          opsDao.upsertEnrollment(enrollmentEntity)
          opsDao.upsertSubscription(subscriptionEntity)

          val actor = performedBy.ifBlank { "manager" }
          val updatedRequest =
            req.copy(
              groupId = targetGroup.groupId,
              status = EnrollmentRequestStatus.APPROVED,
              adminNote = adminNote.trim(),
              reviewedAtEpochMs = nowEpochMs,
              reviewedBy = actor,
              resultingEnrollmentId = enrollmentId,
              resultingSubscriptionId = subscriptionId,
              updatedAtEpochMs = nowEpochMs,
            )
          requestDao.updateRequest(updatedRequest)

          requestDao.insertAuditLog(
            EnrollmentRequestAuditEntity(
              auditId = generateOpaqueId("era"),
              centerId = centerId,
              requestId = req.requestId,
              studentId = req.studentId,
              courseId = req.courseId,
              oldStatus = req.status,
              newStatus = EnrollmentRequestStatus.APPROVED,
              note = adminNote.trim(),
              performedBy = actor,
              createdAtEpochMs = nowEpochMs,
            ),
          )

          requestDao.insertNotification(
            SectionNotificationEntity(
              notificationId = generateOpaqueId("ntf"),
              centerId = centerId,
              section = NotificationSection.ENROLLMENT_REQUESTS,
              recipientRole = UserRole.STUDENT,
              recipientEntityId = student.studentId,
              relatedRequestId = req.requestId,
              titleAr = "تمت الموافقة على تسجيلك في ${course.title.ar}",
              titleTr = "${course.title.tr} kayıt talebiniz onaylandı",
              bodyAr = "تم تسجيلك في الكورس وإنشاء اشتراك بقيمة $currency${course.monthlyPrice} بانتظار التحصيل.",
              bodyTr = "Kursa kaydınız tamamlandı ve $currency${course.monthlyPrice} tutarında tahsilat bekleyen abonelik oluşturuldu.",
              isRead = false,
              createdAtEpochMs = nowEpochMs,
            ),
          )

          updatedRequest.toDomain()
        }
      }
    }

  suspend fun rejectEnrollmentRequest(
    centerId: String,
    requestId: String,
    rejectionReason: String,
    adminNote: String,
    performedBy: String,
    canManage: Boolean,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<CourseEnrollmentRequest> =
    requestMutex.withLock {
      runCatching {
        if (!canManage) {
          throw EnrollmentRequestException(EnrollmentRequestErrorCode.PERMISSION_DENIED)
        }
        val trimmedReason = rejectionReason.trim()
        if (trimmedReason.isEmpty()) {
          throw EnrollmentRequestException(EnrollmentRequestErrorCode.REASON_REQUIRED)
        }
        database.withTransaction {
          val req =
            requestDao.getRequestById(centerId, requestId)
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.REQUEST_NOT_FOUND)
          if (
            req.status != EnrollmentRequestStatus.PENDING &&
              req.status != EnrollmentRequestStatus.WAITLISTED
          ) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.INVALID_STATUS_TRANSITION)
          }
          val course = coreDao.getCourse(centerId, req.courseId)?.toDomain()
          val actor = performedBy.ifBlank { "manager" }
          val updated =
            req.copy(
              status = EnrollmentRequestStatus.REJECTED,
              rejectionReason = trimmedReason,
              adminNote = adminNote.trim(),
              reviewedAtEpochMs = nowEpochMs,
              reviewedBy = actor,
              updatedAtEpochMs = nowEpochMs,
            )
          requestDao.updateRequest(updated)
          requestDao.insertAuditLog(
            EnrollmentRequestAuditEntity(
              auditId = generateOpaqueId("era"),
              centerId = centerId,
              requestId = req.requestId,
              studentId = req.studentId,
              courseId = req.courseId,
              oldStatus = req.status,
              newStatus = EnrollmentRequestStatus.REJECTED,
              note = trimmedReason,
              performedBy = actor,
              createdAtEpochMs = nowEpochMs,
            ),
          )
          requestDao.insertNotification(
            SectionNotificationEntity(
              notificationId = generateOpaqueId("ntf"),
              centerId = centerId,
              section = NotificationSection.ENROLLMENT_REQUESTS,
              recipientRole = UserRole.STUDENT,
              recipientEntityId = req.studentId,
              relatedRequestId = req.requestId,
              titleAr = "تم رفض طلب التسجيل في ${course?.title?.ar.orEmpty()}",
              titleTr = "${course?.title?.tr.orEmpty()} kayıt talebi reddedildi",
              bodyAr = "السبب: $trimmedReason",
              bodyTr = "Sebep: $trimmedReason",
              isRead = false,
              createdAtEpochMs = nowEpochMs,
            ),
          )
          updated.toDomain()
        }
      }
    }

  suspend fun waitlistEnrollmentRequest(
    centerId: String,
    requestId: String,
    adminNote: String,
    performedBy: String,
    canManage: Boolean,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<CourseEnrollmentRequest> =
    requestMutex.withLock {
      runCatching {
        if (!canManage) {
          throw EnrollmentRequestException(EnrollmentRequestErrorCode.PERMISSION_DENIED)
        }
        database.withTransaction {
          val req =
            requestDao.getRequestById(centerId, requestId)
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.REQUEST_NOT_FOUND)
          if (req.status != EnrollmentRequestStatus.PENDING) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.INVALID_STATUS_TRANSITION)
          }
          val course =
            coreDao.getCourse(centerId, req.courseId)?.toDomain()
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.COURSE_NOT_AVAILABLE)
          if (!course.allowWaitlist) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.WAITLIST_NOT_ALLOWED)
          }
          val actor = performedBy.ifBlank { "manager" }
          val updated =
            req.copy(
              status = EnrollmentRequestStatus.WAITLISTED,
              adminNote = adminNote.trim(),
              reviewedAtEpochMs = nowEpochMs,
              reviewedBy = actor,
              updatedAtEpochMs = nowEpochMs,
            )
          requestDao.updateRequest(updated)
          requestDao.insertAuditLog(
            EnrollmentRequestAuditEntity(
              auditId = generateOpaqueId("era"),
              centerId = centerId,
              requestId = req.requestId,
              studentId = req.studentId,
              courseId = req.courseId,
              oldStatus = req.status,
              newStatus = EnrollmentRequestStatus.WAITLISTED,
              note = adminNote.trim(),
              performedBy = actor,
              createdAtEpochMs = nowEpochMs,
            ),
          )
          requestDao.insertNotification(
            SectionNotificationEntity(
              notificationId = generateOpaqueId("ntf"),
              centerId = centerId,
              section = NotificationSection.ENROLLMENT_REQUESTS,
              recipientRole = UserRole.STUDENT,
              recipientEntityId = req.studentId,
              relatedRequestId = req.requestId,
              titleAr = "تم وضع طلبك في قائمة الانتظار",
              titleTr = "Talebiniz bekleme listesine alındı",
              bodyAr = "كورس ${course.title.ar}: سنُشعرك عند توفر مقعد.",
              bodyTr = "${course.title.tr}: Yer açıldığında bilgilendirileceksiniz.",
              isRead = false,
              createdAtEpochMs = nowEpochMs,
            ),
          )
          updated.toDomain()
        }
      }
    }

  suspend fun cancelEnrollmentRequest(
    centerId: String,
    requestId: String,
    actingStudentId: String?,
    canManage: Boolean,
    reason: String = "",
    performedBy: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<CourseEnrollmentRequest> =
    requestMutex.withLock {
      runCatching {
        database.withTransaction {
          val req =
            requestDao.getRequestById(centerId, requestId)
              ?: throw EnrollmentRequestException(EnrollmentRequestErrorCode.REQUEST_NOT_FOUND)
          if (!canManage && req.studentId != actingStudentId) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.PERMISSION_DENIED)
          }
          if (
            req.status != EnrollmentRequestStatus.PENDING &&
              req.status != EnrollmentRequestStatus.WAITLISTED
          ) {
            throw EnrollmentRequestException(EnrollmentRequestErrorCode.INVALID_STATUS_TRANSITION)
          }
          val actor = performedBy.ifBlank { actingStudentId ?: "manager" }
          val updated =
            req.copy(
              status = EnrollmentRequestStatus.CANCELLED,
              adminNote = reason.trim().ifBlank { req.adminNote },
              reviewedAtEpochMs = nowEpochMs,
              reviewedBy = actor,
              updatedAtEpochMs = nowEpochMs,
            )
          requestDao.updateRequest(updated)
          requestDao.insertAuditLog(
            EnrollmentRequestAuditEntity(
              auditId = generateOpaqueId("era"),
              centerId = centerId,
              requestId = req.requestId,
              studentId = req.studentId,
              courseId = req.courseId,
              oldStatus = req.status,
              newStatus = EnrollmentRequestStatus.CANCELLED,
              note = reason.trim(),
              performedBy = actor,
              createdAtEpochMs = nowEpochMs,
            ),
          )
          if (canManage && actingStudentId == null) {
            val course = coreDao.getCourse(centerId, req.courseId)?.toDomain()
            requestDao.insertNotification(
              SectionNotificationEntity(
                notificationId = generateOpaqueId("ntf"),
                centerId = centerId,
                section = NotificationSection.ENROLLMENT_REQUESTS,
                recipientRole = UserRole.STUDENT,
                recipientEntityId = req.studentId,
                relatedRequestId = req.requestId,
                titleAr = "تم إلغاء طلب التسجيل في ${course?.title?.ar.orEmpty()}",
                titleTr = "${course?.title?.tr.orEmpty()} kayıt talebi iptal edildi",
                bodyAr = reason.trim().ifBlank { "تم إلغاء الطلب من قبل الإدارة." },
                bodyTr = reason.trim().ifBlank { "Talep yönetim tarafından iptal edildi." },
                isRead = false,
                createdAtEpochMs = nowEpochMs,
              ),
            )
          }
          updated.toDomain()
        }
      }
    }

  suspend fun markSectionNotificationRead(centerId: String, notificationId: String) {
    requestDao.markNotificationRead(centerId, notificationId)
  }

  suspend fun markAllSectionNotificationsRead(
    centerId: String,
    role: UserRole,
    recipientEntityId: String?,
  ) {
    requestDao.markAllSectionNotificationsRead(
      centerId = centerId,
      section = NotificationSection.ENROLLMENT_REQUESTS,
      role = role,
      recipientEntityId = recipientEntityId,
    )
  }
}
