# Firebase Security Rules, Schema & Architecture Guide for "সাহিত্যের ইচ্ছেঘুড়ি"

## 1. Firebase Firestore Security Rules (`firestore.rules`)

This file implements strict server-side authorization. Client-side state alone is never trusted for membership verification or Admin operations.

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Helper functions for security
    function isAuthenticated() {
      return request.auth != null;
    }

    function isUser(userId) {
      return isAuthenticated() && request.auth.uid == userId;
    }

    function isAdmin() {
      return isAuthenticated() && (
        get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'admin' ||
        get(/databases/$(database)/documents/users/$(request.auth.uid)).data.isSuperAdmin == true ||
        request.auth.token.admin == true
      );
    }

    function isMemberActive(userData) {
      return userData.is_verified_member == true && 
             userData.subscription_valid_until > request.time;
    }

    // Users Collection
    match /users/{userId} {
      allow read: if isAuthenticated();
      allow create: if isUser(userId);
      // Users can update their own basic profile fields, but CANNOT tamper with role or membership status
      allow update: if isUser(userId) && 
        !request.resource.data.diff(resource.data).affectedKeys().hasAny([
          'role', 'isSuperAdmin', 'is_verified_member', 'subscription_valid_until'
        ]);
      allow update, delete: if isAdmin();
    }

    // Pending Submissions Collection
    match /pending_submissions/{submissionId} {
      allow read: if isAuthenticated() && (
        resource.data.userId == request.auth.uid || 
        resource.data.authorEmail == request.auth.token.email || 
        isAdmin()
      );
      // User can create submission if logged in
      allow create: if isAuthenticated() && 
        request.resource.data.userId == request.auth.uid;
      // ONLY Admin can approve, reject, or update submission status
      allow update, delete: if isAdmin();
    }

    // Published Literature Collection
    match /published_literature/{literatureId} {
      allow read: if true; // Public access for reading published works
      allow write: if isAdmin();
    }

    // Payment Transactions
    match /payments/{paymentId} {
      allow read: if isAuthenticated() && (
        resource.data.userId == request.auth.uid || 
        resource.data.userEmail == request.auth.token.email || 
        isAdmin()
      );
      allow create: if isAuthenticated();
      // Only Admin can verify or reject payments
      allow update, delete: if isAdmin();
    }

    // Payment Configuration (UPI IDs, QR Code URL, Bank Accounts)
    match /payment_config/{configId} {
      allow read: if isAuthenticated();
      allow write: if isAdmin();
    }
  }
}
```

---

## 2. Firebase Storage Security Rules (`storage.rules`)

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {

    function isAuthenticated() {
      return request.auth != null;
    }

    function isAdmin() {
      return isAuthenticated() && 
        firestore.get(/databases/(default)/documents/users/$(request.auth.uid)).data.role == 'admin';
    }

    // Payment screenshots path
    match /payment_screenshots/{userId}/{filename} {
      allow read: if isAuthenticated() && (request.auth.uid == userId || isAdmin());
      allow write: if isAuthenticated() && request.auth.uid == userId &&
        request.resource.size < 10 * 1024 * 1024 && // Max 10MB
        request.resource.contentType.matches('image/.*'); // Only images
    }

    // Author & Cover Photos
    match /authors/{filename} {
      allow read: if true;
      allow write: if isAuthenticated();
    }

    match /covers/{filename} {
      allow read: if true;
      allow write: if isAuthenticated();
    }
  }
}
```

---

## 3. Firestore Document Schema Overview

### `users` Collection
- `id`: String (User UID or Email)
- `email`: String
- `name`: String
- `role`: String ("user", "writer", "admin")
- `is_verified_member`: Boolean (`true` / `false`)
- `subscription_valid_until`: Timestamp (Server Timestamp for 30-day validity)
- `phone`: String
- `bio`: String
- `createdAt`: Timestamp

### `pending_submissions` Collection
- `submissionId`: String
- `userId`: String
- `authorName`: String
- `authorEmail`: String
- `authorPhone`: String
- `title`: String
- `category`: String ("কবিতা", "গল্প", "উপন্যাস", etc.)
- `content`: String
- `transactionId`: String (UTR Ref)
- `paymentScreenshotUrl`: String
- `paymentAmount`: Double (₹100 / ৳২৫০)
- `status`: String ("pending", "approved", "rejected")
- `submittedAt`: Timestamp

### `payment_config` Collection (`settings` Document)
- `amount`: Number (250 / 100)
- `upiId`: String ("08609374806")
- `bankName`: String ("Kutub Minar Mandal / Punjab National Bank")
- `accountNumber`: String ("1811201700107957")
- `ifsc`: String ("PUNB0181120")
- `qrCodeUrl`: String

---

## 4. Cloud Function for Automated Approval & Membership Renewal (Optional Backend Service)

```javascript
const functions = require("firebase-functions");
const admin = require("firebase-admin");
admin.initializeApp();

exports.approveSubmissionAndExtendSubscription = functions.firestore
  .document("pending_submissions/{submissionId}")
  .onUpdate(async (change, context) => {
    const newData = change.after.data();
    const oldData = change.before.data();

    // Check if status changed to approved
    if (oldData.status !== "approved" && newData.status === "approved") {
      const userRef = admin.firestore().collection("users").doc(newData.userId);
      const now = Date.now();
      const thirtyDaysMs = 30 * 24 * 60 * 60 * 1000;
      const newExpiry = now + thirtyDaysMs;

      await userRef.set({
        is_verified_member: true,
        subscription_valid_until: newExpiry,
        role: "writer"
      }, { merge: true });
    }
  });
```
