package com.yeolife.mybudget.data

/*
 * 데이터 변경 로직. 모두 순수 함수라 안드로이드 없이 테스트할 수 있다.
 * month 는 "yyyy-MM" 키.
 */

private fun AppData.updateRecord(month: String, block: (MonthRecord) -> MonthRecord) =
    copy(months = months + (month to block(months[month] ?: MonthRecord())))

fun AppData.record(month: String): MonthRecord = months[month] ?: MonthRecord()

// ---- 월별 값 ----

/** v == null 이면 입력 취소 (이전 달 수입을 따라감) */
fun AppData.setIncome(month: String, v: Long?) = updateRecord(month) { it.copy(income = v) }

/** 수입을 입력하지 않은 달은 가장 최근에 입력한 달의 수입을 쓴다 (최대 3년 전까지) */
fun AppData.incomeFor(ym: YearMonth): Long = incomeSource(ym)?.let { months[it.key]?.income } ?: 0

/** 그 달 수입을 지난 달에서 가져왔는지 */
fun AppData.incomeInherited(ym: YearMonth): Boolean {
    val src = incomeSource(ym)
    return src != null && src != ym
}

private fun AppData.incomeSource(ym: YearMonth): YearMonth? =
    (0..36).asSequence().map { ym.plusMonths(-it) }.firstOrNull { months[it.key]?.income != null }

fun AppData.toggleDone(month: String, itemId: Long) = updateRecord(month) {
    it.copy(done = if (itemId in it.done) it.done - itemId else it.done + itemId)
}

// ---- 항목 ----

/** 새 항목: month 부터 매달 반복 */
fun AppData.addItem(month: String, item: Item) = copy(
    items = items + item.copy(id = nextId, startMonth = month),
    nextId = nextId + 1,
)

/** 일회성 항목: month 에만 있다 */
fun AppData.addOneOff(month: String, item: Item) = copy(
    items = items + item.copy(
        id = nextId,
        startMonth = month,
        endMonth = YearMonth.parse(month).plusMonths(1).key,
    ),
    nextId = nextId + 1,
)

/** 실제 금액을 넣고 완료 처리 (그 달 금액만 바뀜). parts 가 null 이면 하위 항목은 그대로 */
fun AppData.completeWithAmount(
    month: String, base: Item, amount: Long, parts: List<Part>? = null,
): AppData {
    val shown = record(month).overrides[base.id]?.applyTo(base) ?: base
    return saveItemThisMonth(month, base, shown.copy(amount = amount, parts = parts ?: shown.parts))
        .updateRecord(month) { it.copy(done = it.done + base.id) }
}

/**
 * 이 달에서만 수정.
 * 단, "체크할 때 금액 입력" 설정과 나머지 이름은 달마다 다를 이유가 없어서 항목 자체에 저장한다.
 */
fun AppData.saveItemThisMonth(month: String, base: Item, edited: Item): AppData {
    val withSettings = copy(items = items.map {
        if (it.id == base.id) it.copy(askAmount = edited.askAmount, restName = edited.restName) else it
    })
    return withSettings.updateRecord(month) { r ->
        val ov = ItemOverride.diff(base, edited)
        r.copy(overrides = if (ov.isEmpty) r.overrides - base.id else r.overrides + (base.id to ov))
    }
}

/**
 * 기본값 변경: month 부터 계속 적용.
 * 지난 달 기록은 바뀌지 않도록 그 달에 보이던 값을 override 로 고정해둔다.
 */
fun AppData.saveItemDefault(month: String, base: Item, edited: Item): AppData {
    val newBase = base.copy(
        name = edited.name, amount = edited.amount,
        day = edited.day, labelIds = edited.labelIds,
        askAmount = edited.askAmount,
        parts = edited.parts, restName = edited.restName,
    )
    val newMonths = months.mapValues { (key, r) ->
        when {
            key < month && base.activeIn(key) -> {
                val shown = r.overrides[base.id]?.applyTo(base) ?: base
                val keep = ItemOverride.diff(newBase, shown)
                r.copy(overrides = if (keep.isEmpty) r.overrides - base.id else r.overrides + (base.id to keep))
            }
            key == month -> r.copy(overrides = r.overrides - base.id)
            else -> r
        }
    }
    return copy(items = items.map { if (it.id == base.id) newBase else it }, months = newMonths)
}

/** 이 달의 수정을 취소하고 기본값으로 */
fun AppData.resetItemThisMonth(month: String, id: Long) =
    updateRecord(month) { it.copy(overrides = it.overrides - id) }

/** 이 달에서만 빼기 / 되돌리기 */
fun AppData.setSkipped(month: String, id: Long, skipped: Boolean) = updateRecord(month) {
    if (skipped) it.copy(skipped = it.skipped + id, done = it.done - id)
    else it.copy(skipped = it.skipped - id)
}

/** month 부터 삭제. 지난 달 기록은 유지하고, month 에 처음 만든 항목이면 완전히 지운다. */
fun AppData.deleteItemFrom(month: String, id: Long): AppData {
    val item = items.firstOrNull { it.id == id } ?: return this
    val hasPast = item.startMonth == null || item.startMonth < month
    return if (hasPast) {
        copy(items = items.map { if (it.id == id) it.copy(endMonth = month) else it })
    } else {
        copy(
            items = items.filterNot { it.id == id },
            months = months.mapValues { (_, r) ->
                r.copy(done = r.done - id, skipped = r.skipped - id, overrides = r.overrides - id)
            },
        )
    }
}

// ---- 라벨 ----

/** 라벨 저장 (id == 0 이면 새 라벨). 저장된 데이터와 라벨 id 반환 */
fun AppData.saveLabel(label: Label): Pair<AppData, Long> =
    if (label.id == 0L) {
        copy(labels = labels + label.copy(id = nextId), nextId = nextId + 1) to nextId
    } else {
        copy(labels = labels.map { if (it.id == label.id) label else it }) to label.id
    }

fun AppData.deleteLabel(id: Long) = copy(
    labels = labels.filterNot { it.id == id },
    items = items.map { it.copy(labelIds = it.labelIds - id) },
    months = months.mapValues { (_, r) ->
        r.copy(overrides = r.overrides.mapValues { (_, ov) -> ov.copy(labelIds = ov.labelIds?.minus(id)) })
    },
)

// ---- 요약 ----

data class MonthSummary(
    val income: Long,
    val total: Long,     // 이번 달 정산 전체 합계
    val doneSum: Long,   // 완료한 금액
    val doneCount: Int,
    val count: Int,
) {
    val remaining get() = total - doneSum   // 남은 정산
    val now get() = income - doneSum        // 지금 남은 돈
    val balance get() = income - total      // 잔액
    val progress get() = if (count == 0) 0f else doneCount / count.toFloat()
}

/** 해당 월 요약. 이 달에서 뺀 항목은 계산에서 제외 */
fun AppData.summary(ym: YearMonth): MonthSummary {
    val rec = record(ym.key)
    val active = itemsFor(ym).filterNot { it.skipped }
    val done = active.filter { it.base.id in rec.done }
    return MonthSummary(
        income = incomeFor(ym),
        total = active.sumOf { it.item.amount },
        doneSum = done.sumOf { it.item.amount },
        doneCount = done.size,
        count = active.size,
    )
}

// ---- 통계 ----

data class MonthTotal(val ym: YearMonth, val total: Long, val doneSum: Long, val income: Long)

/** end 를 포함해 최근 n 개월 (오래된 달부터) */
fun AppData.monthlyTotals(end: YearMonth, n: Int): List<MonthTotal> =
    (n - 1 downTo 0).map { end.plusMonths(-it) }.map { ym ->
        val s = summary(ym)
        MonthTotal(ym, s.total, s.doneSum, s.income)
    }

/** label == null 은 라벨 없음 */
data class LabelTotal(val label: Label?, val amount: Long, val count: Int)

/**
 * 라벨별 합계 (금액 큰 순). 라벨이 여러 개인 항목은 각 라벨에 모두 더한다.
 * 그래서 합계를 다 더하면 전체보다 클 수 있다.
 */
fun AppData.labelTotals(ym: YearMonth): List<LabelTotal> {
    val active = itemsFor(ym).filterNot { it.skipped }.map { it.item }
    val byLabel = labels.map { l ->
        val hit = active.filter { l.id in it.labelIds }
        LabelTotal(l, hit.sumOf { it.amount }, hit.size)
    }
    val none = active.filter { item -> item.labelIds.none { id -> labels.any { it.id == id } } }
    val noneTotal = LabelTotal(null, none.sumOf { it.amount }, none.size)
    return (byLabel + noneTotal).filter { it.count > 0 }.sortedByDescending { it.amount }
}

/** 하위 항목이 있는 항목의 나머지(생활비) 추이. null = 그 달에 해당 없음 */
data class RestHistory(val itemName: String, val restName: String, val months: List<Pair<YearMonth, Long?>>)

fun AppData.restHistories(end: YearMonth, n: Int): List<RestHistory> {
    val yms = (n - 1 downTo 0).map { end.plusMonths(-it) }
    val byMonth = yms.map { ym -> ym to itemsFor(ym).filterNot { it.skipped }.associateBy { it.base.id } }
    return items.map { item ->
        RestHistory(item.name, item.restName, byMonth.map { (ym, shown) ->
            ym to shown[item.id]?.item?.takeIf { it.parts.isNotEmpty() }?.rest
        })
    }.filter { h -> h.months.any { it.second != null } }
}
