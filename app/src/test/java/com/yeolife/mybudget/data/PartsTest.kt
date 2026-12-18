package com.yeolife.mybudget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartsTest {
    private val nov = YearMonth(2026, 11)
    private val dec = YearMonth(2026, 12)
    private val jan = YearMonth(2027, 1)
    private val parts = listOf(Part("통신비", 60_000), Part("교통비", 80_000))
    private val card = Item(0, "신용카드", 1_000_000, 15, emptyList(), parts = parts)
    private fun AppData.only(ym: YearMonth) = itemsFor(ym).single()

    @Test
    fun 나머지는_총액에서_하위를_뺀_값() {
        assertEquals(860_000L, card.rest)
        assertTrue(card.asksAmount)
    }

    @Test
    fun 합계에는_총액만_한번_들어간다() {
        val s = AppData().addItem(dec.key, card).summary(dec)
        assertEquals(1_000_000L, s.total)
        assertEquals(1, s.count)
    }

    @Test
    fun 체크할_때_바꾼_금액은_그_달에만_남는다() {
        var d = AppData().addItem(nov.key, card)
        val changed = listOf(Part("통신비", 60_000), Part("교통비", 95_000))
        d = d.completeWithAmount(dec.key, d.items.single(), 1_250_000, changed)

        assertEquals(1_095_000L, d.only(dec).item.rest)
        assertTrue(1L in d.record(dec.key).done)
        assertFalse(d.only(dec).overriddenBeyondAmount)
        assertEquals(860_000L, d.only(nov).item.rest)
        assertEquals(parts, d.only(jan).item.parts)
    }

    @Test
    fun 매달_적용으로_하위를_바꿔도_지난달은_그대로() {
        var d = AppData().addItem(nov.key, card).toggleDone(nov.key, 1)
        val base = d.items.single()
        d = d.saveItemDefault(dec.key, base, base.copy(parts = parts + Part("클로드", 30_000)))

        assertEquals(parts, d.only(nov).item.parts)
        assertEquals(3, d.only(dec).item.parts.size)
        assertEquals(3, d.only(jan).item.parts.size)
    }

    @Test
    fun 이번달만_하위를_없앨_수_있다() {
        var d = AppData().addItem(dec.key, card)
        val base = d.items.single()
        d = d.saveItemThisMonth(dec.key, base, base.copy(parts = emptyList()))
        d = BackupCodec.fromBackup(BackupCodec.toBackup(d))

        assertTrue(d.only(dec).item.parts.isEmpty())
        assertEquals(parts, d.only(jan).item.parts)
    }

    @Test
    fun 백업했다_복원해도_그대로() {
        var d = AppData().addItem(dec.key, card.copy(restName = "용돈"))
        d = d.completeWithAmount(dec.key, d.items.single(), 900_000, listOf(Part("통신비", 1)))
        assertEquals(d, BackupCodec.fromBackup(BackupCodec.toBackup(d)))
    }

    @Test
    fun 생활비_추이() {
        var d = AppData().addItem(dec.key, card).addItem(dec.key, Item(0, "월세", 1, 1, emptyList()))
        d = d.completeWithAmount(dec.key, d.items.first(), 1_200_000)
        val h = d.restHistories(jan, 3).single()
        assertEquals(listOf(nov to null, dec to 1_060_000L, jan to 860_000L), h.months)
    }
}
