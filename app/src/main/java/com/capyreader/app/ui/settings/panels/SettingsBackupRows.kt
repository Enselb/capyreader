package com.capyreader.app.ui.settings.panels

import android.content.Context
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.capyreader.app.R
import com.capyreader.app.common.RowItem
import com.capyreader.app.common.toast
import com.capyreader.app.preferences.SettingsBackup
import com.jocmp.capy.logging.CapyLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsBackupExportRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult

        scope.launch {
            val result = withContext(Dispatchers.IO) { exportSettings(context, uri) }

            context.toast(
                if (result.isSuccess) R.string.settings_backup_export_success else R.string.settings_backup_error
            )
        }
    }

    RowItem {
        Column {
            Text(
                text = stringResource(R.string.settings_backup_supporting),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Button(
                onClick = { exporter.launch(SettingsBackup.FILE_NAME) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.settings_backup_export_title))
            }
        }
    }
}

@Composable
fun SettingsBackupImportRow() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()

    val importer = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult

        scope.launch {
            val result = withContext(Dispatchers.IO) { importSettings(context, uri) }

            if (result.isSuccess) {
                context.toast(R.string.settings_backup_import_success)
                // Theme and list options are read once per screen; start fresh with the restored values.
                activity?.recreate()
            } else {
                context.toast(R.string.settings_backup_error)
            }
        }
    }

    RowItem {
        FilledTonalButton(
            onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.settings_backup_import_title))
        }
    }
}

private fun exportSettings(context: Context, uri: Uri): Result<Unit> = runCatching {
    val preferences = PreferenceManager.getDefaultSharedPreferences(context)
    val backup = SettingsBackup.export(preferences)

    val stream = context.contentResolver.openOutputStream(uri, "wt")
        ?: error("Could not open $uri")

    stream.use { it.write(backup.toByteArray(Charsets.UTF_8)) }
}.onFailure { CapyLog.error("settings_backup_export", it) }

private fun importSettings(context: Context, uri: Uri): Result<Int> = runCatching {
    val stream = context.contentResolver.openInputStream(uri)
        ?: error("Could not open $uri")

    val backup = stream.use { it.readBytes().toString(Charsets.UTF_8) }
    val preferences = PreferenceManager.getDefaultSharedPreferences(context)

    SettingsBackup.restore(backup, preferences)
}.onFailure { CapyLog.error("settings_backup_import", it) }
