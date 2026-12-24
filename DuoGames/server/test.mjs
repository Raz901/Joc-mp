import { Hub } from './worker.js';
import assert from 'node:assert';
const hub = new Hub({}, {});
const call1 = async (path, body, q) => { const r = await hub.fetch(new Request('https://x' + path + (q || ''), body ? { method: 'POST', body: JSON.stringify(body) } : {})); return r.json(); };
const call = async (path, body, q) => { let r = await call1(path, body, q); if (path === '/poll') for (let i = 0; i < 3 && !r.ev.length; i++) r = await call1(path, body, q); return r; };
const A = 'aaaaaaaa1', B = 'bbbbbbbb2';
await call('/hello', { id: A, name: 'Ana' }); await call('/hello', { id: B, name: 'Bob' });
const pb = call('/poll', null, `?id=${B}&ack=0`);                          // B așteaptă
const iv = await call('/invite', { id: A, to: B, game: 'chess', variant: '' }); assert(iv.ok);
let r = await pb; assert.equal(r.ev[0].t, 'invite'); assert.equal(r.ev[0].name, 'Ana'); assert.equal(r.online[0].name, 'Ana');
const pa = call('/poll', null, `?id=${A}&ack=0`);
await call('/respond', { id: B, iid: iv.iid, yes: true });
const ra = await pa; const st = ra.ev.find(e => e.t === 'start'); assert.equal(st.seat, 0); assert.equal(st.opp, 'Bob');
r = await call('/poll', null, `?id=${B}&ack=${r.ev[0].s}`); const sb = r.ev.find(e => e.t === 'start'); assert.equal(sb.seat, 1); assert.equal(sb.seed, st.seed);
// mutări
const pb2 = call('/poll', null, `?id=${B}&ack=${sb.s}`);
await call('/move', { id: A, room: st.room, m: 42, n: 1 }); await call('/move', { id: A, room: st.room, m: 42, n: 1 }); // duplicat ignorat
await call('/move', { id: A, room: st.room, m: 7, n: 2 });
r = await pb2; assert.deepEqual(r.ev.map(e => e.m), [42, 7].slice(0, r.ev.length)); 
r = await call('/poll', null, `?id=${B}&ack=0`); assert.deepEqual(r.ev.filter(e => e.t === 'move').map(e => e.m), [42, 7]);
assert.equal(r.online[0].st, 'game');
// ocupat
const C = 'cccccccc3'; await call('/hello', { id: C, name: 'Cip' });
assert.equal((await call('/invite', { id: C, to: A, game: 'xo' })).err, 'busy');
// plecare
await call('/leave', { id: A }); r = await call('/poll', null, `?id=${B}&ack=0`); assert(r.ev.some(e => e.t === 'end'));
assert.equal(r.online.find(x => x.id === A).st, 'free');
// refuz
const i2 = await call('/invite', { id: C, to: A, game: 'xo' }); await call('/respond', { id: A, iid: i2.iid, yes: false });
r = await call('/poll', null, `?id=${C}&ack=0`); assert(r.ev.some(e => e.t === 'declined'));
// id invalid
assert.equal((await call('/hello', { id: 'x', name: 'a' })).ok, false);
console.log('HUB OK'); process.exit(0);
