package id.pembukuan

import android.app.Application
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

val defaultCats = listOf("Penjualan", "Servis", "Sparepart", "Gaji", "Sewa", "Listrik", "Makan", "Lainnya")
val green = Color(0xFF2E7D32)
val red = Color(0xFFC62828)

class VM(app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).dao()
    val items = dao.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun add(t: Trx) = viewModelScope.launch { dao.insert(t) }
    fun remove(t: Trx) = viewModelScope.launch { dao.delete(t) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: VM = viewModel()) {
    val list by vm.items.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Pembukuan Sederhana") }) },
        floatingActionButton = {
            if (tab == 0) FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, "Tambah")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Transaksi") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Laporan") })
            }
            if (tab == 0) ListTab(list) { vm.remove(it) } else ReportTab(list)
        }
    }
    if (showAdd) AddDialog(list.map { it.category }, { showAdd = false }) {
        vm.add(it); showAdd = false
    }
}

@Composable
fun ListTab(list: List<Trx>, onDelete: (Trx) -> Unit) {
    var del by remember { mutableStateOf<Trx?>(null) }
    val saldo = list.sumOf { if (it.isIncome) it.amount else -it.amount }
    Column(Modifier.fillMaxSize()) {
        Card(Modifier.fillMaxWidth().padding(12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Saldo total")
                Text(rp(saldo), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
        }
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Belum ada transaksi.\nKetuk + untuk menambah.") }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(list, key = { it.id }) { t ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(t.category, fontWeight = FontWeight.Medium)
                                Text(
                                    LocalDate.ofEpochDay(t.date).toString() + if (t.note.isNotBlank()) " · " + t.note else "",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                (if (t.isIncome) "+" else "-") + rp(t.amount),
                                color = if (t.isIncome) green else red,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { del = t }) { Icon(Icons.Default.Delete, "Hapus") }
                        }
                    }
                }
            }
        }
    }
    del?.let { t ->
        AlertDialog(
            onDismissRequest = { del = null },
            title = { Text("Hapus transaksi?") },
            text = { Text(t.category + " - " + rp(t.amount)) },
            confirmButton = { TextButton(onClick = { onDelete(t); del = null }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { del = null }) { Text("Batal") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDialog(existing: List<String>, onDismiss: () -> Unit, onSave: (Trx) -> Unit) {
    var income by remember { mutableStateOf(true) }
    var amount by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var pick by remember { mutableStateOf(false) }
    val sugg = (defaultCats + existing).distinct().take(12)
    val valid = (amount.toLongOrNull() ?: 0L) > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transaksi baru") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = income, onClick = { income = true }, label = { Text("Pemasukan") })
                    FilterChip(selected = !income, onClick = { income = false }, label = { Text("Pengeluaran") })
                }
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it.filter(Char::isDigit).take(12) },
                    label = { Text("Jumlah (Rp)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Kategori") }, singleLine = true)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sugg.forEach { s -> AssistChip(onClick = { cat = s }, label = { Text(s) }) }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Catatan (opsional)") })
                OutlinedButton(onClick = { pick = true }) { Text("Tanggal: $date") }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(Trx(
                    date = date.toEpochDay(), isIncome = income, amount = amount.toLong(),
                    category = cat.trim().ifBlank { "Lainnya" }, note = note.trim()
                ))
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )

    if (pick) {
        val st = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pick = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    pick = false
                }) { Text("OK") }
            }
        ) { DatePicker(state = st) }
    }
}

@Composable
fun ReportTab(all: List<Trx>) {
    val ctx = LocalContext.current
    var monthly by remember { mutableStateOf(false) }
    var ref by remember { mutableStateOf(LocalDate.now()) }

    val list = all.filter {
        val d = LocalDate.ofEpochDay(it.date)
        if (monthly) YearMonth.from(d) == YearMonth.from(ref) else d == ref
    }
    val label = if (monthly)
        ref.month.getDisplayName(TextStyle.FULL, Locale("id", "ID")) + " " + ref.year
    else ref.toString()
    val inc = list.filter { it.isIncome }.sumOf { it.amount }
    val exp = list.filter { !it.isIncome }.sumOf { it.amount }
    val byCat = list.groupBy { it.isIncome to it.category }
        .mapValues { e -> e.value.sumOf { it.amount } }
        .toList().sortedByDescending { it.second }

    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let {
            ctx.contentResolver.openOutputStream(it)?.use { o -> o.write(buildCsv(list).toByteArray()) }
            Toast.makeText(ctx, "CSV tersimpan", Toast.LENGTH_SHORT).show()
        }
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let {
            ctx.contentResolver.openOutputStream(it)?.use { o -> buildPdf("Laporan $label", list, o) }
            Toast.makeText(ctx, "PDF tersimpan", Toast.LENGTH_SHORT).show()
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !monthly, onClick = { monthly = false }, label = { Text("Harian") })
            FilterChip(selected = monthly, onClick = { monthly = true }, label = { Text("Bulanan") })
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { ref = if (monthly) ref.minusMonths(1) else ref.minusDays(1) }) { Text("◀") }
            Text(label, fontWeight = FontWeight.Bold)
            TextButton(onClick = { ref = if (monthly) ref.plusMonths(1) else ref.plusDays(1) }) { Text("▶") }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Pemasukan: " + rp(inc), color = green)
                Text("Pengeluaran: " + rp(exp), color = red)
                Text("Saldo: " + rp(inc - exp), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${list.size} transaksi", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (byCat.isNotEmpty()) {
            Text("Per kategori", fontWeight = FontWeight.Bold)
            byCat.forEach { (k, v) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text((if (k.first) "＋ " else "－ ") + k.second)
                    Text(rp(v), color = if (k.first) green else red)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = list.isNotEmpty(), onClick = { csv.launch("laporan-$label.csv") }) { Text("Ekspor CSV") }
            Button(enabled = list.isNotEmpty(), onClick = { pdf.launch("laporan-$label.pdf") }) { Text("Ekspor PDF") }
        }
    }
}
