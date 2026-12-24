import { initializeApp } from 'firebase/app';
import {
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
} from 'firebase/firestore';

const firebaseConfig = {
  apiKey: 'AIzaSyA2Pb4i2I71n3FTCl03V0bxWH51SftHSx8',
  authDomain: 'my-style-aba2f.firebaseapp.com',
  databaseURL: 'https://my-style-aba2f-default-rtdb.asia-southeast1.firebasedatabase.app',
  projectId: 'my-style-aba2f',
  storageBucket: 'my-style-aba2f.firebasestorage.app',
  messagingSenderId: '655732364426',
  appId: '1:655732364426:web:f73f6469dc58883722c973',
  measurementId: 'G-75YL4Q2V0V',
};

const app = initializeApp(firebaseConfig);

export const db = initializeFirestore(app, {
  localCache: persistentLocalCache({
    tabManager: persistentMultipleTabManager(),
  }),
});

export const LEDGERS_COLLECTION = 'hisaab_ledgers';
export const SALESMAN_LEDGERS_COLLECTION = 'salesman_ledgers';
export const SALESMEN_COLLECTION = 'salesmen';
export const MY_STYLE_BILLS_COLLECTION = 'myStyleBills';
