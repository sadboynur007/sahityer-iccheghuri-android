import 'dart:typed_data';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:flutter/material.dart';
import '../utils/profile_image_base64_util.dart';

class ProfileImageWidget extends StatelessWidget {
  final double size;
  final bool isSaving;
  final VoidCallback? onTapCamera;

  const ProfileImageWidget({
    super.key,
    this.size = 96.0,
    this.isSaving = false,
    this.onTapCamera,
  });

  @override
  Widget build(BuildContext context) {
    return StreamBuilder<User?>(
      stream: FirebaseAuth.instance.authStateChanges(),
      builder: (context, authSnapshot) {
        final currentUser = authSnapshot.data;

        // When user logs out, never show previous user's photo
        if (currentUser == null || currentUser.uid.isEmpty) {
          return _buildAvatarContainer(
            context: context,
            child: _buildDefaultAvatar(),
          );
        }

        return StreamBuilder<DocumentSnapshot<Map<String, dynamic>>>(
          key: ValueKey<String>('profile_image_${currentUser.uid}'),
          stream: FirebaseFirestore.instance
              .collection('users')
              .doc(currentUser.uid)
              .snapshots(),
          builder: (context, snapshot) {
            if (snapshot.connectionState == ConnectionState.waiting &&
                !snapshot.hasData) {
              return _buildAvatarContainer(
                context: context,
                child: const Center(
                  child: CircularProgressIndicator(
                    strokeWidth: 2.5,
                    color: Colors.white,
                  ),
                ),
              );
            }

            if (snapshot.hasError || !snapshot.hasData || !snapshot.data!.exists) {
              return _buildAvatarContainer(
                context: context,
                child: _buildDefaultAvatar(),
              );
            }

            final data = snapshot.data!.data();
            final String? base64String = data?['profileImageBase64'] as String?;
            final String? legacyPhotoUrl = (data?['photoUrl'] ??
                    data?['profileImageUrl'] ??
                    data?['profilePhotoUrl'])
                as String?;

            if (base64String != null && base64String.trim().isNotEmpty) {
              final Uint8List? imageBytes =
                  ProfileImageBase64Util.tryDecodeBase64Image(base64String);
              if (imageBytes != null && imageBytes.isNotEmpty) {
                return _buildAvatarContainer(
                  context: context,
                  child: ClipOval(
                    child: Image.memory(
                      imageBytes,
                      width: size,
                      height: size,
                      fit: BoxFit.cover,
                      gaplessPlayback: true,
                      errorBuilder: (context, error, stackTrace) {
                        return _buildDefaultAvatar();
                      },
                    ),
                  ),
                );
              }
            }

            if (legacyPhotoUrl != null &&
                (legacyPhotoUrl.startsWith('http://') ||
                    legacyPhotoUrl.startsWith('https://'))) {
              return _buildAvatarContainer(
                context: context,
                child: ClipOval(
                  child: Image.network(
                    legacyPhotoUrl,
                    width: size,
                    height: size,
                    fit: BoxFit.cover,
                    errorBuilder: (context, error, stackTrace) {
                      return _buildDefaultAvatar();
                    },
                  ),
                ),
              );
            }

            return _buildAvatarContainer(
              context: context,
              child: _buildDefaultAvatar(),
            );
          },
        );
      },
    );
  }

  Widget _buildAvatarContainer({
    required BuildContext context,
    required Widget child,
  }) {
    return SizedBox(
      width: size,
      height: size,
      child: Stack(
        alignment: Alignment.center,
        children: [
          Container(
            width: size,
            height: size,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: const Color(0xFFC62828),
              border: Border.all(
                color: const Color(0xFFE53935),
                width: 3.0,
              ),
            ),
            child: ClipOval(child: child),
          ),
          if (isSaving)
            ClipOval(
              child: Container(
                width: size,
                height: size,
                color: Colors.black54,
                alignment: Alignment.center,
                child: const SizedBox(
                  width: 30,
                  height: 30,
                  child: CircularProgressIndicator(
                    strokeWidth: 2.5,
                    color: Colors.white,
                  ),
                ),
              ),
            ),
          if (onTapCamera != null)
            Positioned(
              bottom: 0,
              right: 0,
              child: Material(
                color: const Color(0xFFE53935),
                shape: const CircleBorder(),
                elevation: 3,
                child: InkWell(
                  customBorder: const CircleBorder(),
                  onTap: isSaving ? null : onTapCamera,
                  child: const Padding(
                    padding: EdgeInsets.all(6.0),
                    child: Icon(
                      Icons.camera_alt,
                      size: 16,
                      color: Colors.white,
                    ),
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }

  Widget _buildDefaultAvatar() {
    return Container(
      width: size,
      height: size,
      color: const Color(0xFFC62828),
      alignment: Alignment.center,
      child: Icon(
        Icons.person,
        color: Colors.white,
        size: size * 0.56,
      ),
    );
  }
}
