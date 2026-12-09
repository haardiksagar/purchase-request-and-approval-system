import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import type { UserRole } from '../types';

interface NavItem {
  to: string;
  label: string;
  roles: UserRole[];
}

const NAV_ITEMS: NavItem[] = [
  { to: '/requests',     label: 'My Requests',   roles: ['EMPLOYEE', 'MANAGER'] },
  { to: '/requests/new', label: 'New Request',   roles: ['EMPLOYEE', 'MANAGER'] },
  { to: '/approvals',    label: 'Approvals',     roles: ['MANAGER', 'PROCUREMENT'] },
  { to: '/requests',     label: 'All Requests',  roles: ['PROCUREMENT'] },
  { to: '/export',       label: 'Tally Export',  roles: ['PROCUREMENT'] },
  { to: '/products',     label: 'Catalogue',     roles: ['EMPLOYEE', 'MANAGER', 'PROCUREMENT'] },
];

export function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  if (!user) return null;

  const links = NAV_ITEMS.filter((item) => item.roles.includes(user.role));

  async function handleLogout() {
    await logout();
    navigate('/login');
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b bg-white">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3">
          <div className="flex items-center gap-6">
            <span className="text-lg font-bold text-emerald-700">StrainX PR</span>
            <nav className="flex gap-1">
              {links.map((link) => (
                <NavLink
                  key={link.to + link.label}
                  to={link.to}
                  end
                  className={({ isActive }) =>
                    `rounded-md px-3 py-1.5 text-sm font-medium ${
                      isActive ? 'bg-emerald-50 text-emerald-700' : 'text-slate-600 hover:bg-slate-100'
                    }`
                  }
                >
                  {link.label}
                </NavLink>
              ))}
            </nav>
          </div>

          <div className="flex items-center gap-3 text-sm">
            <span className="font-medium">{user.fullName}</span>
            <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
              {user.role}
            </span>
            <button
              onClick={handleLogout}
              className="rounded-md border px-3 py-1 text-slate-600 hover:bg-slate-100"
            >
              Logout
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-4 py-6">
        <Outlet />
      </main>
    </div>
  );
}
