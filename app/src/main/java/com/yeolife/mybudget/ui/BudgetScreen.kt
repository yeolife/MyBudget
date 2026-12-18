package com.yeolife.mybudget.ui

import com.yeolife.mybudget.ui.theme.VioletD
import com.yeolife.mybudget.ui.theme.AmberD
import com.yeolife.mybudget.ui.theme.Orange
import com.yeolife.mybudget.ui.theme.Violet
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.draw.alpha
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yeolife.mybudget.BudgetViewModel
import com.yeolife.mybudget.data.AppData
import com.yeolife.mybudget.data.DEFAULT_REST_NAME
import com.yeolife.mybudget.data.Day
import com.yeolife.mybudget.data.Item
import com.yeolife.mybudget.data.MAX_START_DAY
import com.yeolife.mybudget.data.currentPeriod
import com.yeolife.mybudget.data.dateIn
import com.yeolife.mybudget.data.periodEnd
import com.yeolife.mybudget.data.periodStart
import com.yeolife.mybudget.data.Label
import com.yeolife.mybudget.data.LabelPalette
import com.yeolife.mybudget.data.MonthItem
import com.yeolife.mybudget.data.MonthSummary
import com.yeolife.mybudget.data.YearMonth
import com.yeolife.mybudget.ui.theme.Money
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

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
    val nowMonth = data.currentPeriod()
    val isThisMonth = month == nowMonth

    var sheet by remember { mutableStateOf<MonthItem?>(null) }
    var adding by remember { mutableStateOf(false) }
    var showIncome by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var amountFor by remember { mutableStateOf<MonthItem?>(null) } // 실제 금액 입력
    var showStats by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    var showStartDay by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<AppData?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun toast(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    // 저장한 뒤 잠깐 떠 있는 "되돌리기". 그 뒤에 데이터가 또 바뀌면 바로 닫는다
    var undoTarget by remember { mutableStateOf<AppData?>(null) }
    LaunchedEffect(data) {
        if (undoTarget != null && undoTarget != data) {
            undoTarget = null
            snackbar.currentSnackbarData?.dismiss()
        }
    }
    fun undoable(msg: String, change: () -> Unit) {
        val before = vm.data
        val beforeMonth = vm.month
        change()
        val after = vm.data
        if (after == before) return
        undoTarget = after
        snackbar.currentSnackbarData?.dismiss()
        scope.launch {
            val result = withTimeoutOrNull(UNDO_MILLIS) {
                snackbar.showSnackbar(msg, "되돌리기", duration = SnackbarDuration.Indefinite)
            }
            if (result == SnackbarResult.ActionPerformed) vm.undo(after, before, beforeMonth)
        }
    }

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
    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            vm.setBackupFolder(uri).fold(
                onSuccess = { toast("자동 백업을 켰어요") },
                onFailure = { toast("이 폴더는 쓸 수 없어요. 다른 폴더를 골라주세요") },
            )
        }
    }

    // 위젯에서 "금액 입력" 항목을 눌러 들어온 경우
    LaunchedEffect(vm.pendingCompleteId, monthItems) {
        val id = vm.pendingCompleteId ?: return@LaunchedEffect
        monthItems.firstOrNull { it.base.id == id }?.let { amountFor = it }
        vm.clearPendingComplete()
    }

    fun onToggle(m: MonthItem) {
        val isDone = m.base.id in record.done
        if (!isDone && m.item.asksAmount) amountFor = m else vm.toggleDone(m.base.id)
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

    // 정산 기간 안의 실제 날짜 (예: 12월 정산의 25일 = 11/25)
    fun dayOf(item: Item) = data.dateIn(month, item.day)
    val today = Day.today()
    fun dueOf(m: MonthItem): Due {
        if (m.base.id in record.done) return Due.NONE
        return when {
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
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (month.year == nowMonth.year) "${month.month}월"
                                else "${month.year}년 ${month.month}월",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            val from = data.periodStart(month)
                            val to = data.periodEnd(month)
                            Text(
                                "${from.month}/${from.day} ~ ${to.month}/${to.day}",
                                style = MaterialTheme.typography.bodySmall.merge(Money),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
                                text = { Text("통계") },
                                onClick = { menuOpen = false; showStats = true },
                            )
                            DropdownMenuItem(
                                text = { Text("정산 시작일") },
                                trailingIcon = {
                                    Text(
                                        "${data.startDay}일",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                onClick = { menuOpen = false; showStartDay = true },
                            )
                            DropdownMenuItem(
                                text = { Text("자동 백업") },
                                trailingIcon = {
                                    if (vm.backupState.folderName != null) {
                                        Text("켜짐", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = { menuOpen = false; showBackup = true },
                            )
                            HorizontalDivider()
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
                    s = vm.summary,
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
                    onToggle = ::onToggle,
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
            dateIn = { data.dateIn(month, it) },
            labels = data.labels,
            onDismiss = { adding = false },
            onAdd = { item, oneOff -> undoable("추가했어요") { vm.addItem(item, oneOff) }; adding = false },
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
            dateIn = { data.dateIn(month, it) },
            labels = data.labels,
            onDismiss = { sheet = null },
            onAdd = { _, _ -> },
            onSaveThisMonth = { base, edited -> undoable("${month.month}월만 바꿨어요") { vm.saveItemThisMonth(base, edited) }; sheet = null },
            onSaveDefault = { base, edited -> undoable("매달 적용했어요") { vm.saveItemDefault(base, edited) }; sheet = null },
            onReset = { undoable("기본값으로 바꿨어요") { vm.resetItemThisMonth(m.base.id) }; sheet = null },
            onSkip = { undoable("${month.month}월에서 뺐어요") { vm.setSkipped(m.base.id, true) }; sheet = null },
            onDelete = { undoable("삭제했어요") { vm.deleteItemFromThisMonth(m.base.id) }; sheet = null },
            onSaveLabel = vm::saveLabel,
            onDeleteLabel = vm::deleteLabel,
        )
    }

    if (showIncome) {
        MoneyDialog(
            title = "${month.month}월 수입",
            initial = vm.income,
            onDismiss = { showIncome = false },
            hint = if (vm.incomeInherited) "지난 달 수입을 그대로 쓰고 있어요. 다르면 바꿔주세요." else null,
        ) {
            undoable("수입을 바꿨어요") { vm.setIncome(it) }; showIncome = false
        }
    }

    amountFor?.let { m ->
        if (m.item.parts.isNotEmpty()) BundleDialog(
            item = m.item,
            onDismiss = { amountFor = null },
        ) { total, parts ->
            undoable("완료했어요") { vm.completeWithAmount(m.base, total, parts) }; amountFor = null
        } else MoneyDialog(
            title = "${m.item.name} 실제 금액",
            initial = m.item.amount,
            onDismiss = { amountFor = null },
            hint = "${month.month}월 금액만 바뀌고 완료로 표시돼요",
            confirmText = "완료",
            signed = true,
        ) {
            undoable("완료했어요") { vm.completeWithAmount(m.base, it) }; amountFor = null
        }
    }

    if (showStartDay) {
        DayPickerDialog(
            selected = data.startDay,
            onDismiss = { showStartDay = false },
            title = "정산 시작일 (월급날)",
            lastDay = MAX_START_DAY,
        ) { undoable("정산 시작일을 바꿨어요") { vm.setStartDay(it) }; showStartDay = false }
    }

    if (showStats) {
        StatsScreen(
            month = month,
            totals = vm.monthlyTotals(6),
            labelTotals = vm.labelTotals,
            restHistories = vm.restHistories(6),
            hasMultiLabelItems = monthItems.any { it.item.labelIds.size > 1 },
            onDismiss = { showStats = false },
        )
    }

    if (showBackup) {
        BackupDialog(
            state = vm.backupState,
            onPickFolder = { folderLauncher.launch(null) },
            onBackupNow = { vm.backupNow(); toast("백업했어요") },
            onDisable = { vm.disableBackup(); showBackup = false; toast("자동 백업을 껐어요") },
            onDismiss = { showBackup = false },
        )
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
                    undoable("백업을 불러왔어요") { vm.replaceAll(d) }
                    pendingImport = null
                }) { Text("불러오기", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("취소") } },
        )
    }
}

private const val UNDO_MILLIS = 6_000L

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
    dayOf: (Item) -> Day,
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
                cost(sum),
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
    s: MonthSummary,
    onEditIncome: () -> Unit,
) {
    val income = s.income
    val progress = s.progress

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (dark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary
    val content = if (dark) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary
    val sub = content.copy(alpha = 0.75f)

    Surface(color = container, contentColor = content, shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(22.dp)) {
            Text("지금 남은 돈", style = MaterialTheme.typography.labelLarge, color = sub)
            Spacer(Modifier.height(2.dp))
            BasicText(
                won(s.now),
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
                    "정산 ${s.doneCount} / ${s.count}",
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
                    Stat("정산 완료", cost(s.doneSum), content, modifier = Modifier.weight(1f))
                    StatDivider(content)
                    Stat("남은 정산", cost(s.remaining), content, modifier = Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("정산 후 남는 돈", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                Text(
                    won(s.balance),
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

/** 항목 성격을 알려주는 진한 배지. 사용자 라벨(연한 바탕)과 구분된다. 완료한 항목에서는 흐리게 */
@Composable
private fun SolidBadge(text: String, color: Color, dimmed: Boolean) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
            .alpha(if (dimmed) 0.5f else 1f)
            .background(color, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun DateBlock(day: Day, due: Due, done: Boolean) {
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
        Text("${day.month}월", color = fg.copy(alpha = 0.8f), fontSize = 10.sp, lineHeight = 11.sp)
        Text("${day.day}", color = fg, fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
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
    day: Day,
    due: Due,
    done: Boolean,
    labels: List<Label>,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val item = m.item
    val dark = isSystemInDarkTheme()
    val textColor = if (done) cs.onSurfaceVariant else cs.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (done) cs.surfaceContainerLow else cs.surfaceContainerLowest,
    ) {
        Column {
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
                )
                val hasMeta = due != Due.NONE || item.amount < 0 || m.overridden || item.asksAmount || m.base.isOneOff || labels.isNotEmpty()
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
                        if (item.amount < 0) SolidBadge("입금", cs.primary, done)
                        if (item.asksAmount) {
                            SolidBadge("변동", if (dark) VioletD else Violet, done)
                        }
                        // 한 번만 있는 항목이거나 그 달만 다르게 고친 항목.
                        // 변동 항목은 금액이 매달 다른 게 당연하니, 다른 값을 바꿨을 때만 표시
                        val showThisMonth = if (m.item.asksAmount) m.overriddenBeyondAmount else m.overridden
                        if (m.base.isOneOff || showThisMonth) {
                            SolidBadge("이번 달만", if (dark) AmberD else Orange, done)
                        }
                        labels.forEach { LabelBadge(it) }
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                cost(item.amount),
                style = MaterialTheme.typography.titleMedium.merge(Money),
                fontWeight = FontWeight.Bold,
                color = if (item.amount < 0 && !done) cs.primary else textColor,
                maxLines = 1,
            )
            CheckButton(done, onToggle)
        }
        if (item.parts.isNotEmpty()) PartsFooter(item)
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                cost(m.item.amount),
                style = MaterialTheme.typography.bodyMedium.merge(Money),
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
    dateIn: (Int) -> Day,
    labels: List<Label>,
    onDismiss: () -> Unit,
    onAdd: (item: Item, oneOff: Boolean) -> Unit,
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
    // 하위 항목이 있으면 하위를 뺀 자기 금액(생활비)만 입력받고, 저장할 때 더해서 총액으로 만든다
    var amount by remember { mutableStateOf(abs(initial.rest).let { if (it == 0L) "" else it.toString() }) }
    var incoming by remember { mutableStateOf(initial.amount < 0) } // 페이백 등
    var day by remember { mutableStateOf(initial.day) }
    var labelIds by remember { mutableStateOf(initial.labelIds.toSet()) }
    var askAmount by remember { mutableStateOf(initial.askAmount) }
    var parts by remember { mutableStateOf(initial.parts.toInputs()) }
    var restName by remember { mutableStateOf(initial.restName) }
    val hasParts = !incoming && parts.any { !it.isBlank }
    var oneOff by remember { mutableStateOf(false) } // 새 항목: 이번 달만
    val isOneOff = monthItem?.base?.isOneOff == true
    var showDayPicker by remember { mutableStateOf(false) }
    var showNewLabel by remember { mutableStateOf(false) }
    var showLabelManager by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    fun edited() = initial.copy(
        name = name.trim(),
        amount = (amount.toLongOrNull() ?: 0).let { own ->
            if (incoming) -own else if (hasParts) own + parts.sumOf { it.value } else own
        },
        day = day,
        labelIds = labels.map { it.id }.filter { it in labelIds }, // 라벨 생성 순서 유지
        askAmount = askAmount,
        parts = if (hasParts) parts.filterNot { it.isBlank }.map { it.toPart() } else emptyList(),
        restName = restName.trim().ifEmpty { DEFAULT_REST_NAME },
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
                    when {
                        isNew -> "새 항목"
                        isOneOff -> "${month.month}월 항목 · 1회"
                        else -> "${month.month}월 항목"
                    },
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
                            "기본값 ${cost(b.amount)} · 매월 ${b.day}일",
                            style = MaterialTheme.typography.bodySmall.merge(Money),
                            color = cs.onTertiaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    TextButton(onClick = onReset) { Text("기본값으로", color = cs.onTertiaryContainer) }
                }
            }

            if (isNew) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !oneOff,
                        onClick = { oneOff = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("매달 반복") }
                    SegmentedButton(
                        selected = oneOff,
                        onClick = { oneOff = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("${month.month}월만") }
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

            DirectionToggle(incoming) { incoming = it }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (hasParts) OutlinedTextField(
                    value = restName,
                    onValueChange = { restName = it.take(20) },
                    label = { Text("이름") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f),
                )
                MoneyField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = "금액",
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.titleMedium.merge(Money),
                )
            }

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
                        Text(
                            if (isOneOff || (isNew && oneOff)) dateIn(day).let { "${it.month}월 ${it.day}일" }
                            else "매월 ${day}일",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Icon(Icons.Default.KeyboardArrowRight, null, tint = cs.onSurfaceVariant)
                }
            }

            if (!incoming) {
                PartsEditor(
                    total = if (hasParts) edited().amount else null,
                    parts = parts,
                    onPartsChange = { parts = it },
                )
            }

            // 체크할 때 금액 입력 (하위 항목이 있으면 항상 물어보므로 숨김)
            if (!(isNew && oneOff) && !isOneOff && !hasParts) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { askAmount = !askAmount }
                        .padding(vertical = 2.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("체크할 때 금액 입력", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "전기세처럼 매달 금액이 다를 때",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Switch(checked = askAmount, onCheckedChange = { askAmount = it })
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

            val partsOk = !hasParts || parts.none { it.name.isBlank() && !it.isBlank }
            val canSave = name.isNotBlank() && partsOk
            val btnShape = RoundedCornerShape(14.dp)
            if (isNew) {
                Button(
                    enabled = canSave,
                    onClick = { onAdd(edited(), oneOff) },
                    shape = btnShape,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) { Text("추가", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            } else if (isOneOff) {
                // 한 달짜리라 "매달/이번 달" 구분이 필요 없음
                Button(
                    enabled = canSave,
                    onClick = { onSaveDefault(monthItem!!.base, edited()) },
                    shape = btnShape,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) { Text("저장", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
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
                    if (isOneOff) {
                        ChoiceRow(
                            title = "삭제",
                            desc = "${month.month}월에만 있던 항목이에요",
                            color = cs.error,
                            onClick = onDelete,
                        )
                        return@Column
                    }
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
