package ru.artyom.thebudsapp.puservice

import android.Manifest
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.VibratorManager
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import ru.artyom.thebudsapp.R
import ru.artyom.thebudsapp.data.deviceObject
import ru.artyom.thebudsapp.data.knownDeviceList

class PopUpService : Service() {
    private var wakeLock: PowerManager.WakeLock? =null
    private var isServiceStarted = false
    private var isBluetoothReceiverRegistered = false

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private lateinit var dynamicFrame: FrameLayout
    private lateinit var deviceNameTextView: TextView
    protected var knownDeviceInst: deviceObject? = null

    //пока что просто в виде дефайна
    private /*lateinit*/ var visualAppearanceChoice = "image"


    private var TAG = "MyApp";
    override fun onBind(intent: Intent?): IBinder? {
        Log.d(TAG,"Bind\n")
        return null;

    }

    private val BluetoothCallback = object : BroadcastReceiver(){
        override fun onReceive(context: Context?, intent: Intent?) {
            when(intent?.action){
                BluetoothDevice.ACTION_ACL_CONNECTED->{
                    //val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice)
                    val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    device?.let {
                        //Log.d(TAG,"Bluetooth connected to ${it.name}");
                        Log.d(TAG,"Bluetooth connected");
                        //createBottomSheet(context, it)
                        showPopUpDialog(device/*context, it*/);
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        //super.onStartCommand(intent, flags, startId)
        when(intent?.action){
            "DEMO_POPUP" -> demoPopUpDialog(stopServiceWhenDismissed = !isServiceStarted)
            else -> ensureBluetoothReceiverRegistered()
        }
        /*Log.d(TAG, "onStartCommand startId: $startId")
        if(intent!=null){
            val action = intent.action
            Log.d(TAG, "intent.action == $action")
            when(action){
                //Actions.START.name->startService()
                //Actions.START

            }
        }*/

        return START_NOT_STICKY
        //return START_NOT_STICKY;
    }

    //private fun createCard() : Card
    override fun onCreate(){
        super.onCreate()
        Log.d(TAG,"Service Created\n")

        //val workRequest = OneTimeWorkRequestBuilder<BackgroundWorker>().build()
        //WorkManager.getInstance(this).enqueue(workRequest)
        //val notification = createNotificiation()
        //startForeground(1,)
        //startBackground
    }

    override fun onDestroy(){
        super.onDestroy()
        Log.d(TAG, "Service Destroyed")
        if (isBluetoothReceiverRegistered) {
            Toast.makeText(this, "service of thebudsapp has been killed", Toast.LENGTH_SHORT).show()
            unregisterReceiver(BluetoothCallback)
            isBluetoothReceiverRegistered = false
        }
        isServiceStarted = false
    }

    private fun ensureBluetoothReceiverRegistered() {
        if (isBluetoothReceiverRegistered) {
            return
        }

        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
        registerReceiver(BluetoothCallback, filter)
        isBluetoothReceiverRegistered = true
        isServiceStarted = true
        Toast.makeText(this, "Service Created", Toast.LENGTH_SHORT).show()
    }

    private fun buildKillPopUpAction(): () -> Unit = {
        if (::overlayView.isInitialized && overlayView.isAttachedToWindow) {
            overlayView.visibility = View.GONE
            windowManager.removeView(overlayView)
        }
    }

    private fun bindDismissBehavior(draggableLayout: DraggableLayout, killPopUp: () -> Unit) {
        draggableLayout.setOnEndAction(killPopUp)
        draggableLayout.setOnSwipeDismissAction(::playSwipeDismissHaptic)

        overlayView.setOnTouchListener { _, event ->
            if (event == null) {
                return@setOnTouchListener false
            }

            if (
                event.actionMasked == MotionEvent.ACTION_DOWN &&
                !isTouchInsideView(event.x, event.y, draggableLayout)
            ) {
                draggableLayout.dismiss()
                return@setOnTouchListener true
            }

            false
        }
    }

    private fun isTouchInsideView(touchX: Float, touchY: Float, targetView: View): Boolean {
        val left = targetView.x
        val top = targetView.y
        val right = left + targetView.width
        val bottom = top + targetView.height
        return touchX in left..right && touchY in top..bottom
    }

    private fun animatePopupEntrance(draggableLayout: DraggableLayout, durationMs: Long) {
        playPopupEntrancePullHaptic()
        draggableLayout.alpha = 0f
        draggableLayout.translationY = resources.displayMetrics.density * 48f
        draggableLayout.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(durationMs)
            .withEndAction(::playPopupEntranceSettleHaptic)
            .start()
    }

    private fun playPopupEntrancePullHaptic() {
        vibrate(
            VibrationEffect.createWaveform(
                longArrayOf(0L, 18L, 20L, 24L),
                intArrayOf(0, 28, 72, 132),
                -1
            )
        )
    }

    private fun playPopupEntranceSettleHaptic() {
        vibrate(VibrationEffect.createOneShot(16L, 176))
    }

    private fun playSwipeDismissHaptic() {
        vibrate(VibrationEffect.createOneShot(28L, 200))
    }

    private fun vibrate(effect: VibrationEffect) {
        val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            ?: return
        val vibrator = vibratorManager.defaultVibrator
        if (!vibrator.hasVibrator()) {
            return
        }

        runCatching {
            vibrator.vibrate(effect)
        }.onFailure {
            Log.w(TAG, "Failed to play popup haptic", it)
        }
    }

    protected fun showPopUpDialog(device: BluetoothDevice) {
        /*windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val layoutInflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        overlayView = layoutInflater.inflate(R.layout.popup_layout, null)
        dynamicFrame = overlayView.findViewById(R.id.visual_appearance)*/
        /*Runnable endAction = new Runnable(){
            killPopUp()  {
                windowManager.removeView(overlayView)
            }
        }*/

        val layoutInflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        overlayView = layoutInflater.inflate(R.layout.popup_layout, null) as ViewGroup

        val draggableLayout = overlayView.findViewById(R.id.popup_content) as DraggableLayout
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        dynamicFrame = overlayView.findViewById(R.id.visual_appearance)


        val killPopUp = buildKillPopUpAction()
        bindDismissBehavior(draggableLayout, killPopUp)


        deviceNameTextView = overlayView.findViewById(R.id.device_name)
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            return
        }

        knownDeviceInst = knownDeviceList.firstOrNull { it.name == device.name };
        deviceNameTextView.text = buildString {
            append(device.name)
            append("\n")
            append(getString(R.string.Connect))
        }

        if (knownDeviceInst != null){
            when (visualAppearanceChoice) {
                "image", "Image", "img"  -> {
                    val imageView = ImageView(this)
                    //knownDeviceInst!!.image?.let { imageView.setImageResource(it) }
                    imageView.setImageResource(knownDeviceInst!!.image!!)
                    //imageView.setImageResource(R.drawable.ic_launcher_foreground)
                    imageView.layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                    )
                    /*imageView.layoutParams.apply {
                        width = FrameLayout.LayoutParams.MATCH_PARENT
                        height = FrameLayout.LayoutParams.WRAP_CONTENT

                    }*/
                    dynamicFrame.addView(imageView)
                }

                /*"video" -> {
                    val videoView = VideoView(this)
                }*/
            }
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )

        windowManager.addView(overlayView, layoutParams)
        animatePopupEntrance(draggableLayout, 250)
    }

    protected fun demoPopUpDialog(stopServiceWhenDismissed: Boolean = false) {

        val device = object {
            val name = "realme Buds Air 5 Pro"
        }
        //val draggableLayout = overlayView.findViewById(R.id.popup_content) as DraggableLayout
        val layoutInflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        overlayView = layoutInflater.inflate(R.layout.popup_layout, null) as ViewGroup

        val draggableLayout = overlayView.findViewById(R.id.popup_content) as DraggableLayout
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        dynamicFrame = overlayView.findViewById(R.id.visual_appearance)

        val killPopUp: () -> Unit = {
            buildKillPopUpAction().invoke()
            if (stopServiceWhenDismissed) {
                stopSelf()
            }
        }
        bindDismissBehavior(draggableLayout, killPopUp)

        //overlayViewDragHelper = ViewDragHelper.create(draggableLayout, 0.7f, )

        //draggableLayout.setOnTouchListener
        /*overlayView.setOnTouchListener { v, event ->
            //overlayViewDragHelper.processTouchEvent(event)
            draggableLayout.onTouchEvent(event)
            if (event.action == MotionEvent.ACTION_DOWN){
               v.performClick()
           }
           true
        }*/


        deviceNameTextView = overlayView.findViewById(R.id.device_name)
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
            //return
        }

        knownDeviceInst = knownDeviceList.firstOrNull { it.name == device.name };
        deviceNameTextView.text = buildString {
            append(device.name)
            append(getString(R.string.Connect))
        }

        if (knownDeviceInst != null) {
            when (visualAppearanceChoice) {
                "image", "Image", "img" -> {
                    val imageView = ImageView(this)
                    //knownDeviceInst!!.image?.let { imageView.setImageResource(it) }
                    imageView.setImageResource(knownDeviceInst!!.image!!)
                    //imageView.setImageResource(R.drawable.ic_launcher_foreground)
                    imageView.layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                    )
                    /*imageView.layoutParams.apply {
                        width = FrameLayout.LayoutParams.MATCH_PARENT
                        height = FrameLayout.LayoutParams.WRAP_CONTENT

                    }*/
                    dynamicFrame.addView(imageView)
                }

                /*"video" -> {
                    val videoView = VideoView(this)
                }*/
            }
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )
        layoutParams.gravity = Gravity.BOTTOM

        windowManager.addView(overlayView, layoutParams)
        animatePopupEntrance(draggableLayout, 175)





    }

}

