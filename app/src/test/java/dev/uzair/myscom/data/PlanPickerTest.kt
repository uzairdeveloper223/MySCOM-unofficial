package dev.uzair.myscom.data

import dev.uzair.myscom.data.model.TelecomPackage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanPickerTest {

    private fun pkg(
        id: Long,
        title: String,
        price: Double,
        dataMb: Long,
        days: Int = 30,
        period: String = "monthly",
    ) = TelecomPackage(
        id = id,
        title = title,
        price = price,
        dataMb = dataMb,
        onNetMinutes = 0,
        offNetMinutes = 0,
        sms = 0,
        days = days,
        period = period,
        kind = "data",
        code = "*$id#",
        url = "",
    )

    private val small = pkg(1, "2 GB monthly", 17.0, 2048)
    private val large = pkg(2, "14 GB monthly", 520.0, 14536)
    private val weekly = pkg(3, "1 GB weekly", 10.0, 1024, days = 7, period = "weekly")
    private val voiceOnly = pkg(4, "Calls only", 50.0, 0)

    @Test
    fun `one small package covers a small need`() {
        val fit = PlanPicker.monthlyFits(listOf(small, large), 1.5).first()

        assertEquals(small, fit.pkg)
        assertEquals(1, fit.packages)
        assertEquals(17.0, fit.total, 0.001)
    }

    @Test
    fun `repeating a small package can beat one large one`() {
        val fit = PlanPicker.monthlyFits(listOf(small, large), 8.0).first()

        assertEquals(small, fit.pkg)
        assertEquals(4, fit.packages)
        assertEquals(68.0, fit.total, 0.001)
    }

    @Test
    fun `repeating a package is counted and totalled`() {
        val only = PlanPicker.monthlyFits(listOf(small), 5.0).single()

        assertEquals(3, only.packages)
        assertEquals(51.0, only.total, 0.001)
    }

    @Test
    fun `weekly and voice only packages are left out`() {
        val fits = PlanPicker.monthlyFits(listOf(weekly, voiceOnly), 5.0)

        assertTrue(fits.isEmpty())
    }

    @Test
    fun `zero need has no answer`() {
        assertTrue(PlanPicker.monthlyFits(listOf(small), 0.0).isEmpty())
    }

    @Test
    fun `results are ordered by total price`() {
        val mid = pkg(5, "6 GB monthly", 300.0, 6144)
        val fits = PlanPicker.monthlyFits(listOf(large, small, mid), 2.0)

        assertEquals(listOf(17.0, 300.0), fits.map { it.total }.take(2))
    }

    @Test
    fun `duplicate price and size is only offered once`() {
        val copy = small.copy(id = 99, title = "Same deal")
        val fits = PlanPicker.monthlyFits(listOf(small, copy), 1.0)

        assertEquals(1, fits.size)
    }
}
