package com.reelhome.app.analytics

import com.reelhome.app.monetization.RemoteRules
import android.app.Application
import android.content.Context
import com.reelhome.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow

// Only this fixed vocabulary crosses the analytics boundary. No arbitrary parameters.
internal enum class Action(val event: String) {
    OPEN("fb_mobile_activate_app"), INTRO_DONE("home_intro_complete"),
    QUIZ_DONE("fb_mobile_tutorial_completion"), SKIP("setup_skipped"),
    START("discovery_started"), EDIT("preferences_updated"),
    HOME("home_tab"), EXPLORE("explore_tab"), SEARCH_TAB("search_tab"),
    LIST("watchlist_tab"), PROFILE("profile_tab"),
    SEARCH("fb_mobile_search"), FILTER("search_filter_changed"),
    DETAIL("fb_mobile_content_view"), TRAILER("trailer_tap"), PROVIDER("provider_tap"),
    SAVE("fb_mobile_add_to_wishlist"), REMOVE("watchlist_remove"),
    LIKE("title_like"), DISLIKE("title_dislike"), CLEAR("reaction_removed"),
    WATCHED("marked_watched"), UNWATCHED("unmarked_watched"),
    SHARE("share_tap"), ALERT("notification_open"), REWARD("ad_break_earned")
}

internal class Gate(private val configured: Boolean, private val send: (Action) -> Unit) {
    private var active = false
    private var opened = false

    @Synchronized fun consent(allowed: Boolean) {
        active = configured && allowed
        if (active && !opened) {
            send(Action.OPEN)
            opened = true
        }
    }

    @Synchronized fun record(action: Action) {
        if (active && action != Action.OPEN) send(action)
    }
}

internal object Campaign {
    val available = !BuildConfig.DEBUG && BuildConfig.META_APP_ID.isNotBlank() &&
        BuildConfig.META_CLIENT_TOKEN.isNotBlank()
    val choice = MutableStateFlow<Boolean?>(null)
    private lateinit var app: Application
    private val prefs get() = app.getSharedPreferences("campaign_privacy", Context.MODE_PRIVATE)
    @Volatile private var permitted = emptySet<Action>()
    private val gate = Gate(available) { action ->
        if (action in permitted) MetaSink.send(app, action)
    }

    fun configure(rules: RemoteRules?) {
        Usage.configure(rules?.analytics.orEmpty())
        if (!available) return
        permitted = rules?.meta.orEmpty()
        val active = choice.value == true && Action.OPEN in permitted
        gate.consent(active)
        if (!active) MetaSink.stop()
    }

    fun start(application: Application) {
        Usage.start(application)
        if (!available) return
        app = application
        if (prefs.contains("allowed")) choice.value = prefs.getBoolean("allowed", false)
        gate.consent(choice.value == true && Action.OPEN in permitted)
    }

    fun choose(allowed: Boolean) {
        if (!available) return
        prefs.edit().putBoolean("allowed", allowed).apply()
        choice.value = allowed
        gate.consent(allowed && Action.OPEN in permitted)
        if (!allowed) MetaSink.stop()
    }

    fun record(action: Action) {
        gate.record(action)
        Usage.record(action)
    }
}
