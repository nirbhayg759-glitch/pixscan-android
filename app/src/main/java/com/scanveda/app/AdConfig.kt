package com.scanveda.app

/**
 * AdMob configuration (disabled by default until you add your real AdMob App ID & unit IDs).
 * See playstore-assets/STORE_LISTING.md for the 2-minute activation steps.
 */
object AdConfig {
    const val ENABLE_ADS: Boolean = false
    const val PRIVACY_POLICY_URL: String = "https://pixfix-tools.vercel.app/privacy#scanveda"
    const val SUPPORT_EMAIL: String = "nirbhayg759@gmail.com"

    // Google official test IDs — replace before enabling ads in production
    const val BANNER_UNIT_ID: String = "ca-app-pub-3940256099942544/6300978111"
    const val INTERSTITIAL_UNIT_ID: String = "ca-app-pub-3940256099942544/1033173712"
}
