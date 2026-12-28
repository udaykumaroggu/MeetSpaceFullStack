import { useState } from 'react';
import { useAuth } from './auth.jsx';
import { useQuery } from './hooks.js';
import { queryString } from './api.js';
import { Link, navigate } from './router.jsx';
import { PageHeader, Pager, Loading, ErrorNotice, Empty, BookingTable, Modal, Button } from './components.jsx';

export default function Bookings({ created }) {
  const { api, user } = useAuth();
  const admin = user.role === 'ADMIN';
  const [status,setStatus] = useState('');
  const [sort,setSort] = useState('startsAt:asc');
  const [period,setPeriod] = useState('');
  const [page,setPage] = useState(0);
  const [cancel,setCancel] = useState(null);
  const [busy,setBusy] = useState(false);
  const [error,setError] = useState(null);
  const [message,setMessage] = useState(created ? 'Reservation successfully created.' : '');
  const [field,direction] = sort.split(':');
  const data = useQuery(signal => {
    const now = new Date().toISOString();
    return api('/bookings' + queryString({ status,page,size:10,sort:field,direction,
      startsFrom:period==='upcoming'?now:'', startsBefore:period==='past'?now:'' }), {signal});
  }, [api,status,sort,period,page]);
  async function confirm() {
    if (busy) return;
    setBusy(true); setError(null);
    try { await api('/bookings/'+cancel.id+'/status',{method:'PATCH',body:{status:'CANCELLED'}}); setCancel(null); setMessage('Reservation cancelled.'); data.reload(); }
    catch(err) { setError(err); } finally { setBusy(false); }
  }
  return <>
    <PageHeader title={admin?'Reservations':'My reservations'} subtitle={admin?'Review and manage workspace bookings.':'View, filter and manage your meeting reservations.'} action={<Link className="btn btn-primary" to="/book">+ New reservation</Link>}/>
    {message && <div className="notice success" role="status">{message}<button className="text-btn" onClick={()=>{setMessage(''); if(created) navigate('/bookings',true);}}>Dismiss</button></div>}
    <div className="filters"><select aria-label="Booking status" value={status} onChange={e=>{setStatus(e.target.value);setPage(0);}}><option value="">All statuses</option><option value="CONFIRMED">Confirmed</option><option value="CANCELLED">Cancelled</option></select>
      <select aria-label="Booking period" value={period} onChange={e=>{setPeriod(e.target.value);setPage(0);}}><option value="">All dates</option><option value="upcoming">Upcoming</option><option value="past">Past</option></select>
      <select aria-label="Sort reservations" value={sort} onChange={e=>{setSort(e.target.value);setPage(0);}}><option value="startsAt:asc">Start: earliest first</option><option value="startsAt:desc">Start: latest first</option><option value="createdAt:desc">Recently created</option></select></div>
    {data.loading ? <Loading/> : data.error ? <ErrorNotice error={data.error} retry={data.reload}/> : <section className="panel">
      {data.data.content.length ? <BookingTable bookings={data.data.content} admin={admin} onCancel={b=>{setError(null);setCancel(b);}} busy={busy ? cancel?.id : null}/> : <Empty title="No reservations found" description="Change your filters or make a new reservation." action={<Link to="/book" className="btn btn-secondary">Reserve a room</Link>}/>}
      <Pager data={data.data} setPage={setPage}/>
    </section>}
    {cancel && <Modal title="Cancel reservation?" busy={busy} onClose={()=>setCancel(null)}><p>Cancel “{cancel.purpose}” in {cancel.roomName}? The room will become available for other bookings.</p><ErrorNotice error={error}/><div className="form-actions"><Button variant="secondary" disabled={busy} onClick={()=>setCancel(null)}>Keep reservation</Button><Button variant="danger" disabled={busy} onClick={confirm}>{busy?'Cancelling…':'Cancel reservation'}</Button></div></Modal>}
  </>;
}
