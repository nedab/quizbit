# Phase 5 Release (R8): Keep-Regeln für Reflection/Serialization/Room.
# Room und Hilt liefern eigene Consumer-Regeln; hier unsere eigenen Klassen:

# Room-Entities und Query-POJOs (data package)
-keep class com.nedab.quizbit.data.*Entity { *; }
-keep class com.nedab.quizbit.data.*Count { *; }
-keep class com.nedab.quizbit.data.SetStats { *; }

# Navigation-3-Keys (@Serializable – kotlinx.serialization braucht die Klassen zur Laufzeit)
-keep class com.nedab.quizbit.ui.navigation.** { *; }
-keepclassmembers class com.nedab.quizbit.ui.navigation.** { *; }

# kotlinx.serialization: Serializer der @Serializable-Klassen
-keep class **$$serializer { *; }
-keepclassmembers class **$$serializer { *; }
