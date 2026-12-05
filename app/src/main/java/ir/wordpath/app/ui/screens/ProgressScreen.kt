package ir.wordpath.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.wordpath.app.AppContainer
import ir.wordpath.app.data.db.DailyStatEntity
import ir.wordpath.app.data.db.SavedWordEntity
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.EmptyState
import ir.wordpath.app.ui.components.EnglishText
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.StatTile
import ir.wordpath.app.ui.viewmodel.ProgressViewModel
import ir.wordpath.app.util.formatPersianNumber
import ir.wordpath.app.util.lastNDayKeys
import ir.wordpath.app.util.toPersianDigits
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProgressScreen(container: AppContainer, onOpenWord: (String) -> Unit) {
    val viewModel: ProgressViewModel = appViewModel(container)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val progress = state.progress

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = "پیشرفت",
            subtitle = "آمار واقعی از مرور و تمرین‌های تو",
            actions = {
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "به‌روزرسانی")
                }
            },
        )
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "کل کلمات",
                    value = formatPersianNumber(progress.total),
                    icon = Icons.Rounded.Insights,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "مسلط",
                    value = formatPersianNumber(progress.mastered),
                    icon = Icons.Rounded.CheckCircle,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "زنجیره روزانه",
                    value = "${toPersianDigits(progress.streak.toString())} روز",
                    icon = Icons.Rounded.Insights,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "مرور امروز",
                    value = formatPersianNumber(progress.reviewedToday),
                    icon = Icons.Rounded.Refresh,
                    modifier = Modifier.weight(1f),
                )
            }

            AppCard {
                Column {
                    Text("فعالیت هفت روز اخیر", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "تعداد مرورها در هر روز",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    WeeklyChart(progress.activity)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "درست امروز: ${formatPersianNumber(progress.correctToday)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            "نادرست امروز: ${formatPersianNumber(progress.wrongToday)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            AppCard {
                Column {
                    Text("وضعیت یادگیری", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    StatusRow("جدید", progress.newWords, progress.total, MaterialTheme.colorScheme.onSurfaceVariant)
                    StatusRow("در حال یادگیری", progress.learning, progress.total, MaterialTheme.colorScheme.primary)
                    StatusRow("تقریباً مسلط", progress.almost, progress.total, MaterialTheme.colorScheme.tertiary)
                    StatusRow("مسلط", progress.mastered, progress.total, MaterialTheme.colorScheme.secondary)
                    StatusRow("نیازمند مرور", progress.relearning, progress.total, MaterialTheme.colorScheme.error)
                }
            }

            AppCard {
                Column {
                    Text("کلمه‌های سخت‌تر", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    if (state.hardest.isEmpty()) {
                        Text(
                            "هنوز کلمه‌ای با پاسخ نادرست ثبت نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        state.hardest.forEach { word ->
                            HardWordRow(
                                word = word,
                                meaning = state.meanings[word.term],
                                onClick = { onOpenWord(word.term) },
                            )
                        }
                    }
                }
            }

            if (progress.total == 0) {
                EmptyState(
                    icon = Icons.Rounded.Insights,
                    title = "آمار از صفر شروع می‌شود",
                    body = "اولین کلمه را ذخیره کن و مرور را شروع کن؛ نمودارها از فعالیت واقعی تو ساخته می‌شوند.",
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusRow(label: String, value: Int, total: Int, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(110.dp),
        )
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else value.toFloat() / total },
            modifier = Modifier
                .weight(1f)
                .height(6.dp),
            color = color,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatPersianNumber(value),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WeeklyChart(activity: List<DailyStatEntity>) {
    val days = lastNDayKeys(7)
    val map = activity.associate { it.date to it.reviewed }
    val values = days.map { map[it] ?: 0 }
    val max = values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val formatter = SimpleDateFormat("dd", Locale.US)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEachIndexed { index, day ->
            val value = values[index]
            val barHeight = (value.toFloat() / max * 92f).coerceAtLeast(if (value == 0) 4f else 12f)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (value == 0) "" else toPersianDigits(value.toString()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(barHeight.dp)
                        .background(
                            if (value == 0) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(7.dp),
                        ),
                )
                Spacer(Modifier.height(4.dp))
                val label = runCatching { formatter.format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day)!!) }
                    .getOrDefault(day.takeLast(2))
                Text(
                    text = toPersianDigits(label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HardWordRow(word: SavedWordEntity, meaning: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            EnglishText(word.term, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                text = meaning ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Text(
            text = "${formatPersianNumber(word.wrongCount)} خطا",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.TextButton(onClick = onClick) { Text("مشاهده") }
    }
}
