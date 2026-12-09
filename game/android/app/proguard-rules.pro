# JavaScript köprüsü: oyun sayfası bu metotları adlarıyla çağırır, adlar değişmemeli.
-keepclassmembers class com.rapstargaming.game.MainActivity$Bridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

# Hata raporlarında satır numaraları okunabilsin (Play Console mapping dosyasıyla çözülür).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
