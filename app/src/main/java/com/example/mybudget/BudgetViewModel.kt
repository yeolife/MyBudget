package com.example.mybudget

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.mybudget.data.AppData
import com.example.mybudget.data.Item
import com.example.mybudget.data.ItemOverride
import com.example.mybudget.data.MonthItem
import com.example.mybudget.data.itemsFor
import com.example.mybudget.data.Label
import com.example.mybudget.data.MonthRecord
import com.example.mybudget.data.Store
import com.example.mybudget.data.YearMonth

class BudgetViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    var data by mutableStateOf(store.load())
        private set

    var month by mutableStateOf(YearMonth.now())
        private set

    val record: MonthRecord get() = data.months[month.key] ?: MonthRecord()

    private fun update(block: (AppData) -> AppData) {
        data = block(data)
        store.save(data)
    }

    private fun updateRecord(block: (MonthRecord) -> MonthRecord) = update { d ->
        val key = month.key
        d.copy(months = d.months + (key to block(d.months[key] ?: MonthRecord())))
    }

    // ---- 내보내기 / 가져오기 ----
    private val resolver get() = getApplication<Application>().contentResolver

    fun exportTo(uri: Uri): Result<Unit> = runCatching {
        resolver.openOutputStream(uri)!!.use {
            it.write(store.exportString(data).toByteArray(Charsets.UTF_8))
        }
    }

    /** 백업 파일을 읽기만 한다 (적용은 replaceAll) */
    fun readBackup(uri: Uri): Result<AppData> = runCatching {
        val text = resolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        store.importString(text)
    }

    fun replaceAll(newData: AppData) = update { newData }

    // ---- 월 이동 ----
    fun prevMonth() { month = month.plusMonths(-1) }
    fun nextMonth() { month = month.plusMonths(1) }
    fun thisMonth() { month = YearMonth.now() }

    // ---- 월별 값 ----
    fun setIncome(v: Long) = updateRecord { it.copy(income = v) }
    fun toggleDone(itemId: Long) = updateRecord {
        it.copy(done = if (itemId in it.done) it.done - itemId else it.done + itemId)
    }

    // ---- 항목 ----
    val monthItems: List<MonthItem> get() = data.itemsFor(month)

    /** 새 항목: 지금 보고 있는 달부터 매달 반복 */
    fun addItem(item: Item) = update { d ->
        d.copy(
            items = d.items + item.copy(id = d.nextId, startMonth = month.key),
            nextId = d.nextId + 1,
        )
    }

    /** 이 달에서만 수정 */
    fun saveItemThisMonth(base: Item, edited: Item) = updateRecord { r ->
        val ov = ItemOverride.diff(base, edited)
        r.copy(overrides = if (ov.isEmpty) r.overrides - base.id else r.overrides + (base.id to ov))
    }

    /**
     * 기본값 변경: 이 달부터 계속 적용.
     * 지난 달 기록은 바뀌지 않도록 이전 값을 그 달의 override 로 고정해둔다.
     */
    fun saveItemDefault(base: Item, edited: Item) = update { d ->
        val newBase = base.copy(
            name = edited.name, amount = edited.amount,
            day = edited.day, labelIds = edited.labelIds,
        )
        val cur = month.key
        val months = d.months.mapValues { (key, r) ->
            when {
                key < cur && base.activeIn(key) -> {
                    // 그 달에 보이던 값 그대로 고정
                    val shown = r.overrides[base.id]?.applyTo(base) ?: base
                    val keep = ItemOverride.diff(newBase, shown)
                    r.copy(overrides = if (keep.isEmpty) r.overrides - base.id else r.overrides + (base.id to keep))
                }
                key == cur -> r.copy(overrides = r.overrides - base.id)
                else -> r
            }
        }
        d.copy(items = d.items.map { if (it.id == base.id) newBase else it }, months = months)
    }

    /** 이 달의 수정을 취소하고 기본값으로 */
    fun resetItemThisMonth(id: Long) = updateRecord { it.copy(overrides = it.overrides - id) }

    /** 이 달에서만 빼기 / 되돌리기 */
    fun setSkipped(id: Long, skipped: Boolean) = updateRecord {
        if (skipped) it.copy(skipped = it.skipped + id, done = it.done - id)
        else it.copy(skipped = it.skipped - id)
    }

    /** 이 달부터 삭제 (지난 달 기록은 유지) */
    fun deleteItemFromThisMonth(id: Long) = update { d ->
        val cur = month.key
        val item = d.items.first { it.id == id }
        val hasPast = item.startMonth == null || item.startMonth < cur
        if (hasPast) {
            d.copy(items = d.items.map { if (it.id == id) it.copy(endMonth = cur) else it })
        } else {
            // 이 달에 처음 만든 항목이면 완전히 삭제
            d.copy(
                items = d.items.filterNot { it.id == id },
                months = d.months.mapValues { (_, r) ->
                    r.copy(done = r.done - id, skipped = r.skipped - id, overrides = r.overrides - id)
                },
            )
        }
    }

    // ---- 라벨 ----
    /** 저장된 라벨 id 반환 (id == 0 이면 새 라벨) */
    fun saveLabel(label: Label): Long {
        var savedId = label.id
        update { d ->
            if (label.id == 0L) {
                savedId = d.nextId
                d.copy(labels = d.labels + label.copy(id = d.nextId), nextId = d.nextId + 1)
            } else {
                d.copy(labels = d.labels.map { if (it.id == label.id) label else it })
            }
        }
        return savedId
    }

    fun deleteLabel(id: Long) = update { d ->
        d.copy(
            labels = d.labels.filterNot { it.id == id },
            items = d.items.map { it.copy(labelIds = it.labelIds - id) },
            months = d.months.mapValues { (_, r) ->
                r.copy(overrides = r.overrides.mapValues { (_, ov) ->
                    ov.copy(labelIds = ov.labelIds?.minus(id))
                })
            },
        )
    }
}
