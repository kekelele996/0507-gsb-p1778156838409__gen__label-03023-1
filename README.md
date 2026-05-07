# 电影内容管理与多媒体模块

## How to Run

```bash
# 克隆项目后，进入项目目录
cd movie-cms

# 使用 Docker Compose 启动所有服务
docker-compose up --build -d

# 查看服务状态
docker-compose ps

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down
```

启动完成后访问：
- 管理后台：http://localhost:8081
- 后端 API：http://localhost:8080/api

## Services

| 服务 | 端口 | 说明 |
|------|------|------|
| frontend-admin | 8081 | 管理后台前端 (Vue3 + Element Plus) |
| backend | 8080 | 后端 API (Spring Boot 3.2) |
| mysql | 3306 | MySQL 8.0 数据库 |

## 测试账号

| 账号 | 密码 | 角色 | 权限 |
|------|------|------|------|
| admin | 123456 | 管理员 | 全部权限 |
| editor | 123456 | 编辑 | 内容编辑、媒体管理 |
| viewer | 123456 | 访客 | 只读查看 |

---

## 题目内容

请实现电影内容管理与多媒体模块，具体要求：

### 一、富文本内容管理

#### 功能要求：
1. 电影详细内容编辑（支持Markdown和富文本）
2. 剧情介绍、幕后故事、获奖记录等章节管理
3. 内容版本管理（保存历史版本）
4. 内容审核流程

#### 技术实现：
- 集成WangEditor或TinyMCE
- 图片粘贴自动上传
- 内容自动保存草稿
- 内容差异对比

### 二、多媒体资源管理

#### 功能要求：
1. 电影海报管理
   - 多尺寸自动裁剪
   - 支持横版、竖版海报
   - 海报水印添加
2. 剧照管理
   - 批量上传
   - 分组管理
   - 排序功能
3. 预告片管理
   - 视频上传（支持格式验证）
   - 视频截图自动生成
   - 视频转码处理

#### 技术实现：
1. 文件上传服务
   - 支持分片上传
   - 断点续传
   - 进度显示
   - 文件类型验证
2. 存储策略
   - 本地存储
   - 阿里云OSS（可选）
   - CDN加速
3. 图片处理
   - 使用Thumbnailator生成缩略图
   - 图片压缩优化
   - EXIF信息处理

### 三、接口设计

#### 内容管理接口：
- POST /api/content/save 保存内容
- GET /api/content/{movieId} 获取内容
- GET /api/content/history/{movieId} 获取历史版本
- POST /api/content/review 提交审核

#### 文件上传接口：
- POST /api/upload/image 上传图片
- POST /api/upload/video 上传视频
- POST /api/upload/batch 批量上传
- GET /api/files/{type}/{filename} 获取文件

#### 多媒体管理接口：
- GET /api/media/{movieId}/posters 获取海报列表
- POST /api/media/poster 上传海报
- DELETE /api/media/{id} 删除媒体文件
- PUT /api/media/sort 排序媒体文件

### 四、前端实现
1. 富文本编辑器组件
2. 文件上传组件（支持拖拽）
3. 图片预览画廊
4. 视频播放器组件
5. 媒体文件管理界面

请提供完整实现，特别注意：
1. 大文件上传的处理
2. 图片处理性能优化
3. 视频处理的异步任务
4. 存储空间管理

---

## 项目介绍

本项目是一个电影内容管理系统，提供富文本内容编辑和多媒体资源管理功能。

### 技术栈

**后端：**
- Spring Boot 3.2
- Spring Data JPA
- MySQL 8.0
- Thumbnailator (图片处理)
- JAVE2 (视频处理)
- Flexmark (Markdown解析)
- java-diff-utils (内容差异对比)

**前端：**
- Vue 3.4
- Element Plus
- WangEditor 5 (富文本编辑器)
- Vue Router
- Pinia
- Axios
- SparkMD5 (文件哈希计算)
- vuedraggable (拖拽排序)

### 功能特性

1. **富文本内容管理**
   - 支持 Markdown 和富文本编辑
   - 剧情介绍、幕后故事、获奖记录等章节管理
   - 内容版本管理，支持历史版本查看和对比
   - 内容审核流程（草稿 → 待审核 → 已通过/已拒绝）
   - 自动保存草稿功能

2. **多媒体资源管理**
   - 海报管理：支持多尺寸自动裁剪、水印添加
   - 剧照管理：批量上传、分组管理、拖拽排序
   - 预告片管理：视频上传、自动截图、异步转码

3. **文件上传服务**
   - 支持大文件分片上传
   - 断点续传功能
   - 实时进度显示
   - 文件类型验证

4. **存储策略**
   - 本地存储（默认）
   - 阿里云 OSS（可配置）
   - CDN 加速支持

### CDN 配置

如需启用 CDN 加速，在 `docker-compose.yml` 中添加环境变量：

```yaml
backend:
  environment:
    - CDN_ENABLED=true
    - CDN_DOMAIN=https://cdn.example.com
```

或在 `application.yml` 中配置：

```yaml
storage:
  cdn:
    enabled: true
    domain: https://cdn.example.com
```

### EXIF 信息处理

系统会自动处理上传图片的 EXIF 信息：
- 提取相机型号、拍摄时间、GPS 等元数据
- 根据 EXIF 方向信息自动旋转图片
- 可配置是否去除 EXIF 信息（默认去除以保护隐私）

配置项：
```yaml
image:
  strip-exif: true  # 是否去除EXIF信息
```

### 项目结构

```
movie-cms/
├── backend/                 # Spring Boot 后端
│   ├── src/
│   │   └── main/
│   │       ├── java/com/movie/cms/
│   │       │   ├── controller/    # 控制器
│   │       │   ├── service/       # 业务逻辑
│   │       │   ├── repository/    # 数据访问
│   │       │   ├── entity/        # 实体类
│   │       │   ├── dto/           # 数据传输对象
│   │       │   └── config/        # 配置类
│   │       └── resources/
│   ├── Dockerfile
│   └── pom.xml
├── frontend-admin/          # Vue3 管理后台
│   ├── src/
│   │   ├── views/          # 页面组件
│   │   ├── components/     # 通用组件
│   │   ├── api/            # API 接口
│   │   └── router/         # 路由配置
│   ├── Dockerfile
│   └── package.json
├── docker-compose.yml
├── .gitignore
└── README.md
```

### API 文档

#### 认证接口
- `POST /api/auth/login` - 用户登录
- `POST /api/auth/register` - 用户注册
- `GET /api/auth/me` - 获取当前用户信息

#### 内容管理
- `GET /api/content/list` - 获取电影内容列表
- `POST /api/content/save` - 保存内容
- `GET /api/content/{movieId}` - 获取内容
- `GET /api/content/history/{movieId}` - 获取历史版本
- `GET /api/content/version/{movieId}/{version}` - 获取指定版本
- `POST /api/content/review` - 提交审核
- `POST /api/content/review/approve` - 审核内容
- `POST /api/content/draft` - 保存草稿
- `GET /api/content/draft/{movieId}` - 获取草稿
- `GET /api/content/diff/{movieId}` - 版本对比

#### 文件上传
- `POST /api/upload/image` - 上传图片
- `POST /api/upload/video` - 上传视频
- `POST /api/upload/thumbnail` - 上传缩略图
- `POST /api/upload/batch` - 批量上传
- `POST /api/upload/chunk/init` - 初始化分片上传
- `POST /api/upload/chunk` - 上传分片
- `POST /api/upload/chunk/merge` - 合并分片

#### 媒体管理
- `GET /api/media/{movieId}/posters` - 获取海报列表
- `GET /api/media/{movieId}/stills` - 获取剧照列表
- `GET /api/media/{movieId}/trailers` - 获取预告片列表
- `GET /api/media/{movieId}/all` - 获取所有媒体文件
- `POST /api/media/poster` - 上传海报
- `DELETE /api/media/{id}` - 删除媒体文件
- `PUT /api/media/sort` - 更新排序
- `PUT /api/media/{id}/group` - 更新分组

#### 文件访问
- `GET /api/files/{type}/{date}/{filename}` - 获取文件

#### 存储管理
- `GET /api/storage/quota` - 获取存储配额
- `GET /api/storage/stats` - 获取存储统计
