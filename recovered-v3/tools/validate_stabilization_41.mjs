import fs from 'node:fs';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const tools = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(tools, '..');
const sourcePath = path.join(tools, 'validate_stabilization_31.mjs');
const generatedPath = path.join(tools, '.validate_stabilization_41.generated.mjs');

let source = fs.readFileSync(sourcePath, 'utf8');
const replacements = [
  ["requireText(build, 'versionCode 32', 'versionCode 3.1.1');",
   "requireText(build, 'versionCode 41', 'versionCode 4.1.0');"],
  ["requireText(build, \"versionName '3.1.1'\", 'versionName 3.1.1');",
   "requireText(build, \"versionName '4.1.0'\", 'versionName 4.1.0');"],

];

for (const [before, after] of replacements) {
  if (!source.includes(before)) throw new Error(`Falta contrato base: ${before}`);
  source = source.replace(before, after);
}

// Keep the bilingual comparison entry and the independent Spanish and Latin routes.
source = source.replace(
  "requireText(readerPrefs, 'data-ministerium-align-key', 'estilos de alineación semántica');",
  "requireText(readerPrefs, 'data-ministerium-block', 'estilos del lector general');"
);

// Keep historical checks on current equivalents. Full Missal assembly is no
// longer part of the test APK. The independent artifact check inspects its ZIP.
source = source.replace(
  "forbidText(readingsActivity, 'syncDay(', 'sincronización del Leccionario al entrar');",
  "requireText(readingsActivity, 'readButton.setOnClickListener(v -> openReading())', 'actualización del Leccionario bajo acción explícita');"
);
for (const historicalAsset of [
  'app/src/main/assets/missal/es/initial.txt',
  'app/src/main/assets/missal/es/word.txt',
  'app/src/main/assets/missal/es/proper_ordinary.txt',
  'app/src/main/assets/missal/la/initial.txt',
  'app/src/main/assets/rituals/liturgiapapal/blessing_house.txt',
  'app/src/main/assets/bible-search-index.tsv'
]) source = source.replace(/^.*$/gm, line =>
  line.trim().replace(/,$/, '') === "'" + historicalAsset + "'" ? '' : line);
source = source.replace("  'app/src/main/assets/hours-clean/manifest.json',",
  "  'app/src/main/assets/hours-clean/manifest.json',\n  'app/src/main/assets/bible-index.json',\n  'app/src/main/assets/rituals/liturgiapapal/manifest.json',");
if (!fs.readFileSync(path.join(root, 'app/build.gradle'), 'utf8').includes('generateBibleSearchAsset')) {
  throw new Error('Gradle debe generar el índice bíblico vigente');
}

fs.writeFileSync(generatedPath, source, 'utf8');
try {
  const result = spawnSync(process.execPath, [generatedPath], {
    cwd: root,
    stdio: 'inherit',
  });
  if (result.error) throw result.error;
  if (result.status !== 0) process.exit(result.status ?? 1);
  console.log('Ministerium 4.1 stabilization baseline OK');
} finally {
  try { fs.unlinkSync(generatedPath); } catch {}
}
