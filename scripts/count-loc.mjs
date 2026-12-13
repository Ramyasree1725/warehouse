import fs from 'fs';
import path from 'path';

const ROOT = process.cwd();
const EXCLUDE = new Set(['node_modules', 'target', 'dist', 'build', '.git']);
const EXT = new Set(['.java', '.js', '.jsx', '.ts', '.tsx', '.css', '.html', '.sql', '.yml', '.yaml', '.xml', '.json', '.md', '.mjs']);

function walk(dir) {
  let out = [];
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    if (EXCLUDE.has(e.name)) continue;
    const p = path.join(dir, e.name);
    if (e.isDirectory()) out = out.concat(walk(p));
    else if (EXT.has(path.extname(e.name).toLowerCase()) && e.name !== 'package-lock.json') out.push(p);
  }
  return out;
}

const files = walk(ROOT);
const summary = { totalFiles: files.length, totalLines: 0, nonEmptyLines: 0, byArea: {} };
for (const f of files) {
  const rel = path.relative(ROOT, f);
  const area = rel.includes(path.sep) ? rel.split(path.sep)[0] : 'root';
  const lines = fs.readFileSync(f, 'utf8').split(/\r?\n/);
  const ne = lines.filter((l) => l.trim().length > 0).length;
  summary.totalLines += lines.length;
  summary.nonEmptyLines += ne;
  summary.byArea[area] = (summary.byArea[area] || 0) + ne;
}
console.log(JSON.stringify(summary, null, 2));
