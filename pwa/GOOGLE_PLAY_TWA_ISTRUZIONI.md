# Guida alla Pubblicazione su Google Play — Carrello Giusto
Webmaster, Sviluppatore e Proprietario dei Diritti: **Giovanni Burdi** (`gianniburdi@gmail.com`)

Questa guida descrive sia la distribuzione diretta dell'app Android nativa sia la procedura **Trusted Web Activity (TWA)** basata su `pwa/manifest.json`.

## 1. Requisiti Web PWA (per TWA)
1. Pubblica la web app su HTTPS (es. `https://carrellogiusto.it/`) con `manifest.json` nella root (`/manifest.json`) e un `service-worker.js` attivo.
2. Collega il manifest nell'`index.html`:
   - `<link rel="manifest" href="/manifest.json" />`
   - `<meta name="theme-color" content="#0F5132" />`
3. Fornisci le icone `192x192` e `512x512` (`any` e `maskable`).

## 2. Generazione Wrapper Android con Bubblewrap CLI
```bash
npm install -g @bubblewrap/cli
bubblewrap init --manifest=https://carrellogiusto.it/manifest.json
bubblewrap build
```

## 3. Digital Asset Links (`/.well-known/assetlinks.json`)
Pubblica su HTTPS il file `assetlinks.json` con il `package_name` e l'impronta `sha256_cert_fingerprints` fornita da **Google Play App Signing**:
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

## 4. Caricamento su Google Play Console
1. Genera il bundle `.aab` firmato (dal menu esportazione del progetto Android oppure da `bubblewrap build`).
2. Imposta il nome app **Carrello Giusto** (15 caratteri, conforme ai limiti Google Play), inserisci l'email sviluppatore `gianniburdi@gmail.com` e l'informativa sulla privacy.
3. Carica il bundle `.aab` in Play Console (Test interno / Produzione) e pubblica.

© 2026 Giovanni Burdi — Tutti i diritti riservati.
