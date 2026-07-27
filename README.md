# ChildMonitoring Application 📱

> Ebeveyn Kontrol ve Çocuk Güvenliği Android Mobil Uygulaması

Android ve Firebase üzerine kurulu, ebeveynlerin çocuklarının fiziksel ve dijital güvenliğini tek bir uygulamadan gerçek zamanlı olarak takip etmesini sağlayan rol tabanlı bir ebeveyn kontrol sistemi.

## Features

- 📍 Real-Time Location Tracking
- 🛡 Safe Zones
- 🚨 SOS Emergency Alert
- 💬 Parent-Child Chat
- ⏱ Screen Time Control
- 📊 App Usage Monitoring
- 🔔 Push Notifications (FCM)
- ☁ Firebase Backend

---

## İçindekiler

- [Özellikler](#özellikler)
- [Mimari](#mimari)
- [Teknolojiler](#teknolojiler)
- [Veritabanı Yapısı](#veritabanı-yapısı)
- [Kurulum](#kurulum)
- [İzinler](#izinler)
- [Cloud Functions](#cloud-functions)
- [Güvenlik Kuralları](#güvenlik-kuralları)
- [Bilinen Sınırlamalar](#bilinen-sınırlamalar)

---

## Özellikler

### Ebeveyn Tarafı
| Özellik | Açıklama |
|---|---|
| 📍 Konum Takibi | Çocuğun anlık konumunu Google Maps üzerinde canlı olarak görüntüler |
| 🛡️ Güvenli Bölge | Haritada merkez + yarıçap seçerek güvenli bölge tanımlar, ihlalde bildirim alır |
| ⏱️ Ekran Süresi | Uygulama bazlı günlük limit ve izinli saat aralığı belirler |
| 📊 Kullanım Raporu | Haftalık/günlük uygulama kullanım istatistiklerini grafik ile görüntüler |
| 🆘 SOS Yönetimi | Çocuktan gelen acil uyarıyı tam ekran bildirimle alır ve çözer |
| 💬 Mesajlaşma | Çocukla gerçek zamanlı, güvenli mesajlaşma kanalı |
| 👤 Profil | Kamera veya galeriden profil fotoğrafı yükleyebilir |

### Çocuk Tarafı
| Özellik | Açıklama |
|---|---|
| 📍 Konum Paylaşımı | Anlık konumunu ebeveynle otomatik paylaşır |
| 🆘 SOS Sinyali | 3 saniye basılı tutarak acil yardım çağrısı gönderir |
| 💬 Mesajlaşma | Ebeveynle güvenli mesajlaşma |
| 👤 Avatar Seçimi | Uygulama içi hazır avatarlardan profil resmi seçer |

---

## Mimari

Proje **MVVM (Model-View-ViewModel)** mimari deseni üzerine kurulmuştur.

```
ui/ (Fragment — View katmanı)
    ↕ StateFlow / LiveData
viewmodel/ (ViewModel — durum yönetimi)
    ↕ suspend functions / Flow
repository/ (Repository — veri erişim katmanı)
    ↕ Firebase SDK
Firebase Backend (Firestore / RTDB / Storage)
```

- **View katmanı** hiçbir zaman doğrudan Firebase çağrısı yapmaz
- **Repository katmanı** tüm Firestore/RTDB/Storage işlemlerini barındırır
- **Bağımlılık enjeksiyonu (Hilt)** kullanılmamıştır — Repository ve ViewModel'ler doğrudan oluşturulur
- **Yerel veritabanı (Room)** kullanılmamıştır — tüm veri Firebase üzerindedir
- Ekran geçişleri **Jetpack Navigation Component + Safe Args** ile tip güvenli biçimde yönetilir

### Paket Yapısı

```
com.example.childmonitoring/
├── activity/
│   └── EmergencyAlertActivity.kt
├── data/
│   ├── entity/
│   │   ├── ChatMessage.kt
│   │   ├── ChatConversation.kt
│   │   ├── DailyAppUsage.kt
│   │   ├── SafeZone.kt
│   │   ├── SosAlert.kt
│   │   ├── ScreenTimeLimit.kt
│   │   ├── TimeRange.kt
│   │   └── Presence.kt
│   └── repository/
│       ├── ChatRepository.kt
│       ├── FcmTokenRepository.kt
│       ├── PresenceRepository.kt
│       ├── ProfileRepository.kt
│       ├── SafeZoneRepository.kt
│       ├── ScreenTimeRepository.kt
│       └── SosRepository.kt
├── service/
│   ├── AppBlockerAccessibilityService.kt
│   ├── MidnightRolloverWorker.kt
│   ├── SafeZoneForegroundService.kt
│   ├── SafeZoneMonitor.kt
│   ├── SosFcmService.kt
│   ├── SosLocationForegroundService.kt
│   └── UsageSyncWorker.kt
├── ui/
│   ├── adapter/
│   ├── fragment/
│   │   ├── child/
│   │   ├── chat/
│   │   ├── parent/
│   │   └── profile/
│   └── viewmodel/
└── util/
    ├── AppFilterUtils.kt
    ├── AvatarProvider.kt
    ├── BatteryUtils.kt
    ├── GeoUtils.kt
    ├── PermissionUtils.kt
    └── SosActiveAlertObserver.kt
```

---

## Teknolojiler

### Android & Kotlin
| Teknoloji | Kullanım Amacı |
|---|---|
| Kotlin | Uygulama dili |
| MVVM | Mimari desen |
| Kotlin Coroutines + Flow | Asenkron işlemler |
| Jetpack Navigation + Safe Args | Ekran geçişleri |
| ViewBinding | XML layout bağlantısı |
| WorkManager 2.9 | Periyodik arka plan görevleri |
| RecyclerView | Liste ekranları |

### Firebase
| Servis | Kullanım Amacı |
|---|---|
| Firebase Authentication | E-posta/şifre girişi, rol tabanlı yetkilendirme |
| Cloud Firestore | Ana kalıcı veri deposu |
| Realtime Database | Anlık konum, presence, typing indicator |
| Cloud Storage | Ebeveyn profil fotoğrafları |
| Cloud Messaging (FCM) | SOS ve yeni mesaj push bildirimleri |
| Cloud Functions (Node.js) | FCM tetikleyicileri |

### Android Sistem API'leri
| API | Kullanım Amacı |
|---|---|
| AccessibilityService | Ön plandaki uygulamayı tespit etme ve engelleme |
| UsageStatsManager | Günlük uygulama kullanım sürelerini okuma |
| FusedLocationProviderClient | GPS + Wi-Fi kombinasyonu ile konum |
| Foreground Service | Safe Zone ve SOS arka plan çalışması |

### Kütüphaneler
| Kütüphane | Kullanım Amacı |
|---|---|
| Google Maps SDK | Harita görüntüleme ve marker |
| Glide 4.16 | Görsel yükleme ve bellek/disk cache |
| MPAndroidChart | Ekran süresi bar grafiği |
| ZXing + ZXing Android Embedded | QR kod üretimi |
| ML Kit Barcode Scanning | QR kod okuma |
| JUnit 4 | Birim testleri |

---

## Veritabanı Yapısı

### Cloud Firestore

```
users/{uid}
  ├── name, surname, email, role (parent/child)
  ├── familyId, birthday, gender
  ├── fcmToken, photoUrl, avatarId
  ├── parentUid          ← yalnızca role=child
  ├── activeSosId        ← yalnızca SOS aktifken
  │
  ├── safeZones/{zoneId}
  │     ├── id, zoneName, latitude, longitude, radius
  │     ├── enabled, createdAt, childUid
  │     └── lastState, lastTransition, lastUpdated
  │
  ├── appUsage/{date}
  │     ├── date, totalMinutes
  │     └── apps { packageName: { appName, usageMinutes, ... } }
  │
  ├── screenTimeLimits/{packageName}
  │     └── appName, dailyLimitMinutes, blocked, isEnabled
  │
  ├── timeRanges/{packageName}
  │     └── startHour/Minute, endHour/Minute, daysOfWeek, enabled
  │
  └── alerts/{alertId}          ← Safe Zone & Screen Time uyarıları
        └── childUid, type, appName/packageName, isRead, timestamp

alerts/{alertId}                ← KÖK: yalnızca SOS uyarıları
  ├── alertId, childUid, parentUid, childName
  ├── latitude, longitude, accuracy
  ├── batteryLevel, batteryCharging, deviceOnline
  ├── status (ACTIVE/RESOLVED)
  └── startedAt, resolvedAt, timestamp, type

chats/{chatId}
  ├── chatId, parentUid, childUid, childName
  ├── participants[], lastMessage, lastMessageType
  ├── lastMessageTime, updatedAt
  ├── unreadCountParent, unreadCountChild
  │
  └── messages/{messageId}
        ├── messageId, chatId
        ├── senderUid, receiverUid
        ├── message, messageType, status
        └── deleted, timestamp
```

> **Not:** SOS uyarıları kök `alerts` koleksiyonunda saklanır çünkü hem ebeveyn hem çocuk bu koleksiyona okuma/yazma erişimine ihtiyaç duyar. Safe Zone ve Screen Time uyarıları ise yalnızca ebeveyni ilgilendirdiğinden `users/{parentUid}/alerts` altındadır.

### Realtime Database

```
children/{uid}/location
  └── lat, lng, timestamp

presence/{uid}
  └── online, lastSeen, batteryLevel, batteryCharging, activeChatId

chatTyping/{chatId}/{uid}
  └── isTyping (boolean)
```

> **Not:** Realtime Database tercih edilmesinin sebebi `onDisconnect()` mekanizmasıdır. Telefon bağlantısı beklenmedik şekilde kesilirse sunucu tarafında otomatik olarak `online: false` yazılır. Bu garantiyi Firestore sunmaz.

### Cloud Storage

```
profile_photos/{uid}.jpg    ← yalnızca ebeveyn profil fotoğrafları
```

---

## Güvenlik Kuralları

### Temel Prensip
Her kullanıcı yalnızca kendi verisine veya bağlı olduğu ebeveyn/çocuğun verisine erişebilir. Bu ilişki Firestore'un `get()` fonksiyonuyla doğrulanır.

### Kritik Kurallar

```javascript
// Ebeveyn çocuğun dokümanını okuyabilir,
// çocuk ebeveynin dokümanını okuyabilir
match /users/{uid} {
  allow read: if request.auth.uid == uid
    || resource.data.parentUid == request.auth.uid
    || get(/databases/$(database)/documents/users/$(request.auth.uid))
         .data.parentUid == uid;

  // Ebeveyn yalnızca activeSosId alanını güncelleyebilir (SOS resolve)
  allow write: if request.auth.uid == uid
    || (resource.data.parentUid == request.auth.uid
        && request.resource.data.diff(resource.data)
             .affectedKeys().hasOnly(['activeSosId']));
}

// Chat dokümanı henüz yoksa exists() kontrolü gerekli
// (null resource.data hatasını önlemek için)
match /chats/{chatId} {
  allow read: if request.auth != null && (
    !exists(/databases/$(database)/documents/chats/$(chatId)) ||
    request.auth.uid == resource.data.parentUid ||
    request.auth.uid == resource.data.childUid
  );
}
```

---

## Bilinen Sınırlamalar

| Sınırlama | Açıklama |
|---|---|
| OEM pil optimizasyonu | Samsung, Xiaomi, Huawei gibi cihazlarda sistem arka plan servisleri öldürebilir. Kullanıcının uygulamayı pil optimizasyonundan manuel olarak muaf tutması gerekir |
| Safe Zone FCM yok | Güvenli bölge ihlali bildirimleri yalnızca ebeveyn uygulaması açıkken yerel Firestore listener ile gösterilir. Kapalıyken FCM entegrasyonu henüz yapılmamıştır |
| WorkManager minimum 15 dk | Android, periyodik WorkManager görevlerini 15 dakikadan daha sık çalıştırmaz |
| Çoklu çocuk desteği yok | Mevcut mimari tek ebeveyn — tek çocuk ilişkisini destekler |

---
