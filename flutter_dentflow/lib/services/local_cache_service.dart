import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

import '../core/i18n/app_strings.dart';
import '../models/clinic_models.dart';

/// Persists preferences, offline entity caches, and pending Firestore write queue.
class LocalCacheService {
  final SharedPreferences _prefs;

  LocalCacheService(this._prefs);

  static const String _langKey = 'app_language_code';
  static const String _lastOnlineKey = 'sync_last_online_ms';
  static const String _lastSyncKey = 'sync_last_sync_ms';
  static const String _offlineStartKey = 'sync_offline_started_ms';

  // Preferences
  AppLanguage getLanguage() => AppLanguage.fromCode(_prefs.getString(_langKey));
  Future<void> setLanguage(AppLanguage lang) => _prefs.setString(_langKey, lang.code);

  int getLastOnlineMillis() => _prefs.getInt(_lastOnlineKey) ?? 0;
  Future<void> setLastOnlineMillis(int ms) => _prefs.setInt(_lastOnlineKey, ms);

  int getLastSyncMillis() => _prefs.getInt(_lastSyncKey) ?? 0;
  Future<void> setLastSyncMillis(int ms) => _prefs.setInt(_lastSyncKey, ms);

  int getOfflineStartedMillis() => _prefs.getInt(_offlineStartKey) ?? 0;
  Future<void> setOfflineStartedMillis(int ms) => _prefs.setInt(_offlineStartKey, ms);

  // Generic Collection Cache
  String _cacheKey(String clinicId, String collection) =>
      'cache_${clinicId}_$collection';

  List<Map<String, dynamic>> loadCollection(String clinicId, String collection) {
    final raw = _prefs.getString(_cacheKey(clinicId, collection));
    if (raw == null || raw.isEmpty) return [];
    try {
      final decoded = jsonDecode(raw);
      if (decoded is List) {
        return decoded
            .whereType<Map>()
            .map((e) => Map<String, dynamic>.from(e))
            .toList();
      }
    } catch (_) {
      // Corrupt cache ignored gracefully
    }
    return [];
  }

  Future<void> saveCollection(
    String clinicId,
    String collection,
    List<Map<String, dynamic>> items,
  ) async {
    await _prefs.setString(_cacheKey(clinicId, collection), jsonEncode(items));
  }

  // Pending Offline Sync Queue
  String _queueKey(String clinicId) => 'pending_sync_queue_$clinicId';

  List<PendingSyncOperation> loadQueue(String clinicId) {
    final raw = _prefs.getString(_queueKey(clinicId));
    if (raw == null || raw.isEmpty) return [];
    try {
      final decoded = jsonDecode(raw);
      if (decoded is List) {
        return decoded
            .whereType<Map>()
            .map((e) => PendingSyncOperation.fromMap(Map<String, dynamic>.from(e)))
            .toList();
      }
    } catch (_) {
      // Ignore corrupt entries
    }
    return [];
  }

  Future<void> saveQueue(String clinicId, List<PendingSyncOperation> ops) async {
    await _prefs.setString(
      _queueKey(clinicId),
      jsonEncode(ops.map((e) => e.toMap()).toList()),
    );
  }

  bool hasPendingForDoc(String clinicId, String collection, String docId) {
    return loadQueue(clinicId)
        .any((op) => op.collection == collection && op.docId == docId);
  }
}
