package com.yeolife.mybudget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val sample = AppData(
        labels = listOf(
            Label(1, "고정비", LabelPalette[0]),
            Label(2, "구독", LabelPalette[3]),
        ),
        items = listOf(
            Item(3, "월세", 500_000, 25, listOf(1)),
            Item(4, "넷플릭스", 17_000, 31, listOf(2), startMonth = "2026-11", endMonth = "2027-03"),
        ),
        months = mapOf(
            "2026-12" to MonthRecord(
                income = 3_000_000,
                done = setOf(3),
                overrides = mapOf(
                    3L to ItemOverride(amount = 550_000),
                    4L to ItemOverride(name = "넷플릭스 프리미엄", day = 15, labelIds = emptyList()),
                ),
                skipped = setOf(4),
            ),
        ),
        nextId = 5,
    )

    @Test
    fun 저장했다_불러오면_그대로다() {
        assertEquals(sample, BackupCodec.fromJson(BackupCodec.toJson(sample)))
    }

    @Test
    fun 백업했다_복원하면_그대로다() {
        assertEquals(sample, BackupCodec.fromBackup(BackupCodec.toBackup(sample)))
    }

    @Test
    fun 빈_데이터도_된다() {
        assertEquals(AppData(), BackupCodec.fromBackup(BackupCodec.toBackup(AppData())))
    }

    @Test(expected = IllegalArgumentException::class)
    fun 가계부_백업이_아닌_JSON은_거부한다() {
        BackupCodec.fromBackup("""{"hello": "world"}""")
    }

    @Test(expected = Exception::class)
    fun JSON이_아니면_거부한다() {
        BackupCodec.fromBackup("그냥 텍스트")
    }

    @Test
    fun nextId가_기존_id보다_작으면_고친다() {
        val broken = BackupCodec.toJson(sample).replace("\"nextId\":5", "\"nextId\":1")
        val d = BackupCodec.fromJson(broken)
        assertTrue(d.nextId > d.items.maxOf { it.id })
    }

    @Test
    fun 예전_형식의_통장잔액_필드는_무시하고_읽는다() {
        val old = """
            {"nextId":2,"labels":[],
             "items":[{"id":1,"name":"월세","amount":500000,"day":25,"labels":[]}],
             "months":{"2026-12":{"balance":1000000,"income":3000000,"done":[1]}}}
        """.trimIndent()
        val d = BackupCodec.fromBackup(old)
        assertEquals(3_000_000L, d.months.getValue("2026-12").income)
        assertEquals(setOf(1L), d.months.getValue("2026-12").done)
        assertEquals(null, d.items.single().startMonth)
    }

    @Test
    fun 버전1의_수입_0은_미입력으로_읽는다() {
        val v1 = """{"version":1,"nextId":1,"labels":[],"items":[],"months":{"2026-12":{"income":0,"done":[]}}}"""
        assertEquals(null, BackupCodec.fromBackup(v1).months.getValue("2026-12").income)
    }

    @Test
    fun 버전2는_수입_0을_그대로_읽는다() {
        val d = AppData(months = mapOf("2026-12" to MonthRecord(income = 0)))
        assertEquals(0L, BackupCodec.fromBackup(BackupCodec.toBackup(d)).months.getValue("2026-12").income)
    }

    @Test
    fun 미입력_수입과_금액입력_설정이_보존된다() {
        val d = AppData(
            items = listOf(Item(1, "전기세", 50_000, 10, emptyList(), askAmount = true)),
            months = mapOf("2026-12" to MonthRecord(income = null, done = setOf(1))),
            nextId = 2,
        )
        assertEquals(d, BackupCodec.fromBackup(BackupCodec.toBackup(d)))
    }
}
