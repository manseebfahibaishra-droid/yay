package com.example.expensetracker.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.expensetracker.data.VaultEntity
import com.example.expensetracker.util.Fmt
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

// ---------------------------------------------------------------- stats

@Composable
fun StatsCard(state: UiState) {
    val p = state.plan
    val over = p.remainingToday < 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat(
            if (over) "Today over by" else "Today left",
            Fmt.money(abs(p.remainingToday)),
            bad = over,
            modifier = Modifier.fillMaxWidth(),
            big = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("Main balance", Fmt.money(p.balance), p.balance < 0, Modifier.weight(1f))
            Stat("Today limit", Fmt.money(p.todayLimit), p.todayLimit < state.limit, Modifier.weight(1f))
        }
        Stat(
            "From tomorrow",
            p.fromTomorrow?.let { Fmt.money(it) + "/day" } ?: "n/a",
            bad = p.fromTomorrow != null && p.fromTomorrow < state.limit,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("Days left", Fmt.days(max(p.daysLeft, 0.0)), false, Modifier.weight(1f))
            Stat("After today", Fmt.days(max(p.daysLeft - 1, 0.0)), false, Modifier.weight(1f))
        }
        Text(
            "Plan: ${Fmt.days(p.totalDays)} days, ${p.elapsedDays} passed. Today limit = " +
                "${Fmt.money(p.startOfDay)} / ${Fmt.days(max(p.daysLeft, 1.0))}. " +
                "Spending moves the limit, not the days.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (p.daysUsedUp) Text("Planned days used up.", color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Stat(label: String, value: String, bad: Boolean, modifier: Modifier, big: Boolean = false) {
    val colors = if (big) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else CardDefaults.cardColors()
    Card(modifier, colors = colors) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                value,
                style = if (big) MaterialTheme.typography.displaySmall else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (bad) MaterialTheme.colorScheme.error else Color.Unspecified
            )
        }
    }
}

// ---------------------------------------------------------------- menu

@Composable
fun <T> ChoiceMenu(label: String, options: List<Pair<T, String>>, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f))
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { onSelect(value); open = false })
            }
        }
    }
}

// ---------------------------------------------------------------- vault

@Composable
fun VaultCard(
    state: UiState,
    onAddItem: (String, Long, Boolean) -> Unit,
    onMove: (Long?, Long) -> Unit,
    onRelease: (Long, Long) -> Unit,
    onMarkSpent: (Long) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var deduct by rememberSaveable { mutableStateOf(false) }
    var move by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf<Long?>(null) }
    var releasing by remember { mutableStateOf<VaultEntity?>(null) }
    var spending by remember { mutableStateOf<VaultEntity?>(null) }

    // Like the web planner: the first item is selected unless "New savings item" is chosen (-1).
    val selected = if (target == -1L) null else state.vault.find { it.id == target } ?: state.vault.firstOrNull()

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                Text("Vault", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(
                    Fmt.money(state.vault.sumOf { it.amountMinor }),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (state.vault.isEmpty()) Text("No special budgets yet.")
            state.vault.forEach { v ->
                Column {
                    Row {
                        Text(v.name, Modifier.weight(1f))
                        Text(Fmt.money(v.amountMinor), fontWeight = FontWeight.Bold)
                    }
                    Row {
                        TextButton(onClick = { releasing = v }) { Text("Release") }
                        TextButton(onClick = { spending = v }) { Text("Mark spent") }
                    }
                }
            }
            HorizontalDivider()

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Item name") },
                singleLine = true
            )
            AmountField(amount, null, { if (Fmt.isValidAmountInput(it)) amount = it }, Modifier.fillMaxWidth())
            Row(
                Modifier.fillMaxWidth().clickable { deduct = !deduct },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = deduct, onCheckedChange = { deduct = it })
                Text("Deduct from main")
            }
            Text(
                "Leave unticked if the money is already separate from main.",
                style = MaterialTheme.typography.bodySmall
            )
            val newAmount = Fmt.parseAmountToMinor(amount)
            Button(
                onClick = {
                    if (newAmount != null) {
                        onAddItem(name.trim(), newAmount, deduct)
                        name = ""; amount = ""; deduct = false
                    }
                },
                enabled = name.isNotBlank() && newAmount != null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Add item") }
            HorizontalDivider()

            ChoiceMenu<Long>(
                label = "Move into: ${selected?.name ?: "New savings item"}",
                options = state.vault.map { it.id to it.name } + (-1L to "New savings item"),
                onSelect = { target = it }
            )
            AmountField(
                move, null, { if (Fmt.isValidAmountInput(it)) move = it },
                Modifier.fillMaxWidth(), label = "Savings to move"
            )
            val moveAmount = Fmt.parseAmountToMinor(move)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (moveAmount != null) { onMove(selected?.id, moveAmount); move = "" } },
                    enabled = moveAmount != null,
                    modifier = Modifier.weight(1f)
                ) { Text("Move") }
                OutlinedButton(
                    onClick = { onMove(selected?.id, state.plan.surplus) },
                    enabled = state.plan.surplus > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("Move all surplus") }
            }
            if (state.plan.surplus > 0) {
                Text(
                    "Surplus above ${Fmt.money(state.limit)}/day pace: ${Fmt.money(state.plan.surplus)}. " +
                        "Moving it keeps days unchanged.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    releasing?.let { item ->
        var text by remember(item.id) { mutableStateOf(Fmt.minorToInput(item.amountMinor)) }
        val value = Fmt.parseAmountToMinor(text)
        val valid = value != null && value <= item.amountMinor
        AlertDialog(
            onDismissRequest = { releasing = null },
            title = { Text("Release from ${item.name}") },
            text = {
                AmountField(
                    text,
                    if (valid) null else "Enter up to ${Fmt.money(item.amountMinor)}",
                    { if (Fmt.isValidAmountInput(it)) text = it },
                    Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { if (value != null) onRelease(item.id, value); releasing = null },
                    enabled = valid
                ) { Text("Release") }
            },
            dismissButton = { TextButton(onClick = { releasing = null }) { Text("Cancel") } }
        )
    }

    spending?.let { item ->
        AlertDialog(
            onDismissRequest = { spending = null },
            title = { Text("Mark \"${item.name}\" as spent?") },
            text = { Text("This clears ${Fmt.money(item.amountMinor)} from the vault. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = { onMarkSpent(item.id); spending = null }) { Text("Mark spent") }
            },
            dismissButton = { TextButton(onClick = { spending = null }) { Text("Cancel") } }
        )
    }
}

// ---------------------------------------------------------------- settings

@Composable
fun SettingsCard(limit: Long, onLimit: (Long) -> Unit, onExport: (Uri) -> Unit, onImport: (Uri) -> Unit) {
    var text by remember { mutableStateOf(Fmt.minorToInput(limit)) }
    LaunchedEffect(limit) { text = Fmt.minorToInput(limit) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) onExport(it)
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        pendingImport = it
    }
    val value = Fmt.parseAmountToMinor(text)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Settings", style = MaterialTheme.typography.titleMedium)
            AmountField(
                text, if (value == null) "Enter a number greater than 0" else null,
                { if (Fmt.isValidAmountInput(it)) text = it },
                Modifier.fillMaxWidth(), label = "Base daily limit"
            )
            Button(
                onClick = { if (value != null) onLimit(value) },
                enabled = value != null && value != limit,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save limit") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { exporter.launch("taka-backup-${LocalDate.now()}.json") },
                    modifier = Modifier.weight(1f)
                ) { Text("Export backup") }
                OutlinedButton(
                    onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    modifier = Modifier.weight(1f)
                ) { Text("Import backup") }
            }
            Text("Saved on this phone only. Export a backup now and then.", style = MaterialTheme.typography.bodySmall)
        }
    }

    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Replace all data?") },
            text = { Text("Importing replaces your current entries, vault and limit with the backup.") },
            confirmButton = {
                TextButton(
                    onClick = { onImport(uri); pendingImport = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Replace data") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel") } }
        )
    }
}
