const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const { execFileSync } = require('node:child_process');
const assert = require('node:assert/strict');
const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT;
assert.ok(sdk && process.env.JAVA_HOME, 'Android SDK and JDK required');
const win = process.platform === 'win32';
const tool = name => path.join(sdk, 'build-tools/35.0.0', name + (win ? '.exe' : ''));
const apk = path.resolve(process.argv[2]);
const previous = process.argv[3] && path.resolve(process.argv[3]);
function metadata(file) {
  const text = execFileSync(tool('aapt'), ['dump', 'badging', file], { encoding: 'utf8' });
  const pkg = /package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'/.exec(text);
  assert.ok(pkg, 'Package metadata missing');
  return { package: pkg[1], code: Number(pkg[2]), version: pkg[3], debuggable: text.includes('application-debuggable'), minSdk: Number(/sdkVersion:'(\d+)'/.exec(text)[1]) };
}
function certificate(file) {
  const args = ['verify', '--print-certs', file];
  const text = execFileSync(path.join(process.env.JAVA_HOME, 'bin', win ? 'java.exe' : 'java'),
    ['-jar', path.join(sdk, 'build-tools/35.0.0/lib/apksigner.jar'), ...args], { encoding: 'utf8' });
  return /certificate SHA-256 digest: ([0-9a-f]{64})/.exec(text)?.[1];
}
const info = metadata(apk);
const config = fs.readFileSync(path.join(__dirname, '../app/build.gradle.kts'), 'utf8');
const expectedVersion = /versionName = "([^"]+)"/.exec(config)[1];
const expectedCode = Number(/versionCode = (\d+)/.exec(config)[1]);
assert.equal(info.package, 'com.enigma.aminlivetv');
assert.equal(info.version, expectedVersion); assert.equal(info.code, expectedCode); assert.equal(info.minSdk, 26);
assert.equal(info.debuggable, false);
const cert = certificate(apk);
assert.equal(cert, 'ce108de5ce0ebdb7e5d118dc60ac8a2a87899f2553cdb3e9eb6abea1dfe16b3d');
if (previous) { assert.equal(certificate(previous), cert); assert.equal(metadata(previous).package, info.package); assert.ok(info.code > metadata(previous).code); }
const entries = execFileSync(path.join(process.env.JAVA_HOME, 'bin', win ? 'jar.exe' : 'jar'), ['tf', apk], { encoding: 'utf8' }).split(/\r?\n/);
assert.ok(!entries.some(n => n.startsWith('lib/')), 'No ABI-specific libraries expected');
assert.ok(!entries.some(n => /p1a-fixture|speech\.wav|\.safetensors$|\.onnx$|\.py$/.test(n)), 'No test media or AI runtime allowed');
const bytes = fs.readFileSync(apk);
console.log(JSON.stringify({ ...info, certificateSha256: cert, bytes: bytes.length, sha256: crypto.createHash('sha256').update(bytes).digest('hex'), originalAppUpdateCompatible: true, armv7CompatibleByPackaging: true }));
