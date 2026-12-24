# Reflection R8 cannot see. Without these a release build compiles and then every call fails.
# 1. Protobuf lite looks message fields up by name ("Field ... not found").
# 2. connect-kotlin asks for a response's default instance by method name
#    ("Failed to get default instance").
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <fields>;
    public static ** getDefaultInstance();
}
