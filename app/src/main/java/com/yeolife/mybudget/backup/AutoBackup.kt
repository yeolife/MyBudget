package com.yeolife.mybudget.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.yeolife.mybudget.data.AppData
import com.yeolife.mybudget.data.BackupCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class BackupState(
    val folderName: String? = null, // null = 꺼짐
    val lastBackup: Long = 0,       // epoch millis, 0 = 아직 없음
    val error: String? = null,
)

/**
 * 사용자가 고른 폴더에 데이터가 바뀔 때마다 백업 파일 하나를 덮어쓴다.
 * 폴더는 앱 밖(다운로드, 드라이브 등)이라 앱을 지워도 남는다.
 */
class AutoBackup(private val context: Context, private val scope: CoroutineScope) {
    private val prefs = context.getSharedPreferences("auto_backup", Context.MODE_PRIVATE)
    private var job: Job? = null

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<BackupState> = _state

    private val folderUri: Uri?
        get() = prefs.getString(KEY_FOLDER, null)?.let(Uri::parse)

    private fun readState() = BackupState(
        folderName = folderUri?.let { DocumentFile.fromTreeUri(context, it)?.name ?: "선택한 폴더" },
        lastBackup = prefs.getLong(KEY_LAST, 0),
    )

    /** 폴더 선택 후 호출. 곧바로 한 번 백업한다. */
    fun setFolder(uri: Uri, data: AppData) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        folderUri?.let { old -> runCatching { context.contentResolver.releasePersistableUriPermission(old, flags) } }
        context.contentResolver.takePersistableUriPermission(uri, flags)
        prefs.edit().putString(KEY_FOLDER, uri.toString()).putLong(KEY_LAST, 0).apply()
        _state.value = readState()
        backupNow(data)
    }

    fun disable() {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        folderUri?.let { runCatching { context.contentResolver.releasePersistableUriPermission(it, flags) } }
        prefs.edit().remove(KEY_FOLDER).remove(KEY_LAST).apply()
        job?.cancel()
        _state.value = BackupState()
    }

    /** 데이터가 바뀌면 잠깐 기다렸다가 백업 (연속 변경은 한 번으로) */
    fun schedule(data: AppData) {
        if (folderUri == null) return
        job?.cancel()
        job = scope.launch {
            delay(2_000)
            write(data)
        }
    }

    fun backupNow(data: AppData) {
        job?.cancel()
        job = scope.launch { write(data) }
    }

    private fun write(data: AppData) {
        val tree = folderUri ?: return
        val result = runCatching {
            val dir = DocumentFile.fromTreeUri(context, tree) ?: error("폴더를 열 수 없어요")
            val file = dir.findFile(FILE_NAME)
                ?: dir.createFile("application/json", FILE_NAME)
                ?: error("파일을 만들 수 없어요")
            context.contentResolver.openOutputStream(file.uri, "wt")!!.use {
                it.write(BackupCodec.toBackup(data).toByteArray(Charsets.UTF_8))
            }
        }
        result.onSuccess {
            val now = System.currentTimeMillis()
            prefs.edit().putLong(KEY_LAST, now).apply()
            _state.value = _state.value.copy(lastBackup = now, error = null)
        }.onFailure {
            _state.value = _state.value.copy(error = "백업 실패: 폴더 권한을 다시 설정해주세요")
        }
    }

    companion object {
        const val FILE_NAME = "가계부_자동백업.json"
        private const val KEY_FOLDER = "folder"
        private const val KEY_LAST = "last"
    }
}
