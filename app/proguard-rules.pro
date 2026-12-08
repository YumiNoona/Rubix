-keep class org.opencv.** { *; }
-keep class cs.min2phase.** { *; }
# The instrumentation runner resolves this shared dependency by its original name.
-keep class androidx.tracing.Trace { *; }
