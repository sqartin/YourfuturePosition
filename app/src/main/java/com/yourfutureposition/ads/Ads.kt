package com.yourfutureposition.ads

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Ekranların reklamla ilgili tek bağlantısı. Arayüz kodu AdMob'u doğrudan tanımaz;
 * testlerde ve önizlemelerde [NoAds] kullanılır.
 */
interface AdController {
    /** Bölüm ekranı açılınca: sonuçtan önce gösterilecek reklamı önceden yükler. */
    fun prepare()

    /**
     * Sonuç ekranına geçmeden önce çağrılır. Reklam gösterilecekse kapanınca, gösterilmeyecekse
     * hemen [proceed] çalışır. Reklam hiçbir zaman uygulamayı bekletmez.
     */
    fun beforeResult(proceed: () -> Unit)

    /** Kullanıcının reklam iznini değiştirebilmesi gerekiyorsa (ör. Avrupa) true. */
    val privacyOptionsRequired: Boolean

    /** Google'ın reklam gizlilik ayarları penceresini açar. */
    fun showPrivacyOptions()
}

object NoAds : AdController {
    override fun prepare() = Unit
    override fun beforeResult(proceed: () -> Unit) = proceed()
    override val privacyOptionsRequired = false
    override fun showPrivacyOptions() = Unit
}

val LocalAds = staticCompositionLocalOf<AdController> { NoAds }
