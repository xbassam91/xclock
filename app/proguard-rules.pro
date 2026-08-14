# The seasonal-hour model is reflection-free, so the defaults are enough.
# Keep enum names: settings are persisted by name, and a renamed constant would silently
# reset a user's choices on the next launch.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
