# FlowContacts – névjegykezelő Androidra

A [FlowPhone](https://github.com/szsolt76/zs-phone) és a [FlowMessage](https://github.com/szsolt76/zs-message) testvérappja:
saját névjegykezelő **Samsung One UI** stílusban. Kotlin + Jetpack Compose, minimum Android 10 (API 29).

## Funkciók

- Névjegylista ABC-csoportokkal, gyorskeresés minden mezőben
- Kedvencek (rács / lista, átrendezés, műveletpanel)
- Adatlap, új névjegy, szerkesztés, törlés az appon belül
- Hívás, üzenet, e-mail; elhúzás a listán
- Más appok „Névjegy megtekintése / Hozzáadás” kérései ide is jöhetnek
- Gyorsfunkciók az app ikonján (hosszú nyomás)
- Téma, színséma, üveg-hatás, 120 Hz

## Telepítés

GitHub → **Releases** → legfrissebb `flowcontacts-vX.Y.Z.apk`. Az app állandó aláírókulccsal készül (`app/flowcontacts.jks`),
így az új verziók a régire telepíthetők. Új release: emeld a `versionName`-et, frissítsd a `RELEASE_NOTES.md`-t,
és a commit üzenetébe írd: `[release]`.

## Fejlesztés

```bash
./gradlew assembleDebug
```
