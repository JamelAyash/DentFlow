import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:intl/date_symbol_data_local.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'core/config/app_config.dart';
import 'core/i18n/app_strings.dart';
import 'core/theme/dentflow_theme.dart';
import 'firebase_options.dart';
import 'screens/auth_screen.dart';
import 'screens/clinic_shell.dart';
import 'screens/splash_screen.dart';
import 'services/auth_service.dart';
import 'services/clinic_repository.dart';
import 'services/local_cache_service.dart';
import 'state/clinic_controller.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await initializeDateFormatting();

  await Firebase.initializeApp(
    options: DefaultFirebaseOptions.currentPlatform,
  );

  final prefs = await SharedPreferences.getInstance();
  final cache = LocalCacheService(prefs);
  final db = FirebaseFirestore.instanceFor(
    app: Firebase.app(),
    databaseId: AppConfig.firestoreDatabaseId,
  );
  final auth = FirebaseAuth.instance;
  final authService = AuthService(auth: auth);
  final repository = ClinicRepository(db: db, auth: auth, cache: cache);

  runApp(
    DentFlowApp(
      prefs: prefs,
      cache: cache,
      authService: authService,
      repository: repository,
    ),
  );
}

class DentFlowApp extends StatefulWidget {
  final SharedPreferences prefs;
  final LocalCacheService cache;
  final AuthService authService;
  final ClinicRepository repository;

  const DentFlowApp({
    super.key,
    required this.prefs,
    required this.cache,
    required this.authService,
    required this.repository,
  });

  @override
  State<DentFlowApp> createState() => _DentFlowAppState();
}

class _DentFlowAppState extends State<DentFlowApp> {
  late AppLanguage _language;
  bool _showSplash = true;
  bool _isSigningIn = false;
  String? _authError;
  User? _currentUser;
  ClinicController? _controller;

  @override
  void initState() {
    super.initState();
    _language = widget.cache.getLanguage();
    _currentUser = widget.authService.currentUser;
    if (_currentUser != null) {
      _controller = _buildController(_currentUser!);
    }
  }

  ClinicController _buildController(User user) {
    final ctrl = ClinicController(
      repository: widget.repository,
      cache: widget.cache,
      prefs: widget.prefs,
      currentUserId: user.uid,
      displayName: user.displayName ?? '',
      email: user.email ?? '',
    );
    ctrl.addListener(_syncLanguageFromController);
    return ctrl;
  }

  void _syncLanguageFromController() {
    final nextLang = _controller?.language;
    if (nextLang != null && nextLang != _language && mounted) {
      setState(() => _language = nextLang);
    }
  }

  void _setLanguage(AppLanguage lang) {
    widget.cache.setLanguage(lang);
    setState(() => _language = lang);
  }

  Future<void> _handleSignIn() async {
    setState(() {
      _isSigningIn = true;
      _authError = null;
    });
    final res = await widget.authService.signInWithGoogle(
      isAr: _language == AppLanguage.ar,
    );
    if (!mounted) return;
    if (res.user != null) {
      _controller?.removeListener(_syncLanguageFromController);
      _controller?.dispose();
      final ctrl = _buildController(res.user!);
      setState(() {
        _currentUser = res.user;
        _controller = ctrl;
        _isSigningIn = false;
        _authError = null;
      });
    } else {
      setState(() {
        _isSigningIn = false;
        _authError = res.cancelled ? null : res.error;
      });
    }
  }

  Future<void> _handleSignOut() async {
    await widget.authService.signOut();
    _controller?.removeListener(_syncLanguageFromController);
    _controller?.dispose();
    if (!mounted) return;
    setState(() {
      _currentUser = null;
      _controller = null;
    });
  }

  @override
  void dispose() {
    _controller?.removeListener(_syncLanguageFromController);
    _controller?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'DentFlow',
      debugShowCheckedModeBanner: false,
      theme: DentFlowTheme.light(_language),
      locale: Locale(_language.code),
      supportedLocales: const [Locale('ar'), Locale('en')],
      localizationsDelegates: const [
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      home: Directionality(
        textDirection: _language.isRtl ? TextDirection.rtl : TextDirection.ltr,
        child: _showSplash
            ? SplashScreen(
                isAr: _language == AppLanguage.ar,
                onFinished: () => setState(() => _showSplash = false),
              )
            : (_controller != null && _currentUser != null)
                ? ClinicShell(
                    controller: _controller!,
                    onSignOut: _handleSignOut,
                  )
                : AuthScreen(
                    language: _language,
                    onLanguageChange: _setLanguage,
                    isBusy: _isSigningIn,
                    errorMessage: _authError,
                    onSignIn: _handleSignIn,
                  ),
      ),
    );
  }
}
