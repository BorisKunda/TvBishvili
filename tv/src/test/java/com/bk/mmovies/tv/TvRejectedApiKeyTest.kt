package com.bk.mmovies.tv

import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bk.mmovies.data.source.local.preferences.AuthCredentialsSharedPrefs
import com.bk.mmovies.data.source.remote.IS_PROXY_ENABLED
import com.bk.mmovies.data.source.remote.QUERY_PARAM_API_KEY
import com.bk.mmovies.data.source.remote.interceptor.ApiKeyRejectionInterceptor
import com.bk.mmovies.keystore.FakeAndroidKeyStoreRule
import com.google.gson.Gson
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Duration

private const val REJECTED_KEY = "rejected-key"
private const val INVALID_KEY_BODY =
        """{"status_code":7,"status_message":"Invalid API key.","success":false}"""
private const val CLOCK_STEP_MILLIS = 100L
private const val MAX_CLOCK_STEPS = 100

@RunWith(AndroidJUnit4::class)
class TvRejectedApiKeyTest {

    @get:Rule(order = 0)
    val fakeAndroidKeyStoreRule = FakeAndroidKeyStoreRule()

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    private val application: TvApp = ApplicationProvider.getApplicationContext()
    private val mockWebServer = MockWebServer()
    private lateinit var apiKeyStorage: AuthCredentialsSharedPrefs

    @Before
    fun setUp() {
        apiKeyStorage = AuthCredentialsSharedPrefs(application)
        apiKeyStorage.saveSharedPrefApiKey(REJECTED_KEY)
        mockWebServer.start()
        composeRule.mainClock.autoAdvance = false
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
        apiKeyStorage.removeApiKey()
    }

    @Test
    fun rejectedKeyIsDiscardedAndKeyEntryScreenIsShown() {
        assumeFalse(IS_PROXY_ENABLED)
        ActivityScenario.launch(TvMainActivity::class.java).use { scenario ->
            lateinit var activity: TvMainActivity
            scenario.onActivity { activity = it }
            val guestButtonText = activity.getString(com.bk.mmovies.core.R.string.continue_as_guest)
            val keyEntryText = activity.getString(com.bk.mmovies.core.R.string.error_missing_api_key_title)
            advanceUntilTextShown(guestButtonText)
            val interceptor = ApiKeyRejectionInterceptor(
                    apiKeyStorage,
                    application.apiKeyRefresherHolder,
                    activity.apiKeyRejectionEvents,
                    Gson()
                                                        ).apply { isProxyEnabled = false }
            mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody(INVALID_KEY_BODY))
            val url = mockWebServer.url("/3/movie/popular")
                    .newBuilder()
                    .addQueryParameter(QUERY_PARAM_API_KEY, REJECTED_KEY)
                    .build()

            val responseCode = OkHttpClient.Builder()
                    .addInterceptor(interceptor)
                    .build()
                    .newCall(Request.Builder().url(url).build())
                    .execute()
                    .use { it.code }

            assertEquals(401, responseCode)
            assertNull(apiKeyStorage.getSharedPrefApiKey())
            advanceUntilTextShown(keyEntryText)
        }
    }

    private fun advanceUntilTextShown(text: String) {
        repeat(MAX_CLOCK_STEPS) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(CLOCK_STEP_MILLIS))
            composeRule.mainClock.advanceTimeBy(CLOCK_STEP_MILLIS)
            if (composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()) return
        }
        fail("Text never shown: $text")
    }
}
