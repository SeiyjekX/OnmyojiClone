package com.onmyoji.cloner.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.onmyoji.cloner.R
import com.onmyoji.cloner.location.MockLocationService
import com.onmyoji.cloner.location.MockLocationState
import com.onmyoji.cloner.location.isMockAppAllowed
import com.onmyoji.cloner.ui.components.OIcon
import com.onmyoji.cloner.ui.components.OIconView
import com.onmyoji.cloner.ui.theme.BrushFont
import com.onmyoji.cloner.ui.theme.Ink
import com.onmyoji.cloner.ui.theme.goldBorder

private const val PREFS = "mock_prefs"

@Composable
fun MockLocationScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var lat by remember { mutableStateOf(prefs.getString("lat", "13.7563") ?: "") }
    var lng by remember { mutableStateOf(prefs.getString("lng", "100.5018") ?: "") }
    var acc by remember { mutableStateOf(prefs.getString("acc", "5") ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var allowed by remember { mutableStateOf(isMockAppAllowed(ctx)) }
    val running by MockLocationState.running.collectAsState()
    val denied by MockLocationState.denied.collectAsState()

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) allowed = isMockAppAllowed(ctx)
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    val msgInvalid = stringResource(R.string.mock_invalid)
    val msgPerm = stringResource(R.string.mock_need_perm)

    fun startService() {
        val la = lat.toDoubleOrNull()
        val lo = lng.toDoubleOrNull()
        val ac = acc.toFloatOrNull() ?: 5f
        if (la == null || lo == null || la !in -90.0..90.0 || lo !in -180.0..180.0) {
            error = msgInvalid
            return
        }
        error = null
        prefs.edit().putString("lat", lat).putString("lng", lng).putString("acc", acc).apply()
        val i = Intent(ctx, MockLocationService::class.java)
            .putExtra(MockLocationService.EXTRA_LAT, la)
            .putExtra(MockLocationService.EXTRA_LNG, lo)
            .putExtra(MockLocationService.EXTRA_ACC, ac)
        ContextCompat.startForegroundService(ctx, i)
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.ACCESS_FINE_LOCATION] == true) startService() else error = msgPerm
    }

    fun onStart() {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(ctx, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) startService() else permLauncher.launch(missing.toTypedArray())
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) { OIconView(OIcon.Back, Ink.Gold, Modifier.size(24.dp)) }
                Text(
                    stringResource(R.string.mock_title), color = Ink.Gold, fontSize = 21.sp,
                    fontFamily = BrushFont, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            StatusCard(
                ok = allowed,
                text = stringResource(if (allowed) R.string.mock_allowed else R.string.mock_not_allowed)
            )
            Spacer(Modifier.height(10.dp))
            StatusCard(
                ok = running,
                text = stringResource(if (running) R.string.mock_running else R.string.mock_stopped)
            )
            if (!allowed) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.mock_hint), color = Ink.Mist, fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(10.dp))
                GhostButton(stringResource(R.string.mock_open_dev)) {
                    runCatching {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Field(stringResource(R.string.mock_lat), lat) { lat = it }
            Spacer(Modifier.height(10.dp))
            Field(stringResource(R.string.mock_lng), lng) { lng = it }
            Spacer(Modifier.height(10.dp))
            Field(stringResource(R.string.mock_acc), acc) { acc = it }

            val shownError = error ?: if (denied) stringResource(R.string.mock_denied) else null
            if (shownError != null) {
                Spacer(Modifier.height(10.dp))
                Text(shownError, color = Ink.Vermilion, fontSize = 13.sp)
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SolidButton(stringResource(R.string.mock_start), Modifier.weight(1f)) { onStart() }
                GhostButton(stringResource(R.string.mock_stop), Modifier.weight(0.6f)) {
                    ctx.startService(
                        Intent(ctx, MockLocationService::class.java).setAction(MockLocationService.ACTION_STOP)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusCard(ok: Boolean, text: String) {
    val shape = RoundedCornerShape(14.dp)
    val c = if (ok) Ink.Gold else Ink.Mist
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Ink.Indigo.copy(alpha = 0.85f))
            .goldBorder(shape, alpha = if (ok) 0.6f else 0.2f)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(if (ok) Ink.Gold else Ink.Mist.copy(alpha = 0.4f)))
        Text(text, color = c, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Ink.Indigo2.copy(alpha = 0.8f))
            .goldBorder(shape, alpha = 0.35f)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(label, color = Ink.Mist, fontSize = 11.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Ink.Paper, fontSize = 17.sp),
            cursorBrush = SolidColor(Ink.Gold),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
        )
    }
}

@Composable
private fun SolidButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Ink.Gold, Color(0xFFF3D98C), Ink.GoldDeep)))
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Ink.Night, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .background(Ink.Gold.copy(alpha = 0.08f))
            .goldBorder(shape, alpha = 0.7f)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Ink.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
