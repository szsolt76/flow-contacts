# FlowContacts – alternatív ikonok

Nyolc ikonváltozat Android **adaptív ikonként** (külön háttér- és előtérréteg, 108×108 dp vászon,
a jel a 66 dp-s biztonsági zónán belül). Még nincsenek beépítve az appba.

| Mappa | Változat |
|---|---|
| `klasszikus/` | Klasszikus (a mostani) |
| `szinatmenet/` | Színátmenet |
| `flow/` | Flow hullám |
| `3d/` | 3D (domború jel árnyékkal) |
| `uveg/` | Üveg (Liquid Glass) |
| `sotet/` | Sötét |
| `vilagos/` | Világos (körvonalas jel) |
| `neon/` | Neon |

Minden mappában:
- `ic_launcher_background.xml`, `ic_launcher_foreground.xml` – közvetlenül beépíthető vektoros rétegek;
- `icon.svg` – a teljes ikon SVG-ben (pl. Play Áruház-képhez).

Előnézet: `alternativ_ikonok.png` (kerekített négyzet), `alternativ_ikonok_kor.png` (kör),
`kezdokepernyo_proba.png` (sötét háttérképen). A `generator.py` újragenerálja az összes változatot
mindhárom apphoz (FlowPhone, FlowMessage, FlowContacts).

## Beépítés később
Választható ikonként: minden változat egy-egy `<activity-alias>` lesz a manifestben a saját
`@mipmap/ic_launcher_<változat>` ikonjával, és a beállításokban a `PackageManager.setComponentEnabledSetting`
kapcsolja, melyik alias látszik az indítóban.
