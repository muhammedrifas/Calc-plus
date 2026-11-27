import 'dart:io';
import 'package:flutter/services.dart';

class ShortcutService {
  static const _channel = MethodChannel('com.silverpixel.calcplus/shortcuts');

  /// Call once when your root dashboard mounts.
  static Future<void> init(void Function(String moduleId) onOpenModule) async {
    if (!Platform.isAndroid) return;

    // 1. Warm start listener
    _channel.setMethodCallHandler((call) async {
      if (call.method == 'openModule' && call.arguments is String) {
        onOpenModule(call.arguments as String);
      }
    });

    // 2. Cold start check
    final initialModuleId = await _channel.invokeMethod<String>('getInitialModule');
    if (initialModuleId != null && initialModuleId.isNotEmpty) {
      onOpenModule(initialModuleId);
    }
  }

  /// Triggers Android's native "Add to Home screen" confirmation dialog.
  static Future<bool> pinCalculator({
    required String moduleId,
    required String label,
  }) async {
    if (!Platform.isAndroid) return false;
    try {
      final result = await _channel.invokeMethod<bool>('pinShortcut', {
        'id': moduleId,
        'label': label,
      });
      return result ?? false;
    } on PlatformException {
      return false;
    }
  }
}