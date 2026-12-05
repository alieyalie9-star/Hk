package ir.wordpath.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.wordpath.app.AppContainer
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.EnglishText
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.TagPill
import ir.wordpath.app.ui.viewmodel.AssistantViewModel
import ir.wordpath.app.util.toPersianDigits

@Composable
fun AssistantScreen(container: AppContainer) {
    val viewModel: AssistantViewModel = appViewModel(container)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var firstWord by remember { mutableStateOf("") }
    var secondWord by remember { mutableStateOf("") }
    var exampleWord by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = "دستیار هوشمند",
            subtitle = "آفلاین، بدون ارسال داده به سرور",
        )
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppCard(color = MaterialTheme.colorScheme.primaryContainer) {
                Row {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "این دستیار از فرهنگ آفلاین، کلمه‌های ذخیره‌شده و تاریخچه‌ی مرور تو استفاده می‌کند. " +
                            "هیچ اتصال اینترنتی وجود ندارد و متن تو جایی فرستاده نمی‌شود. " +
                            "اگر داده‌ای موجود نباشد، صریح گفته می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (state.loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Compare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("مقایسه‌ی دو کلمه", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = firstWord,
                            onValueChange = { firstWord = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("کلمه اول") },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = secondWord,
                            onValueChange = { secondWord = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("کلمه دوم") },
                            singleLine = true,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.compare(firstWord, secondWord) },
                        enabled = firstWord.isNotBlank() && secondWord.isNotBlank() && !state.loading,
                    ) { Text("مقایسه کن") }
                    if (state.comparing.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        ResultText(state.comparing)
                    }
                }
            }

            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("مثال برای کلمه", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = exampleWord,
                            onValueChange = { exampleWord = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("کلمه انگلیسی") },
                            singleLine = true,
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { viewModel.examples(exampleWord) },
                            enabled = exampleWord.isNotBlank() && !state.loading,
                        ) { Text("بساز") }
                    }
                    if (state.examplesText.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        ResultText(state.examplesText)
                    }
                }
            }

            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text("تحلیل اشتباهات", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "کلمه‌های پرضرر و الگوی خطاها را از تاریخچه‌ی خودت نشان می‌دهد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.mistakes() }, enabled = !state.loading) {
                        Text("تحلیل کن")
                    }
                    if (state.mistakesText.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        ResultText(state.mistakesText)
                    }
                }
            }

            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("مکالمه‌ی تمرینی", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "با کلمه‌های ذخیره‌شده‌ی تو یک مکالمه‌ی قالبی و کاملاً آفلاین ساخته می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.conversation() }, enabled = !state.loading) {
                        Text("ساخت مکالمه")
                    }
                    if (state.conversationText.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        ResultText(state.conversationText)
                    }
                }
            }

            AppCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("تمرین اختصاصی", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "پنج سؤال چهارگزینه‌ای از کلمه‌های خودت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.startQuiz() }, enabled = !state.loading) {
                        Text(if (state.quiz.isEmpty()) "شروع تمرین" else "تمرین جدید")
                    }
                    if (state.quizDone) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "امتیاز: ${toPersianDigits(state.quizScore.toString())} از " +
                                "${toPersianDigits(state.quiz.size.toString())}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (state.quiz.isNotEmpty()) {
                        val question = state.quiz[state.quizIndex]
                        Spacer(Modifier.height(12.dp))
                        TagPill(question.type.titleFa)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "سؤال ${toPersianDigits((state.quizIndex + 1).toString())} از " +
                                toPersianDigits(state.quiz.size.toString()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        EnglishText(
                            question.prompt,
                            fontSize = if (question.type == ir.wordpath.app.domain.ExerciseType.EN_TO_FA) 28.sp else 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        question.hint?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        question.options.forEachIndexed { index, option ->
                            val checked = state.quizChecked
                            val correctOption = checked && index == question.correctIndex
                            val wrongOption = checked && index == state.quizSelected && index != question.correctIndex
                            val bg = when {
                                correctOption -> MaterialTheme.colorScheme.secondaryContainer
                                wrongOption -> MaterialTheme.colorScheme.errorContainer
                                index == state.quizSelected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .background(bg, RoundedCornerShape(14.dp))
                                    .clickable(enabled = !checked) { viewModel.selectQuiz(index) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(option, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!state.quizChecked) {
                            Button(
                                onClick = { viewModel.checkQuiz() },
                                enabled = state.quizSelected != null,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("بررسی") }
                        } else {
                            AppCard(
                                color = if (state.quizCorrect == true) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                            ) {
                                Column {
                                    Text(
                                        if (state.quizCorrect == true) "درست بود" else
                                            "پاسخ صحیح: ${question.correctAnswer}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(question.explanation, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.nextQuiz() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (state.quizIndex + 1 >= state.quiz.size) "دیدن نتیجه" else "بعدی")
                            }
                        }
                    }
                }
            }

            AppCard(color = MaterialTheme.colorScheme.surfaceVariant) {
                Row {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "نسخه‌ی اولیه‌ی دستیار عمداً بدون مدل زبانی ابری کار می‌کند. پاسخ‌ها از قالب‌های محلی و داده‌های فرهنگ ساخته می‌شوند و ادعای بیش از داده‌ها نمی‌کنند.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ResultText(text: String) {
    SelectionContainer {
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}
