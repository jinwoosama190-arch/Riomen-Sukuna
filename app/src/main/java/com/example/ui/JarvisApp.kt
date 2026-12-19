package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.model.AppLanguage
import com.example.ui.components.JarvisBackdrop
import com.example.ui.components.JarvisBottomBar
import com.example.ui.components.JarvisDestination
import com.example.ui.components.JarvisNavRail
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.JarvisTheme
import com.example.util.LocaleHelper

@Composable
fun JarvisApp(
    viewModel: JarvisViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var pendingStartListeningAfterGrant by remember { mutableStateOf(false) }

    val localizedContext = remember(baseContext, uiState.effectiveLocale) {
        LocaleHelper.createLocalizedContext(baseContext, uiState.effectiveLocale)
    }

    val systemSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull { !it.isNullOrBlank() }?.trim()
            if (!transcript.isNullOrEmpty()) {
                viewModel.onSystemSpeechResult(transcript)
            }
        }
    }

    fun launchSystemSpeechDialog() {
        try {
            val prompt = localizedContext.getString(R.string.core_subtitle_listening)
            val intent = viewModel.buildSystemSpeechIntent(prompt)
            systemSpeechLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.onMicPermissionDenied()
        }
    }

    fun openTtsSettings() {
        try {
            baseContext.startActivity(
                Intent("com.android.settings.TTS_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            try {
                baseContext.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Exception) {
                // No system settings handler available
            }
        }
    }

    fun openInstallTtsVoices() {
        try {
            baseContext.startActivity(
                Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            openTtsSettings()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onAppResumed(granted)
        if (granted && pendingStartListeningAfterGrant) {
            pendingStartListeningAfterGrant = false
            viewModel.startListeningOrSuggestFallback(::launchSystemSpeechDialog)
        } else if (!granted) {
            pendingStartListeningAfterGrant = false
            viewModel.onMicPermissionDenied()
        }
    }

    // Sync permission, STT service availability, TTS engine & media volume on every resume
    DisposableEffect(lifecycleOwner, baseContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    baseContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.onAppResumed(granted)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val layoutDirection = if (uiState.isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalLayoutDirection provides layoutDirection
    ) {
        JarvisTheme(isArabic = uiState.isArabicUi) {
            val haptics = LocalHapticFeedback.current
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: JarvisDestination.CORE.route

            fun performHaptic() {
                if (uiState.preferences.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }

            fun navigateTo(dest: JarvisDestination) {
                performHaptic()
                navController.navigate(dest.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            fun handleMicAction() {
                performHaptic()
                if (uiState.isSpeaking) {
                    viewModel.stopSpeaking()
                    return
                }
                if (uiState.isListening) {
                    viewModel.stopListening()
                    return
                }
                val granted = ContextCompat.checkSelfPermission(
                    baseContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.onAppResumed(true)
                    viewModel.startListeningOrSuggestFallback(::launchSystemSpeechDialog)
                } else {
                    pendingStartListeningAfterGrant = true
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            JarvisBackdrop(showHudGrid = uiState.preferences.showHudGrid) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 700.dp

                    val navHostContent: @Composable (Modifier) -> Unit = { navModifier ->
                        NavHost(
                            navController = navController,
                            startDestination = JarvisDestination.CORE.route,
                            modifier = navModifier,
                            enterTransition = { fadeIn(tween(220)) },
                            exitTransition = { fadeOut(tween(180)) }
                        ) {
                            composable(JarvisDestination.CORE.route) {
                                HomeScreen(
                                    uiState = uiState,
                                    onOrbClick = { handleMicAction() },
                                    onMicClick = { handleMicAction() },
                                    onInputChanged = viewModel::onInputTextChanged,
                                    onSendClick = {
                                        performHaptic()
                                        viewModel.submitTypedMessage()
                                    },
                                    onQuickPrompt = { prompt ->
                                        performHaptic()
                                        viewModel.submitQuickPrompt(prompt)
                                    },
                                    onOpenComms = { navigateTo(JarvisDestination.COMMS) },
                                    onToggleSpeakLatest = { msg ->
                                        performHaptic()
                                        viewModel.toggleSpeakMessage(msg)
                                    },
                                    onQuickToggleLanguage = {
                                        performHaptic()
                                        val nextLang = if (uiState.isArabicUi) {
                                            AppLanguage.ENGLISH
                                        } else {
                                            AppLanguage.ARABIC
                                        }
                                        viewModel.setAppLanguage(nextLang)
                                    },
                                    onDismissBanner = viewModel::dismissBanner,
                                    onUseSystemMic = ::launchSystemSpeechDialog,
                                    onOpenTtsSettings = ::openTtsSettings
                                )
                            }

                            composable(JarvisDestination.COMMS.route) {
                                ChatScreen(
                                    uiState = uiState,
                                    onInputChanged = viewModel::onInputTextChanged,
                                    onSendClick = {
                                        performHaptic()
                                        viewModel.submitTypedMessage()
                                    },
                                    onMicClick = { handleMicAction() },
                                    onToggleSpeak = { msg ->
                                        performHaptic()
                                        viewModel.toggleSpeakMessage(msg)
                                    },
                                    onClearConversation = {
                                        performHaptic()
                                        viewModel.clearConversation()
                                    },
                                    onDismissBanner = viewModel::dismissBanner,
                                    onUseSystemMic = ::launchSystemSpeechDialog,
                                    onOpenTtsSettings = ::openTtsSettings
                                )
                            }

                            composable(JarvisDestination.SETTINGS.route) {
                                SettingsScreen(
                                    uiState = uiState,
                                    onSetAppLanguage = { lang ->
                                        performHaptic()
                                        viewModel.setAppLanguage(lang)
                                    },
                                    onSetSpeechLocale = { opt ->
                                        performHaptic()
                                        viewModel.setSpeechLocale(opt)
                                    },
                                    onRequestMicPermission = {
                                        performHaptic()
                                        pendingStartListeningAfterGrant = false
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    onLaunchSystemMic = {
                                        performHaptic()
                                        launchSystemSpeechDialog()
                                    },
                                    onOpenTtsSettings = ::openTtsSettings,
                                    onInstallTtsVoices = ::openInstallTtsVoices,
                                    onSetAutoSpeak = viewModel::setAutoSpeak,
                                    onSetEchoMode = viewModel::setEchoMode,
                                    onSetSpeechRate = viewModel::setSpeechRate,
                                    onSetSpeechPitch = viewModel::setSpeechPitch,
                                    onSetSelectedVoice = viewModel::setSelectedVoice,
                                    onTestVoice = {
                                        performHaptic()
                                        viewModel.testVoice(localizedContext)
                                    },
                                    onSetHaptics = viewModel::setHapticsEnabled,
                                    onSetShowHudGrid = viewModel::setShowHudGrid
                                )
                            }
                        }
                    }

                    if (useNavRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            JarvisNavRail(
                                currentRoute = currentRoute,
                                onNavigate = ::navigateTo
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                navHostContent(Modifier.fillMaxSize())
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                JarvisBottomBar(
                                    currentRoute = currentRoute,
                                    onNavigate = ::navigateTo
                                )
                            }
                        ) { innerPadding ->
                            navHostContent(
                                Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }
    }
}
