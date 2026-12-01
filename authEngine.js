(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.AuthEngine = factory();
  }
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  const ACCOUNTS_KEY = 'mess_credit_tracker_accounts_v1';
  const SESSION_KEY = 'mess_credit_tracker_session_v1';
  const GOOGLE_CLIENT_ID_OVERRIDE_KEY = 'mess_credit_tracker_google_client_id';
  const USER_DATA_PREFIX = 'mess_credit_tracker_v2:';

  function normalizeEmail(email) {
    return String(email || '').trim().toLowerCase();
  }

  function isValidEmail(email) {
    const normalized = normalizeEmail(email);
    return /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(normalized);
  }

  function getUserStorageKey(email) {
    const normalized = normalizeEmail(email);
    if (!isValidEmail(normalized)) {
      throw new Error('A valid email address is required.');
    }
    return `${USER_DATA_PREFIX}${normalized}`;
  }

  function deriveNameFromEmail(email) {
    const local = normalizeEmail(email).split('@')[0] || 'User';
    return local
      .replace(/[._-]+/g, ' ')
      .replace(/\b\w/g, (c) => c.toUpperCase());
  }

  function decodeBase64Url(input) {
    const base64 = String(input).replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
    if (typeof atob === 'function') {
      const binary = atob(padded);
      const bytes = Uint8Array.from(binary, (c) => c.charCodeAt(0));
      return new TextDecoder().decode(bytes);
    }
    return Buffer.from(padded, 'base64').toString('utf8');
  }

  function decodeGoogleCredential(jwt) {
    const parts = String(jwt || '').split('.');
    if (parts.length !== 3) {
      throw new Error('Invalid Google sign-in token.');
    }
    let payload;
    try {
      payload = JSON.parse(decodeBase64Url(parts[1]));
    } catch (err) {
      throw new Error('Could not parse Google sign-in token.');
    }

    const email = normalizeEmail(payload.email);
    if (!isValidEmail(email)) {
      throw new Error('Google account did not return a valid email.');
    }
    if (payload.email_verified === false) {
      throw new Error('Google email address is not verified.');
    }

    return {
      sub: String(payload.sub || ''),
      email,
      name: String(payload.name || deriveNameFromEmail(email)).trim(),
      picture: typeof payload.picture === 'string' ? payload.picture : ''
    };
  }

  async function hashSecret(secret, salt) {
    const text = `${salt}:${secret}`;
    if (typeof crypto !== 'undefined' && crypto.subtle && typeof TextEncoder !== 'undefined') {
      const data = new TextEncoder().encode(text);
      const digest = await crypto.subtle.digest('SHA-256', data);
      return Array.from(new Uint8Array(digest))
        .map((b) => b.toString(16).padStart(2, '0'))
        .join('');
    }
    // Lightweight deterministic fallback for non-secure contexts
    let h = 2166136261;
    for (let i = 0; i < text.length; i++) {
      h ^= text.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return `fnv_${(h >>> 0).toString(16)}`;
  }

  function randomSalt() {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
      return crypto.randomUUID();
    }
    return `${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 10)}`;
  }

  function normalizeAccountsList(raw) {
    if (!Array.isArray(raw)) return [];
    return raw
      .filter((acc) => acc && isValidEmail(acc.email))
      .map((acc) => ({
        email: normalizeEmail(acc.email),
        name: String(acc.name || deriveNameFromEmail(acc.email)).trim(),
        provider: acc.provider === 'google' ? 'google' : 'email',
        picture: typeof acc.picture === 'string' ? acc.picture : '',
        passwordHash: typeof acc.passwordHash === 'string' ? acc.passwordHash : '',
        salt: typeof acc.salt === 'string' ? acc.salt : '',
        createdAt: acc.createdAt || new Date().toISOString(),
        lastLoginAt: acc.lastLoginAt || new Date().toISOString()
      }));
  }

  function upsertAccount(accounts, profile, now = new Date()) {
    const email = normalizeEmail(profile.email);
    if (!isValidEmail(email)) {
      throw new Error('Please enter a valid email address.');
    }
    const list = normalizeAccountsList(accounts);
    const idx = list.findIndex((a) => a.email === email);
    const iso = now.toISOString();

    if (idx >= 0) {
      const existing = list[idx];
      const updated = {
        ...existing,
        name: profile.name ? String(profile.name).trim() : existing.name,
        provider: profile.provider || existing.provider,
        picture: profile.picture !== undefined ? profile.picture : existing.picture,
        passwordHash:
          profile.passwordHash !== undefined ? profile.passwordHash : existing.passwordHash,
        salt: profile.salt !== undefined ? profile.salt : existing.salt,
        lastLoginAt: iso
      };
      const next = [updated, ...list.filter((_, i) => i !== idx)];
      return { accounts: next, account: updated };
    }

    const created = {
      email,
      name: String(profile.name || deriveNameFromEmail(email)).trim(),
      provider: profile.provider === 'google' ? 'google' : 'email',
      picture: typeof profile.picture === 'string' ? profile.picture : '',
      passwordHash: typeof profile.passwordHash === 'string' ? profile.passwordHash : '',
      salt: typeof profile.salt === 'string' ? profile.salt : '',
      createdAt: iso,
      lastLoginAt: iso
    };
    return { accounts: [created, ...list], account: created };
  }

  async function signInWithEmail(accounts, { email, name, password }, now = new Date()) {
    const normalized = normalizeEmail(email);
    if (!isValidEmail(normalized)) {
      throw new Error('Please enter a valid email address.');
    }

    const list = normalizeAccountsList(accounts);
    const existing = list.find((a) => a.email === normalized);
    const pwd = String(password || '');

    if (existing) {
      if (existing.passwordHash) {
        if (!pwd) {
          throw new Error('This account uses a passcode. Please enter your passcode.');
        }
        const checkHash = await hashSecret(pwd, existing.salt);
        if (checkHash !== existing.passwordHash) {
          throw new Error('Incorrect passcode for this email.');
        }
      }
      return upsertAccount(
        list,
        {
          email: normalized,
          name: name ? String(name).trim() : existing.name,
          provider: existing.provider
        },
        now
      );
    }

    let passwordHash = '';
    let salt = '';
    if (pwd) {
      salt = randomSalt();
      passwordHash = await hashSecret(pwd, salt);
    }

    return upsertAccount(
      list,
      {
        email: normalized,
        name: name ? String(name).trim() : deriveNameFromEmail(normalized),
        provider: 'email',
        passwordHash,
        salt
      },
      now
    );
  }

  function signInWithGoogleJwt(accounts, jwt, now = new Date()) {
    const profile = decodeGoogleCredential(jwt);
    return upsertAccount(
      accounts,
      {
        email: profile.email,
        name: profile.name,
        picture: profile.picture,
        provider: 'google'
      },
      now
    );
  }

  function removeAccountFromList(accounts, email) {
    const normalized = normalizeEmail(email);
    return normalizeAccountsList(accounts).filter((a) => a.email !== normalized);
  }

  return {
    ACCOUNTS_KEY,
    SESSION_KEY,
    GOOGLE_CLIENT_ID_OVERRIDE_KEY,
    USER_DATA_PREFIX,
    normalizeEmail,
    isValidEmail,
    getUserStorageKey,
    deriveNameFromEmail,
    decodeGoogleCredential,
    normalizeAccountsList,
    upsertAccount,
    signInWithEmail,
    signInWithGoogleJwt,
    removeAccountFromList
  };
});
