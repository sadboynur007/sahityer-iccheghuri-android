import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

class MembershipPlanModel {
  final String id;
  final String title;
  final int durationMonths;
  final int price;
  final bool isActive;
  final int order;
  final String description;

  const MembershipPlanModel({
    required this.id,
    required this.title,
    required this.durationMonths,
    required this.price,
    required this.isActive,
    required this.order,
    required this.description,
  });

  bool get isFree => price <= 0;

  factory MembershipPlanModel.fromMap(
    Map<String, dynamic> map, {
    required MembershipPlanModel fallback,
  }) {
    final parsedId = (map['id']?.toString().trim().isNotEmpty ?? false)
        ? map['id'].toString().trim()
        : fallback.id;
    final parsedTitle = (map['title']?.toString().trim().isNotEmpty ?? false)
        ? map['title'].toString().trim()
        : ((map['name']?.toString().trim().isNotEmpty ?? false)
            ? map['name'].toString().trim()
            : fallback.title);
    final rawDuration = map['durationMonths'];
    final parsedDuration = rawDuration is num && rawDuration.toInt() > 0
        ? rawDuration.toInt()
        : fallback.durationMonths;
    final rawPrice = map['price'];
    final parsedPrice = rawPrice is num && rawPrice.toInt() >= 0
        ? rawPrice.toInt()
        : fallback.price;
    final parsedActive = map['isActive'] is bool
        ? map['isActive'] as bool
        : fallback.isActive;
    final rawOrder = map['order'] ?? map['displayOrder'];
    final parsedOrder = rawOrder is num && rawOrder.toInt() > 0
        ? rawOrder.toInt()
        : fallback.order;
    final parsedDesc = (map['description']?.toString().trim().isNotEmpty ?? false)
        ? map['description'].toString().trim()
        : fallback.description;

    return MembershipPlanModel(
      id: parsedId,
      title: parsedTitle,
      durationMonths: parsedDuration,
      price: parsedPrice,
      isActive: parsedActive,
      order: parsedOrder,
      description: parsedDesc,
    );
  }

  Map<String, dynamic> toMap() => {
        'id': id,
        'title': title,
        'durationMonths': durationMonths,
        'price': price,
        'isActive': isActive,
        'order': order,
        'description': description,
      };

  static List<MembershipPlanModel> defaultPlans() => const [
        MembershipPlanModel(
          id: 'free_1_month',
          title: '১ মাসের ফ্রি ট্রায়াল',
          durationMonths: 1,
          price: 0,
          isActive: true,
          order: 1,
          description: '১ মাসের জন্য বিনামূল্যে সাহিত্য জমা ও লেখক সদস্যপদ সুবিধা।',
        ),
        MembershipPlanModel(
          id: 'paid_1_month',
          title: '১ মাসের প্ল্যান',
          durationMonths: 1,
          price: 99,
          isActive: true,
          order: 2,
          description: '১ মাসের জন্য নিয়মিত সাহিত্য প্রকাশ ও সদস্যপদ সুবিধা।',
        ),
        MembershipPlanModel(
          id: 'paid_3_months',
          title: '৩ মাসের প্ল্যান',
          durationMonths: 3,
          price: 199,
          isActive: true,
          order: 3,
          description: '৩ মাসের জন্য নিয়মিত সাহিত্য প্রকাশ ও সদস্যপদ সুবিধা।',
        ),
        MembershipPlanModel(
          id: 'paid_6_months',
          title: '৬ মাসের প্ল্যান',
          durationMonths: 6,
          price: 299,
          isActive: true,
          order: 4,
          description: '৬ মাসের জন্য নিয়মিত সাহিত্য প্রকাশ ও বিশেষ লেখক সুবিধা।',
        ),
        MembershipPlanModel(
          id: 'paid_12_months',
          title: '১ বছরের প্ল্যান',
          durationMonths: 12,
          price: 499,
          isActive: true,
          order: 5,
          description: 'পূর্ণ ১ বছরের জন্য আনলিমিটেড সাহিত্য প্রকাশ ও প্রিমিয়াম লেখক সদস্যপদ।',
        ),
      ];

  /// Calendar-month arithmetic for accurate membership expiry calculation.
  static DateTime addCalendarMonths(DateTime startDate, int durationMonths) {
    final targetMonthIndex = (startDate.month - 1) + durationMonths;
    final targetYear = startDate.year + (targetMonthIndex ~/ 12);
    final targetMonth = (targetMonthIndex % 12) + 1;
    final lastDayOfTargetMonth = DateTime(targetYear, targetMonth + 1, 0).day;
    final clampedDay = startDate.day > lastDayOfTargetMonth
        ? lastDayOfTargetMonth
        : startDate.day;
    return DateTime(
      targetYear,
      targetMonth,
      clampedDay,
      startDate.hour,
      startDate.minute,
      startDate.second,
      startDate.millisecond,
    );
  }
}

class SubmitLiteratureScreen extends StatefulWidget {
  final VoidCallback? onNavigateToPaymentPage;

  const SubmitLiteratureScreen({
    super.key,
    this.onNavigateToPaymentPage,
  });

  @override
  State<SubmitLiteratureScreen> createState() => _SubmitLiteratureScreenState();
}

class _SubmitLiteratureScreenState extends State<SubmitLiteratureScreen> {
  static const Color _bgMain = Color(0xFF101726);
  static const Color _bgCard = Color(0xFF182236);
  static const Color _bgSecondary = Color(0xFF1E2A42);
  static const Color _accentCyan = Color(0xFF38BDF8);
  static const Color _chipFill = Color(0xFF0F3557);
  static const Color _textPrimary = Color(0xFFF8FAFC);
  static const Color _textSecondary = Color(0xFFCBD5E1);
  static const Color _textMuted = Color(0xFF94A3B8);
  static const Color _warningRed = Color(0xFFF87171);
  static const Color _goldHighlight = Color(0xFFFBBF24);

  static const List<String> _categories = [
    'কবিতা',
    'গল্প',
    'প্রবন্ধ',
    'উপন্যাস',
    'ছড়া',
    'স্মৃতিকথা',
    'ভ্রমণকাহিনী',
    'অন্যান্য',
  ];

  final _formKey = GlobalKey<FormState>();
  final _authorNameCtrl = TextEditingController();
  final _phoneCtrl = TextEditingController();
  final _emailCtrl = TextEditingController();
  final _addressCtrl = TextEditingController();
  final _authorBioCtrl = TextEditingController();
  final _titleCtrl = TextEditingController();
  final _contentCtrl = TextEditingController();
  final _utrCtrl = TextEditingController();
  final _screenshotUrlCtrl = TextEditingController();

  String _selectedCategory = 'কবিতা';
  MembershipPlanModel? _selectedPlan;
  bool _isSubmitting = false;

  @override
  void initState() {
    super.initState();
    final user = FirebaseAuth.instance.currentUser;
    if (user != null) {
      _authorNameCtrl.text = user.displayName ?? '';
      _emailCtrl.text = user.email ?? '';
    }
  }

  @override
  void dispose() {
    _authorNameCtrl.dispose();
    _phoneCtrl.dispose();
    _emailCtrl.dispose();
    _addressCtrl.dispose();
    _authorBioCtrl.dispose();
    _titleCtrl.dispose();
    _contentCtrl.dispose();
    _utrCtrl.dispose();
    _screenshotUrlCtrl.dispose();
    super.dispose();
  }

  bool _isValidUtr(String value) {
    final trimmed = value.trim();
    if (trimmed.length < 10 || trimmed.length > 22) return false;
    return RegExp(r'^[A-Za-z0-9_-]{10,22}$').hasMatch(trimmed);
  }

  bool _isValidOptionalHttpsUrl(String value) {
    final trimmed = value.trim();
    if (trimmed.isEmpty) return true;
    if (trimmed.contains(' ')) return false;
    final uri = Uri.tryParse(trimmed);
    return uri != null &&
        uri.hasScheme &&
        uri.scheme.toLowerCase() == 'https' &&
        uri.host.isNotEmpty &&
        uri.host.contains('.');
  }

  void _copyToClipboard(String text, String snackMessage) {
    Clipboard.setData(ClipboardData(text: text));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(snackMessage),
        backgroundColor: _bgSecondary,
        behavior: SnackBarBehavior.floating,
      ),
    );
  }

  List<MembershipPlanModel> _extractActivePlans(
    DocumentSnapshot<Map<String, dynamic>>? snapshot,
  ) {
    final defaults = MembershipPlanModel.defaultPlans();
    if (snapshot == null || !snapshot.exists || snapshot.data() == null) {
      return defaults.where((p) => p.isActive).toList()
        ..sort((a, b) => a.order.compareTo(b.order));
    }

    final data = snapshot.data()!;
    final systemEnabled = data['membership_plans_system_enabled'] is bool
        ? data['membership_plans_system_enabled'] as bool
        : true;
    if (!systemEnabled) {
      return const [];
    }

    final rawPlans = data['plans'];
    if (rawPlans is! Map) {
      return defaults.where((p) => p.isActive).toList()
        ..sort((a, b) => a.order.compareTo(b.order));
    }

    final parsed = <MembershipPlanModel>[];
    for (final fallback in defaults) {
      final entry = rawPlans[fallback.id];
      if (entry is Map) {
        parsed.add(
          MembershipPlanModel.fromMap(
            Map<String, dynamic>.from(entry),
            fallback: fallback,
          ),
        );
      } else {
        parsed.add(fallback);
      }
    }

    return parsed.where((p) => p.isActive).toList()
      ..sort((a, b) => a.order.compareTo(b.order));
  }

  Future<void> _submitLiterature(MembershipPlanModel plan) async {
    if (_isSubmitting) return;
    if (!_formKey.currentState!.validate()) return;

    final user = FirebaseAuth.instance.currentUser;
    if (user == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('সাহিত্য জমা দিতে অনুগ্রহ করে প্রথমে লগইন করুন।'),
        ),
      );
      return;
    }

    setState(() => _isSubmitting = true);

    try {
      final firestore = FirebaseFirestore.instance;

      // Check if user is an Admin or already has active/lifetime membership
      final userDoc = await firestore.collection('users').doc(user.uid).get();
      final userData = userDoc.data() ?? <String, dynamic>{};
      final rawRole = (userData['role']?.toString() ?? '').trim().toLowerCase();
      final userEmail = (user.email ?? userData['email']?.toString() ?? '').trim().toLowerCase();
      final isAdmin = userData['isSuperAdmin'] == true ||
          userData['isAdmin'] == true ||
          rawRole == 'admin' ||
          rawRole == 'super_admin' ||
          rawRole == 'cms_manager' ||
          userEmail == 'baborhossain225@gmail.com';
      final expiresAt = (userData['membershipExpiresAt'] is num)
          ? (userData['membershipExpiresAt'] as num).toInt()
          : 0;
      final isLifetimeOrActive = isAdmin ||
          userData['isLifetime'] == true ||
          userData['hasPaidRegistration'] == true ||
          (userData['membershipType']?.toString().toLowerCase() == 'lifetime') ||
          (userData['membershipStatus']?.toString().toLowerCase() == 'lifetime') ||
          expiresAt > DateTime.now().millisecondsSinceEpoch;

      final requiresPayment = !isLifetimeOrActive && !plan.isFree;
      final trimmedUtr = requiresPayment ? _utrCtrl.text.trim() : null;
      final trimmedScreenshot =
          !requiresPayment || _screenshotUrlCtrl.text.trim().isEmpty
              ? null
              : _screenshotUrlCtrl.text.trim();

      // Duplicate UTR check for paid plans when payment is required
      if (requiresPayment && trimmedUtr != null && trimmedUtr.isNotEmpty) {
        final dupSub = await firestore
            .collection('submitted_literatures')
            .where('transactionId', isEqualTo: trimmedUtr)
            .limit(1)
            .get();
        if (dupSub.docs.isNotEmpty) {
          if (!mounted) return;
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(
              content: Text(
                'এই Transaction ID / UTR নম্বরটি ইতিমধ্যে ব্যবহৃত হয়েছে। অনুগ্রহ করে সঠিক ও নতুন UTR নম্বর দিন।',
              ),
            ),
          );
          setState(() => _isSubmitting = false);
          return;
        }
      }

      final docRef = firestore.collection('submitted_literatures').doc();
      await docRef.set({
        'submissionId': docRef.id,
        'userId': user.uid,
        'authorName': _authorNameCtrl.text.trim(),
        'phone': _phoneCtrl.text.trim(),
        'email': _emailCtrl.text.trim(),
        'address': _addressCtrl.text.trim(),
        'authorBio': _authorBioCtrl.text.trim(),
        'title': _titleCtrl.text.trim(),
        'category': _selectedCategory,
        'content': _contentCtrl.text.trim(),
        'planId': isAdmin ? 'admin_lifetime' : plan.id,
        'planTitle': isAdmin ? 'আজীবন সদস্যপদ (অ্যাডমিন)' : plan.title,
        'planDurationMonths': isAdmin ? 999 : plan.durationMonths,
        'planPrice': requiresPayment ? plan.price : 0,
        'paymentRequired': requiresPayment,
        'transactionId': trimmedUtr,
        'paymentScreenshotUrl': trimmedScreenshot,
        'paymentStatus': requiresPayment ? 'PENDING' : 'NOT_REQUIRED',
        'status': 'PENDING',
        'membershipActivated': isLifetimeOrActive,
        'createdAt': FieldValue.serverTimestamp(),
        'updatedAt': FieldValue.serverTimestamp(),
        'approvedBy': null,
        'approvedAt': null,
      });

      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'আপনার লেখা সফলভাবে জমা হয়েছে! এডমিন যাচাই ও অনুমোদনের পর প্রকাশিত হবে।',
          ),
        ),
      );
      Navigator.of(context).maybePop();
    } catch (e) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'নেটওয়ার্ক বা সার্ভার সমস্যার কারণে লেখা জমা দেওয়া যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।',
          ),
        ),
      );
    } finally {
      if (mounted) {
        setState(() => _isSubmitting = false);
      }
    }
  }

  InputDecoration _fieldDecoration(String label, {String? hint}) {
    return InputDecoration(
      labelText: label,
      hintText: hint,
      labelStyle: const TextStyle(color: _textSecondary),
      hintStyle: const TextStyle(color: _textMuted),
      filled: true,
      fillColor: _bgCard,
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: BorderSide(color: _textMuted.withValues(alpha: 0.45)),
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: const BorderSide(color: _accentCyan, width: 1.5),
      ),
      errorBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: const BorderSide(color: _warningRed),
      ),
      focusedErrorBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: const BorderSide(color: _warningRed, width: 1.5),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: _bgMain,
      appBar: AppBar(
        backgroundColor: _bgMain,
        foregroundColor: _textPrimary,
        elevation: 0,
        title: const Text(
          '✍ নতুন সাহিত্য জমা দিন',
          style: TextStyle(
            color: _textPrimary,
            fontWeight: FontWeight.bold,
          ),
        ),
      ),
      body: StreamBuilder<DocumentSnapshot<Map<String, dynamic>>>(
        stream: FirebaseFirestore.instance
            .collection('settings')
            .doc('membership_plans')
            .snapshots(),
        builder: (context, snapshot) {
          final activePlans = _extractActivePlans(snapshot.data);

          if (activePlans.isEmpty) {
            _selectedPlan = null;
          } else if (_selectedPlan == null ||
              !activePlans.any((p) => p.id == _selectedPlan!.id)) {
            _selectedPlan = activePlans.first;
          } else {
            _selectedPlan = activePlans.firstWhere(
              (p) => p.id == _selectedPlan!.id,
              orElse: () => activePlans.first,
            );
          }

          final currentPlan = _selectedPlan;
          final isFree = currentPlan != null && currentPlan.isFree;

          return SafeArea(
            child: SingleChildScrollView(
              padding: const EdgeInsets.all(16),
              child: Form(
                key: _formKey,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    // Top Notice Card
                    Container(
                      width: double.infinity,
                      padding: const EdgeInsets.all(14),
                      decoration: BoxDecoration(
                        color: _bgSecondary,
                        borderRadius: BorderRadius.circular(14),
                        border: Border.all(
                          color: _accentCyan.withValues(alpha: 0.3),
                        ),
                      ),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              const Expanded(
                                child: Text(
                                  'লেখক সদস্যপদ ও নিবন্ধন',
                                  style: TextStyle(
                                    color: _textPrimary,
                                    fontSize: 16,
                                    fontWeight: FontWeight.bold,
                                  ),
                                ),
                              ),
                              OutlinedButton.icon(
                                onPressed: widget.onNavigateToPaymentPage,
                                style: OutlinedButton.styleFrom(
                                  foregroundColor: _textPrimary,
                                  side: const BorderSide(color: _accentCyan),
                                ),
                                icon: const Icon(
                                  Icons.payment,
                                  size: 18,
                                  color: _accentCyan,
                                ),
                                label: const Text('পেমেন্ট পেজ'),
                              ),
                            ],
                          ),
                          const SizedBox(height: 6),
                          const Text(
                            'লেখা জমা দিতে সদস্যপদ প্ল্যান বা নিবন্ধন সম্পন্ন করতে হবে। পেমেন্ট পেজ থেকে আপনার পছন্দের প্ল্যান নির্বাচন করে জমা দিন।',
                            style: TextStyle(
                              color: _textSecondary,
                              fontSize: 13,
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 20),

                    // Section 1
                    const Text(
                      '১. লেখকের পরিচিতি',
                      style: TextStyle(
                        color: _accentCyan,
                        fontSize: 19,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                    const SizedBox(height: 10),
                    TextFormField(
                      controller: _authorNameCtrl,
                      style: const TextStyle(color: _textPrimary),
                      decoration: _fieldDecoration('লেখকের নাম *'),
                      validator: (v) => (v == null || v.trim().length < 2)
                          ? 'লেখকের নাম অন্তত ২ অক্ষরের হতে হবে'
                          : null,
                    ),
                    const SizedBox(height: 10),
                    TextFormField(
                      controller: _phoneCtrl,
                      keyboardType: TextInputType.phone,
                      style: const TextStyle(color: _textPrimary),
                      decoration: _fieldDecoration('ফোন নম্বর *'),
                      validator: (v) {
                        final digits =
                            (v ?? '').replaceAll(RegExp(r'[^0-9]'), '');
                        if (digits.length < 10 || digits.length > 15) {
                          return 'সঠিক ফোন নম্বর দিন (১০–১৫ ডিজিট)';
                        }
                        return null;
                      },
                    ),
                    const SizedBox(height: 10),
                    TextFormField(
                      controller: _emailCtrl,
                      keyboardType: TextInputType.emailAddress,
                      style: const TextStyle(color: _textPrimary),
                      decoration: _fieldDecoration('ইমেইল ঠিকানা *'),
                      validator: (v) {
                        final trimmed = (v ?? '').trim();
                        if (trimmed.isEmpty ||
                            !trimmed.contains('@') ||
                            !trimmed.contains('.')) {
                          return 'সঠিক ইমেইল ঠিকানা দিন';
                        }
                        return null;
                      },
                    ),
                    const SizedBox(height: 10),
                    TextFormField(
                      controller: _addressCtrl,
                      style: const TextStyle(color: _textPrimary),
                      decoration: _fieldDecoration('ঠিকানা / স্থান'),
                    ),
                    const SizedBox(height: 10),
                    TextFormField(
                      controller: _authorBioCtrl,
                      maxLines: 3,
                      style: const TextStyle(color: _textPrimary),
                      decoration: _fieldDecoration('লেখকের সংক্ষিপ্ত পরিচিতি'),
                    ),
                    const SizedBox(height: 22),

                    // Section 2
                    const Text(
                      '২. লেখার তথ্য',
                      style: TextStyle(
                        color: _accentCyan,
                        fontSize: 19,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                    const SizedBox(height: 10),
                    TextFormField(
                      controller: _titleCtrl,
                      style: const TextStyle(color: _textPrimary),
                      decoration: _fieldDecoration('লেখার শিরোনাম *'),
                      validator: (v) => (v == null || v.trim().length < 2)
                          ? 'লেখার শিরোনাম অন্তত ২ অক্ষরের হতে হবে'
                          : null,
                    ),
                    const SizedBox(height: 10),
                    DropdownButtonFormField<String>(
                      initialValue: _selectedCategory,
                      dropdownColor: _bgCard,
                      style: const TextStyle(color: _textPrimary),
                      decoration: _fieldDecoration('বিভাগ নির্বাচন করুন *'),
                      items: _categories
                          .map(
                            (cat) => DropdownMenuItem(
                              value: cat,
                              child: Text(cat),
                            ),
                          )
                          .toList(),
                      onChanged: (val) {
                        if (val != null) {
                          setState(() => _selectedCategory = val);
                        }
                      },
                    ),
                    const SizedBox(height: 10),
                    TextFormField(
                      controller: _contentCtrl,
                      maxLines: 12,
                      minLines: 8,
                      style: const TextStyle(color: _textPrimary),
                      decoration: _fieldDecoration(
                        'সম্পূর্ণ সাহিত্য রচনা করুন / পেস্ট করুন *',
                      ),
                      validator: (v) => (v == null || v.trim().length < 20)
                          ? 'সাহিত্য রচনা কমপক্ষে ২০ অক্ষরের হতে হবে'
                          : null,
                    ),
                    const SizedBox(height: 22),

                    // Section 3
                    Text(
                      currentPlan == null
                          ? '৩. সদস্যপদ প্ল্যান ও পেমেন্ট'
                          : (isFree
                              ? '৩. সদস্যপদ প্ল্যান ও পেমেন্ট (বিনামূল্যে)'
                              : '৩. সদস্যপদ প্ল্যান ও পেমেন্ট (ফি: ₹${currentPlan.price})'),
                      style: const TextStyle(
                        color: _accentCyan,
                        fontSize: 19,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                    const SizedBox(height: 10),

                    if (snapshot.connectionState == ConnectionState.waiting &&
                        !snapshot.hasData)
                      const Center(
                        child: Padding(
                          padding: EdgeInsets.all(16),
                          child: CircularProgressIndicator(color: _accentCyan),
                        ),
                      )
                    else if (activePlans.isEmpty)
                      Container(
                        width: double.infinity,
                        padding: const EdgeInsets.all(14),
                        decoration: BoxDecoration(
                          color: _bgCard,
                          borderRadius: BorderRadius.circular(12),
                          border: Border.all(color: _warningRed),
                        ),
                        child: const Text(
                          'বর্তমানে কোনো সদস্যপদ প্ল্যান সক্রিয় নেই। অনুগ্রহ করে অ্যাডমিনের সাথে যোগাযোগ করুন।',
                          style: TextStyle(
                            color: _warningRed,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      )
                    else ...[
                      const Text(
                        'প্ল্যান পরিবর্তন করুন:',
                        style: TextStyle(
                          color: _textPrimary,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                      const SizedBox(height: 8),
                      Wrap(
                        spacing: 8,
                        runSpacing: 8,
                        children: activePlans.map((plan) {
                          final selected = currentPlan?.id == plan.id;
                          return ChoiceChip(
                            selected: selected,
                            selectedColor: _chipFill,
                            backgroundColor: _bgCard,
                            checkmarkColor: _accentCyan,
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(10),
                              side: BorderSide(
                                color: selected
                                    ? _accentCyan
                                    : _textMuted.withValues(alpha: 0.4),
                                width: selected ? 1.5 : 1.0,
                              ),
                            ),
                            label: Text(
                              '${plan.title} (₹${plan.price})',
                              style: TextStyle(
                                color: selected ? _textPrimary : _textSecondary,
                                fontWeight: selected
                                    ? FontWeight.bold
                                    : FontWeight.normal,
                              ),
                            ),
                            onSelected: (_) {
                              setState(() {
                                _selectedPlan = plan;
                                if (plan.isFree) {
                                  _utrCtrl.clear();
                                  _screenshotUrlCtrl.clear();
                                }
                              });
                            },
                          );
                        }).toList(),
                      ),
                      const SizedBox(height: 12),

                      if (isFree && currentPlan != null)
                        Container(
                          width: double.infinity,
                          padding: const EdgeInsets.all(14),
                          decoration: BoxDecoration(
                            color: _chipFill.withValues(alpha: 0.75),
                            borderRadius: BorderRadius.circular(12),
                            border: Border.all(color: _accentCyan),
                          ),
                          child: const Text(
                            'এই প্ল্যানে কোনো পেমেন্ট লাগবে না। আপনার লেখা এবং ফ্রি সদস্যপদ অ্যাডমিন যাচাইয়ের জন্য জমা হবে।',
                            style: TextStyle(
                              color: _textPrimary,
                              fontSize: 13.5,
                            ),
                          ),
                        )
                      else if (currentPlan != null) ...[
                        Container(
                          width: double.infinity,
                          padding: const EdgeInsets.all(14),
                          decoration: BoxDecoration(
                            color: _bgSecondary,
                            borderRadius: BorderRadius.circular(14),
                            border: Border.all(
                              color: _accentCyan.withValues(alpha: 0.35),
                            ),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'অফিসিয়াল UPI পেমেন্ট ডিটেইলস (প্ল্যান: ${currentPlan.title}):',
                                style: const TextStyle(
                                  color: _accentCyan,
                                  fontWeight: FontWeight.bold,
                                ),
                              ),
                              const SizedBox(height: 8),
                              Row(
                                mainAxisAlignment:
                                    MainAxisAlignment.spaceBetween,
                                children: [
                                  const Expanded(
                                    child: Column(
                                      crossAxisAlignment:
                                          CrossAxisAlignment.start,
                                      children: [
                                        Text(
                                          'PhonePe / Google Pay / Paytm UPI:',
                                          style: TextStyle(
                                            color: _textSecondary,
                                            fontSize: 12,
                                          ),
                                        ),
                                        Text(
                                          '08609374806',
                                          style: TextStyle(
                                            color: _goldHighlight,
                                            fontSize: 16,
                                            fontWeight: FontWeight.bold,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                  IconButton(
                                    onPressed: () => _copyToClipboard(
                                      '08609374806',
                                      'UPI নম্বর কপি হয়েছে',
                                    ),
                                    icon: const Icon(
                                      Icons.content_copy,
                                      color: _accentCyan,
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 6),
                              Row(
                                mainAxisAlignment:
                                    MainAxisAlignment.spaceBetween,
                                children: [
                                  const Expanded(
                                    child: Column(
                                      crossAxisAlignment:
                                          CrossAxisAlignment.start,
                                      children: [
                                        Text(
                                          'Bank: Punjab National Bank',
                                          style: TextStyle(
                                            color: _textSecondary,
                                            fontSize: 12,
                                          ),
                                        ),
                                        Text(
                                          'A/C: 1811201700107957 | IFSC: PUNB0181120',
                                          style: TextStyle(
                                            color: _textPrimary,
                                            fontSize: 13,
                                            fontWeight: FontWeight.bold,
                                          ),
                                        ),
                                        Text(
                                          'নাম: Kutub Minar Mandal (B. H. Mondal)',
                                          style: TextStyle(
                                            color: _textSecondary,
                                            fontSize: 12,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                                  IconButton(
                                    onPressed: () => _copyToClipboard(
                                      '1811201700107957',
                                      'Account নম্বর কপি হয়েছে',
                                    ),
                                    icon: const Icon(
                                      Icons.content_copy,
                                      color: _accentCyan,
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 8),
                              Text(
                                '💡 যেকোনো UPI অ্যাপে ₹${currentPlan.price} পাঠিয়ে পেমেন্টের ১২ সংখ্যার Transaction ID / UTR নম্বর সংগ্রহ করুন এবং নিচে সঠিকভাবে দিন।',
                                style: const TextStyle(
                                  color: _textSecondary,
                                  fontSize: 12.5,
                                ),
                              ),
                            ],
                          ),
                        ),
                        const SizedBox(height: 12),
                        TextFormField(
                          controller: _utrCtrl,
                          style: const TextStyle(color: _textPrimary),
                          decoration: _fieldDecoration(
                            'Transaction ID / UTR নম্বর * (বাধ্যতামূলক)',
                            hint: 'উদাঃ 4256XXXXXXXX বা UTR নম্বর',
                          ),
                          validator: (v) {
                            if (isFree) return null;
                            if (v == null || !_isValidUtr(v)) {
                              return '১০–২২ অক্ষরের সঠিক Transaction ID / UTR নম্বর দিন';
                            }
                            return null;
                          },
                        ),
                        const SizedBox(height: 10),
                        TextFormField(
                          controller: _screenshotUrlCtrl,
                          style: const TextStyle(color: _textPrimary),
                          decoration: _fieldDecoration(
                            'পেমেন্ট স্ক্রিনশট লিংক / ড্রাইভ ইউআরএল (ঐচ্ছিক)',
                            hint: 'https://drive.google.com/...',
                          ),
                          validator: (v) {
                            if (v != null &&
                                v.trim().isNotEmpty &&
                                !_isValidOptionalHttpsUrl(v)) {
                              return 'স্ক্রিনশট লিংক অবশ্যই বৈধ https:// URL হতে হবে';
                            }
                            return null;
                          },
                        ),
                        const SizedBox(height: 8),
                        Text(
                          '⚠️ লেখা প্রকাশের জন্য ₹${currentPlan.price} পেমেন্ট সম্পন্ন করে Transaction ID / UTR দেওয়া বাধ্যতামূলক।',
                          style: const TextStyle(
                            color: _warningRed,
                            fontSize: 12.5,
                          ),
                        ),
                      ],
                    ],
                    const SizedBox(height: 24),
                    SizedBox(
                      width: double.infinity,
                      height: 52,
                      child: ElevatedButton(
                        onPressed:
                            (activePlans.isEmpty ||
                                currentPlan == null ||
                                _isSubmitting)
                            ? null
                            : () => _submitLiterature(currentPlan),
                        style: ElevatedButton.styleFrom(
                          backgroundColor: _accentCyan,
                          foregroundColor: const Color(0xFF0F172A),
                          disabledBackgroundColor: _bgSecondary,
                          disabledForegroundColor: _textMuted,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(12),
                          ),
                        ),
                        child: _isSubmitting
                            ? const SizedBox(
                                width: 22,
                                height: 22,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2.5,
                                  color: _textPrimary,
                                ),
                              )
                            : const Text(
                                'সাহিত্য জমা দিন',
                                style: TextStyle(
                                  fontSize: 16,
                                  fontWeight: FontWeight.bold,
                                ),
                              ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          );
        },
      ),
    );
  }
}
