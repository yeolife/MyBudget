package com.yeolife.mybudget.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yeolife.mybudget.data.LabelTotal
import com.yeolife.mybudget.data.MonthTotal
import com.yeolife.mybudget.data.RestHistory
import com.yeolife.mybudget.data.YearMonth
import com.yeolife.mybudget.ui.theme.Money

/** 통계: 최근 6개월 정산 합계 + 이번 달 라벨별 합계 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    month: YearMonth,
    totals: List<MonthTotal>,
    labelTotals: List<LabelTotal>,
    restHistories: List<RestHistory>,
    hasMultiLabelItems: Boolean,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("통계", style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.ArrowBack, "닫기") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
        ) { padding ->
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    MonthlyCard(totals)
                    restHistories.forEach { RestCard(it) }
                    LabelCard(month, labelTotals, hasMultiLabelItems)
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun StatCard(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) { content() }
    }
}

// ───────────────────────── 월별 ─────────────────────────

@Composable
private fun MonthlyCard(totals: List<MonthTotal>) {
    val cs = MaterialTheme.colorScheme
    // 기본 선택: 지금 보고 있는 달 (마지막)
    var selected by remember(totals) { mutableIntStateOf(totals.lastIndex) }
    val sel = totals.getOrNull(selected)
    val max = (totals.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1L)

    StatCard {
        Text("월별 정산 합계", style = MaterialTheme.typography.titleMedium)
        Text(
            "최근 ${totals.size}개월 · 막대를 누르면 자세히 보여요",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        if (sel != null) {
            Text(
                "${sel.ym.year}년 ${sel.ym.month}월",
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurfaceVariant,
            )
            Text(
                cost(sel.total),
                style = MaterialTheme.typography.headlineSmall.merge(Money),
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "완료 ${cost(sel.doneSum)}",
                    style = MaterialTheme.typography.bodySmall.merge(Money),
                    color = cs.onSurfaceVariant,
                )
                if (sel.income > 0) {
                    Text(
                        "수입 대비 ${(sel.total * 100 / sel.income)}%",
                        style = MaterialTheme.typography.bodySmall.merge(Money),
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().height(160.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            totals.forEachIndexed { i, t ->
                val isSel = i == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { selected = i },
                ) {
                    // 막대 (위쪽만 둥글게, 바닥에 붙음)
                    val fraction = (t.total.toFloat() / max).coerceIn(0f, 1f)
                    val barColor = if (isSel) cs.primary else cs.primary.copy(alpha = 0.28f)
                    Canvas(Modifier.weight(1f).fillMaxWidth(0.62f)) {
                        val h = size.height * fraction
                        if (h > 0f) {
                            val r = 4.dp.toPx().coerceAtMost(h)
                            val top = size.height - h
                            val path = Path().apply {
                                addRoundRect(
                                    androidx.compose.ui.geometry.RoundRect(
                                        left = 0f, top = top, right = size.width, bottom = size.height,
                                        topLeftCornerRadius = CornerRadius(r, r),
                                        topRightCornerRadius = CornerRadius(r, r),
                                        bottomLeftCornerRadius = CornerRadius.Zero,
                                        bottomRightCornerRadius = CornerRadius.Zero,
                                    )
                                )
                            }
                            drawPath(path, barColor)
                        }
                        // 바닥선
                        drawRect(
                            color = cs.outlineVariant,
                            topLeft = Offset(-4.dp.toPx(), size.height - 1.dp.toPx()),
                            size = Size(size.width + 8.dp.toPx(), 1.dp.toPx()),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${t.ym.month}월",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSel) cs.onSurface else cs.onSurfaceVariant,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

// ───────────────────────── 나머지(생활비) ─────────────────────────

@Composable
private fun RestCard(h: RestHistory) {
    val cs = MaterialTheme.colorScheme
    StatCard {
        Text(h.restName, style = MaterialTheme.typography.titleMedium)
        Text("${h.itemName} 나머지 금액", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            h.months.forEach { (ym, rest) ->
                if (rest != null) Row {
                    Text("${ym.month}월", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        won(rest),
                        style = MaterialTheme.typography.bodyMedium.merge(Money),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

// ───────────────────────── 라벨별 ─────────────────────────

@Composable
private fun LabelCard(month: YearMonth, totals: List<LabelTotal>, hasMultiLabelItems: Boolean) {
    val cs = MaterialTheme.colorScheme
    val max = (totals.maxOfOrNull { it.amount } ?: 0L).coerceAtLeast(1L)

    StatCard {
        Text("라벨별 합계", style = MaterialTheme.typography.titleMedium)
        Text(
            "${month.month}월",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        if (totals.isEmpty()) {
            Text(
                "이번 달 항목이 없어요",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            return@StatCard
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            totals.forEach { t ->
                val color = t.label?.let { Color(it.color) } ?: cs.outline
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(10.dp).height(10.dp).background(color, RoundedCornerShape(3.dp)))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            t.label?.name ?: "라벨 없음",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${t.count}개",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            cost(t.amount),
                            style = MaterialTheme.typography.bodyMedium.merge(Money),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    // 가장 큰 라벨 기준 막대
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(cs.surfaceContainerHighest, RoundedCornerShape(4.dp))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((t.amount.toFloat() / max).coerceIn(0f, 1f))
                                .height(8.dp)
                                .background(color, RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        if (hasMultiLabelItems) {
            Spacer(Modifier.height(14.dp))
            Text(
                "라벨이 여러 개인 항목은 각 라벨에 모두 더해져요",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
    }
}
