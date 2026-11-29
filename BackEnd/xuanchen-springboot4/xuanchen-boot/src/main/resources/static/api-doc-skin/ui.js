/* ============================================================
 * 萱晨 API 文档皮肤脚本 · 全套交互增强（P0/P1/P2）
 *
 * 随 swagger-ui 入口页注入（在 i18n.js 之后执行），负责：
 *   P0  登录 token 自动填入 Authorize（XC-ACCESS-TOKEN 请求头）
 *   P0  顶栏品牌区 + 环境标识 + 主题切换（读 localStorage xc-theme，与前端 8 套主题联动）
 *   P0  信息区 meta 标签 + 文档标题
 *   P1  左侧固定栏：API 分组导航（点击切换右侧规范）
 *   P1  分组接口计数徽章 + 响应码徽章
 *   P2  工具条（全部折叠 / 全部展开 / 回到顶部）+ cURL 复制 + 搜索快捷键
 *
 * 🔴 双端共用同一份，修改后同步 sb4，保持逐字一致
 * ============================================================ */
(function () {
  'use strict';

  var TOKEN_KEY = 'token';
  var HEADER_NAME = 'XC-ACCESS-TOKEN';
  var AUTH_SCHEME = 'xcAccessToken';
  var THEME_KEY = 'xc-theme';

  // 8 套主题（key 与前端 themes/index.ts 一致，切换时写回 localStorage 供前端同步）
  var THEMES = [
    { key: 'classic', name: '经典' },
    { key: 'ink', name: '水墨' },
    { key: 'inkDark', name: '墨夜' },
    { key: 'tech', name: '科技' },
    { key: 'eyeGreen', name: '护眼' },
    { key: 'purple', name: '绛紫' },
    { key: 'warm', name: '暖阳' },
    { key: 'warmDark', name: '暖夜' }
  ];

  function safeGet(key) {
    try { return localStorage.getItem(key); } catch (e) { return null; }
  }
  function safeSet(key, value) {
    try { localStorage.setItem(key, value); } catch (e) { /* 隐私模式下忽略 */ }
  }

  /* ---------------- P0：主题联动 ---------------- */
  function currentTheme() {
    var key = safeGet(THEME_KEY);
    return THEMES.some(function (t) { return t.key === key; }) ? key : 'classic';
  }
  function isDarkTheme(key) {
    return key === 'inkDark' || key === 'tech' || key === 'warmDark';
  }
  function applyTheme(key) {
    var html = document.documentElement;
    html.setAttribute('data-xc-theme', key);
    // 🔴 Swagger UI 5.34 自带 .dark-mode（272 条样式规则），必须按项目主题明暗强制同步，
    //    否则亮色主题下会残留黑底、分组标题浅灰看不清。用 xc-doc-light 标记供 CSS 兜底覆盖。
    if (isDarkTheme(key)) {
      html.classList.add('dark-mode');
      html.classList.remove('xc-doc-light');
    } else {
      html.classList.remove('dark-mode');
      html.classList.add('xc-doc-light');
    }
  }
  function themeName(key) {
    for (var i = 0; i < THEMES.length; i++) {
      if (THEMES[i].key === key) return THEMES[i].name;
    }
    return '经典';
  }
  function initTheme() {
    applyTheme(currentTheme());
    // 监听前端主题切换（同浏览器同源下 storage 事件同步）
    window.addEventListener('storage', function (e) {
      if (e.key === THEME_KEY) applyTheme(currentTheme());
    });
  }

  /* ---------------- P0：token 自动填 ---------------- */
  function fillAuthorize() {
    var token = safeGet(TOKEN_KEY);
    if (!token || !window.ui || !window.ui.authActions) return;
    var scheme = {};
    scheme[AUTH_SCHEME] = {
      name: HEADER_NAME,
      in: 'header',
      schema: { type: 'apiKey' },
      value: token
    };
    window.ui.authActions.authorize(scheme);
  }

  /* ---------------- P0：标题 / 品牌 / meta ---------------- */
  function changeTitle() {
    var title = document.querySelector('.info .title');
    if (title) {
      title.textContent = '萱晨管理系统 API 文档';
      // 避免重复注入 meta
      if (!document.querySelector('.xc-doc-meta')) {
        var meta = document.createElement('div');
        meta.className = 'xc-doc-meta';
        var labels = ['OpenAPI 3.0', '12 个分组', 'token 自动填充'];
        labels.forEach(function (text) {
          var span = document.createElement('span');
          span.textContent = text;
          meta.appendChild(span);
        });
        title.parentNode.insertBefore(meta, title.nextSibling);
      }
    }
    document.title = '萱晨管理系统 API 文档';
  }

  function envLabel() {
    var host = location.hostname;
    if (host === 'localhost' || host === '127.0.0.1' || host === '::1') return '开发环境';
    if (/-dev\.|-test\.|dev-|test-/i.test(host)) return '测试环境';
    return '生产环境';
  }

  function buildTopbarBrand() {
    var wrapper = document.querySelector('.topbar-wrapper');
    if (!wrapper || document.querySelector('.xc-doc-brand')) return;

    // 品牌区插到最前
    var brand = document.createElement('div');
    brand.className = 'xc-doc-brand';
    var logo = document.createElement('span');
    logo.className = 'xc-doc-brand-logo';
    logo.textContent = '萱';
    var name = document.createElement('span');
    name.className = 'xc-doc-brand-name';
    name.textContent = '萱晨 API 文档';
    var env = document.createElement('span');
    env.className = 'xc-doc-env';
    env.textContent = envLabel();
    brand.appendChild(logo);
    brand.appendChild(name);
    brand.appendChild(env);
    wrapper.insertBefore(brand, wrapper.firstChild);

    // 隐藏 Swagger UI 默认 logo（5.34 是 <a class="link"><svg>，无 img/alt）
    var defaultLogo = wrapper.querySelector('a.link, img[alt*="swagger"]');
    if (defaultLogo) defaultLogo.style.display = 'none';

    // 主题切换按钮放到右侧下载/分组区旁
    var download = document.querySelector('.topbar .download-url-wrapper');
    if (download && !document.querySelector('.xc-doc-theme-btn')) {
      var btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'xc-doc-theme-btn';
      btn.title = '切换主题（与管理系统同步）';
      btn.textContent = '主题 · ' + themeName(currentTheme());
      btn.addEventListener('click', function () {
        var i = currentTheme();
        var idx = 0;
        for (var n = 0; n < THEMES.length; n++) {
          if (THEMES[n].key === i) { idx = n; break; }
        }
        var next = THEMES[(idx + 1) % THEMES.length];
        safeSet(THEME_KEY, next.key);
        applyTheme(next.key);
        btn.textContent = '主题 · ' + next.name;
      });
      download.appendChild(btn);
    }
  }

  /* ---------------- P1：左侧 API 分组 + 接口计数 ----------------
   * 左侧只显示 springdoc 分组（点击切换右侧规范），不再显示接口标签目录。
   * 计数徽章仍打在右侧 h3.opblock-tag 上：Swagger UI 5.34 用虚拟列表，
   * 计数从 OpenAPI 规范异步统计（不依赖 DOM 渲染）。
   * --------------------------------------------------------------- */
  var tagCounts = {};   // data-tag -> 接口数
  var lastTagKey = '';  // 标签序列签名，不变则不重建目录（防 observer 自触发）
  var apiGroups = [];   // swagger-config.urls：springdoc 的 12 个分组
  var activeGroupUrl = '';

  /* ---------------- 左侧 API 分组导航 ----------------
   * springdoc 把分组放在顶栏原生下拉里；这里读取同一份 /v3/api-docs/swagger-config
   * 的 urls，渲染到左侧固定栏。点击时复用 Swagger UI 顶栏下拉的 change 流程，
   * 保证规范切换、虚拟列表重建、Authorize 状态都走原生逻辑。
   * ------------------------------------------------- */
  function loadGroups() {
    if (typeof fetch !== 'function') return;
    fetch('/v3/api-docs/swagger-config').then(function (r) { return r.json(); }).then(function (cfg) {
      var urls = cfg.urls || [];
      if (!urls.length) urls = [{ name: '全部接口', url: '/v3/api-docs' }];
      apiGroups = urls;
      var sel = document.querySelector('.download-url-wrapper select');
      activeGroupUrl = (sel && sel.value) || activeGroupUrl || urls[0].url;
      renderGroups();
    }).catch(function () {
      // 分组加载失败时仍保留静态兜底，不影响文档主体
      if (!apiGroups.length) apiGroups = [{ name: '全部接口', url: '/v3/api-docs' }];
      renderGroups();
    });
  }

  function renderGroups() {
    var box = document.getElementById('xc-doc-groups');
    if (!box) return;
    if (box.getAttribute('data-count') === String(apiGroups.length)) {
      updateGroupActive();
      return;
    }
    box.innerHTML = '';
    box.setAttribute('data-count', String(apiGroups.length));
    apiGroups.forEach(function (g) {
      var btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'xc-group-link';
      btn.textContent = g.name || g.url;
      btn.title = g.url;
      btn.setAttribute('data-xc-url', g.url);
      btn.addEventListener('click', function () { switchGroup(g.url); });
      box.appendChild(btn);
    });
    updateGroupActive();
  }

  function updateGroupActive() {
    var sel = document.querySelector('.download-url-wrapper select');
    if (sel && sel.value && sel.value !== activeGroupUrl) activeGroupUrl = sel.value;
    var links = document.querySelectorAll('#xc-doc-groups .xc-group-link');
    for (var i = 0; i < links.length; i++) {
      var on = links[i].getAttribute('data-xc-url') === activeGroupUrl;
      if (on) links[i].classList.add('xc-nav-active');
      else links[i].classList.remove('xc-nav-active');
    }
  }

  function switchGroup(url) {
    if (!url) return;
    activeGroupUrl = url;
    updateGroupActive();
    tagCounts = {};
    lastTagKey = '';
    // 顶部下拉是 Swagger UI 的受控组件：用原型 setter 绕过 React 的 value 跟踪，
    // 再派发原生 change，让 Swagger UI 自己下载并渲染新规范。
    var sel = document.querySelector('.download-url-wrapper select');
    if (sel) {
      try {
        var setter = Object.getOwnPropertyDescriptor(window.HTMLSelectElement.prototype, 'value').set;
        setter.call(sel, url);
      } catch (e) {
        sel.value = url;
      }
      sel.dispatchEvent(new Event('change', { bubbles: true }));
    } else if (window.ui && window.ui.specActions && window.ui.specActions.updateUrl) {
      window.ui.specActions.updateUrl(url);
    }
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  function collectTags() {
    return Array.prototype.slice.call(document.querySelectorAll('.opblock-tag'));
  }
  function tagKey(tags) {
    return tags.map(function (t) { return t.getAttribute('data-tag') || t.id; }).join('|');
  }

  // 从当前 OpenAPI 规范统计每个 tag 的接口数（准确且不受虚拟列表影响）
  function loadTagCounts() {
    if (typeof fetch !== 'function') return;
    fetch('/v3/api-docs/swagger-config').then(function (r) { return r.json(); }).then(function (cfg) {
      var sel = document.querySelector('.download-url-wrapper select');
      var url = (sel && sel.value) || (cfg.urls && cfg.urls[0] && cfg.urls[0].url);
      if (!url) return;
      return fetch(url).then(function (r) { return r.json(); }).then(function (spec) {
        var methods = ['get', 'post', 'put', 'delete', 'patch', 'options', 'head'];
        var counts = {};
        var paths = spec.paths || {};
        Object.keys(paths).forEach(function (path) {
          methods.forEach(function (m) {
            var op = paths[path][m];
            if (op && op.tags) {
              op.tags.forEach(function (t) { counts[t] = (counts[t] || 0) + 1; });
            }
          });
        });
        tagCounts = counts;
        renderTagCounts();
      });
    }).catch(function () { /* 计数失败不影响目录主体 */ });
  }

  function renderTagCounts() {
    var tags = collectTags();
    tags.forEach(function (tag) {
      var name = tag.getAttribute('data-tag');
      var count = tagCounts[name];
      if (!count) return;
      var existing = tag.querySelector('.xc-tag-count');
      if (existing) { existing.textContent = count + ' 个接口'; return; }
      var badge = document.createElement('span');
      badge.className = 'xc-tag-count';
      badge.textContent = count + ' 个接口';
      tag.appendChild(badge);
    });
  }

  function ensureSidebar() {
    var nav = document.getElementById('xc-doc-nav');
    if (!nav) {
      nav = document.createElement('aside');
      nav.id = 'xc-doc-nav';
      // 侧栏只放 API 分组；接口标签目录按用户要求不再展示
      nav.innerHTML = '<div class="xc-nav-title">API 分组</div><div id="xc-doc-groups"></div>';
      document.body.appendChild(nav);
      document.body.classList.add('xc-doc-with-nav');
      lastTagKey = '';
      renderGroups();
    }
    return nav;
  }

  function buildNavAndCounts() {
    // 侧栏只保留 API 分组；接口数量徽章仍打在右侧的 opblock-tag 上
    ensureSidebar();
    renderTagCounts();
    return true;
  }

  /* ---------------- P1：接口标签 / 路径中文说明 ----------------
   * 项目 Controller 无 OpenAPI 注解，springdoc 直接用类名生成标签（md-dept-controller），
   * 接口路径也只有英文。这里用词库按规则翻译：
   *   - 标签名 a.nostyle：md-dept-controller → 主数据·部门
   *   - 路径说明 .opblock-summary-description：/masterdata/dept/delete → 删除部门
   * 🔴 只改显示文本，不改 data-tag / href / URL，搜索与调试不受影响；
   *    Swagger UI 5.34 虚拟列表重建 DOM，故挂到 observer 里每次重翻。
   * --------------------------------------------------------------- */
  var WORD_ZH = {
    // 模块前缀
    ai: 'AI', api: '接口', auth: '认证', bpm: '流程', file: '文件', gen: '代码生成',
    generator: '代码生成', md: '主数据', open: '公开', rpt: '报表', sys: '系统', vis: '大屏',
    // 实体
    account: '账号', admin: '管理', audit: '审计', cache: '缓存', chat: '对话',
    collect: '采集', collaborator: '协作者', common: '通用', config: '配置',
    consumer: '消费者', dashboard: '仪表盘', dataset: '数据集', definition: '定义',
    dept: '部门', diagram: '图表', dict: '字典', directory: '目录', doc: '文档',
    document: '文档', edit: '编辑', export: '导出', feedback: '反馈', form: '表单',
    gantt: '甘特图', handler: '处理器', health: '健康', info: '信息', ingest: '接入',
    instance: '实例', invoke: '调用', job: '定时任务', kb: '知识库', login: '登录',
    log: '日志', manage: '管理', menu: '菜单', metric: '指标', mindmap: '思维导图',
    mine: '我的', monitor: '监控', notice: '通知', office: '在线办公', online: '在线',
    operation: '操作', option: '选项', person: '人员', plan: '计划', point: '点位',
    post: '岗位', profile: '配置', prompt: '提示词', quota: '配额', record: '记录',
    report: '报表', role: '角色', screen: '大屏', search: '搜索', server: '服务器',
    session: '会话', share: '分享', shortcut: '快捷入口', snapshot: '快照',
    stats: '统计', table: '数据表', task: '任务', template: '模板', todo: '待办',
    user: '用户', node: '节点', rule: '规则', code: '代码', profile: '配置',
    model: '模型', message: '消息', assign: '分配', ing: '接入', server: '服务器',
    // 动作
    add: '新增', batch: '批量', cancel: '取消', change: '修改', check: '检查',
    copy: '复制', create: '创建', delete: '删除', detail: '详情', download: '下载',
    execute: '执行', get: '查询', link: '关联', list: '列表', move: '移动',
    query: '查询', reset: '重置', revert: '恢复', run: '执行', save: '保存',
    select: '选择', selected: '选中', child: '子级', start: '启动', status: '状态',
    stop: '停止', tree: '树形', update: '更新', upload: '上传', apply: '应用',
    clear: '清除', validate: '校验', recyclebin: '回收站', page: '分页', import: '导入'
  };
  var ACTION_ZH = {
    '新增': 1, '创建': 1, '修改': 1, '删除': 1, '查询': 1, '详情': 1, '导出': 1,
    '导入': 1, '分配': 1, '取消': 1, '恢复': 1, '校验': 1, '下载': 1, '上传': 1,
    '执行': 1, '保存': 1, '复制': 1, '移动': 1, '启动': 1, '停止': 1, '重置': 1,
    '清除': 1, '应用': 1, '选择': 1, '关联': 1, '统计': 1, '搜索': 1, '检查': 1,
    '分配': 1, '接入': 1
  };

  function splitWords(s) {
    return String(s || '').replace(/([a-z0-9])([A-Z])/g, '$1 $2').split(/[\s\-_]+/);
  }
  function translateToken(token) {
    var key = token.toLowerCase();
    return WORD_ZH[key] || null;
  }
  function tagChinese(tag) {
    var tokens = splitWords(tag);
    if (tokens.length && tokens[tokens.length - 1].toLowerCase() === 'controller') tokens.pop();
    var out = [];
    tokens.forEach(function (tk) {
      var zh = translateToken(tk);
      if (zh && out.indexOf(zh) < 0) out.push(zh);
    });
    return out.length ? out.join('·') : tag;
  }
  function pathChinese(path) {
    var parts = String(path || '').split('/').filter(function (p) {
      return p && p.charAt(0) !== '{';
    });
    // 第一段是模块前缀（标签名已体现），说明里省略，避免"删除主数据部门"这类冗余
    if (parts.length > 1) parts.shift();
    var words = [];
    parts.forEach(function (part) {
      splitWords(part).forEach(function (tk) {
        var zh = translateToken(tk);
        if (!zh) return;
        // 同词连续去重（getDeptTree → 查询 + 部门 + 树形，不会重复"部门"）
        if (words.length && words[words.length - 1] === zh) return;
        words.push(zh);
      });
    });
    if (!words.length) return '';
    // 动作词提到最前：部门 + 删除 → 删除部门
    var last = words[words.length - 1];
    if (ACTION_ZH[last] && words.length > 1) words.unshift(words.pop());
    return words.join('');
  }

  function decorateApiI18n() {
    // 1) 标签名：只改 a.nostyle 的显示文本，data-tag 保持不变（搜索/过滤走 data-tag）
    var tagLinks = document.querySelectorAll('.opblock-tag > a.nostyle');
    for (var i = 0; i < tagLinks.length; i++) {
      var a = tagLinks[i];
      if (a.getAttribute('data-xc-zh')) continue;
      var name = (a.textContent || '').trim();
      var zh = tagChinese(name);
      if (zh === name) continue;
      a.textContent = zh;
      a.setAttribute('data-xc-zh', name);
      a.title = name;
    }
    // 2) 路径说明：写入原生空的 .opblock-summary-description，路径 URL 本体不动。
    //    DELETE /ai/session/{id} 这类路径里没有动作词，用 HTTP 方法补出"删除会话"。
    var METHOD_PREFIX = {
      post: '新增', put: '修改', patch: '修改', delete: '删除'
    };
    var paths = document.querySelectorAll('.opblock-summary-path');
    for (var j = 0; j < paths.length; j++) {
      var p = paths[j];
      var wrap = p.parentElement;
      if (!wrap) continue;
      var desc = wrap.querySelector('.opblock-summary-description');
      if (!desc || desc.getAttribute('data-xc-zh')) continue;
      var zhDesc = pathChinese((p.textContent || '').trim());
      var op = p.closest('.opblock');
      var method = op ? (op.getAttribute('class').match(/opblock-(\w+)/) || [])[1] : '';
      var prefix = METHOD_PREFIX[method];
      // 路径无动作词（如 /ai/session/{id}）时按方法补动作；已有动作则不重复
      // 🔴 ACTION_ZH 的 key 是双字词，必须取前两字判断，否则"删除…"会被误判为无动作
      var actionKeys = Object.keys(ACTION_ZH);
      var hasAction = false;
      for (var a = 0; a < actionKeys.length; a++) {
        if (zhDesc.indexOf(actionKeys[a]) === 0) { hasAction = true; break; }
      }
      if (prefix && zhDesc && !hasAction) zhDesc = prefix + zhDesc;
      if (!zhDesc) continue;
      desc.textContent = zhDesc;
      desc.setAttribute('data-xc-zh', '1');
    }
  }

  /* ---------------- P1：响应码徽章 ---------------- */
  function decorateStatusCodes() {
    var codes = document.querySelectorAll('.response-col_status .response-col_status__label, .responses-table .response-col_status');
    for (var i = 0; i < codes.length; i++) {
      var el = codes[i];
      if (el.querySelector('.xc-status-badge')) continue;
      var text = (el.textContent || '').trim();
      var m = /^(\d{3})/.exec(text);
      if (!m) continue;
      var code = m[1];
      var cls = code.charAt(0) === '2' ? 'status-2xx'
        : code.charAt(0) === '4' ? 'status-4xx'
        : code.charAt(0) === '5' ? 'status-5xx' : 'status-2xx';
      var span = document.createElement('span');
      span.className = 'xc-status-badge ' + cls;
      span.textContent = text;
      el.textContent = '';
      el.appendChild(span);
    }
  }

  /* ---------------- 🔴 语义色强制（内联 important，压住 Swagger 5.34 dark-mode） ----------------
   * Swagger UI 5.34 自带 272 条 html.dark-mode 规则（如 .topbar{background:#2a2e30}、
   * .opblock-get .opblock-summary-method{background:#55a1ff}、.response-col_status{color:#e4e6e6}），
   * 选择器权重高于普通皮肤规则，导致方法徽章/响应码在暗色主题下退化为白字无底色。
   * 这里用 element.style.setProperty(..., 'important') 内联强制，优先级高于任何外部 CSS。
   * ------------------------------------------------------------------------------- */
  var METHOD_COLORS = {
    get: '#1677ff', post: '#16a34a', put: '#d97706', delete: '#dc2626',
    patch: '#7c3aed', options: '#0891b2', head: '#0891b2', query: '#9d408a', custom: '#86751f'
  };
  function cssVar(name) {
    try { return getComputedStyle(document.documentElement).getPropertyValue(name).trim(); }
    catch (e) { return ''; }
  }

  function forceSemanticColors() {
    // 1) 顶栏：强制主题主色（暗色主题下 Swagger 原生 #2a2e30 会盖掉皮肤）
    var topbar = document.querySelector('.topbar');
    if (topbar) {
      var primary = cssVar('--xc-doc-primary');
      if (primary) topbar.style.setProperty('background', primary, 'important');
    }

    // 2) 方法徽章：按 opblock-* class 上语义色胶囊
    var ops = document.querySelectorAll('.opblock');
    for (var i = 0; i < ops.length; i++) {
      var op = ops[i];
      for (var method in METHOD_COLORS) {
        if (!op.classList.contains('opblock-' + method)) continue;
        var badge = op.querySelector('.opblock-summary-method');
        if (badge) {
          badge.style.setProperty('background', METHOD_COLORS[method], 'important');
          badge.style.setProperty('color', '#fff', 'important');
          badge.style.setProperty('text-shadow', 'none', 'important');
          badge.style.setProperty('border-radius', '999px', 'important');
          badge.style.setProperty('min-width', '56px', 'important');
          badge.style.setProperty('padding', '4px 0', 'important');
        }
        break;
      }
    }

    // 3) 响应码徽章：用文本节点遍历，找承载 "200 成功" / "401 未授权" / "500 错误" 的最小元素。
    //    不依赖具体 class（Swagger 5.34 折叠摘要行与展开响应表结构不同），且跳过示例代码块。
    var dark = isDarkTheme(currentTheme());
    var statusStyles = {
      '2': { bg: dark ? 'rgba(74,222,128,.16)' : 'rgba(22,163,74,.12)', fg: dark ? '#4ade80' : '#16a34a' },
      '4': { bg: dark ? 'rgba(251,191,36,.16)' : 'rgba(217,119,6,.12)', fg: dark ? '#fbbf24' : '#d97706' },
      '5': { bg: dark ? 'rgba(248,113,113,.16)' : 'rgba(220,38,38,.12)', fg: dark ? '#f87171' : '#dc2626' }
    };
    var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
    var node;
    while ((node = walker.nextNode())) {
      var raw = (node.nodeValue || '').trim();
      var m = /^(\d{3})\s+\S/.exec(raw);
      if (!m) continue;
      var p = node.parentElement;
      if (!p || SKIP_CODE(p)) continue;
      if (p.classList && p.classList.contains('xc-status-badge')) continue;
      // 若父元素的某个子元素自身也承载完整响应码，则交给更内层的元素上色
      var skip = false;
      for (var c = 0; c < p.children.length; c++) {
        if (/^\d{3}\s+\S/.test((p.children[c].textContent || '').trim())) { skip = true; break; }
      }
      if (skip) continue;
      var style = statusStyles[m[1].charAt(0)];
      if (!style) continue;
      p.style.setProperty('display', 'inline-block', 'important');
      p.style.setProperty('padding', '2px 10px', 'important');
      p.style.setProperty('border-radius', '999px', 'important');
      p.style.setProperty('background', style.bg, 'important');
      p.style.setProperty('color', style.fg, 'important');
      p.style.setProperty('font-weight', '600', 'important');
      p.style.setProperty('font-size', '12px', 'important');
      if (p.classList) p.classList.add('xc-status-badge');
    }
  }
  function SKIP_CODE(el) {
    while (el && el !== document.body) {
      var tag = el.tagName;
      if (tag === 'CODE' || tag === 'PRE' || tag === 'TEXTAREA') return true;
      el = el.parentElement;
    }
    return false;
  }

  /* ---------------- P2：工具条 ---------------- */
  function buildTools() {
    if (document.getElementById('xc-doc-tools')) return;
    var tools = document.createElement('div');
    tools.id = 'xc-doc-tools';

    var collapse = document.createElement('button');
    collapse.type = 'button';
    collapse.textContent = '⌃';
    collapse.title = '全部折叠';
    collapse.addEventListener('click', function () {
      var open = document.querySelectorAll('.opblock.is-open .opblock-summary');
      for (var i = 0; i < open.length; i++) open[i].click();
    });

    var expand = document.createElement('button');
    expand.type = 'button';
    expand.textContent = '⌄';
    expand.title = '全部展开';
    expand.addEventListener('click', function () {
      var closed = document.querySelectorAll('.opblock:not(.is-open) .opblock-summary');
      // 限量展开，避免一次渲染上千接口卡顿
      var limit = Math.min(closed.length, 300);
      for (var i = 0; i < limit; i++) closed[i].click();
    });

    var top = document.createElement('button');
    top.type = 'button';
    top.textContent = '↑';
    top.title = '回到顶部';
    top.addEventListener('click', function () {
      window.scrollTo({ top: 0, behavior: 'smooth' });
    });

    tools.appendChild(collapse);
    tools.appendChild(expand);
    tools.appendChild(top);
    document.body.appendChild(tools);
  }

  /* ---------------- P2：cURL 复制 ---------------- */
  function addCopyButtons() {
    var blocks = document.querySelectorAll('.curl-command, .request.curl');
    for (var i = 0; i < blocks.length; i++) {
      var block = blocks[i];
      if (block.querySelector('.xc-copy-btn')) continue;
      var pre = block.querySelector('pre');
      if (!pre) continue;
      var btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'xc-copy-btn';
      btn.textContent = '复制';
      btn.addEventListener('click', function (e) {
        e.preventDefault();
        var text = pre.textContent || '';
        var done = function () {
          this.textContent = '已复制';
          var self = this;
          setTimeout(function () { self.textContent = '复制'; }, 1500);
        };
        if (navigator.clipboard && navigator.clipboard.writeText) {
          navigator.clipboard.writeText(text).then(done.bind(this));
        } else {
          var ta = document.createElement('textarea');
          ta.value = text;
          document.body.appendChild(ta);
          ta.select();
          try { document.execCommand('copy'); done.call(this); } catch (err) { /* 忽略 */ }
          document.body.removeChild(ta);
        }
      });
      block.appendChild(btn);
    }
  }

  /* ---------------- P2：搜索快捷键 ---------------- */
  function bindSearchShortcut() {
    document.addEventListener('keydown', function (e) {
      if (e.key !== '/' || e.ctrlKey || e.metaKey || e.altKey) return;
      var tag = (e.target && e.target.tagName) || '';
      if (tag === 'INPUT' || tag === 'TEXTAREA') return;
      var input = document.querySelector('.filter-container input') ||
        document.querySelector('input[placeholder]');
      if (input) { e.preventDefault(); input.focus(); }
    });
  }

  /* ---------------- 初始化 ---------------- */
  initTheme();
  bindSearchShortcut();

  // Swagger UI 在 window.onload 中初始化，这里排队在其后执行
  window.addEventListener('load', function () {
    var retry = 0;
    var timer = setInterval(function () {
      if (window.ui && window.ui.authActions) {
        clearInterval(timer);
        fillAuthorize();
        changeTitle();
        buildTopbarBrand();
        buildTools();
        buildNavAndCounts();
        loadGroups();
        loadTagCounts();
        decorateApiI18n();
        decorateStatusCodes();
        forceSemanticColors();
        addCopyButtons();
        // 顶部下拉 / 左侧分组切换后同步高亮并重新统计标签计数
        var sel = document.querySelector('.download-url-wrapper select');
        if (sel) sel.addEventListener('change', function () {
          tagCounts = {};
          lastTagKey = '';
          updateGroupActive();
          loadTagCounts();
        });
        // 规范/分组切换后 DOM 重建，补丁需要重打。
        // 🔴 执行补丁时先断开 observer，避免补丁自身的 DOM 改动再次触发回调形成死循环。
        var observer = new MutationObserver(function () {
          observer.disconnect();
          try {
            // Swagger UI 自身的 dark-mode-toggle 脚本可能重新加回 dark-mode class，
            // 每次 DOM 变动都按项目主题强制同步一次，保证亮色主题不被重新染黑
            applyTheme(currentTheme());
            changeTitle();
            buildTopbarBrand();
            buildNavAndCounts();
            updateGroupActive();
            decorateApiI18n();
            decorateStatusCodes();
            forceSemanticColors();
            addCopyButtons();
          } finally {
            var root = document.getElementById('swagger-ui') || document.body;
            observer.observe(root, { childList: true, subtree: true });
          }
        });
        var root = document.getElementById('swagger-ui') || document.body;
        observer.observe(root, { childList: true, subtree: true });
      } else if (++retry > 30) {
        clearInterval(timer);
      }
    }, 200);
  });
})();
