# Extensions resolve these libraries by name through the app class loader. Keep the classes and
# members that the extension ABI exposes; R8 may still optimize them.
-keep class androidx.preference.** { public protected *; }
-keep class kotlin.** { public protected *; }
-keep,allowoptimization class kotlinx.coroutines.** { public protected *; }
-keep class kotlinx.serialization.** { public protected *; }
-keepclassmembers class kotlinx.serialization.** {
    <methods>;
}
-keep class okhttp3.** { public protected *; }
-keep,allowoptimization class okio.** { public protected *; }
-keep class org.jsoup.** { public protected *; }
# Its native code also reads members by name.
-keep class ca.mpreg.imagedecoder.** { *; }
-keep,allowoptimization class rx.** { public protected *; }
-keep,allowoptimization class com.squareup.zstd.** { public protected *; }
-keep,allowoptimization class uy.kohesive.injekt.** { public protected *; }

# J2K ships unrenamed, so extensions may also reach a private member of these libraries by its name.
-keepnames class androidx.preference.** { *; }
-keepnames class kotlinx.coroutines.** { *; }
-keepnames class kotlinx.serialization.** { *; }
-keepnames class okhttp3.** { *; }
-keepnames class okio.** { *; }
-keepnames class org.jsoup.** { *; }
-keepnames class rx.** { *; }
-keepnames class uy.kohesive.injekt.** { *; }

# kotlinx.serialization looks up serializers by reflection on generated companions.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# Injekt reads the generic type of an anonymous TypeReference subclass at runtime. Without the Signature attribute
# App.onCreate fails with "TypeReference constructed without actual type information" (measured on a device, nightly build).
-keep class * extends uy.kohesive.injekt.api.TypeReference
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class eu.kanade.**$$serializer { *; }
-keepclassmembers class eu.kanade.** {
    *** Companion;
}
-keepclasseswithmembers class eu.kanade.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# RxJava 1.x unsafe queues are accessed through fields.
-dontwarn sun.misc.**
-keepclassmembers class rx.internal.util.unsafe.*ArrayQueue*Field* {
    long producerIndex;
    long consumerIndex;
}
-keepclassmembers class rx.internal.util.unsafe.BaseLinkedQueueProducerNodeRef {
    rx.internal.util.atomic.LinkedQueueNode producerNode;
}
-keepclassmembers class rx.internal.util.unsafe.BaseLinkedQueueConsumerNodeRef {
    rx.internal.util.atomic.LinkedQueueNode consumerNode;
}
