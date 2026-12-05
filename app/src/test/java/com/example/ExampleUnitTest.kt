package com.example

import com.example.data.remote.BankPaymentConfig
import com.example.data.seed.DefaultCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun moniepoint_bank_details_match_official_account() {
    assertEquals("Debels ICT Solutions", BankPaymentConfig.ACCOUNT_NAME)
    assertEquals("8224910078", BankPaymentConfig.ACCOUNT_NUMBER)
    assertEquals("Moniepoint MFB", BankPaymentConfig.BANK_NAME)
    assertEquals("₦1,500", BankPaymentConfig.formatNgn(1500L))
  }

  @Test
  fun default_catalog_contains_seven_academies_and_courses() {
    assertEquals(7, DefaultCatalog.academies.size)
    assertEquals(7, DefaultCatalog.courses.size)
    assertTrue(DefaultCatalog.pricingPlans.isNotEmpty())
  }
}
