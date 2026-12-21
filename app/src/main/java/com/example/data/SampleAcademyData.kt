package com.example.data

import com.example.model.Academy
import com.example.model.AcademyMessage
import com.example.model.AcademyStory
import com.example.model.Achievement
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.BilingualText
import com.example.model.Coach
import com.example.model.Course
import com.example.model.CourseDiscipline
import com.example.model.Enrollment
import com.example.model.EnrollmentStatus
import com.example.model.FinancialTransaction
import com.example.model.LogoPreset
import com.example.model.Manager
import com.example.model.MonthlyFinancePoint
import com.example.model.ScheduleSession
import com.example.model.Student
import com.example.model.Subscription
import com.example.model.SubscriptionStatus
import com.example.model.TrainingGroup
import com.example.model.TransactionType
import com.example.model.User
import com.example.model.UserRole

object SampleAcademyData {

  const val YAVUZ27_CENTER_ID = "ctr_yavuz27_001"
  const val LEGACY_PRIMARY_CENTER_ID = "ctr_akademim_001"
  const val DEFAULT_CENTER_ID = YAVUZ27_CENTER_ID
  const val DEFAULT_MANAGER_USER_ID = "usr_mgr_001"
  const val DEFAULT_STUDENT_USER_ID = "usr_stu_001"
  const val DEFAULT_STUDENT_ID = "stu_001"
  const val DEFAULT_TODAY_ISO = "2026-12-04"

  private const val DAY_MS = 86_400_000L
  private const val BASE_NOW_MS = 1_796_370_000_000L

  val defaultProfile =
    Academy(
      centerId = DEFAULT_CENTER_ID,
      nameAr = "اكادميتي",
      nameTr = "Akademim",
      taglineAr = "انضباط، قوة، وروح رياضية",
      taglineTr = "Disiplin, Güç ve Spor Ahlakı",
      cityAr = "إسطنبول - باشاك شهير",
      cityTr = "İstanbul - Başakşehir",
      phone = "05324187790",
      currencySymbol = "₺",
      logoPreset = LogoPreset.EMBLEM_CREST,
      customLogoUri = null,
    )

  val users =
    listOf(
      User(
        userId = DEFAULT_MANAGER_USER_ID,
        centerId = DEFAULT_CENTER_ID,
        role = UserRole.MANAGER,
        displayName = BilingualText("مدير الأكاديمية", "Akademi Yöneticisi"),
        email = "manager@akademim.local",
        linkedEntityId = "mgr_001",
      ),
      User(
        userId = DEFAULT_STUDENT_USER_ID,
        centerId = DEFAULT_CENTER_ID,
        role = UserRole.STUDENT,
        displayName = BilingualText("طارق المنصور", "Tarık Mansur"),
        username = "10000000001",
        email = "tarik@akademim.local",
        linkedEntityId = DEFAULT_STUDENT_ID,
      ),
    )

  val managers =
    listOf(
      Manager(
        managerId = "mgr_001",
        userId = DEFAULT_MANAGER_USER_ID,
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("عبدالله السالم", "Abdullah Salem"),
        phone = "05324187790",
        title = BilingualText("مدير الأكاديمية", "Akademi Müdürü"),
      ),
    )

  val coaches =
    listOf(
      Coach(
        coachId = "cch_001",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("الكابتن سامي شاهين", "Antrenör Sami Şahin"),
        specialty = CourseDiscipline.KICKBOXING,
        phone = "05321011101",
      ),
      Coach(
        coachId = "cch_002",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("الكابتن مراد أوزتورك", "Antrenör Murat Öztürk"),
        specialty = CourseDiscipline.BOXING,
        phone = "05321011102",
      ),
      Coach(
        coachId = "cch_003",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("الكابتن أنس الحمصي", "Antrenör Enes Homsi"),
        specialty = CourseDiscipline.KIDS,
        phone = "05321011103",
      ),
      Coach(
        coachId = "cch_004",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("الكابتن ليلى دمير", "Antrenör Leyla Demir"),
        specialty = CourseDiscipline.KICKBOXING,
        phone = "05321011104",
      ),
    )

  val courses =
    listOf(
      Course(
        courseId = "crs_001",
        centerId = DEFAULT_CENTER_ID,
        title = BilingualText("كيك بوكسينغ متقدم", "İleri Kickboks"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = "cch_001",
        level = BilingualText("متوسط - متقدم", "Orta - İleri"),
        scheduleSummary = BilingualText("إثنين • أربعاء • جمعة | 19:00", "Pzt • Çar • Cum | 19:00"),
        capacity = 28,
        monthlyPrice = 2200,
        ageGroup = BilingualText("شباب وكبار", "Gençler ve Yetişkinler"),
        specializationId = "spec_${DEFAULT_CENTER_ID}_kickboxing",
        ageCategoryId = "age_${DEFAULT_CENTER_ID}_adults",
        startDateIso = "2026-10-01",
        endDateIso = "2027-06-30",
      ),
      Course(
        courseId = "crs_002",
        centerId = DEFAULT_CENTER_ID,
        title = BilingualText("الملاكمة الأولمبية", "Olimpik Boks"),
        discipline = CourseDiscipline.BOXING,
        coachId = "cch_002",
        level = BilingualText("جميع المستويات", "Tüm Seviyeler"),
        scheduleSummary = BilingualText("ثلاثاء • خميس • سبت | 18:30", "Sal • Per • Cmt | 18:30"),
        capacity = 22,
        monthlyPrice = 2000,
        ageGroup = BilingualText("شباب", "Gençler"),
        specializationId = "spec_${DEFAULT_CENTER_ID}_boxing",
        ageCategoryId = "age_${DEFAULT_CENTER_ID}_youth",
        startDateIso = "2026-10-01",
        endDateIso = "2027-06-30",
      ),
      Course(
        courseId = "crs_003",
        centerId = DEFAULT_CENTER_ID,
        title = BilingualText("أبطال الناشئين", "Genç Şampiyonlar"),
        discipline = CourseDiscipline.KIDS,
        coachId = "cch_003",
        level = BilingualText("الأعمار 8 - 15 سنة", "8 - 15 Yaş"),
        scheduleSummary = BilingualText("ثلاثاء • خميس • سبت | 16:30", "Sal • Per • Cmt | 16:30"),
        capacity = 24,
        monthlyPrice = 1650,
        ageGroup = BilingualText("ناشئين", "Gençler (9-15)"),
        specializationId = "spec_${DEFAULT_CENTER_ID}_kids",
        ageCategoryId = "age_${DEFAULT_CENTER_ID}_juniors",
        startDateIso = "2026-10-01",
        endDateIso = "2027-06-30",
      ),
      Course(
        courseId = "crs_004",
        centerId = DEFAULT_CENTER_ID,
        title = BilingualText("كيك بوكسينغ للسيدات", "Kadınlar Kickboks"),
        discipline = CourseDiscipline.KICKBOXING,
        coachId = "cch_004",
        level = BilingualText("مبتدئ - متوسط", "Başlangıç - Orta"),
        scheduleSummary = BilingualText("إثنين • أربعاء • سبت | 17:30", "Pzt • Çar • Cmt | 17:30"),
        capacity = 20,
        monthlyPrice = 2100,
        ageGroup = BilingualText("كبار", "Yetişkinler"),
        specializationId = "spec_${DEFAULT_CENTER_ID}_kickboxing",
        ageCategoryId = "age_${DEFAULT_CENTER_ID}_adults",
        startDateIso = "2026-10-01",
        endDateIso = "2027-06-30",
      ),
      Course(
        courseId = "crs_005",
        centerId = DEFAULT_CENTER_ID,
        title = BilingualText("اللياقة القتالية HIIT", "Dövüş Kondisyonu"),
        discipline = CourseDiscipline.CONDITIONING,
        coachId = "cch_001",
        level = BilingualText("مفتوح للجميع", "Herkese Açık"),
        scheduleSummary = BilingualText("أحد • أربعاء | 20:30", "Paz • Çar | 20:30"),
        capacity = 20,
        monthlyPrice = 1800,
        ageGroup = BilingualText("جميع الأعمار", "Tüm Yaşlar"),
        specializationId = "spec_${DEFAULT_CENTER_ID}_conditioning",
        ageCategoryId = "age_${DEFAULT_CENTER_ID}_all",
        startDateIso = "2026-10-01",
        endDateIso = "2027-06-30",
      ),
    )

  val groups =
    listOf(
      TrainingGroup(
        groupId = "grp_001",
        centerId = DEFAULT_CENTER_ID,
        courseId = "crs_001",
        coachId = "cch_001",
        name = BilingualText("المجموعة المسائية A", "Akşam Grubu A"),
        scheduleSummary = BilingualText("إثنين • أربعاء • جمعة | 19:00", "Pzt • Çar • Cum | 19:00"),
        capacity = 28,
      ),
      TrainingGroup(
        groupId = "grp_002",
        centerId = DEFAULT_CENTER_ID,
        courseId = "crs_002",
        coachId = "cch_002",
        name = BilingualText("مجموعة الملاكمة A", "Boks Grubu A"),
        scheduleSummary = BilingualText("ثلاثاء • خميس • سبت | 18:30", "Sal • Per • Cmt | 18:30"),
        capacity = 22,
      ),
      TrainingGroup(
        groupId = "grp_003",
        centerId = DEFAULT_CENTER_ID,
        courseId = "crs_003",
        coachId = "cch_003",
        name = BilingualText("ناشئين - الفترة الأولى", "Gençler 1. Grup"),
        scheduleSummary = BilingualText("ثلاثاء • خميس • سبت | 16:30", "Sal • Per • Cmt | 16:30"),
        capacity = 24,
      ),
      TrainingGroup(
        groupId = "grp_004",
        centerId = DEFAULT_CENTER_ID,
        courseId = "crs_004",
        coachId = "cch_004",
        name = BilingualText("مجموعة السيدات", "Kadınlar Grubu"),
        scheduleSummary = BilingualText("إثنين • أربعاء • سبت | 17:30", "Pzt • Çar • Cmt | 17:30"),
        capacity = 20,
      ),
      TrainingGroup(
        groupId = "grp_005",
        centerId = DEFAULT_CENTER_ID,
        courseId = "crs_005",
        coachId = "cch_001",
        name = BilingualText("لياقة مسائية", "Akşam Kondisyon"),
        scheduleSummary = BilingualText("أحد • أربعاء | 20:30", "Paz • Çar | 20:30"),
        capacity = 20,
      ),
    )

  val students =
    listOf(
      Student(
        studentId = DEFAULT_STUDENT_ID,
        centerId = DEFAULT_CENTER_ID,
        userId = DEFAULT_STUDENT_USER_ID,
        name = BilingualText("طارق المنصور", "Tarık Mansur"),
        fatherName = "أحمد المنصور",
        motherName = "سلمى العلي",
        birthDateIso = "2004-05-14",
        gender = com.example.model.StudentGender.MALE,
        nationalId = "10000000001",
        nationality = "سوري",
        phone = "05352104412",
        country = "تركيا",
        city = "إسطنبول",
        district = "باشاك شهير",
        streetAddress = "شارع الحرية 14",
        emergencyContactName = "أحمد المنصور",
        emergencyContactPhone = "05324180001",
        age = 22,
        beltOrLevel = BilingualText("الحزام الأزرق", "Mavi Kuşak"),
        primaryCoachId = "cch_001",
        trainingStartDateIso = "2026-10-01",
        attendanceRate = 94,
      ),
      Student(
        studentId = "stu_002",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("يوسف كمال", "Yusuf Kemal"),
        fatherName = "كمال الديري",
        motherName = "نادية حسن",
        birthDateIso = "2007-03-19",
        gender = com.example.model.StudentGender.MALE,
        nationalId = "10000000002",
        nationality = "تركي",
        phone = "05418891903",
        country = "تركيا",
        city = "إسطنبول",
        district = "الفاتح",
        streetAddress = "شارع الوطن 8",
        emergencyContactName = "كمال الديري",
        emergencyContactPhone = "05418890002",
        age = 19,
        beltOrLevel = BilingualText("ملاكم هاوٍ - فئة B", "Amatör Boks - B Sınıfı"),
        primaryCoachId = "cch_002",
        trainingStartDateIso = "2026-10-15",
        attendanceRate = 89,
      ),
      Student(
        studentId = "stu_003",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("سارة الحسن", "Sara Hasan"),
        fatherName = "خالد الحسن",
        motherName = "أمينة سالم",
        birthDateIso = "2002-08-22",
        gender = com.example.model.StudentGender.FEMALE,
        nationalId = "10000000003",
        nationality = "أردنية",
        phone = "05387423381",
        country = "تركيا",
        city = "إسطنبول",
        district = "باشاك شهير",
        streetAddress = "مجمع الشرق 5",
        emergencyContactName = "خالد الحسن",
        emergencyContactPhone = "05387420003",
        age = 24,
        beltOrLevel = BilingualText("الحزام البني", "Kahverengi Kuşak"),
        primaryCoachId = "cch_004",
        trainingStartDateIso = "2026-09-10",
        attendanceRate = 96,
      ),
      Student(
        studentId = "stu_004",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("عمر الفاروق", "Ömer Faruk"),
        fatherName = "مصطفى الفاروق",
        motherName = "هدى محمود",
        birthDateIso = "2014-07-08",
        gender = com.example.model.StudentGender.MALE,
        nationalId = "10000000004",
        nationality = "تركي",
        phone = "05306119027",
        country = "تركيا",
        city = "إسطنبول",
        district = "أسنيورت",
        streetAddress = "شارع النصر 3",
        guardianName = "مصطفى الفاروق",
        guardianRelation = com.example.model.GuardianRelation.FATHER,
        guardianPhone = "05306119027",
        emergencyContactName = "مصطفى الفاروق",
        emergencyContactPhone = "05306119027",
        guardianConsentConfirmed = true,
        age = 12,
        beltOrLevel = BilingualText("الحزام البرتقالي", "Turuncu Kuşak"),
        primaryCoachId = "cch_003",
        trainingStartDateIso = "2026-10-20",
        attendanceRate = 91,
      ),
      Student(
        studentId = "stu_005",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("مراد يلماز", "Murat Yılmaz"),
        fatherName = "أورهان يلماز",
        motherName = "عائشة يلماز",
        birthDateIso = "1999-11-02",
        gender = com.example.model.StudentGender.MALE,
        nationalId = "10000000005",
        nationality = "تركي",
        phone = "05339045164",
        country = "تركيا",
        city = "إسطنبول",
        district = "أفجلار",
        streetAddress = "شارع الساحل 19",
        emergencyContactName = "أورهان يلماز",
        emergencyContactPhone = "05339040005",
        age = 27,
        beltOrLevel = BilingualText("المستوى المتوسط", "Orta Seviye"),
        primaryCoachId = "cch_002",
        trainingStartDateIso = "2026-11-01",
        attendanceRate = 84,
      ),
      Student(
        studentId = "stu_006",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("كريم العلي", "Kerim Ali"),
        fatherName = "ياسين العلي",
        motherName = "زهرة إبراهيم",
        birthDateIso = "2001-04-11",
        gender = com.example.model.StudentGender.MALE,
        nationalId = "10000000006",
        nationality = "عراقي",
        phone = "05443120875",
        country = "تركيا",
        city = "إسطنبول",
        district = "كوتشوك تشكمجة",
        streetAddress = "شارع الأندلس 9",
        emergencyContactName = "ياسين العلي",
        emergencyContactPhone = "05443120006",
        age = 25,
        beltOrLevel = BilingualText("لياقة وتأهيل", "Kondisyon Grubu"),
        primaryCoachId = "cch_001",
        trainingStartDateIso = "2026-11-05",
        attendanceRate = 78,
      ),
      Student(
        studentId = "stu_007",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("زينب أرسلان", "Zeynep Arslan"),
        fatherName = "إبراهيم أرسلان",
        motherName = "فاطمة أرسلان",
        birthDateIso = "2005-09-17",
        gender = com.example.model.StudentGender.FEMALE,
        nationalId = "10000000007",
        nationality = "تركية",
        phone = "05364557219",
        country = "تركيا",
        city = "إسطنبول",
        district = "باشاك شهير",
        streetAddress = "شارع السلام 21",
        emergencyContactName = "إبراهيم أرسلان",
        emergencyContactPhone = "05364550007",
        age = 21,
        beltOrLevel = BilingualText("الحزام الأخضر", "Yeşil Kuşak"),
        primaryCoachId = "cch_001",
        trainingStartDateIso = "2026-11-10",
        attendanceRate = 92,
      ),
      Student(
        studentId = "stu_008",
        centerId = DEFAULT_CENTER_ID,
        name = BilingualText("حمزة الديري", "Hamza Deyri"),
        fatherName = "بسام الديري",
        motherName = "ريم الصالح",
        birthDateIso = "2010-02-28",
        gender = com.example.model.StudentGender.MALE,
        nationalId = "10000000008",
        nationality = "سوري",
        phone = "05391186450",
        country = "تركيا",
        city = "إسطنبول",
        district = "باغجلار",
        streetAddress = "شارع الاستقلال 6",
        guardianName = "بسام الديري",
        guardianRelation = com.example.model.GuardianRelation.FATHER,
        guardianPhone = "05391186450",
        emergencyContactName = "بسام الديري",
        emergencyContactPhone = "05391186450",
        guardianConsentConfirmed = true,
        age = 16,
        beltOrLevel = BilingualText("الحزام الأزرق", "Mavi Kuşak"),
        primaryCoachId = "cch_003",
        trainingStartDateIso = "2026-09-20",
        attendanceRate = 72,
      ),
    )

  val enrollments =
    listOf(
      Enrollment("enr_001", DEFAULT_CENTER_ID, "stu_001", "crs_001", "grp_001", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 30 * DAY_MS),
      Enrollment("enr_001b", DEFAULT_CENTER_ID, "stu_001", "crs_002", "grp_002", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 60 * DAY_MS),
      Enrollment("enr_002", DEFAULT_CENTER_ID, "stu_002", "crs_002", "grp_002", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 45 * DAY_MS),
      Enrollment("enr_003", DEFAULT_CENTER_ID, "stu_003", "crs_004", "grp_004", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 50 * DAY_MS),
      Enrollment("enr_004", DEFAULT_CENTER_ID, "stu_004", "crs_003", "grp_003", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 40 * DAY_MS),
      Enrollment("enr_005", DEFAULT_CENTER_ID, "stu_005", "crs_002", "grp_002", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 25 * DAY_MS),
      Enrollment("enr_006", DEFAULT_CENTER_ID, "stu_006", "crs_005", "grp_005", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 28 * DAY_MS),
      Enrollment("enr_007", DEFAULT_CENTER_ID, "stu_007", "crs_001", "grp_001", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 15 * DAY_MS),
      Enrollment("enr_008", DEFAULT_CENTER_ID, "stu_008", "crs_003", "grp_003", EnrollmentStatus.ACTIVE, BASE_NOW_MS - 70 * DAY_MS),
    )

  val subscriptions =
    listOf(
      Subscription(
        subscriptionId = "sub_001",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_001",
        courseId = "crs_001",
        enrollmentId = "enr_001",
        planTitle = BilingualText("اشتراك شهري - كيك بوكسينغ متقدم", "Aylık Üyelik - İleri Kickboks"),
        amount = 2200,
        paidAmount = 2200,
        remainingAmount = 0,
        startDateIso = "2026-11-28",
        endDateIso = "2026-12-28",
        startDateEpochMs = BASE_NOW_MS - 6 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS + 24 * DAY_MS,
        daysRemaining = 24,
        status = SubscriptionStatus.ACTIVE,
        studentNameSnapshot = BilingualText("طارق المنصور", "Tarık Mansur"),
      ),
      Subscription(
        subscriptionId = "sub_001b",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_001",
        courseId = "crs_002",
        enrollmentId = "enr_001b",
        planTitle = BilingualText("اشتراك شهري - الملاكمة الأولمبية", "Aylık Üyelik - Olimpik Boks"),
        amount = 2000,
        paidAmount = 1200,
        remainingAmount = 800,
        startDateIso = "2026-11-24",
        endDateIso = "2026-12-24",
        startDateEpochMs = BASE_NOW_MS - 10 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS + 20 * DAY_MS,
        daysRemaining = 20,
        status = SubscriptionStatus.ACTIVE,
        studentNameSnapshot = BilingualText("طارق المنصور", "Tarık Mansur"),
      ),
      Subscription(
        subscriptionId = "sub_002",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_002",
        courseId = "crs_002",
        enrollmentId = "enr_002",
        planTitle = BilingualText("اشتراك شهري - الملاكمة الأولمبية", "Aylık Üyelik - Olimpik Boks"),
        amount = 2000,
        paidAmount = 2000,
        remainingAmount = 0,
        startDateEpochMs = BASE_NOW_MS - 27 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS + 3 * DAY_MS,
        daysRemaining = 3,
        status = SubscriptionStatus.EXPIRING_SOON,
        studentNameSnapshot = BilingualText("يوسف كمال", "Yusuf Kemal"),
        legacyPaidOffset = 2000,
      ),
      Subscription(
        subscriptionId = "sub_003",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_003",
        courseId = "crs_004",
        enrollmentId = "enr_003",
        planTitle = BilingualText("اشتراك شهري - كيك بوكسينغ للسيدات", "Aylık Üyelik - Kadınlar Kickboks"),
        amount = 2100,
        paidAmount = 2100,
        remainingAmount = 0,
        startDateEpochMs = BASE_NOW_MS - 11 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS + 19 * DAY_MS,
        daysRemaining = 19,
        status = SubscriptionStatus.ACTIVE,
        studentNameSnapshot = BilingualText("سارة الحسن", "Sara Hasan"),
      ),
      Subscription(
        subscriptionId = "sub_004",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_004",
        courseId = "crs_003",
        enrollmentId = "enr_004",
        planTitle = BilingualText("اشتراك شهري - أبطال الناشئين", "Aylık Üyelik - Genç Şampiyonlar"),
        amount = 1650,
        paidAmount = 1650,
        remainingAmount = 0,
        startDateEpochMs = BASE_NOW_MS - 25 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS + 5 * DAY_MS,
        daysRemaining = 5,
        status = SubscriptionStatus.EXPIRING_SOON,
        studentNameSnapshot = BilingualText("عمر الفاروق", "Ömer Faruk"),
        legacyPaidOffset = 1650,
      ),
      Subscription(
        subscriptionId = "sub_005",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_005",
        courseId = "crs_002",
        enrollmentId = "enr_005",
        planTitle = BilingualText("اشتراك شهري - الملاكمة الأولمبية", "Aylık Üyelik - Olimpik Boks"),
        amount = 2000,
        paidAmount = 2000,
        remainingAmount = 0,
        startDateEpochMs = BASE_NOW_MS - 16 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS + 14 * DAY_MS,
        daysRemaining = 14,
        status = SubscriptionStatus.ACTIVE,
        studentNameSnapshot = BilingualText("مراد يلماز", "Murat Yılmaz"),
        legacyPaidOffset = 2000,
      ),
      Subscription(
        subscriptionId = "sub_006",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_006",
        courseId = "crs_005",
        enrollmentId = "enr_006",
        planTitle = BilingualText("اشتراك شهري - اللياقة القتالية HIIT", "Aylık Üyelik - Dövüş Kondisyonu"),
        amount = 1800,
        paidAmount = 1800,
        remainingAmount = 0,
        startDateEpochMs = BASE_NOW_MS - 28 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS + 2 * DAY_MS,
        daysRemaining = 2,
        status = SubscriptionStatus.EXPIRING_SOON,
        studentNameSnapshot = BilingualText("كريم العلي", "Kerim Ali"),
        legacyPaidOffset = 1800,
      ),
      Subscription(
        subscriptionId = "sub_007",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_007",
        courseId = "crs_001",
        enrollmentId = "enr_007",
        planTitle = BilingualText("اشتراك شهري - كيك بوكسينغ متقدم", "Aylık Üyelik - İleri Kickboks"),
        amount = 2200,
        paidAmount = 2200,
        remainingAmount = 0,
        startDateEpochMs = BASE_NOW_MS - 2 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS + 28 * DAY_MS,
        daysRemaining = 28,
        status = SubscriptionStatus.ACTIVE,
        studentNameSnapshot = BilingualText("زينب أرسلان", "Zeynep Arslan"),
        legacyPaidOffset = 2200,
      ),
      Subscription(
        subscriptionId = "sub_008",
        centerId = DEFAULT_CENTER_ID,
        studentId = "stu_008",
        courseId = "crs_003",
        enrollmentId = "enr_008",
        planTitle = BilingualText("اشتراك شهري - أبطال الناشئين", "Aylık Üyelik - Genç Şampiyonlar"),
        amount = 1650,
        paidAmount = 1650,
        remainingAmount = 0,
        startDateEpochMs = BASE_NOW_MS - 31 * DAY_MS,
        endDateEpochMs = BASE_NOW_MS - DAY_MS,
        daysRemaining = 0,
        status = SubscriptionStatus.EXPIRED,
        studentNameSnapshot = BilingualText("حمزة الديري", "Hamza Deyri"),
        legacyPaidOffset = 1650,
      ),
    )

  val scheduleSessions =
    listOf(
      ScheduleSession("ses_001", DEFAULT_CENTER_ID, "crs_004", "grp_004", "cch_004", 0, "17:30 - 18:45", BilingualText("القاعة B - الحلبة الفرعية", "Salon B - Yan Ring")),
      ScheduleSession("ses_002", DEFAULT_CENTER_ID, "crs_001", "grp_001", "cch_001", 0, "19:00 - 20:30", BilingualText("القاعة A - الحلبة الرئيسية", "Salon A - Ana Ring")),
      ScheduleSession("ses_003", DEFAULT_CENTER_ID, "crs_003", "grp_003", "cch_003", 1, "16:30 - 17:45", BilingualText("القاعة B - البساط الأزرق", "Salon B - Mavi Minder")),
      ScheduleSession("ses_004", DEFAULT_CENTER_ID, "crs_002", "grp_002", "cch_002", 1, "18:30 - 20:00", BilingualText("القاعة A - الحلبة الرئيسية", "Salon A - Ana Ring")),
      ScheduleSession("ses_005", DEFAULT_CENTER_ID, "crs_001", "grp_001", "cch_001", 2, "19:00 - 20:30", BilingualText("القاعة A - الحلبة الرئيسية", "Salon A - Ana Ring")),
      ScheduleSession("ses_006", DEFAULT_CENTER_ID, "crs_005", "grp_005", "cch_001", 2, "20:30 - 21:30", BilingualText("منطقة الأكياس", "Kum Torbası Alanı")),
      ScheduleSession("ses_007", DEFAULT_CENTER_ID, "crs_002", "grp_002", "cch_002", 3, "18:30 - 20:00", BilingualText("القاعة A - الحلبة الرئيسية", "Salon A - Ana Ring")),
      ScheduleSession("ses_008", DEFAULT_CENTER_ID, "crs_001", "grp_001", "cch_001", 4, "19:00 - 20:30", BilingualText("الحلبة الرئيسية", "Ana Ring")),
      ScheduleSession("ses_009", DEFAULT_CENTER_ID, "crs_002", "grp_002", "cch_002", 5, "15:00 - 16:30", BilingualText("القاعة A و B", "Salon A & B")),
    )

  val todayAttendance =
    listOf(
      AttendanceRecord("att_001", DEFAULT_CENTER_ID, "stu_001", "crs_001", "ses_002", DEFAULT_TODAY_ISO, AttendanceStatus.PRESENT, "18:52", null, BilingualText("طارق المنصور", "Tarık Mansur"), BilingualText("كيك بوكسينغ متقدم", "İleri Kickboks")),
      AttendanceRecord("att_002", DEFAULT_CENTER_ID, "stu_002", "crs_002", "ses_004", DEFAULT_TODAY_ISO, AttendanceStatus.LATE, "18:44", null, BilingualText("يوسف كمال", "Yusuf Kemal"), BilingualText("الملاكمة الأولمبية", "Olimpik Boks")),
      AttendanceRecord("att_003", DEFAULT_CENTER_ID, "stu_003", "crs_004", "ses_001", DEFAULT_TODAY_ISO, AttendanceStatus.PRESENT, "17:25", null, BilingualText("سارة الحسن", "Sara Hasan"), BilingualText("كيك بوكسينغ للسيدات", "Kadınlar Kickboks")),
      AttendanceRecord("att_004", DEFAULT_CENTER_ID, "stu_004", "crs_003", "ses_003", DEFAULT_TODAY_ISO, AttendanceStatus.PRESENT, "16:22", null, BilingualText("عمر الفاروق", "Ömer Faruk"), BilingualText("أبطال الناشئين", "Genç Şampiyonlar")),
      AttendanceRecord("att_005", DEFAULT_CENTER_ID, "stu_005", "crs_002", "ses_004", DEFAULT_TODAY_ISO, AttendanceStatus.ABSENT, "--:--", null, BilingualText("مراد يلماز", "Murat Yılmaz"), BilingualText("الملاكمة الأولمبية", "Olimpik Boks")),
      AttendanceRecord("att_006", DEFAULT_CENTER_ID, "stu_006", "crs_005", "ses_006", DEFAULT_TODAY_ISO, AttendanceStatus.LATE, "20:39", null, BilingualText("كريم العلي", "Kerim Ali"), BilingualText("اللياقة القتالية HIIT", "Dövüş Kondisyonu")),
      AttendanceRecord("att_007", DEFAULT_CENTER_ID, "stu_007", "crs_001", "ses_002", DEFAULT_TODAY_ISO, AttendanceStatus.PRESENT, "18:56", null, BilingualText("زينب أرسلان", "Zeynep Arslan"), BilingualText("كيك بوكسينغ متقدم", "İleri Kickboks")),
      AttendanceRecord("att_008", DEFAULT_CENTER_ID, "stu_008", "crs_003", "ses_003", DEFAULT_TODAY_ISO, AttendanceStatus.ABSENT, "--:--", null, BilingualText("حمزة الديري", "Hamza Deyri"), BilingualText("أبطال الناشئين", "Genç Şampiyonlar")),
    )

  val transactions =
    listOf(
      FinancialTransaction("fin_001", DEFAULT_CENTER_ID, "stu_001", "sub_001", "crs_001", "enr_001", BilingualText("اشتراك شهري - طارق المنصور", "Aylık Üyelik - Tarık Mansur"), BilingualText("اشتراكات الطلاب", "Üyelik Geliri"), TransactionType.INCOME, com.example.model.TransactionStatus.RECEIVED, 2200, BilingualText(DEFAULT_TODAY_ISO, DEFAULT_TODAY_ISO), DEFAULT_TODAY_ISO, BASE_NOW_MS - 3600_000L, BASE_NOW_MS - 3600_000L, BilingualText("طارق المنصور", "Tarık Mansur"), "₺", com.example.model.PaymentMethod.CASH),
      FinancialTransaction("fin_001b", DEFAULT_CENTER_ID, "stu_001", "sub_001b", "crs_002", "enr_001b", BilingualText("دفعة أولى - الملاكمة الأولمبية - طارق المنصور", "Ön Ödeme - Olimpik Boks - Tarık Mansur"), BilingualText("اشتراكات الطلاب", "Üyelik Geliri"), TransactionType.INCOME, com.example.model.TransactionStatus.RECEIVED, 1200, BilingualText("2026-11-24", "2026-11-24"), "2026-11-24", BASE_NOW_MS - 10 * DAY_MS, BASE_NOW_MS - 10 * DAY_MS, BilingualText("طارق المنصور", "Tarık Mansur"), "₺", com.example.model.PaymentMethod.CARD),
      FinancialTransaction("fin_002", DEFAULT_CENTER_ID, "stu_003", "sub_003", "crs_004", "enr_003", BilingualText("اشتراك شهري - سارة الحسن", "Aylık Üyelik - Sara Hasan"), BilingualText("اشتراكات الطلاب", "Üyelik Geliri"), TransactionType.INCOME, com.example.model.TransactionStatus.RECEIVED, 2100, BilingualText(DEFAULT_TODAY_ISO, DEFAULT_TODAY_ISO), DEFAULT_TODAY_ISO, BASE_NOW_MS - 7200_000L, BASE_NOW_MS - 7200_000L, BilingualText("سارة الحسن", "Sara Hasan"), "₺", com.example.model.PaymentMethod.CASH),
      FinancialTransaction("fin_003", DEFAULT_CENTER_ID, null, null, null, null, BilingualText("شراء قفازات وواقيات ساق", "Eldiven ve Kaval Koruyucu Alımı"), BilingualText("تجهيزات رياضية", "Ekipman Gideri"), TransactionType.EXPENSE, com.example.model.TransactionStatus.RECEIVED, 6400, BilingualText("2026-12-03", "2026-12-03"), "2026-12-03", BASE_NOW_MS - DAY_MS, BASE_NOW_MS - DAY_MS, null, "₺", com.example.model.PaymentMethod.BANK_TRANSFER),
      FinancialTransaction("fin_004", DEFAULT_CENTER_ID, null, null, null, null, BilingualText("دفعة تجديد مجموعة الناشئين (8 طلاب)", "Gençler Grubu Yenileme (8 Öğrenci)"), BilingualText("اشتراكات الطلاب", "Üyelik Geliri"), TransactionType.INCOME, com.example.model.TransactionStatus.RECEIVED, 13200, BilingualText("2026-12-02", "2026-12-02"), "2026-12-02", BASE_NOW_MS - 2 * DAY_MS, BASE_NOW_MS - 2 * DAY_MS, null, "₺", com.example.model.PaymentMethod.CASH),
      FinancialTransaction("fin_005", DEFAULT_CENTER_ID, null, null, null, null, BilingualText("إيجار القاعة وصيانة الحلبة", "Salon Kirası ve Ring Bakımı"), BilingualText("تشغيل وصيانة", "Operasyon Gideri"), TransactionType.EXPENSE, com.example.model.TransactionStatus.RECEIVED, 14500, BilingualText("2026-11-30", "2026-11-30"), "2026-11-30", BASE_NOW_MS - 4 * DAY_MS, BASE_NOW_MS - 4 * DAY_MS, null, "₺", com.example.model.PaymentMethod.BANK_TRANSFER),
      FinancialTransaction("fin_006", DEFAULT_CENTER_ID, null, null, null, null, BilingualText("رسوم دورة الملاكمة الأولمبية", "Olimpik Boks Kayıtları"), BilingualText("اشتراكات الكورسات", "Kurs Geliri"), TransactionType.INCOME, com.example.model.TransactionStatus.RECEIVED, 28500, BilingualText("2026-11-29", "2026-11-29"), "2026-11-29", BASE_NOW_MS - 5 * DAY_MS, BASE_NOW_MS - 5 * DAY_MS, null, "₺", com.example.model.PaymentMethod.BANK_TRANSFER),
    )

  val monthlyFinance =
    listOf(
      MonthlyFinancePoint(BilingualText("يوليو", "Tem"), 38000, 19000),
      MonthlyFinancePoint(BilingualText("أغسطس", "Ağu"), 42500, 21000),
      MonthlyFinancePoint(BilingualText("سبتمبر", "Eyl"), 46000, 22400),
      MonthlyFinancePoint(BilingualText("أكتوبر", "Eki"), 49500, 20800),
      MonthlyFinancePoint(BilingualText("نوفمبر", "Kas"), 52000, 23100),
      MonthlyFinancePoint(BilingualText("ديسمبر", "Ara"), 46000, 20900),
    )

  val messages =
    listOf(
      AcademyMessage("msg_001", DEFAULT_CENTER_ID, BilingualText("إدارة الأكاديمية", "Akademi Yönetimi"), BilingualText("إعلان رسمي", "Resmi Duyuru"), BilingualText("موعد اختبار الأحزمة الشهري", "Aylık Kuşak Sınavı Tarihi"), BilingualText("يُقام اختبار الترقية للأحزمة يوم السبت القادم الساعة 14:00 في القاعة الرئيسية.", "Kuşak terfi sınavı önümüzdeki Cumartesi saat 14:00'te Ana Salon'da yapılacaktır."), BilingualText("منذ ساعة", "1 sa önce"), isAnnouncement = true, unread = true),
      AcademyMessage("msg_002", DEFAULT_CENTER_ID, BilingualText("الكابتن سامي شاهين", "Antrenör Sami Şahin"), BilingualText("المدرب الرئيسي", "Baş Antrenör"), BilingualText("تجهيز واقي الأسنان لحصة السبارينغ", "Sparring Dersi İçin Dişlik Hatırlatması"), BilingualText("يرجى من جميع متدربي المستوى المتقدم إحضار واقي الأسنان وأربطة اليد اليوم.", "İleri seviye tüm sporcuların bugünkü derse dişlik ve bandaj getirmesini rica ederiz."), BilingualText("منذ 3 ساعات", "3 sa önce"), isAnnouncement = false, unread = true),
      AcademyMessage("msg_003", DEFAULT_CENTER_ID, BilingualText("ولي أمر عمر الفاروق", "Ömer Faruk Velisi"), BilingualText("طالب / ولي أمر", "Öğrenci / Veli"), BilingualText("تغيير موعد الحصة هذا الخميس", "Bu Perşembe Ders Saati Değişikliği"), BilingualText("هل يمكننا حضور حصة السبت بدلاً من الخميس بسبب اختبار المدرسة؟", "Okul sınavı nedeniyle Perşembe yerine Cumartesi dersine katılabilir miyiz?"), BilingualText("أمس", "Dün"), isAnnouncement = false, unread = false),
    )

  val achievements =
    listOf(
      Achievement("ach_001", DEFAULT_CENTER_ID, "stu_001", BilingualText("ذهبية بطولة إسطنبول المفتوحة", "İstanbul Açık Kickboks Altın Madalya"), BilingualText("طارق المنصور • وزن 71 كغ", "Tarık Mansur • 71 kg"), BilingualText("فوز مستحق بعد 3 نزالات قوية في فئة الكيك لايت.", "Kick Light kategorisinde 3 güçlü maçın ardından birincilik."), BilingualText("نوفمبر 2026", "Kasım 2026"), CourseDiscipline.KICKBOXING, isStudentEarned = true),
      Achievement("ach_002", DEFAULT_CENTER_ID, "stu_001", BilingualText("ترقية الحزام الأزرق المعتمد", "Onaylı Mavi Kuşak Terfisi"), BilingualText("طارق المنصور", "Tarık Mansur"), BilingualText("اجتياز اختبارات التكنيك واللياقة بنسبة 95%.", "Teknik ve kondisyon sınavlarını %95 başarı ile tamamladı."), BilingualText("أكتوبر 2026", "Ekim 2026"), CourseDiscipline.KICKBOXING, isStudentEarned = true),
      Achievement("ach_003", DEFAULT_CENTER_ID, "stu_003", BilingualText("أفضل التزام تدريبي للشهر", "Ayın En İstikrarlı Sporcusu"), BilingualText("سارة الحسن", "Sara Hasan"), BilingualText("حضور 22 حصة متتالية دون غياب أو تأخير.", "Devamsızlık ve gecikme olmadan art arda 22 antrenman."), BilingualText("ديسمبر 2026", "Aralık 2026"), CourseDiscipline.KICKBOXING, isStudentEarned = false),
      Achievement("ach_004", DEFAULT_CENTER_ID, null, BilingualText("كأس الناشئين للملاكمة", "Gençler Boks Kupası"), BilingualText("فريق الناشئين بالأكاديمية", "Akademi Gençler Takımı"), BilingualText("المركز الثاني على مستوى المنطقة في الملاكمة الأولمبية.", "Olimpik boks bölge şampiyonasında takım ikinciliği."), BilingualText("سبتمبر 2026", "Eylül 2026"), CourseDiscipline.BOXING, isStudentEarned = false),
    )

  val stories =
    listOf(
      AcademyStory("str_001", DEFAULT_CENTER_ID, BilingualText("معسكر الإعداد الشتوي 2026", "2026 Kış Hazırlık Kampı"), BilingualText("تطوير السرعة والتكنيك الدفاعي", "Hız ve Savunma Tekniği Gelişimi"), BilingualText("شارك 28 بطلاً من أكاديميتنا في معسكر مكثف لمدة ثلاثة أيام شمل تدريبات الظل، العمل على الأكياس، وتحليل الأداء بالفيديو مع طاقم التدريب.", "Akademimizden 28 sporcu; gölge boksu, kum torbası kondisyonu ve video teknik analizini içeren üç günlük yoğun kampa katıldı."), BilingualText("معسكر تدريبي", "Antrenman Kampı"), BilingualText("قبل يومين", "2 gün önce"), useGymHeroImage = true),
      AcademyStory("str_002", DEFAULT_CENTER_ID, BilingualText("أمسية السبارينغ الودية", "Dostluk Sparring Gecesi"), BilingualText("روح رياضية عالية وتبادل خبرات", "Yüksek Spor Ahlakı ve Deneyim Paylaşımı"), BilingualText("استضافت حلبة الأكاديمية لقاءً ودياً بين فريقي الملاكمة والكيك بوكسينغ وسط حضور الأهالي والمدربين وبأعلى معايير السلامة.", "Akademi ringimiz, veliler ve antrenörlerin katılımıyla en yüksek güvenlik standartlarında boks ve kickboks takımlarının dostluk maçına ev sahipliği yaptı."), BilingualText("أجواء الحلبة", "Ring Atmosferi"), BilingualText("الأسبوع الماضي", "Geçen Hafta"), useGymHeroImage = false),
      AcademyStory("str_003", DEFAULT_CENTER_ID, BilingualText("تطوير قاعة الأكياس الجديدة", "Yeni Kum Torbası Alanı"), BilingualText("بيئة هادئة ومنظمة للتمرين", "Düzenli ve Ferah Antrenman Ortamı"), BilingualText("تمت إضافة 10 أكياس ملاكمة احترافية جديدة وأرضيات تاتامي مخصصة لراحة المفاصل أثناء التمارين اليومية.", "Günlük antrenmanlarda eklem sağlığı için 10 yeni profesyonel kum torbası ve özel tatami zemin alanı hizmete açıldı."), BilingualText("تطوير الأكاديمية", "Tesis Yenileme"), BilingualText("منذ أسبوعين", "2 hafta önce"), useGymHeroImage = true),
    )

  val weeklyAttendanceTrend =
    listOf(
      BilingualText("الإثنين", "Pzt") to 88,
      BilingualText("الثلاثاء", "Sal") to 92,
      BilingualText("الأربعاء", "Çar") to 85,
      BilingualText("الخميس", "Per") to 90,
      BilingualText("الجمعة", "Cum") to 94,
      BilingualText("السبت", "Cmt") to 81,
    )

  fun specializationIdFor(centerId: String, discipline: CourseDiscipline): String =
    when (discipline) {
      CourseDiscipline.KICKBOXING -> "spec_${centerId}_kickboxing"
      CourseDiscipline.BOXING -> "spec_${centerId}_boxing"
      CourseDiscipline.KIDS -> "spec_${centerId}_kids"
      CourseDiscipline.CONDITIONING -> "spec_${centerId}_conditioning"
    }

  fun defaultSpecializations(centerId: String = DEFAULT_CENTER_ID): List<com.example.model.Specialization> =
    listOf(
      com.example.model.Specialization(
        specializationId = "spec_${centerId}_kickboxing",
        centerId = centerId,
        name = BilingualText("كيك بوكسينغ", "Kickboks"),
        legacyDiscipline = CourseDiscipline.KICKBOXING,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
      com.example.model.Specialization(
        specializationId = "spec_${centerId}_boxing",
        centerId = centerId,
        name = BilingualText("ملاكمة", "Boks"),
        legacyDiscipline = CourseDiscipline.BOXING,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
      com.example.model.Specialization(
        specializationId = "spec_${centerId}_kids",
        centerId = centerId,
        name = BilingualText("ناشئين وفنون قتالية", "Gençler ve Dövüş Sanatları"),
        legacyDiscipline = CourseDiscipline.KIDS,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
      com.example.model.Specialization(
        specializationId = "spec_${centerId}_conditioning",
        centerId = centerId,
        name = BilingualText("لياقة بدنية وقتالية", "Kondisyon ve Fitness"),
        legacyDiscipline = CourseDiscipline.CONDITIONING,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
    )

  fun defaultCoachSpecializationLinks(centerId: String = DEFAULT_CENTER_ID): List<com.example.model.CoachSpecializationLink> =
    listOf(
      com.example.model.CoachSpecializationLink(centerId, "cch_001", "spec_${centerId}_kickboxing", BASE_NOW_MS),
      com.example.model.CoachSpecializationLink(centerId, "cch_001", "spec_${centerId}_conditioning", BASE_NOW_MS),
      com.example.model.CoachSpecializationLink(centerId, "cch_002", "spec_${centerId}_boxing", BASE_NOW_MS),
      com.example.model.CoachSpecializationLink(centerId, "cch_003", "spec_${centerId}_kids", BASE_NOW_MS),
      com.example.model.CoachSpecializationLink(centerId, "cch_004", "spec_${centerId}_kickboxing", BASE_NOW_MS),
    )

  fun defaultAgeCategories(centerId: String = DEFAULT_CENTER_ID): List<com.example.model.AgeCategory> =
    listOf(
      com.example.model.AgeCategory(
        ageCategoryId = "age_${centerId}_kids",
        centerId = centerId,
        name = BilingualText("أطفال (5-9)", "Çocuklar (5-9)"),
        minAge = 5,
        maxAge = 9,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
      com.example.model.AgeCategory(
        ageCategoryId = "age_${centerId}_juniors",
        centerId = centerId,
        name = BilingualText("ناشئين (10-15)", "Yıldızlar (10-15)"),
        minAge = 10,
        maxAge = 15,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
      com.example.model.AgeCategory(
        ageCategoryId = "age_${centerId}_youth",
        centerId = centerId,
        name = BilingualText("شباب (16-20)", "Gençler (16-20)"),
        minAge = 16,
        maxAge = 20,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
      com.example.model.AgeCategory(
        ageCategoryId = "age_${centerId}_adults",
        centerId = centerId,
        name = BilingualText("كبار (21+)", "Yetişkinler (21+)"),
        minAge = 21,
        maxAge = null,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
      com.example.model.AgeCategory(
        ageCategoryId = "age_${centerId}_all",
        centerId = centerId,
        name = BilingualText("جميع الأعمار", "Tüm Yaşlar"),
        minAge = null,
        maxAge = null,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      ),
    )

  fun defaultWeeklySlots(centerId: String = DEFAULT_CENTER_ID): List<com.example.model.WeeklyScheduleSlot> =
    scheduleSessions.map { ses ->
      val (startMin, endMin) = com.example.model.TimeFormatUtils.parseTimeRangeToMinutes(ses.timeRange)
      com.example.model.WeeklyScheduleSlot(
        slotId = "slot_${ses.sessionId}",
        centerId = centerId,
        courseId = ses.courseId,
        groupId = ses.groupId,
        coachId = ses.coachId,
        dayIndex = ses.dayIndex,
        startMinuteOfDay = startMin,
        endMinuteOfDay = endMin,
        hall = ses.hall,
        effectiveStartDateIso = "2026-10-01",
        effectiveEndDateIso = "2027-06-30",
        isActive = true,
        createdAtEpochMs = BASE_NOW_MS,
        updatedAtEpochMs = BASE_NOW_MS,
      )
    }
}
