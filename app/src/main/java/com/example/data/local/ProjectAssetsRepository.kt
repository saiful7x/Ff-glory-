package com.example.data.local

import android.content.Context
import android.os.Build
import com.example.domain.model.ClanHistoryPoint
import com.example.domain.model.ClanSnapshot
import com.example.domain.model.DeviceProfile
import com.example.domain.model.GlorySnapshot
import com.example.domain.model.RudPMessageEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * Loads the read-only reference JSON snapshots and 1,883 RUDP message IDs
 * bundled into `app/src/main/assets/` (`devices.json`, `clan_history.json`,
 * `glory.json`, `clan_state.json`, `message_ids.json`).
 */
class ProjectAssetsRepository(private val context: Context) {

    fun loadDeviceProfiles(): List<DeviceProfile> {
        val list = mutableListOf<DeviceProfile>()
        list += currentAndroidDeviceProfile()
        val raw = readAssetText("devices.json") ?: return list
        runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val uid = keys.next()
                val obj = root.optJSONObject(uid) ?: continue
                list += DeviceProfile(
                    accountUid = uid,
                    uniqueDeviceId = obj.optString("unique_device_id"),
                    brand = obj.optString("brand"),
                    model = obj.optString("model"),
                    gpuRenderer = obj.optString("gpu_renderer"),
                    systemSoftware = obj.optString("system_software"),
                    screenWidth = obj.optInt("screen_width"),
                    screenHeight = obj.optInt("screen_height"),
                    screenDpi = obj.optString("screen_dpi"),
                    memoryMb = obj.optInt("memory"),
                    processorDetails = obj.optString("processor_details"),
                    clientIp = obj.optString("client_ip"),
                    isLiveHardware = false
                )
            }
        }
        return list
    }

    fun currentAndroidDeviceProfile(): DeviceProfile {
        val metrics = context.resources.displayMetrics
        return DeviceProfile(
            accountUid = "THIS DEVICE",
            uniqueDeviceId = "Android|${Build.ID}",
            brand = Build.BRAND.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            gpuRenderer = "Hardware SurfaceFlinger",
            systemSoftware = "Android OS ${Build.VERSION.RELEASE} / API-${Build.VERSION.SDK_INT}",
            screenWidth = metrics.widthPixels,
            screenHeight = metrics.heightPixels,
            screenDpi = metrics.densityDpi.toString(),
            memoryMb = ((Runtime.getRuntime().maxMemory()) / (1024 * 1024)).toInt(),
            processorDetails = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { Build.HARDWARE },
            clientIp = "Local Device",
            isLiveHardware = true
        )
    }

    fun loadGlorySnapshot(): GlorySnapshot {
        val raw = readAssetText("glory.json") ?: return GlorySnapshot(glory = 0, updatedAt = "N/A")
        return runCatching {
            val obj = JSONObject(raw)
            GlorySnapshot(
                glory = obj.optInt("glory", 0),
                updatedAt = obj.optString("updated_at", "N/A"),
                isLiveFromServer = false
            )
        }.getOrDefault(GlorySnapshot(glory = 0, updatedAt = "N/A"))
    }

    fun loadClanStateUids(): List<String> {
        val raw = readAssetText("clan_state.json") ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun loadClanHistorySnapshots(): List<ClanSnapshot> {
        val raw = readAssetText("clan_history.json") ?: return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableListOf<ClanSnapshot>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val cid = keys.next()
                val entry = root.optJSONObject(cid) ?: continue
                val lastInfo = entry.optJSONObject("last_info") ?: JSONObject()
                val historyArr = entry.optJSONArray("history") ?: JSONArray()
                val history = buildList {
                    for (i in 0 until historyArr.length()) {
                        val h = historyArr.optJSONObject(i) ?: continue
                        add(
                            ClanHistoryPoint(
                                epochSec = h.optLong("t", 0L),
                                timeLabel = h.optString("time", "--:--"),
                                totalGlory = h.optInt("total_glory", 0),
                                weeklyGlory = h.optInt("weekly_glory", 0),
                                weeklyGained = h.optInt("weekly_gained", 0),
                                totalGained = h.optInt("total_gained", 0)
                            )
                        )
                    }
                }
                val initialTotal = entry.optInt("initial_total_glory", 0)
                val curTotal = lastInfo.optInt("total_glory", 0)
                result += ClanSnapshot(
                    clanId = lastInfo.optString("clan_id", cid),
                    clanName = lastInfo.optString("clan_name", "Guild $cid"),
                    captainUid = lastInfo.optLong("captain_uid", 0L),
                    level = lastInfo.optInt("level", 1),
                    capacity = lastInfo.optInt("capacity", 20),
                    memberCount = lastInfo.optInt("member_count", 0),
                    slogan = lastInfo.optString("slogan", ""),
                    region = lastInfo.optString("region", "BD"),
                    honorPoints = lastInfo.optInt("honor_points", 0),
                    totalGlory = curTotal,
                    weeklyGlory = lastInfo.optInt("weekly_glory", 0),
                    initialTotalGlory = initialTotal,
                    totalGained = (curTotal - initialTotal).coerceAtLeast(0),
                    nextRewardAt = lastInfo.optLong("next_reward_at", 0L),
                    history = history,
                    isLiveFromServer = false
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    fun loadMessageIds(): List<RudPMessageEntry> {
        val raw = readAssetText("message_ids.json") ?: return emptyList()
        return runCatching {
            val obj = JSONObject(raw)
            val list = mutableListOf<RudPMessageEntry>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val id = key.toIntOrNull() ?: continue
                list += RudPMessageEntry(id = id, name = obj.optString(key))
            }
            list.sortedBy { it.id }
        }.getOrDefault(emptyList())
    }

    private fun readAssetText(fileName: String): String? {
        return runCatching {
            context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()
    }
}
