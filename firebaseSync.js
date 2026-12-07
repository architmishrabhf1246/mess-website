import { initializeApp } from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js';
import {
  getAuth,
  GoogleAuthProvider,
  signInWithCredential,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  updateProfile,
  signOut as fbSignOut,
  onAuthStateChanged
} from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js';
import {
  getFirestore,
  collection,
  doc,
  setDoc,
  updateDoc,
  deleteDoc,
  onSnapshot,
  writeBatch
} from 'https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js';

const cfg = window.MESS_CONFIG && window.MESS_CONFIG.FIREBASE_CONFIG;

let app = null;
let auth = null;
let db = null;

if (cfg && cfg.apiKey && cfg.projectId) {
  app = initializeApp(cfg);
  auth = getAuth(app);
  db = getFirestore(app);
}

function assertReady() {
  if (!app || !auth || !db) {
    throw new Error('Firebase is not configured.');
  }
}

async function syncUserProfile(user, provider) {
  if (!user || !user.email) return;
  const userRef = doc(db, 'users', user.uid);
  const name = (user.displayName || user.email.split('@')[0] || 'User').slice(0, 80);
  await setDoc(userRef, {
    email: user.email.toLowerCase(),
    name,
    provider,
    updatedAt: new Date().toISOString()
  });
}

async function signInWithGooglePopup() {
  assertReady();
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  try {
    const res = await signInWithPopup(auth, provider);
    await syncUserProfile(res.user, 'google');
    return res.user;
  } catch (err) {
    const code = err && err.code;
    if (code === 'auth/popup-blocked') {
      await signInWithRedirect(auth, provider);
      return null;
    }
    if (code === 'auth/unauthorized-domain') {
      throw new Error(
        `Domain "${window.location.hostname}" is not in Firebase Authorized Domains. Add it in Firebase Console → Authentication → Settings → Authorized domains.`
      );
    }
    if (code === 'auth/popup-closed-by-user' || code === 'auth/cancelled-popup-request') {
      return null;
    }
    throw err;
  }
}

async function checkGoogleRedirectResult() {
  if (!auth) return null;
  const res = await getRedirectResult(auth);
  if (res && res.user) {
    await syncUserProfile(res.user, 'google');
    return res.user;
  }
  return null;
}

async function signInWithGoogleIdToken(idToken) {
  assertReady();
  const credential = GoogleAuthProvider.credential(idToken);
  const res = await signInWithCredential(auth, credential);
  await syncUserProfile(res.user, 'google');
  return res.user;
}

async function signInWithEmailOnly(email, password) {
  assertReady();
  const cleanEmail = String(email || '').trim().toLowerCase();
  try {
    const res = await signInWithEmailAndPassword(auth, cleanEmail, password);
    await syncUserProfile(res.user, 'password');
    return res.user;
  } catch (err) {
    const code = err && err.code;
    if (code === 'auth/invalid-credential' || code === 'auth/user-not-found' || code === 'auth/wrong-password') {
      throw new Error('Wrong email or password. If you are new, switch to "New User (Sign Up)".');
    }
    throw err;
  }
}

async function registerWithEmail(email, password, displayName) {
  assertReady();
  const cleanEmail = String(email || '').trim().toLowerCase();
  try {
    const res = await createUserWithEmailAndPassword(auth, cleanEmail, password);
    if (displayName && String(displayName).trim()) {
      await updateProfile(res.user, { displayName: String(displayName).trim() });
    }
    await syncUserProfile(res.user, 'password');
    return res.user;
  } catch (err) {
    const code = err && err.code;
    if (code === 'auth/email-already-in-use') {
      throw new Error('An account with this email already exists. Switch to "Existing User" or use Continue with Google.');
    }
    if (code === 'auth/weak-password') {
      throw new Error('Password must be at least 6 characters.');
    }
    throw err;
  }
}

async function signInOrRegisterEmail(email, password, displayName) {
  assertReady();
  const cleanEmail = String(email || '').trim().toLowerCase();
  let userCredential;
  try {
    userCredential = await signInWithEmailAndPassword(auth, cleanEmail, password);
  } catch (err) {
    if (err && (err.code === 'auth/user-not-found' || err.code === 'auth/invalid-credential')) {
      try {
        userCredential = await createUserWithEmailAndPassword(auth, cleanEmail, password);
        if (displayName) {
          await updateProfile(userCredential.user, { displayName: String(displayName).trim() });
        }
      } catch (createErr) {
        if (createErr && createErr.code === 'auth/email-already-in-use') {
          throw new Error('Incorrect passcode for this email.');
        }
        throw createErr;
      }
    } else {
      throw err;
    }
  }
  await syncUserProfile(userCredential.user, 'password');
  return userCredential.user;
}

async function signOut() {
  if (!auth) return;
  await fbSignOut(auth);
}

function observeAuth(callback) {
  if (!auth) {
    callback(null);
    return () => {};
  }
  return onAuthStateChanged(auth, callback);
}

function getCurrentUser() {
  return auth ? auth.currentUser : null;
}

function subscribeUserLedger(uid, onUpdate, onError) {
  assertReady();
  let monthsMap = new Map();
  let foodItems = [];
  let logs = [];
  let monthsReady = false;
  let itemsReady = false;
  let logsReady = false;

  const emitIfReady = () => {
    if (monthsReady && itemsReady && logsReady) {
      onUpdate({ monthsMap: new Map(monthsMap), foodItems: [...foodItems], logs: [...logs] });
    }
  };

  const unsubMonths = onSnapshot(
    collection(db, 'users', uid, 'months'),
    (snap) => {
      const next = new Map();
      snap.forEach((d) => next.set(d.id, d.data()));
      monthsMap = next;
      monthsReady = true;
      emitIfReady();
    },
    onError
  );

  const unsubItems = onSnapshot(
    collection(db, 'users', uid, 'foodItems'),
    (snap) => {
      const next = [];
      snap.forEach((d) => {
        const data = d.data();
        next.push({
          id: d.id,
          name: String(data.name || ''),
          rate: Number(data.rate) || 0,
          category: String(data.category || 'Extra'),
          createdAt: String(data.createdAt || ''),
          updatedAt: String(data.updatedAt || '')
        });
      });
      next.sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1));
      foodItems = next;
      itemsReady = true;
      emitIfReady();
    },
    onError
  );

  const unsubLogs = onSnapshot(
    collection(db, 'users', uid, 'logs'),
    (snap) => {
      const next = [];
      snap.forEach((d) => {
        const data = d.data();
        next.push({
          id: d.id,
          itemId: String(data.itemId || ''),
          name: String(data.name || 'Meal'),
          rate: Number(data.rate) || 0,
          category: String(data.category || 'Extra'),
          date: String(data.date || ''),
          monthKey: String(data.monthKey || String(data.date || '').slice(0, 7)),
          timestamp: String(data.timestamp || '')
        });
      });
      next.sort((a, b) => (a.timestamp < b.timestamp ? 1 : -1));
      logs = next;
      logsReady = true;
      emitIfReady();
    },
    onError
  );

  return () => {
    unsubMonths();
    unsubItems();
    unsubLogs();
  };
}

async function saveMonthQuota(uid, monthKey, monthlyQuota, quotaSetForMonth = true) {
  assertReady();
  await setDoc(doc(db, 'users', uid, 'months', monthKey), {
    monthKey,
    monthlyQuota: Number(monthlyQuota),
    quotaSetForMonth: Boolean(quotaSetForMonth),
    updatedAt: new Date().toISOString()
  });
}

async function saveFoodItem(uid, item) {
  assertReady();
  const nowIso = new Date().toISOString();
  await setDoc(doc(db, 'users', uid, 'foodItems', item.id), {
    name: item.name,
    rate: Number(item.rate),
    category: item.category,
    createdAt: item.createdAt || nowIso,
    updatedAt: nowIso
  });
}

async function updateFoodItemDoc(uid, itemId, updates) {
  assertReady();
  await updateDoc(doc(db, 'users', uid, 'foodItems', itemId), {
    name: updates.name,
    rate: Number(updates.rate),
    category: updates.category,
    updatedAt: new Date().toISOString()
  });
}

async function deleteFoodItemDoc(uid, itemId) {
  assertReady();
  await deleteDoc(doc(db, 'users', uid, 'foodItems', itemId));
}

async function createLogDoc(uid, log) {
  assertReady();
  const dateStr = String(log.date);
  await setDoc(doc(db, 'users', uid, 'logs', log.id), {
    itemId: log.itemId,
    name: log.name,
    rate: Number(log.rate),
    category: log.category,
    date: dateStr,
    monthKey: dateStr.slice(0, 7),
    timestamp: log.timestamp || new Date().toISOString()
  });
}

async function deleteLogDocs(uid, logIds) {
  assertReady();
  if (!Array.isArray(logIds) || logIds.length === 0) return;
  const batch = writeBatch(db);
  for (const id of logIds) {
    batch.delete(doc(db, 'users', uid, 'logs', id));
  }
  await batch.commit();
}

async function migrateLocalStateToCloud(uid, localState) {
  assertReady();
  if (!localState) return;
  const batch = writeBatch(db);
  const nowIso = new Date().toISOString();

  if (localState.activeMonth && (localState.monthlyQuota > 0 || localState.quotaSetForMonth)) {
    batch.set(doc(db, 'users', uid, 'months', localState.activeMonth), {
      monthKey: localState.activeMonth,
      monthlyQuota: Number(localState.monthlyQuota) || 0,
      quotaSetForMonth: Boolean(localState.quotaSetForMonth),
      updatedAt: nowIso
    });
  }

  for (const h of localState.history || []) {
    if (h && h.month) {
      batch.set(doc(db, 'users', uid, 'months', h.month), {
        monthKey: h.month,
        monthlyQuota: Number(h.quota) || 0,
        quotaSetForMonth: true,
        updatedAt: nowIso
      });
    }
  }

  for (const item of localState.foodItems || []) {
    batch.set(doc(db, 'users', uid, 'foodItems', item.id), {
      name: item.name,
      rate: Number(item.rate),
      category: item.category,
      createdAt: item.createdAt || nowIso,
      updatedAt: nowIso
    });
  }

  const allLogs = [
    ...(localState.logs || []),
    ...((localState.history || []).flatMap((h) => h.logs || []))
  ];
  for (const log of allLogs) {
    if (log && log.id && log.date) {
      batch.set(doc(db, 'users', uid, 'logs', log.id), {
        itemId: log.itemId || '',
        name: log.name || 'Meal',
        rate: Number(log.rate) || 0,
        category: log.category || 'Extra',
        date: log.date,
        monthKey: String(log.date).slice(0, 7),
        timestamp: log.timestamp || nowIso
      });
    }
  }

  await batch.commit();
}

window.MessCloud = {
  isConfigured: () => Boolean(app && auth && db),
  getCurrentUser,
  observeAuth,
  signInWithGooglePopup,
  checkGoogleRedirectResult,
  signInWithGoogleIdToken,
  signInWithEmailOnly,
  registerWithEmail,
  signInOrRegisterEmail,
  signOut,
  subscribeUserLedger,
  saveMonthQuota,
  saveFoodItem,
  updateFoodItemDoc,
  deleteFoodItemDoc,
  createLogDoc,
  deleteLogDocs,
  migrateLocalStateToCloud
};

window.dispatchEvent(new CustomEvent('messcloud-ready'));
