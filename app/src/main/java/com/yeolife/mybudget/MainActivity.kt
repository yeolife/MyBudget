package com.yeolife.mybudget

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.yeolife.mybudget.ui.BudgetScreen
import com.yeolife.mybudget.ui.theme.MyBudgetTheme

class MainActivity : ComponentActivity() {
    private val vm: BudgetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            MyBudgetTheme {
                BudgetScreen(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** 위젯에서 "금액 입력" 항목을 눌렀을 때 */
    private fun handleIntent(intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_COMPLETE_ITEM, -1L) ?: -1L
        if (id > 0) {
            vm.requestComplete(id)
            intent?.removeExtra(EXTRA_COMPLETE_ITEM)
        }
    }

    companion object {
        const val EXTRA_COMPLETE_ITEM = "complete_item"
    }
}
