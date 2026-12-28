import { useState, useRef } from 'react';
import { useAuth } from './auth.jsx';
import { useQuery } from './hooks.js';
import { queryString } from './api.js';
import { navigate, Link } from './router.jsx';
import { bookingPayload, defaultBooking, validateBooking, formatDate, formatTime } from './validation.js';
import { Button, PageHeader, ErrorNotice, Field, Loading, Empty } from './components.jsx';

const reasons = { ROOM_INACTIVE:'This room is inactive.', CAPACITY_EXCEEDED:'This room cannot seat that many people.', BOOKING_OVERLAP:'The room is already reserved during this time.' };

export default function BookRoom({ selectedRoom }) {
  const { api } = useAuth();
  const [values,setValues] = useState(() => ({ ...defaultBooking(), roomId: selectedRoom || '' }));
  const [errors,setErrors] = useState({});
  const [error,setError] = useState(null);
  const [availability,setAvailability] = useState(null);
  const [busy,setBusy] = useState('');
  const attempt = useRef(null);
  const rooms = useQuery(async signal => {
    const first = await api('/rooms?active=true&size=100', { signal });
    const result = [...first.content];
    for (let page=1;page<first.totalPages;page++) {
      const next = await api('/rooms?active=true&size=100&page='+page,{signal});
      result.push(...next.content);
    }
    return result;
  }, [api]);
  const room = rooms.data?.find(r => String(r.id) === values.roomId);
  function change(key, val) {
    setValues(v => ({...v,[key]:val})); setAvailability(null); setErrors(e=>({...e,[key]:undefined})); setError(null);
  }
  async function submit(e, check = false) {
    e.preventDefault(); if (busy) return;
    const found = validateBooking(values,room);
    // A room selected after a network failure may need a retry of the same idempotent request.
    setErrors(found); setError(null);
    if (Object.keys(found).length) return;
    const body = bookingPayload(values);
    setBusy(check ? 'check' : 'save');
    try {
      if (check) {
        const answer = await api('/rooms/' + body.roomId + '/availability' + queryString({startsAt:body.startsAt,endsAt:body.endsAt,attendees:body.attendees}));
        setAvailability(answer);
      } else {
        const fingerprint = JSON.stringify(body);
        if (attempt.current?.fingerprint !== fingerprint) attempt.current = { fingerprint, key: 'booking-' + crypto.randomUUID() };
        await api('/bookings', { method:'POST', body, headers:{'Idempotency-Key':attempt.current.key} });
        navigate('/bookings?created=1');
      }
    } catch(err) { setError(err); setErrors(err.fields || {}); }
    finally { setBusy(''); }
  }
  return <>
    <PageHeader title="New reservation" subtitle="Choose a meeting room and a time that works for your team." action={<Link to="/rooms" className="btn btn-secondary">Back to rooms</Link>}/>
    {rooms.loading ? <Loading/> : rooms.error ? <ErrorNotice error={rooms.error} retry={rooms.reload}/> : !rooms.data.length ? <Empty title="No active rooms" description="An administrator needs to activate a meeting room."/> : <div className="booking-layout">
      <section className="panel form-panel">
        <h2>Reservation details</h2><ErrorNotice error={error}/>
        <form noValidate onSubmit={submit}>
          <fieldset disabled={!!busy} className="field-group">
            <Field label="Meeting room" id="roomId" error={errors.roomId}><select id="roomId" required value={values.roomId} onChange={e => change('roomId', e.target.value)}><option value="">Select an active room</option>{rooms.data.map(r => <option key={r.id} value={r.id}>{r.name} · {r.capacity} seats</option>)}</select></Field>
            <Field label="Meeting purpose" id="purpose" error={errors.purpose}><input id="purpose" maxLength={200} placeholder="e.g. Sprint planning" value={values.purpose} onChange={e => change('purpose',e.target.value)} required/></Field>
            <Field label="Attendees" id="attendees" error={errors.attendees}><input id="attendees" type="number" min="1" max={room?.capacity || 1000} value={values.attendees} onChange={e => change('attendees',e.target.value)} required/></Field>
            <div className="field-row">
              <Field label="Start time" id="startsAt" error={errors.startsAt}><input id="startsAt" type="datetime-local" required value={values.startsAt} onChange={e=>change('startsAt',e.target.value)}/></Field>
              <Field label="End time" id="endsAt" error={errors.endsAt}><input id="endsAt" type="datetime-local" required value={values.endsAt} onChange={e=>change('endsAt',e.target.value)}/></Field>
            </div>
            <p className="hint">Times use your device’s local timezone. Reservations can last 15 minutes to 8 hours.</p>
            {availability && <div className={'notice ' + (availability.available ? 'success' : 'error')} role="status">{availability.available ? 'The room is available for this time. Confirm to reserve it.' : (reasons[availability.reason] || 'The room is unavailable.')}</div>}
            <div className="form-actions">
              <Button variant="secondary" type="button" disabled={!!busy} onClick={e=>submit(e,true)}>{busy==='check'?'Checking…':'Check availability'}</Button>
              <Button type="submit" disabled={!!busy || availability?.available === false}>{busy==='save'?'Reserving…':'Confirm reservation'}</Button>
            </div>
          </fieldset>
        </form>
      </section>
      <aside className="panel reservation-summary"><h2>Reservation summary</h2><dl>
        <dt>Room</dt><dd>{room?.name || 'Not selected'}</dd>
        <dt>Location</dt><dd>{room?.location || '—'}</dd>
        <dt>Capacity</dt><dd>{room ? room.capacity+' seats' : '—'}</dd>
        <dt>Attendees</dt><dd>{values.attendees || '—'}</dd>
        <dt>Date and time</dt><dd>{Number.isFinite(new Date(values.startsAt).getTime()) ? formatDate(values.startsAt)+' · '+formatTime(values.startsAt) : '—'}<br/>{Number.isFinite(new Date(values.endsAt).getTime()) ? 'Until '+formatDate(values.endsAt)+' · '+formatTime(values.endsAt) : ''}</dd>
      </dl><p className="hint">Availability is verified again by the server when you confirm.</p></aside>
    </div>}
  </>;
}
