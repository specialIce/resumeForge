import { useState } from 'react';
import { ArrowLeft, ArrowRight, FileText, MessagesSquare, Plus, Save } from 'lucide-react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, dateLabel, Empty, Loading, Modal, PageHeading, Status, useLoad, useTask } from '../components/ui.jsx';
import { DocumentForm, normalizeContent } from './Editor.jsx';

export function InterviewHome({ api }) {
  const result = useLoad(() => api.sessions(), [api]);
  const task = useTask();
  const navigate = useNavigate();

  function start() {
    task.run(async () => {
      const session = await api.startSession();
      navigate('/interviews/' + session.id);
    });
  }

  return <>
    <PageHeading title="问答采集" subtitle="按问题回顾经历，完成后整理为职业档案。">
      <Button icon={Plus} onClick={start} disabled={task.busy}>开始问答</Button>
    </PageHeading>
    <Status error={task.error || result.error} />
    <section className="panel list-panel">
      <div className="panel-head"><h2>我的问答</h2></div>
      {result.loading ? <Loading /> : result.data?.length ? result.data.map(session => <Link key={session.id} className="resume-row detailed" to={'/interviews/' + session.id}>
        <span className="row-icon"><MessagesSquare size={19} /></span>
        <span className="row-text"><strong>{session.status === 'COMPLETED' ? '已完成的采集' : '继续问答采集'}</strong>
          <small>{session.answeredQuestions}/{session.totalQuestions} 题 · {dateLabel(session.updatedAt)}</small></span>
        <span className={'pill ' + (session.status === 'COMPLETED' ? 'active' : '')}>{session.status === 'COMPLETED' ? '已完成' : '进行中'}</span>
        <ArrowRight size={16} className="row-arrow" />
      </Link>) : !result.error && <Empty icon={MessagesSquare} title="还没有问答记录"
          description="回答几个关于你的基本信息、技能和项目经历的问题。"><Button icon={Plus} onClick={start} disabled={task.busy}>开始第一次问答</Button></Empty>}
    </section>
  </>;
}

export function Interview({ api }) {
  const { id } = useParams();
  const result = useLoad(() => api.session(id), [api, id]);
  if (result.loading) return <Loading />;
  if (result.error) return <><Status error={result.error} /><Link className="text-link" to="/interviews">返回问答采集</Link></>;
  return <InterviewSession key={id} api={api} initial={result.data} />;
}

function InterviewSession({ api, initial }) {
  const [session, setSession] = useState(initial);
  const [answer, setAnswer] = useState('');
  const task = useTask();
  const question = session.nextQuestion;
  const complete = session.status === 'COMPLETED';
  const progress = session.totalQuestions ? Math.floor(session.answeredQuestions * 100 / session.totalQuestions) : 0;

  function submit(value) {
    task.run(async () => {
      setSession(await api.answer(session.id, question.id, value));
      setAnswer('');
    });
  }

  return <>
    <Link className="back-link" to="/interviews"><ArrowLeft size={16} /> 问答采集</Link>
    <PageHeading title={complete ? '问答已完成' : '采集我的经历'} subtitle={'已回答 ' + session.answeredQuestions + ' / ' + session.totalQuestions + ' 题'} />
    <div className="progress" role="progressbar" aria-label="答题进度" aria-valuenow={progress} aria-valuemin={0} aria-valuemax={100}><i style={{ width: progress + '%' }} /></div>
    <Status error={task.error} />
    {task.status === 409 && <Button variant="secondary" onClick={() => task.run(async () => {
      setSession(await api.session(session.id)); setAnswer('');
    })}>刷新当前问题</Button>}
    {complete ? <InterviewDraft api={api} id={session.id} /> : question && <section className="panel question-panel">
      <div className="panel-head"><h2>{question.prompt}</h2><span className="pill">{question.required ? '必填' : '选填'}</span></div>
      <form className="stack" onSubmit={event => { event.preventDefault(); submit(answer.trim() || null); }}>
        <label className="question-answer">你的回答
          {question.type === 'TEXTAREA'
            ? <textarea key={question.id} autoFocus value={answer} onChange={event => setAnswer(event.target.value)} rows={6} maxLength={4000} required={question.required} />
            : <input key={question.id} autoFocus value={answer} onChange={event => setAnswer(event.target.value)} type={question.type === 'EMAIL' ? 'email' : 'text'} maxLength={4000} required={question.required} />}
        </label>
        <div className="form-actions">
          {!question.required && <Button variant="quiet" disabled={task.busy} onClick={() => submit(null)}>跳过</Button>}
          <Button type="submit" icon={ArrowRight} disabled={task.busy || (question.required && !answer.trim())}>{task.busy ? '正在提交…' : '下一题'}</Button>
        </div>
      </form>
    </section>}
  </>;
}

function combineProfile(old, incoming) {
  const base = normalizeContent(old);
  const source = normalizeContent(incoming);
  const merged = { ...base, ...source, basics: { ...base.basics } };
  for (const [key, value] of Object.entries(source.basics)) {
    if (typeof value === 'string' && value.trim()) merged.basics[key] = value;
  }
  for (const key of ['education', 'experiences', 'projects', 'skills']) {
    merged[key] = [...new Map([...base[key], ...source[key]].map(item => [JSON.stringify(item), item])).values()];
  }
  return merged;
}

function InterviewDraft({ api, id }) {
  const result = useLoad(() => api.draft(id), [api, id]);
  const [content, setContent] = useState(null);
  const [section, setSection] = useState('basics');
  const [confirm, setConfirm] = useState(false);
  const [saved, setSaved] = useState(null);
  const task = useTask();
  if (result.loading) return <Loading />;
  if (result.error) return <Status error={result.error} />;
  const draft = content || normalizeContent(result.data.content);

  return <>
    <section className="panel profile-panel">
      <div className="panel-head"><h2>核对草稿</h2></div>
      <p className="muted">准备好后，将核对过的信息合并到职业档案。</p>
      <DocumentForm content={draft} onChange={value => { setContent(value); setSaved(null); }}
        selected={section} onSelect={setSection} disabled={task.busy} />
      <Status error={task.error} success={task.success} />
      <div className="form-actions">
        <Button variant="secondary" icon={Save} disabled={task.busy} onClick={() => setConfirm(true)}>合并到职业档案</Button>
        {saved && <Link className="button primary" to="/generate"><FileText size={16} />从档案生成简历</Link>}
      </div>
    </section>
    {confirm && <Modal title="合并到职业档案" onClose={() => setConfirm(false)}>
      <p>本次填写的基本信息会更新档案中的对应字段，采集的经历和技能会加入现有档案。你可以在档案页继续调整。</p>
      <Status error={task.error} />
      <div className="form-actions">
        <Button variant="secondary" onClick={() => setConfirm(false)}>取消</Button>
        <Button disabled={task.busy} onClick={() => task.run(async () => {
          const current = await api.profile();
          setSaved(await api.saveProfile(combineProfile(current.content, draft), current.version ?? null));
          setConfirm(false);
        }, '已将本次问答合并到职业档案。')}>{task.busy ? '正在保存…' : '确认合并'}</Button>
      </div>
    </Modal>}
  </>;
}
