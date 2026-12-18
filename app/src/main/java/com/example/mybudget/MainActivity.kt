package com.example.mybudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.mybudget.ui.BudgetScreen
import com.example.mybudget.ui.theme.MyBudgetTheme

class MainActivity : ComponentActivity() {
    private val vm: BudgetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyBudgetTheme {
                BudgetScreen(vm)
            }
        }
    }
}
