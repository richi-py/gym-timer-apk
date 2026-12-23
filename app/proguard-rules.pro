# Keep Android entry points
-keep public class com.gymtimer.app.MainActivity { *; }
-keep public class com.gymtimer.app.service.TimerForegroundService { *; }

# Keep enum values used for presets/phases
-keepclassmembers enum com.gymtimer.app.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
