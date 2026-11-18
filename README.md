# FlowPhone – saját tárcsázó Androidra

Saját telefonalkalmazás a Google Telefon helyett. Kinézetében és működésében a **Samsung One UI tárcsázót** követi.
Kotlin + Jetpack Compose, minimum Android 10 (API 29).

## Funkciók (v0.1)

- **Billentyűzet**: Samsung-szerű lapos számbillentyűk betűkkel, DTMF hang és rezgés,
  névjegy-javaslat gépelés közben, „Hozzáadás a névjegyekhez”,
  üres mezőnél a zöld gomb behozza az utolsó tárcsázott számot,
  hosszú nyomás: `0` → `+`, törlés gomb → teljes törlés.
- **Előzmények**: napok szerint csoportosítva (Ma / Tegnap / dátum), One UI-kártyák,
  bejövő / kimenő / nem fogadott ikonok, sorra koppintva: Hívás, Üzenet, Mentés, Törlés.
- **Névjegyek**: ABC-betűk szerinti csoportok, keresés névre és számra, kibontva Hívás / Üzenet / Adatok.
- **Hívásképernyő**: bejövő hívásnál Samsung-szerű elhúzható zöld/piros gomb;
  aktív hívásnál hangszóró, némítás, billentyűzet (DTMF), tartás, Bluetooth, hívás hozzáadása, bontás;
  hívásidő-számláló, közelségérzékelő (fülhöz tartva sötét kijelző).
- **Értesítések**: teljes képernyős bejövő hívás (zárolt képernyőn is), Fogadás / Elutasítás / Bontás gombokkal.
- **Kedvencek**: a csillagozott névjegyek a Névjegyek lap tetején, lista vagy ikonos rács nézetben, átrendezhetők; érintésre hívás / üzenet / adatok.
- **Elhúzás**: listasoron jobbra húzva hívás, balra húzva üzenet.
- **Névjegykezelés az appon belül**: adatlap, új névjegy, szerkesztés (kép, több szám/e-mail, cég, cím, születésnap, megjegyzés), törlés.
- **Névjegyképek** mindenhol; a hívásképernyőn ikon / kis kép / nagy kép / teljes képernyő / félképernyős átmenetes.
- **Indításkor megnyíló lap** választható (vagy az utoljára használt).
- **Színséma** (7 szín + háttérkép szerinti), **alapértelmezett kép** kép nélküli névjegyekhez (kezdőbetű / ikon / saját kép).
- **Beállítások** (⋮ menü): téma (rendszer / világos / sötét), alsó navigáció (szöveg / ikonok / ikon + szöveg),
  lapváltási animáció (nincs / csúsztatás / áttűnés), kedvencek megjelenítése és nézete.

## Telepítés

1. GitHub → **Actions** → legutóbbi „Build APK” futás → **flowphone-debug** artifact letöltése.
   Kiadott verziók APK-ja: **Releases**. Új release: emeld a `versionName`-et, frissítsd a `RELEASE_NOTES.md`-t, és a commit üzenetébe írd: `[release]`.
2. Telepítsd a telefonra (ismeretlen forrás engedélyezése szükséges).
3. Első indításkor fogadd el, hogy ez legyen az **alapértelmezett telefonalkalmazás**, majd add meg az engedélyeket.

Visszaállítás: Beállítások → Alkalmazások → Alapértelmezett alkalmazások → Telefonalkalmazás.

## Fejlesztés

```bash
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/
./gradlew installDebug         # USB-n csatlakoztatott telefonra
```

Android Studio-ban egyszerűen nyisd meg a mappát.

## Felépítés

```
app/src/main/java/hu/zsphone/dialer/  (csomagnév változatlan)
├── MainActivity.kt            # fülek: Billentyűzet / Előzmények / Névjegyek, alapértelmezett tárcsázó kérése
├── InCallActivity.kt          # hívás közbeni képernyő, közelségérzékelő
├── telecom/
│   ├── CallService.kt         # InCallService – a rendszer ide adja a hívásokat
│   ├── CallManager.kt         # hívásállapot (StateFlow) + műveletek
│   ├── CallNotifications.kt   # bejövő/folyamatban lévő hívás értesítés + gombok
│   └── CallActions.kt         # hívás indítása, SMS, névjegy
├── data/Repositories.kt       # hívásnapló és névjegyek lekérdezése
└── ui/
    ├── theme/Theme.kt         # One UI színek
    ├── Components.kt          # avatar, csoportos kártya, nagy címsor
    └── screens/               # Keypad, Recents, Contacts, InCall
```

## Tervek

- [ ] Konferenciahívás, hívásváltás két hívás között
- [ ] Gyorstárcsázás (hosszú nyomás 2–9)
- [ ] Hívásblokkolás (CallScreeningService)
- [ ] Hívásfelvétel (Samsungon rendszerjogosultság kell hozzá)
- [ ] Összecsukódó nagy címsor görgetéskor, One UI animációk
- [ ] Saját aláíró kulcs a release buildhez
