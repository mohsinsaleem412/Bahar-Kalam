package com.mohsinsalfi.baharkalam

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// App version — Mohsin's rule: every update +0.1 (1.1 -> 1.2 -> ... -> 1.9 -> 2.0).
// This MUST match versionName in app/build.gradle.kts, so the APK version
// and the version shown in Settings/About are always the same.
const val APP_VERSION = "1.6"

// ---------- colours (web v20.7 cream / emerald / gold) ----------
val Cream = Color(0xFFFAF3E3)
val CreamCard = Color(0xFFFFFBF0)
val Emerald = Color(0xFF14452C)
val EmeraldDeep = Color(0xFF0C2E1D)
val EmeraldLight = Color(0xFF1E6B45)
val Gold = Color(0xFFC7A45B)
val GoldLight = Color(0xFFE8C476)
val GoldInk = Color(0xFF7A5E18)
val Ink = Color(0xFF17332A)
val Muted = Color(0xFF5C6B62)
val Line = Color(0xFFDEC98F)

// ---------- fonts (copied from web app, converted woff2 -> ttf) ----------
val Nastaliq = FontFamily(
    Font(R.font.noto_nastaliq_regular, FontWeight.Normal),
    Font(R.font.noto_nastaliq_bold, FontWeight.Bold)
)
val PdmsKalam = FontFamily(Font(R.font.pdms_kalam))
val AslamName = FontFamily(Font(R.font.aslam_name))
val NaskhArabic = FontFamily(
    Font(R.font.noto_naskh_regular, FontWeight.Normal),
    Font(R.font.noto_naskh_bold, FontWeight.Bold)
)
val RobotoF = FontFamily(
    Font(R.font.roboto_regular, FontWeight.Normal),
    Font(R.font.roboto_bold, FontWeight.Bold)
)

// ---------- data ----------
// Kalam lives on GitHub (data/kalam.json in the Bahar-Kalam repo).
// On launch the app fetches it natively (no browser/WebView), caches it on
// the phone, and offline shows the cache. Before the first successful
// fetch (or if anything fails) it shows BUNDLED_KALAM below — the exact
// same 1 naat that is also in data/kalam.json.
const val KALAM_JSON_URL =
    "https://raw.githubusercontent.com/mohsinsaleem412/Bahar-Kalam/main/data/kalam.json"
private const val KALAM_CACHE_FILE = "kalam-cache.json"
data class Kalam(
    val id: String, val category: String, val title: String,
    val poet: String, val arabic: String, val text: String
)

val SECTIONS = listOf(
    "hamd" to "حمد", "naat" to "نعت", "manqabat" to "منقبت",
    "nazm" to "نظم", "kalam" to "کلام", "rubai" to "رباعی"
)
fun catLabel(k: String) = SECTIONS.firstOrNull { it.first == k }?.second
    ?: if (k == "fav") "پسندیدہ" else k

val BUNDLED_KALAM = listOf(
    Kalam(
        id = "naat-1",
        category = "naat",
        title = "دلوں سے غم مٹاتا ہے، محمد نام ایسا ہے",
        poet = "زاہد فخری",
        arabic = "",
        text = """دِلوں سے غم مٹاتا ہے، محمد نام ایسا ہے
نگر اجڑے بساتا ہے، محمد نام ایسا ہے

انہی کے نام سے پائی فقیروں نے بھی شہنائی
انہی کے دین سے پائی گناہگاروں نے شہنائی
جہنم سے بچاتا ہے، محمد نام ایسا ہے

محبت کے کنول کھلتے ہیں ان کو یاد کرنے سے
یہ دل تسکین پاتا ہے، محمد نام ایسا ہے

درودوں کی مہک سے محفلیں آباد ہوتی ہیں
میرے نغمے سجاتا ہے، محمد نام ایسا ہے

میں دکھ غم ساری دنیا کے ہمیشہ بھول جاتا ہوں
مجھے جب یاد آتا ہے، محمد نام ایسا ہے

اللہ سے بھی ملاتا ہے، محمد نام ایسا ہے"""
    )
)

/**
 * Parse kalam JSON. Accepted shapes:
 *   { "kalam": [ {id, category, title, poet, arabic, text}, ... ] }
 *   [ {id, category, title, poet, arabic, text}, ... ]
 * Entries without text are skipped; a missing id/title is filled in,
 * so one small mistake in the file does not break the whole list.
 */
fun parseKalamJson(raw: String): List<Kalam> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return emptyList()
    val array: JSONArray = if (trimmed.startsWith("[")) {
        JSONArray(trimmed)
    } else {
        val obj = JSONObject(trimmed)
        obj.optJSONArray("kalam") ?: obj.optJSONArray("items")
            ?: obj.optJSONArray("data") ?: return emptyList()
    }
    val result = mutableListOf<Kalam>()
    val seenIds = mutableSetOf<String>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        val text = o.optString("text").trim()
        if (text.isEmpty()) continue
        var id = o.optString("id").trim().ifEmpty { "kalam-${i + 1}" }
        var suffix = 2
        while (id in seenIds) { id = "${o.optString("id").trim()}-${suffix++}" }
        seenIds += id
        val category = o.optString("category").trim().lowercase().ifEmpty { "kalam" }
        val title = o.optString("title").trim().ifEmpty {
            text.split("\n").map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""
        }
        result += Kalam(
            id = id,
            category = category,
            title = title,
            poet = o.optString("poet").trim(),
            arabic = o.optString("arabic").trim(),
            text = text
        )
    }
    return result
}

/** Last fetched list from the phone cache, else the bundled naat. */
fun loadCachedKalam(ctx: Context): List<Kalam> {
    return try {
        val file = File(ctx.filesDir, KALAM_CACHE_FILE)
        if (file.exists()) {
            parseKalamJson(file.readText(Charsets.UTF_8))
                .ifEmpty { BUNDLED_KALAM }
        } else BUNDLED_KALAM
    } catch (e: Exception) {
        BUNDLED_KALAM
    }
}

/**
 * Fetch the newest kalam from GitHub and save it to the cache.
 * Returns the fresh list, or null when offline / anything fails —
 * in that case the app keeps showing cache (or bundled) silently.
 * Call from a background dispatcher only.
 */
fun fetchKalamFromGitHub(ctx: Context): List<Kalam>? {
    var conn: HttpURLConnection? = null
    return try {
        // ?t=… skips GitHub's few-minutes CDN cache so new kalam shows fast.
        conn = URL("$KALAM_JSON_URL?t=${System.currentTimeMillis()}")
            .openConnection() as HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("User-Agent", "BaharKalam-Android")
        if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
        val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
        val fresh = parseKalamJson(raw)
        if (fresh.isEmpty()) return null
        // Save atomically: write temp file, then replace the cache.
        val cache = File(ctx.filesDir, KALAM_CACHE_FILE)
        val tmp = File(ctx.filesDir, "$KALAM_CACHE_FILE.tmp")
        tmp.writeText(raw, Charsets.UTF_8)
        if (!tmp.renameTo(cache)) {
            tmp.copyTo(cache, overwrite = true)
            tmp.delete()
        }
        fresh
    } catch (e: Exception) {
        null
    } finally {
        conn?.disconnect()
    }
}

fun norm(s: String): String = s
    .replace(Regex("[ً-ٰٟـ‌]"), "")
    .replace('ي', 'ی').replace('ك', 'ک').replace('ة', 'ہ')
    .replace('ؤ', 'و').replace('ى', 'ی').replace('ھ', 'ہ')
    .replace(Regex("[إأآ]"), "ا")
    .replace(Regex("[،۔؟!؛:«»\"'()\\[\\]]"), " ")
    .replace(Regex("\\s+"), " ").trim().lowercase()

fun verseCount(d: Kalam) = d.text.split("\n").map { it.trim() }.count { it.isNotEmpty() }
fun firstLine(d: Kalam) = d.text.split("\n").map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""

enum class Screen { HOME, SETTINGS, ABOUT, READ }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw edge-to-edge (required on newer Android), then keep all
        // content inside the safe area with window-insets padding in
        // BaharApp, so nothing hides under the status/navigation bars.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Background auto-refresh: 4 times in 24 hours (every 6 hours),
        // only with internet and battery 30% or above — even when the
        // app is closed, so new kalam is already here on opening.
        KalamRefreshWorker.schedule(this)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Emerald, onPrimary = Color.White,
                    secondary = Gold, background = Cream, surface = CreamCard,
                    onBackground = Ink, onSurface = Ink
                )
            ) { BaharApp() }
        }
    }
}

@Composable
fun BaharApp() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("bahar", Context.MODE_PRIVATE) }
    // First launch only: show About once so a new user sees what the
    // app has; afterwards open normally on Home.
    var screen by remember {
        mutableStateOf(
            if (prefs.getBoolean("about_seen", false)) Screen.HOME else Screen.ABOUT
        )
    }
    LaunchedEffect(Unit) {
        if (!prefs.getBoolean("about_seen", false)) {
            prefs.edit().putBoolean("about_seen", true).apply()
        }
    }
    var activeCat by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }
    var current by remember { mutableStateOf<Kalam?>(null) }
    var fontSize by remember {
        mutableIntStateOf(prefs.getInt("font", 25).coerceIn(12, 40))
    }
    var align by remember { mutableStateOf(prefs.getString("align", "center") ?: "center") }
    // Reading-page font only: "pdms" (default, as before) or "nastaliq"
    // (Noto Nastaliq Urdu, the exact font the web PWA reading page uses).
    var readingFont by remember {
        mutableStateOf(prefs.getString("reading_font", "pdms") ?: "pdms")
    }
    var favs by remember {
        mutableStateOf(prefs.getStringSet("favs", emptySet())?.toSet() ?: emptySet())
    }
    var lastId by remember { mutableStateOf(prefs.getString("last", null)) }
    // Show cache (or bundled naat) instantly, then refresh from GitHub.
    var kalamList by remember { mutableStateOf(loadCachedKalam(ctx)) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Re-fetch kalam.json from GitHub right now, without restarting the
    // app: updates the list + phone cache in place. Used on launch and
    // by the Refresh button beside the تازہ کلام heading.
    fun refreshKalam(manual: Boolean) {
        if (refreshing) return
        refreshing = true
        scope.launch {
            val fresh = withContext(Dispatchers.IO) { fetchKalamFromGitHub(ctx) }
            if (fresh != null) {
                kalamList = fresh
                if (manual) Toast.makeText(ctx, "کلام تازہ ہو گیا", Toast.LENGTH_SHORT).show()
            } else if (manual) {
                Toast.makeText(ctx,
                    "انٹرنیٹ نہیں ملا، محفوظ کلام دکھا رہے ہیں",
                    Toast.LENGTH_SHORT).show()
            }
            refreshing = false
        }
    }
    LaunchedEffect(Unit) { refreshKalam(manual = false) }

    fun saveFont(v: Int) { fontSize = v.coerceIn(12, 40); prefs.edit().putInt("font", fontSize).apply() }
    fun saveAlign(v: String) { align = v; prefs.edit().putString("align", v).apply() }
    fun saveReadingFont(v: String) {
        readingFont = v; prefs.edit().putString("reading_font", v).apply()
    }
    fun toggleFav(id: String) {
        favs = if (id in favs) favs - id else favs + id
        prefs.edit().putStringSet("favs", favs).apply()
    }
    fun openKalam(d: Kalam) {
        current = d; lastId = d.id
        prefs.edit().putString("last", d.id).apply()
        screen = Screen.READ
    }

    BackHandler(enabled = screen == Screen.READ) { screen = Screen.HOME }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(Modifier.fillMaxSize(), color = if (screen == Screen.READ) Color.White else Cream) {
            Column(
                Modifier.fillMaxSize()
                    // Safe area: below the status bar (battery/time) and
                    // above the navigation bar (Back/Home) on every
                    // screen — Home, Settings, About and Read alike.
                    .windowInsetsPadding(
                        WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    )
            ) {
                Box(Modifier.weight(1f)) {
                    when (screen) {
                        Screen.HOME -> HomeScreen(
                            kalamList, activeCat, query, favs, lastId,
                            refreshing = refreshing,
                            onRefresh = { refreshKalam(manual = true) },
                            onCat = { activeCat = if (activeCat == it) "all" else it },
                            onQuery = { query = it },
                            onOpen = { openKalam(it) }
                        )
                        Screen.SETTINGS -> SettingsScreen(fontSize, readingFont, onFont = { saveFont(it) }, onReadingFont = { saveReadingFont(it) })
                        Screen.ABOUT -> AboutScreen(kalamList)
                        Screen.READ -> current?.let { d ->
                            ReadScreen(
                                d, fontSize, align, readingFont, d.id in favs,
                                onBack = { screen = Screen.HOME },
                                onFont = { saveFont(it) },
                                onAlign = { saveAlign(it) },
                                onFav = { toggleFav(d.id) }
                            )
                        }
                    }
                }
                if (screen != Screen.READ) {
                    BottomBar(
                        screen = screen,
                        favActive = screen == Screen.HOME && activeCat == "fav",
                        favCount = kalamList.count { it.id in favs },
                        onNav = { nav ->
                            when (nav) {
                                "home" -> { screen = Screen.HOME; activeCat = "all"; query = "" }
                                "fav" -> { screen = Screen.HOME; activeCat = "fav"; query = "" }
                                "settings" -> screen = Screen.SETTINGS
                                "about" -> screen = Screen.ABOUT
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomBar(screen: Screen, favActive: Boolean, favCount: Int, onNav: (String) -> Unit) {
    Surface(color = CreamCard, shadowElevation = 8.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavItem("Home", Icons.Filled.Home, screen == Screen.HOME && !favActive, 0) { onNav("home") }
            NavItem("Favourites", Icons.Filled.Favorite, favActive, favCount) { onNav("fav") }
            NavItem("Settings", Icons.Filled.Settings, screen == Screen.SETTINGS, 0) { onNav("settings") }
            NavItem("About", Icons.Filled.Info, screen == Screen.ABOUT, 0) { onNav("about") }
        }
    }
}

@Composable
fun NavItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
            active: Boolean, badge: Int, onClick: () -> Unit) {
    val tint = if (active) Emerald else Muted
    Column(
        Modifier.clip(RoundedCornerShape(14.dp))
            .background(if (active) GoldLight.copy(alpha = 0.35f) else Color.Transparent)
            .clickable { onClick() }.padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Icon(icon, label, tint = tint, modifier = Modifier.size(24.dp))
            if (badge > 0) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(16.dp)
                        .background(Emerald, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("$badge", color = Color.White, fontSize = 10.sp, fontFamily = RobotoF) }
            }
        }
        Text(label, color = tint, fontSize = 13.sp,
            fontFamily = RobotoF,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun HomeScreen(
    kalamList: List<Kalam>, activeCat: String, query: String, favs: Set<String>, lastId: String?,
    refreshing: Boolean, onRefresh: () -> Unit,
    onCat: (String) -> Unit, onQuery: (String) -> Unit, onOpen: (Kalam) -> Unit
) {
    val ctx = LocalContext.current
    var voiceStatus by remember { mutableStateOf("") }
    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val text = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) { onQuery(text); voiceStatus = "تلاش: $text" }
            else voiceStatus = "آواز نہیں آئی۔ مائیک کے قریب بول کر دوبارہ کوشش کریں۔"
        }
    }
    fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ur-PK")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "کلام کا عنوان، شاعر یا مصرع بولیں")
        }
        try { voiceLauncher.launch(intent) } catch (e: Exception) {
            voiceStatus = "آواز سے تلاش اس فون میں نہیں ہو سکی۔ لکھ کر تلاش کر لیں۔"
        }
    }

    val q = norm(query)
    var items = kalamList.filter { d ->
        when {
            activeCat == "fav" && d.id !in favs -> false
            activeCat != "all" && activeCat != "fav" && d.category != activeCat -> false
            q.isEmpty() -> true
            else -> norm(d.title).contains(q) || norm(d.poet).contains(q) ||
                norm(d.text).contains(q) || norm(d.arabic).contains(q)
        }
    }
    if (activeCat == "all" && q.isEmpty()) items = items.reversed()
    val listTitle = when {
        query.isNotEmpty() -> "تلاش کا نتیجہ"
        activeCat == "all" -> "تازہ کلام"
        activeCat == "fav" -> "پسندیدہ کلام"
        else -> catLabel(activeCat)
    }
    val last = kalamList.firstOrNull { it.id == lastId }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(14.dp))
            // Top white bar, same as web PWA: icon right, app name,
            // light-gold pill کل کلام N (PDMS Kalam) on the left.
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFFFFDF7))
                    .border(1.dp, Color(0xFFE5D9BE), RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(painterResource(R.drawable.ic_app), null,
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)))
                Spacer(Modifier.width(13.dp))
                Text("بہارِ کلام", fontFamily = AslamName, fontSize = 35.sp, color = Emerald)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.clip(RoundedCornerShape(50.dp))
                        .background(Color(0xFFF1E3BC))
                        .border(1.dp, Line, RoundedCornerShape(50.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text("کل کلام ${kalamList.size}", color = Color(0xFF5C4712),
                        fontFamily = PdmsKalam, fontSize = 14.sp)
                }
            }
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = onQuery, singleLine = true,
                placeholder = {
                    Text("عنوان، شاعر یا مصرع تلاش کریں…", fontFamily = Nastaliq, color = Muted)
                },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = Emerald) },
                trailingIcon = {
                    Row {
                        if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) {
                            Icon(Icons.Filled.Close, "تلاش صاف کریں", tint = Muted)
                        }
                        IconButton(onClick = { startVoice() }) {
                            Icon(Icons.Filled.Mic, "آواز سے تلاش کریں", tint = Emerald)
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CreamCard, unfocusedContainerColor = CreamCard,
                    focusedBorderColor = Gold, unfocusedBorderColor = Line,
                    focusedTextColor = Ink, unfocusedTextColor = Ink
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (voiceStatus.isNotEmpty()) {
                Text(voiceStatus, fontFamily = Nastaliq, fontSize = 14.sp, color = GoldInk,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }
        if (last != null && query.isEmpty() && activeCat == "all") {
            item {
                Card(
                    onClick = { onOpen(last) }, shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CreamCard),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp))
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MenuBook, null, tint = Emerald, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("وہیں سے آگے پڑھیں", fontFamily = Nastaliq,
                                fontSize = 13.sp, color = GoldInk)
                            Text(last.title, fontFamily = Nastaliq, fontWeight = FontWeight.Bold,
                                fontSize = 17.sp, color = Ink)
                            Text(catLabel(last.category) +
                                if (last.poet.isNotEmpty()) " · ${last.poet}" else "",
                                fontFamily = Nastaliq, fontSize = 13.sp, color = Muted)
                        }
                        Text("‹", fontSize = 26.sp, color = Gold)
                    }
                }
            }
        }
        item {
            // Six section cards, same small style as web PWA v20.7:
            // centred block max 308dp, 44dp high, PDMS Kalam label with
            // a small count pill on its left.
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SECTIONS.chunked(3).forEach { row ->
                    Row(
                        Modifier.width(308.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { (key, label) ->
                            val count = kalamList.count { it.category == key }
                            val active = activeCat == key
                            Row(
                                Modifier.weight(1f).height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) Color(0xFF175C3A) else Color(0xFFFFFDF7))
                                    .border(1.dp,
                                        if (active) Color(0xFF175C3A) else Color(0xFFE5D9BE),
                                        RoundedCornerShape(12.dp))
                                    .clickable { onCat(key) }
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(label, fontFamily = PdmsKalam, fontSize = 15.5.sp,
                                    color = if (active) Color(0xFFFFF8E7) else Color(0xFF2E2A20))
                                Spacer(Modifier.width(5.dp))
                                Box(
                                    Modifier.clip(RoundedCornerShape(7.dp))
                                        .background(
                                            if (active) Color.White.copy(alpha = 0.18f)
                                            else Color(0xFFF1E3BC))
                                        .border(1.dp,
                                            if (active) Color.Transparent else Line,
                                            RoundedCornerShape(7.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$count", fontFamily = RobotoF, fontSize = 10.5.sp,
                                        color = if (active) Color(0xFFFFF8E7)
                                                else Color(0xFF5C4712))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(listTitle, fontFamily = Nastaliq, fontWeight = FontWeight.Bold,
                    fontSize = 20.sp, color = Emerald)
                Spacer(Modifier.width(10.dp))
                // Refresh: fetch newest kalam from GitHub immediately,
                // no app restart. Spinner while fetching.
                Row(
                    Modifier.clip(RoundedCornerShape(50.dp))
                        .background(if (refreshing) GoldLight.copy(alpha = 0.35f) else CreamCard)
                        .border(1.dp, Line, RoundedCornerShape(50.dp))
                        .clickable(enabled = !refreshing) { onRefresh() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Emerald, strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.Refresh, "کلام تازہ کریں",
                            tint = Emerald, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(if (refreshing) "آ رہا ہے…" else "ریفریش",
                        fontFamily = Nastaliq, fontSize = 14.sp, color = Emerald)
                }
                Spacer(Modifier.weight(1f))
                Text("${items.size}", fontFamily = RobotoF, fontSize = 14.sp, color = GoldInk)
            }
        }
        if (items.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(if (activeCat == "fav" && query.isEmpty()) "♡" else "✦",
                        fontSize = 34.sp, color = Gold)
                    Text(
                        when {
                            query.isNotEmpty() -> "کچھ نہیں ملا"
                            activeCat == "fav" -> "پسندیدہ خالی ہے"
                            else -> "${catLabel(activeCat)} میں ابھی کلام شامل نہیں ہوا"
                        },
                        fontFamily = Nastaliq, fontWeight = FontWeight.Bold,
                        fontSize = 18.sp, color = Ink, textAlign = TextAlign.Center
                    )
                    Text(
                        when {
                            query.isNotEmpty() -> "تلاش کا لفظ بدل کر دیکھیں، یا تلاش صاف کر دیں۔"
                            activeCat == "fav" ->
                                "کسی کلام کو کھول کر پسندیدہ کا بٹن دبائیں، وہ یہاں محفوظ ہو جائے گا۔"
                            else -> "کلام شامل ہوتے ہی اسی حصے میں نظر آئے گا، ان شاء اللہ۔"
                        },
                        fontFamily = Nastaliq, fontSize = 14.sp, color = Muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        items(items, key = { it.id }) { d ->
            Card(
                onClick = { onOpen(d) }, shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CreamCard),
                modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp))
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d.title, fontFamily = Nastaliq, fontWeight = FontWeight.Bold,
                            fontSize = 18.sp, color = Ink)
                        if (firstLine(d).isNotEmpty())
                            Text(firstLine(d), fontFamily = PdmsKalam, fontSize = 15.sp, color = Muted)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.clip(RoundedCornerShape(50.dp))
                                    .background(GoldLight.copy(alpha = 0.4f))
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text(catLabel(d.category), fontFamily = Nastaliq,
                                    fontSize = 12.sp, color = GoldInk)
                            }
                            if (d.poet.isNotEmpty()) {
                                Spacer(Modifier.width(8.dp))
                                Text(d.poet, fontFamily = Nastaliq, fontSize = 13.sp, color = Muted)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${verseCount(d)} مصرعے", fontFamily = Nastaliq,
                                fontSize = 12.sp, color = Muted)
                        }
                    }
                    if (d.id in favs)
                        Icon(Icons.Filled.Favorite, "پسندیدہ", tint = Gold,
                            modifier = Modifier.size(20.dp))
                    Text("‹", fontSize = 26.sp, color = Gold)
                }
            }
        }
        item {
            Text("Designed by Hafiz Mohsin Salfi", fontFamily = RobotoF, fontSize = 12.sp,
                color = Muted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
        }
    }
}

fun kalamPlainText(d: Kalam): String = listOf(
    d.title,
    if (d.poet.isNotEmpty()) "شاعر: ${d.poet}" else "",
    d.arabic, d.text, "— بہارِ کلام"
).filter { it.isNotEmpty() }.joinToString("\n\n")

@Composable
fun ReadScreen(
    d: Kalam, fontSize: Int, align: String, readingFont: String, isFav: Boolean,
    onBack: () -> Unit, onFont: (Int) -> Unit, onAlign: (String) -> Unit, onFav: () -> Unit
) {
    val ctx = LocalContext.current
    var chrome by remember { mutableStateOf(true) }
    val textAlign = when (align) {
        "right" -> TextAlign.Right
        "left" -> TextAlign.Left
        else -> TextAlign.Center
    }
    Column(Modifier.fillMaxSize().background(Color.White)) {
        if (chrome) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(50.dp)).background(Cream)
                        .border(1.dp, Line, RoundedCornerShape(50.dp))
                        .clickable { onBack() }.padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Emerald,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Back", fontFamily = RobotoF, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Emerald)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(catLabel(d.category), fontFamily = Nastaliq, fontSize = 15.sp, color = GoldInk)
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .clickable { chrome = !chrome }
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(d.title, fontFamily = Nastaliq, fontWeight = FontWeight.Bold,
                fontSize = 26.sp, lineHeight = 44.sp, color = Color.Black,
                textAlign = TextAlign.Center)
            if (d.poet.isNotEmpty())
                Text(d.poet, fontFamily = Nastaliq, fontSize = 16.sp, color = Muted,
                    textAlign = TextAlign.Center)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f).height(1.dp).background(GoldLight))
                Text("  ✦  ", color = Gold, fontSize = 16.sp)
                Box(Modifier.weight(1f).height(1.dp).background(GoldLight))
            }
            if (d.arabic.isNotEmpty()) {
                Text(d.arabic, fontFamily = NaskhArabic, fontSize = (fontSize + 2).sp,
                    lineHeight = (fontSize * 2).sp, color = Color.Black, textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
            }
            val stanzas = d.text.split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }
            stanzas.forEachIndexed { i, stanza ->
                if (i > 0) Spacer(Modifier.height(22.dp))
                stanza.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                    // Only the kalam text follows the Settings reading
                    // font; the rest of the app font never changes.
                    Text(line,
                        fontFamily = if (readingFont == "nastaliq") Nastaliq else PdmsKalam,
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 2).sp, color = Color.Black,
                        textAlign = textAlign, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("✦", color = Gold, fontSize = 20.sp)
            if (chrome) {
                Spacer(Modifier.height(14.dp))
                Text("اسکرین چھوئیں تو بٹن چھپ جائیں گے، صرف کلام رہے گا",
                    fontFamily = Nastaliq, fontSize = 12.sp, color = Muted,
                    textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(20.dp))
        }
        if (chrome) {
            Surface(color = CreamCard, shadowElevation = 8.dp) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onFav()
                                Toast.makeText(ctx,
                                    if (isFav) "پسندیدہ سے ہٹا دیا گیا" else "پسندیدہ میں شامل ہو گیا",
                                    Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFav) Gold else Emerald),
                            shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)
                        ) {
                            Icon(if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("پسندیدہ", fontFamily = Nastaliq, fontSize = 15.sp)
                        }
                        Button(
                            onClick = {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE)
                                    as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("kalam", kalamPlainText(d)))
                                Toast.makeText(ctx, "کاپی ہو گیا", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("کاپی", fontFamily = Nastaliq, fontSize = 15.sp)
                        }
                        Button(
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, d.title)
                                    putExtra(Intent.EXTRA_TEXT, kalamPlainText(d))
                                }
                                ctx.startActivity(Intent.createChooser(send, d.title))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("شیئر", fontFamily = Nastaliq, fontSize = 15.sp,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onFont(fontSize - 1) }) {
                                Text("−", fontSize = 24.sp, color = Emerald)
                            }
                            Text("$fontSize", fontFamily = RobotoF, fontSize = 15.sp, color = Ink)
                            IconButton(onClick = { onFont(fontSize + 1) }) {
                                Text("+", fontSize = 22.sp, color = Emerald)
                            }
                        }
                        Row {
                            AlignBtn(Icons.AutoMirrored.Filled.FormatAlignRight, align == "right") { onAlign("right") }
                            AlignBtn(Icons.Filled.FormatAlignCenter, align == "center") { onAlign("center") }
                            AlignBtn(Icons.AutoMirrored.Filled.FormatAlignLeft, align == "left") { onAlign("left") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlignBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (active) Emerald else Color.Transparent)
            .clickable { onClick() }.padding(8.dp)
    ) { Icon(icon, null, tint = if (active) Color.White else Emerald, modifier = Modifier.size(22.dp)) }
}

@Composable
fun SettingsScreen(fontSize: Int, readingFont: String, onFont: (Int) -> Unit, onReadingFont: (String) -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Settings", fontFamily = RobotoF, fontWeight = FontWeight.Bold,
                fontSize = 26.sp, color = Emerald)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CreamCard),
                modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp))
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Font Size", fontFamily = RobotoF, fontWeight = FontWeight.Bold,
                        fontSize = 18.sp, color = Ink)
                    Text("Change the text size on the reading page.",
                        fontFamily = RobotoF, fontSize = 14.sp, color = Muted)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(onClick = { onFont(fontSize - 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            shape = RoundedCornerShape(12.dp)) { Text("−", fontSize = 20.sp) }
                        Text("Font $fontSize", fontFamily = RobotoF, fontSize = 16.sp, color = Ink)
                        Button(onClick = { onFont(fontSize + 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            shape = RoundedCornerShape(12.dp)) { Text("+", fontSize = 20.sp) }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Cream).padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("بہارِ کلام", fontFamily = AslamName,
                                fontSize = (fontSize * 1.15).sp, color = Emerald)
                            Text("حمد · نعت · منقبت · نظم · کلام · رباعی",
                                fontFamily = Nastaliq,
                                fontSize = maxOf(13, (fontSize * 0.62).toInt()).sp, color = Muted)
                        }
                    }
                }
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CreamCard),
                modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp))
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Reading Font", fontFamily = RobotoF, fontWeight = FontWeight.Bold,
                        fontSize = 18.sp, color = Ink)
                    Text("Font of the kalam text on the reading page only. " +
                        "The rest of the app stays the same.",
                        fontFamily = RobotoF, fontSize = 14.sp, color = Muted)
                    // Small name boxes on top; one small preview below
                    // showing بہارِ کلام in the selected font (like Font Size).
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(
                            "pdms" to "PDMS Kalam",
                            "nastaliq" to "Nastaliq"
                        ).forEach { (key, label) ->
                            val active = readingFont == key
                            Box(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (active) Brush.verticalGradient(
                                            listOf(EmeraldLight, Emerald, EmeraldDeep))
                                        else Brush.verticalGradient(
                                            listOf(Color(0xFFFFFDF7), Cream))
                                    )
                                    .border(if (active) 1.5.dp else 1.dp,
                                        if (active) Gold else Line,
                                        RoundedCornerShape(14.dp))
                                    .clickable { onReadingFont(key) }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (active) {
                                        Icon(Icons.Filled.Check, "Selected",
                                            tint = GoldLight, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(label, fontFamily = RobotoF,
                                        fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                        color = if (active) Color.White else Ink)
                                }
                            }
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Cream).padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("بہارِ کلام",
                                fontFamily = if (readingFont == "nastaliq") Nastaliq else PdmsKalam,
                                fontSize = 24.sp, lineHeight = 42.sp, color = Emerald,
                                textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CreamCard),
                modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp))
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("App", fontFamily = RobotoF, fontWeight = FontWeight.Bold,
                        fontSize = 18.sp, color = Ink)
                    Text("Your favourite kalam is saved on this phone.",
                        fontFamily = RobotoF, fontSize = 14.sp, color = Muted)
                    Text("Version $APP_VERSION", fontFamily = RobotoF, fontSize = 14.sp, color = GoldInk)
                }
            }
            Text("Designed by Hafiz Mohsin Salfi", fontFamily = RobotoF, fontSize = 12.sp,
                color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun AboutScreen(kalamList: List<Kalam>) {
    val ctx = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = CreamCard),
            modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(30.dp))
        ) {
            Column {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Brush.radialGradient(
                            listOf(EmeraldLight, Emerald, EmeraldDeep)))
                        .padding(horizontal = 24.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(128.dp).clip(RoundedCornerShape(40.dp))
                            .background(GoldLight.copy(alpha = 0.18f))
                            .border(1.5.dp, GoldLight, RoundedCornerShape(40.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(painterResource(R.drawable.ic_app), "بہارِ کلام آئیکن",
                            Modifier.size(104.dp).clip(RoundedCornerShape(32.dp)))
                    }
                    Text("بہارِ کلام", fontFamily = AslamName, fontSize = 52.sp, color = Color.White)
                    Row(
                        Modifier.fillMaxWidth(0.7f).padding(top = 18.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f).height(1.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, GoldLight))))
                        Box(Modifier.size(7.dp).background(GoldLight, CircleShape))
                        Box(Modifier.weight(1f).height(1.dp)
                            .background(Brush.horizontalGradient(listOf(GoldLight, Color.Transparent))))
                    }
                }
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Cream),
                        modifier = Modifier.fillMaxWidth().border(1.dp, Line, RoundedCornerShape(20.dp))
                    ) {
                        Column(Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ایپ کا تعارف", fontFamily = NaskhArabic, fontWeight = FontWeight.Bold,
                                fontSize = 18.sp, color = Emerald)
                            Text("بہارِ کلام میں حمد، نعت، منقبت، نظم، کلام اور رباعی پڑھ سکتے ہیں۔ تلاش، پسندیدہ اور پڑھنے کے فونٹ و سائز کی سہولت موجود ہے، اور نیا کلام انٹرنیٹ چلنے پر خود ایپ میں آ جاتا ہے۔",
                                fontFamily = NaskhArabic, fontSize = 15.sp, color = Ink, lineHeight = 26.sp)
                            Text("رابطہ", fontFamily = NaskhArabic, fontWeight = FontWeight.Bold,
                                fontSize = 18.sp, color = Emerald)
                            Text("اگر آپ اپنا کلام اس ایپ میں شامل کروانا چاہتے ہیں تو براہِ کرم نیچے دیے گئے نمبر پر رابطہ کریں، آپ کا کلام خوشی سے شامل کیا جائے گا۔",
                                fontFamily = NaskhArabic, fontSize = 15.sp, color = Ink, lineHeight = 26.sp)
                            Text("ایپ میں کوئی مسئلہ ہو، کوئی غلطی نظر آئے یا کوئی تجویز ہو تو براہِ کرم اس نمبر پر بتا دیں:",
                                fontFamily = NaskhArabic, fontSize = 15.sp, color = Ink, lineHeight = 26.sp)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text("+92 325 6773578", fontFamily = RobotoF,
                                    fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Emerald,
                                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(
                                    10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        try {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW,
                                                Uri.parse("https://wa.me/923256773578")))
                                        } catch (e: Exception) {
                                            Toast.makeText(ctx, "واٹس ایپ نہیں کھل سکا",
                                                Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f).height(56.dp)
                                ) {
                                    Text(
                                        "واٹس ایپ",
                                        fontFamily = PdmsKalam,
                                        fontSize = 17.sp,
                                        lineHeight = 20.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Button(
                                    onClick = {
                                        try {
                                            ctx.startActivity(Intent(Intent.ACTION_DIAL,
                                                Uri.parse("tel:+923256773578")))
                                        } catch (e: Exception) { }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Gold, contentColor = EmeraldDeep),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.weight(1f).height(56.dp)
                                ) {
                                    Text(
                                        "کال کریں",
                                        fontFamily = PdmsKalam,
                                        fontSize = 17.sp,
                                        lineHeight = 20.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                    Text("Designed by Hafiz Mohsin Salfi", fontFamily = RobotoF,
                        fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Emerald,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text("mohsinsaleem412@gmail.com", fontFamily = RobotoF, fontSize = 13.sp,
                            color = GoldInk, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().clickable {
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_SENDTO,
                                        Uri.parse("mailto:mohsinsaleem412@gmail.com")))
                                } catch (e: Exception) { }
                            })
                    }
                    Text("Version $APP_VERSION", fontFamily = RobotoF, fontSize = 12.sp, color = Muted,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

