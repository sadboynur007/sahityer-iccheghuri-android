import 'package:flutter/material.dart';
import 'package:cloud_firestore/cloud_firestore.dart';
import 'special_announcement_bar.dart';

/// Announcement Text Color model with 9 modern bright colors
class AnnouncementTextColor {
  final int id;
  final String name;
  final Color color;
  final String hex;

  const AnnouncementTextColor({
    required this.id,
    required this.name,
    required this.color,
    required this.hex,
  });
}

/// The official 9-color palette for "সাহিত্যের ইচ্ছেঘুড়ি"
const List<AnnouncementTextColor> kAnnouncementTextColors = [
  AnnouncementTextColor(
    id: 1,
    name: 'ক্লাসিক সাদা',
    color: Color(0xFFFFFFFF),
    hex: '#FFFFFF',
  ),
  AnnouncementTextColor(
    id: 2,
    name: 'উজ্জ্বল হলুদ',
    color: Color(0xFFFFEB3B),
    hex: '#FFEB3B',
  ),
  AnnouncementTextColor(
    id: 3,
    name: 'ভাইব্রেন্ট স্কাই ব্লু',
    color: Color(0xFF29B6F6),
    hex: '#29B6F6',
  ),
  AnnouncementTextColor(
    id: 4,
    name: 'সফট কোরাল পিঙ্ক',
    color: Color(0xFFFF8A80),
    hex: '#FF8A80',
  ),
  AnnouncementTextColor(
    id: 5,
    name: 'নিয়ন লাইম গ্রিন',
    color: Color(0xFF00E676),
    hex: '#00E676',
  ),
  AnnouncementTextColor(
    id: 6,
    name: 'গোল্ডেন অরেঞ্জ',
    color: Color(0xFFFF9800),
    hex: '#FF9800',
  ),
  AnnouncementTextColor(
    id: 7,
    name: 'অ্যাকোয়া মিন্ট',
    color: Color(0xFF1DE9B6),
    hex: '#1DE9B6',
  ),
  AnnouncementTextColor(
    id: 8,
    name: 'সফট ল্যাভেন্ডার',
    color: Color(0xFFE1BEE7),
    hex: '#E1BEE7',
  ),
  AnnouncementTextColor(
    id: 9,
    name: 'প্রিমিয়াম আইভরি ক্রিম',
    color: Color(0xFFFFF9C4),
    hex: '#FFF9C4',
  ),
];

/// Helper to test if a color is selected, with backward compatibility for legacy 4 colors
bool isAnnouncementColorSelected(AnnouncementTextColor item, Color currentColor) {
  if (item.color.value == currentColor.value) return true;
  // Backward compatibility with legacy color integer values:
  return switch (item.id) {
    1 => currentColor.value == const Color(0xFFF8FAFC).value || currentColor.value == 0xFFFFFFFF,
    2 => currentColor.value == const Color(0xFFFDE047).value || currentColor.value == 0xFFFFEB3B,
    3 => currentColor.value == const Color(0xFF38BDF8).value || currentColor.value == 0xFF29B6F6,
    4 => currentColor.value == const Color(0xFFFDA4AF).value || currentColor.value == 0xFFFF8A80,
    _ => false,
  };
}

/// Announcement Editor Dialog for Flutter
class AnnouncementEditorDialog extends StatefulWidget {
  final Map<String, dynamic>? existingAnnouncement;
  final String? announcementId;

  const AnnouncementEditorDialog({
    super.key,
    this.existingAnnouncement,
    this.announcementId,
  });

  @override
  State<AnnouncementEditorDialog> createState() => _AnnouncementEditorDialogState();
}

class _AnnouncementEditorDialogState extends State<AnnouncementEditorDialog> {
  late TextEditingController _textController;
  late TextEditingController _urlController;
  late TextEditingController _orderController;

  bool _isActive = true;
  String _eventType = 'general';
  int _scrollSpeed = 20;
  Color _backgroundColor = const Color(0xFF1E293B);

  // Selected Text Color State
  Color selectedTextColor = const Color(0xFFFFFFFF);
  bool _isSaving = false;

  @override
  void initState() {
    super.initState();
    final data = widget.existingAnnouncement;
    _textController = TextEditingController(text: data?['text']?.toString() ?? '');
    _urlController = TextEditingController(text: data?['targetUrl']?.toString() ?? '');
    _orderController = TextEditingController(text: (data?['order'] ?? 1).toString());
    _isActive = data?['isActive'] as bool? ?? true;
    _eventType = (data?['eventType'] ?? 'general').toString();
    _scrollSpeed = (data?['scrollSpeed'] as num?)?.toInt() ?? 20;

    // Restore saved text color with backward compatibility
    selectedTextColor = _restoreTextColor(data?['textColor']);
  }

  Color _restoreTextColor(dynamic rawColor) {
    if (rawColor == null) return const Color(0xFFFFFFFF);
    if (rawColor is int) return Color(rawColor);
    final str = rawColor.toString().trim();
    if (str.isEmpty) return const Color(0xFFFFFFFF);

    try {
      var hex = str.replaceAll('#', '');
      if (hex.startsWith('0x') || hex.startsWith('0X')) {
        hex = hex.substring(2);
      }
      if (hex.length == 6) {
        hex = 'FF$hex';
      }
      return Color(int.parse(hex, radix: 16));
    } catch (_) {
      return const Color(0xFFFFFFFF);
    }
  }

  void onTextColorSelected(Color color) {
    setState(() {
      selectedTextColor = color;
    });
  }

  @override
  void dispose() {
    _textController.dispose();
    _urlController.dispose();
    _orderController.dispose();
    super.dispose();
  }

  Future<void> _saveAnnouncement() async {
    final text = _textController.text.trim();
    if (text.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('অনুগ্রহ করে ঘোষণার বিবরণ লিখুন')),
      );
      return;
    }

    setState(() {
      _isSaving = true;
    });

    try {
      final docId = widget.announcementId ??
          FirebaseFirestore.instance.collection('announcements').doc().id;

      // Hex string serialization matching Android & Firestore standards
      final hexColor = '#${selectedTextColor.value.toRadixString(16).padLeft(8, '0').substring(2).toUpperCase()}';

      final data = <String, dynamic>{
        'text': text,
        'isActive': _isActive,
        'order': int.tryParse(_orderController.text.trim()) ?? 1,
        'backgroundColor': '#${_backgroundColor.value.toRadixString(16).padLeft(8, '0').substring(2).toUpperCase()}',
        'textColor': hexColor,
        'fontSize': 14,
        'scrollSpeed': _scrollSpeed,
        'targetUrl': _urlController.text.trim(),
        'eventType': _eventType,
        'updatedAt': FieldValue.serverTimestamp(),
      };

      if (widget.existingAnnouncement == null) {
        data['createdAt'] = FieldValue.serverTimestamp();
        data['createdBy'] = 'Admin';
      }

      await FirebaseFirestore.instance
          .collection('announcements')
          .doc(docId)
          .set(data, SetOptions(merge: true));

      if (mounted) {
        Navigator.of(context).pop(true);
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('ঘোষণা সফলভাবে সংরক্ষণ করা হয়েছে')),
        );
      }
    } catch (e) {
      if (mounted) {
        setState(() {
          _isSaving = false;
        });
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('সংরক্ষণ ব্যর্থ হয়েছে: $e')),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final festivalType = switch (_eventType) {
      'eid' => AnnouncementFestivalType.eid,
      'sharadiya' => AnnouncementFestivalType.sharadiya,
      'rain' => AnnouncementFestivalType.rain,
      _ => AnnouncementFestivalType.general,
    };

    // Live preview item with selectedTextColor
    final previewItem = SpecialAnnouncementItem(
      id: 'preview',
      text: _textController.text.trim().isEmpty
          ? 'এখানে আপনার স্ক্রলিং ঘোষণা প্রদর্শিত হবে...'
          : _textController.text.trim(),
      festivalType: festivalType,
      textColor: selectedTextColor,
      targetUrl: _urlController.text.trim(),
      fontSize: 14.0,
    );

    final selectedItem = kAnnouncementTextColors.firstWhere(
      (item) => isAnnouncementColorSelected(item, selectedTextColor),
      orElse: () => kAnnouncementTextColors.first,
    );

    return Dialog(
      shape: RoundedCornerShape(16.0),
      insetPadding: const EdgeInsets.symmetric(horizontal: 16.0, vertical: 24.0),
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 500),
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(20.0),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              // Title
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    widget.existingAnnouncement != null
                        ? 'ঘোষণা সম্পাদনা করুন'
                        : 'নতুন স্ক্রলিং ঘোষণা তৈরি করুন',
                    style: const TextStyle(
                      fontSize: 18,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  IconButton(
                    icon: const Icon(Icons.close),
                    onPressed: () => Navigator.of(context).pop(),
                  ),
                ],
              ),
              const SizedBox(height: 12),

              // Live Preview Section
              const Text(
                'লাইভ প্রিভিউ (Home Screen Look):',
                style: TextStyle(fontSize: 13, fontWeight: FontWeight.bold, color: Colors.blueAccent),
              ),
              const SizedBox(height: 6),
              Container(
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(10.0),
                  color: _backgroundColor,
                ),
                child: SpecialAnnouncementBar(
                  announcements: [previewItem],
                ),
              ),
              const SizedBox(height: 16),

              // Text input
              TextField(
                controller: _textController,
                onChanged: (_) => setState(() {}),
                maxLines: 3,
                decoration: const InputDecoration(
                  labelText: 'ঘোষণার বিবরণ (বাংলায় লিখুন) *',
                  hintText: 'যেমন: বিশেষ ছড়া ও কবিতা প্রতিযোগিতা ২০২৬ শুরু হয়েছে...',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 16),

              // Text Color Picker Section (9 Colors)
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Text(
                    'লেখার রঙ (Text Color):',
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
                  ),
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                    decoration: BoxDecoration(
                      color: Colors.blue.withOpacity(0.15),
                      borderRadius: BorderRadius.circular(6),
                    ),
                    child: Text(
                      'নির্বাচিত: ${selectedItem.name}',
                      style: const TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Colors.blue),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 8),

              // Responsive Horizontal Scroll to prevent RenderFlex overflow
              SingleChildScrollView(
                scrollDirection: Axis.horizontal,
                physics: const BouncingScrollPhysics(),
                child: Row(
                  children: kAnnouncementTextColors.map((item) {
                    final isSelected = isAnnouncementColorSelected(item, selectedTextColor);
                    final isLight = (0.299 * item.color.red +
                            0.587 * item.color.green +
                            0.114 * item.color.blue) >
                        128;
                    final checkColor = isLight ? const Color(0xFF0F172A) : Colors.white;

                    return Padding(
                      padding: const EdgeInsets.only(right: 8.0),
                      child: Tooltip(
                        message: item.name,
                        child: Semantics(
                          label: '${item.name} লেখার রঙ${isSelected ? ', নির্বাচিত' : ''}',
                          button: true,
                          child: GestureDetector(
                            onTap: () => onTextColorSelected(item.color),
                            child: AnimatedContainer(
                              duration: const Duration(milliseconds: 200),
                              width: 44.0,
                              height: 44.0,
                              decoration: BoxDecoration(
                                color: item.color,
                                borderRadius: BorderRadius.circular(10.0),
                                border: Border.all(
                                  color: isSelected ? const Color(0xFF1E88E5) : Colors.grey.withOpacity(0.4),
                                  width: isSelected ? 3.0 : 1.0,
                                ),
                                boxShadow: isSelected
                                    ? [
                                        BoxShadow(
                                          color: Colors.blue.withOpacity(0.35),
                                          blurRadius: 6,
                                          offset: const Offset(0, 2),
                                        ),
                                      ]
                                    : null,
                              ),
                              child: isSelected
                                  ? Center(
                                      child: Icon(
                                        Icons.check,
                                        size: 22,
                                        color: checkColor,
                                      ),
                                    )
                                  : null,
                            ),
                          ),
                        ),
                      ),
                    );
                  }).toList(),
                ),
              ),

              const SizedBox(height: 20),

              // Action buttons
              Row(
                mainAxisAlignment: MainAxisAlignment.end,
                children: [
                  OutlinedButton(
                    onPressed: _isSaving ? null : () => Navigator.of(context).pop(),
                    child: const Text('বাতিল'),
                  ),
                  const SizedBox(width: 12),
                  ElevatedButton(
                    onPressed: _isSaving ? null : _saveAnnouncement,
                    child: _isSaving
                        ? const SizedBox(
                            width: 18,
                            height: 18,
                            child: CircularProgressIndicator(strokeWidth: 2),
                          )
                        : const Text('সংরক্ষণ করুন'),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}

// Helper RoundedCornerShape adapter for Flutter
ShapeBorder RoundedCornerShape(double radius) => RoundedRectangleBorder(
      borderRadius: BorderRadius.circular(radius),
    );
