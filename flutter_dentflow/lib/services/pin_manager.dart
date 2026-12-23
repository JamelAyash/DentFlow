import 'dart:convert';
import 'dart:math';

import 'package:crypto/crypto.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../models/clinic_enums.dart';
import '../models/clinic_models.dart';

class StaffPinManager {
  final SharedPreferences _prefs;
  final String clinicId;

  StaffPinManager(this._prefs, this.clinicId);

  String _keyHash(UserRole role) => 'pin_hash_${clinicId}_${role.key}';
  String _keySalt(UserRole role) => 'pin_salt_${clinicId}_${role.key}';
  String _keyLockOnLaunch() => 'pin_lock_launch_$clinicId';

  PinConfigState getConfig() => PinConfigState(
        isDoctorPinSet: (_prefs.getString(_keyHash(UserRole.doctor)) ?? '').isNotEmpty,
        isReceptionPinSet:
            (_prefs.getString(_keyHash(UserRole.receptionist)) ?? '').isNotEmpty,
        lockOnLaunch: _prefs.getBool(_keyLockOnLaunch()) ?? true,
      );

  bool isPinSet(UserRole role) =>
      (_prefs.getString(_keyHash(role)) ?? '').isNotEmpty;

  Future<void> setPin(UserRole role, String pin) async {
    if (pin.length != 4 || !RegExp(r'^\d{4}$').hasMatch(pin)) {
      throw ArgumentError('يجب أن يتكون الرمز من 4 أرقام');
    }
    final rng = Random.secure();
    final saltBytes = List<int>.generate(16, (_) => rng.nextInt(256));
    final hash = _computeHash(pin, saltBytes);
    await _prefs.setString(_keySalt(role), base64Encode(saltBytes));
    await _prefs.setString(_keyHash(role), hash);
  }

  Future<void> clearPin(UserRole role) async {
    await _prefs.remove(_keySalt(role));
    await _prefs.remove(_keyHash(role));
  }

  Future<void> setLockOnLaunch(bool enabled) async {
    await _prefs.setBool(_keyLockOnLaunch(), enabled);
  }

  bool verifyPin(UserRole role, String candidatePin) {
    final storedHash = _prefs.getString(_keyHash(role));
    final saltB64 = _prefs.getString(_keySalt(role));
    if (storedHash == null || saltB64 == null) return false;
    try {
      final saltBytes = base64Decode(saltB64);
      final computed = _computeHash(candidatePin, saltBytes);
      return _constantTimeEquals(storedHash, computed);
    } catch (_) {
      return false;
    }
  }

  String _computeHash(String pin, List<int> salt) {
    final input = <int>[...salt, ...utf8.encode(pin)];
    final digest = sha256.convert(input);
    return base64Encode(digest.bytes);
  }

  bool _constantTimeEquals(String a, String b) {
    final aBytes = utf8.encode(a);
    final bBytes = utf8.encode(b);
    if (aBytes.length != bBytes.length) return false;
    var diff = 0;
    for (var i = 0; i < aBytes.length; i++) {
      diff |= aBytes[i] ^ bBytes[i];
    }
    return diff == 0;
  }
}
