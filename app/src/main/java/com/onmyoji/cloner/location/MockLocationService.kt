package com.onmyoji.cloner.location

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Process
import android.os.SystemClock
import com.onmyoji.cloner.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object MockLocationState {
    val running = MutableStateFlow(false)
    val denied = MutableStateFlow(false)
}

fun isMockAppAllowed(context: Context): Boolean = try {
    val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= 29) {
        ops.unsafeCheckOpNoThrow("android:mock_location", Process.myUid(), context.packageName)
    } else {
        @Suppress("DEPRECATION")
        ops.checkOpNoThrow("android:mock_location", Process.myUid(), context.packageName)
    }
    mode == AppOpsManager.MODE_ALLOWED
} catch (e: Exception) {
    false
}

class MockLocationService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMock()
            stopSelf()
            return START_NOT_STICKY
        }
        val lat = intent?.getDoubleExtra(EXTRA_LAT, 0.0) ?: 0.0
        val lng = intent?.getDoubleExtra(EXTRA_LNG, 0.0) ?: 0.0
        val acc = intent?.getFloatExtra(EXTRA_ACC, 5f) ?: 5f
        startInForeground()
        startMock(lat, lng, acc)
        return START_NOT_STICKY
    }

    private fun startInForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.mock_title), NotificationManager.IMPORTANCE_LOW)
            )
        }
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL)
        else @Suppress("DEPRECATION") Notification.Builder(this)
        val notification = builder
            .setContentTitle(getString(R.string.mock_notif_title))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun startMock(lat: Double, lng: Double, acc: Float) {
        job?.cancel()
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            providers.forEach { p ->
                try { lm.removeTestProvider(p) } catch (_: Exception) {}
                @Suppress("DEPRECATION")
                lm.addTestProvider(
                    p, false, false, false, false, true, true, true,
                    Criteria.POWER_LOW, Criteria.ACCURACY_FINE
                )
                lm.setTestProviderEnabled(p, true)
            }
        } catch (e: SecurityException) {
            MockLocationState.denied.value = true
            MockLocationState.running.value = false
            stopSelf()
            return
        }
        MockLocationState.denied.value = false
        MockLocationState.running.value = true
        job = scope.launch {
            while (isActive) {
                providers.forEach { p ->
                    val loc = Location(p).apply {
                        latitude = lat
                        longitude = lng
                        accuracy = acc
                        altitude = 0.0
                        speed = 0f
                        bearing = 0f
                        time = System.currentTimeMillis()
                        elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                    }
                    try { lm.setTestProviderLocation(p, loc) } catch (_: Exception) {}
                }
                delay(1000)
            }
        }
    }

    private fun stopMock() {
        job?.cancel()
        job = null
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        providers.forEach { p -> try { lm.removeTestProvider(p) } catch (_: Exception) {} }
        MockLocationState.running.value = false
    }

    override fun onDestroy() {
        stopMock()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.onmyoji.cloner.MOCK_STOP"
        const val EXTRA_LAT = "lat"
        const val EXTRA_LNG = "lng"
        const val EXTRA_ACC = "acc"
        private const val CHANNEL = "mock_location"
        private const val NOTIF_ID = 4021
    }
}
