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
}
