# R8 keeps its default obfuscation: -dontobfuscate is forbidden (docs/architecture/build-and-toolchain.md).
# mapping.txt is kept for every release so that crash traces can be read with R8 retrace.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# The only Room rule (ARCH-DATA-9). Pure JVM Room loads the generated *_Impl class by reflection.
-keep class * extends androidx.room3.RoomDatabase { <init>(); }
