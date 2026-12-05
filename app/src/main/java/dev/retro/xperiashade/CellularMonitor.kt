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
}

class CellularMonitor(c: Context) {
    private val manager=c.applicationContext.getSystemService(TelephonyManager::class.java)
    private val executor=c.mainExecutor
    private var registered: TelephonyCallback?=null
    private val supported=c.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    fun start() {
        MobileSignal.supported=supported
        if(!supported || manager==null || registered!=null) return
        val full=object: TelephonyCallback(), TelephonyCallback.SignalStrengthsListener, TelephonyCallback.ServiceStateListener {
            override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                MobileSignal.level=signalStrength.level.coerceIn(0,4); Events.changed()
            }
            override fun onServiceStateChanged(serviceState: ServiceState) {
                MobileSignal.inService=serviceState.state==ServiceState.STATE_IN_SERVICE; Events.changed()
            }
        }
        try { manager.registerTelephonyCallback(executor,full); registered=full }
        catch (_: SecurityException) {
            // Some OEMs gate service-state callbacks. Still try the public signal-only callback.
            val signal=object: TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                    MobileSignal.level=signalStrength.level.coerceIn(0,4); Events.changed()
                }
            }
            try { manager.registerTelephonyCallback(executor,signal); registered=signal }
            catch (_: SecurityException) { MobileSignal.level=null }
            catch (_: UnsupportedOperationException) { MobileSignal.level=null }
            catch (_: IllegalArgumentException) { MobileSignal.level=null }
            catch (_: IllegalStateException) { MobileSignal.level=null }
        } catch (_: UnsupportedOperationException) { MobileSignal.level=null }
        catch (_: IllegalArgumentException) { MobileSignal.level=null }
        catch (_: IllegalStateException) { MobileSignal.level=null }
    }
    fun stop() {
        registered?.let { try { manager?.unregisterTelephonyCallback(it) } catch (_: SecurityException) { } }
        registered=null; MobileSignal.level=null; MobileSignal.inService=null
    }
}
