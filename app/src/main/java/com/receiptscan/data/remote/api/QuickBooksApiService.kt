package com.receiptscan.data.remote.api

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface QuickBooksApiService {

    /** Create an expense/purchase transaction in QuickBooks Online. */
    @POST("v3/company/{realmId}/purchase?minorversion=65")
    suspend fun createPurchase(
        @Path("realmId") realmId: String,
        @Header("Authorization") authorization: String,
        @Header("Accept") accept: String = "application/json",
        @Body purchase: QBPurchaseRequest
    ): Response<QBPurchaseResponse>

    /** Attach a receipt image to an existing purchase. */
    @Multipart
    @POST("v3/company/{realmId}/upload?minorversion=65")
    suspend fun uploadAttachment(
        @Path("realmId") realmId: String,
        @Header("Authorization") authorization: String,
        @Part metadata: RequestBody,
        @Part file: MultipartBody.Part
    ): Response<QBUploadResponse>
}

// ── Request models ─────────────────────────────────────────────────────────────

data class QBPurchaseRequest(
    val PaymentType: String = "Cash",
    val AccountRef: QBRef,
    val TotalAmt: Double,
    val TxnDate: String,               // "YYYY-MM-DD"
    val EntityRef: QBEntityRef? = null,
    val PrivateNote: String = "",
    val Line: List<QBLine>
)

data class QBRef(
    val value: String? = null,
    val name: String
)

data class QBEntityRef(
    val name: String,
    val type: String = "Vendor"
)

data class QBLine(
    val Amount: Double,
    val DetailType: String = "AccountBasedExpenseLineDetail",
    val AccountBasedExpenseLineDetail: QBExpenseDetail,
    val Description: String = ""
)

data class QBExpenseDetail(
    val AccountRef: QBRef,
    val BillableStatus: String = "NotBillable"
)

// ── Response models ────────────────────────────────────────────────────────────

data class QBPurchaseResponse(
    val Purchase: QBPurchaseEntity? = null
)

data class QBPurchaseEntity(
    val Id: String = "",
    val TxnDate: String = "",
    val TotalAmt: Double = 0.0
)

data class QBUploadResponse(
    val AttachableResponse: List<QBAttachableWrapper>? = null
)

data class QBAttachableWrapper(
    val Attachable: QBAttachable? = null
)

data class QBAttachable(
    val Id: String = "",
    val FileName: String = ""
)

// ── OAuth token response ───────────────────────────────────────────────────────

data class QBTokenResponse(
    val access_token: String = "",
    val refresh_token: String = "",
    val token_type: String = "",
    val expires_in: Int = 0
)
