package ir.wordpath.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.wordpath.app.AppContainer
import ir.wordpath.app.data.db.SavedWordEntity
import ir.wordpath.app.domain.LearningStatus
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.EmptyState
import ir.wordpath.app.ui.components.EnglishText
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.TagPill
import ir.wordpath.app.ui.viewmodel.WordFilter
import ir.wordpath.app.ui.viewmodel.WordsViewModel
import ir.wordpath.app.util.formatPersianNumber
import kotlinx.coroutines.launch

@Composable
fun MyWordsScreen(
    container: AppContainer,
    onOpenWord: (String) -> Unit,
    onAddWord: () -> Unit,
) {
    val viewModel: WordsViewModel = appViewModel(container)
    val words by viewModel.filtered.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val meanings by viewModel.meanings.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val folderId by viewModel.folderId.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showFolderDialog by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf("") }
    var folderToDelete by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(words) {
        words.take(60).forEach { viewModel.loadPreview(it.term) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = "لغت‌نامه من",
                subtitle = "${formatPersianNumber(words.size)} کلمه در این نمایش",
            )
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.query.value = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                placeholder = { Text("جست‌وجوی کلمه یا یادداشت…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TagPill("همه", filter == WordFilter.ALL) { viewModel.filter.value = WordFilter.ALL }
                TagPill("دلخواه", filter == WordFilter.FAVORITES) { viewModel.filter.value = WordFilter.FAVORITES }
                TagPill("نیازمند مرور", filter == WordFilter.DUE) { viewModel.filter.value = WordFilter.DUE }
                TagPill("مسلط", filter == WordFilter.MASTERED) { viewModel.filter.value = WordFilter.MASTERED }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TagPill("همه پوشه‌ها", folderId == null) { viewModel.folderId.value = null }
                folders.forEach { folder ->
                    TagPill(folder.name, folderId == folder.id) {
                        viewModel.folderId.value = folder.id
                    }
                }
                OutlinedButton(
                    onClick = { showFolderDialog = true },
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.width(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("پوشه", style = MaterialTheme.typography.labelMedium)
                }
                if (folderId != null) {
                    IconButton(onClick = { folderToDelete = folderId }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف پوشه", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (words.isEmpty()) {
                EmptyState(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "هنوز کلمه‌ای اینجا نیست",
                    body = "اولین کلمه‌ات را اضافه کن. می‌توانی کلمه را تایپ کنی، بچسبانی یا از منوی Share گوشی به WordPath بفرستی.",
                    actionLabel = "افزودن کلمه",
                    onAction = onAddWord,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(words, key = { it.id }) { word ->
                        WordRow(
                            word = word,
                            meaning = meanings[word.term],
                            folderName = folders.firstOrNull { it.id == word.folderId }?.name,
                            onClick = { onOpenWord(word.term) },
                            onFavorite = { viewModel.toggleFavorite(word) },
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddWord,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("کلمه جدید") },
        )
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 92.dp),
        )
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("پوشه‌ی جدید") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("نام پوشه") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (folderName.isNotBlank()) {
                            viewModel.addFolder(folderName)
                            folderName = ""
                            showFolderDialog = false
                            scope.launch { snackbar.showSnackbar("پوشه ساخته شد.") }
                        }
                    },
                ) { Text("ساختن") }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("انصراف") }
            },
        )
    }

    folderToDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = { Text("حذف پوشه") },
            text = { Text("پوشه حذف می‌شود اما کلمه‌های داخل آن باقی می‌مانند و به «بدون پوشه» منتقل می‌شوند.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteFolder(id)
                    viewModel.folderId.value = null
                    folderToDelete = null
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { folderToDelete = null }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun WordRow(
    word: SavedWordEntity,
    meaning: String?,
    folderName: String?,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
) {
    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EnglishText(
                        text = word.term,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    TagPill(LearningStatus.from(word.status).labelFa)
                    if (word.dueAt <= System.currentTimeMillis()) {
                        Spacer(Modifier.width(4.dp))
                        TagPill("مرور امروز")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = meaning ?: "در حال خواندن معنی…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
                if (word.note.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "یادداشت: ${word.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (folderName != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "پوشه: $folderName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    imageVector = if (word.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "علاقه‌مندی",
                    tint = if (word.isFavorite) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
