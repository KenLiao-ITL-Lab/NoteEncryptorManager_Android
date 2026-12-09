package com.itl.kglab.noteEncryptorManager.ui.screen.main.route

import android.content.res.Configuration
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState

/**
 * 依 WindowSizeClass 自動切換底部 NavigationBar（手機）與左側 NavigationRail（平板）的自適應導覽容器。
 */
@Composable
fun MainAdaptiveNavigationScaffold(
    navController: NavController,
    showNavigationBar: Boolean = true,
    content: @Composable () -> Unit
) {
    val keyboardManager = LocalSoftwareKeyboardController.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val layoutType = if (showNavigationBar) {
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfo())
    } else {
        NavigationSuiteType.None
    }

    NavigationSuiteScaffold(
        layoutType = layoutType,
        navigationSuiteItems = {
            MainBottomNavigationItem.getItemList().forEach { item ->
                val isSelected = currentDestination?.hasRoute(item::class) == true
                item(
                    selected = isSelected,
                    onClick = {
                        if (!isSelected) {
                            navController.navigate(item) {
                                popUpTo(navController.graph.startDestinationId)
                                launchSingleTop = true
                            }
                            keyboardManager?.hide()
                        }
                    },
                    icon = {
                        Icon(
                            painter = painterResource(id = item.icon),
                            contentDescription = null
                        )
                    },
                    label = {
                        Text(
                            stringResource(id = item.label)
                        )
                    }
                )
            }
        },
        content = content
    )
}

@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO or Configuration.UI_MODE_TYPE_NORMAL
)
@Composable
fun BottomNavigationPreview() {
    NavigationBar {
        val currentRoute = "Converter"
        MainBottomNavigationItem.getItemList().forEach { item ->
            NavigationBarItem(
                selected = item.route == currentRoute,
                onClick = {},
                icon = {
                    Icon(
                        painter = painterResource(id = item.icon),
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        stringResource(id = item.label)
                    )
                }
            )
        }
    }
}
