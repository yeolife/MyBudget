package com.yeolife.mybudget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpsTest {
    private val nov = YearMonth(2026, 11)
    private val dec = YearMonth(2026, 12)
    private val jan = YearMonth(2027, 1)

    private fun item(name: String, amount: Long, day: Int = 25, labels: List<Long> = emptyList()) =
        Item(0, name, amount, day, labels)

    /** 그 달에 보이는 항목 (이름 → 금액) */
    private fun AppData.shown(ym: YearMonth): Map<String, Long> =
        itemsFor(ym).associate { it.item.name to it.item.amount }

    private fun AppData.only(ym: YearMonth): MonthItem = itemsFor(ym).single()

    // ---- 추가 ----

    @Test
    fun addItem_추가한_달부터만_보인다() {
        val d = AppData().addItem(dec.key, item("월세", 500_000))

        assertEquals(1L, d.items.single().id)
        assertEquals(2L, d.nextId)
        assertTrue(d.itemsFor(nov).isEmpty())
        assertEquals(mapOf("월세" to 500_000L), d.shown(dec))
        assertEquals(mapOf("월세" to 500_000L), d.shown(jan))
    }

    // ---- 이번 달만 ----

    @Test
    fun saveItemThisMonth_그_달만_바뀐다() {
        var d = AppData().addItem(nov.key, item("전기세", 50_000))
        val base = d.items.single()

        d = d.saveItemThisMonth(dec.key, base, base.copy(amount = 70_000))

        assertEquals(50_000L, d.only(nov).item.amount)
        assertEquals(70_000L, d.only(dec).item.amount)
        assertTrue(d.only(dec).overridden)
        assertEquals(50_000L, d.only(jan).item.amount)
    }

    @Test
    fun saveItemThisMonth_기본값과_같게_되돌리면_override가_사라진다() {
        var d = AppData().addItem(dec.key, item("전기세", 50_000))
        val base = d.items.single()

        d = d.saveItemThisMonth(dec.key, base, base.copy(amount = 70_000))
        d = d.saveItemThisMonth(dec.key, base, base)

        assertFalse(d.only(dec).overridden)
        assertTrue(d.record(dec.key).overrides.isEmpty())
    }

    @Test
    fun resetItemThisMonth_기본값으로_돌아간다() {
        var d = AppData().addItem(dec.key, item("전기세", 50_000))
        val base = d.items.single()
        d = d.saveItemThisMonth(dec.key, base, base.copy(amount = 70_000))

        d = d.resetItemThisMonth(dec.key, base.id)

        assertEquals(50_000L, d.only(dec).item.amount)
    }

    // ---- 매달 적용 ----

    @Test
    fun saveItemDefault_지난달은_그대로_이번달부터_바뀐다() {
        var d = AppData().addItem(nov.key, item("통신비", 50_000))
        d = d.toggleDone(nov.key, 1) // 11월 기록이 있는 상태
        val base = d.items.single()

        d = d.saveItemDefault(dec.key, base, base.copy(amount = 60_000))

        assertEquals(50_000L, d.only(nov).item.amount)
        assertEquals(60_000L, d.only(dec).item.amount)
        assertEquals(60_000L, d.only(jan).item.amount)
        assertFalse(d.only(dec).overridden)
    }

    @Test
    fun saveItemDefault_지난달에_일부만_바꾼_값이_있어도_그달_화면은_유지된다() {
        var d = AppData().addItem(nov.key, item("통신비", 50_000, day = 10))
        val base = d.items.single()
        // 11월만 날짜를 15일로 바꿔둠
        d = d.saveItemThisMonth(nov.key, base, base.copy(day = 15))

        // 12월부터 금액 60,000 / 날짜 20일로 변경
        d = d.saveItemDefault(dec.key, base, base.copy(amount = 60_000, day = 20))

        val novItem = d.only(nov).item
        assertEquals(50_000L, novItem.amount)
        assertEquals(15, novItem.day)
        val decItem = d.only(dec).item
        assertEquals(60_000L, decItem.amount)
        assertEquals(20, decItem.day)
    }

    @Test
    fun saveItemDefault_이번달_override는_지우고_다음달_override는_유지한다() {
        var d = AppData().addItem(nov.key, item("전기세", 50_000))
        val base = d.items.single()
        d = d.saveItemThisMonth(dec.key, base, base.copy(amount = 70_000))
        d = d.saveItemThisMonth(jan.key, base, base.copy(amount = 90_000))

        d = d.saveItemDefault(dec.key, base, base.copy(amount = 55_000))

        assertEquals(55_000L, d.only(dec).item.amount)
        assertFalse(d.only(dec).overridden)
        assertEquals(90_000L, d.only(jan).item.amount)
    }

    // ---- 빼기 / 삭제 ----

    @Test
    fun setSkipped_완료표시를_지우고_되돌릴_수_있다() {
        var d = AppData().addItem(dec.key, item("헬스", 70_000))
        d = d.toggleDone(dec.key, 1)

        d = d.setSkipped(dec.key, 1, true)
        assertTrue(d.only(dec).skipped)
        assertFalse(1L in d.record(dec.key).done)
        assertFalse(d.only(jan).skipped)

        d = d.setSkipped(dec.key, 1, false)
        assertFalse(d.only(dec).skipped)
    }

    @Test
    fun deleteItemFrom_지난_기록이_있으면_이번달부터만_사라진다() {
        var d = AppData().addItem(nov.key, item("넷플릭스", 17_000))
        d = d.toggleDone(nov.key, 1)

        d = d.deleteItemFrom(dec.key, 1)

        assertEquals(1, d.itemsFor(nov).size)
        assertTrue(1L in d.record(nov.key).done)
        assertTrue(d.itemsFor(dec).isEmpty())
        assertTrue(d.itemsFor(jan).isEmpty())
    }

    @Test
    fun deleteItemFrom_이번달에_만든_항목은_완전히_지운다() {
        var d = AppData().addItem(dec.key, item("실수", 1_000))
        d = d.toggleDone(dec.key, 1)

        d = d.deleteItemFrom(dec.key, 1)

        assertTrue(d.items.isEmpty())
        assertTrue(d.record(dec.key).done.isEmpty())
    }

    // ---- 라벨 ----

    @Test
    fun saveLabel_새_라벨은_id를_받는다() {
        val (d, id) = AppData(nextId = 5).saveLabel(Label(0, "고정비", LabelPalette[0]))

        assertEquals(5L, id)
        assertEquals(6L, d.nextId)
        assertEquals("고정비", d.labels.single().name)
    }

    @Test
    fun deleteLabel_항목과_월별_수정에서도_빠진다() {
        var (d, labelId) = AppData().saveLabel(Label(0, "구독", LabelPalette[0]))
        d = d.addItem(dec.key, item("유튜브", 15_000, labels = listOf(labelId)))
        val base = d.items.single()
        d = d.saveItemThisMonth(jan.key, base, base.copy(name = "유튜브 프리미엄"))

        d = d.deleteLabel(labelId)

        assertTrue(d.labels.isEmpty())
        assertTrue(d.items.single().labelIds.isEmpty())
        assertTrue(d.only(jan).item.labelIds.isEmpty())
    }

    // ---- 요약 ----

    @Test
    fun summary_계산() {
        var d = AppData()
            .addItem(dec.key, item("월세", 500_000))
            .addItem(dec.key, item("통신비", 100_000))
            .addItem(dec.key, item("넷플릭스", 50_000))
        d = d.setIncome(dec.key, 3_000_000)
        d = d.toggleDone(dec.key, 1)

        val s = d.summary(dec)
        assertEquals(3_000_000L, s.income)
        assertEquals(650_000L, s.total)
        assertEquals(500_000L, s.doneSum)
        assertEquals(150_000L, s.remaining)
        assertEquals(2_500_000L, s.now)
        assertEquals(2_350_000L, s.balance)
        assertEquals(1, s.doneCount)
        assertEquals(3, s.count)
    }

    @Test
    fun summary_이번달만_금액과_뺀_항목을_반영한다() {
        var d = AppData()
            .addItem(dec.key, item("전기세", 50_000))
            .addItem(dec.key, item("헬스", 70_000))
        val elec = d.items.first()
        d = d.saveItemThisMonth(dec.key, elec, elec.copy(amount = 80_000))
        d = d.setSkipped(dec.key, 2, true)

        val s = d.summary(dec)
        assertEquals(80_000L, s.total)
        assertEquals(1, s.count)
    }

    @Test
    fun toggleDone_두번_누르면_원래대로() {
        val d = AppData().addItem(dec.key, item("월세", 1)).toggleDone(dec.key, 1).toggleDone(dec.key, 1)
        assertTrue(d.record(dec.key).done.isEmpty())
    }

    // ---- YearMonth ----

    @Test
    fun yearMonth_연도_넘김과_말일() {
        assertEquals(YearMonth(2027, 1), dec.plusMonths(1))
        assertEquals(YearMonth(2026, 12), jan.plusMonths(-1))
        assertEquals("2027-01", jan.key)
        assertEquals(28, YearMonth(2027, 2).lengthOfMonth)
        assertEquals(29, YearMonth(2028, 2).lengthOfMonth)
        assertEquals(31, dec.lengthOfMonth)
    }

    @Test
    fun itemOverride_빈값이면_기본값() {
        val base = Item(1, "a", 100, 5, emptyList())
        val ov = ItemOverride.diff(base, base)
        assertTrue(ov.isEmpty)
        assertNull(ov.amount)
        assertEquals(base, ov.applyTo(base))
    }

    // ---- 수입 자동 채우기 ----

    @Test
    fun income_입력_안한_달은_최근_입력한_달을_따른다() {
        var d = AppData().setIncome(nov.key, 3_000_000)

        assertEquals(3_000_000L, d.incomeFor(dec))
        assertTrue(d.incomeInherited(dec))
        assertEquals(3_000_000L, d.incomeFor(jan))

        d = d.setIncome(dec.key, 3_200_000)
        assertEquals(3_200_000L, d.incomeFor(dec))
        assertFalse(d.incomeInherited(dec))
        assertEquals(3_200_000L, d.incomeFor(jan))
        assertEquals(3_000_000L, d.incomeFor(nov))
    }

    @Test
    fun income_체크만_한_달도_지난_달_수입을_따른다() {
        val d = AppData()
            .setIncome(nov.key, 3_000_000)
            .addItem(nov.key, item("월세", 500_000))
            .toggleDone(dec.key, 1) // 12월 기록은 생겼지만 수입은 미입력

        assertEquals(3_000_000L, d.summary(dec).income)
    }

    @Test
    fun income_한번도_입력_안하면_0() {
        assertEquals(0L, AppData().incomeFor(dec))
        assertFalse(AppData().incomeInherited(dec))
    }

    // ---- 일회성 ----

    @Test
    fun addOneOff_그_달에만_있다() {
        val d = AppData().addOneOff(dec.key, item("경조사비", 100_000))

        assertTrue(d.items.single().isOneOff)
        assertTrue(d.itemsFor(nov).isEmpty())
        assertEquals(1, d.itemsFor(dec).size)
        assertTrue(d.itemsFor(jan).isEmpty())
    }

    @Test
    fun addOneOff_12월에_추가해도_1월로_잘_넘어간다() {
        val d = AppData().addOneOff(dec.key, item("연말 선물", 50_000))
        assertEquals("2027-01", d.items.single().endMonth)
    }

    @Test
    fun 매달_반복_항목은_일회성이_아니다() {
        val d = AppData().addItem(dec.key, item("월세", 1))
        assertFalse(d.items.single().isOneOff)
    }

    // ---- 실제 금액 입력 ----

    @Test
    fun completeWithAmount_그달_금액만_바뀌고_완료된다() {
        var d = AppData().addItem(nov.key, item("전기세", 50_000))
        val base = d.items.single()

        d = d.completeWithAmount(dec.key, base, 62_340)

        assertEquals(62_340L, d.only(dec).item.amount)
        assertTrue(1L in d.record(dec.key).done)
        assertEquals(50_000L, d.only(nov).item.amount)
        assertEquals(50_000L, d.only(jan).item.amount)
    }

    @Test
    fun completeWithAmount_이번달에_바꾼_다른_값은_유지한다() {
        var d = AppData().addItem(dec.key, item("전기세", 50_000, day = 10))
        val base = d.items.single()
        d = d.saveItemThisMonth(dec.key, base, base.copy(day = 20))

        d = d.completeWithAmount(dec.key, base, 70_000)

        assertEquals(20, d.only(dec).item.day)
        assertEquals(70_000L, d.only(dec).item.amount)
    }

    @Test
    fun askAmount_이번달만_저장해도_항목에_남는다() {
        var d = AppData().addItem(dec.key, item("전기세", 50_000))
        val base = d.items.single()

        d = d.saveItemThisMonth(dec.key, base, base.copy(askAmount = true))

        assertTrue(d.items.single().askAmount)
        assertTrue(d.only(jan).base.askAmount)
    }

    // ---- 통계 ----

    @Test
    fun monthlyTotals_오래된_달부터_n개() {
        var d = AppData()
            .addItem(nov.key, item("월세", 500_000))
            .addOneOff(dec.key, item("선물", 100_000))
        d = d.toggleDone(dec.key, 1)

        val t = d.monthlyTotals(jan, 3)
        assertEquals(listOf(nov, dec, jan), t.map { it.ym })
        assertEquals(listOf(500_000L, 600_000L, 500_000L), t.map { it.total })
        assertEquals(500_000L, t[1].doneSum)
    }

    @Test
    fun labelTotals_라벨별_합계와_라벨없음() {
        var (d, fixed) = AppData().saveLabel(Label(0, "고정비", LabelPalette[0]))
        val (d2, sub) = d.saveLabel(Label(0, "구독", LabelPalette[1]))
        d = d2
            .addItem(dec.key, item("월세", 500_000, labels = listOf(fixed)))
            .addItem(dec.key, item("넷플릭스", 17_000, labels = listOf(fixed, sub)))
            .addItem(dec.key, item("간식", 30_000))

        val t = d.labelTotals(dec)
        assertEquals(listOf("고정비", null, "구독"), t.map { it.label?.name })
        assertEquals(517_000L, t[0].amount)
        assertEquals(2, t[0].count)
        assertEquals(30_000L, t[1].amount)
        assertEquals(17_000L, t[2].amount)
    }

    @Test
    fun labelTotals_뺀_항목은_제외() {
        var d = AppData().addItem(dec.key, item("헬스", 70_000))
        d = d.setSkipped(dec.key, 1, true)
        assertTrue(d.labelTotals(dec).isEmpty())
    }
}
