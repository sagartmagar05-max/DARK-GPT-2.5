package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CameraEnhance
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.assistant.CameraConfigProfile
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBright
import com.example.ui.theme.DeepViolet
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SilverText

@Composable
fun CameraOpticsSelectorStrip(
    profiles: List<CameraConfigProfile>,
    selectedProfile: CameraConfigProfile?,
    onSelectProfile: (CameraConfigProfile?) -> Unit,
    onImportXml: (Uri) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val xmlPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportXml(uri)
        }
    }

    Surface(
        color = DarkSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (selectedProfile != null) CyberTeal.copy(alpha = 0.45f) else DarkOutline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("camera_optics_selector_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraEnhance,
                        contentDescription = "Camera XML optics profile",
                        tint = CyberTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = selectedProfile?.let { "LMC Optics: ${it.displayName}" }
                            ?: "LMC Optics: Natural",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = SilverText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selectedProfile != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = selectedProfile.summaryBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberTeal,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = false,
                    onClick = {
                        try {
                            xmlPicker.launch(arrayOf("text/xml", "application/xml", "*/*"))
                        } catch (_: Exception) {
                            onShowToast("Unable to open XML picker on this device.")
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AddCircleOutline,
                            contentDescription = "Add custom XML profile",
                            tint = NeonViolet,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("+ .XML") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = DeepViolet.copy(alpha = 0.25f),
                        labelColor = NeonViolet
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = NeonViolet.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("camera_xml_import_chip")
                )

                FilterChip(
                    selected = selectedProfile == null,
                    onClick = { onSelectProfile(null) },
                    label = { Text("Off") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DarkSurfaceBright,
                        selectedLabelColor = SilverText,
                        containerColor = DarkSurface,
                        labelColor = MutedSilver
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedProfile == null,
                        borderColor = DarkOutline,
                        selectedBorderColor = SilverText
                    ),
                    modifier = Modifier.testTag("camera_xml_off_chip")
                )

                profiles.forEach { profile ->
                    val isSelected = selectedProfile?.id == profile.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectProfile(profile) },
                        label = { Text(profile.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberTeal.copy(alpha = 0.18f),
                            selectedLabelColor = CyberTeal,
                            containerColor = DarkSurface,
                            labelColor = MutedSilver
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = DarkOutline,
                            selectedBorderColor = CyberTeal
                        ),
                        modifier = Modifier.testTag("camera_xml_chip_${profile.id}")
                    )
                }
            }
        }
    }
}
