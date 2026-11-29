# Carrello Giusto - sito statico (PWA)

Metamotore di volantini GDO: lista della spesa -> confronto tra insegne -> costo reale con carburante.
Nessun build, nessuna dipendenza: HTML + CSS + JavaScript (moduli ES) serviti come file statici.

## Struttura
- `index.html`, `privacy.html`, `manifest.json`, `service-worker.js`
- `css/app.css`, `js/app.js` (interfaccia), `js/calc.js` (calcoli puri, testati)
- `data/` - `demo_pivot_table.json` (SOLO dati demo Bari, fuori dal codice), `gdo_italia_webapp.json`, `volantini_gdo_italia_sources.json`
- `icons/` - icone 192/512 "any" e "maskable" ricavate dal logo
- `.well-known/assetlinks.json` - da completare per la TWA
- `tests/calc.test.mjs` - `node tests/calc.test.mjs`

## Pubblicare (Vercel o GitHub Pages con dominio proprio)
Il sito va servito dalla **radice del dominio** (percorsi assoluti `/css/...`, `/manifest.json`).
Vercel: importa la cartella come progetto "Other" senza build; `vercel.json` imposta gli header.

## Google Play (Trusted Web Activity)
1. Pubblica su HTTPS e verifica che `/manifest.json` e le icone si aprano senza redirect.
2. `npm i -g @bubblewrap/cli && bubblewrap init --manifest=https://TUODOMINIO/manifest.json`
3. Package id: `com.aistudio.carrellogiusto.gbxkpw` (o quello definitivo).
4. In Play Console (Setup > App integrity) copia lo SHA-256 e inseriscilo in `.well-known/assetlinks.json`.
5. Carica l'`.aab` e usa `https://TUODOMINIO/privacy.html` come informativa.

## Da sapere
- I prezzi e le distanze sono **dati demo** (banner visibile nell'app). Prima della produzione sostituisci `demo_pivot_table.json` con la base dati reale approvata dal Master (guardian G14).
- Consumo e prezzo carburante li inserisce l'utente: la fonte del prezzo e' ancora da definire.
- Non inclusi in questa versione: account/Firebase, abbonamento, Google Maps, estrazione AI dei PDF, pannello Master.
