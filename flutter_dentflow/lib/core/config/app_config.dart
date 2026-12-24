/// DentFlow app-level constants kept separate from `firebase_options.dart`
/// so running `flutterfire configure` never overwrites them.
class AppConfig {
  AppConfig._();

  static const String firestoreDatabaseId = String.fromEnvironment(
    'FIRESTORE_DATABASE_ID',
    defaultValue: 'ai-studio-android-4a98a5ca-75fb-47d6-96f9-d18223b62d62',
  );
}
