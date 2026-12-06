# 🚀 সাহিত্যের ইচ্ছেঘুড়ি — Google Play Store Listing & Production Release Guide

---

## ১. অ্যাপ স্টোর মেটাডাটা (Store Listing Metadata)

### 📌 App Name (সর্বোচ্চ ৩০ অক্ষর):
```text
সাহিত্যের ইচ্ছেঘুড়ি
```
*(Alternative English: Sahityer Iccheghuri)*

### 📌 Short Description (সর্বোচ্চ ৮০ অক্ষর):
```text
বাংলা সাহিত্যের উন্মুক্ত প্রাঙ্গণ — কবিতা, গল্প, উপন্যাস পাঠ ও প্রকাশের অ্যাপ।
```
*(English Translation: An open Bengali literature platform to read and publish poems, stories, and novels.)*

### 📌 Full Description (সর্বোচ্চ ৪০০০ অক্ষর):
```text
"সাহিত্যের ইচ্ছেঘুড়ি" — বাংলা ভাষা ও সাহিত্যের রসপিপাসু পাঠকদের এবং সৃজনশীল লেখকদের এক অনন্য সাহিত্যিক মিলনমেলা। 

কবিতা, ছোটগল্প, অনুকবিতা, উপন্যাস, প্রবন্ধ কিংবা সাহিত্য সমালোচনা—আপনার মনের ভাব প্রকাশের এবং নতুন লেখার স্বাদ গ্রহণের নিখুঁত ঠিকানা এখন আপনার হাতের মুঠোয়।

🌟 প্রধান বৈশিষ্ট্যসমূহ:
• সমৃদ্ধ সাহিত্য ভাণ্ডার: প্রতিদিন নতুন নতুন উদীয়মান ও প্রবীণ লেখকদের মৌলিক কবিতা, গল্প ও সাহিত্যের নিয়মিত প্রকাশনা।
• স্বাচ্ছন্দ্যময় পাঠক অভিজ্ঞতা (Reader Mode): বাংলা ফন্ট পরিবর্তন, লেখার আকার কাস্টমাইজেশন, ডার্ক মোড এবং বুকমার্ক সংরক্ষণের সুবিধা।
• অফলাইন পঠন সুবিধা: ইন্টারনেট সংযোগ ছাড়াও আপনার পছন্দের কবিতা ও গল্প অফলাইনে পাঠের সুযোগ (Local Room Database)।
• লেখক পরিচিতি ও প্রোফাইল: নিজস্ব সাহিত্যিক পরিচিতি, কলম নাম ও বায়ো সহ সম্পূর্ণ ব্যক্তিগত প্রোফাইল তৈরি।
• মিথস্ক্রিয়া ও মতামত: প্রিয় লেখায় লাইক দিন, মন্তব্য করুন এবং সরাসরি বন্ধুদের সাথে শেয়ার করুন।
• সাহিত্য ম্যাগাজিন ও ই-বুক: সাহিত্যের বিশেষ সংখ্যা, ম্যাগাজিন এবং ই-বুক ডাউনলোডের সুবিধা।
• সুরক্ষিত ও সুশৃঙ্খল পরিবেশ: মানসম্পন্ন সাহিত্য বজায় রাখতে নিরপেক্ষ এডমিন রিভিউ এবং তাৎক্ষণিক কন্টেন্ট রিপোর্টিং ব্যবস্থা।

🛡️ গোপনীয়তা ও নীতিগত সুরক্ষা:
• ব্যবহারকারীর তথ্যের সর্বোচ্চ নিরাপত্তা এবং Google Firebase এনক্রিপশন।
• ইউজার যেকোনো সময় প্রোফাইল থেকে নিজের অ্যাকাউন্ট ও ব্যক্তিগত তথ্য স্থায়ীভাবে মুছে ফেলতে পারেন।
• সম্পূর্ণ অলাভজনক ও উন্মুক্ত সাহিত্যচর্চাকে উৎসাহিত করতে তৈরি।

বাংলা সাহিত্যের এই উন্মুক্ত আকাশে আপনিও উড়িয়ে দিন আপনার কল্পনার ইচ্ছেঘুড়ি! আজই যুক্ত হোন আমাদের সাহিত্য পরিবারে।

যোগাযোগ ও সহায়তা:
ইমেইল: baborhossain225@gmail.com
```

---

## ২. গুগল প্লে কনসোল: Data Safety সেকশন উত্তর নির্দেশিকা

গুগল প্লে কনসোলে **App content -> Data safety** ফর্ম পূরণের সঠিক নির্দেশিকা:

| প্রশ্ন | উত্তর | ব্যাখ্যা |
| :--- | :--- | :--- |
| **Does your app collect or share any of the required user data types?** | **Yes** | নাম, ইমেইল এবং প্রোফাইল ছবি সংগ্রহ করা হয়। |
| **Is all of the user data collected by your app encrypted in transit?** | **Yes** | Firebase HTTPS/SSL এনক্রিপশন ব্যবহৃত হয়। |
| **Do you provide a way for users to request that their data be deleted?** | **Yes** | অ্যাপের প্রোফাইল স্ক্রিনে এবং ইমেইলের মাধ্যমে সরাসরি ডিলিট করা যায়। |
| **Personal Info -> Name** | Collected (Optional/Required for profile), App functionality | লেখক নাম ও পরিচিতির জন্য। |
| **Personal Info -> Email address** | Collected, App functionality, Account management | গুগল লগইন ও নিরাপত্তা। |
| **Personal Info -> Phone number** | Optional, App functionality | প্রোফাইলে ঐচ্ছিক যোগাযোগের জন্য। |
| **Photos and videos -> Photos** | Collected, App functionality | প্রোফাইল ছবি এবং ম্যাগাজিন কভারের জন্য। |
| **User Generated Content (UGC)** | Collected, App functionality | ব্যবহারকারীর লেখা সাহিত্য ও মন্তব্য। |
| **Is this data shared with third parties?** | **No** | কোনো ডাটা তৃতীয় পক্ষের বিজ্ঞাপনী নেটওয়ার্কে শেয়ার করা হয় না। |

---

## ৩. Google Play Console: UGC (User Generated Content) ডিক্লেয়ারেশন
- **Does your app feature user-generated content (UGC)?** -> **Yes**
- **Do you have a Terms of Service / Content Policy?** -> **Yes** (অ্যাপের ভেতর 'ব্যবহারের শর্তাবলী' এবং 'গোপনীয়তা নীতি' স্ক্রিনে দৃশ্যমান)।
- **Do you have a mechanism for users to report objectionable content?** -> **Yes** (প্রতিটি লেখার স্ক্রিনের উপরে লাল পতাকা আইকন রয়েছে, যা দিয়ে তাৎক্ষণিক রিপোর্ট করা যায়)।
- **Do you have admin moderation?** -> **Yes** (চারজন ডেডিকেটেড এডমিন এবং ফায়ারস্টোর মডারেশন প্যানেল)।

---

## ৪. Google Play Console: Financial Features / Payments ডিক্লেয়ারেশন
- আমাদের অ্যাপে কোনো ডিজিটাল পণ্য বা অ্যাপ ফিচার আনলক করার জন্য পেমেন্ট নেই।
- সাহিত্য পাঠ সম্পূর্ণ ফ্রি ও উন্মুক্ত।
- অ্যাপে থাকা পেমেন্ট সেকশন শুধুমাত্র অফলাইন মুদ্রিত সাহিত্য পত্রিকা প্রকাশনা এবং লেখক সংঘের নিবন্ধনের জন্য প্রযোজ্য, যা ফিজিক্যাল বা অফলাইন অ্যাসোসিয়েশনের আওতাভুক্ত।

---

## ৫. প্রোডাকশন রিলিজ চেকপয়েন্ট (Production Release Checklist)

1. **Target SDK:** Android 16 (API 36) — ইতিমধ্যে অ্যাপে কনফিগার করা আছে।
2. **App Icon:** Adaptive Icon সম্পূর্ণ তৈরি এবং `ic_launcher` এ কনফিগার করা।
3. **Account Deletion:** প্রোফাইল স্ক্রিনে লাইভ এবং ফায়ারবেস/রুম সম্পূর্ণ ইন্টিগ্রেটেড।
4. **UGC Flag/Report:** পাঠ ঘরের টপ বারে রিপোর্ট বাটন এবং ফায়ারস্টোর কালেকশন তৈরি।
5. **App Bundle (AAB) Build:**
   ```bash
   gradle :app:bundleRelease
   ```
   অথবা ডিবাগ ভেরিফিকেশনের জন্য:
   ```bash
   gradle :app:assembleDebug
   ```
