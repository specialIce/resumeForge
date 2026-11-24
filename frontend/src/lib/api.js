import { demoApi } from './demo.js';

const base = '/api/v1';
let csrfPromise;

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function send(path, options = {}) {
  const { method = 'GET', body, form, as = 'json', signal, headers = {} } = options;
  let response;
  try {
    response = await fetch(base + path, {
      method,
      signal,
      credentials: 'same-origin',
      headers: body === undefined
        ? headers
        : { 'Content-Type': form ? 'application/x-www-form-urlencoded' : 'application/json', ...headers },
      body: body === undefined ? undefined : form ? new URLSearchParams(body) : JSON.stringify(body),
    });
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new ApiError(0, '暂时无法连接后端，请确认 Spring Boot 已启动。');
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null);
    const messages = {
      401: '请检查登录状态或账号密码。',
      403: '会话校验失效，请重新登录。',
      404: '找不到这条记录。',
      409: '记录已有更新，请重新读取后再试。',
    };
    throw new ApiError(response.status,
      problem?.detail || problem?.message || messages[response.status] ||
      (response.status >= 500 ? '后端暂不可用，请检查 Spring Boot 和数据库连接。' : '请求失败，请检查输入。'));
  }
  if (response.status === 204) return undefined;
  if (as === 'text') return response.text();
  if (as === 'blob') return response.blob();
  return response.json();
}

function csrf() {
  if (!csrfPromise) {
    csrfPromise = send('/auth/csrf').catch(error => {
      csrfPromise = undefined;
      throw error;
    });
  }
  return csrfPromise;
}

async function request(path, options = {}) {
  if ((options.method || 'GET') === 'GET') return send(path, options);
  const token = await csrf();
  try {
    return await send(path, { ...options, headers: { ...options.headers, [token.headerName]: token.token } });
  } catch (error) {
    if (error.status === 403) csrfPromise = undefined;
    throw error;
  }
}

export const sessionApi = {
  me: signal => send('/auth/me', { signal }),
  register: body => request('/auth/register', { method: 'POST', body }),
  async login(body) {
    csrfPromise = undefined;
    await request('/auth/login', { method: 'POST', body, form: true });
    csrfPromise = undefined;
    return this.me();
  },
  async logout() {
    await request('/auth/logout', { method: 'POST' });
    csrfPromise = undefined;
  },
};

function endpoints(call) {
  const resumes = '/resumes';
  const interviews = '/interview-sessions';
  const projects = '/project-analyses';
  const profile = '/career-profile';
  const write = (path, body, method = 'POST') => call(path, { method, body });
  return {
    resumes: (page = 0) => call(resumes + '?page=' + page + '&size=20'),
    createResume: title => write(resumes, { title }),
    fromProfile: (title, version) => write(resumes + '/from-career-profile', { title, expectedProfileVersion: version }),
    resume: id => call(resumes + '/' + id),
    rename: (id, title, version) => write(resumes + '/' + id, { title, version }, 'PATCH'),
    copy: id => write(resumes + '/' + id + '/copy'),
    setDefault: id => write(resumes + '/' + id + '/default', undefined, 'PUT'),
    setArchived: (id, version, archived) => write(resumes + '/' + id + (archived ? '/archive' : '/activate') + '?version=' + version, undefined, 'PUT'),
    remove: (id, version) => write(resumes + '/' + id + '?version=' + version, undefined, 'DELETE'),
    content: id => call(resumes + '/' + id + '/content'),
    versions: (id, page = 0) => call(resumes + '/' + id + '/versions?page=' + page + '&size=20'),
    version: (id, number) => call(resumes + '/' + id + '/versions/' + number),
    save: (id, lockVersion, content, changeSummary) => write(resumes + '/' + id + '/versions', { expectedLockVersion: lockVersion, content, changeSummary }),
    restore: (id, number, lockVersion) => write(resumes + '/' + id + '/versions/' + number + '/restore', { expectedLockVersion: lockVersion }),
    preview: content => call(resumes + '/preview', { method: 'POST', body: { content }, as: 'text' }),
    previewVersion: (id, number) => call(resumes + '/' + id + '/versions/' + number + '/preview', { as: 'text' }),
    pdf: (id, version) => call(resumes + '/' + id + '/versions/' + version + '/pdf', { as: 'blob' }),
    review: content => write('/resume-review', { content }),
    regenerate: (id, body) => write(resumes + '/' + id + '/regenerate-highlights', body),
    sessions: () => call(interviews),
    startSession: () => write(interviews),
    session: id => call(interviews + '/' + id),
    answer: (id, questionId, answer) => write(interviews + '/' + id + '/answers', { questionId, answer }),
    draft: id => call(interviews + '/' + id + '/draft'),
    profile: () => call(profile),
    saveProfile: (content, expectedVersion) => write(profile, { content, expectedVersion }, 'PUT'),
    project: id => call(projects + '/' + id),
    createProject: (title, sourceText) => write(projects, { title, sourceText }),
    confirmProject: (id, expectedVersion, confirmedLines) => write(projects + '/' + id + '/confirmation', { expectedVersion, confirmedLines }, 'PUT'),
    introduction: id => call(projects + '/' + id + '/introduction'),
    generateScript: (id, targetRole) => write(projects + '/' + id + '/interview-script', { targetRole }),
    scripts: (id, page = 0) => call(projects + '/' + id + '/interview-scripts?page=' + page + '&size=10'),
    script: (id, scriptId) => call(projects + '/' + id + '/interview-scripts/' + scriptId),
  };
}

export const liveApi = endpoints(request);
export const sampleApi = demoApi;
