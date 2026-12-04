const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { execFileSync } = require('node:child_process');
const assert = require('node:assert/strict');
const root = path.join(__dirname, '..');
const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT;
assert.ok(sdk, 'Set ANDROID_HOME');
const apk = path.join(root, 'app/build/outputs/apk/debug/app-debug.apk');
const aapt = path.join(sdk, 'build-tools/35.0.0', process.platform === 'win32' ? 'aapt.exe' : 'aapt');
const metadata = execFileSync(aapt, ['dump', 'badging', apk], { encoding: 'utf8' });
assert.match(metadata, /package: name='com\.enigma\.aminlivetv\.captions\.qa'/, 'Golden preview must not replace production or other previews');
assert.match(metadata, /application-debuggable/);
assert.match(metadata, /application-label:'Amin TV Captions Preview'/);
const output = path.join(root, 'app/build/outputs/preview');
fs.mkdirSync(output, { recursive: true });
const bytes = fs.readFileSync(apk);
fs.writeFileSync(path.join(output, 'Amin-TV-Preview.apk'), bytes);
const verification = {
  package: 'com.enigma.aminlivetv.captions.qa', productionPackage: 'com.enigma.aminlivetv',
  version: metadata.match(/versionName='([^']+)'/)?.[1],
  commit: execFileSync('git', ['rev-parse', 'HEAD'], { cwd: root, encoding: 'utf8' }).trim(),
  bytes: bytes.length, sha256: crypto.createHash('sha256').update(bytes).digest('hex'),
  productionSigningKeyRequired: false, emulatorResultsArePhysicalDeviceResults: false
};
fs.writeFileSync(path.join(output, 'verification.json'), JSON.stringify(verification, null, 2) + '\n');
console.log(JSON.stringify(verification));

// Build once, then use the exact same app/test pair in both disposable emulator jobs.
const testApk = path.join(root, 'app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk');
const testMetadata = execFileSync(aapt, ['dump', 'badging', testApk], { encoding: 'utf8' });
assert.match(testMetadata, /package: name='com\.enigma\.aminlivetv\.captions\.qa\.test'/);
const testBytes = fs.readFileSync(testApk);
const packages = path.join(root, 'app/build/outputs/test-packages');
fs.mkdirSync(packages, { recursive: true });
fs.writeFileSync(path.join(packages, 'app.apk'), bytes);
fs.writeFileSync(path.join(packages, 'tests.apk'), testBytes);
fs.writeFileSync(path.join(packages, 'verification.json'), JSON.stringify({
  commit: verification.commit,
  app: { package: verification.package, file: 'app.apk', sha256: verification.sha256 },
  tests: { package: verification.package + '.test', file: 'tests.apk', sha256: crypto.createHash('sha256').update(testBytes).digest('hex') }
}, null, 2) + '\n');
