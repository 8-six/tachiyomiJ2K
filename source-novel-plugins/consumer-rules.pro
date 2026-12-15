# quickjs-kt 1.1.3 keeps kotlin.UByteArray with allowoptimization, so R8 still renames the package-private
# storage field. The JNI bridge reads that field by name; without it, the first Uint8Array crossing from a host
# binding into JS aborts the process (measured on device, nightly R8).
-keep class kotlin.UByteArray { *; }
