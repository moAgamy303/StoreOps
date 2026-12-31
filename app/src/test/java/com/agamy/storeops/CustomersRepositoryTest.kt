package com.agamy.storeops.data.repository

import com.agamy.storeops.data.local.CustomerDao
import com.agamy.storeops.data.local.CustomerEntity
import com.agamy.storeops.data.local.CustomerPaymentEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class CustomersRepositoryTest {
    private val customerDao = mockk<CustomerDao>()
    private val repository = CustomersRepository(customerDao)

    @Test
    fun addCustomer_trimsFieldsBeforeSaving() = runTest {
        val savedCustomer = slot<CustomerEntity>()
        coEvery { customerDao.insertCustomer(capture(savedCustomer)) } returns 7L

        val customerId = repository.addCustomer(
            name = "  أحمد  ",
            phone = "  01000000000  ",
            notes = "  عميل دائم  "
        )

        assertEquals(7L, customerId)
        assertEquals("أحمد", savedCustomer.captured.name)
        assertEquals("01000000000", savedCustomer.captured.phone)
        assertEquals("عميل دائم", savedCustomer.captured.notes)
    }

    @Test
    fun addCustomer_blankNameIsRejected() = runTest {
        try {
            repository.addCustomer(name = "   ", phone = "", notes = "")
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }

        coVerify(exactly = 0) { customerDao.insertCustomer(any()) }
    }

    @Test
    fun archiveCustomer_withOutstandingBalanceIsRejected() = runTest {
        coEvery { customerDao.getCustomerBalance(3L) } returns 1_800L

        try {
            repository.archiveCustomer(3L)
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }

        coVerify(exactly = 0) { customerDao.archiveCustomer(any()) }
    }

    @Test
    fun archiveCustomer_withZeroBalanceIsArchived() = runTest {
        coEvery { customerDao.getCustomerBalance(3L) } returns 0L
        coEvery { customerDao.archiveCustomer(3L) } returns Unit

        repository.archiveCustomer(3L)

        coVerify(exactly = 1) { customerDao.archiveCustomer(3L) }
    }

    @Test
    fun addPayment_largerThanBalanceIsRejected() = runTest {
        coEvery { customerDao.getCustomer(3L) } returns CustomerEntity(
            id = 3L,
            name = "أحمد",
            phone = "",
            notes = ""
        )
        coEvery { customerDao.getCustomerBalance(3L) } returns 1_000L

        try {
            repository.addPayment(
                customerId = 3L,
                amount = 2_000L,
                note = ""
            )
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }

        coVerify(exactly = 0) { customerDao.insertPayment(any()) }
    }

    @Test
    fun addPayment_validPaymentIsSaved() = runTest {
        val savedPayment = slot<CustomerPaymentEntity>()
        coEvery { customerDao.getCustomer(3L) } returns CustomerEntity(
            id = 3L,
            name = "أحمد",
            phone = "",
            notes = ""
        )
        coEvery { customerDao.getCustomerBalance(3L) } returns 1_800L
        coEvery { customerDao.insertPayment(capture(savedPayment)) } returns 11L

        val paymentId = repository.addPayment(
            customerId = 3L,
            amount = 800L,
            note = "  دفعة جزئية  "
        )

        assertEquals(11L, paymentId)
        assertEquals(3L, savedPayment.captured.customerId)
        assertEquals(800L, savedPayment.captured.amount)
        assertEquals("دفعة جزئية", savedPayment.captured.note)
    }
}
