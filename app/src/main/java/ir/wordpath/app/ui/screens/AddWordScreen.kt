package ir.wordpath.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.wordpath.app.AppContainer
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.EnglishText
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.TagPill
import ir.wordpath.app.ui.viewmodel.WordsViewModel
import ir.wordpath.app.util.normalizeEnglishWord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AddWordScreen(
    container: AppContainer,
    initialText: String,
    onBack: () -> Unit,
    onOpenWord: (String) -> Unit,
) {
    val viewModel: WordsViewModel = appViewModel(container)
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val preview by viewModel.preview.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var input by rememberSaveable { mutableStateOf(initialText.take(2000)) }
    var bulkMode by rememberSaveable { mutableStateOf(false) }
    var note by rememberSaveable { mutableStateOf("") }
    var source by rememberSaveable { mutableStateOf("") }
    var folderId by remember { mutableStateOf<Long?>(null) }
    var folderMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(input, bulkMode) {
        if (!bulkMode && input.isNotBlank()) {
            delay(350)
            viewModel.previewWord(input)
        } else {
            viewModel.previewWord("")
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            ScreenHeader(
                title = "افزودن کلمه",
                subtitle = "ثبت سریع، حتی بدون اینترنت",
                onBack = onBack,
            )
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppCard {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("چند کلمه‌ی هم‌زمان", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = bulkMode, onCheckedChange = { bulkMode = it })
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(if (bulkMode) "هر کلمه در یک خط" else "کلمه انگلیسی") },
                            placeholder = { Text("مثلاً resilient") },
                            singleLine = !bulkMode,
                            minLines = if (bulkMode) 4 else 1,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                keyboardType = KeyboardType.Text,
                                imeAction = if (bulkMode) ImeAction.Default else ImeAction.Done,
                            ),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val text = clipboard.getText()?.text
                                if (!text.isNullOrBlank()) input = text.take(2000)
                            },
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("چسباندن از کلیپ‌بورد")
                        }
                        if (!bulkMode) {
                            Spacer(Modifier.height(8.dp))
                            val normalized = normalizeEnglishWord(input)
                            if (normalized.isNotBlank()) {
                                if (preview?.term == normalized) {
                                    TagPill("در فرهنگ آفلاین موجود است")
                                } else {
                                    TagPill("در حال جست‌وجو یا ناموجود")
                                }
                            }
                        }
                    }
                }

                if (!bulkMode && input.isNotBlank()) {
                    val normalized = normalizeEnglishWord(input)
                    val details = preview?.takeIf { it.term == normalized }
                    AppCard {
                        Column {
                            Text("پیش‌نمایش فرهنگ", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            EnglishText(normalized, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            if (details != null) {
                                if (details.ipaUs != null) {
                                    EnglishText(
                                        details.ipaUs!!,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    details.persianMeanings.take(4).joinToString("، "),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                val pos = details.entries.map { it.pos.ifBlank { "نامشخص" } }.distinct()
                                Text(
                                    "نقش دستوری: ${pos.joinToString("، ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    "این کلمه در فرهنگ آفلاین پیدا نشد. می‌توانی آن را ذخیره کنی و بعد از داخل صفحه‌ی کلمه، معنی و مثال دستی اضافه کنی.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("یادداشت شخصی (اختیاری)") },
                            minLines = 2,
                        )
                        OutlinedTextField(
                            value = source,
                            onValueChange = { source = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("منبع کلمه (اختیاری)") },
                            placeholder = { Text("مثلاً کتاب، پادکست، مقاله") },
                            singleLine = true,
                        )
                        Box {
                            OutlinedButton(
                                onClick = { folderMenuOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.width(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    folderId?.let { id -> folders.firstOrNull { it.id == id }?.name }
                                        ?: "بدون پوشه",
                                )
                            }
                            DropdownMenu(
                                expanded = folderMenuOpen,
                                onDismissRequest = { folderMenuOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("بدون پوشه") },
                                    onClick = { folderId = null; folderMenuOpen = false },
                                )
                                folders.forEach { folder ->
                                    DropdownMenuItem(
                                        text = { Text(folder.name) },
                                        onClick = { folderId = folder.id; folderMenuOpen = false },
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val target = input
                        val action = {
                            if (bulkMode) {
                                viewModel.addBulk(target, note, source, folderId) { message ->
                                    scope.launch { snackbar.showSnackbar(message) }
                                    input = ""
                                }
                            } else {
                                viewModel.addWord(target, note, source, folderId) { message ->
                                    scope.launch { snackbar.showSnackbar(message) }
                                    onOpenWord(normalizeEnglishWord(target))
                                }
                            }
                        }
                        action()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = input.isNotBlank(),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (bulkMode) "افزودن همه" else "افزودن به لغت‌نامه")
                }

                AppCard(color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "در هر برنامه‌ای یک کلمه را انتخاب کن و از منوی Share به WordPath بفرست. متن هم از کلیپ‌بورد با دکمه‌ی «چسباندن» ثبت می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}
