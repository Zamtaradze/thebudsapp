//package ru.artyom.thebudsapp.puservice
//
//import android.os.Bundle
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.compose.foundation.Image
//import androidx.compose.foundation.layout.Column
//import androidx.compose.foundation.layout.Spacer
//import androidx.compose.foundation.layout.fillMaxWidth
//import androidx.compose.foundation.layout.height
//import androidx.compose.foundation.layout.padding
//import androidx.compose.material3.ExperimentalMaterial3Api
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.ModalBottomSheet
//import androidx.compose.material3.Text
//import androidx.compose.material3.rememberModalBottomSheetState
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.LaunchedEffect
//import androidx.compose.runtime.getValue
//import androidx.compose.runtime.mutableStateOf
//import androidx.compose.runtime.remember
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.res.dimensionResource
//import androidx.compose.ui.res.painterResource
//import androidx.compose.ui.res.stringResource
//import androidx.compose.ui.tooling.preview.Preview
//import ru.artyom.thebudsapp.R
//import ru.artyom.thebudsapp.ui.theme.ThebudsasppTheme
//
//class PUServiceActivity : ComponentActivity() {
//    @OptIn(ExperimentalMaterial3Api::class)
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContent {
//            ThebudsasppTheme {
//                val deviceName = intent.getStringExtra("device_name")
//
//                var showBottomSheet by remember { mutableStateOf(false) }
//                val bottomSheetState = rememberModalBottomSheetState()
//
//                if(!deviceName.isNullOrEmpty()){
//                    showBottomSheet = true
//                }
//
//                ModalBottomSheet(
//                    onDismissRequest = { showBottomSheet=false },
//                    sheetState = bottomSheetState) {
//                    //if (deviceName != null) {
//                        //PopUpContent(deviceName)
//                        PopUpContent("test")
//                    //}
//                }
//
//                if(showBottomSheet){
//                    LaunchedEffect(Unit) {
//                        bottomSheetState.show()
//                    }
//                }
//            }
//        }
//    }
//}
//
//@Composable
//fun PopUpContent(deviceName: String){
//    Column(
//        modifier = Modifier
//            .fillMaxWidth()
//            .padding(dimensionResource(id = R.dimen.padding_medium))
//    ){
//        Text(text = "$deviceName "+stringResource(id = R.string.Connect),
//            style = MaterialTheme.typography.titleLarge)
//        Spacer(modifier = Modifier.height(dimensionResource(id = R.dimen.padding_small)))
//        Image(painter = painterResource(id = R.drawable.budsimg),
//            contentDescription = "budsImg",
//            modifier = Modifier
//                .fillMaxWidth(),
//
//            alignment = Alignment.Center
//
//            )
//    }
//}
//
//
//@Preview
//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun BottomSheetPreview(deviceName: String = "Realme AirBuds 5 Pro"){
//    //Text(text="пыпа")
//    val bottomSheetState = rememberModalBottomSheetState()
//    LaunchedEffect(Unit) {
//        bottomSheetState.show()
//    }
//        ModalBottomSheet(
//            sheetState = bottomSheetState,
//            //modifier = Modifier.height(100.dp),
//            onDismissRequest = { /*TODO*/ },
//        ) {
//            PopUpContent(deviceName)
//        }
//}