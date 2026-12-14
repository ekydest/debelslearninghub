package com.example.util

import android.util.Log
import com.example.BuildConfig
import com.example.security.AppSecurityHardening
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

data class IssuedCertificatePayload(
    val certificateCode: String,
    val verifyUrl: String
)

object CertificateIssuerService {

    const val ISSUE_CERTIFICATE_ENDPOINT =
        "https://wgfkhgismsezfyetyiws.supabase.co/functions/v1/issue-certificate"

    const val ISSUANCE_FAILED_MESSAGE = "Could not issue certificate, please try again"

    fun todayIsoDate(now: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)

    fun buildRequestJson(
        fullName: String,
        courseName: String,
        issueDate: String,
        score: Long
    ): String {
        return JSONObject().apply {
            put("full_name", fullName.trim())
            put("course_name", courseName.trim())
            put("issue_date", issueDate.trim())
            put("score", score.coerceIn(0L, 100L))
        }.toString()
    }

    fun parseResponseJson(rawJson: String): Result<IssuedCertificatePayload> {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return Result.failure(IllegalStateException(ISSUANCE_FAILED_MESSAGE))
        val certificateCode = if (obj.isNull("certificate_code")) "" else obj.optString("certificate_code", "").trim()
        val verifyUrl = if (obj.isNull("verify_url")) "" else obj.optString("verify_url", "").trim()
        if (certificateCode.isBlank() || !AppSecurityHardening.verifyTrustedHttpsUrl(verifyUrl)) {
            return Result.failure(IllegalStateException(ISSUANCE_FAILED_MESSAGE))
        }
        return Result.success(
            IssuedCertificatePayload(
                certificateCode = certificateCode,
                verifyUrl = verifyUrl
            )
        )
    }

    suspend fun issueCertificate(
        fullName: String,
        courseName: String,
        issueDate: String = todayIsoDate(),
        score: Long,
        apiKey: String = BuildConfig.ISSUE_CERTIFICATE_API_KEY
    ): Result<IssuedCertificatePayload> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank() || cleanKey.startsWith("MY_") || cleanKey.startsWith("YOUR_")) {
            Log.e("CertificateIssuer", "ISSUE_CERTIFICATE_API_KEY is missing or unconfigured in Secrets.")
            return@withContext Result.failure(IllegalStateException(ISSUANCE_FAILED_MESSAGE))
        }
        if (!AppSecurityHardening.verifyTrustedHttpsUrl(ISSUE_CERTIFICATE_ENDPOINT)) {
            return@withContext Result.failure(IllegalStateException(ISSUANCE_FAILED_MESSAGE))
        }
        if (fullName.isBlank() || courseName.isBlank()) {
            return@withContext Result.failure(IllegalStateException(ISSUANCE_FAILED_MESSAGE))
        }

        val requestBody = buildRequestJson(
            fullName = fullName,
            courseName = courseName,
            issueDate = issueDate,
            score = score
        )

        var connection: HttpsURLConnection? = null
        try {
            val url = URL(ISSUE_CERTIFICATE_ENDPOINT)
            connection = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("x-api-key", cleanKey)
            }
            connection.outputStream.use { os ->
                os.write(requestBody.toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val bodyText = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
            if (code !in 200..299) {
                Log.w("CertificateIssuer", "Certificate endpoint returned HTTP $code")
                return@withContext Result.failure(IllegalStateException(ISSUANCE_FAILED_MESSAGE))
            }
            parseResponseJson(bodyText)
        } catch (e: Exception) {
            Log.w("CertificateIssuer", "Failed to issue certificate remotely", e)
            Result.failure(IllegalStateException(ISSUANCE_FAILED_MESSAGE))
        } finally {
            connection?.disconnect()
        }
    }
}
