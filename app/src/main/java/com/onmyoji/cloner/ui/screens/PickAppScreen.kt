package com.onmyoji.cloner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onmyoji.cloner.AppInfo
import com.onmyoji.cloner.R
import com.onmyoji.cloner.ui.components.AppIcon
import com.onmyoji.cloner.ui.components.OIcon
import com.onmyoji.cloner.ui.components.OIconView
import com.onmyoji.cloner.ui.theme.BrushFont
import com.onmyoji.cloner.ui.theme.Ink
import com.onmyoji.cloner.ui.theme.goldBorder

@Composable
fun PickAppScreen(
    apps: List<AppInfo>,
    slotCounts: Map<String, Int>,
    onBack: () -> Unit,
    onPick: (AppInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter { it.label.lowercase().contains(q) || it.pkg.lowercase().contains(q) }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) { OIconView(OIcon.Back, Ink.Gold, Modifier.size(24.dp)) }
                Text(
                    stringResource(R.string.pick_title), color = Ink.Gold, fontSize = 21.sp,
                    fontFamily = BrushFont, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            val fieldShape = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(fieldShape)
                    .background(Ink.Indigo2.copy(alpha = 0.8f))
                    .goldBorder(fieldShape, alpha = 0.45f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OIconView(OIcon.Search, Ink.Mist, Modifier.size(20.dp))
                Box(Modifier.weight(1f).padding(start = 10.dp)) {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.pick_search), color = Ink.Mist.copy(alpha = 0.6f), fontSize = 15.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Ink.Paper, fontSize = 15.sp),
                        cursorBrush = SolidColor(Ink.Gold),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape).clickable { query = "" },
                        contentAlignment = Alignment.Center
                    ) { OIconView(OIcon.Close, Ink.Mist, Modifier.size(16.dp)) }
                }
            }

            if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.pick_empty), color = Ink.Mist, fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 320.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize().navigationBarsPadding()
                ) {
                    items(shown, key = { it.pkg }) { app ->
                        AppRow(app, slotCounts[app.pkg] ?: 0) { onPick(app) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(app: AppInfo, count: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Ink.Indigo.copy(alpha = 0.85f))
            .goldBorder(shape, alpha = 0.25f)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(app.pkg, Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                app.label, color = Ink.Paper, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                if (count > 0) stringResource(R.string.pick_has, count) else app.pkg,
                color = if (count > 0) Ink.Gold else Ink.Mist, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Ink.Gold.copy(alpha = 0.14f))
                .goldBorder(RoundedCornerShape(50), alpha = 0.7f)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(stringResource(R.string.pick_add), color = Ink.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
