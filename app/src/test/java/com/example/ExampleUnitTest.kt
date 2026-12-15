package com.example

import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.data.model.BillingSettings
import com.example.data.model.SubscriptionPlan
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun upgradeBadgeLocalizationMatchesRequirements() {
        assertEquals("Upgrade", stringsFor(AppLanguage.ENGLISH).upgradeBadge)
        assertEquals("کرینا پلانێ", stringsFor(AppLanguage.KURDISH).upgradeBadge)
        assertEquals("شراء الخطة", stringsFor(AppLanguage.ARABIC).upgradeBadge)
    }

    @Test
    fun billingSettingsAndBalancedPlanPricingAreConsistent() {
        val defaults = BillingSettings().effective()
        assertEquals(20L, defaults.priceUsdFor(SubscriptionPlan.STARTER))
        assertEquals(45L, defaults.priceUsdFor(SubscriptionPlan.PRO))
        assertEquals(99L, defaults.priceUsdFor(SubscriptionPlan.ULTRA))
        assertEquals(200L, defaults.priceUsdFor(SubscriptionPlan.BUSINESS))

        val legacy = BillingSettings(proPriceUsd = 20L, ultraPriceUsd = 50L).effective()
        assertEquals(45L, legacy.proPriceUsd)
        assertEquals(99L, legacy.ultraPriceUsd)
    }

    @Test
    fun dailyCreditQuotasAreExpandedAndMatched() {
        assertEquals(30L, SubscriptionPlan.FREE.chatLimit)
        assertEquals(5L, SubscriptionPlan.FREE.imageLimit)
        assertEquals(50L, SubscriptionPlan.FREE.videoLimit)

        assertEquals(500L, SubscriptionPlan.STARTER.chatLimit)
        assertEquals(80L, SubscriptionPlan.STARTER.imageLimit)
        assertEquals(1000L, SubscriptionPlan.STARTER.videoLimit)

        assertEquals(1500L, SubscriptionPlan.PRO.chatLimit)
        assertEquals(250L, SubscriptionPlan.PRO.imageLimit)
        assertEquals(3000L, SubscriptionPlan.PRO.videoLimit)

        assertEquals(4000L, SubscriptionPlan.ULTRA.chatLimit)
        assertEquals(600L, SubscriptionPlan.ULTRA.imageLimit)
        assertEquals(7500L, SubscriptionPlan.ULTRA.videoLimit)

        assertEquals(10000L, SubscriptionPlan.BUSINESS.chatLimit)
        assertEquals(1500L, SubscriptionPlan.BUSINESS.imageLimit)
        assertEquals(20000L, SubscriptionPlan.BUSINESS.videoLimit)
    }
}
