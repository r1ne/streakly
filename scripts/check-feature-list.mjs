#!/usr/bin/env node
// Validates feature-list.json so the work queue can't drift into an inconsistent state.
// Plain Node, no dependencies. Run by init.sh step 0.
//
//   node scripts/check-feature-list.mjs              validate; exit 1 on any problem
//   node scripts/check-feature-list.mjs --print-done validate, then print done ids (space-separated)
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const STATUSES = ['todo', 'blocked', 'done'];
const REQUIRED = ['id', 'title', 'layer', 'description', 'status', 'depends_on', 'requires_human', 'acceptance', 'verification'];

const file = path.join(path.dirname(fileURLToPath(import.meta.url)), '..', 'feature-list.json');
const errors = [];
const fail = (msg) => errors.push(msg);

let data;
try {
  data = JSON.parse(readFileSync(file, 'utf8'));
} catch (e) {
  console.error(`feature-list.json: cannot parse (${e.message})`);
  process.exit(1);
}

const features = Array.isArray(data.features) ? data.features : [];
if (features.length === 0) fail('"features" must be a non-empty array');

const byId = new Map();
for (const [i, f] of features.entries()) {
  const where = f && typeof f.id === 'string' ? f.id : `features[${i}]`;
  for (const key of REQUIRED) {
    if (f?.[key] === undefined) fail(`${where}: missing "${key}"`);
  }
  if (typeof f.id !== 'string' || !/^F\d{2,}$/.test(f.id)) fail(`${where}: id must look like F01`);
  else if (byId.has(f.id)) fail(`${where}: duplicate id`);
  else byId.set(f.id, f);
  if (!STATUSES.includes(f.status)) fail(`${where}: status "${f.status}" is not one of ${STATUSES.join(', ')}`);
  if (!Array.isArray(f.depends_on)) fail(`${where}: depends_on must be an array`);
  for (const key of ['acceptance', 'verification']) {
    if (!Array.isArray(f[key]) || f[key].length === 0) fail(`${where}: ${key} must be a non-empty array`);
  }
  if (f.requires_human === true && !String(f.human_prerequisite ?? '').trim()) {
    fail(`${where}: requires_human is true but human_prerequisite is empty`);
  }
  if (f.status === 'blocked' && !String(f.notes ?? '').trim()) {
    fail(`${where}: blocked features must explain why in "notes"`);
  }
  if (f.status === 'done' && !String(f.evidence ?? '').trim()) {
    fail(`${where}: done features need "evidence" (verification commands run and the init.sh RESULT line)`);
  }
}

for (const f of byId.values()) {
  for (const dep of Array.isArray(f.depends_on) ? f.depends_on : []) {
    const target = byId.get(dep);
    if (!target) fail(`${f.id}: depends_on unknown feature ${dep}`);
    else if (f.status === 'done' && target.status !== 'done') {
      fail(`${f.id}: is done but its dependency ${dep} is "${target.status}"`);
    }
  }
}

// Cycle check (depth-first, three colours).
const colour = new Map();
const visit = (id, trail) => {
  if (colour.get(id) === 'grey') { fail(`dependency cycle: ${[...trail, id].join(' -> ')}`); return; }
  if (colour.get(id) === 'black' || !byId.has(id)) return;
  colour.set(id, 'grey');
  for (const dep of byId.get(id).depends_on ?? []) visit(dep, [...trail, id]);
  colour.set(id, 'black');
};
for (const id of byId.keys()) visit(id, []);

if (errors.length) {
  console.error('feature-list.json is inconsistent:');
  for (const e of errors) console.error(`  - ${e}`);
  process.exit(1);
}

if (process.argv.includes('--print-done')) {
  console.log(features.filter((f) => f.status === 'done').map((f) => f.id).join(' '));
} else {
  const counts = Object.fromEntries(STATUSES.map((s) => [s, features.filter((f) => f.status === s).length]));
  console.log(`feature-list.json ok: ${features.length} features (${STATUSES.map((s) => `${counts[s]} ${s}`).join(', ')})`);
}
