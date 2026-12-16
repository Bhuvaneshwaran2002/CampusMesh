import { createConnection } from 'node:net'
import assert from 'node:assert/strict'
import {randomUUID} from 'node:crypto'
const {CAMPUS_QA,QA_PASSWORD,QA_BASE_URL:base,REDIS_PORT}=process.env
assert(CAMPUS_QA==='isolated' && QA_PASSWORD && REDIS_PORT && new URL(base).hostname==='127.0.0.1')
function ttl(){
 return new Promise((resolve,reject)=>{
  const socket=createConnection(Number(REDIS_PORT),'127.0.0.1',()=>socket.write('PTTL "campusmesh:v2:resources::SimpleKey []"\r\n'))
  socket.setTimeout(3000,()=>socket.destroy(new Error("Redis timeout")))
  socket.once('error',reject)
  socket.once('data',data=>{socket.end();resolve(Number(data.toString().slice(1).trim()))})
 })
}
const auth=await fetch(base+'/api/users/login',{method:'POST',body:new URLSearchParams({username:'qamanager',password:QA_PASSWORD})})
assert.equal(auth.status,200)
const headers={Authorization:'Bearer '+(await auth.json()).token}
const url=base+'/api/resources'
const get=async()=>{const r=await fetch(url,{headers});assert(r.ok);return r.json()}
await get()
const lifetime=await ttl()
assert(lifetime>0&&lifetime<=60000,'cache TTL outside expected range '+lifetime)
await get()
assert((await ttl())<=lifetime)
const title=randomUUID()
const result=await fetch(url,{method:'POST',headers:{...headers,'Content-Type':'application/json'},body:JSON.stringify({title,ownerName:'Redis QA',category:'Test'})})
assert.equal(result.status,201)
assert.equal(await ttl(),-2)
assert((await get()).some(r=>r.title===title))
assert(await ttl()>0)
console.log('PASS resource cache fill, expiry setting, cache hit, invalidation and repopulation')
