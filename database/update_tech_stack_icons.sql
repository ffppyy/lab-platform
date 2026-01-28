-- 更新技术栈图标为 CDN URL
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/html5/html5-original.svg' WHERE name = 'HTML';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/css3/css3-original.svg' WHERE name = 'CSS';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/javascript/javascript-original.svg' WHERE name = 'JavaScript';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/typescript/typescript-original.svg' WHERE name = 'TypeScript';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/vuejs/vuejs-original.svg' WHERE name = 'Vue';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/react/react-original.svg' WHERE name = 'React';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/vitejs/vitejs-original.svg' WHERE name = 'Vite';
UPDATE tech_stack SET icon = 'https://pinia.vuejs.org/logo.svg' WHERE name = 'Pinia';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/webpack/webpack-original.svg' WHERE name = 'Webpack';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/nodejs/nodejs-original.svg' WHERE name = 'Nodejs';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/python/python-original.svg' WHERE name = 'Python';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/java/java-original.svg' WHERE name = 'Java';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/spring/spring-original.svg' WHERE name = 'Spring';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/flask/flask-original.svg' WHERE name = 'Flask';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/mysql/mysql-original.svg' WHERE name = 'MySQL';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/redis/redis-original.svg' WHERE name = 'Redis';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/github/github-original.svg' WHERE name = 'Git';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/docker/docker-original.svg' WHERE name = 'Docker';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/photoshop/photoshop-plain.svg' WHERE name = 'PS';
UPDATE tech_stack SET icon = 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/illustrator/illustrator-plain.svg' WHERE name = 'Ai';

-- 添加更多常用技术栈
INSERT INTO `tech_stack` (`user_id`, `name`, `icon`, `background`, `category`, `proficiency`, `sort_order`, `is_show`) VALUES
(1, 'Element Plus', 'https://element-plus.org/images/element-plus-logo-small.svg', '#409eff', 'frontend', 85, 21, 1),
(1, 'Nginx', 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/nginx/nginx-original.svg', '#009639', 'devops', 75, 22, 1),
(1, 'Linux', 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/linux/linux-original.svg', '#fcc624', 'devops', 70, 23, 1),
(1, 'SCSS', 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/sass/sass-original.svg', '#cf649a', 'frontend', 80, 24, 1),
(1, 'VS Code', 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/vscode/vscode-original.svg', '#007acc', 'tool', 90, 25, 1),
(1, 'IntelliJ IDEA', 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/intellij/intellij-original.svg', '#fe315d', 'tool', 85, 26, 1),
(1, 'npm', 'https://cdn.jsdelivr.net/gh/devicons/devicon/icons/npm/npm-original-wordmark.svg', '#cb3837', 'tool', 80, 27, 1),
(1, 'Axios', 'https://axios-http.com/assets/logo.svg', '#5a29e4', 'frontend', 85, 28, 1),
(1, 'ECharts', 'https://echarts.apache.org/zh/images/logo.png', '#aa344d', 'frontend', 75, 29, 1),
(1, 'MyBatis-Plus', 'https://baomidou.com/img/logo.svg', '#e6322e', 'backend', 80, 30, 1)
ON DUPLICATE KEY UPDATE icon = VALUES(icon);
