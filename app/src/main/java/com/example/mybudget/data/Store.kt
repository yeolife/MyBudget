package com.example.mybudget.data

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 앱 데이터를 JSON 파일 하나로 저장한다. */
class Store(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "budget.json"))

    fun load(): AppData = try {
        if (!file.baseFile.exists()) AppData()
        else decode(JSONObject(String(file.readFully(), Charsets.UTF_8)))
    } catch (e: Exception) {
        AppData()
    }

    fun save(data: AppData) {
        val out = file.startWrite()
        try {
            out.write(encode(data).toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
        }
    }

    /** 백업 파일 내용 (사람이 읽기 쉽게 들여쓰기) */
    fun exportString(d: AppData): String = encode(d).toString(2)

    /** 백업 파일 읽기. 형식이 맞지 않으면 예외 */
    fun importString(text: String): AppData {
        val o = JSONObject(text)
        require(o.optString("app") == APP_TAG || (o.has("items") && o.has("labels"))) {
            "가계부 백업 파일이 아니에요"
        }
        return decode(o)
    }

    private fun encode(d: AppData) = JSONObject().apply {
        put("app", APP_TAG)
        put("version", 1)
        put("nextId", d.nextId)
        put("labels", JSONArray().apply {
            d.labels.forEach {
                put(JSONObject().put("id", it.id).put("name", it.name).put("color", it.color))
            }
        })
        put("items", JSONArray().apply {
            d.items.forEach {
                put(
                    JSONObject()
                        .put("id", it.id)
                        .put("name", it.name)
                        .put("amount", it.amount)
                        .put("day", it.day)
                        .put("labels", JSONArray(it.labelIds))
                        .putOpt("start", it.startMonth)
                        .putOpt("end", it.endMonth)
                )
            }
        })
        put("months", JSONObject().apply {
            d.months.forEach { (k, m) ->
                put(
                    k, JSONObject()
                        .put("income", m.income)
                        .put("done", JSONArray(m.done.toList()))
                        .put("skipped", JSONArray(m.skipped.toList()))
                        .put("overrides", JSONObject().apply {
                            m.overrides.forEach { (id, ov) ->
                                put(id.toString(), JSONObject()
                                    .putOpt("name", ov.name)
                                    .putOpt("amount", ov.amount)
                                    .putOpt("day", ov.day)
                                    .putOpt("labels", ov.labelIds?.let { JSONArray(it) }))
                            }
                        })
                )
            }
        })
    }

    private fun decode(o: JSONObject): AppData {
        val labels = o.optJSONArray("labels").objects().map {
            Label(it.getLong("id"), it.getString("name"), it.getLong("color"))
        }
        val items = o.optJSONArray("items").objects().map {
            Item(
                id = it.getLong("id"),
                name = it.getString("name"),
                amount = it.getLong("amount"),
                day = it.getInt("day"),
                labelIds = it.optJSONArray("labels").longs(),
                startMonth = it.optStringOrNull("start"),
                endMonth = it.optStringOrNull("end"),
            )
        }
        val monthsObj = o.optJSONObject("months") ?: JSONObject()
        val months = monthsObj.keys().asSequence().associateWith { k ->
            val m = monthsObj.getJSONObject(k)
            MonthRecord(
                income = m.optLong("income"),
                done = m.optJSONArray("done").longs().toSet(),
                skipped = m.optJSONArray("skipped").longs().toSet(),
                overrides = m.optJSONObject("overrides").let { ovs ->
                    if (ovs == null) emptyMap()
                    else ovs.keys().asSequence().associate { id ->
                        val ov = ovs.getJSONObject(id)
                        id.toLong() to ItemOverride(
                            name = ov.optStringOrNull("name"),
                            amount = if (ov.has("amount")) ov.getLong("amount") else null,
                            day = if (ov.has("day")) ov.getInt("day") else null,
                            labelIds = if (ov.has("labels")) ov.getJSONArray("labels").longs() else null,
                        )
                    }
                },
            )
        }
        // id 충돌 방지
        val maxId = (labels.map { it.id } + items.map { it.id }).maxOrNull() ?: 0
        return AppData(labels, items, months, maxOf(o.optLong("nextId", 1), maxId + 1))
    }

    private companion object {
        const val APP_TAG = "MyBudget"
    }

    private fun JSONObject.optStringOrNull(k: String): String? =
        if (has(k) && !isNull(k)) getString(k) else null

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun JSONArray?.longs(): List<Long> =
        if (this == null) emptyList() else (0 until length()).map { getLong(it) }
}
