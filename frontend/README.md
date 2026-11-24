# ResumeForge 前端

打开 ResumeForge 后直接进入「我的简历」。左侧导航在桌面常驻显示，手机上可按需打开。未登录时会看到标注为「示例预览」的数据，示例修改仅保留在当前页面会话中。

| 入口 | 用途 |
| --- | --- |
| 我的简历 | 新建、编辑、预览排版、管理和恢复简历版本 |
| 分享与导出 | 按已保存版本下载 PDF，用于发送 |
| 内容生成 | 从档案生成简历、补充经历亮点、生成面试讲稿 |
| 职业档案、问答采集、项目解析 | 维护基础资料、采集经历和确认项目事实 |

## 本地前后端联调

1. 在 IDEA 启动 ResumeForge 的 `ResumeApplication`，沿用现有数据库和模型配置。后端默认端口为 `8080`。
2. 在项目的 `frontend` 目录执行下面的命令。如果依赖已安装，可以直接运行第二行。

```powershell
npm.cmd ci
npm.cmd run dev
```

3. 打开 [本地 ResumeForge](http://127.0.0.1:5174/#/)，点右上角「登录」，使用后端账号或创建新账号。

前端通过开发代理向同源的 `/api/v1` 请求。登录保留 Spring Security 的会话 Cookie，提交操作发送从后端取得的 CSRF 令牌，登录和退出后更新令牌。后端端口有变化时，可在启动前端的同一终端设置 `RESUMEFORGE_BACKEND_URL`。

## 让 Spring Boot 同时提供页面和 API

先在 `frontend` 目录构建页面。

```powershell
npm.cmd run build
```

在 ResumeForge 根目录启动后端 JAR，终端需要已有的数据库环境变量。下面使用相对于根目录的前端资源路径。

```powershell
java -jar .\target\resume-forge-backend-0.0.1-SNAPSHOT.jar "--spring.web.resources.static-locations=file:./frontend/dist/"
```

打开 [Spring Boot 提供的 ResumeForge](http://127.0.0.1:8080/#/)。在其他部署环境中，也可以用同一个站点地址提供 `frontend/dist` 并转发 `/api` 给 Spring Boot。

## 当前行为

- 保存简历会创建版本，支持查看、恢复和下载已保存版本。
- 编辑器根据原有锁版本提交保存。后端返回版本冲突时，可选择读取当前数据库版本。
- 从编辑器进入同一份简历的展示或亮点生成页面时，保留未保存的草稿。导出 PDF 使用已保存的版本。
- 项目事实确认后才能生成讲稿。最近访问列表只保存当前账号打开过的项目 ID，并从后端读取项目内容。
