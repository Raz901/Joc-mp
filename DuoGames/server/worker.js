// DUO Games — hub online: prezență, invitații, camere și mutări prin HTTPS (long-poll).
const ID = /^[a-z0-9]{8,40}$/;
const clean = (s) => String(s || "").replace(/[\u0000-\u001f|]/g, " ").trim().slice(0, 20);
const J = (o, st = 200) => new Response(JSON.stringify(o), { status: st, headers: { "content-type": "application/json", "cache-control": "no-store" } });
const SEEN_MS = 45000, INV_MS = 90000, POLL_MS = 20000;

export class Hub {
  constructor(state, env) {
    this.players = new Map();   // id -> {id,name,seen,room,q:[],seq,wake}
    this.invites = new Map();   // iid -> {iid,from,to,game,variant,t}
    this.rooms = new Map();     // rid -> {rid,a,b,last:[0,0]}
    this.nextIid = 1; this.nextRid = 1;
  }
  wakeAll() { for (const p of this.players.values()) p.dirty = true; for (const p of this.players.values()) if (p.wake) { const w = p.wake; p.wake = null; w(); } }
  push(p, ev) { if (!p) return; ev.s = ++p.seq; p.q.push(ev); if (p.wake) { const w = p.wake; p.wake = null; w(); } }
  leaveRoom(p, notify = true) {
    if (!p || !p.room) return;
    const r = this.rooms.get(p.room); p.room = null; this.wakeAll(); if (!r) return;
    this.rooms.delete(r.rid);
    const o = this.players.get(r.a === p.id ? r.b : r.a);
    if (o && o.room === r.rid) { o.room = null; if (notify) this.push(o, { t: "end", room: r.rid }); }
  }
  sweep() {
    const now = Date.now();
    for (const [id, p] of this.players) if (now - p.seen > SEEN_MS) { this.leaveRoom(p); this.players.delete(id); this.wakeAll(); }
    for (const [iid, v] of this.invites) if (now - v.t > INV_MS) { this.invites.delete(iid); this.push(this.players.get(v.to), { t: "invite_gone", iid }); }
  }
  online(self) {
    const l = [];
    for (const p of this.players.values()) if (p.id !== self) l.push({ id: p.id, name: p.name, st: p.room ? "game" : "free" });
    return l;
  }
  async fetch(req) {
    this.sweep();
    const url = new URL(req.url); const path = url.pathname;
    let b = {};
    if (req.method === "POST") { try { const t = await req.text(); if (t.length > 2000) return J({ ok: false }, 413); b = JSON.parse(t || "{}"); } catch (e) { return J({ ok: false }, 400); } }
    const id = req.method === "POST" ? b.id : url.searchParams.get("id");
    if (!ID.test(String(id || ""))) return J({ ok: false, err: "id" }, 400);
    if (path === "/hello") {
      let p = this.players.get(id);
      if (!p) { p = { id, name: "", seen: 0, room: null, q: [], seq: 0, wake: null }; this.players.set(id, p); }
      p.name = clean(b.name) || "Jucător"; p.seen = Date.now();
      this.wakeAll();
      return J({ ok: true, online: this.players.size });
    }
    const me = this.players.get(id);
    if (!me) return J({ ok: false, err: "hello" }, 401);
    me.seen = Date.now();
    if (path === "/poll") {
      const ack = parseInt(url.searchParams.get("ack") || "0", 10) || 0;
      me.q = me.q.filter((e) => e.s > ack);
      if (!me.q.length && !me.dirty) {
        if (me.wake) { const w = me.wake; me.wake = null; w(); }
        await new Promise((res) => { const to = setTimeout(() => { if (me.wake === done) me.wake = null; res(); }, POLL_MS); const done = () => { clearTimeout(to); res(); }; me.wake = done; });
      }
      me.seen = Date.now(); me.dirty = false;
      return J({ ok: true, ev: me.q.slice(0, 50), online: this.online(id), room: me.room });
    }
    if (path === "/invite") {
      const to = this.players.get(String(b.to)); if (!to || to.id === id) return J({ ok: false, err: "gone" });
      if (to.room || me.room) return J({ ok: false, err: "busy" });
      for (const [iid, v] of this.invites) if (v.from === id) { this.invites.delete(iid); this.push(this.players.get(v.to), { t: "invite_gone", iid }); }
      const game = String(b.game || "").replace(/[^a-z0-9_]/g, "").slice(0, 30), variant = clean(b.variant).slice(0, 30);
      if (!game) return J({ ok: false, err: "game" });
      const iid = this.nextIid++;
      this.invites.set(iid, { iid, from: id, to: to.id, game, variant, t: Date.now() });
      this.push(to, { t: "invite", iid, from: id, name: me.name, game, variant });
      return J({ ok: true, iid });
    }
    if (path === "/cancel") {
      const v = this.invites.get(b.iid | 0);
      if (v && v.from === id) { this.invites.delete(v.iid); this.push(this.players.get(v.to), { t: "invite_gone", iid: v.iid }); }
      return J({ ok: true });
    }
    if (path === "/respond") {
      const v = this.invites.get(b.iid | 0);
      if (!v || v.to !== id) return J({ ok: false, err: "gone" });
      this.invites.delete(v.iid);
      const a = this.players.get(v.from);
      if (!a) return J({ ok: false, err: "gone" });
      if (!b.yes) { this.push(a, { t: "declined", iid: v.iid, name: me.name }); return J({ ok: true }); }
      if (a.room || me.room) { this.push(a, { t: "declined", iid: v.iid, name: me.name }); return J({ ok: false, err: "busy" }); }
      const rid = this.nextRid++, seed = Math.floor(Math.random() * 2147483647);
      this.rooms.set(rid, { rid, a: a.id, b: me.id, last: [0, 0] }); a.room = rid; me.room = rid;
      this.push(a, { t: "start", room: rid, seat: 0, game: v.game, variant: v.variant, seed, opp: me.name, me: a.name });
      this.push(me, { t: "start", room: rid, seat: 1, game: v.game, variant: v.variant, seed, opp: a.name, me: me.name });
      this.wakeAll();
      return J({ ok: true });
    }
    if (path === "/move") {
      const r = this.rooms.get(b.room | 0); if (!r || (r.a !== id && r.b !== id)) return J({ ok: false, err: "room" });
      const seat = r.a === id ? 0 : 1, n = b.n | 0, m = b.m | 0;
      if (n <= r.last[seat]) return J({ ok: true, dup: true });
      r.last[seat] = n;
      this.push(this.players.get(seat === 0 ? r.b : r.a), { t: "move", room: r.rid, m });
      return J({ ok: true });
    }
    if (path === "/leave") { this.leaveRoom(me); return J({ ok: true }); }
    if (path === "/bye") { this.leaveRoom(me); this.players.delete(id); this.wakeAll(); return J({ ok: true }); }
    return J({ ok: false, err: "path" }, 404);
  }
}

export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    if (url.pathname === "/") return new Response("DUO Games hub", { headers: { "content-type": "text/plain" } });
    const id = env.HUB.idFromName("main");
    return env.HUB.get(id).fetch(req);
  },
};
