import { useAuth } from './auth.jsx';
import { useQuery } from './hooks.js';
import { queryString } from './api.js';
import { Link } from './router.jsx';
import { PageHeader, ErrorNotice, Loading, Empty, BookingTable, RoomCard } from './components.jsx';

export default function Dashboard() {
  const { user, api } = useAuth();
  const isAdmin = user.role === 'ADMIN';
  const result = useQuery(async signal => {
    const now = new Date().toISOString();
    const [rooms, recent, total, cancelled] = await Promise.all([
      api('/rooms?active=true&size=3', { signal }),
      api('/bookings' + queryString({ status:'CONFIRMED', startsFrom:now, size:5 }), { signal }),
      api('/bookings?size=1', { signal }),
      api('/bookings?status=CANCELLED&size=1', { signal })
    ]);
    return { rooms, recent, total, cancelled };
  }, [api, user.id]);
  const date = new Intl.DateTimeFormat(undefined, { weekday:'long', month:'long', day:'numeric' }).format(new Date());
  return <>
    <PageHeader title={'Hello, ' + user.displayName.split(' ')[0]} subtitle={date} action={<Link className="btn btn-primary" to="/book">+ New reservation</Link>}/>
    <div className="welcome-banner"><div><h2>Make room for your next meeting.</h2><p>Explore meeting spaces, find a suitable time, and reserve in minutes.</p><Link className="btn btn-light" to="/rooms">Explore rooms <span>↗</span></Link></div><div className="banner-art" aria-hidden="true"><div/><div/><div/><span/><b/></div></div>
    {result.loading ? <Loading/> : result.error ? <ErrorNotice error={result.error} retry={result.reload}/> : <>
      <div className="metric-grid">
        {[['Active rooms',result.data.rooms.totalElements,'Available to reserve'],['Upcoming meetings', result.data.recent.totalElements, isAdmin ? 'All upcoming reservations' : 'Your upcoming reservations'],[isAdmin?'All reservations':'My reservations',result.data.total.totalElements,'Total reservations'],['Cancelled', result.data.cancelled.totalElements,'Cancellation history']].map(([label,value,sub]) => <article className="metric" key={label}><p>{label}</p><strong>{value}</strong><span>{sub}</span></article>)}
      </div>
      <section className="panel"><div className="section-head"><div><h2>Upcoming reservations</h2><p>{isAdmin ? 'Upcoming reservations across the workspace' : 'Your next scheduled meetings'}</p></div><Link to="/bookings" className="text-link">View all →</Link></div>
        {result.data.recent.content.length ? <BookingTable bookings={result.data.recent.content} admin={isAdmin}/> : <Empty title="No upcoming reservations" description="Choose a room and schedule your next meeting." action={<Link className="btn btn-secondary" to="/book">Make a reservation</Link>}/>}
      </section>
      <section><div className="section-head"><div><h2>Explore meeting rooms</h2><p>Choose a room that fits your team.</p></div><Link to="/rooms" className="text-link">View all →</Link></div>
        {result.data.rooms.content.length ? <div className="room-grid">{result.data.rooms.content.map(room => <RoomCard key={room.id} room={room}/>)}</div> : <Empty title="No active rooms" description="Ask an administrator to activate a room."/>}
      </section>
    </>}
  </>;
}
