package com.yeolife.mybudget.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PeriodTest {
    private val d20 = AppData(startDay = 20)
    private val d1 = AppData(startDay = 1)
    private val dec = YearMonth(2026, 12)
    private val jan = YearMonth(2027, 1)

    @Test
    fun 월급날_전날까지는_이번달_월급날부터는_다음달() {
        assertEquals(dec, d20.periodOf(Day(2026, 11, 20)))
        assertEquals(dec, d20.periodOf(Day(2026, 12, 19)))
        assertEquals(jan, d20.periodOf(Day(2026, 12, 20)))
    }

    @Test
    fun 기간의_시작과_끝() {
        assertEquals(Day(2026, 11, 20), d20.periodStart(dec))
        assertEquals(Day(2026, 12, 19), d20.periodEnd(dec))
        assertEquals(Day(2026, 12, 20), d20.periodStart(jan))
        assertEquals(Day(2026, 12, 1), d1.periodStart(dec))
        assertEquals(Day(2026, 12, 31), d1.periodEnd(dec))
    }

    @Test
    fun 다음달_1일은_25일보다_뒤에_온다() {
        val sorted = listOf(1, 19, 20, 25).sortedBy { d20.dateIn(dec, it) }
        assertEquals(listOf(20, 25, 1, 19), sorted)
        assertEquals(Day(2026, 11, 25), d20.dateIn(dec, 25))
        assertEquals(Day(2026, 12, 1), d20.dateIn(dec, 1))
    }

    @Test
    fun 없는_날짜는_말일로() {
        assertEquals(Day(2026, 11, 30), d20.dateIn(dec, 31))
        assertEquals(Day(2027, 2, 28), d20.dateIn(YearMonth(2027, 3), 31))
    }

    @Test
    fun 시작일이_1일이면_달력과_같다() {
        assertEquals(dec, d1.periodOf(Day(2026, 12, 31)))
        assertEquals(Day(2026, 12, 25), d1.dateIn(dec, 25))
    }

    @Test
    fun 모든_시작일에서_항목_날짜는_자기_기간_안에_있다() {
        for (start in 1..MAX_START_DAY) for (m in 1..12) for (day in 1..31) {
            val d = AppData(startDay = start)
            val ym = YearMonth(2027, m)
            assertEquals("start=$start month=$m day=$day", ym, d.periodOf(d.dateIn(ym, day)))
        }
    }

    @Test
    fun 들어오는_돈은_정산_합계에서_빠진다() {
        val d = AppData()
            .setIncome(dec.key, 1_000_000)
            .addItem(dec.key, Item(0, "카드값", 300_000, 25, emptyList()))
            .addItem(dec.key, Item(0, "페이백", -50_000, 1, emptyList()))
            .toggleDone(dec.key, 2)
        val s = d.summary(dec)
        assertEquals(250_000L, s.total)
        assertEquals(1_050_000L, s.now)
        assertEquals(750_000L, s.balance)
    }

    @Test
    fun 시작일과_음수_금액이_백업에_남는다() {
        val d = AppData(startDay = 10).addItem(dec.key, Item(0, "페이백", -50_000, 1, emptyList()))
        assertEquals(d, BackupCodec.fromBackup(BackupCodec.toBackup(d)))
    }
}
