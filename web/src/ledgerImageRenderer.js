import { computeTotals, createEmptyLedger, todayKey } from './ledgerModel';

const CANVAS_WIDTH = 1080;

function drawRoundRect(ctx, x, y, w, h, r) {
  ctx.beginPath();
  ctx.roundRect(x, y, w, h, r);
}

function drawGlowDivider(ctx, y, startX, endX) {
  const grad = ctx.createLinearGradient(startX, y, endX, y);
  grad.addColorStop(0, 'rgba(166, 132, 56, 0)');
  grad.addColorStop(0.25, '#A68438');
  grad.addColorStop(0.5, '#F3D078');
  grad.addColorStop(0.75, '#A68438');
  grad.addColorStop(1, 'rgba(166, 132, 56, 0)');
  ctx.strokeStyle = grad;
  ctx.lineWidth = 2.5;
  ctx.beginPath();
  ctx.moveTo(startX, y);
  ctx.lineTo(endX, y);
  ctx.stroke();
}

function drawLuxuryCard(ctx, x, y, w, h, r) {
  const grad = ctx.createLinearGradient(x, y, x, y + h);
  grad.addColorStop(0, '#16120D');
  grad.addColorStop(1, '#0B0907');
  ctx.fillStyle = grad;
  drawRoundRect(ctx, x, y, w, h, r);
  ctx.fill();

  ctx.strokeStyle = '#8E6E2E';
  ctx.lineWidth = 2.2;
  drawRoundRect(ctx, x, y, w, h, r);
  ctx.stroke();
}

function drawTintedTotalBar(ctx, x, y, w, h, startColor, endColor, strokeColor) {
  const grad = ctx.createLinearGradient(x, y, x + w, y + h);
  grad.addColorStop(0, startColor);
  grad.addColorStop(1, endColor);
  ctx.fillStyle = grad;
  drawRoundRect(ctx, x, y, w, h, 16);
  ctx.fill();

  ctx.strokeStyle = strokeColor;
  ctx.lineWidth = 1.8;
  drawRoundRect(ctx, x, y, w, h, 16);
  ctx.stroke();
}

function chunkPairs(list) {
  const out = [];
  for (let i = 0; i < list.length; i += 2) {
    out.push(list.slice(i, i + 2));
  }
  return out;
}

export function renderMultiSalesmanCanvas(dateKey, salesmanLedgers) {
  const entries =
    Array.isArray(salesmanLedgers) && salesmanLedgers.length > 0
      ? salesmanLedgers
      : [createEmptyLedger(dateKey || todayKey())];

  const headerAndTitleHeight = 384;
  const salesmanBoxHeight = 166;
  const salesmanGap = 18;
  const allSalesmenHeight =
    entries.length * salesmanBoxHeight + Math.max(0, entries.length - 1) * salesmanGap;

  const cashPairs = chunkPairs(entries);
  const cashCardHeight = 640;
  const cardRowGap = 20;
  const cashSectionHeight =
    cashPairs.length * cashCardHeight + Math.max(0, cashPairs.length - 1) * cardRowGap;

  const kharchaPairs = chunkPairs(entries);
  const kharchaRowHeights = kharchaPairs.map((pair) => {
    const maxItems = Math.max(0, ...pair.map((p) => (p.kharchaItems || []).length));
    return 210 + Math.max(3, maxItems) * 58;
  });
  const kharchaSectionHeight =
    kharchaRowHeights.reduce((s, h) => s + h, 0) +
    Math.max(0, kharchaPairs.length - 1) * cardRowGap;

  const grandTotalHeight = 196;
  const footerHeight = 136;

  const canvasHeight = Math.max(
    1380,
    Math.round(
      headerAndTitleHeight +
        allSalesmenHeight +
        26 +
        cashSectionHeight +
        26 +
        kharchaSectionHeight +
        26 +
        grandTotalHeight +
        footerHeight
    )
  );

  const canvas = document.createElement('canvas');
  canvas.width = CANVAS_WIDTH;
  canvas.height = canvasHeight;
  const ctx = canvas.getContext('2d');

  // 1. Background + Glow
  ctx.fillStyle = '#050505';
  ctx.fillRect(0, 0, CANVAS_WIDTH, canvasHeight);
  const glow = ctx.createRadialGradient(540, 220, 10, 540, 220, 760);
  glow.addColorStop(0, 'rgba(182, 139, 51, 0.22)');
  glow.addColorStop(1, 'rgba(5, 5, 5, 0)');
  ctx.fillStyle = glow;
  ctx.fillRect(0, 0, CANVAS_WIDTH, canvasHeight);

  // Outer Frame
  const frameGrad = ctx.createLinearGradient(0, 0, CANVAS_WIDTH, canvasHeight);
  frameGrad.addColorStop(0, '#7D5F24');
  frameGrad.addColorStop(0.25, '#F3D078');
  frameGrad.addColorStop(0.5, '#A68438');
  frameGrad.addColorStop(0.75, '#F3D078');
  frameGrad.addColorStop(1, '#7D5F24');
  ctx.strokeStyle = frameGrad;
  ctx.lineWidth = 3.5;
  drawRoundRect(ctx, 28, 28, CANVAS_WIDTH - 56, canvasHeight - 56, 42);
  ctx.stroke();

  // 2. Top Header
  const logoCx = 148;
  const logoCy = 128;
  ctx.fillStyle = '#110E09';
  ctx.beginPath();
  ctx.arc(logoCx, logoCy, 64, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#F3D078';
  ctx.lineWidth = 4.5;
  ctx.stroke();

  ctx.fillStyle = '#D82E26';
  ctx.beginPath();
  ctx.arc(logoCx, logoCy, 52, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#FFFFFF';
  ctx.lineWidth = 2.5;
  ctx.stroke();

  ctx.textAlign = 'center';
  ctx.fillStyle = '#FFFFFF';
  ctx.font = '800 22px "Plus Jakarta Sans", sans-serif';
  ctx.fillText('my style', logoCx, logoCy + 4);
  ctx.fillStyle = '#FDECEC';
  ctx.font = '700 8px "Plus Jakarta Sans", sans-serif';
  ctx.fillText('FOOTWEAR', logoCx, logoCy + 22);

  ctx.font = '700 72px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('My', 444, 128);
  ctx.fillStyle = '#F3D078';
  ctx.fillText('Style', 600, 128);

  ctx.font = '600 23px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#D4AF37';
  ctx.fillText('F O O T W E A R', 524, 168);

  ctx.strokeStyle = '#8E6E2E';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(290, 160);
  ctx.lineTo(385, 160);
  ctx.moveTo(665, 160);
  ctx.lineTo(760, 160);
  ctx.stroke();

  drawGlowDivider(ctx, 226, 64, CANVAS_WIDTH - 64);

  // 3. Title
  ctx.textAlign = 'center';
  ctx.font = '700 68px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText('Hisaab Kitaab', CANVAS_WIDTH / 2, 304);

  ctx.font = '500 22px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#B3AA99';
  ctx.fillText('DAILY SALES & EXPENSE LEDGER', CANVAS_WIDTH / 2, 352);

  ctx.strokeStyle = '#8E6E2E';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(82, 344);
  ctx.lineTo(280, 344);
  ctx.moveTo(CANVAS_WIDTH - 280, 344);
  ctx.lineTo(CANVAS_WIDTH - 82, 344);
  ctx.stroke();

  // 4. Stacked Salesman Boxes (NO Edit button, NO + Add Salesman button)
  let yCursor = headerAndTitleHeight;
  entries.forEach((entry) => {
    drawSalesmanBox(ctx, 64, yCursor, CANVAS_WIDTH - 128, salesmanBoxHeight, entry);
    yCursor += salesmanBoxHeight + salesmanGap;
  });
  yCursor += 8;

  // 5. Cash Count Cards (Separate per salesman)
  cashPairs.forEach((pair) => {
    if (pair.length === 1) {
      drawCashCountCard(ctx, 64, yCursor, CANVAS_WIDTH - 128, cashCardHeight, pair[0], true);
    } else {
      drawCashCountCard(ctx, 64, yCursor, 464, cashCardHeight, pair[0], false);
      drawCashCountCard(ctx, 552, yCursor, CANVAS_WIDTH - 616, cashCardHeight, pair[1], false);
    }
    yCursor += cashCardHeight + cardRowGap;
  });
  yCursor += 6;

  // 6. Aaj Ka Kharcha Cards (Separate per salesman)
  kharchaPairs.forEach((pair, idx) => {
    const rowH = kharchaRowHeights[idx];
    if (pair.length === 1) {
      drawKharchaCard(ctx, 64, yCursor, CANVAS_WIDTH - 128, rowH, pair[0]);
    } else {
      drawKharchaCard(ctx, 64, yCursor, 464, rowH, pair[0]);
      drawKharchaCard(ctx, 552, yCursor, CANVAS_WIDTH - 616, rowH, pair[1]);
    }
    yCursor += rowH + cardRowGap;
  });
  yCursor += 6;

  // 7. Combined Grand Total Card (No Summary Card)
  const combined = entries.reduce(
    (acc, item) => {
      const t = computeTotals(item);
      acc.totalCash += t.totalCash;
      acc.totalKharcha += t.totalKharcha;
      return acc;
    },
    { totalCash: 0, totalKharcha: 0 }
  );
  const grandBalance = combined.totalCash - combined.totalKharcha;
  drawGrandTotalCard(
    ctx,
    64,
    yCursor,
    CANVAS_WIDTH - 128,
    grandTotalHeight,
    combined.totalCash,
    combined.totalKharcha,
    grandBalance
  );

  // 8. Footer
  const footerDividerY = yCursor + grandTotalHeight + 38;
  drawGlowDivider(ctx, footerDividerY, 160, CANVAS_WIDTH - 160);
  ctx.textAlign = 'center';
  ctx.font = '500 27px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText('www.shafeeqss.fun', CANVAS_WIDTH / 2, footerDividerY + 52);

  return canvas;
}

function drawSalesmanBox(ctx, x, y, w, h, ledger) {
  drawLuxuryCard(ctx, x, y, w, h, 24);

  const avatarCx = x + 68;
  const avatarCy = y + 74;
  ctx.fillStyle = '#1D160B';
  ctx.beginPath();
  ctx.arc(avatarCx, avatarCy, 42, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#D4AF37';
  ctx.lineWidth = 3;
  ctx.stroke();

  ctx.fillStyle = '#F3D078';
  ctx.beginPath();
  ctx.arc(avatarCx, avatarCy - 11, 12, 0, Math.PI * 2);
  ctx.fill();
  ctx.beginPath();
  ctx.arc(avatarCx, avatarCy + 22, 22, Math.PI, 0);
  ctx.fill();

  ctx.textAlign = 'left';
  ctx.font = '500 22px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#D4AF37';
  ctx.fillText('Salesman', x + 132, y + 56);

  ctx.font = '700 35px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(ledger.salesmanName || 'HALEED', x + 132, y + 104);

  const metaX = x + 510;
  ctx.font = '400 19px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#9C8F78';
  ctx.fillText('Join Time', metaX, y + 42);
  ctx.font = '700 25px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(ledger.joinTime || '11:28 AM', metaX, y + 70);

  ctx.font = '400 19px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#9C8F78';
  ctx.fillText('Date', metaX, y + 104);
  ctx.font = '700 25px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(ledger.displayDate || ledger.dateKey, metaX, y + 132);

  // Half Day / Full Day Toggle Pill
  const toggleW = 240;
  const toggleH = 46;
  const toggleLeft = x + w - 22 - toggleW;
  const toggleTop = y + (h - toggleH) / 2;

  ctx.fillStyle = '#18130B';
  drawRoundRect(ctx, toggleLeft, toggleTop, toggleW, toggleH, 23);
  ctx.fill();
  ctx.strokeStyle = '#8E6E2E';
  ctx.lineWidth = 1.6;
  drawRoundRect(ctx, toggleLeft, toggleTop, toggleW, toggleH, 23);
  ctx.stroke();

  const isHalf = ledger.dayType === 'HALF';
  const activeX = isHalf ? toggleLeft + 3 : toggleLeft + toggleW / 2;
  const activeW = toggleW / 2 - 3;
  const activeGrad = ctx.createLinearGradient(activeX, toggleTop, activeX + activeW, toggleTop);
  activeGrad.addColorStop(0, '#C89D3C');
  activeGrad.addColorStop(1, '#F3D078');
  ctx.fillStyle = activeGrad;
  drawRoundRect(ctx, activeX, toggleTop + 3, activeW, toggleH - 6, 20);
  ctx.fill();

  ctx.textAlign = 'center';
  ctx.font = '700 20px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = isHalf ? '#050505' : '#B3AA99';
  ctx.fillText('Half Day', toggleLeft + toggleW * 0.25, toggleTop + 30);

  ctx.fillStyle = !isHalf ? '#050505' : '#B3AA99';
  ctx.fillText('Full Day', toggleLeft + toggleW * 0.75, toggleTop + 30);
}

function drawCashCountCard(ctx, x, y, w, h, ledger, wideMode) {
  drawLuxuryCard(ctx, x, y, w, h, 24);
  const { totalCash } = computeTotals(ledger);

  ctx.fillStyle = '#2A2111';
  ctx.beginPath();
  ctx.arc(x + 44, y + 48, 22, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#D4AF37';
  ctx.lineWidth = 2;
  ctx.stroke();
  ctx.fillStyle = '#F3D078';
  ctx.textAlign = 'center';
  ctx.font = '700 22px "Plus Jakarta Sans", sans-serif';
  ctx.fillText('₹', x + 44, y + 55);

  ctx.textAlign = 'left';
  ctx.font = '700 32px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Cash Count', x + 82, y + 56);

  ctx.textAlign = 'right';
  ctx.font = '700 20px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText(ledger.salesmanName, x + w - 20, y + 54);

  const cashRows = [
    ['500', `x ${ledger.count500}`, String((Number(ledger.count500) || 0) * 500)],
    ['200', `x ${ledger.count200}`, String((Number(ledger.count200) || 0) * 200)],
    ['100', `x ${ledger.count100}`, String((Number(ledger.count100) || 0) * 100)],
    ['50', `x ${ledger.count50}`, String((Number(ledger.count50) || 0) * 50)],
    ['20', `x ${ledger.count20}`, String((Number(ledger.count20) || 0) * 20)],
    ['10', `x ${ledger.count10}`, String((Number(ledger.count10) || 0) * 10)],
    ['Coin', '●', String(ledger.coinAmount || 0)],
    ['Other', '+', String(ledger.otherAmount || 0)],
  ];

  let yCursor = y + 112;
  const lineStart = wideMode ? x + 260 : x + 178;
  const lineEnd = x + w - 115;

  cashRows.forEach(([denom, mult, val]) => {
    ctx.textAlign = 'left';
    ctx.font = '700 24px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = '#F6F2EA';
    ctx.fillText(denom, x + 26, yCursor);

    ctx.font = '500 22px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = denom === 'Coin' || denom === 'Other' ? '#D4AF37' : '#B3AA99';
    ctx.fillText(mult, x + 108, yCursor);

    ctx.save();
    ctx.strokeStyle = '#4D422E';
    ctx.lineWidth = 1.8;
    ctx.setLineDash([4, 8]);
    ctx.beginPath();
    ctx.moveTo(lineStart, yCursor - 6);
    ctx.lineTo(lineEnd, yCursor - 6);
    ctx.stroke();
    ctx.restore();

    ctx.textAlign = 'right';
    ctx.font = '700 25px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = '#F3D078';
    ctx.fillText(val, x + w - 26, yCursor);
    yCursor += 54;
  });

  drawTintedTotalBar(ctx, x + 18, y + h - 82, w - 36, 64, '#231C0F', '#352812', '#9C7B32');
  ctx.textAlign = 'left';
  ctx.font = '700 28px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Total', x + 38, y + h - 39);

  ctx.textAlign = 'right';
  ctx.font = '700 34px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText(`₹ ${totalCash}`, x + w - 38, y + h - 37);
}

function drawKharchaCard(ctx, x, y, w, h, ledger) {
  drawLuxuryCard(ctx, x, y, w, h, 24);
  const { totalKharcha } = computeTotals(ledger);
  const kharchaItems = ledger.kharchaItems || [];

  ctx.fillStyle = '#2A2111';
  ctx.beginPath();
  ctx.arc(x + 44, y + 52, 22, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#D4AF37';
  ctx.lineWidth = 2;
  ctx.stroke();
  ctx.fillStyle = '#F3D078';
  ctx.textAlign = 'center';
  ctx.font = '700 20px "Plus Jakarta Sans", sans-serif';
  ctx.fillText('≡', x + 44, y + 59);

  ctx.textAlign = 'left';
  ctx.font = '700 27px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Aaj Ka', x + 82, y + 44);
  ctx.fillStyle = '#F3D078';
  ctx.fillText('Kharcha', x + 82, y + 74);

  ctx.textAlign = 'right';
  ctx.font = '700 19px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText(ledger.salesmanName, x + w - 20, y + 42);

  ctx.font = '500 21px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#D4AF37';
  ctx.fillText('( செலவு )', x + w - 20, y + 72);

  let kCursor = y + 122;
  if (kharchaItems.length === 0) {
    ctx.textAlign = 'center';
    ctx.font = '400 23px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = '#7D7465';
    ctx.fillText('No expenses', x + w / 2, kCursor + 36);
  } else {
    kharchaItems.forEach((item) => {
      ctx.textAlign = 'left';
      ctx.font = '500 25px "Plus Jakarta Sans", sans-serif';
      ctx.fillStyle = '#F6F2EA';
      ctx.fillText(`• ${item.title}`, x + 26, kCursor);

      ctx.textAlign = 'right';
      ctx.font = '700 27px "Plus Jakarta Sans", sans-serif';
      ctx.fillStyle = '#FF5252';
      ctx.fillText(`- ${item.amount}`, x + w - 24, kCursor);

      ctx.strokeStyle = 'rgba(255, 255, 255, 0.2)';
      ctx.lineWidth = 1.3;
      ctx.beginPath();
      ctx.moveTo(x + 26, kCursor + 15);
      ctx.lineTo(x + w - 24, kCursor + 15);
      ctx.stroke();
      kCursor += 58;
    });
  }

  drawTintedTotalBar(ctx, x + 18, y + h - 82, w - 36, 64, '#241010', '#351616', '#8A3A3A');
  ctx.textAlign = 'left';
  ctx.font = '700 28px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Total', x + 38, y + h - 39);

  ctx.textAlign = 'right';
  ctx.font = '700 34px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#FF5252';
  ctx.fillText(`₹ ${totalKharcha}`, x + w - 38, y + h - 37);
}

function drawGrandTotalCard(ctx, x, y, w, h, totalCash, totalKharcha, grandBalance) {
  drawLuxuryCard(ctx, x, y, w, h, 26);

  ctx.textAlign = 'center';
  ctx.font = '700 34px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText('Grand Total', x + w / 2, y + 48);

  ctx.strokeStyle = '#7D5F24';
  ctx.lineWidth = 1.5;
  const colW = w / 3;
  ctx.beginPath();
  ctx.moveTo(x + 48, y + 37);
  ctx.lineTo(x + w / 2 - 130, y + 37);
  ctx.moveTo(x + w / 2 + 130, y + 37);
  ctx.lineTo(x + w - 48, y + 37);
  ctx.moveTo(x + colW, y + 74);
  ctx.lineTo(x + colW, y + h - 24);
  ctx.moveTo(x + colW * 2, y + 74);
  ctx.lineTo(x + colW * 2, y + h - 24);
  ctx.stroke();

  const cols = [
    { cx: x + colW * 0.5, lbl: 'Total Cash', val: `₹ ${totalCash}`, color: '#5AD068' },
    { cx: x + colW * 1.5, lbl: 'Total Kharcha', val: `₹ ${totalKharcha}`, color: '#FF5252' },
    {
      cx: x + colW * 2.5,
      lbl: 'Grand Total',
      val: `₹ ${grandBalance}`,
      color: grandBalance >= 0 ? '#F3D078' : '#E68A3E',
    },
  ];
  cols.forEach((col) => {
    ctx.font = '500 23px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = '#B3AA99';
    ctx.fillText(col.lbl, col.cx, y + 108);
    ctx.font = '700 38px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = col.color;
    ctx.fillText(col.val, col.cx, y + 162);
  });
}

export async function renderLedgerPngBlob(dateKey, salesmanLedgers) {
  const canvas = renderMultiSalesmanCanvas(dateKey, salesmanLedgers);
  return new Promise((resolve) => {
    canvas.toBlob((blob) => resolve(blob), 'image/png', 1.0);
  });
}

export function renderFirestoreSafeBase64(dateKey, salesmanLedgers) {
  const fullCanvas = renderMultiSalesmanCanvas(dateKey, salesmanLedgers);
  const targetWidths = [720, 560, 440];

  for (const width of targetWidths) {
    const height = Math.max(1, Math.round(fullCanvas.height * (width / fullCanvas.width)));
    const scaled = document.createElement('canvas');
    scaled.width = width;
    scaled.height = height;
    const sCtx = scaled.getContext('2d');
    sCtx.drawImage(fullCanvas, 0, 0, width, height);
    const dataUrl = scaled.toDataURL('image/png');
    const rawBase64 = dataUrl.split(',')[1] || '';
    if (rawBase64.length <= 680000) {
      return rawBase64;
    }
  }

  const compact = document.createElement('canvas');
  compact.width = 640;
  compact.height = Math.max(1, Math.round(fullCanvas.height * (640 / fullCanvas.width)));
  compact.getContext('2d').drawImage(fullCanvas, 0, 0, compact.width, compact.height);
  const jpgUrl = compact.toDataURL('image/jpeg', 0.86);
  return jpgUrl.split(',')[1] || '';
}

export function base64ToDataUri(base64) {
  if (!base64) return '';
  if (base64.startsWith('data:')) return base64;
  const mime = base64.startsWith('/9j/') ? 'image/jpeg' : 'image/png';
  return `data:${mime};base64,${base64}`;
}
