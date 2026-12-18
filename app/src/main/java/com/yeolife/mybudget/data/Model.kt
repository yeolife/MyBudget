package com.yeolife.mybudget.data

import java.util.Calendar

data class Label(
    val id: Long,
    val name: String,
    val color: Long, // ARGB
)

/** 한 번에 같이 결제되는 하위 항목 (예: 신용카드 안의 통신비) */
data class Part(val name: String, val amount: Long)

const val DEFAULT_REST_NAME = "생활비"

/** 매달 반복되는 정산 항목 (기본값) */
data class Item(
    val id: Long,
    val name: String,
    val amount: Long, // 음수 = 들어오는 돈 (페이백 등)
    val day: Int, // 1..31, 해당 월의 말일보다 크면 말일로 처리
    val labelIds: List<Long>,
    val startMonth: String? = null, // 이 달부터 보임 ("yyyy-MM"), null = 항상
    val endMonth: String? = null,   // 이 달부터 안 보임, null = 계속
    val askAmount: Boolean = false, // 체크할 때 실제 금액 입력
    val parts: List<Part> = emptyList(), // 하위 항목. amount 는 이걸 포함한 총액
    val restName: String = DEFAULT_REST_NAME, // 총액에서 하위 항목을 뺀 나머지의 이름
) {
    /** 총액에서 하위 항목을 뺀 나머지 */
    val rest: Long get() = amount - parts.sumOf { it.amount }

    /** 체크할 때 금액을 물어보는 항목 */
    val asksAmount: Boolean get() = askAmount || parts.isNotEmpty()

    fun activeIn(key: String) =
        (startMonth == null || key >= startMonth) && (endMonth == null || key < endMonth)

    /** 한 달만 있는 일회성 항목 */
    val isOneOff: Boolean
        get() = startMonth != null && endMonth != null &&
            YearMonth.parse(startMonth).plusMonths(1).key == endMonth
}

/** 특정 월에서만 바뀐 값. null 인 필드는 기본값을 따른다. */
data class ItemOverride(
    val name: String? = null,
    val amount: Long? = null,
    val day: Int? = null,
    val labelIds: List<Long>? = null,
    val parts: List<Part>? = null,
) {
    val isEmpty
        get() = name == null && amount == null && day == null && labelIds == null && parts == null

    fun applyTo(item: Item) = item.copy(
        name = name ?: item.name,
        amount = amount ?: item.amount,
        day = day ?: item.day,
        labelIds = labelIds ?: item.labelIds,
        parts = parts ?: item.parts,
    )

    companion object {
        /** base 와 다른 부분만 담은 override */
        fun diff(base: Item, edited: Item) = ItemOverride(
            name = edited.name.takeIf { it != base.name },
            amount = edited.amount.takeIf { it != base.amount },
            day = edited.day.takeIf { it != base.day },
            labelIds = edited.labelIds.takeIf { it != base.labelIds },
            parts = edited.parts.takeIf { it != base.parts },
        )
    }
}

/** 월별로 따로 기록되는 값 */
data class MonthRecord(
    val income: Long? = null, // null = 입력 안 함 (이전 달 수입을 따라감)
    val done: Set<Long> = emptySet(),
    val overrides: Map<Long, ItemOverride> = emptyMap(),
    val skipped: Set<Long> = emptySet(), // 이 달에서만 뺀 항목
)

/** 특정 월에 보여줄 항목 (월별 수정이 반영된 값) */
data class MonthItem(
    val base: Item,
    val item: Item,
    val overridden: Boolean,
    val skipped: Boolean,
) {
    /** 금액(하위 항목 포함) 말고 다른 것도 이번 달만 바꿨는지 */
    val overriddenBeyondAmount get() = item.copy(amount = base.amount, parts = base.parts) != base
}

fun AppData.itemsFor(ym: YearMonth): List<MonthItem> {
    val rec = months[ym.key] ?: MonthRecord()
    return items.filter { it.activeIn(ym.key) }.map { base ->
        val ov = rec.overrides[base.id]
        MonthItem(
            base = base,
            item = ov?.applyTo(base) ?: base,
            overridden = ov != null && !ov.isEmpty,
            skipped = base.id in rec.skipped,
        )
    }
}

data class AppData(
    val labels: List<Label> = emptyList(),
    val items: List<Item> = emptyList(),
    val months: Map<String, MonthRecord> = emptyMap(),
    val nextId: Long = 1,
    val startDay: Int = DEFAULT_START_DAY, // 정산 시작일 (Period.kt)
)

data class YearMonth(val year: Int, val month: Int) {
    val key: String get() = "%04d-%02d".format(year, month)

    val lengthOfMonth: Int
        get() = Calendar.getInstance().run {
            clear()
            set(year, month - 1, 1)
            getActualMaximum(Calendar.DAY_OF_MONTH)
        }

    fun plusMonths(n: Int): YearMonth {
        val total = year * 12 + (month - 1) + n
        return YearMonth(total / 12, total % 12 + 1)
    }

    companion object {
        /** "yyyy-MM" */
        fun parse(key: String): YearMonth =
            YearMonth(key.substring(0, 4).toInt(), key.substring(5, 7).toInt())
    }
}

/** 라벨 색상 팔레트. 라벨끼리 같은 색은 쓸 수 없다. */
val LabelPalette: List<Long> = listOf(
    0xFFE53935, // red
    0xFFFB8C00, // orange
    0xFFF9A825, // yellow
    0xFF7CB342, // lime
    0xFF43A047, // green
    0xFF00897B, // teal
    0xFF00ACC1, // cyan
    0xFF1E88E5, // blue
    0xFF3949AB, // indigo
    0xFF8E24AA, // purple
    0xFFD81B60, // pink
    0xFF6D4C41, // brown
    0xFF546E7A, // blue grey
    0xFF212121, // black
)
