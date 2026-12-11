package com.example.watchtimebooster

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore("watch_time_booster")
private val DATA_KEY = stringPreferencesKey("channel_data")

data class AppData(
    val channel: String = "Channel Saya",
    val hours: String = "0",
    val targetHours: String = "4000",
    val subscribers: String = "0",
    val targetSubs: String = "1000",
    val dailyViews: String = "100",
    val avgMinutes: String = "5",
    val uploadsPerWeek: String = "3",
    val notes: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WatchTimeApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchTimeApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf(AppData()) }
    var loaded by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("Data tersimpan di perangkat ini") }

    LaunchedEffect(Unit) {
        val raw = context.dataStore.data.first()[DATA_KEY]
        if (raw != null) {
            runCatching {
                val j = JSONObject(raw)
                data = AppData(
                    channel = j.optString("channel", "Channel Saya"),
                    hours = j.optString("hours", "0"),
                    targetHours = j.optString("targetHours", "4000"),
                    subscribers = j.optString("subscribers", "0"),
                    targetSubs = j.optString("targetSubs", "1000"),
                    dailyViews = j.optString("dailyViews", "100"),
                    avgMinutes = j.optString("avgMinutes", "5"),
                    uploadsPerWeek = j.optString("uploadsPerWeek", "3"),
                    notes = j.optString("notes", "")
                )
            }
        }
        loaded = true
    }

    fun save() {
        val j = JSONObject().apply {
            put("channel", data.channel); put("hours", data.hours)
            put("targetHours", data.targetHours); put("subscribers", data.subscribers)
            put("targetSubs", data.targetSubs); put("dailyViews", data.dailyViews)
            put("avgMinutes", data.avgMinutes); put("uploadsPerWeek", data.uploadsPerWeek)
            put("notes", data.notes)
        }
        scope.launch {
            context.dataStore.edit { it[DATA_KEY] = j.toString() }
            status = "Tersimpan"
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFFD71920),
        secondary = androidx.compose.ui.graphics.Color(0xFF345995)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("YouTube Watch Time Booster", fontWeight = FontWeight.Bold)
                            Text("Pendamping pertumbuhan channel", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://studio.youtube.com/")))
                        }) { Icon(Icons.Default.OpenInNew, "Buka YouTube Studio") }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("Dashboard") })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.EditNote, null) }, label = { Text("Strategi") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.TipsAndUpdates, null) }, label = { Text("Ide Konten") })
                    NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Pengaturan") })
                }
            }
        ) { padding ->
            if (!loaded) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                when (tab) {
                    0 -> Dashboard(data, status, Modifier.padding(padding), onChange = { data = it }, onSave = ::save)
                    1 -> Strategy(data, Modifier.padding(padding), onChange = { data = it }, onSave = ::save)
                    2 -> Ideas(Modifier.padding(padding))
                    else -> SettingsScreen(data, status, Modifier.padding(padding), onChange = { data = it }, onSave = ::save)
                }
            }
        }
    }
}

@Composable
fun Dashboard(d: AppData, status: String, modifier: Modifier, onChange: (AppData) -> Unit, onSave: () -> Unit) {
    val hours = d.hours.toDoubleOrNull() ?: 0.0
    val target = (d.targetHours.toDoubleOrNull() ?: 4000.0).coerceAtLeast(1.0)
    val subs = d.subscribers.toIntOrNull() ?: 0
    val targetSubs = (d.targetSubs.toIntOrNull() ?: 1000).coerceAtLeast(1)
    val progress = (hours / target).coerceIn(0.0, 1.0)
    val minutes = (d.avgMinutes.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val dailyViews = (d.dailyViews.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val remaining = (target - hours).coerceAtLeast(0.0)
    val extraViews = if (minutes > 0) kotlin.math.ceil(remaining * 60 / minutes).toLong() else 0L
    val dailyHours = dailyViews * minutes / 60
    val eta = if (dailyHours > 0) kotlin.math.ceil(remaining / dailyHours).toInt() else 0

    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(d.channel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Progres jam tayang", fontWeight = FontWeight.SemiBold)
                        Text("${(progress * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(progress = { progress.toFloat() }, modifier = Modifier.fillMaxWidth())
                    Text("${hours.toInt()} dari ${target.toInt()} jam")
                    Text("Sisa ${remaining.toInt()} jam menuju target yang Anda masukkan.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Subscriber", "$subs / $targetSubs", Modifier.weight(1f))
                MetricCard("Estimasi views", extraViews.toString(), Modifier.weight(1f))
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Estimasi waktu", fontWeight = FontWeight.SemiBold)
                    Text(if (eta > 0) "$eta hari" else "Masukkan durasi tonton dan target penonton harian")
                    Text("Perkiraan ini hanya simulasi, bukan angka resmi monetisasi.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { Text("Perbarui data channel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        item { Field("Nama channel", d.channel, numeric = false) { onChange(d.copy(channel = it)) } }
        item { Field("Jam tayang saat ini (jam)", d.hours) { onChange(d.copy(hours = it)) } }
        item { Field("Target jam tayang", d.targetHours) { onChange(d.copy(targetHours = it)) } }
        item { Field("Subscriber saat ini", d.subscribers) { onChange(d.copy(subscribers = it)) } }
        item { Field("Target subscriber", d.targetSubs) { onChange(d.copy(targetSubs = it)) } }
        item { Field("Rata-rata durasi tonton (menit/view)", d.avgMinutes) { onChange(d.copy(avgMinutes = it)) } }
        item { Field("Target views organik per hari", d.dailyViews) { onChange(d.copy(dailyViews = it)) } }
        item { Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Save, null); Spacer(Modifier.width(8.dp)); Text("Simpan data") } }
        item {
            OutlinedButton(onClick = { onChange(d.copy(hours = "0", subscribers = "0")); onSave() }, modifier = Modifier.fillMaxWidth()) {
                Text("Reset angka progres")
            }
        }
    }
}

@Composable
fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) { Column(Modifier.padding(14.dp)) { Text(label, style = MaterialTheme.typography.labelMedium); Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) } }
}

@Composable
fun Field(label: String, value: String, onValue: (String) -> Unit, numeric: Boolean = true) {
    OutlinedTextField(
        value = value, onValueChange = onValue, label = { Text(label) },
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text)
    )
}

@Composable
fun Strategy(d: AppData, modifier: Modifier, onChange: (AppData) -> Unit, onSave: () -> Unit) {
    val count = d.uploadsPerWeek.toIntOrNull() ?: 3
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Strategi pertumbuhan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { Field("Target video panjang per minggu", d.uploadsPerWeek) { onChange(d.copy(uploadsPerWeek = it)) } }
        item { Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Simpan target") } }
        items(listOf(
            "Buat $count video panjang yang menjawab pertanyaan spesifik penonton.",
            "Mulai video dengan inti pembahasan; hindari intro terlalu panjang.",
            "Buat playlist berdasarkan topik agar penonton mudah menemukan video lanjutan.",
            "Gunakan layar akhir dan kartu untuk mengarahkan ke video relevan.",
            "Buat Shorts sebagai cuplikan dan arahkan penonton ke video panjang terkait.",
            "Evaluasi retensi penonton, CTR thumbnail, sumber traffic, dan durasi tonton setiap minggu.",
            "Perbaiki judul dan thumbnail berdasarkan performa, tanpa membuat janji yang menyesatkan."
        )) { tip -> Card { Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) { Icon(Icons.Default.CheckCircleOutline, null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(10.dp)); Text(tip) } } }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text("Hindari membeli jam tayang, bot, loop pemutaran, grup saling menonton, atau traffic tidak valid. Aktivitas semacam ini berisiko tidak dihitung dan dapat membahayakan monetisasi.", Modifier.padding(14.dp))
            }
        }
    }
}

@Composable
fun Ideas(modifier: Modifier) {
    val ideas = listOf(
        "Tutorial langkah demi langkah untuk pemula",
        "Kesalahan yang sering dilakukan dan cara memperbaikinya",
        "Perbandingan dua pilihan yang sering dicari",
        "Studi kasus atau pengalaman nyata",
        "Jawaban atas pertanyaan penonton di kolom komentar",
        "Panduan lengkap dari awal sampai selesai",
        "Update terbaru dalam topik channel"
    )
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Generator ide konten", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { Text("Pilih ide, sesuaikan dengan niche dan pertanyaan audiens Anda.") }
        items(ideas) { idea ->
            Card {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lightbulb, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(idea, modifier = Modifier.weight(1f))
                }
            }
        }
        item { Text("Tips: satu video sebaiknya menjawab satu kebutuhan penonton secara tuntas.", style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
fun SettingsScreen(d: AppData, status: String, modifier: Modifier, onChange: (AppData) -> Unit, onSave: () -> Unit) {
    val context = LocalContext.current
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Pengaturan & koneksi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { Text("Aplikasi versi awal menyimpan input secara lokal. Data jam tayang diisi dari YouTube Studio > Analytics/Earn agar Anda dapat membandingkannya dengan angka resmi.") }
        item { Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://studio.youtube.com/channel/")) ) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.OpenInNew, null); Spacer(Modifier.width(8.dp)); Text("Buka YouTube Studio") } }
        item { OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://support.google.com/youtube/answer/72851"))) }, modifier = Modifier.fillMaxWidth()) { Text("Lihat syarat monetisasi resmi") } }
        item { Text("Status: $status", style = MaterialTheme.typography.bodySmall) }
        item { Text("Privasi", fontWeight = FontWeight.Bold) }
        item { Text("Tidak meminta password YouTube. Jangan pernah memasukkan password Google ke aplikasi pihak ketiga. Integrasi Analytics resmi memerlukan OAuth 2.0 dan konfigurasi Google Cloud oleh pemilik aplikasi.") }
        item { Text("Versi: 1.0.0 • Android 7.0 ke atas", style = MaterialTheme.typography.labelSmall) }
    }
}
