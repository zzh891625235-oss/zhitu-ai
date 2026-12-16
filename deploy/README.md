# 智途AI · 在线演示部署仓库（不是代码仓库）

本目录只用于**免费容器平台部署在线演示**，不参与国赛代码仓库评审；
完整源码、提交历史、文档请看主代码仓库 `zhitu-ai`（即本包的 `源码/`）。

## 这个仓库应该放什么

上传到 GitHub 的**演示部署仓库**（建议公开，名字如 `zhitu-ai-demo`）只包含 3 个文件：

| 文件 | 来源 |
| --- | --- |
| `Dockerfile` | 本目录的 `Dockerfile` |
| `render.yaml` | 本目录的 `render.yaml`（可选） |
| `zhitu-ai.jar` | 本包 `便携版-双击即用/zhitu-ai.jar`（约 34MB，已含全部前端静态资源与 demo 配置） |

不要放源码、PDF、视频、`.env`、`data/`。`.gitignore` 不适用于本仓库（此仓库只有这 3 个文件）。

## 为什么不在主代码仓库里直接部署

主代码仓库 `.gitignore` 明确排除 `*.jar` 与 `/便携版-双击即用/`，且只有源码（没有前端 dist、没有 demo 数据），
直接用主仓库 Docker 构建会缺 jar、或需要 Maven 完整构建（512MB 免费实例易超时/OOM）。
所以单独建这个 3 文件小仓库最省事，也不污染主仓库与提交历史。

## 上传与上线（全程浏览器，无需命令行）

1. GitHub 新建公开仓库 `zhitu-ai-demo`（不要勾 README / .gitignore / license）。
2. 仓库页 `Add file → Upload files`，把本目录的 `Dockerfile`、`render.yaml` 和 `便携版-双击即用/zhitu-ai.jar`（重命名保持不变即可）一起拖进去 → `Commit changes`。
3. Render 用 GitHub 登录 → `New → Web Service`（或 `New → Blueprint` 读 `render.yaml`）→ 连接 `zhitu-ai-demo` → Language 选 **Docker** → Instance Type **Free** → Region **Singapore** → Create。
4. 等构建完成，拿到 `https://zhitu-ai-demo.onrender.com` 之类的地址，用 `13800000000 / 123456` 登录验收。
5. 官网「在线演示」回填该地址；提交前用手机 4G 实测一次。

> 免费层限制：闲置 15 分钟休眠、唤醒约 1 分钟；无持久盘（H2 `data/` 丢失后自动按幂等种子脚本重建干净初始态）；512MB 内存。
> 国内访问 `onrender.com` 不稳定时改用微信云托管（同样用本目录 Dockerfile），详见 `源码/docs/免费公网部署方案对比与操作指引.md`。
