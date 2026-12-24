package com.reelhome.app.splash

import android.content.Context
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.URLDecoder
import javax.inject.Inject
import kotlinx.coroutines.*

/** A local presentation hint only. Never send or persist raw referrers or click IDs. */
internal fun launcherCampaign(raw: String): Boolean {
    if (raw.length !in 1..4096) return false
    return try {
        val fields = raw.split('&').groupBy({ URLDecoder.decode(it.substringBefore('='), "UTF-8") },
            { URLDecoder.decode(it.substringAfter('=', ""), "UTF-8") })
        fields["utm_source"]?.singleOrNull() == "meta" &&
            fields["utm_campaign"]?.singleOrNull() == "reelhome_launcher"
    } catch (_: IllegalArgumentException) { false }
}

class InstallCampaign @Inject constructor(@ApplicationContext private val context: Context) {
    suspend fun invite(): Boolean {
        if (com.reelhome.app.launcher.HomeRole.isDefaultHome(context)) return false
        // The separate demo APK has no Play installation. Exercise the tagged path there.
        if (com.reelhome.app.BuildConfig.APPLICATION_ID == "com.reelhome.app.preview") {
            return launcherCampaign("utm_source=meta&utm_campaign=reelhome_launcher")
        }
        return readPlay()
    }

    private suspend fun readPlay(): Boolean = withTimeoutOrNull(1200L) {
        withContext(Dispatchers.IO) {
            val client = InstallReferrerClient.newBuilder(context).build()
            try {
                val connected = CompletableDeferred<Boolean>()
                client.startConnection(object : InstallReferrerStateListener {
                    override fun onInstallReferrerSetupFinished(code: Int) {
                        connected.complete(code == InstallReferrerClient.InstallReferrerResponse.OK)
                    }
                    override fun onInstallReferrerServiceDisconnected() { connected.complete(false) }
                })
                connected.await() && launcherCampaign(client.installReferrer.installReferrer.orEmpty())
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { false }
            finally { runCatching { client.endConnection() } }
        }
    } ?: false
}
