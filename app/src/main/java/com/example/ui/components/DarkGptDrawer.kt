package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SilverText

enum class DrawerDestination {
    NEW_CHAT,
    IMAGE_GENERATOR,
    VIDEO_GENERATOR,
    CODE_HELPER,
    GAME_CREATOR,
    DOCUMENT_TOOLS,
    VOICE_STUDIO,
    CHAT_HISTORY,
    FAVORITES,
    UPGRADE,
    ADMIN_DASHBOARD,
    SETTINGS,
    ABOUT,
    SHARE
}

@Composable
fun DarkGptDrawerContent(
    selectedDestination: DrawerDestination,
    isAdminUser: Boolean,
    onSelect: (DrawerDestination) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        drawerContainerColor = DarkObsidian,
        drawerContentColor = SilverText,
        modifier = modifier
            .width(308.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(DeepViolet.copy(alpha = 0.35f), DarkSurface)
                        )
                    )
                    .border(1.dp, DarkOutline, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .testTag("drawer_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(id = R.string.back_cd), tint = SilverText)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(NeonViolet, PlasmaMagenta, CyberTeal)),
                                CircleShape
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.dark_gpt_logo),
                            contentDescription = stringResource(id = R.string.logo_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = SilverText, fontWeight = FontWeight.ExtraBold)) {
                                append("DARK ")
                            }
                            withStyle(SpanStyle(color = NeonViolet, fontWeight = FontWeight.ExtraBold)) {
                                append("GPT")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp)
                    )
                    Text(
                        text = stringResource(id = R.string.subtitle_drawer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSilver
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val primaryItems = buildList {
                add(Triple(DrawerDestination.NEW_CHAT, Icons.Rounded.Home, "New Chat"))
                add(Triple(DrawerDestination.IMAGE_GENERATOR, Icons.Rounded.Image, "Image Generator"))
                add(Triple(DrawerDestination.VIDEO_GENERATOR, Icons.Rounded.MovieCreation, "Video Generator"))
                add(Triple(DrawerDestination.CODE_HELPER, Icons.Rounded.Code, "Code Helper"))
                add(Triple(DrawerDestination.GAME_CREATOR, Icons.Rounded.SportsEsports, "Game Creator"))
                add(Triple(DrawerDestination.DOCUMENT_TOOLS, Icons.Rounded.Description, "Document Tools"))
                add(Triple(DrawerDestination.VOICE_STUDIO, Icons.Rounded.GraphicEq, "Voice Assistant"))
                add(Triple(DrawerDestination.CHAT_HISTORY, Icons.Rounded.History, "Chat History"))
                add(Triple(DrawerDestination.FAVORITES, Icons.Rounded.Favorite, "Favorites"))
                add(Triple(DrawerDestination.UPGRADE, Icons.Rounded.WorkspacePremium, "Upgrade Plus / Pro"))
                if (isAdminUser) {
                    add(Triple(DrawerDestination.ADMIN_DASHBOARD, Icons.Rounded.AdminPanelSettings, "Admin Dashboard"))
                }
                add(Triple(DrawerDestination.SETTINGS, Icons.Rounded.Settings, "Settings"))
                add(Triple(DrawerDestination.ABOUT, Icons.Rounded.Info, "About App"))
                add(Triple(DrawerDestination.SHARE, Icons.Rounded.Share, "Share App"))
            }

            primaryItems.forEach { (dest, icon, title) ->
                if (dest == DrawerDestination.SETTINGS) {
                    HorizontalDivider(
                        color = DarkOutline.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                DrawerMenuRow(
                    icon = icon,
                    title = title,
                    selected = dest == selectedDestination,
                    onClick = { onSelect(dest) },
                    testTag = "drawer_item_${dest.name.lowercase()}"
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(DrawerDestination.UPGRADE) }
                    .testTag("drawer_upgrade_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("DARK GPT Plus / Pro", style = MaterialTheme.typography.titleSmall, color = SilverText)
                            Text("Rs 199 Plus • Rs 499 Pro (1 Mo)", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        }
                    }
                    Surface(color = NeonViolet, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = "Go",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuRow(
    icon: ImageVector,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(DeepViolet, NeonViolet.copy(alpha = 0.85f)))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = if (selected) Color.White else SilverText, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color.White else SilverText,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = if (selected) Color.White else MutedSilver,
            modifier = Modifier.size(20.dp)
        )
    }
}
