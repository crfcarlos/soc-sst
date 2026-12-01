export function formatDate(isoDate) {
  if (!isoDate) return '—';
  const [year, month, day] = String(isoDate).split('-');
  if (!year || !month || !day) return String(isoDate);
  return `${day}/${month}/${year}`;
}

export function formatDateTime(isoDateTime) {
  if (!isoDateTime) return '—';
  // Normaliza nanossegundos do LocalDateTime do Java (9 dígitos) para milissegundos (3 dígitos)
  const normalized = String(isoDateTime).replace(/(\.\d{3})\d+/, '$1');
  const parsed = new Date(normalized);
  if (Number.isNaN(parsed.getTime())) return String(isoDateTime);
  return new Intl.DateTimeFormat('pt-BR', {
    dateStyle: 'short',
    timeStyle: 'medium'
  }).format(parsed);
}

/**
 * Resolve o rótulo legível de um EPI a partir da lista real carregada do MySQL (GET /api/epis).
 */
export function resolveEpiLabel(epiId, episLista = []) {
  if (!epiId) return '—';
  const found = Array.isArray(episLista)
    ? episLista.find((item) => item.id === epiId)
    : null;
  return found ? `${found.codigo} — ${found.descricao} (${found.ca})` : String(epiId);
}
