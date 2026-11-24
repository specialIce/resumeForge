import { useState } from 'react';
import { ArrowLeft, Download, PencilLine } from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { Button, Empty, Loading, PageHeading, Pager, Status, useLoad, useTask } from '../components/ui.jsx';

function download(blob, filename) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.append(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 2000);
}

function printSample(html) {
  const frame = document.createElement('iframe');
  frame.title = '打印简历示例';
  frame.className = 'print-frame';
  frame.onload = () => {
    frame.contentWindow.addEventListener('afterprint', () => frame.remove(), { once: true });
    frame.contentWindow.print();
  };
  frame.srcdoc = html;
  document.body.append(frame);
}

function DocumentPreview({ api, id, version, content }) {
  const result = useLoad(() => version === 'draft' ? api.preview(content) : api.previewVersion(id, Number(version)),
    [api, id, version, content]);
  return <section className="preview-panel" aria-label="简历预览">
    <Status error={result.error} />
    {result.loading ? <Loading /> : result.data && <iframe title="简历预览" srcDoc={result.data} sandbox="" />}
  </section>;
}

export function ResumeHeader({ id, title, subtitle, preview = false, children }) {
  const path = '/resumes/' + id;
  return <>
    <Link className="back-link" to="/resumes"><ArrowLeft size={15} /> 我的简历</Link>
    <PageHeading title={title} subtitle={subtitle}>{children}</PageHeading>
    <nav className="tabs resume-views" aria-label="简历视图">
      <Link className="button quiet" to={path} aria-current={!preview ? 'page' : undefined}>编辑</Link>
      <Link className="button quiet" to={path + '/preview'} aria-current={preview ? 'page' : undefined}>预览</Link>
    </nav>
  </>;
}

export function ResumeOutput({ api, id, title, subtitle, view, content, contentVersion, dirty, demo }) {
  const sharing = view === 'share';
  const [params, setParams] = useSearchParams();
  const requested = params.get('version');
  const defaultVersion = !sharing && (dirty || !contentVersion) ? 'draft' : String(contentVersion || '');
  const useRequested = requested === 'draft' ? !sharing : /^[1-9]\d*$/.test(requested || '') && Number.isSafeInteger(Number(requested));
  const version = useRequested ? requested : defaultVersion;
  const [page, setPage] = useState(0);
  const versions = useLoad(() => contentVersion ? api.versions(id, page) : null, [api, id, page, contentVersion]);
  const task = useTask();
  const options = [...new Set([version, contentVersion && String(contentVersion),
    ...(versions.data?.items.map(item => String(item.versionNumber)) || [])])].filter(value => value && value !== 'draft');
  const showPicker = !sharing || contentVersion > 0;

  return <>
    {sharing ? <>
      <Link className="back-link" to="/share"><ArrowLeft size={15} /> 分享与导出</Link>
      <PageHeading title={title}>
        <Link className="button secondary" to={'/resumes/' + id}><PencilLine size={16} />返回编辑</Link>
      </PageHeading>
    </> : <ResumeHeader id={id} title={title} subtitle={subtitle} preview />}
    {showPicker ? <>
      <section className="panel output-controls">
        <label>{sharing ? '导出版本' : '预览版本'}<select value={version} onChange={event => setParams({ version: event.target.value }, { replace: true })}
          disabled={task.busy}>
          {!sharing && <option value="draft">当前草稿</option>}
          {options.map(number => <option key={number} value={number}>版本 {number}{number === String(contentVersion) ? '（最新）' : ''}</option>)}
        </select></label>
        <Pager data={versions.data} onChange={setPage} />
        {sharing ? <Button icon={Download} disabled={!Number(version) || task.busy} onClick={() => task.run(async () => {
          if (demo) printSample(await api.previewVersion(id, Number(version)));
          else download(await api.pdf(id, Number(version)), title + '-v' + version + '.pdf');
        })}>{task.busy ? '正在准备…' : demo ? '打印示例' : '下载 PDF'}</Button>
          : Number(version) > 0 && <Link className="button secondary" to={'/resumes/' + id + '/share?version=' + version}>导出此版本</Link>}
      </section>
      <Status error={versions.error || task.error} />
      {sharing && <p className="muted output-note">{demo ? '示例简历可通过浏览器打印为 PDF。' : '下载后可通过邮件或聊天工具发送。'}{dirty && ' 草稿修改尚未保存。'}</p>}
      {!sharing && <DocumentPreview key={version} api={api} id={id} version={version} content={content} />}
    </> : <section className="panel"><Empty title="还没有可导出的版本" description="保存一版简历后，即可下载 PDF。">
      <Link className="button secondary" to={'/resumes/' + id}>去编辑简历</Link>
    </Empty></section>}
  </>;
}
