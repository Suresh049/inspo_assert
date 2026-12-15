/**
 * Resolves the deploy base path (e.g. /ats_web) when the app is not served from domain root.
 */
export function getAppBasePath(): string {
  const pathname = window.location.pathname || '/';
  if (pathname.includes('/ats_web')) {
    return '/ats_web';
  }

  let base = pathname;
  if (base.endsWith('/index.html')) {
    base = base.slice(0, -'/index.html'.length);
  }
  base = base.replace(/\/$/, '');
  return !base || base === '/' ? '' : base;
}

/** Browser href including deploy base and hash route, e.g. /ats_web/#/en/login */
export function appHashHref(route: string): string {
  const normalized = route.replace(/^\//, '');
  const base = getAppBasePath();
  return `${base}/#/${normalized}`;
}
