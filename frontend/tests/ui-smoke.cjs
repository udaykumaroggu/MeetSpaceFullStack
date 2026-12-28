// Browser smoke test against a mocked API; start npm run preview in another terminal.
const assert = require('node:assert/strict');
const { chromium } = require('playwright');
const base = process.env.UI_BASE_URL || 'http://127.0.0.1:4173';
(async()=>{
 const browser = await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH ? {executablePath:process.env.CHROMIUM_PATH} : {})});
 try {
  const page = await browser.newPage({viewport:{width:1440,height:960}});
  const errors=[];page.on('pageerror',e=>errors.push(e.message));
  let bookings=[],rooms=[{id:1,code:'MAPLE-01',name:'Maple Conference Room',location:'Floor 1',capacity:12,active:true},{id:2,code:'CEDAR-02',name:'Cedar Meeting Room',location:'Floor 2',capacity:6,active:true},{id:3,code:'OAK-03',name:'Oak Training Room',location:'Floor 3',capacity:30,active:false}];
  const user={id:1,displayName:'Uday Kumar',email:'uday@example.test',role:'USER'};
  const admin={id:2,displayName:'Admin',email:'admin@example.test',role:'ADMIN'};
  function paginated(content,url){const size=Number(url.searchParams.get('size')||10),page=Number(url.searchParams.get('page')||0);return {content:content.slice(page*size,(page+1)*size),page,size,totalElements:content.length,totalPages:Math.ceil(content.length/size),last:(page+1)*size>=content.length};}
  await page.route('**/api/v1/**',async route=>{
    const req=route.request(),url=new URL(req.url()),path=url.pathname.replace('/api/v1',''),method=req.method(),auth=req.headers().authorization;
    const json=(status,data)=>route.fulfill({status,contentType:'application/json',body:JSON.stringify(data)});
    if(path==='/auth/register'){assert.equal(req.postDataJSON().displayName,'Uday Kumar');return json(201,user);}
    if(path==='/auth/login'){const body=req.postDataJSON(),who=body.email===admin.email?admin:user;return json(200,{accessToken:who.role+'-test-token',tokenType:'Bearer',expiresIn:900,user:who});}
    if(!auth)return json(401,{message:'Unauthorized',code:'UNAUTHORIZED'});
    const isAdmin=auth.includes('ADMIN');
    if(path==='/summary')return isAdmin?json(200,{rooms:rooms.length,activeRooms:rooms.filter(r=>r.active).length,bookings:bookings.length,confirmed:bookings.filter(b=>b.status==='CONFIRMED').length,cancelled:bookings.filter(b=>b.status==='CANCELLED').length}):json(403,{message:'Forbidden'});
    if(path==='/rooms'&&method==='GET'){
      let list=rooms.filter(r=>(!url.searchParams.has('active')||String(r.active)===url.searchParams.get('active'))&&r.name.toLowerCase().includes((url.searchParams.get('search')||'').toLowerCase()));
      return json(200,paginated(list,url));
    }
    if(path.includes('/availability'))return json(200,{available:true});
    if(path==='/rooms'&&method==='POST'){assert.ok(isAdmin);const room={id:rooms.length+1,...req.postDataJSON()};rooms.push(room);return json(201,room);}
    if(/^\/rooms\/\d+$/.test(path)&&method==='PUT'){assert.ok(isAdmin);const id=Number(path.split('/').pop());const room={id,...req.postDataJSON()};rooms=rooms.map(r=>r.id===id?room:r);return json(200,room);}
    if(/^\/rooms\/\d+$/.test(path)&&method==='DELETE'){assert.ok(isAdmin);rooms=rooms.filter(r=>r.id!==Number(path.split('/').pop()));return route.fulfill({status:204});}
    if(path==='/bookings'&&method==='POST'){const body=req.postDataJSON();assert.ok(req.headers()['idempotency-key']);assert.equal(typeof body.roomId,'number');assert.equal(body.purpose,'Project meeting');assert.ok(!('bookerEmail' in body));const booking={id:1,...body,roomName:rooms.find(r=>r.id===body.roomId).name,bookerName:user.displayName,bookerEmail:user.email,status:'CONFIRMED'};bookings.push(booking);return json(201,booking);}
    if(path==='/bookings'&&method==='GET'){let list=bookings.filter(b=>(!url.searchParams.has('status')||b.status===url.searchParams.get('status')));return json(200,paginated(list,url));}
    if(path==='/bookings/1/status'&&method==='PATCH'){bookings[0].status='CANCELLED';return json(200,bookings[0]);}
    return json(404,{message:'Unknown mock endpoint '+path});
  });
  await page.goto(base);
  await page.getByRole('heading',{name:'Welcome back'}).waitFor();
  await page.getByRole('link',{name:'Create an account'}).click();
  await page.getByRole('button',{name:'Create account'}).click();
  await page.getByText('Enter a valid email address.').waitFor();
  await page.getByLabel('Full name').fill('Uday Kumar');
  await page.getByLabel('Email address').fill('uday@example.test');
  await page.getByLabel('Password',{exact:true}).fill('Test-only-password');
  await page.getByLabel('Confirm password').fill('Test-only-password');
  await page.getByRole('button',{name:'Create account'}).click();
  await page.getByRole('heading',{name:'Hello, Uday'}).waitFor();
  await page.getByRole('heading',{name:'Explore meeting rooms'}).waitFor();
  assert.equal(await page.getByRole('link',{name:'Manage rooms'}).count(),0);
  if(process.env.UI_SCREENSHOT)await page.screenshot({path:process.env.UI_SCREENSHOT,fullPage:true});
  await page.getByRole('link',{name:'Meeting rooms',exact:true}).click();
  await page.getByLabel('Search room name').fill('Maple');
  await page.getByRole('heading',{name:'Maple Conference Room'}).waitFor();
  await page.waitForTimeout(450);
  assert.equal(await page.getByRole('heading',{name:'Cedar Meeting Room'}).count(),0);
  await page.getByRole('link',{name:'Reserve room'}).click();
  await page.getByLabel('Meeting purpose').fill('Project meeting');
  await page.getByLabel('Attendees',{exact:true}).fill('3');
  await page.getByRole('button',{name:'Check availability'}).click();
  await page.getByText('The room is available for this time.').waitFor();
  await page.getByRole('button',{name:'Confirm reservation'}).click();
  await page.getByText('Reservation successfully created.').waitFor();
  await page.getByText('Project meeting',{exact:true}).waitFor();
  await page.getByRole('button',{name:'Cancel',exact:true}).click();
  await page.getByRole('button',{name:'Cancel reservation',exact:true}).click();
  await page.getByText('Reservation cancelled.').waitFor();
  await page.goto(base+'/#/admin/rooms');
  await page.getByRole('heading',{name:'Access denied'}).waitFor();
  await page.getByRole('button',{name:'Sign out'}).click();
  await page.getByLabel('Email address').fill(admin.email);
  await page.getByLabel('Password',{exact:true}).fill('Test-only-admin-password');
  await page.getByRole('button',{name:'Sign in'}).click();
  await page.getByRole('link',{name:'Manage rooms'}).click();
  await page.getByRole('button',{name:'Add room'}).click();
  await page.getByLabel('Room code').fill('TEST-04');
  await page.getByLabel('Room name').fill('New room');
  await page.getByLabel('Location').fill('Floor 4');
  await page.getByLabel('Capacity').fill('10');
  await page.getByRole('button',{name:'Save room'}).click();
  await page.getByText('Room created.').waitFor();
  let row=page.locator('tr').filter({hasText:'New room'});
  await row.getByRole('button',{name:'Edit'}).click();
  await page.getByLabel('Room name').fill('Updated room');
  await page.getByRole('button',{name:'Save room'}).click();
  await page.getByText('Room updated.').waitFor();
  row=page.locator('tr').filter({hasText:'Updated room'});
  await row.getByRole('button',{name:'Delete'}).click();
  await page.getByRole('button',{name:'Delete room',exact:true}).click();
  await page.getByText('Room deleted.').waitFor();
  await page.setViewportSize({width:390,height:844});
  await page.getByRole('button',{name:'Open menu'}).click();
  await page.getByRole('link',{name:'Overview'}).click();
  await page.getByRole('heading',{name:'Hello, Admin'}).waitFor();
  await page.getByRole('heading',{name:'Explore meeting rooms'}).waitFor();
  assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),'mobile horizontal overflow');
  assert.deepEqual(errors,[]);
  console.log('PASS: registration validation, signup/login, USER route guard, room search, reservation/check/cancel, admin room CRUD, mobile navigation and overflow');
 }finally{await browser.close();}
})().catch(error=>{console.error(error);process.exitCode=1;});
