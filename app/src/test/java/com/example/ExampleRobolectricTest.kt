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
          "tag_name": "v1.1.3",
          "name": "Debels Tech Academy v1.1.3",
          "draft": false,
          "prerelease": false,
          "published_at": "2026-12-09T06:00:00Z",
          "html_url": "https://github.com/destinyabels/debels-tech-academy/releases/tag/v1.1.3",
          "body": "Fixed Admin ID mutation and preserved student records across updates.",
          "assets": [
            {
              "name": "debels-tech-academy-v1.1.3-release.apk",
              "browser_download_url": "https://github.com/destinyabels/debels-tech-academy/releases/download/v1.1.3/debels-tech-academy-v1.1.3-release.apk",
              "size": 18500000
            }
          ]
        },
        {
          "tag_name": "v1.1.2",
          "name": "Debels Tech Academy v1.1.2",
          "draft": false,
          "prerelease": false,
          "published_at": "2026-12-08T18:00:00Z",
          "html_url": "https://github.com/destinyabels/debels-tech-academy/releases/tag/v1.1.2",
          "body": "Installable package reliability fix.",
          "assets": []
        }
      ]
    """.trimIndent()

    val entries = AppUpdateChecker.parseReleaseIssuesJson(rawReleasesJson, currentVersion = "1.1.2")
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
}
