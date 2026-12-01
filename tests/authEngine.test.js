const test = require('node:test');
const assert = require('node:assert/strict');
const AuthEngine = require('../authEngine.js');

function makeFakeJwt(payloadObj) {
  const header = Buffer.from(JSON.stringify({ alg: 'RS256', typ: 'JWT' })).toString('base64url');
  const payload = Buffer.from(JSON.stringify(payloadObj)).toString('base64url');
  return `${header}.${payload}.sig`;
}

test('isolates storage keys per normalized email', () => {
  const k1 = AuthEngine.getUserStorageKey('Alice@Example.COM ');
  const k2 = AuthEngine.getUserStorageKey('bob@example.com');
  assert.equal(k1, 'mess_credit_tracker_v2:alice@example.com');
  assert.equal(k2, 'mess_credit_tracker_v2:bob@example.com');
  assert.notEqual(k1, k2);
  assert.throws(() => AuthEngine.getUserStorageKey('not-an-email'));
});

test('supports email login with optional passcode protection', async () => {
  let accounts = [];
  const res1 = await AuthEngine.signInWithEmail(accounts, {
    email: 'archit@example.com',
    name: 'Archit',
    password: 'secret'
  });
  accounts = res1.accounts;
  assert.equal(res1.account.email, 'archit@example.com');
  assert.equal(res1.account.provider, 'email');
  assert.ok(res1.account.passwordHash);

  // Wrong passcode rejected
  await assert.rejects(
    () =>
      AuthEngine.signInWithEmail(accounts, {
        email: 'archit@example.com',
        password: 'wrong'
      }),
    /Incorrect passcode/
  );

  // Correct passcode accepted
  const res2 = await AuthEngine.signInWithEmail(accounts, {
    email: 'archit@example.com',
    password: 'secret'
  });
  assert.equal(res2.account.email, 'archit@example.com');

  // Second user on same device without passcode
  const res3 = await AuthEngine.signInWithEmail(res2.accounts, {
    email: 'friend@example.com'
  });
  assert.equal(res3.accounts.length, 2);
  assert.equal(res3.account.name, 'Friend');
});

test('decodes Google Identity Services JWT and rejects unverified emails', () => {
  const jwt = makeFakeJwt({
    sub: '100200300',
    email: 'Student.One@gmail.com',
    email_verified: true,
    name: 'Student One',
    picture: 'https://example.com/avatar.png'
  });

  const res = AuthEngine.signInWithGoogleJwt([], jwt);
  assert.equal(res.account.email, 'student.one@gmail.com');
  assert.equal(res.account.provider, 'google');
  assert.equal(res.account.name, 'Student One');
  assert.equal(res.account.picture, 'https://example.com/avatar.png');

  const unverifiedJwt = makeFakeJwt({
    sub: '999',
    email: 'unverified@gmail.com',
    email_verified: false
  });
  assert.throws(() => AuthEngine.signInWithGoogleJwt([], unverifiedJwt), /not verified/);
});
