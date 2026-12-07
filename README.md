# WA by Nambinintsoa

App Android tsotra: WhatsApp Web ao anaty WebView + archive hors ligne
(hafatra, sary, video, audio, doc) voatahiry ao anaty finday.

## Fampiasana
1. Mandefasa ny rakitra rehetra ao amin'ny repo GitHub (branche `main`).
2. Tab **Actions** > "Build APK" > rehefa vita, alao ny artifact `WA-by-Nambinintsoa`
   (na manaova tag `v1.0` mba hisy APK ao amin'ny **Releases**).
3. Apetraho ny APK (avela ny "install unknown apps").
4. Sokafy, ary scan-o ny QR amin'ny finday hafa mbola mampiasa WhatsApp.

## Fomba fiasa
- `MainActivity`: WebView mamoha web.whatsapp.com (UA desktop).
- `assets/inject.js`: mamaky ny chat efa misokatra, mitahiry ny hafatra sy ny media
  izay efa voaloa eo amin'ny pejy.
- `ArchiveView`: mamaky ny SQLite + rakitra media, hors ligne tanteraka.
  Miseho ho azy rehefa tsy misy internet, ary miverina ho azy any amin'ny WhatsApp Web rehefa misy.

## Fetra
- Ny hafatra/media nosokafana (ary voaloa) ihany no voatahiry. Ny video sy doc dia
  tsy maintsy tsindrina mba ho voaloa.
- Miankina amin'ny DOM-n'ny WhatsApp Web ny `inject.js`; tsy maintsy ahitsy raha miova.
- Tsy voafafa ny hafatra ao amin'ny archive rehefa voafafa ao amin'ny WhatsApp.
- Tsy voaaro (chiffrement/PIN) ny archive: ampio raha ilaina.
- Fampiasana manokana ihany. Aza zaraina ampahibemaso ho "WhatsApp" na mampiasa ny
  logo/marika-ny.
- Ovay ao amin'ny `res/values/strings.xml` ny anarana sy ny splash.

## Actualisation
- **WhatsApp Web**: tariho midina ny ankamantatra avy eo an-tampon'ny efijery (ambony 120 dp) mba hamerenana azy.
- **Archive hors ligne**: tariho midina ny lisitra mba hamaky indray ny data.
- Ny lisitry ny chat rehetra (tsy ny nosokafana ihany) dia angonin'ny app ho azy rehefa misokatra ny WhatsApp Web.
- Ny contact ao anaty finday izay tsy mbola nanana chat dia tsy miseho ao amin'ny WhatsApp Web.

## Signature raikitra
Ny `app/release.jks` (ao anaty repo) no mampiasa ny build, ka mitovy foana ny signature
ary azo "update" ny app tsy mila esorina. Tsy ilaina ny GitHub Secrets.
Fanamarihana: satria ao anaty repo ny key, tsara kokoa raha mamorona keystore manokana
ianao ary mamindra azy ho GitHub Secrets rehefa mizara ampahibemaso ny app.

## Fitahirizana ny media
Ny sary, video, audio ary doc voatahiry dia alefa ho azy any amin'ny dossier "WA by Nambinintsoa":
- Sary: Pictures (hita ao amin'ny Galerie)
- Video: Movies
- Audio: Music
- Doc: Download (Téléchargements)
Ny media efa voatahiry teo aloha dia alefa indray mandeha amin'ny fanokafana voalohany.
