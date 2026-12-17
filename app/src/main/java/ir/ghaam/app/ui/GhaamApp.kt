@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ir.ghaam.app.ui

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.RectangleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import ir.ghaam.app.data.ClassEntry
import ir.ghaam.app.data.GhaamDatabase
import ir.ghaam.app.data.StudyEntry
import ir.ghaam.app.util.JalaliDateUtils
import ir.ghaam.app.util.JalaliMonth
import ir.ghaam.app.util.formatClock
import ir.ghaam.app.util.formatMinutes
import ir.ghaam.app.util.toPersianDigits
import ir.ghaam.app.util.toAsciiDigits
import ir.ghaam.app.util.ReportImageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

private enum class EntrySheet { STUDY, CLASS }
private sealed interface PendingDelete {
    data class Study(val entry: StudyEntry) : PendingDelete
    data class LessonClass(val entry: ClassEntry) : PendingDelete
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GhaamRoot(database: GhaamDatabase) {
    val context = LocalContext.current
    val dao = remember(database) { database.ghaamDao() }
    val preferences = remember(context) { context.getSharedPreferences("ghaam_preferences", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var paletteId by remember { mutableStateOf(preferences.getString("palette", "forest") ?: "forest") }
    var darkMode by remember { mutableStateOf(preferences.getBoolean("dark_mode", true)) }
    val palette = GhaamPalettes.find(paletteId)

    val today = remember { LocalDate.now().toEpochDay() }
    val cutoff = today - 29
    var selectedDay by rememberSaveable { mutableLongStateOf(today) }
    var selectedMonth by remember { mutableStateOf(JalaliDateUtils.monthOf(today)) }
    var showingSettings by rememberSaveable { mutableStateOf(false) }
    var entrySheet by remember { mutableStateOf<EntrySheet?>(null) }
    var editingStudy by remember { mutableStateOf<StudyEntry?>(null) }
    var editingClass by remember { mutableStateOf<ClassEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }
    var sharing by remember { mutableStateOf(false) }

    BackHandler(enabled = showingSettings) {
        showingSettings = false
    }

    val studies by dao.observeStudies(selectedDay).collectAsState(initial = emptyList())
    val classes by dao.observeClasses(selectedDay).collectAsState(initial = emptyList())
    val daysWithReports by dao.observeDaysWithReports().collectAsState(initial = emptyList())

    LaunchedEffect(today) {
        selectedDay = selectedDay.coerceIn(cutoff, today)
        selectedMonth = JalaliDateUtils.monthOf(selectedDay)
        dao.deleteOldStudies(cutoff)
        dao.deleteOldClasses(cutoff)
    }

    fun updatePalette(id: String) {
        paletteId = id
        preferences.edit().putString("palette", id).apply()
    }

    fun updateDarkMode(value: Boolean) {
        darkMode = value
        preferences.edit().putBoolean("dark_mode", value).apply()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        GhaamTheme(palette = palette, dark = darkMode) {
            if (showingSettings) {
                SettingsScreen(
                    palette = palette,
                    darkMode = darkMode,
                    onBack = { showingSettings = false },
                    onSelectPalette = ::updatePalette,
                    onDarkModeChange = ::updateDarkMode
                )
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("گام", fontWeight = FontWeight.Black, fontSize = 21.sp)
                                    Text("گزارش امروز من", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = { showingSettings = true }) {
                                    Icon(Icons.Default.Settings, contentDescription = "تنظیمات")
                                }
                            },
                            actions = {
                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = palette.accent(darkMode).copy(alpha = 0.18f),
                                    modifier = Modifier.padding(end = 12.dp).size(38.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = ir.ghaam.app.R.drawable.ghaam_logo),
                                        contentDescription = "لوگوی گام",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                ) { padding ->
                    GhaamMainScreen(
                        modifier = Modifier.padding(padding),
                        selectedDay = selectedDay,
                        selectedMonth = selectedMonth,
                        today = today,
                        cutoff = cutoff,
                        studies = studies,
                        classes = classes,
                        daysWithReports = daysWithReports.toSet(),
                        palette = palette,
                        darkMode = darkMode,
                        sharing = sharing,
                        onSelectDay = { day ->
                            selectedDay = day
                            selectedMonth = JalaliDateUtils.monthOf(day)
                        },
                        onMonthChange = { selectedMonth = it },
                        onAddStudy = { editingStudy = null; entrySheet = EntrySheet.STUDY },
                        onAddClass = { editingClass = null; entrySheet = EntrySheet.CLASS },
                        onEditStudy = { editingStudy = it; entrySheet = EntrySheet.STUDY },
                        onEditClass = { editingClass = it; entrySheet = EntrySheet.CLASS },
                        onDeleteStudy = { pendingDelete = PendingDelete.Study(it) },
                        onDeleteClass = { pendingDelete = PendingDelete.LessonClass(it) },
                        onShare = {
                            if (studies.isEmpty() && classes.isEmpty()) {
                                Toast.makeText(context, "برای این تاریخ گزارشی ثبت نشده است", Toast.LENGTH_SHORT).show()
                            } else {
                                scope.launch {
                                    sharing = true
                                    try {
                                        val pages = withContext(Dispatchers.Default) {
                                            ReportImageRenderer.renderPages(
                                                context = context,
                                                dayEpoch = selectedDay,
                                                studies = studies,
                                                classes = classes,
                                                palette = palette,
                                                dark = darkMode
                                            )
                                        }
                                        try {
                                            val folder = File(context.cacheDir, "reports").apply { mkdirs() }
                                            val imageFiles = withContext(Dispatchers.IO) {
                                                pages.mapIndexed { index, bitmap ->
                                                    val imageFile = File(
                                                        folder,
                                                        "ghaam-${selectedDay}-page-${(index + 1).toString().padStart(2, '0')}.png"
                                                    )
                                                    FileOutputStream(imageFile).use { output ->
                                                        check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, output)) {
                                                            "Could not encode report page"
                                                        }
                                                    }
                                                    imageFile
                                                }
                                            }
                                            shareImages(context, imageFiles)
                                        } finally {
                                            pages.forEach { it.recycle() }
                                        }
                                    } catch (error: Exception) {
                                        Toast.makeText(context, "ساخت تصویر با مشکل روبه‌رو شد", Toast.LENGTH_LONG).show()
                                    } finally {
                                        sharing = false
                                    }
                                }
                            }
                        }
                    )
                }
            }

            if (entrySheet != null) {
                ModalBottomSheet(
                    onDismissRequest = { entrySheet = null },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = MaterialTheme.colorScheme.surface,
                    dragHandle = { }
                ) {
                    when (entrySheet) {
                        EntrySheet.STUDY -> StudyEntryForm(
                            existing = editingStudy,
                            selectedDay = selectedDay,
                            onCancel = { entrySheet = null },
                            onSave = { entry ->
                                scope.launch {
                                    if (entry.id == 0L) dao.insertStudy(entry) else dao.updateStudy(entry)
                                    entrySheet = null
                                }
                            }
                        )
                        EntrySheet.CLASS -> ClassEntryForm(
                            existing = editingClass,
                            selectedDay = selectedDay,
                            onCancel = { entrySheet = null },
                            onSave = { entry ->
                                scope.launch {
                                    if (entry.id == 0L) dao.insertClass(entry) else dao.updateClass(entry)
                                    entrySheet = null
                                }
                            }
                        )
                        null -> Unit
                    }
                }
            }

            pendingDelete?.let { pending ->
                AlertDialog(
                    onDismissRequest = { pendingDelete = null },
                    title = {
                        Text(
                            when (pending) {
                                is PendingDelete.Study -> "حذف بازه"
                                is PendingDelete.LessonClass -> "حذف کلاس"
                            }
                        )
                    },
                    text = {
                        Text(
                            when (pending) {
                                is PendingDelete.Study -> "از حذف این بازه مطالعاتی مطمئن هستید؟"
                                is PendingDelete.LessonClass -> "از حذف این کلاس مطمئن هستید؟"
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            scope.launch {
                                when (pending) {
                                    is PendingDelete.Study -> dao.deleteStudy(pending.entry)
                                    is PendingDelete.LessonClass -> dao.deleteClass(pending.entry)
                                }
                                pendingDelete = null
                            }
                        }) { Text("حذف") }
                    },
                    dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("انصراف") } }
                )
            }
        }
    }
}

private fun shareImages(context: Context, files: List<File>) {
    require(files.isNotEmpty()) { "No report images to share" }
    val uris = ArrayList(files.map { file ->
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    })
    val multiple = uris.size > 1
    val sendIntent = Intent(if (multiple) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply {
        type = "image/png"
        if (multiple) putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        else putExtra(Intent.EXTRA_STREAM, uris.first())
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val clip = android.content.ClipData.newUri(context.contentResolver, "گزارش گام", uris.first())
        uris.drop(1).forEach { clip.addItem(android.content.ClipData.Item(it)) }
        clipData = clip
    }
    context.startActivity(Intent.createChooser(sendIntent, if (multiple) "ارسال صفحات گزارش گام" else "ارسال گزارش گام"))
}

@Composable
private fun GhaamMainScreen(
    modifier: Modifier,
    selectedDay: Long,
    selectedMonth: JalaliMonth,
    today: Long,
    cutoff: Long,
    studies: List<StudyEntry>,
    classes: List<ClassEntry>,
    daysWithReports: Set<Long>,
    palette: GhaamPalette,
    darkMode: Boolean,
    sharing: Boolean,
    onSelectDay: (Long) -> Unit,
    onMonthChange: (JalaliMonth) -> Unit,
    onAddStudy: () -> Unit,
    onAddClass: () -> Unit,
    onEditStudy: (StudyEntry) -> Unit,
    onEditClass: (ClassEntry) -> Unit,
    onDeleteStudy: (StudyEntry) -> Unit,
    onDeleteClass: (ClassEntry) -> Unit,
    onShare: () -> Unit
) {
    val totalStudy = studies.sumOf { it.durationMinutes }
    val totalClasses = classes.sumOf { it.durationMinutes }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(palette = palette, darkMode = darkMode, selectedDay = selectedDay, today = today)
        }
        item {
            CalendarCard(
                selectedMonth = selectedMonth,
                selectedDay = selectedDay,
                today = today,
                cutoff = cutoff,
                daysWithReports = daysWithReports,
                onSelectDay = onSelectDay,
                onMonthChange = onMonthChange
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("گزارش روزانه", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(JalaliDateUtils.fullDate(selectedDay), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        item {
            SummaryCard(totalStudy = totalStudy, totalClasses = totalClasses, studyCount = studies.size, classCount = classes.size)
        }
        item {
            SectionHeader(title = "فعالیت‌های مطالعاتی", subtitle = "درس‌هایی که امروز مطالعه کردی", icon = Icons.Default.CalendarMonth)
        }
        item {
            FilledTonalButton(onClick = onAddStudy, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("افزودن فعالیت درسی")
            }
        }
        if (studies.isEmpty()) {
            item { EmptyCard(text = "هنوز فعالیت مطالعاتی ثبت نکردی", hint = "با افزودن درس، گزارش امروزت را کامل کن") }
        } else {
            items(studies.size) { index ->
                StudyEntryCard(
                    entry = studies[index],
                    onEdit = { onEditStudy(studies[index]) },
                    onDelete = { onDeleteStudy(studies[index]) }
                )
            }
        }
        item {
            SectionHeader(title = "کلاس‌های امروز", subtitle = "کلاس‌های حضوری یا آنلاین", icon = Icons.Default.School)
        }
        if (classes.isEmpty()) {
            item { EmptyCard(text = "کلاسی ثبت نشده است", hint = "در صورت شرکت در کلاس، آن را اینجا اضافه کن") }
        } else {
            items(classes.size) { index ->
                ClassEntryCard(
                    entry = classes[index],
                    onEdit = { onEditClass(classes[index]) },
                    onDelete = { onDeleteClass(classes[index]) }
                )
            }
        }
        item {
            FilledTonalButton(onClick = onAddClass, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(17.dp)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("افزودن کلاس")
            }
        }
        item {
            Button(
                onClick = onShare,
                enabled = !sharing && (studies.isNotEmpty() || classes.isNotEmpty()),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                if (sharing) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Icon(Icons.Default.Image, contentDescription = null)
                Spacer(Modifier.width(9.dp))
                Text(if (sharing) "در حال ساخت تصویر..." else "ساخت و ارسال تصویر گزارش", fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text(
                "اطلاعات این برنامه فقط روی همین گوشی ذخیره می‌شود.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun HeroCard(palette: GhaamPalette, darkMode: Boolean, selectedDay: Long, today: Long) {
    val accent = palette.accent(darkMode)
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = palette.card(darkMode)),
        elevation = CardDefaults.cardElevation(defaultElevation = 7.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().background(
                Brush.linearGradient(listOf(palette.card(darkMode), palette.surface(darkMode), accent.copy(alpha = 0.22f)))
            ).padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.2f), modifier = Modifier.size(36.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Schedule, contentDescription = null, tint = accent) }
                    }
                    Spacer(Modifier.width(9.dp))
                    Text("دفتر روزانه من", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("هر روز، یک گام به جلو", fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text(
                    if (selectedDay == today) "گزارش امروزت را همین‌جا ثبت کن." else "گزارش این روز را تکمیل یا ویرایش کن.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${JalaliDateUtils.weekdayName(selectedDay)} • ${JalaliDateUtils.fullDate(selectedDay).substringAfter(' ')}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CalendarCard(
    selectedMonth: JalaliMonth,
    selectedDay: Long,
    today: Long,
    cutoff: Long,
    daysWithReports: Set<Long>,
    onSelectDay: (Long) -> Unit,
    onMonthChange: (JalaliMonth) -> Unit
) {
    val minMonth = JalaliDateUtils.monthOf(cutoff)
    val maxMonth = JalaliDateUtils.monthOf(today)
    val canGoBack = selectedMonth.year > minMonth.year || (selectedMonth.year == minMonth.year && selectedMonth.month > minMonth.month)
    val canGoForward = selectedMonth.year < maxMonth.year || (selectedMonth.year == maxMonth.year && selectedMonth.month < maxMonth.month)
    val offset = JalaliDateUtils.firstDayOffset(selectedMonth)
    val count = JalaliDateUtils.daysInMonth(selectedMonth)
    val cells = ((offset + count + 6) / 7) * 7
    val weekdays = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { if (canGoBack) onMonthChange(JalaliDateUtils.shiftMonth(selectedMonth, -1)) }, enabled = canGoBack) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "ماه قبل")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("تقویم گزارش‌ها", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(JalaliDateUtils.monthTitle(selectedMonth), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { if (canGoForward) onMonthChange(JalaliDateUtils.shiftMonth(selectedMonth, 1)) }, enabled = canGoForward) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "ماه بعد")
                }
            }
            Row {
                weekdays.forEach { day ->
                    Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                }
            }
            repeat(cells / 7) { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(7) { column ->
                        val dayNumber = week * 7 + column - offset + 1
                        if (dayNumber in 1..count) {
                            val epoch = JalaliDateUtils.toEpochDay(ir.ghaam.app.util.JalaliDate(selectedMonth.year, selectedMonth.month, dayNumber))
                            val enabled = epoch in cutoff..today
                            CalendarDay(
                                day = dayNumber,
                                selected = epoch == selectedDay,
                                today = epoch == today,
                                hasReport = epoch in daysWithReports,
                                enabled = enabled,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelectDay(epoch) }
                            )
                        } else {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                Text("روز دارای گزارش", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.secondary, CircleShape))
                Text("امروز", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun CalendarDay(
    day: Int,
    selected: Boolean,
    today: Boolean,
    hasReport: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        selected -> MaterialTheme.colorScheme.primary
        today -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier.aspectRatio(1f).padding(2.dp).clip(RoundedCornerShape(12.dp))
            .background(bg).clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(day.toPersianDigits(), fontSize = 12.sp, color = if (enabled) fg else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f), fontWeight = if (selected || today) FontWeight.Bold else FontWeight.Normal)
        Box(Modifier.padding(top = 2.dp).size(4.dp).background(if (hasReport) (if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary) else Color.Transparent, CircleShape))
    }
}

@Composable
private fun SummaryCard(totalStudy: Int, totalClasses: Int, studyCount: Int, classCount: Int) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("خلاصه عملکرد روز", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                SummaryTile(title = "مجموع مطالعه", value = formatMinutes(totalStudy), detail = "${studyCount.toPersianDigits()} فعالیت", modifier = Modifier.weight(1f))
                SummaryTile(title = "مجموع کلاس", value = formatMinutes(totalClasses), detail = "${classCount.toPersianDigits()} کلاس", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryTile(title: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(17.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(detail, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f), modifier = Modifier.size(39.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyCard(text: String, hint: String) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))) {
        Column(Modifier.fillMaxWidth().padding(17.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(hint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun StudyEntryCard(entry: StudyEntry, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.subject, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(if (entry.mode == "TEST") "مطالعه تستی" else "مطالعه تشریحی", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
            }
            if (entry.description.isNotBlank()) Text(entry.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (entry.manualDurationMinutes == null) {
                    Text("${formatClock(entry.startMinute)} تا ${formatClock(entry.endMinute)}", fontSize = 11.sp)
                    Text(formatMinutes(entry.durationMinutes), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                } else {
                    Text("مدت مطالعه", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMinutes(entry.durationMinutes), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
            if (entry.mode == "TEST" && entry.testCount != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text("${entry.testCount.toPersianDigits()} تست حل‌شده", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassEntryCard(entry: ClassEntry, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("${formatClock(entry.startMinute)} تا ${formatClock(entry.endMinute)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatMinutes(entry.durationMinutes), fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun SettingsScreen(
    palette: GhaamPalette,
    darkMode: Boolean,
    onBack: () -> Unit,
    onSelectPalette: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("شخصی‌سازی گام", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowForward, contentDescription = "بازگشت") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Card(shape = RoundedCornerShape(23.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(9.dp))
                        Text("رنگ و ظاهر برنامه", fontWeight = FontWeight.Bold)
                    }
                    Text("ظاهر گام را مطابق سلیقه‌ات انتخاب کن. تغییر تم روی گزارش‌های ذخیره‌شده اثری ندارد.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("حالت نمایش", fontWeight = FontWeight.Bold)
            GhaamSegmentedSelector(
                options = listOf("روشن" to "LIGHT", "تاریک" to "DARK"),
                selectedValue = if (darkMode) "DARK" else "LIGHT",
                onValueSelected = { onDarkModeChange(it == "DARK") }
            )
            Text("پالت رنگی", fontWeight = FontWeight.Bold)
            GhaamPalettes.all.forEach { option ->
                PaletteOption(
                    palette = option,
                    selected = palette.id == option.id,
                    darkMode = darkMode,
                    onClick = { onSelectPalette(option.id) }
                )
            }
            Text("گام · گزارش امروز من", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}

@Composable
private fun GhaamSegmentedSelector(
    options: List<Pair<String, String>>,
    selectedValue: String,
    onValueSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, (label, value) ->
            val selected = value == selectedValue
            val segmentShape = when (index) {
                0 -> RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
                options.lastIndex -> RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
                else -> RectangleShape
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(segmentShape)
                    .clickable { onValueSelected(value) },
                shape = segmentShape,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(label, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun PaletteOption(palette: GhaamPalette, selected: Boolean, darkMode: Boolean, onClick: () -> Unit) {
    val swatches = palette.samples
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(palette.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(if (darkMode) "نسخه تاریک" else "نسخه روشن", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                swatches.forEach { swatch -> Box(Modifier.size(24.dp).clip(CircleShape).background(swatch)) }
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.Check, contentDescription = "انتخاب شده", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun StudyEntryForm(
    existing: StudyEntry?,
    selectedDay: Long,
    onCancel: () -> Unit,
    onSave: (StudyEntry) -> Unit
) {
    var subject by remember(existing?.id) { mutableStateOf(existing?.subject.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var mode by remember(existing?.id) { mutableStateOf(existing?.mode ?: "TEST") }
    var testCount by remember(existing?.id) { mutableStateOf(existing?.testCount?.toString().orEmpty()) }
    var manualDuration by remember(existing?.id) { mutableStateOf(existing?.manualDurationMinutes != null) }
    var startMinute by remember(existing?.id) { mutableStateOf(existing?.startMinute ?: 9 * 60) }
    var endMinute by remember(existing?.id) { mutableStateOf(existing?.endMinute ?: 10 * 60) }
    var durationHours by remember(existing?.id) {
        mutableStateOf(existing?.manualDurationMinutes?.div(60)?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var durationRemainder by remember(existing?.id) {
        mutableStateOf(existing?.manualDurationMinutes?.rem(60)?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(if (existing == null) "افزودن فعالیت مطالعاتی" else "ویرایش فعالیت", fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text(JalaliDateUtils.fullDate(selectedDay), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        OutlinedTextField(value = subject, onValueChange = { subject = it; error = null }, label = { Text("نام درس") }, placeholder = { Text("مثلاً ریاضی") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات و مباحث مطالعه‌شده") }, placeholder = { Text("مثلاً فصل دوم، تابع و تست‌های ترکیبی") }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4)
        Text("نوع مطالعه", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        GhaamSegmentedSelector(
            options = listOf("تستی" to "TEST", "تشریحی" to "WRITTEN"),
            selectedValue = mode,
            onValueSelected = { mode = it }
        )
        AnimatedVisibility(visible = mode == "TEST") {
            OutlinedTextField(
                value = testCount,
                onValueChange = { value -> testCount = value.toAsciiDigits().filter(Char::isDigit).take(6) },
                label = { Text("تعداد تست حل‌شده") },
                placeholder = { Text("مثلاً ۴۰") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        Text("نحوه ثبت زمان مطالعه", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        GhaamSegmentedSelector(
            options = listOf("از ساعت تا ساعت" to "RANGE", "مدت مطالعه" to "DURATION"),
            selectedValue = if (manualDuration) "DURATION" else "RANGE",
            onValueSelected = { manualDuration = it == "DURATION"; error = null }
        )
        if (manualDuration) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(
                    value = durationHours,
                    onValueChange = { durationHours = it.toAsciiDigits().filter(Char::isDigit).take(2); error = null },
                    label = { Text("ساعت") },
                    placeholder = { Text("مثلاً ۳") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = durationRemainder,
                    onValueChange = { durationRemainder = it.toAsciiDigits().filter(Char::isDigit).take(2); error = null },
                    label = { Text("دقیقه") },
                    placeholder = { Text("مثلاً ۳۰") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            val enteredMinutes = (durationHours.toIntOrNull() ?: 0) * 60 + (durationRemainder.toIntOrNull() ?: 0)
            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("مدت مطالعه", fontSize = 12.sp)
                    Text(if (enteredMinutes > 0) formatMinutes(enteredMinutes) else "هنوز وارد نشده", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                TimeField("شروع", startMinute, Modifier.weight(1f)) { startMinute = it }
                TimeField("پایان", endMinute, Modifier.weight(1f)) { endMinute = it }
            }
            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("مدت محاسبه‌شده", fontSize = 12.sp)
                    Text(formatMinutes((endMinute - startMinute + 1440) % 1440), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("انصراف") }
            Button(
                onClick = {
                    val hours = durationHours.toIntOrNull() ?: 0
                    val minutes = durationRemainder.toIntOrNull() ?: 0
                    val totalManualMinutes = hours * 60 + minutes
                    when {
                        subject.isBlank() -> error = "نام درس را وارد کن."
                        mode == "TEST" && testCount.isBlank() -> error = "تعداد تست را وارد کن؛ اگر تستی حل نکردی، عدد صفر را بنویس."
                        manualDuration && minutes !in 0..59 -> error = "دقیقه باید بین صفر تا ۵۹ باشد."
                        manualDuration && totalManualMinutes <= 0 -> error = "مدت مطالعه را وارد کن."
                        manualDuration && totalManualMinutes > 1440 -> error = "مدت مطالعه نمی‌تواند بیشتر از ۲۴ ساعت باشد."
                        !manualDuration && (endMinute - startMinute + 1440) % 1440 == 0 -> error = "ساعت شروع و پایان نباید یکسان باشد."
                        else -> onSave(
                            StudyEntry(
                                id = existing?.id ?: 0,
                                dateEpochDay = selectedDay,
                                subject = subject.trim(),
                                description = description.trim(),
                                mode = mode,
                                testCount = if (mode == "TEST") testCount.toIntOrNull() ?: 0 else null,
                                startMinute = if (manualDuration) 0 else startMinute,
                                endMinute = if (manualDuration) 0 else endMinute,
                                manualDurationMinutes = if (manualDuration) totalManualMinutes else null,
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                }, modifier = Modifier.weight(1f)
            ) { Text("ذخیره فعالیت") }
        }
    }
}

@Composable
private fun ClassEntryForm(
    existing: ClassEntry?,
    selectedDay: Long,
    onCancel: () -> Unit,
    onSave: (ClassEntry) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var startMinute by remember(existing?.id) { mutableStateOf(existing?.startMinute ?: 16 * 60) }
    var endMinute by remember(existing?.id) { mutableStateOf(existing?.endMinute ?: 18 * 60) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Text(if (existing == null) "افزودن کلاس" else "ویرایش کلاس", fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text(JalaliDateUtils.fullDate(selectedDay), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("نام کلاس یا درس") }, placeholder = { Text("مثلاً کلاس فیزیک") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Text("زمان برگزاری", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            TimeField("شروع", startMinute, Modifier.weight(1f)) { startMinute = it }
            TimeField("پایان", endMinute, Modifier.weight(1f)) { endMinute = it }
        }
        Surface(color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("مدت حضور در کلاس", fontSize = 12.sp)
                Text(formatMinutes((endMinute - startMinute + 1440) % 1440), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("انصراف") }
            Button(
                onClick = {
                    when {
                        name.isBlank() -> error = "نام کلاس را وارد کن."
                        (endMinute - startMinute + 1440) % 1440 == 0 -> error = "ساعت شروع و پایان نباید یکسان باشد."
                        else -> onSave(
                            ClassEntry(
                                id = existing?.id ?: 0,
                                dateEpochDay = selectedDay,
                                name = name.trim(),
                                startMinute = startMinute,
                                endMinute = endMinute,
                                createdAt = existing?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                }, modifier = Modifier.weight(1f)
            ) { Text("ذخیره کلاس") }
        }
    }
}

@Composable
private fun TimeField(label: String, minute: Int, modifier: Modifier = Modifier, onTimeChange: (Int) -> Unit) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.clickable {
            TimePickerDialog(
                context,
                { _, hour, min -> onTimeChange(hour * 60 + min) },
                minute / 60,
                minute % 60,
                true
            ).show()
        },
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(7.dp))
                Text(formatClock(minute), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
