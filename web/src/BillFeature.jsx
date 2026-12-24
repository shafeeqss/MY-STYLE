import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  Delete,
  Download,
  Edit3,
  History,
  Plus,
  Receipt,
  Share2,
  Trash2,
  X,
} from 'lucide-react';
import {
  collection,
  deleteDoc,
  doc,
  onSnapshot,
  orderBy,
  query,
  setDoc,
} from 'firebase/firestore';
import { Capacitor } from '@capacitor/core';
import { Directory, Filesystem } from '@capacitor/filesystem';
import { Share } from '@capacitor/share';
import { db, MY_STYLE_BILLS_COLLECTION } from './firebase';
import {
  createDefaultBill,
  formatMoney,
  getPayableAmount,
  recalculateBillItems,
  round2,
} from './billModel';
import {
  buildBarcodePattern,
  ensureBillLogoLoaded,
  renderBillFirestoreBase64,
  renderBillPngBlob,
} from './billImageRenderer';
import billLogoUrl from './assets/my_style_bill_logo.png';
import { base64ToDataUri } from './ledgerImageRenderer';

const SECRET_PIN = '7088';

export function SecretPinModal({ onSuccess, onClose }) {
  const [pin, setPin] = useState('');
  const [error, setError] = useState('');

  const pressKey = (k) => {
    setError('');
    if (k === 'C') {
      setPin('');
      return;
    }
    if (k === 'DEL') {
      setPin((p) => p.slice(0, -1));
      return;
    }
    if (pin.length < 4) {
      const next = pin + k;
      setPin(next);
      if (next.length === 4) {
        if (next === SECRET_PIN) {
          onSuccess();
        } else {
          setError('Incorrect PIN');
          setPin('');
        }
      }
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">Enter PIN</h3>
          <button className="close-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <div className="pin-dots">
          {[0, 1, 2, 3].map((i) => (
            <span key={i} className={`pin-dot ${i < pin.length ? 'filled' : ''}`} />
          ))}
        </div>
        {error && (
          <div style={{ textAlign: 'center', color: '#FF5252', fontSize: 13, fontWeight: 700 }}>
            {error}
          </div>
        )}
        <div className="pin-grid">
          {['1', '2', '3', '4', '5', '6', '7', '8', '9', 'C', '0', 'DEL'].map((k) => (
            <button key={k} className="pin-key-btn" onClick={() => pressKey(k)}>
              {k === 'DEL' ? <Delete size={18} color="#F3D078" /> : k}
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}

export function SecretBillPage({ onBack, onToast }) {
  const [bill, setBill] = useState(() => createDefaultBill());
  const [savedBills, setSavedBills] = useState(() => {
    try {
      const cached = JSON.parse(localStorage.getItem('mystyle_bills_v1') || '[]');
      return Array.isArray(cached) ? cached : [];
    } catch {
      return [];
    }
  });
  const [showHistory, setShowHistory] = useState(false);
  const [viewingBill, setViewingBill] = useState(null);
  const [editField, setEditField] = useState(null);
  const [showAddItem, setShowAddItem] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);

  useEffect(() => {
    ensureBillLogoLoaded();
    const q = query(collection(db, MY_STYLE_BILLS_COLLECTION), orderBy('createdAt', 'desc'));
    const unsub = onSnapshot(
      q,
      (snapshot) => {
        const list = snapshot.docs.map((d) => ({ id: d.id, ...d.data() }));
        setSavedBills(list);
        localStorage.setItem('mystyle_bills_v1', JSON.stringify(list));
      },
      () => {}
    );
    return () => unsub();
  }, []);

  const totalQty = (bill.items || []).reduce((s, it) => s + Math.max(0, Number(it.qty) || 0), 0);

  function selectPaymentMethod(method) {
    const targetAmt = method === 'GPay' ? bill.cardValue : bill.netValue;
    const recalc = recalculateBillItems(bill.items, { targetPayableAmount: targetAmt });
    setBill((prev) => ({
      ...prev,
      paymentMethod: method,
      items: recalc.items,
      basicValue: recalc.basicValue,
      discount: recalc.discount,
      netValue: method === 'Cash' ? recalc.payableAmount : prev.netValue,
      cardValue: method === 'GPay' ? recalc.payableAmount : prev.cardValue,
    }));
  }

  function applyDiscount(newDiscount) {
    const recalc = recalculateBillItems(bill.items, { targetDiscount: Math.max(0, newDiscount) });
    setBill((prev) => ({
      ...prev,
      items: recalc.items,
      basicValue: recalc.basicValue,
      discount: recalc.discount,
      netValue: prev.paymentMethod === 'Cash' ? recalc.payableAmount : prev.netValue,
      cardValue: prev.paymentMethod === 'GPay' ? recalc.payableAmount : prev.cardValue,
    }));
  }

  function applyNetValue(newNet) {
    const recalc = recalculateBillItems(bill.items, { targetPayableAmount: Math.max(0, newNet) });
    setBill((prev) => ({
      ...prev,
      paymentMethod: 'Cash',
      items: recalc.items,
      basicValue: recalc.basicValue,
      discount: recalc.discount,
      netValue: recalc.payableAmount,
    }));
  }

  function applyCardValue(newCard) {
    const recalc = recalculateBillItems(bill.items, { targetPayableAmount: Math.max(0, newCard) });
    setBill((prev) => ({
      ...prev,
      paymentMethod: 'GPay',
      items: recalc.items,
      basicValue: recalc.basicValue,
      discount: recalc.discount,
      cardValue: recalc.payableAmount,
    }));
  }

  function applyItemsChange(nextItems) {
    const recalc = recalculateBillItems(nextItems, { targetDiscount: bill.discount });
    setBill((prev) => ({
      ...prev,
      items: recalc.items,
      basicValue: recalc.basicValue,
      discount: recalc.discount,
      netValue:
        prev.paymentMethod === 'Cash'
          ? recalc.payableAmount
          : Math.min(prev.netValue, recalc.basicValue),
      cardValue:
        prev.paymentMethod === 'GPay'
          ? recalc.payableAmount
          : Math.min(prev.cardValue, recalc.basicValue),
    }));
  }

  function updateItem(itemId, patch) {
    const nextItems = bill.items.map((it) => (it.id === itemId ? { ...it, ...patch } : it));
    applyItemsChange(nextItems);
  }

  function addItem(particulars, size, qty, mrp) {
    const nextItems = [
      ...bill.items,
      {
        id: `item_${Date.now().toString(36)}`,
        particulars: particulars.trim() || 'HAWAI',
        size: size.trim() || '2',
        qty: Math.max(1, Number(qty) || 1),
        mrp: round2(Math.max(0, Number(mrp) || 0)),
      },
    ];
    applyItemsChange(nextItems);
  }

  function deleteItem(itemId) {
    const nextItems = bill.items.filter((it) => it.id !== itemId);
    applyItemsChange(nextItems);
  }

  function blobToBase64(blob) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onloadend = () => resolve(String(reader.result || '').split(',')[1] || '');
      reader.onerror = reject;
      reader.readAsDataURL(blob);
    });
  }

  async function downloadBillImage(targetBill) {
    const blob = await renderBillPngBlob(targetBill);
    const safeBNo = (targetBill.bNo || 'CM5396').replace(/[\\/\s]+/g, '_');
    const fileName = `MyStyle_Bill_${safeBNo}_${Date.now() % 10000}.png`;

    if (Capacitor.isNativePlatform()) {
      const fullBase64 = await blobToBase64(blob);
      await Filesystem.writeFile({
        path: `MyStyleBills/${fileName}`,
        data: fullBase64,
        directory: Directory.Documents,
        recursive: true,
      });
    } else {
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = fileName;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    }
  }

  async function shareBillImage(targetBill) {
    const blob = await renderBillPngBlob(targetBill);
    const safeBNo = (targetBill.bNo || 'CM5396').replace(/[\\/\s]+/g, '_');
    const fileName = `MyStyle_Bill_${safeBNo}.png`;

    if (Capacitor.isNativePlatform()) {
      const fullBase64 = await blobToBase64(blob);
      const cached = await Filesystem.writeFile({
        path: fileName,
        data: fullBase64,
        directory: Directory.Cache,
        recursive: true,
      });
      await Share.share({
        url: cached.uri,
        dialogTitle: 'Share Bill Image',
      });
    } else {
      const file = new File([blob], fileName, { type: 'image/png' });
      if (navigator.canShare && navigator.canShare({ files: [file] })) {
        await navigator.share({ files: [file] });
      } else {
        await downloadBillImage(targetBill);
      }
    }
  }

  async function handleGenerateAndDownload() {
    setIsGenerating(true);
    try {
      await ensureBillLogoLoaded();
      const now = Date.now();
      const imageBase64 = renderBillFirestoreBase64(bill);
      const billDoc = {
        ...bill,
        id: `bill_${now.toString(36)}`,
        totalQty,
        imageBase64,
        createdAt: now,
        updatedAt: now,
      };
      await downloadBillImage(billDoc);
      const nextLocal = [billDoc, ...savedBills];
      setSavedBills(nextLocal);
      localStorage.setItem('mystyle_bills_v1', JSON.stringify(nextLocal));
      await setDoc(doc(db, MY_STYLE_BILLS_COLLECTION, billDoc.id), billDoc, { merge: true });
      onToast('Bill downloaded & saved to myStyleBills');
    } catch {
      onToast('Could not generate bill image.');
    } finally {
      setIsGenerating(false);
    }
  }

  async function handleDeleteHistoryBill(id, e) {
    e.stopPropagation();
    try {
      const next = savedBills.filter((b) => b.id !== id);
      setSavedBills(next);
      localStorage.setItem('mystyle_bills_v1', JSON.stringify(next));
      await deleteDoc(doc(db, MY_STYLE_BILLS_COLLECTION, id));
      onToast('Bill deleted');
    } catch {
      onToast('Could not delete bill.');
    }
  }

  const barcodeBars = buildBarcodePattern(bill.bNo);
  const totalBarUnits = barcodeBars.reduce((a, b) => a + b, 0) || 1;

  return (
    <div className="bill-overlay">
      <div className="bill-topbar">
        <button className="bill-nav-btn" onClick={onBack}>
          <ArrowLeft size={16} />
          Back
        </button>
        <strong>my style - Cash Memo</strong>
        <button className="bill-nav-btn" onClick={() => setShowHistory(true)}>
          <History size={16} />
          History
        </button>
      </div>

      <div className="bill-sheet-wrap">
        <div className="bill-paper">
          <div className="bill-wordmark-wrap">
            <img
              src={billLogoUrl}
              alt="my style"
              style={{
                width: '210px',
                maxWidth: '70%',
                height: 'auto',
                display: 'block',
                margin: '0 auto 4px',
                objectFit: 'contain',
              }}
            />
            <div className="bill-subbrand">MULTIBRAND FOOTWEAR</div>
          </div>

          <div className="bill-memo-row">
            <span className="bill-memo-line" />
            <span className="bill-memo-title">*** Cash Memo***</span>
            <span className="bill-memo-line" />
          </div>

          <div className="bill-address">No : 73, Udumalai Road, Pollachi-642001</div>

          <div className="bill-meta-row">
            <div className="bill-meta-cell">
              <span>BNo : {bill.bNo}</span>
              <button className="bill-edit-mini" onClick={() => setEditField({ key: 'bNo', label: 'BNo', value: bill.bNo })}>
                <Edit3 size={10} /> Edit
              </button>
            </div>
            <div className="bill-meta-cell">
              <span>{bill.gstin ? `GSTIN - ${bill.gstin}` : 'GSTIN -'}</span>
              <button className="bill-edit-mini" onClick={() => setEditField({ key: 'gstin', label: 'GSTIN', value: bill.gstin })}>
                <Edit3 size={10} /> Edit
              </button>
            </div>
          </div>

          <div className="bill-meta-row">
            <div className="bill-meta-cell">
              <span>Date : {bill.date}</span>
              <button className="bill-edit-mini" onClick={() => setEditField({ key: 'date', label: 'Date', value: bill.date })}>
                <Edit3 size={10} /> Edit
              </button>
            </div>
            <div className="bill-meta-cell">
              <span>Time : {bill.time}</span>
              <button className="bill-edit-mini" onClick={() => setEditField({ key: 'time', label: 'Time', value: bill.time })}>
                <Edit3 size={10} /> Edit
              </button>
            </div>
          </div>

          <div className="bill-meta-row" style={{ marginBottom: 8 }}>
            <div className="bill-meta-cell">
              <span>Mobile : {bill.mobile || '—'}</span>
              <button className="bill-edit-mini" onClick={() => setEditField({ key: 'mobile', label: 'Mobile', value: bill.mobile })}>
                <Edit3 size={10} /> Edit
              </button>
            </div>
          </div>

          <div className="bill-table-hdr">
            <span>S.No</span>
            <span>Item Particulars</span>
            <span style={{ textAlign: 'center' }}>Sm</span>
            <span style={{ textAlign: 'center' }}>Qty</span>
            <span style={{ textAlign: 'right' }}>Mrp</span>
            <span style={{ textAlign: 'right' }}>Disc</span>
            <span style={{ textAlign: 'right' }}>Amount</span>
            <span />
          </div>

          {(bill.items || []).map((item, idx) => (
            <div key={item.id} className="bill-table-row">
              <span>{idx + 1}</span>
              <div className="bill-cell-stack">
                <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                  {item.particulars}
                </span>
                <button
                  className="bill-edit-mini"
                  style={{ width: 'fit-content' }}
                  onClick={() =>
                    setEditField({
                      key: 'itemName',
                      itemId: item.id,
                      label: 'Item Particulars',
                      value: item.particulars,
                    })
                  }
                >
                  <Edit3 size={9} /> Edit
                </button>
              </div>
              <div className="bill-cell-stack" style={{ alignItems: 'center' }}>
                <span>{item.size}</span>
                <button
                  className="bill-edit-mini"
                  onClick={() =>
                    setEditField({
                      key: 'itemSize',
                      itemId: item.id,
                      label: 'Size (Sm)',
                      value: item.size,
                    })
                  }
                >
                  <Edit3 size={9} /> Edit
                </button>
              </div>
              <div className="bill-cell-stack" style={{ alignItems: 'center' }}>
                <span>{item.qty}</span>
                <button
                  className="bill-edit-mini"
                  onClick={() =>
                    setEditField({
                      key: 'itemQty',
                      itemId: item.id,
                      label: 'Qty',
                      value: String(item.qty),
                      numeric: true,
                    })
                  }
                >
                  <Edit3 size={9} /> Edit
                </button>
              </div>
              <div className="bill-cell-stack" style={{ alignItems: 'flex-end' }}>
                <span>{formatMoney(item.mrp)}</span>
                <button
                  className="bill-edit-mini"
                  onClick={() =>
                    setEditField({
                      key: 'itemMrp',
                      itemId: item.id,
                      label: 'MRP',
                      value: formatMoney(item.mrp),
                      numeric: true,
                    })
                  }
                >
                  <Edit3 size={9} /> Edit
                </button>
              </div>
              <span style={{ textAlign: 'right' }}>{formatMoney(item.disc)}</span>
              <span style={{ textAlign: 'right', fontWeight: 600 }}>{formatMoney(item.amount)}</span>
              <button
                onClick={() => deleteItem(item.id)}
                style={{ background: 'transparent', border: 'none', padding: 2, cursor: 'pointer' }}
                aria-label="Delete item"
              >
                <Trash2 size={14} color="#B3261E" />
              </button>
            </div>
          ))}

          <button className="bill-add-item-btn" onClick={() => setShowAddItem(true)}>
            <Plus size={15} /> Add Item
          </button>

          <div className="bill-total-row">
            <span>Total :</span>
            <span>{totalQty}</span>
            <span>{formatMoney(getPayableAmount(bill))}</span>
          </div>

          <div className="bill-summary-center">
            <div className="bill-summary-line">
              <strong>Basic Value :</strong>
              <span>{formatMoney(bill.basicValue)}</span>
            </div>
            <div className="bill-summary-line">
              <strong>Discount :</strong>
              <span>{formatMoney(bill.discount)}</span>
              <button
                className="bill-edit-mini"
                onClick={() =>
                  setEditField({
                    key: 'discount',
                    label: 'Discount',
                    value: formatMoney(bill.discount),
                    numeric: true,
                  })
                }
              >
                <Edit3 size={10} /> Edit
              </button>
            </div>
            <div className={`bill-summary-line ${bill.paymentMethod !== 'GPay' ? 'net' : ''}`}>
              <strong>Net Value :</strong>
              <span>{formatMoney(bill.netValue)}</span>
              <button
                className="bill-edit-mini"
                onClick={() =>
                  setEditField({
                    key: 'netValue',
                    label: 'Net Value',
                    value: formatMoney(bill.netValue),
                    numeric: true,
                  })
                }
              >
                <Edit3 size={10} /> Edit
              </button>
            </div>
            <div className={`bill-summary-line ${bill.paymentMethod === 'GPay' ? 'net' : ''}`}>
              <strong>Card Value :</strong>
              <span>{formatMoney(bill.cardValue)}</span>
              <button
                className="bill-edit-mini"
                onClick={() =>
                  setEditField({
                    key: 'cardValue',
                    label: 'Card Value',
                    value: formatMoney(bill.cardValue),
                    numeric: true,
                  })
                }
              >
                <Edit3 size={10} /> Edit
              </button>
            </div>

            <div className="bill-payment-row">
              <strong style={{ fontSize: 13 }}>Payment :</strong>
              {['Cash', 'GPay'].map((mode) => (
                <button
                  key={mode}
                  type="button"
                  className={`bill-payment-pill ${(bill.paymentMethod || 'Cash') === mode ? 'active' : ''}`}
                  onClick={() => selectPaymentMethod(mode)}
                >
                  {mode}
                </button>
              ))}
            </div>
          </div>

          <div className="bill-barcode-block">
            <svg width="190" height="52" viewBox={`0 0 ${totalBarUnits} 52`} preserveAspectRatio="none">
              {(() => {
                let xPos = 0;
                return barcodeBars.map((u, idx) => {
                  const x = xPos;
                  xPos += u;
                  return idx % 2 === 0 ? (
                    <rect key={idx} x={x} y="0" width={u} height="52" fill="#000000" />
                  ) : null;
                });
              })()}
            </svg>
            <strong style={{ fontSize: 18, marginTop: 4 }}>{bill.bNo}</strong>
          </div>

          <div className="bill-terms">
            *No Exchange on Discount Items *No Warranty for
            <br />
            Discount Items*
            <br />
            *Warranty Must Be Claimed at the Shop with Bill
            <br />* No Cash Refund
          </div>

          <button
            className="bill-generate-btn"
            onClick={handleGenerateAndDownload}
            disabled={isGenerating}
          >
            <span>{isGenerating ? 'Generating...' : 'Generate Bill'}</span>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
              <Download size={15} /> Download
            </span>
          </button>
        </div>
      </div>

      {/* Edit Field Modal */}
      {editField && (
        <BillEditFieldModal
          field={editField}
          onClose={() => setEditField(null)}
          onSave={(val) => {
            switch (editField.key) {
              case 'bNo':
                setBill((p) => ({ ...p, bNo: val.trim() || '/CM5396' }));
                break;
              case 'gstin':
                setBill((p) => ({ ...p, gstin: val.trim() }));
                break;
              case 'date':
                setBill((p) => ({ ...p, date: val.trim() }));
                break;
              case 'time':
                setBill((p) => ({ ...p, time: val.trim() }));
                break;
              case 'mobile':
                setBill((p) => ({ ...p, mobile: val.trim() }));
                break;
              case 'discount':
                applyDiscount(Number(val) || 0);
                break;
              case 'netValue':
                applyNetValue(Number(val) || 0);
                break;
              case 'cardValue':
                applyCardValue(Number(val) || 0);
                break;
              case 'itemName':
                updateItem(editField.itemId, { particulars: val.trim() || 'ITEM' });
                break;
              case 'itemSize':
                updateItem(editField.itemId, { size: val.trim() });
                break;
              case 'itemQty':
                updateItem(editField.itemId, { qty: Math.max(1, parseInt(val, 10) || 1) });
                break;
              case 'itemMrp':
                updateItem(editField.itemId, { mrp: round2(Math.max(0, Number(val) || 0)) });
                break;
              default:
                break;
            }
            setEditField(null);
          }}
        />
      )}

      {/* Add Item Modal */}
      {showAddItem && (
        <BillAddItemModal
          onClose={() => setShowAddItem(false)}
          onAdd={(p, s, q, m) => {
            addItem(p, s, q, m);
            setShowAddItem(false);
          }}
        />
      )}

      {/* Bill History Overlay */}
      {showHistory && (
        <div className="bill-overlay" style={{ zIndex: 90 }}>
          <div className="bill-topbar">
            <button className="bill-nav-btn" onClick={() => setShowHistory(false)}>
              <ArrowLeft size={16} />
              Back
            </button>
            <strong>Bill History (myStyleBills)</strong>
            <span style={{ width: 64 }} />
          </div>
          <div className="bill-sheet-wrap" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {savedBills.length === 0 && (
              <div className="bill-paper" style={{ textAlign: 'center', color: '#666' }}>
                <Receipt size={32} style={{ marginBottom: 6 }} />
                <div>No saved bills yet. Press Generate Bill / Download to save.</div>
              </div>
            )}
            {savedBills.map((item) => {
              const thumbSrc = item.imageBase64
                ? base64ToDataUri(item.imageBase64)
                : base64ToDataUri(renderBillFirestoreBase64(item));
              return (
                <div key={item.id} className="bill-history-card" onClick={() => setViewingBill(item)}>
                  <img
                    src={thumbSrc}
                    alt={item.bNo}
                    style={{
                      width: 60,
                      height: 88,
                      objectFit: 'cover',
                      borderRadius: 8,
                      border: '1px solid #ddd',
                    }}
                  />
                  <div style={{ flex: 1 }}>
                    <div style={{ fontWeight: 700, fontSize: 15 }}>BNo : {item.bNo}</div>
                    <div style={{ fontSize: 12, color: '#555' }}>
                      Date : {item.date} • Time : {item.time}
                    </div>
                    <div style={{ fontSize: 12, color: '#555' }}>
                      Mobile : {item.mobile || '—'}
                    </div>
                    <div style={{ fontWeight: 700, color: '#1B5E20', fontSize: 14, marginTop: 2 }}>
                      Payment : {item.paymentMethod || 'Cash'} • ₹ {formatMoney(getPayableAmount(item))}
                    </div>
                  </div>
                  <button
                    onClick={(e) => handleDeleteHistoryBill(item.id, e)}
                    style={{ background: 'transparent', border: 'none', padding: 8, cursor: 'pointer' }}
                    aria-label="Delete bill"
                  >
                    <Trash2 size={18} color="#C62828" />
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Full Bill Viewer Modal */}
      {viewingBill && (
        <div className="history-overlay" style={{ zIndex: 100 }}>
          <div className="history-list">
            <div className="modal-header">
              <div>
                <h3 className="modal-title" style={{ color: '#fff' }}>
                  BNo : {viewingBill.bNo}
                </h3>
                <div style={{ fontSize: 12, color: '#bbb' }}>
                  {viewingBill.date} • {viewingBill.time} • {viewingBill.paymentMethod || 'Cash'} • ₹ {formatMoney(getPayableAmount(viewingBill))}
                </div>
              </div>
              <button className="icon-circle-btn" onClick={() => setViewingBill(null)}>
                <X size={18} />
              </button>
            </div>
            <img
              src={
                viewingBill.imageBase64
                  ? base64ToDataUri(viewingBill.imageBase64)
                  : base64ToDataUri(renderBillFirestoreBase64(viewingBill))
              }
              alt={`Bill ${viewingBill.bNo}`}
              style={{ width: '100%', borderRadius: 10, background: '#fff' }}
            />
            <div className="action-btn-row">
              <button
                className="primary-gold-btn"
                onClick={() => shareBillImage(viewingBill)}
              >
                <Share2 size={16} /> Share
              </button>
              <button
                className="outlined-gold-btn"
                onClick={() => downloadBillImage(viewingBill)}
              >
                <Download size={16} /> Download
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function BillEditFieldModal({ field, onClose, onSave }) {
  const [val, setVal] = useState(field.value || '');
  return (
    <div className="modal-backdrop" style={{ zIndex: 110 }} onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">Edit {field.label}</h3>
          <button className="close-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <input
          type={field.numeric ? 'number' : 'text'}
          step={field.numeric ? 'any' : undefined}
          className="luxury-input"
          value={val}
          onChange={(e) => setVal(e.target.value)}
        />
        <div className="modal-actions">
          <button className="outlined-gold-btn" onClick={onClose}>
            Cancel
          </button>
          <button className="primary-gold-btn" onClick={() => onSave(val)}>
            Save
          </button>
        </div>
      </div>
    </div>
  );
}

function BillAddItemModal({ onClose, onAdd }) {
  const [particulars, setParticulars] = useState('');
  const [size, setSize] = useState('2');
  const [qty, setQty] = useState('1');
  const [mrp, setMrp] = useState('');

  return (
    <div className="modal-backdrop" style={{ zIndex: 110 }} onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">Add Item</h3>
          <button className="close-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <div>
          <label className="field-label">Item Particulars</label>
          <input
            className="luxury-input"
            value={particulars}
            onChange={(e) => setParticulars(e.target.value)}
            placeholder="e.g. HAWAI"
          />
        </div>
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
          <div>
            <label className="field-label">Sm (Size)</label>
            <input className="luxury-input" value={size} onChange={(e) => setSize(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Qty</label>
            <input
              type="number"
              className="luxury-input"
              value={qty}
              onChange={(e) => setQty(e.target.value)}
            />
          </div>
        </div>
        <div>
          <label className="field-label">MRP</label>
          <input
            type="number"
            step="any"
            className="luxury-input"
            value={mrp}
            onChange={(e) => setMrp(e.target.value)}
            placeholder="e.g. 299.00"
          />
        </div>
        <div className="modal-actions">
          <button className="outlined-gold-btn" onClick={onClose}>
            Cancel
          </button>
          <button className="primary-gold-btn" onClick={() => onAdd(particulars, size, qty, mrp)}>
            Add
          </button>
        </div>
      </div>
    </div>
  );
}
