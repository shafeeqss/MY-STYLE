import { formatMoney, getPayableAmount } from './billModel';
import billLogoUrl from './assets/my_style_bill_logo.png';

const CANVAS_WIDTH = 1080;
let cachedLogoImg = null;
let logoLoadPromise = null;

export function ensureBillLogoLoaded() {
  if (cachedLogoImg && cachedLogoImg.complete && cachedLogoImg.naturalWidth > 0) {
    return Promise.resolve(cachedLogoImg);
  }
  if (!logoLoadPromise) {
    logoLoadPromise = new Promise((resolve) => {
      const img = new Image();
      img.onload = () => {
        cachedLogoImg = img;
        resolve(img);
      };
      img.onerror = () => resolve(null);
      img.src = billLogoUrl;
    });
  }
  return logoLoadPromise;
}

ensureBillLogoLoaded();

export function buildBarcodePattern(value) {
  const seed = (value || '/CM5396').trim() || '/CM5396';
  const pattern = [2, 1, 1, 2, 1, 2];
  for (let i = 0; i < seed.length; i += 1) {
    const code = seed.charCodeAt(i);
    pattern.push(
      (code % 3) + 1,
      (Math.floor(code / 3) % 2) + 1,
      (Math.floor(code / 7) % 3) + 1,
      (Math.floor(code / 11) % 2) + 1,
      (Math.floor(code / 17) % 2) + 1,
      1
    );
  }
  pattern.push(2, 1, 1, 1, 2);
  return pattern;
}

export function renderBillCanvas(bill) {
  const items = bill.items || [];
  const headerHeight = 470;
  const metaHeight = 164;
  const tableHeaderHeight = 70;
  const rowHeight = 62;
  const itemsHeight = Math.max(1, items.length) * rowHeight + 24;
  const totalsHeight = 315;
  const barcodeAndFooterHeight = 440;

  const totalHeight = Math.max(
    1480,
    Math.round(
      headerHeight +
        metaHeight +
        tableHeaderHeight +
        itemsHeight +
        totalsHeight +
        barcodeAndFooterHeight
    )
  );

  const canvas = document.createElement('canvas');
  canvas.width = CANVAS_WIDTH;
  canvas.height = totalHeight;
  const ctx = canvas.getContext('2d');

  ctx.fillStyle = '#FFFFFF';
  ctx.fillRect(0, 0, CANVAS_WIDTH, totalHeight);
  ctx.strokeStyle = '#E5E5E5';
  ctx.lineWidth = 2;
  ctx.strokeRect(14, 14, CANVAS_WIDTH - 28, totalHeight - 28);

  const leftPad = 56;
  const rightPad = CANVAS_WIDTH - 56;

  // 1. Attached B&W "my style" logo centered at top
  const cx = CANVAS_WIDTH / 2;
  const logoImg = cachedLogoImg;
  if (logoImg && logoImg.naturalWidth > 0) {
    const targetW = 560;
    const targetH = Math.min(210, targetW * (logoImg.naturalHeight / logoImg.naturalWidth));
    ctx.drawImage(logoImg, cx - targetW / 2, 44, targetW, targetH);
  }

  ctx.font = '400 33px Georgia, serif';
  ctx.fillStyle = '#222222';
  ctx.fillText('M U L T I B R A N D   F O O T W E A R', cx, 294);

  ctx.strokeStyle = '#444444';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(leftPad, 344);
  ctx.lineTo(cx - 195, 344);
  ctx.moveTo(cx + 195, 344);
  ctx.lineTo(rightPad, 344);
  ctx.stroke();

  ctx.font = '700 36px "Plus Jakarta Sans", Arial, sans-serif';
  ctx.fillStyle = '#111111';
  ctx.fillText('*** Cash Memo***', cx, 356);

  ctx.font = '700 31px "Plus Jakarta Sans", Arial, sans-serif';
  ctx.fillText('No : 73, Udumalai Road, Pollachi-642001', cx, 424);

  // 2. Metadata
  let y = 486;
  ctx.font = '400 29px "Plus Jakarta Sans", Arial, sans-serif';
  ctx.textAlign = 'left';
  ctx.fillText(`BNo : ${bill.bNo || '/CM5396'}`, leftPad, y);
  ctx.textAlign = 'right';
  ctx.fillText(bill.gstin ? `GSTIN - ${bill.gstin}` : 'GSTIN -', rightPad, y);

  y += 50;
  ctx.textAlign = 'left';
  ctx.fillText(`Date : ${bill.date || ''}`, leftPad, y);
  ctx.textAlign = 'right';
  ctx.fillText(`Time : ${bill.time || ''}`, rightPad, y);

  y += 50;
  ctx.textAlign = 'left';
  ctx.fillText(bill.mobile ? `Mobile : ${bill.mobile}` : 'Mobile :', leftPad, y);

  // 3. Item Table Header
  y += 40;
  ctx.strokeStyle = '#111111';
  ctx.lineWidth = 2.5;
  ctx.beginPath();
  ctx.moveTo(leftPad, y);
  ctx.lineTo(rightPad, y);
  ctx.stroke();

  y += 44;
  const colSNo = leftPad + 6;
  const colItem = leftPad + 98;
  const colSm = leftPad + 430;
  const colQty = leftPad + 528;
  const colMrp = rightPad - 245;
  const colDisc = rightPad - 132;
  const colAmt = rightPad - 4;

  ctx.font = '700 27px "Plus Jakarta Sans", Arial, sans-serif';
  ctx.textAlign = 'left';
  ctx.fillText('S.No', colSNo, y);
  ctx.fillText('Item Particulars', colItem, y);
  ctx.textAlign = 'center';
  ctx.fillText('Sm', colSm, y);
  ctx.fillText('Qty', colQty, y);
  ctx.textAlign = 'right';
  ctx.fillText('Mrp', colMrp, y);
  ctx.fillText('Disc', colDisc, y);
  ctx.fillText('Amount', colAmt, y);

  y += 22;
  ctx.beginPath();
  ctx.moveTo(leftPad, y);
  ctx.lineTo(rightPad, y);
  ctx.stroke();

  // 4. Rows
  y += 46;
  ctx.font = '400 27px "Plus Jakarta Sans", Arial, sans-serif';
  if (items.length === 0) {
    ctx.textAlign = 'center';
    ctx.fillText('No items', cx, y);
    y += rowHeight;
  } else {
    items.forEach((item, idx) => {
      ctx.textAlign = 'left';
      ctx.fillText(String(idx + 1), colSNo + 14, y);
      const title =
        (item.particulars || '').length > 18
          ? `${item.particulars.slice(0, 17)}…`
          : item.particulars || '';
      ctx.fillText(title, colItem, y);
      ctx.textAlign = 'center';
      ctx.fillText(item.size || '-', colSm, y);
      ctx.fillText(String(item.qty || 0), colQty, y);
      ctx.textAlign = 'right';
      ctx.fillText(formatMoney(item.mrp), colMrp, y);
      ctx.fillText(formatMoney(item.disc), colDisc, y);
      ctx.fillText(formatMoney(item.amount), colAmt, y);
      y += rowHeight;
    });
  }

  // 5. Total + Double Line
  y += 6;
  ctx.beginPath();
  ctx.moveTo(leftPad, y);
  ctx.lineTo(rightPad, y);
  ctx.stroke();

  const totalQty = items.reduce((s, it) => s + Math.max(0, Number(it.qty) || 0), 0);
  y += 48;
  ctx.font = '700 35px "Plus Jakarta Sans", Arial, sans-serif';
  ctx.textAlign = 'left';
  ctx.fillText('Total :', leftPad, y);
  ctx.textAlign = 'center';
  ctx.fillText(String(totalQty), colQty, y);
  ctx.textAlign = 'right';
  ctx.fillText(formatMoney(getPayableAmount(bill)), colAmt, y);

  y += 24;
  ctx.lineWidth = 2.2;
  ctx.beginPath();
  ctx.moveTo(leftPad, y);
  ctx.lineTo(rightPad, y);
  ctx.moveTo(leftPad, y + 6);
  ctx.lineTo(rightPad, y + 6);
  ctx.stroke();

  // 6. Centered Summary Values (Only active Cash->Net Value OR GPay->Card Value; no Payment line)
  const isGPay = bill.paymentMethod === 'GPay';

  y += 58;
  ctx.textAlign = 'center';
  ctx.font = '700 31px "Plus Jakarta Sans", Arial, sans-serif';
  ctx.fillText(`Basic Value : ${formatMoney(bill.basicValue)}`, cx, y);

  y += 50;
  ctx.fillText(`Discount : ${formatMoney(bill.discount)}`, cx, y);

  y += 60;
  ctx.font = '700 42px "Plus Jakarta Sans", Arial, sans-serif';
  if (isGPay) {
    ctx.fillText(`Card Value : ${formatMoney(bill.cardValue)}`, cx, y);
  } else {
    ctx.fillText(`Net Value : ${formatMoney(bill.netValue)}`, cx, y);
  }

  y += 34;
  ctx.strokeStyle = '#333333';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(leftPad, y);
  ctx.lineTo(rightPad, y);
  ctx.stroke();

  // 7. Barcode + BNo
  y += 28;
  const pattern = buildBarcodePattern(bill.bNo);
  const totalUnits = pattern.reduce((a, b) => a + b, 0) || 1;
  const barW = 410;
  const barH = 128;
  const unitW = barW / totalUnits;
  let bx = cx - barW / 2;
  ctx.fillStyle = '#0A0A0A';
  pattern.forEach((u, idx) => {
    const w = u * unitW;
    if (idx % 2 === 0) {
      ctx.fillRect(bx, y, w, barH);
    }
    bx += w;
  });

  y += 176;
  ctx.textAlign = 'center';
  ctx.font = '700 42px "Plus Jakarta Sans", Arial, sans-serif';
  ctx.fillStyle = '#111111';
  ctx.fillText(bill.bNo || '/CM5396', cx, y);

  // 8. Footer Terms
  y += 54;
  ctx.font = '700 25px "Plus Jakarta Sans", Arial, sans-serif';
  ctx.fillStyle = '#1A1A1A';
  ctx.fillText('*No Exchange on Discount Items *No Warranty for', cx, y);
  y += 34;
  ctx.fillText('Discount Items*', cx, y);
  y += 36;
  ctx.fillText('*Warranty Must Be Claimed at the Shop with Bill', cx, y);
  y += 36;
  ctx.fillText('* No Cash Refund', cx, y);

  return canvas;
}

export async function renderBillPngBlob(bill) {
  await ensureBillLogoLoaded();
  const canvas = renderBillCanvas(bill);
  return new Promise((resolve) => {
    canvas.toBlob((blob) => resolve(blob), 'image/png', 1.0);
  });
}

export function renderBillFirestoreBase64(bill) {
  const fullCanvas = renderBillCanvas(bill);
  for (const width of [720, 560, 440]) {
    const height = Math.max(1, Math.round(fullCanvas.height * (width / fullCanvas.width)));
    const scaled = document.createElement('canvas');
    scaled.width = width;
    scaled.height = height;
    scaled.getContext('2d').drawImage(fullCanvas, 0, 0, width, height);
    const dataUrl = scaled.toDataURL('image/png');
    const raw = dataUrl.split(',')[1] || '';
    if (raw.length <= 680000) return raw;
  }
  const compact = document.createElement('canvas');
  compact.width = 600;
  compact.height = Math.max(1, Math.round(fullCanvas.height * (600 / fullCanvas.width)));
  compact.getContext('2d').drawImage(fullCanvas, 0, 0, compact.width, compact.height);
  return (compact.toDataURL('image/jpeg', 0.86).split(',')[1] || '');
}
