package com.example.data.local

import com.example.model.Academy
import com.example.model.AcademyAttendanceLog
import com.example.model.AcademyMessage
import com.example.model.AcademyStory
import com.example.model.Achievement
import com.example.model.AttendanceAuditLog
import com.example.model.AttendanceRecord
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.CoachAssignmentHistory
import com.example.model.Course
import com.example.model.CourseEnrollmentRequest
import com.example.model.Enrollment
import com.example.model.EnrollmentRequestAudit
import com.example.model.FinancialTransaction
import com.example.model.GeneralAttendanceStatus
import com.example.model.Manager
import com.example.model.QrTokenRecord
import com.example.model.ScheduleSession
import com.example.model.SectionNotification
import com.example.model.StoryPublishingSettings
import com.example.model.Student
import com.example.model.Subscription
import com.example.model.SubscriptionRenewal
import com.example.model.TrainingGroup
import com.example.model.TransactionAuditLog
import com.example.model.User
import com.example.model.UserRole

fun AcademyEntity.toDomain(): Academy =
  Academy(
    centerId = centerId,
    nameAr = nameAr,
    nameTr = nameTr,
    taglineAr = taglineAr,
    taglineTr = taglineTr,
    cityAr = cityAr,
    cityTr = cityTr,
    phone = phone,
    currencySymbol = currencySymbol,
    logoPreset = logoPreset,
    customLogoUri = customLogoUri,
  )

fun Academy.toEntity(): AcademyEntity =
  AcademyEntity(
    centerId = centerId,
    nameAr = nameAr,
    nameTr = nameTr,
    taglineAr = taglineAr,
    taglineTr = taglineTr,
    cityAr = cityAr,
    cityTr = cityTr,
    phone = phone,
    currencySymbol = currencySymbol,
    logoPreset = logoPreset,
    customLogoUri = customLogoUri,
  )

fun UserEntity.toDomain(): User =
  User(
    userId = userId,
    centerId = centerId,
    role = role,
    displayName = BilingualText(displayNameAr, displayNameTr),
    username = username,
    mustChangePassword = mustChangePassword,
    email = email,
    linkedEntityId = linkedEntityId,
  )

fun User.toEntity(): UserEntity =
  UserEntity(
    userId = userId,
    centerId = centerId,
    role = role,
    displayNameAr = displayName.ar,
    displayNameTr = displayName.tr,
    username = username,
    passwordHash = "",
    passwordSalt = "",
    mustChangePassword = mustChangePassword,
    email = email,
    linkedEntityId = linkedEntityId,
  )

fun ManagerEntity.toDomain(): Manager =
  Manager(
    managerId = managerId,
    userId = userId,
    centerId = centerId,
    name = BilingualText(nameAr, nameTr),
    phone = phone,
    title = BilingualText(titleAr, titleTr),
  )

fun Manager.toEntity(): ManagerEntity =
  ManagerEntity(
    managerId = managerId,
    userId = userId,
    centerId = centerId,
    nameAr = name.ar,
    nameTr = name.tr,
    phone = phone,
    titleAr = title.ar,
    titleTr = title.tr,
  )

fun CoachEntity.toDomain(linkedUser: User? = null): Coach =
  Coach(
    coachId = coachId,
    centerId = centerId,
    userId = userId,
    name = BilingualText(nameAr, nameTr),
    specialty = specialty,
    phone = phone,
    username = linkedUser?.username,
    photoUri = photoUri,
    email = email,
    nationalId = nationalId,
    notes = notes,
    status = status,
    mustChangePassword = linkedUser?.mustChangePassword ?: false,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun Coach.toEntity(): CoachEntity =
  CoachEntity(
    coachId = coachId,
    centerId = centerId,
    userId = userId,
    nameAr = name.ar,
    nameTr = name.tr,
    specialty = specialty,
    phone = phone,
    photoUri = photoUri,
    email = email,
    nationalId = nationalId,
    notes = notes,
    status = status,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun StudentEntity.toDomain(): Student =
  Student(
    studentId = studentId,
    centerId = centerId,
    userId = userId,
    name = BilingualText(nameAr, nameTr),
    fatherName = fatherName,
    motherName = motherName,
    birthDateIso = birthDateIso,
    gender = gender,
    nationalId = nationalId,
    nationality = nationality,
    photoUri = photoUri,
    phone = phone,
    secondaryPhone = secondaryPhone,
    email = email,
    country = country,
    city = city,
    district = district,
    streetAddress = streetAddress,
    guardianName = guardianName,
    guardianRelation = guardianRelation,
    guardianPhone = guardianPhone,
    emergencyContactName = emergencyContactName,
    emergencyContactPhone = emergencyContactPhone,
    guardianConsentConfirmed = guardianConsentConfirmed,
    age = age,
    beltOrLevel = BilingualText(beltOrLevelAr, beltOrLevelTr),
    primaryCoachId = primaryCoachId,
    trainingStartDateIso = trainingStartDateIso,
    priorSportsExperience = priorSportsExperience,
    athleticGoalsNotes = athleticGoalsNotes,
    attendanceRate = attendanceRate,
    isActive = isActive,
  )

fun Student.toEntity(): StudentEntity =
  StudentEntity(
    studentId = studentId,
    centerId = centerId,
    userId = userId,
    nameAr = name.ar,
    nameTr = name.tr,
    fatherName = fatherName,
    motherName = motherName,
    birthDateIso = birthDateIso,
    gender = gender,
    nationalId = nationalId,
    nationality = nationality,
    photoUri = photoUri,
    phone = phone,
    secondaryPhone = secondaryPhone,
    email = email,
    country = country,
    city = city,
    district = district,
    streetAddress = streetAddress,
    guardianName = guardianName,
    guardianRelation = guardianRelation,
    guardianPhone = guardianPhone,
    emergencyContactName = emergencyContactName,
    emergencyContactPhone = emergencyContactPhone,
    guardianConsentConfirmed = guardianConsentConfirmed,
    age = age,
    beltOrLevelAr = beltOrLevel.ar,
    beltOrLevelTr = beltOrLevel.tr,
    primaryCoachId = primaryCoachId,
    trainingStartDateIso = trainingStartDateIso,
    priorSportsExperience = priorSportsExperience,
    athleticGoalsNotes = athleticGoalsNotes,
    attendanceRate = attendanceRate,
    isActive = isActive,
  )

fun CourseEntity.toDomain(): Course =
  Course(
    courseId = courseId,
    centerId = centerId,
    title = BilingualText(titleAr, titleTr),
    discipline = discipline,
    coachId = coachId.orEmpty(),
    level = BilingualText(levelAr, levelTr),
    scheduleSummary = BilingualText(scheduleSummaryAr, scheduleSummaryTr),
    capacity = capacity,
    monthlyPrice = monthlyPrice,
    description = BilingualText(descriptionAr, descriptionTr),
    imageUri = imageUri,
    durationMonths = durationMonths.coerceAtLeast(1),
    ageGroup = BilingualText(ageGroupAr, ageGroupTr),
    specializationId = specializationId,
    ageCategoryId = ageCategoryId,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    status = status,
    isPublishedForEnrollment = isPublishedForEnrollment,
    allowWaitlist = allowWaitlist,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun Course.toEntity(): CourseEntity =
  CourseEntity(
    courseId = courseId,
    centerId = centerId,
    titleAr = title.ar,
    titleTr = title.tr,
    discipline = discipline,
    coachId = coachId.trim().ifBlank { null },
    levelAr = level.ar,
    levelTr = level.tr,
    scheduleSummaryAr = scheduleSummary.ar,
    scheduleSummaryTr = scheduleSummary.tr,
    capacity = capacity,
    monthlyPrice = monthlyPrice,
    descriptionAr = description.ar,
    descriptionTr = description.tr,
    imageUri = imageUri,
    durationMonths = durationMonths.coerceAtLeast(1),
    ageGroupAr = ageGroup.ar,
    ageGroupTr = ageGroup.tr,
    specializationId = specializationId?.trim()?.ifBlank { null },
    ageCategoryId = ageCategoryId?.trim()?.ifBlank { null },
    startDateIso = startDateIso.trim(),
    endDateIso = endDateIso.trim(),
    status = status,
    isPublishedForEnrollment = isPublishedForEnrollment,
    allowWaitlist = allowWaitlist,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun TrainingGroupEntity.toDomain(): TrainingGroup =
  TrainingGroup(
    groupId = groupId,
    centerId = centerId,
    courseId = courseId,
    coachId = coachId,
    name = BilingualText(nameAr, nameTr),
    scheduleSummary = BilingualText(scheduleSummaryAr, scheduleSummaryTr),
    capacity = capacity,
  )

fun TrainingGroup.toEntity(): TrainingGroupEntity =
  TrainingGroupEntity(
    groupId = groupId,
    centerId = centerId,
    courseId = courseId,
    coachId = coachId,
    nameAr = name.ar,
    nameTr = name.tr,
    scheduleSummaryAr = scheduleSummary.ar,
    scheduleSummaryTr = scheduleSummary.tr,
    capacity = capacity,
  )

fun EnrollmentEntity.toDomain(): Enrollment =
  Enrollment(
    enrollmentId = enrollmentId,
    centerId = centerId,
    studentId = studentId,
    courseId = courseId,
    groupId = groupId,
    status = status,
    enrolledAtEpochMs = enrolledAtEpochMs,
  )

fun Enrollment.toEntity(): EnrollmentEntity =
  EnrollmentEntity(
    enrollmentId = enrollmentId,
    centerId = centerId,
    studentId = studentId,
    courseId = courseId,
    groupId = groupId,
    status = status,
    enrolledAtEpochMs = enrolledAtEpochMs,
  )

fun ScheduleSessionEntity.toDomain(): ScheduleSession =
  ScheduleSession(
    sessionId = sessionId,
    centerId = centerId,
    courseId = courseId,
    groupId = groupId,
    coachId = coachId,
    dayIndex = dayIndex,
    timeRange = timeRange,
    hall = BilingualText(hallAr, hallTr),
  )

fun ScheduleSession.toEntity(): ScheduleSessionEntity =
  ScheduleSessionEntity(
    sessionId = sessionId,
    centerId = centerId,
    courseId = courseId,
    groupId = groupId,
    coachId = coachId,
    dayIndex = dayIndex,
    timeRange = timeRange,
    hallAr = hall.ar,
    hallTr = hall.tr,
  )

fun AttendanceRecordEntity.toDomain(): AttendanceRecord =
  AttendanceRecord(
    recordId = recordId,
    centerId = centerId,
    studentId = studentId,
    courseId = courseId,
    sessionId = sessionId,
    dateIso = dateIso,
    status = status,
    checkInTime = checkInTime,
    checkOutTime = checkOutTime,
    studentNameSnapshot = BilingualText(studentNameSnapshotAr, studentNameSnapshotTr),
    courseTitleSnapshot = BilingualText(courseTitleSnapshotAr, courseTitleSnapshotTr),
    recordedAtEpochMs = recordedAtEpochMs,
    groupId = groupId,
    enrollmentId = enrollmentId,
    qrTokenId = qrTokenId,
    recordedByUserId = recordedByUserId,
    recordedByRole = recordedByRole,
    originalRecordedAtEpochMs = originalRecordedAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    updatedBy = updatedBy,
    correctionReason = correctionReason,
    dedupeKey = dedupeKey,
  )

fun AttendanceRecord.toEntity(): AttendanceRecordEntity =
  AttendanceRecordEntity(
    recordId = recordId,
    centerId = centerId,
    studentId = studentId,
    courseId = courseId,
    sessionId = sessionId,
    dateIso = dateIso,
    status = status,
    checkInTime = checkInTime,
    checkOutTime = checkOutTime,
    studentNameSnapshotAr = studentNameSnapshot.ar,
    studentNameSnapshotTr = studentNameSnapshot.tr,
    courseTitleSnapshotAr = courseTitleSnapshot.ar,
    courseTitleSnapshotTr = courseTitleSnapshot.tr,
    recordedAtEpochMs = recordedAtEpochMs,
    groupId = groupId,
    enrollmentId = enrollmentId,
    qrTokenId = qrTokenId,
    recordedByUserId = recordedByUserId,
    recordedByRole = recordedByRole,
    originalRecordedAtEpochMs = originalRecordedAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    updatedBy = updatedBy,
    correctionReason = correctionReason,
    dedupeKey = dedupeKey,
  )

fun SubscriptionEntity.toDomain(): Subscription =
  Subscription(
    subscriptionId = subscriptionId,
    centerId = centerId,
    studentId = studentId,
    courseId = courseId,
    enrollmentId = enrollmentId,
    planTitle = BilingualText(planTitleAr, planTitleTr),
    durationMonths = durationMonths,
    amount = amount,
    paidAmount = paidAmount,
    remainingAmount = remainingAmount,
    currencySymbol = currencySymbol,
    paymentMethod = paymentMethod,
    notes = notes,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    startDateEpochMs = startDateEpochMs,
    endDateEpochMs = endDateEpochMs,
    daysRemaining = daysRemaining,
    status = status,
    studentNameSnapshot = BilingualText(studentNameSnapshotAr, studentNameSnapshotTr),
    freezeStartDateIso = freezeStartDateIso,
    freezeEndDateIso = freezeEndDateIso,
    freezeReason = freezeReason,
    suspendedAtIso = suspendedAtIso,
    suspendReason = suspendReason,
    legacyPaidOffset = legacyPaidOffset,
    createdAtEpochMs = createdAtEpochMs,
  )

fun Subscription.toEntity(): SubscriptionEntity =
  SubscriptionEntity(
    subscriptionId = subscriptionId,
    centerId = centerId,
    studentId = studentId,
    courseId = courseId,
    enrollmentId = enrollmentId,
    planTitleAr = planTitle.ar,
    planTitleTr = planTitle.tr,
    durationMonths = durationMonths,
    amount = amount,
    paidAmount = paidAmount,
    remainingAmount = remainingAmount,
    currencySymbol = currencySymbol,
    paymentMethod = paymentMethod,
    notes = notes,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    startDateEpochMs = startDateEpochMs,
    endDateEpochMs = endDateEpochMs,
    daysRemaining = daysRemaining,
    status = status,
    studentNameSnapshotAr = studentNameSnapshot.ar,
    studentNameSnapshotTr = studentNameSnapshot.tr,
    freezeStartDateIso = freezeStartDateIso,
    freezeEndDateIso = freezeEndDateIso,
    freezeReason = freezeReason,
    suspendedAtIso = suspendedAtIso,
    suspendReason = suspendReason,
    legacyPaidOffset = legacyPaidOffset,
    createdAtEpochMs = createdAtEpochMs,
  )

fun FinancialTransactionEntity.toDomain(): FinancialTransaction =
  FinancialTransaction(
    transactionId = transactionId,
    centerId = centerId,
    studentId = studentId,
    subscriptionId = subscriptionId,
    courseId = courseId,
    enrollmentId = enrollmentId,
    title = BilingualText(titleAr, titleTr),
    category = BilingualText(categoryAr, categoryTr),
    type = type,
    status = status,
    amount = amount,
    currencySymbol = currencySymbol,
    paymentMethod = paymentMethod,
    notes = notes,
    dateLabel = BilingualText(dateLabelAr, dateLabelTr),
    receivedDateIso = receivedDateIso,
    occurredAtEpochMs = occurredAtEpochMs,
    receivedAtEpochMs = receivedAtEpochMs,
    studentNameSnapshot =
      if (studentNameSnapshotAr != null && studentNameSnapshotTr != null) {
        BilingualText(studentNameSnapshotAr, studentNameSnapshotTr)
      } else {
        null
      },
    sourceTransactionId = sourceTransactionId,
    voidReason = voidReason,
    voidedAtEpochMs = voidedAtEpochMs,
    voidedBy = voidedBy,
    updatedAtEpochMs = updatedAtEpochMs,
    updatedBy = updatedBy,
  )

fun FinancialTransaction.toEntity(): FinancialTransactionEntity =
  FinancialTransactionEntity(
    transactionId = transactionId,
    centerId = centerId,
    studentId = studentId,
    subscriptionId = subscriptionId,
    courseId = courseId,
    enrollmentId = enrollmentId,
    titleAr = title.ar,
    titleTr = title.tr,
    categoryAr = category.ar,
    categoryTr = category.tr,
    type = type,
    status = status,
    amount = amount,
    currencySymbol = currencySymbol,
    paymentMethod = paymentMethod,
    notes = notes,
    dateLabelAr = dateLabel.ar,
    dateLabelTr = dateLabel.tr,
    receivedDateIso = receivedDateIso,
    occurredAtEpochMs = occurredAtEpochMs,
    receivedAtEpochMs = receivedAtEpochMs,
    studentNameSnapshotAr = studentNameSnapshot?.ar,
    studentNameSnapshotTr = studentNameSnapshot?.tr,
    sourceTransactionId = sourceTransactionId,
    voidReason = voidReason,
    voidedAtEpochMs = voidedAtEpochMs,
    voidedBy = voidedBy,
    updatedAtEpochMs = updatedAtEpochMs,
    updatedBy = updatedBy,
  )

fun SubscriptionRenewalEntity.toDomain(): SubscriptionRenewal =
  SubscriptionRenewal(
    renewalId = renewalId,
    centerId = centerId,
    subscriptionId = subscriptionId,
    studentId = studentId,
    courseId = courseId,
    enrollmentId = enrollmentId,
    renewalType = renewalType,
    durationMonths = durationMonths,
    amount = amount,
    paidAmount = paidAmount,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    paymentMethod = paymentMethod,
    reasonOrNotes = reasonOrNotes,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun SubscriptionRenewal.toEntity(): SubscriptionRenewalEntity =
  SubscriptionRenewalEntity(
    renewalId = renewalId,
    centerId = centerId,
    subscriptionId = subscriptionId,
    studentId = studentId,
    courseId = courseId,
    enrollmentId = enrollmentId,
    renewalType = renewalType,
    durationMonths = durationMonths,
    amount = amount,
    paidAmount = paidAmount,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    paymentMethod = paymentMethod,
    reasonOrNotes = reasonOrNotes,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun TransactionAuditLogEntity.toDomain(): TransactionAuditLog =
  TransactionAuditLog(
    auditId = auditId,
    centerId = centerId,
    transactionId = transactionId,
    subscriptionId = subscriptionId,
    actionType = actionType,
    oldAmount = oldAmount,
    newAmount = newAmount,
    oldDateIso = oldDateIso,
    newDateIso = newDateIso,
    oldMethod = oldMethod,
    newMethod = newMethod,
    oldStatus = oldStatus,
    newStatus = newStatus,
    reason = reason,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun TransactionAuditLog.toEntity(): TransactionAuditLogEntity =
  TransactionAuditLogEntity(
    auditId = auditId,
    centerId = centerId,
    transactionId = transactionId,
    subscriptionId = subscriptionId,
    actionType = actionType,
    oldAmount = oldAmount,
    newAmount = newAmount,
    oldDateIso = oldDateIso,
    newDateIso = newDateIso,
    oldMethod = oldMethod,
    newMethod = newMethod,
    oldStatus = oldStatus,
    newStatus = newStatus,
    reason = reason,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun AcademyMessageEntity.toDomain(): AcademyMessage =
  AcademyMessage(
    id = id,
    centerId = centerId,
    sender = BilingualText(senderAr, senderTr),
    roleLabel = BilingualText(roleLabelAr, roleLabelTr),
    subject = BilingualText(subjectAr, subjectTr),
    preview = BilingualText(previewAr, previewTr),
    timeLabel = BilingualText(timeLabelAr, timeLabelTr),
    isAnnouncement = isAnnouncement,
    unread = unread,
    senderUserId = senderUserId,
    senderRole = senderRole,
    targetType = targetType,
    groupId = groupId,
    courseId = courseId,
    recipientCount = recipientCount,
    status = status,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    deletedAtEpochMs = deletedAtEpochMs,
  )

fun AcademyMessage.toEntity(
  createdAtEpochMs: Long = this.createdAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
): AcademyMessageEntity =
  AcademyMessageEntity(
    id = id,
    centerId = centerId,
    senderAr = sender.ar,
    senderTr = sender.tr,
    roleLabelAr = roleLabel.ar,
    roleLabelTr = roleLabel.tr,
    subjectAr = subject.ar,
    subjectTr = subject.tr,
    previewAr = preview.ar,
    previewTr = preview.tr,
    timeLabelAr = timeLabel.ar,
    timeLabelTr = timeLabel.tr,
    isAnnouncement = isAnnouncement,
    unread = unread,
    createdAtEpochMs = createdAtEpochMs,
    senderUserId = senderUserId,
    senderRole = senderRole,
    targetType = targetType,
    groupId = groupId,
    courseId = courseId,
    recipientCount = recipientCount,
    status = status,
    updatedAtEpochMs = updatedAtEpochMs,
    deletedAtEpochMs = deletedAtEpochMs,
  )

fun MessageRecipientEntity.toDomain(): com.example.model.MessageRecipientRecord =
  com.example.model.MessageRecipientRecord(
    recipientRecordId = recipientRecordId,
    centerId = centerId,
    messageId = messageId,
    recipientType = recipientType,
    recipientId = recipientId,
    recipientNameSnapshot = BilingualText(recipientNameSnapshotAr, recipientNameSnapshotTr),
    isRead = isRead,
    readAtEpochMs = readAtEpochMs,
  )

fun com.example.model.MessageRecipientRecord.toEntity(): MessageRecipientEntity =
  MessageRecipientEntity(
    recipientRecordId = recipientRecordId,
    centerId = centerId,
    messageId = messageId,
    recipientType = recipientType,
    recipientId = recipientId,
    recipientNameSnapshotAr = recipientNameSnapshot.ar,
    recipientNameSnapshotTr = recipientNameSnapshot.tr,
    isRead = isRead,
    readAtEpochMs = readAtEpochMs,
  )

fun MessageAuditLogEntity.toDomain(): com.example.model.MessageAuditLog =
  com.example.model.MessageAuditLog(
    auditId = auditId,
    centerId = centerId,
    messageId = messageId,
    actionType = actionType,
    oldTitle = oldTitle,
    newTitle = newTitle,
    oldBody = oldBody,
    newBody = newBody,
    reason = reason,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun com.example.model.MessageAuditLog.toEntity(): MessageAuditLogEntity =
  MessageAuditLogEntity(
    auditId = auditId,
    centerId = centerId,
    messageId = messageId,
    actionType = actionType,
    oldTitle = oldTitle,
    newTitle = newTitle,
    oldBody = oldBody,
    newBody = newBody,
    reason = reason,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun AchievementEntity.toDomain(): Achievement =
  Achievement(
    id = id,
    centerId = centerId,
    studentId = studentId,
    title = BilingualText(titleAr, titleTr),
    recipient = BilingualText(recipientAr, recipientTr),
    description = BilingualText(descriptionAr, descriptionTr),
    dateLabel = BilingualText(dateLabelAr, dateLabelTr),
    discipline = discipline,
    isStudentEarned = isStudentEarned,
    publishStatus = publishStatus,
    publishedDateIso = publishedDateIso,
    imageUri = imageUri,
    createdByUserId = createdByUserId,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    archivedAtEpochMs = archivedAtEpochMs,
  )

fun Achievement.toEntity(): AchievementEntity =
  AchievementEntity(
    id = id,
    centerId = centerId,
    studentId = studentId,
    titleAr = title.ar,
    titleTr = title.tr,
    recipientAr = recipient.ar,
    recipientTr = recipient.tr,
    descriptionAr = description.ar,
    descriptionTr = description.tr,
    dateLabelAr = dateLabel.ar,
    dateLabelTr = dateLabel.tr,
    discipline = discipline,
    isStudentEarned = isStudentEarned,
    publishStatus = publishStatus,
    publishedDateIso = publishedDateIso,
    imageUri = imageUri,
    createdByUserId = createdByUserId,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    archivedAtEpochMs = archivedAtEpochMs,
  )

fun AcademyStoryEntity.toDomain(): AcademyStory =
  AcademyStory(
    id = id,
    centerId = centerId,
    title = BilingualText(titleAr, titleTr),
    subtitle = BilingualText(subtitleAr, subtitleTr),
    body = BilingualText(bodyAr, bodyTr),
    tag = BilingualText(tagAr, tagTr),
    dateLabel = BilingualText(dateLabelAr, dateLabelTr),
    useGymHeroImage = useGymHeroImage,
    imageUri = imageUri,
    status = status,
    publishedDateIso = publishedDateIso,
    expiresAtDateIso = expiresAtDateIso,
    expiresAtEpochMs = expiresAtEpochMs,
    achievementId = achievementId,
    authorRole =
      runCatching { UserRole.valueOf(authorRole) }.getOrDefault(UserRole.MANAGER),
    authorDisplayName = authorDisplayName,
    createdByUserId = createdByUserId,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    archivedAtEpochMs = archivedAtEpochMs,
  )

fun AcademyStory.toEntity(): AcademyStoryEntity =
  AcademyStoryEntity(
    id = id,
    centerId = centerId,
    titleAr = title.ar,
    titleTr = title.tr,
    subtitleAr = subtitle.ar,
    subtitleTr = subtitle.tr,
    bodyAr = body.ar,
    bodyTr = body.tr,
    tagAr = tag.ar,
    tagTr = tag.tr,
    dateLabelAr = dateLabel.ar,
    dateLabelTr = dateLabel.tr,
    useGymHeroImage = useGymHeroImage,
    imageUri = imageUri,
    status = status,
    publishedDateIso = publishedDateIso,
    expiresAtDateIso = expiresAtDateIso,
    expiresAtEpochMs = expiresAtEpochMs,
    achievementId = achievementId,
    authorRole = authorRole.name,
    authorDisplayName = authorDisplayName,
    createdByUserId = createdByUserId,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    archivedAtEpochMs = archivedAtEpochMs,
  )

fun StoryPublishingSettingsEntity.toDomain(): StoryPublishingSettings =
  StoryPublishingSettings(
    centerId = centerId,
    coachMode = coachMode,
    studentMode = studentMode,
    updatedByUserId = updatedByUserId,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun StoryPublishingSettings.toEntity(): StoryPublishingSettingsEntity =
  StoryPublishingSettingsEntity(
    centerId = centerId,
    coachMode = coachMode,
    studentMode = studentMode,
    updatedByUserId = updatedByUserId,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun QrTokenEntity.toDomain(): QrTokenRecord =
  QrTokenRecord(
    tokenId = tokenId,
    centerId = centerId,
    tokenType = tokenType,
    tokenHash = tokenHash,
    status = status,
    courseId = courseId,
    sessionId = sessionId,
    issuedAtEpochMs = issuedAtEpochMs,
    revokedAtEpochMs = revokedAtEpochMs,
    issuedBy = issuedBy,
  )

fun AcademyAttendanceEntity.toDomain(): AcademyAttendanceLog =
  AcademyAttendanceLog(
    attendanceId = attendanceId,
    centerId = centerId,
    studentId = studentId,
    enrollmentId = enrollmentId,
    courseId = courseId,
    sessionId = sessionId,
    dateIso = dateIso,
    checkInTime = checkInTime,
    checkInEpochMs = checkInEpochMs,
    checkOutTime = checkOutTime,
    checkOutEpochMs = checkOutEpochMs,
    status = status,
    studentNameSnapshot = BilingualText(studentNameSnapshotAr, studentNameSnapshotTr),
    courseNameSnapshot =
      if (courseNameSnapshotAr != null && courseNameSnapshotTr != null) {
        BilingualText(courseNameSnapshotAr, courseNameSnapshotTr)
      } else {
        null
      },
    checkInTokenId = checkInTokenId,
    checkOutTokenId = checkOutTokenId,
    updatedAtEpochMs = updatedAtEpochMs,
    updatedBy = updatedBy,
    correctionReason = correctionReason,
  )

fun AcademyAttendanceLog.toEntity(): AcademyAttendanceEntity =
  AcademyAttendanceEntity(
    attendanceId = attendanceId,
    centerId = centerId,
    studentId = studentId,
    enrollmentId = enrollmentId,
    courseId = courseId,
    sessionId = sessionId,
    dateIso = dateIso,
    checkInTime = checkInTime,
    checkInEpochMs = checkInEpochMs,
    checkOutTime = checkOutTime,
    checkOutEpochMs = checkOutEpochMs,
    status = status,
    studentNameSnapshotAr = studentNameSnapshot.ar,
    studentNameSnapshotTr = studentNameSnapshot.tr,
    courseNameSnapshotAr = courseNameSnapshot?.ar,
    courseNameSnapshotTr = courseNameSnapshot?.tr,
    checkInTokenId = checkInTokenId,
    checkOutTokenId = checkOutTokenId,
    openLockKey = if (status == GeneralAttendanceStatus.OPEN) "$centerId:$studentId" else null,
    updatedAtEpochMs = updatedAtEpochMs,
    updatedBy = updatedBy,
    correctionReason = correctionReason,
  )

fun AttendanceAuditLogEntity.toDomain(): AttendanceAuditLog =
  AttendanceAuditLog(
    auditId = auditId,
    centerId = centerId,
    attendanceId = attendanceId,
    studentId = studentId,
    scope = scope,
    actionType = actionType,
    oldStatus = oldStatus,
    newStatus = newStatus,
    oldCheckInTime = oldCheckInTime,
    newCheckInTime = newCheckInTime,
    oldCheckOutTime = oldCheckOutTime,
    newCheckOutTime = newCheckOutTime,
    reason = reason,
    performedBy = performedBy,
    performedByRole = performedByRole,
    originalTime = originalTime,
    createdAtEpochMs = createdAtEpochMs,
  )

fun AttendanceSettingsEntity.toDomain(): com.example.model.AttendanceSettings =
  com.example.model.AttendanceSettings(
    centerId = centerId,
    courseAttendanceEnabled = courseAttendanceEnabled,
    courseQrEnabled = courseQrEnabled,
    coachCanRecordCourseAttendance = coachCanRecordCourseAttendance,
    coachCanEditCourseAttendance = coachCanEditCourseAttendance,
    lateGraceMinutes = lateGraceMinutes,
    updatedBy = updatedBy,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun com.example.model.AttendanceSettings.toEntity(): AttendanceSettingsEntity =
  AttendanceSettingsEntity(
    centerId = centerId,
    courseAttendanceEnabled = courseAttendanceEnabled,
    courseQrEnabled = courseQrEnabled,
    coachCanRecordCourseAttendance = coachCanRecordCourseAttendance,
    coachCanEditCourseAttendance = coachCanEditCourseAttendance,
    lateGraceMinutes = lateGraceMinutes,
    updatedBy = updatedBy,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun StudentNoteEntity.toDomain(): com.example.model.StudentNote =
  com.example.model.StudentNote(
    noteId = noteId,
    centerId = centerId,
    studentId = studentId,
    title = title,
    details = details,
    authorUserId = authorUserId,
    authorName = authorName,
    authorRole = authorRole,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    updatedByName = updatedByName,
    updatedByRole = updatedByRole,
    visibleToStudent = visibleToStudent,
  )

fun StudentNoteAuditLogEntity.toDomain(): com.example.model.StudentNoteAuditLog =
  com.example.model.StudentNoteAuditLog(
    auditId = auditId,
    centerId = centerId,
    noteId = noteId,
    studentId = studentId,
    oldTitle = oldTitle,
    newTitle = newTitle,
    oldDetails = oldDetails,
    newDetails = newDetails,
    reason = reason,
    editedByUserId = editedByUserId,
    editedByName = editedByName,
    editedByRole = editedByRole,
    editedAtEpochMs = editedAtEpochMs,
  )

fun CoachAssignmentHistoryEntity.toDomain(): CoachAssignmentHistory =
  CoachAssignmentHistory(
    historyId = historyId,
    centerId = centerId,
    targetType = targetType,
    targetId = targetId,
    previousCoachId = previousCoachId,
    newCoachId = newCoachId,
    reason = reason,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun CoachAssignmentHistory.toEntity(): CoachAssignmentHistoryEntity =
  CoachAssignmentHistoryEntity(
    historyId = historyId,
    centerId = centerId,
    targetType = targetType,
    targetId = targetId,
    previousCoachId = previousCoachId,
    newCoachId = newCoachId,
    reason = reason,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun CourseEnrollmentRequestEntity.toDomain(): CourseEnrollmentRequest =
  CourseEnrollmentRequest(
    requestId = requestId,
    centerId = centerId,
    studentId = studentId,
    courseId = courseId,
    groupId = groupId,
    status = status,
    studentNote = studentNote,
    adminNote = adminNote,
    rejectionReason = rejectionReason,
    submittedAtEpochMs = submittedAtEpochMs,
    reviewedAtEpochMs = reviewedAtEpochMs,
    reviewedBy = reviewedBy,
    resultingEnrollmentId = resultingEnrollmentId,
    resultingSubscriptionId = resultingSubscriptionId,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun CourseEnrollmentRequest.toEntity(): CourseEnrollmentRequestEntity =
  CourseEnrollmentRequestEntity(
    requestId = requestId,
    centerId = centerId,
    studentId = studentId,
    courseId = courseId,
    groupId = groupId,
    status = status,
    studentNote = studentNote,
    adminNote = adminNote,
    rejectionReason = rejectionReason,
    submittedAtEpochMs = submittedAtEpochMs,
    reviewedAtEpochMs = reviewedAtEpochMs,
    reviewedBy = reviewedBy,
    resultingEnrollmentId = resultingEnrollmentId,
    resultingSubscriptionId = resultingSubscriptionId,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun EnrollmentRequestAuditEntity.toDomain(): EnrollmentRequestAudit =
  EnrollmentRequestAudit(
    auditId = auditId,
    centerId = centerId,
    requestId = requestId,
    studentId = studentId,
    courseId = courseId,
    oldStatus = oldStatus,
    newStatus = newStatus,
    note = note,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun EnrollmentRequestAudit.toEntity(): EnrollmentRequestAuditEntity =
  EnrollmentRequestAuditEntity(
    auditId = auditId,
    centerId = centerId,
    requestId = requestId,
    studentId = studentId,
    courseId = courseId,
    oldStatus = oldStatus,
    newStatus = newStatus,
    note = note,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun SectionNotificationEntity.toDomain(): SectionNotification =
  SectionNotification(
    notificationId = notificationId,
    centerId = centerId,
    section = section,
    recipientRole = recipientRole,
    recipientEntityId = recipientEntityId,
    relatedRequestId = relatedRequestId,
    title = BilingualText(titleAr, titleTr),
    body = BilingualText(bodyAr, bodyTr),
    isRead = isRead,
    createdAtEpochMs = createdAtEpochMs,
  )

fun SectionNotification.toEntity(): SectionNotificationEntity =
  SectionNotificationEntity(
    notificationId = notificationId,
    centerId = centerId,
    section = section,
    recipientRole = recipientRole,
    recipientEntityId = recipientEntityId,
    relatedRequestId = relatedRequestId,
    titleAr = title.ar,
    titleTr = title.tr,
    bodyAr = body.ar,
    bodyTr = body.tr,
    isRead = isRead,
    createdAtEpochMs = createdAtEpochMs,
  )

fun SpecializationEntity.toDomain(): com.example.model.Specialization =
  com.example.model.Specialization(
    specializationId = specializationId,
    centerId = centerId,
    name = BilingualText(nameAr, nameTr),
    legacyDiscipline = legacyDiscipline,
    status = status,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun com.example.model.Specialization.toEntity(): SpecializationEntity =
  SpecializationEntity(
    specializationId = specializationId,
    centerId = centerId,
    nameAr = name.ar,
    nameTr = name.tr,
    legacyDiscipline = legacyDiscipline,
    status = status,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun CoachSpecializationEntity.toDomain(): com.example.model.CoachSpecializationLink =
  com.example.model.CoachSpecializationLink(
    centerId = centerId,
    coachId = coachId,
    specializationId = specializationId,
    createdAtEpochMs = createdAtEpochMs,
  )

fun AgeCategoryEntity.toDomain(): com.example.model.AgeCategory =
  com.example.model.AgeCategory(
    ageCategoryId = ageCategoryId,
    centerId = centerId,
    name = BilingualText(nameAr, nameTr),
    minAge = minAge,
    maxAge = maxAge,
    status = status,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun com.example.model.AgeCategory.toEntity(): AgeCategoryEntity =
  AgeCategoryEntity(
    ageCategoryId = ageCategoryId,
    centerId = centerId,
    nameAr = name.ar,
    nameTr = name.tr,
    minAge = minAge,
    maxAge = maxAge,
    status = status,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun WeeklyScheduleSlotEntity.toDomain(): com.example.model.WeeklyScheduleSlot =
  com.example.model.WeeklyScheduleSlot(
    slotId = slotId,
    centerId = centerId,
    courseId = courseId,
    groupId = groupId,
    coachId = coachId,
    dayIndex = dayIndex,
    startMinuteOfDay = startMinuteOfDay,
    endMinuteOfDay = endMinuteOfDay,
    hall = BilingualText(hallAr, hallTr),
    effectiveStartDateIso = effectiveStartDateIso,
    effectiveEndDateIso = effectiveEndDateIso,
    isActive = isActive,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun com.example.model.WeeklyScheduleSlot.toEntity(): WeeklyScheduleSlotEntity =
  WeeklyScheduleSlotEntity(
    slotId = slotId,
    centerId = centerId,
    courseId = courseId,
    groupId = groupId,
    coachId = coachId,
    dayIndex = dayIndex,
    startMinuteOfDay = startMinuteOfDay,
    endMinuteOfDay = endMinuteOfDay,
    hallAr = hall.ar,
    hallTr = hall.tr,
    effectiveStartDateIso = effectiveStartDateIso,
    effectiveEndDateIso = effectiveEndDateIso,
    isActive = isActive,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun ScheduleChangeLogEntity.toDomain(): com.example.model.ScheduleChangeLog =
  com.example.model.ScheduleChangeLog(
    logId = logId,
    centerId = centerId,
    courseId = courseId,
    slotId = slotId,
    actualSessionId = actualSessionId,
    actionType = actionType,
    summary = summary,
    reason = reason,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun ActualClassSessionEntity.toDomain(): com.example.model.ActualClassSession =
  com.example.model.ActualClassSession(
    actualSessionId = actualSessionId,
    centerId = centerId,
    courseId = courseId,
    groupId = groupId,
    slotId = slotId,
    coachId = coachId,
    sessionDateIso = sessionDateIso,
    startMinuteOfDay = startMinuteOfDay,
    endMinuteOfDay = endMinuteOfDay,
    hall = BilingualText(hallAr, hallTr),
    status = status,
    approvedForPay = approvedForPay,
    originalDateIso = originalDateIso,
    originalStartMinuteOfDay = originalStartMinuteOfDay,
    originalEndMinuteOfDay = originalEndMinuteOfDay,
    originalCoachId = originalCoachId,
    changeReason = changeReason,
    notes = notes,
    modifiedBy = modifiedBy,
    modifiedAtEpochMs = modifiedAtEpochMs,
    executedAtEpochMs = executedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun CoachFinancialAgreementEntity.toDomain(): com.example.model.CoachFinancialAgreement =
  com.example.model.CoachFinancialAgreement(
    agreementId = agreementId,
    centerId = centerId,
    coachId = coachId,
    paymentType = paymentType,
    monthlyFixedAmount = monthlyFixedAmount,
    percentageBps = percentageBps,
    perSessionAmount = perSessionAmount,
    eligibleCourseIds =
      eligibleCourseIdsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() },
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    notes = notes,
    isActive = isActive,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun CoachAccrualEntity.toDomain(): com.example.model.CoachAccrual =
  com.example.model.CoachAccrual(
    accrualId = accrualId,
    centerId = centerId,
    coachId = coachId,
    agreementId = agreementId,
    periodKey = periodKey,
    sourceType = sourceType,
    sourceRefId = sourceRefId,
    courseId = courseId,
    description = BilingualText(descriptionAr, descriptionTr),
    grossAmount = grossAmount,
    adjustedNetAmount = adjustedNetAmount,
    paidAmount = paidAmount,
    status = status,
    notes = notes,
    lockedAtEpochMs = lockedAtEpochMs,
    lockedBy = lockedBy,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun CoachFinancialAdjustmentEntity.toDomain(): com.example.model.CoachFinancialAdjustment =
  com.example.model.CoachFinancialAdjustment(
    adjustmentId = adjustmentId,
    centerId = centerId,
    coachId = coachId,
    accrualId = accrualId,
    periodKey = periodKey,
    deltaAmount = deltaAmount,
    reason = reason,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun CoachPayoutEntity.toDomain(): com.example.model.CoachPayout =
  com.example.model.CoachPayout(
    payoutId = payoutId,
    centerId = centerId,
    coachId = coachId,
    accrualId = accrualId,
    periodKey = periodKey,
    amount = amount,
    paymentMethod = paymentMethod,
    payoutDateIso = payoutDateIso,
    idempotencyKey = idempotencyKey,
    transactionId = transactionId,
    notes = notes,
    performedBy = performedBy,
    createdAtEpochMs = createdAtEpochMs,
  )

fun CoachRewardOrGiftEntity.toDomain(): com.example.model.CoachRewardOrGift =
  com.example.model.CoachRewardOrGift(
    rewardId = rewardId,
    centerId = centerId,
    coachId = coachId,
    rewardType = rewardType,
    title = title,
    description = description,
    estimatedValue = estimatedValue,
    awardDateIso = awardDateIso,
    reason = reason,
    notes = notes,
    deliveryStatus = deliveryStatus,
    deliveredDateIso = deliveredDateIso,
    linkedAccrualId = linkedAccrualId,
    recordedBy = recordedBy,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun DirectConversationEntity.toDomain(messages: List<com.example.model.DirectMessage> = emptyList()): com.example.model.DirectConversation =
  com.example.model.DirectConversation(
    conversationId = conversationId,
    centerId = centerId,
    creatorEntityId = creatorEntityId,
    creatorRole = creatorRole,
    creatorName = BilingualText(creatorNameAr, creatorNameTr),
    subject = subject,
    status = status,
    unreadCountForManager = unreadCountForManager,
    unreadCountForParticipant = unreadCountForParticipant,
    lastMessageSnippet = lastMessageSnippet,
    lastMessageEpochMs = lastMessageEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    closedAtEpochMs = closedAtEpochMs,
    closedBy = closedBy,
    messages = messages,
  )

fun com.example.model.DirectConversation.toEntity(): DirectConversationEntity =
  DirectConversationEntity(
    conversationId = conversationId,
    centerId = centerId,
    creatorEntityId = creatorEntityId,
    creatorRole = creatorRole,
    creatorNameAr = creatorName.ar,
    creatorNameTr = creatorName.tr,
    subject = subject,
    status = status,
    unreadCountForManager = unreadCountForManager,
    unreadCountForParticipant = unreadCountForParticipant,
    lastMessageSnippet = lastMessageSnippet,
    lastMessageEpochMs = lastMessageEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    closedAtEpochMs = closedAtEpochMs,
    closedBy = closedBy,
  )

fun DirectMessageEntity.toDomain(): com.example.model.DirectMessage =
  com.example.model.DirectMessage(
    messageId = messageId,
    conversationId = conversationId,
    centerId = centerId,
    senderEntityId = senderEntityId,
    senderRole = senderRole,
    senderName = BilingualText(senderNameAr, senderNameTr),
    recipientEntityId = recipientEntityId,
    recipientRole = recipientRole,
    body = body,
    createdAtEpochMs = createdAtEpochMs,
    isRead = isRead,
    readAtEpochMs = readAtEpochMs,
    isEdited = isEdited,
    editedAtEpochMs = editedAtEpochMs,
    editedBy = editedBy,
    isDeleted = isDeleted,
    deletedAtEpochMs = deletedAtEpochMs,
    deletedBy = deletedBy,
    deletionReason = deletionReason,
  )

fun com.example.model.DirectMessage.toEntity(): DirectMessageEntity =
  DirectMessageEntity(
    messageId = messageId,
    conversationId = conversationId,
    centerId = centerId,
    senderEntityId = senderEntityId,
    senderRole = senderRole,
    senderNameAr = senderName.ar,
    senderNameTr = senderName.tr,
    recipientEntityId = recipientEntityId,
    recipientRole = recipientRole,
    body = body,
    createdAtEpochMs = createdAtEpochMs,
    isRead = isRead,
    readAtEpochMs = readAtEpochMs,
    isEdited = isEdited,
    editedAtEpochMs = editedAtEpochMs,
    editedBy = editedBy,
    isDeleted = isDeleted,
    deletedAtEpochMs = deletedAtEpochMs,
    deletedBy = deletedBy,
    deletionReason = deletionReason,
  )

fun DirectMessageAuditLogEntity.toDomain(): com.example.model.DirectMessageAuditLog =
  com.example.model.DirectMessageAuditLog(
    auditId = auditId,
    centerId = centerId,
    conversationId = conversationId,
    messageId = messageId,
    actionType = actionType,
    oldBody = oldBody,
    newBody = newBody,
    reason = reason,
    performedBy = performedBy,
    performerRole = performerRole,
    createdAtEpochMs = createdAtEpochMs,
  )

fun UserActivityEntity.toDomain(): com.example.model.UserActivityRecord =
  com.example.model.UserActivityRecord(
    centerId = centerId,
    userId = userId,
    userRole = userRole,
    lastActivityEpochMs = lastActivityEpochMs,
  )

fun CoachProfileEntity.toDomain(): com.example.model.CoachProfileDetails =
  com.example.model.CoachProfileDetails(
    coachId = coachId,
    centerId = centerId,
    joinDateIso = joinDateIso,
    bio = bio,
    qualifications = qualifications,
    certifications = certifications,
    completedCourses = completedCourses,
    experience = experience,
    achievements = achievements,
    skills = skills,
    adminNotes = adminNotes,
    allowCoachViewFinance = allowCoachViewFinance,
    updatedBy = updatedBy,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun com.example.model.CoachProfileDetails.toEntity(): CoachProfileEntity =
  CoachProfileEntity(
    coachId = coachId,
    centerId = centerId,
    joinDateIso = joinDateIso,
    bio = bio,
    qualifications = qualifications,
    certifications = certifications,
    completedCourses = completedCourses,
    experience = experience,
    achievements = achievements,
    skills = skills,
    adminNotes = adminNotes,
    allowCoachViewFinance = allowCoachViewFinance,
    updatedBy = updatedBy,
    updatedAtEpochMs = updatedAtEpochMs,
  )

fun CoachDocumentEntity.toDomain(): com.example.model.CoachDocument =
  com.example.model.CoachDocument(
    documentId = documentId,
    centerId = centerId,
    coachId = coachId,
    title = title,
    docType = docType,
    relativePath = relativePath,
    mimeType = mimeType,
    issueDateIso = issueDateIso,
    notes = notes,
    uploadedByUserId = uploadedByUserId,
    createdAtEpochMs = createdAtEpochMs,
  )

fun com.example.model.CoachDocument.toEntity(): CoachDocumentEntity =
  CoachDocumentEntity(
    documentId = documentId,
    centerId = centerId,
    coachId = coachId,
    title = title,
    docType = docType,
    relativePath = relativePath,
    mimeType = mimeType,
    issueDateIso = issueDateIso,
    notes = notes,
    uploadedByUserId = uploadedByUserId,
    createdAtEpochMs = createdAtEpochMs,
  )

fun CoachEvaluationEntity.toDomain(): com.example.model.CoachEvaluation =
  com.example.model.CoachEvaluation(
    evaluationId = evaluationId,
    centerId = centerId,
    coachId = coachId,
    evaluatorUserId = evaluatorUserId,
    evaluatorName = evaluatorName,
    rating = rating,
    summary = summary,
    strengths = strengths,
    improvements = improvements,
    evaluationDateIso = evaluationDateIso,
    createdAtEpochMs = createdAtEpochMs,
  )

fun com.example.model.CoachEvaluation.toEntity(): CoachEvaluationEntity =
  CoachEvaluationEntity(
    evaluationId = evaluationId,
    centerId = centerId,
    coachId = coachId,
    evaluatorUserId = evaluatorUserId,
    evaluatorName = evaluatorName,
    rating = rating,
    summary = summary,
    strengths = strengths,
    improvements = improvements,
    evaluationDateIso = evaluationDateIso,
    createdAtEpochMs = createdAtEpochMs,
  )

fun CoachProfileAuditLogEntity.toDomain(): com.example.model.CoachProfileAuditLog =
  com.example.model.CoachProfileAuditLog(
    auditId = auditId,
    centerId = centerId,
    coachId = coachId,
    actionType = actionType,
    sectionName = sectionName,
    oldValue = oldValue,
    newValue = newValue,
    reason = reason,
    performedByUserId = performedByUserId,
    performedByName = performedByName,
    performedByRole = performedByRole,
    createdAtEpochMs = createdAtEpochMs,
  )

fun StudentEditRequestEntity.toDomain(): com.example.model.StudentProfileEditRequest =
  com.example.model.StudentProfileEditRequest(
    requestId = requestId,
    centerId = centerId,
    studentId = studentId,
    submittedByUserId = submittedByUserId,
    requestedPhone = requestedPhone,
    requestedSecondaryPhone = requestedSecondaryPhone,
    requestedEmail = requestedEmail,
    requestedCountry = requestedCountry,
    requestedCity = requestedCity,
    requestedDistrict = requestedDistrict,
    requestedStreetAddress = requestedStreetAddress,
    requestedEmergencyName = requestedEmergencyName,
    requestedEmergencyPhone = requestedEmergencyPhone,
    requestedNotes = requestedNotes,
    status = status,
    reviewNote = reviewNote,
    reviewedByUserId = reviewedByUserId,
    reviewedByName = reviewedByName,
    submittedAtEpochMs = submittedAtEpochMs,
    reviewedAtEpochMs = reviewedAtEpochMs,
  )


