package com.itl.kglab.noteEncryptorManager.ui.screen.main

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.itl.kglab.noteEncryptorManager.R
import com.itl.kglab.noteEncryptorManager.manager.BiometricPromptManager
import com.itl.kglab.noteEncryptorManager.ui.adaptive.rememberAdaptiveLayoutConfig
import com.itl.kglab.noteEncryptorManager.ui.screen.main.route.MainAdaptiveNavigationScaffold
import com.itl.kglab.noteEncryptorManager.ui.screen.main.route.MainBottomNavigationItem
import com.itl.kglab.noteEncryptorManager.ui.screen.main.route.MainRoute
import com.itl.kglab.noteEncryptorManager.ui.theme.NoteEncryptorManagerTheme
import com.itl.kglab.noteEncryptorManager.viewmodel.detail.DetailViewModel
import com.itl.kglab.noteEncryptorManager.viewmodel.editor.EditorViewModel
import com.itl.kglab.noteEncryptorManager.viewmodel.main.MainViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val detailViewModel: DetailViewModel by viewModels()
    private val editorViewModel: EditorViewModel by viewModels()

    private val bioAuthManager by lazy {
        BiometricPromptManager(this)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoteEncryptorManagerTheme {
                val navController = rememberNavController()
                val adaptiveConfig = rememberAdaptiveLayoutConfig()
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()
                var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
                var isSinglePaneDetailActive by remember { mutableStateOf(false) }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val isSettingFullScreen =
                    currentDestination?.hasRoute<MainBottomNavigationItem.Setting>() == true
                val isEditorFullScreen =
                    currentDestination?.hasRoute<MainBottomNavigationItem.Editor>() == true
                val hideMainChrome =
                    isSettingFullScreen || isEditorFullScreen || isSinglePaneDetailActive

                // 視窗尺寸動態切換時，自動在手機全頁子畫面與平板 Modal Dialog 間無縫轉換
                LaunchedEffect(adaptiveConfig.useModalDialogForSecondaryScreens) {
                    if (adaptiveConfig.useModalDialogForSecondaryScreens) {
                        if (isSettingFullScreen) {
                            navController.popBackStack()
                            showSettingsDialog = true
                        }
                        if (isEditorFullScreen) {
                            navController.popBackStack()
                        }
                    } else {
                        if (showSettingsDialog) {
                            showSettingsDialog = false
                            navController.navigate(MainBottomNavigationItem.Setting) {
                                launchSingleTop = true
                            }
                        }
                        if (editorViewModel.isEditorOpen && !isEditorFullScreen) {
                            navController.navigate(MainBottomNavigationItem.Editor) {
                                launchSingleTop = true
                            }
                        }
                    }
                }

                fun openSettings() {
                    if (adaptiveConfig.useModalDialogForSecondaryScreens) {
                        showSettingsDialog = true
                    } else if (!isSettingFullScreen) {
                        navController.navigate(MainBottomNavigationItem.Setting) {
                            launchSingleTop = true
                        }
                    }
                }

                fun showSnackbar(message: String) {
                    if (message.isBlank()) return
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(message)
                    }
                }

                val topBarTitle = when {
                    currentDestination?.hasRoute<MainBottomNavigationItem.NoteList>() == true ->
                        stringResource(id = R.string.bottom_nav_item_list)
                    else -> stringResource(id = R.string.app_name)
                }

                MainAdaptiveNavigationScaffold(
                    navController = navController,
                    showNavigationBar = !hideMainChrome
                ) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        topBar = {
                            if (!hideMainChrome) {
                                TopAppBar(
                                    title = { Text(text = topBarTitle) },
                                    actions = {
                                        IconButton(onClick = ::openSettings) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.icon_settings_24),
                                                contentDescription = stringResource(id = R.string.bottom_nav_item_setting)
                                            )
                                        }
                                    }
                                )
                            }
                        },
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState)
                        }
                    ) { innerPadding ->
                        MainRoute(
                            navHostController = navController,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding),
                            adaptiveConfig = adaptiveConfig,
                            viewModel = mainViewModel,
                            detailViewModel = detailViewModel,
                            editorViewModel = editorViewModel,
                            bioAuthManager = bioAuthManager,
                            showSettingsDialog = showSettingsDialog,
                            onSinglePaneDetailActiveChange = { active ->
                                isSinglePaneDetailActive = active
                            },
                            onOpenSettings = ::openSettings,
                            onDismissSettingsDialog = { showSettingsDialog = false },
                            onShowSnackbar = ::showSnackbar
                        )
                    }
                }
            }
        }
    }
}
