package com.system.app

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar

private fun nowMinH(): Int {
    val c = Calendar.getInstance()
    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}

private fun statusOfH(q: Quest, nowM: Int, today: LocalDate): QStatus = when {
    !q.appliesOn(today) -> QStatus.OFF
    q.lastDoneDay == today.toEpochDay() -> QStatus.CLEARED
    nowM < q.hour * 60 + q.minute -> QStatus.UPCOMING
    nowM < q.endHour * 60 + q.endMinute -> QStatus.ACTIVE
    else -> QStatus.OVERDUE
}

private fun toneOf(st: QStatus): Color = when (st) {
    QStatus.ACTIVE -> SysBlue
    QStatus.CLEARED -> ThHi
    QStatus.OVERDUE -> SysRed
    QStatus.UPCOMING -> ThSoft
    QStatus.OFF -> ThDim
}

private fun labelOf(st: QStatus): String = when (st) {
    QStatus.ACTIVE -> "ACTIVE"
    QStatus.CLEARED -> "CLEARED"
    QStatus.OVERDUE -> "OVERDUE"
    QStatus.UPCOMING -> "UPCOMING"
    QStatus.OFF -> "NOT TODAY"
}

@Composable
private fun QuestCard(
    q: Quest,
    st: QStatus,
    goals: List<Goal>,
    todayDay: Long,
    onOpen: () -> Unit,
    onComplete: () -> Unit
) {
    val tone = toneOf(st)
    val doneGoals = goals.count { it.doneOn(todayDay) }
    val time = "${fmt12(q.hour, q.minute)} - ${fmt12(q.endHour, q.endMinute)}"
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .background(ThPanel)
            .dashedBorder(tone.copy(alpha = 0.75f))
            .clickable { onOpen() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                q.title, color = if (st == QStatus.OFF) ThDim else Color.White,
                fontSize = 16.sp, fontWeight = FontWeight.Medium, style = GlowStyle
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (goals.isEmpty()) "Quest  •  $time" else "${goals.size} Tasks  •  $time",
                color = ThDim, fontSize = 12.sp
            )
            Text(
                "${labelOf(st)}  •  +${q.xpReward()} XP" +
                    if (q.failStreak > 0) "  •  FAILS ${q.failStreak}" else "",
                color = tone, fontSize = 10.sp, letterSpacing = 1.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        if (goals.isEmpty()) {
            if (st == QStatus.ACTIVE) {
                Box(
                    Modifier.size(44.dp).border(2.dp, ThHi).clickable { onComplete() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✅", fontSize = 20.sp)
                }
            } else {
                Text(
                    if (st == QStatus.CLEARED) "[1 / 1]" else "[0 / 1]",
                    color = tone, fontSize = 14.sp, fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.width(8.dp))
                CheckSquare(st == QStatus.CLEARED, tone)
            }
        } else {
            val shown = if (st == QStatus.CLEARED) goals.size else doneGoals
            Text(
                "[$shown / ${goals.size}]", color = tone, fontSize = 14.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.width(8.dp))
            CheckSquare(st == QStatus.CLEARED, tone)
        }
    }
}

@Composable
private fun InfoGoalRow(
    icon: String,
    name: String,
    xp: String,
    counter: String,
    done: Boolean,
    active: Boolean,
    canLog: Boolean,
    doneLabel: String,
    onLog: () -> Unit,
    onDone: () -> Unit
) {
    val tone = if (done) ThHi else Color.White
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = tone, fontSize = 15.sp, style = GlowStyle)
                Text(xp, color = ThDim, fontSize = 10.sp, letterSpacing = 1.sp)
            }
            Text(counter, color = tone, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.width(10.dp))
            CheckSquare(done, tone)
        }
        if (active && !done) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canLog) SysBtn("[ + LOG ]", modifier = Modifier.weight(1f)) { onLog() }
                SysBtn(doneLabel, ThHi, Modifier.weight(1f)) { onDone() }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(SysBlue.copy(alpha = 0.2f)))
    }
}

// Quest Info window (like the reference): quest line, GOAL list, WARNING.
@Composable
private fun QuestInfoPopup(
    q: Quest,
    st: QStatus,
    goals: List<Goal>,
    today: Long,
    onClose: () -> Unit,
    onComplete: () -> Unit,
    onLog: (Goal) -> Unit,
    onGoalDone: (Goal) -> Unit
) {
    val gx = q.goalXp(goals)
    val line = when (st) {
        QStatus.ACTIVE -> "[Daily Quest: ${q.title} has Arrived.]"
        QStatus.UPCOMING -> "[Daily Quest: ${q.title} starts at ${fmt12(q.hour, q.minute)}.]"
        QStatus.OVERDUE -> "[Daily Quest: ${q.title} has Expired.]"
        QStatus.CLEARED -> "[Daily Quest: ${q.title} Completed.]"
        QStatus.OFF -> "[Daily Quest: ${q.title} is not scheduled today.]"
    }
    Modal({ onClose() }) {
        NeonWindow(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { QuestInfoHeader("QUEST INFO") }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(40.dp).border(1.dp, ThSoft.copy(alpha = 0.6f)).clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", color = ThSoft, fontSize = 16.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                line, color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(), style = GlowStyle
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "GOAL", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(), style = GlowStyle
            )
            if (goals.isEmpty()) {
                InfoGoalRow(
                    icon = goalIcon(q.title),
                    name = q.title,
                    xp = "+${q.xpReward()} XP",
                    counter = if (st == QStatus.CLEARED) "[1 / 1]" else "[0 / 1]",
                    done = st == QStatus.CLEARED,
                    active = st == QStatus.ACTIVE,
                    canLog = false,
                    doneLabel = "✅  MARK COMPLETE",
                    onLog = {},
                    onDone = onComplete
                )
            } else {
                goals.forEach { g ->
                    val prog = g.progressOn(today)
                    val done = g.doneOn(today)
                    InfoGoalRow(
                        icon = goalIcon(g.name),
                        name = g.name,
                        xp = "+${gx[g.id] ?: 0} XP",
                        counter = "[$prog / ${g.target}${g.unitSuffix()}]",
                        done = done,
                        active = st == QStatus.ACTIVE,
                        canLog = prog < g.target,
                        doneLabel = "✅  DONE",
                        onLog = { onLog(g) },
                        onDone = { onGoalDone(g) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "${q.scheduleLabel()}  •  ${fmt12(q.hour, q.minute)} - ${fmt12(q.endHour, q.endMinute)}  •  ${q.stat}  •  +${q.xpReward()} XP  •  FAILS ${q.failStreak}",
                color = ThDim, fontSize = 11.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            Text(
                buildAnnotatedString {
                    append("WARNING: Failure to complete the daily quest will result in an appropriate ")
                    withStyle(SpanStyle(color = SysRed, fontWeight = FontWeight.Bold)) { append("penalty") }
                    append(".")
                },
                color = ThSoft, fontSize = 13.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            SysBtn("[ CLOSE ]", ThDim, Modifier.fillMaxWidth()) { onClose() }
        }
    }
}

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val dao = remember { AppDb.get(ctx).dao() }
    val quests by dao.all().collectAsState(initial = emptyList())
    val allGoals by dao.allGoals().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    LaunchedEffect(quests) { quests.forEach { AlarmScheduler.schedule(ctx, it) } }

    var page by remember { mutableStateOf("HOME") }
    var adding by remember { mutableStateOf(false) }
    var pickEdit by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Quest?>(null) }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    var statusOpen by remember { mutableStateOf(false) }
    var profileOpen by remember { mutableStateOf(false) }
    var themeOpen by remember { mutableStateOf(false) }
    var infoId by remember { mutableStateOf<Long?>(null) }
    var photoVersion by remember { mutableIntStateOf(0) }
    var logFor by remember { mutableStateOf<Pair<Quest, Goal>?>(null) }
    var nowM by remember { mutableIntStateOf(nowMinH()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowM = nowMinH()
            delay(10_000)
        }
    }
    val today = LocalDate.now()
    val todayDay = today.toEpochDay()

    BackHandler(enabled = page == "SETTINGS") { page = "HOME" }
    BackHandler(enabled = infoId != null) { infoId = null }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            if (ProfileStore.saveFrom(ctx, uri)) {
                photoVersion++
                SysPopup.post(ctx, "NOTIFICATION", "[Profile photo updated.]", 0, null)
            } else {
                SysPopup.post(ctx, "NOTIFICATION", "Could not load that photo.", 2, null)
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                if (Backup.export(ctx, uri)) {
                    SysPopup.post(ctx, "NOTIFICATION", "[Backup exported.]", 1, null)
                } else {
                    SysPopup.post(ctx, "NOTIFICATION", "Export failed. Try again.", 2, null)
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) importUri = uri }

    // Marks a quest (without goals) as completed.
    fun completeQuest(q: Quest) {
        scope.launch {
            val day = LocalDate.now().toEpochDay()
            val fresh = dao.byId(q.id) ?: return@launch
            if (fresh.lastDoneDay == day) return@launch
            dao.markDone(q.id, day)
            Rewards.gain(ctx, q.xpReward(), q.stat, 1, "Quest cleared: ${q.title}")
        }
    }

    // Marks one goal as completed; the quest is cleared when all goals are done.
    fun completeGoal(q: Quest, g: Goal) {
        scope.launch {
            val day = LocalDate.now().toEpochDay()
            val list = dao.goalsFor(q.id)
            val cur = list.firstOrNull { it.id == g.id } ?: return@launch
            if (cur.doneOn(day)) return@launch
            dao.setProgress(cur.id, cur.target, day)
            dao.markGoalDone(cur.id, day)
            val all = list.map {
                if (it.id == cur.id) it.copy(progress = it.target, progressDay = day, doneDay = day) else it
            }
            val gxp = q.goalXp(all)[cur.id] ?: 0
            if (all.all { it.doneOn(day) }) {
                dao.markDone(q.id, day)
                Rewards.gain(ctx, gxp, q.stat, 1, "Quest cleared: ${q.title}\nAll goals complete.")
            } else {
                Rewards.gain(ctx, gxp, "", 0, "Goal complete: ${cur.name}")
            }
        }
    }

    fun insertQuest(d: QuestDraft) {
        scope.launch {
            val qid = dao.insert(
                Quest(
                    title = d.title, hour = d.sh, minute = d.sm, endHour = d.eh, endMinute = d.em,
                    stat = d.stat, repeatType = d.rtype, daysMask = d.mask, dateDay = d.dateDay
                )
            )
            d.goals.forEach { g ->
                dao.insertGoal(Goal(questId = qid, name = g.name, target = g.target, unit = g.unit))
            }
        }
        SysPopup.post(ctx, "NOTIFICATION", "[Quest registered: ${d.title}]", 0, null)
    }

    fun saveEdit(q: Quest, d: QuestDraft) {
        scope.launch {
            dao.updateQuest(q.id, d.title, d.sh, d.sm, d.eh, d.em, d.stat, d.rtype, d.mask, d.dateDay)
            val existing = dao.goalsFor(q.id)
            val keep = d.goals.filter { it.id != 0L }.map { it.id }.toSet()
            existing.filter { it.id !in keep }.forEach { dao.deleteGoal(it.id) }
            d.goals.forEach { g ->
                if (g.id == 0L) {
                    dao.insertGoal(Goal(questId = q.id, name = g.name, target = g.target, unit = g.unit))
                } else {
                    dao.updateGoal(g.id, g.name, g.target, g.unit)
                }
            }
            // If every remaining goal is already done today, the quest counts as cleared.
            val day = LocalDate.now().toEpochDay()
            val now = dao.goalsFor(q.id)
            val fresh = dao.byId(q.id)
            if (fresh != null && now.isNotEmpty() && fresh.lastDoneDay != day && now.all { it.doneOn(day) }) {
                dao.markDone(q.id, day)
            }
        }
        SysPopup.post(ctx, "NOTIFICATION", "[Quest updated: ${d.title}]", 0, null)
    }

    val statuses = quests.associate { it.id to statusOfH(it, nowM, today) }
    val plan = quests.filter {
        val s = statuses[it.id]
        s == QStatus.ACTIVE || s == QStatus.UPCOMING || s == QStatus.OVERDUE
    }
    val doneList = quests.filter { statuses[it.id] == QStatus.CLEARED }
    val offList = quests.filter { statuses[it.id] == QStatus.OFF }

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(ThBgTop, ThBgBottom)))
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (page == "HOME") {
                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BoltLogo(32.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "DAILY QUESTS", color = Color.White, fontSize = 24.sp,
                                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.sp, style = GlowStyle
                                )
                                Text(
                                    "Complete these daily goals to build your level and rank",
                                    color = ThDim, fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        StatsStrip { statusOpen = true }
                        LazyColumn(
                            Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            if (quests.isEmpty()) {
                                item(key = "empty") {
                                    Box(
                                        Modifier.fillParentMaxWidth().height(260.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "[No quests registered.]\nTap + to register a quest.",
                                            color = ThDim, fontSize = 14.sp, textAlign = TextAlign.Center,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            } else {
                                if (plan.isNotEmpty()) {
                                    item(key = "h_plan") { SectionHeader("PLAN", plan.size) }
                                    items(plan, key = { it.id }) { q ->
                                        QuestCard(
                                            q, statuses[q.id] ?: QStatus.OFF,
                                            allGoals.filter { it.questId == q.id }, todayDay,
                                            onOpen = { infoId = q.id },
                                            onComplete = { completeQuest(q) }
                                        )
                                    }
                                }
                                if (doneList.isNotEmpty()) {
                                    item(key = "h_done") { SectionHeader("COMPLETED", doneList.size) }
                                    items(doneList, key = { it.id }) { q ->
                                        QuestCard(
                                            q, statuses[q.id] ?: QStatus.OFF,
                                            allGoals.filter { it.questId == q.id }, todayDay,
                                            onOpen = { infoId = q.id },
                                            onComplete = { completeQuest(q) }
                                        )
                                    }
                                }
                                if (offList.isNotEmpty()) {
                                    item(key = "h_off") { SectionHeader("NOT TODAY", offList.size) }
                                    items(offList, key = { it.id }) { q ->
                                        QuestCard(
                                            q, statuses[q.id] ?: QStatus.OFF,
                                            allGoals.filter { it.questId == q.id }, todayDay,
                                            onOpen = { infoId = q.id },
                                            onComplete = { completeQuest(q) }
                                        )
                                    }
                                }
                            }
                            item(key = "warn") {
                                Text(
                                    buildAnnotatedString {
                                        append("WARNING: Failure to complete the daily quest will result in an appropriate ")
                                        withStyle(SpanStyle(color = SysRed, fontWeight = FontWeight.Bold)) { append("penalty") }
                                        append(".")
                                    },
                                    color = ThSoft, fontSize = 12.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp)
                                )
                            }
                        }
                    }
                } else {
                    SettingsScreen(
                        onEditQuest = { pickEdit = true },
                        onExport = { exportLauncher.launch("system-backup-${LocalDate.now()}.json") },
                        onImport = { importLauncher.launch(arrayOf("*/*")) },
                        onStatus = { statusOpen = true },
                        onProfile = { profileOpen = true },
                        onTheme = { themeOpen = true }
                    )
                }
            }
            BottomNav(
                current = page,
                photoVersion = photoVersion,
                onHome = { page = "HOME" },
                onStatus = { statusOpen = true },
                onAdd = { adding = true },
                onSettings = { page = "SETTINGS" },
                onProfile = { profileOpen = true }
            )
        }

        val iq = infoId?.let { id -> quests.firstOrNull { it.id == id } }
        if (iq != null) {
            QuestInfoPopup(
                q = iq,
                st = statusOfH(iq, nowM, today),
                goals = allGoals.filter { it.questId == iq.id }.sortedBy { it.id },
                today = todayDay,
                onClose = { infoId = null },
                onComplete = { completeQuest(iq) },
                onLog = { g -> logFor = iq to g },
                onGoalDone = { g -> completeGoal(iq, g) }
            )
        }
        if (pickEdit) {
            Modal({ pickEdit = false }) {
                PopupFrame("EDIT QUEST") {
                    if (quests.isEmpty()) {
                        Text(
                            "No quests to edit.", color = ThDim, fontSize = 14.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Text(
                            "Select a quest to edit.", color = ThSoft, fontSize = 13.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        quests.forEach { q ->
                            SysBtn(
                                "${q.title}  •  ${fmt12(q.hour, q.minute)}",
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pickEdit = false
                                editing = q
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    SysBtn("[ CLOSE ]", ThDim, Modifier.fillMaxWidth()) { pickEdit = false }
                }
            }
        }
        if (statusOpen) {
            Modal({ statusOpen = false }) {
                PopupFrame("STATUS") {
                    StatusPopupContent()
                    Spacer(Modifier.height(16.dp))
                    SysBtn("[ OK ]", modifier = Modifier.fillMaxWidth()) { statusOpen = false }
                }
            }
        }
        if (profileOpen) {
            Modal({ profileOpen = false }) {
                PopupFrame("PROFILE") {
                    ProfileContent(
                        photoVersion = photoVersion,
                        onChange = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClose = { profileOpen = false }
                    )
                }
            }
        }
        if (themeOpen) {
            Modal({ themeOpen = false }) {
                PopupFrame("THEME & COLORS") {
                    Text(
                        "Colours change automatically as your level grows.",
                        color = ThSoft, fontSize = 13.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    listOf(
                        Triple("LEVEL 1 - 29", "Blue", Color(0xFF3FA9FF)),
                        Triple("LEVEL 30 - 59", "Purple", Color(0xFFA55CFF)),
                        Triple("LEVEL 60+", "Red", Color(0xFFFF4D5E))
                    ).forEach { (range, name, c) ->
                        val current = name == themeName()
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                .border(if (current) 2.dp else 1.dp, if (current) c else ThDim.copy(alpha = 0.5f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(24.dp).background(c))
                            Spacer(Modifier.width(12.dp))
                            Text(range, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(
                                if (current) "$name  •  NOW" else name,
                                color = if (current) c else ThDim, fontSize = 13.sp, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Your level: ${Th.level}", color = ThHi, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    SysBtn("[ CLOSE ]", ThDim, Modifier.fillMaxWidth()) { themeOpen = false }
                }
            }
        }
        val lf = logFor
        if (lf != null) {
            Modal(null) {
                LogGoalPopup(lf.second, todayDay, { add ->
                    val lq = lf.first
                    val lg = lf.second
                    scope.launch {
                        val day = LocalDate.now().toEpochDay()
                        val np = minOf(lg.target, lg.progressOn(day) + add)
                        dao.setProgress(lg.id, np, day)
                        logFor = null
                        if (np >= lg.target) completeGoal(lq, lg)
                    }
                }) { logFor = null }
            }
        }
        val iu = importUri
        if (iu != null) {
            Modal(null) {
                PopupFrame("IMPORT DATA") {
                    Text(
                        "This replaces ALL current quests, goals, XP, level and profile photo with the backup file.",
                        color = SysRed, fontSize = 14.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(), style = GlowStyle
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SysBtn("[ CANCEL ]", ThDim, Modifier.weight(1f)) { importUri = null }
                        SysBtn("[ IMPORT ]", SysRed, Modifier.weight(1f)) {
                            importUri = null
                            scope.launch {
                                val err = Backup.import(ctx, iu)
                                if (err == null) {
                                    photoVersion++
                                    SysPopup.post(ctx, "NOTIFICATION", "[Backup imported.]", 1, null)
                                } else {
                                    SysPopup.post(ctx, "NOTIFICATION", err, 2, null)
                                }
                            }
                        }
                    }
                }
            }
        }
        val eq = editing
        if (eq != null) {
            QuestForm(
                heading = "EDIT QUEST",
                saveLabel = "[ SAVE ]",
                initial = eq,
                initialGoals = allGoals.filter { it.questId == eq.id },
                showPresets = false,
                onSave = { d ->
                    saveEdit(eq, d)
                    editing = null
                },
                onCancel = { editing = null }
            )
        }
        if (adding) {
            QuestForm(
                heading = "NEW QUEST",
                saveLabel = "[ REGISTER ]",
                initial = null,
                initialGoals = emptyList(),
                showPresets = true,
                onSave = { d ->
                    insertQuest(d)
                    adding = false
                },
                onCancel = { adding = false }
            )
        }
    }
}