// Genera un link diretto ai volantini locali filtrati per città e insegna
function getLocalFlyerUrl(citta, slugInsegna) {
  const citySlug = citta.toLowerCase().replace(/\s+/g, '-').replace(/'/g, '');
  return `https://www.doveconviene.it/${citySlug}/${slugInsegna}`;
}