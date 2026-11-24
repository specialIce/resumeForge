import { useEffect, useRef, useState } from 'react';
import { AlertCircle, ArrowLeft, ArrowRight, CheckCircle2, FileText, LoaderCircle, X } from 'lucide-react';

export function Button({ icon: Icon, variant = 'primary', className = '', children, ...props }) {
  return <button type="button" className={`button ${variant} ${className}`} {...props}>
    {Icon && <Icon size={17} aria-hidden="true" />}{children}
  </button>;
}

export function PageHeading({ title, subtitle, children }) {
  return <div className="page-heading">
    <div><h1>{title}</h1>{subtitle && <p>{subtitle}</p>}</div>
    {children && <div className="heading-actions">{children}</div>}
  </div>;
}

export function Status({ error, success }) {
  if (error) return <div className="notice error" role="alert"><AlertCircle size={17} /><span>{error}</span></div>;
  if (success) return <div className="notice success" role="status"><CheckCircle2 size={17} /><span>{success}</span></div>;
  return null;
}

export function Loading() {
  return <div className="loading" role="status"><LoaderCircle size={20} />正在加载</div>;
}

export function Empty({ icon: Icon = FileText, title, description, children }) {
  return <div className="empty">
    <span className="empty-icon"><Icon size={23} /></span>
    <strong>{title}</strong>
    {description && <p>{description}</p>}
    {children}
  </div>;
}

export function Modal({ title, onClose, children, wide = false }) {
  const dialog = useRef(null);
  useEffect(() => { dialog.current?.showModal(); }, []);
  return <dialog
    ref={dialog}
    className={wide ? 'dialog wide' : 'dialog'}
    onCancel={e => { e.preventDefault(); onClose(); }}
    aria-label={title}
  >
    <div className="dialog-head"><h2>{title}</h2>
      <Button icon={X} variant="icon-button" aria-label="关闭" onClick={onClose} />
    </div>
    {children}
  </dialog>;
}

export function Pager({ data, onChange }) {
  if (!data || data.totalPages < 2) return null;
  return <div className="pager">
    <Button icon={ArrowLeft} variant="secondary" disabled={data.first} onClick={() => onChange(data.page - 1)}>上一页</Button>
    <span>{data.page + 1} / {data.totalPages}</span>
    <Button icon={ArrowRight} variant="secondary" disabled={data.last} onClick={() => onChange(data.page + 1)}>下一页</Button>
  </div>;
}

export function useLoad(load, dependencies) {
  const [revision, setRevision] = useState(0);
  const [state, setState] = useState({ loading: true });
  useEffect(() => {
    let current = true;
    setState(prev => ({ ...prev, error: undefined, loading: true }));
    Promise.resolve().then(load).then(
      data => { if (current) setState({ data, loading: false }); },
      error => { if (current) setState({ error: error.message, loading: false }); },
    );
    return () => { current = false; };
  }, [...dependencies, revision]);
  return { ...state, refresh: () => setRevision(value => value + 1) };
}

export function useTask() {
  const [state, setState] = useState({ busy: false });
  const pending = useRef(false);
  async function run(operation, success) {
    if (pending.current) return;
    pending.current = true;
    setState({ busy: true });
    try {
      await operation();
      setState({ busy: false, success });
    } catch (error) {
      setState({ busy: false, error: error.message, status: error.status });
    } finally {
      pending.current = false;
    }
  }
  return { ...state, run };
}

export const dateLabel = value => value ? new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium' }).format(new Date(value)) : '';
export const resumeStatus = { DRAFT: '草稿', ACTIVE: '使用中', ARCHIVED: '已归档' };
