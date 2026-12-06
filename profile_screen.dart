import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../../utils/profile_image_base64_util.dart';
import '../../widgets/profile_image_widget.dart';

class ProfileScreen extends StatefulWidget {
  const ProfileScreen({super.key});

  @override
  State<ProfileScreen> createState() => _ProfileScreenState();
}

class _ProfileScreenState extends State<ProfileScreen> {
  bool _isSavingPhoto = false;

  Future<void> _pickAndSaveProfilePhoto() async {
    if (_isSavingPhoto) {
      return;
    }

    final user = FirebaseAuth.instance.currentUser;
    if (user == null) {
      _showSnackBar('প্রথমে লগইন করুন।', isError: true);
      return;
    }

    try {
      final CompressedProfilePhotoResult? compressedResult =
          await ProfileImageBase64Util.pickAndCompressProfileImage();

      // User cancelled gallery selection -> return safely without error message
      if (compressedResult == null) {
        return;
      }

      if (!mounted) return;
      setState(() {
        _isSavingPhoto = true;
      });

      await ProfileImageBase64Util.saveProfileImageBase64ToFirestore(
        compressedResult.base64String,
      );

      if (!mounted) return;
      final kb = (compressedResult.byteSize / 1024).toStringAsFixed(1);
      if (compressedResult.withinTargetRange) {
        _showSnackBar('প্রোফাইল ছবি সফলভাবে সংরক্ষণ করা হয়েছে! ($kb KB) 📸');
      } else {
        _showSnackBar(
          'প্রোফাইল ছবি সংরক্ষণ করা হয়েছে ($kb KB)। জটিল ছবির কারণে সর্বোচ্চ নিরাপদ মানে কম্প্রেস করা হয়েছে।',
        );
      }
    } on PlatformException catch (e) {
      if (!mounted) return;
      if (e.code.toLowerCase().contains('permission') ||
          e.code.toLowerCase().contains('denied')) {
        _showSnackBar(
          'গ্যালারি ব্যবহারের অনুমতি প্রত্যাখ্যান করা হয়েছে। সেটিংস থেকে ফটো অ্যাক্সেসের অনুমতি দিন।',
          isError: true,
        );
      } else {
        _showSnackBar(
          'ছবি নির্বাচন করতে সমস্যা হয়েছে: ${e.message ?? "অজানা ত্রুটি"}',
          isError: true,
        );
      }
    } on FirebaseException catch (e) {
      if (!mounted) return;
      if (e.code == 'permission-denied') {
        _showSnackBar(
          'আপনার প্রোফাইল ছবি পরিবর্তনের অনুমতি নেই (Permission Denied)।',
          isError: true,
        );
      } else {
        _showSnackBar(
          'প্রোফাইল ছবি সংরক্ষণ ব্যর্থ হয়েছে। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।',
          isError: true,
        );
      }
    } catch (e) {
      if (!mounted) return;
      _showSnackBar(
        e.toString().replaceFirst('Exception: ', ''),
        isError: true,
      );
    } finally {
      if (mounted) {
        setState(() {
          _isSavingPhoto = false;
        });
      }
    }
  }

  void _showSnackBar(String message, {bool isError = false}) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(message),
        backgroundColor:
            isError ? const Color(0xFFB3261E) : const Color(0xFF1F6E5C),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final user = FirebaseAuth.instance.currentUser;

    return Scaffold(
      appBar: AppBar(
        title: const Text('👤 লেখক ও ইউজার প্রোফাইল'),
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16.0),
        child: Card(
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16.0),
          ),
          child: Padding(
            padding: const EdgeInsets.all(16.0),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                ProfileImageWidget(
                  size: 96.0,
                  isSaving: _isSavingPhoto,
                  onTapCamera: _pickAndSaveProfilePhoto,
                ),
                const SizedBox(height: 10),
                OutlinedButton.icon(
                  onPressed: _isSavingPhoto ? null : _pickAndSaveProfilePhoto,
                  icon: _isSavingPhoto
                      ? const SizedBox(
                          width: 16,
                          height: 16,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      : const Icon(Icons.image, size: 18),
                  label: Text(
                    _isSavingPhoto
                        ? 'ছবি সংরক্ষণ হচ্ছে...'
                        : '🖼️ ছবি পরিবর্তন করুন',
                  ),
                ),
                const SizedBox(height: 10),
                Text(
                  user?.displayName?.isNotEmpty == true
                      ? user!.displayName!
                      : 'সাহিত্যপ্রেমী',
                  style: const TextStyle(
                    fontSize: 18,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  user?.email ?? 'ইমেইল প্রদান করা হয়নি',
                  style: const TextStyle(fontSize: 13, color: Colors.grey),
                ),
                if (user != null)
                  StreamBuilder<DocumentSnapshot<Map<String, dynamic>>>(
                    stream: FirebaseFirestore.instance
                        .collection('users')
                        .doc(user.uid)
                        .snapshots(),
                    builder: (context, snapshot) {
                      final data = snapshot.data?.data() ?? <String, dynamic>{};
                      final rawRole = (data['role']?.toString() ?? '').trim().toLowerCase();
                      final email = (user.email ?? data['email']?.toString() ?? '').trim().toLowerCase();
                      final isSuperAdmin = data['isSuperAdmin'] == true ||
                          rawRole == 'super_admin' ||
                          email == 'baborhossain225@gmail.com';
                      final isAdmin = isSuperAdmin ||
                          data['isAdmin'] == true ||
                          rawRole == 'admin' ||
                          rawRole == 'cms_manager';
                      final isLifetime = isAdmin ||
                          data['isLifetime'] == true ||
                          data['hasPaidRegistration'] == true ||
                          (data['membershipType']?.toString().toLowerCase() == 'lifetime') ||
                          (data['membershipStatus']?.toString().toLowerCase() == 'lifetime');
                      final expiresAt = (data['membershipExpiresAt'] is num)
                          ? (data['membershipExpiresAt'] as num).toInt()
                          : 0;
                      final nowMs = DateTime.now().millisecondsSinceEpoch;
                      final isMemberActive = isAdmin || isLifetime || expiresAt > nowMs;

                      final roleBadgeText = isSuperAdmin
                          ? 'প্রধান এডমিন ও নির্মাতা 👑'
                          : (rawRole == 'cms_manager'
                              ? 'CMS ম্যানেজার 👑'
                              : (isAdmin
                                  ? 'এডমিন (CMS 管理员) 👑'
                                  : (rawRole == 'writer' ? 'অনুমোদিত লেখক ✒️' : 'সম্মানিত পাঠক 📖')));

                      final membershipBadgeText = isAdmin
                          ? 'আজীবন সদস্যপদ (অ্যাডমিন) ✨'
                          : (isLifetime
                              ? 'আজীবন ভেরিফাইড সদস্য ✨'
                              : (isMemberActive
                                  ? 'সক্রিয় সদস্য (${data['selectedPlanTitle'] ?? 'অনুমোদিত সদস্যপদ'}) ✨'
                                  : 'মেম্বারশিপ সক্রিয় নয় (সদস্যপদ নিন)'));

                      return Column(
                        children: [
                          const SizedBox(height: 10),
                          Container(
                            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                            decoration: BoxDecoration(
                              color: const Color(0xFF1E293B),
                              borderRadius: BorderRadius.circular(20),
                            ),
                            child: Text(
                              roleBadgeText,
                              style: const TextStyle(
                                fontSize: 12,
                                fontWeight: FontWeight.bold,
                                color: Colors.white,
                              ),
                            ),
                          ),
                          const SizedBox(height: 8),
                          Container(
                            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                            decoration: BoxDecoration(
                              color: isMemberActive
                                  ? const Color(0xFF065F46)
                                  : const Color(0xFF7F1D1D),
                              borderRadius: BorderRadius.circular(20),
                            ),
                            child: Text(
                              membershipBadgeText,
                              style: const TextStyle(
                                fontSize: 12,
                                fontWeight: FontWeight.bold,
                                color: Colors.white,
                              ),
                            ),
                          ),
                        ],
                      );
                    },
                  ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
