package ir.wordpath.app.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import ir.wordpath.app.AppContainer
import ir.wordpath.app.data.db.ReadingTextEntity
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.EmptyState
import ir.wordpath.app.ui.components.EnglishText
import ir.wordpath.app.ui.components.FlowTags
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.SpeakButton
import ir.wordpath.app.ui.components.TagPill
import ir.wordpath.app.ui.viewmodel.ReadingViewModel
import ir.wordpath.app.util.formatPersianDate
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingScreen(container: AppContainer, onOpenWord: (String) -> Unit) {
    val viewModel: ReadingViewModel = appViewModel(container)
    val texts by viewModel.texts.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    val lookup by viewModel.lookup.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var openTextId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteCandidate by remember { mutableStateOf<ReadingTextEntity?>(null) }
    var ocrBusy by remember { mutableStateOf(false) }
    val openText = texts.firstOrNull { it.id == openTextId }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            ocrBusy = true
            scope.launch {
                val extracted = runCatching { recognizeText(context, uri) }.getOrNull()
                ocrBusy = false
                if (extracted.isNullOrBlank()) {
                    snackbar.showSnackbar("متنی در تصویر شناسایی نشد.")
                } else {
                    viewModel.openEditor(null)
                    viewModel.updateEditor("متن استخراج‌شده از تصویر", extracted)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            editor != null -> EditorView(
                title = editor!!.title,
                content = editor!!.content,
                onTitleChange = { viewModel.updateEditor(it, editor!!.content) },
                onContentChange = { viewModel.updateEditor(editor!!.title, it) },
                onBack = { viewModel.closeEditor() },
                onSave = {
                    viewModel.saveEditor { result ->
                        scope.launch { snackbar.showSnackbar(result) }
                    }
                },
            )
            openText != null -> ReaderView(
                text = openText,
                onBack = { openTextId = null },
                onEdit = { viewModel.openEditor(openText.id) },
                onDelete = { deleteCandidate = openText },
                onWordClick = { viewModel.lookupWord(it) },
                onSpeak = { viewModel.speak(it) },
            )
            else -> Column(modifier = Modifier.fillMaxSize()) {
                ScreenHeader(
                    title = "متن‌خوانی",
                    subtitle = "متن انگلیسی را بخوان، کلمه‌ها را لمس کن",
                    actions = {
                        IconButton(onClick = { picker.launch("image/*") }) {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = "متن از تصویر")
                        }
                        IconButton(onClick = { viewModel.openEditor(null) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "متن جدید")
                        }
                    },
                )
                if (ocrBusy) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("در حال خواندن متن از تصویر…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (texts.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.AutoStories,
                        title = "متن اول را اضافه کن",
                        body = "یک متن انگلیسی را بچسبان یا از اسکرین‌شات و تصویر صفحه‌ی کتاب، متن را با OCR آفلاین استخراج کن.",
                        actionLabel = "افزودن متن",
                        onAction = { viewModel.openEditor(null) },
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(texts, key = { it.id }) { text ->
                            AppCard(onClick = { openTextId = text.id }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text.title, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text.content.take(140).replace("\n", " "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            formatPersianDate(text.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { deleteCandidate = text }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف متن")
                                    }
                                }
                            }
                        }
                        item {
                            AppCard(color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column {
                                    Text("OCR آفلاین", style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "مدل تشخیص متن ML Kit همراه برنامه نصب می‌شود و روی دستگاه اجرا می‌شود؛ تصویر به هیچ سرویسی فرستاده نمی‌شود.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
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

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("حذف متن") },
            text = { Text("متن «${deleteCandidate!!.title}» حذف شود؟") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteText(deleteCandidate!!.id)
                    if (openTextId == deleteCandidate!!.id) openTextId = null
                    deleteCandidate = null
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("انصراف") }
            },
        )
    }

    if (lookup != null) {
        ModalBottomSheet(onDismissRequest = { viewModel.closeLookup() }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                EnglishText(
                    lookup!!.term,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (lookup!!.loading) {
                    Spacer(Modifier.height(8.dp))
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    val details = lookup!!.details
                    if (details == null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "این کلمه در فرهنگ آفلاین موجود نیست.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        if (details.ipaUs != null) {
                            EnglishText(details.ipaUs!!, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            details.entries.take(3).forEach { TagPill(posFa(it.pos)) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            details.persianMeanings.take(4).joinToString("، "),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Spacer(Modifier.height(6.dp))
                        val example = details.examples.firstOrNull { it.fa != null }
                        if (example != null) {
                            EnglishText(example.en, fontSize = 14.sp)
                            Text(
                                example.fa!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpeakButton(onClick = { viewModel.speak(lookup!!.term) })
                        OutlinedButton(onClick = { viewModel.saveWord(lookup!!.term) }) {
                            Text("افزودن")
                        }
                        OutlinedButton(onClick = { viewModel.markKnown(lookup!!.term) }) {
                            Text("یاد گرفتم")
                        }
                    }
                    if (details != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val term = lookup!!.term
                                viewModel.closeLookup()
                                onOpenWord(term)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("صفحه‌ی کامل کلمه")
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun EditorView(
    title: String,
    content: String,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(title = "متن جدید", onBack = onBack)
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("عنوان متن") },
                singleLine = true,
            )
            OutlinedTextField(
                value = content,
                onValueChange = onContentChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                label = { Text("متن انگلیسی") },
                keyboardOptions = KeyboardOptions.Default,
            )
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                enabled = content.isNotBlank(),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("ذخیره متن")
            }
            Text(
                "برای OCR، به فهرست متن‌ها برگرد و از آیکون اسکنر تصویر را انتخاب کن.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ReaderView(
    text: ReadingTextEntity,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWordClick: (String) -> Unit,
    onSpeak: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = text.title,
            subtitle = formatPersianDate(text.updatedAt),
            onBack = onBack,
            actions = {
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "ویرایش") }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "حذف") }
            },
        )
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            AppCard {
                TappableEnglishText(text = text.content, onWordClick = onWordClick)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "روی هر کلمه بزن تا معنی، تلفظ و گزینه‌ی افزودن به لغت‌نامه را ببینی.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { onSpeak(text.content.take(400)) }) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("خواندن تلفظی متن")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TappableEnglishText(text: String, onWordClick: (String) -> Unit) {
    val regex = remember(text) { Regex("[A-Za-z][A-Za-z'’\\-]*") }
    val ranges = remember(text) { regex.findAll(text).map { it.range to it.value }.toList() }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = text,
        style = TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = 18.sp,
            lineHeight = 30.sp,
            textDirection = TextDirection.Ltr,
            textAlign = TextAlign.Start,
            color = MaterialTheme.colorScheme.onSurface,
        ),
        onTextLayout = { layout = it },
        modifier = Modifier.pointerInput(text, ranges) {
            detectTapGestures { position ->
                val offset = layout?.getOffsetForPosition(position) ?: return@detectTapGestures
                val match = ranges.firstOrNull { offset >= it.first.first && offset <= it.first.last }
                if (match != null) onWordClick(match.second)
            }
        },
    )
}

private fun posFa(pos: String): String = when (pos) {
    "noun" -> "اسم"
    "verb" -> "فعل"
    "adj" -> "صفت"
    "adv" -> "قید"
    "" -> "نامشخص"
    else -> pos
}

private suspend fun recognizeText(context: Context, uri: Uri): String =
    suspendCancellableCoroutine { continuation ->
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrElse {
            continuation.resumeWithException(it)
            return@suspendCancellableCoroutine
        }
        recognizer.process(image)
            .addOnSuccessListener { result ->
                recognizer.close()
                continuation.resume(result.text)
            }
            .addOnFailureListener { error ->
                recognizer.close()
                continuation.resumeWithException(error)
            }
    }
