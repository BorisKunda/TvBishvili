# Add project specific ProGuard rules here.

-keepclassmembers class com.bk.mmovies.tv.ui.navigation.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
