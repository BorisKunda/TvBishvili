# Navigation destinations are resolved through kotlinx.serialization.
-keepclassmembers class com.bk.mmovies.ui.navigation.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep line numbers so Crashlytics stack traces stay readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
