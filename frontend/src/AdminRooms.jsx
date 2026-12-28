import { useState } from 'react';
import { useAuth } from './auth.jsx';
import { useQuery, useDebounced } from './hooks.js';
import { queryString } from './api.js';
import { validateRoom } from './validation.js';
import { PageHeader, Button, Field, Status, ErrorNotice, Loading, Empty, Pager, Modal } from './components.jsx';

const blank = { code:'', name:'', location:'', capacity:'4', active:true };

function RoomEditor({ room, onClose, onSaved }) {
  const { api } = useAuth();
  const [values,setValues] = useState(room ? {...room,capacity:String(room.capacity)} : blank);
  const [errors,setErrors] = useState({});
  const [error,setError] = useState(null);
  const [busy,setBusy] = useState(false);
  const change = key => e=>{setValues(v=>({...v,[key]:key==='active'?e.target.checked:e.target.value}));setErrors(v=>({...v,[key]:undefined}));};
  async function save(e) {
    e.preventDefault(); if (busy) return;
    const found=validateRoom(values);setErrors(found);setError(null);
    if(Object.keys(found).length)return;
    const body={code:values.code.trim().toUpperCase(),name:values.name.trim(),location:values.location.trim(),capacity:Number(values.capacity),active:values.active};
    setBusy(true);
    try{await api(room?'/rooms/'+room.id:'/rooms',{method:room?'PUT':'POST',body});onSaved(room?'Room updated.':'Room created.');}
    catch(err){setError(err);setErrors(err.fields||{});}finally{setBusy(false);}
  }
  return <Modal title={room?'Edit room':'Add a meeting room'} busy={busy} onClose={onClose}><ErrorNotice error={error}/><form noValidate onSubmit={save}>
    <Field label="Room code" id="code" error={errors.code}><input id="code" value={values.code} onChange={change('code')} placeholder="e.g. ROOM-07" maxLength={20} required/></Field>
    <Field label="Room name" id="name" error={errors.name}><input id="name" value={values.name} onChange={change('name')} maxLength={100} required/></Field>
    <Field label="Location" id="location" error={errors.location}><input id="location" value={values.location} onChange={change('location')} maxLength={120} required/></Field>
    <Field label="Capacity" id="capacity" error={errors.capacity}><input id="capacity" type="number" min="1" max="1000" value={values.capacity} onChange={change('capacity')} required/></Field>
    <label className="check-row"><input type="checkbox" checked={values.active} onChange={change('active')}/> Active and reservable</label>
    <div className="form-actions"><Button type="button" variant="secondary" disabled={busy} onClick={onClose}>Cancel</Button><Button disabled={busy} type="submit">{busy?'Saving…':'Save room'}</Button></div>
  </form></Modal>;
}

export default function AdminRooms() {
  const {api}=useAuth();
  const [term,setTerm]=useState(''), [active,setActive]=useState(''), [page,setPage]=useState(0);
  const [editing,setEditing]=useState(null),[deleting,setDeleting]=useState(null);
  const [message,setMessage]=useState(''),[error,setError]=useState(null),[busy,setBusy]=useState(false);
  const search=useDebounced(term);
  const data=useQuery(signal=>api('/rooms'+queryString({search,active,page,size:10}),{signal}),[api,search,active,page]);
  const summary=useQuery(signal=>api('/summary',{signal}),[api]);
  function refresh(msg){setMessage(msg);setEditing(null);setDeleting(null);data.reload();summary.reload();}
  async function remove(){if(busy)return;setBusy(true);setError(null);try{await api('/rooms/'+deleting.id,{method:'DELETE'});setPage(0);refresh('Room deleted.');}catch(err){setError(err);}finally{setBusy(false);}}
  return <>
    <PageHeader title="Room management" subtitle="Manage the workspace's meeting rooms and availability." action={<Button onClick={()=>setEditing({room:null})}>+ Add room</Button>}/>
    {summary.loading?<Loading text="Loading workspace totals…"/>:summary.error?<ErrorNotice error={summary.error} retry={summary.reload}/>:<div className="metric-grid">{[['Total rooms',summary.data.rooms],['Active rooms',summary.data.activeRooms],['Confirmed bookings',summary.data.confirmed],['Cancelled bookings',summary.data.cancelled]].map(([label,val])=><article className="metric" key={label}><p>{label}</p><strong>{val}</strong></article>)}</div>}
    {message&&<div className="notice success" role="status">{message}<button className="text-btn" onClick={()=>setMessage('')}>Dismiss</button></div>}
    <div className="filters"><label className="search-field"><span aria-hidden="true">⌕</span><input aria-label="Search rooms" placeholder="Search room name…" maxLength={100} value={term} onChange={e=>{setTerm(e.target.value);setPage(0);}}/></label><select aria-label="Room status" value={active} onChange={e=>{setActive(e.target.value);setPage(0);}}><option value="">All statuses</option><option value="true">Active only</option><option value="false">Inactive only</option></select></div>
    {data.loading?<Loading/>:data.error?<ErrorNotice error={data.error} retry={data.reload}/>:<section className="panel">
      {data.data.content.length?<div className="table-scroll"><table><thead><tr><th>Room</th><th>Location</th><th>Capacity</th><th>Status</th><th>Actions</th></tr></thead><tbody>{data.data.content.map(r=><tr key={r.id}><td><strong>{r.name}</strong><span className="table-sub">{r.code}</span></td><td>{r.location}</td><td>{r.capacity} seats</td><td><Status status={r.active?'ACTIVE':'INACTIVE'}/></td><td><div className="row-actions"><button className="text-btn" onClick={()=>setEditing({room:r})}>Edit</button><button className="text-btn danger-text" onClick={()=>{setError(null);setDeleting(r);}}>Delete</button></div></td></tr>)}</tbody></table></div>:<Empty title="No rooms found" description="Change the filters or create a new room."/>}<Pager data={data.data} setPage={setPage}/></section>}
    {editing&&<RoomEditor room={editing.room} onClose={()=>setEditing(null)} onSaved={refresh}/>}
    {deleting&&<Modal title="Delete meeting room?" busy={busy} onClose={()=>setDeleting(null)}><p>Delete {deleting.name}? Rooms with booking history must be deactivated instead.</p><ErrorNotice error={error}/><div className="form-actions"><Button variant="secondary" disabled={busy} onClick={()=>setDeleting(null)}>Keep room</Button><Button variant="danger" disabled={busy} onClick={remove}>{busy?'Deleting…':'Delete room'}</Button></div></Modal>}
  </>;
}
