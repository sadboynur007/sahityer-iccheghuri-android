import 'dart:convert';
import 'dart:math' as math;
import 'dart:typed_data';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:image/image.dart' as img;
import 'package:image_picker/image_picker.dart';

class CompressedProfilePhotoResult {
  final String base64String;
  final Uint8List jpegBytes;
  final int byteSize;
  final int width;
  final int height;
  final int qualityUsed;
  final int iterationsUsed;
  final bool withinTargetRange;

  const CompressedProfilePhotoResult({
    required this.base64String,
    required this.jpegBytes,
    required this.byteSize,
    required this.width,
    required this.height,
    required this.qualityUsed,
    required this.iterationsUsed,
    required this.withinTargetRange,
  });
}

String encodeImageToBase64(Uint8List imageBytes) {
  return base64Encode(imageBytes);
}

Uint8List decodeBase64Image(String base64String) {
  final cleaned = ProfileImageBase64Util.stripDataUriPrefix(base64String);
  return base64Decode(cleaned);
}

class ProfileImageBase64Util {
  static const int targetMinBytes = 30 * 1024; // 30 KB
  static const int targetMaxBytes = 40 * 1024; // 40 KB
  static const int maxAllowedBinaryBytes = 180 * 1024; // 180 KB safe limit
  static const int maxAllowedBase64Length = 300000;
  static const int defaultMaxIterations = 10;
  static const int initialMaxDimension = 480;
  static const int minDimension = 160;

  static String stripDataUriPrefix(String input) {
    final trimmed = input.trim();
    final commaIdx = trimmed.indexOf(',');
    if (trimmed.toLowerCase().startsWith('data:image') && commaIdx != -1) {
      return trimmed.substring(commaIdx + 1).trim();
    }
    return trimmed;
  }

  static Uint8List? tryDecodeBase64Image(String? base64String) {
    if (base64String == null || base64String.trim().isEmpty) {
      return null;
    }
    try {
      final cleaned = stripDataUriPrefix(base64String);
      if (cleaned.isEmpty || cleaned.length > maxAllowedBase64Length + 50000) {
        return null;
      }
      final bytes = decodeBase64Image(cleaned);
      return bytes.isEmpty ? null : bytes;
    } catch (_) {
      return null;
    }
  }

  /// Picks an image from the gallery using ImagePicker, resizes preserving aspect ratio,
  /// compresses iteratively to JPEG (targeting 30–40 KB), and encodes to Base64 without prefix.
  /// Returns null if the user cancels image selection.
  static Future<CompressedProfilePhotoResult?> pickAndCompressProfileImage({
    ImagePicker? picker,
    int targetMax = targetMaxBytes,
    int maxIterations = defaultMaxIterations,
  }) async {
    final imagePicker = picker ?? ImagePicker();
    final XFile? pickedFile = await imagePicker.pickImage(
      source: ImageSource.gallery,
    );

    // User cancelled gallery selection -> safely return null without throwing error
    if (pickedFile == null) {
      return null;
    }

    final Uint8List rawBytes = await pickedFile.readAsBytes();
    if (rawBytes.isEmpty) {
      throw Exception('নির্বাচিত ছবির ফাইলটি খালি বা অবৈধ।');
    }

    return compressImageBytesToBase64(
      rawBytes,
      targetMax: targetMax,
      maxIterations: maxIterations,
    );
  }

  static CompressedProfilePhotoResult compressImageBytesToBase64(
    Uint8List rawBytes, {
    int targetMax = targetMaxBytes,
    int maxIterations = defaultMaxIterations,
  }) {
    final img.Image? decoded = img.decodeImage(rawBytes);
    if (decoded == null) {
      throw Exception('ছবির ফরম্যাট সমর্থিত নয়। অনুগ্রহ করে একটি বৈধ ছবি নির্বাচন করুন।');
    }

    img.Image currentImage = _resizePreservingAspect(decoded, initialMaxDimension);
    int quality = 85;
    const int minQuality = 24;
    final int safeMaxIterations = maxIterations.clamp(1, 15);

    Uint8List bestBytes = Uint8List.fromList(
      img.encodeJpg(currentImage, quality: quality),
    );
    int previousSize = bestBytes.length;
    int finalQuality = quality;
    int iteration = 0;

    while (bestBytes.length > targetMax && iteration < safeMaxIterations) {
      iteration++;

      if (quality > 45) {
        quality = math.max(minQuality, quality - 12);
      } else {
        final int currentMaxDim = math.max(currentImage.width, currentImage.height);
        if (currentMaxDim > minDimension) {
          final int nextDim = math.max(minDimension, (currentMaxDim * 0.82).round());
          currentImage = _resizePreservingAspect(currentImage, nextDim);
        }
        quality = math.max(minQuality, quality - 8);
      }

      final Uint8List candidateBytes = Uint8List.fromList(
        img.encodeJpg(currentImage, quality: quality),
      );

      if (candidateBytes.isNotEmpty && candidateBytes.length < bestBytes.length) {
        bestBytes = candidateBytes;
        finalQuality = quality;
      }

      final int maxDimNow = math.max(currentImage.width, currentImage.height);
      if (candidateBytes.length >= previousSize &&
          quality <= minQuality &&
          maxDimNow <= minDimension) {
        break;
      }
      previousSize = candidateBytes.length;
    }

    if (bestBytes.isEmpty) {
      throw Exception('ছবি কম্প্রেস করা সম্ভব হয়নি।');
    }

    if (bestBytes.length > maxAllowedBinaryBytes) {
      throw Exception(
        'ছবিটির আকার অনেক বেশি (${(bestBytes.length / 1024).round()} KB)। অনুগ্রহ করে তুলনামূলক ছোট ছবি নির্বাচন করুন।',
      );
    }

    final String base64String = encodeImageToBase64(bestBytes);
    if (base64String.isEmpty || base64String.length > maxAllowedBase64Length) {
      throw Exception('ছবির Base64 ডেটা অনুমোদিত সীমার চেয়ে বড়।');
    }

    return CompressedProfilePhotoResult(
      base64String: base64String,
      jpegBytes: bestBytes,
      byteSize: bestBytes.length,
      width: currentImage.width,
      height: currentImage.height,
      qualityUsed: finalQuality,
      iterationsUsed: iteration,
      withinTargetRange: bestBytes.length <= targetMax,
    );
  }

  static Future<void> saveProfileImageBase64ToFirestore(String base64String) async {
    final user = FirebaseAuth.instance.currentUser;
    if (user == null || user.uid.trim().isEmpty) {
      throw Exception('প্রথমে লগইন করুন।');
    }

    final cleanBase64 = stripDataUriPrefix(base64String);
    final decoded = tryDecodeBase64Image(cleanBase64);
    if (decoded == null ||
        decoded.isEmpty ||
        decoded.length > maxAllowedBinaryBytes ||
        cleanBase64.length > maxAllowedBase64Length) {
      throw Exception('প্রোফাইল ছবির Base64 ডেটা বৈধ নয় অথবা অনুমোদিত আকারের চেয়ে বড়।');
    }

    await FirebaseFirestore.instance
        .collection('users')
        .doc(user.uid)
        .set(
      {
        'profileImageBase64': cleanBase64,
      },
      SetOptions(merge: true),
    );
  }

  static img.Image _resizePreservingAspect(img.Image source, int maxDimension) {
    if (source.width <= maxDimension && source.height <= maxDimension) {
      return source;
    }
    if (source.width >= source.height) {
      return img.copyResize(source, width: maxDimension);
    } else {
      return img.copyResize(source, height: maxDimension);
    }
  }
}
