// Phase 1 is presentation only. Pin the complete baseline, including order, IDs and subtitle data.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const crypto = require('node:crypto');
const path = require('node:path');
const bytes = fs.readFileSync(path.join(__dirname, '../channels.json'));
assert.equal(crypto.createHash('sha256').update(bytes).digest('hex'),
  // Revision 14 = revision 13 (68e406ba…) plus only the owner-approved Persiana Sports 1-4 sources.
  '48d6b037bc758f14e067587db7fc89fdf47749bbcacae79f5a3d0c953385d100',
  'The complete catalogue must remain identical to approved production revision 14');
console.log('Catalogue is byte-for-byte identical to the approved production revision 14.');
