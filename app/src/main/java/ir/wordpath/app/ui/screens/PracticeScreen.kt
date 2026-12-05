package ir.wordpath.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.wordpath.app.AppContainer
import ir.wordpath.app.domain.ExerciseQuestion
import ir.wordpath.app.domain.ExerciseType
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.EmptyState
import ir.wordpath.app.ui.components.EnglishText
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.TagPill
import ir.wordpath.app.ui.viewmodel.PracticeAttempt
import ir.wordpath.app.ui.viewmodel.PracticeViewModel
import ir.wordpath.app.util.toPersianDigits

@Composable
fun PracticeScreen(container: AppContainer, onGoToWords: () -> Unit) {
    val viewModel: PracticeViewModel = appViewModel(container)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val due by viewModel.dueCount.collectAsStateWithLifecycle()
    val types by viewModel.selectedTypes.collectAsStateWithLifecycle()

    if (state.active) {
        if (state.showSummary) {
            PracticeSummary(
                attempts = state.attempts,
                onDone = { viewModel.finish() },
                onAgain = {
                    viewModel.finish()
                },
            )
        } else {
            val question = state.questions.getOrNull(state.index)
            if (question == null) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("سؤالی برای نمایش نیست.", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { viewModel.finish() }) { Text("بازگشت") }
                }
            } else {
                QuestionScreen(
                    viewModel = viewModel,
                    question = question,
                    index = state.index,
                    total = state.questions.size,
                    selectedIndex = state.selectedIndex,
                    typedAnswer = state.typedAnswer,
                    checked = state.checked,
                    lastCorrect = state.lastCorrect,
                )
            }
        }
        return
    }

    var sessionCount by rememberSaveable { mutableIntStateOf(10) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = "تمرین",
            subtitle = "سؤال‌ها از داده‌های فرهنگ آفلاین ساخته می‌شوند",
        )
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("مرور هوشمند امروز", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (due > 0) "${toPersianDigits(due.toString())} کلمه برای مرور آماده است"
                                else "کلمه‌ای برای مرور امروز نیست",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.start(due.coerceIn(5, 30), reviewOnly = true) },
                        enabled = due > 0,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Text("شروع مرور امروز")
                    }
                    if (due == 0) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onGoToWords, modifier = Modifier.fillMaxWidth()) {
                            Text("رفتن به لغت‌نامه")
                        }
                    }
                }
            }

            AppCard {
                Column {
                    Text("تمرین آزاد", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "تعداد سؤال و نوع تمرین را انتخاب کن.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 20, 30).forEach { count ->
                            TagPill(
                                text = "${toPersianDigits(count.toString())} سؤال",
                                selected = sessionCount == count,
                                onClick = { sessionCount = count },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ExerciseTypes(types = types, onToggle = { viewModel.toggleType(it) })
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.start(sessionCount) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("شروع تمرین")
                    }
                }
            }

            state.message?.let { message ->
                AppCard(color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (state.loading) {
                Text(
                    "در حال ساخت سؤال‌ها…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AppCard(color = MaterialTheme.colorScheme.surfaceVariant) {
                Row {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "هشت نوع تمرین وجود دارد: کلمه به معنی، معنی به کلمه، شنیداری، تعریف، جای خالی، املا، مترادف/متضاد و معنی در جمله. اگر داده‌ی لازم برای یک کلمه در فرهنگ نباشد، آن نوع سؤال ساخته نمی‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseTypes(types: Set<ExerciseType>, onToggle: (ExerciseType) -> Unit) {
    Text("نوع تمرین", style = MaterialTheme.typography.labelMedium)
    Spacer(Modifier.height(6.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ExerciseType.entries.forEach { type ->
            TagPill(
                text = type.titleFa,
                selected = types.contains(type),
                onClick = { onToggle(type) },
            )
        }
    }
}

@Composable
private fun QuestionScreen(
    viewModel: PracticeViewModel,
    question: ExerciseQuestion,
    index: Int,
    total: Int,
    selectedIndex: Int?,
    typedAnswer: String,
    checked: Boolean,
    lastCorrect: Boolean?,
) {
    LaunchedEffect(question.id) {
        if (question.type == ExerciseType.LISTENING) {
            viewModel.speak(question.word)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        ScreenHeader(
            title = "تمرین",
            subtitle = "سؤال ${toPersianDigits((index + 1).toString())} از ${toPersianDigits(total.toString())}",
        )
        LinearProgressIndicator(
            progress = { (index + if (checked) 1 else 0).toFloat() / total },
            modifier = Modifier.fillMaxWidth().height(6.dp),
        )
        Spacer(Modifier.height(16.dp))
        AppCard {
            Column {
                TagPill(question.type.titleFa)
                Spacer(Modifier.height(10.dp))
                if (question.type == ExerciseType.LISTENING) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { viewModel.speak(question.word) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("پخش تلفظ")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(question.prompt, style = MaterialTheme.typography.titleMedium)
                } else if (isPersianPrompt(question.type)) {
                    Text(question.prompt, style = MaterialTheme.typography.headlineSmall)
                } else {
                    EnglishText(
                        question.prompt,
                        fontSize = if (question.type == ExerciseType.EN_TO_FA) 32.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                question.hint?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                question.exampleEn?.let {
                    Spacer(Modifier.height(8.dp))
                    EnglishText(it, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (question.typedAnswer != null) {
            OutlinedTextField(
                value = typedAnswer,
                onValueChange = viewModel::updateTypedAnswer,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("املای انگلیسی کلمه") },
                enabled = !checked,
                singleLine = true,
            )
        } else {
            question.options.forEachIndexed { optionIndex, option ->
                val isCorrectOption = checked && optionIndex == question.correctIndex
                val isWrongSelection = checked && optionIndex == selectedIndex && optionIndex != question.correctIndex
                val background = when {
                    isCorrectOption -> MaterialTheme.colorScheme.secondaryContainer
                    isWrongSelection -> MaterialTheme.colorScheme.errorContainer
                    optionIndex == selectedIndex -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(background, RoundedCornerShape(16.dp))
                        .clickable(enabled = !checked) { viewModel.selectOption(optionIndex) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = option,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (isCorrectOption) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    } else if (isWrongSelection) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (!checked) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = viewModel::checkAnswer,
                enabled = if (question.typedAnswer != null) typedAnswer.isNotBlank() else selectedIndex != null,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            ) { Text("بررسی پاسخ") }
        } else {
            Spacer(Modifier.height(12.dp))
            AppCard(color = if (lastCorrect == true) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            }) {
                Column {
                    Text(
                        if (lastCorrect == true) "پاسخ درست بود" else "پاسخ درست نبود",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "پاسخ صحیح: ${question.correctAnswer}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(question.explanation, style = MaterialTheme.typography.bodySmall)
                    question.exampleEn?.let {
                        Spacer(Modifier.height(6.dp))
                        EnglishText(it, fontSize = 13.sp)
                        if (question.exampleFa != null) {
                            Text(question.exampleFa, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = viewModel::next,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            ) {
                Text(if (index + 1 >= total) "دیدن نتیجه" else "سؤال بعدی")
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun PracticeSummary(
    attempts: List<PracticeAttempt>,
    onDone: () -> Unit,
    onAgain: () -> Unit,
) {
    val correct = attempts.count { it.correct }
    val wrong = attempts.filter { !it.correct }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        ScreenHeader(title = "نتیجه تمرین", onBack = onDone)
        AppCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${toPersianDigits(correct.toString())} از ${toPersianDigits(attempts.size.toString())}",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("پاسخ درست", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { if (attempts.isEmpty()) 0f else correct.toFloat() / attempts.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (wrong.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.CheckCircle,
                title = "همه‌ی پاسخ‌ها درست بود",
                body = "کلمه‌های این جلسه طبق زمان‌بندی SM-2 به‌روزرسانی شدند.",
            )
        } else {
            Text("پاسخ‌های اشتباه و توضیح درست", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            wrong.forEach { attempt ->
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        EnglishText(attempt.question.word, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "پاسخ صحیح: ${attempt.question.correctAnswer}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(attempt.question.explanation, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onDone, modifier = Modifier.weight(1f)) { Text("پایان") }
            OutlinedButton(onClick = onAgain, modifier = Modifier.weight(1f)) { Text("جلسه جدید") }
        }
        Spacer(Modifier.height(28.dp))
    }
}

private fun isPersianPrompt(type: ExerciseType): Boolean = when (type) {
    ExerciseType.FA_TO_EN, ExerciseType.SPELLING -> true
    else -> false
}
