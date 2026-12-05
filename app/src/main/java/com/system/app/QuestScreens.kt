package com.system.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar

// Theme-aware colours (they change with the player's level).
private val PanelBg: Color get() = ThPanel
private val Dim: Color get() = ThDim
private val Soft: Color get() = ThSoft
private val Cyan: Color get() = ThHi

enum class QStatus { UPCOMING, ACTIVE, CLEARED, OVERDUE, OFF }

// id = 0 means a new goal; otherwise it is an existing goal being edited.
data class GoalDraft(val name: String, val target: Int, val unit: String, val id: Long = 0)

class QuestDraft(
    val title: String,
    val sh: Int,
    val sm: Int,
    val eh: Int,
    val em: Int,
    val stat: String,
    val rtype: String,
    val mask: Int,
    val dateDay: Long,
    val goals: List<GoalDraft>
)

private class Preset(
    val label: String,
    val title: String,
    val stat: String,
    val sh: Int,
    val sm: Int,
    val eh: Int,
    val em: Int,
    val goals: List<GoalDraft>
)

private val PRESETS = listOf(
    Preset(
        "WORKOUT", "Strength Training", "STR", 6, 0, 8, 0,
        listOf(
            GoalDraft("Push-ups", 100, "reps"),
            GoalDraft("Sit-ups", 100, "reps"),
            GoalDraft("Squats", 100, "reps"),
            GoalDraft("Running", 10, "km")
        )
    ),
    Preset(
        "STUDY", "Study Session", "INT", 19, 0, 22, 0,
        listOf(
            GoalDraft("Study", 120, "min"),
            GoalDraft("Revision", 10, "pages"),
            GoalDraft("Solve problems", 20, "questions")
        )
    ),
    Preset("SLEEP", "Sleep On Time", "VIT", 22, 30, 23, 0, emptyList())
)

private fun nowMin(): Int {
    val c = Calendar.getInstance()
    return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
}

private fun statusOf(q: Quest, nowM: Int, today: LocalDate): QStatus = when {
    !q.appliesOn(today) -> QStatus.OFF
    q.lastDoneDay == today.toEpochDay() -> QStatus.CLEARED
    nowM < q.hour * 60 + q.minute -> QStatus.UPCOMING
    nowM < q.endHour * 60 + q.endMinute -> QStatus.ACTIVE
    else -> QStatus.OVERDUE
}

@Composable
fun SysBtn(
    text: String,
    color: Color = SysBlue,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier.border(2.dp, color).clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun TimeRow(label: String, value: String, tone: Color = SysBlue, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().border(1.dp, tone).clickable { onClick() }.padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = tone, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun SysField(
    value: String,
    hint: String,
    modifier: Modifier = Modifier,
    number: Boolean = false,
    onChange: (String) -> Unit
) {
    Box(modifier.border(1.dp, SysBlue).background(PanelBg).padding(12.dp)) {
        if (value.isEmpty()) Text(hint, color = Dim, fontSize = 14.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = FontFamily.Monospace),
            cursorBrush = SolidColor(SysBlue),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (number) KeyboardType.Number else KeyboardType.Text
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// Quest form used for both registering a new quest and editing an existing one.
@Composable
fun QuestForm(
    heading: String,
    saveLabel: String,
    initial: Quest?,
    initialGoals: List<Goal>,
    showPresets: Boolean,
    onSave: (QuestDraft) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var stat by remember { mutableStateOf(initial?.stat ?: "STR") }
    var rtype by remember { mutableStateOf(initial?.repeatType ?: "DAILY") }
    var mask by remember {
        mutableIntStateOf(if (initial != null && initial.repeatType == "DAYS") initial.daysMask else 0)
    }
    var date by remember {
        mutableStateOf(
            if (initial != null && initial.repeatType == "DATE") LocalDate.ofEpochDay(initial.dateDay)
            else LocalDate.now()
        )
    }
    var sh by remember { mutableIntStateOf(initial?.hour ?: 7) }
    var sm by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var eh by remember { mutableIntStateOf(initial?.endHour ?: 7) }
    var em by remember { mutableIntStateOf(initial?.endMinute ?: 30) }
    var picking by remember { mutableStateOf<String?>(null) }
    var pickingDate by remember { mutableStateOf(false) }
    val goals = remember {
        mutableStateListOf<GoalDraft>().apply {
            addAll(initialGoals.sortedBy { it.id }.map { GoalDraft(it.name, it.target, it.unit, it.id) })
        }
    }
    var gName by remember { mutableStateOf("") }
    var gTarget by remember { mutableStateOf("") }
    var gUnit by remember { mutableStateOf("reps") }
    var editIdx by remember { mutableIntStateOf(-1) }
    val validTime = eh * 60 + em > sh * 60 + sm
    val daysOk = rtype != "DAYS" || mask != 0
    val ok = title.isNotBlank() && validTime && daysOk
    val reward = ((eh * 60 + em) - (sh * 60 + sm)).coerceAtLeast(0) * XP_PER_MIN
    val goalOk = gName.isNotBlank() && (gTarget.toIntOrNull() ?: 0) > 0

    fun applyPreset(p: Preset) {
        title = p.title
        stat = p.stat
        sh = p.sh
        sm = p.sm
        eh = p.eh
        em = p.em
        rtype = "DAILY"
        goals.clear()
        goals.addAll(p.goals)
        editIdx = -1
    }

    Modal(null) {
        PopupFrame(heading) {
            Text(
                if (initial == null) "[New Quest: registration]" else "[Edit Quest: changes apply immediately]",
                color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            if (showPresets) {
                Text("PRESET  (optional)", color = SysBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PRESETS.forEach { p ->
                        Box(
                            Modifier.weight(1f).border(2.dp, Cyan)
                                .clickable { applyPreset(p) }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p.label, color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
            Box(Modifier.fillMaxWidth().border(1.dp, SysBlue).background(PanelBg).padding(14.dp)) {
                if (title.isEmpty()) Text("Quest name (e.g. Strength Training)", color = Dim, fontSize = 16.sp)
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp, fontFamily = FontFamily.Monospace),
                    cursorBrush = SolidColor(SysBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("TYPE", color = SysBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("STR", "INT", "VIT").forEach { s ->
                    SysBtn("[ $s ]", if (stat == s) SysBlue else Dim, Modifier.weight(1f)) { stat = s }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("STR: fitness  •  INT: study  •  VIT: habits", color = Dim, fontSize = 11.sp)

            Spacer(Modifier.height(16.dp))
            Text("GOALS  (optional)", color = SysBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Counters like Push-ups 100. No goals = one check for the whole quest." +
                    if (goals.isNotEmpty()) " Tap a goal to edit it." else "",
                color = Dim, fontSize = 11.sp
            )
            Spacer(Modifier.height(8.dp))
            goals.forEachIndexed { i, g ->
                Row(
                    Modifier.fillMaxWidth()
                        .border(1.dp, if (i == editIdx) SysBlue else Dim)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${g.name}  [0/${g.target}${if (g.unit == "reps") "" else " " + g.unit}]",
                        color = Color.White, fontSize = 14.sp,
                        modifier = Modifier.weight(1f).clickable {
                            gName = g.name
                            gTarget = g.target.toString()
                            gUnit = g.unit
                            editIdx = i
                        }.padding(vertical = 4.dp)
                    )
                    Text(
                        "✕", color = SysRed, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            goals.removeAt(i)
                            if (editIdx == i) {
                                editIdx = -1
                                gName = ""
                                gTarget = ""
                                gUnit = "reps"
                            } else if (editIdx > i) {
                                editIdx -= 1
                            }
                        }.padding(6.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            SysField(gName, "Goal name (e.g. Push-ups)") { gName = it }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SysField(gTarget, "Target", Modifier.weight(1f), number = true) {
                    gTarget = it.filter(Char::isDigit).take(5)
                }
                SysField(gUnit, "Unit (reps, km, min)", Modifier.weight(1f)) { gUnit = it }
            }
            Spacer(Modifier.height(6.dp))
            SysBtn(
                if (editIdx >= 0) "[ UPDATE GOAL ]" else "[ + ADD GOAL ]",
                if (goalOk) SysBlue else Dim, Modifier.fillMaxWidth()
            ) {
                if (goalOk) {
                    val unit = gUnit.trim().ifEmpty { "reps" }
                    if (editIdx >= 0) {
                        goals[editIdx] = GoalDraft(gName.trim(), gTarget.toInt(), unit, goals[editIdx].id)
                        editIdx = -1
                    } else {
                        goals.add(GoalDraft(gName.trim(), gTarget.toInt(), unit))
                    }
                    gName = ""
                    gTarget = ""
                    gUnit = "reps"
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("REPEAT", color = SysBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DAILY", "DAYS", "DATE").forEach { k ->
                    SysBtn("[ $k ]", if (rtype == k) SysBlue else Dim, Modifier.weight(1f)) { rtype = k }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("DAILY: every day  •  DAYS: pick weekdays  •  DATE: one date", color = Dim, fontSize = 11.sp)
            if (rtype == "DAYS") {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { i, d ->
                        val on = ((mask shr i) and 1) == 1
                        Box(
                            Modifier.weight(1f)
                                .border(1.dp, if (on) SysBlue else Dim)
                                .background(if (on) SysBlue.copy(alpha = 0.25f) else Color.Transparent)
                                .clickable { mask = mask xor (1 shl i) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                d, color = if (on) Color.White else Dim,
                                fontSize = 10.sp, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (mask == 0) {
                    Spacer(Modifier.height(4.dp))
                    Text("Pick at least one day.", color = SysRed, fontSize = 12.sp)
                }
            }
            if (rtype == "DATE") {
                Spacer(Modifier.height(10.dp))
                TimeRow("DATE", fmtDate(date), Cyan) { pickingDate = true }
            }

            Spacer(Modifier.height(16.dp))
            Text("TIME  (tap to change)", color = SysBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))
            TimeRow("START", fmt12(sh, sm)) { picking = "start" }
            Spacer(Modifier.height(8.dp))
            TimeRow("DEADLINE", fmt12(eh, em), SysRed) { picking = "end" }
            Spacer(Modifier.height(12.dp))
            Text(
                if (goals.isEmpty()) "REWARD: $reward XP  ($XP_PER_MIN XP per minute)"
                else "REWARD: $reward XP total  •  ${reward / goals.size} XP per goal",
                color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold
            )
            if (goals.isNotEmpty()) {
                Text(
                    "Each goal gives its XP when completed. If any goal is left by the deadline the quest fails, but XP already earned stays.",
                    color = Dim, fontSize = 11.sp
                )
            }
            if (!validTime) {
                Spacer(Modifier.height(6.dp))
                Text("Deadline must be after start time.", color = SysRed, fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "WARNING: Anything not completed by the deadline triggers the alarm.",
                color = SysRed, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SysBtn("[ CANCEL ]", Dim, Modifier.weight(1f)) { onCancel() }
                SysBtn(saveLabel, if (ok) SysBlue else Dim, Modifier.weight(1f)) {
                    if (ok) {
                        onSave(
                            QuestDraft(
                                title.trim(), sh, sm, eh, em, stat, rtype,
                                if (rtype == "DAYS") mask else 127,
                                if (rtype == "DATE") date.toEpochDay() else -1L,
                                goals.toList()
                            )
                        )
                    }
                }
            }
        }
    }
    if (pickingDate) {
        Modal(null) {
            DatePickerPopup(date, { d ->
                date = d
                pickingDate = false
            }) { pickingDate = false }
        }
    }
    val which = picking
    if (which != null) {
        Modal(null) {
            if (which == "start") {
                TimePickerPopup("START TIME", sh, sm, { h, m ->
                    sh = h
                    sm = m
                    picking = null
                }) { picking = null }
            } else {
                TimePickerPopup("DEADLINE", eh, em, { h, m ->
                    eh = h
                    em = m
                    picking = null
                }) { picking = null }
            }
        }
    }
}

// Popup to add reps / distance to a goal.
@Composable
fun LogGoalPopup(g: Goal, today: Long, onApply: (Int) -> Unit, onCancel: () -> Unit) {
    val cur = g.progressOn(today)
    val left = (g.target - cur).coerceAtLeast(1)
    var add by remember { mutableIntStateOf(minOf(10, left)) }
    PopupFrame("LOG PROGRESS") {
        Text(
            g.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), style = GlowStyle
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "[$cur/${g.target}${g.unitSuffix()}]", color = Soft, fontSize = 14.sp,
            fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Text("ADD", color = Soft, fontSize = 12.sp, letterSpacing = 3.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(
            "$add${g.unitSuffix()}", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), style = GlowStyle
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SysBtn("-10", modifier = Modifier.weight(1f)) { add = (add - 10).coerceAtLeast(1) }
            SysBtn("-1", modifier = Modifier.weight(1f)) { add = (add - 1).coerceAtLeast(1) }
            SysBtn("+1", modifier = Modifier.weight(1f)) { add = minOf(left, add + 1) }
            SysBtn("+10", modifier = Modifier.weight(1f)) { add = minOf(left, add + 10) }
        }
        Spacer(Modifier.height(6.dp))
        SysBtn("[ FILL TO TARGET ]", Cyan, Modifier.fillMaxWidth()) { add = left }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SysBtn("[ CANCEL ]", Dim, Modifier.weight(1f)) { onCancel() }
            SysBtn("[ APPLY ]", SysBlue, Modifier.weight(1f)) { onApply(add) }
        }
    }
}

@Composable
private fun GoalRow(
    g: Goal,
    xp: Int,
    today: Long,
    active: Boolean,
    onLog: () -> Unit,
    onDone: () -> Unit
) {
    val prog = g.progressOn(today)
    val done = g.doneOn(today)
    val tone = if (done) Cyan else Color.White
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(g.name, color = tone, fontSize = 15.sp, style = GlowStyle)
                Text("+$xp XP", color = Dim, fontSize = 10.sp, letterSpacing = 1.sp)
            }
            Text(
                "[$prog/${g.target}${g.unitSuffix()}]", color = tone, fontSize = 13.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(18.dp).border(2.dp, tone), contentAlignment = Alignment.Center) {
                if (done) Text("✓", color = tone, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (active && !done) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (prog < g.target) {
                    SysBtn("[ + LOG ]", modifier = Modifier.weight(1f)) { onLog() }
                }
                SysBtn("✅  DONE", Cyan, Modifier.weight(1f)) { onDone() }
            }
        }
    }
}

@Composable
fun QuestRow(
    q: Quest,
    st: QStatus,
    goals: List<Goal>,
    today: Long,
    onComplete: () -> Unit,
    onLog: (Goal) -> Unit,
    onGoalDone: (Goal) -> Unit
) {
    val tone = when (st) {
        QStatus.ACTIVE -> SysBlue
        QStatus.CLEARED -> Cyan
        QStatus.OVERDUE -> SysRed
        QStatus.UPCOMING -> Soft
        QStatus.OFF -> Dim
    }
    val label = when (st) {
        QStatus.ACTIVE -> "ACTIVE"
        QStatus.CLEARED -> "CLEARED"
        QStatus.OVERDUE -> "OVERDUE"
        QStatus.UPCOMING -> "UPCOMING"
        QStatus.OFF -> "NOT TODAY"
    }
    val gx = q.goalXp(goals)
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    q.title, color = if (st == QStatus.OFF) Dim else Color.White,
                    fontSize = 17.sp, style = GlowStyle
                )
                Text(
                    "[" + fmt12(q.hour, q.minute) + " - " + fmt12(q.endHour, q.endMinute) + "]",
                    color = Soft, fontSize = 12.sp, fontFamily = FontFamily.Monospace
                )
            }
            if (goals.isEmpty()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    if (st == QStatus.CLEARED) "[1/1]" else "[0/1]",
                    color = tone, fontSize = 15.sp, fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(20.dp).border(2.dp, tone), contentAlignment = Alignment.Center) {
                    if (st == QStatus.CLEARED) Text("✓", color = tone, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (goals.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "GOAL", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline, letterSpacing = 2.sp, style = GlowStyle
            )
            goals.forEach { g ->
                GoalRow(g, gx[g.id] ?: 0, today, st == QStatus.ACTIVE, { onLog(g) }, { onGoalDone(g) })
            }
            Spacer(Modifier.height(8.dp))
        } else {
            Spacer(Modifier.height(4.dp))
        }
        Text(
            "${q.scheduleLabel()}  •  ${q.stat}  •  $label  •  FAILS ${q.failStreak}  •  +${q.xpReward()} XP",
            color = tone, fontSize = 10.sp, letterSpacing = 1.sp
        )
        if (goals.isEmpty() && st == QStatus.ACTIVE) {
            Spacer(Modifier.height(8.dp))
            SysBtn("✅  MARK COMPLETE", Cyan, Modifier.fillMaxWidth()) { onComplete() }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(SysBlue.copy(alpha = 0.25f)))
}

@Composable
fun QuestHome() {
    val ctx = LocalContext.current
    val dao = remember { AppDb.get(ctx).dao() }
    val quests by dao.all().collectAsState(initial = emptyList())
    val allGoals by dao.allGoals().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    LaunchedEffect(quests) { quests.forEach { AlarmScheduler.schedule(ctx, it) } }
    var adding by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var pickEdit by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Quest?>(null) }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    var statusOpen by remember { mutableStateOf(false) }
    var profileOpen by remember { mutableStateOf(false) }
    var photoVersion by remember { mutableIntStateOf(0) }
    var logFor by remember { mutableStateOf<Pair<Quest, Goal>?>(null) }
    var nowM by remember { mutableIntStateOf(nowMin()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowM = nowMin()
            delay(10_000)
        }
    }
    val today = LocalDate.now()
    val todayDay = today.toEpochDay()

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

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(ThBgTop, ThBgBottom)))
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            TopBar(
                photoVersion = photoVersion,
                onMenu = { settingsOpen = true },
                onStatus = { statusOpen = true },
                onProfile = { profileOpen = true }
            )
            Spacer(Modifier.height(12.dp))
            SysFrame(Modifier.weight(1f).fillMaxWidth()) {
                QuestInfoHeader("QUEST INFO")
                Spacer(Modifier.height(14.dp))
                Text(
                    if (quests.isEmpty()) "[No quests registered.]" else "[Daily Quests have arrived.]",
                    color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(), style = GlowStyle
                )
                Spacer(Modifier.height(4.dp))
                if (quests.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Register a quest to begin.", color = Dim, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                    }
                } else {
                    LazyColumn(Modifier.weight(1f)) {
                        items(quests, key = { it.id }) { q ->
                            QuestRow(
                                q = q,
                                st = statusOf(q, nowM, today),
                                goals = allGoals.filter { it.questId == q.id }.sortedBy { it.id },
                                today = todayDay,
                                onComplete = { completeQuest(q) },
                                onLog = { g -> logFor = q to g },
                                onGoalDone = { g -> completeGoal(q, g) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "WARNING: Failure to complete the daily quest will result in an appropriate penalty.",
                    color = Ice, fontSize = 12.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(12.dp))
            SysBtn("[ + NEW QUEST ]", modifier = Modifier.fillMaxWidth()) { adding = true }
        }

        if (settingsOpen) {
            Modal({ settingsOpen = false }) {
                PopupFrame("SETTINGS") {
                    SysBtn("[ EDIT QUEST ]", modifier = Modifier.fillMaxWidth()) {
                        settingsOpen = false
                        pickEdit = true
                    }
                    Spacer(Modifier.height(10.dp))
                    SysBtn("[ EXPORT DATA ]", modifier = Modifier.fillMaxWidth()) {
                        settingsOpen = false
                        exportLauncher.launch("system-backup-${LocalDate.now()}.json")
                    }
                    Spacer(Modifier.height(10.dp))
                    SysBtn("[ IMPORT DATA ]", modifier = Modifier.fillMaxWidth()) {
                        settingsOpen = false
                        importLauncher.launch(arrayOf("*/*"))
                    }
                    Spacer(Modifier.height(10.dp))
                    SysBtn("[ STATUS ]", modifier = Modifier.fillMaxWidth()) {
                        settingsOpen = false
                        statusOpen = true
                    }
                    Spacer(Modifier.height(10.dp))
                    SysBtn("[ PROFILE ]", modifier = Modifier.fillMaxWidth()) {
                        settingsOpen = false
                        profileOpen = true
                    }
                    Spacer(Modifier.height(10.dp))
                    SysBtn("[ CLOSE ]", Dim, Modifier.fillMaxWidth()) { settingsOpen = false }
                }
            }
        }
        if (pickEdit) {
            Modal({ pickEdit = false }) {
                PopupFrame("EDIT QUEST") {
                    if (quests.isEmpty()) {
                        Text(
                            "No quests to edit.", color = Dim, fontSize = 14.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Text(
                            "Select a quest to edit.", color = Soft, fontSize = 13.sp,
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
                    SysBtn("[ CLOSE ]", Dim, Modifier.fillMaxWidth()) { pickEdit = false }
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
                        SysBtn("[ CANCEL ]", Dim, Modifier.weight(1f)) { importUri = null }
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