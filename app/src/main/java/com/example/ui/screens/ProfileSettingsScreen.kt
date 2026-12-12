package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AssistantSettings
import com.example.data.local.ChatFontSizeOption
import com.example.data.local.VoiceGenderOption
import com.example.data.local.VoiceLocaleOption
import com.example.data.model.ChatPersonality
import com.example.data.model.FeatureConfig
import com.example.data.model.UserProfile
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBright
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SilverText
import com.example.ui.theme.StatusError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ProfileSettingsScreen(
    displayName: String,
    userId: String,
    photoUrl: String?,
    userProfile: UserProfile?,
    featureConfig: FeatureConfig,
    settings: AssistantSettings,
    isAdminUser: Boolean,
    activeHasMessages: Boolean,
    onBack: () -> Unit,
    onTtsChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onFontSizeChange: (ChatFontSizeOption) -> Unit,
    onLocaleChange: (VoiceLocaleOption) -> Unit,
    onGenderChange: (VoiceGenderOption) -> Unit,
    onPersonalityChange: (ChatPersonality) -> Unit,
    onBuildExportText: () -> String,
    onShowToast: (String) -> Unit,
    onOpenUpgrade: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onClearHistory: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showLanguageMenu by remember { mutableStateOf(false) }
    var showVoiceMenu by remember { mutableStateOf(false) }
    var showPersonalityMenu by remember { mutableStateOf(false) }
    var showFontSizeMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val exportConvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            try {
                val exported = onBuildExportText()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exported.toByteArray(Charsets.UTF_8))
                }
                onShowToast("Conversation exported.")
            } catch (e: Exception) {
                onShowToast(e.localizedMessage ?: "Export failed.")
            }
        }
    }

    val todayUtc = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
    }
    val plan = userProfile?.effectivePlan(isAdminUser) ?: if (isAdminUser) "PRO" else "FREE"
    val daysLeft = userProfile?.daysRemaining() ?: 0
    val dailyLimit = when {
        isAdminUser || plan == "PRO" -> featureConfig.proDailyLimit
        plan == "PLUS" -> featureConfig.plusDailyLimit
        else -> featureConfig.freeDailyLimit
    }
    val usedToday = if (userProfile?.lastUsageDate == todayUtc) userProfile.dailyRequestsUsed else 0L
    val progress = (usedToday.toFloat() / dailyLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_cd),
                        tint = SilverText
                    )
                }
                Text(
                    text = "Settings & Profile",
                    style = MaterialTheme.typography.titleLarge,
                    color = SilverText
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Profile Identity Header
                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, DarkOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .border(
                                    2.dp,
                                    Brush.linearGradient(listOf(NeonViolet, PlasmaMagenta, CyberTeal)),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = "$displayName avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.dark_gpt_logo),
                                    contentDescription = stringResource(id = R.string.logo_cd),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SilverText
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val badgeColor = when {
                                    isAdminUser -> Color(0xFFFFD54F)
                                    plan == "PRO" -> CyberTeal
                                    plan == "PLUS" -> PlasmaMagenta
                                    else -> NeonViolet
                                }
                                val badgeLabel = if (isAdminUser) "ADMIN • PLUS+PRO" else plan
                                Surface(
                                    color = badgeColor.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, badgeColor)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "ID: DarkGPT_${userId.take(8)} • Total AI calls: ${userProfile?.totalRequests ?: 0}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver
                            )
                        }
                    }
                }

                // Plan & Daily Usage Quota Card
                Surface(
                    color = DarkSurfaceElevated,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = CyberTeal)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$plan Plan Daily Usage",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SilverText
                                )
                            }
                            Text(
                                text = "$usedToday / $dailyLimit",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyberTeal
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = if (plan == "PRO") CyberTeal else NeonViolet,
                            trackColor = DarkSurfaceBright,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    isAdminUser -> "Admin Mode: Plus & Pro all active"
                                    plan == "PRO" -> "Pro active ($daysLeft days left • ${featureConfig.proDailyLimit}/day)"
                                    plan == "PLUS" -> "Plus active ($daysLeft days left • ${featureConfig.plusDailyLimit}/day)"
                                    else -> "Free tier (${featureConfig.freeDailyLimit}/day) • Plus 199 / Pro 499"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSilver,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenUpgrade) {
                                Text(
                                    text = if (isAdminUser) "Plans" else if (plan == "FREE") "Upgrade" else "Manage Plan",
                                    color = NeonViolet,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (isAdminUser) {
                    SettingsActionRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        iconTint = PlasmaMagenta,
                        title = "Admin Dashboard",
                        trailingText = "Manage",
                        onClick = onOpenAdminDashboard,
                        testTag = "setting_admin_dashboard_row"
                    )
                }

                // Language selector
                Box {
                    SettingsActionRow(
                        icon = Icons.Rounded.Language,
                        iconTint = Color(0xFF4FC3F7),
                        title = "Language",
                        trailingText = settings.voiceLocale.label,
                        onClick = { showLanguageMenu = true },
                        testTag = "setting_language_row"
                    )
                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false },
                        containerColor = DarkSurfaceElevated
                    ) {
                        VoiceLocaleOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label, color = SilverText) },
                                onClick = {
                                    onLocaleChange(option)
                                    showLanguageMenu = false
                                }
                            )
                        }
                    }
                }

                // AI Personality selector
                Box {
                    SettingsActionRow(
                        icon = Icons.Rounded.Psychology,
                        iconTint = CyberTeal,
                        title = "AI Personality",
                        trailingText = settings.personality.label,
                        onClick = { showPersonalityMenu = true },
                        testTag = "setting_personality_row"
                    )
                    DropdownMenu(
                        expanded = showPersonalityMenu,
                        onDismissRequest = { showPersonalityMenu = false },
                        containerColor = DarkSurfaceElevated
                    ) {
                        ChatPersonality.entries.forEach { p ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(p.label, color = SilverText, fontWeight = FontWeight.SemiBold)
                                        Text(p.tagline, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                    }
                                },
                                onClick = {
                                    onPersonalityChange(p)
                                    showPersonalityMenu = false
                                }
                            )
                        }
                    }
                }

                // Theme row
                SettingsActionRow(
                    icon = Icons.Rounded.Palette,
                    iconTint = NeonViolet,
                    title = "Theme",
                    trailingText = "Dark Purple",
                    onClick = { showThemeDialog = true },
                    testTag = "setting_theme_row"
                )

                // Voice gender selector
                Box {
                    SettingsActionRow(
                        icon = Icons.Rounded.RecordVoiceOver,
                        iconTint = PlasmaMagenta,
                        title = "AI Voice",
                        trailingText = settings.voiceGender.label,
                        onClick = { showVoiceMenu = true },
                        testTag = "setting_voice_row"
                    )
                    DropdownMenu(
                        expanded = showVoiceMenu,
                        onDismissRequest = { showVoiceMenu = false },
                        containerColor = DarkSurfaceElevated
                    ) {
                        VoiceGenderOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label, color = SilverText) },
                                onClick = {
                                    onGenderChange(option)
                                    showVoiceMenu = false
                                }
                            )
                        }
                    }
                }

                // Chat Font Size selector
                Box {
                    SettingsActionRow(
                        icon = Icons.Rounded.FormatSize,
                        iconTint = NeonViolet,
                        title = "Chat Font Size",
                        trailingText = settings.fontSize.label,
                        onClick = { showFontSizeMenu = true },
                        testTag = "setting_font_size_row"
                    )
                    DropdownMenu(
                        expanded = showFontSizeMenu,
                        onDismissRequest = { showFontSizeMenu = false },
                        containerColor = DarkSurfaceElevated
                    ) {
                        ChatFontSizeOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text("${option.label} (${option.bodySp}sp)", color = SilverText) },
                                onClick = {
                                    onFontSizeChange(option)
                                    showFontSizeMenu = false
                                }
                            )
                        }
                    }
                }

                // Sound / TTS toggle
                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, DarkOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = CyberTeal, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sound & Female Voice", style = MaterialTheme.typography.bodyLarge, color = SilverText)
                            Text("Speak AI replies & video narrations", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                        }
                        Switch(
                            checked = settings.ttsEnabled,
                            onCheckedChange = onTtsChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeonViolet,
                                uncheckedTrackColor = DarkSurfaceBright
                            ),
                            modifier = Modifier.testTag("setting_tts_switch")
                        )
                    }
                }

                // Notifications toggle
                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, DarkOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notifications", style = MaterialTheme.typography.bodyLarge, color = SilverText)
                            Text("Completion alerts for renders & summaries", style = MaterialTheme.typography.bodySmall, color = MutedSilver)
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onNotificationsChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeonViolet,
                                uncheckedTrackColor = DarkSurfaceBright
                            ),
                            modifier = Modifier.testTag("setting_notifications_switch")
                        )
                    }
                }

                SettingsActionRow(
                    icon = Icons.Rounded.Download,
                    iconTint = CyberTeal,
                    title = "Export Current Conversation",
                    trailingText = if (activeHasMessages) ".txt" else "Empty",
                    onClick = {
                        if (activeHasMessages) {
                            try {
                                exportConvLauncher.launch("darkgpt_chat_${System.currentTimeMillis()}.txt")
                            } catch (_: Exception) {
                                onShowToast("No file manager available to export conversation.")
                            }
                        } else {
                            onShowToast("Start or open a conversation first to export.")
                        }
                    },
                    testTag = "setting_export_chat_row"
                )

                SettingsActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    iconTint = StatusError,
                    title = "Clear All Chat History",
                    trailingText = "",
                    onClick = { showClearConfirm = true },
                    testTag = "setting_clear_history_row"
                )

                SettingsActionRow(
                    icon = Icons.Rounded.Security,
                    iconTint = CyberTeal,
                    title = "Privacy & Security",
                    trailingText = "",
                    onClick = { showPrivacyDialog = true },
                    testTag = "setting_privacy_row"
                )

                SettingsActionRow(
                    icon = Icons.Rounded.DeleteForever,
                    iconTint = StatusError,
                    title = "Delete Account & Data",
                    trailingText = "",
                    onClick = { showDeleteAccountConfirm = true },
                    testTag = "setting_delete_account_row"
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = StatusError)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = StatusError
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = MutedSilver,
            title = { Text("Clear Chat History?") },
            text = { Text("This permanently removes your saved Dark GPT chat history from your account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text("Clear", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = MutedSilver,
            title = { Text("Delete Account Permanently?") },
            text = {
                Text("This permanently erases your Dark GPT cloud profile, chat history, saved studio metadata, and local creations.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text("Delete Account", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = MutedSilver,
            title = { Text("Privacy & Security") },
            text = {
                Text(
                    "Your chats, documents, and AI creations are protected by Google Sign-In, Firebase App Check, MIME & file-size validation (8 MB cap), server-enforced daily rate limits, and strict Firestore owner-only security rules."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("OK", color = NeonViolet)
                }
            }
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = MutedSilver,
            title = { Text("Dark Purple Theme") },
            text = {
                Text(
                    "Dark GPT uses the high-contrast Dark Obsidian & Neon Violet theme across all AI studios for comfortable OLED readability."
                )
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("OK", color = NeonViolet)
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    trailingText: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DarkOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge, color = SilverText, modifier = Modifier.weight(1f))
            if (trailingText.isNotBlank()) {
                Text(trailingText, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MutedSilver,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
