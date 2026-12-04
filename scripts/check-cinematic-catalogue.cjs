// Phase 1 is presentation only. Pin the complete baseline, including order, IDs and subtitle data.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const crypto = require('node:crypto');
const path = require('node:path');
const bytes = fs.readFileSync(path.join(__dirname, '../channels.json'));
assert.equal(crypto.createHash('sha256').update(bytes).digest('hex'),
  '68e406bab6ee9baf431157a69426e86eba7b5eeec10510d732f589ba857d62e6',
  'The complete Golden checkpoint catalogue must remain identical to production revision 13');
console.log('Cinematic Phase 1 catalogue is byte-for-byte identical to the production baseline.');
