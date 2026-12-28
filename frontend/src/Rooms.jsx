import { useState } from 'react';
import { useAuth } from './auth.jsx';
import { useQuery, useDebounced } from './hooks.js';
import { queryString } from './api.js';
import { Link } from './router.jsx';
import { PageHeader, RoomCard, Pager, Loading, ErrorNotice, Empty } from './components.jsx';

export default function Rooms() {
  const { api, user } = useAuth();
  const [search, setSearch] = useState('');
  const [active, setActive] = useState('true');
  const [sort, setSort] = useState('name:asc');
  const [page, setPage] = useState(0);
  const term = useDebounced(search);
  const [field,direction] = sort.split(':');
  const data = useQuery(signal => api('/rooms' + queryString({ search:term, active, page, size:6, sort:field, direction }), { signal }), [api, term, active, page, sort]);
  return <>
    <PageHeader title="Meeting rooms" subtitle="Find the right space for your next meeting." action={user.role === 'ADMIN' && <Link className="btn btn-primary" to="/admin/rooms">Manage rooms</Link>}/>
    <div className="filters">
      <label className="search-field"><span aria-hidden="true">⌕</span><input aria-label="Search room name" placeholder="Search rooms by name…" maxLength={100} value={search} onChange={e => { setSearch(e.target.value); setPage(0); }}/></label>
      <select aria-label="Room status" value={active} onChange={e => { setActive(e.target.value); setPage(0); }}><option value="true">Active rooms</option><option value="">All rooms</option><option value="false">Inactive rooms</option></select>
      <select aria-label="Sort rooms" value={sort} onChange={e => { setSort(e.target.value); setPage(0); }}><option value="name:asc">Name A–Z</option><option value="name:desc">Name Z–A</option><option value="capacity:asc">Capacity: low to high</option><option value="capacity:desc">Capacity: high to low</option></select>
    </div>
    {data.loading ? <Loading/> : data.error ? <ErrorNotice error={data.error} retry={data.reload}/> : <>
      {data.data.content.length ? <div className="room-grid">{data.data.content.map(room => <RoomCard key={room.id} room={room}/>)}</div> : <Empty title="No matching rooms" description="Try a different search or status filter."/>}
      <Pager data={data.data} setPage={setPage}/>
    </>}
  </>;
}
