package com.silverpixel.calcplus

import android.content.Intent
import android.os.Bundle
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    companion object {
        private const val CHANNEL = "com.silverpixel.calcplus/shortcuts"
        private const val EXTRA_MODULE_ID = "calcplus_module_id"
    }

    private var methodChannel: MethodChannel? = null
    private var pendingModuleId: String? = null

    // Cold start: capture shortcut intent before Flutter engine boots
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingModuleId = intent?.getStringExtra(EXTRA_MODULE_ID)
    }

    // Warm start: app is already open/backgrounded when user taps a shortcut
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val moduleId = intent.getStringExtra(EXTRA_MODULE_ID)
        if (moduleId != null) {
            if (methodChannel != null) {
                methodChannel?.invokeMethod("openModule", moduleId)
            } else {
                pendingModuleId = moduleId
            }
        }
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        methodChannel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL)
        methodChannel?.setMethodCallHandler { call, result ->
            when (call.method) {
                "pinShortcut" -> {
                    val moduleId = call.argument<String>("id")
                    val label = call.argument<String>("label")
                    if (moduleId.isNullOrBlank() || label.isNullOrBlank()) {
                        result.error("INVALID_ARGS", "Module ID and label are required", null)
                        return@setMethodCallHandler
                    }
                    result.success(pinCalculatorShortcut(moduleId, label))
                }

                "getInitialModule" -> {
                    result.success(pendingModuleId)
                    pendingModuleId = null
                }

                else -> result.notImplemented()
            }
        }
    }

    private fun pinCalculatorShortcut(moduleId: String, label: String): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(this)) {
            return false
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_MODULE_ID, moduleId)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val shortcut = ShortcutInfoCompat.Builder(this, "calcplus_$moduleId")
            .setShortLabel(label)
            // Matches `android: "launcher_icon"` from flutter_launcher_icons.
            // Use R.mipmap.ic_launcher if you kept the default icon name.
            .setIcon(IconCompat.createWithResource(this, R.mipmap.launcher_icon))
            .setIntent(launchIntent)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(this, shortcut, null)
    }
}