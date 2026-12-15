package com.example.data

import androidx.annotation.StringRes
import com.example.R

enum class AppLanguage {
    BANGLA,
    ENGLISH
}

enum class WhatsAppPreference {
    AUTO,
    PERSONAL,
    BUSINESS
}

enum class WorkCategory(
    val key: String,
    @StringRes val labelBnRes: Int,
    @StringRes val labelEnRes: Int
) {
    DELIVERY("delivery", R.string.cat_delivery_bn, R.string.cat_delivery_en),
    ONLINE("online", R.string.cat_online_bn, R.string.cat_online_en),
    SITE("site", R.string.cat_site_bn, R.string.cat_site_en),
    OFFICE("office", R.string.cat_office_bn, R.string.cat_office_en),
    SHOP("shop", R.string.cat_shop_bn, R.string.cat_shop_en),
    OTHER("other", R.string.cat_other_bn, R.string.cat_other_en);

    @StringRes
    fun labelRes(language: AppLanguage): Int =
        if (language == AppLanguage.BANGLA) labelBnRes else labelEnRes

    companion object {
        fun fromKey(key: String): WorkCategory =
            entries.firstOrNull { it.key == key } ?: OTHER
    }
}

const val DEFAULT_BOSS_NAME = "Trust Agency"
const val DEFAULT_BOSS_PHONE = "+8801732460481"
const val DEFAULT_MANAGER_PIN = "1812"

data class AppSettings(
    val bossName: String = DEFAULT_BOSS_NAME,
    val bossPhone: String = DEFAULT_BOSS_PHONE,
    val managerPin: String = DEFAULT_MANAGER_PIN,
    val workerName: String = "",
    val workerId: String = "",
    val language: AppLanguage = AppLanguage.BANGLA,
    val whatsAppPreference: WhatsAppPreference = WhatsAppPreference.AUTO
) {
    val isBossConfigured: Boolean
        get() = bossPhone.filter { it.isDigit() }.length >= 10

    val hasManagerPin: Boolean
        get() = managerPin.length == 4
}
