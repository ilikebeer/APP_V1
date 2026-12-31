package com.example.app_v1

import android.content.Intent
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "hausapp/widget").setMethodCallHandler { call, result ->
            if (call.method == "zugang") {
                startActivity(Intent(this, ZugangActivity::class.java))
                result.success(null)
            } else {
                result.notImplemented()
            }
        }
    }
}
