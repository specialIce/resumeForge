import { useEffect, useRef, useState } from 'react';
import { BriefcaseBusiness, FilePlus2, FileText, LogIn, LogOut, Menu, MessagesSquare, Share2, UserRound, X } from 'lucide-react';
import { Link, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { liveApi, sampleApi, sessionApi } from './lib/api.js';
import { Button, Status, useTask } from './components/ui.jsx';
import { Resumes, ShareCatalog } from './pages/Workspace.jsx';
import { Editor, Profile } from './pages/Editor.jsx';
import { Generate } from './pages/Generate.jsx';
import { Interview, InterviewHome } from './pages/Interview.jsx';
import { Project, Projects } from './pages/Projects.jsx';

const navigation = [
  { name: '简历', items: [
    ['/resumes', '我的简历', FileText],
    ['/share', '分享与导出', Share2],
  ] },
  { name: '内容', items: [
    ['/generate', '内容生成', FilePlus2],
    ['/profile', '职业档案', UserRound],
    ['/interviews', '问答采集', MessagesSquare],
    ['/projects', '项目解析', BriefcaseBusiness],
  ] },
];

function activePage(pathname) {
  const [, domain, , view] = pathname.split('/');
  if (domain === 'resumes') return { share: '/share', generate: '/generate' }[view] || '/resumes';
  if (domain === 'projects' && view === 'script') return '/generate';
  return '/' + (domain || '');
}

export function Brand() {
  return <Link className="brand" to="/resumes" aria-label="ResumeForge · 我的简历">
    <span className="brand-mark" aria-hidden="true">Rf.</span>
    <span>ResumeForge</span>
  </Link>;
}

function AuthPage({ onLogin, register = false }) {
  const task = useTask();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  function submit(event) {
    event.preventDefault();
    task.run(async () => {
      const credentials = { email: email.trim(), password };
      if (register) await sessionApi.register(credentials);
      const user = await sessionApi.login(credentials);
      onLogin(user);
      navigate('/resumes', { replace: true });
    });
  }

  return <div className="auth-layout">
    <div className="auth-frame">
      <div className="auth-form">
        <div className="auth-header"><Brand /><Link to="/resumes" className="text-link">返回简历列表</Link></div>
        <h1>{register ? '创建账号' : '登录 ResumeForge'}</h1>
        <form onSubmit={submit}>
          <label>邮箱<input required type="email" autoComplete="email" value={email} onChange={e => setEmail(e.target.value)} maxLength={254} /></label>
          <label>密码<input required type="password" autoComplete={register ? 'new-password' : 'current-password'} minLength={register ? 15 : undefined} maxLength={128} value={password} onChange={e => setPassword(e.target.value)} /></label>
          {register && <small>密码至少 15 个字符。</small>}
          <Status error={task.error} />
          <Button type="submit" disabled={task.busy}>{task.busy ? '正在提交…' : register ? '注册并登录' : '登录'}</Button>
        </form>
        <p>{register ? '已有账号？' : '还没有账号？'} <Link className="text-link" to={register ? '/login' : '/register'}>{register ? '返回登录' : '创建账号'}</Link></p>
      </div>
    </div>
  </div>;
}

export default function App() {
  const [account, setAccount] = useState(null);
  const [navOpen, setNavOpen] = useState(false);
  const menuTrigger = useRef(null);
  const menuClose = useRef(null);
  const task = useTask();
  const location = useLocation();
  const navigate = useNavigate();

  useEffect(() => {
    const controller = new AbortController();
    sessionApi.me(controller.signal).then(setAccount).catch(() => {});
    return () => controller.abort();
  }, []);
  useEffect(() => { setNavOpen(false); }, [location.key]);
  useEffect(() => { window.scrollTo(0, 0); }, [location.pathname]);
  useEffect(() => { if (navOpen) menuClose.current?.focus(); }, [navOpen]);
  useEffect(() => {
    const desktop = window.matchMedia('(width > 720px)');
    const resize = event => { if (event.matches) setNavOpen(false); };
    desktop.addEventListener('change', resize);
    return () => desktop.removeEventListener('change', resize);
  }, []);

  const demo = account == null;
  const api = demo ? sampleApi : liveApi;
  const active = activePage(location.pathname);
  const authPage = ['/login', '/register'].includes(location.pathname);

  if (authPage) {
    return <AuthPage key={location.pathname} register={location.pathname === '/register'} onLogin={setAccount} />;
  }

  function logout() {
    task.run(async () => {
      await sessionApi.logout();
      setAccount(null);
      navigate('/resumes');
    });
  }

  function closeNav() {
    setNavOpen(false);
    requestAnimationFrame(() => menuTrigger.current?.focus());
  }

  return <div className="app-shell">
    {navOpen && <div className="nav-backdrop" aria-hidden="true" onClick={closeNav} />}
    <aside id="workspace-sidebar" className={navOpen ? 'sidebar open' : 'sidebar'}
      onKeyDown={event => { if (event.key === 'Escape' && navOpen) closeNav(); }}>
      <div className="sidebar-head">
        <Brand />
        <button ref={menuClose} className="button icon-button menu-toggle" type="button" aria-label="关闭导航" onClick={closeNav}><X size={19} /></button>
      </div>
      <nav aria-label="主导航">{navigation.map(group => <div className="nav-group" key={group.name}>
        <span className="nav-label">{group.name}</span>
        {group.items.map(([path, label, Icon]) => <Link to={path} key={path} onClick={navOpen ? closeNav : undefined}
          aria-current={path === active ? (location.pathname === path ? 'page' : 'location') : undefined}>
          <Icon size={17} aria-hidden="true" /><span>{label}</span>
        </Link>)}
      </div>)}</nav>
      <div className="workspace-account">
        {demo ? <span className="workspace-mode">示例工作区</span> : <>
          <span className="avatar" aria-hidden="true">{account.email.slice(0, 1).toUpperCase()}</span>
          <strong className="workspace-email" title={account.email}>{account.email}</strong>
        </>}
        {!demo && <Button icon={LogOut} variant="icon-button" aria-label="退出登录" disabled={task.busy} onClick={logout} />}
      </div>
    </aside>
    <div className="app-body" inert={navOpen}>
      <header className="topbar">
        <div className="top-location">
          <button ref={menuTrigger} className="button icon-button menu-toggle" type="button" aria-label="打开导航"
            aria-controls="workspace-sidebar" aria-expanded={navOpen} onClick={() => setNavOpen(true)}><Menu size={20} /></button>
          <span>ResumeForge</span>
        </div>
        <div className="top-actions">
          {demo && <><span className="sample-label">示例预览</span><Link className="button secondary" to="/login"><LogIn size={15} />登录</Link></>}
        </div>
      </header>
      <main className="main-content" key={demo ? 'sample' : account.id}>
        <Status error={task.error} />
        <Routes>
          <Route path="/resumes" element={<Resumes api={api} />} />
          <Route path="/resumes/:id/:view?" element={<Editor api={api} demo={demo} />} />
          <Route path="/share" element={<ShareCatalog api={api} />} />
          <Route path="/generate" element={<Generate api={api} demo={demo} account={account} />} />
          <Route path="/interviews" element={<InterviewHome api={api} />} />
          <Route path="/interviews/:id" element={<Interview api={api} />} />
          <Route path="/profile" element={<Profile api={api} />} />
          <Route path="/projects" element={<Projects api={api} demo={demo} account={account} />} />
          <Route path="/projects/:id/:view?" element={<Project api={api} demo={demo} account={account} />} />
          <Route path="*" element={<Navigate to="/resumes" replace />} />
        </Routes>
      </main>
    </div>
  </div>;
}
