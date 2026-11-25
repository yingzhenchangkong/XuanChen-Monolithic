/**
 * Markdown 安全渲染器（懒加载单例）。
 * 文件中心列表与通用预览弹窗共用同一份实现，避免重复维护 XSS 防护与代码高亮配置。
 * markdown-it + highlight.js 体积较大，首次渲染 Markdown 时才动态加载。
 */

let rendererPromise: Promise<(src: string) => string> | null = null;

/** 支持的 Markdown 扩展名 */
export const MD_EXTS = ['md', 'markdown'];

export const getMarkdownRenderer = (): Promise<(src: string) => string> => {
  rendererPromise ??= (async () => {
    const [{ default: MarkdownIt }, { default: hljs }] = await Promise.all([
      import('markdown-it'),
      import('highlight.js/lib/common'),
    ]);
    await import('highlight.js/styles/github.css');
    // 独立 escape（不引用 md.utils：在 md 自身初始化器里引用 md 会造成循环推断，
    // vue-tsc 会把 md 推断成 any 并连锁报 TS7022/TS7006）
    const escapeHtml = (s: string) =>
      s.replace(/[&<>"']/g, (c) =>
        ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c] as string,
      );
    const md = new MarkdownIt({
      // html:false：内嵌 HTML 一律转义展示（防 XSS）；linkify 自动把裸 URL 变链接，
      // markdown-it 内置对 javascript: 等危险协议的校验
      html: false,
      linkify: true,
      breaks: false,
      highlight: (str, lang) => {
        if (lang && hljs.getLanguage(lang)) {
          try {
            return `<pre class="hljs"><code>${hljs.highlight(str, { language: lang, ignoreIllegals: true }).value}</code></pre>`;
          } catch {
            // 语言解析异常时退回纯文本展示
          }
        }
        return `<pre class="hljs"><code>${escapeHtml(str)}</code></pre>`;
      },
    });
    // 外链新窗口打开并断开 opener（防 Tab-nabbing）
    const fallbackLinkOpen: import('markdown-it').RendererRule = (tokens, idx, opts, _env, self) =>
      self.renderToken(tokens, idx, opts);
    const defaultLinkOpen = md.renderer.rules.link_open ?? fallbackLinkOpen;
    md.renderer.rules.link_open = (tokens, idx, opts, env, self) => {
      tokens[idx].attrSet('target', '_blank');
      tokens[idx].attrSet('rel', 'noopener noreferrer');
      return defaultLinkOpen(tokens, idx, opts, env, self);
    };
    return (src: string) => md.render(src);
  })();
  return rendererPromise;
};
