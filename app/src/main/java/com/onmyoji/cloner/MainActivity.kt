package com.onmyoji.cloner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.onmyoji.cloner.ui.components.MoonTorii
import com.onmyoji.cloner.ui.components.RitualOverlay
import com.onmyoji.cloner.ui.components.SakuraRain
import com.onmyoji.cloner.ui.components.SpiritFlames
import com.onmyoji.cloner.ui.components.ToastBubble
import com.onmyoji.cloner.ui.screens.HomeScreen
import com.onmyoji.cloner.ui.screens.MockLocationScreen
import com.onmyoji.cloner.ui.screens.PickAppScreen
import com.onmyoji.cloner.ui.theme.Ink
import com.onmyoji.cloner.ui.theme.OnmyojiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            OnmyojiTheme { AppRoot() }
        }
    }
}

@Composable
private fun AppRoot(vm: MainViewModel = viewModel()) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val ritual by vm.ritual.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val googleSlots by vm.googleSlots.collectAsStateWithLifecycle()

    BackHandler(enabled = ritual != null || screen != Screen.Home) {
        if (ritual == null) vm.goHome()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ink.Night, Ink.Indigo, Ink.Night)))
    ) {
        MoonTorii(Modifier.fillMaxSize())
        SpiritFlames(Modifier.fillMaxSize())
        SakuraRain(Modifier.fillMaxSize())

        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
            label = "screen"
        ) { s ->
            when (s) {
                Screen.Home -> HomeScreen(
                    entries = entries,
                    engineReady = vm.engineReady,
                    onAdd = vm::openPick,
                    onOpen = vm::launch,
                    googleSupported = vm.googleSupported,
                    googleSlots = googleSlots,
                    onGoogle = vm::toggleGoogle,
                    onClone = vm::cloneAgain,
                    onClear = vm::clearData,
                    onDelete = vm::delete,
                    onMock = vm::openMock,
                    onLog = vm::copyLog
                )
                Screen.Pick -> PickAppScreen(
                    apps = apps,
                    slotCounts = entries.groupingBy { it.pkg }.eachCount(),
                    onBack = vm::goHome,
                    onPick = vm::addApp
                )
                Screen.Mock -> MockLocationScreen(onBack = vm::goHome)
            }
        }

        AnimatedVisibility(
            visible = message != null && ritual == null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 104.dp, start = 24.dp, end = 24.dp)
        ) {
            ToastBubble(message ?: "")
        }

        ritual?.let { RitualOverlay(it) }
    }
}
