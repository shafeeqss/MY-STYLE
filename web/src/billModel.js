export function round2(value) {
  return Math.round((Number(value) || 0) * 100) / 100;
}

export function formatMoney(value) {
  return round2(value).toFixed(2);
}

export function todayBillDate() {
  const now = new Date();
  const dd = String(now.getDate()).padStart(2, '0');
  const mm = String(now.getMonth() + 1).padStart(2, '0');
  const yyyy = now.getFullYear();
  return `${dd}/${mm}/${yyyy}`;
}

export function nowBillTime() {
  const now = new Date();
  const hh = String(now.getHours()).padStart(2, '0');
  const mm = String(now.getMinutes()).padStart(2, '0');
  return `${hh}:${mm}`;
}

export function getPayableAmount(bill) {
  return bill?.paymentMethod === 'GPay' ? Number(bill.cardValue) || 0 : Number(bill?.netValue) || 0;
}

export function recalculateBillItems(
  items,
  { targetDiscount = null, targetPayableAmount = null } = {}
) {
  if (!Array.isArray(items) || items.length === 0) {
    const disc = round2(Math.max(0, targetDiscount ?? 0));
    const payable = round2(Math.max(0, targetPayableAmount ?? 0));
    return { items: [], basicValue: 0, discount: disc, payableAmount: payable };
  }

  const basic = round2(
    items.reduce((sum, it) => sum + round2((Number(it.mrp) || 0) * Math.max(0, Number(it.qty) || 0)), 0)
  );
  const rawDisc =
    targetPayableAmount !== null
      ? round2(basic - Math.max(0, Number(targetPayableAmount) || 0))
      : targetDiscount !== null
      ? round2(Math.max(0, Number(targetDiscount) || 0))
      : round2(items.reduce((sum, it) => sum + (Number(it.disc) || 0), 0));
  const safeDiscount = basic > 0 ? Math.min(Math.max(0, rawDisc), basic) : 0;
  const safePayable = round2(Math.max(0, basic - safeDiscount));

  if (basic <= 0) {
    return {
      items: items.map((it) => ({ ...it, disc: 0, amount: 0 })),
      basicValue: 0,
      discount: 0,
      payableAmount: 0,
    };
  }

  let allocated = 0;
  let lastNonZeroIndex = -1;
  items.forEach((it, idx) => {
    const lb = round2((Number(it.mrp) || 0) * Math.max(0, Number(it.qty) || 0));
    if (lb > 0) lastNonZeroIndex = idx;
  });
  if (lastNonZeroIndex < 0) lastNonZeroIndex = items.length - 1;

  const updated = items.map((it, idx) => {
    const lb = round2((Number(it.mrp) || 0) * Math.max(0, Number(it.qty) || 0));
    let itemDisc = 0;
    if (idx === lastNonZeroIndex) {
      itemDisc = round2(safeDiscount - allocated);
    } else {
      itemDisc = round2(safeDiscount * (lb / basic));
      allocated = round2(allocated + itemDisc);
    }
    const itemAmt = round2(lb - itemDisc);
    return { ...it, disc: itemDisc, amount: itemAmt };
  });

  return { items: updated, basicValue: basic, discount: safeDiscount, payableAmount: safePayable };
}

export function createDefaultBill() {
  const baseItems = [
    { id: 'bill_item_1', particulars: 'HAWAI', size: '2', qty: 1, mrp: 429.0 },
    { id: 'bill_item_2', particulars: 'HAWAI', size: '2', qty: 1, mrp: 200.0 },
  ];
  const recalc = recalculateBillItems(baseItems, { targetDiscount: 49.0 });
  return {
    id: `bill_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`,
    bNo: '/CM5396',
    gstin: '',
    date: todayBillDate(),
    time: nowBillTime(),
    mobile: '',
    items: recalc.items,
    basicValue: recalc.basicValue,
    discount: recalc.discount,
    netValue: recalc.payableAmount,
    cardValue: 560.0,
    paymentMethod: 'Cash',
    imageBase64: '',
    createdAt: Date.now(),
    updatedAt: Date.now(),
  };
}
