package ru.artyom.thebudsapp

//import androidx.compose.ui.hapticfeedback

//import androidx.compose.material3


//import com.google.accompanist.navigation.animation.AnimatedNavHost

import android.os.Vibrator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import ru.artyom.thebudsapp.ui.BudsAppViewModel
import ru.artyom.thebudsapp.ui.appUiState
import ru.artyom.thebudsapp.ui.mHomeScreen
import ru.artyom.thebudsapp.ui.mSettingsScreen
import ru.artyom.thebudsapp.ui.mTuningScreen
import ru.artyom.thebudsapp.ui.navigation.BottomNavBarCustom
import ru.artyom.thebudsapp.ui.navigation.NavigationActions
import ru.artyom.thebudsapp.ui.navigation.Screen
import ru.artyom.thebudsapp.ui.navigation.screens


private lateinit var vibrator: Vibrator

//fun BudsApp(

fun getScreenOfRoute(route:String?): Screen{
    var retval: Screen = Screen.HomeScreen
    screens.forEach { it ->
        if(route == it.route)
            retval = it
    }
    return retval;
}

@Composable
fun BudsApp(budsAppViewModel : BudsAppViewModel = viewModel(),
            serviceStarted: MutableState<Boolean>,
            launchDemo: () -> Unit,
            toggleService: (Boolean)->Unit){
    //val viewModel: BudsAppViewModel by viewModels()

    val budsUiState by budsAppViewModel.uiState.collectAsState()
    
    BudsAppNavigationWrapper(budsAppUIState = budsUiState,serviceStarted,launchDemo,toggleService)
}




@Composable
fun BudsAppNavigationWrapper(
    budsAppUIState: appUiState,
    serviceStarted: MutableState<Boolean>,
    launchDemo: () -> Unit,
    toggleService: (Boolean)->Unit
){
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navigationActions = remember(navController){
        NavigationActions(navController)
    }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    //val currentDestination = navBackStackEntry?.destination?.route ?: Screen.HomeScreen.route
    val currentDestination = getScreenOfRoute(navBackStackEntry?.destination?.route)
    

    BudsAppContent(budsAppUIState = budsAppUIState,
        navController = navController,
        currentDestination = currentDestination,
        navigateToDestination = navigationActions::navigateTo,
        serviceStarted = serviceStarted,
        launchDemo = launchDemo,
        toogleService = toggleService) {
        scope.launch{
            drawerState.open()
        }

    }
}

@Preview
@Composable
fun ContentPreview(){
    val budsAppViewModel : BudsAppViewModel = viewModel()
    val budsUiState by budsAppViewModel.uiState.collectAsState()
    val sStarted = remember { mutableStateOf(false) }
    BudsAppNavigationWrapper(budsAppUIState = budsUiState, serviceStarted = sStarted, launchDemo = {}, toggleService = {})
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudsAppContent(
    modifier: Modifier = Modifier,
    budsAppUIState: appUiState,
    navController: NavHostController,
    //currentDestination: String,
    serviceStarted: MutableState<Boolean>,
    launchDemo: () -> Unit,
    toogleService: (Boolean) -> Unit,
    currentDestination : Screen,
    navigateToDestination: (Screen) -> Unit,
    onDrawerClicked: () ->Unit = {}
) {
    val transition = updateTransition(targetState = currentDestination.title)
    //val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier,
            //.nestedScroll(scrollBehavior.nestedScrollConnection),
        //containerColor = MaterialTheme.colorScheme.primaryContainer,
        //contentColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = { /*AnimatedContent(){*/
                 BudsAppTopBar(currentDestination/*, scrollBehavior*/)
                },
        bottomBar =  {
            /*BottomNavBar(
                currentDestination = currentDestination.route,
                navigateToDestination = navigateToDestination)*/
            BottomNavBarCustom(
                currentDestination = currentDestination.route,
                navigateToDestination = navigateToDestination)
        }
    ){it-> Row(
        modifier = modifier
            .fillMaxSize()
            .padding(it)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                //.verticalScroll(state = rememberScrollState())
                //.background(MaterialTheme.colorScheme.surface)
        ) {
            BudsAppNavHost(
                budsAppUIState = budsAppUIState,
                navController = navController,
                modifier = Modifier.weight(1f),
                serviceStarted = serviceStarted,
                launchDemo = launchDemo,
                toogleService = toogleService
            )
        }
    }
}
}




@Composable
fun BudsAppNavHost(
    budsAppUIState: appUiState,
    navController: NavHostController,
    modifier: Modifier = Modifier,
    serviceStarted: MutableState<Boolean>,
    launchDemo: () -> Unit,
    toogleService: (Boolean)->Unit
){

    NavHost(navController = navController,
        startDestination = Screen.HomeScreen.route,
        modifier = modifier,
        /*enterTransition = {
            fadeIn(animationSpec = tween(150))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(150)) /*+
                    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(150)
                    )*/
        },
        popEnterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(150))
        },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(150))
        }*/
    ) {
        composable(Screen.HomeScreen.route) {
            mHomeScreen(Screen.HomeScreen, serviceStarted,launchDemo, toogleService)
        }
        composable(Screen.SettingsScreen.route) {
            mSettingsScreen(/*Screen.SettingsScreen*/budsAppUIState)
        }
        composable(Screen.TuningScreen.route) {
            mTuningScreen(budsAppUIState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudsAppTopBar(currentDestination: Screen/*, scrollBehavior: TopAppBarScrollBehavior*/){
    TopAppBar(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.primary)
            //.height(dimensionResource(id = R.dimen.padding_bigger))
        ,

        /*scrollBehavior = scrollBehavior,*/
        title = {
            val density = LocalDensity.current
            AnimatedContent(targetState = currentDestination.title,
                transitionSpec ={
                    fadeIn(animationSpec = tween(durationMillis = 200, delayMillis = 10, easing = FastOutLinearInEasing)) /*+
                            slideInVertically(initialOffsetY = { with(density) { 30.dp.roundToPx() } }, animationSpec = tween(durationMillis = 270, easing = LinearEasing))*/ togetherWith

                            fadeOut(animationSpec = tween(durationMillis = 200, delayMillis = 10, easing = FastOutLinearInEasing)) /*+
                            slideOutVertically(targetOffsetY = { with(density) { (-30).dp.roundToPx() } }, animationSpec = tween(durationMillis = 120, easing = LinearEasing))*/
                }
                ) {
                Text(text = stringResource(id = it))
            }
        }
    )


}