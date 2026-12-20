@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package pink.yussp.dates

import androidx.compose.material3.FilterChipDefaults

import androidx.compose.material.icons.filled.Search

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.ui.hapticfeedback.HapticFeedbackType

import androidx.compose.ui.platform.LocalHapticFeedback

import androidx.compose.material3.dynamicDarkColorScheme

import androidx.compose.material3.dynamicLightColorScheme

import android.content.res.Configuration

import android.os.Build

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as UiColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

val LOCK_AUTHENTICATORS: Int =
    BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
val LANG_TAGS = listOf("en", "fr", "es", "de", "pt")
val LANG_NAMES = listOf("English", "Français", "Español", "Deutsch", "Português")
const val WEBSITE_URL = "https://dates.yussp.pink"

object PendingOpen {
    var entryId by mutableStateOf<String?>(null)
}

object LockState {
    var started = false
    var locked by mutableStateOf(false)
    var ignoreNextStop = false
}

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!LockState.started) {
            LockState.started = true
            if (Store.prefs(this).getBoolean("lock_enabled", false)) LockState.locked = true
        }
        PendingOpen.entryId = intent?.getStringExtra(Reminders.EXTRA_ENTRY_ID)
        setContent { DatesRoot(this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(Reminders.EXTRA_ENTRY_ID)?.let { PendingOpen.entryId = it }
    }

    override fun onStop() {
        super.onStop()
        if (LockState.ignoreNextStop) {
            LockState.ignoreNextStop = false
        } else if (Store.prefs(this).getBoolean("lock_enabled", false)) {
            LockState.locked = true
        }
    }
}

data class Palette(
    val bg: UiColor,
    val card: UiColor,
    val ink: UiColor,
    val muted: UiColor,
    val accent: UiColor,
    val highlight: UiColor,
    val line: UiColor,
    val today: UiColor,
    val onAccent: UiColor = UiColor.White
)

private fun c(v: Long): UiColor = UiColor(0xFF000000L or v)

val THEME_KEYS = listOf("cream", "wine", "midnight", "forest", "lavender", "noir")

fun themeKeys(): List<String> = if (Build.VERSION.SDK_INT >= 31) THEME_KEYS + "wallpaper" else THEME_KEYS

fun themeNameRes(key: String): Int = when (key) {
    "wine" -> R.string.theme_wine
    "midnight" -> R.string.theme_midnight
    "forest" -> R.string.theme_forest
    "lavender" -> R.string.theme_lavender
    "noir" -> R.string.theme_noir
    "wallpaper" -> R.string.theme_wallpaper
    else -> R.string.theme_cream
}

fun paletteFor(key: String, ctx: Context): Palette {
    if (key == "wallpaper" && Build.VERSION.SDK_INT >= 31) {
        val night = (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val s = if (night) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        return Palette(
            bg = s.background,
            card = s.surfaceContainerHigh,
            ink = s.onSurface,
            muted = s.onSurfaceVariant,
            accent = s.primary,
            highlight = s.primary,
            line = s.outlineVariant,
            today = s.secondaryContainer,
            onAccent = s.onPrimary
        )
    }
    return fixedPalette(key)
}

// Every fixed theme keeps body text at 4.5:1 or better, and the onAccent colour on
// the accent at 4.5:1 or better, so labels on coloured surfaces stay readable.
private fun fixedPalette(key: String): Palette = when (key) {
    "wine" -> Palette(c(0x1B1316), c(0x261B1F), c(0xF5EEF0), c(0xAE9AA0), c(0xA3294A), c(0xF2AFBC), c(0x3B2A31), c(0x3B2129), UiColor.White)
    "midnight" -> Palette(c(0x0E1424), c(0x172036), c(0xE9EEFB), c(0x9AA6C4), c(0x3557C9), c(0xA9C1FF), c(0x2A3652), c(0x1F2C4B), UiColor.White)
    "forest" -> Palette(c(0xEEF3EC), c(0xF8FBF6), c(0x1F2D22), c(0x5E6E61), c(0x2F6B48), c(0x2F6B48), c(0xD3DFD0), c(0xDCEADA), UiColor.White)
    "lavender" -> Palette(c(0xF3EFF8), c(0xFCFAFF), c(0x2A2338), c(0x6B6080), c(0x6A44B0), c(0x6A44B0), c(0xDDD3EC), c(0xE7DDF6), UiColor.White)
    "noir" -> Palette(c(0x101010), c(0x1C1C1C), c(0xF2F2F2), c(0xA0A0A0), c(0x3D3D3D), c(0xD9D9D9), c(0x2E2E2E), c(0x2A2A2A), c(0xF2F2F2))
    else -> Palette(c(0xF6F1EA), c(0xFFFBF6), c(0x2B2320), c(0x6E625B), c(0xB4553F), c(0x9A4632), c(0xE6DCD0), c(0xF2E2D4), UiColor.White)
}

fun schemeFor(p: Palette): ColorScheme {
    val brightness = 0.2126f * p.bg.red + 0.7152f * p.bg.green + 0.0722f * p.bg.blue
    val base = if (brightness < 0.5f) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.accent,
        onPrimary = UiColor.White,
        background = p.bg,
        onBackground = p.ink,
        surface = p.card,
        onSurface = p.ink,
        surfaceVariant = p.card,
        onSurfaceVariant = p.muted,
        outline = p.line,
        secondaryContainer = p.today
    )
}

fun countdown(days: Long, ctx: Context): String = when (days) {
    0L -> ctx.getString(R.string.countdown_today)
    1L -> ctx.getString(R.string.countdown_tomorrow)
    else -> ctx.getString(R.string.countdown_in, days)
}

fun remindLabel(days: Int, ctx: Context): String =
    if (days == 0) ctx.getString(R.string.on_day)
    else ctx.resources.getQuantityString(R.plurals.remind_days, days, days)

fun typeLabel(e: Entry, ctx: Context): String =
    ctx.getString(if (e.type == "anniversary") R.string.type_anniversary else R.string.type_birthday)

fun ageText(e: Entry, today: LocalDate, ctx: Context): String {
    val years = e.yearsAt(today)
    return if (e.type == "anniversary") {
        ctx.resources.getQuantityString(R.plurals.age_years, years, years)
    } else {
        ctx.getString(R.string.age_turns, years)
    }
}

fun metaLine(e: Entry, today: LocalDate, ctx: Context): String =
    listOfNotNull(e.rel.takeIf { it.isNotBlank() }, typeLabel(e, ctx), ageText(e, today, ctx)).joinToString(" · ")

fun prettyDate(iso: String): String =
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))

fun matchesDay(e: Entry, day: LocalDate): Boolean {
    val base = runCatching { LocalDate.parse(e.date) }.getOrNull() ?: return false
    return base.monthValue == day.monthValue && base.dayOfMonth == day.dayOfMonth
}

private val BIRTHDAY_MILESTONES = setOf(1, 18, 21, 25, 30, 40, 50, 60, 70, 75, 80, 90, 100)
private val ANNIVERSARY_MILESTONES = setOf(1, 5, 10, 15, 20, 25, 30, 40, 50, 60, 75)

// True when this occurrence is a round number: a landmark birthday or anniversary.
fun isMilestone(e: Entry, today: LocalDate): Boolean {
    val years = e.yearsAt(today)
    return if (e.type == "anniversary") years in ANNIVERSARY_MILESTONES else years in BIRTHDAY_MILESTONES
}

@Composable
fun chipColors(p: Palette) = FilterChipDefaults.filterChipColors(
    containerColor = UiColor.Transparent,
    labelColor = p.ink,
    selectedContainerColor = p.accent,
    selectedLabelColor = p.onAccent
)

fun canUseLock(ctx: Context): Boolean =
    BiometricManager.from(ctx).canAuthenticate(LOCK_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

fun promptUnlock(activity: AppCompatActivity) {
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                LockState.locked = false
            }
        }
    )
    prompt.authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.lock_prompt_title))
            .setSubtitle(activity.getString(R.string.lock_prompt_sub))
            .setAllowedAuthenticators(LOCK_AUTHENTICATORS)
            .build()
    )
}

enum class SettingsPage { Main, People }

@Composable
fun DatesRoot(activity: AppCompatActivity) {
    val ctx = LocalContext.current
    val prefs = remember { Store.prefs(ctx) }
    val scope = rememberCoroutineScope()
    var themeKey by remember { mutableStateOf(prefs.getString("theme", "cream") ?: "cream") }
    var defaultRemind by remember { mutableStateOf(prefs.getInt("default_remind", 3)) }
    var defaultView by remember { mutableStateOf(prefs.getInt("default_view", 0)) }
    var lockOn by remember { mutableStateOf(prefs.getBoolean("lock_enabled", false)) }
    var entries by remember { mutableStateOf<List<Entry>>(Store.load(ctx)) }
    val pagerState = rememberPagerState(initialPage = defaultView, pageCount = { 3 })
    var settingsOpen by remember { mutableStateOf(false) }
    var settingsPage by remember { mutableStateOf(SettingsPage.Main) }
    var sheetOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var whatsNewOpen by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var privacyOpen by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<List<Entry>?>(null) }
    var pendingDeletePerson by remember { mutableStateOf<String?>(null) }
    var profileOpen by remember { mutableStateOf(false) }
    var pendingDeleteDate by remember { mutableStateOf<Entry?>(null) }
    val snackbarHost = remember { SnackbarHostState() }
    var onboardingOpen by remember { mutableStateOf(!prefs.getBoolean("onboarded", false) && entries.isEmpty()) }
    val whatsNew = remember {
        // whats-new.txt holds one "## <version>" section per release; only the newest is shown.
        val text = runCatching { ctx.assets.open("whats-new.txt").bufferedReader().use { it.readText() } }.getOrDefault("")
        text.substringAfter("## ", "").substringAfter('\n', "").substringBefore("\n## ").trim()
    }
    val p = remember(themeKey) { paletteFor(themeKey, ctx) }
    val today = remember { LocalDate.now() }
    val currentLang = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
        .ifEmpty { Locale.getDefault().language }
        .let { if (it in LANG_TAGS) it else "en" }

    fun persist(list: List<Entry>) {
        entries = list
        Store.save(ctx, list)
        DatesWidget.updateAll(ctx)
    }

    fun removeWithUndo(toRemove: List<Entry>, message: String) {
        if (toRemove.isEmpty()) return
        val removed = toRemove.map { entries.indexOf(it) to it }.filter { it.first >= 0 }.sortedBy { it.first }
        persist(entries.filter { e -> toRemove.none { it.id == e.id } })
        scope.launch {
            val result = snackbarHost.showSnackbar(
                message = message,
                actionLabel = ctx.getString(R.string.undo),
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                var restored = entries
                removed.forEach { (index, e) ->
                    restored = restored.toMutableList().apply { add(index.coerceAtMost(size), e) }
                }
                persist(restored)
            }
        }
    }

    fun say(text: String) {
        Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show()
    }

    fun closeWhatsNew() {
        whatsNewOpen = false
        prefs.edit().putInt("last_seen", BuildConfig.VERSION_CODE).apply()
    }

    fun openNew() {
        editing = null
        sheetOpen = true
    }

    fun openEdit(e: Entry) {
        editing = e
        sheetOpen = true
    }

    fun setLock(on: Boolean) {
        if (on && !canUseLock(ctx)) {
            say(ctx.getString(R.string.lock_need_device))
            return
        }
        lockOn = on
        prefs.edit().putBoolean("lock_enabled", on).apply()
    }

    fun setLanguage(tag: String) {
        if (tag == currentLang) return
        LockState.ignoreNextStop = true
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    LaunchedEffect(Unit) {
        Reminders.channel(ctx)
        Reminders.schedule(ctx)
        val lastSeen = prefs.getInt("last_seen", 0)
        if (lastSeen == 0 && entries.isEmpty()) {
            prefs.edit().putInt("last_seen", BuildConfig.VERSION_CODE).apply()
        } else if (lastSeen < BuildConfig.VERSION_CODE) {
            whatsNewOpen = true
        }
    }

    LaunchedEffect(LockState.locked) {
        if (LockState.locked) promptUnlock(activity)
    }

    LaunchedEffect(PendingOpen.entryId) {
        val id = PendingOpen.entryId ?: return@LaunchedEffect
        PendingOpen.entryId = null
        entries.firstOrNull { it.id == id }?.let { openEdit(it) }
    }

    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        say(ctx.getString(if (granted) R.string.notif_on else R.string.notif_blocked))
    }

    // Ask once for notification permission, after the welcome setup is finished, so the
    // system prompt does not cover it. Android 13+ needs this; older versions allow notifications by default.
    LaunchedEffect(onboardingOpen) {
        if (!onboardingOpen && Build.VERSION.SDK_INT >= 33 && !prefs.getBoolean("notif_asked", false)) {
            prefs.edit().putBoolean("notif_asked", true).apply()
            if (!Reminders.canNotify(ctx)) notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            say(ctx.getString(if (Store.exportTo(ctx, uri, entries)) R.string.backup_saved else R.string.backup_failed))
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val list = Store.importFrom(ctx, uri)
            if (list == null) say(ctx.getString(R.string.not_backup_file)) else pendingImport = list
        }
    }

    BackHandler(enabled = settingsOpen) {
        if (settingsPage != SettingsPage.Main) settingsPage = SettingsPage.Main else settingsOpen = false
    }

    MaterialTheme(colorScheme = schemeFor(p)) {
        Box(Modifier.fillMaxSize().background(p.bg)) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                when (page) {
                    0 -> OverviewPage(
                        entries, p, today,
                        greeting = entries.firstOrNull { it.id == prefs.getString("self_id", null) }?.name,
                        onAdd = { openNew() },
                        onOpen = { openEdit(it) }
                    )
                    1 -> DatesPage(entries, p, today, onAdd = { openNew() }, onOpen = { openEdit(it) })
                    else -> CalendarPage(entries, p, today, onAdd = { openNew() }, onOpen = { openEdit(it) })
                }
            }

            TabBar(
                p = p,
                pagerState = pagerState,
                onSelect = { i -> scope.launch { pagerState.animateScrollToPage(i) } },
                onSettings = {
                    settingsPage = SettingsPage.Main
                    settingsOpen = true
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            AnimatedVisibility(
                visible = settingsOpen,
                modifier = Modifier.fillMaxSize(),
                enter = slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut()
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = p.bg) {
                    AnimatedContent(
                        targetState = settingsPage,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            (slideInHorizontally(initialOffsetX = { it / 3 }) + fadeIn()) togetherWith
                                (slideOutHorizontally(targetOffsetX = { -it / 3 }) + fadeOut())
                        },
                        label = "settings"
                    ) { page ->
                        when (page) {
                            SettingsPage.Main -> SettingsMain(
                                p = p,
                                defaultView = defaultView,
                                defaultRemind = defaultRemind,
                                themeKey = themeKey,
                                lockOn = lockOn,
                                lang = currentLang,
                                profileName = entries.firstOrNull { it.id == prefs.getString("self_id", null) }?.name,
                                profileBirthday = entries.firstOrNull { it.id == prefs.getString("self_id", null) }?.date,
                                versionText = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                onBack = { settingsOpen = false },
                                onView = {
                                    defaultView = it
                                    prefs.edit().putInt("default_view", it).apply()
                                },
                                onRemind = {
                                    defaultRemind = it
                                    prefs.edit().putInt("default_remind", it).apply()
                                },
                                onTheme = {
                                    themeKey = it
                                    prefs.edit().putString("theme", it).apply()
                                },
                                onLock = { setLock(it) },
                                onLang = { setLanguage(it) },
                                onAllowNotifications = { notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                onTestNotification = {
                                    if (Reminders.canNotify(ctx)) {
                                        Reminders.notify(ctx, "Dates", ctx.getString(R.string.notif_test_text), 1)
                                    } else {
                                        notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onExport = {
                                    LockState.ignoreNextStop = true
                                    exportLauncher.launch("dates-backup.json")
                                },
                                onImport = {
                                    LockState.ignoreNextStop = true
                                    importLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onPeople = { settingsPage = SettingsPage.People },
                                onProfile = { profileOpen = true },
                                onAbout = { aboutOpen = true },
                                onWhatsNew = { whatsNewOpen = true }
                            )
                            SettingsPage.People -> PeoplePage(
                                all = entries,
                                p = p,
                                today = today,
                                onBack = { settingsPage = SettingsPage.Main },
                                onOpen = { openEdit(it) },
                                onDelete = { pendingDeletePerson = it }
                            )
                        }
                    }
                }
            }

            if (sheetOpen) {
                EditDialog(
                    existing = editing,
                    p = p,
                    defaultRemind = defaultRemind,
                    onDismiss = { sheetOpen = false },
                    onSave = { e ->
                        val current = entries
                        persist(if (editing == null) current + e else current.map { if (it.id == e.id) e else it })
                        sheetOpen = false
                    },
                    onDelete = {
                        pendingDeleteDate = editing
                        sheetOpen = false
                    }
                )
            }

            pendingImport?.let { list ->
                AlertDialog(
                    onDismissRequest = { pendingImport = null },
                    title = { Text(stringResource(R.string.replace_title)) },
                    text = { Text(stringResource(R.string.replace_text)) },
                    confirmButton = {
                        TextButton(onClick = {
                            persist(list)
                            pendingImport = null
                            say(ctx.getString(R.string.restored))
                        }) { Text(stringResource(R.string.replace)) }
                    },
                    dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.cancel)) } }
                )
            }

            pendingDeletePerson?.let { name ->
                AlertDialog(
                    onDismissRequest = { pendingDeletePerson = null },
                    title = { Text(stringResource(R.string.delete_person_title, name)) },
                    text = { Text(stringResource(R.string.delete_person_text)) },
                    confirmButton = {
                        TextButton(onClick = {
                            removeWithUndo(entries.filter { it.name == name }, ctx.getString(R.string.deleted_msg, name))
                            pendingDeletePerson = null
                        }) { Text(stringResource(R.string.delete)) }
                    },
                    dismissButton = { TextButton(onClick = { pendingDeletePerson = null }) { Text(stringResource(R.string.cancel)) } }
                )
            }

            pendingDeleteDate?.let { e ->
                AlertDialog(
                    onDismissRequest = { pendingDeleteDate = null },
                    title = { Text(stringResource(R.string.delete_date_title, e.name)) },
                    text = { Text(stringResource(R.string.delete_date_text)) },
                    confirmButton = {
                        TextButton(onClick = {
                            removeWithUndo(listOf(e), ctx.getString(R.string.deleted_msg, e.name))
                            pendingDeleteDate = null
                        }) { Text(stringResource(R.string.delete), color = p.accent) }
                    },
                    dismissButton = { TextButton(onClick = { pendingDeleteDate = null }) { Text(stringResource(R.string.cancel)) } }
                )
            }

            if (aboutOpen) {
                AlertDialog(
                    onDismissRequest = { aboutOpen = false },
                    title = { Text(stringResource(R.string.about_title)) },
                    text = {
                        Column {
                            NavRow(stringResource(R.string.privacy_policy), p) { privacyOpen = true }
                            NavRow(stringResource(R.string.website), p) {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(WEBSITE_URL)))
                            }
                            Text(
                                stringResource(R.string.about_promise),
                                color = p.ink,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                            Text(stringResource(R.string.created_by),
                                color = p.muted,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                            Text(stringResource(R.string.version_text, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                                color = p.muted,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    },
                    confirmButton = { TextButton(onClick = { aboutOpen = false }) { Text(stringResource(R.string.ok)) } }
                )
            }

            if (privacyOpen) {
                AlertDialog(
                    onDismissRequest = { privacyOpen = false },
                    title = { Text(stringResource(R.string.privacy_policy)) },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text(stringResource(R.string.privacy_text))
                        }
                    },
                    confirmButton = { TextButton(onClick = { privacyOpen = false }) { Text(stringResource(R.string.ok)) } }
                )
            }

            if (whatsNewOpen) {
                AlertDialog(
                    onDismissRequest = { closeWhatsNew() },
                    title = { Text(stringResource(R.string.whats_new_title, BuildConfig.VERSION_NAME)) },
                    text = { Text(whatsNew) },
                    confirmButton = { TextButton(onClick = { closeWhatsNew() }) { Text(stringResource(R.string.ok)) } }
                )
            }

            if (profileOpen) {
                val selfEntry = entries.firstOrNull { it.id == prefs.getString("self_id", null) }
                ProfileDialog(
                    p = p,
                    initialName = selfEntry?.name ?: "",
                    initialBirthday = selfEntry?.date ?: "",
                    onSave = { name, birthday ->
                        val selfId = prefs.getString("self_id", null)
                        if (entries.any { it.id == selfId }) {
                            persist(entries.map { if (it.id == selfId) it.copy(name = name, date = birthday) else it })
                        } else {
                            val me = Entry(UUID.randomUUID().toString(), name, "birthday", birthday, 0, "")
                            persist(entries + me)
                            prefs.edit().putString("self_id", me.id).apply()
                        }
                        prefs.edit().putBoolean("onboarded", true).apply()
                        profileOpen = false
                    },
                    onCancel = { profileOpen = false }
                )
            }

            AnimatedVisibility(
                visible = onboardingOpen,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                OnboardingScreen(
                    p = p,
                    onDone = { name, birthday ->
                        val me = Entry(UUID.randomUUID().toString(), name, "birthday", birthday.toString(), 0, "")
                        persist(entries + me)
                        prefs.edit().putString("self_id", me.id).putBoolean("onboarded", true).apply()
                        onboardingOpen = false
                        if (birthday.monthValue == today.monthValue && birthday.dayOfMonth == today.dayOfMonth) {
                            say(ctx.getString(R.string.onboard_wish, name))
                        }
                    },
                    onSkip = {
                        prefs.edit().putBoolean("onboarded", true).apply()
                        onboardingOpen = false
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHost,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 100.dp, start = 16.dp, end = 16.dp)
            )

            AnimatedVisibility(
                visible = LockState.locked,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                LockScreen(p) { promptUnlock(activity) }
            }
        }
    }
}

@Composable
fun ProfileDialog(
    p: Palette,
    initialName: String,
    initialBirthday: String,
    onSave: (String, String) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var birthday by remember { mutableStateOf(initialBirthday) }
    var showPicker by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.profile_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.onboard_name), color = p.muted, fontSize = 13.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.onboard_birthday), color = p.muted, fontSize = 13.sp)
                OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (birthday.isBlank()) stringResource(R.string.onboard_pick_date) else prettyDate(birthday))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name.trim(), birthday) },
                enabled = name.isNotBlank() && birthday.isNotBlank()
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } }
    )
    if (showPicker) {
        DatePickDialog(
            initial = runCatching { LocalDate.parse(birthday) }.getOrDefault(LocalDate.of(2000, 1, 1)),
            onPick = { birthday = it.toString() },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
fun LockScreen(p: Palette, onUnlock: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(p.bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LockIcon(p.accent, 56.dp)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.lock_title), color = p.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.unlock)) }
    }
}

@Composable
fun LockIcon(color: UiColor, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.08f),
            size = Size(w * 0.44f, h * 0.52f),
            style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.44f),
            size = Size(w * 0.64f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.12f)
        )
    }
}

fun sortByDays(list: List<Entry>, today: LocalDate): List<Entry> =
    list.map { it to it.daysUntil(today) }.sortedBy { it.second }.map { it.first }

@Composable
fun TabBar(p: Palette, pagerState: PagerState, onSelect: (Int) -> Unit, onSettings: () -> Unit, modifier: Modifier) {
    val haptic = LocalHapticFeedback.current
    val icons = listOf(Icons.Filled.Home, Icons.Filled.List, Icons.Filled.DateRange)
    val names = listOf(R.string.tab_overview, R.string.tab_dates, R.string.tab_calendar)
    BoxWithConstraints(
        modifier
            .padding(bottom = 22.dp)
            .fillMaxWidth(0.92f)
            .widthIn(max = 420.dp)
            .clip(RoundedCornerShape(50))
            .background(p.card)
            .padding(8.dp)
    ) {
        val tabsWidth = maxWidth - 54.dp
        val tabWidth = tabsWidth / 3f
        val tabPx = with(LocalDensity.current) { tabWidth.roundToPx() }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(tabsWidth).height(50.dp)) {
                // The highlight follows the pager's position, so it moves with the swipe.
                Box(
                    Modifier
                        .offset {
                            IntOffset((tabPx * (pagerState.currentPage + pagerState.currentPageOffsetFraction)).roundToInt(), 0)
                        }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(p.accent)
                )
                Row(Modifier.fillMaxSize()) {
                    icons.forEachIndexed { i, icon ->
                        val name = stringResource(names[i])
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(i)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                icon,
                                contentDescription = name,
                                tint = if (pagerState.currentPage == i) p.onAccent else p.ink,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .clickable { onSettings() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = p.ink,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun TabItem(label: String, active: Boolean, p: Palette, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) p.accent else UiColor.Transparent)
            .clickable { onClick() }
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label,
            color = if (active) p.onAccent else p.ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun Header(p: Palette, onAdd: () -> Unit, subtitle: String? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(stringResource(R.string.app_name), color = p.ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 14.sp)
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(p.accent)
                .clickable { onAdd() },
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = UiColor.White, fontSize = 24.sp)
        }
    }
}

@Composable
fun SectionLabel(text: String, p: Palette) {
    Text(text.uppercase(),
        color = p.muted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
fun EmptyState(p: Palette) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.DateRange, contentDescription = null, tint = p.muted, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.empty_state),
            color = p.muted,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun Hero(e: Entry, p: Palette, today: LocalDate, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val days = e.daysUntil(today)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(p.accent)
            .clickable { onClick() }
            .padding(20.dp)
    ) {
        Text(stringResource(R.string.next_up).uppercase(), color = p.onAccent.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        if (days == 0L) {
            Text(countdown(days, ctx), color = p.onAccent, fontSize = 56.sp, fontWeight = FontWeight.Bold)
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(days.toString(), color = p.onAccent, fontSize = 80.sp, fontWeight = FontWeight.Bold, lineHeight = 80.sp)
                Spacer(Modifier.width(10.dp))
                Text(
                    ctx.resources.getQuantityString(R.plurals.hero_word, days.toInt()),
                    color = p.onAccent,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("${e.name} · ${typeLabel(e, ctx)}", color = p.onAccent.copy(alpha = 0.9f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        if (isMilestone(e, today)) {
            Text(stringResource(R.string.milestone), color = p.onAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun EntryRow(e: Entry, p: Palette, today: LocalDate, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val next = e.next(today)
    val days = e.daysUntil(today)
    val isToday = days == 0L
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(shape)
            .background(if (isToday) p.today else p.card)
            .then(if (isToday) Modifier.border(1.5.dp, p.accent, shape) else Modifier)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(p.accent),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(next.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())).uppercase(),
                color = p.onAccent,
                fontSize = 11.sp
            )
            Text(next.dayOfMonth.toString(), color = p.onAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            Text(e.name, color = p.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val milestone = isMilestone(e, today)
            Text(
                if (milestone) metaLine(e, today, ctx) + " · " + stringResource(R.string.milestone) else metaLine(e, today, ctx),
                color = if (milestone) p.accent else p.muted,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(countdown(days, ctx),
            color = p.highlight,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun OverviewPage(all: List<Entry>, p: Palette, today: LocalDate, greeting: String? = null, onAdd: () -> Unit, onOpen: (Entry) -> Unit) {
    var kind by remember { mutableStateOf("all") }
    val sorted = remember(all, kind, today) { sortByDays(all.filter { kind == "all" || it.type == kind }, today) }
    val next = sorted.firstOrNull()
    val soon = remember(sorted, today) { sorted.drop(1).filter { it.daysUntil(today) <= 30 } }
    val later = remember(sorted, today) { sorted.filter { it.daysUntil(today) > 30 } }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp)
    ) {
        item { Header(p, onAdd, greeting?.let { stringResource(R.string.greet, it) }) }
        item {
            Column(Modifier.padding(bottom = 6.dp)) {
                ChipRow {
                    listOf(
                        "all" to R.string.filter_all,
                        "birthday" to R.string.filter_birthdays,
                        "anniversary" to R.string.filter_anniversaries
                    ).forEach { (k, id) ->
                        FilterChip(colors = chipColors(p), selected = kind == k, onClick = { kind = k }, label = { Text(stringResource(id)) })
                    }
                }
            }
        }
        if (next == null) {
            item { EmptyState(p) }
        } else {
            item {
                Column {
                    Hero(next, p, today) { onOpen(next) }
                    Spacer(Modifier.height(14.dp))
                }
            }
            if (soon.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.section_coming_up), p) }
                items(soon, key = { it.id }) { e -> EntryRow(e, p, today) { onOpen(e) } }
            }
            if (later.isNotEmpty()) {
                item { SectionLabel(stringResource(R.string.section_later), p) }
                items(later, key = { it.id }) { e -> EntryRow(e, p, today) { onOpen(e) } }
            }
        }
    }
}

@Composable
fun DatesPage(all: List<Entry>, p: Palette, today: LocalDate, onAdd: () -> Unit, onOpen: (Entry) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val sorted = remember(all, today) { sortByDays(all, today) }
    val shown = remember(sorted, query) {
        val q = query.trim()
        if (q.isEmpty()) sorted else sorted.filter { it.name.contains(q, ignoreCase = true) }
    }
    val groups = remember(shown, today) {
        shown.groupBy { e -> e.next(today).let { YearMonth.of(it.year, it.month) } }.toList()
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp)
    ) {
        item { Header(p, onAdd) }
        if (sorted.isEmpty()) {
            item { EmptyState(p) }
        } else {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.search_none),
                        color = p.muted,
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
            groups.forEach { (month, list) ->
                item(key = "month-$month") {
                    val label = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
                    SectionLabel(label.replaceFirstChar { it.uppercase() }, p)
                }
                items(list, key = { it.id }) { e -> EntryRow(e, p, today) { onOpen(e) } }
            }
        }
    }
}

@Composable
fun CalendarPage(all: List<Entry>, p: Palette, today: LocalDate, onAdd: () -> Unit, onOpen: (Entry) -> Unit) {
    val ctx = LocalContext.current
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    val firstWeekday = month.atDay(1).dayOfWeek.value % 7
    val weeks = (firstWeekday + month.lengthOfMonth() + 6) / 7
    val weekdayNames = (0L..6L).map { DayOfWeek.SUNDAY.plus(it).getDisplayName(TextStyle.NARROW, Locale.getDefault()) }
    val sel = selected

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp)
    ) {
        item { Header(p, onAdd) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { month = month.minusMonths(1); selected = null }) { Text("‹", color = p.accent, fontSize = 22.sp) }
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                    color = p.ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = { month = month.plusMonths(1); selected = null }) { Text("›", color = p.accent, fontSize = 22.sp) }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                weekdayNames.forEach { d ->
                    Text(d, color = p.muted, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                for (w in 0 until weeks) {
                    Row(Modifier.fillMaxWidth()) {
                        for (d in 0 until 7) {
                            val dayNumber = w * 7 + d - firstWeekday + 1
                            if (dayNumber < 1 || dayNumber > month.lengthOfMonth()) {
                                Spacer(Modifier.weight(1f).height(44.dp))
                            } else {
                                val date = month.atDay(dayNumber)
                                val isSel = sel == date
                                val hasEvent = all.any { matchesDay(it, date) }
                                val isToday = date == today
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) p.accent else if (isToday) p.today else UiColor.Transparent)
                                        .clickable { selected = if (isSel) null else date },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(dayNumber.toString(),
                                        color = if (isSel) UiColor.White else p.ink,
                                        fontSize = 15.sp,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (hasEvent) {
                                        Box(
                                            Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSel) UiColor.White else p.highlight)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val list = if (sel != null) {
                all.filter { matchesDay(it, sel) }
            } else {
                all.filter { runCatching { LocalDate.parse(it.date).monthValue == month.monthValue }.getOrDefault(false) }
                    .sortedBy { runCatching { LocalDate.parse(it.date).dayOfMonth }.getOrDefault(0) }
            }
            Column {
                SectionLabel(
                    stringResource(if (sel != null) R.string.section_selected_day else R.string.section_this_month),
                    p
                )
                if (list.isEmpty()) {
                    Text(stringResource(R.string.nothing_on_day), color = p.muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 10.dp))
                }
                list.forEach { e -> EntryRow(e, p, today) { onOpen(e) } }
            }
        }
    }
}

@Composable
fun EditDialog(
    existing: Entry?,
    p: Palette,
    defaultRemind: Int,
    onDismiss: () -> Unit,
    onSave: (Entry) -> Unit,
    onDelete: () -> Unit
) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var kind by remember { mutableStateOf(existing?.type ?: "birthday") }
    var date by remember { mutableStateOf(existing?.date ?: LocalDate.now().toString()) }
    var remind by remember { mutableStateOf(existing?.remind ?: defaultRemind) }
    var rel by remember { mutableStateOf(existing?.rel ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var showPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (existing == null) R.string.new_date else R.string.edit_date)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.field_name), color = p.muted, fontSize = 13.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(stringResource(R.string.field_type), color = p.muted, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(colors = chipColors(p), 
                        selected = kind == "birthday",
                        onClick = { kind = "birthday" },
                        label = { Text(stringResource(R.string.type_birthday)) }
                    )
                    FilterChip(colors = chipColors(p), 
                        selected = kind == "anniversary",
                        onClick = { kind = "anniversary" },
                        label = { Text(stringResource(R.string.type_anniversary)) }
                    )
                }

                Text(stringResource(R.string.field_date), color = p.muted, fontSize = 13.sp)
                OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(prettyDate(date))
                }

                Text(stringResource(R.string.field_remind), color = p.muted, fontSize = 13.sp)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 1, 3, 7, 14).forEach { d ->
                        FilterChip(colors = chipColors(p), 
                            selected = remind == d,
                            onClick = { remind = d },
                            label = { Text(remindLabel(d, ctx)) }
                        )
                    }
                }

                Text(stringResource(R.string.field_rel), color = p.muted, fontSize = 13.sp)
                OutlinedTextField(
                    value = rel,
                    onValueChange = { rel = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(stringResource(R.string.field_notes), color = p.muted, fontSize = 13.sp)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                if (existing != null) {
                    TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.delete), color = p.accent)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        Entry(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            type = kind,
                            date = date,
                            remind = remind,
                            rel = rel.trim(),
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )

    if (showPicker) {
        DatePickDialog(
            initial = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.now()),
            onPick = { date = it.toString() },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
fun DatePickDialog(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { millis ->
                    onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    ) {
        DatePicker(state = state)
    }
}

@Composable
fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun SettingsHeader(title: String, p: Palette, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) {
            Text("‹ " + stringResource(R.string.back), color = p.accent, fontSize = 16.sp)
        }
        Spacer(Modifier.weight(1f))
        Text(title, color = p.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.width(96.dp))
    }
}

@Composable
fun SettingsCard(p: Palette, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(p.card)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, color = p.highlight, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
fun NavRow(title: String, p: Palette, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = p.ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text("›", color = p.muted, fontSize = 20.sp)
    }
}

@Composable
fun SettingRow(
    p: Palette,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 13.sp)
        }
        when {
            trailing != null -> trailing()
            onClick != null -> Text("›", color = p.muted, fontSize = 22.sp)
        }
    }
}

@Composable
fun SettingsGroup(p: Palette, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(p.card),
        content = content
    )
}

@Composable
fun ThemePreview(p: Palette, swatch: Palette, selected: Boolean, labelRes: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(96.dp)
            .clip(shape)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(shape)
                .background(swatch.bg)
                .border(if (selected) 2.dp else 1.dp, if (selected) swatch.accent else swatch.line, shape)
                .padding(10.dp)
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(swatch.card)
                    .padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(Modifier.fillMaxWidth(0.7f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(swatch.accent))
                Box(Modifier.fillMaxWidth(0.5f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(swatch.muted))
                Box(Modifier.fillMaxWidth(0.85f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(swatch.line))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(labelRes),
            color = if (selected) p.ink else p.muted,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SettingsMain(
    p: Palette,
    defaultView: Int,
    defaultRemind: Int,
    themeKey: String,
    lockOn: Boolean,
    lang: String,
    profileName: String?,
    profileBirthday: String?,
    versionText: String,
    onBack: () -> Unit,
    onView: (Int) -> Unit,
    onRemind: (Int) -> Unit,
    onTheme: (String) -> Unit,
    onLock: (Boolean) -> Unit,
    onLang: (String) -> Unit,
    onAllowNotifications: () -> Unit,
    onTestNotification: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onPeople: () -> Unit,
    onProfile: () -> Unit,
    onAbout: () -> Unit,
    onWhatsNew: () -> Unit
) {
    val ctx = LocalContext.current
    val name = profileName?.trim()?.takeIf { it.isNotEmpty() }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = p.ink)
            }
            Text(stringResource(R.string.settings_title), color = p.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }

        SettingsGroup(p) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onProfile() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(p.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        name?.first()?.uppercaseChar()?.toString() ?: "?",
                        color = p.onAccent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        name ?: stringResource(R.string.profile_edit),
                        color = p.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        profileBirthday?.let { prettyDate(it) } ?: stringResource(R.string.profile_add_hint),
                        color = p.muted,
                        fontSize = 13.sp
                    )
                }
                Text("›", color = p.muted, fontSize = 22.sp)
            }
        }

        SectionLabel(stringResource(R.string.settings_reminders), p)
        SettingsGroup(p) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.default_view), color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                ChipRow {
                    listOf(R.string.tab_overview, R.string.tab_dates, R.string.tab_calendar).forEachIndexed { i, id ->
                        FilterChip(colors = chipColors(p), selected = defaultView == i, onClick = { onView(i) }, label = { Text(stringResource(id)) })
                    }
                }
                Text(stringResource(R.string.default_remind), color = p.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                ChipRow {
                    listOf(0, 1, 3, 7, 14).forEach { d ->
                        FilterChip(colors = chipColors(p), selected = defaultRemind == d, onClick = { onRemind(d) }, label = { Text(remindLabel(d, ctx)) })
                    }
                }
            }
        }

        SectionLabel(stringResource(R.string.settings_appearance), p)
        SettingsGroup(p) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(themeNameRes(themeKey)),
                    color = p.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    themeKeys().forEach { key ->
                        ThemePreview(
                            p = p,
                            swatch = paletteFor(key, ctx),
                            selected = key == themeKey,
                            labelRes = themeNameRes(key)
                        ) { onTheme(key) }
                    }
                }
            }
        }

        SectionLabel(stringResource(R.string.notifications), p)
        SettingsGroup(p) {
            SettingRow(p, title = stringResource(R.string.allow_notifications), subtitle = stringResource(R.string.notif_desc), onClick = onAllowNotifications)
            HorizontalDivider(color = p.line)
            SettingRow(p, title = stringResource(R.string.test_notification), onClick = onTestNotification)
        }

        SectionLabel(stringResource(R.string.settings_privacy), p)
        SettingsGroup(p) {
            SettingRow(
                p,
                title = stringResource(R.string.app_lock),
                subtitle = stringResource(R.string.app_lock_desc),
                trailing = { Switch(checked = lockOn, onCheckedChange = onLock) }
            )
        }

        SectionLabel(stringResource(R.string.language), p)
        SettingsGroup(p) {
            Column(Modifier.padding(16.dp)) {
                ChipRow {
                    LANG_TAGS.forEachIndexed { i, tag ->
                        FilterChip(colors = chipColors(p), selected = lang == tag, onClick = { onLang(tag) }, label = { Text(LANG_NAMES[i]) })
                    }
                }
            }
        }

        SectionLabel(stringResource(R.string.data), p)
        SettingsGroup(p) {
            SettingRow(p, title = stringResource(R.string.export_backup), subtitle = stringResource(R.string.backup_desc), onClick = onExport)
            HorizontalDivider(color = p.line)
            SettingRow(p, title = stringResource(R.string.import_backup), onClick = onImport)
            HorizontalDivider(color = p.line)
            SettingRow(p, title = stringResource(R.string.people), subtitle = stringResource(R.string.people_desc), onClick = onPeople)
        }

        SectionLabel(stringResource(R.string.info), p)
        SettingsGroup(p) {
            SettingRow(p, title = stringResource(R.string.about), onClick = onAbout)
            HorizontalDivider(color = p.line)
            SettingRow(p, title = stringResource(R.string.whats_new), onClick = onWhatsNew)
            HorizontalDivider(color = p.line)
            SettingRow(
                p,
                title = stringResource(R.string.version_label),
                trailing = { Text(versionText, color = p.muted, fontSize = 14.sp) }
            )
        }

        Text(
            stringResource(R.string.built_with),
            color = p.muted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )
    }
}

@Composable
fun PeoplePage(
    all: List<Entry>,
    p: Palette,
    today: LocalDate,
    onBack: () -> Unit,
    onOpen: (Entry) -> Unit,
    onDelete: (String) -> Unit
) {
    val ctx = LocalContext.current
    val groups = all.groupBy { it.name }.toList().sortedBy { it.first.lowercase() }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsHeader(stringResource(R.string.people_title), p, onBack)
        Text(stringResource(R.string.people_desc), color = p.muted, fontSize = 13.sp)
        if (groups.isEmpty()) {
            Text(stringResource(R.string.people_empty), color = p.muted, fontSize = 14.sp)
        }
        groups.forEach { (name, list) ->
            SettingsCard(p, name) {
                Text(ctx.resources.getQuantityString(R.plurals.person_dates, list.size, list.size),
                    color = p.muted,
                    fontSize = 13.sp
                )
                list.sortedBy { it.daysUntil(today) }.forEach { e ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpen(e) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${prettyDate(e.date)} · ${typeLabel(e, ctx)}",
                            color = p.ink,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(countdown(e.daysUntil(today), ctx), color = p.highlight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = { onDelete(name) }) {
                    Text(stringResource(R.string.delete_person), color = p.accent)
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen(p: Palette, onDone: (String, LocalDate) -> Unit, onSkip: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var birthday by remember { mutableStateOf<LocalDate?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(p.bg)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        Text(stringResource(R.string.onboard_title), color = p.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.onboard_desc), color = p.muted, fontSize = 15.sp)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.onboard_name), color = p.muted, fontSize = 13.sp)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text(stringResource(R.string.onboard_birthday), color = p.muted, fontSize = 13.sp)
        OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
            Text(birthday?.let { prettyDate(it.toString()) } ?: stringResource(R.string.onboard_pick_date))
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { birthday?.let { onDone(name.trim(), it) } },
            enabled = name.isNotBlank() && birthday != null,
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.onboard_start)) }
        TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.onboard_skip), color = p.muted)
        }
    }

    if (showPicker) {
        DatePickDialog(
            initial = birthday ?: LocalDate.of(2000, 1, 1),
            onPick = { birthday = it },
            onDismiss = { showPicker = false }
        )
    }
}
