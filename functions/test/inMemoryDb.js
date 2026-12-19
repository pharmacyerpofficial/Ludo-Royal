"use strict";

function clone(val) {
  return val === undefined ? undefined : structuredClone(val);
}

function deepMerge(target, source) {
  const out = { ...target };
  for (const [k, v] of Object.entries(source || {})) {
    if (v && typeof v === "object" && !Array.isArray(v) && out[k] && typeof out[k] === "object" && !Array.isArray(out[k])) {
      out[k] = deepMerge(out[k], v);
    } else {
      out[k] = clone(v);
    }
  }
  return out;
}

class InMemoryDocSnapshot {
  constructor(id, path, data) {
    this.id = id;
    this.ref = { id, path };
    this._data = data ? clone(data) : null;
  }
  get exists() {
    return this._data !== null;
  }
  data() {
    return this._data ? clone(this._data) : undefined;
  }
}

class InMemoryDocRef {
  constructor(db, path) {
    this._db = db;
    this.path = path;
    const parts = path.split("/");
    this.id = parts[parts.length - 1];
  }
  collection(name) {
    return new InMemoryCollectionRef(this._db, `${this.path}/${name}`);
  }
  async get() {
    return new InMemoryDocSnapshot(this.id, this.path, this._db._store.get(this.path));
  }
  async set(data, opts = {}) {
    if (opts && opts.merge) {
      const prev = this._db._store.get(this.path) || {};
      this._db._store.set(this.path, deepMerge(prev, data));
    } else {
      this._db._store.set(this.path, clone(data));
    }
  }
  async update(data) {
    const prev = this._db._store.get(this.path);
    if (!prev) throw new Error(`Document ${this.path} does not exist.`);
    this._db._store.set(this.path, { ...prev, ...clone(data) });
  }
  async delete() {
    this._db._store.delete(this.path);
  }
}

class InMemoryCollectionRef {
  constructor(db, path, filters = []) {
    this._db = db;
    this.path = path;
    this._filters = filters;
  }
  document(id) {
    return new InMemoryDocRef(this._db, `${this.path}/${id}`);
  }
  where(field, op, value) {
    return new InMemoryCollectionRef(this._db, this.path, [...this._filters, { field, op, value }]);
  }
  async get() {
    const prefix = `${this.path}/`;
    const docs = [];
    for (const [docPath, data] of this._db._store.entries()) {
      if (!docPath.startsWith(prefix)) continue;
      const rest = docPath.slice(prefix.length);
      if (rest.includes("/")) continue; // direct children only
      let matches = true;
      for (const f of this._filters) {
        const v = data[f.field];
        if (f.op === "==" && v !== f.value) matches = false;
        if (f.op === "array-contains" && (!Array.isArray(v) || !v.includes(f.value))) matches = false;
      }
      if (matches) {
        docs.push(new InMemoryDocSnapshot(rest, docPath, data));
      }
    }
    return { docs };
  }
}

class InMemoryDb {
  constructor() {
    this._store = new Map();
  }
  collection(path) {
    return new InMemoryCollectionRef(this, path);
  }
  async runTransaction(fn) {
    // Snapshot store for rollback safety
    const snapshot = new Map();
    for (const [k, v] of this._store.entries()) {
      snapshot.set(k, clone(v));
    }
    const pendingWrites = [];
    const tx = {
      _db: this,
      get: async (docRef) => docRef.get(),
      set: (docRef, data, opts = {}) => {
        pendingWrites.push({ op: "set", docRef, data: clone(data), opts });
      },
      update: (docRef, data) => {
        pendingWrites.push({ op: "update", docRef, data: clone(data) });
      },
      delete: (docRef) => {
        pendingWrites.push({ op: "delete", docRef });
      },
    };
    try {
      const result = await fn(tx);
      for (const w of pendingWrites) {
        if (w.op === "set") {
          await w.docRef.set(w.data, w.opts);
        } else if (w.op === "update") {
          await w.docRef.update(w.data);
        } else if (w.op === "delete") {
          await w.docRef.delete();
        }
      }
      return result;
    } catch (err) {
      this._store = snapshot;
      throw err;
    }
  }
}

module.exports = { InMemoryDb };
