@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.expensetracker.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.data.EntryEntity
import com.example.expensetracker.planner.EntryType
import com.example.expensetracker.planner.Planner
import com.example.expensetracker.planner.dayEffect
import com.example.expensetracker.planner.signedMinor
import com.example.expensetracker.data.localDate
import com.example.expensetracker.util.Fmt
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.math.abs

@Composable
fun ExpenseApp(vm: ExpenseViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    var editing by remember { mutableStateOf<EntryEntity?>(null) }
    var monthToDelete by remember { mutableStateOf<MonthGroup?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var dayToMove by remember { mutableStateOf<LocalDate?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is UiEvent.Deleted -> {
                    val result = snackbar.showSnackbar(
                        message = "Entry deleted",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) vm.undoDelete(event.entry)
                }
                is UiEvent.Message -> snackbar.showSnackbar(event.text)
            }
        }
    }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Taka Planner") }) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { inner ->
        Box(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "stats") { StatsCard(state) }
                item(key = "input") {
                    InputCard(
                        state = state,
                        onChoice = vm::onChoice,
                        onAmount = vm::onAmountChange,
                        onNote = vm::onNoteChange,
                        onDate = vm::onDateSelected,
                        onAdd = vm::addEntry
                    )
                }
                item(key = "day") {
                    DayCard(
                        state = state,
                        onToday = vm::goToToday,
                        onEdit = { editing = it },
                        onDelete = vm::deleteEntry
                    )
                }
                item(key = "vault") {
                    VaultCard(
                        state = state,
                        onAddItem = vm::addVaultItem,
                        onMove = vm::moveToVault,
                        onRelease = vm::release,
                        onMarkSpent = vm::markSpent
                    )
                }
                item(key = "monthsHeader") {
                    Column {
                        Text("Daily list", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "All-time spent: ${Fmt.money(state.totalSpent)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state.months.isEmpty()) {
                    item(key = "monthsEmpty") {
                        Text(
                            "Nothing yet. Add the money your parents sent first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(state.months, key = { it.month.toString() }) { month ->
                    MonthCard(
                        month = month,
                        limit = state.limit,
                        today = state.today,
                        expandedMonth = month.month in state.expandedMonths,
                        expandedDays = state.expandedDays,
                        exporting = state.busy,
                        onToggleMonth = { vm.toggleMonth(month.month) },
                        onToggleDay = vm::toggleDay,
                        onMoveDay = { dayToMove = it },
                        onEdit = { editing = it },
                        onDelete = vm::deleteEntry,
                        onExport = { vm.exportMonth(month.month) },
                        onDeleteMonth = { monthToDelete = month }
                    )
                }
                item(key = "data") {
                    DataCard(
                        state = state,
                        onExportAll = vm::exportAll,
                        onDeleteAll = { confirmDeleteAll = true }
                    )
                }
                item(key = "settings") {
                    SettingsCard(
                        limit = state.limit,
                        onLimit = vm::setLimit,
                        onExport = vm::exportBackup,
                        onImport = vm::importBackup
                    )
                }
            }
        }
    }

    editing?.let { expense ->
        EditDialog(
            expense = expense,
            onDismiss = { editing = null },
            onSave = { vm.updateEntry(it); editing = null }
        )
    }

    dayToMove?.let { from ->
        DatePickerHost(
            initial = state.today,
            onPick = { vm.moveDay(from, it) },
            onDismiss = { dayToMove = null },
            confirmLabel = "Move day"
        )
    }

    monthToDelete?.let { month ->
        AlertDialog(
            onDismissRequest = { monthToDelete = null },
            title = { Text("Delete ${month.month.format(Fmt.monthYear)}?") },
            text = {
                val remaining = state.entries.filter { YearMonth.from(it.localDate()) != month.month }
                val after = Planner.calculate(remaining, state.limit, state.today.toEpochDay()).balance
                Text(
                    "This permanently deletes ${month.items.size} entries. Main balance changes from " +
                        "${Fmt.money(state.plan.balance)} to ${Fmt.money(after)}. The vault stays as it is. " +
                        "Export a backup first if you want a copy."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.deleteMonth(month.month); monthToDelete = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { monthToDelete = null }) { Text("Cancel") } }
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("Delete everything?") },
            text = {
                Text(
                    "This permanently deletes all ${state.entries.size} entries and ${state.vault.size} vault " +
                        "item(s), and resets the base limit. Export a backup first if you want a copy."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.reset(); confirmDeleteAll = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete everything") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteAll = false }) { Text("Cancel") } }
        )
    }

    state.savedPdf?.let { uri ->
        AlertDialog(
            onDismissRequest = vm::dismissSavedPdf,
            title = { Text("PDF saved") },
            text = { Text("The report was saved to your Downloads folder.") },
            confirmButton = {
                TextButton(onClick = { openPdf(context, uri); vm.dismissSavedPdf() }) { Text("Open") }
            },
            dismissButton = {
                TextButton(onClick = { sharePdf(context, uri); vm.dismissSavedPdf() }) { Text("Share") }
            }
        )
    }
}

// ---------------------------------------------------------------- input

@Composable
private fun InputCard(
    state: UiState,
    onChoice: (EntryChoice) -> Unit,
    onAmount: (String) -> Unit,
    onNote: (String) -> Unit,
    onDate: (LocalDate) -> Unit,
    onAdd: () -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add entry", style = MaterialTheme.typography.titleMedium)
            ChoiceMenu(
                label = "Type: ${state.choice.label}",
                options = EntryChoice.entries.map { it to it.label },
                onSelect = onChoice
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AmountField(state.amountText, state.amountError, onAmount, Modifier.fillMaxWidth())
                    DateField(state.selectedDate, { showPicker = true }, Modifier.fillMaxWidth())
                }
                Column(Modifier.width(112.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Spin to pick",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.size(4.dp))
                    AmountWheel(onPick = { onAmount(it.toString()) })
                }
            }

            OutlinedTextField(
                value = state.note,
                onValueChange = onNote,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd() })
            )

            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Add Entry")
            }
        }
    }

    if (showPicker) {
        DatePickerHost(
            initial = state.selectedDate,
            onPick = onDate,
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
fun AmountField(
    value: String,
    error: String?,
    onChange: (String) -> Unit,
    modifier: Modifier,
    label: String = "Amount"
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = { Text(label) },
        prefix = { Text(Fmt.CURRENCY) },
        singleLine = true,
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
    )
}

@Composable
private fun DateField(date: LocalDate, onClick: () -> Unit, modifier: Modifier) {
    // Read-only field with a transparent click overlay (text fields swallow plain clicks).
    Box(modifier) {
        OutlinedTextField(
            value = date.format(Fmt.dateField),
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Date") },
            singleLine = true,
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = "Pick date") }
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable(role = Role.Button, onClickLabel = "Pick date", onClick = onClick)
        )
    }
}

@Composable
private fun DatePickerHost(
    initial: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Set date"
) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial.toUtcMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { onPick(it.toUtcDate()) }
                onDismiss()
            }) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        DatePicker(state = pickerState)
    }
}

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toUtcDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

// ---------------------------------------------------------------- edit

@Composable
private fun EditDialog(
    expense: EntryEntity,
    onDismiss: () -> Unit,
    onSave: (EntryEntity) -> Unit
) {
    var amount by remember(expense.id) { mutableStateOf(Fmt.minorToInput(abs(expense.amountMinor))) }
    var note by remember(expense.id) { mutableStateOf(expense.note) }
    var date by remember(expense.id) { mutableStateOf(expense.localDate()) }
    var error by remember(expense.id) { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit: ${expense.type.label}") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (expense.type.movesVault) {
                    Text(
                        "Amount ${Fmt.money(expense.amountMinor)} is tied to the vault. " +
                            "To change it, delete this entry and make the move again."
                    )
                } else {
                    AmountField(
                        value = amount,
                        error = error,
                        onChange = {
                            if (Fmt.isValidAmountInput(it)) {
                                amount = it
                                error = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(100) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Note") },
                    singleLine = true
                )
                DateField(date, { showPicker = true }, Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minor = if (expense.type.movesVault) abs(expense.amountMinor)
                    else Fmt.parseAmountToMinor(amount)
                if (amount.isBlank()) {
                    error = "Enter an amount"
                } else if (minor == null) {
                    error = "Enter a number greater than 0"
                } else {
                    onSave(
                        expense.copy(
                            amountMinor = if (expense.amountMinor < 0) -minor else minor,
                            note = note.trim(),
                            dateEpochDay = date.toEpochDay()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (showPicker) {
        DatePickerHost(initial = date, onPick = { date = it }, onDismiss = { showPicker = false })
    }
}

// ---------------------------------------------------------------- day

@Composable
private fun DayCard(
    state: UiState,
    onToday: () -> Unit,
    onEdit: (EntryEntity) -> Unit,
    onDelete: (EntryEntity) -> Unit
) {
    val isToday = state.selectedDate == state.today
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isToday) "Today's Entries" else "Entries",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        state.selectedDate.format(Fmt.dateField),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (!isToday) TextButton(onClick = onToday) { Text("Back to today") }
            }
            Spacer(Modifier.size(8.dp))
            Text(
                "Spent this day",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                Fmt.money(state.daySpent),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            if (state.dayEntries.isEmpty()) {
                Text(
                    "No entries for this day yet. Add one above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            } else {
                state.dayEntries.forEach { e ->
                    EntryRow(
                        expense = e,
                        limit = state.limit,
                        onEdit = { onEdit(e) },
                        onDelete = { onDelete(e) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    expense: EntryEntity,
    limit: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val effect = expense.dayEffect(limit)
    val details = listOfNotNull(
        expense.type.label,
        if (effect != 0.0) (if (effect > 0) "+" else "") + Fmt.days(effect) + "d" else null
    ).joinToString(" \u2022 ")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                expense.note.ifBlank { expense.type.label },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(details, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            Fmt.signed(expense.signedMinor),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (expense.signedMinor < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Edit, contentDescription = "Edit entry")
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Delete entry")
        }
    }
}

// ---------------------------------------------------------------- drill-down

@Composable
private fun MonthCard(
    month: MonthGroup,
    limit: Long,
    today: LocalDate,
    expandedMonth: Boolean,
    expandedDays: Set<LocalDate>,
    exporting: Boolean,
    onToggleMonth: () -> Unit,
    onToggleDay: (LocalDate) -> Unit,
    onMoveDay: (LocalDate) -> Unit,
    onEdit: (EntryEntity) -> Unit,
    onDelete: (EntryEntity) -> Unit,
    onExport: () -> Unit,
    onDeleteMonth: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column {
            DrillHeader(
                title = month.month.format(Fmt.monthYear),
                subtitle = "${month.days.size} day(s) \u2022 total spent",
                total = month.spent,
                expanded = expandedMonth,
                titleStyle = MaterialTheme.typography.titleMedium,
                onClick = onToggleMonth
            )
            AnimatedVisibility(
                visible = expandedMonth,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(Modifier.padding(start = 12.dp, end = 4.dp, bottom = 8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onExport, enabled = !exporting) { Text("Export PDF") }
                        OutlinedButton(
                            onClick = onDeleteMonth,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Delete month") }
                    }
                    month.days.forEach { day ->
                        val dayExpanded = day.date in expandedDays
                        HorizontalDivider(Modifier.padding(top = 8.dp))
                        DrillHeader(
                            title = day.date.format(Fmt.dayRow) + if (day.date == today) " (today)" else "",
                            subtitle = "${day.items.size} item(s) \u2022 spent",
                            total = day.spent,
                            expanded = dayExpanded,
                            titleStyle = MaterialTheme.typography.titleSmall,
                            onClick = { onToggleDay(day.date) }
                        )
                        AnimatedVisibility(
                            visible = dayExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(Modifier.padding(start = 12.dp, bottom = 4.dp)) {
                                TextButton(onClick = { onMoveDay(day.date) }) { Text("Change date") }
                                day.items.forEach { e ->
                                    EntryRow(
                                        expense = e,
                                        limit = limit,
                                        onEdit = { onEdit(e) },
                                        onDelete = { onDelete(e) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrillHeader(
    title: String,
    subtitle: String,
    total: Long,
    expanded: Boolean,
    titleStyle: TextStyle,
    onClick: () -> Unit
) {
    val angle by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = titleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            Fmt.money(total),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp)
        )
        Icon(
            Icons.Default.ArrowDropDown,
            contentDescription = if (expanded) "Collapse" else "Expand",
            modifier = Modifier.rotate(angle)
        )
    }
}

// ---------------------------------------------------------------- data

@Composable
private fun DataCard(state: UiState, onExportAll: () -> Unit, onDeleteAll: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Reports & Data", style = MaterialTheme.typography.titleMedium)
            Text(
                "All ${state.entries.size} entries are kept on this device until you delete them. " +
                    "Open a month above to export it as a PDF or delete just that month.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onExportAll,
                enabled = (state.entries.isNotEmpty() || state.vault.isNotEmpty()) && !state.busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.busy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                }
                Text("Download All (PDF)", textAlign = TextAlign.Center)
            }
            OutlinedButton(
                onClick = onDeleteAll,
                enabled = state.entries.isNotEmpty() || state.vault.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Delete Everything", textAlign = TextAlign.Center)
            }
        }
    }
}

// ---------------------------------------------------------------- intents

private fun openPdf(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/pdf")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No PDF viewer installed. Find the file in Downloads.", Toast.LENGTH_LONG).show()
    }
}

private fun sharePdf(context: Context, uri: Uri) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/pdf")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Share expense report"))
}
