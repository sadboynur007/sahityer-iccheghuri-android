import 'package:flutter/material.dart';
import 'package:lottie/lottie.dart';

enum AnnouncementFestivalType {
  eid(
    assetPath: 'assets/lottie/eid.json',
    fallbackIcon: Icons.nightlight_round,
    fallbackColor: Color(0xFFFACC15),
  ),
  sharadiya(
    assetPath: 'assets/lottie/sharadiya.json',
    fallbackIcon: Icons.wb_sunny_rounded,
    fallbackColor: Color(0xFFFB923C),
  ),
  general(
    assetPath: 'assets/lottie/bird.json',
    fallbackIcon: Icons.auto_awesome,
    fallbackColor: Color(0xFF38BDF8),
  ),
  rain(
    assetPath: 'assets/lottie/rain.json',
    fallbackIcon: Icons.water_drop_rounded,
    fallbackColor: Color(0xFF60A5FA),
  );

  final String assetPath;
  final IconData fallbackIcon;
  final Color fallbackColor;

  const AnnouncementFestivalType({
    required this.assetPath,
    required this.fallbackIcon,
    required this.fallbackColor,
  });
}

class SpecialAnnouncementItem {
  final String id;
  final String text;
  final AnnouncementFestivalType festivalType;
  final String? targetUrl;
  final Color? textColor;
  final double fontSize;

  const SpecialAnnouncementItem({
    required this.id,
    required this.text,
    this.festivalType = AnnouncementFestivalType.general,
    this.targetUrl,
    this.textColor,
    this.fontSize = 13.5,
  });

  /// Firestore ডকুমেন্ট থেকে ইনস্ট্যান্স তৈরির মেথড
  factory SpecialAnnouncementItem.fromMap(String id, Map<String, dynamic> map) {
    final eventTypeStr = (map['eventType'] ?? map['festivalType'] ?? 'general').toString().toLowerCase();
    final festivalType = switch (eventTypeStr) {
      'eid' => AnnouncementFestivalType.eid,
      'sharadiya' => AnnouncementFestivalType.sharadiya,
      'rain' => AnnouncementFestivalType.rain,
      _ => AnnouncementFestivalType.general,
    };

    Color? parsedTextColor;
    if (map['textColor'] != null && map['textColor'].toString().isNotEmpty) {
      try {
        var hex = map['textColor'].toString().trim().replaceAll('#', '');
        if (hex.startsWith('0x') || hex.startsWith('0X')) {
          hex = hex.substring(2);
        }
        if (hex.length == 6) {
          hex = 'FF$hex';
        }
        parsedTextColor = Color(int.parse(hex, radix: 16));
      } catch (_) {
        parsedTextColor = null;
      }
    }

    return SpecialAnnouncementItem(
      id: id,
      text: map['text']?.toString() ?? '',
      festivalType: festivalType,
      targetUrl: map['targetUrl']?.toString(),
      textColor: parsedTextColor,
      fontSize: (map['fontSize'] is num) ? (map['fontSize'] as num).toDouble() : 13.5,
    );
  }
}

class SpecialAnnouncementBar extends StatefulWidget {
  final List<SpecialAnnouncementItem> announcements;
  final double scrollSpeed;
  final VoidCallback? onBadgeTap;
  final void Function(SpecialAnnouncementItem item)? onAnnouncementTap;

  const SpecialAnnouncementBar({
    super.key,
    required this.announcements,
    this.scrollSpeed = 45.0,
    this.onBadgeTap,
    this.onAnnouncementTap,
  });

  @override
  State<SpecialAnnouncementBar> createState() => _SpecialAnnouncementBarState();
}

class _SpecialAnnouncementBarState extends State<SpecialAnnouncementBar> {
  late final ScrollController _scrollController;
  final GlobalKey _measureKey = GlobalKey();
  
  double _singleSetWidth = 0.0;
  bool _isDisposed = false;
  bool _isScrolling = false;

  @override
  void initState() {
    super.initState();
    _scrollController = ScrollController();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _measureAndStart();
    });
  }

  void _measureAndStart() {
    if (_isDisposed || !mounted || widget.announcements.isEmpty) return;

    final context = _measureKey.currentContext;
    if (context != null) {
      final box = context.findRenderObject() as RenderBox?;
      if (box != null && box.hasSize) {
        _singleSetWidth = box.size.width;
        if (_singleSetWidth > 0) {
          _startMarqueeLoop();
          return;
        }
      }
    }

    Future.delayed(const Duration(milliseconds: 100), () {
      if (mounted && !_isDisposed && _singleSetWidth == 0.0) {
        _measureAndStart();
      }
    });
  }

  void _startMarqueeLoop() {
    if (_isDisposed || !mounted || _isScrolling || _singleSetWidth <= 0) return;
    if (!_scrollController.hasClients) return;

    _isScrolling = true;
    final currentOffset = _scrollController.offset;
    final remainingDistance = _singleSetWidth - currentOffset;

    if (remainingDistance <= 0) {
      _scrollController.jumpTo(0.0);
      _isScrolling = false;
      _startMarqueeLoop();
      return;
    }

    final durationMs = ((remainingDistance / widget.scrollSpeed) * 1000).toInt();

    _scrollController
        .animateTo(
          _singleSetWidth,
          duration: Duration(milliseconds: durationMs),
          curve: Curves.linear,
        )
        .then((_) {
          _isScrolling = false;
          if (_isDisposed || !mounted) return;

          if (_scrollController.hasClients) {
            _scrollController.jumpTo(0.0);
            _startMarqueeLoop();
          }
        })
        .catchError((_) {
          _isScrolling = false;
        });
  }

  @override
  void didUpdateWidget(covariant SpecialAnnouncementBar oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.announcements != widget.announcements ||
        oldWidget.scrollSpeed != widget.scrollSpeed) {
      _isScrolling = false;
      _singleSetWidth = 0.0;
      if (_scrollController.hasClients) {
        _scrollController.jumpTo(0.0);
      }
      WidgetsBinding.instance.addPostFrameCallback((_) {
        _measureAndStart();
      });
    }
  }

  @override
  void dispose() {
    _isDisposed = true;
    _scrollController.dispose();
    super.dispose();
  }

  Widget _buildLottieGraphic(AnnouncementFestivalType festivalType) {
    return SizedBox(
      width: 24,
      height: 24,
      child: Lottie.asset(
        festivalType.assetPath,
        width: 24,
        height: 24,
        fit: BoxFit.contain,
        repeat: true,
        animate: true,
        errorBuilder: (context, error, stackTrace) {
          return Icon(
            festivalType.fallbackIcon,
            size: 18,
            color: festivalType.fallbackColor,
          );
        },
      ),
    );
  }

  Widget _buildSingleAnnouncementItem(SpecialAnnouncementItem item) {
    return InkWell(
      onTap: () {
        if (widget.onAnnouncementTap != null) {
          widget.onAnnouncementTap!(item);
        }
      },
      splashColor: Colors.white10,
      highlightColor: Colors.transparent,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 8.0, vertical: 2.0),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.center,
          children: [
            _buildLottieGraphic(item.festivalType),
            const SizedBox(width: 8),
            Text(
              item.text,
              maxLines: 1,
              softWrap: false,
              style: TextStyle(
                color: item.textColor ?? const Color(0xFFF8FAFC),
                fontSize: item.fontSize,
                fontWeight: FontWeight.w500,
                letterSpacing: 0.15,
              ),
            ),
            if (item.targetUrl != null && item.targetUrl!.trim().isNotEmpty) ...[
              const SizedBox(width: 5),
              const Icon(
                Icons.open_in_new_rounded,
                size: 13,
                color: Colors.white70,
              ),
            ],
          ],
        ),
      ),
    );
  }

  Widget _buildAnnouncementSet({Key? key}) {
    final widgets = <Widget>[];

    for (int i = 0; i < widget.announcements.length; i++) {
      widgets.add(_buildSingleAnnouncementItem(widget.announcements[i]));
      if (i < widget.announcements.length - 1) {
        widgets.add(
          const Padding(
            padding: EdgeInsets.symmetric(horizontal: 10.0),
            child: Text('★', style: TextStyle(color: Color(0xFFF59E0B), fontSize: 11)),
          ),
        );
      }
    }

    widgets.add(const SizedBox(width: 48.0));

    return Container(
      key: key,
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: widgets,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (widget.announcements.isEmpty) {
      return const SizedBox.shrink();
    }

    return Container(
      height: 48.0,
      margin: const EdgeInsets.symmetric(horizontal: 16.0, vertical: 6.0),
      decoration: BoxDecoration(
        color: const Color(0xFF0F172A),
        borderRadius: BorderRadius.circular(10.0),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.28),
            offset: const Offset(0, 3),
            blurRadius: 6,
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(10.0),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            GestureDetector(
              onTap: widget.onBadgeTap,
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: 12.0),
                decoration: const BoxDecoration(
                  color: Color(0xFFD32F2F),
                ),
                alignment: Alignment.Center,
                child: const Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text('📢', style: TextStyle(fontSize: 14)),
                    SizedBox(width: 5),
                    Text(
                      'বিশেষ ঘোষণা',
                      style: TextStyle(
                        color: Colors.white,
                        fontSize: 12.5,
                        fontWeight: FontWeight.bold,
                        letterSpacing: 0.2,
                      ),
                    ),
                  ],
                ),
              ),
            ),
            Expanded(
              child: SingleChildScrollView(
                controller: _scrollController,
                scrollDirection: Axis.horizontal,
                physics: const NeverScrollableScrollPhysics(),
                child: Row(
                  children: [
                    _buildAnnouncementSet(key: _measureKey),
                    _buildAnnouncementSet(),
                    _buildAnnouncementSet(),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
