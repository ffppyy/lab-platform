// @ts-ignore
import VMdPreview from '@kangc/v-md-editor/lib/preview';
import '@kangc/v-md-editor/lib/style/preview.css';

// GitHub风格
// @ts-ignore
import githubTheme from '@kangc/v-md-editor/lib/theme/github.js';
import '@kangc/v-md-editor/lib/theme/style/github.css';

// highlightjs
import hljs from 'highlight.js';

// 自定义 markdown-it 配置，允许外部图片
VMdPreview.use(githubTheme, {
    Hljs: hljs,
    codeHighlightExtensionMap: {
        vue: 'html',
    },
    extend(md: any) {
        // 修改图片渲染规则，添加 referrerpolicy 和 loading 属性
        const defaultRender = md.renderer.rules.image || function(tokens: any, idx: any, options: any, env: any, self: any) {
            return self.renderToken(tokens, idx, options);
        };

        md.renderer.rules.image = function(tokens: any, idx: any, options: any, env: any, self: any) {
            const token = tokens[idx];
            // 添加 referrerpolicy 属性以支持外部图片
            token.attrSet('referrerpolicy', 'no-referrer');
            // 添加懒加载
            token.attrSet('loading', 'lazy');
            return defaultRender(tokens, idx, options, env, self);
        };
    },
});

export default VMdPreview;