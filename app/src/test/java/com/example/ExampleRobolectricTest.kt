package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MenuCatalog
import com.example.data.OrderMode
import com.example.data.PaymentMethod
import com.example.data.SeatingArea
import com.example.data.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LaLuna Cafe", appName)
    }

    @Test
    fun `seating area options are strictly indoor no ac and al fresco`() {
        assertEquals(
            listOf("Cafe Indoor (No AC)", "Al Fresco"),
            SeatingArea.entries.map { it.label }
        )
    }

    @Test
    fun `payment methods include cash gcash qrph and credit debit card`() {
        assertEquals(
            listOf("Cash", "GCash/QRPh", "Credit/Debit Card"),
            PaymentMethod.entries.map { it.label }
        )
    }

    @Test
    fun `menu catalog has unique items and accurate takeaway box categories`() {
        val ids = MenuCatalog.items.map { it.id }
        assertEquals(50, ids.size)
        assertEquals(ids.size, ids.toSet().size)

        assertTrue(MenuCatalog.hasTakeawayBoxFee("Snacks"))
        assertTrue(MenuCatalog.hasTakeawayBoxFee("Pasta"))
        assertTrue(MenuCatalog.hasTakeawayBoxFee("Rice Meals"))
        assertFalse(MenuCatalog.hasTakeawayBoxFee("Coffee"))
        assertFalse(MenuCatalog.hasTakeawayBoxFee("Dessert"))
        assertFalse(MenuCatalog.hasTakeawayBoxFee("Milktea"))
    }

    @Test
    fun `order mode cash labels and user profile loyalty tiers and preferences resolve properly`() {
        assertEquals("Pay at Table", OrderMode.DINE_IN.cashPaymentLabel())
        assertEquals("Pay at Counter", OrderMode.PICKUP.cashPaymentLabel())
        assertEquals("Cash (COD)", OrderMode.DELIVERY.cashPaymentLabel())

        assertEquals("EMBER MEMBER", UserProfile(completedCardsCount = 0, lifetimeSpend = 500).loyaltyTierLabel)
        assertEquals("GOLDEN MOON", UserProfile(completedCardsCount = 1, lifetimeSpend = 1200).loyaltyTierLabel)
        assertEquals("LALUNA VIP", UserProfile(completedCardsCount = 3, lifetimeSpend = 2000).loyaltyTierLabel)
        assertEquals("LALUNA VIP", UserProfile(completedCardsCount = 0, lifetimeSpend = 10000).loyaltyTierLabel)

        val prefProfile = UserProfile(
            preferredSeatingArea = "Al Fresco",
            preferredPaymentMethod = "Credit/Debit Card"
        )
        assertEquals(SeatingArea.AL_FRESCO, prefProfile.resolvedSeatingArea())
        assertEquals(PaymentMethod.CREDIT_DEBIT_CARD, prefProfile.resolvedPaymentMethod())
        assertNull(UserProfile(preferredSeatingArea = "Legacy Area").resolvedSeatingArea())
    }
}
