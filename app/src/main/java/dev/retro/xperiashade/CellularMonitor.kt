package dev.retro.xperiashade

import android.content.Context
import android.content.pm.PackageManager
import android.telephony.ServiceState
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager

/** Only coarse signal/service indicators; never requests cell identity or device identifiers. */
object MobileSignal {
    var supported=false
    var level: Int?=null
    var inService: Boolean?=null
    var dataType: Int?=null
    /** Coarse generation label for a NETWORK_TYPE_* value; null when unknown or not cellular data. */
    fun generationOf(type: Int?): String? = when(type) {
        TelephonyManager.NETWORK_TYPE_GPRS, TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_GSM,
        TelephonyManager.NETWORK_TYPE_CDMA, TelephonyManager.NETWORK_TYPE_1xRTT, TelephonyManager.NETWORK_TYPE_IDEN -> "2G"
        TelephonyManager.NETWORK_TYPE_UMTS, TelephonyManager.NETWORK_TYPE_EVDO_0, TelephonyManager.NETWORK_TYPE_EVDO_A,
        TelephonyManager.NETWORK_TYPE_EVDO_B, TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_HSPA, TelephonyManager.NETWORK_TYPE_HSPAP, TelephonyManager.NETWORK_TYPE_TD_SCDMA,
        TelephonyManager.NETWORK_TYPE_EHRPD -> "3G"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G"
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        else -> null
    }
    fun generation() = generationOf(dataType)
}

class CellularMonitor(c: Context) {
    private val manager=c.applicationContext.getSystemService(TelephonyManager::class.java)
    private val executor=c.mainExecutor
    private var registered: TelephonyCallback?=null
    private val supported=c.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    private fun levelChanged(s: SignalStrength) { MobileSignal.level=s.level.coerceIn(0,4); Events.changed() }
    private fun serviceChanged(s: ServiceState) { MobileSignal.inService=s.state==ServiceState.STATE_IN_SERVICE; Events.changed() }
    private fun signalOnly()=object: TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
        override fun onSignalStrengthsChanged(s: SignalStrength) = levelChanged(s)
    }
    private fun withService()=object: TelephonyCallback(), TelephonyCallback.SignalStrengthsListener, TelephonyCallback.ServiceStateListener {
        override fun onSignalStrengthsChanged(s: SignalStrength) = levelChanged(s)
        override fun onServiceStateChanged(s: ServiceState) = serviceChanged(s)
    }
    /** Richest tier: adds the data connection type used for the 2G/3G/4G/5G label. */
    private fun withData()=object: TelephonyCallback(), TelephonyCallback.SignalStrengthsListener, TelephonyCallback.ServiceStateListener, TelephonyCallback.DataConnectionStateListener {
        override fun onSignalStrengthsChanged(s: SignalStrength) = levelChanged(s)
        override fun onServiceStateChanged(s: ServiceState) = serviceChanged(s)
        override fun onDataConnectionStateChanged(state: Int, networkType: Int) { MobileSignal.dataType=networkType; Events.changed() }
    }
    private fun tryRegister(cb: TelephonyCallback): Boolean {
        val m=manager ?: return false
        return try { m.registerTelephonyCallback(executor,cb); registered=cb; true }
        catch (_: SecurityException) { false }
        catch (_: UnsupportedOperationException) { false }
        catch (_: IllegalArgumentException) { false }
        catch (_: IllegalStateException) { false }
    }
    fun start() {
        MobileSignal.supported=supported
        if(!supported || manager==null || registered!=null) return
        // Some OEMs gate service/data callbacks behind extra permissions: degrade one tier at a time.
        if(!tryRegister(withData()) && !tryRegister(withService()) && !tryRegister(signalOnly())) MobileSignal.level=null
        // The data callback also reports the current connection state right after registration, so no
        // permission-gated one-shot query is needed here.
    }
    fun stop() {
        registered?.let { try { manager?.unregisterTelephonyCallback(it) } catch (_: SecurityException) { } }
        registered=null; MobileSignal.level=null; MobileSignal.inService=null; MobileSignal.dataType=null
    }
}