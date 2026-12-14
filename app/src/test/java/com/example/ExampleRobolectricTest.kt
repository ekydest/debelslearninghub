package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.FirebaseSafety
import com.example.auth.LocalAuthManager
import com.example.data.local.LocalLmsStore
import com.example.data.model.UserRole
import com.example.util.AppUpdateChecker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context and check FirebaseSafety does not throw`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Debels Academy", appName)
    // Calling FirebaseSafety must never throw regardless of google-services presence
    FirebaseSafety.isFirebaseAvailable(context)
    FirebaseSafety.safeAuth(context)
    FirebaseSafety.safeFirestore(context, context.getString(R.string.firestore_database_id))
  }

  @Test
  fun `parseReleaseIssuesJson parses GitHub releases cleanly`() {
    val rawReleasesJson = """
      [
        {
          "tag_name": "v2.0.0",
          "name": "Debels Tech Academy v2.0.0",
          "draft": false,
          "prerelease": false,
          "published_at": "2026-12-14T06:00:00Z",
          "html_url": "https://github.com/destinyabels/debels-tech-academy/releases/tag/v2.0.0",
          "body": "Modular AI course studio and resilient GitHub release updater.",
          "assets": [
            {
              "name": "debels-tech-academy-v2.0.0-release.apk",
              "browser_download_url": "https://github.com/destinyabels/debels-tech-academy/releases/download/v2.0.0/debels-tech-academy-v2.0.0-release.apk",
              "size": 24500000
            }
          ]
        },
        {
          "tag_name": "v1.1.3",
          "name": "Debels Tech Academy v1.1.3",
          "draft": false,
          "prerelease": false,
          "published_at": "2026-12-09T06:00:00Z",
          "html_url": "https://github.com/destinyabels/debels-tech-academy/releases/tag/v1.1.3",
          "body": "Fixed Admin ID mutation and preserved student records across updates.",
          "assets": []
        }
      ]
    """.trimIndent()

    val entries = AppUpdateChecker.parseReleaseIssuesJson(rawReleasesJson, currentVersion = "1.1.3")
    assertEquals(2, entries.size)
    assertTrue(entries[0].isNewerThanInstalled)
    assertFalse(entries[0].isCurrentVersion)
    assertTrue(entries[0].releaseInfo.isDirectApk)
    assertFalse(entries[1].isNewerThanInstalled)
    assertTrue(entries[1].isCurrentVersion)
  }

  @Test
  fun `super admin ID stays canonical across Google sync and students survive app re-instantiation`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val auth = LocalAuthManager(context)

    // Register a student first
    val regResult = auth.registerAccount("Chinedu Okafor", "chinedu@example.com", "pass12345")
    assertTrue(regResult.isSuccess)
    val studentUid = regResult.getOrThrow().uid

    // Sync Admin with a random external Google UID — Admin primary UID MUST stay canonical
    val syncedAdmin = auth.syncExternalAccount(
      email = LocalAuthManager.SUPER_ADMIN_EMAIL,
      fullName = "Debels Super Admin",
      passwordIfKnown = null,
      preferredUid = "random_google_uid_after_update_999"
    )
    assertEquals(LocalAuthManager.CANONICAL_SUPER_ADMIN_ID, syncedAdmin.uid)
    assertEquals(UserRole.SUPER_ADMIN, syncedAdmin.role)

    // Re-create store & auth manager (simulating app restart/update)
    val authAfterUpdate = LocalAuthManager(context)
    val storeAfterUpdate = LocalLmsStore(context)
    val adminProfile = storeAfterUpdate.ensureUserBootstrapped(
      userId = LocalAuthManager.CANONICAL_SUPER_ADMIN_ID,
      email = LocalAuthManager.SUPER_ADMIN_EMAIL,
      displayName = "Debels Super Admin"
    )
    assertEquals(LocalAuthManager.CANONICAL_SUPER_ADMIN_ID, adminProfile.userId)
    assertEquals(UserRole.SUPER_ADMIN.name, adminProfile.role)
    val allUsers = storeAfterUpdate.observeAllUsers().first()
    assertTrue(allUsers.any { it.userId == studentUid && it.email == "chinedu@example.com" })
    assertTrue(authAfterUpdate.getAllAccounts().any { it.email == "chinedu@example.com" })
  }

  @Test
  fun `certificate issuance requires server certificate code and verify_url and supports verify lookup`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = LocalLmsStore(context)
    val userId = "usr_cert_test"
    store.ensureUserBootstrapped(userId, "cert.student@example.com", "Cert Student")

    val course = com.example.data.seed.DefaultCatalog.courses.first()
    val lessons = com.example.data.seed.DefaultCatalog.lessonsByCourse[course.id].orEmpty()
    val allLessonIds = lessons.map { it.id }
    store.enrollInCourse(userId, course, lessons.size)
    lessons.forEach { lesson ->
      store.markLessonCompleted(userId, course, lesson.id, allLessonIds)
    }
    val exam = com.example.data.seed.DefaultCatalog.examinations.first { it.courseId == course.id }
    store.recordExamAttempt(
      userId = userId,
      exam = exam,
      studentName = "Cert Student",
      attemptNumber = 1L,
      objectiveScorePercent = 92L,
      finalScorePercent = 92L,
      passed = true,
      hasShortAnswers = false,
      shortAnswersSummary = ""
    )

    val payRef = "DTA-TRF-CERT1"
    store.submitBankPaymentWithReceipt(
      userId = userId,
      studentName = "Cert Student",
      studentEmail = "cert.student@example.com",
      courseId = course.id,
      courseTitle = course.title,
      paymentType = "CERTIFICATION",
      tier = "STANDARD",
      amountNgn = 5000L,
      reference = payRef,
      channel = "BANK_TRANSFER",
      payerName = "Cert Student",
      payerBank = "Moniepoint MFB",
      transferReference = "MP123456",
      receiptFileName = "receipt.jpg",
      receiptImageBase64 = "ZmFrZQ=="
    )
    val payment = store.observeUserPayments(userId).first().first { it.reference == payRef }
    store.reviewBankPayment(
      actorEmail = LocalAuthManager.SUPER_ADMIN_EMAIL,
      payment = payment,
      newStatus = "VERIFIED",
      verified = true,
      note = "Approved"
    )

    val rejected = store.issueCertificateAfterVerification(
      userId = userId,
      studentName = "Cert Student",
      course = course,
      tier = "STANDARD",
      paymentReference = payRef,
      certificateCode = "",
      verifyUrl = "",
      issueDate = "2026-12-13",
      finalScore = 92L
    )
    assertTrue(rejected.isFailure)

    val issued = store.issueCertificateAfterVerification(
      userId = userId,
      studentName = "Cert Student",
      course = course,
      tier = "STANDARD",
      paymentReference = payRef,
      certificateCode = "BACKEND-CODE-42",
      verifyUrl = "https://wgfkhgismsezfyetyiws.supabase.co/verify/BACKEND-CODE-42",
      issueDate = "2026-12-13",
      finalScore = 92L
    )
    assertTrue(issued.isSuccess)
    val cert = issued.getOrThrow()
    assertEquals("BACKEND-CODE-42", cert.certificateNumber)
    assertEquals("BACKEND-CODE-42", cert.verificationCode)
    assertEquals("https://wgfkhgismsezfyetyiws.supabase.co/verify/BACKEND-CODE-42", cert.verifyUrl)
    assertEquals(92L, cert.finalScore)

    assertEquals(cert.id, store.verifyCertificate("BACKEND-CODE-42")?.id)
    assertEquals(cert.id, store.verifyCertificate("https://wgfkhgismsezfyetyiws.supabase.co/verify/BACKEND-CODE-42")?.id)

    val reqJson = com.example.util.CertificateIssuerService.buildRequestJson(
      fullName = "Cert Student",
      courseName = course.title,
      issueDate = "2026-12-13",
      score = 92L
    )
    assertTrue(reqJson.contains(""""full_name":"Cert Student""""))
    assertTrue(reqJson.contains(""""issue_date":"2026-12-13""""))
    assertTrue(reqJson.contains(""""score":92"""))
    assertTrue(
      com.example.util.CertificateIssuerService.parseResponseJson(
        """{"certificate_code":"BACKEND-CODE-42","verify_url":"https://wgfkhgismsezfyetyiws.supabase.co/verify/BACKEND-CODE-42"}"""
      ).isSuccess
    )
    assertTrue(
      com.example.util.CertificateIssuerService.parseResponseJson(
        """{"certificate_code":null,"verify_url":"https://wgfkhgismsezfyetyiws.supabase.co/verify/x"}"""
      ).isFailure
    )
  }
}
