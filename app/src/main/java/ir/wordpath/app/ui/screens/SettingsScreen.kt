package ir.wordpath.app.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.wordpath.app.AppContainer
import ir.wordpath.app.BuildConfig
import ir.wordpath.app.ui.appViewModel
import ir.wordpath.app.ui.components.AppCard
import ir.wordpath.app.ui.components.ScreenHeader
import ir.wordpath.app.ui.components.TagPill
import ir.wordpath.app.ui.viewmodel.SettingsViewModel
import ir.wordpath.app.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
) {
    val viewModel: SettingsViewModel = appViewModel(container)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tts by viewModel.ttsStatus.collectAsStateWithLifecycle()
    val dictionaryCount by viewModel.dictionaryCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var reminderHour by remember { mutableIntStateOf(settings.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(settings.reminderMinute) }
    var waitingForPermission by remember { mutableStateOf(false) }

    LaunchedEffect(settings.reminderHour, settings.reminderMinute) {
        reminderHour = settings.reminderHour
        reminderMinute = settings.reminderMinute
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.setReminders(true, reminderHour, reminderMinute)
            scope.launch { snackbar.showSnackbar("یادآوری روزانه فعال شد.") }
        } else {
            scope.launch { snackbar.showSnackbar("بدون اجازه‌ی اعلان، یادآوری نمایش داده نمی‌شود.") }
        }
        waitingForPermission = false
    }

    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            ScreenHeader(title = "تنظیمات", onBack = onBack)
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppCard {
                    Column {
                        Text("ظاهر", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("حالت نمایش", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TagPill("سیستم", settings.themeMode == "system") { viewModel.setTheme("system") }
                            TagPill("روشن", settings.themeMode == "light") { viewModel.setTheme("light") }
                            TagPill("تاریک", settings.themeMode == "dark") { viewModel.setTheme("dark") }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "اندازه‌ی متن: ${toPersianDigits((settings.fontScale * 100).toInt().toString())}٪",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Slider(
                            value = settings.fontScale,
                            onValueChange = { viewModel.setFontScale(it) },
                            valueRange = 0.85f..1.35f,
                        )
                    }
                }

                AppCard {
                    Column {
                        Text("یادگیری", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("هدف روزانه", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = {
                                viewModel.setDailyGoal((settings.dailyGoal - 5).coerceAtLeast(3))
                            }) { Text("−") }
                            Text(
                                toPersianDigits(settings.dailyGoal.toString()),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            OutlinedButton(onClick = {
                                viewModel.setDailyGoal((settings.dailyGoal + 5).coerceAtMost(200))
                            }) { Text("+") }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("لهجه‌ی تلفظ", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TagPill("آمریکایی", settings.accent == "US") { viewModel.setAccent("US") }
                            TagPill("بریتانیایی", settings.accent == "UK") { viewModel.setAccent("UK") }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "سرعت پخش: ${toPersianDigits(String.format("%.1f", settings.speechRate))}×",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Slider(
                            value = settings.speechRate,
                            onValueChange = { viewModel.setSpeechRate(it) },
                            valueRange = 0.5f..1.6f,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("نمایش آوانگاری IPA", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(checked = settings.showIpa, onCheckedChange = { viewModel.setShowIpa(it) })
                        }
                    }
                }

                AppCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("تلفظ آفلاین", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "موتور دستگاه: ${tts.engineLabel ?: "در حال شناسایی…"}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "صدای آفلاین آمریکایی: ${triState(tts.offlineUs)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "صدای آفلاین بریتانیایی: ${triState(tts.offlineUk)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (tts.error != null) {
                            Text(tts.error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "WordPath هیچ مجوز اینترنتی ندارد. اگر موتور تلفظ دستگاه بسته‌ی صوتی آفلاین نداشته باشد، " +
                                "باید از تنظیمات اندروید نصب شود. در غیر این صورت تلفظ ممکن است پخش نشود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.testSpeech() }) { Text("آزمایش تلفظ") }
                            OutlinedButton(onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent("com.android.settings.TTS_SETTINGS")
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }.onFailure {
                                    context.startActivity(
                                        Intent(Settings.ACTION_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            }) { Text("تنظیمات صدا") }
                        }
                    }
                }

                AppCard {
                    Column {
                        Text("یادآوری مرور", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "یادآوری روزانه (بدون اینترنت)",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = settings.remindersEnabled,
                                onCheckedChange = { enabled ->
                                    if (!enabled) {
                                        viewModel.setReminders(false, reminderHour, reminderMinute)
                                    } else if (
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        waitingForPermission = true
                                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.setReminders(true, reminderHour, reminderMinute)
                                    }
                                },
                            )
                        }
                        if (waitingForPermission) {
                            Text(
                                "در انتظار اجازه‌ی اعلان…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    reminderHour = hour
                                    reminderMinute = minute
                                    if (settings.remindersEnabled) {
                                        viewModel.setReminders(true, hour, minute)
                                    }
                                },
                                reminderHour,
                                reminderMinute,
                                true,
                            ).show()
                        }) {
                            Text(
                                "ساعت یادآوری: ${toPersianDigits(twoDigits(reminderHour))}:" +
                                    toPersianDigits(twoDigits(reminderMinute)),
                            )
                        }
                    }
                }

                AppCard(onClick = onOpenBackup) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("پشتیبان‌گیری و بازیابی", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "خروجی JSON و CSV، بازیابی از فایل",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("باز کردن", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }

                AppCard {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("درباره WordPath", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("نسخه ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "واژه‌نامه‌ی آفلاین: ${toPersianDigits((dictionaryCount ?: 0).toString())} مدخل، " +
                                "برگرفته از ویکی‌واژه (CC BY-SA 4.0)، CMUdict و Tatoeba.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "کد برنامه بدون مجوز اینترنت اجرا می‌شود و همه‌ی داده‌های شخصی در حافظه‌ی همین دستگاه می‌مانند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "مجوزها و منابع در THIRD_PARTY_NOTICES.md در مخزن پروژه ثبت شده‌اند.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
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

private fun triState(value: Boolean?): String = when (value) {
    true -> "دارد"
    false -> "ندارد"
    null -> "نامشخص"
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')
