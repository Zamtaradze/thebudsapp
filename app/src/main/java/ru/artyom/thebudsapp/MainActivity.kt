package ru.artyom.thebudsapp

import android.content.BroadcastReceiver
import android.content.Context.RECEIVER_NOT_EXPORTED
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import ru.artyom.thebudsapp.puservice.PopUpService
import ru.artyom.thebudsapp.ui.theme.ThebudsasppTheme

class MainActivity : ComponentActivity() {
    //val viewModel: BudsAppViewModel by viewModels()
    private var serviceStarted = mutableStateOf(false)
    private var isServiceStateReceiverRegistered = false

    private val serviceStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            syncServiceState()
        }
    }

    //private var demoPopUpLaunch = mutableStateOf(false)
    override fun onCreate(savedInstanceState: Bundle?) {


        super.onCreate(savedInstanceState)
        syncServiceState()
        setContent {
            ThebudsasppTheme {
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.onSecondary,
                ){
                    BudsApp(serviceStarted=serviceStarted,
                        launchDemo = { demoPopUp() },
                        toggleService = {it->
                        if (it) startPopUpService() else stopPopUpService()
                    })

                    //startService(Intent(this, PopUpService::class.java))

                    /*Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    //Greeting("Android")

                }*/
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!isServiceStateReceiverRegistered) {
            registerReceiver(
                serviceStateReceiver,
                IntentFilter(PopUpService.ACTION_SERVICE_STATE_CHANGED),
                RECEIVER_NOT_EXPORTED
            )
            isServiceStateReceiverRegistered = true
        }
        syncServiceState()
    }

    override fun onResume() {
        super.onResume()
        syncServiceState()
    }

    override fun onStop() {
        if (isServiceStateReceiverRegistered) {
            unregisterReceiver(serviceStateReceiver)
            isServiceStateReceiverRegistered = false
        }
        super.onStop()
    }

    private fun startPopUpService() {
        val intent = Intent(this, PopUpService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopPopUpService() {
        val intent = Intent(this, PopUpService::class.java)
        stopService(intent)
    }

    private fun demoPopUp(){
        val intentDemoPopUp = Intent(this, PopUpService::class.java)
        intentDemoPopUp.action = PopUpService.ACTION_DEMO_POPUP
        startService(intentDemoPopUp)
    }

    private fun syncServiceState() {
        serviceStarted.value = PopUpService.isServiceModeActive(this)
    }

}



@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

//@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    ThebudsasppTheme {
        Greeting("Android")
    }

}
