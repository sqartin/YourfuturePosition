# kotlinx.serialization kendi R8 kurallarını getirir; veri modellerimizi yine de açıkça koruyoruz
# (assets içindeki JSON bu sınıflara çözülür).
-keep,includedescriptorclasses class com.yourfutureposition.data.**$$serializer { *; }
-keepclassmembers class com.yourfutureposition.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.yourfutureposition.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Hata raporlarında satır numaraları okunabilsin (Play Console mapping dosyasıyla çözülür).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
