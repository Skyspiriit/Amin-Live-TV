const fs=require('node:fs'),path=require('node:path'),crypto=require('node:crypto'),assert=require('node:assert/strict');
const folder=path.resolve(process.argv[2]||'.ci-packages');
const info=JSON.parse(fs.readFileSync(path.join(folder,'verification.json'),'utf8'));
assert.equal(info.app.package,'com.enigma.aminlivetv.captions.qa');
assert.equal(info.tests.package,info.app.package+'.test');
assert.equal(info.app.file,'app.apk');assert.equal(info.tests.file,'tests.apk');
assert.equal(info.commit,process.env.GITHUB_SHA,'Test packages must come from this exact CI commit');
for(const item of [info.app,info.tests])assert.equal(crypto.createHash('sha256').update(fs.readFileSync(path.join(folder,item.file))).digest('hex'),item.sha256);
console.log('Verified exact-commit isolated app/test pair; no production package is installable by this test job.');
