// Phase 1 is presentation only. Pin the complete baseline, including order, IDs and subtitle data.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const crypto = require('node:crypto');
const path = require('node:path');
const bytes = fs.readFileSync(path.join(__dirname, '../channels.json'));
assert.equal(crypto.createHash('sha256').update(bytes).digest('hex'),
  '0feb14ef663c828a14a186febb0b693fe8f2944df16703162f6fd52969870aba',
  'The complete Phase 1 catalogue must remain identical to production revision 12');
console.log('Cinematic Phase 1 catalogue is byte-for-byte identical to the production baseline.');
