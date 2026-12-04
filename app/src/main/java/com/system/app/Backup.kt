package com.system.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

// Export / import of all app data as one JSON file.
object Backup {
    private const val VERSION = 1
    private const val PREFS = "system_player"

    private fun cancelAlarms(c: Context, q: Quest) {
        val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (req in listOf(q.id.toInt() * 2, q.id.toInt() * 2 + 1)) {
            val pi = PendingIntent.getBroadcast(
                c, req, Intent(c, AlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    suspend fun export(c: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val dao = AppDb.get(c).dao()
            val root = JSONObject()
            root.put("app", "system")
            root.put("version", VERSION)
            root.put("exportedAt", System.currentTimeMillis())

            val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            root.put(
                "player",
                JSONObject()
                    .put("xp", p.getInt("xp", 0))
                    .put("str", p.getInt("str", 0))
                    .put("intel", p.getInt("intel", 0))
                    .put("vit", p.getInt("vit", 0))
            )

            val qArr = JSONArray()
            dao.list().forEach { q ->
                qArr.put(
                    JSONObject()
                        .put("id", q.id)
                        .put("title", q.title)
                        .put("hour", q.hour)
                        .put("minute", q.minute)
                        .put("endHour", q.endHour)
                        .put("endMinute", q.endMinute)
                        .put("type", q.type)
                        .put("windowMin", q.windowMin)
                        .put("failStreak", q.failStreak)
                        .put("lastDoneDay", q.lastDoneDay)
                        .put("stat", q.stat)
                        .put("repeatType", q.repeatType)
                        .put("daysMask", q.daysMask)
                        .put("dateDay", q.dateDay)
                        .put("proofType", q.proofType)
                )
            }
            root.put("quests", qArr)

            val gArr = JSONArray()
            dao.goalList().forEach { g ->
                gArr.put(
                    JSONObject()
                        .put("id", g.id)
                        .put("questId", g.questId)
                        .put("name", g.name)
                        .put("target", g.target)
                        .put("unit", g.unit)
                        .put("proofType", g.proofType)
                        .put("progress", g.progress)
                        .put("progressDay", g.progressDay)
                        .put("doneDay", g.doneDay)
                )
            }
            root.put("goals", gArr)

            val pf = File(c.filesDir, "profile.jpg")
            if (pf.exists()) root.put("profile", Base64.encodeToString(pf.readBytes(), Base64.NO_WRAP))

            val out = c.contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
            out.use { it.write(root.toString(2).toByteArray(Charsets.UTF_8)) }
            true
        } catch (e: Exception) {
            false
        }
    }

    // Returns null on success, otherwise an error message. Nothing is changed unless the file is valid.
    suspend fun import(c: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val text = c.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: return@withContext "Could not read the file."
            val root = JSONObject(text)
            if (root.optString("app") != "system") return@withContext "This is not a System backup file."
            val ver = root.optInt("version", 0)
            if (ver < 1 || ver > VERSION) return@withContext "This backup was made by a newer version of the app."

            val qArr = root.optJSONArray("quests") ?: JSONArray()
            val gArr = root.optJSONArray("goals") ?: JSONArray()
            val quests = (0 until qArr.length()).map { i ->
                val o = qArr.getJSONObject(i)
                Quest(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    hour = o.optInt("hour", 7),
                    minute = o.optInt("minute", 0),
                    endHour = o.optInt("endHour", 7),
                    endMinute = o.optInt("endMinute", 30),
                    type = o.optString("type", "DAILY"),
                    windowMin = o.optInt("windowMin", 5),
                    failStreak = o.optInt("failStreak", 0),
                    lastDoneDay = o.optLong("lastDoneDay", -1L),
                    stat = o.optString("stat", "STR"),
                    repeatType = o.optString("repeatType", "DAILY"),
                    daysMask = o.optInt("daysMask", 127),
                    dateDay = o.optLong("dateDay", -1L),
                    proofType = o.optString("proofType", "AUTO")
                )
            }
            val goals = (0 until gArr.length()).map { i ->
                val o = gArr.getJSONObject(i)
                Goal(
                    id = o.getLong("id"),
                    questId = o.getLong("questId"),
                    name = o.getString("name"),
                    target = o.optInt("target", 1),
                    unit = o.optString("unit", "reps"),
                    proofType = o.optString("proofType", "AUTO"),
                    progress = o.optInt("progress", 0),
                    progressDay = o.optLong("progressDay", -1L),
                    doneDay = o.optLong("doneDay", -1L)
                )
            }
            val pl = root.optJSONObject("player")
            val b64 = root.optString("profile", "")
            val photo = if (b64.isNotEmpty()) Base64.decode(b64, Base64.DEFAULT) else null

            val db = AppDb.get(c)
            val dao = db.dao()
            dao.list().forEach { cancelAlarms(c, it) }
            db.withTransaction {
                dao.clearGoals()
                dao.clearQuests()
                dao.insertQuests(quests)
                dao.insertGoals(goals)
            }

            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt("xp", pl?.optInt("xp", 0) ?: 0)
                .putInt("str", pl?.optInt("str", 0) ?: 0)
                .putInt("intel", pl?.optInt("intel", 0) ?: 0)
                .putInt("vit", pl?.optInt("vit", 0) ?: 0)
                .apply()

            val pf = File(c.filesDir, "profile.jpg")
            if (photo != null) pf.writeBytes(photo) else pf.delete()
            null
        } catch (e: Exception) {
            "Import failed: the file is invalid or damaged."
        }
    }
}
