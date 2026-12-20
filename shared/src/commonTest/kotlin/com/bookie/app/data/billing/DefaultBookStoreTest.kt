package com.bookie.app.data.billing

import com.bookie.app.domain.billing.BillingError
import com.bookie.app.domain.billing.BookStoreEvent
import com.bookie.app.domain.billing.StoreBilling
import com.bookie.app.domain.billing.StoreBillingException
import com.bookie.app.domain.billing.StoreFailure
import com.bookie.app.domain.billing.StorePlatform
import com.bookie.app.domain.billing.StoreProductDetails
import com.bookie.app.domain.billing.StorePurchase
import com.bookie.app.domain.billing.StorePurchaseUpdate
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultBookStoreTest {
    /** 백엔드 흉내. bookie-backend `contracts/openapi.yaml` 의 billing 응답 모양 */
    private class FakeServer {
        val owned = mutableSetOf<String>()
        val requests = mutableListOf<Pair<String, JsonObject?>>()

        /** purchase token → (상태 코드, state). 없으면 purchased */
        val googleReplies = mutableMapOf<String, Pair<Int, String>>()
        var productsStatus = 200
        var platform: String? = null

        fun handle(
            scope: MockRequestHandleScope,
            request: HttpRequestData,
        ): HttpResponseData {
            val path = request.url.encodedPath
            val body =
                (request.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString()?.let {
                    Json
                        .parseToJsonElement(
                            it,
                        ).jsonObject
                }
            requests += "${request.method.value} $path" to body
            return when (path) {
                "/v1/store/products" -> {
                    platform = request.url.parameters["platform"]
                    if (productsStatus != 200) return scope.json("""{"status":$productsStatus}""", productsStatus)
                    scope.json(
                        """[{"book":"demian","product_id":"book_demian","title":"데미안","owned":${"demian" in owned}},
                            {"book":"tale","product_id":"book_tale","title":"이야기","owned":${"tale" in owned}}]""",
                    )
                }

                "/v1/purchases/google" -> {
                    val token = body!!["purchase_token"]!!.jsonPrimitive.content
                    val productId = body["product_id"]!!.jsonPrimitive.content
                    googleReply(scope, token, productId)
                }

                "/v1/purchases/restore" -> {
                    val purchases = mutableListOf<String>()
                    val errors = mutableListOf<String>()
                    body!!["google"]!!.jsonArray.forEach { item ->
                        val token = item.jsonObject["purchase_token"]!!.jsonPrimitive.content
                        val productId = item.jsonObject["product_id"]!!.jsonPrimitive.content
                        val (status, state) = googleReplies[token] ?: (200 to "purchased")
                        if (status >= 400) {
                            errors += """{"store":"google","product_id":"$productId","status":$status,"detail":"x"}"""
                        } else {
                            if (state == "purchased") owned += productId.removePrefix("book_")
                            purchases += purchaseJson(productId, state)
                        }
                    }
                    val entitlements = owned.joinToString(",") { """{"book":"$it","store":"google"}""" }
                    scope.json("""{"entitlements":[$entitlements],"purchases":$purchases,"errors":$errors}""")
                }

                else -> {
                    scope.json("""{"status":404}""", 404)
                }
            }
        }

        private fun googleReply(
            scope: MockRequestHandleScope,
            token: String,
            productId: String,
        ): HttpResponseData {
            val (status, state) = googleReplies[token] ?: (200 to "purchased")
            if (status >= 400) return scope.json("""{"status":$status,"detail":"x"}""", status)
            if (state == "purchased") owned += productId.removePrefix("book_")
            return scope.json(purchaseJson(productId, state), if (state == "pending") 202 else 200)
        }

        private fun purchaseJson(
            productId: String,
            state: String,
        ) = """{"book":"${productId.removePrefix("book_")}","product_id":"$productId","store":"google",
              "state":"$state","owned":${state == "purchased"},"purchased_at":null}"""

        private fun MockRequestHandleScope.json(
            text: String,
            status: Int = 200,
        ) = respond(text, HttpStatusCode.fromValue(status), headersOf(HttpHeaders.ContentType, "application/json"))
    }

    private class FakeStoreBilling : StoreBilling {
        override val platform = StorePlatform.Android
        override val updates = MutableSharedFlow<StorePurchaseUpdate>()
        val launches = mutableListOf<Pair<String, String>>()
        var launchFailure: StoreFailure? = null
        var detailsFailure: StoreFailure? = null
        var owned: List<StorePurchase> = emptyList()

        override suspend fun productDetails(productIds: List<String>): Map<String, StoreProductDetails> {
            detailsFailure?.let { throw StoreBillingException(it) }
            return productIds.associateWith { StoreProductDetails(it, "₩5,900") }
        }

        override suspend fun launchPurchase(
            productId: String,
            accountId: String,
        ): StoreFailure? {
            launches += productId to accountId
            return launchFailure
        }

        override suspend fun ownedPurchases(): List<StorePurchase> = owned
    }

    private class Fixture(
        scope: TestScope,
        userId: String? = "user-1",
    ) {
        val server = FakeServer()
        val billing = FakeStoreBilling()
        val client =
            HttpClient(
                MockEngine(
                    MockEngineConfig().apply {
                        // 응답도 테스트 시계 안에서 처리해 advanceUntilIdle 로 끝까지 기다릴 수 있게 한다.
                        dispatcher = StandardTestDispatcher(scope.testScheduler)
                        addHandler { server.handle(this, it) }
                    },
                ),
            ) {
                expectSuccess = true
                install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
                defaultRequest { url("https://api.test/") }
            }

        // 스토어 알림·이벤트를 받는 코루틴이 바로 시작하도록 한다(알림은 다시 보내 주지 않는다).
        private val eager = CoroutineScope(scope.backgroundScope.coroutineContext + UnconfinedTestDispatcher(scope.testScheduler))
        val store = DefaultBookStore(BillingApi(client), billing, { userId }, eager)
        val events = mutableListOf<BookStoreEvent>()

        init {
            eager.launch { store.events.collect { events += it } }
        }

        fun posts(path: String) = server.requests.filter { it.first == "POST $path" }
    }

    private fun purchased(
        token: String,
        productId: String = "book_demian",
    ) = StorePurchase(productId, token, StorePurchase.State.Purchased)

    private fun test(block: suspend TestScope.() -> Unit) = runTest { block() }

    @Test
    fun refreshShowsServerProductsWithStorePrices() =
        test {
            val f = Fixture(this)
            f.server.owned += "tale"

            f.store.refresh()
            advanceUntilIdle()

            val state = f.store.state.value
            assertEquals(listOf("demian", "tale"), state.offers.map { it.book })
            assertEquals("₩5,900", state.offer("demian")?.price)
            assertEquals(setOf("tale"), state.ownedBooks)
            assertTrue(state.storeAvailable)
            assertEquals("android", f.server.platform)
        }

    @Test
    fun buyLaunchesWithUserIdAndSendsPurchasedTokenThenUnlocks() =
        test {
            val f = Fixture(this)
            f.store.refresh()
            advanceUntilIdle()

            f.store.buy("demian")
            advanceUntilIdle()
            assertEquals(listOf("book_demian" to "user-1"), f.billing.launches)
            assertEquals("demian", f.store.state.value.purchasingBook)

            f.billing.updates.emit(StorePurchaseUpdate.Purchases(listOf(purchased("tok-1"))))
            advanceUntilIdle()

            val sent = f.posts("/v1/purchases/google").single().second!!
            assertEquals("book_demian", sent["product_id"]!!.jsonPrimitive.content)
            assertEquals("tok-1", sent["purchase_token"]!!.jsonPrimitive.content)
            assertTrue(
                f.store.state.value
                    .offer("demian")!!
                    .owned,
            )
            assertNull(f.store.state.value.purchasingBook)
            assertEquals(listOf<BookStoreEvent>(BookStoreEvent.Purchased("demian")), f.events)
        }

    @Test
    fun pendingPurchaseShowsWaitingAndOpensWhenPaid() =
        test {
            val f = Fixture(this)
            f.store.refresh()
            advanceUntilIdle()
            f.server.googleReplies["tok-p"] = 202 to "pending"

            f.store.buy("demian")
            advanceUntilIdle()
            f.billing.updates.emit(
                StorePurchaseUpdate.Purchases(listOf(StorePurchase("book_demian", "tok-p", StorePurchase.State.Pending))),
            )
            advanceUntilIdle()

            val offer =
                f.store.state.value
                    .offer("demian")!!
            assertTrue(offer.pending)
            assertFalse(offer.owned)
            assertEquals(BookStoreEvent.Pending("demian"), f.events.last())

            // 결제가 끝나면 Play 가 같은 토큰으로 다시 알려 준다.
            f.server.googleReplies.remove("tok-p")
            f.billing.updates.emit(StorePurchaseUpdate.Purchases(listOf(purchased("tok-p"))))
            advanceUntilIdle()

            val paid =
                f.store.state.value
                    .offer("demian")!!
            assertTrue(paid.owned)
            assertFalse(paid.pending)
            assertEquals(BookStoreEvent.Purchased("demian"), f.events.last())
        }

    @Test
    fun purchaseOfAnotherAccountIsNotUnlocked() =
        test {
            val f = Fixture(this)
            f.store.refresh()
            advanceUntilIdle()
            f.server.googleReplies["tok-x"] = 409 to "purchased"

            f.store.buy("demian")
            advanceUntilIdle()
            f.billing.updates.emit(StorePurchaseUpdate.Purchases(listOf(purchased("tok-x"))))
            advanceUntilIdle()

            assertFalse(
                f.store.state.value
                    .offer("demian")!!
                    .owned,
            )
            assertNull(f.store.state.value.purchasingBook)
            assertEquals(BookStoreEvent.ServerFailed(BillingError.OtherAccount), f.events.last())
        }

    @Test
    fun rejectedTokenIsNotSentAgainOnRestore() =
        test {
            val f = Fixture(this)
            f.store.refresh()
            advanceUntilIdle()
            f.server.googleReplies["tok-bad"] = 400 to "purchased"

            f.billing.updates.emit(StorePurchaseUpdate.Purchases(listOf(purchased("tok-bad"))))
            advanceUntilIdle()
            assertEquals(BookStoreEvent.ServerFailed(BillingError.Rejected), f.events.last())

            f.billing.owned = listOf(purchased("tok-bad"), purchased("tok-good", "book_tale"))
            f.store.restore()
            advanceUntilIdle()

            val restored =
                f
                    .posts("/v1/purchases/restore")
                    .single()
                    .second!!["google"]!!
                    .jsonArray
            assertEquals(listOf("tok-good"), restored.map { it.jsonObject["purchase_token"]!!.jsonPrimitive.content })
        }

    @Test
    fun restoreSendsStorePurchasesAndUnlocksBooks() =
        test {
            val f = Fixture(this)
            f.store.refresh()
            advanceUntilIdle()
            f.billing.owned = listOf(purchased("tok-1"))

            f.store.restore(quiet = true)
            advanceUntilIdle()

            assertTrue(
                f.store.state.value
                    .offer("demian")!!
                    .owned,
            )
            assertEquals(BookStoreEvent.Restored(setOf("demian")), f.events.single())
            // acknowledge 는 서버가 한다. 앱은 복원·구매 보내기만 부른다.
            assertTrue(f.server.requests.none { it.first.contains("acknowledge") })
        }

    @Test
    fun restoreSplitsIntoRequestsOfAtMostHundred() =
        test {
            val f = Fixture(this)
            f.billing.owned = (1..150).map { purchased("tok-$it") }

            f.store.restore(quiet = true)
            advanceUntilIdle()

            assertEquals(listOf(100, 50), f.posts("/v1/purchases/restore").map { it.second!!["google"]!!.jsonArray.size })
        }

    @Test
    fun quietRestoreWithNothingNewSaysNothing() =
        test {
            val f = Fixture(this)

            f.store.restore(quiet = true)
            advanceUntilIdle()

            assertTrue(f.events.isEmpty())
            assertTrue(f.posts("/v1/purchases/restore").isEmpty())
        }

    @Test
    fun alreadyOwnedInStoreRestoresInsteadOfFailing() =
        test {
            val f = Fixture(this)
            f.store.refresh()
            advanceUntilIdle()
            f.billing.launchFailure = StoreFailure.AlreadyOwned
            f.billing.owned = listOf(purchased("tok-old"))

            f.store.buy("demian")
            advanceUntilIdle()

            assertTrue(
                f.store.state.value
                    .offer("demian")!!
                    .owned,
            )
            assertEquals(BookStoreEvent.Restored(setOf("demian")), f.events.last())
        }

    @Test
    fun canceledPurchaseClearsProgress() =
        test {
            val f = Fixture(this)
            f.store.refresh()
            advanceUntilIdle()
            f.store.buy("demian")
            advanceUntilIdle()

            f.billing.updates.emit(StorePurchaseUpdate.Canceled)
            advanceUntilIdle()

            assertNull(f.store.state.value.purchasingBook)
            assertEquals(BookStoreEvent.Canceled, f.events.last())
            assertTrue(f.posts("/v1/purchases/google").isEmpty())
        }

    @Test
    fun buyWithoutAccountDoesNotOpenStore() =
        test {
            val f = Fixture(this, userId = null)
            f.store.refresh()
            advanceUntilIdle()

            f.store.buy("demian")
            advanceUntilIdle()

            println("DBG state=${f.store.state.value} reqs=${f.server.requests.map{it.first}} events=${f.events}")
            assertTrue(f.billing.launches.isEmpty())
            assertEquals(BookStoreEvent.ServerFailed(BillingError.SignedOut), f.events.last())
        }

    @Test
    fun storeWithoutPricesBlocksBuying() =
        test {
            val f = Fixture(this)
            f.billing.detailsFailure = StoreFailure.Unavailable

            f.store.refresh()
            advanceUntilIdle()

            assertFalse(f.store.state.value.storeAvailable)
            assertNull(
                f.store.state.value
                    .offer("demian")!!
                    .price,
            )
        }

    @Test
    fun refundedBookLocksAgainOnRefresh() =
        test {
            val f = Fixture(this)
            f.server.owned += "demian"
            f.store.refresh()
            advanceUntilIdle()
            assertTrue(
                f.store.state.value
                    .offer("demian")!!
                    .owned,
            )

            // RTDN 으로 서버가 회수했다.
            f.server.owned -= "demian"
            f.store.refresh()
            advanceUntilIdle()

            assertFalse(
                f.store.state.value
                    .offer("demian")!!
                    .owned,
            )
        }

    @Test
    fun serverErrorsMapToKinds() =
        test {
            val f = Fixture(this)
            f.server.productsStatus = 503

            f.store.refresh()
            advanceUntilIdle()

            assertEquals(BookStoreEvent.ServerFailed(BillingError.ServerUnavailable), f.events.last())
            assertFalse(f.store.state.value.loading)
        }
}
