# Gson reads the bundled season data into the data model classes via reflection.
# Keep the model package intact (fields, nested types, generic TypeToken signatures).
-keep class com.fctools.matchdaysiu.data.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-dontwarn sun.misc.**
