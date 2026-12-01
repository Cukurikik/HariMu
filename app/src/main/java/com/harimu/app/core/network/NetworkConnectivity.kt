package com.harimu.app.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Pre-check konektivitas (C-01 §4, ADR-06-03). Sebelum request pertama dalam
 * satu operasi, periksa `ConnectivityManager.activeNetwork` +
 * `NetworkCapabilities.NET_CAPABILITY_INTERNET`: offline → gagal cepat dengan
 * `NO_NETWORK` tanpa menunggu timeout (menjawab A5-B17/RV-08).
 *
 * Pre-check adalah optimasi UX, bukan pengganti penanganan `IOException`:
 * jaringan dapat mati di tengah request; `IOException` tetap dipetakan ke
 * `NO_NETWORK` seperti sekarang.
 *
 * Tanpa izin baru: `ACCESS_NETWORK_STATE` adalah izin normal (granted
 * otomatis, tanpa dialog runtime).
 */
class NetworkConnectivity(private val connectivityManager: ConnectivityManager?) {

    /**
     * Status jaringan saat ini. `true` = online, `false` = offline,
     * `null` = tidak diketahui (tidak ada `ConnectivityManager`, mis. di
     * unit test tanpa init) — pemanggil harus melanjutkan tanpa pre-check.
     */
    fun isOnline(): Boolean? {
        val manager = connectivityManager ?: return null
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        fun fromContext(context: Context): NetworkConnectivity {
            val manager = context.applicationContext
                .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            return NetworkConnectivity(manager)
        }
    }
}
