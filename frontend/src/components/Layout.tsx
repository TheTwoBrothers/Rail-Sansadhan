import { useEffect } from "react";
import { NavLink, Outlet } from "react-router-dom";
import { listenForeground } from "../lib/push";
import { useToast } from "../hooks/useToast";

export default function Layout() {
  const toast = useToast();

  useEffect(() => {
    let off = () => {};
    let generation = 0;
    const refresh = () => {
      const current = ++generation;
      off();
      listenForeground((t, b) => toast(t, b)).then((u) => {
        if (current === generation) off = u;
        else u();
      }).catch(() => {});
    };
    refresh();
    window.addEventListener("rs:push-enabled", refresh);
    return () => { generation++; off(); window.removeEventListener("rs:push-enabled", refresh); };
  }, [toast]);

  return (
    <>
      <header className="masthead">
        <div className="wrap masthead-in">
          <NavLink to="/" className="brand" aria-label="Rail-Sansadhan home">
            <svg viewBox="0 0 64 64" width="30" height="30" aria-hidden><rect width="64" height="64" rx="10" fill="#FFC72C" /><path d="M14 44h36M14 34h36" stroke="#0A2E5C" strokeWidth="5" strokeLinecap="round" /><path d="M22 22l-6 28M42 22l6 28" stroke="#0A2E5C" strokeWidth="4" strokeLinecap="round" /></svg>
            <span>Rail-Sansadhan</span>
          </NavLink>
          <nav aria-label="Main">
            <NavLink to="/" end>Plan a journey</NavLink>
            <NavLink to="/journeys">My journeys</NavLink>
            <NavLink to="/trains">Train status</NavLink>
          </nav>
        </div>
      </header>
      <main className="wrap"><Outlet /></main>
      <footer className="wrap foot">
        Times are shown in IST. Live data comes from railway reports and can lag behind the train.
      </footer>
    </>
  );
}
