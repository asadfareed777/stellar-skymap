package com.asadfareed.cobaltdusk

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.asadfareed.cobaltdusk.ui.SkyViewModel
import com.asadfareed.cobaltdusk.ui.sky.SkyScreen
import com.asadfareed.cobaltdusk.ui.theme.Space
import com.asadfareed.cobaltdusk.ui.theme.CobaltduskTheme
import com.asadfareed.cobaltdusk.ui.tonight.TonightScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CobaltduskTheme { CobaltduskRoot() } }
    }
}

private object Routes {
    const val SKY = "sky"
    const val TONIGHT = "tonight"
}

@Composable
private fun CobaltduskRoot() {
    val navController = rememberNavController()
    // Activity-scoped: Sky and Tonight share one clock, location and view state.
    val viewModel: SkyViewModel = hiltViewModel()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.refreshLocation()
    }
    LaunchedEffect(Unit) { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }

    fun go(target: String) = navController.navigate(target) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        containerColor = Space.Void,
        bottomBar = {
            NavigationBar(containerColor = Space.Panel) {
                listOf(
                    Triple(Routes.SKY, "Sky", Icons.Rounded.AutoAwesome),
                    Triple(Routes.TONIGHT, "Tonight", Icons.Rounded.NightsStay),
                ).forEach { (r, label, icon) ->
                    NavigationBarItem(
                        selected = route == r,
                        onClick = { go(r) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Space.Void,
                            indicatorColor = Space.Accent,
                            selectedTextColor = Space.Accent,
                            unselectedIconColor = Space.Muted,
                            unselectedTextColor = Space.Muted,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(navController, startDestination = Routes.SKY, modifier = Modifier.padding(bottom = padding.calculateBottomPadding())) {
            composable(Routes.SKY) {
                SkyScreen(viewModel, onRequestLocation = {
                    permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                })
            }
            composable(Routes.TONIGHT) {
                TonightScreen(viewModel, onShowInSky = { id ->
                    viewModel.focusOn(id)
                    go(Routes.SKY)
                })
            }
        }
    }
}
