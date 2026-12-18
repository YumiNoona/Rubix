package com.cubeguide.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cubeguide.core.PuzzleRegistry

private val rootScreens = setOf(Screen.HOME, Screen.PRACTICE, Screen.LEARN)

@Composable
fun CubeApp(vm: CubeViewModel = viewModel()) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(vm.screen, preferences.keepAwake) {
        val old = view.keepScreenOn
        view.keepScreenOn = preferences.keepAwake && (vm.screen in setOf(
            Screen.SCAN, Screen.ANALYZING, Screen.SETUP, Screen.GUIDE, Screen.CORRECT, Screen.TIMER,
        ) || vm.screen==Screen.PUZZLE_SOLVE)
        onDispose { view.keepScreenOn = old }
    }

    CompositionLocalProvider(LocalAppPreferences provides preferences) {
        val useDark=preferences.themeMode==AppThemeMode.DARK
        SideEffect {
            val activity=view.context as? android.app.Activity
            activity?.let { androidx.core.view.WindowCompat.getInsetsController(it.window,view).apply { isAppearanceLightStatusBars=!useDark;isAppearanceLightNavigationBars=!useDark } }
        }
        MaterialTheme(colorScheme = if(useDark) rubixDarkScheme() else rubixLightScheme(), typography = rubixTypography()) {
            var settings by remember { mutableStateOf(false) }
            var exit by remember { mutableStateOf(false) }
            val holder = rememberSaveableStateHolder()
            val root = vm.screen in rootScreens
            val puzzleGuide = vm.screen==Screen.PUZZLE_SOLVE && vm.puzzleSession().stage==MultiPuzzleStage.GUIDE
            val hideAppBar = vm.screen==Screen.GUIDE || puzzleGuide

            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    AnimatedContent(
                        targetState = vm.screen,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            if (preferences.reduceMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            else calmScreenTransform()
                        },
                        label = "screen",
                    ) { screen ->
                        val topPadding = if (screen==Screen.GUIDE || (screen==Screen.PUZZLE_SOLVE && vm.puzzleSession().stage==MultiPuzzleStage.GUIDE)) 0.dp else 56.dp
                        val bottomPadding = if (screen in rootScreens) 90.dp else 8.dp
                        Box(
                            Modifier.fillMaxSize().padding(
                                start = RubixTokens.screenPadding,
                                end = RubixTokens.screenPadding,
                                top = topPadding,
                                bottom = bottomPadding,
                            ),
                        ) {
                            holder.SaveableStateProvider(screen.name) {
                                when (screen) {
                                    Screen.HOME -> Home(vm)
                                    Screen.PRACTICE -> PracticeScreen(vm)
                                    Screen.VIRTUAL -> VirtualCubeScreen(vm)
                                    Screen.TIMER -> TimerScreen()
                                    Screen.LEARN -> LearnScreen(vm)
                                    Screen.SCAN_PICKER -> ScanPuzzlePickerScreen(onScan = vm::scanPuzzle)
                                    Screen.SCAN_PREPARE -> ThreeByThreeScanPreparation(vm::startThreeByThreeScan)
                                    Screen.PUZZLE_SOLVE -> MultiPuzzleFlow(vm.puzzleSession(),vm::closePuzzleSolve,vm::home)
                                    Screen.SCAN -> Scan(vm)
                                    Screen.REVIEW, Screen.CORRECT -> Review(vm)
                                    Screen.EDIT -> ColorEditorScreen(vm)
                                    Screen.ANALYZING -> AnalyzingScreen(vm)
                                    Screen.SETUP -> HoldingSetup(vm)
                                    Screen.GUIDE -> Guide(vm) { exit = true }
                                    Screen.DONE -> Done(vm)
                                }
                            }
                        }
                    }

                    if (!hideAppBar) {
                        RubixTopBar(
                            vm = vm,
                            root = root,
                            onBack = { handleBack(vm) { exit = true } },
                            onSettings = { settings = true },
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                    if (root) {
                        RubixDock(
                            selected = vm.screen,
                            onSelect = vm::open,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }

            BackHandler(vm.screen != Screen.HOME) { handleBack(vm) { exit = true } }
            if (settings) DisplaySettings { settings = false }
            if (exit) {
                AlertDialog(
                    onDismissRequest = { exit = false },
                    title = { Text("Leave this solve?") },
                    text = { Text("Your cube is saved. You can safely return to Solve.") },
                    confirmButton = { TextButton(onClick = { exit = false; vm.home() }) { Text("Leave") } },
                    dismissButton = { TextButton(onClick = { exit = false }) { Text("Stay") } },
                )
            }
        }
    }
}

private fun calmScreenTransform(): ContentTransform =
    (fadeIn(tween(180)) + scaleIn(tween(220), initialScale = .992f)) togetherWith fadeOut(tween(110))

private fun handleBack(vm: CubeViewModel, requestExit: () -> Unit) {
    when {
        vm.screen in rootScreens -> vm.open(Screen.HOME)
        vm.screen == Screen.VIRTUAL && vm.virtualMode != null -> vm.closeVirtualMode()
        vm.screen in setOf(Screen.VIRTUAL, Screen.TIMER) -> vm.open(Screen.PRACTICE)
        vm.screen == Screen.SCAN_PICKER -> vm.home()
        vm.screen == Screen.SCAN_PREPARE -> vm.openScanPicker()
        vm.screen == Screen.PUZZLE_SOLVE -> vm.handlePuzzleBack()
        vm.screen == Screen.SCAN -> vm.leaveScan()
        vm.screen == Screen.EDIT -> vm.cancelEdit()
        vm.screen == Screen.CORRECT && !vm.busy -> vm.cancelCorrection()
        vm.screen == Screen.REVIEW -> vm.leaveReview()
        vm.screen in setOf(Screen.ANALYZING, Screen.SETUP) -> vm.returnToReview()
        vm.screen == Screen.DONE -> vm.home()
        else -> requestExit()
    }
}

@Composable
private fun RubixTopBar(
    vm: CubeViewModel,
    root: Boolean,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = rememberTouchFeedback()
    Row(
        modifier.fillMaxWidth().height(56.dp).background(MaterialTheme.colorScheme.background.copy(alpha = .96f))
            .padding(start = 2.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!root) {
            IconButton(onClick = { feedback(); onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
        } else {
            Icon(Icons.Rounded.ViewInAr,null,Modifier.padding(start=8.dp).size(25.dp),tint=MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
        }
        Text(
            screenTitle(vm),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (root) {
            IconButton(onClick = { feedback(); onSettings() }) {
                Icon(Icons.Rounded.Tune, "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if(vm.screen==Screen.VIRTUAL && vm.virtualLessonTitle==null) {
            val preferences=LocalAppPreferences.current
            PuzzleSizeMenu(preferences.puzzleSize,preferences::updatePuzzleSize)
        } else if(vm.screen==Screen.REVIEW && vm.manualEntry) {
            ManualPuzzleMenu(vm.activePuzzle,vm::manualPuzzle)
        } else if(vm.screen==Screen.PUZZLE_SOLVE && vm.puzzleSession().stage==MultiPuzzleStage.EDIT && vm.puzzleSession().manualEntry) {
            ManualPuzzleMenu(vm.activePuzzle,vm::manualPuzzle)
        }
    }
}

private fun screenTitle(vm: CubeViewModel) = when (vm.screen) {
    Screen.HOME -> "Rubix"
    Screen.PRACTICE -> "Practice"
    Screen.LEARN -> "Learn"
    Screen.VIRTUAL -> vm.virtualMode?.title ?: "Virtual cube"
    Screen.TIMER -> "Timer"
    Screen.SCAN_PICKER -> "Choose puzzle"
    Screen.SCAN_PREPARE -> "Get ready"
    Screen.PUZZLE_SOLVE -> puzzleFlowTitle(vm.puzzleSession())
    Screen.SCAN -> "Scan"
    Screen.REVIEW -> if (vm.manualEntry) "Enter colors" else "Review"
    Screen.EDIT -> "Edit colors"
    Screen.CORRECT -> "Correct colors"
    Screen.ANALYZING -> "Checking cube"
    Screen.SETUP -> "Hold your cube"
    Screen.GUIDE -> "Solve"
    Screen.DONE -> "Complete"
}

@Composable
private fun RubixDock(selected: Screen, onSelect: (Screen) -> Unit, modifier: Modifier = Modifier) {
    val feedback = rememberTouchFeedback()
    Row(modifier.fillMaxWidth().padding(horizontal=20.dp, vertical=12.dp), horizontalArrangement=Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            DockItem("Practice", Icons.Rounded.SportsEsports, selected==Screen.PRACTICE, Modifier.weight(1f)) { feedback();onSelect(Screen.PRACTICE) }
            DockItem("Solve", Icons.Rounded.ViewInAr, selected==Screen.HOME, Modifier.weight(1f)) { feedback();onSelect(Screen.HOME) }
            DockItem("Learn", Icons.Rounded.School, selected==Screen.LEARN, Modifier.weight(1f)) { feedback();onSelect(Screen.LEARN) }
    }
}
@Composable
private fun DockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val duration = if(LocalAppPreferences.current.reduceMotion) 0 else 200
    val lift by animateDpAsState(if(selected) (-5).dp else 0.dp, tween(duration), label="Tab lift")
    val fill by animateColorAsState(if(selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,tween(duration),label="Tab background")
    val ink by animateColorAsState(if(selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,tween(duration),label="Tab text")
    Surface(
        onClick = onClick,
        modifier = modifier.offset(y=lift).height(54.dp).semantics { this.selected = selected; role = Role.Tab },
        color = fill,
        shadowElevation = 6.dp,
        shape = androidx.compose.foundation.shape.CircleShape,
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                icon,
                label,
                Modifier.size(24.dp),
                tint = ink,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = ink,
            )
        }
    }
}
