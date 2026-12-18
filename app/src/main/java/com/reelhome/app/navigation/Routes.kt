package com.reelhome.app.navigation

import com.reelhome.app.core.model.MediaType

object Routes {
    const val SPLASH = "splash"
    const val LAUNCHER_INTRO = "launcher_intro"
    const val ONBOARDING = "onboarding"
    const val QUIZ = "quiz/{mode}?edit={edit}"
    const val TASTE_PROFILE = "taste_profile?fromQuiz={fromQuiz}"
    const val MAIN = "main"
    const val DETAILS = "details/{type}/{id}"

    fun quiz(mode: String, edit: Boolean = false) = "quiz/$mode?edit=$edit"
    fun tasteProfile(fromQuiz: Boolean) = "taste_profile?fromQuiz=$fromQuiz"
    fun details(type: MediaType, id: Long) = "details/${type.path}/$id"
}
