import 'dart:async';
import 'package:flutter/material.dart';
import 'package:lottie/lottie.dart';

/// উৎসব ও দিবসের ধরন (Festival / Event Type Enum)
enum AnnouncementFestivalType {
  eid,             // ঈদের চাঁদ / লণ্ঠন / উৎসব
  puja,            // দুর্গোৎসব / প্রদীপ / ঢাক
  ekusheyFebruary, // ২১শে ফেব্রুয়ারি / শহীদ মিনার / বর্ণমালা
  noboborsho,      // পহেলা বৈশাখ / একতারা / ঘুড়ি
  general,         // সাধারণ দিন / উড়ন্ত পাখি / প্রজাপতি
}

/// ঘোষণার ডেটা মডেল (Announcement Item Model)
class SpecialAnnouncementItem {
  final String id;
  final String text;
  final AnnouncementFestivalType festivalType;
  final String? customLottieUrl;   // Firebase বা সার্ভার থেকে রিমোট Lottie URL
  final String? customLottieAsset; // লোকাল অ্যাসেট পাথ (ঐচ্ছিক)
  final String? targetUrl;         // ঐচ্ছিক ক্লিকযোগ্য লিংক
  final Color? textColor;

  const SpecialAnnouncementItem({
    required this.id,
    required this.text,
    this.festivalType = AnnouncementFestivalType.general,
    this.customLottieUrl,
    this.customLottieAsset,
    this.targetUrl,
    this.textColor,
  });
}

/// উৎসবভিত্তিক ডায়নামিক স্ক্রলিং অ্যানাউন্সমেন্ট বার উইজেট
class SpecialAnnouncementBar extends StatefulWidget {
  final List<SpecialAnnouncementItem> announcements;
  final VoidCallback? onBadgeTap;
  final void Function(SpecialAnnouncementItem item)? onAnnouncementTap;
  final double scrollSpeedPixelsPerSecond; // ডিফল্ট: ৫০ px/sec

  const SpecialAnnouncementBar({
    super.key,
    required this.announcements,
    this.onBadgeTap,
    this.onAnnouncementTap,
    this.scrollSpeedPixelsPerSecond = 50.0,
  });

  @override
  State<SpecialAnnouncementBar> createState() => _SpecialAnnouncementBarState();
}

class _SpecialAnnouncementBarState extends State<SpecialAnnouncementBar> {
  late final ScrollController _scrollController;
  Timer? _scrollTimer;
  bool _isDisposed = false;

  @override
  void initState() {
    super.initState();
    _scrollController = ScrollController();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _startInfiniteMarquee();
    });
  }

  void _startInfiniteMarquee() {
    if (!mounted || widget.announcements.isEmpty) return;

    // প্রতি ৩০ মিলিসেকেন্ডে স্মুথ স্ক্রল স্টেপ
    const stepDuration = Duration(milliseconds: 30);

    _scrollTimer?.cancel();
    _scrollTimer = Timer.periodic(stepDuration, (timer) {
      if (_isDisposed || !_scrollController.hasClients) return;

      final maxScroll = _scrollController.position.maxScrollExtent;
      final currentScroll = _scrollController.offset;

      // গতি হিসাব: (pixels per sec / 33.3 steps)
      final step = widget.scrollSpeedPixelsPerSecond * (stepDuration.inMilliseconds / 1000.0);

      if (currentScroll + step >= maxScroll) {
        // লুপের শেষ মাথায় পৌঁছালে স্মুথলি শুরুতে ফিরে যাওয়া
        _scrollController.jumpTo(0.0);
      } else {
        _scrollController.jumpTo(currentScroll + step);
      }
    });
  }

  @override
  void didUpdateWidget(covariant SpecialAnnouncementBar oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.announcements != widget.announcements) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        _startInfiniteMarquee();
      });
    }
  }

  @override
  void dispose() {
    _isDisposed = true;
    _scrollTimer?.cancel();
    _scrollController.dispose();
    super.dispose();
  }

  /// উৎসব অনুযায়ী ডিফল্ট Lottie রিমোট URL বা লোকাল অ্যাসেট রেজলভ করা
  Widget _buildFestivalLottie(SpecialAnnouncementItem item) {
    // ১. কাস্টম রিমোট URL থাকলে অগ্রাধিকার
    if (item.customLottieUrl != null && item.customLottieUrl!.trim().isNotEmpty) {
      return Lottie.network(
        item.customLottieUrl!.trim(),
        width: 30,
        height: 30,
        fit: BoxFit.contain,
        errorBuilder: (context, error, stackTrace) => _buildFallbackIcon(item.festivalType),
      );
    }

    // ২. কাস্টম লোকাল অ্যাসেট থাকলে
    if (item.customLottieAsset != null && item.customLottieAsset!.trim().isNotEmpty) {
      return Lottie.asset(
        item.customLottieAsset!.trim(),
        width: 30,
        height: 30,
        fit: BoxFit.contain,
        errorBuilder: (context, error, stackTrace) => _buildFallbackIcon(item.festivalType),
      );
    }

    // ৩. উৎসব অনুযায়ী জনপ্রিয় ভেরিফায়েড রিমোট Lottie URL
    final defaultUrl = _getDefaultLottieUrl(item.festivalType);
    return Lottie.network(
      defaultUrl,
      width: 30,
      height: 30,
      fit: BoxFit.contain,
      errorBuilder: (context, error, stackTrace) => _buildFallbackIcon(item.festivalType),
    );
  }

  String _getDefaultLottieUrl(AnnouncementFestivalType type) {
    switch (type) {
      case AnnouncementFestivalType.eid:
        // ঈদের চাঁদ / উৎসব অ্যানিমেশন
        return 'https://assets5.lottiefiles.com/packages/lf20_tiv1xpxe.json';
      case AnnouncementFestivalType.puja:
        // দুর্গোৎসব / প্রদীপ অ্যানিমেশন
        return 'https://assets9.lottiefiles.com/packages/lf20_l5qnpybc.json';
      case AnnouncementFestivalType.ekusheyFebruary:
        // বর্ণমালা / বই / ভাষা দিবস অ্যানিমেশন
        return 'https://assets2.lottiefiles.com/packages/lf20_1a8dx7zj.json';
      case AnnouncementFestivalType.noboborsho:
        // বৈশাখ / ঘুড়ি / উৎসব অ্যানিমেশন
        return 'https://assets1.lottiefiles.com/packages/lf20_touohxv0.json';
      case AnnouncementFestivalType.general:
        // উড়ন্ত প্রজাপতি / পাখি অ্যানিমেশন
        return 'https://assets10.lottiefiles.com/packages/lf20_k9q3z3y4.json';
    }
  }

  Widget _buildFallbackIcon(AnnouncementFestivalType type) {
    IconData iconData;
    Color iconColor;
    switch (type) {
      case AnnouncementFestivalType.eid:
        iconData = Icons.nightlight_round;
        iconColor = Colors.amber;
        break;
      case AnnouncementFestivalType.puja:
        iconData = Icons.wb_sunny;
        iconColor = Colors.orangeAccent;
        break;
      case AnnouncementFestivalType.ekusheyFebruary:
        iconData = Icons.menu_book;
        iconColor = Colors.redAccent;
        break;
      case AnnouncementFestivalType.noboborsho:
        iconData = Icons.celebration;
        iconColor = Colors.yellow;
        break;
      case AnnouncementFestivalType.general:
        iconData = Icons.auto_awesome;
        iconColor = Colors.lightBlueAccent;
        break;
    }
    return Icon(iconData, size: 20, color: iconColor);
  }

  @override
  Widget build(BuildContext context) {
    // কোনো ঘোষণা না থাকলে কিছুই রেন্ডার হবে না
    if (widget.announcements.isEmpty) {
      return const SizedBox.shrink();
    }

    return Container(
      height: 48.0,
      margin: const EdgeInsets.symmetric(horizontal: 16.0, vertical: 6.0),
      decoration: BoxDecoration(
        color: const Color(0xFF0F172A), // গাঢ় ডার্ক ব্যাকগ্রাউন্ড
        borderRadius: BorderRadius.circular(10.0), // বর্ডার রেডিয়াস ১০px
        boxShadow: [
          BoxShadow(
            color: Colors.black.withOpacity(0.25),
            offset: const Offset(0, 2),
            blurRadius: 4,
          ),
        ],
      ),
      child: Row(
        children: [
          // ১. ফিক্সড ব্যাজ: '📢 বিশেষ ঘোষণা' (এটি স্ক্রোল হবে না)
          GestureDetector(
            onTap: widget.onBadgeTap,
            child: Container(
              height: 48.0,
              padding: const EdgeInsets.symmetric(horizontal: 10.0),
              decoration: const BoxDecoration(
                color: Color(0xFFD32F2F), // স্থির লাল রঙ
                borderRadius: BorderRadius.only(
                  topLeft: Radius.circular(10.0),
                  bottomLeft: Radius.circular(10.0),
                ),
              ),
              alignment: Alignment.Center,
              child: const Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(
                    '📢',
                    style: TextStyle(fontSize: 14),
                  ),
                  SizedBox(width: 4),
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

          const SizedBox(width: 8),

          // ২. অটো-স্ক্রলিং মারকুই এরিয়া (ট্যাক্টাইল টাচ ডিজঅ্যাবলড)
          Expanded(
            child: ClipRRect(
              borderRadius: const BorderRadius.only(
                topRight: Radius.circular(10.0),
                bottomRight: Radius.circular(10.0),
              ),
              child: SingleChildScrollView(
                controller: _scrollController,
                scrollDirection: Axis.horizontal,
                physics: const NeverScrollableScrollPhysics(), // ইউজার টাচে স্ক্রল আটকে যাবে না
                child: Row(
                  children: [
                    // লুপকে ধারাবাহিক রাখতে ঘোষণাগুলোর পুনরাবৃত্তি
                    ..._buildAnnouncementItems(widget.announcements),
                    const SizedBox(width: 48), // স্পেস বাফার
                    ..._buildAnnouncementItems(widget.announcements),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }

  List<Widget> _buildAnnouncementItems(List<SpecialAnnouncementItem> items) {
    final widgets = <Widget>[];

    for (int i = 0; i < items.length; i++) {
      final item = items[i];
      widgets.add(
        InkWell(
          onTap: () {
            if (widget.onAnnouncementTap != null) {
              widget.onAnnouncementTap!(item);
            }
          },
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 6.0),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                // উৎসবভিত্তিক ডায়নামিক Lottie অ্যানিমেশন
                _buildFestivalLottie(item),

                const SizedBox(width: 6),

                // ঘোষণার বাংলা টেক্সট
                Text(
                  item.text,
                  style: TextStyle(
                    color: item.textColor ?? const Color(0xFFF8FAFC),
                    fontSize: 13.5,
                    fontWeight: FontWeight.w500,
                  ),
                ),

                // ঐচ্ছিক লিংক নির্দেশক আইকন
                if (item.targetUrl != null && item.targetUrl!.trim().isNotEmpty) ...[
                  const SizedBox(width: 4),
                  const Icon(
                    Icons.open_in_new,
                    size: 13,
                    color: Colors.white70,
                  ),
                ],
              ],
            ),
          ),
        ),
      );

      // একাধিক ঘোষণার মাঝে সেপারেটর স্টার
      if (i < items.length - 1) {
        widgets.add(
          const Padding(
            padding: EdgeInsets.symmetric(horizontal: 8.0),
            child: Text(
              '★',
              style: TextStyle(color: Colors.amber, fontSize: 11),
            ),
          ),
        );
      }
    }

    return widgets;
  }
}
