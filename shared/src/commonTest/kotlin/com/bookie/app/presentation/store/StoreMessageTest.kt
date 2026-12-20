package com.bookie.app.presentation.store

import com.bookie.app.domain.billing.BillingError
import com.bookie.app.domain.billing.BookStoreEvent
import com.bookie.app.domain.billing.StoreFailure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StoreMessageTest {
    @Test
    fun canceledPurchaseSaysNothing() {
        assertNull(BookStoreEvent.Canceled.toMessage())
    }

    @Test
    fun restoreWithoutNewBooksIsDistinguished() {
        assertEquals(StoreMessage.NothingRestored, BookStoreEvent.Restored(emptySet()).toMessage())
        assertEquals(StoreMessage.Restored, BookStoreEvent.Restored(setOf("demian")).toMessage())
    }

    @Test
    fun everyFailureHasAMessage() {
        StoreFailure.entries.forEach { assertEquals(true, BookStoreEvent.StoreFailed(it).toMessage() != null) }
        BillingError.entries.forEach { assertEquals(true, BookStoreEvent.ServerFailed(it).toMessage() != null) }
        assertEquals(StoreMessage.OtherAccount, BookStoreEvent.ServerFailed(BillingError.OtherAccount).toMessage())
        assertEquals(StoreMessage.Pending, BookStoreEvent.Pending("demian").toMessage())
    }
}
