package com.yeolife.mybudget.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.yeolife.mybudget.BudgetRepository
import com.yeolife.mybudget.MainActivity
import com.yeolife.mybudget.R
import com.yeolife.mybudget.data.AppData
import com.yeolife.mybudget.data.Day
import com.yeolife.mybudget.data.currentPeriod
import com.yeolife.mybudget.data.dateIn
import com.yeolife.mybudget.data.itemsFor
import com.yeolife.mybudget.data.record
import com.yeolife.mybudget.data.summary
import com.yeolife.mybudget.data.toggleDone
import com.yeolife.mybudget.ui.cost
import com.yeolife.mybudget.ui.won

private val ItemIdKey = ActionParameters.Key<Long>("itemId")
private val CompleteKey = ActionParameters.Key<Long>(MainActivity.EXTRA_COMPLETE_ITEM)

// 앱 테마와 같은 색 (라이트 / 다크)
private val Bg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1B1E23))
private val Ink = ColorProvider(day = Color(0xFF191F28), night = Color(0xFFE9ECF1))
private val Sub = ColorProvider(day = Color(0xFF6B7684), night = Color(0xFF9AA4B2))
private val Accent = ColorProvider(day = Color(0xFF3466F6), night = Color(0xFF7DA2FF))
private val Danger = ColorProvider(day = Color(0xFFE5484D), night = Color(0xFFFF8A8E))

/** 홈 화면 위젯: 이번 달 남은 돈 + 예정 항목, 바로 체크 */
class BudgetWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = BudgetRepository.get(context)
        provideContent {
            val data by repo.data.collectAsState()
            WidgetContent(data)
        }
    }
}

@Composable
private fun WidgetContent(data: AppData) {
    val ym = data.currentPeriod()
    val s = data.summary(ym)
    val rec = data.record(ym.key)
    val today = Day.today()
    val pending = data.itemsFor(ym)
        .filter { !it.skipped && it.base.id !in rec.done }
        .sortedBy { data.dateIn(ym, it.item.day) }

    Column(
        GlanceModifier
            .fillMaxSize()
            .background(Bg)
            .cornerRadius(20.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${ym.month}월 남은 돈", style = TextStyle(color = Sub, fontSize = 12.sp))
            Spacer(GlanceModifier.defaultWeight())
            Text("${s.doneCount} / ${s.count}", style = TextStyle(color = Sub, fontSize = 12.sp))
        }
        Text(
            won(s.now),
            style = TextStyle(color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(GlanceModifier.height(8.dp))

        if (pending.isEmpty()) {
            Text(
                if (s.count == 0) "앱에서 정산 항목을 추가해보세요" else "이번 달 정산 끝!",
                style = TextStyle(color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
        } else {
            LazyColumn {
                items(pending, itemId = { it.base.id }) { m ->
                    val day = data.dateIn(ym, m.item.day)
                    val dayColor = when {
                        day < today -> Danger
                        day == today -> Accent
                        else -> Sub
                    }
                    // 금액 입력이 필요한 항목은 앱을 열어서 입력
                    val checkAction = if (m.item.asksAmount) {
                        actionStartActivity<MainActivity>(actionParametersOf(CompleteKey to m.base.id))
                    } else {
                        actionRunCallback<ToggleDoneAction>(actionParametersOf(ItemIdKey to m.base.id))
                    }
                    Row(
                        GlanceModifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${day.month}/${day.day}",
                            style = TextStyle(color = dayColor, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            modifier = GlanceModifier.width(40.dp),
                        )
                        Text(
                            m.item.name,
                            style = TextStyle(color = Ink, fontSize = 14.sp),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight(),
                        )
                        Text(
                            cost(m.item.amount),
                            style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        Image(
                            provider = ImageProvider(R.drawable.widget_check),
                            contentDescription = "완료",
                            modifier = GlanceModifier.size(26.dp).clickable(checkAction),
                        )
                    }
                }
            }
        }
    }
}

/** 위젯에서 체크 */
class ToggleDoneAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ItemIdKey] ?: return
        BudgetRepository.get(context).update { it.toggleDone(it.currentPeriod().key, id) }
    }
}

class BudgetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BudgetWidget()
}
