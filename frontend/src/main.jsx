import { StrictMode, useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { AuthProvider, useAuth } from './auth.jsx';
import { useRoute, Redirect, Link } from './router.jsx';
import { Brand, Button } from './components.jsx';
import AuthPage from './AuthPage.jsx';
import Dashboard from './Dashboard.jsx';
import Rooms from './Rooms.jsx';
import BookRoom from './BookRoom.jsx';
import Bookings from './Bookings.jsx';
import AdminRooms from './AdminRooms.jsx';
import './styles.css';

function Layout({path,children}) {
  const {user,logout}=useAuth();
  const [menu,setMenu]=useState(false);
  useEffect(()=>setMenu(false),[path]);
  const items=[['/','Overview','⌂'],['/rooms','Meeting rooms','▤'],['/bookings',user.role==='ADMIN'?'Reservations':'My reservations','▦'],['/book','New reservation','＋']];
  if(user.role==='ADMIN')items.push(['/admin/rooms','Manage rooms','⚙']);
  const initials=user.displayName.trim().split(/\s+/).slice(0,2).map(s=>s[0]?.toUpperCase()).join('');
  return <div className="app-shell">
    <aside className={'sidebar '+(menu?'open':'')}><div className="sidebar-brand"><Brand/><button className="icon-btn mobile-only" onClick={()=>setMenu(false)} aria-label="Close menu">×</button></div>
      <div className="nav-label">Workspace</div>
      <nav aria-label="Main navigation">{items.map(([to,label,icon])=><Link to={to} key={to} onClick={()=>setMenu(false)} aria-current={path===to?'page':undefined} className={'nav-item '+(path===to?'selected':'')}><span aria-hidden="true" className="nav-icon">{icon}</span>{label}</Link>)}</nav>
      <div className="sidebar-bottom"><div className="sidebar-profile"><span className="avatar">{initials}</span><div><strong>{user.displayName}</strong><small>{user.role==='ADMIN'?'Administrator':'Member'}</small></div></div><button onClick={()=>logout()} className="signout">Sign out <span aria-hidden="true">↗</span></button></div>
    </aside>
    <div className="work-area"><header className="topbar"><button className="icon-btn mobile-only" onClick={()=>setMenu(v=>!v)} aria-label="Open menu" aria-expanded={menu}>☰</button><div className="crumb"><span>MeetSpace</span><span className="crumb-divider">/</span><strong>{items.find(i=>i[0]===path)?.[1]||'Workspace'}</strong></div><div className="top-user"><span className="avatar small">{initials}</span><span>{user.role==='ADMIN'?'Administrator':user.displayName}</span></div></header>
      <main className="content" id="content">{children}</main></div>
    {menu&&<button className="menu-backdrop" aria-label="Close navigation" onClick={()=>setMenu(false)}/>}
  </div>;
}
function App(){
  const {user}=useAuth();
  const {path,query}=useRoute();
  if(!user){
    if(path!=='/login'&&path!=='/register')return <Redirect to="/login"/>;
    return <AuthPage key={path} registering={path==='/register'}/>;
  }
  if(path==='/login'||path==='/register')return <Redirect to="/"/>;
  let page;
  switch(path){
    case '/': page=<Dashboard/>;break;
    case '/rooms':page=<Rooms/>;break;
    case '/book':page=<BookRoom key={query.get('room')||''} selectedRoom={query.get('room')}/>;break;
    case '/bookings':page=<Bookings created={query.get('created')==='1'}/>;break;
    case '/admin/rooms':page=user.role==='ADMIN'?<AdminRooms/>:<section className="panel state-panel"><h1>Access denied</h1><p>Only administrators can manage rooms.</p><Link className="btn btn-primary" to="/">Back to overview</Link></section>;break;
    default:page=<section className="panel state-panel"><h1>Page not found</h1><Link className="btn btn-primary" to="/">Back to overview</Link></section>;
  }
  return <Layout path={path}>{page}</Layout>;
}
createRoot(document.getElementById('root')).render(<StrictMode><AuthProvider><App/></AuthProvider></StrictMode>);
