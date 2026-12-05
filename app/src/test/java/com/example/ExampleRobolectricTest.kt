package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.FirebaseSafety
import org.junit.Assert.assertEquals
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
}
