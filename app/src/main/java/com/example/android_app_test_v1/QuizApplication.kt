package com.example.android_app_test_v1

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application-Klasse – Einstiegspunkt für Hilt (generiert die Komponenten zur Compile-Zeit).
 * Im Manifest als `android:name` eingetragen.
 */
@HiltAndroidApp
class QuizApplication : Application()
