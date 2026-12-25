# SahlNotes ProGuard / R8 rules
-keepattributes SourceFile,LineNumberTable
-keep class com.sahl.notes.data.** { *; }
-keep class com.sahl.notes.sync.** { *; }
-keep class com.sahl.notes.widget.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**
