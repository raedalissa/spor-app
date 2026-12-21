package com.example.localization

import androidx.compose.runtime.Immutable
import com.example.model.AppLanguage

@Immutable
sealed interface AppStrings {
  val languageCode: String
  val switchLanguageLabel: String
  // Setup & Role Selection
  val setupWelcomeBadge: String
  val setupTitle: String
  val setupSubtitle: String
  val academyNameArLabel: String
  val academyNameTrLabel: String
  val taglineLabel: String
  val cityLabel: String
  val phoneLabel: String
  val currencyLabel: String
  val chooseLogoLabel: String
  val pickFromGallery: String
  val logoPresetCrest: String
  val logoPresetShield: String
  val logoPresetRing: String
  val logoPresetGlove: String
  val chooseEntryRole: String
  val enterAsManager: String
  val enterAsManagerDesc: String
  val enterAsStudent: String
  val enterAsStudentDesc: String
  val continueWithSampleData: String
  val saveAndLaunch: String
  val demoPhaseNotice: String
  // Roles & Common
  val managerRoleBadge: String
  val coachRoleBadge: String
  val studentRoleBadge: String
  val switchToStudent: String
  val switchToManager: String
  val moreMenu: String
  val searchHint: String
  val closeLabel: String
  val cancelLabel: String
  val saveLabel: String
  val addLabel: String
  val allLabel: String
  val activeLabel: String
  val expiringSoonLabel: String
  val expiredLabel: String
  val daysLeftSuffix: String
  val monthlySuffix: String
  val studentsCountLabel: String
  val coachLabel: String
  val levelLabel: String
  val hallLabel: String
  val spotsLabel: String
  // Manager Navigation Menu (11 items)
  val navDashboard: String
  val navStudents: String
  val navCourses: String
  val navSchedule: String
  val navAttendance: String
  val navFinance: String
  val navMessages: String
  val navAchievements: String
  val navStories: String
  val navReports: String
  val navSettings: String
  val menuGroupOverview: String
  val menuGroupAcademy: String
  val menuGroupCommunity: String
  val menuGroupSystem: String
  // Manager Dashboard
  val dashboardGreeting: String
  val dashboardSubtitle: String
  val kpiTotalStudents: String
  val kpiPresentToday: String
  val kpiAbsentToday: String
  val kpiLateToday: String
  val kpiExpiringSoon: String
  val financeSummaryTitle: String
  val totalIncomeLabel: String
  val totalExpensesLabel: String
  val netBalanceLabel: String
  val expiringSubscriptionsTitle: String
  val renewAction: String
  val renewedBadge: String
  val todayClassesTitle: String
  val quickAttendanceAction: String
  // Students Screen & 5-Step Registration
  val studentsTitle: String
  val addStudentTitle: String
  val studentNameLabel: String
  val studentAgeLabel: String
  val studentCourseLabel: String
  val attendanceRateLabel: String
  val subscriptionLabel: String
  val noMatchingStudents: String
  val stepWord: String
  val ofWord: String
  val step1Title: String
  val step2Title: String
  val step3Title: String
  val step4Title: String
  val step5Title: String
  val nextLabel: String
  val previousLabel: String
  val requiredFieldHint: String
  val fullNameLabel: String
  val fatherNameLabel: String
  val motherNameLabel: String
  val birthDateLabel: String
  val pickDateLabel: String
  val computedAgeLabel: String
  val yearsUnit: String
  val genderLabel: String
  val genderMale: String
  val genderFemale: String
  val nationalIdLabel: String
  val nationalityLabel: String
  val studentPhotoLabel: String
  val pickStudentPhoto: String
  val removePhotoLabel: String
  val primaryPhoneLabel: String
  val secondaryPhoneLabel: String
  val emailOptionalLabel: String
  val countryLabel: String
  val cityOnlyLabel: String
  val districtLabel: String
  val streetAddressLabel: String
  val guardianSectionTitle: String
  val guardianNameLabel: String
  val guardianRelationLabel: String
  val guardianPhoneLabel: String
  val relationFather: String
  val relationMother: String
  val relationSibling: String
  val relationRelative: String
  val relationLegalGuardian: String
  val emergencyContactNameLabel: String
  val emergencyContactPhoneLabel: String
  val minorConsentTitle: String
  val minorConsentSubtitle: String
  val minorBadgeRequired: String
  val selectCourseRequiredLabel: String
  val selectGroupRequiredLabel: String
  val noGroupsForCourseWarning: String
  val athleticLevelRequiredLabel: String
  val selectCoachRequiredLabel: String
  val trainingStartDateLabel: String
  val todayShortcutLabel: String
  val priorExperienceLabel: String
  val athleticGoalsLabel: String
  val internalStudentIdLabel: String
  val usernameNationalIdLabel: String
  val temporaryPasswordLabel: String
  val regeneratePasswordLabel: String
  val copyCredentialsLabel: String
  val copiedNoticeLabel: String
  val mustChangePasswordLabel: String
  val coachMustChangePasswordLabel: String
  val passwordHashNotice: String
  val nationalIdAvailableLabel: String
  val nationalIdDuplicateError: String
  val subscriptionDurationLabel: String
  val duration1Month: String
  val duration3Months: String
  val duration6Months: String
  val duration12Months: String
  val subscriptionStartDateLabel: String
  val subscriptionEndDateLabel: String
  val subscriptionPriceLabel: String
  val paidAmountLabel: String
  val remainingAmountLabel: String
  val paymentMethodLabel: String
  val paymentCash: String
  val paymentBankTransfer: String
  val paymentCard: String
  val subscriptionNotesLabel: String
  val unpaidIncomeNotice: String
  val partialIncomeNotice: String
  val registrationSuccessTitle: String
  val saveRegistrationLabel: String
  val savingLabel: String
  val editProfileLabel: String
  val studentProfileTitle: String
  val accountStatusSection: String
  val subscriptionAndPaymentsSection: String
  val paidLabel: String
  val remainingLabel: String
  val validationCheckError: String
  // Courses & Schedule
  val coursesTitle: String
  val addCourseTitle: String
  val disciplineKickboxing: String
  val disciplineBoxing: String
  val disciplineKids: String
  val disciplineConditioning: String
  val enrolledOfCapacity: String
  val scheduleTitle: String
  val weekdaysShort: List<String>
  val noSessionsForDay: String
  // Attendance
  val attendanceTitle: String
  val attendanceSubtitle: String
  val statusPresent: String
  val statusLate: String
  val statusAbsent: String
  val markAllPresent: String
  // Finance
  val financeTitle: String
  val incomeLabel: String
  val expenseLabel: String
  val addTransactionTitle: String
  val transactionTitleLabel: String
  val transactionAmountLabel: String
  val recentTransactionsTitle: String
  val monthlyCashflowTitle: String
  // Messages, Achievements, Stories, Reports
  val messagesTitle: String
  val composeMessageTitle: String
  val messageRecipientLabel: String
  val messageBodyLabel: String
  val sendLabel: String
  val announcementBadge: String
  val achievementsTitle: String
  val storiesTitle: String
  val readStoryLabel: String
  val reportsTitle: String
  val attendanceTrendTitle: String
  val courseDistributionTitle: String
  val retentionRateTitle: String
  val avgAttendanceTitle: String
  // Settings
  val settingsTitle: String
  val academyBrandingSection: String
  val languageAndDirectionSection: String
  val appearanceSection: String
  val themeBlackGold: String
  val themeSystem: String
  val themeLight: String
  val themeDark: String
  val openSetupWizard: String
  val resetDemoData: String
  val demoDataResetNotice: String
  // Student Portal
  val studentTabHome: String
  val studentTabSchedule: String
  val studentTabAchievements: String
  val studentTabProfile: String
  val studentGreeting: String
  val membershipCardTitle: String
  val membershipActivePill: String
  val nextTrainingTitle: String
  val academyStoriesSection: String
  val myAttendanceSummary: String
  val myCoursesTitle: String
  val myWeeklyScheduleTitle: String
  val myEarnedBadgesTitle: String
  val academyAchievementsTitle: String
  val coachMessagesTitle: String
  val accountSettingsTitle: String
  // Strict Validation, Auth, Password Change, & Logout
  val nationalIdExact11Error: String
  val phoneLengthError: String
  val secondaryPhoneLengthError: String
  val guardianPhoneLengthError: String
  val emergencyPhoneLengthError: String
  val academyPhoneLengthError: String
  val managerAccountSectionTitle: String
  val managerUsernameLabel: String
  val managerPasswordLabel: String
  val confirmPasswordLabel: String
  val managerSetupNotice: String
  val loginTitle: String
  val loginSubtitle: String
  val loginTabManager: String
  val loginTabStudent: String
  val usernameLabel: String
  val loginIdentifierLabel: String
  val loginIdentifierPlaceholder: String
  val passwordLabel: String
  val loginButtonLabel: String
  val studentNationalIdLoginHint: String
  val invalidCredentialsError: String
  val managerSetupNeededBanner: String
  val saveManagerCredentialsLabel: String
  val forceChangePasswordTitle: String
  val forceChangePasswordSubtitle: String
  val newPasswordLabel: String
  val confirmNewPasswordLabel: String
  val passwordRequirementsHint: String
  val updatePasswordAndEnterLabel: String
  val passwordFormatError: String
  val passwordMismatchError: String
  val samePasswordError: String
  val usernameRequiredError: String
  val logoutLabel: String
  val logoutConfirmTitle: String
  val logoutConfirmMessage: String
  val profileSavedNotice: String
  val noEarnedAchievementsYet: String
  val noMessagesYet: String
  val noEnrolledCoursesYet: String
  val profileHeaderTitle: String
  val editActionShort: String
  val activeMemberBadge: String
  val athleticSummaryTitle: String
  val groupLabel: String
  val startDateShortLabel: String
  val subscriptionDetailsButton: String
  val hideDetailsButton: String
  val additionalActionsTitle: String
  val accountAndSecurityItem: String
  val guardianAndEmergencyItem: String
  val experienceAndGoalsItem: String
  val daysRemainingLabel: String
  val studentEditSavedNotice: String
  val historicalRecordsProtectedHint: String
  // Redesigned Students Screen & Unified Member Form
  val editMemberTitle: String
  val sectionContactAddressSubtitle: String
  val sectionGuardianEmergencyTitle: String
  val sectionGuardianEmergencySubtitle: String
  val sectionAccountSecurityLegalTitle: String
  val optionalNewPasswordLabel: String
  val newPasswordHint: String
  val termsAcceptanceTitle: String
  val termsAcceptanceLabel: String
  val termsRequiredError: String
  val saveAllChangesLabel: String
  val loadMoreLabel: String
  val emptyStudentsTitle: String
  val emptyStudentsSubtitle: String
  val resetFiltersLabel: String
  val expandedSectionSearchHint: String
  val coachReadOnlyNotice: String
  val studentIdPrefixLabel: String
  val callPhoneAction: String
  // Subscriptions, Multi-Course, Cash-Basis Finance, Freeze/Suspend & Audit
  val frozenLabel: String
  val suspendedLabel: String
  val enrollAdditionalCourseLabel: String
  val noAvailableCoursesToEnroll: String
  val subscriptionsSummaryTitle: String
  val manageSubscriptionAction: String
  val noSubscriptionsYet: String
  val subscriptionDetailTitle: String
  val totalBilledLabel: String
  val collectionProgressLabel: String
  val subscriptionPeriodLabel: String
  val collectPaymentAction: String
  val renewSubscriptionAction: String
  val freezeAction: String
  val reactivateAction: String
  val suspendAction: String
  val renewalHistoryTitle: String
  val paymentLedgerTitle: String
  val auditLogTitle: String
  val noRenewalsYet: String
  val noPaymentsYet: String
  val renewalTypeLabel: String
  val renewalTypePaid: String
  val renewalTypeOnAccount: String
  val renewalTypeFree: String
  val customRenewalAmountLabel: String
  val renewalDurationLabel: String
  val reasonRequiredLabel: String
  val reasonOrNotesLabel: String
  val freeRenewalNotice: String
  val onAccountRenewalNotice: String
  val collectPaymentTitle: String
  val collectAmountLabel: String
  val receiptDateLabel: String
  val linkReceivableOptionalLabel: String
  val noneLabel: String
  val freezeTitle: String
  val freezeStartLabel: String
  val freezeEndLabel: String
  val freezeExtensionNotice: String
  val suspendTitle: String
  val suspendNoExtensionNotice: String
  val editTransactionTitle: String
  val voidTransactionTitle: String
  val voidWarningText: String
  val confirmVoidAction: String
  val statusReceivedLabel: String
  val statusOnAccountLabel: String
  val statusVoidedLabel: String
  val actualIncomeLabel: String
  val actualExpensesLabel: String
  val outstandingReceivablesLabel: String
  val receivablesExcludedNotice: String
  val voidedReasonPrefix: String
  val auditEditLabel: String
  val auditVoidLabel: String
  val subscriptionOperationSaved: String
  val errorInvalidAmount: String
  val errorExceedsRemaining: String
  val errorReasonRequired: String
  val errorInvalidDateRange: String
  val errorAlreadyVoided: String
  val errorCannotEditVoided: String
  val errorDuplicateCourse: String
  val errorGroupNotInCourse: String
  val errorInvalidBalance: String
  val errorInvalidTransition: String
  val errorGenericOperation: String
  val renewalTypePartial: String
  val partialRenewalNotice: String
  val totalSubscriptionAmountLabel: String
  val paidNowAmountLabel: String
  val remainingOnAccountLabel: String
  val overpaymentWarningText: String
  val overpaymentConfirmLabel: String
  val referenceTypeLabel: String
  val referenceCourseOption: String
  val referenceGeneralOption: String
  val selectCourseLabel: String
  val selectCoursePlaceholder: String
  val noEnrolledCoursesWarning: String
  val errorCourseRequired: String
  val itemDescriptionLabel: String
  val itemDescriptionPlaceholder: String
  val errorItemDescriptionRequired: String
  val recordLegacyOrGeneralDebtAction: String
  val recordLegacyOrGeneralDebtTitle: String
  val addLegacyDebtOptionalToggle: String
  val legacyDebtAmountLabel: String
  val legacyDebtDateLabel: String
  val legacyDebtReasonLabel: String
  val legacyDebtBadgeLabel: String
  val generalStoreBadgeLabel: String
  val standaloneDebtsSectionTitle: String
  val collectDebtAction: String
  val summaryOldDebtLabel: String
  val summaryNewRemainingLabel: String
  val summaryTotalReceivablesLabel: String
  val courseVsGeneralReportTitle: String
  val courseIncomeReportLabel: String
  val generalIncomeReportLabel: String
  val courseReceivablesReportLabel: String
  val generalReceivablesReportLabel: String
  val markAsLegacyDebtLabel: String
  val errorOverpaymentRequiresConfirmation: String

  fun formatDateRange(startIso: String, endIso: String): String

  // General Attendance, QR Check-In/Out & Audit
  val studentTabAttendance: String
  val studentAttendanceTitle: String
  val studentAttendanceSubtitle: String
  val checkInAction: String
  val checkOutAction: String
  val openAttendanceBadge: String
  val completedAttendanceBadge: String
  val lateStatusBadge: String
  val absentStatusBadge: String
  val checkInTimeLabel: String
  val checkOutTimeLabel: String
  val noOpenSessionHint: String
  val attendanceHistoryTitle: String
  val noGeneralAttendanceYet: String
  val checkInSuccessMsg: String
  val checkOutSuccessMsg: String
  val scanQrCheckInTitle: String
  val scanQrCheckOutTitle: String
  val scanQrInstruction: String
  val cameraPermissionRequired: String
  val grantCameraPermissionAction: String
  val cameraPermissionDeniedHint: String
  val manualQrFallbackLabel: String
  val manualQrPlaceholder: String
  val submitManualQrAction: String
  val cameraScannerUnavailableHint: String
  val academyQrSectionTitle: String
  val academyQrSecurityNotice: String
  val checkInQrTitle: String
  val checkOutQrTitle: String
  val qrTokenStatusActive: String
  val printQrAction: String
  val saveQrPngAction: String
  val regenerateQrAction: String
  val regenerateQrConfirmTitle: String
  val regenerateQrConfirmBody: String
  val qrRegeneratedSuccess: String
  val qrSavedSuccess: String
  val qrPrintStartedNotice: String
  val qrLoadingNotice: String
  val qrLoadErrorNotice: String
  val qrRetryAction: String
  val qrSectionTestHeader: String
  val qrBlockedByPermissionNotice: String
  val navAbout: String
  val aboutAppTitle: String
  val aboutDescription: String
  val aboutVersionNameLabel: String
  val aboutVersionCodeLabel: String
  val aboutPackageIdLabel: String
  val aboutBuildTypeLabel: String
  val aboutAcademyCenterLabel: String
  val aboutCurrentRoleLabel: String
  val aboutQrStatusLabel: String
  val aboutQrReadyValue: String
  val aboutQrPendingValue: String
  val kpiTotalPresentToday: String
  val kpiCurrentlyInside: String
  val kpiCompletedToday: String
  val kpiLateSessions: String
  val kpiConfirmedAbsent: String
  val kpiOpenRecords: String
  val attendanceModeGeneral: String
  val attendanceModeCourses: String
  val attendanceModeAudit: String
  val attendanceSearchHint: String
  val filterAllDates: String
  val filterTodayOnly: String
  val filterAllCourses: String
  val filterAllGroups: String
  val manualCorrectionAction: String
  val correctionDialogTitle: String
  val correctionCheckInLabel: String
  val correctionCheckOutLabel: String
  val correctionSavedSuccess: String
  val auditHistoryEmpty: String
  val noGeneralLogsFound: String

  fun attendanceErrorMessage(code: com.example.model.AttendanceErrorCode): String

  // Auth Account Status Errors
  val accountSuspendedError: String
  val accountArchivedError: String
  val accountInactiveError: String
  val loginTabCoach: String

  // Coach Management & Coach Portal
  val navCoaches: String
  val coachesTitle: String
  val addCoachTitle: String
  val editCoachTitle: String
  val coachDetailsTitle: String
  val coachStatusActive: String
  val coachStatusSuspended: String
  val coachStatusArchived: String
  val coachUsernameLabel: String
  val coachEmailOptionalLabel: String
  val coachNotesLabel: String
  val coachSpecialtyLabel: String
  val pickCoachPhoto: String
  val suspendCoachAction: String
  val reactivateCoachAction: String
  val archiveCoachAction: String
  val deleteCoachAction: String
  val resetCoachPasswordAction: String
  val coachSavedSuccess: String
  val coachDeletedSuccess: String
  val coachArchivedInsteadNotice: String
  val coachLinkedCoursesTitle: String
  val coachLinkedGroupsTitle: String
  val coachLinkedSessionsTitle: String
  val coachLinkedStudentsTitle: String
  val noCoachesYet: String
  val noActiveCoachesAvailable: String
  val coachNavDashboard: String
  val coachNavCourses: String
  val coachNavSchedule: String
  val coachNavStudents: String
  val coachNavAttendance: String
  val coachNavProfile: String
  val coachDashboardGreeting: String
  val coachDashboardSubtitle: String
  val coachRestrictedPrivacyNotice: String
  fun coachErrorMessage(code: com.example.domain.CoachErrorCode): String

  // Course Management & Details
  val courseStatusActive: String
  val courseStatusPaused: String
  val courseStatusArchived: String
  val coursePublishForEnrollmentLabel: String
  val courseAllowWaitlistLabel: String
  val courseDescriptionLabel: String
  val courseAgeGroupLabel: String
  val courseDurationMonthsLabel: String
  val courseCapacityLabel: String
  val courseMonthlyPriceLabel: String
  val courseImageLabel: String
  val pickCourseImage: String
  val editCourseTitle: String
  val courseDetailsTitle: String
  val responsibleCoachTitle: String
  val noCoachAssignedLabel: String
  val viewCoachDetailsAction: String
  val enrolledStudentsTitle: String
  val noEnrolledStudentsInCourse: String
  val viewStudentProfileAction: String
  val statusPendingLabel: String
  val didNotCheckOutLabel: String
  val stayDurationLabel: String
  val attendanceSettingsTitle: String
  val enableCourseAttendanceLabel: String
  val enableCourseQrLabel: String
  val coachCanRecordAttendanceLabel: String
  val coachCanEditAttendanceLabel: String
  val lateGraceMinutesLabel: String
  val attendanceSettingsSaved: String
  val generateCourseQrAction: String
  val scanCourseQrAction: String
  val smartQrScanAction: String
  val smartQrScanTitle: String
  val smartQrScanInstruction: String
  val courseAttendancePresentSuccessMsg: String
  val courseAttendanceLateSuccessMsg: String
  val courseQrRecordedSuccess: String
  val attendanceReportTitle: String
  val reportDailyLabel: String
  val reportWeeklyLabel: String
  val reportMonthlyLabel: String
  val reportAllStudentsLabel: String
  val reportSingleStudentLabel: String
  val exportPdfReportAction: String
  val studentNotesTitle: String
  val addNoteAction: String
  val editNoteAction: String
  val noteTitleLabel: String
  val noteDetailsLabel: String
  val noteEditReasonLabel: String
  val noStudentNotesYet: String
  val noteHistoryTitle: String
  val comprehensiveStudentReportAction: String
  val changeAssignedCoachAction: String
  val pauseCourseAction: String
  val activateCourseAction: String
  val archiveCourseAction: String
  val coachAssignmentHistoryTitle: String
  val noAssignmentHistoryYet: String
  val courseSavedSuccess: String
  fun courseErrorMessage(code: com.example.domain.CourseErrorCode): String

  // Student Discover Courses & Requests
  val studentTabDiscoverCourses: String
  val studentTabMyRequests: String
  val discoverCoursesTitle: String
  val discoverCoursesSubtitle: String
  val applyToCourseAction: String
  val submitEnrollmentRequestTitle: String
  val selectPreferredGroupLabel: String
  val requestNoteOptionalLabel: String
  val submitRequestAction: String
  val enrollmentRequestSubmittedMsg: String
  val courseSeatsAvailable: String
  val courseFullWaitlistOpen: String
  val courseFullClosed: String
  val alreadyEnrolledBadge: String
  val requestOpenBadge: String
  val myRequestsTitle: String
  val noEnrollmentRequestsYet: String
  val cancelRequestAction: String
  val requestCancelledMsg: String
  val viewSubscriptionAction: String
  val rejectionReasonLabel: String
  val adminNoteLabel: String
  val requestStatusPending: String
  val requestStatusApproved: String
  val requestStatusRejected: String
  val requestStatusWaitlisted: String
  val requestStatusCancelled: String

  // Manager Enrollment Requests & Section Notifications
  val navEnrollmentRequests: String
  val enrollmentRequestsTitle: String
  val approveRequestAction: String
  val rejectRequestAction: String
  val waitlistRequestAction: String
  val requestApprovedMsg: String
  val requestRejectedMsg: String
  val requestWaitlistedMsg: String
  val sectionNotificationsTitle: String
  val markAllReadAction: String
  val noNotificationsYet: String
  val unreadBadgeLabel: String
  fun enrollmentErrorMessage(code: com.example.domain.EnrollmentRequestErrorCode): String

  // Dynamic Specializations, Age Categories, Schedule Builder (Sat-Fri) & 12h/24h Format
  val specializationsTitle: String
  val addSpecializationHint: String
  val addSpecializationInlineAction: String
  val specializationArchivedLabel: String
  val qualifiedCoachesLabel: String
  val noQualifiedCoachesNotice: String
  val showAllActiveCoachesOption: String
  val ageCategoriesTitle: String
  val addAgeCategoryHint: String
  val addAgeCategoryInlineAction: String
  val ageCategoryLabel: String
  val courseStartDateLabel: String
  val courseEndDateLabel: String
  val timeDisplayFormatLabel: String
  val timeFormat24h: String
  val timeFormat12h: String
  val addTimeSlotAction: String
  val editTimeSlotTitle: String
  val deleteTimeSlotTitle: String
  val deleteTimeSlotConfirm: String
  val weeklySlotsTitle: String
  val noWeeklySlotsYet: String
  val startTimeLabel: String
  val endTimeLabel: String
  val pickStartTimeAction: String
  val pickEndTimeAction: String
  val actualSessionsTabLabel: String
  val recordActualSessionAction: String
  val markExecutedAction: String
  val overrideOccurrenceAction: String
  val cancelOccurrenceAction: String
  val overrideReasonRequired: String
  val approvedForPayLabel: String
  val executedBadge: String
  val autoExecutedBadge: String
  val scheduleAutoExecuteHint: String
  val modifiedBadge: String
  val cancelledBadge: String
  val scheduledBadge: String
  val newDateIsoLabel: String

  fun catalogErrorMessage(code: com.example.model.CatalogErrorCode): String
  fun scheduleErrorMessage(code: com.example.model.ScheduleErrorCode): String

  // Independent Coach Finance, Accruals, Payouts, Rewards & Gifts
  val navCoachFinance: String
  val coachFinanceTitle: String
  val coachFinanceSubtitle: String
  val totalCoachPayablesLabel: String
  val totalCoachPaidLabel: String
  val nonCashRewardsCountLabel: String
  val calculateAccrualsAction: String
  val periodMonthLabel: String
  val coachAgreementTitle: String
  val editAgreementAction: String
  val noAgreementYetNotice: String
  val paymentTypeFixed: String
  val paymentTypePercent: String
  val paymentTypePerSession: String
  val paymentTypeMixed: String
  val monthlyFixedAmountLabel: String
  val percentageLabel: String
  val perSessionAmountLabel: String
  val eligibleCoursesLabel: String
  val allCoachCoursesOption: String
  val accrualsTabLabel: String
  val agreementsTabLabel: String
  val rewardsTabLabel: String
  val approveAccrualAction: String
  val lockAccrualAction: String
  val adjustAfterLockAction: String
  val recordPayoutAction: String
  val payoutAmountLabel: String
  val payoutMethodLabel: String
  val payoutHistoryLabel: String
  val adjustmentDeltaHint: String
  val adjustmentReasonLabel: String
  val grantRewardOrGiftAction: String
  val rewardTypeFinancialIncentive: String
  val rewardTypeFinancialBonus: String
  val rewardTypeHonoraryAward: String
  val rewardTypeInKindGift: String
  val rewardTitleLabel: String
  val rewardEstimatedValueLabel: String
  val rewardReasonLabel: String
  val markDeliveredAction: String
  val deliveredBadge: String
  val pendingDeliveryBadge: String
  val nonCashLedgerNote: String
  val unpaidLiabilityNote: String
  val manageCoachFinanceAction: String
  val monthNames: List<String>
  val currentMonthAction: String
  val selectPeriodTitle: String
  val recalculateWarningTitle: String
  val recalculateWarningMessage: String
  val recalculateConfirmAction: String
  val courseDuesBreakdownTitle: String
  val coachGrandTotalLabel: String
  val generalFixedOrOtherLabel: String
  val rewardsSeparateSummaryLabel: String
  val agreementEditModeTitle: String
  val agreementEditKeepOldLabel: String
  val agreementEditRecalculateLabel: String
  val agreementEditRecalculateWarning: String
  val agreementEditConfirmCheckbox: String
  val paymentTypeLabel: String
  val rewardTypeLabel: String
  val rewardCashPendingNote: String
  val rewardNonCashNote: String
  val cancelRewardAction: String
  val cancelRewardDialogTitle: String
  val cancelRewardWarning: String
  val cancelRewardReasonHint: String
  val confirmCancelDeleteAction: String
  val rewardCancelledDeletedMsg: String
  val showPasswordContentDesc: String
  val hidePasswordContentDesc: String

  fun coachFinanceErrorMessage(code: com.example.model.CoachFinanceErrorCode): String

  // Unified Date Picker & Range Validation
  val pickDateTitle: String
  val confirmDateAction: String
  val clearDateAction: String
  val dateRangeInvalidError: String
  val selectDateHint: String

  // Structured Relational Messaging System
  val newMessageAction: String
  val editMessageAction: String
  val deleteMessageAction: String
  val deleteMessageConfirmTitle: String
  val deleteMessageConfirmBody: String
  val messageTargetLabel: String
  val targetAllUsers: String
  val targetAllStudents: String
  val targetAllCoaches: String
  val targetSpecificStudents: String
  val targetSpecificCoaches: String
  val targetGroup: String
  val selectRecipientsLabel: String
  val includeGroupCoachOption: String
  val selectedRecipientsCountLabel: String
  val recipientPreviewEmpty: String
  val messageTitleOptionalLabel: String
  val messageBodyRequiredLabel: String
  val sendMessageAction: String
  val searchMessagesHint: String
  val filterByDateLabel: String
  val allDatesFilterLabel: String
  val showDeletedToggleLabel: String
  val deletedBadge: String
  val editedBadge: String
  val readBadge: String
  val unreadStatusBadge: String
  val unreadMessagesBadge: String
  val readCountSummaryLabel: String
  val messageDetailsTitle: String
  val recipientsListTitle: String
  val messageAuditHistoryTitle: String
  val editReasonOptionalLabel: String
  val noMessagesForRecipient: String
  val messageSendPermissionDenied: String
  val inboxTitle: String
  val legacyAnnouncementBadge: String
  val contactManagementTitle: String
  val directConversationsTabLabel: String
  val announcementsTabLabel: String
  val newConversationAction: String
  val startConversationTitle: String
  val conversationSubjectOptionalLabel: String
  val conversationBodyRequiredLabel: String
  val sendConversationAction: String
  val conversationStatusNew: String
  val conversationStatusUnderReview: String
  val conversationStatusReplied: String
  val conversationStatusClosed: String
  val noConversationsYetStudent: String
  val noConversationsYetCoach: String
  val noIncomingConversationsYetManager: String
  val replyAction: String
  val replyFieldPlaceholder: String
  val conversationClosedNotice: String
  val closeConversationAction: String
  val closeConversationConfirmTitle: String
  val closeConversationConfirmMessage: String
  val reopenConversationAction: String
  val markUnderReviewAction: String
  val filterAllConversations: String
  val filterStudentsConversations: String
  val filterCoachesConversations: String
  val filterUnreadConversations: String
  val filterStatusLabel: String
  val managerIncomingMessagesTab: String
  val managerAnnouncementsTab: String
  val messageEditedLabel: String
  val messageDeletedPlaceholder: String
  val deleteDirectMessageConfirmMessage: String
  val activeOnThisDeviceLabel: String
  val lastActivityPrefix: String
  val saveEditAction: String
  val searchConversationsHint: String
  val senderStudentBadge: String
  val senderCoachBadge: String
  val senderManagerBadge: String
  val incomingMessagesBadge: String
  val sendDirectMessageAction: String
  val backToProfileAction: String
  val emptyDirectThreadHint: String
  val dashboardAcademySection: String
  val dashboardScheduleAttendanceSection: String
  val dashboardFinanceSection: String
  val dashboardEngagementSection: String
  val dashboardSystemSection: String
  val dashboardNotificationsLabel: String
  val dashboardPendingBadge: String
  val dashboardQuickManagementTitle: String
  val dashboardAlertsTitle: String
  val dashboardGroupStudentsCoaches: String
  val dashboardGroupCoursesGroups: String
  val dashboardGroupScheduleAttendance: String
  val dashboardGroupFinance: String
  val dashboardGroupMessagesRequests: String
  val dashboardGroupReportsEngagement: String
  val dashboardPeriodAll: String
  val dashboardPeriod3M: String
  val dashboardPeriod6M: String
  val dashboardAllQuietNotice: String
  val dashboardOverviewTitle: String
  val dashboardNeedsAttentionTitle: String
  val dashboardWelcomeSubtitle: String
  val dashboardUnreadRepliesHint: String
  val dashboardUpcomingClassesHint: String
  val dashboardExpiringHint: String
  val expiringSubscriptionsDialogTitle: String
  val confirmRenewTitle: String
  val confirmRenewAction: String
  fun messageErrorMessage(code: com.example.model.MessageErrorCode): String
  val addStoryAction: String
  val editStoryAction: String
  val addAchievementAction: String
  val achievementImageLabel: String
  val attachAchievementImageAction: String
  val changeAchievementImageAction: String
  val removeAchievementImageAction: String
  val achievementImageMissingFallback: String
  val achievementImageSaveError: String
  val editAchievementAction: String
  val activeStoriesTabLabel: String
  val archiveTabLabel: String
  val publishedAchievementsTabLabel: String
  val archivedAndHiddenTabLabel: String
  val storyTitleLabel: String
  val storySubtitleLabel: String
  val storyBodyLabel: String
  val storyTagLabel: String
  val publishedDateLabel: String
  val expiryDateOptionalLabel: String
  val storyImageCoverLabel: String
  val gymCoverPresetLabel: String
  val sparringCoverPresetLabel: String
  val achievementTitleLabel: String
  val achievementRecipientLabel: String
  val achievementDescriptionLabel: String
  val linkStudentOptionalLabel: String
  val academyWideAchievementOption: String
  val hideAction: String
  val restoreAction: String
  val archiveStoryBadge: String
  val expiredStoryBadge: String
  val storyPublishingSettingsTitle: String
  val storyCoachModeLabel: String
  val storyStudentModeLabel: String
  val storyModeDirectPublish: String
  val storyModeRequiresApproval: String
  val storyModeViewOnly: String
  val storyPendingApprovalBadge: String
  val storyApprovePublishAction: String
  val storyPendingTabLabel: String
  val storyNoPendingMessage: String
  val storyPreviousAction: String
  val storyNextAction: String
  val storyMissingImageFallback: String
  val storySettingsSavedNotice: String
  val storyRemainingHoursLabel: String
  val storyRemainingMinutesLabel: String
  val storyUnviewedRingLabel: String
  val storyViewersTitle: String
  val storyNoViewsYet: String
  val storyDeletedUserLabel: String
  val storyViewsLabel: String
  val storyViewersLoadError: String
  val storyShowMoreLabel: String
  val yourStoryLabel: String
  val storyShowLessLabel: String
  val publishedBadge: String
  val hiddenBadge: String
  val readOnlyViewBadge: String
  val confirmDeleteContentTitle: String
  val confirmDeleteContentBody: String
  val noActiveStoriesMessage: String
  val noArchivedStoriesMessage: String
  val noPublishedAchievementsMessage: String
  val noArchivedAchievementsMessage: String
  val viewAllAction: String
  fun contentErrorMessage(code: com.example.model.ContentErrorCode): String

  // Coach & Student Comprehensive Profiles, PDF Reports & Edit Requests
  val reportPeriodMonthly: String
  val reportPeriodDateRange: String
  val reportPeriodYearly: String
  val reportPeriodAllTime: String
  val specializationLabel: String
  val coachJoinDateLabel: String
  val statusLabel: String
  val archivedLabel: String
  val coachBioLabel: String
  val coachQualificationsLabel: String
  val coachCertificationsLabel: String
  val coachCompletedCoursesLabel: String
  val coachExperienceLabel: String
  val coachAchievementsLabel: String
  val coachSkillsLabel: String
  val noDocumentsAttachedYet: String
  val pdfReportCoachCv: String
  val pdfReportCoachFinance: String
  val pdfReportCoachStudents: String
  val pdfReportCoachActivity: String
  val coachSectionPersonal: String
  val coachSectionCv: String
  val coachSectionCourses: String
  val coachSectionStudents: String
  val coachSectionFinance: String
  val coachSectionReports: String
  val coachSectionHistory: String
  val coachDocumentsTitle: String
  val monthlyFixedLabel: String
  val perSessionLabel: String
  val mixedAgreementLabel: String
  val ongoingLabel: String
  val historicalRetiredLabel: String
  val reportPeriodLabel: String
  val grossEarnedLabel: String
  val adjustmentsLabel: String
  val netPayableLabel: String
  val paidOutLabel: String
  val unpaidRemainingLabel: String
  val cashIncentivesCountLabel: String
  val honoraryGiftsCountLabel: String
  val noAccrualsInPeriod: String
  val noPayoutsInPeriod: String
  val nonCashValueTag: String
  val financeSummaryHeader: String
  val effectiveAgreementsHeader: String
  val accrualsBreakdownHeader: String
  val payoutsHistoryHeader: String
  val adjustmentsHistoryHeader: String
  val cashIncentivesHeader: String
  val honoraryGiftsSeparatedHeader: String
  val totalStudentsCountLabel: String
  val reportFilterSummaryHeader: String
  val linkedStudentsListHeader: String
  val executedSessionsCountLabel: String
  val attendanceSummaryHeader: String
  val coachEvaluationsTitle: String
  val coachAdminNotesLabel: String
  val allowCoachViewFinanceLabel: String
  val saveCoachProfileAction: String
  val coachProfileSavedNotice: String
  val addDocumentAction: String
  val documentTitleLabel: String
  val documentTypeLabel: String
  val docTypeCertificate: String
  val docTypeIdCard: String
  val docTypeContract: String
  val docTypeCvFile: String
  val docTypeOther: String
  val issueDateOptionalLabel: String
  val pickFileOrPhotoAction: String
  val selectedFileLabel: String
  val openDocumentAction: String
  val deleteDocumentAction: String
  val addEvaluationAction: String
  val evaluationRatingLabel: String
  val evaluationSummaryLabel: String
  val evaluationStrengthsLabel: String
  val evaluationImprovementsLabel: String
  val noEvaluationsYet: String
  val coachAuditLogsTitle: String
  val noAuditLogsYet: String
  val financeHiddenByManagerNotice: String
  val coachProfileReadOnlyNotice: String
  val generatePdfAction: String
  val printPdfAction: String
  val savePdfAction: String
  val sharePdfAction: String
  val openPdfAction: String
  val pdfGeneratedSuccessNotice: String
  val filterPeriodStartLabel: String
  val filterPeriodEndLabel: String
  val filterYearLabel: String
  val visibleToStudentLabel: String
  val hiddenFromStudentBadge: String
  val visibleToStudentBadge: String
  val requestProfileEditAction: String
  val editRequestSubmittedNotice: String
  val studentEditRequestsTitle: String
  val pendingEditRequestsBadge: String
  val requestedValuesLabel: String
  val reviewNoteOptionalLabel: String
  val approveEditRequestAction: String
  val rejectEditRequestAction: String
  val noEditRequestsYet: String
  val studentReadOnlyNotice: String
  val attendanceAndLogsSection: String
  val financialDuesAndReceiptsSection: String
  val notesVisibleToMeSection: String
  val studentEditNotesReasonLabel: String
  val splashSkipAction: String
  val splashInitializingLabel: String
  val splashVideoContentDescription: String
  val splashSkipContentDescription: String
  val cvExportOptionsTitle: String
  val cvOptIncludePhoto: String
  val cvOptHidePrivateData: String
  val cvOptIncludeAttendance: String
  val cvOptIncludeFinancials: String
  val cvOptReadOnlyFinancialLocked: String
  val cvBadgeAthleticStudent: String
  val cvBadgeAthleticCoach: String
  val cvSummaryKpiTitle: String
  val cvPrivateHiddenValue: String
  val dailySummaryTitle: String
  val pickSummaryDateTitle: String
  val searchShowSummaryAction: String
  val previousDayAction: String
  val nextDayAction: String
  val dailySummaryNoDataTitle: String
  val dailySummaryNoDataSubtitle: String
  val dailySummaryGateCheckInsLabel: String
  val dailySummarySessionsLabel: String
  val dailySummaryFinanceRestrictedNotice: String
  val dailySummaryUpdatesSection: String
  val dailySummaryFinanceSection: String
  val dailySummaryTapDateHint: String
  val revealUsernameAction: String
  val hideUsernameAction: String
  val copyUsernameAction: String
  val usernameCopiedNotice: String
  val credentialsPasswordProtectedNotice: String
  val managerOnlyCredentialsLabel: String
  val coachPickerSearchLabel: String
  val coachPickerAllCoachesOption: String
  val boundCoachFilterNotice: String
  val clearCoachFilterAction: String
  val agreementSettingsSectionTitle: String
  val agreementNotesSectionTitle: String
  val agreementLockedByAccrualNotice: String
  val coachFinanceCoachSectionTitle: String
  val coachFinanceAgreementsSectionTitle: String
  val coachFinanceAccrualsSectionTitle: String
  val coachFinanceRewardsSectionTitle: String
  val tapItemForDetailsHint: String
  val selectReportTypeLabel: String
  val cameraPermissionDeniedNoVerifyNotice: String
  fun profileErrorMessage(code: com.example.model.ProfileErrorCode): String
}

private object ArabicStrings : AppStrings {
  override val languageCode = "AR"
  override val switchLanguageLabel = "Türkçe"
  override val setupWelcomeBadge = "إعداد الأكاديمية الأول"
  override val setupTitle = "مرحباً بك في نظام إدارة الأكاديمية"
  override val setupSubtitle =
    "حدّد هوية أكاديميتك في الكيك بوكسينغ والملاكمة، ثم اختر واجهة العرض المناسبة."
  override val academyNameArLabel = "اسم الأكاديمية (عربي)"
  override val academyNameTrLabel = "اسم الأكاديمية (تركي)"
  override val taglineLabel = "الشعار اللفظي للأكاديمية"
  override val cityLabel = "المدينة / الفرع"
  override val phoneLabel = "رقم التواصل"
  override val currencyLabel = "العملة المعتمدة"
  override val chooseLogoLabel = "شعار الأكاديمية"
  override val pickFromGallery = "اختيار صورة من الجهاز"
  override val logoPresetCrest = "درع القفاز"
  override val logoPresetShield = "وسام النخبة"
  override val logoPresetRing = "حلبة النصر"
  override val logoPresetGlove = "القفاز الذهبي"
  override val chooseEntryRole = "اختر واجهة الدخول"
  override val enterAsManager = "دخول كـ مدير الأكاديمية"
  override val enterAsManagerDesc = "لوحة التحكم، الطلاب، الحضور، المالية والتقارير"
  override val enterAsStudent = "دخول كـ طالب"
  override val enterAsStudentDesc = "واجهة الطالب المستقلة لمتابعة التدريب والإنجازات"
  override val continueWithSampleData = "متابعة مباشرة بالبيانات التجريبية"
  override val saveAndLaunch = "حفظ وفتح التطبيق"
  override val demoPhaseNotice = "نسخة واجهات تجريبية بدون ربط خلفي حالياً"
  override val managerRoleBadge = "المدير"
  override val coachRoleBadge = "المدرب"
  override val studentRoleBadge = "الطالب"
  override val switchToStudent = "معاينة واجهة الطالب"
  override val switchToManager = "العودة لواجهة المدير"
  override val moreMenu = "القائمة"
  override val searchHint = "ابحث بالاسم أو الكورس..."
  override val closeLabel = "إغلاق"
  override val cancelLabel = "إلغاء"
  override val saveLabel = "حفظ"
  override val addLabel = "إضافة"
  override val allLabel = "الكل"
  override val activeLabel = "نشط"
  override val expiringSoonLabel = "قريب الانتهاء"
  override val expiredLabel = "منتهي"
  override val daysLeftSuffix = "يوم متبقي"
  override val monthlySuffix = "شهرياً"
  override val studentsCountLabel = "متدرب"
  override val coachLabel = "المدرب"
  override val levelLabel = "المستوى"
  override val hallLabel = "القاعة"
  override val spotsLabel = "المقاعد"
  override val navDashboard = "لوحة التحكم"
  override val navStudents = "الطلاب"
  override val navCourses = "الكورسات"
  override val navSchedule = "المواعيد"
  override val navAttendance = "الحضور"
  override val navFinance = "المالية"
  override val navMessages = "الرسائل"
  override val navAchievements = "الإنجازات"
  override val navStories = "القصص"
  override val navReports = "التقارير"
  override val navSettings = "الإعدادات"
  override val menuGroupOverview = "النظرة العامة"
  override val menuGroupAcademy = "إدارة الأكاديمية"
  override val menuGroupCommunity = "التفاعل والتقارير"
  override val menuGroupSystem = "النظام"
  override val dashboardGreeting = "ملخص اليوم في الأكاديمية"
  override val dashboardSubtitle = "متابعة فورية للطلاب والحضور والاشتراكات والتدفق المالي"
  override val kpiTotalStudents = "إجمالي الطلاب"
  override val kpiPresentToday = "الحاضرون اليوم"
  override val kpiAbsentToday = "الغائبون"
  override val kpiLateToday = "المتأخرون"
  override val kpiExpiringSoon = "اشتراكات قريبة الانتهاء"
  override val financeSummaryTitle = "ملخص الدخل والمصروفات"
  override val totalIncomeLabel = "إجمالي الدخل"
  override val totalExpensesLabel = "المصروفات"
  override val netBalanceLabel = "صافي الرصيد"
  override val expiringSubscriptionsTitle = "اشتراكات تحتاج متابعة وتجديد"
  override val renewAction = "تجديد 30 يوم"
  override val renewedBadge = "تم التجديد"
  override val todayClassesTitle = "حصص اليوم"
  override val quickAttendanceAction = "تسجيل الحضور"
  override val studentsTitle = "إدارة الطلاب"
  override val addStudentTitle = "إضافة طالب جديد"
  override val studentNameLabel = "اسم الطالب الكامل"
  override val studentAgeLabel = "العمر"
  override val studentCourseLabel = "الكورس المسجل"
  override val attendanceRateLabel = "نسبة الحضور"
  override val subscriptionLabel = "حالة الاشتراك"
  override val noMatchingStudents = "لا توجد نتائج مطابقة للبحث"
  override val stepWord = "الخطوة"
  override val ofWord = "من"
  override val step1Title = "المعلومات الشخصية"
  override val step2Title = "التواصل والعنوان"
  override val step3Title = "المعلومات الرياضية"
  override val step4Title = "حساب الطالب"
  override val step5Title = "الاشتراك والدفع"
  override val nextLabel = "التالي"
  override val previousLabel = "السابق"
  override val requiredFieldHint = "* حقول إلزامية"
  override val fullNameLabel = "الاسم الكامل *"
  override val fatherNameLabel = "اسم الأب *"
  override val motherNameLabel = "اسم الأم *"
  override val birthDateLabel = "تاريخ الميلاد (YYYY-MM-DD) *"
  override val pickDateLabel = "اختيار التاريخ"
  override val computedAgeLabel = "العمر المحسوب تلقائياً"
  override val yearsUnit = "سنة"
  override val genderLabel = "الجنس *"
  override val genderMale = "ذكر"
  override val genderFemale = "أنثى"
  override val nationalIdLabel = "رقم الهوية الوطنية *"
  override val nationalityLabel = "الجنسية *"
  override val studentPhotoLabel = "صورة الطالب"
  override val pickStudentPhoto = "اختيار صورة من الجهاز"
  override val removePhotoLabel = "إزالة"
  override val primaryPhoneLabel = "رقم الهاتف الأساسي *"
  override val secondaryPhoneLabel = "رقم هاتف بديل (اختياري)"
  override val emailOptionalLabel = "البريد الإلكتروني (اختياري)"
  override val countryLabel = "البلد *"
  override val cityOnlyLabel = "المدينة *"
  override val districtLabel = "المنطقة *"
  override val streetAddressLabel = "الشارع والعنوان التفصيلي *"
  override val guardianSectionTitle = "بيانات ولي الأمر والطوارئ"
  override val guardianNameLabel = "اسم ولي الأمر"
  override val guardianRelationLabel = "صلة القرابة"
  override val guardianPhoneLabel = "رقم ولي الأمر"
  override val relationFather = "أب"
  override val relationMother = "أم"
  override val relationSibling = "أخ / أخت"
  override val relationRelative = "قريب"
  override val relationLegalGuardian = "وصي قانوني"
  override val emergencyContactNameLabel = "اسم جهة اتصال الطوارئ *"
  override val emergencyContactPhoneLabel = "رقم جهة اتصال الطوارئ *"
  override val minorConsentTitle = "موافقة ولي الأمر للقاصرين *"
  override val minorConsentSubtitle =
    "أؤكد موافقة ولي الأمر على تسجيل الطالب ومشاركته في التدريبات"
  override val minorBadgeRequired = "الطالب قاصر (< 18 سنة): بيانات وموافقة ولي الأمر إلزامية"
  override val selectCourseRequiredLabel = "اختر الكورس المسجل *"
  override val selectGroupRequiredLabel = "اختر المجموعة المرتبطة بالكورس *"
  override val noGroupsForCourseWarning = "لا توجد مجموعات مرتبطة بهذا الكورس حالياً"
  override val athleticLevelRequiredLabel = "المستوى الرياضي *"
  override val selectCoachRequiredLabel = "المدرب المسؤول *"
  override val trainingStartDateLabel = "تاريخ بداية التدريب (YYYY-MM-DD) *"
  override val todayShortcutLabel = "اليوم"
  override val priorExperienceLabel = "الخبرة الرياضية السابقة (اختياري)"
  override val athleticGoalsLabel = "الأهداف والملاحظات الرياضية (اختياري)"
  override val internalStudentIdLabel = "المعرف الداخلي الثابت (studentId)"
  override val usernameNationalIdLabel = "اسم المستخدم (رقم الهوية الوطنية)"
  override val temporaryPasswordLabel = "كلمة المرور المؤقتة الآمنة"
  override val regeneratePasswordLabel = "توليد كلمة جديدة"
  override val copyCredentialsLabel = "نسخ"
  override val copiedNoticeLabel = "تم النسخ"
  override val mustChangePasswordLabel = "إجبار الطالب على تغيير كلمة المرور عند أول دخول"
  override val coachMustChangePasswordLabel = "إجبار المدرب على تغيير كلمة المرور عند أول دخول"
  override val passwordHashNotice =
    "تُخزّن كلمة المرور مجزأة (PBKDF2) ولا تُحفظ كنص مكشوف في قاعدة البيانات."
  override val nationalIdAvailableLabel = "رقم الهوية متاح للتسجيل"
  override val nationalIdDuplicateError =
    "رقم الهوية الوطنية مسجل بالفعل لطالب آخر في نفس الأكاديمية"
  override val subscriptionDurationLabel = "مدة الاشتراك *"
  override val duration1Month = "شهر واحد"
  override val duration3Months = "3 أشهر"
  override val duration6Months = "6 أشهر"
  override val duration12Months = "12 شهراً"
  override val subscriptionStartDateLabel = "تاريخ بداية الاشتراك *"
  override val subscriptionEndDateLabel = "تاريخ نهاية الاشتراك المحسوب"
  override val subscriptionPriceLabel = "قيمة الاشتراك *"
  override val paidAmountLabel = "المبلغ المدفوع الآن *"
  override val remainingAmountLabel = "المتبقي المستحق (يحسب تلقائياً)"
  override val paymentMethodLabel = "طريقة الدفع *"
  override val paymentCash = "نقدي"
  override val paymentBankTransfer = "تحويل بنكي"
  override val paymentCard = "بطاقة بنكية"
  override val subscriptionNotesLabel = "ملاحظات الاشتراك (اختياري)"
  override val unpaidIncomeNotice =
    "عند إدخال 0 مدفوع: لا يُنشأ سجل دخل مقبوض في المالية، ويُسجّل كامل المبلغ كمتبقٍ مستحق."
  override val partialIncomeNotice =
    "يُسجّل المبلغ المدفوع فقط في المالية بسجل transactionId مستقل."
  override val registrationSuccessTitle = "تم تسجيل الطالب وإنشاء الحساب بنجاح"
  override val saveRegistrationLabel = "حفظ وتسجيل الطالب"
  override val savingLabel = "جاري الحفظ..."
  override val editProfileLabel = "تعديل البيانات"
  override val studentProfileTitle = "ملف الطالب المتكامل"
  override val accountStatusSection = "بيانات الحساب والدخول"
  override val subscriptionAndPaymentsSection = "الاشتراك والمدفوعات"
  override val paidLabel = "المدفوع"
  override val remainingLabel = "المتبقي"
  override val validationCheckError = "يرجى استكمال الحقول الإلزامية وتصحيح الأخطاء قبل المتابعة"
  override val coursesTitle = "الكورسات والبرامج التدريبية"
  override val addCourseTitle = "إضافة كورس"
  override val disciplineKickboxing = "كيك بوكسينغ"
  override val disciplineBoxing = "ملاكمة"
  override val disciplineKids = "ناشئين"
  override val disciplineConditioning = "لياقة قتالية"
  override val enrolledOfCapacity = "مسجل من"
  override val scheduleTitle = "جدول المواعيد الأسبوعي"
  override val weekdaysShort = listOf("إثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت", "أحد")
  override val noSessionsForDay = "لا توجد حصص مجدولة في هذا اليوم"
  override val attendanceTitle = "سجل الحضور اليومي"
  override val attendanceSubtitle = "اضغط على الحالة لتحديث حضور المتدرب فوراً في لوحة التحكم"
  override val statusPresent = "حاضر"
  override val statusLate = "متأخر"
  override val statusAbsent = "غائب"
  override val markAllPresent = "تحضير الجميع"
  override val financeTitle = "الإدارة المالية"
  override val incomeLabel = "الدخل"
  override val expenseLabel = "المصروفات"
  override val addTransactionTitle = "تسجيل حركة مالية"
  override val transactionTitleLabel = "وصف الحركة"
  override val transactionAmountLabel = "المبلغ"
  override val recentTransactionsTitle = "آخر الحركات المالية"
  override val monthlyCashflowTitle = "مقارنة الدخل والمصروفات"
  override val messagesTitle = "الرسائل والإعلانات"
  override val composeMessageTitle = "رسالة جديدة"
  override val messageRecipientLabel = "المستلم / المجموعة"
  override val messageBodyLabel = "نص الرسالة"
  override val sendLabel = "إرسال"
  override val announcementBadge = "إعلان عام"
  override val achievementsTitle = "إنجازات الأكاديمية والأبطال"
  override val storiesTitle = "قصص ولحظات الأكاديمية"
  override val readStoryLabel = "عرض القصة"
  override val reportsTitle = "التقارير والمؤشرات"
  override val attendanceTrendTitle = "معدل الحضور خلال الأسبوع (%)"
  override val courseDistributionTitle = "توزيع الطلاب حسب الكورسات"
  override val retentionRateTitle = "نسبة استمرار الاشتراكات"
  override val avgAttendanceTitle = "متوسط الالتزام العام"
  override val settingsTitle = "الإعدادات والهوية"
  override val academyBrandingSection = "بيانات الأكاديمية والشعار"
  override val languageAndDirectionSection = "اللغة واتجاه الواجهة"
  override val appearanceSection = "مظهر التطبيق"
  override val themeBlackGold = "أسود وذهبي (ملكي)"
  override val themeSystem = "تلقائي"
  override val themeLight = "فاتح (كلاسيكي)"
  override val themeDark = "داكن (كلاسيكي)"
  override val openSetupWizard = "إعادة فتح شاشة الإعداد الأول"
  override val resetDemoData = "إعادة ضبط البيانات التجريبية"
  override val demoDataResetNotice = "تمت استعادة البيانات التجريبية بنجاح"
  override val studentTabHome = "الرئيسية"
  override val studentTabSchedule = "المواعيد"
  override val studentTabAchievements = "إنجازاتي"
  override val studentTabProfile = "حسابي"
  override val studentGreeting = "أهلاً بك،"
  override val membershipCardTitle = "بطاقة الاشتراك النشط"
  override val membershipActivePill = "اشتراك فعال"
  override val nextTrainingTitle = "حصتك القادمة اليوم"
  override val academyStoriesSection = "قصص الأكاديمية"
  override val myAttendanceSummary = "التزامك بالحضور هذا الشهر"
  override val myCoursesTitle = "برامجي المسجلة"
  override val myWeeklyScheduleTitle = "جدولي التدريبي"
  override val myEarnedBadgesTitle = "أوسمتي ومستواي"
  override val academyAchievementsTitle = "إنجازات زملائي في الأكاديمية"
  override val coachMessagesTitle = "رسائل المدربين والإدارة"
  override val accountSettingsTitle = "تفضيلات الطالب واللغة"
  override val nationalIdExact11Error =
    "رقم الهوية الوطنية يجب أن يتكون من 11 رقماً بالضبط (0-9 فقط)"
  override val phoneLengthError = "رقم الهاتف يجب أن يتكون من 10 إلى 11 رقماً (0-9 فقط)"
  override val secondaryPhoneLengthError =
    "رقم الهاتف البديل يجب أن يتكون من 10 إلى 11 رقماً أو يُترك فارغاً"
  override val guardianPhoneLengthError = "رقم هاتف ولي الأمر يجب أن يتكون من 10 إلى 11 رقماً"
  override val emergencyPhoneLengthError = "رقم هاتف الطوارئ يجب أن يتكون من 10 إلى 11 رقماً"
  override val academyPhoneLengthError =
    "رقم تواصل الأكاديمية يجب أن يتكون من 10 إلى 11 رقماً (0-9 فقط)"
  override val managerAccountSectionTitle = "إعداد حساب مدير الأكاديمية"
  override val managerUsernameLabel = "اسم مستخدم المدير *"
  override val managerPasswordLabel = "كلمة مرور المدير (8 خانات فأكثر) *"
  override val confirmPasswordLabel = "تأكيد كلمة المرور *"
  override val managerSetupNotice = "ستستخدم هذه البيانات لتسجيل الدخول إلى لوحة المدير لاحقاً."
  override val loginTitle = "تسجيل الدخول إلى الأكاديمية"
  override val loginSubtitle = "أدخل بيانات حسابك للوصول إلى لوحة الإدارة أو بوابة الطالب"
  override val loginTabManager = "دخول المدير"
  override val loginTabStudent = "دخول الطالب"
  override val usernameLabel = "اسم المستخدم"
  override val loginIdentifierLabel = "رقم الهوية الوطنية أو اسم المستخدم"
  override val loginIdentifierPlaceholder = "رقم الهوية الوطنية أو اسم المستخدم"
  override val passwordLabel = "كلمة المرور"
  override val loginButtonLabel = "تسجيل الدخول"
  override val studentNationalIdLoginHint = "رقم الهوية الوطنية (11 رقماً)"
  override val invalidCredentialsError = "بيانات الدخول غير صحيحة"
  override val managerSetupNeededBanner =
    "لم يتم إعداد كلمة مرور المدير بعد. عيّن اسم مستخدم وكلمة مرور للمتابعة."
  override val saveManagerCredentialsLabel = "حفظ بيانات المدير والمتابعة"
  override val forceChangePasswordTitle = "تغيير كلمة المرور إلزامي"
  override val forceChangePasswordSubtitle =
    "لأمان حسابك، يجب تغيير كلمة المرور المؤقتة قبل الدخول إلى بوابة الطالب."
  override val newPasswordLabel = "كلمة المرور الجديدة (8 خانات فأكثر) *"
  override val confirmNewPasswordLabel = "تأكيد كلمة المرور الجديدة *"
  override val passwordRequirementsHint =
    "• 8 أحرف أو أرقام على الأقل • بدون مسافات • تختلف عن كلمة المرور المؤقتة"
  override val updatePasswordAndEnterLabel = "حفظ كلمة المرور والدخول"
  override val passwordFormatError = "كلمة المرور يجب أن لا تقل عن 8 خانات وبدون مسافات"
  override val passwordMismatchError = "كلمتا المرور غير متطابقتين"
  override val samePasswordError = "يجب اختيار كلمة مرور جديدة تختلف عن كلمة المرور المؤقتة"
  override val usernameRequiredError = "اسم المستخدم يجب أن لا يقل عن 3 خانات وبدون مسافات"
  override val logoutLabel = "تسجيل الخروج"
  override val logoutConfirmTitle = "تأكيد تسجيل الخروج"
  override val logoutConfirmMessage = "هل أنت متأكد من رغبتك في تسجيل الخروج من الحساب؟"
  override val profileSavedNotice = "تم حفظ بيانات الأكاديمية بنجاح"
  override val noEarnedAchievementsYet = "لا توجد إنجازات أو أوسمة مسجلة لك حتى الآن"
  override val noMessagesYet = "لا توجد رسائل أو إعلانات موجهة لك حالياً"
  override val noEnrolledCoursesYet = "لا توجد كورسات مسجلة لهذا الحساب"
  override val profileHeaderTitle = "الملف الشخصي"
  override val editActionShort = "تعديل"
  override val activeMemberBadge = "عضو نشط"
  override val athleticSummaryTitle = "الملخص الرياضي"
  override val groupLabel = "المجموعة"
  override val startDateShortLabel = "تاريخ البداية"
  override val subscriptionDetailsButton = "تفاصيل الاشتراك والمدفوعات"
  override val hideDetailsButton = "إخفاء التفاصيل"
  override val additionalActionsTitle = "إجراءات إضافية"
  override val accountAndSecurityItem = "بيانات الحساب والأمان"
  override val guardianAndEmergencyItem = "ولي الأمر والطوارئ"
  override val experienceAndGoalsItem = "الخبرة والأهداف الرياضية"
  override val daysRemainingLabel = "الأيام المتبقية"
  override val studentEditSavedNotice = "تم حفظ تعديلات الطالب بنجاح في قاعدة البيانات"
  override val historicalRecordsProtectedHint =
    "المعرف الثابت (studentId) وسجلات الحضور والدفعات التاريخية تبقى محفوظة دون تغيير."
  override val editMemberTitle = "تعديل بيانات العضو"
  override val sectionContactAddressSubtitle = "رقم الهاتف، البلد، المدينة، المنطقة"
  override val sectionGuardianEmergencyTitle = "بيانات ولي الأمر والطوارئ"
  override val sectionGuardianEmergencySubtitle = "اسم ولي الأمر، صلة القرابة، الهاتف"
  override val sectionAccountSecurityLegalTitle = "الحساب والأمان والموافقات القانونية"
  override val optionalNewPasswordLabel = "تغيير كلمة المرور"
  override val newPasswordHint = "أدخل كلمة المرور الجديدة"
  override val termsAcceptanceTitle = "موافقة على الشروط والأحكام"
  override val termsAcceptanceLabel = "أوافق على الشروط والأحكام"
  override val termsRequiredError = "يجب الموافقة على الشروط والأحكام قبل الحفظ"
  override val saveAllChangesLabel = "حفظ جميع التعديلات"
  override val loadMoreLabel = "عرض المزيد"
  override val emptyStudentsTitle = "لا يوجد طلاب مسجلون بعد"
  override val emptyStudentsSubtitle = "ابدأ بتسجيل أول طالب في الأكاديمية عبر زر الإضافة بالأسفل"
  override val resetFiltersLabel = "إعادة ضبط البحث والفلاتر"
  override val expandedSectionSearchHint = "ابحث بالاسم أو الهاتف أو رقم الطالب أو الكورس..."
  override val coachReadOnlyNotice =
    "وضع المدرب: عرض ومتابعة الحضور والطلاب فقط دون صلاحية تعديل الإعدادات أو المالية"
  override val studentIdPrefixLabel = "رقم الطالب"
  override val callPhoneAction = "اتصال"
  override val frozenLabel = "مجمّد"
  override val suspendedLabel = "موقوف"
  override val enrollAdditionalCourseLabel = "تسجيل في كورس إضافي"
  override val noAvailableCoursesToEnroll = "الطالب مسجل بالفعل في جميع الكورسات المتاحة حالياً"
  override val subscriptionsSummaryTitle = "اشتراكات الكورسات والمدفوعات"
  override val manageSubscriptionAction = "إدارة الاشتراك والدفعات"
  override val noSubscriptionsYet = "لا توجد اشتراكات مسجلة لهذا الطالب"
  override val subscriptionDetailTitle = "تفاصيل الاشتراك والمدفوعات"
  override val totalBilledLabel = "إجمالي الفاتورة"
  override val collectionProgressLabel = "نسبة التحصيل"
  override val subscriptionPeriodLabel = "فترة الاشتراك"
  override val collectPaymentAction = "تحصيل دفعة"
  override val renewSubscriptionAction = "تجديد الاشتراك"
  override val freezeAction = "تجميد"
  override val reactivateAction = "إعادة تفعيل"
  override val suspendAction = "إيقاف إداري"
  override val renewalHistoryTitle = "سجل التجديدات"
  override val paymentLedgerTitle = "سجل الدفعات والحركات المالية"
  override val auditLogTitle = "سجل التدقيق والتعديلات"
  override val noRenewalsYet = "لا توجد عمليات تجديد مسجلة بعد"
  override val noPaymentsYet = "لا توجد دفعات أو ذمم مسجلة لهذا الاشتراك"
  override val renewalTypeLabel = "نوع التجديد *"
  override val renewalTypePaid = "مدفوع الآن"
  override val renewalTypeOnAccount = "على الحساب (آجل)"
  override val renewalTypeFree = "مجاني"
  override val customRenewalAmountLabel = "مبلغ التجديد المخصص *"
  override val renewalDurationLabel = "مدة التجديد (أشهر)"
  override val reasonRequiredLabel = "السبب (إلزامي) *"
  override val reasonOrNotesLabel = "ملاحظات / سبب"
  override val freeRenewalNotice = "التجديد المجاني يُسجّل بمبلغ 0 ولا يُدخل أي مبلغ في الدخل الفعلي."
  override val onAccountRenewalNotice =
    "التجديد على الحساب يُضاف كمتبقٍ مستحق ولا يُحسب في الدخل الفعلي حتى يتم تحصيله."
  override val collectPaymentTitle = "تحصيل دفعة للاشتراك"
  override val collectAmountLabel = "المبلغ المحصل *"
  override val receiptDateLabel = "تاريخ التحصيل الفعلي (YYYY-MM-DD) *"
  override val linkReceivableOptionalLabel = "ربط بسجل مستحق على الحساب (اختياري)"
  override val noneLabel = "دون ربط محدد"
  override val freezeTitle = "تجميد الاشتراك مؤقتاً"
  override val freezeStartLabel = "تاريخ بداية التجميد *"
  override val freezeEndLabel = "تاريخ نهاية التجميد *"
  override val freezeExtensionNotice =
    "عند إعادة التفعيل يتم تمديد تاريخ انتهاء الاشتراك بعدد أيام التجميد الفعلية دون المساس بالحضور السابق."
  override val suspendTitle = "إيقاف الاشتراك إدارياً"
  override val suspendNoExtensionNotice =
    "الإيقاف الإداري لا يمدد مدة الاشتراك تلقائياً ولا يؤثر على سجلات الحضور التاريخية."
  override val editTransactionTitle = "تعديل حركة مالية"
  override val voidTransactionTitle = "إلغاء حركة مالية (Void)"
  override val voidWarningText =
    "لن يتم حذف الحركة من قاعدة البيانات؛ سيتم وسمها كملغاة وإعادة احتساب رصيد الاشتراك والدخل الفعلي."
  override val confirmVoidAction = "تأكيد الإلغاء"
  override val statusReceivedLabel = "مقبوض"
  override val statusOnAccountLabel = "على الحساب"
  override val statusVoidedLabel = "ملغى"
  override val actualIncomeLabel = "الدخل الفعلي المقبوض"
  override val actualExpensesLabel = "المصروفات الفعلية"
  override val outstandingReceivablesLabel = "الذمم / المستحقات قيد التحصيل"
  override val receivablesExcludedNotice =
    "يحتسب الدخل الفعلي من الدفعات المقبوضة فقط؛ المستحقات على الحساب والحركات الملغاة مستثناة."
  override val voidedReasonPrefix = "سبب الإلغاء"
  override val auditEditLabel = "تعديل"
  override val auditVoidLabel = "إلغاء"
  override val subscriptionOperationSaved = "تم تنفيذ العملية وتحديث الأرصدة بنجاح"
  override val errorInvalidAmount = "يرجى إدخال مبلغ صحيح أكبر من صفر"
  override val errorExceedsRemaining = "المبلغ المدخل يتجاوز الرصيد المتبقي على الاشتراك"
  override val errorReasonRequired = "يرجى كتابة السبب لإتمام هذه العملية"
  override val errorInvalidDateRange = "تاريخ أو نطاق التواريخ غير صحيح"
  override val errorAlreadyVoided = "هذه الحركة ملغاة بالفعل"
  override val errorCannotEditVoided = "لا يمكن تعديل حركة مالية ملغاة"
  override val errorDuplicateCourse = "الطالب مسجل بالفعل في هذا الكورس"
  override val errorGroupNotInCourse = "المجموعة المختارة غير تابعة لهذا الكورس"
  override val errorInvalidBalance = "العملية تؤدي إلى رصيد سالب أو تحصيل يتجاوز قيمة الاشتراك"
  override val errorInvalidTransition = "تغيير حالة الاشتراك غير مسموح في الحالة الحالية"
  override val errorGenericOperation = "تعذر إتمام العملية، يرجى التحقق من البيانات"
  override val renewalTypePartial = "دفعة جزئية"
  override val partialRenewalNotice =
    "يُسجّل المبلغ المدفوع الآن كمقبوض فعلي، ويُضاف المتبقي كذمة على الحساب دون المساس بالقيود السابقة."
  override val totalSubscriptionAmountLabel = "قيمة الاشتراك الكلي *"
  override val paidNowAmountLabel = "المبلغ المدفوع الآن *"
  override val remainingOnAccountLabel = "المتبقي على الحساب"
  override val overpaymentWarningText =
    "المبلغ المدفوع أكبر من قيمة البند الكلي! لا يُسمح بالحفظ إلا بتأكيد إداري صريح."
  override val overpaymentConfirmLabel = "تأكيد إداري صريح لتجاوز المبلغ المدفوع للقيمة الكلية"
  override val referenceTypeLabel = "مرجع البند *"
  override val referenceCourseOption = "مرتبط بكورس"
  override val referenceGeneralOption = "بدون كورس / عام"
  override val selectCourseLabel = "الكورس *"
  override val selectCoursePlaceholder = "اختر الكورس المسجّل فيه الطالب"
  override val noEnrolledCoursesWarning = "لا توجد كورسات مسجّل فيها الطالب ضمن هذا المركز"
  override val errorCourseRequired = "يرجى اختيار الكورس قبل الحفظ"
  override val itemDescriptionLabel = "وصف البند *"
  override val itemDescriptionPlaceholder = "مثال: قميص النادي، قفازات، معدات..."
  override val errorItemDescriptionRequired = "يرجى كتابة وصف البند أو السبب"
  override val recordLegacyOrGeneralDebtAction = "تسجيل مديونية قديمة / بند عام"
  override val recordLegacyOrGeneralDebtTitle = "تسجيل مديونية قديمة أو بند عام"
  override val addLegacyDebtOptionalToggle = "إضافة مديونية قديمة / سابقة (اختياري)"
  override val legacyDebtAmountLabel = "مبلغ المديونية القديمة"
  override val legacyDebtDateLabel = "تاريخ المديونية *"
  override val legacyDebtReasonLabel = "سبب المديونية / ملاحظة *"
  override val legacyDebtBadgeLabel = "مديونية قديمة"
  override val generalStoreBadgeLabel = "عام / متجر"
  override val standaloneDebtsSectionTitle = "الذمم العامة والمديونيات القديمة"
  override val collectDebtAction = "تحصيل"
  override val summaryOldDebtLabel = "المديونية القديمة"
  override val summaryNewRemainingLabel = "المتبقي الجديد"
  override val summaryTotalReceivablesLabel = "إجمالي الذمم"
  override val courseVsGeneralReportTitle = "فصل تقارير الكورسات عن المتجر / العام"
  override val courseIncomeReportLabel = "إيرادات الكورسات المقبوضة"
  override val generalIncomeReportLabel = "إيرادات المتجر / العام المقبوضة"
  override val courseReceivablesReportLabel = "ذمم الكورسات قيد التحصيل"
  override val generalReceivablesReportLabel = "ذمم المتجر / العام والقديمة"
  override val markAsLegacyDebtLabel = "تسجيل كمديونية قديمة / سابقة"
  override val errorOverpaymentRequiresConfirmation =
    "المبلغ المدفوع يتجاوز القيمة الكلية؛ يرجى تفعيل التأكيد الإداري الصريح أو تعديل المبلغ."

  override fun formatDateRange(startIso: String, endIso: String): String = "من $startIso إلى $endIso"

  override val studentTabAttendance = "الحضور"
  override val studentAttendanceTitle = "الحضور والانصراف"
  override val studentAttendanceSubtitle = "سجّل دخولك وخروجك عبر مسح رمز QR الخاص بالأكاديمية"
  override val checkInAction = "تسجيل الدخول"
  override val checkOutAction = "تسجيل الخروج"
  override val openAttendanceBadge = "حاضر حالياً (سجل مفتوح)"
  override val completedAttendanceBadge = "مكتمل"
  override val lateStatusBadge = "متأخر عن الحصة"
  override val absentStatusBadge = "غياب مؤكد"
  override val checkInTimeLabel = "وقت الدخول"
  override val checkOutTimeLabel = "وقت الخروج"
  override val noOpenSessionHint = "لا يوجد سجل دخول مفتوح حالياً"
  override val attendanceHistoryTitle = "سجل الدخول والخروج"
  override val noGeneralAttendanceYet = "لا توجد سجلات حضور مسجلة بعد"
  override val checkInSuccessMsg = "تم تسجيل الدخول بنجاح"
  override val checkOutSuccessMsg = "تم تسجيل الخروج بنجاح"
  override val scanQrCheckInTitle = "مسح رمز QR لتسجيل الدخول"
  override val scanQrCheckOutTitle = "مسح رمز QR لتسجيل الخروج"
  override val scanQrInstruction = "وجّه الكاميرا نحو رمز QR المعتمد في الأكاديمية أو أدخل الرمز يدوياً بالأسفل"
  override val cameraPermissionRequired = "يلزم إذن الكاميرا لمسح رمز QR تلقائياً"
  override val grantCameraPermissionAction = "منح إذن الكاميرا"
  override val cameraPermissionDeniedHint = "تم رفض إذن الكاميرا؛ يمكنك استخدام الإدخال اليدوي للرمز أدناه."
  override val manualQrFallbackLabel = "الإدخال اليدوي للرمز (بديل)"
  override val manualQrPlaceholder = "الصق نص رمز QR هنا..."
  override val submitManualQrAction = "تأكيد الرمز"
  override val cameraScannerUnavailableHint = "الكاميرا قيد التهيئة أو غير متاحة؛ الإدخال اليدوي متاح دائماً."
  override val academyQrSectionTitle = "أكواد الحضور والانصراف الثابتة (QR)"
  override val academyQrSecurityNotice =
    "تنبيه: الرمز الثابت قابل للتصوير والمشاركة ولا يثبت وحده وجود الطالب فعلياً داخل الأكاديمية."
  override val checkInQrTitle = "رمز QR لتسجيل الدخول"
  override val checkOutQrTitle = "رمز QR لتسجيل الخروج"
  override val qrTokenStatusActive = "فعّال"
  override val printQrAction = "طباعة"
  override val saveQrPngAction = "حفظ كصورة"
  override val regenerateQrAction = "إعادة توليد وإلغاء القديم"
  override val regenerateQrConfirmTitle = "إعادة توليد رمز QR؟"
  override val regenerateQrConfirmBody =
    "سيتم إلغاء الرمز السابق فوراً ولن يعمل بعد الآن، ويلزم طباعة أو تعليق الرمز الجديد."
  override val qrRegeneratedSuccess = "تم توليد رمز جديد وإلغاء الرمز السابق بنجاح"
  override val qrSavedSuccess = "تم حفظ صورة رمز QR بنجاح"
  override val qrPrintStartedNotice = "تم إرسال رمز QR إلى خدمة الطباعة"
  override val qrLoadingNotice = "جاري تحميل وتجهيز رموز QR..."
  override val qrLoadErrorNotice = "تعذر تحميل رموز QR الخاصة بالأكاديمية. اضغط إعادة المحاولة."
  override val qrRetryAction = "إعادة المحاولة"
  override val qrSectionTestHeader = "اختبار قسم QR"
  override val qrBlockedByPermissionNotice =
    "قسم QR غير متاح لهذا الحساب لأن صلاحية إدارة الإعدادات غير مفعّلة."
  override val navAbout = "حول البرنامج"
  override val aboutAppTitle = "حول البرنامج"
  override val aboutDescription =
    "نظام متكامل لإدارة الأكاديميات الرياضية، الاشتراكات، المدفوعات، والحضور عبر QR."
  override val aboutVersionNameLabel = "إصدار البرنامج"
  override val aboutVersionCodeLabel = "نسخة البرنامج (Build)"
  override val aboutPackageIdLabel = "معرّف الحزمة"
  override val aboutBuildTypeLabel = "نوع البناء"
  override val aboutAcademyCenterLabel = "معرّف المركز النشط (centerId)"
  override val aboutCurrentRoleLabel = "الدور الحالي"
  override val aboutQrStatusLabel = "حالة رموز QR"
  override val aboutQrReadyValue = "جاهزة ومفعّلة"
  override val aboutQrPendingValue = "قيد التجهيز / غير محمّلة"
  override val kpiTotalPresentToday = "الحضور اليوم"
  override val kpiCurrentlyInside = "متواجدون الآن"
  override val kpiCompletedToday = "خروج مكتمل"
  override val kpiLateSessions = "تأخر حصص"
  override val kpiConfirmedAbsent = "غياب مؤكد"
  override val kpiOpenRecords = "سجلات مفتوحة"
  override val attendanceModeGeneral = "دخول / خروج الأكاديمية"
  override val attendanceModeCourses = "حضور الحصص"
  override val attendanceModeAudit = "سجل التدقيق"
  override val attendanceSearchHint = "ابحث باسم الطالب أو رقم الطالب أو الهوية..."
  override val filterAllDates = "كل التواريخ"
  override val filterTodayOnly = "اليوم فقط"
  override val filterAllCourses = "كل الكورسات"
  override val filterAllGroups = "كل المجموعات"
  override val manualCorrectionAction = "تصحيح يدوي"
  override val correctionDialogTitle = "تصحيح سجل الحضور"
  override val correctionCheckInLabel = "وقت الدخول (HH:mm) *"
  override val correctionCheckOutLabel = "وقت الخروج (HH:mm) *"
  override val correctionSavedSuccess = "تم حفظ التصحيح وتوثيقه في سجل التدقيق"
  override val auditHistoryEmpty = "لا توجد تعديلات أو تصحيحات مسجلة بعد"
  override val noGeneralLogsFound = "لا توجد سجلات مطابقة لمعايير البحث"

  override fun attendanceErrorMessage(code: com.example.model.AttendanceErrorCode): String =
    when (code) {
      com.example.model.AttendanceErrorCode.INVALID_QR_FORMAT ->
        "صيغة رمز QR غير صالحة"
      com.example.model.AttendanceErrorCode.WRONG_CENTER ->
        "هذا الرمز تابع لأكاديمية أخرى"
      com.example.model.AttendanceErrorCode.WRONG_OPERATION ->
        "هذا الرمز غير مخصص لهذه العملية (تحقق من رمز الدخول أو الخروج)"
      com.example.model.AttendanceErrorCode.TOKEN_REVOKED ->
        "هذا الرمز ملغى ولا يمكن استخدامه"
      com.example.model.AttendanceErrorCode.TOKEN_NOT_FOUND ->
        "رمز QR غير معروف أو غير مسجل في النظام"
      com.example.model.AttendanceErrorCode.STUDENT_NOT_FOUND ->
        "تعذر العثور على ملف الطالب"
      com.example.model.AttendanceErrorCode.STUDENT_INACTIVE ->
        "حساب الطالب غير نشط حالياً"
      com.example.model.AttendanceErrorCode.NO_ELIGIBLE_SUBSCRIPTION ->
        "لا يوجد اشتراك فعال يسمح بتسجيل الدخول"
      com.example.model.AttendanceErrorCode.SUBSCRIPTION_FROZEN ->
        "الاشتراك مجمّد حالياً ولا يسمح بالدخول"
      com.example.model.AttendanceErrorCode.SUBSCRIPTION_SUSPENDED ->
        "الاشتراك موقوف إدارياً ولا يسمح بالدخول"
      com.example.model.AttendanceErrorCode.ALREADY_CHECKED_IN_OPEN ->
        "لديك تسجيل دخول مفتوح بالفعل؛ يجب تسجيل الخروج أولاً"
      com.example.model.AttendanceErrorCode.NO_OPEN_CHECK_IN ->
        "لا يوجد سجل دخول مفتوح لإغلاقه"
      com.example.model.AttendanceErrorCode.ALREADY_CHECKED_OUT ->
        "تم تسجيل الخروج مسبقاً؛ لا يوجد سجل دخول مفتوح"
      com.example.model.AttendanceErrorCode.REASON_REQUIRED ->
        "يرجى كتابة سبب التصحيح لإتمام العملية"
      com.example.model.AttendanceErrorCode.RECORD_NOT_FOUND ->
        "السجل المطلوب غير موجود"
      com.example.model.AttendanceErrorCode.INVALID_TIME_FORMAT ->
        "صيغة الوقت غير صحيحة، استخدم HH:mm مثل 18:30"
      com.example.model.AttendanceErrorCode.INVALID_TRANSITION ->
        "العملية غير مسموحة في الحالة الحالية"
      com.example.model.AttendanceErrorCode.SESSION_SCHEDULE_REQUIRED ->
        "لا يمكن تسجيل التأخر دون جدول حصة معتمد"
      com.example.model.AttendanceErrorCode.GRACE_PERIOD_NOT_ELAPSED ->
        "لا يمكن تأكيد الغياب قبل انتهاء مهلة الحضور"
      com.example.model.AttendanceErrorCode.PERMISSION_DENIED ->
        "ليست لديك صلاحية تنفيذ هذا الإجراء"
      com.example.model.AttendanceErrorCode.COURSE_ATTENDANCE_DISABLED ->
        "حضور الكورسات معطّل حالياً من إعدادات الأكاديمية"
      com.example.model.AttendanceErrorCode.COURSE_QR_DISABLED ->
        "تسجيل حضور الكورسات عبر QR معطّل حالياً"
      com.example.model.AttendanceErrorCode.NO_ACTIVE_ACADEMY_CHECK_IN ->
        "يجب تسجيل دخول الأكاديمية أولاً قبل مسح QR الكورس"
      com.example.model.AttendanceErrorCode.NOT_ENROLLED_IN_COURSE ->
        "الطالب غير مسجل في هذا الكورس ضمن هذا المركز"
      com.example.model.AttendanceErrorCode.DUPLICATE_COURSE_ATTENDANCE ->
        "تم تسجيل حضورك مسبقاً في هذا الكورس اليوم"
    }

  override val accountSuspendedError = "هذا الحساب موقوف حالياً، يرجى التواصل مع إدارة الأكاديمية"
  override val accountArchivedError = "هذا الحساب مؤرشف ولا يمكن تسجيل الدخول به"
  override val accountInactiveError = "هذا الحساب غير مفعّل حالياً، يرجى التواصل مع إدارة الأكاديمية"
  override val loginTabCoach = "دخول المدرب"

  override val navCoaches = "المدربون"
  override val coachesTitle = "إدارة المدربين"
  override val addCoachTitle = "إضافة مدرب جديد"
  override val editCoachTitle = "تعديل بيانات المدرب"
  override val coachDetailsTitle = "ملف المدرب"
  override val coachStatusActive = "نشط"
  override val coachStatusSuspended = "موقوف"
  override val coachStatusArchived = "مؤرشف"
  override val coachUsernameLabel = "اسم المستخدم للدخول *"
  override val coachEmailOptionalLabel = "البريد الإلكتروني (اختياري)"
  override val coachNotesLabel = "ملاحظات (اختياري)"
  override val coachSpecialtyLabel = "التخصص الرياضي *"
  override val pickCoachPhoto = "اختيار صورة شخصية للمدرب"
  override val suspendCoachAction = "إيقاف"
  override val reactivateCoachAction = "إعادة تفعيل"
  override val archiveCoachAction = "أرشفة"
  override val deleteCoachAction = "حذف"
  override val resetCoachPasswordAction = "إعادة تعيين كلمة المرور"
  override val coachSavedSuccess = "تم حفظ بيانات المدرب وحساب الدخول بنجاح"
  override val coachDeletedSuccess = "تم حذف المدرب غير المرتبط نهائياً"
  override val coachArchivedInsteadNotice =
    "المدرب مرتبط بكورسات أو سجلات تاريخية؛ تم تحويله إلى مؤرشف للحفاظ على البيانات"
  override val coachLinkedCoursesTitle = "الكورسات المسندة"
  override val coachLinkedGroupsTitle = "المجموعات المسندة"
  override val coachLinkedSessionsTitle = "الحصص في الجدول"
  override val coachLinkedStudentsTitle = "الطلاب المرتبطون"
  override val noCoachesYet = "لا يوجد مدربون مسجلون حالياً"
  override val noActiveCoachesAvailable = "لا يوجد مدربون نشطون متاحون حالياً"
  override val coachNavDashboard = "الرئيسية"
  override val coachNavCourses = "كورساتي"
  override val coachNavSchedule = "جدولي"
  override val coachNavStudents = "طلابي"
  override val coachNavAttendance = "الحضور"
  override val coachNavProfile = "ملفي"
  override val coachDashboardGreeting = "بوابة المدرب"
  override val coachDashboardSubtitle = "متابعة كورساتك وحصصك وطلابك وتسجيل الحضور"
  override val coachRestrictedPrivacyNotice =
    "بيانات الأمان والملف المالي والرسوم مخفية حسب صلاحية المدرب"

  override fun coachErrorMessage(code: com.example.domain.CoachErrorCode): String =
    when (code) {
      com.example.domain.CoachErrorCode.PERMISSION_DENIED ->
        "ليست لديك صلاحية إدارة المدربين"
      com.example.domain.CoachErrorCode.CROSS_CENTER_DENIED ->
        "لا يمكن تعديل مدرب يتبع لأكاديمية أخرى"
      com.example.domain.CoachErrorCode.EMPTY_NAME ->
        "يرجى إدخال اسم المدرب"
      com.example.domain.CoachErrorCode.EMPTY_USERNAME ->
        "اسم المستخدم يجب أن لا يقل عن 3 خانات وبدون مسافات"
      com.example.domain.CoachErrorCode.USERNAME_TAKEN ->
        "اسم المستخدم مستخدم بالفعل في هذه الأكاديمية"
      com.example.domain.CoachErrorCode.INVALID_PASSWORD ->
        "كلمة المرور يجب أن لا تقل عن 8 خانات وبدون مسافات"
      com.example.domain.CoachErrorCode.INVALID_PHONE ->
        "رقم الهاتف غير صالح (أدخل 10-11 رقماً أو اتركه فارغاً)"
      com.example.domain.CoachErrorCode.COACH_NOT_FOUND ->
        "تعذر العثور على ملف المدرب"
      com.example.domain.CoachErrorCode.COACH_HAS_LINKS_ARCHIVED ->
        "المدرب مرتبط بسجلات سابقة وتمت أرشفته حفاظاً على التاريخ"
    }

  override val courseStatusActive = "نشط"
  override val courseStatusPaused = "متوقف مؤقتاً"
  override val courseStatusArchived = "مؤرشف"
  override val coursePublishForEnrollmentLabel = "متاح لتقديم طلبات الطلاب"
  override val courseAllowWaitlistLabel = "السماح بقائمة الانتظار عند امتلاء السعة"
  override val courseDescriptionLabel = "وصف الكورس"
  override val courseAgeGroupLabel = "الفئة العمرية"
  override val courseDurationMonthsLabel = "المدة الافتراضية (أشهر)"
  override val courseCapacityLabel = "السعة القصوى للمقاعد *"
  override val courseMonthlyPriceLabel = "الرسوم الشهرية *"
  override val courseImageLabel = "صورة الكورس"
  override val pickCourseImage = "اختيار صورة للكورس"
  override val editCourseTitle = "تعديل الكورس"
  override val courseDetailsTitle = "تفاصيل الكورس"
  override val responsibleCoachTitle = "المدرب المسؤول"
  override val noCoachAssignedLabel = "لم يُحدد مدرب بعد"
  override val viewCoachDetailsAction = "ملف المدرب"
  override val enrolledStudentsTitle = "الطلاب المسجلون"
  override val noEnrolledStudentsInCourse = "لا يوجد طلاب مسجلون في هذا الكورس بعد"
  override val viewStudentProfileAction = "ملف الطالب"
  override val statusPendingLabel = "بانتظار الحضور"
  override val didNotCheckOutLabel = "لم يسجل الخروج"
  override val stayDurationLabel = "مدة البقاء"
  override val attendanceSettingsTitle = "إعدادات الحضور والكورسات"
  override val enableCourseAttendanceLabel = "تفعيل حضور الكورسات"
  override val enableCourseQrLabel = "تفعيل QR الكورسات"
  override val coachCanRecordAttendanceLabel = "صلاحية المدرب لتسجيل حضور الكورسات"
  override val coachCanEditAttendanceLabel = "صلاحية المدرب لتعديل حضور الكورسات"
  override val lateGraceMinutesLabel = "مهلة التأخير (بالدقائق)"
  override val attendanceSettingsSaved = "تم حفظ إعدادات الحضور بنجاح"
  override val generateCourseQrAction = "إنشاء / طباعة QR كورس"
  override val scanCourseQrAction = "مسح QR الكورس"
  override val smartQrScanAction = "مسح QR للحضور والانصراف"
  override val smartQrScanTitle = "مسح رمز QR الذكي"
  override val smartQrScanInstruction = "وجّه الكاميرا نحو رمز QR لتسجيل الدخول أو الخروج أو حضور الكورس تلقائياً"
  override val courseAttendancePresentSuccessMsg = "تم تسجيل حضورك في الكورس (حاضر)"
  override val courseAttendanceLateSuccessMsg = "تم تسجيل حضورك في الكورس (متأخر)"
  override val courseQrRecordedSuccess = "تم تسجيل حضور الكورس بنجاح"
  override val attendanceReportTitle = "تقارير الحضور (PDF)"
  override val reportDailyLabel = "يومي"
  override val reportWeeklyLabel = "أسبوعي"
  override val reportMonthlyLabel = "شهري"
  override val reportAllStudentsLabel = "جميع الطلاب"
  override val reportSingleStudentLabel = "طالب محدد"
  override val exportPdfReportAction = "تصدير / طباعة PDF"
  override val studentNotesTitle = "الملاحظات"
  override val addNoteAction = "إضافة ملاحظة"
  override val editNoteAction = "تعديل الملاحظة"
  override val noteTitleLabel = "عنوان الملاحظة"
  override val noteDetailsLabel = "تفاصيل الملاحظة"
  override val noteEditReasonLabel = "سبب التعديل (إلزامي)"
  override val noStudentNotesYet = "لا توجد ملاحظات مسجلة لهذا الطالب بعد"
  override val noteHistoryTitle = "سجل تعديلات الملاحظة"
  override val comprehensiveStudentReportAction = "التقرير الشامل للطالب (PDF)"
  override val changeAssignedCoachAction = "تغيير المدرب"
  override val pauseCourseAction = "إيقاف مؤقت"
  override val activateCourseAction = "تفعيل"
  override val archiveCourseAction = "أرشفة"
  override val coachAssignmentHistoryTitle = "سجل تعيينات المدربين"
  override val noAssignmentHistoryYet = "لا توجد تغييرات مسجلة على تعيينات المدربين"
  override val courseSavedSuccess = "تم حفظ الكورس وتحديث الربط بنجاح"

  override fun courseErrorMessage(code: com.example.domain.CourseErrorCode): String =
    when (code) {
      com.example.domain.CourseErrorCode.PERMISSION_DENIED ->
        "ليست لديك صلاحية إدارة الكورسات"
      com.example.domain.CourseErrorCode.CROSS_CENTER_DENIED ->
        "لا يمكن تعديل كورس يتبع لأكاديمية أخرى"
      com.example.domain.CourseErrorCode.EMPTY_TITLE ->
        "يرجى إدخال عنوان الكورس"
      com.example.domain.CourseErrorCode.INVALID_CAPACITY ->
        "السعة يجب أن تكون أكبر من صفر"
      com.example.domain.CourseErrorCode.INVALID_PRICE ->
        "السعر الشهري غير صالح"
      com.example.domain.CourseErrorCode.INVALID_DURATION ->
        "المدة يجب أن تكون شهراً واحداً على الأقل"
      com.example.domain.CourseErrorCode.COACH_NOT_FOUND,
      com.example.domain.CourseErrorCode.COACH_NOT_ACTIVE ->
        "المدرب المختار غير موجود أو غير نشط في هذه الأكاديمية"
      com.example.domain.CourseErrorCode.COACH_NOT_QUALIFIED ->
        "المدرب المختار غير مؤهل لهذا التخصص الرياضي"
      com.example.domain.CourseErrorCode.ARCHIVED_SPECIALIZATION ->
        "التخصص المختار مؤرشف ولا يمكن ربطه بكورس جديد"
      com.example.domain.CourseErrorCode.ARCHIVED_AGE_CATEGORY ->
        "الفئة العمرية المختارة مؤرشفة ولا يمكن استخدامها"
      com.example.domain.CourseErrorCode.INVALID_DATE_RANGE ->
        "صيغة تاريخ البداية أو النهاية غير صحيحة أو النهاية قبل البداية"
      com.example.domain.CourseErrorCode.COURSE_NOT_FOUND ->
        "الكورس غير موجود"
    }

  override val studentTabDiscoverCourses = "الكورسات"
  override val studentTabMyRequests = "طلباتي"
  override val discoverCoursesTitle = "استعراض الكورسات المتاحة"
  override val discoverCoursesSubtitle = "تصفح برامج الأكاديمية وقدّم طلب التسجيل للموافقة الإدارية"
  override val applyToCourseAction = "تقديم طلب تسجيل"
  override val submitEnrollmentRequestTitle = "طلب تسجيل في كورس"
  override val selectPreferredGroupLabel = "اختر المجموعة المفضلة"
  override val requestNoteOptionalLabel = "ملاحظات للمدير (اختياري)"
  override val submitRequestAction = "إرسال الطلب"
  override val enrollmentRequestSubmittedMsg =
    "تم إرسال طلبك بنجاح وبانتظار مراجعة الإدارة؛ لن يُنشأ اشتراك إلا بعد القبول."
  override val courseSeatsAvailable = "مقاعد متاحة"
  override val courseFullWaitlistOpen = "مكتمل - قائمة انتظار متاحة"
  override val courseFullClosed = "مكتمل السعة"
  override val alreadyEnrolledBadge = "مسجل حالياً"
  override val requestOpenBadge = "طلب قيد المراجعة"
  override val myRequestsTitle = "طلبات التسجيل الخاصة بي"
  override val noEnrollmentRequestsYet = "لم تقدّم أي طلبات تسجيل حتى الآن"
  override val cancelRequestAction = "إلغاء الطلب"
  override val requestCancelledMsg = "تم إلغاء طلب التسجيل"
  override val viewSubscriptionAction = "عرض الاشتراك"
  override val rejectionReasonLabel = "سبب الرفض"
  override val adminNoteLabel = "ملاحظة الإدارة"
  override val requestStatusPending = "قيد المراجعة"
  override val requestStatusApproved = "مقبول"
  override val requestStatusRejected = "مرفوض"
  override val requestStatusWaitlisted = "قائمة الانتظار"
  override val requestStatusCancelled = "ملغى"

  override val navEnrollmentRequests = "طلبات التسجيل"
  override val enrollmentRequestsTitle = "إدارة طلبات التسجيل"
  override val approveRequestAction = "قبول وتفعيل"
  override val rejectRequestAction = "رفض الطلب"
  override val waitlistRequestAction = "قائمة انتظار"
  override val requestApprovedMsg =
    "تم قبول الطلب وإنشاء التسجيل والاشتراك غير المدفوع دون تسجيل قبض مالي"
  override val requestRejectedMsg = "تم رفض الطلب وإشعار الطالب بالسبب"
  override val requestWaitlistedMsg = "تم نقل الطلب إلى قائمة الانتظار"
  override val sectionNotificationsTitle = "إشعارات طلبات التسجيل"
  override val markAllReadAction = "تحديد الكل كمقروء"
  override val noNotificationsYet = "لا توجد إشعارات في هذا القسم حالياً"
  override val unreadBadgeLabel = "جديد"

  override fun enrollmentErrorMessage(code: com.example.domain.EnrollmentRequestErrorCode): String =
    when (code) {
      com.example.domain.EnrollmentRequestErrorCode.PERMISSION_DENIED ->
        "ليست لديك صلاحية تنفيذ هذا الإجراء"
      com.example.domain.EnrollmentRequestErrorCode.CROSS_CENTER_DENIED ->
        "لا يمكن تنفيذ هذا الإجراء لطلب يتبع لأكاديمية أخرى"
      com.example.domain.EnrollmentRequestErrorCode.STUDENT_NOT_FOUND ->
        "تعذر العثور على ملف الطالب"
      com.example.domain.EnrollmentRequestErrorCode.COURSE_NOT_AVAILABLE ->
        "الكورس غير متاح للتسجيل حالياً"
      com.example.domain.EnrollmentRequestErrorCode.GROUP_NOT_IN_COURSE ->
        "المجموعة المختارة لا تتبع لهذا الكورس"
      com.example.domain.EnrollmentRequestErrorCode.ALREADY_ENROLLED ->
        "أنت مسجل بالفعل في هذا الكورس"
      com.example.domain.EnrollmentRequestErrorCode.DUPLICATE_PENDING_REQUEST ->
        "لديك طلب مفتوح أو مقبول بالفعل لهذا الكورس"
      com.example.domain.EnrollmentRequestErrorCode.GROUP_FULL ->
        "المجموعة المختارة مكتملة السعة حالياً"
      com.example.domain.EnrollmentRequestErrorCode.WAITLIST_NOT_ALLOWED ->
        "الكورس أو المجموعة مكتملة السعة ولا تقبل قائمة انتظار"
      com.example.domain.EnrollmentRequestErrorCode.REASON_REQUIRED ->
        "يجب كتابة سبب واضح عند رفض الطلب"
      com.example.domain.EnrollmentRequestErrorCode.REQUEST_NOT_FOUND ->
        "تعذر العثور على الطلب المطلوب"
      com.example.domain.EnrollmentRequestErrorCode.INVALID_STATUS_TRANSITION ->
        "لا يمكن تنفيذ هذا الانتقال في الحالة الحالية للطلب"
    }

  override val specializationsTitle = "التخصصات الرياضية"
  override val addSpecializationHint = "اكتب تخصصاً جديداً..."
  override val addSpecializationInlineAction = "+ إضافة تخصص"
  override val specializationArchivedLabel = "مؤرشف"
  override val qualifiedCoachesLabel = "المدربون المؤهلون لهذا التخصص"
  override val noQualifiedCoachesNotice = "لا يوجد مدربون مؤهلون لهذا التخصص بعد؛ يمكنك الاختيار المرن أو ترشيح مدرب نشط"
  override val showAllActiveCoachesOption = "إظهار جميع المدربين النشطين"
  override val ageCategoriesTitle = "الفئات العمرية"
  override val addAgeCategoryHint = "اكتب فئة عمرية جديدة..."
  override val addAgeCategoryInlineAction = "+ إضافة فئة"
  override val ageCategoryLabel = "الفئة العمرية"
  override val courseStartDateLabel = "تاريخ البداية (YYYY-MM-DD)"
  override val courseEndDateLabel = "تاريخ النهاية (YYYY-MM-DD)"
  override val timeDisplayFormatLabel = "تنسيق عرض الوقت"
  override val timeFormat24h = "24 ساعة (18:30)"
  override val timeFormat12h = "12 ساعة (06:30 م)"
  override val addTimeSlotAction = "إضافة وقت"
  override val editTimeSlotTitle = "تعديل موعد أسبوعي"
  override val deleteTimeSlotTitle = "تأكيد حذف الموعد"
  override val deleteTimeSlotConfirm = "هل تريد حذف هذا الموعد الأسبوعي من جدول الكورس؟"
  override val weeklySlotsTitle = "المواعيد الأسبوعية (السبت ← الجمعة)"
  override val noWeeklySlotsYet = "لم تتم إضافة أوقات أسبوعية بعد؛ اضغط «إضافة وقت»"
  override val startTimeLabel = "وقت البداية"
  override val endTimeLabel = "وقت النهاية"
  override val pickStartTimeAction = "تحديد وقت البداية"
  override val pickEndTimeAction = "تحديد وقت النهاية"
  override val actualSessionsTabLabel = "الحصص المنفذة"
  override val recordActualSessionAction = "تسجيل حصة فعلية"
  override val markExecutedAction = "اعتماد التنفيذ"
  override val overrideOccurrenceAction = "تعديل حصة واحدة"
  override val cancelOccurrenceAction = "إلغاء حصة واحدة"
  override val overrideReasonRequired = "سبب التعديل أو الإلغاء إلزامي"
  override val approvedForPayLabel = "معتمدة للاستحقاق"
  override val executedBadge = "منفذة"
  override val autoExecutedBadge = "منفذة تلقائياً"
  override val scheduleAutoExecuteHint = "تُحتسب الحصص المجدولة كمنفذة تلقائياً ما لم يتم تعديلها أو إلغاؤها استثنائياً."
  override val modifiedBadge = "معدّلة استثنائياً"
  override val cancelledBadge = "ملغاة"
  override val scheduledBadge = "مجدولة"
  override val newDateIsoLabel = "التاريخ (YYYY-MM-DD)"

  override fun catalogErrorMessage(code: com.example.model.CatalogErrorCode): String =
    when (code) {
      com.example.model.CatalogErrorCode.PERMISSION_DENIED -> "ليست لديك صلاحية تعديل التصنيفات"
      com.example.model.CatalogErrorCode.EMPTY_NAME -> "يرجى إدخال الاسم"
      com.example.model.CatalogErrorCode.DUPLICATE_NAME -> "هذا الاسم مسجل بالفعل"
      com.example.model.CatalogErrorCode.NOT_FOUND -> "العنصر غير موجود"
      com.example.model.CatalogErrorCode.ARCHIVED_ITEM -> "العنصر مؤرشف ولا يمكن تعيينه مجدداً"
      com.example.model.CatalogErrorCode.INVALID_AGE_RANGE -> "نطاق العمر غير صالح"
      com.example.model.CatalogErrorCode.COURSE_NOT_FOUND -> "الكورس غير موجود"
    }

  override fun scheduleErrorMessage(code: com.example.model.ScheduleErrorCode): String =
    when (code) {
      com.example.model.ScheduleErrorCode.PERMISSION_DENIED -> "ليست لديك صلاحية تعديل الجدول"
      com.example.model.ScheduleErrorCode.INVALID_TIME_RANGE -> "وقت النهاية يجب أن يكون بعد وقت البداية"
      com.example.model.ScheduleErrorCode.INVALID_DATE_RANGE -> "صيغة التاريخ غير صحيحة (YYYY-MM-DD)"
      com.example.model.ScheduleErrorCode.COACH_TIME_CONFLICT -> "يوجد تعارض في وقت المدرب مع حصة أخرى"
      com.example.model.ScheduleErrorCode.GROUP_TIME_CONFLICT -> "يوجد تعارض في وقت المجموعة مع حصة أخرى"
      com.example.model.ScheduleErrorCode.SLOT_NOT_FOUND -> "الموعد غير موجود"
      com.example.model.ScheduleErrorCode.SESSION_NOT_FOUND -> "الحصة غير موجودة"
      com.example.model.ScheduleErrorCode.COURSE_NOT_FOUND -> "الكورس غير موجود"
      com.example.model.ScheduleErrorCode.REASON_REQUIRED -> "يرجى كتابة سبب واضح للتعديل أو الإلغاء"
      com.example.model.ScheduleErrorCode.COACH_NOT_ACTIVE -> "لا يوجد مدرب نشط مرتبط بهذه الحصة"
    }

  override val navCoachFinance = "مالية المدربين"
  override val coachFinanceTitle = "النظام المالي للمدربين"
  override val coachFinanceSubtitle = "الاتفاقيات، احتساب المستحقات، الصرف النقدي، المكافآت والهدايا"
  override val totalCoachPayablesLabel = "ذمم مستحقة غير مدفوعة"
  override val totalCoachPaidLabel = "إجمالي المصروف الفعلي للمدربين"
  override val nonCashRewardsCountLabel = "جوائز وهدايا غير نقدية"
  override val calculateAccrualsAction = "احتساب مستحقات الفترة"
  override val periodMonthLabel = "الفترة (YYYY-MM)"
  override val coachAgreementTitle = "اتفاقية المدرب المالية"
  override val editAgreementAction = "إعداد / تعديل الاتفاقية"
  override val noAgreementYetNotice = "لا توجد اتفاقية مالية نشطة لهذا المدرب"
  override val paymentTypeFixed = "راتب شهري ثابت"
  override val paymentTypePercent = "نسبة من المقبوض الفعلي"
  override val paymentTypePerSession = "مقابل كل حصة منفذة"
  override val paymentTypeMixed = "نموذج مختلط (ثابت + نسبة + حصص)"
  override val monthlyFixedAmountLabel = "الراتب الشهري الثابت"
  override val percentageLabel = "النسبة المئوية (%)"
  override val perSessionAmountLabel = "بدل الحصة الواحدة"
  override val eligibleCoursesLabel = "الكورسات المشمولة بالاتفاقية"
  override val allCoachCoursesOption = "جميع كورسات المدرب"
  override val accrualsTabLabel = "المستحقات"
  override val agreementsTabLabel = "الاتفاقيات"
  override val rewardsTabLabel = "المكافآت والهدايا"
  override val approveAccrualAction = "اعتماد"
  override val lockAccrualAction = "تثبيت / قفل"
  override val adjustAfterLockAction = "تسوية بعد القفل"
  override val recordPayoutAction = "صرف دفعة"
  override val payoutAmountLabel = "مبلغ الدفعة"
  override val payoutMethodLabel = "طريقة الصرف"
  override val payoutHistoryLabel = "سجل الدفعات"
  override val adjustmentDeltaHint = "قيمة التسوية (+ أو -)"
  override val adjustmentReasonLabel = "سبب التسوية (إلزامي)"
  override val grantRewardOrGiftAction = "منح مكافأة / جائزة / هدية"
  override val rewardTypeFinancialIncentive = "حافز مالي"
  override val rewardTypeFinancialBonus = "مكافأة مالية"
  override val rewardTypeHonoraryAward = "جائزة تكريمية (غير نقدية)"
  override val rewardTypeInKindGift = "هدية عينية (غير نقدية)"
  override val rewardTitleLabel = "اسم المكافأة أو الجائزة *"
  override val rewardEstimatedValueLabel = "القيمة (نقدية للمالي / تقديرية للعينية)"
  override val rewardReasonLabel = "السبب"
  override val markDeliveredAction = "تأكيد التسليم"
  override val deliveredBadge = "تم التسليم"
  override val pendingDeliveryBadge = "بانتظار التسليم"
  override val nonCashLedgerNote = "الجوائز التكريمية والهدايا العينية لا تدخل في الربح/الخسارة النقدية ولا الذمم"
  override val unpaidLiabilityNote = "المستحقات غير المدفوعة تُعرض كالتزامات ولا تُخصم كمصروف نقدي إلا عند الصرف الفعلي"
  override val manageCoachFinanceAction = "مالية ومكافآت المدرب"
  override val monthNames =
    listOf(
      "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
      "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
    )
  override val currentMonthAction = "الشهر الحالي"
  override val selectPeriodTitle = "اختيار الشهر والسنة"
  override val recalculateWarningTitle = "مستحقات محسوبة مسبقاً"
  override val recalculateWarningMessage = "توجد مستحقات محسوبة لهذه الفترة لهذا المدرب. هل تريد إعادة الاحتساب وتحديث البنود غير المعتمدة؟ لن تتأثر القيود المعتمدة أو المدفوعة."
  override val recalculateConfirmAction = "إعادة احتساب"
  override val courseDuesBreakdownTitle = "تفصيل المستحقات حسب الكورس"
  override val coachGrandTotalLabel = "الإجمالي الكلي للمدرب"
  override val generalFixedOrOtherLabel = "راتب ثابت / بنود عامة"
  override val rewardsSeparateSummaryLabel = "المكافآت والحوافز (منفصلة عن الراتب)"
  override val agreementEditModeTitle = "طريقة حفظ تعديل الاتفاقية"
  override val agreementEditKeepOldLabel = "الاحتفاظ بالحسابات القديمة واحتساب الفترة السابقة كمستحق، والبدء بالاتفاق الجديد من فترة جديدة"
  override val agreementEditRecalculateLabel = "إعادة احتساب مستحقات الفترة السابقة حسب الاتفاق الجديد"
  override val agreementEditRecalculateWarning = "تحذير إداري: سيؤدي هذا الخيار إلى حذف المستحقات غير المدفوعة السابقة وإعادة احتسابها وفق الشروط الجديدة (لن تُمس المكافآت أو الدفعات المدفوعة)."
  override val agreementEditConfirmCheckbox = "أؤكد كمُدير إعادة احتساب مستحقات الفترة السابقة"
  override val paymentTypeLabel = "نوع الاتفاقية المالية"
  override val rewardTypeLabel = "نوع المكافأة / الجائزة"
  override val rewardCashPendingNote = "تُضاف كالتزام غير مدفوع فقط، ولا تُسجَّل كمصروف إلا عند تأكيد التسليم (منفصلة عن الراتب ومستحقات الكورسات)."
  override val rewardNonCashNote = "غير نقدية: لا تدخل ضمن الذمم أو المصروفات النقدية."
  override val cancelRewardAction = "إلغاء المكافأة"
  override val cancelRewardDialogTitle = "إلغاء وحذف المكافأة نهائياً"
  override val cancelRewardWarning = "سيتم حذف هذه المكافأة نهائياً من قاعدة البيانات وتحديث المستحقات والمصروفات فوراً."
  override val cancelRewardReasonHint = "سبب الإلغاء (اختياري)"
  override val confirmCancelDeleteAction = "تأكيد الإلغاء والحذف"
  override val rewardCancelledDeletedMsg = "تم إلغاء المكافأة وحذفها وتحديث المستحقات والمصروفات"
  override val showPasswordContentDesc = "إظهار كلمة المرور"
  override val hidePasswordContentDesc = "إخفاء كلمة المرور"

  override fun coachFinanceErrorMessage(code: com.example.model.CoachFinanceErrorCode): String =
    when (code) {
      com.example.model.CoachFinanceErrorCode.PERMISSION_DENIED -> "هذا القسم مخصص للمدير فقط"
      com.example.model.CoachFinanceErrorCode.COACH_NOT_FOUND -> "المدرب غير موجود"
      com.example.model.CoachFinanceErrorCode.AGREEMENT_NOT_FOUND -> "الاتفاقية غير موجودة"
      com.example.model.CoachFinanceErrorCode.ACCRUAL_NOT_FOUND -> "سجل الاستحقاق غير موجود"
      com.example.model.CoachFinanceErrorCode.INVALID_AMOUNT -> "المبلغ المدخل غير صالح"
      com.example.model.CoachFinanceErrorCode.INVALID_PERCENTAGE -> "النسبة المئوية يجب أن تكون بين 0 و 100"
      com.example.model.CoachFinanceErrorCode.INVALID_DATE_RANGE -> "نطاق التاريخ غير صحيح"
      com.example.model.CoachFinanceErrorCode.EXCEEDS_REMAINING -> "مبلغ الدفعة يتجاوز المتبقي المستحق"
      com.example.model.CoachFinanceErrorCode.REASON_REQUIRED -> "السبب إلزامي لإتمام التسوية"
      com.example.model.CoachFinanceErrorCode.INVALID_TRANSITION -> "لا يمكن تنفيذ هذا الإجراء في الحالة الحالية"
      com.example.model.CoachFinanceErrorCode.DUPLICATE_PAYOUT -> "تم تسجيل هذه الدفعة مسبقاً"
      com.example.model.CoachFinanceErrorCode.REWARD_NOT_FOUND -> "سجل المكافأة أو الهدية غير موجود"
    }

  override val pickDateTitle = "اختيار التاريخ"
  override val confirmDateAction = "تأكيد التاريخ"
  override val clearDateAction = "مسح"
  override val dateRangeInvalidError = "تاريخ النهاية لا يمكن أن يكون قبل تاريخ البداية"
  override val selectDateHint = "اضغط لاختيار التاريخ"

  override val newMessageAction = "رسالة جديدة"
  override val editMessageAction = "تعديل الرسالة"
  override val deleteMessageAction = "حذف الرسالة"
  override val deleteMessageConfirmTitle = "تأكيد حذف الرسالة"
  override val deleteMessageConfirmBody =
    "سيتم إخفاء الرسالة من صناديق الطلاب والمدربين مع الاحتفاظ بسجل التدقيق والقراءة."
  override val messageTargetLabel = "الفئة المستهدفة *"
  override val targetAllUsers = "جميع المستخدمين"
  override val targetAllStudents = "جميع الطلاب"
  override val targetAllCoaches = "جميع المدربين"
  override val targetSpecificStudents = "طلاب محددون"
  override val targetSpecificCoaches = "مدربون محددون"
  override val targetGroup = "مجموعة تدريبية"
  override val selectRecipientsLabel = "اختيار المستلمين"
  override val includeGroupCoachOption = "تضمين مدرب المجموعة"
  override val selectedRecipientsCountLabel = "عدد المستلمين"
  override val recipientPreviewEmpty = "يرجى اختيار مستلم واحد على الأقل"
  override val messageTitleOptionalLabel = "عنوان الرسالة (اختياري)"
  override val messageBodyRequiredLabel = "نص الرسالة *"
  override val sendMessageAction = "إرسال الرسالة"
  override val searchMessagesHint = "ابحث في العنوان أو المحتوى أو المستلم..."
  override val filterByDateLabel = "تصفية بالتاريخ"
  override val allDatesFilterLabel = "كل التواريخ"
  override val showDeletedToggleLabel = "عرض المحذوفة"
  override val deletedBadge = "محذوفة"
  override val editedBadge = "معدّلة"
  override val readBadge = "مقروءة"
  override val unreadStatusBadge = "غير مقروءة"
  override val readCountSummaryLabel = "تمت القراءة"
  override val messageDetailsTitle = "تفاصيل الرسالة وسجل القراءة"
  override val recipientsListTitle = "قائمة المستلمين وحالة القراءة"
  override val messageAuditHistoryTitle = "سجل التعديلات والحذف"
  override val editReasonOptionalLabel = "سبب التعديل (اختياري)"
  override val noMessagesForRecipient = "لا توجد رسائل موجهة لك حالياً"
  override val messageSendPermissionDenied = "صلاحية الإرسال مخصصة للمدير فقط"
  override val inboxTitle = "صندوق الرسائل"
  override val unreadMessagesBadge = "رسائل غير مقروءة"
  override val legacyAnnouncementBadge = "إعلان عام"
  override val contactManagementTitle = "مراسلة الإدارة"
  override val directConversationsTabLabel = "المحادثات المباشرة"
  override val announcementsTabLabel = "الإعلانات والتعميمات"
  override val newConversationAction = "مراسلة جديدة"
  override val startConversationTitle = "إرسال رسالة إلى إدارة الأكاديمية"
  override val conversationSubjectOptionalLabel = "عنوان الرسالة (اختياري)"
  override val conversationBodyRequiredLabel = "نص الرسالة *"
  override val sendConversationAction = "إرسال للإدارة"
  override val conversationStatusNew = "جديدة"
  override val conversationStatusUnderReview = "قيد المراجعة"
  override val conversationStatusReplied = "تم الرد"
  override val conversationStatusClosed = "مغلقة"
  override val noConversationsYetStudent = "لا توجد رسائل سابقة مع الإدارة؛ اضغط «مراسلة جديدة» للتواصل"
  override val noConversationsYetCoach = "لا توجد مراسلات إدارية سابقة؛ اضغط «مراسلة جديدة» لرفع استفسار أو طلب"
  override val noIncomingConversationsYetManager = "صندوق الوارد فارغ، لا توجد رسائل واردة من الطلاب أو المدربين"
  override val replyAction = "إرسال الرد"
  override val replyFieldPlaceholder = "اكتب ردك هنا..."
  override val conversationClosedNotice = "المحادثة مغلقة، لا يمكن إرسال ردود جديدة حتى إعادة فتحها"
  override val closeConversationAction = "إغلاق المحادثة"
  override val closeConversationConfirmTitle = "تأكيد إغلاق المحادثة"
  override val closeConversationConfirmMessage =
    "هل أنت متأكد من إغلاق هذه المحادثة؟ لن يتمكن الطرفان من إرسال ردود جديدة حتى إعادة فتحها من الإدارة."
  override val reopenConversationAction = "إعادة فتح المحادثة"
  override val markUnderReviewAction = "تعيين قيد المراجعة"
  override val filterAllConversations = "الكل"
  override val filterStudentsConversations = "الطلاب"
  override val filterCoachesConversations = "المدربون"
  override val filterUnreadConversations = "غير المقروءة"
  override val filterStatusLabel = "الحالة"
  override val managerIncomingMessagesTab = "الرسائل الواردة"
  override val managerAnnouncementsTab = "الرسائل الصادرة"
  override val messageEditedLabel = "تم تعديلها"
  override val messageDeletedPlaceholder = "تم حذف هذه الرسالة"
  override val deleteDirectMessageConfirmMessage = "هل أنت متأكد من حذف هذه الرسالة؟ سيتم إخفاء نصها للمستخدمين."
  override val activeOnThisDeviceLabel = "نشط على هذا الجهاز"
  override val lastActivityPrefix = "آخر نشاط:"
  override val saveEditAction = "حفظ التعديل"
  override val searchConversationsHint = "ابحث في الرسائل أو أسماء المرسلين..."
  override val senderStudentBadge = "طالب"
  override val senderCoachBadge = "مدرب"
  override val senderManagerBadge = "الإدارة"
  override val incomingMessagesBadge = "رسائل واردة"
  override val sendDirectMessageAction = "إرسال رسالة"
  override val backToProfileAction = "العودة إلى الملف الشخصي"
  override val emptyDirectThreadHint = "لا توجد رسائل سابقة بعد؛ اكتب رسالتك أدناه لبدء المحادثة"
  override val dashboardAcademySection = "إدارة الأكاديمية"
  override val dashboardScheduleAttendanceSection = "الجدول والحضور"
  override val dashboardFinanceSection = "الإدارة المالية"
  override val dashboardEngagementSection = "التفاعل والإنجازات"
  override val dashboardSystemSection = "النظام"
  override val dashboardNotificationsLabel = "الإشعارات"
  override val dashboardPendingBadge = "معلّق"
  override val dashboardQuickManagementTitle = "الإدارة السريعة"
  override val dashboardAlertsTitle = "التنبيهات وآخر النشاطات"
  override val dashboardGroupStudentsCoaches = "الطلاب والمدربون"
  override val dashboardGroupCoursesGroups = "الكورسات والمجموعات"
  override val dashboardGroupScheduleAttendance = "الجدول والحضور"
  override val dashboardGroupFinance = "الاشتراكات والمالية"
  override val dashboardGroupMessagesRequests = "الرسائل والطلبات"
  override val dashboardGroupReportsEngagement = "التقارير والإنجازات"
  override val dashboardPeriodAll = "الكل"
  override val dashboardPeriod3M = "3 أشهر"
  override val dashboardPeriod6M = "6 أشهر"
  override val dashboardAllQuietNotice = "لا توجد تنبيهات عاجلة حالياً"
  override val dashboardOverviewTitle = "نظرة عامة"
  override val dashboardNeedsAttentionTitle = "إشعارات"
  override val dashboardWelcomeSubtitle = "إليك ملخص نشاط الأكاديمية اليوم"
  override val dashboardUnreadRepliesHint = "رسائل جديدة بانتظار الرد"
  override val dashboardUpcomingClassesHint = "حصص قادمة هذا الأسبوع"
  override val dashboardExpiringHint = "اشتراكات قريبة من الانتهاء"
  override val expiringSubscriptionsDialogTitle = "اشتراكات قريبة من الانتهاء"
  override val confirmRenewTitle = "تأكيد تجديد الاشتراك"
  override val confirmRenewAction = "تأكيد التجديد"

  override fun messageErrorMessage(code: com.example.model.MessageErrorCode): String =
    when (code) {
      com.example.model.MessageErrorCode.PERMISSION_DENIED -> "ليست لديك صلاحية تنفيذ هذا الإجراء"
      com.example.model.MessageErrorCode.EMPTY_BODY -> "يرجى كتابة نص الرسالة قبل الإرسال"
      com.example.model.MessageErrorCode.NO_RECIPIENTS -> "لا يوجد مستلمون نشطون مطابقون للاختيار"
      com.example.model.MessageErrorCode.GROUP_NOT_FOUND -> "المجموعة التدريبية المحددة غير موجودة"
      com.example.model.MessageErrorCode.MESSAGE_NOT_FOUND -> "الرسالة غير موجودة"
      com.example.model.MessageErrorCode.MESSAGE_DELETED -> "تم حذف هذه الرسالة مسبقاً"
      com.example.model.MessageErrorCode.MESSAGE_ALREADY_DELETED -> "تم حذف هذه الرسالة مسبقاً"
      com.example.model.MessageErrorCode.CONVERSATION_NOT_FOUND -> "المحادثة المطلوبة غير موجودة"
      com.example.model.MessageErrorCode.CONVERSATION_CLOSED -> "المحادثة مغلقة، لا يمكن إرسال ردود جديدة حتى إعادة فتحها من الإدارة"
      com.example.model.MessageErrorCode.UNAUTHORIZED_PARTICIPANT -> "ليست لديك صلاحية الوصول إلى هذه المحادثة"
      com.example.model.MessageErrorCode.INVALID_CONVERSATION_STATE -> "حالة المحادثة غير صالحة لهذا الإجراء"
    }

  override val addStoryAction = "إضافة قصة"
  override val editStoryAction = "تعديل القصة"
  override val addAchievementAction = "إضافة إنجاز"
  override val achievementImageLabel = "صورة الإنجاز (اختياري)"
  override val attachAchievementImageAction = "إرفاق صورة"
  override val changeAchievementImageAction = "تغيير الصورة"
  override val removeAchievementImageAction = "إزالة الصورة"
  override val achievementImageMissingFallback = "تعذّر عرض الصورة"
  override val achievementImageSaveError = "تعذّر حفظ الصورة محلياً"
  override val editAchievementAction = "تعديل الإنجاز"
  override val activeStoriesTabLabel = "القصص النشطة"
  override val archiveTabLabel = "الأرشيف والمنتهية"
  override val publishedAchievementsTabLabel = "الإنجازات المنشورة"
  override val archivedAndHiddenTabLabel = "المؤرشفة والمخفية"
  override val storyTitleLabel = "عنوان القصة *"
  override val storySubtitleLabel = "العنوان الفرعي"
  override val storyBodyLabel = "تفاصيل القصة *"
  override val storyTagLabel = "التصنيف / الوسم"
  override val publishedDateLabel = "تاريخ النشر"
  override val expiryDateOptionalLabel = "تاريخ الانتهاء (اختياري)"
  override val storyImageCoverLabel = "غلاف القصة"
  override val gymCoverPresetLabel = "صورة الصالة"
  override val sparringCoverPresetLabel = "صورة النزال"
  override val achievementTitleLabel = "عنوان الإنجاز *"
  override val achievementRecipientLabel = "صاحب الإنجاز / الفريق"
  override val achievementDescriptionLabel = "وصف الإنجاز *"
  override val linkStudentOptionalLabel = "ربط بطالب (اختياري)"
  override val academyWideAchievementOption = "إنجاز عام للأكاديمية"
  override val hideAction = "إخفاء"
  override val restoreAction = "استعادة"
  override val archiveStoryBadge = "مؤرشفة"
  override val expiredStoryBadge = "منتهية الصلاحية"
  override val storyPublishingSettingsTitle = "صلاحيات نشر القصص"
  override val storyCoachModeLabel = "المدربون"
  override val storyStudentModeLabel = "الطلاب"
  override val storyModeDirectPublish = "السماح بالنشر المباشر"
  override val storyModeRequiresApproval = "النشر بعد موافقة المدير"
  override val storyModeViewOnly = "المشاهدة فقط"
  override val storyPendingApprovalBadge = "بانتظار الموافقة"
  override val storyApprovePublishAction = "موافقة ونشر"
  override val storyPendingTabLabel = "قيد الموافقة"
  override val storyNoPendingMessage = "لا توجد قصص بانتظار الموافقة حالياً"
  override val storyPreviousAction = "السابق"
  override val storyNextAction = "التالي"
  override val storyMissingImageFallback = "الصورة غير متوفرة"
  override val storySettingsSavedNotice = "تم حفظ صلاحيات نشر القصص"
  override val storyRemainingHoursLabel = "س"
  override val storyRemainingMinutesLabel = "د"
  override val storyUnviewedRingLabel = "قصة غير مشاهدة"
  override val storyViewersTitle = "مشاهدو القصة"
  override val storyNoViewsYet = "لا توجد مشاهدات لهذه القصة بعد"
  override val storyDeletedUserLabel = "مستخدم محذوف"
  override val storyViewsLabel = "مشاهدة"
  override val storyViewersLoadError = "تعذّر تحميل قائمة المشاهدين"
  override val storyShowMoreLabel = "عرض المزيد"
  override val yourStoryLabel = "قصتك"
  override val storyShowLessLabel = "عرض أقل"
  override val publishedBadge = "منشور"
  override val hiddenBadge = "مخفي"
  override val readOnlyViewBadge = "للمشاهدة فقط"
  override val confirmDeleteContentTitle = "تأكيد الحذف النهائي"
  override val confirmDeleteContentBody = "هل أنت متأكد من حذف هذا المحتوى؟ لا يمكن التراجع عن الحذف."
  override val noActiveStoriesMessage = "لا توجد قصص نشطة منشورة حالياً"
  override val noArchivedStoriesMessage = "لا توجد قصص مؤرشفة أو منتهية الصلاحية"
  override val noPublishedAchievementsMessage = "لا توجد إنجازات منشورة حالياً"
  override val noArchivedAchievementsMessage = "لا توجد إنجازات مؤرشفة أو مخفية"
  override val viewAllAction = "عرض الكل"

  override fun contentErrorMessage(code: com.example.model.ContentErrorCode): String =
    when (code) {
      com.example.model.ContentErrorCode.PERMISSION_DENIED -> "صلاحية إدارة القصص والإنجازات مخصصة للمدير فقط"
      com.example.model.ContentErrorCode.NOT_FOUND -> "المحتوى المطلوب غير موجود"
      com.example.model.ContentErrorCode.CENTER_MISMATCH -> "لا يمكن تعديل محتوى يتبع لأكاديمية أخرى"
      com.example.model.ContentErrorCode.EMPTY_TITLE -> "يرجى إدخال العنوان قبل الحفظ"
      com.example.model.ContentErrorCode.EMPTY_BODY -> "يرجى إدخال التفاصيل قبل الحفظ"
      com.example.model.ContentErrorCode.INVALID_DATE_FORMAT -> "صيغة التاريخ غير صحيحة"
      com.example.model.ContentErrorCode.INVALID_DATE_RANGE -> "تاريخ الانتهاء يجب أن يكون مساوياً أو بعد تاريخ النشر"
      com.example.model.ContentErrorCode.STUDENT_NOT_FOUND -> "الطالب المحدد غير موجود في هذه الأكاديمية"
    }

  override val reportPeriodMonthly = "شهري"
  override val reportPeriodDateRange = "فترة محددة"
  override val reportPeriodYearly = "سنوي"
  override val reportPeriodAllTime = "كل الفترات"
  override val specializationLabel = "التخصص"
  override val coachJoinDateLabel = "تاريخ الانضمام"
  override val statusLabel = "الحالة"
  override val archivedLabel = "مؤرشف"
  override val coachBioLabel = "نبذة تعريفية"
  override val coachQualificationsLabel = "المؤهلات العلمية"
  override val coachCertificationsLabel = "الشهادات المعتمدة"
  override val coachCompletedCoursesLabel = "الدورات التدريبية"
  override val coachExperienceLabel = "الخبرة العملية"
  override val coachAchievementsLabel = "الإنجازات"
  override val coachSkillsLabel = "المهارات"
  override val noDocumentsAttachedYet = "لا توجد مستندات مرفقة حالياً"
  override val pdfReportCoachCv = "تقرير السيرة الذاتية للمدرب"
  override val pdfReportCoachFinance = "التقرير المالي للمدرب"
  override val pdfReportCoachStudents = "تقرير كشف طلاب المدرب"
  override val pdfReportCoachActivity = "تقرير نشاط المدرب"
  override val coachSectionPersonal = "المعلومات الشخصية"
  override val coachSectionCv = "السيرة الذاتية والمؤهلات"
  override val coachSectionCourses = "الكورسات والمجموعات"
  override val coachSectionStudents = "الطلاب"
  override val coachSectionFinance = "النظام المالي"
  override val coachSectionReports = "التقارير والطباعة"
  override val coachSectionHistory = "سجل المدرب"
  override val coachDocumentsTitle = "المستندات والشهادات المرفقة"
  override val monthlyFixedLabel = "راتب شهري ثابت"
  override val perSessionLabel = "لكل حصة منفذة"
  override val mixedAgreementLabel = "نظام مختلط"
  override val ongoingLabel = "مستمر"
  override val historicalRetiredLabel = "اتفاق تاريخي سابق"
  override val reportPeriodLabel = "الفترة"
  override val grossEarnedLabel = "إجمالي المستحق الأساسي"
  override val adjustmentsLabel = "التعديلات"
  override val netPayableLabel = "صافي المستحق"
  override val paidOutLabel = "إجمالي المصروف"
  override val unpaidRemainingLabel = "المتبقي غير المدفوع"
  override val cashIncentivesCountLabel = "عدد الحوافز المالية"
  override val honoraryGiftsCountLabel = "عدد التكريمات/الهدايا العينية"
  override val noAccrualsInPeriod = "لا توجد مستحقات مسجلة في هذه الفترة"
  override val noPayoutsInPeriod = "لا توجد دفعات مصروفة في هذه الفترة"
  override val nonCashValueTag = "قيمة تقديرية غير نقدية"
  override val financeSummaryHeader = "الملخص المالي للفترة"
  override val effectiveAgreementsHeader = "الاتفاقيات المالية المعتمدة للفترة"
  override val accrualsBreakdownHeader = "تفصيل المستحقات"
  override val payoutsHistoryHeader = "سجل الدفعات المصروفة"
  override val adjustmentsHistoryHeader = "التعديلات بعد الإغلاق"
  override val cashIncentivesHeader = "المكافآت والحوافز المالية"
  override val honoraryGiftsSeparatedHeader = "التكريمات والهدايا غير النقدية (منفصلة)"
  override val totalStudentsCountLabel = "إجمالي الطلاب"
  override val reportFilterSummaryHeader = "ملخص التصفية"
  override val linkedStudentsListHeader = "قائمة الطلاب المرتبطين بالمدرب"
  override val executedSessionsCountLabel = "الحصص المنفذة"
  override val attendanceSummaryHeader = "سجلات الحضور"
  override val coachEvaluationsTitle = "تقييمات الإدارة للمدرب"
  override val coachAdminNotesLabel = "ملاحظات إدارية داخلية"
  override val allowCoachViewFinanceLabel = "السماح للمدرب بمشاهدة بياناته وتقاريره المالية"
  override val saveCoachProfileAction = "حفظ ملف المدرب"
  override val coachProfileSavedNotice = "تم حفظ ملف المدرب بنجاح"
  override val addDocumentAction = "إرفاق مستند / شهادة"
  override val documentTitleLabel = "عنوان المستند *"
  override val documentTypeLabel = "نوع المستند"
  override val docTypeCertificate = "شهادة"
  override val docTypeIdCard = "بطاقة هوية"
  override val docTypeContract = "عقد"
  override val docTypeCvFile = "ملف سيرة ذاتية"
  override val docTypeOther = "مستند آخر"
  override val issueDateOptionalLabel = "تاريخ الإصدار (اختياري)"
  override val pickFileOrPhotoAction = "اختيار ملف أو صورة من الجهاز"
  override val selectedFileLabel = "الملف المختار"
  override val openDocumentAction = "فتح"
  override val deleteDocumentAction = "حذف"
  override val addEvaluationAction = "إضافة تقييم جديد"
  override val evaluationRatingLabel = "التقييم (من 1 إلى 5)"
  override val evaluationSummaryLabel = "ملخص التقييم *"
  override val evaluationStrengthsLabel = "نقاط القوة"
  override val evaluationImprovementsLabel = "مجالات التطوير"
  override val noEvaluationsYet = "لا توجد تقييمات مسجلة لهذا المدرب"
  override val coachAuditLogsTitle = "سجل التعديلات الإدارية"
  override val noAuditLogsYet = "لا توجد تعديلات مسجلة بعد"
  override val financeHiddenByManagerNotice = "عرض التفاصيل المالية مخفي حالياً بقرار من إدارة الأكاديمية"
  override val coachProfileReadOnlyNotice = "وضع العرض فقط — التعديل يتم حصراً عبر إدارة الأكاديمية"
  override val generatePdfAction = "إنشاء PDF"
  override val printPdfAction = "طباعة"
  override val savePdfAction = "حفظ"
  override val sharePdfAction = "مشاركة"
  override val openPdfAction = "فتح"
  override val pdfGeneratedSuccessNotice = "تم إنشاء ملف التقرير بنجاح"
  override val filterPeriodStartLabel = "من تاريخ (YYYY-MM-DD)"
  override val filterPeriodEndLabel = "إلى تاريخ (YYYY-MM-DD)"
  override val filterYearLabel = "السنة (YYYY)"
  override val visibleToStudentLabel = "إظهار الملاحظة للطالب في حسابه"
  override val hiddenFromStudentBadge = "داخلية فقط"
  override val visibleToStudentBadge = "ظاهرة للطالب"
  override val requestProfileEditAction = "طلب تعديل بياناتي"
  override val editRequestSubmittedNotice = "تم إرسال طلب تعديل البيانات للمدير للمراجعة"
  override val studentEditRequestsTitle = "طلبات تعديل بيانات الطلاب"
  override val pendingEditRequestsBadge = "طلبات تعديل معلقة"
  override val requestedValuesLabel = "البيانات المطلوب تحديثها"
  override val reviewNoteOptionalLabel = "ملاحظة المراجعة (اختياري)"
  override val approveEditRequestAction = "اعتماد وتحديث البيانات"
  override val rejectEditRequestAction = "رفض الطلب"
  override val noEditRequestsYet = "لا توجد طلبات تعديل بيانات حالياً"
  override val studentReadOnlyNotice = "بياناتك الأكاديمية والمالية للعرض فقط — يمكنك إرسال طلب تعديل لبيانات التواصل"
  override val attendanceAndLogsSection = "سجلات الحضور والغياب والتأخير"
  override val financialDuesAndReceiptsSection = "المستحقات والدفعات والإيصالات"
  override val notesVisibleToMeSection = "ملاحظات الإدارة والمدربين المسموح بعرضها"
  override val studentEditNotesReasonLabel = "سبب طلب التعديل أو تفاصيل إضافية"
  override val splashSkipAction = "تخطي"
  override val splashInitializingLabel = "جارٍ تهيئة النظام والهوية..."
  override val splashVideoContentDescription = "فيديو إقلاع نادي يافوز 27 للكيك بوكسينغ"
  override val splashSkipContentDescription = "تخطي شاشة الإقلاع"
  override val cvExportOptionsTitle = "خيارات تصدير السيرة الذاتية"
  override val cvOptIncludePhoto = "تضمين الصورة الشخصية"
  override val cvOptHidePrivateData = "إخفاء البيانات الخاصة"
  override val cvOptIncludeAttendance = "تضمين الحضور والالتزام"
  override val cvOptIncludeFinancials = "تضمين السجل المالي والاشتراك"
  override val cvOptReadOnlyFinancialLocked = "ممنوع في وضع القراءة فقط"
  override val cvBadgeAthleticStudent = "السيرة الرياضية للطالب"
  override val cvBadgeAthleticCoach = "السيرة الرياضية للمدرب"
  override val cvSummaryKpiTitle = "ملخص الأداء"
  override val cvPrivateHiddenValue = "محجوب للخصوصية"
  override val dailySummaryTitle = "ملخص اليوم المختار"
  override val pickSummaryDateTitle = "اختر تاريخ الملخص"
  override val searchShowSummaryAction = "بحث / عرض الملخص"
  override val previousDayAction = "اليوم السابق"
  override val nextDayAction = "اليوم التالي"
  override val dailySummaryNoDataTitle = "لا توجد بيانات مسجلة لهذا التاريخ"
  override val dailySummaryNoDataSubtitle = "لم تُسجّل حركات حضور أو حصص أو عمليات لهذا اليوم في هذا المركز."
  override val dailySummaryGateCheckInsLabel = "دخول البوابة"
  override val dailySummarySessionsLabel = "الحصص والتدريبات"
  override val dailySummaryFinanceRestrictedNotice = "البيانات المالية محجوبة في وضع القراءة فقط أو لعدم توفر الصلاحية"
  override val dailySummaryUpdatesSection = "التجديدات والطلبات والملاحظات المصرح بها"
  override val dailySummaryFinanceSection = "الملخص المالي لليوم"
  override val dailySummaryTapDateHint = "اضغط لاختيار تاريخ"
  override val revealUsernameAction = "إظهار اسم المستخدم"
  override val hideUsernameAction = "إخفاء اسم المستخدم"
  override val copyUsernameAction = "نسخ اسم المستخدم"
  override val usernameCopiedNotice = "تم نسخ اسم المستخدم فقط بأمان"
  override val credentialsPasswordProtectedNotice = "كلمة المرور محمية ولا تُعرض أو تُنسخ أو تُصدّر أبداً."
  override val managerOnlyCredentialsLabel = "اسم المستخدم (خاص بالإدارة)"
  override val coachPickerSearchLabel = "اختيار أو البحث عن مدرب"
  override val coachPickerAllCoachesOption = "جميع المدربين"
  override val boundCoachFilterNotice = "مرتبط حالياً بملف المدرب المحدد"
  override val clearCoachFilterAction = "عرض الكل"
  override val agreementSettingsSectionTitle = "إعدادات الاتفاقية والفترة"
  override val agreementNotesSectionTitle = "ملاحظات اختيارية"
  override val agreementLockedByAccrualNotice = "هذه الاتفاقية مرتبطة باستحقاقات مغلقة أو معتمدة؛ لا يمكن تعديلها تاريخياً — أضف اتفاقية جديدة بدل التعديل."
  override val coachFinanceCoachSectionTitle = "المدرب المختار والملخص المالي"
  override val coachFinanceAgreementsSectionTitle = "اتفاقيات الأتعاب"
  override val coachFinanceAccrualsSectionTitle = "الاستحقاقات والدفعات"
  override val coachFinanceRewardsSectionTitle = "المكافآت والهدايا"
  override val tapItemForDetailsHint = "اضغط لعرض التفاصيل الكاملة"
  override val selectReportTypeLabel = "نوع التقرير"
  override val cameraPermissionDeniedNoVerifyNotice = "إذن الكاميرا مرفوض أو غير متاح؛ لن يُسجّل أي حضور غير موثّق حتى مسح رمز صالح."

  override fun profileErrorMessage(code: com.example.model.ProfileErrorCode): String =
    when (code) {
      com.example.model.ProfileErrorCode.PERMISSION_DENIED -> "ليست لديك صلاحية لتنفيذ هذا الإجراء"
      com.example.model.ProfileErrorCode.CROSS_CENTER_DENIED -> "لا يمكن الوصول لبيانات مركز آخر"
      com.example.model.ProfileErrorCode.COACH_NOT_FOUND -> "المدرب غير موجود"
      com.example.model.ProfileErrorCode.STUDENT_NOT_FOUND -> "الطالب غير موجود"
      com.example.model.ProfileErrorCode.DOCUMENT_NOT_FOUND -> "المستند غير موجود"
      com.example.model.ProfileErrorCode.REQUEST_NOT_FOUND -> "الطلب غير موجود"
      com.example.model.ProfileErrorCode.EMPTY_INPUT -> "يرجى تعبئة الحقول المطلوبة"
      com.example.model.ProfileErrorCode.INVALID_RATING -> "التقييم يجب أن يكون بين 1 و 5"
      com.example.model.ProfileErrorCode.INVALID_PHONE -> "رقم الهاتف المدخل غير صالح"
      com.example.model.ProfileErrorCode.INVALID_REQUEST_STATE -> "تمت مراجعة هذا الطلب مسبقاً"
      com.example.model.ProfileErrorCode.REASON_REQUIRED -> "يرجى توضيح السبب"
      com.example.model.ProfileErrorCode.INVALID_DOCUMENT_PATH -> "مسار المستند غير صالح أو خارج مجلد المركز"
    }
}

private object TurkishStrings : AppStrings {
  override val languageCode = "TR"
  override val switchLanguageLabel = "العربية"
  override val setupWelcomeBadge = "İlk Akademi Kurulumu"
  override val setupTitle = "Spor Akademisi Yönetim Sistemine Hoş Geldiniz"
  override val setupSubtitle =
    "Kickboks ve Boks akademinizin kimliğini belirleyin, ardından rolünüzle devam edin."
  override val academyNameArLabel = "Akademi Adı (Arapça)"
  override val academyNameTrLabel = "Akademi Adı (Türkçe)"
  override val taglineLabel = "Akademi Sloganı"
  override val cityLabel = "Şehir / Şube"
  override val phoneLabel = "İletişim Numarası"
  override val currencyLabel = "Para Birimi"
  override val chooseLogoLabel = "Akademi Logosu"
  override val pickFromGallery = "Cihazdan Görsel Seç"
  override val logoPresetCrest = "Eldiven Arması"
  override val logoPresetShield = "Elit Kalkan"
  override val logoPresetRing = "Zafer Ringi"
  override val logoPresetGlove = "Altın Eldiven"
  override val chooseEntryRole = "Giriş Görünümünü Seçin"
  override val enterAsManager = "Yönetici Olarak Gir"
  override val enterAsManagerDesc = "Kontrol paneli, öğrenciler, yoklama, finans ve raporlar"
  override val enterAsStudent = "Öğrenci Olarak Gir"
  override val enterAsStudentDesc = "Antrenman takibi ve başarılar için sade öğrenci arayüzü"
  override val continueWithSampleData = "Örnek Verilerle Hemen Başla"
  override val saveAndLaunch = "Kaydet ve Başlat"
  override val demoPhaseNotice = "Bu aşama yalnızca arayüz ve gezinme tasarımı içindir"
  override val managerRoleBadge = "Yönetici"
  override val coachRoleBadge = "Antrenör"
  override val studentRoleBadge = "Öğrenci"
  override val switchToStudent = "Öğrenci Görünümüne Geç"
  override val switchToManager = "Yönetici Görünümüne Dön"
  override val moreMenu = "Menü"
  override val searchHint = "İsim veya kurs ara..."
  override val closeLabel = "Kapat"
  override val cancelLabel = "İptal"
  override val saveLabel = "Kaydet"
  override val addLabel = "Ekle"
  override val allLabel = "Tümü"
  override val activeLabel = "Aktif"
  override val expiringSoonLabel = "Bitmek Üzere"
  override val expiredLabel = "Süresi Doldu"
  override val daysLeftSuffix = "gün kaldı"
  override val monthlySuffix = "aylık"
  override val studentsCountLabel = "öğrenci"
  override val coachLabel = "Antrenör"
  override val levelLabel = "Seviye"
  override val hallLabel = "Salon"
  override val spotsLabel = "Kontenjan"
  override val navDashboard = "Kontrol Paneli"
  override val navStudents = "Öğrenciler"
  override val navCourses = "Kurslar"
  override val navSchedule = "Program"
  override val navAttendance = "Yoklama"
  override val navFinance = "Finans"
  override val navMessages = "Mesajlar"
  override val navAchievements = "Başarılar"
  override val navStories = "Hikayeler"
  override val navReports = "Raporlar"
  override val navSettings = "Ayarlar"
  override val menuGroupOverview = "Genel Bakış"
  override val menuGroupAcademy = "Akademi Yönetimi"
  override val menuGroupCommunity = "Topluluk ve Analiz"
  override val menuGroupSystem = "Sistem"
  override val dashboardGreeting = "Akademide Bugünün Özeti"
  override val dashboardSubtitle =
    "Öğrenciler, günlük yoklama, üyelikler ve finansal akış tek ekranda"
  override val kpiTotalStudents = "Toplam Öğrenci"
  override val kpiPresentToday = "Bugün Katılan"
  override val kpiAbsentToday = "Devamsız"
  override val kpiLateToday = "Geç Kalan"
  override val kpiExpiringSoon = "Yakında Bitecek Üyelik"
  override val financeSummaryTitle = "Gelir ve Gider Özeti"
  override val totalIncomeLabel = "Toplam Gelir"
  override val totalExpensesLabel = "Giderler"
  override val netBalanceLabel = "Net Bakiye"
  override val expiringSubscriptionsTitle = "Yenileme Bekleyen Üyelikler"
  override val renewAction = "30 Gün Yenile"
  override val renewedBadge = "Yenilendi"
  override val todayClassesTitle = "Bugünün Dersleri"
  override val quickAttendanceAction = "Yoklama Al"
  override val studentsTitle = "Öğrenci Yönetimi"
  override val addStudentTitle = "Yeni Öğrenci Ekle"
  override val studentNameLabel = "Öğrenci Adı Soyadı"
  override val studentAgeLabel = "Yaş"
  override val studentCourseLabel = "Kayıtlı Kurs"
  override val attendanceRateLabel = "Katılım Oranı"
  override val subscriptionLabel = "Üyelik Durumu"
  override val noMatchingStudents = "Aramayla eşleşen öğrenci bulunamadı"
  override val stepWord = "Adım"
  override val ofWord = "/"
  override val step1Title = "Kişisel Bilgiler"
  override val step2Title = "İletişim ve Adres"
  override val step3Title = "Spor Bilgileri"
  override val step4Title = "Öğrenci Hesabı"
  override val step5Title = "Üyelik ve Ödeme"
  override val nextLabel = "İleri"
  override val previousLabel = "Geri"
  override val requiredFieldHint = "* Zorunlu alanlar"
  override val fullNameLabel = "Ad Soyad *"
  override val fatherNameLabel = "Baba Adı *"
  override val motherNameLabel = "Anne Adı *"
  override val birthDateLabel = "Doğum Tarihi (YYYY-AA-GG) *"
  override val pickDateLabel = "Tarih Seç"
  override val computedAgeLabel = "Otomatik Hesaplanan Yaş"
  override val yearsUnit = "yaş"
  override val genderLabel = "Cinsiyet *"
  override val genderMale = "Erkek"
  override val genderFemale = "Kadın"
  override val nationalIdLabel = "Kimlik Numarası *"
  override val nationalityLabel = "Uyruk *"
  override val studentPhotoLabel = "Öğrenci Fotoğrafı"
  override val pickStudentPhoto = "Cihazdan Fotoğraf Seç"
  override val removePhotoLabel = "Kaldır"
  override val primaryPhoneLabel = "Birincil Telefon *"
  override val secondaryPhoneLabel = "İkinci Telefon (İsteğe Bağlı)"
  override val emailOptionalLabel = "E-posta (İsteğe Bağlı)"
  override val countryLabel = "Ülke *"
  override val cityOnlyLabel = "Şehir *"
  override val districtLabel = "İlçe / Semt *"
  override val streetAddressLabel = "Sokak ve Açık Adres *"
  override val guardianSectionTitle = "Veli ve Acil Durum Bilgileri"
  override val guardianNameLabel = "Veli Adı Soyadı"
  override val guardianRelationLabel = "Yakınlık Derecesi"
  override val guardianPhoneLabel = "Veli Telefonu"
  override val relationFather = "Baba"
  override val relationMother = "Anne"
  override val relationSibling = "Kardeş"
  override val relationRelative = "Akraba"
  override val relationLegalGuardian = "Yasal Vasi"
  override val emergencyContactNameLabel = "Acil Durum Kişisi *"
  override val emergencyContactPhoneLabel = "Acil Durum Telefonu *"
  override val minorConsentTitle = "18 Yaş Altı Veli Onayı *"
  override val minorConsentSubtitle =
    "Velinin öğrencinin kaydına ve antrenmanlara katılımına onay verdiğini onaylıyorum"
  override val minorBadgeRequired = "18 yaş altı öğrenci: Veli bilgileri ve onayı zorunludur"
  override val selectCourseRequiredLabel = "Kurs Seçin *"
  override val selectGroupRequiredLabel = "Kursa Bağlı Grubu Seçin *"
  override val noGroupsForCourseWarning = "Bu kursa bağlı grup bulunamadı"
  override val athleticLevelRequiredLabel = "Spor Seviyesi *"
  override val selectCoachRequiredLabel = "Sorumlu Antrenör *"
  override val trainingStartDateLabel = "Antrenman Başlangıç Tarihi (YYYY-AA-GG) *"
  override val todayShortcutLabel = "Bugün"
  override val priorExperienceLabel = "Önceki Spor Deneyimi (İsteğe Bağlı)"
  override val athleticGoalsLabel = "Hedefler ve Notlar (İsteğe Bağlı)"
  override val internalStudentIdLabel = "Sabit İç Kimlik (studentId)"
  override val usernameNationalIdLabel = "Kullanıcı Adı (Kimlik No)"
  override val temporaryPasswordLabel = "Güvenli Geçici Şifre"
  override val regeneratePasswordLabel = "Yeni Şifre Üret"
  override val copyCredentialsLabel = "Kopyala"
  override val copiedNoticeLabel = "Kopyalandı"
  override val mustChangePasswordLabel = "İlk girişte şifre değiştirmeyi zorunlu kıl"
  override val coachMustChangePasswordLabel = "Antrenörü ilk girişte şifre değiştirmeye zorla"
  override val passwordHashNotice =
    "Şifre yalnızca PBKDF2 özeti olarak saklanır; düz metin tutulmaz."
  override val nationalIdAvailableLabel = "Kimlik numarası kayıt için uygun"
  override val nationalIdDuplicateError = "Bu kimlik numarası aynı akademide zaten kayıtlı"
  override val subscriptionDurationLabel = "Üyelik Süresi *"
  override val duration1Month = "1 Ay"
  override val duration3Months = "3 Ay"
  override val duration6Months = "6 Ay"
  override val duration12Months = "12 Ay"
  override val subscriptionStartDateLabel = "Üyelik Başlangıç Tarihi *"
  override val subscriptionEndDateLabel = "Hesaplanan Bitiş Tarihi"
  override val subscriptionPriceLabel = "Üyelik Tutarı *"
  override val paidAmountLabel = "Ödenen Tutar *"
  override val remainingAmountLabel = "Kalan Bakiye (Otomatik)"
  override val paymentMethodLabel = "Ödeme Yöntemi *"
  override val paymentCash = "Nakit"
  override val paymentBankTransfer = "Havale / EFT"
  override val paymentCard = "Kart"
  override val subscriptionNotesLabel = "Üyelik Notları (İsteğe Bağlı)"
  override val unpaidIncomeNotice =
    "Ödenen tutar 0 ise finansal gelir yazılmaz; kalan tutar bakiye olarak kaydedilir."
  override val partialIncomeNotice =
    "Yalnızca fiilen ödenen tutar bağımsız finansal işlem olarak kaydedilir."
  override val registrationSuccessTitle = "Öğrenci ve Hesabı Başarıyla Oluşturuldu"
  override val saveRegistrationLabel = "Kaydet ve Öğrenciyi Oluştur"
  override val savingLabel = "Kaydediliyor..."
  override val editProfileLabel = "Bilgileri Düzenle"
  override val studentProfileTitle = "Kapsamlı Öğrenci Profili"
  override val accountStatusSection = "Hesap ve Giriş Bilgileri"
  override val subscriptionAndPaymentsSection = "Üyelik ve Ödemeler"
  override val paidLabel = "Ödenen"
  override val remainingLabel = "Kalan"
  override val validationCheckError =
    "Devam etmeden önce lütfen zorunlu alanları doldurun ve hataları düzeltin"
  override val coursesTitle = "Kurslar ve Antrenman Programları"
  override val addCourseTitle = "Kurs Ekle"
  override val disciplineKickboxing = "Kickboks"
  override val disciplineBoxing = "Boks"
  override val disciplineKids = "Gençler"
  override val disciplineConditioning = "Kondisyon"
  override val enrolledOfCapacity = "kayıtlı /"
  override val scheduleTitle = "Haftalık Ders Programı"
  override val weekdaysShort = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
  override val noSessionsForDay = "Bu gün için planlanmış ders bulunmuyor"
  override val attendanceTitle = "Günlük Yoklama"
  override val attendanceSubtitle =
    "Duruma dokunarak panel istatistiklerini anında güncelleyin"
  override val statusPresent = "Katıldı"
  override val statusLate = "Geç"
  override val statusAbsent = "Yok"
  override val markAllPresent = "Tümünü Var İşaretle"
  override val financeTitle = "Finans Yönetimi"
  override val incomeLabel = "Gelir"
  override val expenseLabel = "Gider"
  override val addTransactionTitle = "İşlem Kaydet"
  override val transactionTitleLabel = "Açıklama"
  override val transactionAmountLabel = "Tutar"
  override val recentTransactionsTitle = "Son Finansal Hareketler"
  override val monthlyCashflowTitle = "Aylık Gelir & Gider Karşılaştırması"
  override val messagesTitle = "Mesajlar ve Duyurular"
  override val composeMessageTitle = "Yeni Mesaj"
  override val messageRecipientLabel = "Alıcı / Grup"
  override val messageBodyLabel = "Mesaj İçeriği"
  override val sendLabel = "Gönder"
  override val announcementBadge = "Duyuru"
  override val achievementsTitle = "Akademi ve Sporcu Başarıları"
  override val storiesTitle = "Akademi Hikayeleri"
  override val readStoryLabel = "Hikayeyi Gör"
  override val reportsTitle = "Raporlar ve Analizler"
  override val attendanceTrendTitle = "Haftalık Katılım Trendi (%)"
  override val courseDistributionTitle = "Kurslara Göre Öğrenci Dağılımı"
  override val retentionRateTitle = "Üyelik Devam Oranı"
  override val avgAttendanceTitle = "Ortalama Katılım"
  override val settingsTitle = "Ayarlar ve Marka Kimliği"
  override val academyBrandingSection = "Akademi Bilgileri ve Logo"
  override val languageAndDirectionSection = "Dil ve Arayüz Yönü"
  override val appearanceSection = "Görünüm"
  override val themeBlackGold = "Siyah & Altın"
  override val themeSystem = "Sistem"
  override val themeLight = "Açık (Klasik)"
  override val themeDark = "Koyu (Klasik)"
  override val openSetupWizard = "İlk Kurulum Ekranını Aç"
  override val resetDemoData = "Örnek Verileri Sıfırla"
  override val demoDataResetNotice = "Örnek veriler başarıyla sıfırlandı"
  override val studentTabHome = "Ana Sayfa"
  override val studentTabSchedule = "Program"
  override val studentTabAchievements = "Başarılarım"
  override val studentTabProfile = "Profilim"
  override val studentGreeting = "Hoş geldin,"
  override val membershipCardTitle = "Aktif Üyelik Kartı"
  override val membershipActivePill = "Aktif Üyelik"
  override val nextTrainingTitle = "Bugünkü Sıradaki Dersin"
  override val academyStoriesSection = "Akademi Hikayeleri"
  override val myAttendanceSummary = "Bu Ayki Katılım Oranın"
  override val myCoursesTitle = "Kayıtlı Olduğum Kurslar"
  override val myWeeklyScheduleTitle = "Haftalık Antrenmanım"
  override val myEarnedBadgesTitle = "Rozetlerim ve Seviyem"
  override val academyAchievementsTitle = "Akademimizden Başarılar"
  override val coachMessagesTitle = "Antrenör ve Yönetim Mesajları"
  override val accountSettingsTitle = "Öğrenci Tercihleri ve Dil"
  override val nationalIdExact11Error =
    "Kimlik numarası tam olarak 11 rakamdan oluşmalıdır (yalnızca 0-9)"
  override val phoneLengthError =
    "Telefon numarası 10 veya 11 rakamdan oluşmalıdır (yalnızca 0-9)"
  override val secondaryPhoneLengthError =
    "İkinci telefon numarası 10 veya 11 rakam olmalı veya boş bırakılmalıdır"
  override val guardianPhoneLengthError = "Veli telefonu 10 veya 11 rakamdan oluşmalıdır"
  override val emergencyPhoneLengthError = "Acil durum telefonu 10 veya 11 rakamdan oluşmalıdır"
  override val academyPhoneLengthError =
    "Akademi iletişim numarası 10 veya 11 rakam olmalıdır (yalnızca 0-9)"
  override val managerAccountSectionTitle = "Akademi Yönetici Hesabı Kurulumu"
  override val managerUsernameLabel = "Yönetici Kullanıcı Adı *"
  override val managerPasswordLabel = "Yönetici Şifresi (en az 8 karakter) *"
  override val confirmPasswordLabel = "Şifre Tekrarı *"
  override val managerSetupNotice =
    "Yönetici paneline giriş yapmak için bu bilgileri kullanacaksınız."
  override val loginTitle = "Akademiye Giriş Yap"
  override val loginSubtitle =
    "Yönetici paneline veya öğrenci portalına erişmek için bilgilerinizi girin"
  override val loginTabManager = "Yönetici Girişi"
  override val loginTabStudent = "Öğrenci Girişi"
  override val usernameLabel = "Kullanıcı Adı"
  override val loginIdentifierLabel = "Kimlik No veya Kullanıcı Adı"
  override val loginIdentifierPlaceholder = "Kimlik No veya Kullanıcı Adı"
  override val passwordLabel = "Şifre"
  override val loginButtonLabel = "Giriş Yap"
  override val studentNationalIdLoginHint = "Kimlik Numarası (11 Rakam)"
  override val invalidCredentialsError = "Giriş bilgileri hatalı"
  override val managerSetupNeededBanner =
    "Yönetici şifresi henüz ayarlanmadı. Devam etmek için kullanıcı adı ve şifre belirleyin."
  override val saveManagerCredentialsLabel = "Yönetici Bilgilerini Kaydet ve Devam Et"
  override val forceChangePasswordTitle = "Zorunlu Şifre Değişikliği"
  override val forceChangePasswordSubtitle =
    "Hesap güvenliğiniz için öğrenci portalına girmeden önce geçici şifrenizi değiştirmelisiniz."
  override val newPasswordLabel = "Yeni Şifre (en az 8 karakter) *"
  override val confirmNewPasswordLabel = "Yeni Şifre Tekrarı *"
  override val passwordRequirementsHint =
    "• En az 8 karakter • Boşluk içermez • Geçici şifreden farklı"
  override val updatePasswordAndEnterLabel = "Şifreyi Güncelle ve Giriş Yap"
  override val passwordFormatError = "Şifre en az 8 karakter olmalı ve boşluk içermemelidir"
  override val passwordMismatchError = "Şifreler eşleşmiyor"
  override val samePasswordError = "Yeni şifre geçici şifreden farklı olmalıdır"
  override val usernameRequiredError = "Kullanıcı adı en az 3 karakter olmalı ve boşluk içermemelidir"
  override val logoutLabel = "Çıkış Yap"
  override val logoutConfirmTitle = "Çıkış Onayı"
  override val logoutConfirmMessage = "Hesabınızdan çıkış yapmak istediğinizden emin misiniz?"
  override val profileSavedNotice = "Akademi bilgileri başarıyla kaydedildi"
  override val noEarnedAchievementsYet = "Henüz kayıtlı bir başarınız veya rozetiniz bulunmuyor"
  override val noMessagesYet = "Size yöneltilmiş bir mesaj veya duyuru bulunmuyor"
  override val noEnrolledCoursesYet = "Bu hesap için kayıtlı kurs bulunmuyor"
  override val profileHeaderTitle = "Öğrenci Profili"
  override val editActionShort = "Düzenle"
  override val activeMemberBadge = "Aktif Üye"
  override val athleticSummaryTitle = "Spor Özeti"
  override val groupLabel = "Grup"
  override val startDateShortLabel = "Başlangıç Tarihi"
  override val subscriptionDetailsButton = "Üyelik ve Ödeme Detayları"
  override val hideDetailsButton = "Detayları Gizle"
  override val additionalActionsTitle = "Ek İşlemler"
  override val accountAndSecurityItem = "Hesap ve Güvenlik Bilgileri"
  override val guardianAndEmergencyItem = "Veli ve Acil Durum"
  override val experienceAndGoalsItem = "Deneyim ve Spor Hedefleri"
  override val daysRemainingLabel = "Kalan Gün"
  override val studentEditSavedNotice = "Öğrenci bilgileri veritabanına başarıyla kaydedildi"
  override val historicalRecordsProtectedHint =
    "Sabit kimlik (studentId) ile geçmiş yoklama ve ödeme kayıtları değiştirilmez."
  override val editMemberTitle = "Üye Bilgilerini Düzenle"
  override val sectionContactAddressSubtitle = "Telefon, ülke, şehir, ilçe"
  override val sectionGuardianEmergencyTitle = "Veli ve Acil Durum"
  override val sectionGuardianEmergencySubtitle = "Veli adı, yakınlık derecesi, telefon"
  override val sectionAccountSecurityLegalTitle = "Hesap, Güvenlik ve Yasal Onaylar"
  override val optionalNewPasswordLabel = "Şifre Değiştir (İsteğe Bağlı)"
  override val newPasswordHint = "Yeni şifreyi girin"
  override val termsAcceptanceTitle = "Şartlar ve Koşullar Onayı"
  override val termsAcceptanceLabel = "Şartları ve koşulları kabul ediyorum"
  override val termsRequiredError = "Kaydetmeden önce şartlar ve koşullar onaylanmalıdır"
  override val saveAllChangesLabel = "Tüm Değişiklikleri Kaydet"
  override val loadMoreLabel = "Daha Fazla Göster"
  override val emptyStudentsTitle = "Henüz kayıtlı öğrenci yok"
  override val emptyStudentsSubtitle = "Aşağıdaki ekle düğmesiyle ilk öğrenciyi kaydedin"
  override val resetFiltersLabel = "Aramayı ve Filtreleri Sıfırla"
  override val expandedSectionSearchHint = "İsim, telefon, öğrenci no veya kurs ara..."
  override val coachReadOnlyNotice =
    "Antrenör görünümü: Yoklama ve öğrenci takibi etkin, finans ve ayarlar salt okunurdur"
  override val studentIdPrefixLabel = "Öğrenci No"
  override val callPhoneAction = "Ara"
  override val frozenLabel = "Donduruldu"
  override val suspendedLabel = "Askıya Alındı"
  override val enrollAdditionalCourseLabel = "Ek Kursa Kaydet"
  override val noAvailableCoursesToEnroll = "Öğrenci mevcut tüm kurslara zaten kayıtlı"
  override val subscriptionsSummaryTitle = "Kurs Üyelikleri ve Ödemeler"
  override val manageSubscriptionAction = "Üyelik ve Ödeme Yönetimi"
  override val noSubscriptionsYet = "Bu öğrenci için kayıtlı üyelik bulunmuyor"
  override val subscriptionDetailTitle = "Üyelik ve Tahsilat Detayları"
  override val totalBilledLabel = "Toplam Ücret"
  override val collectionProgressLabel = "Tahsilat Oranı"
  override val subscriptionPeriodLabel = "Üyelik Dönemi"
  override val collectPaymentAction = "Ödeme Tahsil Et"
  override val renewSubscriptionAction = "Üyeliği Yenile"
  override val freezeAction = "Dondur"
  override val reactivateAction = "Yeniden Aktifleştir"
  override val suspendAction = "Askıya Al"
  override val renewalHistoryTitle = "Yenileme Geçmişi"
  override val paymentLedgerTitle = "Ödeme ve İşlem Defteri"
  override val auditLogTitle = "Denetim ve Değişiklik Kaydı"
  override val noRenewalsYet = "Henüz kayıtlı yenileme işlemi yok"
  override val noPaymentsYet = "Bu üyelik için henüz finansal hareket yok"
  override val renewalTypeLabel = "Yenileme Türü *"
  override val renewalTypePaid = "Peşin Ödendi"
  override val renewalTypeOnAccount = "Açık Hesap (Vadeli)"
  override val renewalTypeFree = "Ücretsiz"
  override val customRenewalAmountLabel = "Özel Yenileme Tutarı *"
  override val renewalDurationLabel = "Yenileme Süresi (Ay)"
  override val reasonRequiredLabel = "Neden / Açıklama (Zorunlu) *"
  override val reasonOrNotesLabel = "Notlar / Neden"
  override val freeRenewalNotice =
    "Ücretsiz yenileme 0 tutar ile kaydedilir ve gerçek gelire eklenmez."
  override val onAccountRenewalNotice =
    "Açık hesap yenileme kalan borca eklenir; fiilen tahsil edilene kadar gelire yazılmaz."
  override val collectPaymentTitle = "Üyelik Ödemesi Tahsil Et"
  override val collectAmountLabel = "Tahsil Edilen Tutar *"
  override val receiptDateLabel = "Fiili Tahsilat Tarihi (YYYY-AA-GG) *"
  override val linkReceivableOptionalLabel = "Açık Hesap Kaydıyla İlişkilendir (İsteğe Bağlı)"
  override val noneLabel = "Belirli bir kayda bağlama"
  override val freezeTitle = "Üyeliği Geçici Dondur"
  override val freezeStartLabel = "Dondurma Başlangıç Tarihi *"
  override val freezeEndLabel = "Dondurma Bitiş Tarihi *"
  override val freezeExtensionNotice =
    "Yeniden aktifleştirildiğinde üyelik bitiş tarihi geçen dondurma günleri kadar uzatılır; geçmiş yoklamalar korunur."
  override val suspendTitle = "Üyeliği İdari Askıya Al"
  override val suspendNoExtensionNotice =
    "İdari askıya alma süreyi otomatik uzatmaz ve geçmiş yoklama kayıtlarını değiştirmez."
  override val editTransactionTitle = "Finansal İşlemi Düzenle"
  override val voidTransactionTitle = "Finansal İşlemi İptal Et (Void)"
  override val voidWarningText =
    "İşlem veritabanından silinmez; iptal olarak işaretlenir ve üyelik bakiyesi ile gerçek gelir yeniden hesaplanır."
  override val confirmVoidAction = "İptali Onayla"
  override val statusReceivedLabel = "Tahsil Edildi"
  override val statusOnAccountLabel = "Açık Hesap"
  override val statusVoidedLabel = "İptal Edildi"
  override val actualIncomeLabel = "Fiili Tahsil Edilen Gelir"
  override val actualExpensesLabel = "Fiili Giderler"
  override val outstandingReceivablesLabel = "Tahsil Edilecek Alacaklar"
  override val receivablesExcludedNotice =
    "Fiili gelir yalnızca tahsil edilen ödemelerden hesaplanır; açık hesap ve iptal işlemler hariçtir."
  override val voidedReasonPrefix = "İptal Nedeni"
  override val auditEditLabel = "Düzenleme"
  override val auditVoidLabel = "İptal"
  override val subscriptionOperationSaved = "İşlem tamamlandı ve bakiyeler güncellendi"
  override val errorInvalidAmount = "Lütfen sıfırdan büyük geçerli bir tutar girin"
  override val errorExceedsRemaining = "Girilen tutar üyeliğin kalan bakiyesini aşıyor"
  override val errorReasonRequired = "Bu işlem için neden girilmesi zorunludur"
  override val errorInvalidDateRange = "Tarih veya tarih aralığı geçersiz"
  override val errorAlreadyVoided = "Bu işlem zaten iptal edilmiş"
  override val errorCannotEditVoided = "İptal edilmiş işlem düzenlenemez"
  override val errorDuplicateCourse = "Öğrenci bu kursa zaten kayıtlı"
  override val errorGroupNotInCourse = "Seçilen grup bu kursa ait değil"
  override val errorInvalidBalance = "İşlem negatif bakiye veya fazla tahsilata yol açıyor"
  override val errorInvalidTransition = "Mevcut üyelik durumunda bu işlem yapılamaz"
  override val errorGenericOperation = "İşlem tamamlanamadı, lütfen bilgileri kontrol edin"
  override val renewalTypePartial = "Kısmi Ödeme"
  override val partialRenewalNotice =
    "Şimdi ödenen tutar fiili gelir olarak kaydedilir; kalan tutar geçmiş kayıtları bozmadan açık hesap borcuna eklenir."
  override val totalSubscriptionAmountLabel = "Toplam Üyelik Tutarı *"
  override val paidNowAmountLabel = "Şimdi Ödenen Tutar *"
  override val remainingOnAccountLabel = "Hesapta Kalan"
  override val overpaymentWarningText =
    "Ödenen tutar toplam tutarı aşıyor! Kayıt için açık yönetici onayı gereklidir."
  override val overpaymentConfirmLabel = "Fazla ödemeyi kaydetmek için açık yönetici onayı"
  override val referenceTypeLabel = "Kalem Referansı *"
  override val referenceCourseOption = "Kursa Bağlı"
  override val referenceGeneralOption = "Kurssuz / Genel"
  override val selectCourseLabel = "Kurs *"
  override val selectCoursePlaceholder = "Öğrencinin kayıtlı olduğu kursu seçin"
  override val noEnrolledCoursesWarning = "Öğrencinin bu merkezde kayıtlı kursu yok"
  override val errorCourseRequired = "Kaydetmeden önce lütfen bir kurs seçin"
  override val itemDescriptionLabel = "Kalem Açıklaması *"
  override val itemDescriptionPlaceholder = "Örn: Kulüp tişörtü, eldiven, ekipman..."
  override val errorItemDescriptionRequired = "Lütfen kalem açıklaması veya neden girin"
  override val recordLegacyOrGeneralDebtAction = "Eski Borç / Genel Kalem Kaydet"
  override val recordLegacyOrGeneralDebtTitle = "Eski Borç veya Genel Kalem Kaydı"
  override val addLegacyDebtOptionalToggle = "Eski / Geçmiş Borç Ekle (İsteğe Bağlı)"
  override val legacyDebtAmountLabel = "Eski Borç Tutarı"
  override val legacyDebtDateLabel = "Borç Tarihi *"
  override val legacyDebtReasonLabel = "Borç Nedeni / Not *"
  override val legacyDebtBadgeLabel = "Eski Borç"
  override val generalStoreBadgeLabel = "Genel / Mağaza"
  override val standaloneDebtsSectionTitle = "Genel Alacaklar ve Eski Borçlar"
  override val collectDebtAction = "Tahsil Et"
  override val summaryOldDebtLabel = "Eski Borç"
  override val summaryNewRemainingLabel = "Yeni Kalan"
  override val summaryTotalReceivablesLabel = "Toplam Alacak"
  override val courseVsGeneralReportTitle = "Kurs ve Mağaza / Genel Rapor Ayrımı"
  override val courseIncomeReportLabel = "Kurs Tahsil Edilen Geliri"
  override val generalIncomeReportLabel = "Mağaza / Genel Gelir"
  override val courseReceivablesReportLabel = "Kurs Alacakları"
  override val generalReceivablesReportLabel = "Mağaza / Genel ve Eski Borçlar"
  override val markAsLegacyDebtLabel = "Eski / geçmiş borç olarak kaydet"
  override val errorOverpaymentRequiresConfirmation =
    "Ödenen tutar toplamı aşıyor; lütfen açık yönetici onayını işaretleyin veya tutarı düzeltin."

  override fun formatDateRange(startIso: String, endIso: String): String = "$startIso - $endIso"

  override val studentTabAttendance = "Giriş-Çıkış"
  override val studentAttendanceTitle = "Giriş ve Çıkış"
  override val studentAttendanceSubtitle = "Akademinin yetkili QR kodunu tarayarak giriş ve çıkış yapın"
  override val checkInAction = "Giriş Yap"
  override val checkOutAction = "Çıkış Yap"
  override val openAttendanceBadge = "İçeride (Açık Kayıt)"
  override val completedAttendanceBadge = "Tamamlandı"
  override val lateStatusBadge = "Derse Geç Kaldı"
  override val absentStatusBadge = "Onaylı Devamsızlık"
  override val checkInTimeLabel = "Giriş Saati"
  override val checkOutTimeLabel = "Çıkış Saati"
  override val noOpenSessionHint = "Şu anda açık giriş kaydı yok"
  override val attendanceHistoryTitle = "Giriş ve Çıkış Geçmişi"
  override val noGeneralAttendanceYet = "Henüz kayıtlı giriş-çıkış bulunmuyor"
  override val checkInSuccessMsg = "Giriş başarıyla kaydedildi"
  override val checkOutSuccessMsg = "Çıkış başarıyla kaydedildi"
  override val scanQrCheckInTitle = "Giriş İçin QR Kodu Tara"
  override val scanQrCheckOutTitle = "Çıkış İçin QR Kodu Tara"
  override val scanQrInstruction = "Kamerayı akademi QR koduna yöneltin veya kodu aşağıya manuel girin"
  override val cameraPermissionRequired = "Otomatik QR tarama için kamera izni gereklidir"
  override val grantCameraPermissionAction = "Kamera İzni Ver"
  override val cameraPermissionDeniedHint = "Kamera izni reddedildi; aşağıdaki manuel kod girişini kullanabilirsiniz."
  override val manualQrFallbackLabel = "Manuel Kod Girişi (Alternatif)"
  override val manualQrPlaceholder = "QR kod metnini buraya yapıştırın..."
  override val submitManualQrAction = "Kodu Doğrula"
  override val cameraScannerUnavailableHint = "Kamera hazırlanıyor veya kullanılamıyor; manuel giriş her zaman açıktır."
  override val academyQrSectionTitle = "Sabit Giriş-Çıkış QR Kodları"
  override val academyQrSecurityNotice =
    "Uyarı: Sabit QR kod fotoğraflanabilir ve paylaşılabilir; tek başına öğrencinin akademide fiziksel varlığını kanıtlamaz."
  override val checkInQrTitle = "Giriş QR Kodu"
  override val checkOutQrTitle = "Çıkış QR Kodu"
  override val qrTokenStatusActive = "Aktif"
  override val printQrAction = "Yazdır"
  override val saveQrPngAction = "Görsel Kaydet"
  override val regenerateQrAction = "Yenile ve Eskiyi İptal Et"
  override val regenerateQrConfirmTitle = "QR Kodu Yenilensin mi?"
  override val regenerateQrConfirmBody =
    "Önceki kod derhal iptal edilir ve artık çalışmaz; yeni kodu yazdırmanız veya asmanız gerekir."
  override val qrRegeneratedSuccess = "Yeni kod oluşturuldu ve önceki kod iptal edildi"
  override val qrSavedSuccess = "QR görseli başarıyla kaydedildi"
  override val qrPrintStartedNotice = "QR kodu yazdırma hizmetine gönderildi"
  override val qrLoadingNotice = "QR kodları yükleniyor ve hazırlanıyor..."
  override val qrLoadErrorNotice = "Akademi QR kodları yüklenemedi. Lütfen tekrar deneyin."
  override val qrRetryAction = "Tekrar Dene"
  override val qrSectionTestHeader = "QR Bölümü Testi"
  override val qrBlockedByPermissionNotice =
    "Bu hesap için akademi ayarlarını yönetme izni olmadığından QR bölümü gizlidir."
  override val navAbout = "Uygulama Hakkında"
  override val aboutAppTitle = "Uygulama Hakkında"
  override val aboutDescription =
    "Spor akademileri, üyelikler, ödemeler ve QR kod tabanlı yoklama yönetim sistemi."
  override val aboutVersionNameLabel = "Uygulama Sürümü"
  override val aboutVersionCodeLabel = "Program Sürüm Kodu (Build)"
  override val aboutPackageIdLabel = "Paket Kimliği"
  override val aboutBuildTypeLabel = "Derleme Türü"
  override val aboutAcademyCenterLabel = "Aktif Akademi Kimliği (centerId)"
  override val aboutCurrentRoleLabel = "Mevcut Rol"
  override val aboutQrStatusLabel = "QR Kod Durumu"
  override val aboutQrReadyValue = "Hazır ve Etkin"
  override val aboutQrPendingValue = "Hazırlanıyor / Yüklenmedi"
  override val kpiTotalPresentToday = "Bugün Katılan"
  override val kpiCurrentlyInside = "Şu An İçeride"
  override val kpiCompletedToday = "Çıkış Tamamlandı"
  override val kpiLateSessions = "Ders Gecikmesi"
  override val kpiConfirmedAbsent = "Onaylı Devamsız"
  override val kpiOpenRecords = "Açık Kayıtlar"
  override val attendanceModeGeneral = "Akademi Giriş / Çıkış"
  override val attendanceModeCourses = "Ders Yoklaması"
  override val attendanceModeAudit = "Denetim Kaydı"
  override val attendanceSearchHint = "Öğrenci adı, numarası veya kimlik ile ara..."
  override val filterAllDates = "Tüm Tarihler"
  override val filterTodayOnly = "Sadece Bugün"
  override val filterAllCourses = "Tüm Kurslar"
  override val filterAllGroups = "Tüm Gruplar"
  override val manualCorrectionAction = "Manuel Düzeltme"
  override val correctionDialogTitle = "Yoklama Kaydını Düzelt"
  override val correctionCheckInLabel = "Giriş Saati (SS:dd) *"
  override val correctionCheckOutLabel = "Çıkış Saati (SS:dd) *"
  override val correctionSavedSuccess = "Düzeltme kaydedildi ve denetim kaydına işlendi"
  override val auditHistoryEmpty = "Henüz kayıtlı manuel düzeltme yok"
  override val noGeneralLogsFound = "Filtrelerle eşleşen kayıt bulunamadı"

  override fun attendanceErrorMessage(code: com.example.model.AttendanceErrorCode): String =
    when (code) {
      com.example.model.AttendanceErrorCode.INVALID_QR_FORMAT ->
        "QR kod biçimi geçersiz"
      com.example.model.AttendanceErrorCode.WRONG_CENTER ->
        "Bu QR kod başka bir akademiye ait"
      com.example.model.AttendanceErrorCode.WRONG_OPERATION ->
        "Bu kod bu işlem için geçerli değil (giriş/çıkış kodunu kontrol edin)"
      com.example.model.AttendanceErrorCode.TOKEN_REVOKED ->
        "Bu QR kod iptal edilmiş ve kullanılamaz"
      com.example.model.AttendanceErrorCode.TOKEN_NOT_FOUND ->
        "QR kod sistemde tanınmadı"
      com.example.model.AttendanceErrorCode.STUDENT_NOT_FOUND ->
        "Öğrenci kaydı bulunamadı"
      com.example.model.AttendanceErrorCode.STUDENT_INACTIVE ->
        "Öğrenci hesabı şu anda pasif durumda"
      com.example.model.AttendanceErrorCode.NO_ELIGIBLE_SUBSCRIPTION ->
        "Giriş için geçerli ve aktif bir üyelik bulunmuyor"
      com.example.model.AttendanceErrorCode.SUBSCRIPTION_FROZEN ->
        "Üyelik dondurulduğu için giriş yapılamaz"
      com.example.model.AttendanceErrorCode.SUBSCRIPTION_SUSPENDED ->
        "Üyelik idari olarak askıya alındığı için giriş yapılamaz"
      com.example.model.AttendanceErrorCode.ALREADY_CHECKED_IN_OPEN ->
        "Zaten açık bir giriş kaydınız var; önce çıkış yapmalısınız"
      com.example.model.AttendanceErrorCode.NO_OPEN_CHECK_IN ->
        "Kapatılacak açık giriş kaydı bulunmuyor"
      com.example.model.AttendanceErrorCode.ALREADY_CHECKED_OUT ->
        "Çıkış daha önce yapılmış; açık giriş kaydı yok"
      com.example.model.AttendanceErrorCode.REASON_REQUIRED ->
        "İşlemi tamamlamak için düzeltme nedeni girilmelidir"
      com.example.model.AttendanceErrorCode.RECORD_NOT_FOUND ->
        "İstenen yoklama kaydı bulunamadı"
      com.example.model.AttendanceErrorCode.INVALID_TIME_FORMAT ->
        "Saat biçimi geçersiz, 18:30 gibi SS:dd kullanın"
      com.example.model.AttendanceErrorCode.INVALID_TRANSITION ->
        "Mevcut durumda bu işlem yapılamaz"
      com.example.model.AttendanceErrorCode.SESSION_SCHEDULE_REQUIRED ->
        "Ders programı olmadan gecikme kaydedilemez"
      com.example.model.AttendanceErrorCode.GRACE_PERIOD_NOT_ELAPSED ->
        "Yoklama süresi dolmadan devamsızlık onaylanamaz"
      com.example.model.AttendanceErrorCode.PERMISSION_DENIED ->
        "Bu işlem için yetkiniz bulunmuyor"
      com.example.model.AttendanceErrorCode.COURSE_ATTENDANCE_DISABLED ->
        "Kurs yoklaması akademi ayarlarından devre dışı bırakıldı"
      com.example.model.AttendanceErrorCode.COURSE_QR_DISABLED ->
        "Kurs QR yoklaması şu anda devre dışı"
      com.example.model.AttendanceErrorCode.NO_ACTIVE_ACADEMY_CHECK_IN ->
        "Kurs QR taramadan önce akademiye giriş yapılmalıdır"
      com.example.model.AttendanceErrorCode.NOT_ENROLLED_IN_COURSE ->
        "Öğrenci bu merkezde bu kursa kayıtlı değil"
      com.example.model.AttendanceErrorCode.DUPLICATE_COURSE_ATTENDANCE ->
        "Bu kurs için bugünkü yoklamanız zaten kaydedildi"
    }

  override val accountSuspendedError = "Bu hesap şu anda askıya alınmıştır, akademi yönetimiyle iletişime geçin"
  override val accountArchivedError = "Bu hesap arşivlenmiştir ve giriş yapılamaz"
  override val accountInactiveError = "Bu hesap şu anda aktif değil, akademi yönetimiyle iletişime geçin"
  override val loginTabCoach = "Antrenör Girişi"

  override val navCoaches = "Antrenörler"
  override val coachesTitle = "Antrenör Yönetimi"
  override val addCoachTitle = "Yeni Antrenör Ekle"
  override val editCoachTitle = "Antrenör Bilgilerini Düzenle"
  override val coachDetailsTitle = "Antrenör Profili"
  override val coachStatusActive = "Aktif"
  override val coachStatusSuspended = "Askıda"
  override val coachStatusArchived = "Arşivlendi"
  override val coachUsernameLabel = "Giriş Kullanıcı Adı *"
  override val coachEmailOptionalLabel = "E-posta (İsteğe Bağlı)"
  override val coachNotesLabel = "Notlar (İsteğe Bağlı)"
  override val coachSpecialtyLabel = "Branş *"
  override val pickCoachPhoto = "Antrenör Fotoğrafı Seç"
  override val suspendCoachAction = "Askıya Al"
  override val reactivateCoachAction = "Yeniden Aktifleştir"
  override val archiveCoachAction = "Arşivle"
  override val deleteCoachAction = "Sil"
  override val resetCoachPasswordAction = "Şifreyi Sıfırla"
  override val coachSavedSuccess = "Antrenör bilgileri ve giriş hesabı başarıyla kaydedildi"
  override val coachDeletedSuccess = "Bağlantısız antrenör kalıcı olarak silindi"
  override val coachArchivedInsteadNotice =
    "Antrenörün geçmiş kayıtları veya kurs bağları olduğu için silinmedi, arşivlendi"
  override val coachLinkedCoursesTitle = "Atanan Kurslar"
  override val coachLinkedGroupsTitle = "Atanan Gruplar"
  override val coachLinkedSessionsTitle = "Programdaki Dersler"
  override val coachLinkedStudentsTitle = "Bağlı Öğrenciler"
  override val noCoachesYet = "Henüz kayıtlı antrenör bulunmuyor"
  override val noActiveCoachesAvailable = "Şu anda atanabilecek aktif antrenör yok"
  override val coachNavDashboard = "Ana Sayfa"
  override val coachNavCourses = "Kurslarım"
  override val coachNavSchedule = "Programım"
  override val coachNavStudents = "Öğrencilerim"
  override val coachNavAttendance = "Yoklama"
  override val coachNavProfile = "Profilim"
  override val coachDashboardGreeting = "Antrenör Portalı"
  override val coachDashboardSubtitle = "Kurslarınızı, programınızı, öğrencilerinizi ve yoklamayı yönetin"
  override val coachRestrictedPrivacyNotice =
    "Finansal veriler ve hassas kimlik bilgileri antrenör rolünde gizlenir"

  override fun coachErrorMessage(code: com.example.domain.CoachErrorCode): String =
    when (code) {
      com.example.domain.CoachErrorCode.PERMISSION_DENIED ->
        "Antrenör yönetimi yetkiniz yok"
      com.example.domain.CoachErrorCode.CROSS_CENTER_DENIED ->
        "Başka bir akademiye ait antrenör değiştirilemez"
      com.example.domain.CoachErrorCode.EMPTY_NAME ->
        "Lütfen antrenör adını girin"
      com.example.domain.CoachErrorCode.EMPTY_USERNAME ->
        "Kullanıcı adı en az 3 karakter olmalı ve boşluk içermemelidir"
      com.example.domain.CoachErrorCode.USERNAME_TAKEN ->
        "Bu kullanıcı adı aynı akademide zaten kullanılıyor"
      com.example.domain.CoachErrorCode.INVALID_PASSWORD ->
        "Şifre en az 8 karakter olmalı ve boşluk içermemelidir"
      com.example.domain.CoachErrorCode.INVALID_PHONE ->
        "Telefon numarası geçersiz (10-11 rakam girin veya boş bırakın)"
      com.example.domain.CoachErrorCode.COACH_NOT_FOUND ->
        "Antrenör profili bulunamadı"
      com.example.domain.CoachErrorCode.COACH_HAS_LINKS_ARCHIVED ->
        "Bağlantılı kayıtlar nedeniyle antrenör arşivlendi"
    }

  override val courseStatusActive = "Aktif"
  override val courseStatusPaused = "Duraklatıldı"
  override val courseStatusArchived = "Arşivlendi"
  override val coursePublishForEnrollmentLabel = "Öğrenci Başvurularına Açık"
  override val courseAllowWaitlistLabel = "Kontenjan Dolduğunda Bekleme Listesine İzin Ver"
  override val courseDescriptionLabel = "Kurs Açıklaması"
  override val courseAgeGroupLabel = "Yaş Grubu"
  override val courseDurationMonthsLabel = "Varsayılan Süre (Ay)"
  override val courseCapacityLabel = "Maksimum Kontenjan *"
  override val courseMonthlyPriceLabel = "Aylık Ücret *"
  override val courseImageLabel = "Kurs Görseli"
  override val pickCourseImage = "Kurs Görseli Seç"
  override val editCourseTitle = "Kursu Düzenle"
  override val courseDetailsTitle = "Kurs Detayları"
  override val responsibleCoachTitle = "Sorumlu Antrenör"
  override val noCoachAssignedLabel = "Henüz antrenör atanmadı"
  override val viewCoachDetailsAction = "Antrenör Profili"
  override val enrolledStudentsTitle = "Kayıtlı Öğrenciler"
  override val noEnrolledStudentsInCourse = "Bu kursta henüz kayıtlı öğrenci yok"
  override val viewStudentProfileAction = "Öğrenci Profili"
  override val statusPendingLabel = "Bekliyor"
  override val didNotCheckOutLabel = "Çıkış yapılmadı"
  override val stayDurationLabel = "Kalış Süresi"
  override val attendanceSettingsTitle = "Yoklama ve Kurs Ayarları"
  override val enableCourseAttendanceLabel = "Kurs yoklamasını etkinleştir"
  override val enableCourseQrLabel = "Kurs QR kodunu etkinleştir"
  override val coachCanRecordAttendanceLabel = "Antrenör kurs yoklaması alabilsin"
  override val coachCanEditAttendanceLabel = "Antrenör kurs yoklamasını düzenleyebilsin"
  override val lateGraceMinutesLabel = "Gecikme Toleransı (dakika)"
  override val attendanceSettingsSaved = "Yoklama ayarları başarıyla kaydedildi"
  override val generateCourseQrAction = "Kurs QR Oluştur / Yazdır"
  override val scanCourseQrAction = "Kurs QR Tara"
  override val smartQrScanAction = "Giriş / Çıkış / Kurs QR Tara"
  override val smartQrScanTitle = "Akıllı QR Tarama"
  override val smartQrScanInstruction = "Giriş, çıkış veya kurs yoklaması için kamerayı QR koda yöneltin"
  override val courseAttendancePresentSuccessMsg = "Kurs yoklamanız kaydedildi (Mevcut)"
  override val courseAttendanceLateSuccessMsg = "Kurs yoklamanız kaydedildi (Geç)"
  override val courseQrRecordedSuccess = "Kurs yoklaması başarıyla kaydedildi"
  override val attendanceReportTitle = "Yoklama Raporları (PDF)"
  override val reportDailyLabel = "Günlük"
  override val reportWeeklyLabel = "Haftalık"
  override val reportMonthlyLabel = "Aylık"
  override val reportAllStudentsLabel = "Tüm Öğrenciler"
  override val reportSingleStudentLabel = "Tek Öğrenci"
  override val exportPdfReportAction = "PDF Dışa Aktar / Yazdır"
  override val studentNotesTitle = "Notlar"
  override val addNoteAction = "Not Ekle"
  override val editNoteAction = "Notu Düzenle"
  override val noteTitleLabel = "Not Başlığı"
  override val noteDetailsLabel = "Not Detayları"
  override val noteEditReasonLabel = "Düzenleme Nedeni (zorunlu)"
  override val noStudentNotesYet = "Bu öğrenci için henüz kayıtlı not yok"
  override val noteHistoryTitle = "Not Düzenleme Geçmişi"
  override val comprehensiveStudentReportAction = "Kapsamlı Öğrenci Raporu (PDF)"
  override val changeAssignedCoachAction = "Antrenör Değiştir"
  override val pauseCourseAction = "Duraklat"
  override val activateCourseAction = "Aktifleştir"
  override val archiveCourseAction = "Arşivle"
  override val coachAssignmentHistoryTitle = "Antrenör Atama Geçmişi"
  override val noAssignmentHistoryYet = "Henüz antrenör atama değişikliği yok"
  override val courseSavedSuccess = "Kurs başarıyla kaydedildi ve güncellendi"

  override fun courseErrorMessage(code: com.example.domain.CourseErrorCode): String =
    when (code) {
      com.example.domain.CourseErrorCode.PERMISSION_DENIED ->
        "Kurs yönetimi yetkiniz yok"
      com.example.domain.CourseErrorCode.CROSS_CENTER_DENIED ->
        "Başka bir akademiye ait kurs değiştirilemez"
      com.example.domain.CourseErrorCode.EMPTY_TITLE ->
        "Lütfen kurs başlığını girin"
      com.example.domain.CourseErrorCode.INVALID_CAPACITY ->
        "Kontenjan sıfırdan büyük olmalıdır"
      com.example.domain.CourseErrorCode.INVALID_PRICE ->
        "Aylık ücret geçersiz"
      com.example.domain.CourseErrorCode.INVALID_DURATION ->
        "Süre en az 1 ay olmalıdır"
      com.example.domain.CourseErrorCode.COACH_NOT_FOUND,
      com.example.domain.CourseErrorCode.COACH_NOT_ACTIVE ->
        "Seçilen antrenör bulunamadı veya aktif değil"
      com.example.domain.CourseErrorCode.COACH_NOT_QUALIFIED ->
        "Seçilen antrenör bu spor branşı için yetkili değil"
      com.example.domain.CourseErrorCode.ARCHIVED_SPECIALIZATION ->
        "Arşivlenmiş branş yeni bir kursa atanamaz"
      com.example.domain.CourseErrorCode.ARCHIVED_AGE_CATEGORY ->
        "Arşivlenmiş yaş kategorisi kullanılamaz"
      com.example.domain.CourseErrorCode.INVALID_DATE_RANGE ->
        "Başlangıç veya bitiş tarihi geçersiz"
      com.example.domain.CourseErrorCode.COURSE_NOT_FOUND ->
        "Kurs bulunamadı"
    }

  override val studentTabDiscoverCourses = "Kurslar"
  override val studentTabMyRequests = "Başvurularım"
  override val discoverCoursesTitle = "Mevcut Kursları Keşfet"
  override val discoverCoursesSubtitle = "Akademi programlarını inceleyin ve kayıt başvurusu gönderin"
  override val applyToCourseAction = "Kayıt Başvurusu Yap"
  override val submitEnrollmentRequestTitle = "Kurs Kayıt Başvurusu"
  override val selectPreferredGroupLabel = "Tercih Edilen Grubu Seçin"
  override val requestNoteOptionalLabel = "Yöneticiye Not (İsteğe Bağlı)"
  override val submitRequestAction = "Başvuruyu Gönder"
  override val enrollmentRequestSubmittedMsg =
    "Başvurunuz alındı ve yönetici onayını bekliyor; onay olmadan üyelik oluşturulmaz."
  override val courseSeatsAvailable = "Kontenjan Açık"
  override val courseFullWaitlistOpen = "Dolu - Bekleme Listesi Açık"
  override val courseFullClosed = "Kontenjan Dolu"
  override val alreadyEnrolledBadge = "Kayıtlı"
  override val requestOpenBadge = "Bekleyen Başvuru"
  override val myRequestsTitle = "Kayıt Başvurularım"
  override val noEnrollmentRequestsYet = "Henüz bir kayıt başvurunuz bulunmuyor"
  override val cancelRequestAction = "Başvuruyu İptal Et"
  override val requestCancelledMsg = "Kayıt başvurusu iptal edildi"
  override val viewSubscriptionAction = "Üyeliği Görüntüle"
  override val rejectionReasonLabel = "Red Nedeni"
  override val adminNoteLabel = "Yönetici Notu"
  override val requestStatusPending = "İnceleniyor"
  override val requestStatusApproved = "Onaylandı"
  override val requestStatusRejected = "Reddedildi"
  override val requestStatusWaitlisted = "Bekleme Listesinde"
  override val requestStatusCancelled = "İptal Edildi"

  override val navEnrollmentRequests = "Kayıt Talepleri"
  override val enrollmentRequestsTitle = "Kayıt Başvuruları Yönetimi"
  override val approveRequestAction = "Onayla ve Kaydet"
  override val rejectRequestAction = "Başvuruyu Reddet"
  override val waitlistRequestAction = "Bekleme Listesine Al"
  override val requestApprovedMsg =
    "Başvuru onaylandı; finansal tahsilat yazılmadan kayıt ve açık üyelik oluşturuldu"
  override val requestRejectedMsg = "Başvuru reddedildi ve öğrenci bilgilendirildi"
  override val requestWaitlistedMsg = "Başvuru bekleme listesine alındı"
  override val sectionNotificationsTitle = "Kayıt Talebi Bildirimleri"
  override val markAllReadAction = "Tümünü Okundu İşaretle"
  override val noNotificationsYet = "Bu bölümde henüz bildirim yok"
  override val unreadBadgeLabel = "Yeni"

  override fun enrollmentErrorMessage(code: com.example.domain.EnrollmentRequestErrorCode): String =
    when (code) {
      com.example.domain.EnrollmentRequestErrorCode.PERMISSION_DENIED ->
        "Bu işlem için yetkiniz yok"
      com.example.domain.EnrollmentRequestErrorCode.CROSS_CENTER_DENIED ->
        "Başka bir akademinin talebi üzerinde işlem yapılamaz"
      com.example.domain.EnrollmentRequestErrorCode.STUDENT_NOT_FOUND ->
        "Öğrenci kaydı bulunamadı"
      com.example.domain.EnrollmentRequestErrorCode.COURSE_NOT_AVAILABLE ->
        "Bu kurs şu anda kayıt başvurularına açık değil"
      com.example.domain.EnrollmentRequestErrorCode.GROUP_NOT_IN_COURSE ->
        "Seçilen grup bu kursa ait değil"
      com.example.domain.EnrollmentRequestErrorCode.ALREADY_ENROLLED ->
        "Bu kursa zaten aktif kaydınız bulunuyor"
      com.example.domain.EnrollmentRequestErrorCode.DUPLICATE_PENDING_REQUEST ->
        "Bu kurs için zaten açık veya onaylanmış bir başvurunuz var"
      com.example.domain.EnrollmentRequestErrorCode.GROUP_FULL ->
        "Seçilen grubun kontenjanı dolu"
      com.example.domain.EnrollmentRequestErrorCode.WAITLIST_NOT_ALLOWED ->
        "Kontenjan dolu ve bekleme listesi kapalı"
      com.example.domain.EnrollmentRequestErrorCode.REASON_REQUIRED ->
        "Başvuru reddedilirken neden belirtilmesi zorunludur"
      com.example.domain.EnrollmentRequestErrorCode.REQUEST_NOT_FOUND ->
        "İstenen başvuru bulunamadı"
      com.example.domain.EnrollmentRequestErrorCode.INVALID_STATUS_TRANSITION ->
        "Mevcut başvuru durumunda bu işlem yapılamaz"
    }

  override val specializationsTitle = "Spor Branşları"
  override val addSpecializationHint = "Yeni branş adı yazın..."
  override val addSpecializationInlineAction = "+ Branş Ekle"
  override val specializationArchivedLabel = "Arşivlendi"
  override val qualifiedCoachesLabel = "Bu Branş İçin Yetkili Antrenörler"
  override val noQualifiedCoachesNotice = "Bu branş için henüz yetkili antrenör yok; tüm aktif antrenörlerden esnek seçim yapabilirsiniz"
  override val showAllActiveCoachesOption = "Tüm aktif antrenörleri göster"
  override val ageCategoriesTitle = "Yaş Kategorileri"
  override val addAgeCategoryHint = "Yeni yaş kategorisi yazın..."
  override val addAgeCategoryInlineAction = "+ Kategori Ekle"
  override val ageCategoryLabel = "Yaş Kategorisi"
  override val courseStartDateLabel = "Başlangıç Tarihi (YYYY-AA-GG)"
  override val courseEndDateLabel = "Bitiş Tarihi (YYYY-AA-GG)"
  override val timeDisplayFormatLabel = "Saat Gösterim Biçimi"
  override val timeFormat24h = "24 Saat (18:30)"
  override val timeFormat12h = "12 Saat (06:30 ÖS)"
  override val addTimeSlotAction = "Saat Ekle"
  override val editTimeSlotTitle = "Haftalık Saati Düzenle"
  override val deleteTimeSlotTitle = "Saati Silmeyi Onayla"
  override val deleteTimeSlotConfirm = "Bu haftalık saati kurs programından silmek istiyor musunuz?"
  override val weeklySlotsTitle = "Haftalık Saatler (Cumartesi → Cuma)"
  override val noWeeklySlotsYet = "Henüz haftalık saat eklenmedi; «Saat Ekle» düğmesine basın"
  override val startTimeLabel = "Başlangıç Saati"
  override val endTimeLabel = "Bitiş Saati"
  override val pickStartTimeAction = "Başlangıç Saatini Seç"
  override val pickEndTimeAction = "Bitiş Saatini Seç"
  override val actualSessionsTabLabel = "İşlenen Dersler"
  override val recordActualSessionAction = "Gerçek Ders Kaydet"
  override val markExecutedAction = "İşlendi Onayla"
  override val overrideOccurrenceAction = "Tek Oturumu Değiştir"
  override val cancelOccurrenceAction = "Tek Oturumu İptal Et"
  override val overrideReasonRequired = "Değişiklik veya iptal nedeni zorunludur"
  override val approvedForPayLabel = "Hakediş İçin Onaylı"
  override val executedBadge = "İşlendi"
  override val autoExecutedBadge = "Otomatik İşlendi"
  override val scheduleAutoExecuteHint = "Planlanan dersler istisnai olarak değiştirilmedikçe veya iptal edilmedikçe otomatik işlenmiş sayılır."
  override val modifiedBadge = "İstisnai Değişiklik"
  override val cancelledBadge = "İptal Edildi"
  override val scheduledBadge = "Planlandı"
  override val newDateIsoLabel = "Tarih (YYYY-AA-GG)"

  override fun catalogErrorMessage(code: com.example.model.CatalogErrorCode): String =
    when (code) {
      com.example.model.CatalogErrorCode.PERMISSION_DENIED -> "Katalog düzenleme yetkiniz yok"
      com.example.model.CatalogErrorCode.EMPTY_NAME -> "Lütfen geçerli bir ad girin"
      com.example.model.CatalogErrorCode.DUPLICATE_NAME -> "Bu ad zaten kayıtlı"
      com.example.model.CatalogErrorCode.NOT_FOUND -> "Kayıt bulunamadı"
      com.example.model.CatalogErrorCode.ARCHIVED_ITEM -> "Arşivlenmiş öğe yeni kayda atanamaz"
      com.example.model.CatalogErrorCode.INVALID_AGE_RANGE -> "Yaş aralığı geçersiz"
      com.example.model.CatalogErrorCode.COURSE_NOT_FOUND -> "Kurs bulunamadı"
    }

  override fun scheduleErrorMessage(code: com.example.model.ScheduleErrorCode): String =
    when (code) {
      com.example.model.ScheduleErrorCode.PERMISSION_DENIED -> "Program düzenleme yetkiniz yok"
      com.example.model.ScheduleErrorCode.INVALID_TIME_RANGE -> "Bitiş saati başlangıçtan sonra olmalıdır"
      com.example.model.ScheduleErrorCode.INVALID_DATE_RANGE -> "Tarih biçimi geçersiz (YYYY-AA-GG)"
      com.example.model.ScheduleErrorCode.COACH_TIME_CONFLICT -> "Antrenörün aynı saatte başka bir dersi var"
      com.example.model.ScheduleErrorCode.GROUP_TIME_CONFLICT -> "Grubun aynı saatte başka bir dersi var"
      com.example.model.ScheduleErrorCode.SLOT_NOT_FOUND -> "Haftalık saat bulunamadı"
      com.example.model.ScheduleErrorCode.SESSION_NOT_FOUND -> "Ders kaydı bulunamadı"
      com.example.model.ScheduleErrorCode.COURSE_NOT_FOUND -> "Kurs bulunamadı"
      com.example.model.ScheduleErrorCode.REASON_REQUIRED -> "Lütfen değişiklik veya iptal nedenini yazın"
      com.example.model.ScheduleErrorCode.COACH_NOT_ACTIVE -> "Bu ders için aktif antrenör bulunamadı"
    }

  override val navCoachFinance = "Antrenör Finansı"
  override val coachFinanceTitle = "Antrenör Finans Sistemi"
  override val coachFinanceSubtitle = "Sözleşmeler, hakediş hesaplama, ödemeler, teşvik ve hediyeler"
  override val totalCoachPayablesLabel = "Ödenmemiş Hakediş Borcu"
  override val totalCoachPaidLabel = "Antrenörlere Ödenen Gerçek Gider"
  override val nonCashRewardsCountLabel = "Nakit Dışı Ödül ve Hediyeler"
  override val calculateAccrualsAction = "Dönem Hakedişini Hesapla"
  override val periodMonthLabel = "Dönem (YYYY-AA)"
  override val coachAgreementTitle = "Antrenör Finans Sözleşmesi"
  override val editAgreementAction = "Sözleşmeyi Düzenle"
  override val noAgreementYetNotice = "Bu antrenör için aktif bir finans sözleşmesi yok"
  override val paymentTypeFixed = "Sabit Aylık Maaş"
  override val paymentTypePercent = "Gerçekleşen Tahsilattan Yüzde"
  override val paymentTypePerSession = "İşlenen Ders Başına Ücret"
  override val paymentTypeMixed = "Karma Model (Sabit + % + Ders)"
  override val monthlyFixedAmountLabel = "Sabit Aylık Tutar"
  override val percentageLabel = "Yüzde Oranı (%)"
  override val perSessionAmountLabel = "Ders Başına Tutar"
  override val eligibleCoursesLabel = "Kapsanan Kurslar"
  override val allCoachCoursesOption = "Antrenörün Tüm Kursları"
  override val accrualsTabLabel = "Hakedişler"
  override val agreementsTabLabel = "Sözleşmeler"
  override val rewardsTabLabel = "Ödül ve Hediyeler"
  override val approveAccrualAction = "Onayla"
  override val lockAccrualAction = "Kilitle"
  override val adjustAfterLockAction = "Kilit Sonrası Düzeltme"
  override val recordPayoutAction = "Ödeme Yap"
  override val payoutAmountLabel = "Ödeme Tutarı"
  override val payoutMethodLabel = "Ödeme Yöntemi"
  override val payoutHistoryLabel = "Ödeme Geçmişi"
  override val adjustmentDeltaHint = "Düzeltme tutarı (+ veya -)"
  override val adjustmentReasonLabel = "Düzeltme Nedeni (Zorunlu)"
  override val grantRewardOrGiftAction = "Teşvik / Ödül / Hediye Ver"
  override val rewardTypeFinancialIncentive = "Finansal Teşvik"
  override val rewardTypeFinancialBonus = "Finansal Prim / Bonus"
  override val rewardTypeHonoraryAward = "Onur Ödülü (Nakit Dışı)"
  override val rewardTypeInKindGift = "Ayni Hediye (Nakit Dışı)"
  override val rewardTitleLabel = "Ödül veya Hediye Adı *"
  override val rewardEstimatedValueLabel = "Tutar (Nakit / Tahmini Değer)"
  override val rewardReasonLabel = "Veriliş Nedeni"
  override val markDeliveredAction = "Teslim Edildi İşaretle"
  override val deliveredBadge = "Teslim Edildi"
  override val pendingDeliveryBadge = "Teslim Bekliyor"
  override val nonCashLedgerNote = "Onur ödülleri ve ayni hediyeler nakit kar/zarar veya borç hesabına girmez"
  override val unpaidLiabilityNote = "Ödenmemiş hakedişler borç olarak izlenir; gerçek ödeme yapılmadan gider yazılmaz"
  override val manageCoachFinanceAction = "Antrenör Finansı ve Ödüller"
  override val monthNames =
    listOf(
      "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
      "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
    )
  override val currentMonthAction = "Bu Ay"
  override val selectPeriodTitle = "Ay ve Yıl Seçin"
  override val recalculateWarningTitle = "Dönem Zaten Hesaplanmış"
  override val recalculateWarningMessage = "Bu antrenör ve dönem için zaten hakediş mevcut. Yeniden hesaplamak istiyor musunuz? Onaylı veya ödenmiş kayıtlar etkilenmez."
  override val recalculateConfirmAction = "Yeniden Hesapla"
  override val courseDuesBreakdownTitle = "Kursa Göre Hakediş Dağılımı"
  override val coachGrandTotalLabel = "Antrenör Genel Toplamı"
  override val generalFixedOrOtherLabel = "Sabit Ücret / Genel Kalemler"
  override val rewardsSeparateSummaryLabel = "Ödüller ve Teşvikler (Maaştan Ayrı)"
  override val agreementEditModeTitle = "Sözleşme Güncelleme Yöntemi"
  override val agreementEditKeepOldLabel = "Eski hesapları ve önceki dönemi borç olarak koru, yeni sözleşmeyi yeni dönemden başlat"
  override val agreementEditRecalculateLabel = "Önceki dönem hakedişlerini yeni sözleşmeye göre yeniden hesapla"
  override val agreementEditRecalculateWarning = "Yönetici uyarısı: Ödenmemiş önceki dönem hakedişleri yeni koşullarla yeniden hesaplanacaktır (ödenmiş tutarlar ve ödüller korunur)."
  override val agreementEditConfirmCheckbox = "Yönetici olarak önceki dönem yeniden hesaplamasını onaylıyorum"
  override val paymentTypeLabel = "Finansal Sözleşme Tipi"
  override val rewardTypeLabel = "Ödül / Hediye Türü"
  override val rewardCashPendingNote = "Teslim onaylanana kadar yalnızca ödenmemiş borç olarak izlenir; maaş ve kurs hakedişlerinden ayrıdır."
  override val rewardNonCashNote = "Nakit dışı: borç veya gider hesabına dahil edilmez."
  override val cancelRewardAction = "Ödülü İptal Et"
  override val cancelRewardDialogTitle = "Ödülü İptal Et ve Kalıcı Sil"
  override val cancelRewardWarning = "Bu ödül veritabanından kalıcı olarak silinecek ve borç/gider toplamları hemen güncellenecektir."
  override val cancelRewardReasonHint = "İptal nedeni (isteğe bağlı)"
  override val confirmCancelDeleteAction = "İptal Et ve Sil"
  override val rewardCancelledDeletedMsg = "Ödül kalıcı olarak silindi ve bakiyeler güncellendi"
  override val showPasswordContentDesc = "Şifreyi göster"
  override val hidePasswordContentDesc = "Şifreyi gizle"

  override fun coachFinanceErrorMessage(code: com.example.model.CoachFinanceErrorCode): String =
    when (code) {
      com.example.model.CoachFinanceErrorCode.PERMISSION_DENIED -> "Bu alan yalnızca yönetici içindir"
      com.example.model.CoachFinanceErrorCode.COACH_NOT_FOUND -> "Antrenör bulunamadı"
      com.example.model.CoachFinanceErrorCode.AGREEMENT_NOT_FOUND -> "Finans sözleşmesi bulunamadı"
      com.example.model.CoachFinanceErrorCode.ACCRUAL_NOT_FOUND -> "Hakediş kaydı bulunamadı"
      com.example.model.CoachFinanceErrorCode.INVALID_AMOUNT -> "Girilen tutar geçersiz"
      com.example.model.CoachFinanceErrorCode.INVALID_PERCENTAGE -> "Yüzde oranı 0 ile 100 arasında olmalıdır"
      com.example.model.CoachFinanceErrorCode.INVALID_DATE_RANGE -> "Tarih aralığı geçersiz"
      com.example.model.CoachFinanceErrorCode.EXCEEDS_REMAINING -> "Ödeme tutarı kalan hakedişi aşıyor"
      com.example.model.CoachFinanceErrorCode.REASON_REQUIRED -> "Düzeltme için neden girilmesi zorunludur"
      com.example.model.CoachFinanceErrorCode.INVALID_TRANSITION -> "Bu işlem mevcut durumda uygulanamaz"
      com.example.model.CoachFinanceErrorCode.DUPLICATE_PAYOUT -> "Bu ödeme zaten kaydedildi"
      com.example.model.CoachFinanceErrorCode.REWARD_NOT_FOUND -> "Ödül veya hediye kaydı bulunamadı"
    }

  override val pickDateTitle = "Tarih Seçin"
  override val confirmDateAction = "Tarihi Onayla"
  override val clearDateAction = "Temizle"
  override val dateRangeInvalidError = "Bitiş tarihi başlangıç tarihinden önce olamaz"
  override val selectDateHint = "Tarih seçmek için dokunun"

  override val newMessageAction = "Yeni Mesaj"
  override val editMessageAction = "Mesajı Düzenle"
  override val deleteMessageAction = "Mesajı Sil"
  override val deleteMessageConfirmTitle = "Mesaj Silmeyi Onayla"
  override val deleteMessageConfirmBody =
    "Mesaj öğrenci ve antrenör gelen kutularından gizlenecek, denetim ve okunma kayıtları korunacaktır."
  override val messageTargetLabel = "Hedef Kitle *"
  override val targetAllUsers = "Tüm Kullanıcılar"
  override val targetAllStudents = "Tüm Öğrenciler"
  override val targetAllCoaches = "Tüm Antrenörler"
  override val targetSpecificStudents = "Seçili Öğrenciler"
  override val targetSpecificCoaches = "Seçili Antrenörler"
  override val targetGroup = "Antrenman Grubu"
  override val selectRecipientsLabel = "Alıcıları Seçin"
  override val includeGroupCoachOption = "Grup antrenörünü dahil et"
  override val selectedRecipientsCountLabel = "Seçili Alıcı Sayısı"
  override val recipientPreviewEmpty = "Lütfen en az bir alıcı seçin"
  override val messageTitleOptionalLabel = "Mesaj Başlığı (İsteğe Bağlı)"
  override val messageBodyRequiredLabel = "Mesaj İçeriği *"
  override val sendMessageAction = "Mesajı Gönder"
  override val searchMessagesHint = "Başlık, içerik veya alıcı ara..."
  override val filterByDateLabel = "Tarihe Göre Filtrele"
  override val allDatesFilterLabel = "Tüm Tarihler"
  override val showDeletedToggleLabel = "Silinenleri Göster"
  override val deletedBadge = "Silindi"
  override val editedBadge = "Düzenlendi"
  override val readBadge = "Okundu"
  override val unreadStatusBadge = "Okunmadı"
  override val readCountSummaryLabel = "Okundu"
  override val messageDetailsTitle = "Mesaj Detayları ve Okunma Durumu"
  override val recipientsListTitle = "Alıcı Listesi ve Okunma Durumu"
  override val messageAuditHistoryTitle = "Düzenleme ve Silme Geçmişi"
  override val editReasonOptionalLabel = "Düzenleme Nedeni (İsteğe Bağlı)"
  override val noMessagesForRecipient = "Size yöneltilmiş bir mesaj henüz yok"
  override val messageSendPermissionDenied = "Mesaj gönderme yetkisi yalnızca yöneticiye aittir"
  override val inboxTitle = "Gelen Kutusu"
  override val unreadMessagesBadge = "Okunmamış Mesaj"
  override val legacyAnnouncementBadge = "Genel Duyuru"
  override val contactManagementTitle = "Yönetim ile İletişim"
  override val directConversationsTabLabel = "Doğrudan Mesajlar"
  override val announcementsTabLabel = "Duyurular"
  override val newConversationAction = "Yeni İletişim"
  override val startConversationTitle = "Akademi Yönetimine Mesaj Gönder"
  override val conversationSubjectOptionalLabel = "Mesaj Başlığı (İsteğe Bağlı)"
  override val conversationBodyRequiredLabel = "Mesaj İçeriği *"
  override val sendConversationAction = "Yönetime Gönder"
  override val conversationStatusNew = "Yeni"
  override val conversationStatusUnderReview = "İnceleniyor"
  override val conversationStatusReplied = "Yanıtlandı"
  override val conversationStatusClosed = "Kapatıldı"
  override val noConversationsYetStudent = "Yönetimle henüz bir yazışmanız yok; başlamak için «Yeni İletişim»e dokunun"
  override val noConversationsYetCoach = "Yönetimle henüz bir idari yazışmanız yok; talep iletmek için «Yeni İletişim»e dokunun"
  override val noIncomingConversationsYetManager = "Gelen kutusu boş, öğrenci veya antrenörlerden yeni mesaj yok"
  override val replyAction = "Yanıt Gönder"
  override val replyFieldPlaceholder = "Yanıtınızı buraya yazın..."
  override val conversationClosedNotice = "Konuşma kapatıldı, yeniden açılana kadar yeni yanıt gönderilemez"
  override val closeConversationAction = "Konuşmayı Kapat"
  override val closeConversationConfirmTitle = "Konuşmayı Kapatmayı Onayla"
  override val closeConversationConfirmMessage =
    "Bu konuşmayı kapatmak istediğinizden emin misiniz? Yönetim tarafından yeniden açılana kadar yeni yanıt gönderilemez."
  override val reopenConversationAction = "Konuşmayı Yeniden Aç"
  override val markUnderReviewAction = "İnceleniyor Olarak İşaretle"
  override val filterAllConversations = "Tümü"
  override val filterStudentsConversations = "Öğrenciler"
  override val filterCoachesConversations = "Antrenörler"
  override val filterUnreadConversations = "Okunmamış"
  override val filterStatusLabel = "Durum"
  override val managerIncomingMessagesTab = "Gelen Mesajlar"
  override val managerAnnouncementsTab = "Gönderilen Mesajlar"
  override val messageEditedLabel = "Düzenlendi"
  override val messageDeletedPlaceholder = "Bu mesaj silindi"
  override val deleteDirectMessageConfirmMessage = "Bu mesajı silmek istediğinizden emin misiniz? Metin kullanıcılar için gizlenecektir."
  override val activeOnThisDeviceLabel = "Bu cihazda aktif"
  override val lastActivityPrefix = "Son aktivite:"
  override val saveEditAction = "Düzenlemeyi Kaydet"
  override val searchConversationsHint = "Mesajlarda veya gönderen isimlerinde ara..."
  override val senderStudentBadge = "Öğrenci"
  override val senderCoachBadge = "Antrenör"
  override val senderManagerBadge = "Yönetim"
  override val incomingMessagesBadge = "Gelen Mesaj"
  override val sendDirectMessageAction = "Mesaj Gönder"
  override val backToProfileAction = "Profile Dön"
  override val emptyDirectThreadHint = "Henüz önceki mesaj yok; sohbeti başlatmak için aşağıya yazın"
  override val dashboardAcademySection = "Akademi Yönetimi"
  override val dashboardScheduleAttendanceSection = "Program ve Yoklama"
  override val dashboardFinanceSection = "Finans Yönetimi"
  override val dashboardEngagementSection = "Etkileşim ve Başarılar"
  override val dashboardSystemSection = "Sistem"
  override val dashboardNotificationsLabel = "Bildirimler"
  override val dashboardPendingBadge = "Bekleyen"
  override val dashboardQuickManagementTitle = "Hızlı Yönetim"
  override val dashboardAlertsTitle = "Uyarılar ve Son Etkinlikler"
  override val dashboardGroupStudentsCoaches = "Öğrenciler ve Antrenörler"
  override val dashboardGroupCoursesGroups = "Kurslar ve Gruplar"
  override val dashboardGroupScheduleAttendance = "Program ve Yoklama"
  override val dashboardGroupFinance = "Abonelik ve Finans"
  override val dashboardGroupMessagesRequests = "Mesajlar ve Talepler"
  override val dashboardGroupReportsEngagement = "Raporlar ve Başarılar"
  override val dashboardPeriodAll = "Tümü"
  override val dashboardPeriod3M = "3 Ay"
  override val dashboardPeriod6M = "6 Ay"
  override val dashboardAllQuietNotice = "Şu anda acil uyarı yok"
  override val dashboardOverviewTitle = "Genel Bakış"
  override val dashboardNeedsAttentionTitle = "Bildirimler"
  override val dashboardWelcomeSubtitle = "Bugünkü akademi aktivite özeti"
  override val dashboardUnreadRepliesHint = "yanıt bekleyen yeni mesaj"
  override val dashboardUpcomingClassesHint = "yaklaşan ders"
  override val dashboardExpiringHint = "yakında bitecek abonelik"
  override val expiringSubscriptionsDialogTitle = "Yakında Bitecek Abonelikler"
  override val confirmRenewTitle = "Abonelik Yenileme Onayı"
  override val confirmRenewAction = "Yenilemeyi Onayla"

  override fun messageErrorMessage(code: com.example.model.MessageErrorCode): String =
    when (code) {
      com.example.model.MessageErrorCode.PERMISSION_DENIED -> "Bu işlem için yetkiniz yok"
      com.example.model.MessageErrorCode.EMPTY_BODY -> "Göndermeden önce lütfen mesaj içeriğini yazın"
      com.example.model.MessageErrorCode.NO_RECIPIENTS -> "Seçiminizle eşleşen aktif alıcı bulunamadı"
      com.example.model.MessageErrorCode.GROUP_NOT_FOUND -> "Seçilen antrenman grubu bulunamadı"
      com.example.model.MessageErrorCode.MESSAGE_NOT_FOUND -> "Mesaj bulunamadı"
      com.example.model.MessageErrorCode.MESSAGE_DELETED -> "Bu mesaj zaten silinmiş"
      com.example.model.MessageErrorCode.MESSAGE_ALREADY_DELETED -> "Bu mesaj zaten silinmiş"
      com.example.model.MessageErrorCode.CONVERSATION_NOT_FOUND -> "İstenen konuşma bulunamadı"
      com.example.model.MessageErrorCode.CONVERSATION_CLOSED -> "Konuşma kapatıldı, yönetim tarafından yeniden açılana kadar yanıt gönderilemez"
      com.example.model.MessageErrorCode.UNAUTHORIZED_PARTICIPANT -> "Bu konuşmaya erişim yetkiniz yok"
      com.example.model.MessageErrorCode.INVALID_CONVERSATION_STATE -> "Konuşmanın mevcut durumu bu işlem için uygun değil"
    }

  override val addStoryAction = "Hikaye Ekle"
  override val editStoryAction = "Hikayeyi Düzenle"
  override val addAchievementAction = "Başarı Ekle"
  override val achievementImageLabel = "Başarı Görseli (İsteğe bağlı)"
  override val attachAchievementImageAction = "Görsel Ekle"
  override val changeAchievementImageAction = "Görseli Değiştir"
  override val removeAchievementImageAction = "Görseli Kaldır"
  override val achievementImageMissingFallback = "Görsel görüntülenemedi"
  override val achievementImageSaveError = "Görsel yerel olarak kaydedilemedi"
  override val editAchievementAction = "Başarıyı Düzenle"
  override val activeStoriesTabLabel = "Aktif Hikayeler"
  override val archiveTabLabel = "Arşiv ve Süresi Dolanlar"
  override val publishedAchievementsTabLabel = "Yayındaki Başarılar"
  override val archivedAndHiddenTabLabel = "Arşiv ve Gizlenenler"
  override val storyTitleLabel = "Hikaye Başlığı *"
  override val storySubtitleLabel = "Alt Başlık"
  override val storyBodyLabel = "Hikaye İçeriği *"
  override val storyTagLabel = "Etiket / Kategori"
  override val publishedDateLabel = "Yayın Tarihi"
  override val expiryDateOptionalLabel = "Bitiş Tarihi (İsteğe Bağlı)"
  override val storyImageCoverLabel = "Hikaye Kapağı"
  override val gymCoverPresetLabel = "Salon Görseli"
  override val sparringCoverPresetLabel = "Antrenman Görseli"
  override val achievementTitleLabel = "Başarı Başlığı *"
  override val achievementRecipientLabel = "Ödül Sahibi / Takım"
  override val achievementDescriptionLabel = "Başarı Açıklaması *"
  override val linkStudentOptionalLabel = "Sporcu Bağla (İsteğe Bağlı)"
  override val academyWideAchievementOption = "Genel Akademi Başarısı"
  override val hideAction = "Gizle"
  override val restoreAction = "Geri Yükle"
  override val archiveStoryBadge = "Arşivlendi"
  override val expiredStoryBadge = "Süresi Doldu"
  override val storyPublishingSettingsTitle = "Hikaye Yayın İzinleri"
  override val storyCoachModeLabel = "Antrenörler"
  override val storyStudentModeLabel = "Öğrenciler"
  override val storyModeDirectPublish = "Doğrudan Yayınla"
  override val storyModeRequiresApproval = "Yönetici Onayından Sonra"
  override val storyModeViewOnly = "Sadece Görüntüleme"
  override val storyPendingApprovalBadge = "Onay Bekliyor"
  override val storyApprovePublishAction = "Onayla ve Yayınla"
  override val storyPendingTabLabel = "Onay Bekleyenler"
  override val storyNoPendingMessage = "Onay bekleyen hikaye bulunmuyor"
  override val storyPreviousAction = "Önceki"
  override val storyNextAction = "Sonraki"
  override val storyMissingImageFallback = "Görsel bulunamadı"
  override val storySettingsSavedNotice = "Hikaye yayın izinleri kaydedildi"
  override val storyRemainingHoursLabel = "sa"
  override val storyRemainingMinutesLabel = "dk"
  override val storyUnviewedRingLabel = "Okunmamış hikaye"
  override val storyViewersTitle = "Hikayeyi Görenler"
  override val storyNoViewsYet = "Bu hikaye için henüz görüntüleme yok"
  override val storyDeletedUserLabel = "Silinmiş Kullanıcı"
  override val storyViewsLabel = "görüntüleme"
  override val storyViewersLoadError = "İzleyen listesi yüklenemedi"
  override val storyShowMoreLabel = "Devamını gör"
  override val yourStoryLabel = "Hikayen"
  override val storyShowLessLabel = "Daha az göster"
  override val publishedBadge = "Yayında"
  override val hiddenBadge = "Gizli"
  override val readOnlyViewBadge = "Sadece Görüntüleme"
  override val confirmDeleteContentTitle = "Kalıcı Silmeyi Onayla"
  override val confirmDeleteContentBody = "Bu içeriği silmek istediğinizden emin misiniz? Bu işlem geri alınamaz."
  override val noActiveStoriesMessage = "Şu anda yayında aktif hikaye bulunmuyor"
  override val noArchivedStoriesMessage = "Arşivlenmiş veya süresi dolmuş hikaye yok"
  override val noPublishedAchievementsMessage = "Şu anda yayında başarı bulunmuyor"
  override val noArchivedAchievementsMessage = "Arşivlenmiş veya gizli başarı yok"
  override val viewAllAction = "Tümünü Gör"

  override fun contentErrorMessage(code: com.example.model.ContentErrorCode): String =
    when (code) {
      com.example.model.ContentErrorCode.PERMISSION_DENIED -> "Hikaye ve başarı yönetimi yetkisi yalnızca yöneticiye aittir"
      com.example.model.ContentErrorCode.NOT_FOUND -> "İstenen içerik bulunamadı"
      com.example.model.ContentErrorCode.CENTER_MISMATCH -> "Başka bir akademiye ait içerik değiştirilemez"
      com.example.model.ContentErrorCode.EMPTY_TITLE -> "Kaydetmeden önce lütfen başlık girin"
      com.example.model.ContentErrorCode.EMPTY_BODY -> "Kaydetmeden önce lütfen açıklama/içerik girin"
      com.example.model.ContentErrorCode.INVALID_DATE_FORMAT -> "Tarih biçimi geçersiz"
      com.example.model.ContentErrorCode.INVALID_DATE_RANGE -> "Bitiş tarihi yayın tarihinden önce olamaz"
      com.example.model.ContentErrorCode.STUDENT_NOT_FOUND -> "Seçilen sporcu bu akademide bulunamadı"
    }

  override val reportPeriodMonthly = "Aylık"
  override val reportPeriodDateRange = "Tarih Aralığı"
  override val reportPeriodYearly = "Yıllık"
  override val reportPeriodAllTime = "Tüm Zamanlar"
  override val specializationLabel = "Uzmanlık"
  override val coachJoinDateLabel = "Katılım Tarihi"
  override val statusLabel = "Durum"
  override val archivedLabel = "Arşivlenmiş"
  override val coachBioLabel = "Kısa Özgeçmiş"
  override val coachQualificationsLabel = "Akademik Nitelikler"
  override val coachCertificationsLabel = "Sertifikalar"
  override val coachCompletedCoursesLabel = "Tamamlanan Kurslar"
  override val coachExperienceLabel = "Deneyim"
  override val coachAchievementsLabel = "Başarılar"
  override val coachSkillsLabel = "Yetenekler"
  override val noDocumentsAttachedYet = "Henüz ekli belge yok"
  override val pdfReportCoachCv = "Antrenör Özgeçmiş Raporu"
  override val pdfReportCoachFinance = "Antrenör Finansal Raporu"
  override val pdfReportCoachStudents = "Antrenör Öğrenci Listesi Raporu"
  override val pdfReportCoachActivity = "Antrenör Aktivite Raporu"
  override val coachSectionPersonal = "Kişisel Bilgiler"
  override val coachSectionCv = "Özgeçmiş ve Nitelikler"
  override val coachSectionCourses = "Kurslar ve Gruplar"
  override val coachSectionStudents = "Öğrenciler"
  override val coachSectionFinance = "Finansal Sistem"
  override val coachSectionReports = "Raporlar ve Yazdırma"
  override val coachSectionHistory = "Antrenör Geçmişi"
  override val coachDocumentsTitle = "Ekli Belgeler ve Sertifikalar"
  override val monthlyFixedLabel = "Sabit Aylık Maaş"
  override val perSessionLabel = "Ders Başına Ücret"
  override val mixedAgreementLabel = "Karma Sözleşme"
  override val ongoingLabel = "Devam Ediyor"
  override val historicalRetiredLabel = "Önceki Sözleşme"
  override val reportPeriodLabel = "Dönem"
  override val grossEarnedLabel = "Brüt Hakediş"
  override val adjustmentsLabel = "Düzenlemeler"
  override val netPayableLabel = "Net Ödenecek"
  override val paidOutLabel = "Ödenen Tutar"
  override val unpaidRemainingLabel = "Kalan Borç"
  override val cashIncentivesCountLabel = "Nakit Teşvik Sayısı"
  override val honoraryGiftsCountLabel = "Onur/Ayni Ödül Sayısı"
  override val noAccrualsInPeriod = "Bu dönemde kayıtlı hakediş bulunmuyor"
  override val noPayoutsInPeriod = "Bu dönemde ödeme kaydı bulunmuyor"
  override val nonCashValueTag = "Nakit dışı tahmini değer"
  override val financeSummaryHeader = "Dönem Finansal Özeti"
  override val effectiveAgreementsHeader = "Dönem İçin Geçerli Sözleşmeler"
  override val accrualsBreakdownHeader = "Hakediş Dökümü"
  override val payoutsHistoryHeader = "Ödeme Geçmişi"
  override val adjustmentsHistoryHeader = "Kilit Sonrası Düzenlemeler"
  override val cashIncentivesHeader = "Nakit Prim ve Teşvikler"
  override val honoraryGiftsSeparatedHeader = "Nakit Dışı Ödüller ve Hediyeler (Ayrı)"
  override val totalStudentsCountLabel = "Toplam Öğrenci"
  override val reportFilterSummaryHeader = "Filtre Özeti"
  override val linkedStudentsListHeader = "Antrenöre Bağlı Öğrenciler"
  override val executedSessionsCountLabel = "Tamamlanan Dersler"
  override val attendanceSummaryHeader = "Yoklama Kayıtları"
  override val coachEvaluationsTitle = "Yönetici Değerlendirmeleri"
  override val coachAdminNotesLabel = "Dahili Yönetici Notları"
  override val allowCoachViewFinanceLabel = "Antrenörün kendi finans verilerini ve raporunu görmesine izin ver"
  override val saveCoachProfileAction = "Antrenör Profilini Kaydet"
  override val coachProfileSavedNotice = "Antrenör profili başarıyla kaydedildi"
  override val addDocumentAction = "Belge / Sertifika Ekle"
  override val documentTitleLabel = "Belge Başlığı *"
  override val documentTypeLabel = "Belge Türü"
  override val docTypeCertificate = "Sertifika"
  override val docTypeIdCard = "Kimlik Kartı"
  override val docTypeContract = "Sözleşme"
  override val docTypeCvFile = "Özgeçmiş Dosyası"
  override val docTypeOther = "Diğer Belge"
  override val issueDateOptionalLabel = "Düzenlenme Tarihi (İsteğe bağlı)"
  override val pickFileOrPhotoAction = "Cihazdan Dosya veya Görsel Seç"
  override val selectedFileLabel = "Seçilen Dosya"
  override val openDocumentAction = "Aç"
  override val deleteDocumentAction = "Sil"
  override val addEvaluationAction = "Yeni Değerlendirme Ekle"
  override val evaluationRatingLabel = "Puan (1 - 5)"
  override val evaluationSummaryLabel = "Değerlendirme Özeti *"
  override val evaluationStrengthsLabel = "Güçlü Yönler"
  override val evaluationImprovementsLabel = "Gelişim Alanları"
  override val noEvaluationsYet = "Bu antrenör için henüz değerlendirme yok"
  override val coachAuditLogsTitle = "Yönetim Değişiklik Geçmişi"
  override val noAuditLogsYet = "Henüz kayıtlı değişiklik yok"
  override val financeHiddenByManagerNotice = "Finansal detaylar akademi yönetimi tarafından gizlenmiştir"
  override val coachProfileReadOnlyNotice = "Salt okunur görünüm — Değişiklikler yalnızca yönetim tarafından yapılır"
  override val generatePdfAction = "PDF Oluştur"
  override val printPdfAction = "Yazdır"
  override val savePdfAction = "Kaydet"
  override val sharePdfAction = "Paylaş"
  override val openPdfAction = "Aç"
  override val pdfGeneratedSuccessNotice = "PDF raporu başarıyla oluşturuldu"
  override val filterPeriodStartLabel = "Başlangıç (YYYY-MM-DD)"
  override val filterPeriodEndLabel = "Bitiş (YYYY-MM-DD)"
  override val filterYearLabel = "Yıl (YYYY)"
  override val visibleToStudentLabel = "Notu öğrencinin hesabında göster"
  override val hiddenFromStudentBadge = "Sadece Dahili"
  override val visibleToStudentBadge = "Öğrenciye Görünür"
  override val requestProfileEditAction = "Bilgi Güncelleme Talebi"
  override val editRequestSubmittedNotice = "Güncelleme talebiniz yönetici onayına gönderildi"
  override val studentEditRequestsTitle = "Öğrenci Profil Güncelleme Talepleri"
  override val pendingEditRequestsBadge = "Bekleyen Talep"
  override val requestedValuesLabel = "Talep Edilen Bilgiler"
  override val reviewNoteOptionalLabel = "İnceleme Notu (İsteğe bağlı)"
  override val approveEditRequestAction = "Onayla ve Güncelle"
  override val rejectEditRequestAction = "Talebi Reddet"
  override val noEditRequestsYet = "Profil güncelleme talebi bulunmuyor"
  override val studentReadOnlyNotice = "Akademik ve finansal verileriniz salt okunurdur — İletişim bilgileri için güncelleme talep edebilirsiniz"
  override val attendanceAndLogsSection = "Yoklama, Devamsızlık ve Geç Kalma Kayıtları"
  override val financialDuesAndReceiptsSection = "Borçlar, Ödemeler ve Makbuzlar"
  override val notesVisibleToMeSection = "Görünür Yönetim ve Antrenör Notları"
  override val studentEditNotesReasonLabel = "Güncelleme nedeni veya ek detaylar"
  override val splashSkipAction = "Atla"
  override val splashInitializingLabel = "Sistem ve oturum hazırlanıyor..."
  override val splashVideoContentDescription = "YAVUZ27 Kickboxing Club açılış videosu"
  override val splashSkipContentDescription = "Açılış ekranını atla"
  override val cvExportOptionsTitle = "Özgeçmiş Dışa Aktarma Seçenekleri"
  override val cvOptIncludePhoto = "Profil fotoğrafını dahil et"
  override val cvOptHidePrivateData = "Özel verileri gizle"
  override val cvOptIncludeAttendance = "Katılım ve devamlılığı dahil et"
  override val cvOptIncludeFinancials = "Finansal ve abonelik kaydını dahil et"
  override val cvOptReadOnlyFinancialLocked = "Salt okunur modda devre dışı"
  override val cvBadgeAthleticStudent = "Sporcu Özgeçmişi"
  override val cvBadgeAthleticCoach = "Antrenör Özgeçmişi"
  override val cvSummaryKpiTitle = "Performans Özeti"
  override val cvPrivateHiddenValue = "Gizlilik nedeniyle gizli"
  override val dailySummaryTitle = "Seçilen Gün Özeti"
  override val pickSummaryDateTitle = "Özet Tarihini Seçin"
  override val searchShowSummaryAction = "Ara / Özeti Göster"
  override val previousDayAction = "Önceki Gün"
  override val nextDayAction = "Sonraki Gün"
  override val dailySummaryNoDataTitle = "Bu tarih için kayıtlı veri bulunamadı"
  override val dailySummaryNoDataSubtitle = "Bu merkezde seçilen gün için yoklama, ders veya işlem kaydı bulunmuyor."
  override val dailySummaryGateCheckInsLabel = "Giriş Kapısı"
  override val dailySummarySessionsLabel = "Dersler ve Oturumlar"
  override val dailySummaryFinanceRestrictedNotice = "Finansal veriler salt okunur modda veya yetki dışında gizlenir"
  override val dailySummaryUpdatesSection = "Üyelikler, Talepler ve İzinli Notlar"
  override val dailySummaryFinanceSection = "Günün Finans Özeti"
  override val dailySummaryTapDateHint = "Tarih seçmek için dokunun"
  override val revealUsernameAction = "Kullanıcı adını göster"
  override val hideUsernameAction = "Kullanıcı adını gizle"
  override val copyUsernameAction = "Kullanıcı adını kopyala"
  override val usernameCopiedNotice = "Yalnızca kullanıcı adı güvenle kopyalandı"
  override val credentialsPasswordProtectedNotice = "Şifre korunmaktadır; asla gösterilmez, kopyalanmaz veya dışa aktarılmaz."
  override val managerOnlyCredentialsLabel = "Kullanıcı Adı (Yöneticiye Özel)"
  override val coachPickerSearchLabel = "Antrenör Seç veya Ara"
  override val coachPickerAllCoachesOption = "Tüm Antrenörler"
  override val boundCoachFilterNotice = "Seçili antrenör profiline bağlı"
  override val clearCoachFilterAction = "Tümünü Göster"
  override val agreementSettingsSectionTitle = "Anlaşma Ayarları ve Dönem"
  override val agreementNotesSectionTitle = "İsteğe Bağlı Notlar"
  override val agreementLockedByAccrualNotice = "Bu anlaşma kapalı/onaylı hakedişlere bağlıdır; geçmiş kayıtlar değiştirilemez."
  override val coachFinanceCoachSectionTitle = "Seçili Antrenör ve Finans Özeti"
  override val coachFinanceAgreementsSectionTitle = "Ücret Anlaşmaları"
  override val coachFinanceAccrualsSectionTitle = "Hakedişler ve Ödemeler"
  override val coachFinanceRewardsSectionTitle = "Ödüller ve Hediyeler"
  override val tapItemForDetailsHint = "Tam detaylar için dokunun"
  override val selectReportTypeLabel = "Rapor Türü"
  override val cameraPermissionDeniedNoVerifyNotice = "Kamera izni reddedildi veya kullanılamıyor; geçerli QR doğrulanmadan yoklama kaydedilmez."

  override fun profileErrorMessage(code: com.example.model.ProfileErrorCode): String =
    when (code) {
      com.example.model.ProfileErrorCode.PERMISSION_DENIED -> "Bu işlem için yetkiniz yok"
      com.example.model.ProfileErrorCode.CROSS_CENTER_DENIED -> "Başka bir merkezin verilerine erişilemez"
      com.example.model.ProfileErrorCode.COACH_NOT_FOUND -> "Antrenör bulunamadı"
      com.example.model.ProfileErrorCode.STUDENT_NOT_FOUND -> "Öğrenci bulunamadı"
      com.example.model.ProfileErrorCode.DOCUMENT_NOT_FOUND -> "Belge bulunamadı"
      com.example.model.ProfileErrorCode.REQUEST_NOT_FOUND -> "Talep bulunamadı"
      com.example.model.ProfileErrorCode.EMPTY_INPUT -> "Lütfen zorunlu alanları doldurun"
      com.example.model.ProfileErrorCode.INVALID_RATING -> "Değerlendirme puanı 1 ile 5 arasında olmalıdır"
      com.example.model.ProfileErrorCode.INVALID_PHONE -> "Girilen telefon numarası geçersiz"
      com.example.model.ProfileErrorCode.INVALID_REQUEST_STATE -> "Bu talep zaten incelenmiş"
      com.example.model.ProfileErrorCode.REASON_REQUIRED -> "Lütfen nedeni belirtin"
      com.example.model.ProfileErrorCode.INVALID_DOCUMENT_PATH -> "Belge yolu geçersiz veya merkez klasörü dışında"
    }
}

fun localizedStrings(language: AppLanguage): AppStrings =
  if (language == AppLanguage.AR) ArabicStrings else TurkishStrings
