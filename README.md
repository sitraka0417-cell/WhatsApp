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

## Signature raikitra (ilaina mba tsy hovonoina ny app rehefa manao update)
Mamoròna keystore indray mandeha (ao amin'ny Termux):

    pkg install -y openjdk-17
    keytool -genkeypair -v -keystore ~/release.jks -alias wa -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 ~/release.jks > ~/release.b64

Ao amin'ny GitHub: repo > Settings > Secrets and variables > Actions > New repository secret:
- `KEYSTORE_BASE64` = ny atin'ny `~/release.b64`
- `KEYSTORE_PASSWORD` = ny teny miafina nomena tamin'ny keytool
- `KEY_ALIAS` = `wa`
- `KEY_PASSWORD` = ny teny miafina ny key (mitovy amin'ny KEYSTORE_PASSWORD raha tsy niova)

**Tehirizo tsara ny `release.jks`** (backup): raha very izy dia tsy azo "update" intsony ny app.
