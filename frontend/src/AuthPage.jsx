import { useState } from 'react';
import { useAuth } from './auth.jsx';
import { navigate, Link } from './router.jsx';
import { Brand, Button, Field, ErrorNotice } from './components.jsx';
import { validateRegistration } from './validation.js';

export default function AuthPage({ registering = false }) {
  const { signIn, register, notice } = useAuth();
  const [values, setValues] = useState({ displayName: '', email: '', password: '', confirm: '' });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [show, setShow] = useState(false);
  const set = name => e => { setValues(v => ({ ...v, [name]: e.target.value })); setErrors(v => ({ ...v, [name]: undefined })); };
  async function submit(e) {
    e.preventDefault();
    if (busy) return;
    const found = registering ? validateRegistration(values) : {
      ...(!values.email.trim() || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(values.email.trim()) ? { email:'Enter a valid email.' } : {}),
      ...(!values.password || new TextEncoder().encode(values.password).length > 72 ? { password:'Enter your password (up to 72 UTF-8 bytes).' } : {})
    };
    setErrors(found); setError(null);
    if (Object.keys(found).length) return;
    setBusy(true);
    try {
      if (registering) {
        await register({ displayName: values.displayName.trim(), email: values.email.trim(), password: values.password });
      }
      await signIn(values.email, values.password);
      navigate('/', true);
    } catch (err) { setError(err); setErrors(err.fields || {}); }
    finally { setBusy(false); }
  }
  return <main className="auth-layout">
    <section className="auth-side">
      <Brand/>
      <div className="auth-copy"><p className="auth-kicker">MEETING ROOM MANAGEMENT</p><h1>Good meetings<br/>start with the<br/>right space.</h1><p>Find a room, reserve your time, and keep every team meeting organized.</p>
        <div className="auth-art" aria-hidden="true"><div className="art-table"><div/><div/><div/><div/></div><div className="art-rail"/><div className="art-block"/><div className="art-dot"/></div>
      </div>
      <p className="auth-foot">MeetSpace · Workspace reservations</p>
    </section>
    <section className="auth-main"><div className="auth-form-wrap">
      <div className="small-brand"><Brand/></div>
      <h2>{registering ? 'Create your account' : 'Welcome back'}</h2>
      <p className="muted-copy">{registering ? 'Join MeetSpace to reserve meeting rooms.' : 'Sign in to manage your meeting spaces.'}</p>
      {!registering && notice && <div className="notice" role="status">{notice}</div>}
      <ErrorNotice error={error}/>
      <form onSubmit={submit} noValidate>
        {registering && <Field label="Full name" id="displayName" error={errors.displayName}><input id="displayName" autoComplete="name" maxLength={100} value={values.displayName} onChange={set('displayName')} placeholder="Your name" required/></Field>}
        <Field label="Email address" id="email" error={errors.email}><input id="email" type="email" autoComplete="email" maxLength={180} value={values.email} onChange={set('email')} placeholder="you@example.com" required/></Field>
        <Field label="Password" id="password" error={errors.password} hint={registering ? 'At least 12 characters, up to 72 UTF-8 bytes.' : null}>
          <div className="password-input"><input id="password" autoComplete={registering ? 'new-password' : 'current-password'} type={show ? 'text' : 'password'} value={values.password} onChange={set('password')} required placeholder="Enter password"/><button className="text-btn" type="button" onClick={() => setShow(v => !v)}>{show ? 'Hide' : 'Show'}</button></div>
        </Field>
        {registering && <Field label="Confirm password" id="confirm" error={errors.confirm}><input id="confirm" type={show ? 'text' : 'password'} autoComplete="new-password" value={values.confirm} onChange={set('confirm')} required placeholder="Re-enter password"/></Field>}
        <Button className="full" type="submit" disabled={busy}>{busy ? 'Please wait…' : registering ? 'Create account' : 'Sign in'} <span aria-hidden="true">→</span></Button>
      </form>
      <p className="auth-switch">{registering ? 'Already have an account?' : 'New to MeetSpace?'} <Link to={registering ? '/login' : '/register'}>{registering ? 'Sign in' : 'Create an account'}</Link></p>
    </div></section>
  </main>;
}
