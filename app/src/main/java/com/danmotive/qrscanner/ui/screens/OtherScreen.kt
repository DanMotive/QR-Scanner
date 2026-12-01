package com.danmotive.qrscanner.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.danmotive.qrscanner.BuildConfig
import com.danmotive.qrscanner.R
import com.danmotive.qrscanner.data.AppLanguage
import com.danmotive.qrscanner.data.ThemeMode
import com.danmotive.qrscanner.ui.updates.UpdateState
import java.text.DateFormat
import java.util.Date

private const val GITHUB_URL =
    "https://github.com/DanMotive/QR-Scanner"

private const val TELEGRAM_URL =
    "https://t.me/danmotivestudio"

@Composable
fun OtherScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    updateState: UpdateState,
    nextUpdateCheckAt: Long?,
    onCheckUpdates: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val openError = stringResource(R.string.error_link)
    val checkUpdatesTitle = stringResource(R.string.settings_updates)
    val openReleaseTitle = stringResource(R.string.updates_open_release)
    val checkingUpdatesText = stringResource(R.string.updates_checking)
    val noUpdatesText = stringResource(R.string.updates_no_updates)
    val updateErrorText = stringResource(R.string.updates_check_failed)
    val rateLimitedText = if (nextUpdateCheckAt != null) {
        val locale = LocalConfiguration.current.locales[0]
        val availableAt = DateFormat.getDateTimeInstance(
            DateFormat.SHORT,
            DateFormat.SHORT,
            locale
        ).format(Date(nextUpdateCheckAt))
        stringResource(R.string.updates_rate_limited, availableAt)
    } else {
        null
    }
    val availableUpdateText = stringResource(
        R.string.updates_available_version,
        (updateState as? UpdateState.Available)?.version.orEmpty()
    )

    val updatesValue = when {
        updateState is UpdateState.Checking -> checkingUpdatesText
        updateState is UpdateState.Available -> availableUpdateText
        updateState == UpdateState.Error -> updateErrorText
        nextUpdateCheckAt != null -> rateLimitedText
        updateState == UpdateState.NoUpdates -> noUpdatesText
        else -> null
    }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val themeName = stringResource(
        when (themeMode) {
            ThemeMode.SYSTEM -> R.string.settings_theme_system
            ThemeMode.LIGHT -> R.string.settings_theme_light
            ThemeMode.DARK -> R.string.settings_theme_dark
        }
    )

    val languageName = stringResource(
        when (language) {
            AppLanguage.SYSTEM -> R.string.settings_language_system
            AppLanguage.RU -> R.string.language_russian
            AppLanguage.EN -> R.string.language_english
        }
    )

    val openUrl: (String) -> Unit = { url ->
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                openError,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_section_preferences)) {
            SettingRow(
                title = stringResource(R.string.settings_theme),
                icon = Icons.Filled.DarkMode,
                value = themeName,
                onClick = { showThemeDialog = true }
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            SettingRow(
                title = stringResource(R.string.settings_language),
                icon = Icons.Filled.Language,
                value = languageName,
                onClick = { showLanguageDialog = true }
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            SettingRow(
                title = stringResource(R.string.history_title),
                icon = Icons.Filled.History,
                onClick = onHistoryClick
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_section_project)) {
            SettingRow(
                title = stringResource(R.string.settings_github),
                icon = Icons.Filled.Code,
                onClick = { openUrl(GITHUB_URL) }
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            SettingRow(
                title = stringResource(R.string.settings_telegram),
                icon = Icons.AutoMirrored.Filled.Send,
                onClick = { openUrl(TELEGRAM_URL) }
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            SettingRow(
                title = if (updateState is UpdateState.Available) {
                    openReleaseTitle
                } else {
                    checkUpdatesTitle
                },
                icon = Icons.Filled.SystemUpdate,
                value = updatesValue,
                loading = updateState == UpdateState.Checking,
                enabled = updateState != UpdateState.Checking &&
                        (updateState is UpdateState.Available || nextUpdateCheckAt == null),
                pulseValue = updateState is UpdateState.Available,
                onClick = {
                    if (updateState is UpdateState.Available) {
                        openUrl("$GITHUB_URL/releases/latest")
                    } else {
                        onCheckUpdates()
                    }
                }
            )
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            shape = MaterialTheme.shapes.medium,
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.settings_theme_dialog_title)) },
            text = {
                Column {
                    OptionRow(
                        title = stringResource(R.string.settings_theme_system),
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = {
                            onThemeModeChange(ThemeMode.SYSTEM)
                            showThemeDialog = false
                        }
                    )

                    OptionRow(
                        title = stringResource(R.string.settings_theme_light),
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = {
                            onThemeModeChange(ThemeMode.LIGHT)
                            showThemeDialog = false
                        }
                    )

                    OptionRow(
                        title = stringResource(R.string.settings_theme_dark),
                        selected = themeMode == ThemeMode.DARK,
                        onClick = {
                            onThemeModeChange(ThemeMode.DARK)
                            showThemeDialog = false
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            shape = MaterialTheme.shapes.medium,
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.settings_language_dialog_title)) },
            text = {
                Column {
                    OptionRow(
                        title = stringResource(R.string.settings_language_system),
                        selected = language == AppLanguage.SYSTEM,
                        onClick = {
                            onLanguageChange(AppLanguage.SYSTEM)
                            showLanguageDialog = false
                        }
                    )

                    OptionRow(
                        title = stringResource(R.string.language_russian),
                        selected = language == AppLanguage.RU,
                        onClick = {
                            onLanguageChange(AppLanguage.RU)
                            showLanguageDialog = false
                        }
                    )

                    OptionRow(
                        title = stringResource(R.string.language_english),
                        selected = language == AppLanguage.EN,
                        onClick = {
                            onLanguageChange(AppLanguage.EN)
                            showLanguageDialog = false
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}

@Composable
private fun OptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )

        Text(
            text = title,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    value: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    pulseValue: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (enabled || loading) 1f else 0.6f
                )
            )
            if (value != null) {
                if (pulseValue) {
                    val transition = rememberInfiniteTransition(label = "update")
                    val scale by transition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.15f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 600),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "update_scale"
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            scaleX = scale
                            scaleY = scale
                        }
                    )
                } else {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
        } else if (enabled) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
