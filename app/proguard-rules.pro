# ============================================
#  混淆规则
# ============================================

# 保留通用签名与注解属性
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes RuntimeInvisibleAnnotations
-keepattributes RuntimeInvisibleParameterAnnotations
-keepattributes InnerClasses
-keepattributes SourceFile,LineNumberTable

# ============================================
#  Retrofit
# ============================================
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# ============================================
#  OkHttp
# ============================================
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**

# ============================================
#  kotlinx.serialization
#  序列化类的字段名由生成的 serializer 直接引用，无需额外 keep 规则
# ============================================
-dontnote kotlinx.serialization.AnnotationsKt

# ============================================
#  Room
# ============================================
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# ============================================
#  Hilt / Dagger
# ============================================
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ComponentSupplier { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-keep class dagger.hilt.android.internal.lifecycle.** { *; }
-keepclassmembers class dagger.hilt.android.internal.lifecycle.** { *; }

# ============================================
#  AppWidget
# ============================================
-keep class * extends android.appwidget.AppWidgetProvider { *; }
-keepclassmembers class * extends android.appwidget.AppWidgetProvider {
    public void onReceive(android.content.Context, android.content.Intent);
    public void onUpdate(android.content.Context, android.appwidget.AppWidgetManager, int[]);
    public void onDeleted(android.content.Context, int[]);
    public void onEnabled(android.content.Context);
    public void onDisabled(android.content.Context);
}
-keep class android.widget.RemoteViews { *; }
-dontwarn android.widget.RemoteViews
-keep class android.content.Intent { *; }
-keep class android.os.Bundle { *; }
-keep class android.app.PendingIntent { *; }
