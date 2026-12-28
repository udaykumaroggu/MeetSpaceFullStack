import test from 'node:test';
import assert from 'node:assert/strict';
import { validateRegistration, validateBooking, bookingPayload, validateRoom, toLocalInput } from '../src/validation.js';
import { queryString, request, ApiError } from '../src/api.js';

test('registration requires matching password and valid email', () => {
  assert.deepEqual(validateRegistration({displayName:'Uday Kumar',email:'uday@example.test',password:'My-test-password',confirm:'My-test-password'}),{});
  assert.ok(validateRegistration({displayName:'A',email:'bad',password:'tiny',confirm:'different'}).confirm);
  assert.ok(validateRegistration({displayName:'Name',email:'a@b.test',password:'€'.repeat(25),confirm:'€'.repeat(25)}).password);
});
test('booking validation and UTC conversion', () => {
  const now=new Date(2027,0,12,9).getTime();
  const room={id:1,active:true,capacity:8};
  const body={roomId:'1',purpose:'Sprint planning',attendees:'4',startsAt:toLocalInput(new Date(now+3600000)),endsAt:toLocalInput(new Date(now+7200000))};
  assert.deepEqual(validateBooking(body,room,now),{});
  assert.equal(bookingPayload(body).roomId,1);
  assert.equal(bookingPayload(body).startsAt,new Date(now+3600000).toISOString());
  assert.ok(validateBooking({...body,attendees:'9'},room,now).attendees);
  assert.ok(validateBooking({...body,endsAt:body.startsAt},room,now).endsAt);
  assert.ok(validateBooking(body,{...room,active:false},now).roomId);
});
test('room input validation',()=>{
  assert.deepEqual(validateRoom({code:'TEST-01',name:'Test room',location:'Floor 1',capacity:'12',active:true}),{});
  assert.ok(validateRoom({code:'!',name:'',location:'',capacity:'0',active:true}).code);
});
test('HTTP API attaches bearer token and serializes request',async()=>{
  const original=globalThis.fetch;
  globalThis.fetch=async(url,opts)=>{
    assert.equal(url,'/api/v1/bookings');
    assert.equal(opts.headers.Authorization,'Bearer test-token');
    assert.equal(opts.headers['Idempotency-Key'],'abc-123456');
    assert.equal(opts.credentials,'omit');
    assert.equal(JSON.parse(opts.body).roomId,1);
    return new Response(JSON.stringify({id:7}),{status:201,headers:{'content-type':'application/json'}});
  };
  try{assert.deepEqual(await request('/bookings',{token:'test-token',method:'POST',body:{roomId:1},headers:{'Idempotency-Key':'abc-123456'}}),{id:7});}
  finally{globalThis.fetch=original;}
});
test('API errors and query serialization',async()=>{
  assert.equal(queryString({active:false,page:0,search:'a b',status:''}),'?active=false&page=0&search=a+b');
  const original=globalThis.fetch;
  globalThis.fetch=async()=>new Response(JSON.stringify({code:'FORBIDDEN',message:'Forbidden'}),{status:403,headers:{'content-type':'application/json'}});
  try{await assert.rejects(()=>request('/rooms'),e=>e instanceof ApiError&&e.status===403&&e.code==='FORBIDDEN');}
  finally{globalThis.fetch=original;}
});
