import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  BadgeCheck,
  Bell,
  Calendar,
  Clock,
  Coffee,
  Coins,
  Download,
  Edit3,
  Eye,
  EyeOff,
  Globe,
  History,
  MoreVertical,
  Plus,
  Receipt,
  Scale,
  Share2,
  Tag,
  Trash2,
  TrendingDown,
  Truck,
  User,
  Wallet,
  X,
} from 'lucide-react';
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  onSnapshot,
  orderBy,
  query,
  setDoc,
} from 'firebase/firestore';
import { Capacitor } from '@capacitor/core';
import { Directory, Filesystem } from '@capacitor/filesystem';
import { Share } from '@capacitor/share';
import { db, LEDGERS_COLLECTION, SALESMEN_COLLECTION } from './firebase';
import {
  computeTotals,
  createEmptyLedger,
  createInitialSampleLedger,
  docToLedger,
  formatDisplayDate,
  KHARCHA_ICONS,
  ledgerToPayload,
  todayKey,
} from './ledgerModel';
import {
  base64ToDataUri,
  renderFirestoreSafeBase64,
  renderLedgerPngBlob,
} from './ledgerImageRenderer';

const CASH_ROWS = [
  { key: 'count500', label: '500', unit: 500, isCount: true },
  { key: 'count200', label: '200', unit: 200, isCount: true },
  { key: 'count100', label: '100', unit: 100, isCount: true },
  { key: 'count50', label: '50', unit: 50, isCount: true },
  { key: 'count20', label: '20', unit: 20, isCount: true },
  { key: 'count10', label: '10', unit: 10, isCount: true },
  { key: 'coinAmount', label: 'Coin', unit: 1, isCount: false },
  { key: 'otherAmount', label: 'Other', unit: 1, isCount: false },
];

function KharchaIcon({ type }) {
  switch (type) {
    case 'load':
      return <Truck size={14} color="#D4AF37" />;
    case 'offer':
      return <Tag size={14} color="#D4AF37" />;
    case 'tea':
      return <Coffee size={14} color="#D4AF37" />;
    case 'id':
      return <BadgeCheck size={14} color="#D4AF37" />;
    default:
      return <Receipt size={14} color="#D4AF37" />;
  }
}

export default function App() {
  const [ledger, setLedger] = useState(() => createInitialSampleLedger());
  const [historyList, setHistoryList] = useState([]);
  const [salesmen, setSalesmen] = useState([]);
  const [showSummary, setShowSummary] = useState(true);
  const [isSynced, setIsSynced] = useState(true);
  const [lastSavedAt, setLastSavedAt] = useState(Date.now());
  const [toast, setToast] = useState('');

  // Menus & Modals
  const [menuOpen, setMenuOpen] = useState(false);
  const [showNotifications, setShowNotifications] = useState(false);
  const [showEditSalesman, setShowEditSalesman] = useState(false);
  const [showAddSalesman, setShowAddSalesman] = useState(false);
  const [showCustomDateModal, setShowCustomDateModal] = useState(false);
  const [editingCashRow, setEditingCashRow] = useState(null);
  const [editingKharcha, setEditingKharcha] = useState(null);
  const [showAddKharcha, setShowAddKharcha] = useState(false);
  const [showHistory, setShowHistory] = useState(false);
  const [viewingHistoryItem, setViewingHistoryItem] = useState(null);

  const showToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3000);
  };

  // Load today's ledger directly from Firestore on open
  useEffect(() => {
    loadLedgerByDate(todayKey());
  }, []);

  // Listen to all date-wise documents in Firestore hisaab_ledgers
  useEffect(() => {
    const q = query(collection(db, LEDGERS_COLLECTION), orderBy('dateKey', 'desc'));
    const unsub = onSnapshot(
      q,
      (snapshot) => {
        const list = snapshot.docs.map((d) => docToLedger(d.id, d.data()));
        setHistoryList(list);
        setLedger((current) => {
          const remoteMatch = list.find((item) => item.dateKey === current.dateKey);
          if (remoteMatch && remoteMatch.updatedAt > current.updatedAt) {
            return remoteMatch;
          }
          return current;
        });
        setIsSynced(true);
      },
      () => {
        setIsSynced(false);
      }
    );
    return () => unsub();
  }, []);

  // Listen to saved salesmen in Firestore + localStorage fallback
  useEffect(() => {
    try {
      const cached = JSON.parse(localStorage.getItem('mystyle_salesmen') || '[]');
      if (Array.isArray(cached) && cached.length > 0) setSalesmen(cached);
    } catch {
      // Ignore cache parse error
    }
    const q = query(collection(db, SALESMEN_COLLECTION), orderBy('createdAt', 'asc'));
    const unsub = onSnapshot(q, (snapshot) => {
      const list = snapshot.docs
        .map((d) => ({
          name: (d.data().name || d.id || '').trim(),
          createdAt: d.data().createdAt || Date.now(),
        }))
        .filter((s) => s.name);
      setSalesmen(list);
      localStorage.setItem('mystyle_salesmen', JSON.stringify(list));
    });
    return () => unsub();
  }, []);

  async function handleAddSalesman(name) {
    const clean = name.trim();
    if (!clean) return;
    const entry = { name: clean, createdAt: Date.now() };
    setSalesmen((prev) => {
      const next = [...prev.filter((s) => s.name.toLowerCase() !== clean.toLowerCase()), entry];
      localStorage.setItem('mystyle_salesmen', JSON.stringify(next));
      return next;
    });
    persistLedger({ ...ledger, salesmanName: clean });
    try {
      await setDoc(doc(db, SALESMEN_COLLECTION, clean), entry, { merge: true });
    } catch {
      // Firestore offline cache will sync when online
    }
    showToast(`Added salesman: ${clean}`);
  }

  async function handleDeleteSalesman(name) {
    setSalesmen((prev) => {
      const next = prev.filter((s) => s.name !== name);
      localStorage.setItem('mystyle_salesmen', JSON.stringify(next));
      return next;
    });
    try {
      await deleteDoc(doc(db, SALESMEN_COLLECTION, name));
    } catch {
      // Firestore offline cache will sync when online
    }
    showToast(`Removed salesman: ${name}`);
  }

  async function handleSelectCustomDate(newDateKey) {
    if (!newDateKey || newDateKey === ledger.dateKey) return;
    try {
      const ref = doc(db, LEDGERS_COLLECTION, newDateKey);
      const snap = await getDoc(ref);
      if (snap.exists()) {
        setLedger(docToLedger(snap.id, snap.data()));
      } else {
        await persistLedger({
          ...ledger,
          dateKey: newDateKey,
          displayDate: formatDisplayDate(newDateKey),
          imageBase64: '',
        });
      }
      setIsSynced(true);
    } catch {
      await persistLedger({
        ...ledger,
        dateKey: newDateKey,
        displayDate: formatDisplayDate(newDateKey),
        imageBase64: '',
      });
    }
  }

  async function loadLedgerByDate(dateKey) {
    try {
      const ref = doc(db, LEDGERS_COLLECTION, dateKey);
      const snap = await getDoc(ref);
      if (snap.exists()) {
        setLedger(docToLedger(snap.id, snap.data()));
      } else {
        const initial =
          historyList.length === 0
            ? createInitialSampleLedger(dateKey)
            : createEmptyLedger(dateKey, ledger.salesmanName, ledger.joinTime);
        setLedger(initial);
        await setDoc(ref, ledgerToPayload(initial), { merge: true });
      }
      setIsSynced(true);
    } catch {
      setIsSynced(false);
    }
  }

  async function persistLedger(updated) {
    const stamped = { ...updated, updatedAt: Date.now() };
    setLedger(stamped);
    setLastSavedAt(stamped.updatedAt);
    try {
      const ref = doc(db, LEDGERS_COLLECTION, stamped.dateKey);
      await setDoc(ref, ledgerToPayload(stamped), { merge: true });
      setIsSynced(true);
    } catch {
      setIsSynced(false);
    }
  }

  async function saveBase64ImageToFirestore(targetLedger) {
    const base64 = renderFirestoreSafeBase64(targetLedger);
    const updated = { ...targetLedger, imageBase64: base64, updatedAt: Date.now() };
    const ref = doc(db, LEDGERS_COLLECTION, updated.dateKey);
    await setDoc(ref, { ...ledgerToPayload(updated), imageBase64: base64 }, { merge: true });
    if (updated.dateKey === ledger.dateKey) {
      setLedger(updated);
    }
    return base64;
  }

  function blobToBase64(blob) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader();
      reader.onloadend = () => {
        const result = String(reader.result || '');
        resolve(result.split(',')[1] || '');
      };
      reader.onerror = reject;
      reader.readAsDataURL(blob);
    });
  }

  async function handleDownloadPng(targetLedger = ledger) {
    try {
      const blob = await renderLedgerPngBlob(targetLedger);
      const fileName = `MyStyle_Hisaab_${targetLedger.dateKey}.png`;

      if (Capacitor.isNativePlatform()) {
        const fullBase64 = await blobToBase64(blob);
        await Filesystem.writeFile({
          path: `MyStyleHisaab/${fileName}`,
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

      await saveBase64ImageToFirestore(targetLedger);
      showToast('Downloaded PNG & saved Base64 to Firestore');
    } catch {
      showToast('Could not save image. Please try again.');
    }
  }

  async function handleShareImage(targetLedger = ledger) {
    try {
      const blob = await renderLedgerPngBlob(targetLedger);
      const fileName = `MyStyle_Hisaab_${targetLedger.dateKey}.png`;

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
          dialogTitle: 'Share Hisaab Image',
        });
      } else {
        const file = new File([blob], fileName, { type: 'image/png' });
        if (navigator.canShare && navigator.canShare({ files: [file] })) {
          await navigator.share({
            files: [file],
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

      await saveBase64ImageToFirestore(targetLedger);
      showToast('Shared image & saved Base64 PNG to Firestore');
    } catch {
      showToast('Could not share image. Please try again.');
    }
  }

  async function handleDeleteHistory(dateKey, e) {
    e.stopPropagation();
    try {
      await deleteDoc(doc(db, LEDGERS_COLLECTION, dateKey));
      if (ledger.dateKey === dateKey) {
        loadLedgerByDate(todayKey());
      }
      showToast(`Deleted ${dateKey}`);
    } catch {
      showToast('Could not delete record.');
    }
  }

  const { totalCash, totalKharcha, balance } = computeTotals(ledger);

  return (
    <div className="app-viewport">
      <div className="ledger-frame">
        {/* 1. TOP HEADER */}
        <header className="top-header">
          <div className="brand-logo-outer">
            <div className="brand-logo-inner">
              <span className="brand-logo-title">my style</span>
              <span className="brand-logo-sub">MULTI BRAND FOOTWEAR</span>
            </div>
          </div>

          <div className="header-brand-center">
            <h1 className="header-brand-name">
              <span className="white">My </span>
              <span className="gold">Style</span>
            </h1>
            <div className="header-footwear-row">
              <span className="hairline-gold" />
              <span className="footwear-sub">FOOTWEAR</span>
              <span className="hairline-gold right" />
            </div>
          </div>

          <div className="header-actions">
            <button
              className="icon-circle-btn"
              onClick={() => setShowNotifications(true)}
              aria-label="Firebase Auto-Save Status"
            >
              <Bell size={18} />
              <span className="notif-dot" />
            </button>

            <button
              className="icon-circle-btn"
              onClick={() => setMenuOpen((v) => !v)}
              aria-label="More Options"
            >
              <MoreVertical size={18} />
            </button>

            {menuOpen && (
              <div className="dropdown-menu">
                <button
                  className="dropdown-item"
                  onClick={() => {
                    setMenuOpen(false);
                    loadLedgerByDate(todayKey());
                  }}
                >
                  Today&apos;s Ledger
                </button>
                <button
                  className="dropdown-item gold"
                  onClick={() => {
                    setMenuOpen(false);
                    setShowHistory(true);
                  }}
                >
                  Old Data History
                </button>
                <button
                  className="dropdown-item danger"
                  onClick={() => {
                    setMenuOpen(false);
                    persistLedger(
                      createEmptyLedger(ledger.dateKey, ledger.salesmanName, ledger.joinTime)
                    );
                    showToast(`Reset ${ledger.displayDate}`);
                  }}
                >
                  Reset Current Day Counts
                </button>
              </div>
            )}
          </div>
        </header>

        <div className="glow-divider" />

        {/* 2. TITLE */}
        <section className="title-section">
          <h2 className="hisaab-title">Hisaab Kitaab</h2>
          <div className="subtitle-row">
            <span className="subtitle-line" />
            <span className="subtitle-text">DAILY SALES &amp; EXPENSE LEDGER</span>
            <span className="subtitle-line right" />
          </div>
        </section>

        {/* 3. SALESMAN CARD */}
        <section className="luxury-card salesman-card">
          <div className="salesman-main-row">
            <div className="avatar-circle">
              <User size={24} />
            </div>
            <div className="salesman-info">
              <div className="salesman-label">Salesman</div>
              <div className="salesman-name">{ledger.salesmanName}</div>
            </div>
            <div className="salesman-meta">
              <div className="meta-item">
                <Clock size={14} className="meta-icon" />
                <div>
                  <div className="meta-lbl">Join Time</div>
                  <div className="meta-val">{ledger.joinTime}</div>
                </div>
              </div>
              <button
                type="button"
                className="meta-item date-trigger-btn"
                onClick={() => setShowCustomDateModal(true)}
              >
                <Calendar size={14} className="meta-icon" />
                <div>
                  <div className="meta-lbl">Date</div>
                  <div className="meta-val" style={{ color: '#F3D078' }}>
                    {ledger.displayDate}
                  </div>
                </div>
              </button>
            </div>
            <button className="edit-pill-btn" onClick={() => setShowEditSalesman(true)}>
              <Edit3 size={14} />
              Edit
            </button>
          </div>

          <div className="salesman-chip-strip">
            <button className="chip-btn" onClick={() => setShowAddSalesman(true)}>
              + Add Salesman
            </button>
            {salesmen.map((item) => {
              const active = ledger.salesmanName.toLowerCase() === item.name.toLowerCase();
              return (
                <div key={item.name} className={`salesman-chip ${active ? 'active' : ''}`}>
                  <button
                    className="salesman-chip-select"
                    onClick={() => persistLedger({ ...ledger, salesmanName: item.name })}
                  >
                    {item.name}
                  </button>
                  <button
                    className="salesman-chip-del"
                    onClick={() => handleDeleteSalesman(item.name)}
                    aria-label={`Delete ${item.name}`}
                  >
                    <X size={12} />
                  </button>
                </div>
              );
            })}
          </div>
        </section>

        {/* 4 & 5. CASH COUNT & AAJ KA KHARCHA */}
        <section className="ledger-grid">
          {/* Left: Cash Count */}
          <div className="luxury-card ledger-col-card">
            <div>
              <div className="card-header">
                <div className="card-header-badge">
                  <Coins size={15} />
                </div>
                <div className="card-header-title">Cash Count</div>
              </div>

              {CASH_ROWS.map((row) => {
                const rawVal = Number(ledger[row.key]) || 0;
                const totalVal = rawVal * row.unit;
                return (
                  <button
                    key={row.key}
                    className="cash-row"
                    onClick={() => setEditingCashRow(row)}
                  >
                    <span className="cash-denom">{row.label}</span>
                    {row.label === 'Coin' ? (
                      <span className="cash-mult gold">
                        <Coins size={13} />
                      </span>
                    ) : (
                      <span className={`cash-mult ${row.label === 'Other' ? 'gold' : ''}`}>
                        {row.isCount ? `x ${rawVal}` : '+'}
                      </span>
                    )}
                    <span className="dotted-leader" />
                    <span className="cash-val">{totalVal}</span>
                  </button>
                );
              })}
            </div>

            <div className="total-bar gold">
              <span className="total-bar-lbl">Total</span>
              <span className="total-bar-val gold">
                <Wallet size={16} />
                {totalCash}
              </span>
            </div>
          </div>

          {/* Right: Aaj Ka Kharcha */}
          <div className="luxury-card ledger-col-card">
            <div>
              <div className="card-header">
                <div className="card-header-badge">
                  <Receipt size={15} />
                </div>
                <div className="card-header-title">
                  Aaj Ka
                  <span className="gold">Kharcha</span>
                </div>
                <span className="kharcha-tamil-lbl">( செலவு )</span>
              </div>

              {(ledger.kharchaItems || []).map((item) => (
                <button
                  key={item.id}
                  className="kharcha-row"
                  onClick={() => setEditingKharcha(item)}
                >
                  <KharchaIcon type={item.iconType} />
                  <span className="kharcha-name">{item.title}</span>
                  <span className="kharcha-amt">- {item.amount}</span>
                </button>
              ))}

              <button className="add-kharcha-btn" onClick={() => setShowAddKharcha(true)}>
                <Plus size={14} />
                Add Kharcha
              </button>
            </div>

            <div className="total-bar red">
              <span className="total-bar-lbl">Total</span>
              <span className="total-bar-val red">
                <TrendingDown size={16} />
                {totalKharcha}
              </span>
            </div>
          </div>
        </section>

        {/* 6. SUMMARY CARD */}
        <section className="luxury-card summary-card">
          <div className="summary-header">
            <div className="summary-title-group">
              <span className="summary-title-line" />
              <span className="summary-title">Summary</span>
              <span className="summary-title-line" />
            </div>
            <button
              className="show-hide-btn"
              onClick={() => setShowSummary((prev) => !prev)}
            >
              {showSummary ? <Eye size={13} color="#F3D078" /> : <EyeOff size={13} color="#F3D078" />}
              Show / Hide
            </button>
          </div>

          <div className="summary-cols">
            <div className="summary-col">
              <div className="summary-icon-badge cash">
                <Wallet size={14} />
              </div>
              <div className="summary-col-lbl">Cash</div>
              <div className="summary-col-val" style={{ color: '#5AD068' }}>
                {showSummary ? `₹ ${totalCash}` : '••••'}
              </div>
            </div>
            <div className="summary-divider" />
            <div className="summary-col">
              <div className="summary-icon-badge kharcha">
                <TrendingDown size={14} />
              </div>
              <div className="summary-col-lbl">Kharcha</div>
              <div className="summary-col-val" style={{ color: '#FF5252' }}>
                {showSummary ? totalKharcha : '••••'}
              </div>
            </div>
            <div className="summary-divider" />
            <div className="summary-col">
              <div className="summary-icon-badge balance">
                <Scale size={14} />
              </div>
              <div className="summary-col-lbl">Balance</div>
              <div
                className="summary-col-val"
                style={{ color: balance >= 0 ? '#F3D078' : '#E68A3E' }}
              >
                {showSummary ? balance : '••••'}
              </div>
            </div>
          </div>
        </section>

        {/* 7 & 9. SHARE, DOWNLOAD & FOOTER */}
        <section className="bottom-actions">
          <div className="action-btn-row">
            <button className="primary-gold-btn" onClick={() => handleShareImage(ledger)}>
              <Share2 size={17} />
              Share Image
            </button>
            <button className="outlined-gold-btn" onClick={() => handleDownloadPng(ledger)}>
              <Download size={17} />
              Download PNG
            </button>
          </div>

          <div className="glow-divider" style={{ width: '70%', marginTop: 12 }} />

          <a
            className="footer-link"
            href="https://www.shafeeqss.fun"
            target="_blank"
            rel="noreferrer"
          >
            <Globe size={15} />
            www.shafeeqss.fun
          </a>
        </section>
      </div>

      {/* Floating History Button */}
      <button
        className="floating-history-btn"
        onClick={() => setShowHistory(true)}
        aria-label="Open Old Data History"
      >
        <History size={22} />
      </button>

      {/* Add Salesman Modal */}
      {showAddSalesman && (
        <AddSalesmanModal
          onClose={() => setShowAddSalesman(false)}
          onSave={(newName) => {
            handleAddSalesman(newName);
            setShowAddSalesman(false);
          }}
        />
      )}

      {/* Custom Date Modal */}
      {showCustomDateModal && (
        <CustomDateModal
          initialDateKey={ledger.dateKey}
          onClose={() => setShowCustomDateModal(false)}
          onSelect={(newDateKey) => {
            handleSelectCustomDate(newDateKey);
            setShowCustomDateModal(false);
          }}
        />
      )}

      {/* Edit Salesman & Date Modal */}
      {showEditSalesman && (
        <EditSalesmanModal
          ledger={ledger}
          onClose={() => setShowEditSalesman(false)}
          onSave={async (name, joinTime, newDateKey) => {
            setShowEditSalesman(false);
            if (newDateKey !== ledger.dateKey) {
              const ref = doc(db, LEDGERS_COLLECTION, newDateKey);
              const snap = await getDoc(ref);
              const base = snap.exists()
                ? docToLedger(snap.id, snap.data())
                : { ...ledger, dateKey: newDateKey, imageBase64: '' };
              await persistLedger({
                ...base,
                salesmanName: name || 'Salesman Name',
                joinTime: joinTime || '09:30 AM',
                displayDate: formatDisplayDate(newDateKey),
              });
            } else {
              await persistLedger({
                ...ledger,
                salesmanName: name || 'Salesman Name',
                joinTime: joinTime || '09:30 AM',
              });
            }
          }}
        />
      )}

      {/* Edit Cash Row Modal */}
      {editingCashRow && (
        <EditCashModal
          row={editingCashRow}
          initialValue={Number(ledger[editingCashRow.key]) || 0}
          onClose={() => setEditingCashRow(null)}
          onSave={(val) => {
            persistLedger({ ...ledger, [editingCashRow.key]: val });
            setEditingCashRow(null);
          }}
        />
      )}

      {/* Add / Edit Kharcha Modal */}
      {(showAddKharcha || editingKharcha) && (
        <EditKharchaModal
          item={editingKharcha}
          onClose={() => {
            setShowAddKharcha(false);
            setEditingKharcha(null);
          }}
          onSave={(title, amount, iconType) => {
            const items = editingKharcha
              ? ledger.kharchaItems.map((it) =>
                  it.id === editingKharcha.id ? { ...it, title, amount, iconType } : it
                )
              : [
                  ...(ledger.kharchaItems || []),
                  { id: String(Date.now()), title, amount, iconType },
                ];
            persistLedger({ ...ledger, kharchaItems: items });
            setShowAddKharcha(false);
            setEditingKharcha(null);
          }}
          onDelete={
            editingKharcha
              ? () => {
                  const items = ledger.kharchaItems.filter((it) => it.id !== editingKharcha.id);
                  persistLedger({ ...ledger, kharchaItems: items });
                  setEditingKharcha(null);
                }
              : null
          }
        />
      )}

      {/* Notifications / Firebase Sync Modal */}
      {showNotifications && (
        <div className="modal-backdrop" onClick={() => setShowNotifications(false)}>
          <div className="modal-box" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h3 className="modal-title">Firebase Auto-Save Status</h3>
              <button className="close-btn" onClick={() => setShowNotifications(false)}>
                <X size={20} />
              </button>
            </div>
            <div className="luxury-card" style={{ padding: 12 }}>
              <div style={{ fontWeight: 700, color: isSynced ? '#5AD068' : '#F3D078' }}>
                {isSynced ? 'Firestore Connected & Auto-Saved' : 'Offline Cache Active'}
              </div>
              <div style={{ fontSize: 12, color: '#B3AA99', marginTop: 4 }}>
                Date Key: {ledger.dateKey} • {new Date(lastSavedAt).toLocaleTimeString()}
              </div>
            </div>
            <div className="luxury-card" style={{ padding: 12, fontSize: 13 }}>
              <div style={{ color: '#5AD068' }}>• Cash: ₹ {totalCash}</div>
              <div style={{ color: '#E55D54' }}>• Kharcha: ₹ {totalKharcha}</div>
              <div style={{ color: '#F3D078', fontWeight: 700 }}>• Balance: ₹ {balance}</div>
            </div>
            <button className="primary-gold-btn" onClick={() => setShowNotifications(false)}>
              Done
            </button>
          </div>
        </div>
      )}

      {/* Old Data History Screen */}
      {showHistory && (
        <div className="history-overlay">
          <div className="history-list">
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <button className="icon-circle-btn" onClick={() => setShowHistory(false)}>
                <ArrowLeft size={18} />
              </button>
              <div>
                <h2 className="modal-title">Old Hisaab History</h2>
                <div style={{ fontSize: 12, color: '#B3AA99' }}>
                  Tap any date to view full Hisaab image from Firestore
                </div>
              </div>
            </div>

            {historyList.length === 0 && (
              <div className="luxury-card" style={{ padding: 24, textAlign: 'center', color: '#B3AA99' }}>
                No saved ledgers yet. Changes auto-save automatically.
              </div>
            )}

            {historyList.map((item) => {
              const totals = computeTotals(item);
              const thumbSrc = item.imageBase64
                ? base64ToDataUri(item.imageBase64)
                : base64ToDataUri(renderFirestoreSafeBase64(item));
              return (
                <div
                  key={item.dateKey}
                  className="luxury-card history-card"
                  onClick={() => setViewingHistoryItem(item)}
                >
                  <img className="history-thumb" src={thumbSrc} alt={item.displayDate} />
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                      <strong style={{ fontFamily: 'var(--font-serif)', color: '#F3D078', fontSize: 17 }}>
                        {item.displayDate}
                      </strong>
                      {item.imageBase64 && (
                        <span
                          style={{
                            fontSize: 9,
                            fontWeight: 700,
                            color: '#5AD068',
                            background: 'rgba(90,208,104,0.16)',
                            padding: '2px 6px',
                            borderRadius: 6,
                          }}
                        >
                          SAVED PNG
                        </span>
                      )}
                    </div>
                    <div style={{ fontSize: 13, margin: '4px 0' }}>{item.salesmanName}</div>
                    <div style={{ display: 'flex', gap: 12, fontSize: 12.5, fontWeight: 700 }}>
                      <span style={{ color: '#5AD068' }}>₹{totals.totalCash}</span>
                      <span style={{ color: '#FF5252' }}>-{totals.totalKharcha}</span>
                      <span style={{ color: totals.balance >= 0 ? '#F3D078' : '#E68A3E' }}>
                        Bal {totals.balance}
                      </span>
                    </div>
                    <div style={{ display: 'flex', gap: 8, marginTop: 8 }}>
                      <button
                        className="chip-btn"
                        onClick={(e) => {
                          e.stopPropagation();
                          setLedger(item);
                          setShowHistory(false);
                        }}
                      >
                        Load in Editor
                      </button>
                      <button
                        className="close-btn"
                        onClick={(e) => handleDeleteHistory(item.dateKey, e)}
                        aria-label="Delete"
                      >
                        <Trash2 size={16} color="#E55D54" />
                      </button>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Full History Image Viewer */}
      {viewingHistoryItem && (
        <div className="history-overlay" style={{ zIndex: 70 }}>
          <div className="history-list">
            <div className="modal-header">
              <div>
                <h3 className="modal-title">{viewingHistoryItem.displayDate}</h3>
                <div style={{ fontSize: 12, color: '#B3AA99' }}>{viewingHistoryItem.salesmanName}</div>
              </div>
              <button className="icon-circle-btn" onClick={() => setViewingHistoryItem(null)}>
                <X size={18} />
              </button>
            </div>
            <img
              src={
                viewingHistoryItem.imageBase64
                  ? base64ToDataUri(viewingHistoryItem.imageBase64)
                  : base64ToDataUri(renderFirestoreSafeBase64(viewingHistoryItem))
              }
              alt={`Hisaab ${viewingHistoryItem.displayDate}`}
              style={{ width: '100%', borderRadius: 14, border: '1px solid #8E6E2E' }}
            />
            <div className="action-btn-row">
              <button
                className="primary-gold-btn"
                onClick={() => handleShareImage(viewingHistoryItem)}
              >
                <Share2 size={16} />
                Share
              </button>
              <button
                className="outlined-gold-btn"
                onClick={() => handleDownloadPng(viewingHistoryItem)}
              >
                <Download size={16} />
                Download
              </button>
            </div>
          </div>
        </div>
      )}

      {toast && <div className="toast-banner">{toast}</div>}
    </div>
  );
}

function AddSalesmanModal({ onClose, onSave }) {
  const [name, setName] = useState('');
  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">Add Salesman</h3>
          <button className="close-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <div>
          <label className="field-label">Salesman Name</label>
          <input
            className="luxury-input"
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Enter new salesman name"
          />
        </div>
        <div className="modal-actions">
          <button className="outlined-gold-btn" onClick={onClose}>
            Cancel
          </button>
          <button
            className="primary-gold-btn"
            onClick={() => name.trim() && onSave(name.trim())}
          >
            Save
          </button>
        </div>
      </div>
    </div>
  );
}

function CustomDateModal({ initialDateKey, onClose, onSelect }) {
  const [dateKey, setDateKey] = useState(initialDateKey);
  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">Select Custom Date</h3>
          <button className="close-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <div>
          <label className="field-label">Report Date</label>
          <input
            type="date"
            className="luxury-input"
            value={dateKey}
            onChange={(e) => setDateKey(e.target.value)}
          />
        </div>
        <div className="modal-actions">
          <button className="outlined-gold-btn" onClick={onClose}>
            Cancel
          </button>
          <button
            className="primary-gold-btn"
            onClick={() => dateKey && onSelect(dateKey)}
          >
            Apply Date
          </button>
        </div>
      </div>
    </div>
  );
}

function EditSalesmanModal({ ledger, onClose, onSave }) {
  const [name, setName] = useState(ledger.salesmanName);
  const [joinTime, setJoinTime] = useState(ledger.joinTime);
  const [dateKey, setDateKey] = useState(ledger.dateKey);
  const presets = ['09:00 AM', '09:30 AM', '10:00 AM', '10:30 AM', '11:00 AM'];

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">Edit Salesman &amp; Date</h3>
          <button className="close-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <div>
          <label className="field-label">Salesman Name</label>
          <input
            className="luxury-input"
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
        </div>
        <div>
          <label className="field-label">Join Time</label>
          <input
            className="luxury-input"
            value={joinTime}
            onChange={(e) => setJoinTime(e.target.value)}
          />
        </div>
        <div className="chip-row">
          {presets.map((p) => (
            <button
              key={p}
              className={`chip-btn ${joinTime === p ? 'active' : ''}`}
              onClick={() => setJoinTime(p)}
            >
              {p}
            </button>
          ))}
        </div>
        <div>
          <label className="field-label">Ledger Date</label>
          <input
            type="date"
            className="luxury-input"
            value={dateKey}
            onChange={(e) => setDateKey(e.target.value)}
          />
        </div>
        <div className="modal-actions">
          <button className="outlined-gold-btn" onClick={onClose}>
            Cancel
          </button>
          <button
            className="primary-gold-btn"
            onClick={() => onSave(name.trim(), joinTime.trim(), dateKey)}
          >
            Apply
          </button>
        </div>
      </div>
    </div>
  );
}

function EditCashModal({ row, initialValue, onClose, onSave }) {
  const [val, setVal] = useState(String(initialValue));
  const num = Math.max(0, Number(val) || 0);
  const quick = row.isCount ? [0, 1, 2, 5, 10, 20] : [0, 10, 50, 100, 200, 500];

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">
            {row.isCount ? `Edit ₹${row.label} Notes` : `Edit ${row.label} Amount`}
          </h3>
          <button className="close-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <input
          type="number"
          min="0"
          className="luxury-input"
          value={val}
          onChange={(e) => setVal(e.target.value)}
        />
        <div className="chip-row">
          {quick.map((q) => (
            <button
              key={q}
              className={`chip-btn ${num === q ? 'active' : ''}`}
              onClick={() => setVal(String(q))}
            >
              {q}
            </button>
          ))}
        </div>
        <div style={{ color: '#F3D078', fontWeight: 700, fontSize: 14 }}>
          Calculated Total: ₹ {num * row.unit}
        </div>
        <div className="modal-actions">
          <button className="outlined-gold-btn" onClick={onClose}>
            Cancel
          </button>
          <button className="primary-gold-btn" onClick={() => onSave(num)}>
            Update
          </button>
        </div>
      </div>
    </div>
  );
}

function EditKharchaModal({ item, onClose, onSave, onDelete }) {
  const [title, setTitle] = useState(item?.title || '');
  const [amount, setAmount] = useState(item ? String(item.amount) : '');
  const [iconType, setIconType] = useState(item?.iconType || 'other');

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">{item ? 'Edit Kharcha' : 'Add Kharcha'}</h3>
          <button className="close-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <div className="chip-row">
          {KHARCHA_ICONS.map((k) => (
            <button
              key={k.key}
              className={`chip-btn ${iconType === k.key ? 'active' : ''}`}
              onClick={() => {
                setIconType(k.key);
                if (!title.trim()) setTitle(k.label);
              }}
            >
              {k.label}
            </button>
          ))}
        </div>
        <div>
          <label className="field-label">Expense Name</label>
          <input
            className="luxury-input"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Load, Offer, Tea..."
          />
        </div>
        <div>
          <label className="field-label">Amount (₹)</label>
          <input
            type="number"
            min="0"
            className="luxury-input"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />
        </div>
        {onDelete && (
          <button
            className="outlined-gold-btn"
            style={{ borderColor: '#E55D54', color: '#FF5252' }}
            onClick={onDelete}
          >
            <Trash2 size={16} />
            Remove Expense
          </button>
        )}
        <div className="modal-actions">
          <button className="outlined-gold-btn" onClick={onClose}>
            Cancel
          </button>
          <button
            className="primary-gold-btn"
            onClick={() => onSave(title.trim() || 'Expense', Math.max(0, Number(amount) || 0), iconType)}
          >
            Save
          </button>
        </div>
      </div>
    </div>
  );
}
