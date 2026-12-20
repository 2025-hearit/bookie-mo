package com.bookie.app.data.billing

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * bookie-backend `contracts/openapi.yaml` 의 billing 부분.
 *
 * @param client 토큰을 붙이고 401 이면 한 번 갱신하는 클라이언트 (`DefaultAuthRepository.authorizedClient`).
 *  `expectSuccess = true` 라 2xx 가 아니면 예외를 던진다. 202(결제 대기)는 성공이다.
 */
internal class BillingApi(
    private val client: HttpClient,
) {
    /** `GET /v1/store/products?platform=` */
    suspend fun products(platform: String): List<StoreProductDto> =
        client.get("v1/store/products") { parameter("platform", platform) }.body()

    /** `POST /v1/purchases/google`. 200 purchased·revoked, 202 pending */
    suspend fun submitGoogle(
        productId: String,
        purchaseToken: String,
    ): PurchaseDto = post("v1/purchases/google", GooglePurchaseRequest(productId, purchaseToken))

    /** `POST /v1/purchases/apple`. iOS(StoreKit 2)를 붙일 때 쓴다. */
    suspend fun submitApple(signedTransaction: String): PurchaseDto = post("v1/purchases/apple", ApplePurchaseRequest(signedTransaction))

    /** `POST /v1/purchases/restore`. 한 번에 [MAX_RESTORE] 개까지 */
    suspend fun restore(request: RestoreRequest): RestoreDto = post("v1/purchases/restore", request)

    private suspend inline fun <reified B, reified T> post(
        path: String,
        body: B,
    ): T =
        client
            .post(path) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }.body()

    companion object {
        const val MAX_RESTORE = 100
    }
}

@Serializable
internal data class StoreProductDto(
    val book: String,
    @SerialName("product_id") val productId: String,
    val title: String,
    val owned: Boolean,
)

@Serializable
internal data class GooglePurchaseRequest(
    @SerialName("product_id") val productId: String,
    @SerialName("purchase_token") val purchaseToken: String,
)

@Serializable
internal data class ApplePurchaseRequest(
    @SerialName("signed_transaction") val signedTransaction: String,
)

@Serializable
internal data class RestoreRequest(
    val google: List<GooglePurchaseRequest> = emptyList(),
    val apple: List<String> = emptyList(),
)

@Serializable
internal data class PurchaseDto(
    val book: String,
    @SerialName("product_id") val productId: String,
    val store: String,
    /** purchased | pending | revoked */
    val state: String,
    val owned: Boolean,
) {
    companion object {
        const val PURCHASED = "purchased"
        const val PENDING = "pending"
        const val REVOKED = "revoked"
    }
}

@Serializable
internal data class EntitlementDto(
    val book: String,
    val store: String,
)

@Serializable
internal data class RestoreErrorDto(
    val store: String,
    @SerialName("product_id") val productId: String? = null,
    val status: Int,
)

@Serializable
internal data class RestoreDto(
    val entitlements: List<EntitlementDto>,
    val purchases: List<PurchaseDto>,
    val errors: List<RestoreErrorDto>,
)
