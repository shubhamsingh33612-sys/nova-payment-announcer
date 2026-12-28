package com.nova.paymentannouncer.data

/**
 * Allowlist of well-known Indian UPI apps whose incoming payment notifications
 * follow recognizable text patterns.
 */
object SupportedUpiApps {

    val all: List<SupportedUpiApp> = listOf(
        SupportedUpiApp("com.phonepe.app", "PhonePe", "PE"),
        SupportedUpiApp("com.phonepe.app.business", "PhonePe", "PB"),
        SupportedUpiApp("com.google.android.apps.nbu.paisa.user", "Google Pay", "GP"),
        SupportedUpiApp("net.one97.paytm", "Paytm", "PM"),
        SupportedUpiApp("com.paytm.business", "Paytm", "PB"),
        SupportedUpiApp("in.org.npci.upiapp", "BHIM", "BH"),
        SupportedUpiApp("in.amazon.mShop.android.shopping", "Amazon Pay", "AP"),
        SupportedUpiApp("com.bharatpe.app", "BharatPe", "BP"),
        SupportedUpiApp("com.dreamplug.androidapp", "CRED", "CR"),
        SupportedUpiApp("com.naviapp", "Navi", "NV"),
        SupportedUpiApp("money.super.payments", "super.money", "SM"),
        SupportedUpiApp("com.whatsapp", "WhatsApp", "WA"),
        SupportedUpiApp("com.mobikwik_new", "MobiKwik", "MK")
    )

    private val byPackage: Map<String, SupportedUpiApp> = all.associateBy { it.packageName }

    val defaultEnabledPackages: Set<String> = all.map { it.packageName }.toSet()

    fun findByPackage(packageName: String): SupportedUpiApp? = byPackage[packageName]
}
