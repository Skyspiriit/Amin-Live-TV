// Opt-in actual-model fixture trial. Never run on a physical/family serial.
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync, spawn } = require('node:child_process');
const assert = require('node:assert/strict');
const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT;
const serial = process.env.ANDROID_SERIAL;
const expectedAvd = process.env.AMIN_CAPTION_QA_AVD;
const backendPort = Number(process.env.AMIN_CAPTION_BACKEND_PORT || 8765);
assert.ok(sdk && /^emulator-[0-9]+$/.test(serial || '') && expectedAvd, 'Explicit SDK, emulator serial and AMIN_CAPTION_QA_AVD required');
assert.ok(Number.isInteger(backendPort) && backendPort > 0 && backendPort < 65536);
assert.ok(process.argv[2], 'Pass a PRIVATE local JSON file containing address, pin and one-use code; never commit it');
const adb = path.join(sdk, 'platform-tools', process.platform === 'win32' ? 'adb.exe' : 'adb');
const pkg = 'com.enigma.aminlivetv.captions.qa';
const output = path.join(__dirname, '../app/build/outputs/live-caption-checks');
function run(args, options = {}) {
  return execFileSync(adb, ['-s', serial, ...args], { windowsHide: true, stdio: ['pipe', 'pipe', 'pipe'], timeout: 10000, maxBuffer: 8 * 1024 * 1024, ...options });
}
assert.equal(run(['emu', 'avd', 'name']).toString().split(/\r?\n/)[0].trim(), expectedAvd);
assert.ok(['ro.kernel.qemu', 'ro.boot.qemu'].some(key => run(['shell', 'getprop', key]).toString().trim() === '1'));
const config = JSON.parse(fs.readFileSync(process.argv[2], 'utf8'));
assert.equal(config.address, 'https://127.0.0.1:18765', 'Owned-media QA endpoint must use loopback');
assert.match(config.pin, /^[a-f0-9]{64}$/); assert.match(config.code, /^[0-9]{6}$/);
run(['reverse', 'tcp:18765', `tcp:${backendPort}`]);
run(['reverse', 'tcp:18766', 'tcp:18766']);
run(['shell', 'run-as', pkg, 'mkdir', '-p', 'files/p1c-checks']);
run(['shell', 'run-as', pkg, 'rm', '-f', 'files/p1c-checks/transport-control.json']);
// Capture stdout: tee must never print the private pairing code to logs.
run(['shell', 'run-as', pkg, 'tee', 'files/caption-qa-pair.json'], { input: JSON.stringify(config) });
const child = spawn(adb, ['-s', serial, 'shell', 'am', 'instrument', '-w', '-r', '-e', 'class',
  'com.enigma.aminlivetv.P1cCaptionPipelineTest', pkg + '.test/androidx.test.runner.AndroidJUnitRunner'], { windowsHide: true });
let result = '', phase = '';
child.stdout.on('data', data => { result += data.toString(); });
child.stderr.on('data', data => { result += data.toString(); });
const interval = setInterval(() => {
  try {
    const control = JSON.parse(run(['exec-out', 'run-as', pkg, 'cat', 'files/p1c-checks/transport-control.json']).toString());
    if (control.phase !== phase) {
      phase = control.phase;
      if (phase === 'disconnect') run(['reverse', '--remove', 'tcp:18765']);
      else if (phase === 'reconnect') run(['reverse', 'tcp:18765', `tcp:${backendPort}`]);
    }
  } catch { /* The private control file exists only during the explicit outage check. */ }
}, 500);
const timeout = setTimeout(() => child.kill(), 240000);
child.on('close', () => {
  clearInterval(interval); clearTimeout(timeout);
  run(['reverse', 'tcp:18765', `tcp:${backendPort}`]);
  run(['shell', 'run-as', pkg, 'rm', '-f', 'files/caption-qa-pair.json']);
  fs.mkdirSync(output, { recursive: true });
  fs.writeFileSync(path.join(output, 'instrumentation.log'), result);
  console.log(result.slice(-4000));
  assert.ok(result.includes('OK (1 test)'), 'Real ASR/translation/TV trial failed');
  for (const name of ['owned-media-result.json', 'real-owned-media-captions.png']) {
    fs.writeFileSync(path.join(output, name), run(['exec-out', 'run-as', pkg, 'cat', 'files/p1c-checks/' + name]));
  }
  console.log('Actual-model owned-media results saved in app/build/outputs/live-caption-checks; not live news.');
});
