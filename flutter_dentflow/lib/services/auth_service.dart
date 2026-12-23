import 'package:firebase_auth/firebase_auth.dart';
import 'package:google_sign_in/google_sign_in.dart';

class AuthResult {
  final User? user;
  final bool cancelled;
  final String? error;

  const AuthResult({
    this.user,
    this.cancelled = false,
    this.error,
  });
}

class AuthService {
  final FirebaseAuth _auth;
  final GoogleSignIn _googleSignIn;

  AuthService({
    FirebaseAuth? auth,
    GoogleSignIn? googleSignIn,
  })  : _auth = auth ?? FirebaseAuth.instance,
        _googleSignIn = googleSignIn ?? GoogleSignIn(scopes: ['email', 'profile']);

  Stream<User?> get authStateChanges => _auth.authStateChanges();
  User? get currentUser => _auth.currentUser;

  Future<AuthResult> signInWithGoogle({required bool isAr}) async {
    try {
      final googleAccount = await _googleSignIn.signIn();
      if (googleAccount == null) {
        return const AuthResult(cancelled: true);
      }
      final googleAuth = await googleAccount.authentication;
      final credential = GoogleAuthProvider.credential(
        accessToken: googleAuth.accessToken,
        idToken: googleAuth.idToken,
      );
      final userCred = await _auth.signInWithCredential(credential);
      return AuthResult(user: userCred.user);
    } on FirebaseAuthException catch (e) {
      return AuthResult(
        error: e.message ??
            (isAr ? 'تعذّر تسجيل الدخول عبر Google' : 'Google sign-in failed'),
      );
    } catch (e) {
      return AuthResult(
        error: isAr
            ? 'تعذّر تسجيل الدخول عبر Google: $e'
            : 'Google sign-in failed: $e',
      );
    }
  }

  Future<void> signOut() async {
    try {
      await _googleSignIn.signOut();
    } catch (_) {
      // Proceed to Firebase sign-out even if GoogleSignIn cache clear fails
    }
    await _auth.signOut();
  }
}
