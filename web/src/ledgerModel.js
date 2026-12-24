export const KHARCHA_ICONS = [
  { key: 'load', label: 'Load' },
  { key: 'offer', label: 'Offer' },
  { key: 'tea', label: 'Tea' },
  { key: 'id', label: 'I-D' },
  { key: 'other', label: 'Expense' },
];

export const DEFAULT_SALESMAN_ID = 'salesman_haleed';

export function todayKey() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function makeEntryKey(dateKey, salesmanId) {
  return `${dateKey}__${salesmanId}`;
}

export function formatDisplayDate(dateKey) {
  if (!dateKey) return '';
  const parts = dateKey.split('-');
  if (parts.length !== 3) return dateKey;
  const date = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
  if (Number.isNaN(date.getTime())) return dateKey;
  return date.toLocaleDateString('en-GB', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  });
}

export function createDefaultSalesman(dateKey = todayKey()) {
  return {
    id: DEFAULT_SALESMAN_ID,
    name: 'HALEED',
    defaultJoinTime: '11:28 AM',
    activeDateKey: dateKey,
    dayType: 'FULL',
    sortOrder: 0,
    createdAt: 1,
  };
}

export function computeTotals(ledger) {
  const totalCash =
    (Number(ledger.count500) || 0) * 500 +
    (Number(ledger.count200) || 0) * 200 +
    (Number(ledger.count100) || 0) * 100 +
    (Number(ledger.count50) || 0) * 50 +
    (Number(ledger.count20) || 0) * 20 +
    (Number(ledger.count10) || 0) * 10 +
    (Number(ledger.coinAmount) || 0) +
    (Number(ledger.otherAmount) || 0);

  const totalKharcha = (ledger.kharchaItems || []).reduce(
    (sum, item) => sum + (Number(item.amount) || 0),
    0
  );

  return {
    totalCash,
    totalKharcha,
    balance: totalCash - totalKharcha,
  };
}

export function createEmptyLedger(
  dateKey = todayKey(),
  salesmanId = DEFAULT_SALESMAN_ID,
  salesmanName = 'HALEED',
  joinTime = '11:28 AM',
  dayType = 'FULL'
) {
  return {
    entryKey: makeEntryKey(dateKey, salesmanId),
    dateKey,
    salesmanId,
    displayDate: formatDisplayDate(dateKey),
    salesmanName,
    joinTime,
    dayType,
    count500: 0,
    count200: 0,
    count100: 0,
    count50: 0,
    count20: 0,
    count10: 0,
    coinAmount: 0,
    otherAmount: 0,
    kharchaItems: [],
    imageBase64: '',
    updatedAt: Date.now(),
  };
}

export function ledgerToPayload(ledger) {
  const { totalCash, totalKharcha, balance } = computeTotals(ledger);
  return {
    entryKey: ledger.entryKey || makeEntryKey(ledger.dateKey, ledger.salesmanId || DEFAULT_SALESMAN_ID),
    dateKey: ledger.dateKey,
    salesmanId: ledger.salesmanId || DEFAULT_SALESMAN_ID,
    displayDate: ledger.displayDate || formatDisplayDate(ledger.dateKey),
    salesmanName: ledger.salesmanName || 'HALEED',
    joinTime: ledger.joinTime || '11:28 AM',
    dayType: ledger.dayType || 'FULL',
    count500: Number(ledger.count500) || 0,
    count200: Number(ledger.count200) || 0,
    count100: Number(ledger.count100) || 0,
    count50: Number(ledger.count50) || 0,
    count20: Number(ledger.count20) || 0,
    count10: Number(ledger.count10) || 0,
    coinAmount: Number(ledger.coinAmount) || 0,
    otherAmount: Number(ledger.otherAmount) || 0,
    kharchaItems: (ledger.kharchaItems || []).map((item) => ({
      id: item.id,
      title: item.title,
      amount: Number(item.amount) || 0,
      iconType: item.iconType || 'other',
    })),
    totalCash,
    totalKharcha,
    balance,
    updatedAt: ledger.updatedAt || Date.now(),
  };
}

export function docToLedger(docId, data) {
  const entryKey = data.entryKey || docId;
  const dateKey = data.dateKey || String(entryKey).split('__')[0] || todayKey();
  const salesmanId = data.salesmanId || String(entryKey).split('__')[1] || DEFAULT_SALESMAN_ID;
  return {
    entryKey,
    dateKey,
    salesmanId,
    displayDate: data.displayDate || formatDisplayDate(dateKey),
    salesmanName: data.salesmanName || 'HALEED',
    joinTime: data.joinTime || '11:28 AM',
    dayType: data.dayType === 'HALF' ? 'HALF' : 'FULL',
    count500: Number(data.count500) || 0,
    count200: Number(data.count200) || 0,
    count100: Number(data.count100) || 0,
    count50: Number(data.count50) || 0,
    count20: Number(data.count20) || 0,
    count10: Number(data.count10) || 0,
    coinAmount: Number(data.coinAmount) || 0,
    otherAmount: Number(data.otherAmount) || 0,
    kharchaItems: Array.isArray(data.kharchaItems) ? data.kharchaItems : [],
    imageBase64: data.imageBase64 || '',
    updatedAt: Number(data.updatedAt) || Date.now(),
  };
}
