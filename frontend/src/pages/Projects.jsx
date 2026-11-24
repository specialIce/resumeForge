import { useEffect, useState } from 'react';
import { ArrowLeft, ArrowRight, BriefcaseBusiness, Check, Clipboard, FileSearch, History } from 'lucide-react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, dateLabel, Empty, Loading, Modal, PageHeading, Pager, Status, useLoad, useTask } from '../components/ui.jsx';
import { sampleProjectId, sampleSource } from '../lib/demo.js';

const fieldNames = { BACKGROUND: '项目背景', RESPONSIBILITY: '职责', TECH_STACK: '技术栈', CHALLENGE: '难点', RESULT: '成果' };
const modeNames = { AI: '模型生成', TEMPLATE: '模板生成', TEMPLATE_FALLBACK: '模板回退' };
const recentKey = account => 'resumeforge:projects:' + (account?.id ?? 'sample');
function recentIds(account) {
  try {
    const rows = JSON.parse(localStorage.getItem(recentKey(account)) || '[]');
    return Array.isArray(rows) ? rows.filter(id => typeof id === 'string').slice(0, 12) : [];
  } catch {
    return [];
  }
}
function rememberProject(id, account) {
  try { localStorage.setItem(recentKey(account), JSON.stringify([id, ...recentIds(account).filter(row => row !== id)].slice(0, 12))); } catch { /* Recent shortcuts are optional. */ }
}

export async function loadRecentProjects(api, demo, account) {
  const ids = [...new Set([...recentIds(account), ...(demo ? [sampleProjectId] : [])])];
  return (await Promise.allSettled(ids.map(id => api.project(id))))
    .flatMap(item => item.status === 'fulfilled' ? [item.value] : []);
}

export function Projects({ api, demo, account }) {
  const [title, setTitle] = useState('');
  const [sourceText, setSource] = useState('');
  const task = useTask();
  const navigate = useNavigate();
  const recents = useLoad(() => loadRecentProjects(api, demo, account), [api, account, demo]);

  return <>
    <PageHeading title="项目解析" subtitle="从项目材料中提取并核对事实。" />
    <div className="dashboard-grid project-create-grid">
      <section className="panel editor-panel">
        <div className="panel-head"><h2>解析项目材料</h2>{demo && <Button variant="quiet" onClick={() => {
          setTitle('ResumeForge 简历平台'); setSource(sampleSource);
        }}>填入示例</Button>}</div>
        <form className="stack" onSubmit={event => {
          event.preventDefault();
          task.run(async () => {
            const result = await api.createProject(title.trim(), sourceText.trim());
            rememberProject(result.id, account);
            navigate('/projects/' + result.id);
          });
        }}>
          <label>项目名称<input required value={title} onChange={e => setTitle(e.target.value)} maxLength={120} placeholder="例如 ResumeForge 简历平台" /></label>
          <label>项目材料<textarea required rows={11} value={sourceText} onChange={e => setSource(e.target.value)}
            maxLength={15000} placeholder={'粘贴 README 或项目说明。\n也可以按「背景：」「职责：」「技术栈：」「难点：」「成果：」填写。'} /></label>
          <div className="form-actions split"><small className="muted">{sourceText.length} / 15,000</small>
            <Button icon={FileSearch} type="submit" disabled={task.busy || !title.trim() || !sourceText.trim()}>{task.busy ? '正在解析…' : '开始解析'}</Button></div>
          <Status error={task.error} />
        </form>
      </section>
      <section className="panel dashboard-panel">
        <div className="panel-head"><h2>最近访问</h2></div>
        {recents.loading ? <Loading /> : recents.data?.length ? recents.data.map(item => <Link key={item.id} className="resume-row" to={'/projects/' + item.id}>
          <span className="row-icon"><BriefcaseBusiness size={19} /></span>
          <span className="row-text"><strong>{item.title}</strong><small>{item.confirmedLines.length} 条已确认事实</small></span>
          <ArrowRight className="row-arrow" size={16} />
        </Link>) : <Empty icon={BriefcaseBusiness} title="还没有访问过项目" description="解析一个项目后，就能从这里打开它。" />}
      </section>
    </div>
  </>;
}

export function Project({ api, demo, account }) {
  const { id, view } = useParams();
  const result = useLoad(() => api.project(id), [api, id]);
  useEffect(() => { if (result.data?.id === id) rememberProject(id, account); }, [id, account, result.data]);
  if (result.error) return <><Status error={result.error} /><Link className="text-link" to="/projects">返回项目解析</Link></>;
  if (result.loading || result.data?.id !== id) return <Loading />;
  return <ProjectScreens key={id} initial={result.data} api={api} demo={demo} view={view} />;
}

function ProjectScreens({ initial, api, demo, view }) {
  const [project, setProject] = useState(initial);
  return view === 'script'
    ? <ProjectScripts project={project} api={api} demo={demo} />
    : <ProjectDetails project={project} setProject={setProject} api={api} />;
}

function ProjectDetails({ api, project, setProject }) {
  const [selection, setSelection] = useState(project.confirmedLines);
  const [showSource, setShowSource] = useState(false);
  const task = useTask();
  const hasChanges = selection.length !== project.confirmedLines.length || selection.some(line => !project.confirmedLines.includes(line));

  return <>
    <Link className="back-link" to="/projects"><ArrowLeft size={16} /> 项目解析</Link>
    <PageHeading title={project.title}>
      <Button variant="secondary" icon={FileSearch} onClick={() => setShowSource(true)}>查看原材料</Button>
      <Button icon={Check} disabled={task.busy || !selection.length || !hasChanges} onClick={() => task.run(async () => {
        const updated = await api.confirmProject(project.id, project.version, selection);
        setProject(updated); setSelection(updated.confirmedLines);
      }, '已保存事实确认。')}>确认选中事实</Button>
    </PageHeading>
    <Status error={task.error} success={task.success} />
    {task.status === 409 && <Button variant="secondary" onClick={() => task.run(async () => {
      const updated = await api.project(project.id);
      setProject(updated); setSelection(updated.confirmedLines);
    })}>读取最新事实</Button>}
    <section className="panel editor-panel">
        <div className="panel-head"><h2>候选事实</h2><small>已确认 {project.confirmedLines.length} 条</small></div>
        {!project.candidates.length && <Empty icon={FileSearch} title="未提取到事实" description="可以按职责、技术栈、难点和成果重新整理材料。">
          <Link className="button secondary" to="/projects">重新提交材料</Link>
        </Empty>}
        {project.candidates.map((fact, index) => <label className="fact-option" key={index}>
          <input type="checkbox" checked={selection.includes(fact.lineNumber)} disabled={task.busy} onChange={event => {
            setSelection(event.target.checked ? [...selection, fact.lineNumber] : selection.filter(line => line !== fact.lineNumber));
          }} />
          <span><small>{fieldNames[fact.field] || fact.field} · 原文第 {fact.lineNumber} 行</small>
            <strong>{fact.text}</strong><span className="quote">{fact.quote}</span></span>
        </label>)}
        {!!project.missingQuestions.length && <div className="review-list">
          <h3>可继续补充</h3><ul>{project.missingQuestions.map((question, i) => <li key={i}>{question}</li>)}</ul>
        </div>}
        {project.confirmedLines.length > 0 && !hasChanges && <div className="form-actions">
          <Link className="text-link" to={'/projects/' + project.id + '/script'}>用已确认事实生成讲稿<ArrowRight size={15} /></Link>
        </div>}
    </section>
    {showSource && <Modal wide title="项目原材料" onClose={() => setShowSource(false)}><p className="reading-text">{project.sourceText}</p></Modal>}
  </>;
}

function ProjectScripts({ api, demo, project }) {
  const [targetRole, setRole] = useState(demo ? 'Java 后端开发' : '');
  const [activeScript, setScript] = useState(null);
  const [intro, setIntro] = useState('');
  const [page, setPage] = useState(0);
  const task = useTask();
  const history = useLoad(() => api.scripts(project.id, page), [api, project.id, page]);
  const ready = project.confirmedLines.length > 0;

  return <>
    <Link className="back-link" to="/generate?tool=script"><ArrowLeft size={15} /> 内容生成</Link>
    <PageHeading title="生成面试讲稿" subtitle={project.title}>
      <Link className="button secondary" to={'/projects/' + project.id}>查看项目事实</Link>
    </PageHeading>
    <Status error={task.error} success={task.success} />
    <div className="dashboard-grid">
        <section className="panel dashboard-panel">
          <div className="panel-head"><h2>生成设置</h2></div>
          <form className="stack" onSubmit={event => {
            event.preventDefault();
            task.run(async () => {
              const script = await api.generateScript(project.id, targetRole.trim());
              setScript(script); setPage(0); history.refresh();
            }, '讲稿已生成并保存。');
          }}>
            <label>目标岗位<input required maxLength={80} value={targetRole} onChange={e => setRole(e.target.value)} placeholder="例如 Java 后端开发" /></label>
            {!ready && <p className="muted">请先在项目解析中确认事实。</p>}
            <div className="form-actions">
              <Button variant="secondary" disabled={task.busy || !ready}
                onClick={() => task.run(async () => setIntro((await api.introduction(project.id)).text))}>查看项目介绍</Button>
              <Button type="submit" disabled={task.busy || !ready || !targetRole.trim()}>{task.busy ? '正在处理…' : '生成讲稿'}</Button>
            </div>
          </form>
          {intro && <p className="reading-text">{intro}</p>}
        </section>
        <section className="panel dashboard-panel">
          <div className="panel-head"><h2><History size={18} /> 讲稿历史</h2></div>
          <Status error={history.error} />
          {history.loading ? <Loading /> : history.data?.items.length ? history.data.items.map(record => <button key={record.id}
            type="button" className="resume-row full-row" disabled={task.busy}
            onClick={() => task.run(async () => setScript(await api.script(project.id, record.id)))}>
            <span className="row-text"><strong>{record.targetRole}</strong><small>{dateLabel(record.createdAt)} · {modeNames[record.mode] || record.mode}</small></span>
            <ArrowRight className="row-arrow" size={16} />
          </button>) : !history.error && <Empty icon={History} title="还没有讲稿" />}
          <Pager data={history.data} onChange={setPage} />
        </section>
    </div>
    {activeScript && <ScriptDialog record={activeScript} onClose={() => setScript(null)} />}
  </>;
}

function ScriptDialog({ record, onClose }) {
  const task = useTask();
  return <Modal wide title={'面试讲稿 · ' + record.targetRole} onClose={onClose}>
    <p className="muted">{modeNames[record.mode] || record.mode} · {dateLabel(record.createdAt)}</p>
    <p className="reading-text">{record.text}</p>
    {!!record.inputSnapshot?.confirmedFacts?.length && <details className="evidence">
      <summary>查看使用的事实依据</summary>
      <ul>{record.inputSnapshot.confirmedFacts.filter(fact => record.usedLines?.includes(fact.lineNumber))
        .map((fact, i) => <li key={i}>原文第 {fact.lineNumber} 行 · {fact.quote}</li>)}</ul>
    </details>}
    <Status error={task.error} success={task.success} />
    <div className="form-actions"><Button variant="secondary" icon={Clipboard} onClick={() => task.run(
      () => navigator.clipboard.writeText(record.text), '讲稿已复制。'
    )}>复制讲稿</Button></div>
  </Modal>;
}
