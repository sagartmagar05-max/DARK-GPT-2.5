package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FeatureConfig
import com.example.data.model.PaymentRequest
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.ui.StreamState
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBright
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlasmaMagenta
import com.example.ui.theme.SilverText
import com.example.ui.theme.StatusError

@Composable
fun UpgradeScreen(
    userProfile: UserProfile?,
    featureConfig: FeatureConfig,
    isAdminUser: Boolean,
    myPaymentsState: StreamState<List<PaymentRequest>>,
    isSubmittingPayment: Boolean,
    onBack: () -> Unit,
    onRefreshStatus: () -> Unit,
    onSubmitPayment: (plan: SubscriptionPlan, screenshotUri: Uri, note: String, onDone: () -> Unit) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlanKey = userProfile?.effectivePlan(isAdminUser) ?: if (isAdminUser) "PRO" else "FREE"
    val daysLeft = userProfile?.daysRemaining() ?: 0

    var selectedPlan by rememberSaveable {
        mutableStateOf(
            if (activePlanKey == "PRO") SubscriptionPlan.PRO else SubscriptionPlan.PLUS
        )
    }
    var showQrCheckoutDialog by remember { mutableStateOf(false) }
    var pickedScreenshotUri by remember { mutableStateOf<Uri?>(null) }
    var paymentNote by rememberSaveable { mutableStateOf("") }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedScreenshotUri = uri
        }
    }

    val myRequests = (myPaymentsState as? StreamState.Success)?.data.orEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        // Neon purple ambient aura background
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 1f || size.height <= 1f) return@Canvas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(DeepViolet.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.24f),
                    radius = size.minDimension * 0.72f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PlasmaMagenta.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.65f),
                    radius = size.minDimension * 0.62f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar matching mockup
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = DarkSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("upgrade_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.back_cd),
                            tint = SilverText
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = NeonViolet,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = SilverText, fontWeight = FontWeight.ExtraBold)) {
                                    append("DARK ")
                                }
                                withStyle(SpanStyle(color = NeonViolet, fontWeight = FontWeight.ExtraBold)) {
                                    append("GPT")
                                }
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp)
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.subtitle_drawer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                }

                Surface(
                    color = DarkSurface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable(onClick = onRefreshStatus)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Restore plan",
                            tint = SilverText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Restore",
                            style = MaterialTheme.typography.labelMedium,
                            color = SilverText
                        )
                    }
                }
            }

            // Hero Header Card
            Surface(
                color = DarkSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(listOf(NeonViolet, PlasmaMagenta, CyberTeal))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(
                                2.dp,
                                Brush.linearGradient(listOf(NeonViolet, PlasmaMagenta)),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.dark_gpt_logo),
                            contentDescription = stringResource(id = R.string.logo_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = NeonViolet,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAdminUser -> "Admin • All Active"
                                    selectedPlan == SubscriptionPlan.PRO -> "Get DARK GPT Pro"
                                    selectedPlan == SubscriptionPlan.PLUS -> "Get DARK GPT Plus"
                                    else -> "DARK GPT Free"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                ),
                                color = SilverText
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isAdminUser) {
                                "Administrator Mode: Plus & Pro unlocked permanently."
                            } else {
                                "Personalized AI for life and work • 1 Month Validity"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSilver
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = if (activePlanKey == "FREE") DarkSurfaceElevated else CyberTeal.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                if (activePlanKey == "FREE") DarkOutline else CyberTeal
                            )
                        ) {
                            Text(
                                text = when {
                                    isAdminUser -> "Current: ADMIN (PLUS + PRO ACTIVE)"
                                    activePlanKey == "FREE" -> "Current: FREE (${featureConfig.freeDailyLimit}/day)"
                                    else -> "Current: $activePlanKey ACTIVE (${daysLeft}d left)"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (activePlanKey == "FREE") MutedSilver else CyberTeal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Premium Features Checklist Card
            Surface(
                color = DarkSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(NeonViolet.copy(alpha = 0.8f), PlasmaMagenta.copy(alpha = 0.55f)))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Premium Features",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = SilverText
                            )
                        }
                        Surface(
                            color = DarkSurfaceElevated,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = selectedPlan.title,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SilverText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = NeonViolet.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(10.dp))

                    val quotaText = when (selectedPlan) {
                        SubscriptionPlan.FREE -> "${featureConfig.freeDailyLimit} AI requests / day"
                        SubscriptionPlan.PLUS -> "${featureConfig.plusDailyLimit} AI requests / day (Rs 199 / mo)"
                        SubscriptionPlan.PRO -> "${featureConfig.proDailyLimit} AI requests / day (Rs 499 / mo)"
                    }

                    val perks = listOf(
                        Triple(Icons.Rounded.Bolt, "Faster AI Responses", selectedPlan != SubscriptionPlan.FREE),
                        Triple(Icons.Rounded.AutoAwesome, "Advanced Gemini Models & Code Studio", selectedPlan != SubscriptionPlan.FREE),
                        Triple(Icons.Rounded.MovieFilter, "AI Video Reels + Full VFX & Color LUTs", true),
                        Triple(Icons.Rounded.Analytics, quotaText, true),
                        Triple(Icons.Rounded.Language, "Nepali, English, Hindi & Japanese Voice", true),
                        Triple(Icons.Rounded.AttachFile, "Vision, Image Edit, BG Cut & PDF Reader", true),
                        Triple(Icons.Rounded.Psychology, "Cloud Chat Memory & Game Creator", selectedPlan != SubscriptionPlan.FREE),
                        Triple(Icons.Rounded.Diamond, "Priority Access (Auto-renews manually every 30 days)", selectedPlan == SubscriptionPlan.PRO)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        perks.forEach { (icon, title, included) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (included) SilverText else MutedSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (included) SilverText else MutedSilver,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (included) NeonViolet else DarkSurfaceBright),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (included) Icons.Rounded.Check else Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = if (included) Color.White else MutedSilver,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3 Plan Selector Cards (Free | Plus Rs 199 | Pro Rs 499)
            Surface(
                color = DarkSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    PlanOptionCard(
                        plan = SubscriptionPlan.FREE,
                        priceText = "Rs 0",
                        subtitle = "${featureConfig.freeDailyLimit}/day",
                        crownTint = SilverText,
                        badgeText = null,
                        selected = selectedPlan == SubscriptionPlan.FREE,
                        onClick = { selectedPlan = SubscriptionPlan.FREE },
                        modifier = Modifier.weight(1f)
                    )
                    PlanOptionCard(
                        plan = SubscriptionPlan.PLUS,
                        priceText = "Rs 199",
                        subtitle = "1 Month",
                        crownTint = NeonViolet,
                        badgeText = "Most Popular",
                        selected = selectedPlan == SubscriptionPlan.PLUS,
                        onClick = { selectedPlan = SubscriptionPlan.PLUS },
                        modifier = Modifier.weight(1f)
                    )
                    PlanOptionCard(
                        plan = SubscriptionPlan.PRO,
                        priceText = "Rs 499",
                        subtitle = "1 Month",
                        crownTint = Color(0xFFFFD54F),
                        badgeText = "Max Power",
                        selected = selectedPlan == SubscriptionPlan.PRO,
                        onClick = { selectedPlan = SubscriptionPlan.PRO },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Main Glowing CTA Button
            val ctaText = when {
                isAdminUser -> "Admin Account • Plus & Pro Active"
                selectedPlan == SubscriptionPlan.FREE -> "Free Plan (${featureConfig.freeDailyLimit} req/day)"
                else -> "Upgrade to ${selectedPlan.title} • Rs ${selectedPlan.priceNpr}"
            }

            Button(
                onClick = {
                    if (isAdminUser) {
                        onShowToast("Admin sagartmagar05@gmail.com already has Plus & Pro active!")
                    } else if (selectedPlan == SubscriptionPlan.FREE) {
                        onShowToast("Select Plus (Rs 199) or Pro (Rs 499) to upgrade for 1 month.")
                    } else {
                        showQrCheckoutDialog = true
                    }
                },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(DeepViolet, NeonViolet, PlasmaMagenta)
                        )
                    )
                    .testTag("upgrade_cta_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.width(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = ctaText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }

            // Recent Payment Requests Tracker
            if (myRequests.isNotEmpty()) {
                Surface(
                    color = DarkSurfaceElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, DarkOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Your Payment Submissions",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = SilverText
                        )
                        myRequests.take(3).forEach { req ->
                            val statusColor = when (req.status) {
                                "APPROVED" -> Color(0xFF4ADE80)
                                "REJECTED" -> StatusError
                                else -> Color(0xFFFFD54F)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${req.planRequested} Plan • Rs ${req.amount}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = SilverText
                                    )
                                    if (req.note.isNotBlank()) {
                                        Text(
                                            text = req.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSilver,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    color = statusColor.copy(alpha = 0.16f),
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
                        }
                    }
                }
            }

            // Footer Trust Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrustChip(Icons.Rounded.VerifiedUser, "Secure QR", CyberTeal)
                Text("|", color = DarkOutline)
                TrustChip(Icons.Rounded.Bolt, "30-Day Active", NeonViolet)
                Text("|", color = DarkOutline)
                TrustChip(Icons.Rounded.Lock, "Auto-Expire", PlasmaMagenta)
            }
        }
    }

    // QR Payment & Screenshot Submission Modal
    if (showQrCheckoutDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSubmittingPayment) showQrCheckoutDialog = false },
            containerColor = DarkSurfaceElevated,
            titleContentColor = SilverText,
            textContentColor = MutedSilver,
            title = {
                Column {
                    Text(
                        text = "Pay for ${selectedPlan.title}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SilverText
                    )
                    Text(
                        text = "Amount: Rs ${selectedPlan.priceNpr} • Active for 1 Month (30 Days)",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberTeal
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // User's actual attached QR image
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(2.dp, NeonViolet),
                        modifier = Modifier.size(196.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.payment_qr),
                            contentDescription = "Scan QR to pay",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                        )
                    }

                    Text(
                        text = "1. Scan QR & pay Rs ${selectedPlan.priceNpr}\n2. Upload your payment screenshot below\n3. Admin approves within minutes for 30 days!",
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverText,
                        textAlign = TextAlign.Center
                    )

                    OutlinedButton(
                        onClick = {
                            try {
                                screenshotPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } catch (_: Exception) {
                                onShowToast("Unable to open photo picker on this device.")
                            }
                        },
                        enabled = !isSubmittingPayment,
                        border = BorderStroke(1.dp, CyberTeal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_payment_screenshot_button")
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = CyberTeal)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (pickedScreenshotUri == null) "Upload Payment Screenshot" else "Change Screenshot",
                            color = CyberTeal
                        )
                    }

                    if (pickedScreenshotUri != null) {
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        ) {
                            AsyncImage(
                                model = pickedScreenshotUri,
                                contentDescription = "Selected payment screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = paymentNote,
                        onValueChange = { paymentNote = it.take(150) },
                        placeholder = { Text("Optional: Sender name / Transaction ID", color = MutedSilver) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurface,
                            unfocusedContainerColor = DarkSurface,
                            focusedBorderColor = NeonViolet,
                            unfocusedBorderColor = DarkOutline,
                            focusedTextColor = SilverText,
                            unfocusedTextColor = SilverText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = pickedScreenshotUri
                        if (uri == null) {
                            onShowToast("Please upload your payment screenshot first.")
                        } else {
                            onSubmitPayment(selectedPlan, uri, paymentNote) {
                                pickedScreenshotUri = null
                                paymentNote = ""
                                showQrCheckoutDialog = false
                            }
                        }
                    },
                    enabled = !isSubmittingPayment && pickedScreenshotUri != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonViolet,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("submit_payment_screenshot_button")
                ) {
                    if (isSubmittingPayment) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uploading…")
                    } else {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Submit Screenshot")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showQrCheckoutDialog = false },
                    enabled = !isSubmittingPayment
                ) {
                    Text("Cancel", color = MutedSilver)
                }
            }
        )
    }
}

@Composable
private fun PlanOptionCard(
    plan: SubscriptionPlan,
    priceText: String,
    subtitle: String,
    crownTint: Color,
    badgeText: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.padding(top = 8.dp)) {
        Surface(
            color = if (selected) DeepViolet.copy(alpha = 0.28f) else DarkSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) NeonViolet else DarkOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .testTag("plan_card_${plan.key.lowercase()}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(crownTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = plan.title,
                        tint = crownTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = SilverText,
                    maxLines = 1
                )
                Text(
                    text = priceText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (selected) NeonViolet else CyberTeal
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver,
                    maxLines = 1
                )
            }
        }

        if (badgeText != null) {
            Surface(
                color = if (plan == SubscriptionPlan.PLUS) NeonViolet else Color(0xFFFFD54F),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-8).dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    ),
                    color = Color(0xFF150028),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(NeonViolet),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun TrustChip(icon: ImageVector, label: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
    }
}
