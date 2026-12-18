package com.yeolife.mybudget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import com.yeolife.mybudget.backup.AutoBackup
import com.yeolife.mybudget.backup.BackupState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 자동 백업 설정 */
@Composable
fun BackupDialog(
    state: BackupState,
    onPickFolder: () -> Unit,
    onBackupNow: () -> Unit,
    onDisable: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val on = state.folderName != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("자동 백업") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!on) {
                    Text("폴더를 고르면 데이터가 바뀔 때마다 그 폴더에 백업 파일을 저장해요.")
                    Text(
                        "다운로드, 문서처럼 앱 밖의 폴더를 고르면 앱을 지워도 남아요.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                } else {
                    InfoLine("폴더", state.folderName!!)
                    InfoLine("파일", AutoBackup.FILE_NAME)
                    InfoLine(
                        "마지막 백업",
                        if (state.lastBackup == 0L) "아직 없음"
                        else SimpleDateFormat("M월 d일 HH:mm", Locale.KOREA).format(Date(state.lastBackup)),
                    )
                    if (state.error != null) {
                        Text(state.error, color = cs.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "복원은 ⋮ → 가져오기에서 이 파일을 고르면 돼요.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            if (on) TextButton(onClick = onBackupNow) { Text("지금 백업") }
            else TextButton(onClick = onPickFolder) { Text("폴더 선택") }
        },
        dismissButton = {
            Row {
                if (on) {
                    TextButton(onClick = onDisable) { Text("끄기", color = cs.error) }
                    TextButton(onClick = onPickFolder) { Text("폴더 변경") }
                }
                TextButton(onClick = onDismiss) { Text("닫기") }
            }
        },
    )
}

@Composable
private fun InfoLine(title: String, value: String) {
    Column {
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
