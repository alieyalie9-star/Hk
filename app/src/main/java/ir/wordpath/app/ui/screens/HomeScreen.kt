package ir.wordpath.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.wordpath.app.AppContainer
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.EnglishText
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.SpeakButton
import ir.wordpath.app.ui.components.StatTile
import ir.wordpath.app.ui.viewmodel.HomeViewModel
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.util.toPersianDigits

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenWord: (String) -> Unit,
    onAddWord: () -> Unit,
    onStartReview: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val viewModel: HomeViewModel = appViewModel(container)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snapshot = state.snapshot
    val progress = if (snapshot.dailyGoal > 0) {
        (snapshot.reviewedToday.toFloat() / snapshot.dailyGoal).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(
                title = "خانه",
                subtitle = "مسیر تو برای یادگیری واژه‌های انگلیسی",
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "تنظیمات")
                    }
                },
            )
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary,
                            ),
                        ),
                    )
                    .padding(20.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Today, contentDescription = null, tint = Color.White.copy(alpha = 0.9f))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "برنامه‌ی امروز",
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (snapshot.dueToday > 0) {
                            "${toPersianDigits(snapshot.dueToday.toString())} کلمه برای مرور آماده است"
                        } else {
                            "مرور امروز تمام شده"
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${toPersianDigits(snapshot.reviewedToday.toString())} از " +
                            "${toPersianDigits(snapshot.dailyGoal.toString())} هدف روزانه",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f),
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onStartReview,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            shape = RoundedCornerShape(50),
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("شروع مرور")
                        }
                        OutlinedButton(
                            onClick = onAddWord,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(50),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("افزودن کلمه")
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "کل کلمات",
                    value = toPersianDigits(snapshot.total.toString()),
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "مسلط",
                    value = toPersianDigits(snapshot.mastered.toString()),
                    icon = Icons.Rounded.CheckCircle,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "مرور امروز",
                    value = toPersianDigits(snapshot.dueToday.toString()),
                    icon = Icons.Rounded.EventAvailable,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "افزوده امروز",
                    value = toPersianDigits(snapshot.addedToday.toString()),
                    icon = Icons.Rounded.Add,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            AppCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("کلمه‌ی روز", style = MaterialTheme.typography.titleMedium)
                        if (state.word == null && state.loadingWord) {
                            Text(
                                "در حال آماده‌سازی…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val word = state.word
                    if (word != null) {
                        EnglishText(
                            text = word.term,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (word.ipaUs != null) {
                            Spacer(Modifier.height(2.dp))
                            EnglishText(
                                text = word.ipaUs!!,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = word.persianMeanings.take(3).joinToString("، "),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpeakButton(onClick = { viewModel.speak(word.term) })
                            OutlinedButton(onClick = { onOpenWord(word.term) }) {
                                Text("جزئیات کلمه")
                            }
                        }
                    } else if (!state.loadingWord) {
                        Text(
                            "کلمه‌ی روز در دسترس نیست. مطمئن شو دیتابیس فرهنگ نصب شده است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item {
            AppCard(onClick = onOpenReading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("متن‌خوانی", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "متن انگلیسی را بچسبان، روی هر کلمه بزن و معنی‌اش را ببین.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("باز کردن", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
