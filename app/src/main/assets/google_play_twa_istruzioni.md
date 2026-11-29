# Guida alla Pubblicazione su Google Play — Carrello Giusto
Webmaster, Sviluppatore e Proprietario dei Diritti: **Giovanni Burdi** (`gianniburdi@gmail.com`)

Questa app Android nativa (`com.aistudio.carrellogiusto.gbxkpw`) è già pronta per generare un Android App Bundle (`.aab`) firmato da caricare su Google Play Console. Se desideri inoltre distribuire la versione Web PWA tramite **Trusted Web Activity (TWA)**, segui questi passaggi con `manifest.json`:

## 1. Requisiti Web PWA (per TWA)
1. Pubblica la web app su HTTPS (es. `https://carrellogiusto.it/`) con `manifest.json` nella root (`/manifest.json`) e un `service-worker.js` registrato che gestisca la cache offline.
2. Verifica i metadati nel tag `<head>` di `index.html`:
   - `<link rel="manifest" href="/manifest.json" />`
   - `<meta name="theme-color" content="#0F5132" />`
   - `<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover" />`
3. Assicurati che le icone `192x192` e `512x512` (sia `any` che `maskable`) siano raggiungibili senza redirect.

## 2. Generazione del Pacchetto Android con Bubblewrap (TWA)
```bash
npm install -g @bubblewrap/cli
bubblewrap init --manifest=https://carrellogiusto.it/manifest.json
bubblewrap build
```
Durante `bubblewrap init`, conferma:
- **Application ID**: `com.aistudio.carrellogiusto.gbxkpw` (o il tuo package definitivo)
- **Nome App**: `Carrello Giusto` (<= 30 caratteri, conforme alle norme Google Play)
- **Display mode**: `standalone`
- **Status bar / Theme color**: `#0F5132`

## 3. Verifica Digital Asset Links (Rimozione barra URL)
Per far aprire la TWA a schermo intero senza barra del browser:
1. Estrai l'impronta **SHA-256** del keystore di rilascio Play App Signing dalla Google Play Console (`Setup > App integrity`).
2. Pubblica il file JSON su `https://carrellogiusto.it/.well-known/assetlinks.json`:
```json
[{
  "relation": ["delegate_permission/common.handle_all_urls"],
  "target": {
    "namespace": "android_app",
    "package_name": "com.aistudio.carrellogiusto.gbxkpw",
    "sha256_cert_fingerprints": ["INSERISCI_QUI_SHA256_PLAY_CONSOLE"]
  }
}]
```

## 4. Pubblicazione su Google Play Console
1. Esporta il file **Android App Bundle (`.aab`)** firmato (dalla presente app nativa o da `bubblewrap build`).
2. Compila la scheda dello Store (titolo `Carrello Giusto`, informativa sulla privacy, email di contatto `gianniburdi@gmail.com`).
3. Carica l'`.aab` in **Test chiuso** o **Produzione** e invia per la revisione Google Play.

© 2026 Giovanni Burdi — Tutti i diritti riservati.
