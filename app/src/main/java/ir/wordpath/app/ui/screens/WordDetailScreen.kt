package ir.wordpath.app.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import ir.wordpath.app.data.dictionary.DictionaryExample
import ir.wordpath.app.data.dictionary.DictionarySense
import ir.wordpath.app.data.dictionary.WordDetails
import ir.wordpath.app.domain.LearningStatus
import ir.wordpath.app.domain.SpacedRepetition
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.DividerLine
import ir.wordpath.app.ui.components.EnglishText
import ir.wordpath.app.ui.components.FlowTags
import ir.wordpath.app.ui.components.LoadingBox
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.SpeakButton
import ir.wordpath.app.ui.components.TagPill
import ir.wordpath.app.ui.viewmodel.WordDetailViewModel
import ir.wordpath.app.util.formatPersianDate
import ir.wordpath.app.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun WordDetailScreen(
    container: AppContainer,
    term: String,
    onBack: () -> Unit,
    onOpenWord: (String) -> Unit,
) {
    val viewModel: WordDetailViewModel = appViewModel(container)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(term) { viewModel.load(term) }
    var noteText by remember { mutableStateOf("") }
    LaunchedEffect(state.saved?.id, state.saved?.note) {
        noteText = state.saved?.note.orEmpty()
    }

    var showSenseDialog by remember { mutableStateOf(false) }
    var showExampleDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showStatusMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp),
        ) {
            item {
                ScreenHeader(
                    title = "جزئیات کلمه",
                    subtitle = state.saved?.let { LearningStatus.from(it.status).labelFa },
                    onBack = onBack,
                    actions = {
                        if (state.saved != null) {
                            IconButton(onClick = { viewModel.toggleFavorite() }) {
                                Icon(
                                    if (state.saved?.isFavorite == true) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "علاقه‌مندی",
                                    tint = if (state.saved?.isFavorite == true) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                )
            }

            if (state.loading) {
                item { LoadingBox() }
            } else {
                val details = state.details
                val saved = state.saved
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        AppCard {
                            Column {
                                EnglishText(
                                    text = details?.term ?: term,
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (details?.matchedForm != null) {
                                    Text(
                                        "نمایش از شکل «${details.matchedForm}»",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                if (details != null) {
                                    val pos = details.entries.map { posLabel(it.pos) }.distinct()
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        pos.forEach { TagPill(it) }
                                        if (details.cefr != null) TagPill("CEFR ${details.cefr}")
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    val ipaUs = details.ipaUs
                                    val ipaUk = details.ipaUk
                                    if (ipaUs == null && ipaUk == null) {
                                        Text(
                                            "آوانگاری IPA در فرهنگ آفلاین موجود نیست.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        if (ipaUs != null) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("آمریکایی: ", style = MaterialTheme.typography.labelMedium)
                                                EnglishText(ipaUs, fontSize = 14.sp)
                                                Spacer(Modifier.width(8.dp))
                                                SpeakButton(label = "پخش", onClick = {
                                                    viewModel.speak(details.term, "US")
                                                })
                                            }
                                        }
                                        if (ipaUk != null) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("بریتانیایی: ", style = MaterialTheme.typography.labelMedium)
                                                EnglishText(ipaUk, fontSize = 14.sp)
                                                Spacer(Modifier.width(8.dp))
                                                SpeakButton(label = "پخش", onClick = {
                                                    viewModel.speak(details.term, "UK")
                                                })
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = details.persianMeanings.take(5).joinToString("، ")
                                            .ifBlank { "معنی فارسی در فرهنگ آفلاین موجود نیست." },
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    if (saved == null) {
                                        Button(
                                            onClick = {
                                                viewModel.saveCurrent(source = "افزودن از صفحه کلمه") { message ->
                                                    scope.launch { snackbar.showSnackbar(message) }
                                                }
                                            },
                                            shape = MaterialTheme.shapes.large,
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("افزودن به لغت‌نامه من")
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TagPill(LearningStatus.from(saved.status).labelFa)
                                            TagPill(SpacedRepetition.dueLabel(saved.dueAt))
                                        }
                                    }
                                } else {
                                    Text(
                                        "این کلمه در فرهنگ آفلاین موجود نیست.",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "می‌توانی آن را ذخیره کنی و معنی، تعریف و مثال خودت را دستی اضافه کنی. اطلاعات ساختگی نمایش داده نمی‌شود.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    if (saved == null) {
                                        Button(onClick = { viewModel.saveCurrent(source = "افزودن دستی") }) {
                                            Text("ذخیره و افزودن اطلاعات دستی")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (details != null) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Text("معنی‌ها و مثال‌ها", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            details.entries.forEach { entry ->
                                val entrySenses = details.sensesFor(entry.id)
                                val generalMeanings = details.translations
                                    .filter { it.entryId == entry.id && it.senseId == null }
                                    .map { it.fa }
                                    .distinct()
                                AppCard(modifier = Modifier.fillMaxWidth()) {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TagPill(posLabel(entry.pos))
                                            if (entry.frequencyRank != null) {
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    "بسامد: ${toPersianDigits(entry.frequencyRank.toString())}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        if (entrySenses.isEmpty()) {
                                            if (generalMeanings.isNotEmpty()) {
                                                FlowTags(generalMeanings)
                                            } else {
                                                Text(
                                                    "معنی فارسی برای این نقش دستوری ثبت نشده است.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        entrySenses.forEachIndexed { index, sense ->
                                            if (index > 0) {
                                                Spacer(Modifier.height(10.dp))
                                                DividerLine()
                                                Spacer(Modifier.height(10.dp))
                                            }
                                            SenseBlock(
                                                details = details,
                                                entryId = entry.id,
                                                sense = sense,
                                                index = index,
                                            )
                                        }
                                        if (generalMeanings.isNotEmpty()) {
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                "معنی‌های کلی",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            FlowTags(generalMeanings)
                                        }
                                        val looseExamples = details.examples.filter {
                                            it.entryId == entry.id && it.senseId == null
                                        }
                                        if (looseExamples.isNotEmpty()) {
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                "مثال‌های دیگر",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            looseExamples.take(3).forEach { ExampleView(it) }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                    }

                    item {
                        AppCard(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Column {
                                Text("واژه‌های مرتبط", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                if (details.synonyms.isEmpty() && details.antonyms.isEmpty() &&
                                    details.derivatives.isEmpty() && details.related.isEmpty()
                                ) {
                                    Text(
                                        "مترادف، متضاد یا خانواده‌ی واژه در فرهنگ آفلاین موجود نیست.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    if (details.synonyms.isNotEmpty()) {
                                        Text("مترادف‌ها", style = MaterialTheme.typography.labelMedium)
                                        FlowTags(details.synonyms.take(10)) { onOpenWord(it) }
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    if (details.antonyms.isNotEmpty()) {
                                        Text("متضادها", style = MaterialTheme.typography.labelMedium)
                                        FlowTags(details.antonyms.take(10)) { onOpenWord(it) }
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    if (details.derivatives.isNotEmpty()) {
                                        Text("خانواده کلمه", style = MaterialTheme.typography.labelMedium)
                                        FlowTags(details.derivatives.take(12)) { onOpenWord(it) }
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    if (details.related.isNotEmpty()) {
                                        Text("واژه‌های مرتبط", style = MaterialTheme.typography.labelMedium)
                                        FlowTags(details.related.take(10)) { onOpenWord(it) }
                                    }
                                }
                                if (details.forms.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("شکل‌های کلمه", style = MaterialTheme.typography.labelMedium)
                                    FlowTags(details.forms.take(12))
                                }
                            }
                        }
                    }

                    item {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                            AppCard {
                                Column {
                                    Text("ترکیبات رایج (Collocations)", style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "داده‌ی معتبر ترکیبات رایج در فرهنگ آفلاین موجود نیست؛ بنابراین ترکیبی جعل نشده است.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            AppCard {
                                Column {
                                    Text("سطح CEFR", style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        details.cefr ?: "داده‌ی معتبر سطح CEFR در فرهنگ آفلاین موجود نیست.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        AppCard {
                            Column {
                                Text("یادداشت من", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                if (state.saved == null) {
                                    Text(
                                        "برای ثبت یادداشت، اول کلمه را به لغت‌نامه اضافه کن.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = noteText,
                                        onValueChange = { noteText = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2,
                                        placeholder = { Text("یادداشت، جمله یا نکته‌ی شخصی…") },
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = {
                                            viewModel.updateNote(noteText)
                                            scope.launch { snackbar.showSnackbar("یادداشت ذخیره شد.") }
                                        }) { Text("ذخیره یادداشت") }
                                        OutlinedButton(onClick = {
                                            viewModel.setStatus(LearningStatus.MASTERED)
                                            scope.launch { snackbar.showSnackbar("کلمه مسلط شد.") }
                                        }) { Text("مسلط شدم") }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        AppCard {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("اطلاعات دستی من", style = MaterialTheme.typography.titleMedium)
                                    if (state.saved != null) {
                                        IconButton(onClick = { showSenseDialog = true }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "افزودن معنی")
                                        }
                                    }
                                }
                                if (state.saved == null) {
                                    Text(
                                        "پس از ذخیره‌ی کلمه می‌توانی معنی و مثال شخصی اضافه کنی.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    if (state.userSenses.isEmpty() && state.userExamples.isEmpty()) {
                                        Text(
                                            "هنوز معنی یا مثال شخصی اضافه نکرده‌ای.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    state.userSenses.forEach { sense ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(sense.persian, style = MaterialTheme.typography.bodyMedium)
                                                if (sense.englishDefinition.isNotBlank()) {
                                                    EnglishText(sense.englishDefinition, fontSize = 13.sp)
                                                }
                                                if (sense.note.isNotBlank()) {
                                                    Text(
                                                        sense.note,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { viewModel.deleteUserSense(sense) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "حذف")
                                            }
                                        }
                                    }
                                    state.userExamples.forEach { example ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                EnglishText(example.english, fontSize = 14.sp)
                                                if (example.persian.isNotBlank()) {
                                                    Text(example.persian, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            IconButton(onClick = { viewModel.deleteUserExample(example) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "حذف")
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(onClick = { showExampleDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("افزودن مثال شخصی")
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.saved != null) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                            AppCard {
                                Column {
                                    Text("وضعیت یادگیری", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(8.dp))
                                    Box {
                                        OutlinedButton(onClick = { showStatusMenu = true }) {
                                            Text(LearningStatus.from(state.saved!!.status).labelFa)
                                        }
                                        DropdownMenu(
                                            expanded = showStatusMenu,
                                            onDismissRequest = { showStatusMenu = false },
                                        ) {
                                            LearningStatus.entries.forEach { status ->
                                                DropdownMenuItem(
                                                    text = { Text(status.labelFa) },
                                                    onClick = {
                                                        viewModel.setStatus(status)
                                                        showStatusMenu = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "تاریخ افزودن: ${formatPersianDate(state.saved!!.addedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        "مرور بعدی: ${SpacedRepetition.dueLabel(state.saved!!.dueAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (state.saved!!.source.isNotBlank()) {
                                        Text(
                                            "منبع: ${state.saved!!.source}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = { showDeleteDialog = true },
                                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error,
                                        ),
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("حذف از لغت‌نامه")
                                    }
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

    if (showSenseDialog) {
        var persian by remember { mutableStateOf("") }
        var definition by remember { mutableStateOf("") }
        var senseNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSenseDialog = false },
            title = { Text("افزودن معنی دستی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = persian,
                        onValueChange = { persian = it },
                        label = { Text("معنی فارسی") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = definition,
                        onValueChange = { definition = it },
                        label = { Text("تعریف انگلیسی (اختیاری)") },
                    )
                    OutlinedTextField(
                        value = senseNote,
                        onValueChange = { senseNote = it },
                        label = { Text("یادداشت (اختیاری)") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addUserSense(persian, definition, senseNote)
                    showSenseDialog = false
                }) { Text("افزودن") }
            },
            dismissButton = {
                TextButton(onClick = { showSenseDialog = false }) { Text("انصراف") }
            },
        )
    }

    if (showExampleDialog) {
        var english by remember { mutableStateOf("") }
        var persian by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showExampleDialog = false },
            title = { Text("افزودن مثال شخصی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = english,
                        onValueChange = { english = it },
                        label = { Text("جمله انگلیسی") },
                    )
                    OutlinedTextField(
                        value = persian,
                        onValueChange = { persian = it },
                        label = { Text("ترجمه فارسی (اختیاری)") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addUserExample(english, persian)
                    showExampleDialog = false
                }) { Text("افزودن") }
            },
            dismissButton = {
                TextButton(onClick = { showExampleDialog = false }) { Text("انصراف") }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("حذف کلمه") },
            text = { Text("این کلمه و یادداشت‌های آن از لغت‌نامه حذف می‌شود. تاریخچه‌ی مرور باقی می‌ماند.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.delete { onBack() }
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun SenseBlock(
    details: WordDetails,
    entryId: Long,
    sense: DictionarySense,
    index: Int,
) {
    Text(
        "معنی ${toPersianDigits((index + 1).toString())}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(2.dp))
    EnglishText(sense.definitionEn, fontSize = 14.sp)
    val meanings = details.translationsForSense(sense.id)
    if (meanings.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        FlowTags(meanings)
    }
    details.examplesFor(entryId, sense.id).forEach { ExampleView(it) }
}

@Composable
private fun ExampleView(example: DictionaryExample) {
    Spacer(Modifier.height(6.dp))
    EnglishText(example.en, fontSize = 14.sp)
    if (example.fa != null) {
        Text(
            example.fa,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        Text(
            "ترجمه‌ی فارسی این نمونه در فرهنگ آفلاین موجود نیست.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Text(
        text = if (example.source == "tatoeba") "منبع: Tatoeba" else "منبع: ویکی‌واژه",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun posLabel(pos: String): String = when (pos) {
    "noun" -> "اسم"
    "verb" -> "فعل"
    "adj" -> "صفت"
    "adv" -> "قید"
    "pron" -> "ضمیر"
    "prep" -> "حرف اضافه"
    "conj" -> "حرف ربط"
    "det" -> "حرف تعریف"
    "num" -> "عدد"
    "intj" -> "شبه‌جمله"
    "phrase" -> "عبارت"
    "particle" -> "حرف"
    "prefix" -> "پیشوند"
    "suffix" -> "پسوند"
    "" -> "نامشخص"
    else -> pos
}
