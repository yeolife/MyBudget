package com.yeolife.mybudget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yeolife.mybudget.data.Label
import com.yeolife.mybudget.data.LabelPalette
import androidx.compose.runtime.LaunchedEffect

fun won(v: Long): String = "%,d원".format(v)

/** 나가는 돈 기준 금액. 음수(들어오는 돈)는 +로 보여준다. */
fun cost(v: Long): String = if (v < 0) "+" + won(-v) else won(v)

/** 나가는 돈 / 들어오는 돈 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DirectionToggle(incoming: Boolean, onChange: (Boolean) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !incoming,
            onClick = { onChange(false) },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
        ) { Text("나가는 돈") }
        SegmentedButton(
            selected = incoming,
            onClick = { onChange(true) },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
        ) { Text("들어오는 돈") }
    }
}

/** 숫자 입력에 천 단위 콤마 표시 */
private object ThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val n = raw.length
        fun commaBefore(i: Int) = i > 0 && (n - i) % 3 == 0
        val out = buildString {
            raw.forEachIndexed { i, c -> if (commaBefore(i)) append(','); append(c) }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset + (1 until offset.coerceAtMost(n)).count { commaBefore(it) }

            override fun transformedToOriginal(offset: Int): Int {
                var o = 0
                while (o < n && originalToTransformed(o + 1) <= offset) o++
                return o
            }
        }
        return TransformedText(AnnotatedString(out), mapping)
    }
}

@Composable
fun MoneyField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    textStyle: androidx.compose.ui.text.TextStyle = androidx.compose.material3.LocalTextStyle.current,
) {
    OutlinedTextField(
        value = value,
        textStyle = textStyle,
        shape = RoundedCornerShape(14.dp),
        onValueChange = { s -> onValueChange(s.filter(Char::isDigit).trimStart('0').take(13)) },
        label = { Text(label) },
        suffix = { Text("원") },
        singleLine = true,
        visualTransformation = ThousandsTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        modifier = modifier,
    )
}

/** 금액 하나를 입력받는 다이얼로그 */
@Composable
fun MoneyDialog(
    title: String,
    initial: Long,
    onDismiss: () -> Unit,
    hint: String? = null,
    confirmText: String = "확인",
    signed: Boolean = false, // 들어오는 돈(음수)도 고를 수 있게
    onConfirm: (Long) -> Unit,
) {
    var text by remember { mutableStateOf(if (initial == 0L) "" else kotlin.math.abs(initial).toString()) }
    var incoming by remember { mutableStateOf(initial < 0) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            androidx.compose.foundation.layout.Column {
                if (signed) {
                    DirectionToggle(incoming) { incoming = it }
                    Spacer(Modifier.height(12.dp))
                }
                MoneyField(text, { text = it }, "금액", Modifier.fillMaxWidth().focusRequester(focus))
                if (hint != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm((text.toLongOrNull() ?: 0) * if (signed && incoming) -1 else 1) }) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

/** 1~31일 중 하나 고르기 */
@Composable
fun DayPickerDialog(
    selected: Int,
    onDismiss: () -> Unit,
    title: String = "매월 정산일",
    lastDay: Int = 31,
    onPick: (Int) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            androidx.compose.foundation.layout.Column {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items((1..lastDay).toList()) { d ->
                        val sel = d == selected
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(
                                    if (sel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    CircleShape,
                                )
                                .clickable(onClick = { onPick(d) }),
                        ) {
                            Text(
                                "$d",
                                color = if (sel) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("닫기") } },
    )
}

/** 작은 라벨 배지 */
@Composable
fun LabelBadge(label: Label) {
    val c = Color(label.color)
    Text(
        label.name,
        color = c,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .background(c.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun ColorDot(color: Long, size: Int = 10) {
    Box(Modifier.size(size.dp).background(Color(color), CircleShape))
}

/** 라벨 추가/수정 다이얼로그. 다른 라벨이 쓰는 색은 고를 수 없다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelEditDialog(
    label: Label?, // null = 새 라벨
    allLabels: List<Label>,
    onDismiss: () -> Unit,
    onSave: (Label) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val others = allLabels.filter { it.id != label?.id }
    val usedColors = others.map { it.color }.toSet()
    var name by remember { mutableStateOf(label?.name ?: "") }
    var color by remember {
        mutableStateOf(label?.color ?: LabelPalette.firstOrNull { it !in usedColors })
    }
    val nameTaken = others.any { it.name == name.trim() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (label == null) focus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (label == null) "새 라벨" else "라벨 수정") },
        text = {
            androidx.compose.foundation.layout.Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(12) },
                    label = { Text("라벨 이름") },
                    singleLine = true,
                    isError = nameTaken,
                    supportingText = if (nameTaken) ({ Text("이미 있는 이름이에요") }) else null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                Spacer(Modifier.height(12.dp))
                Text("색상", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                if (color == null) {
                    Text(
                        "남은 색상이 없어요. 기존 라벨을 지워주세요.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LabelPalette.forEach { c ->
                        val used = c in usedColors
                        val sel = c == color
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .alpha(if (used) 0.2f else 1f)
                                .background(Color(c), CircleShape)
                                .then(
                                    if (sel) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable(enabled = !used) { color = c },
                        ) {
                            if (sel) Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !nameTaken && color != null,
                onClick = { onSave(Label(label?.id ?: 0, name.trim(), color!!)) },
            ) { Text("저장") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("삭제", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("취소") }
            }
        },
    )
}

/** 라벨 관리 (목록 + 추가/수정/삭제) */
@Composable
fun LabelManagerDialog(
    labels: List<Label>,
    onDismiss: () -> Unit,
    onSave: (Label) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var editing by remember { mutableStateOf<Label?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("라벨 관리") },
        text = {
            androidx.compose.foundation.layout.Column {
                if (labels.isEmpty()) {
                    Text("아직 라벨이 없어요.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                labels.forEach { l ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editing = l }
                            .padding(vertical = 12.dp),
                    ) {
                        ColorDot(l.color, 14)
                        Spacer(Modifier.size(12.dp))
                        Text(l.name, Modifier.weight(1f))
                        Text("수정", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("닫기") } },
    )

    editing?.let { l ->
        LabelEditDialog(
            label = l,
            allLabels = labels,
            onDismiss = { editing = null },
            onSave = { onSave(it); editing = null },
            onDelete = { onDelete(l.id); editing = null },
        )
    }
}
