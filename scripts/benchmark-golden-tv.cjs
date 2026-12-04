// Matched process-cold / idle PSS / actual-key Window FrameMetrics measurements. Emulator only.
// Build/install the app and androidTest pair first. No install or physical-device command here.
const cp = require('node:child_process');
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const repo = path.join(__dirname, '..');
const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT;
assert.ok(sdk, 'Set ANDROID_HOME');
const adb = path.join(sdk, 'platform-tools', process.platform === 'win32' ? 'adb.exe' : 'adb');
const serial = process.env.ANDROID_SERIAL;
assert.match(serial || '', /^emulator-\d+$/, 'Set ANDROID_SERIAL to a disposable emulator');
const pkg = 'com.enigma.aminlivetv.captions.qa';
const phase = process.argv[2];
assert.ok(['before', 'after'].includes(phase), 'Usage: node scripts/benchmark-golden-tv.cjs before|after');
function run(args) { return cp.execFileSync(adb, ['-s', serial, ...args], { encoding: 'utf8', timeout: 240000, maxBuffer: 8e6 }); }
assert.ok(['ro.boot.qemu', 'ro.kernel.qemu'].some(p => run(['shell', 'getprop', p]).trim() === '1'), 'Emulator identity required');
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms));
const median = values => [...values].sort((a, b) => a - b)[Math.floor(values.length / 2)];
const out = path.join(repo, 'app/build/outputs/golden-benchmark', phase);
fs.mkdirSync(out, { recursive: true });
function instrument(test) {
  const text = run(['shell', 'am', 'instrument', '-w', '-r', '-e', 'class', `com.enigma.aminlivetv.GoldenBenchmarkTest#${test}`, `${pkg}.test/androidx.test.runner.AndroidJUnitRunner`]);
  fs.writeFileSync(path.join(out, test + '.log'), text);
  assert.match(text, /OK \(1 test\)/, 'Instrumentation failed; see saved log');
}
(async () => {
  instrument('prepareMatchedHomeState');
  const starts = [];
  for (let i = 0; i < 10; i++) {
    run(['shell', 'am', 'force-stop', pkg]);
    const raw = run(['shell', 'am', 'start', '--user', '0', '-W', '-n', `${pkg}/com.enigma.aminlivetv.MainActivity`]);
    assert.match(raw, /Status: ok/);
    assert.match(raw, /LaunchState: COLD/);
    if (i) starts.push({ totalTimeMs: Number(/TotalTime: (\d+)/.exec(raw)?.[1]), waitTimeMs: Number(/WaitTime: (\d+)/.exec(raw)?.[1]), raw });
    await sleep(600);
  }
  await sleep(1500);
  const pssKiB = [];
  for (let i = 0; i < 3; i++) {
    const raw = run(['shell', 'dumpsys', 'meminfo', pkg]);
    fs.writeFileSync(path.join(out, `memory-${i}.txt`), raw);
    assert.match(raw, /TOTAL PSS:\s+\d+/);
    pssKiB.push(Number(/TOTAL PSS:\s+(\d+)/.exec(raw)[1]));
    await sleep(300);
  }
  instrument('measureHomeFocusNavigation');
  const navigation = JSON.parse(run(['exec-out', 'run-as', pkg, 'cat', 'files/golden-checks/navigation.json']));
  const apk = path.join(repo, 'app/build/outputs/apk/debug/app-debug.apk');
  const result = { phase, physicalDevice: false, starts, startupMedianMs: median(starts.map(s => s.totalTimeMs)),
    pssKiB, pssMedianKiB: median(pssKiB), navigation, apkBytes: fs.statSync(apk).size };
  fs.writeFileSync(path.join(out, 'performance.json'), JSON.stringify(result, null, 2) + '\n');
  console.log(JSON.stringify({ phase, startupMedianMs: result.startupMedianMs, pssMedianKiB: result.pssMedianKiB, apkBytes: result.apkBytes }));
})().catch(error => { console.error(error.message); process.exitCode = 1; });
