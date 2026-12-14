package com.squigeq.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.squigeq.model.BandLimits
import com.squigeq.ui.components.MetricPill
import com.squigeq.ui.theme.Palette
import com.squigeq.ui.theme.mono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    presetName: String,
    preamp: Double,
    bandCount: Int,
    forceMode: Boolean,
    limitHz: Double,
    powerampContent: String,
    apoContent: String,
    rawContent: String?,
    rawFileName: String,
    jsonFileName: String,
    txtFileName: String,
    onCopy: (String) -> Unit,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val hasRaw = rawContent != null
    val activeTab = if (tab == 2 && !hasRaw) 0 else tab
    val isRaw = activeTab == 2
    val content = when (activeTab) {
        0 -> powerampContent
        1 -> apoContent
        else -> rawContent.orEmpty()
    }
    val fileName = when (activeTab) {
        0 -> jsonFileName
        1 -> txtFileName
        else -> rawFileName
    }
    val accent = if (isRaw) Palette.Amber else Palette.Cyan
    val truncated = isRaw && content.length > PREVIEW_LIMIT
    val preview = if (truncated) content.take(PREVIEW_LIMIT) + "\n…" else content

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Palette.Card,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Palette.Border) },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text("Export", style = mono(15.sp, FontWeight.SemiBold, Palette.TextPrimary))
            Spacer(Modifier.height(2.dp))
            Text(
                presetName,
                style = mono(9.sp, FontWeight.Normal, Palette.TextSecondary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            if (!isRaw) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricPill("PREAMP ${formatPreamp(preamp)}", Palette.Amber)
                    MetricPill("$bandCount BANDS", Palette.TextSecondary)
                    if (forceMode) MetricPill("UNCONSTRAINED", Palette.Crimson)
                }
                if (forceMode) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Force-matched presets can ask for large boosts. Verify headroom before applying.",
                        style = mono(8.sp, FontWeight.Normal, Palette.Crimson),
                    )
                }
                if (limitHz < BandLimits.MAX_FREQ) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Correction limit ${formatFrequency(limitHz)} · bands above it are excluded.",
                        style = mono(8.sp, FontWeight.Normal, Palette.Cyan),
                    )
                }
            } else {
                Text(
                    "Full-resolution L/R average. Save it, then use Import target on another " +
                        "headphone to match this curve.",
                    style = mono(8.sp, FontWeight.Normal, Palette.Amber),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExportTab("Poweramp JSON", activeTab == 0) { tab = 0 }
                ExportTab("Equalizer APO", activeTab == 1) { tab = 1 }
                if (hasRaw) {
                    ExportTab("RAW .txt", activeTab == 2, Palette.Amber) { tab = 2 }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 300.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Palette.Background)
                    .border(1.dp, Palette.Border, RoundedCornerShape(10.dp))
                    .padding(10.dp),
            ) {
                Text(
                    text = preview,
                    style = mono(8.5.sp, FontWeight.Normal, Palette.TextSecondary),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            }
            if (truncated) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Preview truncated · the saved file contains every point",
                    style = mono(7.5.sp, FontWeight.Normal, Palette.TextFaint),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onCopy(content) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                    border = BorderStroke(
                        1.dp,
                        if (isRaw) Palette.Amber.copy(alpha = 0.40f) else Palette.Border,
                    ),
                ) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Copy", style = mono(10.sp, FontWeight.SemiBold, accent))
                }
                Button(
                    onClick = { onSave(fileName, content) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Palette.Background,
                    ),
                ) {
                    Icon(
                        Icons.Rounded.SaveAlt,
                        contentDescription = null,
                        tint = Palette.Background,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Save file", style = mono(10.sp, FontWeight.SemiBold, Palette.Background))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(fileName, style = mono(7.5.sp, FontWeight.Normal, Palette.TextFaint))
        }
    }
}

private const val PREVIEW_LIMIT = 12_000

@Composable
private fun ExportTab(
    label: String,
    active: Boolean,
    accent: Color = Palette.Cyan,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = mono(9.sp, FontWeight.SemiBold, if (active) Palette.Background else Palette.TextSecondary),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) accent else Palette.CardElevated)
            .border(1.dp, if (active) accent else Palette.Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    )
}
