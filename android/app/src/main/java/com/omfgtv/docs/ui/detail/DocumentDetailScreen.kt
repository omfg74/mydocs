package com.omfgtv.docs.ui.detail

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.omfgtv.docs.data.db.DocumentWithFiles
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    document: DocumentWithFiles?,
    state: DetailUiState,
    onLoadFiles: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onShareConsumed: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(document?.document?.id, document?.files?.size) {
        onLoadFiles()
    }
    LaunchedEffect(state.shareFiles) {
        val files = state.shareFiles ?: return@LaunchedEffect
        if (files.isEmpty()) {
            onShareConsumed()
            return@LaunchedEffect
        }
        val uris = ArrayList<Uri>(files.map { file ->
            FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        })
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = document?.files?.firstOrNull()?.contentType ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, "Отправить документ"))
        onShareConsumed()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(document?.document?.title ?: "Документ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = onShare, enabled = document != null) {
                        Icon(Icons.Default.Share, contentDescription = "Отправить")
                    }
                    TextButton(onClick = onDelete, enabled = !state.busy) { Text("Удалить") }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            document?.files.orEmpty().forEach { file ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(file.originalFilename, style = MaterialTheme.typography.titleMedium)
                    val local = state.localFiles[file.id]
                    if (file.contentType.startsWith("image/") && local != null) {
                        AsyncImage(
                            model = local,
                            contentDescription = file.originalFilename,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text(if (local == null) "Загрузка файла…" else "Файл сохранён локально: ${file.contentType}")
                    }
                    local?.let {
                        Button(onClick = {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", it)
                            val view = Intent(Intent.ACTION_VIEW)
                                .setDataAndType(uri, file.contentType)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            context.startActivity(Intent.createChooser(view, file.originalFilename))
                        }) {
                            Text("Открыть")
                        }
                    }
                }
            }
        }
    }
}
