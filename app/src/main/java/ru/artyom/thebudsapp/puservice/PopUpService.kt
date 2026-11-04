package ru.artyom.thebudsapp.puservice

import android.Manifest
import android.animation.ValueAnimator
import android.app.ActivityManager
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.ImageDecoder
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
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
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresPermission
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import androidx.core.view.doOnPreDraw
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.artyom.thebudsapp.MainActivity
import ru.artyom.thebudsapp.R
import ru.artyom.thebudsapp.data.DeviceMediaType
import ru.artyom.thebudsapp.data.DeviceRepository
import ru.artyom.thebudsapp.data.UserConfigStore
import ru.artyom.thebudsapp.data.deviceObject
import ru.artyom.thebudsapp.data.knownDeviceList
import ru.artyom.thebudsapp.data.loadDeviceImage
import ru.artyom.thebudsapp.ui.DeviceImageView
import java.util.function.Consumer

class PopUpService : Service() {
    companion object {
        const val ACTION_DEMO_POPUP = "DEMO_POPUP"
        const val ACTION_SERVICE_STATE_CHANGED = "ru.artyom.thebudsapp.puservice.SERVICE_STATE_CHANGED"

        private const val EXTRA_SERVICE_MODE_ACTIVE = "extra_service_mode_active"
        private const val SERVICE_STATE_PREFS = "popup_service_state"
        private const val KEY_SERVICE_MODE_ACTIVE = "service_mode_active"

        private const val NOTIFICATION_CHANNEL_ID = "thebudsapp_popup_service"
        private const val NOTIFICATION_ID = 1001
        private const val POPUP_TIMEOUT_MS = 120_000L
        private const val ACTION_BATTERY_LEVEL_CHANGED =
            "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        private const val BATTERY_LEVEL_UNKNOWN = -1
        private const val BATTERY_LEVEL_BLUETOOTH_OFF = -100

        fun isServiceModeActive(context: Context): Boolean {
            val prefs = context.getSharedPreferences(SERVICE_STATE_PREFS, Context.MODE_PRIVATE)
            val persistedActive = prefs.getBoolean(KEY_SERVICE_MODE_ACTIVE, false)
            return persistedActive && isServiceProcessRunning(context)
        }

        @Suppress("DEPRECATION")
        private fun isServiceProcessRunning(context: Context): Boolean {
            val activityManager = context.getSystemService(ActivityManager::class.java) ?: return false
            return activityManager.getRunningServices(Int.MAX_VALUE).any {
                it.service.className == PopUpService::class.java.name
            }
        }
    }

    private var wakeLock: PowerManager.WakeLock? =null
    private var isServiceStarted = false
    private var isBluetoothReceiverRegistered = false
    private val popupHandler = Handler(Looper.getMainLooper())
    private var popupTimeout: Runnable? = null
    private var pendingPopupDevice: BluetoothDevice? = null
    private var stopServiceAfterPopup = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> dismissPopup()
                Intent.ACTION_USER_PRESENT -> {
                    val device = pendingPopupDevice
                    pendingPopupDevice = null
                    device?.let(::showPopUpDialog)
                }
            }
        }
    }

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private lateinit var dynamicFrame: FrameLayout
    private lateinit var deviceNameTextView: TextView
    private lateinit var batteryContainer: View
    private lateinit var batteryTextView: TextView
    private var activeVideoView: AspectRatioVideoView? = null
    private val mediaScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var imageLoadJob: Job? = null
    private lateinit var deviceRepository: DeviceRepository
    private var activePopupDeviceAddress: String? = null
    protected var knownDeviceInst: deviceObject? = null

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

                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    if (device != null && device.address == pendingPopupDevice?.address) {
                        pendingPopupDevice = null
                    }
                }

                ACTION_BATTERY_LEVEL_CHANGED -> {
                    val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    val batteryLevel = intent.getIntExtra(EXTRA_BATTERY_LEVEL, BATTERY_LEVEL_UNKNOWN)

                    if (
                        device != null &&
                        device.address == activePopupDeviceAddress &&
                        ::batteryContainer.isInitialized
                    ) {
                        bindBatteryInfo(device, batteryLevel)
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return when(intent?.action){
            ACTION_DEMO_POPUP -> {
                demoPopUpDialog(stopServiceWhenDismissed = !isServiceStarted)
                START_NOT_STICKY
            }

            else -> {
                enterServiceMode()
                START_STICKY
            }
        }
    }
    override fun onCreate(){
        super.onCreate()
        Log.d(TAG,"Service Created\n")
        createNotificationChannel()
        deviceRepository = DeviceRepository.getInstance(this)
        registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
            addAction(Intent.ACTION_USER_PRESENT)
        })
    }

    override fun onDestroy(){
        super.onDestroy()
        Log.d(TAG, "Service Destroyed")
        dismissPopup(stopService = false)
        mediaScope.cancel()
        pendingPopupDevice = null
        unregisterReceiver(screenReceiver)
        if (isBluetoothReceiverRegistered) {
            Toast.makeText(this, "service of thebudsapp has been killed", Toast.LENGTH_SHORT).show()
            unregisterReceiver(BluetoothCallback)
            isBluetoothReceiverRegistered = false
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        isServiceStarted = false
        updateServiceModeState(isActive = false)
    }

    private fun enterServiceMode() {
        enterForegroundMode()
        ensureBluetoothReceiverRegistered()
        updateServiceModeState(isActive = true)
    }

    private fun ensureBluetoothReceiverRegistered() {
        if (isBluetoothReceiverRegistered) {
            return
        }

        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
        filter.addAction(ACTION_BATTERY_LEVEL_CHANGED)
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        registerReceiver(BluetoothCallback, filter)
        isBluetoothReceiverRegistered = true
        isServiceStarted = true
        Toast.makeText(this, "Service Created", Toast.LENGTH_SHORT).show()
    }

    private fun enterForegroundMode() {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(getString(R.string.service_notification_text))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

        startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        )
    }

    private fun createNotificationChannel() {
        val notificationManager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            getString(R.string.service_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.service_notification_text)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun updateServiceModeState(isActive: Boolean) {
        getSharedPreferences(SERVICE_STATE_PREFS, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_SERVICE_MODE_ACTIVE, isActive)
            }

        sendBroadcast(
            Intent(ACTION_SERVICE_STATE_CHANGED)
                .setPackage(packageName)
                .putExtra(EXTRA_SERVICE_MODE_ACTIVE, isActive)
        )
    }

    private fun dismissPopup(stopService: Boolean = true) {
        popupTimeout?.let(popupHandler::removeCallbacks)
        popupTimeout = null
        stopActiveVideoPlayback()
        activePopupDeviceAddress = null
        if (::overlayView.isInitialized) {
            overlayView.findViewById<DraggableLayout>(R.id.popup_content).animate().cancel()
            if (overlayView.isAttachedToWindow) {
                windowManager.removeViewImmediate(overlayView)
            }
        }
        val shouldStopService = stopServiceAfterPopup && !isServiceStarted
        stopServiceAfterPopup = false
        if (stopService && shouldStopService) {
            stopSelf()
        }
    }

    private fun buildKillPopUpAction(): () -> Unit {
        val popup = overlayView
        return {
            if (overlayView === popup) {
                dismissPopup()
            }
        }
    }

    private fun schedulePopupTimeout(killPopUp: () -> Unit) {
        val timeout = Runnable { killPopUp() }
        popupTimeout = timeout
        popupHandler.postDelayed(timeout, POPUP_TIMEOUT_MS)
    }

    private fun canShowPopup(): Boolean {
        val powerManager = getSystemService(PowerManager::class.java)
        val keyguardManager = getSystemService(KeyguardManager::class.java)
        return powerManager.isInteractive && !keyguardManager.isKeyguardLocked
    }

    private fun bindVisualAppearance(knownDevice: deviceObject?, bluetoothName: String? = null) {
        dynamicFrame.removeAllViews()
        stopActiveVideoPlayback()

        if (knownDevice == null) {
            val device = deviceRepository.state.value.devices.firstOrNull { bluetoothName in it.bluetoothNames }
                ?: return
            val file = deviceRepository.mediaFile(device)
            if (!file.isFile) return
            when (device.mediaType) {
                DeviceMediaType.VIDEO -> attachLoopingVideo(Uri.fromFile(file))
                DeviceMediaType.IMAGE -> attachImage(ImageDecoder.createSource(file))
            }
            return
        }

        when {
            knownDevice.video != null -> attachLoopingVideo(knownDevice.video)
            knownDevice.image != null -> attachImage(knownDevice.image)
        }
    }

    private fun attachImage(imageResId: Int) {
        attachImage(ImageDecoder.createSource(resources, imageResId))
    }

    private fun attachImage(source: ImageDecoder.Source) {
        val imageView = DeviceImageView(this).apply {
            adjustViewBounds = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
        }
        dynamicFrame.addView(imageView)
        imageLoadJob = mediaScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { loadDeviceImage(source) }
            }
            result.onSuccess(imageView::setImageDrawable)
                .onFailure { Log.w("PopUpService", "Unable to load device image", it) }
        }
    }

//    private fun attachLoopingVideo(videoResId: Int) {
//        attachLoopingVideo("android.resource://$packageName/$videoResId".toUri())
//    }

    private fun attachLoopingVideo(videoResId: Int) {
        val videoUri = Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(packageName)
            .appendPath(videoResId.toString())
            .build()

        attachLoopingVideo(videoUri)
    }

    private fun attachLoopingVideo(videoUri: Uri) {
        val videoView = AspectRatioVideoView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
            setVideoUri(videoUri)
        }

        activeVideoView = videoView
        dynamicFrame.addView(videoView)
    }



    private fun stopActiveVideoPlayback() {
        imageLoadJob?.cancel()
        imageLoadJob = null
        activeVideoView?.apply {
            releasePlayer()
        }
        activeVideoView = null
    }

    private fun bindBatteryInfo(device: BluetoothDevice?, batteryLevelOverride: Int? = null) {
        if (!::batteryContainer.isInitialized || !::batteryTextView.isInitialized) {
            return
        }

        val shouldShowBattery = device?.let(::isAudioOutputDevice) == true
        if (!shouldShowBattery) {
            batteryContainer.alpha = 0f
            return
        }

        val batteryLevel = batteryLevelOverride
            ?.takeIf(::isValidBatteryLevel)
            ?: device?.let(::readBatteryLevel)

        if (batteryLevel == null) {
            batteryContainer.alpha = 0f
            return
        }

        batteryTextView.text = getString(R.string.battery_percentage, batteryLevel)
        batteryContainer.alpha = 1f
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private fun isAudioOutputDevice(device: BluetoothDevice): Boolean {
        val bluetoothClass = device.bluetoothClass ?: return false
        return bluetoothClass.doesClassMatch(BluetoothClass.PROFILE_A2DP) ||
            bluetoothClass.doesClassMatch(BluetoothClass.PROFILE_HEADSET) ||
            when (bluetoothClass.deviceClass) {
                BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
                BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
                BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE,
                BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO,
                BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER -> true
                else -> false
            }
    }

    private fun readBatteryLevel(device: BluetoothDevice): Int? {
        val reflectedLevel = runCatching {
            val method = BluetoothDevice::class.java.getMethod("getBatteryLevel")
            (method.invoke(device) as? Number)?.toInt()
        }.getOrElse {
            Log.d(TAG, "Unable to access BluetoothDevice.getBatteryLevel()", it)
            null
        }

        return reflectedLevel?.takeIf(::isValidBatteryLevel)
    }

    private fun isValidBatteryLevel(level: Int): Boolean {
        return level in 0..100 && level != BATTERY_LEVEL_UNKNOWN && level != BATTERY_LEVEL_BLUETOOTH_OFF
    }

    private fun bindDismissBehavior(draggableLayout: DraggableLayout, killPopUp: () -> Unit) {
        draggableLayout.setOnEndAction(killPopUp)
        draggableLayout.setDrivableBackProps(windowManager, 40)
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
        draggableLayout.alpha = 0f
        draggableLayout.translationY = resources.displayMetrics.density * 48f
        // With animations disabled, the final blur update must still run after attachment.
        draggableLayout.doOnPreDraw {
            val popup = draggableLayout.rootView
            val popupWindowManager = windowManager
            val windowParams = popup.layoutParams as WindowManager.LayoutParams
            val traceBlur = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
            val popupId = System.identityHashCode(draggableLayout)
            if (traceBlur) {
                // Video playback can change blur availability after the first frame.
                val blurEnabledListener = Consumer<Boolean> { enabled ->
                    if (!popup.isAttachedToWindow) return@Consumer
                    Log.d(
                        "PopupBlur",
                        "availability: view=$popupId, systemEnabled=$enabled, " +
                            "radius=${(popup.layoutParams as WindowManager.LayoutParams).blurBehindRadius}"
                    )
                }
                popup.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(view: View) = Unit

                    override fun onViewDetachedFromWindow(view: View) {
                        popupWindowManager.removeCrossWindowBlurEnabledListener(blurEnabledListener)
                        view.removeOnAttachStateChangeListener(this)
                    }
                })
                popupWindowManager.addCrossWindowBlurEnabledListener(mainExecutor, blurEnabledListener)
                Log.d(
                    "PopupBlur",
                    "start: view=$popupId, device=${Build.MANUFACTURER}/${Build.MODEL}, " +
                        "android=${Build.VERSION.RELEASE}, " +
                        "requested=${windowParams.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0}, " +
                        "radius=${windowParams.blurBehindRadius}, " +
                        "systemEnabled=${popupWindowManager.isCrossWindowBlurEnabled}, " +
                        "animatorsEnabled=${ValueAnimator.areAnimatorsEnabled()}, " +
                        "hardwareAccelerated=${popup.isHardwareAccelerated}"
                )
            }
            playPopupEntrancePullHaptic()
            draggableLayout.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(durationMs)
                .withEndAction {
                    if (traceBlur) {
                        Log.d(
                            "PopupBlur",
                            "end: view=$popupId, " +
                                "radius=${(popup.layoutParams as WindowManager.LayoutParams).blurBehindRadius}, " +
                                "alpha=${draggableLayout.alpha}, " +
                                "translation=(${draggableLayout.translationX}, ${draggableLayout.translationY}), " +
                                "systemEnabled=${popupWindowManager.isCrossWindowBlurEnabled}"
                        )
                    }
                    playPopupEntranceSettleHaptic()
                }
                .start()
        }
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
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (deviceRepository.state.value.loading) {
            pendingPopupDevice = device
            mediaScope.launch {
                deviceRepository.state.first { !it.loading }
                if (pendingPopupDevice?.address == device.address) showPopUpDialog(device)
            }
            return
        }
        if (!canShowPopup()) {
            pendingPopupDevice = device
            return
        }
        pendingPopupDevice = null
        dismissPopup(stopService = false)

        val layoutInflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        overlayView = layoutInflater.inflate(R.layout.popup_layout, null) as ViewGroup

        val draggableLayout = overlayView.findViewById(R.id.popup_content) as DraggableLayout
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        dynamicFrame = overlayView.findViewById(R.id.visual_appearance)
        batteryContainer = overlayView.findViewById(R.id.battery_container)
        batteryTextView = overlayView.findViewById(R.id.battery_text)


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

        knownDeviceInst = knownDeviceList.firstOrNull { device.name in it.name };
        deviceNameTextView.text = buildString {
            append(device.name)
        }

        bindVisualAppearance(knownDeviceInst, device.name)
        activePopupDeviceAddress = device.address
        bindBatteryInfo(device)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )

        val appConfig = UserConfigStore.getInstance(this).state.value.config
        if(appConfig.tuneParams.blurredBackground) {
            layoutParams.flags = layoutParams.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            layoutParams.blurBehindRadius = 0
        }

        windowManager.addView(overlayView, layoutParams)
        schedulePopupTimeout(killPopUp)
        animatePopupEntrance(draggableLayout, 250)
    }

    protected fun demoPopUpDialog(stopServiceWhenDismissed: Boolean = false) {
        if (!canShowPopup()) {
            if (stopServiceWhenDismissed) stopSelf()
            return
        }
        dismissPopup(stopService = false)
        stopServiceAfterPopup = stopServiceWhenDismissed

        val device = object {
            val name = "realme Buds Air 8 Pro"
        }
        val layoutInflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        overlayView = layoutInflater.inflate(R.layout.popup_layout, null) as ViewGroup

        val draggableLayout = overlayView.findViewById(R.id.popup_content) as DraggableLayout
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        dynamicFrame = overlayView.findViewById(R.id.visual_appearance)
        batteryContainer = overlayView.findViewById(R.id.battery_container)
        batteryTextView = overlayView.findViewById(R.id.battery_text)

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
            //return
        }

        knownDeviceInst = knownDeviceList.firstOrNull { device.name in it.name };
        deviceNameTextView.text = buildString {
            append(device.name)
        }

        bindVisualAppearance(knownDeviceInst)
        activePopupDeviceAddress = null
        bindBatteryInfo(device = null)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        )
        layoutParams.gravity = Gravity.BOTTOM

        val appConfig = UserConfigStore.getInstance(this).state.value.config
        if(appConfig.tuneParams.blurredBackground) {
            layoutParams.flags = layoutParams.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            layoutParams.blurBehindRadius = 0
        }

        windowManager.addView(overlayView, layoutParams)
        schedulePopupTimeout(killPopUp)
        animatePopupEntrance(draggableLayout, 175)
    }

}
