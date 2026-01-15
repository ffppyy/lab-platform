# 实验室协作平台

一个面向学术实验室团队的综合性协作平台，通过创新的"星际导师制"空间系统，结合知识管理、匿名交流、情感关怀等功能。

## 技术栈

### 后端
- Spring Boot 2.7+
- MyBatis-Plus
- MySQL 8.0
- Spring Security + JWT
- Swagger/Knife4j

### 前端
- Vue 3 + Vite
- Element Plus
- Pinia
- Vue Router
- GSAP (动画)
- Axios

## 快速开始

### 环境要求
- JDK 8 或 11
- Node.js 16+
- MySQL 8.0+
- Maven 3.6+

### 1. 克隆项目
```bash
git clone <repository-url>
cd lab-platform
```

### 2. 初始化数据库
```bash
# 创建数据库
mysql -u root -p
CREATE DATABASE lab_platform CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

# 导入SQL脚本
mysql -u root -p lab_platform < database/schema.sql
mysql -u root -p lab_platform < database/data.sql
```

### 3. 启动后端
```bash
cd backend
mvn clean install
mvn spring-boot:run
```

后端服务将在 http://localhost:8080 启动

### 4. 启动前端
```bash
cd frontend
npm install
npm run dev
```

前端服务将在 http://localhost:5173 启动

### 5. 使用Docker启动
```bash
docker-compose up -d
```

## 默认账号

- 管理员账号：admin / admin123
- 测试导师：mentor / mentor123
- 测试学生：student / student123

## 项目结构

```
lab-platform/
├── backend/                 # Spring Boot后端
│   ├── src/
│   │   └── main/
│   │       ├── java/com/lab/
│   │       │   ├── config/     # 配置类
│   │       │   ├── controller/ # 控制器
│   │       │   ├── entity/     # 实体类
│   │       │   ├── mapper/     # MyBatis Mapper
│   │       │   ├── service/    # 服务层
│   │       │   ├── dto/        # 数据传输对象
│   │       │   ├── vo/         # 视图对象
│   │       │   ├── common/     # 公共类
│   │       │   └── LabApplication.java
│   │       └── resources/
│   │           ├── application.yml
│   │           └── mapper/     # MyBatis XML
│   └── pom.xml
│
├── frontend/                # Vue3前端
│   ├── src/
│   │   ├── api/             # API接口
│   │   ├── assets/          # 静态资源
│   │   ├── components/      # 公共组件
│   │   ├── views/           # 页面
│   │   ├── router/          # 路由
│   │   ├── store/           # Pinia状态管理
│   │   ├── utils/           # 工具函数
│   │   ├── App.vue
│   │   └── main.js
│   ├── package.json
│   └── vite.config.js
│
├── database/                # 数据库脚本
│   ├── schema.sql           # 表结构
│   └── data.sql             # 初始数据
│
├── docker-compose.yml       # Docker编排
└── README.md
```

## 核心功能

### 1. 星际导师制个人空间系统
- 星系总览：2D/2.5D星球动画展示团队结构
- 导师星球：导师信息卡片 + 学生卫星环
- 学生个人主页：语录、成长轨迹

### 2. 知识库/资源中心
- Markdown文档编辑
- 分类管理
- 全文搜索
- 评论互动

### 3. 匿名树洞
- 真匿名发布（提问/吐槽/建议）
- 投票互动
- 举报机制

### 4. 生日祝福系统
- 生日信息管理
- 自动提醒
- 祝福留言墙

### 5. 实验室"时刻"/动态墙
- 发布动态（文字+图片）
- 话题聚合
- 点赞评论
- 个人动态页

### 6. 论文/成果展示墙
- 论文录入
- 网格/列表视图
- 作者关联

## API文档

后端启动后访问：http://localhost:8080/doc.html

## 开发规范

### 后端
- RESTful API设计
- 统一返回格式
- 异常处理
- 日志记录

### 前端
- 组件化开发
- 统一代码风格
- 响应式设计
- 性能优化

## 部署

### 生产环境配置
1. 修改 `backend/src/main/resources/application-prod.yml`
2. 修改 `frontend/.env.production`
3. 构建前端：`npm run build`
4. 构建后端：`mvn clean package`
5. 使用Docker Compose部署

## 许可证

MIT License

## 联系方式

如有问题，请联系开发团队。
