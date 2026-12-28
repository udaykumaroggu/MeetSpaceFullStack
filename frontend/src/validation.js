export function validateRegistration({ displayName, email, password, confirm }) {
  const errors = {};
  if (displayName.trim().length < 2 || displayName.trim().length > 100) errors.displayName = 'Enter a name with 2–100 characters.';
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim()) || email.trim().length > 180) errors.email = 'Enter a valid email address.';
  if ([...password].length < 12 || new TextEncoder().encode(password).length > 72 || !password.trim()) errors.password = 'Use 12 or more characters, up to 72 UTF-8 bytes.';
  if (password !== confirm) errors.confirm = 'Passwords do not match.';
  return errors;
}
export function toLocalInput(date) {
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 16);
}
export function defaultBooking() {
  const start = new Date(Date.now() + 3600000);
  start.setMinutes(Math.ceil(start.getMinutes() / 15) * 15, 0, 0);
  return { roomId: '', purpose: '', attendees: '1', startsAt: toLocalInput(start), endsAt: toLocalInput(new Date(start.getTime() + 3600000)) };
}
export function validateBooking(values, room, now = Date.now()) {
  const errors = {};
  if (!room || !room.active) errors.roomId = 'Choose an active meeting room.';
  if (values.purpose.trim().length < 3 || values.purpose.trim().length > 200) errors.purpose = 'Enter a purpose with 3–200 characters.';
  const attendees = Number(values.attendees);
  if (!Number.isInteger(attendees) || attendees < 1 || attendees > (room?.capacity || 1000)) errors.attendees = 'Enter a whole number within the room capacity.';
  const start = new Date(values.startsAt).getTime(), end = new Date(values.endsAt).getTime();
  if (!Number.isFinite(start) || start <= now || start > now + 365 * 86400000) errors.startsAt = 'Choose a future time within the next year.';
  if (!Number.isFinite(end) || !Number.isFinite(start) || end - start < 15 * 60000 || end - start > 8 * 3600000) errors.endsAt = 'Choose a duration of 15 minutes to 8 hours.';
  return errors;
}
export function bookingPayload(values) {
  return { roomId: Number(values.roomId), purpose: values.purpose.trim(), attendees: Number(values.attendees),
    startsAt: new Date(values.startsAt).toISOString(), endsAt: new Date(values.endsAt).toISOString() };
}
export function validateRoom(values) {
  const errors = {};
  if (!/^[a-z0-9-]{3,20}$/i.test(values.code.trim())) errors.code = 'Use 3–20 letters, numbers or hyphens.';
  if (values.name.trim().length < 2 || values.name.trim().length > 100) errors.name = 'Enter a room name of 2–100 characters.';
  if (!values.location.trim() || values.location.trim().length > 120) errors.location = 'Enter a location of up to 120 characters.';
  if (!Number.isInteger(Number(values.capacity)) || Number(values.capacity) < 1 || Number(values.capacity) > 1000) errors.capacity = 'Enter a capacity from 1 to 1000.';
  return errors;
}
export function formatDate(value) {
  return new Intl.DateTimeFormat(undefined,{ day:'numeric', month:'short', year:'numeric' }).format(new Date(value));
}
export function formatTime(value) {
  return new Intl.DateTimeFormat(undefined,{hour:'numeric',minute:'2-digit'}).format(new Date(value));
}
