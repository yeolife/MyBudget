package com.example.mybudget.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mybudget.BudgetViewModel
import com.example.mybudget.data.AppData
import com.example.mybudget.data.Item
import com.example.mybudget.data.Label
import com.example.mybudget.data.LabelPalette
import com.example.mybudget.data.MonthItem
import com.example.mybudget.data.MonthRecord
import com.example.mybudget.data.YearMonth
import com.example.mybudget.ui.theme.Money
import kotlinx.coroutines.launch
import java.util.Calendar

/** 넓은 화면(태블릿, 가로 모드)에서 두 칸 배치로 바꾸는 기준 */
private val WideBreakpoint = 720.dp
private val ListMaxWidth = 680.dp

private enum class Due { NONE, TODAY, OVERDUE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(vm: BudgetViewModel) {
    val data = vm.data
    val month = vm.month
    val record = vm.record
    val monthItems = vm.monthItems
    val labelsById = data.labels.associateBy { it.id }
    val nowMonth = YearMonth.now()
    val isThisMonth = month == nowMonth

    var sheet by remember { mutableStateOf<MonthItem?>(null) }
    var adding by remember { mutableStateOf(false) }
    var showIncome by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<AppData?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun toast(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            vm.exportTo(uri).fold(
                onSuccess = { toast("백업 파일을 저장했어요") },
                onFailure = { toast("저장 실패: ${it.message}") },
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.readBackup(uri).fold(
                onSuccess = { pendingImport = it },
                onFailure = { toast("불러오기 실패: 올바른 백업 파일이 아니에요") },
            )
        }
    }

    // 해당 월의 실제 정산일 (말일 보정)
    fun dayOf(item: Item) = item.day.coerceAtMost(month.lengthOfMonth)
    val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    fun dueOf(m: MonthItem): Due {
        if (m.base.id in record.done) return Due.NONE
        return when {
            month.key < nowMonth.key -> Due.OVERDUE
            !isThisMonth -> Due.NONE
            dayOf(m.item) < today -> Due.OVERDUE
            dayOf(m.item) == today -> Due.TODAY
            else -> Due.NONE
        }
    }

    val active = monthItems.filterNot { it.skipped }
    val skipped = monthItems.filter { it.skipped }
    val byDay = compareBy<MonthItem>({ dayOf(it.item) }, { it.item.name })
    val pending = active.filter { it.base.id !in record.done }.sortedWith(byDay)
    val done = active.filter { it.base.id in record.done }.sortedWith(byDay)

    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    if (!isThisMonth) {
                        TextButton(onClick = vm::thisMonth) { Text("이번 달") }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = vm::prevMonth) {
                            Icon(Icons.Default.KeyboardArrowLeft, "이전 달")
                        }
                        Text(
                            if (month.year == nowMonth.year) "${month.month}월"
                            else "${month.year}년 ${month.month}월",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        IconButton(onClick = vm::nextMonth) {
                            Icon(Icons.Default.KeyboardArrowRight, "다음 달")
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, "메뉴")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("내보내기") },
                                onClick = {
                                    menuOpen = false
                                    exportLauncher.launch("가계부_백업_${todayString()}.json")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("가져오기") },
                                onClick = {
                                    menuOpen = false
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true },
                expanded = fabExpanded,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("항목 추가", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            val wide = maxWidth >= WideBreakpoint
            val bottomPad = padding.calculateBottomPadding() + 96.dp

            val summary: @Composable () -> Unit = {
                SummaryCard(
                    record = record,
                    items = active.map { it.item },
                    onEditIncome = { showIncome = true },
                )
            }

            val list: @Composable (Modifier, Boolean) -> Unit = { modifier, withSummary ->
                ItemList(
                    state = listState,
                    modifier = modifier,
                    bottomPadding = bottomPad,
                    header = if (withSummary) summary else null,
                    isEmpty = monthItems.isEmpty(),
                    pending = pending,
                    done = done,
                    skipped = skipped,
                    month = month,
                    dayOf = ::dayOf,
                    dueOf = ::dueOf,
                    labelsOf = { m -> m.item.labelIds.mapNotNull(labelsById::get) },
                    onToggle = { vm.toggleDone(it.base.id) },
                    onOpen = { sheet = it },
                    onRestore = { vm.setSkipped(it.base.id, false) },
                    onAdd = { adding = true },
                )
            }

            if (wide) {
                // 왼쪽: 요약 고정, 오른쪽: 목록
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(
                        Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 8.dp, bottom = bottomPad)
                    ) { summary() }
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                        list(Modifier.widthIn(max = ListMaxWidth).fillMaxHeight(), false)
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    list(
                        Modifier
                            .widthIn(max = ListMaxWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 16.dp),
                        true,
                    )
                }
            }
        }
    }

    if (adding) {
        ItemSheet(
            monthItem = null,
            month = month,
            labels = data.labels,
            onDismiss = { adding = false },
            onAdd = { vm.addItem(it); adding = false },
            onSaveThisMonth = { _, _ -> },
            onSaveDefault = { _, _ -> },
            onReset = {},
            onSkip = {},
            onDelete = {},
            onSaveLabel = vm::saveLabel,
            onDeleteLabel = vm::deleteLabel,
        )
    }

    sheet?.let { m ->
        ItemSheet(
            monthItem = m,
            month = month,
            labels = data.labels,
            onDismiss = { sheet = null },
            onAdd = {},
            onSaveThisMonth = { base, edited -> vm.saveItemThisMonth(base, edited); sheet = null },
            onSaveDefault = { base, edited -> vm.saveItemDefault(base, edited); sheet = null },
            onReset = { vm.resetItemThisMonth(m.base.id); sheet = null },
            onSkip = { vm.setSkipped(m.base.id, true); sheet = null },
            onDelete = { vm.deleteItemFromThisMonth(m.base.id); sheet = null },
            onSaveLabel = vm::saveLabel,
            onDeleteLabel = vm::deleteLabel,
        )
    }

    if (showIncome) {
        MoneyDialog("${month.month}월 수입", record.income, { showIncome = false }) {
            vm.setIncome(it); showIncome = false
        }
    }

    pendingImport?.let { d ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("백업을 불러올까요?") },
            text = {
                Text(
                    "항목 ${d.items.size}개 · 라벨 ${d.labels.size}개 · ${d.months.size}개월 기록\n\n" +
                        "지금 앱에 있는 데이터는 모두 이 백업으로 바뀌어요."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.replaceAll(d)
                    pendingImport = null
                    toast("백업을 불러왔어요")
                }) { Text("불러오기", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("취소") } },
        )
    }
}

// ───────────────────────── 목록 ─────────────────────────

@Composable
private fun ItemList(
    state: LazyListState,
    modifier: Modifier,
    bottomPadding: Dp,
    header: (@Composable () -> Unit)?,
    isEmpty: Boolean,
    pending: List<MonthItem>,
    done: List<MonthItem>,
    skipped: List<MonthItem>,
    month: YearMonth,
    dayOf: (Item) -> Int,
    dueOf: (MonthItem) -> Due,
    labelsOf: (MonthItem) -> List<Label>,
    onToggle: (MonthItem) -> Unit,
    onOpen: (MonthItem) -> Unit,
    onRestore: (MonthItem) -> Unit,
    onAdd: () -> Unit,
) {
    LazyColumn(
        state = state,
        modifier = modifier,
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (header != null) {
            item(key = "summary") {
                Box(Modifier.padding(bottom = 8.dp)) { header() }
            }
        }

        if (isEmpty) {
            item(key = "empty") { EmptyState(onAdd) }
            return@LazyColumn
        }

        if (pending.isNotEmpty()) {
            item(key = "h-pending") {
                SectionHeader("예정", pending.size, pending.sumOf { it.item.amount }, Modifier.animateItem())
            }
            items(pending, key = { it.base.id }) { m ->
                ItemRow(
                    m = m, day = dayOf(m.item), due = dueOf(m), done = false, labels = labelsOf(m),
                    onToggle = { onToggle(m) }, onClick = { onOpen(m) },
                    modifier = Modifier.animateItem(),
                )
            }
        } else {
            item(key = "allDone") {
                Text(
                    "${month.month}월 정산을 모두 끝냈어요",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp).animateItem(),
                )
            }
        }

        if (done.isNotEmpty()) {
            item(key = "h-done") {
                SectionHeader(
                    "완료", done.size, done.sumOf { it.item.amount },
                    Modifier.padding(top = 12.dp).animateItem(),
                )
            }
            items(done, key = { it.base.id }) { m ->
                ItemRow(
                    m = m, day = dayOf(m.item), due = Due.NONE, done = true, labels = labelsOf(m),
                    onToggle = { onToggle(m) }, onClick = { onOpen(m) },
                    modifier = Modifier.animateItem(),
                )
            }
        }

        if (skipped.isNotEmpty()) {
            item(key = "h-skipped") {
                SectionHeader(
                    "이번 달 제외", skipped.size, null,
                    Modifier.padding(top = 12.dp).animateItem(),
                )
            }
            items(skipped, key = { "skip-${it.base.id}" }) { m ->
                SkippedRow(m, onRestore = { onRestore(m) }, Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, sum: Long?, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(6.dp))
        Text(
            "$count",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        if (sum != null) {
            Text(
                won(sum),
                style = MaterialTheme.typography.labelLarge.merge(Money),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        ) {
            Icon(Icons.Default.DateRange, null, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text("매달 정산할 항목을 추가해보세요", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "월세, 통신비, 적금처럼 매달 나가는 돈이요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        FilledTonalButton(onClick = onAdd) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("첫 항목 추가")
        }
    }
}

// ───────────────────────── 요약 카드 ─────────────────────────

@Composable
private fun SummaryCard(
    record: MonthRecord,
    items: List<Item>,
    onEditIncome: () -> Unit,
) {
    val income = record.income
    val total = items.sumOf { it.amount }
    val doneItems = items.filter { it.id in record.done }
    val doneSum = doneItems.sumOf { it.amount }
    val now = income - doneSum
    val balance = income - total
    val progress = if (items.isEmpty()) 0f else doneItems.size / items.size.toFloat()

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (dark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary
    val content = if (dark) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary
    val sub = content.copy(alpha = 0.75f)

    Surface(color = container, contentColor = content, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(22.dp)) {
            Text("지금 남은 돈", style = MaterialTheme.typography.labelLarge, color = sub)
            Spacer(Modifier.height(2.dp))
            BasicText(
                won(now),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 34.sp),
                style = TextStyle(color = content, fontWeight = FontWeight.ExtraBold).merge(Money),
            )

            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = content,
                trackColor = content.copy(alpha = 0.22f),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row {
                Text(
                    "정산 ${doneItems.size} / ${items.size}",
                    style = MaterialTheme.typography.bodySmall, color = sub,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall.merge(Money), color = sub,
                )
            }

            Spacer(Modifier.height(18.dp))
            Surface(
                color = content.copy(alpha = 0.10f),
                contentColor = content,
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Stat(
                        title = "수입",
                        value = if (income == 0L) "입력" else won(income),
                        color = content,
                        editable = true,
                        onClick = onEditIncome,
                        modifier = Modifier.weight(1f),
                    )
                    StatDivider(content)
                    Stat("정산 완료", won(doneSum), content, modifier = Modifier.weight(1f))
                    StatDivider(content)
                    Stat("남은 정산", won(total - doneSum), content, modifier = Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("잔액", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                Text(
                    won(balance),
                    style = MaterialTheme.typography.titleMedium.merge(Money),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun Stat(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.75f))
            if (editable) {
                Spacer(Modifier.width(3.dp))
                Icon(Icons.Default.Edit, "수정", Modifier.size(12.dp), tint = color.copy(alpha = 0.75f))
            }
        }
        Spacer(Modifier.height(2.dp))
        BasicText(
            value,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp),
            style = TextStyle(color = color, fontWeight = FontWeight.Bold).merge(Money),
        )
    }
}

@Composable
private fun StatDivider(color: Color) {
    Box(Modifier.width(1.dp).height(28.dp).background(color.copy(alpha = 0.2f)))
}

// ───────────────────────── 항목 행 ─────────────────────────

@Composable
private fun ThisMonthBadge() {
    Text(
        "이번 달만",
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun DateBlock(day: Int, due: Due, done: Boolean) {
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when {
        done -> cs.surfaceContainerHighest to cs.onSurfaceVariant
        due == Due.TODAY -> cs.primary to cs.onPrimary
        due == Due.OVERDUE -> cs.errorContainer to cs.onErrorContainer
        else -> cs.primaryContainer to cs.onPrimaryContainer
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.size(46.dp).background(bg, RoundedCornerShape(14.dp)),
    ) {
        Text("$day", color = fg, fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
        Text("일", color = fg.copy(alpha = 0.8f), fontSize = 10.sp, lineHeight = 11.sp)
    }
}

@Composable
private fun CheckButton(checked: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (checked) cs.primary else Color.Transparent, label = "fill")
    val ring by animateColorAsState(if (checked) cs.primary else cs.outline, label = "ring")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clickable(onClick = onClick, role = Role.Checkbox),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .background(fill, CircleShape)
                .border(2.dp, ring, CircleShape),
        ) {
            if (checked) Icon(Icons.Default.Check, "완료", Modifier.size(18.dp), tint = cs.onPrimary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemRow(
    m: MonthItem,
    day: Int,
    due: Due,
    done: Boolean,
    labels: List<Label>,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val item = m.item
    val textColor = if (done) cs.onSurfaceVariant else cs.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (done) cs.surfaceContainerLow else cs.surfaceContainerLowest,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        ) {
            DateBlock(day, due, done)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
                val hasMeta = due != Due.NONE || m.overridden || labels.isNotEmpty()
                if (hasMeta) {
                    Spacer(Modifier.height(5.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (due) {
                            Due.OVERDUE -> StatusText("지남", cs.error)
                            Due.TODAY -> StatusText("오늘", cs.primary)
                            Due.NONE -> {}
                        }
                        if (m.overridden) ThisMonthBadge()
                        labels.forEach { LabelBadge(it) }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                won(item.amount),
                style = MaterialTheme.typography.titleMedium.merge(Money),
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
            )
            CheckButton(done, onToggle)
        }
    }
}

@Composable
private fun StatusText(text: String, color: Color) {
    Text(
        text,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(end = 2.dp),
    )
}

@Composable
private fun SkippedRow(m: MonthItem, onRestore: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Text(
                m.item.name,
                Modifier.weight(1f),
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                won(m.item.amount),
                style = MaterialTheme.typography.bodyMedium.merge(Money),
                textDecoration = TextDecoration.LineThrough,
            )
            TextButton(onClick = onRestore) { Text("되돌리기") }
        }
    }
}

// ───────────────────────── 항목 추가/수정 시트 ─────────────────────────

/** monthItem == null 이면 새 항목 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ItemSheet(
    monthItem: MonthItem?,
    month: YearMonth,
    labels: List<Label>,
    onDismiss: () -> Unit,
    onAdd: (Item) -> Unit,
    onSaveThisMonth: (base: Item, edited: Item) -> Unit,
    onSaveDefault: (base: Item, edited: Item) -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onDelete: () -> Unit,
    onSaveLabel: (Label) -> Long,
    onDeleteLabel: (Long) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isNew = monthItem == null
    val initial = monthItem?.item ?: Item(0, "", 0, 25, emptyList())
    var name by remember { mutableStateOf(initial.name) }
    var amount by remember { mutableStateOf(if (initial.amount == 0L) "" else initial.amount.toString()) }
    var day by remember { mutableStateOf(initial.day) }
    var labelIds by remember { mutableStateOf(initial.labelIds.toSet()) }
    var showDayPicker by remember { mutableStateOf(false) }
    var showNewLabel by remember { mutableStateOf(false) }
    var showLabelManager by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    fun edited() = initial.copy(
        name = name.trim(),
        amount = amount.toLongOrNull() ?: 0,
        day = day,
        labelIds = labels.map { it.id }.filter { it in labelIds }, // 라벨 생성 순서 유지
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surfaceContainerLowest,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isNew) "새 항목" else "${month.month}월 항목",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (!isNew) {
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Default.Delete, "빼기 / 삭제", tint = cs.error)
                    }
                }
            }

            if (monthItem != null && monthItem.overridden) {
                val b = monthItem.base
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cs.tertiaryContainer, RoundedCornerShape(14.dp))
                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "이번 달만 바꾼 항목",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onTertiaryContainer,
                        )
                        Text(
                            "기본값 ${won(b.amount)} · 매월 ${b.day}일",
                            style = MaterialTheme.typography.bodySmall.merge(Money),
                            color = cs.onTertiaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    TextButton(onClick = onReset) { Text("기본값으로", color = cs.onTertiaryContainer) }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(30) },
                label = { Text("항목명") },
                placeholder = { Text("예: 월세, 통신비, 적금") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )

            MoneyField(
                value = amount,
                onValueChange = { amount = it },
                label = "금액",
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.titleMedium.merge(Money),
            )

            // 정산일
            Surface(
                onClick = { showDayPicker = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, cs.outline),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Default.DateRange, null, tint = cs.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("정산일", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Text("매월 ${day}일", style = MaterialTheme.typography.titleMedium)
                    }
                    Icon(Icons.Default.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
                }
            }

            // 라벨
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("라벨", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    if (labels.isNotEmpty()) {
                        TextButton(onClick = { showLabelManager = true }) { Text("라벨 관리") }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    labels.forEach { l ->
                        val sel = l.id in labelIds
                        FilterChip(
                            selected = sel,
                            onClick = { labelIds = if (sel) labelIds - l.id else labelIds + l.id },
                            label = { Text(l.name) },
                            leadingIcon = { ColorDot(l.color) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(l.color).copy(alpha = 0.18f)
                            ),
                        )
                    }
                    if (labels.size < LabelPalette.size) {
                        AssistChip(
                            onClick = { showNewLabel = true },
                            label = { Text("새 라벨") },
                            leadingIcon = { Icon(Icons.Default.Add, null, Modifier.size(16.dp)) },
                            shape = RoundedCornerShape(10.dp),
                        )
                    }
                }
            }

            val canSave = name.isNotBlank()
            val btnShape = RoundedCornerShape(14.dp)
            if (isNew) {
                Button(
                    enabled = canSave,
                    onClick = { onAdd(edited()) },
                    shape = btnShape,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) { Text("추가", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = canSave,
                        onClick = { onSaveDefault(monthItem!!.base, edited()) },
                        shape = btnShape,
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) { Text("매달 적용", fontSize = 15.sp) }
                    Button(
                        enabled = canSave,
                        onClick = { onSaveThisMonth(monthItem!!.base, edited()) },
                        shape = btnShape,
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) { Text("이번 달만", fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    if (showDayPicker) {
        DayPickerDialog(day, { showDayPicker = false }) { day = it; showDayPicker = false }
    }
    if (showNewLabel) {
        LabelEditDialog(null, labels, { showNewLabel = false }, {
            val id = onSaveLabel(it)
            labelIds = labelIds + id
            showNewLabel = false
        })
    }
    if (showLabelManager) {
        LabelManagerDialog(
            labels = labels,
            onDismiss = { showLabelManager = false },
            onSave = { onSaveLabel(it) },
            onDelete = { id -> onDeleteLabel(id); labelIds = labelIds - id },
        )
    }
    if (showDelete && monthItem != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(monthItem.item.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceRow(
                        title = "${month.month}월에서만 빼기",
                        desc = "다음 달부터는 다시 나와요",
                        color = cs.onSurface,
                        onClick = onSkip,
                    )
                    ChoiceRow(
                        title = "${month.month}월부터 삭제",
                        desc = "지난 달 기록은 남아요",
                        color = cs.error,
                        onClick = onDelete,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showDelete = false }) { Text("취소") } },
        )
    }
}

@Composable
private fun ChoiceRow(title: String, desc: String, color: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = color)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun todayString(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.KOREA).format(java.util.Date())
