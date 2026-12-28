import { useSyncExternalStore, useEffect } from 'react';

const subscribe = fn => {
  window.addEventListener('hashchange', fn);
  return () => window.removeEventListener('hashchange', fn);
};
const snapshot = () => window.location.hash.slice(1) || '/';
export function useRoute() {
  const raw = useSyncExternalStore(subscribe, snapshot);
  const [path, search = ''] = raw.split('?');
  return { path: path.startsWith('/') ? path : '/', query: new URLSearchParams(search) };
}
export function navigate(path, replace = false) {
  if (replace) {
    window.history.replaceState(null, '', '#' + path);
    window.dispatchEvent(new HashChangeEvent('hashchange'));
  } else window.location.hash = path;
}
export function Redirect({ to }) {
  useEffect(() => { navigate(to, true); }, [to]);
  return null;
}
export function Link({ to, children, ...props }) {
  return <a href={'#' + to} {...props}>{children}</a>;
}
