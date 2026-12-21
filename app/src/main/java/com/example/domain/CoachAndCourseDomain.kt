package com.example.domain

enum class CoachErrorCode {
  EMPTY_NAME,
  INVALID_PHONE,
  EMPTY_USERNAME,
  USERNAME_TAKEN,
  INVALID_PASSWORD,
  COACH_NOT_FOUND,
  COACH_HAS_LINKS_ARCHIVED,
  PERMISSION_DENIED,
  CROSS_CENTER_DENIED,
}

class CoachOperationException(val code: CoachErrorCode) : IllegalStateException(code.name)

enum class CoachDeleteOutcome {
  DELETED,
  ARCHIVED_DUE_TO_LINKS,
}

enum class CourseErrorCode {
  EMPTY_TITLE,
  INVALID_CAPACITY,
  INVALID_PRICE,
  INVALID_DURATION,
  COURSE_NOT_FOUND,
  COACH_NOT_ACTIVE,
  COACH_NOT_FOUND,
  COACH_NOT_QUALIFIED,
  ARCHIVED_SPECIALIZATION,
  ARCHIVED_AGE_CATEGORY,
  INVALID_DATE_RANGE,
  PERMISSION_DENIED,
  CROSS_CENTER_DENIED,
}

class CourseOperationException(val code: CourseErrorCode) : IllegalStateException(code.name)

enum class EnrollmentRequestErrorCode {
  STUDENT_NOT_FOUND,
  COURSE_NOT_AVAILABLE,
  GROUP_NOT_IN_COURSE,
  ALREADY_ENROLLED,
  DUPLICATE_PENDING_REQUEST,
  GROUP_FULL,
  WAITLIST_NOT_ALLOWED,
  REQUEST_NOT_FOUND,
  INVALID_STATUS_TRANSITION,
  REASON_REQUIRED,
  PERMISSION_DENIED,
  CROSS_CENTER_DENIED,
}

class EnrollmentRequestException(val code: EnrollmentRequestErrorCode) : IllegalStateException(code.name)
