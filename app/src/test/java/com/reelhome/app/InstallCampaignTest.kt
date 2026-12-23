package com.reelhome.app

import com.reelhome.app.splash.launcherCampaign
import org.junit.Assert.*
import org.junit.Test

class InstallCampaignTest {
    private val tag = "utm_source=meta&utm_campaign=reelhome_launcher"
    @Test fun tagged() {
        assertTrue(launcherCampaign(tag))
        assertTrue(launcherCampaign("utm_campaign=reelhome%5Flauncher&utm_source=meta&extra=1"))
    }
    @Test fun unknownAndOrganic() {
        listOf("", "utm_source=google-play&utm_medium=organic", "utm_source=meta", "fbclid=123",
            "utm_source=web&utm_campaign=reelhome_launcher", "utm_source=meta&utm_campaign=other")
            .forEach { assertFalse(launcherCampaign(it)) }
    }
    @Test fun invalidTags() {
        listOf("&utm_source=meta", "&utm_campaign=other", "&bad=%GG", "&x=" + "x".repeat(4096))
            .forEach { assertFalse(launcherCampaign(tag + it)) }
    }
}
