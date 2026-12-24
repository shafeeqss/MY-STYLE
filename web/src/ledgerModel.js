export const KHARCHA_ICONS = [
  { key: 'load', label: 'Load' },
  { key: 'offer', label: 'Offer' },
  { key: 'tea', label: 'Tea' },
  { key: 'id', label: 'I-D' },
  { key: 'other', label: 'Expense' },
];

export function todayKey() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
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

export function createInitialSampleLedger(dateKey = todayKey()) {
  return {
    dateKey,
    displayDate: formatDisplayDate(dateKey),
    salesmanName: 'Salesman Name',
    joinTime: '09:30 AM',
    count500: 1,
    count200: 1,
    count100: 1,
    count50: 1,
    count20: 1,
    count10: 1,
    coinAmount: 10,
    otherAmount: 100,
    kharchaItems: [
      { id: 'load', title: 'Load', amount: 50, iconType: 'load' },
      { id: 'offer', title: 'Offer', amount: 30, iconType: 'offer' },
      { id: 'tea', title: 'Tea', amount: 20, iconType: 'tea' },
      { id: 'id', title: 'I-D', amount: 3400, iconType: 'id' },
    ],
    imageBase64: '',
    updatedAt: Date.now(),
  };
}

export function createEmptyLedger(
  dateKey,
  salesmanName = 'Salesman Name',
  joinTime = '09:30 AM'
) {
  return {
    dateKey,
    displayDate: formatDisplayDate(dateKey),
    salesmanName,
    joinTime,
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
  const payload = {
    dateKey: ledger.dateKey,
    displayDate: ledger.displayDate || formatDisplayDate(ledger.dateKey),
    salesmanName: ledger.salesmanName || 'Salesman Name',
    joinTime: ledger.joinTime || '09:30 AM',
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
  if (ledger.imageBase64) {
    payload.imageBase64 = ledger.imageBase64;
  }
  return payload;
}

export function docToLedger(docId, data) {
  const dateKey = data.dateKey || docId;
  return {
    dateKey,
    displayDate: data.displayDate || formatDisplayDate(dateKey),
    salesmanName: data.salesmanName || 'Salesman Name',
    joinTime: data.joinTime || '09:30 AM',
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
