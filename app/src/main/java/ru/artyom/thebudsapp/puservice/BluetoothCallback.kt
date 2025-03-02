package ru.artyom.thebudsapp.puservice//package ru.artyom.thebudsapp.puservice
//
//import android.bluetooth.BluetoothDevice
//import android.content.BroadcastReceiver
//import android.content.Context
//import android.content.Intent
//
//class BluetoothCallback :BroadcastReceiver() {
//    override fun onReceive(context: Context?, intent: Intent?) {
//         when(intent?.action){
//             BluetoothDevice.ACTION_ACL_CONNECTED->{
//                //val serviceIntent = Intent(context, PopUpService::class.java)
//                //context?.startService(serviceIntent)
//
//                //val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice)
//                 val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
//                 device?.let {
//                     createBottomSheet()
//                 }
//             }
//         }
//        //TODO("Not yet implemented")
//    }
//}