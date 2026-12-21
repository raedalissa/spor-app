package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleAcademyData
import com.example.data.local.AcademyDatabase
import com.example.data.local.AcademyEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.repository.LocalCoachRepository
import com.example.data.repository.LocalSessionAuthRepository
import com.example.data.repository.OfflineFirstAcademyRepository
import com.example.data.repository.UnconfiguredCloudSyncGateway
import com.example.localization.localizedStrings
import com.example.model.AppLanguage
import com.example.model.BilingualText
import com.example.model.ConversationStatus
import com.example.model.CourseDiscipline
import com.example.model.DeleteDirectMessageRequest
import com.example.model.DirectMessageAuditAction
import com.example.model.EditDirectMessageRequest
import com.example.model.LogoPreset
import com.example.model.MessageErrorCode
import com.example.model.MessageException
import com.example.model.NotificationSection
import com.example.model.PaymentMethod
import com.example.model.SendConversationReplyRequest
import com.example.model.StartConversationRequest
import com.example.model.StudentGender
import com.example.model.StudentRegistrationRequest
import com.example.model.SubscriptionDuration
import com.example.model.UserRole
import com.example.ui.components.ManagerDirectMessagingScreen
import com.example.ui.components.ManagerMessagingHubScreen
import com.example.ui.components.StudentOrCoachDirectMessagingScreen
import com.example.ui.screens.manager.CoachDetailModal
import com.example.ui.screens.manager.StudentProfileModal
import com.example.ui.theme.RingFlowTheme
import com.example.ui.viewmodel.AcademyUiState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DirectMessagingRobolectricTest {

  @get:Rule val composeRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File
  private lateinit var dbFile: File
  private lateinit var prefsFile: File
  private lateinit var db: AcademyDatabase
  private lateinit var prefsScope: CoroutineScope
  private lateinit var prefsRepo: AppPreferencesRepository
  private lateinit var academyRepo: OfflineFirstAcademyRepository
  private lateinit var coachRepo: LocalCoachRepository
  private lateinit var authRepo: LocalSessionAuthRepository

  private val centerId = SampleAcademyData.DEFAULT_CENTER_ID
  private val stringsAr = localizedStrings(AppLanguage.AR)

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "direct_msg_test_${System.nanoTime()}").apply { mkdirs() }
    dbFile = File(tempDir, "direct_msg.db")
    prefsFile = File(tempDir, "direct_msg_prefs.preferences_pb")
    db =
      Room.databaseBuilder(context, AcademyDatabase::class.java, dbFile.absolutePath)
        .addMigrations(
          AcademyDatabase.MIGRATION_1_2,
          AcademyDatabase.MIGRATION_2_3,
          AcademyDatabase.MIGRATION_3_4,
          AcademyDatabase.MIGRATION_4_5,
          AcademyDatabase.MIGRATION_5_6,
          AcademyDatabase.MIGRATION_6_7,
          AcademyDatabase.MIGRATION_7_8,
          AcademyDatabase.MIGRATION_8_9,
          AcademyDatabase.MIGRATION_9_10,
        )
        .allowMainThreadQueries()
        .build()
    prefsScope = CoroutineScope(Dispatchers.IO + Job())
    prefsRepo =
      AppPreferencesRepository(
        PreferenceDataStoreFactory.create(scope = prefsScope, produceFile = { prefsFile }),
      )
    academyRepo = OfflineFirstAcademyRepository(db, prefsRepo)
    coachRepo = LocalCoachRepository(db)
    authRepo =
      LocalSessionAuthRepository(
        coreDao = db.coreDao(),
        academyRepository = academyRepo,
        preferencesRepository = prefsRepo,
        cloudSyncGateway = UnconfiguredCloudSyncGateway(),
        coachDao = db.coachDao(),
      )
    runBlocking { academyRepo.ensureSeeded(centerId) }
  }

  @After
  fun tearDown() {
    if (db.isOpen) db.close()
    prefsScope.cancel()
    tempDir.deleteRecursively()
  }

  private suspend fun createStudent(fullName: String, nationalId: String): String {
    val req =
      StudentRegistrationRequest(
        centerId = centerId,
        fullName = fullName,
        fatherName = "أب",
        motherName = "أم",
        birthDateIso = "2006-06-06",
        gender = StudentGender.MALE,
        nationalId = nationalId,
        nationality = "TR",
        primaryPhone = "05351234567",
        country = "Turkey",
        city = "Istanbul",
        district = "Fatih",
        streetAddress = "Street 1",
        emergencyContactName = "Emergency",
        emergencyContactPhone = "05351234567",
        courseId = "crs_001",
        groupId = "grp_001",
        beltOrLevel = "مبتدئ",
        coachId = "cch_001",
        trainingStartDateIso = "2026-12-01",
        temporaryPassword = "Password123!",
        subscriptionDuration = SubscriptionDuration.ONE_MONTH,
        subscriptionStartDateIso = "2026-12-01",
        subscriptionPrice = 1500,
        paidAmount = 1500,
        currencySymbol = "₺",
        paymentMethod = PaymentMethod.CASH,
      )
    return academyRepo.registerStudent(req, "2026-12-01").getOrThrow().studentId
  }

  @Test
  fun migration8To9_createsDirectConversationsAndMessagesTables() {
    val migDbFile = File(tempDir, "migration_v8_to_v9.db")
    val helper =
      FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(migDbFile.absolutePath)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(8) {
              override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                  "CREATE TABLE academies (centerId TEXT NOT NULL PRIMARY KEY, nameAr TEXT NOT NULL, nameTr TEXT NOT NULL, taglineAr TEXT NOT NULL, taglineTr TEXT NOT NULL, cityAr TEXT NOT NULL, cityTr TEXT NOT NULL, phone TEXT NOT NULL, currencySymbol TEXT NOT NULL, logoPreset TEXT NOT NULL, customLogoUri TEXT)",
                )
              }
              override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            },
          )
          .build(),
      )
    val v8Db = helper.writableDatabase
    AcademyDatabase.MIGRATION_8_9.migrate(v8Db)

    // Verify direct_conversations table exists
    v8Db.query("SELECT COUNT(*) FROM direct_conversations").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals(0, cursor.getInt(0))
    }

    // Verify direct_messages table exists
    v8Db.query("SELECT COUNT(*) FROM direct_messages").use { cursor ->
      assertTrue(cursor.moveToFirst())
      assertEquals(0, cursor.getInt(0))
    }
    v8Db.close()
  }

  @Test
  fun studentAndCoachMessagingFlow_creation_reply_statusUpdates_andIsolation(): Unit = runBlocking {
    val student1Id = createStudent("أحمد محمد", "11111111111")
    val student2Id = createStudent("خالد عمر", "22222222222")
    val coach1Id = "cch_001"

    // 1. Student 1 starts a conversation with optional subject and required body
    val startStudentReq =
      StartConversationRequest(
        centerId = centerId,
        senderEntityId = student1Id,
        senderRole = UserRole.STUDENT,
        title = "استفسار بخصوص مواعيد التدريب",
        body = "السلام عليكم كابتن، هل يمكن الحضور في المجموعة المسائية؟",
      )
    val startResult = academyRepo.startConversation(startStudentReq)
    assertTrue("Student conversation creation should succeed", startResult.isSuccess)
    val studentConv = startResult.getOrThrow()

    assertEquals(ConversationStatus.NEW, studentConv.status)
    assertEquals(1, studentConv.unreadCountForManager)
    assertEquals(0, studentConv.unreadCountForParticipant)
    assertEquals("استفسار بخصوص مواعيد التدريب", studentConv.subject)
    assertTrue(studentConv.lastMessageSnippet.contains("السلام عليكم"))

    // Manager should have a DIRECT_MESSAGES section notification
    val mgrNotifications = db.courseEnrollmentDao().observeSectionNotifications(centerId, NotificationSection.DIRECT_MESSAGES).first()
    val msgNotif = mgrNotifications.firstOrNull { it.section == NotificationSection.DIRECT_MESSAGES }
    assertNotNull("Manager should receive direct message notification", msgNotif)
    assertFalse(msgNotif!!.isRead)

    // 2. Coach 1 starts a conversation with Manager
    val startCoachReq =
      StartConversationRequest(
        centerId = centerId,
        senderEntityId = coach1Id,
        senderRole = UserRole.COACH,
        title = null, // Optional title omitted
        body = "نحتاج كرات وأدوات تدريبية جديدة للصالة رقم 2.",
      )
    val coachResult = academyRepo.startConversation(startCoachReq)
    assertTrue("Coach conversation creation should succeed", coachResult.isSuccess)
    val coachConv = coachResult.getOrThrow()
    assertEquals(ConversationStatus.NEW, coachConv.status)

    // 3. Manager views conversations: Manager sees both conversations
    val allManagerConvs = academyRepo.observeDirectConversations(centerId, UserRole.MANAGER, "MANAGER").first()
    assertEquals(2, allManagerConvs.size)

    // Student 1 views conversations: sees only their own conversation
    val student1Convs = academyRepo.observeDirectConversations(centerId, UserRole.STUDENT, student1Id).first()
    assertEquals(1, student1Convs.size)
    assertEquals(studentConv.conversationId, student1Convs.first().conversationId)

    // Student 2 views conversations: sees NONE (strict isolation)
    val student2Convs = academyRepo.observeDirectConversations(centerId, UserRole.STUDENT, student2Id).first()
    assertEquals(0, student2Convs.size)

    // Coach 1 views conversations: sees only their own conversation
    val coach1Convs = academyRepo.observeDirectConversations(centerId, UserRole.COACH, coach1Id).first()
    assertEquals(1, coach1Convs.size)
    assertEquals(coachConv.conversationId, coach1Convs.first().conversationId)

    // 4. Manager marks conversation as UNDER_REVIEW
    val underReviewRes =
      academyRepo.updateConversationStatus(
        centerId = centerId,
        conversationId = studentConv.conversationId,
        newStatus = ConversationStatus.UNDER_REVIEW,
        actorRole = UserRole.MANAGER,
        actorId = "mgr_001",
      )
    assertTrue(underReviewRes.isSuccess)
    assertEquals(ConversationStatus.UNDER_REVIEW, underReviewRes.getOrThrow().status)

    // 5. Manager replies to Student 1
    val replyReq =
      SendConversationReplyRequest(
        centerId = centerId,
        conversationId = studentConv.conversationId,
        senderEntityId = "MANAGER",
        senderRole = UserRole.MANAGER,
        body = "وعليكم السلام أحمد، نعم تم تحويلك للمجموعة المسائية ابتداءً من الغد.",
      )
    val replyRes = academyRepo.sendConversationReply(replyReq)
    assertTrue("Manager reply should succeed", replyRes.isSuccess)

    // Verify conversation status transitioned to REPLIED
    val updatedStudentConv =
      academyRepo.observeDirectConversations(centerId, UserRole.STUDENT, student1Id).first().first()
    assertEquals(ConversationStatus.REPLIED, updatedStudentConv.status)
    assertEquals(1, updatedStudentConv.unreadCountForParticipant)
    assertEquals(0, updatedStudentConv.unreadCountForManager)

    // Check thread messages order
    val threadMessages = academyRepo.observeDirectMessages(centerId, studentConv.conversationId).first()
    assertEquals(2, threadMessages.size)
    assertEquals(UserRole.STUDENT, threadMessages[0].senderRole)
    assertEquals(UserRole.MANAGER, threadMessages[1].senderRole)

    // 6. Student 1 marks conversation as read
    academyRepo.markConversationAsRead(centerId, studentConv.conversationId, UserRole.STUDENT, student1Id)
    val readStudentConv =
      academyRepo.observeDirectConversations(centerId, UserRole.STUDENT, student1Id).first().first()
    assertEquals(0, readStudentConv.unreadCountForParticipant)

    // 7. Manager closes conversation
    val closeRes =
      academyRepo.updateConversationStatus(
        centerId = centerId,
        conversationId = studentConv.conversationId,
        newStatus = ConversationStatus.CLOSED,
        actorRole = UserRole.MANAGER,
        actorId = "mgr_001",
      )
    assertTrue(closeRes.isSuccess)
    assertTrue(closeRes.getOrThrow().isClosed)

    // 8. Trying to reply to a closed conversation should fail
    val blockedReplyReq =
      SendConversationReplyRequest(
        centerId = centerId,
        conversationId = studentConv.conversationId,
        senderEntityId = student1Id,
        senderRole = UserRole.STUDENT,
        body = "شكراً جزيلاً كابتن",
      )
    val blockedRes = academyRepo.sendConversationReply(blockedReplyReq)
    assertFalse("Reply to closed conversation must fail", blockedRes.isSuccess)
    val err = blockedRes.exceptionOrNull() as? MessageException
    assertEquals(MessageErrorCode.CONVERSATION_CLOSED, err?.code)

    // 9. Manager reopens conversation
    val reopenRes =
      academyRepo.updateConversationStatus(
        centerId = centerId,
        conversationId = studentConv.conversationId,
        newStatus = ConversationStatus.UNDER_REVIEW,
        actorRole = UserRole.MANAGER,
        actorId = "mgr_001",
      )
    assertTrue(reopenRes.isSuccess)
    assertFalse(reopenRes.getOrThrow().isClosed)

    // Now reply succeeds
    val allowedReplyRes = academyRepo.sendConversationReply(blockedReplyReq)
    assertTrue("Reply after reopen should succeed", allowedReplyRes.isSuccess)

    // 10. Security: Student 2 attempting to reply to Student 1's conversation should be rejected
    val maliciousReq =
      SendConversationReplyRequest(
        centerId = centerId,
        conversationId = studentConv.conversationId,
        senderEntityId = student2Id,
        senderRole = UserRole.STUDENT,
        body = "مرحبا، أنا طالب آخر أحاول الدخول",
      )
    val maliciousRes = academyRepo.sendConversationReply(maliciousReq)
    assertFalse("Cross-student reply must be rejected", maliciousRes.isSuccess)
    val secErr = maliciousRes.exceptionOrNull() as? MessageException
    assertEquals(MessageErrorCode.UNAUTHORIZED_PARTICIPANT, secErr?.code)
  }

  @Test
  fun ui_studentOrCoachDirectMessagingScreen_rendersTabsAndNewDialog(): Unit = runBlocking {
    val studentId = createStudent("عمر فاروق", "33333333333")
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.STUDENT,
        language = AppLanguage.AR,
      )

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          StudentOrCoachDirectMessagingScreen(
            state = state,
            strings = stringsAr,
            onStartConversation = { _, _ -> Result.failure(IllegalStateException()) },
            onSendReply = { _, _ -> Result.failure(IllegalStateException()) },
            onSelectConversation = {},
            onMarkAnnouncementRead = {},
          )
        }
      }
    }

    composeRule.onNodeWithTag("direct_messaging_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("tab_direct_conversations").assertIsDisplayed()
    composeRule.onNodeWithTag("tab_announcements").assertIsDisplayed()
    composeRule.onNodeWithTag("new_conversation_fab").assertIsDisplayed()
    composeRule.onNodeWithTag("direct_conversations_empty_state").assertIsDisplayed()

    // Click FAB to open new conversation dialog
    composeRule.onNodeWithTag("new_conversation_fab").performClick()
    composeRule.onNodeWithTag("new_conversation_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("new_conversation_title_input").assertIsDisplayed()
    composeRule.onNodeWithTag("new_conversation_body_input").assertIsDisplayed()
    composeRule.onNodeWithTag("new_conversation_cancel_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("new_conversation_submit_btn").assertIsDisplayed()
  }

  @Test
  fun ui_managerDirectMessagingScreen_rendersSearchAndFilters(): Unit = runBlocking {
    val state =
      AcademyUiState(
        activeCenterId = centerId,
        currentRole = UserRole.MANAGER,
        language = AppLanguage.AR,
      )

    composeRule.setContent {
      RingFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          ManagerDirectMessagingScreen(
            state = state,
            strings = stringsAr,
            onSelectConversation = {},
            onSendReply = { _, _ -> Result.failure(IllegalStateException()) },
            onUpdateStatus = { _, _ -> Result.failure(IllegalStateException()) },
          )
        }
      }
    }

    composeRule.onNodeWithTag("manager_messages_search_input").assertIsDisplayed()
    composeRule.onNodeWithTag("manager_messages_filter_chips").assertIsDisplayed()
    composeRule.onNodeWithTag("filter_all_chip").assertIsDisplayed()
    composeRule.onNodeWithTag("filter_students_chip").assertIsDisplayed()
    composeRule.onNodeWithTag("filter_coaches_chip").assertIsDisplayed()
    composeRule.onNodeWithTag("filter_unread_chip").assertIsDisplayed()
    composeRule.onNodeWithTag("filter_status_UNDER_REVIEW_chip").assertIsDisplayed()
    // Ensure disallowed status filters are NOT rendered
    assertTrue(composeRule.onAllNodes(hasTestTag("filter_status_NEW_chip")).fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodes(hasTestTag("filter_status_REPLIED_chip")).fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodes(hasTestTag("filter_status_CLOSED_chip")).fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("manager_conversations_empty_state").assertIsDisplayed()
  }

  @Test
  fun ui_managerMessagingHub_turkishLocalization_and_threadReplyAndClose(): Unit = runBlocking {
    val studentId = createStudent("Ali Yilmaz", "44444444444")
    val conv =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = studentId,
            senderRole = UserRole.STUDENT,
            title = "Antrenman saati",
            body = "Grup saati degisti mi?",
          ),
        )
        .getOrThrow()

    val stringsTr = localizedStrings(AppLanguage.TR)
    val scope = CoroutineScope(Dispatchers.Main.immediate)
    val initialSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
    var selectedConvId by mutableStateOf<String?>(null)
    val initialMsgs =
      academyRepo.observeDirectMessages(centerId, conv.conversationId).first()

    composeRule.setContent {
      val snap =
        academyRepo.observeCenterSnapshot(centerId, "").collectAsState(initial = initialSnap).value
      val threadMsgs =
        academyRepo
          .observeDirectMessages(centerId, conv.conversationId)
          .collectAsState(initial = initialMsgs)
          .value
      val state =
        AcademyUiState(
          activeCenterId = centerId,
          activeUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          currentRole = UserRole.MANAGER,
          language = AppLanguage.TR,
          students = snap.students,
          coaches = snap.coaches,
          courses = snap.courses,
          groups = snap.groups,
          enrollments = snap.enrollments,
          messages = snap.messages,
          directConversations = snap.directConversations,
          activeConversationId = selectedConvId,
          activeConversationMessages = if (selectedConvId == conv.conversationId) threadMsgs else emptyList(),
        )
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        RingFlowTheme {
          ManagerMessagingHubScreen(
            state = state,
            strings = stringsTr,
            onSendMessage = { _, _ -> },
            onSendStructuredMessage = { _, _, _, _, _, _, _ -> Result.failure(IllegalStateException()) },
            onEditMessage = { _, _, _, _ -> Result.failure(IllegalStateException()) },
            onDeleteMessage = { _, _ -> Result.failure(IllegalStateException()) },
            onSelectConversation = { id -> selectedConvId = id },
            onSendReply = { cid, body ->
              academyRepo.sendConversationReply(
                SendConversationReplyRequest(
                  centerId = centerId,
                  conversationId = cid,
                  senderEntityId = "MANAGER",
                  senderRole = UserRole.MANAGER,
                  body = body,
                ),
              )
            },
            onUpdateStatus = { cid, status ->
              academyRepo.updateConversationStatus(
                centerId = centerId,
                conversationId = cid,
                newStatus = status,
                actorRole = UserRole.MANAGER,
                actorId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
              )
            },
          )
        }
      }
    }
    composeRule.waitForIdle()

    // Incoming/Outgoing tabs removed from main messages UI; unified conversation list displays directly
    composeRule.onNodeWithTag("unified_messages_screen").assertIsDisplayed()
    assertTrue(composeRule.onAllNodes(hasTestTag("tab_manager_announcements")).fetchSemanticsNodes().isEmpty())
    assertTrue(composeRule.onAllNodes(hasTestTag("tab_manager_incoming_messages")).fetchSemanticsNodes().isEmpty())
    composeRule.onNodeWithTag("conversation_card_${conv.conversationId}").assertIsDisplayed()
    composeRule.onNodeWithTag("conversation_card_${conv.conversationId}").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("conversation_thread_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("reply_input_field").performTextInput("Evet, 18:00 oldu.")
    composeRule.onNodeWithTag("reply_send_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText("Evet, 18:00 oldu."))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeRule
      .onNode(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText("Evet, 18:00 oldu."))
      .assertIsDisplayed()

    composeRule.onNodeWithTag("close_conversation_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasTestTag("close_conversation_confirm_dialog"))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    // Cancelling confirmation leaves conversation open
    composeRule.onNodeWithTag("cancel_close_conversation_btn").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("reply_input_field").assertIsDisplayed()

    // Confirming closes conversation and shows banner + reopen button
    composeRule.onNodeWithTag("close_conversation_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasTestTag("confirm_close_conversation_btn"))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeRule.onNodeWithTag("confirm_close_conversation_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasTestTag("conversation_closed_banner"))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeRule.onNodeWithTag("reopen_conversation_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("thread_close_btn").performClick()
    composeRule.waitForIdle()

    val updatedConv =
      academyRepo.observeCenterSnapshot(centerId, "").first().directConversations.first {
        it.conversationId == conv.conversationId
      }
    assertEquals(ConversationStatus.CLOSED, updatedConv.status)
    scope.cancel()
  }

  @Test
  fun profileDirectMessaging_usesImmutableIds_preventsDuplicates_andEnforcesCenterAndRbac(): Unit = runBlocking {
    // Two students sharing the exact same display name in centerId -> must resolve by studentId, never by name
    val studentA1 = createStudent("أحمد علي", "55555555551")
    val studentA2 = createStudent("أحمد علي", "55555555552")

    // Two coaches sharing the exact same display name in centerId -> must resolve by coachId
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val coachA1 =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerId,
          name = BilingualText("الكابتن سامي", "Antrenör Sami"),
          username = "coach_sami_1",
          rawPassword = "CoachPass#2026",
          specialty = CourseDiscipline.BOXING,
          phone = "05350001111",
        )
        .getOrThrow()
    val coachA2 =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerId,
          name = BilingualText("الكابتن سامي", "Antrenör Sami"),
          username = "coach_sami_2",
          rawPassword = "CoachPass#2026",
          specialty = CourseDiscipline.BOXING,
          phone = "05350001112",
        )
        .getOrThrow()

    // Seed second center for strict centerId isolation checks
    val centerB = "ctr_isolated_b"
    db.coreDao().upsertAcademy(
      AcademyEntity(
        centerId = centerB,
        nameAr = "مركز ب",
        nameTr = "Merkez B",
        taglineAr = "شعار",
        taglineTr = "Slogan",
        cityAr = "أنقرة",
        cityTr = "Ankara",
        phone = "05350002222",
        currencySymbol = "₺",
        logoPreset = LogoPreset.BOXING_SHIELD,
        customLogoUri = null,
      ),
    )
    academyRepo.ensureSeeded(centerB)
    val managerActorB = com.example.model.SessionActor("usr_mgr_b", UserRole.MANAGER, centerB, null, "المدير ب")
    val coachB =
      coachRepo
        .createCoach(
          actor = managerActorB,
          centerId = centerB,
          name = BilingualText("مدرب ب", "Antrenör B"),
          username = "coach_b",
          rawPassword = "CoachPass#2026",
          specialty = CourseDiscipline.KICKBOXING,
          phone = "05350002223",
        )
        .getOrThrow()

    // 1. Open conversation for studentA1 -> creates 1 conversation; opening again reuses the exact same conversationId
    val firstOpenS1 =
      academyRepo
        .openOrCreateParticipantConversation(
          centerId = centerId,
          participantRole = UserRole.STUDENT,
          participantEntityId = studentA1,
          actorRole = UserRole.MANAGER,
          actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          canSendMessages = true,
        )
        .getOrThrow()
    val secondOpenS1 =
      academyRepo
        .openOrCreateParticipantConversation(
          centerId = centerId,
          participantRole = UserRole.STUDENT,
          participantEntityId = studentA1,
          actorRole = UserRole.MANAGER,
          actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          canSendMessages = true,
        )
        .getOrThrow()
    assertEquals(firstOpenS1.conversationId, secondOpenS1.conversationId)
    assertEquals(studentA1, firstOpenS1.creatorEntityId)
    assertEquals(UserRole.STUDENT, firstOpenS1.creatorRole)

    // 2. Opening conversation for studentA2 (same name as studentA1!) creates a distinct conversation for studentA2
    val openS2 =
      academyRepo
        .openOrCreateParticipantConversation(
          centerId = centerId,
          participantRole = UserRole.STUDENT,
          participantEntityId = studentA2,
          actorRole = UserRole.MANAGER,
          actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          canSendMessages = true,
        )
        .getOrThrow()
    assertNotEquals(firstOpenS1.conversationId, openS2.conversationId)
    assertEquals(studentA2, openS2.creatorEntityId)

    // 3. Coach A1 previously started a conversation from their inbox -> opening from Coach A1 profile reuses it & marks incoming read
    val coachStartedConv =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = coachA1.coachId,
            senderRole = UserRole.COACH,
            title = "تجهيز الحلبة",
            body = "يرجى فحص الحبال قبل تمرين الغد",
          ),
        )
        .getOrThrow()
    assertEquals(1, coachStartedConv.unreadCountForManager)

    val openedCoach1 =
      academyRepo
        .openOrCreateParticipantConversation(
          centerId = centerId,
          participantRole = UserRole.COACH,
          participantEntityId = coachA1.coachId,
          actorRole = UserRole.MANAGER,
          actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          canSendMessages = true,
        )
        .getOrThrow()
    assertEquals(coachStartedConv.conversationId, openedCoach1.conversationId)
    assertEquals(0, openedCoach1.unreadCountForManager)
    assertEquals(1, openedCoach1.messages.size)
    assertTrue("Incoming message from coach should be marked read when manager opens it", openedCoach1.messages.first().isRead)

    // Opening Coach A2 (same display name!) creates a distinct conversation for coachA2
    val openedCoach2 =
      academyRepo
        .openOrCreateParticipantConversation(
          centerId = centerId,
          participantRole = UserRole.COACH,
          participantEntityId = coachA2.coachId,
          actorRole = UserRole.MANAGER,
          actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          canSendMessages = true,
        )
        .getOrThrow()
    assertNotEquals(openedCoach1.conversationId, openedCoach2.conversationId)
    assertEquals(coachA2.coachId, openedCoach2.creatorEntityId)

    // Total conversations in centerId == 4 (no duplicates)
    val allConvsCenterA = academyRepo.observeDirectConversations(centerId, UserRole.MANAGER, "MANAGER").first()
    assertEquals(4, allConvsCenterA.size)

    // 4. Center isolation: Manager in centerId cannot open coachB (from centerB)
    val crossCenterRes =
      academyRepo.openOrCreateParticipantConversation(
        centerId = centerId,
        participantRole = UserRole.COACH,
        participantEntityId = coachB.coachId,
        actorRole = UserRole.MANAGER,
        actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
        canSendMessages = true,
      )
    assertTrue(crossCenterRes.isFailure)
    assertEquals(MessageErrorCode.UNAUTHORIZED_PARTICIPANT, (crossCenterRes.exceptionOrNull() as? MessageException)?.code)

    // 5. RBAC: Student/Coach or manager without canSendMessages cannot invoke profile openOrCreate
    val nonManagerRes =
      academyRepo.openOrCreateParticipantConversation(
        centerId = centerId,
        participantRole = UserRole.STUDENT,
        participantEntityId = studentA1,
        actorRole = UserRole.COACH,
        actorUserId = coachA1.coachId,
        canSendMessages = true,
      )
    assertEquals(MessageErrorCode.PERMISSION_DENIED, (nonManagerRes.exceptionOrNull() as? MessageException)?.code)

    val noPermRes =
      academyRepo.openOrCreateParticipantConversation(
        centerId = centerId,
        participantRole = UserRole.STUDENT,
        participantEntityId = studentA1,
        actorRole = UserRole.MANAGER,
        actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
        canSendMessages = false,
      )
    assertEquals(MessageErrorCode.PERMISSION_DENIED, (noPermRes.exceptionOrNull() as? MessageException)?.code)
  }

  @Test
  fun ui_studentProfile_sendMessage_reusesExistingThread_showsReadStatus_andReturnsWithoutLoss(): Unit = runBlocking {
    val studentId = createStudent("طارق المنصور", "66666666666")
    val existingConv =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = studentId,
            senderRole = UserRole.STUDENT,
            title = "سؤال عن التمرين",
            body = "مرحباً كابتن، متى يبدأ تمرين القوة؟",
          ),
        )
        .getOrThrow()

    val initialSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
    var selectedConvId by mutableStateOf<String?>(null)
    var showProfile by mutableStateOf(true)

    composeRule.setContent {
      val snap =
        academyRepo.observeCenterSnapshot(centerId, "").collectAsState(initial = initialSnap).value
      val threadMsgs =
        selectedConvId?.let { cid ->
          academyRepo.observeDirectMessages(centerId, cid).collectAsState(initial = emptyList()).value
        } ?: emptyList()
      val studentItem = snap.students.first { it.id == studentId }
      val state =
        AcademyUiState(
          activeCenterId = centerId,
          activeUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          currentRole = UserRole.MANAGER,
          language = AppLanguage.AR,
          students = snap.students,
          coaches = snap.coaches,
          courses = snap.courses,
          groups = snap.groups,
          enrollments = snap.enrollments,
          directConversations = snap.directConversations,
          activeConversationId = selectedConvId,
          activeConversationMessages = threadMsgs,
        )
      if (showProfile) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          RingFlowTheme {
            StudentProfileModal(
              item = studentItem,
              state = state,
              strings = stringsAr,
              onRenewSubscription = {},
              onCheckNationalId = { _, _ -> false },
              onSaveEditedStudent = { Result.success(Unit) },
              onOpenDirectConversation = { sid ->
                val res =
                  academyRepo.openOrCreateParticipantConversation(
                    centerId = centerId,
                    participantRole = UserRole.STUDENT,
                    participantEntityId = sid,
                    actorRole = UserRole.MANAGER,
                    actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
                    canSendMessages = true,
                  )
                res.onSuccess { conv -> selectedConvId = conv.conversationId }
                res
              },
              onSendDirectReply = { cid, body ->
                academyRepo.sendConversationReply(
                  SendConversationReplyRequest(
                    centerId = centerId,
                    conversationId = cid,
                    senderEntityId = "MANAGER",
                    senderRole = UserRole.MANAGER,
                    body = body,
                  ),
                )
              },
              onUpdateConversationStatus = { cid, status ->
                academyRepo.updateConversationStatus(
                  centerId = centerId,
                  conversationId = cid,
                  newStatus = status,
                  actorRole = UserRole.MANAGER,
                  actorId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
                )
              },
              onSelectConversation = { cid -> selectedConvId = cid },
              onDismiss = { showProfile = false },
            )
          }
        }
      }
    }
    composeRule.waitForIdle()

    // Prominent Send Message button in Student Profile
    composeRule.onNodeWithTag("student_profile_send_message_btn").assertIsDisplayed()
    composeRule.onNodeWithText(stringsAr.sendDirectMessageAction).assertIsDisplayed()
    composeRule.onNodeWithTag("student_profile_send_message_btn").performClick()

    composeRule.waitUntil(3_000) {
      composeRule.onAllNodes(hasTestTag("conversation_thread_dialog")).fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("conversation_thread_dialog").assertIsDisplayed()

    // Previous message from student + its read status appear
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText("مرحباً كابتن، متى يبدأ تمرين القوة؟"))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }
    composeRule
      .onAllNodes(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText(stringsAr.readBadge))
      .fetchSemanticsNodes()
      .let { assertTrue("Read status badge must be visible in thread", it.isNotEmpty()) }

    // Manager sends direct reply
    composeRule.onNodeWithTag("reply_input_field").performTextInput("يبدأ الساعة 6 مساءً في الصالة الرئيسية.")
    composeRule.onNodeWithTag("reply_send_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText("يبدأ الساعة 6 مساءً في الصالة الرئيسية."))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    // Manager's newly sent reply displays unread status badge until student reads it
    composeRule
      .onAllNodes(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText(stringsAr.unreadStatusBadge))
      .fetchSemanticsNodes()
      .let { assertTrue("Unread status badge should appear on unread reply", it.isNotEmpty()) }

    // Return to Student Profile without losing conversation
    composeRule.onNodeWithText(stringsAr.backToProfileAction).assertIsDisplayed()
    composeRule.onNodeWithTag("thread_close_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule.onAllNodes(hasTestTag("conversation_thread_dialog")).fetchSemanticsNodes().isEmpty()
    }
    composeRule.onNodeWithTag("student_profile_send_message_btn").assertIsDisplayed()

    // Reopen from Student Profile -> opens the exact same existing thread with both messages & zero duplicate conversations
    composeRule.onNodeWithTag("student_profile_send_message_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule.onAllNodes(hasTestTag("conversation_thread_dialog")).fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText("يبدأ الساعة 6 مساءً في الصالة الرئيسية."))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    val convsForStudent =
      academyRepo.observeDirectConversations(centerId, UserRole.STUDENT, studentId).first()
    assertEquals(1, convsForStudent.size)
    assertEquals(existingConv.conversationId, convsForStudent.first().conversationId)
    val msgsInDb = academyRepo.observeDirectMessages(centerId, existingConv.conversationId).first()
    assertEquals(2, msgsInDb.size)

    showProfile = false
  }

  @Test
  fun ui_coachProfile_turkishLtr_createsAndReusesConversation_andReturnsWithoutLoss(): Unit = runBlocking {
    val managerActor = com.example.model.SessionActor("usr_mgr_test", UserRole.MANAGER, centerId, null, "المدير")
    val coach =
      coachRepo
        .createCoach(
          actor = managerActor,
          centerId = centerId,
          name = BilingualText("المدرب كريم", "Antrenör Kerem"),
          username = "coach_kerem",
          rawPassword = "CoachPass#2026",
          specialty = CourseDiscipline.KICKBOXING,
          phone = "05357778899",
        )
        .getOrThrow()

    val stringsTr = localizedStrings(AppLanguage.TR)
    val initialSnap = academyRepo.observeCenterSnapshot(centerId, "").first()
    var selectedConvId by mutableStateOf<String?>(null)
    var showProfile by mutableStateOf(true)

    composeRule.setContent {
      val snap =
        academyRepo.observeCenterSnapshot(centerId, "").collectAsState(initial = initialSnap).value
      val threadMsgs =
        selectedConvId?.let { cid ->
          academyRepo.observeDirectMessages(centerId, cid).collectAsState(initial = emptyList()).value
        } ?: emptyList()
      val state =
        AcademyUiState(
          activeCenterId = centerId,
          activeUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
          currentRole = UserRole.MANAGER,
          language = AppLanguage.TR,
          students = snap.students,
          coaches = snap.coaches,
          courses = snap.courses,
          groups = snap.groups,
          enrollments = snap.enrollments,
          directConversations = snap.directConversations,
          activeConversationId = selectedConvId,
          activeConversationMessages = threadMsgs,
        )
      if (showProfile) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          RingFlowTheme {
            CoachDetailModal(
              coach = coach,
              state = state,
              strings = stringsTr,
              onEdit = {},
              onSetStatus = {},
              onResetPassword = { _, _ -> },
              onDeleteSafe = {},
              onDismiss = { showProfile = false },
              onOpenDirectConversation = { cid ->
                val res =
                  academyRepo.openOrCreateParticipantConversation(
                    centerId = centerId,
                    participantRole = UserRole.COACH,
                    participantEntityId = cid,
                    actorRole = UserRole.MANAGER,
                    actorUserId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
                    canSendMessages = true,
                  )
                res.onSuccess { conv -> selectedConvId = conv.conversationId }
                res
              },
              onSendDirectReply = { cid, body ->
                academyRepo.sendConversationReply(
                  SendConversationReplyRequest(
                    centerId = centerId,
                    conversationId = cid,
                    senderEntityId = "MANAGER",
                    senderRole = UserRole.MANAGER,
                    body = body,
                  ),
                )
              },
              onUpdateConversationStatus = { cid, status ->
                academyRepo.updateConversationStatus(
                  centerId = centerId,
                  conversationId = cid,
                  newStatus = status,
                  actorRole = UserRole.MANAGER,
                  actorId = SampleAcademyData.DEFAULT_MANAGER_USER_ID,
                )
              },
              onSelectConversation = { cid -> selectedConvId = cid },
            )
          }
        }
      }
    }
    composeRule.waitForIdle()

    // Click Send Message inside Coach profile (Turkish LTR)
    composeRule.onNodeWithTag("coach_profile_send_message_btn").assertIsDisplayed()
    composeRule.onNodeWithText(stringsTr.sendDirectMessageAction).assertIsDisplayed()
    composeRule.onNodeWithTag("coach_profile_send_message_btn").performClick()

    composeRule.waitUntil(3_000) {
      composeRule.onAllNodes(hasTestTag("conversation_thread_dialog")).fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithTag("empty_direct_thread_hint").assertIsDisplayed()

    // Send a message directly from the thread
    composeRule.onNodeWithTag("reply_input_field").performTextInput("Yarınki ders programı güncellendi.")
    composeRule.onNodeWithTag("reply_send_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText("Yarınki ders programı güncellendi."))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    // Return to Coach Profile cleanly
    composeRule.onNodeWithText(stringsTr.backToProfileAction).assertIsDisplayed()
    composeRule.onNodeWithTag("thread_close_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule.onAllNodes(hasTestTag("conversation_thread_dialog")).fetchSemanticsNodes().isEmpty()
    }
    composeRule.onNodeWithTag("coach_profile_send_message_btn").assertIsDisplayed()

    // Reopen again -> exact same conversation with message preserved, no duplicate created
    composeRule.onNodeWithTag("coach_profile_send_message_btn").performClick()
    composeRule.waitUntil(3_000) {
      composeRule.onAllNodes(hasTestTag("conversation_thread_dialog")).fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.waitUntil(3_000) {
      composeRule
        .onAllNodes(hasAnyAncestor(hasTestTag("messages_thread_list")) and hasText("Yarınki ders programı güncellendi."))
        .fetchSemanticsNodes()
        .isNotEmpty()
    }

    val coachConvs =
      academyRepo.observeDirectConversations(centerId, UserRole.COACH, coach.coachId).first()
    assertEquals(1, coachConvs.size)
    assertEquals(coach.coachId, coachConvs.first().creatorEntityId)

    showProfile = false
  }

  @Test
  fun allConversationStatusAndPersistenceScenarios_workEndToEnd() = runBlocking {
    val studentId = createStudent("طالب الاختبار", "77777777771")
    val coachId = "cch_001"

    // 1. Create new conversation & send first message (NEW = open)
    val studentConv =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = studentId,
            senderRole = UserRole.STUDENT,
            title = "سؤال عن التمرين",
            body = "مرحباً، متى يبدأ التمرين؟",
          ),
        )
        .getOrThrow()
    assertEquals(ConversationStatus.NEW, studentConv.status)
    assertFalse(studentConv.isClosed)

    // Starting another message while open reuses the same conversation instead of duplicating
    val reusedStudentConv =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = studentId,
            senderRole = UserRole.STUDENT,
            title = "رسالة إضافية",
            body = "هل هناك تدريب اليوم؟",
          ),
        )
        .getOrThrow()
    assertEquals(studentConv.conversationId, reusedStudentConv.conversationId)
    assertEquals(2, reusedStudentConv.messages.size)

    // 2. Manager replies to student -> status becomes REPLIED (still open!)
    val mgrReplyToStudent =
      academyRepo
        .sendConversationReply(
          SendConversationReplyRequest(
            centerId = centerId,
            conversationId = studentConv.conversationId,
            senderEntityId = "MANAGER",
            senderRole = UserRole.MANAGER,
            body = "نعم، الساعة 18:00.",
          ),
        )
        .getOrThrow()
    assertEquals("نعم، الساعة 18:00.", mgrReplyToStudent.body)

    // 3. Coach starts conversation and manager replies -> REPLIED
    val coachConv =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = coachId,
            senderRole = UserRole.COACH,
            title = "جدول الحصص",
            body = "أحتاج تأكيد القاعة.",
          ),
        )
        .getOrThrow()
    academyRepo
      .sendConversationReply(
        SendConversationReplyRequest(
          centerId = centerId,
          conversationId = coachConv.conversationId,
          senderEntityId = "MANAGER",
          senderRole = UserRole.MANAGER,
          body = "القاعة رقم 2 جاهزة.",
        ),
      )
      .getOrThrow()

    // 4. Student sends additional message while UNDER_REVIEW -> allowed!
    academyRepo
      .updateConversationStatus(
        centerId = centerId,
        conversationId = studentConv.conversationId,
        newStatus = ConversationStatus.UNDER_REVIEW,
        actorRole = UserRole.MANAGER,
        actorId = "mgr_1",
      )
      .getOrThrow()
    val studentUnderReviewReply =
      academyRepo.sendConversationReply(
        SendConversationReplyRequest(
          centerId = centerId,
          conversationId = studentConv.conversationId,
          senderEntityId = studentId,
          senderRole = UserRole.STUDENT,
          body = "شكراً، هل أحضر القفازات؟",
        ),
      )
    assertTrue(studentUnderReviewReply.isSuccess)

    // 5. Coach sends additional message while REPLIED -> allowed!
    val coachRepliedFollowup =
      academyRepo.sendConversationReply(
        SendConversationReplyRequest(
          centerId = centerId,
          conversationId = coachConv.conversationId,
          senderEntityId = coachId,
          senderRole = UserRole.COACH,
          body = "ممتاز، تم الاستلام.",
        ),
      )
    assertTrue(coachRepliedFollowup.isSuccess)

    // 6. Close conversation -> sending is blocked with CONVERSATION_CLOSED
    val closedConv =
      academyRepo
        .updateConversationStatus(
          centerId = centerId,
          conversationId = studentConv.conversationId,
          newStatus = ConversationStatus.CLOSED,
          actorRole = UserRole.MANAGER,
          actorId = "mgr_1",
        )
        .getOrThrow()
    assertTrue(closedConv.isClosed)
    assertEquals(ConversationStatus.CLOSED, closedConv.status)

    val blockedReply =
      academyRepo.sendConversationReply(
        SendConversationReplyRequest(
          centerId = centerId,
          conversationId = studentConv.conversationId,
          senderEntityId = studentId,
          senderRole = UserRole.STUDENT,
          body = "رسالة بعد الإغلاق",
        ),
      )
    assertTrue(blockedReply.isFailure)
    assertEquals(
      MessageErrorCode.CONVERSATION_CLOSED,
      (blockedReply.exceptionOrNull() as? MessageException)?.code,
    )

    // 7. Reopen conversation -> sending works again
    val reopenedConv =
      academyRepo
        .updateConversationStatus(
          centerId = centerId,
          conversationId = studentConv.conversationId,
          newStatus = ConversationStatus.UNDER_REVIEW,
          actorRole = UserRole.MANAGER,
          actorId = "mgr_1",
        )
        .getOrThrow()
    assertFalse(reopenedConv.isClosed)
    assertEquals(ConversationStatus.UNDER_REVIEW, reopenedConv.status)

    val afterReopenReply =
      academyRepo.sendConversationReply(
        SendConversationReplyRequest(
          centerId = centerId,
          conversationId = studentConv.conversationId,
          senderEntityId = studentId,
          senderRole = UserRole.STUDENT,
          body = "شكراً على إعادة الفتح!",
        ),
      )
    assertTrue(afterReopenReply.isSuccess)

    // 8 & 9. Verify persisted state and messages directly from Room DAO
    val persistedStudentConv =
      db.messagingDao().getConversationById(centerId, studentConv.conversationId)
    assertNotNull(persistedStudentConv)
    assertEquals(ConversationStatus.NEW, persistedStudentConv!!.status)
    val persistedMessages =
      db.messagingDao().getDirectMessagesForConversation(centerId, studentConv.conversationId)
    assertEquals(5, persistedMessages.size)
  }

  @Test
  fun migration9To10_preservesExistingMessagesAndCreatesAuditAndActivityTables() {
    val migDbFile = File(tempDir, "migration_v9_to_v10.db")
    val helper =
      FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context)
          .name(migDbFile.absolutePath)
          .callback(
            object : SupportSQLiteOpenHelper.Callback(9) {
              override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                  """
                  CREATE TABLE direct_messages (
                    messageId TEXT NOT NULL PRIMARY KEY,
                    conversationId TEXT NOT NULL,
                    centerId TEXT NOT NULL,
                    senderEntityId TEXT NOT NULL,
                    senderRole TEXT NOT NULL,
                    senderNameAr TEXT NOT NULL,
                    senderNameTr TEXT NOT NULL,
                    recipientEntityId TEXT NOT NULL,
                    recipientRole TEXT NOT NULL,
                    body TEXT NOT NULL,
                    createdAtEpochMs INTEGER NOT NULL,
                    isRead INTEGER NOT NULL,
                    readAtEpochMs INTEGER
                  )
                  """.trimIndent(),
                )
                db.execSQL(
                  "INSERT INTO direct_messages VALUES ('dm_1','conv_1','ctr_1','stu_1','STUDENT','أحمد','Ahmet','MANAGER','MANAGER','رسالة قديمة',1000,0,NULL)",
                )
              }
              override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            },
          )
          .build(),
      )
    val v9Db = helper.writableDatabase
    AcademyDatabase.MIGRATION_9_10.migrate(v9Db)

    v9Db.query("SELECT body, isEdited, isDeleted FROM direct_messages WHERE messageId = 'dm_1'").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals("رسالة قديمة", c.getString(0))
      assertEquals(0, c.getInt(1))
      assertEquals(0, c.getInt(2))
    }
    v9Db.query("SELECT COUNT(*) FROM direct_message_audit_logs").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(0, c.getInt(0))
    }
    v9Db.query("SELECT COUNT(*) FROM user_activity").use { c ->
      assertTrue(c.moveToFirst())
      assertEquals(0, c.getInt(0))
    }
    v9Db.close()
  }

  @Test
  fun editAndSoftDeleteDirectMessages_enforcePermissionsAuditLogAndScrubBody(): Unit = runBlocking {
    val studentId = createStudent("سامي الحسن", "99999999991")
    val conv =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = studentId,
            senderRole = UserRole.STUDENT,
            title = "اختبار التعديل والحذف",
            body = "النص الأصلي",
          ),
        )
        .getOrThrow()
    val studentMsg = conv.messages.first()

    // Non-sender (manager) cannot edit student's message
    val mgrEditAttempt =
      academyRepo.editDirectMessage(
        EditDirectMessageRequest(
          centerId = centerId,
          conversationId = conv.conversationId,
          messageId = studentMsg.messageId,
          actorEntityId = "MANAGER",
          actorRole = UserRole.MANAGER,
          newBody = "تعديل غير مصرح",
        ),
      )
    assertTrue(mgrEditAttempt.isFailure)
    assertEquals(
      MessageErrorCode.PERMISSION_DENIED,
      (mgrEditAttempt.exceptionOrNull() as? MessageException)?.code,
    )

    // Sender edits their own message successfully
    val edited =
      academyRepo
        .editDirectMessage(
          EditDirectMessageRequest(
            centerId = centerId,
            conversationId = conv.conversationId,
            messageId = studentMsg.messageId,
            actorEntityId = studentId,
            actorRole = UserRole.STUDENT,
            newBody = "النص بعد التعديل",
          ),
        )
        .getOrThrow()
    assertTrue(edited.isEdited)
    assertEquals("النص بعد التعديل", edited.body)
    assertNotNull(edited.editedAtEpochMs)
    assertEquals(studentId, edited.editedBy)

    // Manager replies
    val mgrReply =
      academyRepo
        .sendConversationReply(
          SendConversationReplyRequest(
            centerId = centerId,
            conversationId = conv.conversationId,
            senderEntityId = "MANAGER",
            senderRole = UserRole.MANAGER,
            body = "رد الإدارة",
          ),
        )
        .getOrThrow()

    // Close conversation -> student cannot edit or delete when CLOSED
    academyRepo
      .updateConversationStatus(centerId, conv.conversationId, ConversationStatus.CLOSED, UserRole.MANAGER, "mgr_1")
      .getOrThrow()
    val editWhenClosed =
      academyRepo.editDirectMessage(
        EditDirectMessageRequest(
          centerId = centerId,
          conversationId = conv.conversationId,
          messageId = studentMsg.messageId,
          actorEntityId = studentId,
          actorRole = UserRole.STUDENT,
          newBody = "تعديل أثناء الإغلاق",
        ),
      )
    assertEquals(MessageErrorCode.CONVERSATION_CLOSED, (editWhenClosed.exceptionOrNull() as? MessageException)?.code)

    val studentDeleteWhenClosed =
      academyRepo.softDeleteDirectMessage(
        DeleteDirectMessageRequest(
          centerId = centerId,
          conversationId = conv.conversationId,
          messageId = studentMsg.messageId,
          actorEntityId = studentId,
          actorRole = UserRole.STUDENT,
        ),
      )
    assertEquals(
      MessageErrorCode.CONVERSATION_CLOSED,
      (studentDeleteWhenClosed.exceptionOrNull() as? MessageException)?.code,
    )

    // Manager CAN soft-delete even when CLOSED; body is scrubbed to ""
    val mgrDeleted =
      academyRepo
        .softDeleteDirectMessage(
          DeleteDirectMessageRequest(
            centerId = centerId,
            conversationId = conv.conversationId,
            messageId = studentMsg.messageId,
            actorEntityId = "MANAGER",
            actorRole = UserRole.MANAGER,
            reason = "مخالفة",
          ),
        )
        .getOrThrow()
    assertTrue(mgrDeleted.isDeleted)
    assertEquals("", mgrDeleted.body)
    assertNotNull(mgrDeleted.deletedAtEpochMs)
    assertEquals("MANAGER", mgrDeleted.deletedBy)

    // Repeat delete returns MESSAGE_ALREADY_DELETED
    val repeatDelete =
      academyRepo.softDeleteDirectMessage(
        DeleteDirectMessageRequest(
          centerId = centerId,
          conversationId = conv.conversationId,
          messageId = studentMsg.messageId,
          actorEntityId = "MANAGER",
          actorRole = UserRole.MANAGER,
        ),
      )
    assertEquals(
      MessageErrorCode.MESSAGE_ALREADY_DELETED,
      (repeatDelete.exceptionOrNull() as? MessageException)?.code,
    )

    // Audit logs: manager can read; student is denied
    val studentAudit =
      academyRepo.getDirectMessageAuditLogs(centerId, studentMsg.messageId, UserRole.STUDENT)
    assertEquals(MessageErrorCode.PERMISSION_DENIED, (studentAudit.exceptionOrNull() as? MessageException)?.code)

    val mgrAudit =
      academyRepo.getDirectMessageAuditLogs(centerId, studentMsg.messageId, UserRole.MANAGER).getOrThrow()
    assertEquals(2, mgrAudit.size)
    val editLog = mgrAudit.first { it.actionType == DirectMessageAuditAction.EDIT }
    val deleteLog = mgrAudit.first { it.actionType == DirectMessageAuditAction.SOFT_DELETE }
    assertEquals("النص الأصلي", editLog.oldBody)
    assertEquals("النص بعد التعديل", editLog.newBody)
    assertEquals("مخالفة", deleteLog.reason)

    // Ensure manager's own reply is untouched
    val allMsgs = academyRepo.observeDirectMessages(centerId, conv.conversationId).first()
    assertEquals("رد الإدارة", allMsgs.first { it.messageId == mgrReply.messageId }.body)
  }

  @Test
  fun localUserActivity_recordsAndComputesActiveWindow(): Unit = runBlocking {
    val now = 1_700_000_000_000L
    academyRepo.recordUserActivity(centerId, "stu_act_1", UserRole.STUDENT, now - 60_000L)
    academyRepo.recordUserActivity(centerId, "cch_act_1", UserRole.COACH, now - 10 * 60_000L)

    val activities = academyRepo.observeUserActivityByCenter(centerId).first()
    val stuRec = activities.first { it.userId == "stu_act_1" && it.userRole == UserRole.STUDENT }
    val cchRec = activities.first { it.userId == "cch_act_1" && it.userRole == UserRole.COACH }

    assertTrue(stuRec.isActiveRecently(nowEpochMs = now))
    assertFalse(cchRec.isActiveRecently(nowEpochMs = now))
  }

  @Test
  fun unifiedConversations_sortByLatestMessageDesc_andFallbackOnSoftDelete(): Unit = runBlocking {
    val s1 = createStudent("أحمد الأول", "77777777771")
    val s2 = createStudent("محمد الثاني", "77777777772")

    val conv1 =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = s1,
            senderRole = UserRole.STUDENT,
            title = "الأولى",
            body = "رسالة أولى قديمة",
          ),
        )
        .getOrThrow()
    Thread.sleep(20)
    val conv2 =
      academyRepo
        .startConversation(
          StartConversationRequest(
            centerId = centerId,
            senderEntityId = s2,
            senderRole = UserRole.STUDENT,
            title = "الثانية",
            body = "رسالة ثانية أحدث",
          ),
        )
        .getOrThrow()

    // conv2 must be on top initially
    val listInitial = academyRepo.observeDirectConversations(centerId, UserRole.MANAGER, "MANAGER").first()
    assertEquals(conv2.conversationId, listInitial[0].conversationId)
    assertEquals(conv1.conversationId, listInitial[1].conversationId)

    // Reply in conv1 -> conv1 must immediately move to the top
    Thread.sleep(20)
    val replyInConv1 =
      academyRepo
        .sendConversationReply(
          SendConversationReplyRequest(
            centerId = centerId,
            conversationId = conv1.conversationId,
            senderEntityId = "MANAGER",
            senderRole = UserRole.MANAGER,
            body = "رد أحدث ينقل الأولى للأعلى",
          ),
        )
        .getOrThrow()

    val listAfterReply = academyRepo.observeDirectConversations(centerId, UserRole.MANAGER, "MANAGER").first()
    assertEquals(conv1.conversationId, listAfterReply[0].conversationId)
    assertEquals("رد أحدث ينقل الأولى للأعلى", listAfterReply[0].lastMessageSnippet)
    assertEquals(conv2.conversationId, listAfterReply[1].conversationId)

    // Soft-delete the latest message in conv1 -> preview falls back to previous non-deleted message & its timestamp
    academyRepo
      .softDeleteDirectMessage(
        DeleteDirectMessageRequest(
          centerId = centerId,
          conversationId = conv1.conversationId,
          messageId = replyInConv1.messageId,
          actorEntityId = "MANAGER",
          actorRole = UserRole.MANAGER,
          reason = "حذف تجربة",
        ),
      )
      .getOrThrow()

    val listAfterDelete = academyRepo.observeDirectConversations(centerId, UserRole.MANAGER, "MANAGER").first()
    assertEquals(conv2.conversationId, listAfterDelete[0].conversationId)
    assertEquals(conv1.conversationId, listAfterDelete[1].conversationId)
    assertEquals("رسالة أولى قديمة", listAfterDelete[1].lastMessageSnippet)
  }
}
