# Keep Null Launcher models & Hilt/Room generated classes safe under R8
-keep class com.nullos.launcher.core.domain.model.** { *; }
-keep class com.nullos.launcher.core.data.db.** { *; }
