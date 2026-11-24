import { useState } from 'react';
import { ArrowUpRight, Plus } from 'lucide-react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Button, Empty, Loading, Modal, PageHeading, Pager, resumeStatus, Status, useLoad, useTask } from '../components/ui.jsx';

const documentDate = new Intl.DateTimeFormat('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' });

export function ResumeList({ api, title, view, emptyAction, previewAction = false }) {
  const [page, setPage] = useState(0);
  const result = useLoad(() => api.resumes(page), [api, page]);
  const rows = result.data?.items;

  return <section className={title ? 'panel list-panel' : 'resume-index'} aria-label={title || '我的简历'}>
    {title && <div className="panel-head">
      <h2>{title}</h2>
      {result.data && <small>{result.data.totalElements} 份简历</small>}
    </div>}
    <Status error={result.error} />
    {result.loading ? <Loading /> : rows?.length ? <table className="resume-table">
      {!title && <caption>{result.data.totalElements} 份简历</caption>}
      <thead><tr>
        <th scope="col">简历名称</th>
        <th scope="col" className="document-date">最近更新</th>
        <th scope="col" className="document-status">状态</th>
        {previewAction && <th scope="col" className="document-action">操作</th>}
      </tr></thead>
      <tbody>{rows.map(item => {
        const path = '/resumes/' + item.publicId;
        const updatedAt = item.updatedAt || item.createdAt;
        return <tr key={item.publicId}>
          <th scope="row">
            <Link className="document-link" to={view ? path + '/' + view : path}>{item.title}</Link>
            {item.defaultResume && <small className="document-default">默认</small>}
          </th>
          <td className="document-date">{updatedAt && <time dateTime={updatedAt}>{documentDate.format(new Date(updatedAt))}</time>}</td>
          <td className="document-status">{resumeStatus[item.status] || item.status}</td>
          {previewAction && <td className="document-action">
            <Link className="button quiet preview-link" to={path + '/preview'} aria-label={'预览 ' + item.title}>预览<ArrowUpRight size={14} aria-hidden="true" /></Link>
          </td>}
        </tr>;
      })}</tbody>
    </table> : !result.error && <Empty title="还没有简历">{emptyAction}</Empty>}
    <Pager data={result.data} onChange={setPage} />
  </section>;
}

export function Resumes({ api }) {
  const [params, setParams] = useSearchParams();
  return <div className="resume-library">
    <PageHeading title="我的简历">
      <Button icon={Plus} onClick={() => setParams({ new: '1' })}>新建简历</Button>
    </PageHeading>
    <ResumeList api={api} previewAction />
    {params.get('new') === '1' && <NewResume api={api} onClose={() => setParams({}, { replace: true })} />}
  </div>;
}

function NewResume({ api, onClose }) {
  const [title, setTitle] = useState('');
  const task = useTask();
  const navigate = useNavigate();
  return <Modal title="新建简历" onClose={onClose}>
    <form className="stack" onSubmit={event => {
      event.preventDefault();
      task.run(async () => {
        const created = await api.createResume(title.trim());
        navigate('/resumes/' + created.publicId, { replace: true });
      });
    }}>
      <label>简历名称<input autoFocus value={title} onChange={e => setTitle(e.target.value)} placeholder="例如 Java 后端工程师" maxLength={120} /></label>
      <Status error={task.error} />
      <div className="form-actions"><Button type="submit" disabled={task.busy}>{task.busy ? '正在创建…' : '创建并编辑'}</Button></div>
    </form>
  </Modal>;
}

export function ShareCatalog({ api }) {
  return <>
    <PageHeading title="分享与导出" subtitle="选择简历和已保存的版本，下载 PDF 用于发送。" />
    <ResumeList api={api} title="选择简历" view="share"
      emptyAction={<Link className="button secondary" to="/resumes?new=1">新建简历</Link>} />
  </>;
}
