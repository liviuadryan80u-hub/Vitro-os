# VitroOS — Liquid Glass Android Launcher

Launcher Android modern cu efect **Liquid Glass** adaptiv zi/noapte, 7 teme zilnice personalizabile, widgeturi interactive cu notificări în timp real, suport pentru pachete de iconițe, gesturi avansate, seif privat cu securitate biometrică, sortare inteligentă hibridă (**euristici locale + Gemini AI**) și backup automat în cloud (**Google Sign-In + Cloud Firestore**).

## Funcționalități principale

- **Liquid Glass adaptiv zi/noapte** — reflexii translucide cu mod **Fluid** (120Hz) și mod **ECO** (consum redus de baterie)
- **7 teme zilnice automate** (Luni–Duminică) + fundal personalizat prin **Android Photo Picker**
- **Pachete de iconițe** — descoperire automată ADW / Nova / Lawnchair + 4 stiluri integrate (*Liquid Glass*, *Frosted Mono*, *Vivid Squircle*, *Minimal Outline*)
- **Sortare inteligentă & Widgeturi AI** — euristici locale offline + foldere și recomandări generate cu **Gemini AI** (Firebase AI Logic)
- **Căutare globală ultra-rapidă** — filtrare instantanee, calculator inline (ex. `24*7`) și căutare web
- **Seif Privat biometric** — ascunderea și blocarea aplicațiilor cu amprentă, recunoaștere facială sau fallback PIN/model
- **Notificări live în timp real** — `NotificationListenerService` cu widget dedicat și badge-uri pe iconițe
- **Backup automat în cloud** — sincronizare izolată per utilizator prin **Google Sign-In** și **Cloud Firestore**

## Gesturi implicite

| Gest | Acțiune |
| :--- | :--- |
| Glisare în sus | Deschide sertarul de aplicații |
| Glisare în jos | Căutare globală |
| Dublă atingere | Comutare Zi / Noapte / Adaptiv |
| Ciupire ecran | Setări & Teme zilnice |
| Glisare cu 2 degete în sus | Seif Privat (biometric) |

## Compilare APK

```bash
./gradlew :app:assembleDebug
```

APK-ul rezultat va fi disponibil în:
`app/build/outputs/apk/debug/app-debug.apk`

## Configurare pe Samsung Galaxy S24 Ultra (One UI)

1. Instalează APK-ul (dacă este blocat, dezactivează temporar *Setări → Securitate și confidențialitate → Auto Blocker*, apoi reactivează-l).
2. Setează ca launcher implicit: *Setări → Aplicații → Alege aplicațiile implicite → Aplicația pentru ecranul de pornire → **VitroOS***.
3. Pentru notificări live și statistici de utilizare (Android 14+): *Setări → Aplicații → VitroOS → meniul ⋮ → Permite setările restricționate*, apoi activează-le din **VitroOS → Setări → Sistem & Cloud**.

## Secrete GitHub Actions (APK complet funcțional)

Pentru ca APK-ul compilat automat de workflow-ul **Build Android APK** să includă **Google Sign-In**, **Cloud Firestore** și **Gemini AI**, adaugă în GitHub (*Settings → Secrets and variables → Actions → New repository secret*):

| Nume secret | De unde îl copiezi (editorul AI Studio) |
| :--- | :--- |
| `GOOGLE_SERVICES_JSON` | Întregul conținut din `app/google-services.json` (acceptă JSON simplu sau Base64) |
| `DEBUG_KEYSTORE_BASE64` | Întregul conținut din `debug.keystore.base64` |

După salvarea ambelor secrete, intră la **Actions → Build Android APK → Run workflow**. În pagina **Summary** a rulării vei vedea confirmarea că atât configurația Firebase, cât și cheia de semnare sunt valide și gata pentru instalare.

