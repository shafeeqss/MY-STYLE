import React, { useEffect, useRef, useState } from 'react';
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
import {
  db,
  LEDGERS_COLLECTION,
  SALESMAN_LEDGERS_COLLECTION,
  SALESMEN_COLLECTION,
} from './firebase';
import {
  computeTotals,
  createDefaultSalesman,
  createEmptyLedger,
  DEFAULT_SALESMAN_ID,
  docToLedger,
  formatDisplayDate,
  KHARCHA_ICONS,
  ledgerToPayload,
  makeEntryKey,
  todayKey,
} from './ledgerModel';
import {
  base64ToDataUri,
  renderFirestoreSafeBase64,
  renderLedgerPngBlob,
} from './ledgerImageRenderer';
import './bill.css';
import { SecretBillPage, SecretPinModal } from './BillFeature';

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
  const [salesmen, setSalesmen] = useState(() => {
    try {
      const cached = JSON.parse(localStorage.getItem('mystyle_salesmen_v2') || '[]');
      if (Array.isArray(cached) && cached.length > 0) return cached;
    } catch {
      // Ignore cache error
    }
    return [createDefaultSalesman()];
  });
  const [selectedSalesmanId, setSelectedSalesmanId] = useState(() => salesmen[0]?.id || DEFAULT_SALESMAN_ID);
  const [ledgersBySalesman, setLedgersBySalesman] = useState({});
  const [historyList, setHistoryList] = useState([]);
  const [showSummary, setShowSummary] = useState(true);
  const [isSynced, setIsSynced] = useState(true);
  const [lastSavedAt, setLastSavedAt] = useState(Date.now());
  const [toast, setToast] = useState('');

  const [menuOpen, setMenuOpen] = useState(false);
  const [showNotifications, setShowNotifications] = useState(false);
  const [editingSalesman, setEditingSalesman] = useState(null);
  const [showAddSalesman, setShowAddSalesman] = useState(false);
  const [dateTargetSalesmanId, setDateTargetSalesmanId] = useState(null);
  const [editingCashRow, setEditingCashRow] = useState(null);
  const [editingKharcha, setEditingKharcha] = useState(null);
  const [showAddKharcha, setShowAddKharcha] = useState(false);
  const [showHistory, setShowHistory] = useState(false);
  const [viewingHistoryItem, setViewingHistoryItem] = useState(null);
  const [showSecretPin, setShowSecretPin] = useState(false);
  const [showSecretBill, setShowSecretBill] = useState(false);
  const logoHoldTimerRef = useRef(null);

  const clearLogoHold = () => {
    if (logoHoldTimerRef.current) {
      clearTimeout(logoHoldTimerRef.current);
      logoHoldTimerRef.current = null;
    }
  };

  const startLogoHold = () => {
    clearLogoHold();
    logoHoldTimerRef.current = setTimeout(() => {
      logoHoldTimerRef.current = null;
      setShowSecretPin(true);
    }, 3000);
  };

  useEffect(() => () => clearLogoHold(), []);

  const showToast = (msg) => {
    setToast(msg);
    setTimeout(() => setToast(''), 3000);
  };

  // Load ledgers for all salesmen on mount
  useEffect(() => {
    salesmen.forEach((s) => loadSalesmanLedger(s));
    const qSalesmen = query(collection(db, SALESMEN_COLLECTION), orderBy('sortOrder', 'asc'));
    const unsubS = onSnapshot(
      qSalesmen,
      (snapshot) => {
        const list = snapshot.docs
          .map((d) => {
            const data = d.data();
            return {
              id: data.id || d.id,
              name: (data.name || d.id || '').trim(),
              defaultJoinTime: data.defaultJoinTime || '09:30 AM',
              activeDateKey: data.activeDateKey || todayKey(),
              dayType: data.dayType === 'HALF' ? 'HALF' : 'FULL',
              sortOrder: Number(data.sortOrder) || 0,
              createdAt: Number(data.createdAt) || Date.now(),
            };
          })
          .filter((s) => s.name);
        if (list.length > 0) {
          setSalesmen(list);
          localStorage.setItem('mystyle_salesmen_v2', JSON.stringify(list));
          list.forEach((s) => loadSalesmanLedger(s));
        } else {
          const def = createDefaultSalesman();
          setDoc(doc(db, SALESMEN_COLLECTION, def.id), def, { merge: true }).catch(() => {});
        }
        setIsSynced(true);
      },
      () => setIsSynced(false)
    );

    const qReports = query(collection(db, LEDGERS_COLLECTION), orderBy('dateKey', 'desc'));
    const unsubR = onSnapshot(
      qReports,
      (snapshot) => {
        const list = snapshot.docs.map((d) => ({
          dateKey: d.data().dateKey || d.id,
          displayDate: d.data().displayDate || formatDisplayDate(d.id),
          salesmanName: d.data().salesmanName || 'HALEED',
          totalCash: Number(d.data().totalCash) || 0,
          totalKharcha: Number(d.data().totalKharcha) || 0,
          balance: Number(d.data().balance) || 0,
          imageBase64: d.data().imageBase64 || '',
          updatedAt: Number(d.data().updatedAt) || Date.now(),
        }));
        setHistoryList(list);
      },
      () => setIsSynced(false)
    );

    const qEntries = query(collection(db, SALESMAN_LEDGERS_COLLECTION));
    const unsubE = onSnapshot(qEntries, (snapshot) => {
      const remoteEntries = snapshot.docs.map((d) => docToLedger(d.id, d.data()));
      setLedgersBySalesman((prev) => {
        const next = { ...prev };
        let changed = false;
        salesmen.forEach((s) => {
          const key = makeEntryKey(s.activeDateKey, s.id);
          const match = remoteEntries.find((e) => e.entryKey === key);
          if (match && (!next[s.id] || match.updatedAt > (next[s.id].updatedAt || 0))) {
            next[s.id] = match;
            changed = true;
          }
        });
        return changed ? next : prev;
      });
    });

    return () => {
      unsubS();
      unsubR();
      unsubE();
    };
  }, []);

  async function loadSalesmanLedger(salesman) {
    const key = makeEntryKey(salesman.activeDateKey, salesman.id);
    try {
      const cached = localStorage.getItem(`mystyle_entry_${key}`);
      if (cached) {
        const parsed = JSON.parse(cached);
        setLedgersBySalesman((prev) => ({ ...prev, [salesman.id]: parsed }));
      }
      const ref = doc(db, SALESMAN_LEDGERS_COLLECTION, key);
      const snap = await getDoc(ref);
      if (snap.exists()) {
        const loaded = docToLedger(snap.id, snap.data());
        setLedgersBySalesman((prev) => ({ ...prev, [salesman.id]: loaded }));
        localStorage.setItem(`mystyle_entry_${key}`, JSON.stringify(loaded));
      } else {
        const fresh = createEmptyLedger(
          salesman.activeDateKey,
          salesman.id,
          salesman.name,
          salesman.defaultJoinTime,
          salesman.dayType
        );
        setLedgersBySalesman((prev) => ({ ...prev, [salesman.id]: prev[salesman.id] || fresh }));
      }
    } catch {
      setIsSynced(false);
    }
  }

  function getOrderedActiveLedgers(customSalesmen = salesmen, customMap = ledgersBySalesman) {
    return customSalesmen.map(
      (s) =>
        customMap[s.id] ||
        createEmptyLedger(s.activeDateKey, s.id, s.name, s.defaultJoinTime, s.dayType)
    );
  }

  const activeSalesman =
    salesmen.find((s) => s.id === selectedSalesmanId) || salesmen[0] || createDefaultSalesman();
  const activeLedger =
    ledgersBySalesman[activeSalesman.id] ||
    createEmptyLedger(
      activeSalesman.activeDateKey,
      activeSalesman.id,
      activeSalesman.name,
      activeSalesman.defaultJoinTime,
      activeSalesman.dayType
    );

  async function persistSalesmanLedger(updated, customSalesmen = salesmen) {
    const stamped = { ...updated, updatedAt: Date.now() };
    const nextMap = { ...ledgersBySalesman, [stamped.salesmanId]: stamped };
    setLedgersBySalesman(nextMap);
    setLastSavedAt(stamped.updatedAt);
    localStorage.setItem(`mystyle_entry_${stamped.entryKey}`, JSON.stringify(stamped));
    try {
      await setDoc(doc(db, SALESMAN_LEDGERS_COLLECTION, stamped.entryKey), ledgerToPayload(stamped), {
        merge: true,
      });
      await saveCombinedReport(stamped.dateKey, getOrderedActiveLedgers(customSalesmen, nextMap));
      setIsSynced(true);
    } catch {
      setIsSynced(false);
    }
  }

  async function saveCombinedReport(dateKey, orderedLedgers, imageBase64 = '') {
    const totals = orderedLedgers.reduce(
      (acc, item) => {
        const t = computeTotals(item);
        acc.cash += t.totalCash;
        acc.kharcha += t.totalKharcha;
        return acc;
      },
      { cash: 0, kharcha: 0 }
    );
    const payload = {
      dateKey,
      displayDate: formatDisplayDate(dateKey),
      salesmanName: orderedLedgers.map((l) => l.salesmanName).join(', '),
      totalCash: totals.cash,
      totalKharcha: totals.kharcha,
      balance: totals.cash - totals.kharcha,
      updatedAt: Date.now(),
    };
    if (imageBase64) payload.imageBase64 = imageBase64;
    await setDoc(doc(db, LEDGERS_COLLECTION, dateKey), payload, { merge: true });
  }

  async function handleAddSalesman(name) {
    const clean = name.trim();
    if (!clean) return;
    const nextSort = Math.max(0, ...salesmen.map((s) => s.sortOrder || 0)) + 1;
    const newSalesman = {
      id: `salesman_${Date.now().toString(36)}`,
      name: clean,
      defaultJoinTime: '09:00 AM',
      activeDateKey: activeSalesman.activeDateKey || todayKey(),
      dayType: 'FULL',
      sortOrder: nextSort,
      createdAt: Date.now(),
    };
    const nextSalesmen = [...salesmen, newSalesman];
    setSalesmen(nextSalesmen);
    localStorage.setItem('mystyle_salesmen_v2', JSON.stringify(nextSalesmen));
    setSelectedSalesmanId(newSalesman.id);

    const freshLedger = createEmptyLedger(
      newSalesman.activeDateKey,
      newSalesman.id,
      newSalesman.name,
      newSalesman.defaultJoinTime,
      'FULL'
    );
    await persistSalesmanLedger(freshLedger, nextSalesmen);
    try {
      await setDoc(doc(db, SALESMEN_COLLECTION, newSalesman.id), newSalesman, { merge: true });
    } catch {
      setIsSynced(false);
    }
    showToast(`Added salesman: ${clean}`);
  }

  async function handleDayTypeChange(salesmanId, dayType) {
    const target = salesmen.find((s) => s.id === salesmanId);
    if (!target || target.dayType === dayType) return;
    const updatedSalesman = { ...target, dayType };
    const nextSalesmen = salesmen.map((s) => (s.id === salesmanId ? updatedSalesman : s));
    setSalesmen(nextSalesmen);
    localStorage.setItem('mystyle_salesmen_v2', JSON.stringify(nextSalesmen));

    const currentEntry =
      ledgersBySalesman[salesmanId] ||
      createEmptyLedger(
        updatedSalesman.activeDateKey,
        updatedSalesman.id,
        updatedSalesman.name,
        updatedSalesman.defaultJoinTime,
        dayType
      );
    await persistSalesmanLedger({ ...currentEntry, dayType }, nextSalesmen);
    setDoc(doc(db, SALESMEN_COLLECTION, updatedSalesman.id), updatedSalesman, { merge: true }).catch(
      () => {}
    );
  }

  async function handleUpdateSingleSalesman(salesmanId, name, joinTime, newDateKey) {
    const target = salesmen.find((s) => s.id === salesmanId);
    if (!target) return;
    const cleanName = name.trim() || target.name;
    const cleanTime = joinTime.trim() || target.defaultJoinTime;
    const updatedSalesman = {
      ...target,
      name: cleanName,
      defaultJoinTime: cleanTime,
      activeDateKey: newDateKey,
    };
    const nextSalesmen = salesmen.map((s) => (s.id === salesmanId ? updatedSalesman : s));
    setSalesmen(nextSalesmen);
    localStorage.setItem('mystyle_salesmen_v2', JSON.stringify(nextSalesmen));

    const key = makeEntryKey(newDateKey, salesmanId);
    let baseEntry = ledgersBySalesman[salesmanId];
    if (newDateKey !== target.activeDateKey) {
      try {
        const snap = await getDoc(doc(db, SALESMAN_LEDGERS_COLLECTION, key));
        if (snap.exists()) {
          baseEntry = docToLedger(snap.id, snap.data());
        }
      } catch {
        // Keep current entry
      }
    }
    const nextEntry = {
      ...(baseEntry ||
        createEmptyLedger(newDateKey, salesmanId, cleanName, cleanTime, target.dayType)),
      entryKey: key,
      dateKey: newDateKey,
      displayDate: formatDisplayDate(newDateKey),
      salesmanName: cleanName,
      joinTime: cleanTime,
      dayType: target.dayType,
    };
    await persistSalesmanLedger(nextEntry, nextSalesmen);
    setDoc(doc(db, SALESMEN_COLLECTION, updatedSalesman.id), updatedSalesman, { merge: true }).catch(
      () => {}
    );
  }

  async function handleDeleteSalesman(salesmanId) {
    if (salesmen.length <= 1) {
      showToast('At least 1 salesman box is required');
      return;
    }
    const nextSalesmen = salesmen.filter((s) => s.id !== salesmanId);
    setSalesmen(nextSalesmen);
    localStorage.setItem('mystyle_salesmen_v2', JSON.stringify(nextSalesmen));
    if (selectedSalesmanId === salesmanId) {
      setSelectedSalesmanId(nextSalesmen[0].id);
    }
    deleteDoc(doc(db, SALESMEN_COLLECTION, salesmanId)).catch(() => {});
    showToast('Salesman removed');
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

  async function handleDownloadPng(dateKey = activeLedger.dateKey, customLedgers = null) {
    try {
      const ordered = customLedgers || getOrderedActiveLedgers();
      const blob = await renderLedgerPngBlob(dateKey, ordered);
      const fileName = `MyStyle_Hisaab_${dateKey}.png`;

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

      const base64 = renderFirestoreSafeBase64(dateKey, ordered);
      await saveCombinedReport(dateKey, ordered, base64);
      showToast('Downloaded PNG & saved Base64 to Firestore');
    } catch {
      showToast('Could not save image. Please try again.');
    }
  }

  async function handleShareImage(dateKey = activeLedger.dateKey, customLedgers = null) {
    try {
      const ordered = customLedgers || getOrderedActiveLedgers();
      const blob = await renderLedgerPngBlob(dateKey, ordered);
      const fileName = `MyStyle_Hisaab_${dateKey}.png`;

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

      const base64 = renderFirestoreSafeBase64(dateKey, ordered);
      await saveCombinedReport(dateKey, ordered, base64);
      showToast('Shared image & saved Base64 PNG to Firestore');
    } catch {
      showToast('Could not share image. Please try again.');
    }
  }

  async function handleDeleteHistory(dateKey, e) {
    e.stopPropagation();
    try {
      await deleteDoc(doc(db, LEDGERS_COLLECTION, dateKey));
      showToast(`Deleted ${dateKey}`);
    } catch {
      showToast('Could not delete record.');
    }
  }

  const { totalCash, totalKharcha, balance } = computeTotals(activeLedger);

  return (
    <div className="app-viewport">
      <div className="ledger-frame">
        {/* 1. TOP HEADER */}
        <header className="top-header">
          <div
            className="brand-logo-outer"
            onPointerDown={startLogoHold}
            onPointerUp={clearLogoHold}
            onPointerLeave={clearLogoHold}
            onPointerCancel={clearLogoHold}
            onContextMenu={(e) => e.preventDefault()}
            style={{ touchAction: 'none', userSelect: 'none' }}
          >
            <div className="brand-logo-inner">
              <span className="brand-logo-title">my style</span>
              <span className="brand-logo-sub">FOOTWEAR</span>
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
                    setDateTargetSalesmanId('__ALL__');
                  }}
                >
                  Switch Date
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
                    persistSalesmanLedger(
                      createEmptyLedger(
                        activeLedger.dateKey,
                        activeLedger.salesmanId,
                        activeLedger.salesmanName,
                        activeLedger.joinTime,
                        activeLedger.dayType
                      )
                    );
                    showToast(`Reset ${activeLedger.salesmanName}`);
                  }}
                >
                  Reset Selected Salesman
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

        {/* 3. ALL SALESMAN BOXES STACKED ONE BELOW ANOTHER */}
        <section className="salesman-stack">
          {salesmen.map((s) => {
            const isSelected = s.id === activeSalesman.id;
            const isHalf = s.dayType === 'HALF';
            return (
              <div
                key={s.id}
                className={`luxury-card salesman-card ${isSelected ? 'selected' : ''}`}
                onClick={() => setSelectedSalesmanId(s.id)}
              >
                <div className="salesman-main-row">
                  <div className="avatar-circle">
                    <User size={24} />
                  </div>
                  <div className="salesman-info">
                    <div className="salesman-label">Salesman</div>
                    <div className="salesman-name">{s.name}</div>
                  </div>
                  <div className="salesman-meta">
                    <div className="meta-item">
                      <Clock size={14} className="meta-icon" />
                      <div>
                        <div className="meta-lbl">Join Time</div>
                        <div className="meta-val">{s.defaultJoinTime}</div>
                      </div>
                    </div>
                    <button
                      type="button"
                      className="meta-item date-trigger-btn"
                      onClick={(e) => {
                        e.stopPropagation();
                        setDateTargetSalesmanId(s.id);
                      }}
                    >
                      <Calendar size={14} className="meta-icon" />
                      <div>
                        <div className="meta-lbl">Date</div>
                        <div className="meta-val">{formatDisplayDate(s.activeDateKey)}</div>
                      </div>
                    </button>
                  </div>
                  <button
                    className="edit-pill-btn"
                    onClick={(e) => {
                      e.stopPropagation();
                      setEditingSalesman(s);
                    }}
                  >
                    <Edit3 size={14} />
                    Edit
                  </button>
                </div>

                <div className="day-toggle-row" onClick={(e) => e.stopPropagation()}>
                  <div className="day-toggle-capsule">
                    <button
                      type="button"
                      className={`day-toggle-pill ${isHalf ? 'active' : ''}`}
                      onClick={() => handleDayTypeChange(s.id, 'HALF')}
                    >
                      Half Day
                    </button>
                    <button
                      type="button"
                      className={`day-toggle-pill ${!isHalf ? 'active' : ''}`}
                      onClick={() => handleDayTypeChange(s.id, 'FULL')}
                    >
                      Full Day
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </section>

        {/* + Add Salesman button below all salesman boxes */}
        <div className="add-salesman-row">
          <button className="add-salesman-btn" onClick={() => setShowAddSalesman(true)}>
            <Plus size={16} />
            Add Salesman
          </button>
        </div>

        {/* 4 & 5. CASH COUNT & AAJ KA KHARCHA */}
        <section className="ledger-grid">
          <div className="luxury-card ledger-col-card">
            <div>
              <div className="card-header">
                <div className="card-header-badge">
                  <Coins size={15} />
                </div>
                <div className="card-header-title">Cash Count</div>
              </div>

              {CASH_ROWS.map((row) => {
                const rawVal = Number(activeLedger[row.key]) || 0;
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
                <span className="kharcha-tamil-lbl">(செலவு)</span>
              </div>

              {(activeLedger.kharchaItems || []).map((item) => (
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

        {/* 6. SUMMARY CARD (Visible in App Only) */}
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
            <button className="primary-gold-btn" onClick={() => handleShareImage()}>
              <Share2 size={17} />
              Share Image
            </button>
            <button className="outlined-gold-btn" onClick={() => handleDownloadPng()}>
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
      {dateTargetSalesmanId && (
        <CustomDateModal
          initialDateKey={activeLedger.dateKey}
          onClose={() => setDateTargetSalesmanId(null)}
          onSelect={(newDateKey) => {
            if (dateTargetSalesmanId === '__ALL__') {
              const updatedList = salesmen.map((s) => ({ ...s, activeDateKey: newDateKey }));
              setSalesmen(updatedList);
              localStorage.setItem('mystyle_salesmen_v2', JSON.stringify(updatedList));
              updatedList.forEach((s) => loadSalesmanLedger(s));
            } else {
              const s = salesmen.find((it) => it.id === dateTargetSalesmanId);
              if (s) {
                handleUpdateSingleSalesman(s.id, s.name, s.defaultJoinTime, newDateKey);
              }
            }
            setDateTargetSalesmanId(null);
          }}
        />
      )}

      {/* Edit Salesman & Date Modal */}
      {editingSalesman && (
        <EditSalesmanModal
          salesman={editingSalesman}
          canDelete={salesmen.length > 1}
          onDelete={() => {
            handleDeleteSalesman(editingSalesman.id);
            setEditingSalesman(null);
          }}
          onClose={() => setEditingSalesman(null)}
          onSave={(name, joinTime, newDateKey) => {
            handleUpdateSingleSalesman(editingSalesman.id, name, joinTime, newDateKey);
            setEditingSalesman(null);
          }}
        />
      )}

      {/* Edit Cash Row Modal */}
      {editingCashRow && (
        <EditCashModal
          row={editingCashRow}
          initialValue={Number(activeLedger[editingCashRow.key]) || 0}
          onClose={() => setEditingCashRow(null)}
          onSave={(val) => {
            persistSalesmanLedger({ ...activeLedger, [editingCashRow.key]: val });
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
              ? activeLedger.kharchaItems.map((it) =>
                  it.id === editingKharcha.id ? { ...it, title, amount, iconType } : it
                )
              : [
                  ...(activeLedger.kharchaItems || []),
                  { id: String(Date.now()), title, amount, iconType },
                ];
            persistSalesmanLedger({ ...activeLedger, kharchaItems: items });
            setShowAddKharcha(false);
            setEditingKharcha(null);
          }}
          onDelete={
            editingKharcha
              ? () => {
                  const items = activeLedger.kharchaItems.filter(
                    (it) => it.id !== editingKharcha.id
                  );
                  persistSalesmanLedger({ ...activeLedger, kharchaItems: items });
                  setEditingKharcha(null);
                }
              : null
          }
        />
      )}

      {/* Notifications Modal */}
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
                {activeLedger.salesmanName} • {activeLedger.dateKey} •{' '}
                {new Date(lastSavedAt).toLocaleTimeString()}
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
              const thumbSrc = item.imageBase64
                ? base64ToDataUri(item.imageBase64)
                : base64ToDataUri(renderFirestoreSafeBase64(item.dateKey, getOrderedActiveLedgers()));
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
                      <span style={{ color: '#5AD068' }}>₹{item.totalCash}</span>
                      <span style={{ color: '#FF5252' }}>-{item.totalKharcha}</span>
                      <span style={{ color: item.balance >= 0 ? '#F3D078' : '#E68A3E' }}>
                        Bal {item.balance}
                      </span>
                    </div>
                    <div style={{ display: 'flex', gap: 8, marginTop: 8 }}>
                      <button
                        className="chip-btn"
                        onClick={(e) => {
                          e.stopPropagation();
                          const nextSalesmen = salesmen.map((s) => ({ ...s, activeDateKey: item.dateKey }));
                          setSalesmen(nextSalesmen);
                          nextSalesmen.forEach((s) => loadSalesmanLedger(s));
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
                  : base64ToDataUri(
                      renderFirestoreSafeBase64(viewingHistoryItem.dateKey, getOrderedActiveLedgers())
                    )
              }
              alt={`Hisaab ${viewingHistoryItem.displayDate}`}
              style={{ width: '100%', borderRadius: 14, border: '1px solid #8E6E2E' }}
            />
            <div className="action-btn-row">
              <button
                className="primary-gold-btn"
                onClick={() => handleShareImage(viewingHistoryItem.dateKey)}
              >
                <Share2 size={16} />
                Share
              </button>
              <button
                className="outlined-gold-btn"
                onClick={() => handleDownloadPng(viewingHistoryItem.dateKey)}
              >
                <Download size={16} />
                Download
              </button>
            </div>
          </div>
        </div>
      )}

      {showSecretPin && (
        <SecretPinModal
          onClose={() => setShowSecretPin(false)}
          onSuccess={() => {
            setShowSecretPin(false);
            setShowSecretBill(true);
          }}
        />
      )}

      {showSecretBill && (
        <SecretBillPage
          onBack={() => setShowSecretBill(false)}
          onToast={showToast}
        />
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
          <button className="primary-gold-btn" onClick={() => dateKey && onSelect(dateKey)}>
            Apply Date
          </button>
        </div>
      </div>
    </div>
  );
}

function EditSalesmanModal({ salesman, canDelete, onDelete, onClose, onSave }) {
  const [name, setName] = useState(salesman.name);
  const [joinTime, setJoinTime] = useState(salesman.defaultJoinTime);
  const [dateKey, setDateKey] = useState(salesman.activeDateKey);
  const presets = ['09:00 AM', '09:30 AM', '10:00 AM', '10:30 AM', '11:00 AM'];

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-box" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-title">Edit {salesman.name}</h3>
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
        {canDelete && (
          <button
            className="outlined-gold-btn"
            style={{ borderColor: '#E55D54', color: '#FF5252' }}
            onClick={onDelete}
          >
            <Trash2 size={16} />
            Remove Salesman
          </button>
        )}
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
