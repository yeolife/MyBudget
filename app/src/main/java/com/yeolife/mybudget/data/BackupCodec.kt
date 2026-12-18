package com.yeolife.mybudget.data

import org.json.JSONArray
import org.json.JSONObject

/** AppData <-> JSON 변환. 저장 파일과 백업 파일이 같은 형식을 쓴다. */
object BackupCodec {
    private const val APP_TAG = "MyBudget"
    /** 2: income 이 null(미입력) 가능, askAmount 추가 */
    private const val VERSION = 2

    /** 내부 저장용 (한 줄) */
    fun toJson(d: AppData): String = encode(d).toString()

    fun fromJson(text: String): AppData = decode(JSONObject(text))

    /** 백업 파일 내용 (사람이 읽기 쉽게 들여쓰기) */
    fun toBackup(d: AppData): String = encode(d).toString(2)

    /** 백업 파일 읽기. 형식이 맞지 않으면 예외 */
    fun fromBackup(text: String): AppData {
        val o = JSONObject(text)
        require(o.optString("app") == APP_TAG || (o.has("items") && o.has("labels"))) {
            "가계부 백업 파일이 아니에요"
        }
        return decode(o)
    }

    private fun encode(d: AppData) = JSONObject().apply {
        put("app", APP_TAG)
        put("version", VERSION)
        put("nextId", d.nextId)
        put("startDay", d.startDay)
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
                        .put("ask", it.askAmount)
                        .put("parts", encodeParts(it.parts))
                        .put("rest", it.restName)
                )
            }
        })
        put("months", JSONObject().apply {
            d.months.forEach { (k, m) ->
                put(
                    k, JSONObject()
                        .putOpt("income", m.income)
                        .put("done", JSONArray(m.done.toList()))
                        .put("skipped", JSONArray(m.skipped.toList()))
                        .put("overrides", JSONObject().apply {
                            m.overrides.forEach { (id, ov) ->
                                put(id.toString(), JSONObject()
                                    .putOpt("name", ov.name)
                                    .putOpt("amount", ov.amount)
                                    .putOpt("day", ov.day)
                                    .putOpt("labels", ov.labelIds?.let { JSONArray(it) })
                                    .putOpt("parts", ov.parts?.let { encodeParts(it) }))
                            }
                        })
                )
            }
        })
    }

    private fun decode(o: JSONObject): AppData {
        val version = o.optInt("version", 1)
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
                askAmount = it.optBoolean("ask", false),
                parts = decodeParts(it.optJSONArray("parts")),
                restName = it.optStringOrNull("rest") ?: DEFAULT_REST_NAME,
            )
        }
        val monthsObj = o.optJSONObject("months") ?: JSONObject()
        val months = monthsObj.keys().asSequence().associateWith { k ->
            val m = monthsObj.getJSONObject(k)
            MonthRecord(
                income = if (!m.has("income") || m.isNull("income")) null
                else m.getLong("income").let { v ->
                    // 버전 1 은 미입력도 0 으로 저장했음
                    if (version < 2 && v == 0L) null else v
                },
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
                            parts = if (ov.has("parts")) decodeParts(ov.getJSONArray("parts")) else null,
                        )
                    }
                },
            )
        }
        // id 충돌 방지
        val maxId = (labels.map { it.id } + items.map { it.id }).maxOrNull() ?: 0
        return AppData(
            labels, items, months,
            nextId = maxOf(o.optLong("nextId", 1), maxId + 1),
        ).withStartDay(o.optInt("startDay", DEFAULT_START_DAY))
    }

    private fun encodeParts(parts: List<Part>) = JSONArray().apply {
        parts.forEach { put(JSONObject().put("name", it.name).put("amount", it.amount)) }
    }

    private fun decodeParts(a: JSONArray?): List<Part> =
        a.objects().map { Part(it.getString("name"), it.getLong("amount")) }

    private fun JSONObject.optStringOrNull(k: String): String? =
        if (has(k) && !isNull(k)) getString(k) else null

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun JSONArray?.longs(): List<Long> =
        if (this == null) emptyList() else (0 until length()).map { getLong(it) }
}
