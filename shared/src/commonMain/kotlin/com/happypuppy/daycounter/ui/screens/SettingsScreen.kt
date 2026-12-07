package com.happypuppy.daycounter.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happypuppy.daycounter.data.preferences.AppTheme
import com.happypuppy.daycounter.data.preferences.DataStoreManager
import com.happypuppy.daycounter.data.preferences.DateFormat
import com.happypuppy.daycounter.data.preferences.displayNameRes
import com.happypuppy.daycounter.data.preferences.formatDate
import com.happypuppy.daycounter.platform.LocalAppVersionProvider
import com.happypuppy.daycounter.platform.LocalHapticsController
import com.happypuppy.daycounter.platform.LocalPlatformCapabilities
import com.happypuppy.daycounter.platform.LocalStoreReviewOpener
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.common_back
import com.happypuppy.daycounter.resources.common_selected
import com.happypuppy.daycounter.resources.happy_puppy_logo_badge
import com.happypuppy.daycounter.resources.happy_puppy_logo_mark
import com.happypuppy.daycounter.resources.settings_about
import com.happypuppy.daycounter.resources.settings_about_copyright
import com.happypuppy.daycounter.resources.settings_about_description
import com.happypuppy.daycounter.resources.settings_about_ok
import com.happypuppy.daycounter.resources.settings_about_rights
import com.happypuppy.daycounter.resources.settings_about_title
import com.happypuppy.daycounter.resources.settings_about_version
import com.happypuppy.daycounter.resources.settings_date_format_example
import com.happypuppy.daycounter.resources.settings_date_format_label
import com.happypuppy.daycounter.resources.settings_date_format_preview
import com.happypuppy.daycounter.resources.settings_date_format_select
import com.happypuppy.daycounter.resources.settings_date_format_title
import com.happypuppy.daycounter.resources.settings_dynamic_color
import com.happypuppy.daycounter.resources.settings_dynamic_color_description
import com.happypuppy.daycounter.resources.settings_manage_categories
import com.happypuppy.daycounter.resources.settings_manage_categories_description
import com.happypuppy.daycounter.resources.settings_rate_app
import com.happypuppy.daycounter.resources.settings_section_appearance
import com.happypuppy.daycounter.resources.settings_section_categories
import com.happypuppy.daycounter.resources.settings_section_dates
import com.happypuppy.daycounter.resources.settings_section_general
import com.happypuppy.daycounter.resources.settings_section_support
import com.happypuppy.daycounter.resources.settings_studio_brand
import com.happypuppy.daycounter.resources.settings_theme
import com.happypuppy.daycounter.resources.settings_theme_dark
import com.happypuppy.daycounter.resources.settings_theme_light
import com.happypuppy.daycounter.resources.settings_theme_system
import com.happypuppy.daycounter.resources.settings_title
import com.happypuppy.daycounter.resources.settings_vibration
import com.happypuppy.daycounter.resources.settings_vibration_description
import com.happypuppy.daycounter.ui.layout.ADAPTIVE_CONTENT_MAX_WIDTH
import com.happypuppy.daycounter.util.currentLocalDate
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenCategories: () -> Unit) {
    val dataStoreManager = koinInject<DataStoreManager>()
    val capabilities = LocalPlatformCapabilities.current
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.common_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = ADAPTIVE_CONTENT_MAX_WIDTH)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsSectionHeader(stringResource(Res.string.settings_section_appearance))

                ThemeSelector(dataStoreManager)

                if (capabilities.supportsDynamicColor) {
                    DynamicColorSetting(dataStoreManager)
                }

                HorizontalDivider()

                SettingsSectionHeader(stringResource(Res.string.settings_section_general))

                VibrationSetting(dataStoreManager)

                HorizontalDivider()

                SettingsSectionHeader(stringResource(Res.string.settings_section_dates))

                DateFormatSetting(dataStoreManager)

                HorizontalDivider()

                SettingsSectionHeader(stringResource(Res.string.settings_section_categories))

                CategoryManagementSetting(onOpenCategories)

                HorizontalDivider()

                SettingsSectionHeader(stringResource(Res.string.settings_section_support))

                RateAppSetting()

                AboutSetting(onClick = { showAboutDialog = true })

                StudioColophonFooter()
            }
        }

        if (showAboutDialog) {
            AboutDialog(onDismiss = { showAboutDialog = false })
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
fun CategoryManagementSetting(onOpenCategories: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenCategories() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Category,
            contentDescription = null,
            modifier = Modifier
                .padding(end = 16.dp)
                .size(24.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.settings_manage_categories),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(Res.string.settings_manage_categories_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ThemeSelector(dataStoreManager: DataStoreManager) {
    val scope = rememberCoroutineScope()
    val currentTheme by dataStoreManager.themeFlow.collectAsState(initial = AppTheme.SYSTEM_DEFAULT)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
    ) {
        Text(
            text = stringResource(Res.string.settings_theme),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ThemeOption(
            title = stringResource(Res.string.settings_theme_system),
            icon = Icons.Outlined.Smartphone,
            selected = currentTheme == AppTheme.SYSTEM_DEFAULT,
            onClick = {
                scope.launch {
                    dataStoreManager.setTheme(AppTheme.SYSTEM_DEFAULT)
                }
            }
        )

        ThemeOption(
            title = stringResource(Res.string.settings_theme_light),
            icon = Icons.Outlined.LightMode,
            selected = currentTheme == AppTheme.LIGHT,
            onClick = {
                scope.launch {
                    dataStoreManager.setTheme(AppTheme.LIGHT)
                }
            }
        )

        ThemeOption(
            title = stringResource(Res.string.settings_theme_dark),
            icon = Icons.Outlined.DarkMode,
            selected = currentTheme == AppTheme.DARK,
            onClick = {
                scope.launch {
                    dataStoreManager.setTheme(AppTheme.DARK)
                }
            }
        )
    }
}

@Composable
fun ThemeOption(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(24.dp)
        )

        Text(title, modifier = Modifier.weight(1f))
    }
}

@Composable
fun DynamicColorSetting(dataStoreManager: DataStoreManager) {
    val scope = rememberCoroutineScope()
    val isEnabled by dataStoreManager.dynamicColorFlow.collectAsState(initial = false)

    SettingSwitch(
        title = stringResource(Res.string.settings_dynamic_color),
        description = stringResource(Res.string.settings_dynamic_color_description),
        checked = isEnabled,
        icon = Icons.Outlined.Palette,
        onCheckedChange = { enabled -> scope.launch { dataStoreManager.setDynamicColor(enabled) } }
    )
}

@Composable
fun VibrationSetting(dataStoreManager: DataStoreManager) {
    val haptics = LocalHapticsController.current
    val scope = rememberCoroutineScope()
    val isEnabled by dataStoreManager.vibrateEnabledFlow.collectAsState(initial = true)

    SettingSwitch(
        title = stringResource(Res.string.settings_vibration),
        description = stringResource(Res.string.settings_vibration_description),
        checked = isEnabled,
        icon = Icons.Outlined.Vibration,
        onCheckedChange = { enabled ->
            scope.launch {
                dataStoreManager.setVibrateEnabled(enabled)

                if (enabled) {
                    haptics.vibrate()
                }
            }
        }
    )
}

@Composable
fun SettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                role = Role.Switch
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(end = 16.dp)
                .size(24.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            thumbContent = if (checked) {
                {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                }
            } else {
                null
            }
        )
    }
}

@Composable
fun RateAppSetting() {
    val storeReviewOpener = LocalStoreReviewOpener.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { storeReviewOpener.openStoreReview() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Star,
            contentDescription = null,
            modifier = Modifier
                .padding(end = 16.dp)
                .size(24.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(Res.string.settings_rate_app),
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
fun AboutSetting(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            modifier = Modifier
                .padding(end = 16.dp)
                .size(24.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(Res.string.settings_about),
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
fun StudioColophonFooter() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(
            painter = painterResource(Res.drawable.happy_puppy_logo_badge),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(68.dp)
        )
        Text(
            text = stringResource(Res.string.settings_studio_brand),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

const val ABOUT_STUDIO_LOGO_TAG = "about_studio_logo"

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val versionInfo = LocalAppVersionProvider.current.fullVersionInfo

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Image(
                    painter = painterResource(Res.drawable.happy_puppy_logo_mark),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(40.dp)
                        .testTag(ABOUT_STUDIO_LOGO_TAG)
                )
                Text(
                    text = stringResource(Res.string.settings_studio_brand),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        title = { Text(stringResource(Res.string.settings_about_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(Res.string.settings_about_description))

                Spacer(modifier = Modifier.height(8.dp))

                Row {
                    Text(
                        text = stringResource(Res.string.settings_about_version),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(versionInfo)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(stringResource(Res.string.settings_about_copyright))
                Text(stringResource(Res.string.settings_about_rights))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.settings_about_ok))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFormatSetting(dataStoreManager: DataStoreManager) {
    val scope = rememberCoroutineScope()
    val currentFormat by dataStoreManager.dateFormatFlow.collectAsState(initial = DateFormat.SYSTEM)
    var showFormatOptions by remember { mutableStateOf(false) }
    val sampleDate = remember { currentLocalDate() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Today,
            contentDescription = null,
            modifier = Modifier
                .padding(end = 16.dp)
                .size(24.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.settings_date_format_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            val formattedDate = formatDate(sampleDate, currentFormat)

            ExposedDropdownMenuBox(
                expanded = showFormatOptions,
                onExpandedChange = { showFormatOptions = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = stringResource(currentFormat.displayNameRes),
                    onValueChange = { },
                    label = { Text(stringResource(Res.string.settings_date_format_label)) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = stringResource(Res.string.settings_date_format_select)
                        )
                    },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    readOnly = true
                )

                ExposedDropdownMenu(
                    expanded = showFormatOptions,
                    onDismissRequest = { showFormatOptions = false }
                ) {
                    DateFormat.entries.forEach { format ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(stringResource(format.displayNameRes))
                                    Text(
                                        text = stringResource(
                                            Res.string.settings_date_format_example,
                                            formatDate(sampleDate, format)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                scope.launch {
                                    dataStoreManager.setDateFormat(format)
                                }
                                showFormatOptions = false
                            },
                            trailingIcon = if (currentFormat == format) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = stringResource(Res.string.common_selected)
                                    )
                                }
                            } else null
                        )
                    }
                }
            }

            Text(
                text = stringResource(Res.string.settings_date_format_preview, formattedDate),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }
    }
}
