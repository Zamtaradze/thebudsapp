package ru.artyom.thebudsapp.ui.navigation

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.dimensionResource
import ru.artyom.thebudsapp.R


@Composable
fun BottomNavBar(
    currentDestination: String,
    navigateToDestination: (Screen)->Unit
) {
    val view = LocalView.current
    NavigationBar(modifier = Modifier
        .fillMaxWidth()
        .height(dimensionResource(R.dimen.padding_bigger))
    ) {
        screens.forEach { destination->
            NavigationBarItem(
                selected = currentDestination == destination.route,
                onClick = { navigateToDestination(destination)
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                          },
                    icon = {
                        //Icon(imageVector = destination.selectedIcon,
                        Icon(imageVector = if (currentDestination==destination.route)
                        {destination.selectedIcon}
                        else
                        {destination.unselectedIcon},
                            contentDescription = null,
                            )
                    }
            )
        }
    }
}

@Composable
fun BottomNavBarCustom(
    currentDestination: String,
    navigateToDestination: (Screen)->Unit
){
    val view = LocalView.current
    Row(modifier = Modifier
        .background(Color.Transparent)
        .padding(
            start = dimensionResource(id = R.dimen.padding_small),
            end = dimensionResource(id = R.dimen.padding_small),
            top = dimensionResource(id = R.dimen.padding_medium),
            bottom = dimensionResource(id = R.dimen.padding_medium),
        )
        //.background(Color.Transparent)
        //.background(brush = )
        .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically){
        screens.forEach { destination->
            NavBarItemCustom(
                selected = currentDestination == destination.route,
                onClick = {
                    navigateToDestination(destination)
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                },
                customIcon = {
                    Icon(imageVector = if (currentDestination==destination.route)
                    {destination.selectedIcon}
                    else
                    {destination.unselectedIcon},
                        contentDescription = null,
                    )
                },
            )
        }
    }
}

@Composable
fun NavBarItemCustom(
    modifier: Modifier = Modifier,
    selected:Boolean,
    onClick:()->Unit,
    customIcon: @Composable ()->Unit,
    ){
    val background =  if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else Color.Transparent
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else  MaterialTheme.colorScheme.secondary
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else .8f,
        visibilityThreshold = .000001f,
        animationSpec = spring(
            stiffness = Spring.StiffnessLow,
            dampingRatio = Spring.DampingRatioMediumBouncy,
        ),
        label = "scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (selected) 1f else .35f,
        label = "alpha"
    )
    Box(modifier = Modifier
        //.clickable{onClick()},
        .scale(scale)
        .alpha(alpha)
        .pointerInput(Unit){
            detectTapGestures {
                onClick()
            }
            //onClick()
        }

        ){
        customIcon()

    }
}

//@Preview
//@Composable
//fun BottomPreview(){
//    BottomNavBarCustom();
//}