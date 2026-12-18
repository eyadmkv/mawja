# R8 rules for the release build. Everything here exists because a class is reached in a way the
# shrinker cannot see, or because a name is part of a contract outside the code.
#
# Room, Media3, Retrofit and kotlinx.serialization ship their own consumer rules inside their
# libraries; these are the ones that are ours.

# The playback service is named in the manifest and started by the system, so its name and its
# members have to survive: R8 would otherwise rename a class the manifest still points at.
-keep class com.eyadmkv.mawja.core.playback.PlaybackService { *; }
-keep class com.eyadmkv.mawja.core.playback.StationMediaItem { *; }

# kotlinx.serialization reflects over the serializers it generates; the generated companion is the
# contract the Json decoder looks for by name.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class com.eyadmkv.mawja.core.network.** {
    *** Companion;
    *** serializer(...);
}
-keepclasseswithmembers class com.eyadmkv.mawja.core.network.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room generates the database and DAO implementations at build time; their names are looked up by
# the generated code, not by ours.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Keep the line numbers so a stack trace from a shrunk build still points somewhere useful, and the
# source file name so the mapping is easier to read.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# HLS. DefaultMediaSourceFactory finds the HLS source by name, so the class has to survive shrinking
# even though nothing in the app's own code names it.
-keep class androidx.media3.exoplayer.hls.HlsMediaSource { *; }
-keep class androidx.media3.exoplayer.hls.HlsMediaSource$Factory { *; }
