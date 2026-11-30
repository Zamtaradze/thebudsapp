package ru.artyom.thebudsapp.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import ru.artyom.thebudsapp.R

sealed class Screen(
    val route: String,
    val title: Int,
    private val selectedIconContent: @Composable () -> ImageVector,
    private val unselectedIconContent: @Composable () -> ImageVector
) {
    val selectedIcon: ImageVector
        @Composable get() = selectedIconContent()

    val unselectedIcon: ImageVector
        @Composable get() = unselectedIconContent()

    object TuningScreen : Screen(
        "Tuning",
        R.string.label_Tuning,
        { Icons.AutoMirrored.Filled.List },
        { Icons.AutoMirrored.Outlined.List }
    )
    object HomeScreen : Screen(
        "Home",
        R.string.label_Home,
        { Icons.Filled.KeyboardArrowUp },
        { Icons.Outlined.KeyboardArrowUp }
    )
    object WearablesScreen : Screen(
        "Wearables",
        R.string.label_Wearables,
        { ImageVector.vectorResource(R.drawable.outline_devices_wearables_24) },
        { ImageVector.vectorResource(R.drawable.outline_devices_wearables_24) }
    )
}

val screens:List<Screen> = listOf(Screen.TuningScreen, Screen.HomeScreen, Screen.WearablesScreen);

class NavigationActions (private val navController: NavHostController){
    fun navigateTo(destination: Screen){
        navController.navigate(destination.route){

            popUpTo(navController.graph.findStartDestination().id){
                saveState=true
            }
            launchSingleTop = true;
            restoreState = true;
        }
    }
}
