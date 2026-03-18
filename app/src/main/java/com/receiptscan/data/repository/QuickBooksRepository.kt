package com.receiptscan.data.repository

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.receiptscan.data.local.entities.Receipt
import com.receiptscan.data.remote.api.QBEntityRef
import com.receiptscan.data.remote.api.QBExpenseDetail
import com.receiptscan.data.remote.api.QBLine
import com.receiptscan.data.remote.api.QBPurchaseRequest
import com.receiptscan.data.remote.api.QBRef
import com.receiptscan.data.remote.api.QBTokenResponse
import com.receiptscan.data.remote.api.QuickBooksApiService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Result for a single receipt upload attempt. */
data class QBUploadResult(
    val receipt: Receipt,
    val success: Boolean,
    val transactionId: String = "",
    val error: String = ""
)

@Singleton
class QuickBooksRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val qbApiService: QuickBooksApiService,
    private val okHttpClient: OkHttpClient
) {
    companion object {
        const val REDIRECT_URI = "receiptscan://qb-callback"
        private const val QB_SCOPE = "com.intuit.quickbooks.accounting"
        private const val AUTH_BASE = "https://appcenter.intuit.com/connect/oauth2"
        private const val TOKEN_URL = "https://oauth.platform.intuit.com/oauth2/v1/tokens/bearer"

        // Default expense account names (QB Online uses account names when value is unknown)
        private const val DEFAULT_EXPENSE_ACCOUNT = "Miscellaneous"
        private const val DEFAULT_BANK_ACCOUNT = "Checking"
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val gson = Gson()

    /** Build the OAuth 2.0 authorization URL to open in a browser. */
    fun buildAuthUrl(clientId: String, sandboxMode: Boolean): String {
        val base = AUTH_BASE
        return "$base?client_id=$clientId" +
                "&response_type=code" +
                "&scope=$QB_SCOPE" +
                "&redirect_uri=${Uri.encode(REDIRECT_URI)}" +
                "&state=receiptscan_qb_auth"
    }

    /**
     * Exchange an authorization code for access + refresh tokens.
     * Stores the tokens and realmId in SettingsRepository on success.
     */
    suspend fun exchangeCodeForTokens(
        code: String,
        realmId: String
    ): Result<Unit> {
        val clientId = settingsRepository.qbClientId.first()
        val clientSecret = settingsRepository.qbClientSecret.first()

        return try {
            val credentials = okio.ByteString.of(
                *"$clientId:$clientSecret".toByteArray()
            ).base64()

            val body = "grant_type=authorization_code" +
                    "&code=${Uri.encode(code)}" +
                    "&redirect_uri=${Uri.encode(REDIRECT_URI)}"

            val request = Request.Builder()
                .url(TOKEN_URL)
                .addHeader("Authorization", "Basic $credentials")
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .post(body.toRequestBody("application/x-www-form-urlencoded".toMediaType()))
                .build()

            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return Result.failure(Exception("Token exchange failed: ${response.code}"))
            }

            val tokenJson = response.body?.string() ?: ""
            val tokenResponse = gson.fromJson(tokenJson, QBTokenResponse::class.java)

            settingsRepository.saveQbTokens(
                accessToken = tokenResponse.access_token,
                refreshToken = tokenResponse.refresh_token,
                realmId = realmId
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Upload a list of receipts to QuickBooks as Purchase transactions.
     * Returns per-receipt results.
     */
    suspend fun uploadReceipts(receipts: List<Receipt>): List<QBUploadResult> {
        val accessToken = settingsRepository.qbAccessToken.first()
        val realmId = settingsRepository.qbRealmId.first()

        if (accessToken.isBlank() || realmId.isBlank()) {
            return receipts.map {
                QBUploadResult(it, false, error = "Not connected to QuickBooks. Authorize in Settings.")
            }
        }

        val authorization = "Bearer $accessToken"
        val results = mutableListOf<QBUploadResult>()

        for (receipt in receipts) {
            try {
                val purchaseRequest = buildPurchaseRequest(receipt)
                val response = qbApiService.createPurchase(realmId, authorization, body = purchaseRequest)

                if (!response.isSuccessful) {
                    results.add(QBUploadResult(receipt, false, error = "HTTP ${response.code()}: ${response.errorBody()?.string()}"))
                    continue
                }

                val txnId = response.body()?.Purchase?.Id ?: ""

                // Attach the receipt image if available
                if (receipt.imagePath.isNotBlank()) {
                    attachImage(realmId, authorization, txnId, receipt)
                }

                results.add(QBUploadResult(receipt, true, transactionId = txnId))
            } catch (e: Exception) {
                results.add(QBUploadResult(receipt, false, error = e.message ?: "Unknown error"))
            }
        }

        return results
    }

    private fun buildPurchaseRequest(receipt: Receipt): QBPurchaseRequest {
        val qbAccount = mapCategoryToQBAccount(receipt.category)
        val memo = buildString {
            append("Receipt #${receipt.id}")
            if (receipt.notes.isNotBlank()) append(" | ${receipt.notes}")
            if (receipt.jobProject.isNotBlank()) append(" | Project: ${receipt.jobProject}")
            if (receipt.tags.isNotBlank()) append(" | Tags: ${receipt.tags}")
        }

        return QBPurchaseRequest(
            PaymentType = "Cash",
            AccountRef = QBRef(name = DEFAULT_BANK_ACCOUNT),
            TotalAmt = receipt.totalAmount,
            TxnDate = dateFormat.format(receipt.date),
            EntityRef = if (receipt.vendor.isNotBlank()) QBEntityRef(name = receipt.vendor) else null,
            PrivateNote = memo,
            Line = listOf(
                QBLine(
                    Amount = receipt.totalAmount,
                    AccountBasedExpenseLineDetail = QBExpenseDetail(
                        AccountRef = QBRef(name = qbAccount)
                    ),
                    Description = "${receipt.vendor} - ${receipt.category}"
                )
            )
        )
    }

    private suspend fun attachImage(
        realmId: String,
        authorization: String,
        txnId: String,
        receipt: Receipt
    ) {
        try {
            val imageFile = File(receipt.imagePath)
            if (!imageFile.exists()) return

            val metadataJson = gson.toJson(
                mapOf(
                    "AttachableRef" to listOf(
                        mapOf("EntityRef" to mapOf("type" to "Purchase", "value" to txnId))
                    ),
                    "FileName" to imageFile.name,
                    "ContentType" to "image/jpeg"
                )
            )

            val metadataPart = metadataJson
                .toRequestBody("application/json".toMediaType())

            val filePart = okhttp3.MultipartBody.Part.createFormData(
                "file_content_01",
                imageFile.name,
                imageFile.readBytes().toRequestBody("image/jpeg".toMediaType())
            )

            qbApiService.uploadAttachment(realmId, authorization, metadataPart, filePart)
        } catch (_: Exception) {
            // Image attachment is best-effort; don't fail the whole upload
        }
    }

    /** Map our receipt categories to QuickBooks expense account names. */
    private fun mapCategoryToQBAccount(category: String): String = when (category) {
        "Client Meeting"   -> "Meals and Entertainment"
        "Job Materials"    -> "Job Supplies"
        "Travel & Fuel"    -> "Travel"
        "Office Supplies"  -> "Office Supplies"
        "Food & Dining"    -> "Meals and Entertainment"
        "Equipment"        -> "Equipment Rental"
        "Utilities"        -> "Utilities"
        "Marketing"        -> "Advertising"
        "Medical"          -> "Medical and Dental"
        "Shipping"         -> "Postage and Delivery"
        "Software"         -> "Computer and Internet Expenses"
        else               -> DEFAULT_EXPENSE_ACCOUNT
    }
}
