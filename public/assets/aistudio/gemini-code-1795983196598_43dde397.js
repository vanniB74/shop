// Esempio di caricamento e filtro reattivo offline-first
import gdoDataset from './gdo_italia_webapp.json';

function filtraPuntiVendita({ regione, provincia, formato }) {
  return gdoDataset.data.filter(item => 
    (!regione || item.regione === regione) &&
    (!provincia || item.provincia === provincia) &&
    (!formato || item.formato === formato)
  );
}