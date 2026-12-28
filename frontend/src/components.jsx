import { useEffect, useRef } from 'react';
import { Link } from './router.jsx';
import { formatDate, formatTime } from './validation.js';

export function Brand() {
  return <div className="brand"><span className="brand-mark" aria-hidden="true"><i/><i/><i/><i/></span><span>meetspace<span className="brand-dot">.</span></span></div>;
}
export function Button({ children, variant = 'primary', className = '', ...props }) {
  return <button className={'btn btn-' + variant + ' ' + className} {...props}>{children}</button>;
}
export function Field({ label, id, error, children, hint }) {
  return <div className="field">
    <label htmlFor={id}>{label}</label>{children}
    {hint && !error && <span className="hint">{hint}</span>}
    {error && <span className="field-error" role="alert">{error}</span>}
  </div>;
}
export function ErrorNotice({ error, retry }) {
  if (!error) return null;
  const message = typeof error === 'string' ? error : error.message;
  return <div className="notice error" role="alert"><span>{message}</span>{retry && <Button variant="secondary" onClick={retry}>Retry</Button>}</div>;
}
export function Loading({ text = 'Loading…' }) {
  return <div className="state-panel" role="status"><span className="spinner"/>{text}</div>;
}
export function Empty({ title, description, action }) {
  return <div className="state-panel empty"><div className="empty-symbol" aria-hidden="true">+</div><h3>{title}</h3><p>{description}</p>{action}</div>;
}
export function Status({ status }) {
  const good = status === 'CONFIRMED' || status === 'ACTIVE';
  return <span className={'status ' + (good ? 'good' : 'muted')}><span className="status-dot"/>{({ CONFIRMED:'Confirmed', CANCELLED:'Cancelled', ACTIVE:'Active', INACTIVE:'Inactive' })[status] || status}</span>;
}
export function PageHeader({ title, subtitle, action }) {
  return <div className="page-heading"><div><h1>{title}</h1><p>{subtitle}</p></div>{action}</div>;
}
export function Pager({ data, setPage }) {
  if (!data) return null;
  const first = data.totalElements ? data.page * data.size + 1 : 0;
  const last = Math.min(data.totalElements, (data.page + 1) * data.size);
  return <div className="pager"><span>{first}–{last} of {data.totalElements} results</span><div>
    <Button variant="secondary" disabled={data.page === 0} onClick={() => setPage(data.page - 1)}>Previous</Button>
    <Button variant="secondary" disabled={data.last} onClick={() => setPage(data.page + 1)}>Next</Button>
  </div></div>;
}
export function BookingTable({ bookings, admin, onCancel, busy }) {
  return <div className="table-scroll"><table><thead><tr><th>Reservation</th><th>Schedule</th>{admin && <th>Booked by</th>}<th>Attendees</th><th>Status</th><th><span className="sr-only">Actions</span></th></tr></thead>
    <tbody>{bookings.map(b => <tr key={b.id}>
      <td><strong>{b.purpose}</strong><span className="table-sub">{b.roomName}</span></td>
      <td>{formatDate(b.startsAt)}<span className="table-sub">{formatTime(b.startsAt)} – {formatTime(b.endsAt)}</span></td>
      {admin && <td>{b.bookerName}<span className="table-sub">{b.bookerEmail}</span></td>}
      <td>{b.attendees}</td><td><Status status={b.status}/></td>
      <td>{b.status === 'CONFIRMED' && new Date(b.startsAt) > new Date() && onCancel && <button className="text-btn danger-text" disabled={busy === b.id} onClick={() => onCancel(b)}>Cancel</button>}</td>
    </tr>)}</tbody></table></div>;
}
export function RoomCard({ room }) {
  return <article className="room-card">
    <div className="room-card-top"><span className="room-code">{room.code}</span><Status status={room.active ? 'ACTIVE' : 'INACTIVE'}/></div>
    <div className="room-visual"><div className="room-plan" aria-hidden="true"><span/><span/><span/><span/><span/><span/><b/></div><div><strong>{room.capacity}</strong><span>seats</span></div></div>
    <div className="room-card-info"><h3>{room.name}</h3><p>{room.location}</p></div>
    {room.active ? <Link className="btn btn-secondary full" to={'/book?room=' + room.id}>Reserve room <span aria-hidden="true">↗</span></Link> : <button className="btn btn-secondary full" disabled>Room inactive</button>}
  </article>;
}
// Accessible native modal: Escape, focus handling and background blocking are built into dialog.
export function Modal({ title, children, onClose, busy = false }) {
  const ref = useRef(null);
  useEffect(() => { const dialog = ref.current; dialog.showModal(); return () => dialog.close(); }, []);
  return <dialog ref={ref} className="modal" onCancel={e => { e.preventDefault(); if (!busy) onClose(); }}>
    <div className="modal-head"><h2>{title}</h2><button aria-label="Close" className="icon-btn" disabled={busy} onClick={onClose}>×</button></div>{children}
  </dialog>;
}
