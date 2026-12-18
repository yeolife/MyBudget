package com.yeolife.mybudget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.yeolife.mybudget.backup.AutoBackup
import com.yeolife.mybudget.data.AppData
import com.yeolife.mybudget.data.Store
import com.yeolife.mybudget.widget.BudgetWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * 앱 전체에서 하나만 쓰는 데이터 저장소.
 * 앱 화면과 홈 화면 위젯이 같은 데이터를 보고, 바뀌면 파일 저장 → 위젯 갱신 → 자동 백업.
 */
class BudgetRepository private constructor(private val context: Context) {
    private val store = Store(context)
    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var widgetJob: Job? = null

    val autoBackup = AutoBackup(context, scope)

    private val _data = MutableStateFlow(store.load())
    val data: StateFlow<AppData> = _data

    fun update(block: (AppData) -> AppData): AppData {
        val new = synchronized(lock) {
            block(_data.value).also {
                _data.value = it
                store.save(it)
            }
        }
        onChanged(new)
        return new
    }

    private fun onChanged(d: AppData) {
        autoBackup.schedule(d)
        widgetJob?.cancel()
        widgetJob = scope.launch {
            delay(300) // 연속으로 바뀔 때 한 번만
            runCatching { BudgetWidget().updateAll(context) }
        }
    }

    companion object {
        @Volatile private var instance: BudgetRepository? = null

        fun get(context: Context): BudgetRepository =
            instance ?: synchronized(this) {
                instance ?: BudgetRepository(context.applicationContext).also { instance = it }
            }
    }
}
