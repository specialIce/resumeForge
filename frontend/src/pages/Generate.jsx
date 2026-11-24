import { useState } from 'react';
import { ArrowRight, FilePlus2 } from 'lucide-react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Button, Empty, Loading, PageHeading, Status, useLoad, useTask } from '../components/ui.jsx';
import { loadRecentProjects } from './Projects.jsx';
import { ResumeList } from './Workspace.jsx';

const tools = [
  ['resume', '从档案生成简历'],
  ['highlights', '生成经历亮点'],
  ['script', '生成面试讲稿'],
];

export function Generate({ api, demo, account }) {
  const [params] = useSearchParams();
  const selected = tools.find(([key]) => key === params.get('tool'))?.[0] || 'resume';

  return <>
    <PageHeading title="内容生成" />
    <nav className="tabs tool-tabs" aria-label="选择生成内容">
      {tools.map(([key, label]) => <Link className="button quiet" key={key} to={'/generate?tool=' + key}
        aria-current={selected === key ? 'page' : undefined}>{label}</Link>)}
    </nav>
    {selected === 'resume' && <FromProfile api={api} />}
    {selected === 'highlights' && <ResumeList api={api} title="选择要补充亮点的简历" view="generate"
      emptyAction={<Link className="button secondary" to="/resumes?new=1">新建简历</Link>} />}
    {selected === 'script' && <ScriptProjects api={api} demo={demo} account={account} />}
  </>;
}

function FromProfile({ api }) {
  const result = useLoad(() => api.profile(), [api]);
  const [title, setTitle] = useState('');
  const task = useTask();
  const navigate = useNavigate();
  const profile = result.data;
  return <section className="panel editor-panel narrow-panel">
    <div className="panel-head"><h2>生成第一版简历</h2></div>
    <Status error={result.error || task.error} />
    {result.loading ? <Loading /> : profile && (profile.exists ? <form className="stack" onSubmit={event => {
      event.preventDefault();
      task.run(async () => {
        const created = await api.fromProfile(title.trim(), profile.version);
        navigate('/resumes/' + created.publicId);
      });
    }}>
      <label>简历名称<input value={title} onChange={event => setTitle(event.target.value)} maxLength={120}
        placeholder="例如 Java 后端工程师" disabled={task.busy} /></label>
      <div className="form-actions split">
        <Link className="text-link" to="/profile">查看职业档案<ArrowRight size={14} /></Link>
        <Button type="submit" icon={FilePlus2} disabled={task.busy}>{task.busy ? '正在生成…' : '生成并编辑'}</Button>
      </div>
      {task.status === 409 && <Button variant="secondary" onClick={result.refresh}>重新读取职业档案</Button>}
    </form> : <Empty title="先保存职业档案">
      <Link className="button secondary" to="/profile">填写职业档案</Link>
    </Empty>)}
  </section>;
}

function ScriptProjects({ api, demo, account }) {
  const result = useLoad(() => loadRecentProjects(api, demo, account), [api, demo, account]);
  return <section className="panel list-panel">
    <div className="panel-head"><h2>选择项目</h2><Link className="text-link" to="/projects">解析新项目<ArrowRight size={14} /></Link></div>
    <Status error={result.error} />
    {result.loading ? <Loading /> : result.data?.length ? result.data.map(project => <Link className="resume-row"
      key={project.id} to={'/projects/' + project.id + '/script'}>
      <span className="row-text"><strong>{project.title}</strong>
        <small>{project.confirmedLines.length ? project.confirmedLines.length + ' 条已确认事实' : '待确认事实'}</small></span>
      <ArrowRight size={16} className="row-arrow" />
    </Link>) : !result.error && <Empty title="还没有最近访问的项目" description="在项目解析中打开或创建项目后，就能从这里选择。" />}
  </section>;
}
