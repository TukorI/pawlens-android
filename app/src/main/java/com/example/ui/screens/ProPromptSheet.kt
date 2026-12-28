package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.pro.ProAccessState
import com.example.data.pro.ProFeatureReason
import com.example.ui.theme.LocalPawSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProPromptSheet(
    reason: ProFeatureReason,
    proState: ProAccessState,
    feedback: Pair<Boolean, String>?,
    onActivateKey: (String) -> Unit,
    onRemoveKey: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val semanticColors = LocalPawSemanticColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var keyInput by remember { mutableStateOf("") }
    var browserError by remember { mutableStateOf<String?>(null) }

    val reasonText = stringResource(
        when (reason) {
            ProFeatureReason.UNLIMITED_PETS -> R.string.pro_sheet_reason_pets
            ProFeatureReason.UNLIMITED_HEALTH_ENTRIES -> R.string.pro_sheet_reason_health
            ProFeatureReason.UNLIMITED_SCAN_HISTORY -> R.string.pro_sheet_reason_history
            ProFeatureReason.UNLIMITED_PHOTO_SCANS -> R.string.pro_sheet_reason_photo_scans
            ProFeatureReason.PDF_EXPORT -> R.string.pro_sheet_reason_pdf
            ProFeatureReason.JSON_BACKUP -> R.string.pro_sheet_reason_backup
            ProFeatureReason.WEIGHT_CHART_AND_REMINDERS -> R.string.pro_sheet_reason_charts
            ProFeatureReason.GENERAL -> R.string.pro_sheet_reason_general
        }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("pro_prompt_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.pro_sheet_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = reasonText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("pro_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.pro_close_cd)
                    )
                }
            }

            if (proState.isPro) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semanticColors.statusSafeContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = semanticColors.statusOnSafeContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (proState.isDebugOverrideActive && !proState.hasValidLicense) {
                                stringResource(R.string.pro_settings_status_debug)
                            } else {
                                stringResource(R.string.pro_active_badge)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semanticColors.statusOnSafeContainer
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProBenefitRow(
                        icon = Icons.Default.Pets,
                        text = stringResource(R.string.pro_benefit_profiles)
                    )
                    ProBenefitRow(
                        icon = Icons.Default.AllInclusive,
                        text = stringResource(R.string.pro_benefit_scans)
                    )
                    ProBenefitRow(
                        icon = Icons.Default.PictureAsPdf,
                        text = stringResource(R.string.pro_benefit_exports)
                    )
                }
            }

            Button(
                onClick = {
                    val opened = runCatching {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(context.getString(R.string.support_url))
                        )
                        context.startActivity(intent)
                    }.isSuccess
                    browserError = if (opened) null else context.getString(R.string.error_no_browser)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = semanticColors.supportAccent,
                    contentColor = semanticColors.supportOnAccent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_support_get_key_button")
            ) {
                Icon(Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pro_support_get_key),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
            }

            if (browserError != null) {
                Text(
                    text = browserError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text(stringResource(R.string.pro_key_label)) },
                placeholder = { Text(stringResource(R.string.pro_key_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_key_input")
            )

            if (feedback != null) {
                val (isError, message) = feedback
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isError) MaterialTheme.colorScheme.error else semanticColors.statusOnSafeContainer,
                    modifier = Modifier.testTag("pro_key_feedback")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onActivateKey(keyInput) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pro_unlock_button")
                ) {
                    Text(stringResource(R.string.pro_unlock_button), fontWeight = FontWeight.Bold)
                }
                if (proState.hasValidLicense) {
                    OutlinedButton(
                        onClick = onRemoveKey,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("pro_remove_key_button")
                    ) {
                        Text(stringResource(R.string.pro_remove_key_button))
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.pro_no_sub_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProBenefitRow(
    icon: ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
