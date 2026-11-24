import { useEffect, useState } from 'react';
import {
  ArrowLeft, Check, ChevronDown, ClipboardCheck, Copy, FileText, History,
  PencilLine, Plus, Save, Star, Trash2,
} from 'lucide-react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, dateLabel, Empty, Loading, Modal, PageHeading, Pager, Status, useLoad, useTask } from '../components/ui.jsx';
import { emptyContent } from '../lib/demo.js';
import { ResumeHeader, ResumeOutput } from './ResumeOutput.jsx';

const sections = [
  { key: 'basics', name: '基本信息', fields: [['fullName', '姓名'], ['email', '邮箱', 'email'], ['phone', '电话', 'tel'], ['summary', '个人简介', 'textarea']] },
  { key: 'education', name: '教育经历', item: '教育经历', fields: [['school', '学校'], ['major', '专业'], ['degree', '学历'], ['startDate', '开始年月', 'month'], ['endDate', '结束年月', 'month']] },
  { key: 'experiences', name: '工作经历', item: '工作经历', fields: [['company', '公司'], ['role', '职位'], ['startDate', '开始年月', 'month'], ['endDate', '结束年月', 'month'], ['highlights', '工作亮点', 'lines']] },
  { key: 'projects', name: '项目经历', item: '项目', fields: [['name', '项目名称'], ['role', '负责角色'], ['startDate', '开始年月', 'month'], ['endDate', '结束年月', 'month'], ['highlights', '项目亮点', 'lines']] },
  { key: 'skills', name: '专业技能' },
];

export const normalizeContent = raw => {
  const value = raw && typeof raw === 'object' ? raw : {};
  const normalized = { ...emptyContent(), ...value, schemaVersion: 1 };
  normalized.basics = value.basics && !Array.isArray(value.basics) && typeof value.basics === 'object' ? value.basics : {};
  for (const key of ['education', 'experiences', 'projects', 'skills']) {
    normalized[key] = Array.isArray(value[key]) ? value[key] : [];
  }
  return normalized;
};

const lines = input => input.split(/\r?\n/).map(line => line.trim()).filter(Boolean);
const dateField = type => type === 'month' ? 'text' : type;
function DocumentField({ label, type = 'text', value, onChange }) {
  const isList = type === 'lines';
  if (isList) return <ListField label={label} value={value} onChange={onChange} />;
  if (type === 'textarea') return <label className="span-two">{label}
    <textarea value={typeof value === 'string' ? value : ''} onChange={e => onChange(e.target.value)} rows={5} />
  </label>;
  return <label>{label}<input type={dateField(type)} placeholder={type === 'month' ? '例如 2026-06' : undefined}
    value={typeof value === 'string' ? value : ''} onChange={e => onChange(e.target.value)} /></label>;
}

function ListField({ label, value, onChange }) {
  const content = Array.isArray(value) ? value.join('\n') : '';
  const [text, setText] = useState(content);
  useEffect(() => {
    setText(previous => lines(previous).join('\n') === content ? previous : content);
  }, [content]);
  return <label className="span-two">{label}
    <textarea value={text} rows={5} placeholder="每行填写一项"
      onChange={e => { setText(e.target.value); onChange(lines(e.target.value)); }} />
  </label>;
}

export function DocumentForm({ content, onChange, selected, onSelect, disabled = false }) {
  const section = sections.find(item => item.key === selected) || sections[0];
  const { key } = section;
  const changeSection = value => onChange({ ...content, [key]: value });
  function entries(items) {
    return <>
      {items.map((item, index) => <div className="entry-block" key={index}>
        <div className="entry-heading">
          <strong>{item?.name || item?.company || item?.school || section.item + ' ' + (index + 1)}</strong>
          <Button icon={Trash2} variant="icon-button" aria-label={'删除' + section.item}
            onClick={() => changeSection(items.filter((_, position) => position !== index))} />
        </div>
        <div className="form-grid">{section.fields.map(([field, label, type]) => <DocumentField key={field}
          label={label} type={type} value={item?.[field]}
          onChange={value => changeSection(items.map((entry, position) =>
            position === index ? { ...entry, [field]: value } : entry))} />)}</div>
      </div>)}
      {!items.length && <p className="muted">还没有填写{section.item}。</p>}
      <Button icon={Plus} variant="secondary" onClick={() => changeSection([...items, {}])}>添加{section.item}</Button>
    </>;
  }

  return <>
    <div className="tabs" aria-label="简历区块">
      {sections.map(item => <Button variant={selected === item.key ? 'selected' : 'quiet'} aria-pressed={selected === item.key}
        key={item.key} onClick={() => onSelect(item.key)}>{item.name}</Button>)}
    </div>
    <fieldset className="document-fields" disabled={disabled}>
      {key === 'basics' ? <div className="form-grid">
        {section.fields.map(([field, label, type]) => <DocumentField key={field} label={label} type={type} value={content.basics[field]}
          onChange={value => changeSection({ ...content.basics, [field]: value })} />)}
      </div> : key === 'skills' ? <ListField label="技能列表" value={content.skills} onChange={changeSection} />
        : entries(content[key])}
    </fieldset>
  </>;
}

function RegenerateDialog({ field, onClose, onApply, api, id, content, lockVersion }) {
  const [facts, setFacts] = useState([{ action: '', result: '' }]);
  const [preview, setPreview] = useState(null);
  const task = useTask();
  const match = field.match(/^content\.(projects|experiences)\[(\d+)\]\.highlights$/);

  function generate(event) {
    event.preventDefault();
    task.run(async () => {
      const input = {
        content, expectedLockVersion: lockVersion, section: match[1].toUpperCase(),
        index: Number(match[2]), facts: facts.map(({ action, result }) => ({ action: action.trim(), result: result.trim() })),
      };
      const proposed = await api.regenerate(id, input);
      setPreview(proposed);
    });
  }

  return <Modal wide title="生成经历亮点" onClose={onClose}>
    <p className="muted">补充做过的工作和已确认的结果。生成后先预览，再采用到草稿。</p>
    <form className="stack" onSubmit={generate}>
      {facts.map((fact, index) => <div className="fact-entry" key={index}>
        <label>做过的工作<input required value={fact.action}
          onChange={e => { setPreview(null); setFacts(facts.map((row, i) => i === index ? { ...row, action: e.target.value } : row)); }} /></label>
        <label>结果（选填）<input value={fact.result}
          onChange={e => { setPreview(null); setFacts(facts.map((row, i) => i === index ? { ...row, result: e.target.value } : row)); }} /></label>
        {facts.length > 1 && <Button icon={Trash2} variant="icon-button" aria-label="删除事实"
          onClick={() => { setPreview(null); setFacts(facts.filter((_, i) => i !== index)); }} />}
      </div>)}
      <div className="form-actions split"><Button variant="secondary" disabled={task.busy} icon={Plus}
        onClick={() => { setPreview(null); setFacts([...facts, { action: '', result: '' }]); }}>添加事实</Button>
        <Button type="submit" disabled={task.busy || facts.some(fact => !fact.action.trim())}>{task.busy ? '正在生成…' : '生成预览'}</Button>
      </div>
    </form>
    <Status error={task.error} />
    {preview && <div className="compare">
      <div><h3>原亮点</h3>{Array.isArray(preview.beforeHighlights) && preview.beforeHighlights.length
        ? <ul>{preview.beforeHighlights.map((line, i) => <li key={i}>{line}</li>)}</ul> : <p className="muted">尚未填写。</p>}</div>
      <div><h3>生成结果</h3><ul>{preview.afterHighlights.map((line, i) => <li key={i}>{line}</li>)}</ul>
        <Button icon={Check} onClick={() => onApply(preview)}>采用到草稿</Button></div>
    </div>}
  </Modal>;
}

function HistoryDialog({ api, id, onClose, onRestore, onPreview }) {
  const [page, setPage] = useState(0);
  const history = useLoad(() => api.versions(id, page), [api, id, page]);
  const task = useTask();

  return <Modal wide title="版本历史" onClose={onClose}>
    <Status error={history.error || task.error} />
    {history.loading ? <Loading /> : history.data?.items.length
      ? history.data.items.map(item => <div className="history-row" key={item.versionNumber}>
        <div><strong>版本 {item.versionNumber}</strong><small>{item.changeSummary || '保存简历'} · {dateLabel(item.createdAt)}</small></div>
        <Button variant="secondary" disabled={task.busy} onClick={() => onPreview(item.versionNumber)}>查看</Button>
        <Button variant="quiet" disabled={task.busy} onClick={() => task.run(() => onRestore(item.versionNumber))}>恢复为新版本</Button>
      </div>)
      : !history.error && <Empty title="还没有保存版本" />}
    <Pager data={history.data} onChange={setPage} />
  </Modal>;
}

export function Editor({ api, demo }) {
  const { id, view } = useParams();
  const loaded = useLoad(async () => {
    const [resume, editor] = await Promise.all([api.resume(id), api.content(id)]);
    return { resume, editor };
  }, [api, id]);

  if (loaded.error) return <><Status error={loaded.error} /><Link className="text-link" to="/resumes">返回我的简历</Link></>;
  if (loaded.loading || loaded.data?.resume.publicId !== id) return <Loading />;
  return <ResumeEditor key={id} api={api} id={id} view={view} demo={demo} initial={loaded.data} />;
}

function ResumeEditor({ api, id, view, demo, initial }) {
  const [resume, setResume] = useState(initial.resume);
  const [lockVersion, setLockVersion] = useState(initial.editor.lockVersion);
  const [contentVersion, setContentVersion] = useState(initial.editor.contentVersion);
  const [content, setContent] = useState(() => normalizeContent(initial.editor.content));
  const [dirty, setDirty] = useState(false);
  const [section, setSection] = useState('basics');
  const [showHistory, setShowHistory] = useState(false);
  const [review, setReview] = useState(null);
  const [regenerate, setRegenerate] = useState(null);
  const [renameTitle, setRenameTitle] = useState(null);
  const [showDelete, setShowDelete] = useState(false);
  const task = useTask();
  const navigate = useNavigate();
  const editorPath = '/resumes/' + id;
  const versionStatus = [
    contentVersion ? '已保存版本 ' + contentVersion : '尚未保存版本',
    dirty && '有未保存修改',
  ].filter(Boolean).join(' · ');

  function edit(value) {
    setContent(value);
    setDirty(true);
    setReview(null);
  }

  function save() {
    task.run(async () => {
      const saved = await api.save(id, lockVersion, content, '在前端编辑简历');
      setLockVersion(saved.lockVersion);
      setContentVersion(saved.versionNumber);
      setDirty(false);
    }, '已保存新版本。');
  }

  function readCurrent() {
    if (dirty && !window.confirm('重新读取已保存版本，舍弃本次未保存的编辑？')) return;
    task.run(async () => {
      const [metadata, editor] = await Promise.all([api.resume(id), api.content(id)]);
      setResume(metadata);
      setLockVersion(editor.lockVersion);
      setContentVersion(editor.contentVersion);
      setContent(normalizeContent(editor.content));
      setDirty(false);
      setReview(null);
    }, '已重新读取当前版本。');
  }

  async function restore(number) {
    if (dirty && !window.confirm('用旧版本创建新版本，舍弃当前未保存的编辑？')) return;
    const saved = await api.restore(id, number, lockVersion);
    setLockVersion(saved.lockVersion);
    setContentVersion(saved.versionNumber);
    setContent(normalizeContent(saved.content));
    setDirty(false);
    setReview(null);
    setShowHistory(false);
  }

  function changeMetadata(action) {
    task.run(async () => {
      const next = await action();
      setResume(next);
      setLockVersion(next.version);
    });
  }

  if (view === 'preview' || view === 'share') {
    return <ResumeOutput key={view} api={api} id={id} title={resume.title} subtitle={versionStatus} view={view} content={content}
      contentVersion={contentVersion} dirty={dirty} demo={demo} />;
  }

  if (view === 'generate') {
    return <>
      <Link className="back-link" to="/generate?tool=highlights"><ArrowLeft size={15} /> 内容生成</Link>
      <PageHeading title="生成经历亮点" subtitle={resume.title}>
        <Link className="button secondary" to={editorPath}><PencilLine size={16} />返回编辑</Link>
      </PageHeading>
      <Status error={task.error} />
      <section className="panel editor-panel">
        <div className="panel-head"><h2>选择工作或项目经历</h2>
          <Button icon={ClipboardCheck} variant="secondary" disabled={task.busy}
            onClick={() => task.run(async () => setReview(await api.review(content)))}>检查简历</Button>
        </div>
        {['experiences', 'projects'].map(key => content[key].map((entry, index) => {
          const field = 'content.' + key + '[' + index + '].highlights';
          return <div className="history-row" key={field}>
            <div><strong>{entry?.company || entry?.name || (key === 'projects' ? '项目经历' : '工作经历') + ' ' + (index + 1)}</strong>
              <small>{key === 'projects' ? '项目经历' : '工作经历'}{entry?.role && ' · ' + entry.role}</small></div>
            <Button variant="secondary" disabled={task.busy} onClick={() => setRegenerate(field)}>补充亮点</Button>
          </div>;
        }))}
        {!content.experiences.length && !content.projects.length && <Empty title="先在简历中添加工作或项目经历">
          <Link className="button secondary" to={editorPath}>编辑简历</Link>
        </Empty>}
        {review && <div className="review-list">
          <h3>检查结果</h3>
          {review.issues.length === 0 && <Status success="当前草稿通过内容检查。" />}
          {review.issues.map((issue, index) => <div className="review-item" key={index}>{issue.message}</div>)}
        </div>}
      </section>
      {regenerate && <RegenerateDialog api={api} id={id} field={regenerate} content={content} lockVersion={lockVersion}
        onClose={() => setRegenerate(null)} onApply={preview => {
          edit(normalizeContent(preview.content));
          setReview(preview.review);
          setRegenerate(null);
          navigate(editorPath);
        }} />}
    </>;
  }

  return <>
    <ResumeHeader id={id} title={resume.title} subtitle={versionStatus}>
      <Button icon={Save} onClick={save} disabled={task.busy || !dirty}>保存版本</Button>
    </ResumeHeader>
    <Status error={task.error} success={task.success} />
    {task.status === 409 && <Button variant="secondary" onClick={readCurrent}>重新读取当前版本</Button>}
    <div className="editor-toolbar">
      <Button icon={History} variant="quiet" onClick={() => setShowHistory(true)} disabled={task.busy}>版本历史</Button>
      <Link className="button quiet" to={editorPath + '/generate'}>检查与生成亮点</Link>
      <details className="document-menu">
        <summary className="button quiet">管理简历 <ChevronDown size={14} /></summary>
        <div className="document-menu-items" onClick={event => {
          if (event.target.closest('button:not(:disabled)')) event.currentTarget.parentElement.open = false;
        }}>
          <Button icon={PencilLine} variant="quiet" disabled={task.busy} onClick={() => setRenameTitle(resume.title)}>重命名</Button>
          <Button icon={Copy} variant="quiet" disabled={task.busy} onClick={() => task.run(async () => {
            const duplicate = await api.copy(id);
            navigate('/resumes/' + duplicate.publicId);
          })}>复制</Button>
          <Button icon={Star} variant="quiet" disabled={task.busy || resume.defaultResume || resume.status === 'ARCHIVED'}
            onClick={() => changeMetadata(() => api.setDefault(id))}>{resume.defaultResume ? '默认简历' : '设为默认'}</Button>
          <Button variant="quiet" disabled={task.busy} onClick={() => changeMetadata(() => api.setArchived(id, lockVersion, resume.status !== 'ARCHIVED'))}>
            {resume.status === 'ARCHIVED' ? '重新激活' : '归档'}
          </Button>
          <Button icon={Trash2} variant="quiet" disabled={task.busy} onClick={() => setShowDelete(true)}>删除</Button>
        </div>
      </details>
    </div>
    <section className="panel editor-panel">
      <DocumentForm content={content} onChange={edit} selected={section} onSelect={setSection} disabled={task.busy} />
    </section>
    {showHistory && <HistoryDialog api={api} id={id} onRestore={restore} onClose={() => setShowHistory(false)}
      onPreview={number => { setShowHistory(false); navigate(editorPath + '/preview?version=' + number); }} />}
    {renameTitle !== null && <Modal title="重命名简历" onClose={() => setRenameTitle(null)}>
      <form className="stack" onSubmit={event => {
        event.preventDefault();
        task.run(async () => {
          const next = await api.rename(id, renameTitle.trim(), lockVersion);
          setResume(next); setLockVersion(next.version); setRenameTitle(null);
        }, '已修改简历名称。');
      }}>
        <label>简历名称<input autoFocus required maxLength={120} value={renameTitle} onChange={e => setRenameTitle(e.target.value)} /></label>
        <Status error={task.error} /><div className="form-actions"><Button type="submit" disabled={task.busy || !renameTitle.trim()}>保存名称</Button></div>
      </form>
    </Modal>}
    {showDelete && <Modal title="删除简历" onClose={() => setShowDelete(false)}>
      <p>删除「{resume.title}」后，它会从简历列表中移除。</p>
      <Status error={task.error} />
      <div className="form-actions">
        <Button variant="secondary" onClick={() => setShowDelete(false)}>取消</Button>
        <Button variant="danger" disabled={task.busy} onClick={() => task.run(async () => {
          await api.remove(id, lockVersion); navigate('/resumes');
        })}>确认删除</Button>
      </div>
    </Modal>}
  </>;
}

export function Profile({ api }) {
  const result = useLoad(() => api.profile(), [api]);
  if (result.loading) return <Loading />;
  if (result.error) return <Status error={result.error} />;
  return <ProfileForm api={api} initial={result.data} />;
}

function ProfileForm({ api, initial }) {
  const [profile, setProfile] = useState(initial);
  const [content, setContent] = useState(() => normalizeContent(initial.content));
  const [section, setSection] = useState('basics');
  const [dirty, setDirty] = useState(false);
  const task = useTask();
  return <>
    <PageHeading title="职业档案" subtitle="维护基础资料和经历，创建简历时可以复用。">
      <Button icon={Save} disabled={task.busy || !dirty} onClick={() => task.run(async () => {
        const saved = await api.saveProfile(content, profile.version ?? null);
        setProfile(saved); setContent(normalizeContent(saved.content)); setDirty(false);
      }, '职业档案已保存。')}>保存档案</Button>
    </PageHeading>
    <Status error={task.error} success={task.success} />
    {task.status === 409 && <Button variant="secondary" onClick={() => {
      if (window.confirm('重新读取档案，舍弃本次未保存的编辑？')) task.run(async () => {
        const latest = await api.profile();
        setProfile(latest); setContent(normalizeContent(latest.content)); setDirty(false);
      });
    }}>读取最新档案</Button>}
    <section className="panel profile-panel">
      <div className="panel-head"><h2><FileText size={18} /> 档案内容</h2><small>{profile.exists ? '已更新于 ' + dateLabel(profile.updatedAt) : '尚未保存'}</small></div>
      <DocumentForm content={content} selected={section} onSelect={setSection} disabled={task.busy}
        onChange={value => { setContent(value); setDirty(true); }} />
    </section>
  </>;
}
