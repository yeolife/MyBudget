package com.yeolife.mybudget

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yeolife.mybudget.data.AppData
import com.yeolife.mybudget.data.BackupCodec
import com.yeolife.mybudget.data.Item
import com.yeolife.mybudget.data.Label
import com.yeolife.mybudget.data.LabelTotal
import com.yeolife.mybudget.data.MonthItem
import com.yeolife.mybudget.data.MonthRecord
import com.yeolife.mybudget.data.MonthSummary
import com.yeolife.mybudget.data.MonthTotal
import com.yeolife.mybudget.data.Part
import com.yeolife.mybudget.data.RestHistory
import com.yeolife.mybudget.data.YearMonth
import com.yeolife.mybudget.data.addItem
import com.yeolife.mybudget.data.addOneOff
import com.yeolife.mybudget.data.completeWithAmount
import com.yeolife.mybudget.data.currentPeriod
import com.yeolife.mybudget.data.deleteItemFrom
import com.yeolife.mybudget.data.deleteLabel
import com.yeolife.mybudget.data.incomeFor
import com.yeolife.mybudget.data.incomeInherited
import com.yeolife.mybudget.data.itemsFor
import com.yeolife.mybudget.data.labelTotals
import com.yeolife.mybudget.data.monthlyTotals
import com.yeolife.mybudget.data.record
import com.yeolife.mybudget.data.resetItemThisMonth
import com.yeolife.mybudget.data.restHistories
import com.yeolife.mybudget.data.saveItemDefault
import com.yeolife.mybudget.data.saveItemThisMonth
import com.yeolife.mybudget.data.saveLabel
import com.yeolife.mybudget.data.setIncome
import com.yeolife.mybudget.data.setSkipped
import com.yeolife.mybudget.data.summary
import com.yeolife.mybudget.data.toggleDone
import com.yeolife.mybudget.data.withStartDay
import kotlinx.coroutines.launch

/** 화면 상태. 데이터 변경 로직은 data/Ops.kt, 저장은 BudgetRepository */
class BudgetViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BudgetRepository.get(app)

    var data by mutableStateOf(repo.data.value)
        private set

    var backupState by mutableStateOf(repo.autoBackup.state.value)
        private set

    var month by mutableStateOf(repo.data.value.currentPeriod())
        private set

    /** 위젯에서 "금액 입력" 항목을 눌러 들어온 경우 */
    var pendingCompleteId by mutableStateOf<Long?>(null)
        private set

    init {
        // 위젯에서 바꾼 것도 바로 반영
        viewModelScope.launch { repo.data.collect { data = it } }
        viewModelScope.launch { repo.autoBackup.state.collect { backupState = it } }
    }

    val record: MonthRecord get() = data.record(month.key)
    val monthItems: List<MonthItem> get() = data.itemsFor(month)
    val summary: MonthSummary get() = data.summary(month)
    val income: Long get() = data.incomeFor(month)
    val incomeInherited: Boolean get() = data.incomeInherited(month)
    fun monthlyTotals(n: Int): List<MonthTotal> = data.monthlyTotals(month, n)
    fun restHistories(n: Int): List<RestHistory> = data.restHistories(month, n)
    val labelTotals: List<LabelTotal> get() = data.labelTotals(month)

    private fun update(block: (AppData) -> AppData) {
        data = repo.update(block)
    }

    /** 방금 한 변경을 취소한다. 그 사이(위젯 등) 다른 변경이 있었으면 덮어쓰지 않고 false */
    fun undo(after: AppData, before: AppData, beforeMonth: YearMonth): Boolean {
        var ok = false
        update { cur -> ok = cur == after; if (ok) before else cur }
        if (ok) month = beforeMonth
        return ok
    }

    // ---- 내보내기 / 가져오기 ----
    private val resolver get() = getApplication<Application>().contentResolver

    fun exportTo(uri: Uri): Result<Unit> = runCatching {
        resolver.openOutputStream(uri)!!.use {
            it.write(BackupCodec.toBackup(data).toByteArray(Charsets.UTF_8))
        }
    }

    /** 백업 파일을 읽기만 한다 (적용은 replaceAll) */
    fun readBackup(uri: Uri): Result<AppData> = runCatching {
        val text = resolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        BackupCodec.fromBackup(text)
    }

    fun replaceAll(newData: AppData) {
        update { newData }
        thisMonth()
    }

    // ---- 정산 시작일 ----
    fun setStartDay(day: Int) {
        update { it.withStartDay(day) }
        thisMonth()
    }

    // ---- 자동 백업 ----
    fun setBackupFolder(uri: Uri) = runCatching { repo.autoBackup.setFolder(uri, data) }
    fun disableBackup() = repo.autoBackup.disable()
    fun backupNow() = repo.autoBackup.backupNow(data)

    // ---- 월 이동 ----
    fun prevMonth() { month = month.plusMonths(-1) }
    fun nextMonth() { month = month.plusMonths(1) }
    fun thisMonth() { month = data.currentPeriod() }

    // ---- 위젯에서 들어옴 ----
    fun requestComplete(itemId: Long) {
        month = data.currentPeriod()
        pendingCompleteId = itemId
    }
    fun clearPendingComplete() { pendingCompleteId = null }

    // ---- 월별 값 ----
    fun setIncome(v: Long?) = update { it.setIncome(month.key, v) }
    fun toggleDone(itemId: Long) = update { it.toggleDone(month.key, itemId) }
    fun completeWithAmount(base: Item, amount: Long, parts: List<Part>? = null) =
        update { it.completeWithAmount(month.key, base, amount, parts) }

    // ---- 항목 ----
    fun addItem(item: Item, oneOff: Boolean) = update {
        if (oneOff) it.addOneOff(month.key, item) else it.addItem(month.key, item)
    }
    fun saveItemThisMonth(base: Item, edited: Item) = update { it.saveItemThisMonth(month.key, base, edited) }
    fun saveItemDefault(base: Item, edited: Item) = update { it.saveItemDefault(month.key, base, edited) }
    fun resetItemThisMonth(id: Long) = update { it.resetItemThisMonth(month.key, id) }
    fun setSkipped(id: Long, skipped: Boolean) = update { it.setSkipped(month.key, id, skipped) }
    fun deleteItemFromThisMonth(id: Long) = update { it.deleteItemFrom(month.key, id) }

    // ---- 라벨 ----
    /** 저장된 라벨 id 반환 */
    fun saveLabel(label: Label): Long {
        var id = 0L
        update { d -> d.saveLabel(label).let { (nd, newId) -> id = newId; nd } }
        return id
    }

    fun deleteLabel(id: Long) = update { it.deleteLabel(id) }
}
