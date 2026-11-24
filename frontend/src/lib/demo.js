export const emptyContent = () => ({
  schemaVersion: 1, basics: {}, education: [], experiences: [], projects: [], skills: [],
});

const demoProjectText = '背景：面向需要在线维护简历的求职者。\n职责：实现简历版本管理和历史恢复。\n技术栈：Java、Spring Boot、MySQL。\n难点：并发写入时保持版本号唯一。\n成果：完成版本保存及 PDF 导出。';
export const sampleSource = demoProjectText;
export const sampleProjectId = 'demo-project';
const now = () => new Date().toISOString();
const copy = value => structuredClone(value);
const rows = new Map();
const sessions = new Map();
const projects = new Map();
const scripts = new Map();
const missing = message => { throw new Error(message); };

function paged(items, page, size) {
  const total = items.length;
  return {
    items: copy(items.slice(page * size, (page + 1) * size)), page, size,
    totalElements: total, totalPages: Math.ceil(total / size),
    last: (page + 1) * size >= total, first: page === 0,
  };
}

function requireRow(map, id) {
  return map.get(id) ?? missing('找不到这条示例记录。');
}

function lock(row, expected, field = 'version') {
  if (row[field] !== expected) missing('记录有更新，请重新打开页面。');
}

function newResume(title, id = crypto.randomUUID()) {
  const resume = {
    publicId: id, title: title?.trim() || '未命名简历', status: 'DRAFT',
    createdAt: now(), updatedAt: now(), defaultResume: rows.size === 0, version: 0,
  };
  rows.set(id, { resume, versions: [] });
  return resume;
}

function save(id, version, content, changeSummary) {
  const row = requireRow(rows, id);
  lock(row.resume, version);
  row.resume.version++;
  row.resume.updatedAt = now();
  const snapshot = {
    versionNumber: row.versions.length + 1, lockVersion: row.resume.version,
    createdAt: now(), changeSummary, content: copy(content),
  };
  row.versions.unshift(snapshot);
  return copy(snapshot);
}

function editorContent(id) {
  const { resume, versions } = requireRow(rows, id);
  return {
    publicId: id, lockVersion: resume.version, contentVersion: versions[0]?.versionNumber ?? 0,
    content: copy(versions[0]?.content ?? emptyContent()),
  };
}

const sample = {
  ...emptyContent(),
  basics: { fullName: '陈一帆', email: 'yifan@example.com', summary: '负责 Java 后端开发，熟悉 REST 接口、数据库设计和业务联调。' },
  education: [{ school: '南城大学', major: '软件工程', degree: '本科', startDate: '2022-09', endDate: '2026-06' }],
  projects: [{
    name: 'ResumeForge 简历平台', role: 'Java 后端开发', description: '提供职业档案、简历版本管理和项目讲稿。',
    highlights: ['实现简历版本号校验和快照恢复', '支持 HTML 预览及 PDF 导出'],
  }],
  skills: ['Java', 'Spring Boot', 'MySQL', 'REST API'],
};

for (const [title, id, date, status, versions] of [
  ['Java 后端工程师', 'demo-java', '2026-11-23T10:00:00Z', 'DRAFT', 3],
  ['服务端开发实习', 'demo-internship', '2026-11-21T10:00:00Z', 'ACTIVE', 1],
]) {
  const resume = newResume(title, id);
  for (let i = 0; i < versions; i++) save(id, resume.version, sample, i ? '更新项目亮点' : '创建简历');
  Object.assign(resume, { status, createdAt: date, updatedAt: date });
}
let career = { exists: true, version: 1, content: copy(sample), updatedAt: '2026-11-23T10:00:00Z' };

const questions = [
  ['fullName', '你的姓名是什么？', 'TEXT', true],
  ['email', '你的联系邮箱是什么？', 'EMAIL', false],
  ['summary', '简单介绍你的求职方向。', 'TEXTAREA', false],
  ['projectName', '介绍一个你做过的项目。', 'TEXT', true],
  ['highlights', '你在这个项目里完成了哪些工作？', 'TEXTAREA', false],
  ['skills', '你掌握哪些专业技能？每行填写一项。', 'TEXTAREA', false],
].map(([id, prompt, type, required]) => ({ id, prompt, type, required }));
const splitLines = value => String(value ?? '').split(/\r?\n/).map(line => line.trim()).filter(Boolean);

function sessionView(item) {
  const count = Object.keys(item.answers).length;
  return {
    id: item.id, status: count < questions.length ? 'IN_PROGRESS' : 'COMPLETED',
    nextQuestion: questions[count], answeredQuestions: count, totalQuestions: questions.length, updatedAt: item.updatedAt,
  };
}

const labels = { BACKGROUND: '项目背景', RESPONSIBILITY: '职责', TECH_STACK: '技术栈', CHALLENGE: '难点', RESULT: '成果' };
const fieldPrefixes = { 背景: 'BACKGROUND', 项目背景: 'BACKGROUND', 职责: 'RESPONSIBILITY', 技术栈: 'TECH_STACK', 挑战: 'CHALLENGE', 难点: 'CHALLENGE', 成果: 'RESULT' };
function newProject(title, sourceText, id = crypto.randomUUID()) {
  const candidates = splitLines(sourceText).flatMap((quote, i) => {
    const parts = quote.match(/^([^：:]+)[：:]\s*(.+)$/);
    const field = parts && fieldPrefixes[parts[1].trim()];
    return field ? [{ field, quote, lineNumber: i + 1, text: parts[2] }] : [];
  });
  const item = {
    id, title, sourceText, version: 0, candidates, confirmedLines: [],
    missingQuestions: Object.keys(labels).filter(field => !candidates.some(fact => fact.field === field))
      .map(field => '可补充' + labels[field] + '，例如以「' + labels[field] + '：」开头。'),
  };
  projects.set(id, item);
  scripts.set(id, []);
  return item;
}
const exampleProject = newProject('ResumeForge 简历平台', demoProjectText, sampleProjectId);
exampleProject.confirmedLines = exampleProject.candidates.map(fact => fact.lineNumber);
exampleProject.version = 1;

function evidence(project) {
  if (!project.confirmedLines.length) missing('请先确认至少一条事实。');
  return project.candidates.filter(fact => project.confirmedLines.includes(fact.lineNumber));
}

function review(content) {
  const issues = [];
  for (const section of ['projects', 'experiences']) {
    if (!Array.isArray(content[section])) continue;
    content[section].forEach((entry, index) => {
      if (entry && (entry.name || entry.company) && !entry.highlights?.length) issues.push({
        code: 'HIGHLIGHTS_MISSING', field: 'content.' + section + '[' + index + '].highlights',
        severity: 'SUGGESTION', message: '补充你负责的具体工作，以及可以确认的结果。',
      });
    });
  }
  return { issues };
}

const escape = value => String(value ?? '').replace(/[&<>"']/g, char => ({
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
})[char]);

function preview(content) {
  const basics = content.basics || {};
  const projects = (Array.isArray(content.projects) ? content.projects : []).map(entry =>
    '<h3>' + escape(entry.name) + '</h3><p>' + escape(entry.role) + '</p>' +
    (Array.isArray(entry.highlights) ? '<ul>' + entry.highlights.map(line => '<li>' + escape(line) + '</li>').join('') + '</ul>' : '')
  ).join('');
  return '<meta charset="utf-8"><style>body{font:14px/1.65 system-ui;color:#28362d;padding:30px;margin:0}h1{font-size:29px;margin:0}h2{font-size:17px;border-bottom:1px solid #d8e1d8;padding-bottom:5px;margin-top:24px}h3{font-size:14px;margin-bottom:2px}p{margin:4px 0}li{margin:4px 0}</style>' +
    '<h1>' + escape(basics.fullName || '未命名') + '</h1><p>' + escape([basics.email, basics.phone].filter(Boolean).join(' · ')) +
    '</p><p>' + escape(basics.summary) + '</p>' + (projects ? '<h2>项目经历</h2>' + projects : '') +
    (content.skills?.length ? '<h2>专业技能</h2><p>' + escape(content.skills.join(' · ')) + '</p>' : '');
}

export const demoApi = {
  async resumes(page = 0) { return paged([...rows.values()].map(row => row.resume).sort((a, b) => b.updatedAt.localeCompare(a.updatedAt)), page, 20); },
  async createResume(title) { return copy(newResume(title)); },
  async fromProfile(title, version) {
    lock(career, version);
    const id = newResume(title).publicId;
    save(id, 0, career.content, '从职业档案创建');
    return editorContent(id);
  },
  async resume(id) { return copy(requireRow(rows, id).resume); },
  async rename(id, title, version) {
    const resume = requireRow(rows, id).resume;
    lock(resume, version);
    Object.assign(resume, { title, version: version + 1, updatedAt: now() });
    return copy(resume);
  },
  async copy(id) {
    const row = requireRow(rows, id);
    const newRow = newResume(row.resume.title + ' · 副本');
    if (row.versions.length) save(newRow.publicId, 0, row.versions[0].content, '复制简历');
    return copy(newRow);
  },
  async setDefault(id) {
    const selected = requireRow(rows, id).resume;
    if (selected.status === 'ARCHIVED') missing('请先激活这份简历。');
    for (const row of rows.values()) row.resume.defaultResume = row.resume.publicId === id;
    return copy(selected);
  },
  async setArchived(id, version, archived) {
    const resume = requireRow(rows, id).resume;
    lock(resume, version);
    Object.assign(resume, { status: archived ? 'ARCHIVED' : 'ACTIVE', version: version + 1, updatedAt: now() });
    return copy(resume);
  },
  async remove(id, version) { lock(requireRow(rows, id).resume, version); rows.delete(id); },
  async content(id) { return editorContent(id); },
  async versions(id, page = 0) { return paged(requireRow(rows, id).versions, page, 20); },
  async version(id, number) { return copy(requireRow(rows, id).versions.find(x => x.versionNumber === number) ?? missing('这个版本不存在。')); },
  async save(id, version, content, changeSummary) { return save(id, version, content, changeSummary); },
  async restore(id, number, version) {
    const old = await this.version(id, number);
    return save(id, version, old.content, '恢复版本 ' + number);
  },
  async preview(content) { return preview(content); },
  async previewVersion(id, number) { return preview((await this.version(id, number)).content); },
  async review(content) { return review(content); },
  async regenerate(id, { content, expectedLockVersion, section, index, facts }) {
    lock(requireRow(rows, id).resume, expectedLockVersion);
    const next = copy(content);
    const property = section === 'PROJECTS' ? 'projects' : 'experiences';
    const entry = next[property]?.[index] ?? missing('所选条目不存在。');
    const beforeHighlights = entry.highlights || [];
    const afterHighlights = facts.map(({ action, result }) =>
      result?.trim() ? action.trim().replace(/[。.]+$/, '') + '。' + result.trim() : action.trim());
    entry.highlights = afterHighlights;
    return { field: 'content.' + property + '[' + index + '].highlights', lockVersion: expectedLockVersion, beforeHighlights, afterHighlights, content: next, review: review(next) };
  },
  async sessions() { return [...sessions.values()].reverse().map(sessionView); },
  async startSession() {
    const item = { id: crypto.randomUUID(), answers: {}, updatedAt: now() };
    sessions.set(item.id, item);
    return sessionView(item);
  },
  async session(id) { return sessionView(requireRow(sessions, id)); },
  async answer(id, questionId, answer) {
    const item = requireRow(sessions, id);
    if (sessionView(item).nextQuestion?.id !== questionId) missing('请先查看当前题目。');
    item.answers[questionId] = answer;
    item.updatedAt = now();
    return sessionView(item);
  },
  async draft(id) {
    const { answers } = requireRow(sessions, id);
    const { fullName, email, summary, projectName, highlights, skills } = answers;
    return { content: { ...emptyContent(), basics: { fullName, email, summary }, projects: [{ name: projectName, highlights: splitLines(highlights) }], skills: splitLines(skills) } };
  },
  async profile() { return copy(career); },
  async saveProfile(content, expectedVersion) {
    lock(career, expectedVersion);
    career = { exists: true, version: (expectedVersion ?? 0) + 1, updatedAt: now(), content: copy(content) };
    return copy(career);
  },
  async project(id) { return copy(requireRow(projects, id)); },
  async createProject(title, sourceText) { return copy(newProject(title, sourceText)); },
  async confirmProject(id, expectedVersion, confirmedLines) {
    const item = requireRow(projects, id);
    lock(item, expectedVersion);
    item.confirmedLines = [...confirmedLines];
    item.version++;
    return copy(item);
  },
  async introduction(id) {
    const item = requireRow(projects, id);
    return { text: evidence(item).map(fact => fact.text).join('\n') };
  },
  async generateScript(id, targetRole) {
    const item = requireRow(projects, id);
    const facts = evidence(item);
    const script = {
      id: crypto.randomUUID(), targetRole, promptVersion: 'sample', createdAt: now(),
      mode: 'TEMPLATE', analysisVersion: item.version, usedLines: facts.map(fact => fact.lineNumber),
      text: '我参与了' + item.title + '。\n\n' + facts.map(fact => fact.text).join('\n'),
      inputSnapshot: { projectTitle: item.title, analysisVersion: item.version, confirmedFacts: copy(facts) },
    };
    scripts.get(id).unshift(script);
    return copy(script);
  },
  async scripts(id, page = 0) { return paged(requireRow(scripts, id), page, 10); },
  async script(id, scriptId) { return copy(requireRow(scripts, id).find(item => item.id === scriptId) ?? missing('找不到这份讲稿。')); },
};
