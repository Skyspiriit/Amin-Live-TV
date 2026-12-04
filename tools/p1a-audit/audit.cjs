#!/usr/bin/env node
'use strict';
// Maintenance tool only. Never imported by Gradle or bundled in the Android application.
const fs=require('node:fs'),path=require('node:path'),crypto=require('node:crypto');
const ROOT=path.resolve(__dirname,'../..'),MAX_BYTES=4*1024*1024,MAX_ROWS=5000;
const SOURCES=[
 {id:'iptv-fas',url:'https://iptv-org.github.io/iptv/languages/fas.m3u'},
 {id:'iptv-ir',url:'https://iptv-org.github.io/iptv/countries/ir.m3u'},
 {id:'persiana',url:'https://raw.githubusercontent.com/Samhouston010/persiana-tv-epg/main/final.m3u'},
 {id:'darknama',url:'https://raw.githubusercontent.com/DarkNamaTv/FaTv/main/data/channels.json',json:true},
 {id:'iptv-news',url:'https://iptv-org.github.io/iptv/categories/news.m3u'},
 {id:'iptv-sports',url:'https://iptv-org.github.io/iptv/categories/sports.m3u'}
];
const hash=s=>crypto.createHash('sha256').update(s).digest('hex');
function normalized(s){return String(s||'').normalize('NFKC').toLowerCase().replace(/\(\d{3,4}p\)|\[not 24\/7\]|\b(hd|sd|fhd|uhd)\b/g,'').replace(/[يى]/g,'ی').replace(/ك/g,'ک').replace(/[\u064b-\u065f\u0670\u0640\u200c-\u200f]/g,'').replace(/[۰-۹]/g,c=>String(c.charCodeAt(0)-1776)).replace(/[٠-٩]/g,c=>String(c.charCodeAt(0)-1632)).replace(/[^\p{L}\p{N}]+/gu,' ').trim();}
function inspectUrl(raw){
 try{const u=new URL(String(raw).trim());if(!['http:','https:'].includes(u.protocol))return {url:'[unsupported protocol]',rejection:'unsupported protocol'};
 if(u.username||u.password||/\/(live|movie|series)\/[^/]+\/[^/]+\//i.test(u.pathname))return {url:'[credential-bearing URL redacted]',rejection:'credentials/private subscription'};
 if([...u.searchParams.keys()].some(k=>/token|key|auth|sign|expire|password|user|session/i.test(k)))return {url:u.origin+u.pathname+'?[redacted]',rejection:'transient token or credential query'};
 if(u.protocol!=='https:')return {url:u.href,rejection:'HTTP not supported by production network policy'};
 if(!u.hostname.includes('.')||/^(localhost|127\.|10\.|192\.168\.|169\.254\.|172\.(1[6-9]|2\d|3[01])\.)/.test(u.hostname)||u.hostname.includes(':'))return {url:'[non-public host redacted]',rejection:'non-public destination'};
 u.hash='';return {url:u.href};}catch{return {url:'[invalid URL]',rejection:'invalid URL'};}
}
function safeUrl(raw){const r=inspectUrl(raw);return {...r,urlSha256:hash(r.rejection?String(raw).trim():r.url)};}
function parseM3u(text){
 const rows=[];let meta=null,requirements=[];
 for(const raw of text.replace(/^\ufeff/,'').split(/\r?\n/)){
 const line=raw.trim();if(line.length>8192)throw Error('Oversized M3U line');
 if(line.startsWith('#EXTINF:')){const comma=line.indexOf(',');const attrs={};for(const m of line.slice(0,comma).matchAll(/([\w-]+)="([^"]*)"/g))attrs[m[1]]=m[2];meta={name:line.slice(comma+1).replace(/[\u0000-\u001f]/g,'').slice(0,160),tvgId:attrs['tvg-id']||'',group:attrs['group-title']||''};requirements=[];}
 else if(/^#(EXTVLCOPT|KODIPROP|EXTHTTP)/.test(line))requirements.push('custom headers/player properties not imported');
 else if(line&&!line.startsWith('#')&&meta){rows.push({...meta,...safeUrl(line),requirements});meta=null;if(rows.length>MAX_ROWS)throw Error('Playlist row cap exceeded');}
 }return rows;
}
function parseDarknama(text){const j=JSON.parse(text);if(!Array.isArray(j.channels)||j.channels.length>MAX_ROWS)throw Error('Invalid bounded FaTv document');return j.channels.flatMap(c=>{const src=[{channel_url:c.channel_url,channel_referer:c.channel_referer,isvip:c.isvip},...(c.sources||[])];return src.slice(0,8).map(s=>({name:c.channel_name||c.channel_name_en,englishName:c.channel_name_en,tvgId:'',group:c.category_name_en||c.category_name,...safeUrl(s.channel_url),requirements:s.channel_referer?['upstream supplies a Referer; no impersonation imported']:[],rejection:s.isvip?'VIP/private source':safeUrl(s.channel_url).rejection}));});}
async function download(url){
 const allowed=new Set(SOURCES.map(s=>new URL(s.url).hostname));let current=url;
 for(let redirect=0;redirect<4;redirect++){
 if(!allowed.has(new URL(current).hostname))throw Error('Unexpected feed redirect host');
 const r=await fetch(current,{redirect:'manual',signal:AbortSignal.timeout(20000),headers:{'User-Agent':'Amin-TV-P1A-Catalogue-Audit/1.0'}});
 if([301,302,303,307,308].includes(r.status)){current=new URL(r.headers.get('location'),current).href;continue;}
 if(!r.ok)throw Error('Feed HTTP '+r.status);const chunks=[];let length=0;
 for await(const b of r.body){length+=b.length;if(length>MAX_BYTES)throw Error('Feed byte cap exceeded');chunks.push(b);}return Buffer.concat(chunks);
 }throw Error('Feed redirect cap exceeded');
}
function compare(rows,catalogue){
 const byUrl=new Map(),byName=new Map();for(const c of catalogue.channels){for(const s of c.streams)byUrl.set(hash(s.url),c.id);for(const n of [c.name,c.englishName,c.id])if(n)byName.set(normalized(n),c.id);}
 const seen=new Set(),names=new Map();let duplicateUrls=0;const out=[];
 for(const row of rows){const key=row.urlSha256||hash(row.url),identity=normalized(row.englishName||row.name);if(seen.has(key))duplicateUrls++;seen.add(key);names.set(identity,(names.get(identity)||0)+1);
 out.push({...row,existingId:byUrl.get(key)||byName.get(normalized(row.name))||byName.get(identity)||null,exactExistingUrl:byUrl.has(key),urlSha256:key});}
 return {rows:out,summary:{rows:rows.length,uniqueUrls:seen.size,duplicateUrls,identities:names.size,existingUrlMatches:out.filter(r=>r.exactExistingUrl).length,existingIdentityMatches:out.filter(r=>r.existingId).length,rejected:out.filter(r=>r.rejection).length}};
}
function verifyEvidence(e,row){return !!(e&&e.urlSha256===row.urlSha256&&e.region==='Portugal'&&e.player==='Amin TV LivePlayer / Media3 1.8.0'&&e.videoFrames>=30&&e.audioBuffers>=10&&e.playedMs>=20000&&e.completedAt&&e.error==null);}
function proposalPatch(catalogue,selected){
 const operations=[{op:'test',path:'/revision',value:catalogue.revision}];
 for(const r of selected){
  if(!['new candidate','existing-channel fallback'].includes(r.action))continue;
  if(r.rights!=='official public player'||safeUrl(r.url).rejection||!verifyEvidence(r.evidence,r))throw Error('Unverified proposal source');
  const date=r.evidence.completedAt.slice(0,10),index=catalogue.channels.findIndex(c=>c.id===r.existingId);
  const stream={url:r.url,type:/\.mpd(?:\?|$)/i.test(r.url)?'dash':'hls',priority:1,attribution:r.officialPage,lastVerified:date};
  if(r.existingId){
   if(index<0)throw Error('Proposed existing ID not found');const c=catalogue.channels[index];
   if(c.streams.some(s=>s.url===r.url))continue;
   if(c.streams.length>=6||Math.max(0,...c.streams.map(s=>s.priority))>=999)continue;
   stream.priority=Math.max(0,...c.streams.map(s=>s.priority))+1;
   const base='/channels/'+index;
   operations.push({op:'test',path:base+'/id',value:c.id},{op:'add',path:base+'/streams/-',value:stream},{op:'replace',path:base+'/status',value:'verified'},{op:'replace',path:base+'/lastVerified',value:date});
   if(!c.sourceAttribution.includes(r.officialPage))operations.push({op:'add',path:base+'/sourceAttribution/-',value:r.officialPage});
  }else{
   if(!/^[a-z0-9][a-z0-9_-]{0,79}$/.test(r.proposedId)||catalogue.channels.some(c=>c.id===r.proposedId))throw Error('Invalid/duplicate proposed ID');
   if(!['news','sports','domestic'].includes(r.proposedCategory))throw Error('Explicit supported proposed category required');
   operations.push({op:'add',path:'/channels/-',value:{id:r.proposedId,name:r.proposedName||r.name,englishName:r.englishName||r.name,categories:[r.proposedCategory],origin:'satellite',status:'verified',lastVerified:date,logo:null,sourceAttribution:[r.officialPage,r.originalSource],streams:[stream]}});
  }
 }return operations;
}
async function main(){
 const args=new Set(process.argv.slice(2)),cache=path.join(ROOT,'build/p1a-audit'),reportDir=path.join(ROOT,'docs/p1a');fs.mkdirSync(cache,{recursive:true});fs.mkdirSync(reportDir,{recursive:true});
 const catalogue=JSON.parse(fs.readFileSync(path.join(ROOT,'channels.json'),'utf8')),all=[],feeds=[];
 for(const source of SOURCES){const file=path.join(cache,source.id+'.txt'),meta=file+'.json';try{
 if(args.has('--fetch')){const bytes=await download(source.url);fs.writeFileSync(file,bytes);fs.writeFileSync(meta,JSON.stringify({fetchedAt:new Date().toISOString(),sha256:hash(bytes)},null,2));}
 const bytes=fs.readFileSync(file);if(bytes.length>MAX_BYTES)throw Error('Cached feed too large');const rows=(source.json?parseDarknama:parseM3u)(bytes.toString('utf8')).map(r=>({...r,originalSource:source.url,feed:source.id}));all.push(...rows);feeds.push({...source,...JSON.parse(fs.readFileSync(meta,'utf8')),rows:rows.length});
 }catch(e){feeds.push({...source,error:e.message});}}
 const comparison=compare(all,catalogue);fs.writeFileSync(path.join(cache,'comparison.json'),JSON.stringify(comparison,null,2));
 const reviewFile=path.join(__dirname,'review.json'),reviews=fs.existsSync(reviewFile)?JSON.parse(fs.readFileSync(reviewFile,'utf8')):[];
 const evidenceFile=path.join(reportDir,'playback-evidence.json'),evidence=fs.existsSync(evidenceFile)?JSON.parse(fs.readFileSync(evidenceFile,'utf8')):[];
 const selected=[];for(const review of reviews){const matches=comparison.rows.filter(r=>(review.url&&r.url===review.url)||(!review.url&&normalized(r.englishName||r.name)===normalized(review.matchName)));if(!matches.length){selected.push({...review,status:'not found in refreshed feeds',action:'investigate'});continue;}
 const distinct=new Map();for(const r of matches.sort((a,b)=>a.requirements.length-b.requirements.length)){if(!distinct.has(r.url))distinct.set(r.url,{...r,discoveredIn:[...new Set(matches.filter(m=>m.url===r.url).map(m=>m.originalSource))]});}for(const row of [...distinct.values()].slice(0,review.maxSources||3)){
 const ev=evidence.find(e=>e.urlSha256===row.urlSha256),decoded=verifyEvidence(ev,row);
 const permitted=review.rights==='official public player'&&!row.rejection&&row.requirements.length===0;
 selected.push({...row,existingId:review.existingId||row.existingId,proposedId:review.proposedId||null,proposedName:review.proposedName,proposedCategory:review.category,canonicalBroadcaster:review.broadcaster,officialPage:review.officialPage,rights:review.rights,notes:review.notes,status:row.rejection?'rejected':decoded?'Portugal A/V decode passed':ev?.error?'Media3 playback failed in this run':'not playback verified',evidence:ev||null,action:row.rejection||review.rights==='unverified proxy'?'reject':permitted&&decoded?(row.exactExistingUrl?'existing source retained':review.existingId?'existing-channel fallback':'new candidate'):'investigate'});
 }}
 const report={generatedAt:new Date().toISOString(),catalogueRevision:catalogue.revision,catalogueSha256:hash(fs.readFileSync(path.join(ROOT,'channels.json'))),region:'Portugal',catalogueModified:false,feeds,summary:comparison.summary,selection:selected};
 fs.writeFileSync(path.join(reportDir,'discovery.json'),JSON.stringify(report,null,2)+'\n');
 fs.writeFileSync(path.join(reportDir,'discovery.md'),'# P1A source audit\n\nGenerated '+report.generatedAt+'. Catalogue revision '+catalogue.revision+' is unchanged. Upstream verification claims are not Amin TV playback evidence.\n\n'+
 '| Feed | Rows | Snapshot / failure |\n| --- | ---: | --- |\n'+feeds.map(s=>`| [${s.id}](${s.url}) | ${s.rows??0} | ${s.error||s.sha256} |`).join('\n')+'\n\n'+
 JSON.stringify(comparison.summary)+'\n\n| Candidate | Existing/proposed ID | Status | Action | Attribution / caveat |\n| --- | --- | --- | --- | --- |\n'+selected.map(r=>`| ${String(r.name||r.matchName).replaceAll('|',' ')} | ${r.existingId||r.proposedId||'—'} | ${r.status} | ${r.action} | ${r.officialPage?'['+r.broadcaster+']('+r.officialPage+')':''} ${r.notes||''} |`).join('\n')+'\n\nFull URLs, fingerprints, duplicate counts, provenance and bounded playback evidence are in discovery.json. Raw feed snapshots are local build outputs, not APK assets. No findings are published to the catalogue automatically.\n');
 const proposed=selected.filter(r=>['new candidate','existing-channel fallback'].includes(r.action));
 fs.writeFileSync(path.join(reportDir,'catalogue-proposal.json'),JSON.stringify({baseRevision:catalogue.revision,publicationApproved:false,applied:false,changes:proposed.map(r=>({action:r.action,existingId:r.existingId,proposedId:r.proposedId,name:r.name,url:r.url,format:/\.mpd(?:\?|$)/i.test(r.url)?'dash':'hls',appendAfterExistingSources:true,attribution:r.officialPage,evidence:r.evidence}))},null,2)+'\n');
 fs.writeFileSync(path.join(reportDir,'catalogue-proposal.patch.json'),JSON.stringify({requiredBaseSha256:report.catalogueSha256,publicationApproved:false,applied:false,revisionBumpRequiredOnPublication:true,operations:proposalPatch(catalogue,selected)},null,2)+'\n');
 console.log(JSON.stringify({feeds:feeds.map(s=>({id:s.id,rows:s.rows,error:s.error})),summary:comparison.summary,reviewed:selected.length,proposed:proposed.length}));
}
module.exports={normalized,safeUrl,parseM3u,parseDarknama,compare,verifyEvidence,proposalPatch};
if(require.main===module)main().catch(e=>{console.error(e.message);process.exitCode=1;});
