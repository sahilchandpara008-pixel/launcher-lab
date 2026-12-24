# ReelHome 2.5.3 · Launcher campaign

## Play listing draft

Create a URL-targeted custom listing for com.reelhome.app with the parameter reelhome_launcher. Publish it before using the custom listing link. Keep the main listing for organic traffic. Both listings must describe the optional launcher. The following text is in English (UK).

**App name**
ReelHome: Movie Launcher

**Short description**
An optional Android home screen with movie picks, apps and your watchlist.

**Full description**

Discover movies and series, or put a shortcut to movie night on your Android home screen.

Preview the Home screen and app drawer before making a choice. Choose ReelHome as your default Home app in Android to use its launcher. Press Home for your apps and movie shortcut, then swipe up for the app drawer. You can switch back in Android’s default app settings.

When Google Play passes our launcher campaign tag, you’ll see the preview first. Choose Continue to movies to keep your existing Home app. Other installations start with movie preferences. You can set up the launcher later in Profile.

Pick favourite titles to personalise your recommendations or skip setup and start browsing. Search movies, series and people, open title details and save picks to your watchlist. ReelHome helps you discover what to watch. It does not stream full movies or TV episodes.

ReelHome is free with advertising in movie discovery. No account or subscription is required. The Home screen and app drawer are ad-free.

**Main listing disclosure**

ReelHome includes an optional Android launcher. Some campaign links open its preview first. Choosing ReelHome as your default Home app is only required for launcher features. You can continue to movies with your current Home app and change your choice later.

**Screenshots**

Lead with the launcher, then discovery, details, Explore and watchlist. Use the existing approved artwork only after checking the screenshots match your release and you have rights to use them.

## Meta campaign handoff

Sample ad copy — “See your apps and open movie picks from Home. Preview ReelHome’s optional launcher, or keep your current home screen and browse movies for free.”

Play link with the install referrer, usable with the main listing:

https://play.google.com/store/apps/details?id=com.reelhome.app&referrer=utm_source%3Dmeta%26utm_campaign%3Dreelhome_launcher

After publishing the URL-targeted listing:

https://play.google.com/store/apps/details?id=com.reelhome.app&listing=reelhome_launcher&referrer=utm_source%3Dmeta%26utm_campaign%3Dreelhome_launcher

The listing parameter only selects store content. Test the actual ad destination on a fresh Play install. If the referrer is missing, delayed or changed, expect the regular onboarding flow. No user or click ID is needed. The app does not treat an arbitrary ad click as proof of attribution.

## Verify the conversion

1. Use a test phone with a fresh installation of code 21 from Play and a different default launcher. Confirm the preview appears via the tagged campaign. On an untagged install the movie quiz should appear first.
2. For this test, voluntarily enable Meta ad measurement before opening the Home picker. The Profile privacy control also offers this choice. Do not confuse the separate Google ads consent message with Meta measurement.
3. In Meta Events Manager select the Reel Home Android app (2341938849713677) and Test Events. Do not use the website Pixel. Cancel the chooser and verify that no launcher_activated conversion appears.
4. Retry and choose ReelHome in Android. Check that pressing Home opens ReelHome. Look for one launcher_activated event. Reopening Home and the app must not repeat it. A fresh install with measurement off should send no activation.
5. Only select launcher_activated as the optimisation event if available in the ad account after verification. Do not use home_intro_complete (includes skip) or fb_mobile_activate_app (an app open). The conversion is eligible for both organic and campaign users who opt in. Meta handles attribution.
6. The Meta Home intro completed switch controls both launcher events on 2.5.3. The Meta app activation switch must also be on. No new first-party event or website Pixel is used. The app counts the first observed qualifying transition per installation. Reinstalls or clearing storage reset this local marker. A terminated process, missing policy, network failure or delayed opt-in may prevent delivery. There is no historical backfill.

