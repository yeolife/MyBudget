package com.yeolife.mybudget.data

import android.content.Context
import android.util.AtomicFile
import java.io.File

/** 앱 데이터를 앱 전용 폴더의 JSON 파일 하나로 저장한다. */
class Store(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "budget.json"))

    fun load(): AppData = try {
        if (!file.baseFile.exists()) AppData()
        else BackupCodec.fromJson(String(file.readFully(), Charsets.UTF_8))
    } catch (e: Exception) {
        AppData()
    }

    fun save(data: AppData) {
        val out = file.startWrite()
        try {
            out.write(BackupCodec.toJson(data).toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
        }
    }
}
