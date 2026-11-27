# Phase 5 Release (R8): Keep-Regeln für Reflection/Serialization/Room.
# Room und Hilt liefern eigene Consumer-Regeln; hier unsere eigenen Klassen:

# Room-Entities und Query-POJOs (data package)
-keep class com.example.android_app_test_v1.data.*Entity { *; }
-keep class com.example.android_app_test_v1.data.*Count { *; }
-keep class com.example.android_app_test_v1.data.SetStats { *; }

# Navigation-3-Keys (@Serializable – kotlinx.serialization braucht die Klassen zur Laufzeit)
-keep class com.example.android_app_test_v1.ui.navigation.** { *; }
-keepclassmembers class com.example.android_app_test_v1.ui.navigation.** { *; }

# kotlinx.serialization: Serializer der @Serializable-Klassen
-keep class **$$serializer { *; }
-keepclassmembers class **$$serializer { *; }
