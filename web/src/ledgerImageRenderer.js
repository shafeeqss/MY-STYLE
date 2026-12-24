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

  const combinedCashLedger = {
    entryKey: `combined_${dateKey}`,
    dateKey: dateKey || entries[0].dateKey,
    displayDate: entries[0].displayDate,
    salesmanId: 'combined',
    salesmanName: '',
    joinTime: '',
    dayType: 'FULL',
    count500: entries.reduce((s, e) => s + (Number(e.count500) || 0), 0),
    count200: entries.reduce((s, e) => s + (Number(e.count200) || 0), 0),
    count100: entries.reduce((s, e) => s + (Number(e.count100) || 0), 0),
    count50: entries.reduce((s, e) => s + (Number(e.count50) || 0), 0),
    count20: entries.reduce((s, e) => s + (Number(e.count20) || 0), 0),
    count10: entries.reduce((s, e) => s + (Number(e.count10) || 0), 0),
    coinAmount: entries.reduce((s, e) => s + (Number(e.coinAmount) || 0), 0),
    otherAmount: entries.reduce((s, e) => s + (Number(e.otherAmount) || 0), 0),
    kharchaItems: entries.flatMap((e) => e.kharchaItems || []),
  };

  const headerAndTitleHeight = 376;
  const salesmanPairs = chunkPairs(entries);
  const salesmanRowHeight = 204;
  const salesmanRowGap = 18;
  const allSalesmenHeight =
    salesmanPairs.length * salesmanRowHeight +
    Math.max(0, salesmanPairs.length - 1) * salesmanRowGap;

  const cashHeight = 660;
  const kharchaContentHeight =
    220 + Math.max(4, combinedCashLedger.kharchaItems.length) * 58;
  const mainGridHeight = Math.max(cashHeight, kharchaContentHeight);
  const footerHeight = 136;

  const canvasHeight = Math.max(
    1380,
    Math.round(
      headerAndTitleHeight +
        allSalesmenHeight +
        24 +
        mainGridHeight +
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
  ctx.fillText('Hisaab Kitaab', CANVAS_WIDTH / 2, 300);

  ctx.font = '500 22px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#B3AA99';
  ctx.fillText('DAILY SALES & EXPENSE LEDGER', CANVAS_WIDTH / 2, 346);

  ctx.strokeStyle = '#8E6E2E';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(82, 338);
  ctx.lineTo(280, 338);
  ctx.moveTo(CANVAS_WIDTH - 280, 338);
  ctx.lineTo(CANVAS_WIDTH - 82, 338);
  ctx.stroke();

  // 4. All Salesman Boxes at Top (2 per row, or full width if 1; NO Edit, NO Add Salesman)
  let yCursor = headerAndTitleHeight;
  salesmanPairs.forEach((pair) => {
    if (pair.length === 1) {
      drawSalesmanBox(ctx, 64, yCursor, CANVAS_WIDTH - 128, salesmanRowHeight, pair[0], false);
    } else {
      drawSalesmanBox(ctx, 64, yCursor, 464, salesmanRowHeight, pair[0], true);
      drawSalesmanBox(ctx, 552, yCursor, CANVAS_WIDTH - 616, salesmanRowHeight, pair[1], true);
    }
    yCursor += salesmanRowHeight + salesmanRowGap;
  });
  yCursor += 6;

  // 5. Only ONE Cash Count Card on Left & ONE Aaj Ka Kharcha (செலவு) Card on Right
  // NO salesman names inside them, NO Grand Total, NO Summary
  drawCashCountCard(ctx, 64, yCursor, 464, mainGridHeight, combinedCashLedger);
  drawKharchaCard(ctx, 552, yCursor, CANVAS_WIDTH - 616, mainGridHeight, combinedCashLedger);

  // 6. Footer
  const footerDividerY = yCursor + mainGridHeight + 42;
  drawGlowDivider(ctx, footerDividerY, 160, CANVAS_WIDTH - 160);
  ctx.textAlign = 'center';
  ctx.font = '500 27px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText('www.shafeeqss.fun', CANVAS_WIDTH / 2, footerDividerY + 52);

  return canvas;
}

function drawSalesmanBox(ctx, x, y, w, h, ledger, compact) {
  drawLuxuryCard(ctx, x, y, w, h, 24);

  const avatarCx = x + (compact ? 52 : 68);
  const avatarCy = y + 68;
  const avatarR = compact ? 34 : 40;
  ctx.fillStyle = '#1D160B';
  ctx.beginPath();
  ctx.arc(avatarCx, avatarCy, avatarR, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#D4AF37';
  ctx.lineWidth = 3;
  ctx.stroke();

  ctx.fillStyle = '#F3D078';
  ctx.beginPath();
  ctx.arc(avatarCx, avatarCy - 9, compact ? 10 : 12, 0, Math.PI * 2);
  ctx.fill();
  ctx.beginPath();
  ctx.arc(avatarCx, avatarCy + 19, compact ? 18 : 22, Math.PI, 0);
  ctx.fill();

  const nameX = avatarCx + avatarR + 16;
  ctx.textAlign = 'left';
  ctx.font = `500 ${compact ? 18 : 21}px "Plus Jakarta Sans", sans-serif`;
  ctx.fillStyle = '#D4AF37';
  ctx.fillText('Salesman', nameX, y + 48);

  const rawName = ledger.salesmanName || 'HALEED';
  const maxLen = compact ? 10 : 18;
  const truncatedName = rawName.length > maxLen ? `${rawName.slice(0, maxLen - 1)}…` : rawName;
  ctx.font = `700 ${compact ? 28 : 34}px "Plus Jakarta Sans", sans-serif`;
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(truncatedName, nameX, y + 88);

  const metaX = compact ? x + 286 : x + 510;
  ctx.font = '400 17px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#9C8F78';
  ctx.fillText('Join Time', metaX, y + 40);
  ctx.font = `700 ${compact ? 21 : 24}px "Plus Jakarta Sans", sans-serif`;
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(ledger.joinTime || '11:28 AM', metaX, y + 66);

  ctx.font = '400 17px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#9C8F78';
  ctx.fillText('Date', metaX, y + 96);
  ctx.font = `700 ${compact ? 20 : 24}px "Plus Jakarta Sans", sans-serif`;
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(ledger.displayDate || ledger.dateKey, metaX, y + 122);

  // Half Day / Full Day Toggle Pill centered at bottom inside the box
  const toggleW = 248;
  const toggleH = 44;
  const toggleLeft = x + (w - toggleW) / 2;
  const toggleTop = y + h - toggleH - 18;

  ctx.fillStyle = '#18130B';
  drawRoundRect(ctx, toggleLeft, toggleTop, toggleW, toggleH, 22);
  ctx.fill();
  ctx.strokeStyle = '#8E6E2E';
  ctx.lineWidth = 1.6;
  drawRoundRect(ctx, toggleLeft, toggleTop, toggleW, toggleH, 22);
  ctx.stroke();

  const isHalf = ledger.dayType === 'HALF';
  const activeX = isHalf ? toggleLeft + 3 : toggleLeft + toggleW / 2;
  const activeW = toggleW / 2 - 3;
  const activeGrad = ctx.createLinearGradient(activeX, toggleTop, activeX + activeW, toggleTop);
  activeGrad.addColorStop(0, '#C89D3C');
  activeGrad.addColorStop(1, '#F3D078');
  ctx.fillStyle = activeGrad;
  drawRoundRect(ctx, activeX, toggleTop + 3, activeW, toggleH - 6, 19);
  ctx.fill();

  ctx.textAlign = 'center';
  ctx.font = '700 19px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = isHalf ? '#050505' : '#B3AA99';
  ctx.fillText('Half Day', toggleLeft + toggleW * 0.25, toggleTop + 29);

  ctx.fillStyle = !isHalf ? '#050505' : '#B3AA99';
  ctx.fillText('Full Day', toggleLeft + toggleW * 0.75, toggleTop + 29);
}

function drawCashCountCard(ctx, x, y, w, h, ledger) {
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
  ctx.font = '700 33px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Cash Count', x + 82, y + 56);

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

  let yCursor = y + 116;
  const lineStart = x + 178;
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
    yCursor += 56;
  });

  drawTintedTotalBar(ctx, x + 18, y + h - 86, w - 36, 68, '#231C0F', '#352812', '#9C7B32');
  ctx.textAlign = 'left';
  ctx.font = '700 27px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Total Cash', x + 38, y + h - 41);

  ctx.textAlign = 'right';
  ctx.font = '700 34px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText(`₹ ${totalCash}`, x + w - 38, y + h - 39);
}

function drawKharchaCard(ctx, x, y, w, h, ledger) {
  drawLuxuryCard(ctx, x, y, w, h, 24);
  const { totalKharcha } = computeTotals(ledger);
  const kharchaItems = ledger.kharchaItems || [];

  ctx.fillStyle = '#2A2111';
  ctx.beginPath();
  ctx.arc(x + 40, y + 48, 22, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#D4AF37';
  ctx.lineWidth = 2;
  ctx.stroke();
  ctx.fillStyle = '#F3D078';
  ctx.textAlign = 'center';
  ctx.font = '700 20px "Plus Jakarta Sans", sans-serif';
  ctx.fillText('≡', x + 40, y + 55);

  ctx.textAlign = 'left';
  ctx.font = '700 24px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Aaj Ka Kharcha', x + 74, y + 55);

  ctx.textAlign = 'right';
  ctx.font = '500 22px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText('(செலவு)', x + w - 20, y + 55);

  let kCursor = y + 122;
  if (kharchaItems.length === 0) {
    ctx.textAlign = 'center';
    ctx.font = '400 23px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = '#7D7465';
    ctx.fillText('No expenses', x + w / 2, y + h / 2 - 10);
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

  drawTintedTotalBar(ctx, x + 18, y + h - 86, w - 36, 68, '#241010', '#351616', '#8A3A3A');
  ctx.textAlign = 'left';
  ctx.font = '700 27px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Total Kharcha', x + 38, y + h - 41);

  ctx.textAlign = 'right';
  ctx.font = '700 34px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#FF5252';
  ctx.fillText(`₹ ${totalKharcha}`, x + w - 38, y + h - 39);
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
