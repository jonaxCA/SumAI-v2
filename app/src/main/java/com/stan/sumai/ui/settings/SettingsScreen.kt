package com.stan.sumai.ui.settings

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stan.sumai.BuildConfig
import com.stan.sumai.R
import com.stan.sumai.data.AppSettings
import com.stan.sumai.data.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val settings = AppSettings.get(LocalContext.current)
    val themeMode by settings.themeMode.collectAsStateWithLifecycle()
    val fontSize by settings.fontSize.collectAsStateWithLifecycle()
    val summaryLength by settings.summaryLength.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back)) } },
                title = { Text(stringResource(R.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionTitle(R.string.settings_section_appearance)
            SettingsCard {
                Label(R.string.settings_theme)
                Choice(
                    options = listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark),
                    selected = themeMode.ordinal,
                    onSelect = { settings.setThemeMode(ThemeMode.entries[it]) }
                )
                Divider()
                Label(R.string.settings_font_size)
                Choice(
                    options = listOf(R.string.font_size_small, R.string.font_size_medium, R.string.font_size_large),
                    selected = fontSize,
                    onSelect = settings::setFontSize
                )
                // Vista previa: el texto cambia de tamaño con una transición suave.
                val scale by animateFloatAsState(AppSettings.fontScale(fontSize), label = "fontPreview")
                val body = MaterialTheme.typography.bodyLarge
                Text(
                    stringResource(R.string.font_size_preview),
                    style = body.copy(fontSize = body.fontSize * scale, lineHeight = body.lineHeight * scale),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            SectionTitle(R.string.settings_section_summary)
            SettingsCard {
                Label(R.string.settings_summary_length)
                Choice(
                    options = listOf(R.string.summary_length_short, R.string.summary_length_medium, R.string.summary_length_long),
                    selected = summaryLength,
                    onSelect = settings::setSummaryLength
                )
                AnimatedContent(
                    targetState = summaryLength,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "lengthDesc"
                ) { length ->
                    Text(
                        stringResource(
                            when (length) {
                                0 -> R.string.summary_length_short_desc
                                2 -> R.string.summary_length_long_desc
                                else -> R.string.summary_length_medium_desc
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            SectionTitle(R.string.settings_section_about)
            SettingsCard(padded = false) {
                InfoRow(R.string.settings_version, value = BuildConfig.VERSION_NAME)
                Divider()
                InfoRow(R.string.settings_privacy, onClick = { dialog = R.string.privacy_message })
                Divider()
                InfoRow(R.string.settings_about, onClick = { dialog = R.string.about_message })
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    dialog?.let { message ->
        AlertDialog(
            onDismissRequest = { dialog = null },
            title = {
                Text(stringResource(if (message == R.string.privacy_message) R.string.settings_privacy else R.string.settings_about))
            },
            text = { Text(stringResource(message)) },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.action_close)) } }
        )
    }
}

@Composable
private fun SectionTitle(@StringRes text: Int) {
    Text(
        stringResource(text).uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingsCard(padded: Boolean = true, content: @Composable () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(if (padded) Modifier.padding(18.dp) else Modifier) { content() }
    }
}

@Composable
private fun Label(@StringRes text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
private fun Divider() {
    HorizontalDivider(Modifier.padding(vertical = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Choice(options: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, label ->
            SegmentedButton(
                selected = index == selected,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size)
            ) { Text(stringResource(label)) }
        }
    }
}

@Composable
private fun InfoRow(@StringRes title: Int, value: String? = null, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (value != null) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (onClick != null) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
