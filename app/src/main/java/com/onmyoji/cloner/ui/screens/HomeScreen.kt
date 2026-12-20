package com.onmyoji.cloner.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.onmyoji.cloner.R
import com.onmyoji.cloner.data.CloneEntry
import com.onmyoji.cloner.ui.components.AppIcon
import com.onmyoji.cloner.ui.components.MagicCircle
import com.onmyoji.cloner.ui.components.OIcon
import com.onmyoji.cloner.ui.components.OIconView
import com.onmyoji.cloner.ui.theme.BrushFont
import com.onmyoji.cloner.ui.theme.Ink
import com.onmyoji.cloner.ui.theme.goldBorder

private enum class Confirm { Clear, Delete }

@Composable
fun HomeScreen(
    entries: List<CloneEntry>,
    engineReady: Boolean,
    googleSupported: Boolean,
    googleSlots: Set<String>,
    onGoogle: (CloneEntry) -> Unit,
    onAdd: () -> Unit,
    onOpen: (CloneEntry) -> Unit,
    onClone: (CloneEntry) -> Unit,
    onClear: (CloneEntry) -> Unit,
    onDelete: (CloneEntry) -> Unit,
    onMock: () -> Unit,
    onLog: () -> Unit
) {
    var selected by remember { mutableStateOf<CloneEntry?>(null) }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Header(count = entries.size, onMock = onMock, onLog = onLog)
                if (entries.isEmpty()) {
                    EmptyState(engineReady)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 132.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (!engineReady) {
                            item(span = { GridItemSpan(maxLineSpan) }) { EngineBanner() }
                        }
                        items(entries, key = { it.id }) { e ->
                            CloneTile(e, onClick = { onOpen(e) }, onLongClick = { selected = e })
                        }
                    }
                }
            }
        }

        AddButton(
            onClick = onAdd,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 22.dp)
        )

        selected?.let { entry ->
            ActionSheet(
                entry = entry,
                googleSupported = googleSupported,
                googleOn = entry.id in googleSlots,
                onGoogle = { selected = null; onGoogle(entry) },
                onDismiss = { selected = null },
                onClone = { selected = null; onClone(entry) },
                onClear = { selected = null; onClear(entry) },
                onDelete = { selected = null; onDelete(entry) }
            )
        }
    }
}

@Composable
private fun Header(count: Int, onMock: () -> Unit, onLog: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val logoShape = RoundedCornerShape(12.dp)
        Image(
            painterResource(R.drawable.logo), contentDescription = null,
            modifier = Modifier
                .size(46.dp)
                .clip(logoShape)
                .goldBorder(logoShape, alpha = 0.8f),
            contentScale = ContentScale.Crop
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                stringResource(R.string.app_name),
                color = Ink.Gold, fontSize = 22.sp, fontFamily = BrushFont,
                fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(stringResource(R.string.home_count, count), color = Ink.Mist, fontSize = 12.sp)
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Ink.Indigo2.copy(alpha = 0.8f))
                .goldBorder(CircleShape, alpha = 0.6f)
                .clickable(onClick = onLog),
            contentAlignment = Alignment.Center
        ) {
            OIconView(OIcon.Log, Ink.Gold, Modifier.size(22.dp))
        }
        Spacer(Modifier.size(10.dp))
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Ink.Indigo2.copy(alpha = 0.8f))
                .goldBorder(CircleShape, alpha = 0.6f)
                .clickable(onClick = onMock),
            contentAlignment = Alignment.Center
        ) {
            OIconView(OIcon.Pin, Ink.Gold, Modifier.size(22.dp))
        }
    }
}

@Composable
private fun EmptyState(engineReady: Boolean) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MagicCircle(Modifier.size(220.dp), Ink.Gold.copy(alpha = 0.7f), reveal = 1f)
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.empty_title), color = Ink.Paper, fontSize = 20.sp,
            fontFamily = BrushFont, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.empty_body), color = Ink.Mist, fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        if (!engineReady) {
            Spacer(Modifier.height(18.dp))
            EngineBanner()
        }
    }
}

@Composable
private fun EngineBanner() {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Ink.Vermilion.copy(alpha = 0.12f))
            .goldBorder(shape, alpha = 0.35f)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OIconView(OIcon.Seal, Ink.Vermilion, Modifier.size(22.dp))
        Text(
            stringResource(R.string.banner_engine), color = Ink.Paper, fontSize = 12.sp,
            modifier = Modifier.padding(start = 10.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloneTile(entry: CloneEntry, onClick: () -> Unit, onLongClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                Modifier
                    .size(78.dp)
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(Ink.Indigo2, Ink.Indigo)))
                    .goldBorder(shape, alpha = 0.55f),
                contentAlignment = Alignment.Center
            ) {
                AppIcon(entry.pkg, Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)))
            }
            if (entry.slot > 0) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Ink.Vermilion)
                        .goldBorder(CircleShape, alpha = 0.9f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${entry.slot + 1}", color = Ink.Paper, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            entry.label, color = Ink.Paper, fontSize = 12.sp, maxLines = 2,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, lineHeight = 15.sp
        )
    }
}

@Composable
private fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        0.25f, 0.6f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "g"
    )
    val shape = RoundedCornerShape(50)
    Box(
        modifier.drawBehind {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.width * 0.75f
            drawCircle(
                Brush.radialGradient(listOf(Ink.Gold.copy(glow), Color.Transparent), c, r),
                r, c
            )
        }
    ) {
        Row(
            Modifier
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(Ink.Gold, Color(0xFFF3D98C), Ink.GoldDeep)))
                .clickable(onClick = onClick)
                .padding(horizontal = 30.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OIconView(OIcon.Plus, Ink.Night, Modifier.size(22.dp), strokeWidth = 2.6f)
            Text(
                stringResource(R.string.btn_add), color = Ink.Night, fontSize = 18.sp,
                fontFamily = BrushFont, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun ActionSheet(
    entry: CloneEntry,
    googleSupported: Boolean,
    googleOn: Boolean,
    onGoogle: () -> Unit,
    onDismiss: () -> Unit,
    onClone: () -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit
) {
    var confirm by remember { mutableStateOf<Confirm?>(null) }
    val shape = RoundedCornerShape(26.dp)
    val none = remember { MutableInteractionSource() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = none, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth(0.88f)
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(Ink.Indigo2, Ink.Night)))
                    .goldBorder(shape, width = 1.2.dp)
                    .clickable(interactionSource = none, indication = null, onClick = {})
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(entry.pkg, Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)))
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(
                            entry.displayName, color = Ink.Paper, fontSize = 18.sp,
                            fontFamily = BrushFont, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(stringResource(R.string.slot_label, entry.slot + 1), color = Ink.Mist, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.Gold.copy(alpha = 0.3f)))
                Spacer(Modifier.height(16.dp))

                when (confirm) {
                    null -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionRow(OIcon.Copy, R.string.action_clone, R.string.action_clone_sub, Ink.Spirit, onClone)
                        if (googleSupported) {
                            ActionRow(
                                OIcon.Seal,
                                R.string.action_google,
                                if (googleOn) R.string.action_google_sub_on else R.string.action_google_sub_off,
                                Ink.Gold, onGoogle
                            )
                        }
                        ActionRow(OIcon.Purify, R.string.action_clear, R.string.action_clear_sub, Ink.Sakura) {
                            confirm = Confirm.Clear
                        }
                        ActionRow(OIcon.Trash, R.string.action_delete, R.string.action_delete_sub, Ink.Vermilion) {
                            confirm = Confirm.Delete
                        }
                    }
                    else -> Column {
                        val text = if (confirm == Confirm.Delete)
                            stringResource(R.string.confirm_delete, entry.displayName)
                        else stringResource(R.string.confirm_clear, entry.displayName)
                        Text(text, color = Ink.Paper, fontSize = 15.sp, lineHeight = 21.sp)
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ConfirmButton(
                                stringResource(R.string.confirm_no), Ink.Mist, Modifier.weight(1f)
                            ) { confirm = null }
                            val c = if (confirm == Confirm.Delete) Ink.Vermilion else Ink.Sakura
                            ConfirmButton(
                                stringResource(R.string.confirm_yes), c, Modifier.weight(1f), filled = true
                            ) { if (confirm == Confirm.Delete) onDelete() else onClear() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(icon: OIcon, title: Int, sub: Int, accent: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.09f))
            .border(1.dp, accent.copy(alpha = 0.4f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OIconView(icon, accent, Modifier.size(26.dp))
        Column(Modifier.padding(start = 14.dp)) {
            Text(stringResource(title), color = Ink.Paper, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(sub), color = Ink.Mist, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ConfirmButton(
    text: String, color: Color, modifier: Modifier, filled: Boolean = false, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (filled) color else color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.6f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text, color = if (filled) Ink.Night else Ink.Paper, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
