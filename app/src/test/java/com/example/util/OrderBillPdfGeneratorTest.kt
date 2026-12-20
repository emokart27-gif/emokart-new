package com.example.util

import com.example.model.Order
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class OrderBillPdfGeneratorTest {

    @Test
    fun billDownloadIsAllowedOnlyForDeliveredOrders() {
        val disallowedStatuses = listOf(
            "PAYMENT_PENDING",
            "PLACED",
            "ACCEPTED",
            "PREPARING",
            "READY_FOR_PICKUP",
            "DRIVER_ASSIGNED",
            "REACHED_SHOP",
            "PICKED_UP",
            "OUT_FOR_DELIVERY",
            "CANCELLED",
            "REFUNDED",
            ""
        )
        disallowedStatuses.forEach { st ->
            assertFalse(
                "Expected status $st to disallow bill download",
                OrderBillPdfGenerator.isBillDownloadAllowed(Order(id = "ord_1", status = st))
            )
        }
        assertTrue(OrderBillPdfGenerator.isBillDownloadAllowed(Order(id = "ord_1", status = "DELIVERED")))
        assertTrue(OrderBillPdfGenerator.isBillDownloadAllowed(Order(id = "ord_1", status = "delivered")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun writePdfToStreamRejectsNonDeliveredOrders() {
        val pendingOrder = Order(
            id = "ord_pending_1",
            status = "OUT_FOR_DELIVERY",
            paymentMethod = "COD",
            totalAmount = 299.0
        )
        OrderBillPdfGenerator.writePdfToStream(pendingOrder, ByteArrayOutputStream())
    }

    @Test
    fun codDeliveredOrderProducesCodSpecificBillSummary() {
        val codOrder = Order(
            id = "ord_cod_991234",
            status = "DELIVERED",
            paymentMethod = "COD",
            paymentGateway = "COD",
            paymentStatus = "PAID",
            codCollected = true,
            otpVerified = true,
            partnerName = "Amit Sharma",
            totalAmount = 420.0
        )
        val summary = OrderBillPdfGenerator.buildPaymentSummary(codOrder)
        assertTrue(summary.isCod)
        assertEquals("Cash on Delivery (COD)", summary.preferenceTitle)
        assertEquals("TAX INVOICE • CASH ON DELIVERY (COD)", summary.invoiceSubtitle)
        assertEquals("Cash Collected at Doorstep", summary.paymentChannel)
        assertEquals("PAID (Cash Collected on Delivery)", summary.paymentStatusBadge)
        assertEquals("Amit Sharma • OTP Verified", summary.collectedByLabel)
        assertNull(summary.paymentReference)
        assertEquals(420.0, summary.amountPaid, 0.001)
        assertEquals(0.0, summary.balanceDue, 0.001)
        assertEquals("EmoKart_COD_Bill_991234.pdf", OrderBillPdfGenerator.suggestedFileName(codOrder))
    }

    @Test
    fun onlineDeliveredOrderProducesOnlineSpecificBillSummary() {
        val onlineOrder = Order(
            id = "ord_onl_778899",
            status = "DELIVERED",
            paymentMethod = "RAZORPAY",
            paymentGateway = "RAZORPAY",
            paymentSubMethod = "UPI",
            paymentStatus = "PAID",
            gatewayPaymentId = "pay_Rz123456",
            gatewayOrderId = "order_Rz999",
            totalAmount = 585.5
        )
        val summary = OrderBillPdfGenerator.buildPaymentSummary(onlineOrder)
        assertFalse(summary.isCod)
        assertEquals("Online Payment (Prepaid)", summary.preferenceTitle)
        assertEquals("TAX INVOICE • ONLINE PAYMENT (PREPAID)", summary.invoiceSubtitle)
        assertEquals("Razorpay (UPI)", summary.paymentChannel)
        assertEquals("PAID ONLINE (Prepaid)", summary.paymentStatusBadge)
        assertEquals("pay_Rz123456", summary.paymentReference)
        assertEquals("order_Rz999", summary.gatewayOrderReference)
        assertNull(summary.collectedByLabel)
        assertEquals(585.5, summary.amountPaid, 0.001)
        assertEquals(0.0, summary.balanceDue, 0.001)
        assertEquals("EmoKart_Online_Bill_778899.pdf", OrderBillPdfGenerator.suggestedFileName(onlineOrder))
    }
}
