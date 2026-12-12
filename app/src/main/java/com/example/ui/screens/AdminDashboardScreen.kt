package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MediaStorage
import com.example.data.model.ADMIN_EMAIL_ADDRESS
import com.example.data.model.FeatureConfig
import com.example.data.model.PaymentRequest
import com.example.data.model.SystemLogEntry
import com.example.data.model.UserProfile
import com.example.ui.StreamState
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

@Composable
fun AdminDashboardScreen(
    adminUsersState: StreamState<List<UserProfile>>,
    adminPaymentsState: StreamState<List<PaymentRequest>>,
    adminLogsState: StreamState<List<SystemLogEntry>>,
    featureConfig: FeatureConfig,
    currentUserId: String,
    onBack: () -> Unit,
    onReviewPayment: (PaymentRequest, approve: Boolean) -> Unit,
    onSetUserPlan: (UserProfile, planKey: String) -> Unit,
    onToggleBan: (UserProfile) -> Unit,
    onSaveFeatureConfig: (FeatureConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var draftConfig by remember { mutableStateOf(featureConfig) }
    var userSearchQuery by rememberSaveable { mutableStateOf("") }
    var zoomedScreenshot by remember { mutableStateOf<Pair<PaymentRequest, Bitmap>?>(null) }

    LaunchedEffect(featureConfig) {
        draftConfig = featureConfig
    }

    val users = (adminUsersState as? StreamState.Success)?.data.orEmpty()
    val payments = (adminPaymentsState as? StreamState.Success)?.data.orEmpty()
    val logs = (adminLogsState as? StreamState.Success)?.data.orEmpty()

    val pendingPaymentsCount = payments.count { it.status == "PENDING" }
    val plusCount = users.count { it.effectivePlan() == "PLUS" }
    val proCount = users.count { it.effectivePlan() == "PRO" }
    val totalRequests = users.sumOf { it.totalRequests }

    val filteredUsers = remember(users, userSearchQuery) {
        val q = userSearchQuery.trim().lowercase(Locale.US)
        if (q.isBlank()) users else users.filter {
            it.displayName.lowercase(Locale.US).contains(q) ||
                it.email.lowercase(Locale.US).contains(q) ||
                it.userId.lowercase(Locale.US).contains(q)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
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
                        .testTag("admin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.back_cd),
                        tint = SilverText
                    )
                }
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = NeonViolet)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Admin Panel", style = MaterialTheme.typography.titleLarge, color = SilverText)
                    Text(
                        text = "$ADMIN_EMAIL_ADDRESS • Plus & Pro Active",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTeal
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = DarkSurface,
                contentColor = NeonViolet,
                edgePadding = 12.dp
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            if (pendingPaymentsCount > 0) "Payments ($pendingPaymentsCount Pending)"
                            else "Payments (${payments.size})"
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Users (${users.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Features") }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Logs (${logs.size})") }
                )
            }

            when (selectedTab) {
                // TAB 0: QR PAYMENT SCREENSHOT APPROVALS
                0 -> {
                    when (adminPaymentsState) {
                        is StreamState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = NeonViolet)
                            }
                        }

                        is StreamState.Error -> {
                            Text(
                                text = adminPaymentsState.message,
                                color = StatusError,
                                modifier = Modifier.padding(16.dp)
                            )
                        }

                        is StreamState.Success -> {
                            if (payments.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            Icons.Rounded.ReceiptLong,
                                            contentDescription = null,
                                            tint = NeonViolet,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "No QR payment screenshots yet.",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SilverText
                                        )
                                        Text(
                                            text = "When users pay Rs 199 (Plus) or Rs 499 (Pro) and upload a screenshot, it appears here for approval.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSilver
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    itemsIndexed(payments, key = { idx, it -> "pay_${idx}_${it.requestId.ifBlank { it.id }}" }) { _, req ->
                                        val screenshotBmp = remember(req.requestId, req.screenshotBase64) {
                                            MediaStorage.decodeBase64BitmapLowRam(req.screenshotBase64, 420)
                                        }
                                        val statusColor = when (req.status) {
                                            "APPROVED" -> Color(0xFF4ADE80)
                                            "REJECTED" -> StatusError
                                            else -> Color(0xFFFFD54F)
                                        }
                                        val dateLabel = remember(req.createdAt) {
                                            req.createdAt?.toDate()?.let {
                                                SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(it)
                                            } ?: "Just now"
                                        }

                                        Surface(
                                            color = DarkSurfaceElevated,
                                            shape = RoundedCornerShape(18.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (req.status == "PENDING") NeonViolet.copy(alpha = 0.7f) else DarkOutline
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = req.userName,
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = SilverText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = req.userEmail.ifBlank { "UID: ${req.userId.take(12)}" },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = CyberTeal,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${req.planRequested} Plan • Rs ${req.amount} • $dateLabel",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MutedSilver
                                                        )
                                                    }
                                                    Surface(
                                                        color = statusColor.copy(alpha = 0.18f),
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
                                                    ) {
                                                        Text(
                                                            text = req.status,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = statusColor,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }

                                                if (req.note.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = "Note: ${req.note}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = SilverText
                                                    )
                                                }

                                                if (screenshotBmp != null) {
                                                    Spacer(modifier = Modifier.height(10.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(160.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(DarkSurface)
                                                            .clickable { zoomedScreenshot = req to screenshotBmp }
                                                    ) {
                                                        Image(
                                                            bitmap = screenshotBmp.asImageBitmap(),
                                                            contentDescription = "Payment screenshot from ${req.userName}",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Surface(
                                                            color = DarkObsidian.copy(alpha = 0.78f),
                                                            shape = RoundedCornerShape(50),
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .padding(8.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.ZoomIn,
                                                                    contentDescription = null,
                                                                    tint = CyberTeal,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                Text("Tap to zoom", style = MaterialTheme.typography.labelSmall, color = SilverText)
                                                            }
                                                        }
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))

                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(
                                                        onClick = { onReviewPayment(req, true) },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = CyberTeal,
                                                            contentColor = Color(0xFF061B20)
                                                        ),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("approve_payment_${req.requestId}")
                                                    ) {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = if (req.status == "APPROVED") "Renew 30d" else "Approve (1 Mo)",
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onReviewPayment(req, false) },
                                                        enabled = req.status != "REJECTED",
                                                        border = BorderStroke(1.dp, StatusError.copy(alpha = 0.7f)),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(0.8f)
                                                            .testTag("reject_payment_${req.requestId}")
                                                    ) {
                                                        Icon(Icons.Rounded.Close, contentDescription = null, tint = StatusError, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Reject", color = StatusError)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: REGISTERED USERS & PLAN ACTIVATION
                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPill("Total IDs", users.size.toString(), NeonViolet, Modifier.weight(1f))
                            StatPill("Plus", plusCount.toString(), PlasmaMagenta, Modifier.weight(1f))
                            StatPill("Pro", proCount.toString(), CyberTeal, Modifier.weight(1f))
                            StatPill("API Calls", totalRequests.toString(), Color(0xFFFFD54F), Modifier.weight(1f))
                        }

                        OutlinedTextField(
                            value = userSearchQuery,
                            onValueChange = { userSearchQuery = it },
                            placeholder = { Text("Search IDs by name, Gmail or UID…", color = MutedSilver) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonViolet) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkSurface,
                                unfocusedContainerColor = DarkSurface,
                                focusedBorderColor = NeonViolet,
                                unfocusedBorderColor = DarkOutline,
                                focusedTextColor = SilverText,
                                unfocusedTextColor = SilverText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 6.dp)
                        )

                        when (adminUsersState) {
                            is StreamState.Loading -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = NeonViolet)
                                }
                            }

                            is StreamState.Error -> {
                                Text(
                                    text = adminUsersState.message,
                                    color = StatusError,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }

                            is StreamState.Success -> {
                                LazyColumn(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    itemsIndexed(filteredUsers, key = { idx, it -> "user_${idx}_${it.userId.ifBlank { it.id }}" }) { _, u ->
                                        val isSelf = u.userId == currentUserId
                                        val effectivePlan = u.effectivePlan(isAdminUser = isSelf)
                                        val daysLeft = u.daysRemaining()
                                        val expiryText = when {
                                            isSelf -> "Admin: Plus + Pro Always Active"
                                            u.isPlanExpired() -> "Expired -> Auto-Free"
                                            effectivePlan != "FREE" && daysLeft > 0 -> {
                                                val dateStr = SimpleDateFormat("MMM dd", Locale.US).format(Date(u.planExpiresAtMillis))
                                                "$effectivePlan • $daysLeft days left (ends $dateStr)"
                                            }
                                            else -> "FREE Tier"
                                        }

                                        Surface(
                                            color = DarkSurfaceElevated,
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (u.banned) StatusError.copy(alpha = 0.6f) else DarkOutline
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = u.displayName + if (isSelf) " (Admin)" else "",
                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = SilverText,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = u.email.ifBlank { "UID: ${u.userId.take(14)}" },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = CyberTeal,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "$expiryText • Calls: ${u.dailyRequestsUsed} today / ${u.totalRequests} total",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MutedSilver
                                                        )
                                                    }
                                                    val badgeColor = when {
                                                        isSelf -> Color(0xFFFFD54F)
                                                        effectivePlan == "PRO" -> CyberTeal
                                                        effectivePlan == "PLUS" -> PlasmaMagenta
                                                        else -> NeonViolet
                                                    }
                                                    Surface(
                                                        color = badgeColor.copy(alpha = 0.18f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Text(
                                                            text = if (isSelf) "ADMIN" else effectivePlan,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = badgeColor,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(10.dp))

                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    PlanAssignChip(
                                                        label = "Free",
                                                        active = effectivePlan == "FREE" && !isSelf,
                                                        tint = MutedSilver,
                                                        onClick = { onSetUserPlan(u, "FREE") },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    PlanAssignChip(
                                                        label = "Plus 30d",
                                                        active = effectivePlan == "PLUS",
                                                        tint = PlasmaMagenta,
                                                        onClick = { onSetUserPlan(u, "PLUS") },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    PlanAssignChip(
                                                        label = "Pro 30d",
                                                        active = effectivePlan == "PRO" || isSelf,
                                                        tint = CyberTeal,
                                                        onClick = { onSetUserPlan(u, "PRO") },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    OutlinedButton(
                                                        onClick = { onToggleBan(u) },
                                                        enabled = !isSelf,
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (isSelf) DarkOutline else StatusError.copy(alpha = 0.7f)
                                                        ),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.height(36.dp)
                                                    ) {
                                                        Text(
                                                            text = if (u.banned) "Unban" else "Ban",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isSelf) MutedSilver else StatusError
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 2: FEATURES & PLAN LIMITS
                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeatureToggleCard(
                            title = "AI Image Generator & Editor",
                            checked = draftConfig.imageGenEnabled,
                            onCheckedChange = { draftConfig = draftConfig.copy(imageGenEnabled = it) }
                        )
                        FeatureToggleCard(
                            title = "AI Video Studio & VFX",
                            checked = draftConfig.videoGenEnabled,
                            onCheckedChange = { draftConfig = draftConfig.copy(videoGenEnabled = it) }
                        )
                        FeatureToggleCard(
                            title = "AI Coding Assistant",
                            checked = draftConfig.codeHelperEnabled,
                            onCheckedChange = { draftConfig = draftConfig.copy(codeHelperEnabled = it) }
                        )
                        FeatureToggleCard(
                            title = "AI Game Creator & HTML5 Runner",
                            checked = draftConfig.gameCreatorEnabled,
                            onCheckedChange = { draftConfig = draftConfig.copy(gameCreatorEnabled = it) }
                        )
                        FeatureToggleCard(
                            title = "AI Document Tools & PDF Reader",
                            checked = draftConfig.docToolsEnabled,
                            onCheckedChange = { draftConfig = draftConfig.copy(docToolsEnabled = it) }
                        )

                        QuotaStepperCard(
                            label = "Free Plan Daily Limit",
                            value = draftConfig.freeDailyLimit,
                            onDecrease = {
                                draftConfig = draftConfig.copy(
                                    freeDailyLimit = (draftConfig.freeDailyLimit - 5L).coerceAtLeast(5L)
                                )
                            },
                            onIncrease = {
                                draftConfig = draftConfig.copy(
                                    freeDailyLimit = (draftConfig.freeDailyLimit + 5L).coerceAtMost(500L)
                                )
                            }
                        )

                        QuotaStepperCard(
                            label = "Plus Plan Daily Limit (Rs 199)",
                            value = draftConfig.plusDailyLimit,
                            onDecrease = {
                                draftConfig = draftConfig.copy(
                                    plusDailyLimit = (draftConfig.plusDailyLimit - 25L).coerceAtLeast(25L)
                                )
                            },
                            onIncrease = {
                                draftConfig = draftConfig.copy(
                                    plusDailyLimit = (draftConfig.plusDailyLimit + 25L).coerceAtMost(5000L)
                                )
                            }
                        )

                        QuotaStepperCard(
                            label = "Pro Plan Daily Limit (Rs 499)",
                            value = draftConfig.proDailyLimit,
                            onDecrease = {
                                draftConfig = draftConfig.copy(
                                    proDailyLimit = (draftConfig.proDailyLimit - 50L).coerceAtLeast(50L)
                                )
                            },
                            onIncrease = {
                                draftConfig = draftConfig.copy(
                                    proDailyLimit = (draftConfig.proDailyLimit + 50L).coerceAtMost(10000L)
                                )
                            }
                        )

                        Button(
                            onClick = { onSaveFeatureConfig(draftConfig) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonViolet,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_save_config_button")
                        ) {
                            Text("Save Feature & Quota Settings", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // TAB 3: ERROR LOGS
                else -> {
                    when (adminLogsState) {
                        is StreamState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = NeonViolet)
                            }
                        }

                        is StreamState.Error -> {
                            Text(adminLogsState.message, color = StatusError, modifier = Modifier.padding(16.dp))
                        }

                        is StreamState.Success -> {
                            if (logs.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("No system error logs recorded.", color = MutedSilver)
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(logs, key = { idx, it -> "log_${idx}_${it.id}" }) { _, entry ->
                                        Surface(
                                            color = DarkSurface,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "${entry.feature} • ${entry.severity} • UID ${entry.userId.take(8)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = StatusError
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(entry.message, style = MaterialTheme.typography.bodySmall, color = SilverText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    zoomedScreenshot?.let { (req, bmp) ->
        AlertDialog(
            onDismissRequest = { zoomedScreenshot = null },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            title = {
                Text("${req.userName} • ${req.planRequested} (Rs ${req.amount})")
            },
            text = {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Zoomed payment screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewPayment(req, true)
                        zoomedScreenshot = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberTeal, contentColor = Color(0xFF061B20))
                ) {
                    Text("Approve (1 Month)")
                }
            },
            dismissButton = {
                TextButton(onClick = { zoomedScreenshot = null }) {
                    Text("Close", color = MutedSilver)
                }
            }
        )
    }
}

@Composable
private fun PlanAssignChip(
    label: String,
    active: Boolean,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (active) tint.copy(alpha = 0.24f) else DarkSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (active) tint else DarkOutline),
        modifier = modifier
            .height(36.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (active) tint else MutedSilver,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DarkOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
        }
    }
}

@Composable
private fun FeatureToggleCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DarkOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = SilverText, modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = NeonViolet,
                    uncheckedTrackColor = DarkSurfaceBright
                )
            )
        }
    }
}

@Composable
private fun QuotaStepperCard(
    label: String,
    value: Long,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DarkOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.bodyLarge, color = SilverText)
                Text("$value requests / day", style = MaterialTheme.typography.bodySmall, color = CyberTeal)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrease) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease limit", tint = MutedSilver)
                }
                Text(value.toString(), style = MaterialTheme.typography.titleMedium, color = NeonViolet)
                IconButton(onClick = onIncrease) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase limit", tint = CyberTeal)
                }
            }
        }
    }
}
