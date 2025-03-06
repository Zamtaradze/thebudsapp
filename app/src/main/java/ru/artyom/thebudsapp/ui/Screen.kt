package ru.artyom.thebudsapp.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ru.artyom.thebudsapp.R
import ru.artyom.thebudsapp.data.RestType
import ru.artyom.thebudsapp.data.SettingsTypes
import ru.artyom.thebudsapp.data.TuneParams
import ru.artyom.thebudsapp.data.tuneTypes
import ru.artyom.thebudsapp.ui.navigation.Screen


@Composable
fun mHomeScreen( curScreen: Screen,
                 serviceStarted: MutableState<Boolean>,
                 launchDemo: () -> Unit,
                 toogleService: (Boolean) -> Unit){
    //paintTopAppBar(curScreen = curScreen)
    //var toogleButton by remember {mutableStateOf(Color.Red)}
    //var serviceStarted by remember {mutableStateOf(false)}

    //Для нужд демонстрации

    //

    //TODO: СДЕЛАТЬ ПРОСЬБУ ДОБАВИТЬ РАЗРЕШЕНИЯ У ПОЛЬЗОВАТЕЛЯ
    val buttonColor = if(serviceStarted.value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val buttonText = if(serviceStarted.value) R.string.ButtonOn else R.string.ButtonOff

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 50.dp), verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(450.dp))
            Text(text = "Будьте уверены, что даны необходимые разрешения для службы")//TODO: заменить через стринги
            Button(
                modifier = Modifier
                    //.background(buttonColor)
                    .wrapContentSize(Alignment.Center),
                colors = ButtonColors(
                    buttonColor,
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.background,
                    MaterialTheme.colorScheme.scrim,
                ),
                onClick = {
                    serviceStarted.value = !serviceStarted.value;
                    toogleService(serviceStarted.value)
                }) {
                Text(text = stringResource(id = buttonText))
            }
        }
        FloatingActionButton(
            shape = FloatingActionButtonDefaults.smallShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(dimensionResource(id = R.dimen.padding_medium))
            ,
            elevation = FloatingActionButtonDefaults.elevation(6.dp),
            onClick = {
                launchDemo()
            }) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                modifier = Modifier
            )
        }
    }

}

@Composable
fun mSettingsScreen(/*curScreen: Screen*/appUiState: appUiState){
//    //paintTopAppBar(curScreen = curScreen)
//    Column(
//        verticalArrangement = Arrangement.Top,
//        modifier = Modifier
//            .fillMaxWidth()
//            .padding(horizontal = 50.dp)
//    )
//    {
//        Row(
//            modifier = Modifier
//                .padding(
//                    start = dimensionResource(R.dimen.padding_small),
//                    top = dimensionResource(R.dimen.padding_medium),
//                    bottom = dimensionResource(R.dimen.padding_medium),
//                    end = dimensionResource(R.dimen.padding_small)
//                )
//                .fillMaxWidth(),
//            horizontalArrangement = Arrangement.SpaceBetween,
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//                //Spacer(modifier = Modifier.Companion.size(10.dp))
//                //ExpandableContent(content.group,isExpanded = content.expandState)
//            }
//        }
//    }
    var value by remember {mutableStateOf(false)}
    LazyColumn(modifier= Modifier
        .fillMaxSize()
        .padding(
            horizontal = dimensionResource(id = R.dimen.padding_medium),
            vertical = dimensionResource(id = R.dimen.padding_medium)
        )
    ) {
        items(SettingsTypes){ content->
            ExpandableMenuList(paramlist = content.group,
                sectionName = content.title,
                isExpanded = content.expandState,
                appUiState = appUiState)
            //Spacer(modifier = Modifier.Companion.size(10.dp))
            //ExpandableContent(content.group,isExpanded = content.expandState)
        }
    }
}


//@Preview
@Composable
fun mTuningScreen(/*curScreen: Screen*/appUiState: appUiState){

    //paintTopAppBar(curScreen = curScreen)
    var value by remember {mutableStateOf(false)}
    LazyColumn(modifier= Modifier
        .fillMaxSize()
        .padding(
            horizontal = dimensionResource(id = R.dimen.padding_medium),
            vertical = dimensionResource(id = R.dimen.padding_medium)
        )
    ) {
        items(tuneTypes){ content->
            ExpandableMenuList(paramlist = content.group,
                               sectionName = content.title,
                               isExpanded = content.expandState,
                               appUiState = appUiState)
            //Spacer(modifier = Modifier.Companion.size(10.dp))
            //ExpandableContent(content.group,isExpanded = content.expandState)
        }
    }
}
/*
@Preview(showBackground = true)
@Composable
fun mtunPreview(){

}*/


@Composable
fun AnimDownButton(isExpanded: MutableState<Boolean>){
    val view = LocalView.current
    //var isExpanded by remember {mutableStateOf(false)}
    val transition = updateTransition(targetState = isExpanded)
    val arrowRotationDegree by transition.animateFloat(label = "arrow") {
            state -> if(state.value) 180f else 0f
    }
    /*IconButton(onClick = {
        isExpanded.value = !isExpanded.value;
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
    ) {
        Icon(imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.rotate(arrowRotationDegree))
    }*/
    /*Box(modifier = Modifier.
        pointerInput(Unit){
            detectTapGestures(){
                isExpanded.value = !isExpanded.value;
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
    ){*/
        Icon(imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.rotate(arrowRotationDegree))
    /*}*/
}

@Composable
fun ExpandableMenuList(paramlist: List<TuneParams<Any>>, sectionName: String, isExpanded: MutableState<Boolean>, appUiState: appUiState){
    //var isExpanded by remember {mutableStateOf(false)}
    val view = LocalView.current

    Card(colors = CardColors(
        MaterialTheme.colorScheme.surfaceContainer,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.background,
        MaterialTheme.colorScheme.scrim,),
        modifier = Modifier
            .padding(dimensionResource(id = R.dimen.padding_smallest)))
    {
        Column(modifier= Modifier
            .fillMaxWidth()
            //.padding(horizontal = dimensionResource(id = R.dimen.padding_small))
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow,
                    //visibilityThreshold = IntSize(2, 2)
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectTapGestures() {
                            isExpanded.value = !isExpanded.value;
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        }
                    }
                    .padding(
                        start = dimensionResource(R.dimen.padding_small),
                        top = dimensionResource(R.dimen.padding_medium),
                        bottom = dimensionResource(R.dimen.padding_medium),
                        end = dimensionResource(R.dimen.padding_small)
                    )
                    .fillMaxWidth(),

                //.padding(5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val animColor = animateColorAsState(targetValue = if(isExpanded.value)
                    MaterialTheme.colorScheme.primary else
                    MaterialTheme.colorScheme.outline,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow,)
                    )
                Text(text = sectionName, color = animColor.value)
                AnimDownButton(isExpanded)
            }
            ExpandableContent(paramlist = paramlist, isExpanded = isExpanded, appUiState = appUiState)
        }
    }
}

@Preview
@Composable
fun DialogPrev(){
    SelectionDialog(specificParam = TuneParams("Скорость появления", 21, remember{mutableStateOf(350.0f)}), showDialogState = remember{mutableStateOf(true)})
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectionDialog(specificParam: TuneParams<Any>, showDialogState: MutableState<Boolean>) {
    Dialog(
        onDismissRequest = { showDialogState.value=false },) {
        Card(colors = CardColors(
            MaterialTheme.colorScheme.surfaceContainer,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.scrim,),
            modifier = Modifier
                .fillMaxWidth()
                //.padding(dimensionResource(id = R.dimen.padding_smallest))
                    ) {
            Column(modifier= Modifier
                .padding(
                    horizontal = dimensionResource(id = R.dimen.padding_medium),
                    vertical = dimensionResource(id = R.dimen.padding_medium)),
                    verticalArrangement = Arrangement.SpaceAround) {

                /*Text(//modifier = Modifier.padding(dimensionResource(id = R.dimen.padding_small)),
                    text = specificParam.title,
                    )*/
                Text(text = specificParam.title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(
                        top = dimensionResource(R.dimen.padding_smallest),
                        bottom = dimensionResource(R.dimen.padding_big))
                    //color = MaterialTheme.colorScheme.primary
                    )
                when (specificParam.specificParam) {
                    is MutableState<*> -> {
                        var state = (specificParam.specificParam as MutableState<*>).value
                        when (state) {
                            is String -> TextField(
                                value = (specificParam.specificParam as MutableState<String>).value,
                                onValueChange = {})

                            is Float -> {
                                TextField(
                                    value =   String.format("%.2f",(specificParam.specificParam as MutableState<String>).value),//specificParam.specificParam as MutableState<Float>).value.toString()
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    onValueChange = { newValue ->
                                        (specificParam.specificParam as MutableState<String>).value = newValue;
                                        //(specificParam.specificParam as MutableState<String>).value = it
                                    })

                                Slider(
                                    value = (specificParam.specificParam as MutableState<Float>).value,
                                    onValueChange = { newValue ->
                                        (specificParam.specificParam as MutableState<Float>).value = newValue
                                    },
                                    valueRange = 0f..500f
                                )
                            }

                            is Color -> {/*TODO*/
                            }
                        }
                    }
                    is RestType -> {
                        TextField(
                            value =   "Здесь должно быть что-то что покажет результат запроса",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            onValueChange = {})
//                            onValueChange = { newValue ->
//                                (specificParam.specificParam as MutableState<String>).value = newValue;
//                            })
                    }
                }
            }//
        }
    }


}

@Composable
fun ExpandableContent(paramlist: List<TuneParams<Any>>,
                      isExpanded: MutableState<Boolean>,
                      appUiState: appUiState,
                      /*coroutineScope: CoroutineScope*/) {
    //var showDialog by remember {mutableStateOf(false)}
    var showDialogStates = paramlist.map { mutableStateOf(false) }

    val scope = rememberCoroutineScope();

    val enterTrans = remember {
        expandVertically(expandFrom = Alignment.Top, animationSpec = tween(500)) +
                fadeIn(animationSpec = tween(300))
    }
    val exitTrans = remember {
        shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(500)) +
                fadeOut(animationSpec = tween(300))
    }

    AnimatedVisibility(visible = isExpanded.value, enter = enterTrans, exit = exitTrans) {
        //TODO:
        //Text(text = ",qwertyuiop[]asdfghjkl;'zxcvbnm,./", textAlign = TextAlign.Justify)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                //.padding(horizontal = 10.dp, vertical = 20.dp)
                //.padding(dimensionResource(id = R.dimen.padding_small))
        ) {
            //.padding(horizontal = 10.dp, vertical = 20.dp)
            paramlist.forEachIndexed { index,
                                       param ->
                //Card(modifier = Modifier.fillMaxSize() , shape = CardDefaults.outlinedShape) {
                Box(modifier = Modifier
                    .padding(
                        start = dimensionResource(R.dimen.padding_small),
                        top = dimensionResource(R.dimen.padding_medium),
                        bottom = dimensionResource(R.dimen.padding_medium),
                        end = dimensionResource(R.dimen.padding_small)
                    )
                    ) {
                    Row(

                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Text(text = param.title)
                        //Spacer(modifier = Modifier.width(20.dp))
                        Spacer(modifier = Modifier.weight(1f))
                        when (param.specificParam) {
                            is MutableState<*> -> {
                                var state = (param.specificParam as MutableState<*>).value
                                when (state) {

                                    is Boolean -> {
                                        Box(){
                                        Switch(//modifier = Modifier.padding(dimensionResource(id = R.dimen.padding_small)),
                                            checked = state,
                                            onCheckedChange = {
                                                (param.specificParam as MutableState<Boolean>).value =
                                                    it
                                            })
                                    }
                                    }

                                    is Float -> {
                                        Box(modifier = Modifier
                                            //.padding(dimensionResource(id = R.dimen.padding_small))
                                            .clickable {
                                                showDialogStates[index].value = true;
                                                //appUiState.showDialogStates[index].value = true;
                                            }) {
                                            //Text(text = (param.specificParam as MutableState<Float>).value.toString() );
                                            Text(
                                                text = (String.format(
                                                    "%.2f",
                                                    (param.specificParam as MutableState<String>).value
                                                ))
                                            )
                                        }
                                    }

                                    is String -> {
                                        Box(modifier = Modifier.clickable {
                                            showDialogStates[index].value = true;
                                            //appUiState.showDialogStates[index].value = true;
                                        }) {
                                            Text(text = (param.specificParam as MutableState<String>).value)
                                        }
                                    }
                                }
                            }
                            is RestType -> {
                                Box(modifier = Modifier.clickable {
                                    showDialogStates[index].value = true;
                                }) {
                                    Text(text = (param.specificParam as RestType).title)
                                }
                            }
                        }
                    }
                }
                //}

            }
        }
        //LaunchedEffect(key1 = appUiState.showDialogStates) {
            //scope.launch {
                paramlist.forEachIndexed { index, content ->
                if (showDialogStates[index].value == true) {
                    SelectionDialog(paramlist[index], showDialogStates[index]);
                    }
                }
            //}
        //}
    }
}




@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun paintTopAppBar(curScreen: Screen) {
    TopAppBar(
        //modifier = Modifier,
        colors = TopAppBarColors(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.scrim,
            MaterialTheme.colorScheme.surface
        ),
        title = {
            //Text(text = curScreen?.title ?: "Наушники")
            Text(text = stringResource(id = curScreen.title))

        },
        scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    )

}

