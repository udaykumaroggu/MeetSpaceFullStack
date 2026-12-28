import { useEffect, useState } from 'react';

export function useQuery(loader, dependencies) {
  const [revision, setRevision] = useState(0);
  const [state, setState] = useState({ loading: true, data: null, error: null });
  useEffect(() => {
    const controller = new AbortController();
    let current = true;
    setState({ loading: true, data: null, error: null });
    loader(controller.signal).then(data => {
      if (current) setState({ loading: false, data, error: null });
    }).catch(error => {
      if (current && error.name !== 'AbortError') setState({ loading: false, data: null, error });
    });
    return () => { current = false; controller.abort(); };
  }, [...dependencies, revision]);
  return { ...state, reload: () => setRevision(n => n + 1) };
}

export function useDebounced(value, ms = 300) {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), ms);
    return () => clearTimeout(timer);
  }, [value, ms]);
  return debounced;
}
