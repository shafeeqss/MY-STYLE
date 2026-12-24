import { computeTotals } from './ledgerModel';

const CANVAS_WIDTH = 1080;
const BASE_HEIGHT = 1340;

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

export function renderLedgerCanvas(ledger) {
  const { totalCash, totalKharcha, balance } = computeTotals(ledger);
  const kharchaItems = ledger.kharchaItems || [];
  const extraRows = Math.max(0, kharchaItems.length - 4);
  const canvasHeight = BASE_HEIGHT + extraRows * 74;

  const canvas = document.createElement('canvas');
  canvas.width = CANVAS_WIDTH;
  canvas.height = canvasHeight;
  const ctx = canvas.getContext('2d');

  // 1. Background + Radial Gold Glow
  ctx.fillStyle = '#050505';
  ctx.fillRect(0, 0, CANVAS_WIDTH, canvasHeight);

  const glow = ctx.createRadialGradient(540, 220, 10, 540, 220, 700);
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
  ctx.fillText('MULTI BRAND FOOTWEAR', logoCx, logoCy + 22);

  // Center "My Style"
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

  // 4. Salesman Card
  drawLuxuryCard(ctx, 64, 384, CANVAS_WIDTH - 128, 156, 26);

  // Avatar
  ctx.fillStyle = '#1D160B';
  ctx.beginPath();
  ctx.arc(132, 462, 44, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#D4AF37';
  ctx.lineWidth = 3;
  ctx.stroke();

  ctx.fillStyle = '#F3D078';
  ctx.beginPath();
  ctx.arc(132, 450, 13, 0, Math.PI * 2);
  ctx.fill();
  ctx.beginPath();
  ctx.arc(132, 488, 24, Math.PI, 0);
  ctx.fill();

  ctx.textAlign = 'left';
  ctx.font = '500 24px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#D4AF37';
  ctx.fillText('Salesman', 200, 442);

  ctx.font = '700 36px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(ledger.salesmanName || 'Salesman Name', 200, 492);

  ctx.font = '400 21px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#9C8F78';
  ctx.fillText('Join Time', 680, 428);
  ctx.font = '700 27px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(ledger.joinTime || '09:30 AM', 680, 458);

  ctx.font = '400 21px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#9C8F78';
  ctx.fillText('Date', 680, 492);
  ctx.font = '700 27px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText(ledger.displayDate || ledger.dateKey, 680, 522);

  // 5. Middle Two Cards
  const middleTop = 568;
  const rowCount = Math.max(8, kharchaItems.length + 1);
  const middleHeight = 190 + rowCount * 62;
  const middleBottom = middleTop + middleHeight;

  drawLuxuryCard(ctx, 64, middleTop, 464, middleHeight, 24);
  drawLuxuryCard(ctx, 552, middleTop, CANVAS_WIDTH - 616, middleHeight, 24);

  // Cash Count Header
  ctx.fillStyle = '#2A2111';
  ctx.beginPath();
  ctx.arc(108, middleTop + 50, 24, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#D4AF37';
  ctx.lineWidth = 2;
  ctx.stroke();
  ctx.fillStyle = '#F3D078';
  ctx.textAlign = 'center';
  ctx.font = '700 24px "Plus Jakarta Sans", sans-serif';
  ctx.fillText('₹', 108, middleTop + 58);

  ctx.textAlign = 'left';
  ctx.font = '700 36px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Cash Count', 148, middleTop + 62);

  const cashRows = [
    ['500', `x ${ledger.count500}`, (ledger.count500 * 500).toString()],
    ['200', `x ${ledger.count200}`, (ledger.count200 * 200).toString()],
    ['100', `x ${ledger.count100}`, (ledger.count100 * 100).toString()],
    ['50', `x ${ledger.count50}`, (ledger.count50 * 50).toString()],
    ['20', `x ${ledger.count20}`, (ledger.count20 * 20).toString()],
    ['10', `x ${ledger.count10}`, (ledger.count10 * 10).toString()],
    ['Coin', '●', String(ledger.coinAmount)],
    ['Other', '+', String(ledger.otherAmount)],
  ];

  let yCursor = middleTop + 122;
  cashRows.forEach(([denom, mult, val]) => {
    ctx.textAlign = 'left';
    ctx.font = '700 27px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = '#F6F2EA';
    ctx.fillText(denom, 92, yCursor);

    ctx.font = '500 24px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = denom === 'Coin' || denom === 'Other' ? '#D4AF37' : '#B3AA99';
    ctx.fillText(mult, 178, yCursor);

    ctx.save();
    ctx.strokeStyle = '#4D422E';
    ctx.lineWidth = 2;
    ctx.setLineDash([4, 8]);
    ctx.beginPath();
    ctx.moveTo(250, yCursor - 6);
    ctx.lineTo(405, yCursor - 6);
    ctx.stroke();
    ctx.restore();

    ctx.textAlign = 'right';
    ctx.font = '700 28px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = '#F3D078';
    ctx.fillText(val, 500, yCursor);
    yCursor += 60;
  });

  // Cash Total Bar
  drawTintedTotalBar(ctx, 82, middleBottom - 86, 428, 68, '#231C0F', '#352812', '#9C7B32');
  ctx.textAlign = 'left';
  ctx.font = '700 30px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Total', 104, middleBottom - 41);

  ctx.textAlign = 'right';
  ctx.font = '700 38px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText(`₹ ${totalCash}`, 490, middleBottom - 39);

  // Aaj Ka Kharcha Header
  ctx.fillStyle = '#2A2111';
  ctx.beginPath();
  ctx.arc(600, middleTop + 54, 24, 0, Math.PI * 2);
  ctx.fill();
  ctx.strokeStyle = '#D4AF37';
  ctx.lineWidth = 2;
  ctx.stroke();
  ctx.fillStyle = '#F3D078';
  ctx.textAlign = 'center';
  ctx.font = '700 22px "Plus Jakarta Sans", sans-serif';
  ctx.fillText('≡', 600, middleTop + 62);

  ctx.textAlign = 'left';
  ctx.font = '700 30px "Playfair Display", Georgia, serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Aaj Ka', 640, middleTop + 48);
  ctx.fillStyle = '#F3D078';
  ctx.fillText('Kharcha', 640, middleTop + 82);

  ctx.textAlign = 'right';
  ctx.font = '500 25px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#D4AF37';
  ctx.fillText('( செலவு )', CANVAS_WIDTH - 86, middleTop + 66);

  let kCursor = middleTop + 132;
  if (kharchaItems.length === 0) {
    ctx.textAlign = 'center';
    ctx.font = '400 25px "Plus Jakarta Sans", sans-serif';
    ctx.fillStyle = '#7D7465';
    ctx.fillText('No expenses added', 784, kCursor + 60);
  } else {
    kharchaItems.forEach((item) => {
      ctx.textAlign = 'left';
      ctx.font = '500 27px "Plus Jakarta Sans", sans-serif';
      ctx.fillStyle = '#F6F2EA';
      ctx.fillText(`• ${item.title}`, 580, kCursor);

      ctx.textAlign = 'right';
      ctx.font = '700 30px "Plus Jakarta Sans", sans-serif';
      ctx.fillStyle = '#FF5252';
      ctx.fillText(`- ${item.amount}`, CANVAS_WIDTH - 90, kCursor);

      ctx.strokeStyle = 'rgba(255, 255, 255, 0.2)';
      ctx.lineWidth = 1.5;
      ctx.beginPath();
      ctx.moveTo(580, kCursor + 18);
      ctx.lineTo(CANVAS_WIDTH - 90, kCursor + 18);
      ctx.stroke();
      kCursor += 68;
    });
  }

  // Kharcha Total Bar
  drawTintedTotalBar(
    ctx,
    570,
    middleBottom - 86,
    CANVAS_WIDTH - 652,
    68,
    '#241010',
    '#351616',
    '#8A3A3A'
  );
  ctx.textAlign = 'left';
  ctx.font = '700 30px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F6F2EA';
  ctx.fillText('Total', 592, middleBottom - 41);

  ctx.textAlign = 'right';
  ctx.font = '700 38px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#FF5252';
  ctx.fillText(`₹ ${totalKharcha}`, CANVAS_WIDTH - 100, middleBottom - 39);

  // 6. Footer (Summary Card is intentionally hidden in downloaded/shared PNG)
  const footerDividerY = middleBottom + 44;
  drawGlowDivider(ctx, footerDividerY, 160, CANVAS_WIDTH - 160);
  ctx.textAlign = 'center';
  ctx.font = '500 27px "Plus Jakarta Sans", sans-serif';
  ctx.fillStyle = '#F3D078';
  ctx.fillText('www.shafeeqss.fun', CANVAS_WIDTH / 2, footerDividerY + 52);

  return canvas;
}

export async function renderLedgerPngBlob(ledger) {
  const canvas = renderLedgerCanvas(ledger);
  return new Promise((resolve) => {
    canvas.toBlob((blob) => resolve(blob), 'image/png', 1.0);
  });
}

export function renderFirestoreSafeBase64(ledger) {
  const fullCanvas = renderLedgerCanvas(ledger);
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
