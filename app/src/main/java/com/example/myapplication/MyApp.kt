// MyApp.kt
package com.example.myapplication

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

const val TAG = "RoboPilot"

@HiltAndroidApp
class MyApp : Application()
