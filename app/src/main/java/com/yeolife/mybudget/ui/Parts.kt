package com.yeolife.mybudget.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.yeolife.mybudget.data.Item
import com.yeolife.mybudget.data.Part
import com.yeolife.mybudget.ui.theme.Money

/** 입력 중인 하위 항목 */
data class PartInput(val name: String = "", val amount: String = "") {
    val value: Long get() = amount.toLongOrNull() ?: 0
    val isBlank get() = name.isBlank() && value == 0L
    fun toPart() = Part(name.trim(), value)
}

fun List<Part>.toInputs() = map { PartInput(it.name, if (it.amount == 0L) "" else it.amount.toString()) }

private fun <T> List<T>.replaced(i: Int, v: T) = mapIndexed { j, old -> if (j == i) v else old }

/** 목록: 접었다 펴는 세부 내역 */
@Composable
fun PartsFooter(item: Item) {
    val cs = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column {
        HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = cs.outlineVariant)
        if (expanded) {
            Column(
                Modifier.padding(start = 72.dp, end = 48.dp, top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PartLine(item.restName, item.rest, strong = true)
                item.parts.forEach { PartLine(it.name, it.amount) }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .heightIn(min = 40.dp),
        ) {
            Text(
                if (expanded) "접기" else "세부 ${item.parts.size + 1}개",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            Icon(
                if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                null,
                Modifier.size(18.dp),
                tint = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PartLine(name: String, amount: Long, strong: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val weight = if (strong) FontWeight.Bold else FontWeight.Normal
    Row {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = weight)
        Spacer(Modifier.width(8.dp))
        Text(
            won(amount),
            style = MaterialTheme.typography.bodyMedium.merge(Money),
            fontWeight = weight,
            color = if (amount < 0) cs.error else cs.onSurface,
        )
    }
}

/** 항목 창: 하위 항목 편집. total = 하위까지 더한 총액 (하위가 없으면 null) */
@Composable
fun PartsEditor(
    total: Long?,
    parts: List<PartInput>,
    onPartsChange: (List<PartInput>) -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("함께 결제하는 하위 항목", style = MaterialTheme.typography.labelLarge)
        parts.forEachIndexed { i, p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = p.name,
                    onValueChange = { onPartsChange(parts.replaced(i, p.copy(name = it.take(20)))) },
                    label = { Text("이름") },
                    singleLine = true,
                    isError = p.name.isBlank() && p.value > 0,
                    shape = shape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                MoneyField(
                    value = p.amount,
                    onValueChange = { onPartsChange(parts.replaced(i, p.copy(amount = it))) },
                    label = "금액",
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onPartsChange(parts.filterIndexed { j, _ -> j != i }) }) {
                    Icon(Icons.Default.Close, "하위 항목 삭제", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        TextButton(onClick = { onPartsChange(parts + PartInput()) }) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("하위 항목 추가")
        }
        if (total != null) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("총액", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(
                    won(total),
                    style = MaterialTheme.typography.titleMedium.merge(Money),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun Long.toInput() = if (this <= 0L) "" else toString()

/**
 * 하위 항목이 있는 항목을 체크할 때. 총액과 나머지(생활비) 중 마지막에 고친 쪽을 기준으로
 * 다른 쪽을 계산한다. 처음에는 총액이 기준이다.
 */
@Composable
fun BundleDialog(
    item: Item,
    onDismiss: () -> Unit,
    onConfirm: (total: Long, parts: List<Part>) -> Unit,
) {
    var byTotal by remember { mutableStateOf(true) }
    var typed by remember { mutableStateOf(item.amount.toInput()) } // 기준이 되는 쪽의 입력값
    var parts by remember { mutableStateOf(item.parts.toInputs()) }
    val value = typed.toLongOrNull() ?: 0
    val partsSum = parts.sumOf { it.value }
    val total = if (byTotal) value else value + partsSum
    val rest = total - partsSum
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                MoneyField(
                    if (byTotal) typed else total.toInput(),
                    { byTotal = true; typed = it },
                    "총액",
                    Modifier.fillMaxWidth().focusRequester(focus),
                    imeAction = ImeAction.Next,
                )
                if (rest < 0) Text(
                    "하위 합계가 ${won(-rest)} 더 많아요",
                    Modifier.padding(start = 14.dp, top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(12.dp))
                MoneyField(
                    if (byTotal) rest.toInput() else typed,
                    { byTotal = false; typed = it },
                    item.restName,
                    Modifier.fillMaxWidth(),
                    imeAction = ImeAction.Next,
                )
                parts.forEachIndexed { i, p ->
                    MoneyField(
                        p.amount,
                        { parts = parts.replaced(i, p.copy(amount = it)) },
                        p.name,
                        Modifier.fillMaxWidth(),
                        imeAction = if (i == parts.lastIndex) ImeAction.Done else ImeAction.Next,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = rest >= 0,
                onClick = { onConfirm(total, parts.map { it.toPart() }) },
            ) { Text("완료") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}
