package dev.uzair.myscom.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageCatalogParserTest {

    private val json = """
        [
          {
            "id": 1,
            "title": "SCOM Weekly 6 GB Package for Rs 180",
            "net": "scom",
            "price": 180,
            "mb": 6144,
            "min": 0,
            "off": 0,
            "sms": 0,
            "days": 7,
            "per": "weekly",
            "kind": "data",
            "code": "*751#",
            "url": "https://scom.com.pk/package/weekly-6gb/"
          },
          {
            "id": 2,
            "title": "SCOM Monthly Ultra: 200 GB + 20,000 Mins, Rs 1,699",
            "net": "scom",
            "price": 1699,
            "mb": 204800,
            "min": 20000,
            "off": 2000,
            "sms": 2000,
            "days": 30,
            "per": "monthly",
            "kind": "hybrid",
            "code": "*200#",
            "url": "https://scom.com.pk/package/monthly-ultra/"
          },
          {
            "id": 3,
            "title": "SCOM Weekly Internet Packages",
            "net": "scom",
            "price": 1607,
            "mb": 3072,
            "min": 0,
            "off": 0,
            "sms": 0,
            "days": 7,
            "per": "weekly",
            "kind": "data",
            "code": "*771#"
          },
          {
            "id": 4,
            "title": "SCOM Balance Check Code, MBs and Package Check",
            "net": "scom",
            "price": 0,
            "mb": 0,
            "min": 0,
            "off": 0,
            "sms": 0,
            "days": 1,
            "per": "daily",
            "kind": "data",
            "code": "*125#"
          },
          {
            "id": 5,
            "title": "Zong MBB Device Packages",
            "net": "zong",
            "price": 2183,
            "mb": 163840,
            "min": 0,
            "off": 0,
            "sms": 0,
            "days": 0,
            "per": "other",
            "kind": "data",
            "code": "*123#"
          }
        ]
    """.trimIndent()

    @Test
    fun keepsOnlySingleScomOffers() {
        val packages = PackageCatalogParser.parse(json)
        assertEquals(2, packages.size)
        assertTrue(packages.all { it.title.startsWith("SCOM") })
        assertTrue(packages.none { it.title.contains("Packages") })
    }

    @Test
    fun sortsCheapestFirstAndComputesValue() {
        val packages = PackageCatalogParser.parse(json)
        assertEquals(180.0, packages.first().price, 0.01)

        val ultra = packages.first { it.code == "*200#" }
        assertEquals(200.0, ultra.dataGb, 0.01)
        assertNotNull(ultra.pricePerGb)
        assertEquals(8.49, ultra.pricePerGb!!, 0.05)
        assertEquals("30 days", ultra.validity)
        assertEquals("Hybrid", ultra.kindLabel)
    }

    @Test
    fun rejectsBadJsonInsteadOfCrashing() {
        var failed = false
        try {
            PackageCatalogParser.parse("not json")
        } catch (_: Exception) {
            failed = true
        }
        assertTrue(failed)
    }
}
