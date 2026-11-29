/* ============================================================
 * 萱晨 API 文档中文界面脚本（自建汉化）
 *
 * Swagger UI 5.x 已移除内置 i18n（无 translations 配置、无语言包），
 * 因此这里用 MutationObserver 对 React 渲染出的英文文案做精确替换：
 *   1) 只翻译完全匹配的整段文本，不碰接口说明与请求/响应示例值
 *   2) 监听 childList / characterData / attributes，覆盖动态展开的内容
 *   3) 跳过 code / pre / textarea，避免污染示例数据
 *
 * 与 ui.js（token 自动填）相互独立，双端共用同一份文件。
 * ============================================================ */
(function () {
  'use strict';

  var DICT = {
    // 通用控件
    'Authorize': '授权',
    'Logout': '退出登录',
    'Apply': '应用',
    'Clear': '清除',
    'Cancel': '取消',
    'Close': '关闭',
    'Remove': '移除',
    'Save': '保存',
    'Reset': '重置',
    'Download': '下载',
    'Copy': '复制',
    'Copy example': '复制示例',
    'Copy to clipboard': '复制到剪贴板',
    'Explore': '探索',
    'Search': '搜索',
    'Filter by tag name': '按标签名筛选',
    'Try it out': '调试',
    'Execute': '执行',
    'Send': '发送',
    'Send it': '发送',
    'List operations': '列出操作',
    'Expand operations': '展开操作',
    'Collapse all': '全部收起',
    'Expand all': '全部展开',
    // 区域标题
    'Responses': '响应',
    'Response body': '响应体',
    'Response headers': '响应头',
    'Response Code': '响应码',
    'Server response': '服务端响应',
    'Request URL': '请求地址',
    'Parameters': '参数',
    'Parameter name': '参数名',
    'Parameter Type': '参数类型',
    'Data Type': '数据类型',
    'Description': '说明',
    'Example Value': '示例值',
    'Schema': '模型',
    'Model': '模型',
    'Models': '数据模型',
    'Schemas': '数据模型',
    'Model Name': '模型名称',
    'Generic credentials': '通用凭证',
    'Bearer Auth': 'Bearer 认证',
    'Example': '示例',
    'Value': '值',
    'Name': '名称',
    'In': '位置',
    'Type': '类型',
    'Scheme': '协议',
    'Headers': '请求头',
    'Links': '链接',
    'Hide Response': '隐藏响应',
    'Show Response': '显示响应',
    'Available authorizations': '可用授权',
    'Authorizations': '授权信息',
    'API key': 'API 密钥',
    // 状态与提示
    'Loading...': '加载中...',
    'Fetch failed loading': '加载失败',
    'No operations defined in spec!': '规范中未定义任何操作！',
    'Try again': '重试',
    'Unable to render definition': '无法渲染接口定义',
    'Something went wrong': '出错了',
    'required': '必填',
    'optional': '可选',
    'deprecated': '已废弃',
    'Read-only': '只读'
  };

  var ATTR_DICT = {
    'Search': '搜索',
    'Filter by tag name': '按标签名筛选',
    'Try it out': '调试',
    'Execute': '执行',
    'Close': '关闭',
    'Copy': '复制',
    'Download': '下载'
  };

  // 示例数据所在的标签不翻译
  var SKIP_TAGS = { CODE: 1, PRE: 1, TEXTAREA: 1, SCRIPT: 1, STYLE: 1 };
  var ATTRS = ['placeholder', 'title', 'aria-label'];

  function translateText(node) {
    if (!node.nodeValue) return;
    var raw = node.nodeValue;
    var key = raw.trim();
    var zh = DICT[key];
    if (!zh || zh === key) return;
    var parent = node.parentElement;
    if (parent && SKIP_TAGS[parent.tagName]) return;
    var at = raw.indexOf(key);
    node.nodeValue = raw.slice(0, at) + zh + raw.slice(at + key.length);
  }

  function translateAttrs(el) {
    if (!el || el.nodeType !== 1) return;
    for (var i = 0; i < ATTRS.length; i++) {
      var attr = ATTRS[i];
      var val = el.getAttribute(attr);
      if (val && ATTR_DICT[val.trim()]) {
        el.setAttribute(attr, ATTR_DICT[val.trim()]);
      }
    }
  }

  function walk(root) {
    if (!root) return;
    if (root.nodeType === 3) {
      translateText(root);
      return;
    }
    if (root.nodeType !== 1) return;

    translateAttrs(root);
    var textWalker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null, false);
    var t;
    while ((t = textWalker.nextNode())) translateText(t);
    var elWalker = document.createTreeWalker(root, NodeFilter.SHOW_ELEMENT, null, false);
    var e;
    while ((e = elWalker.nextNode())) translateAttrs(e);
  }

  function start() {
    var root = document.getElementById('swagger-ui') || document.body;
    walk(root);

    var observer = new MutationObserver(function (records) {
      for (var i = 0; i < records.length; i++) {
        var r = records[i];
        if (r.type === 'childList') {
          for (var j = 0; j < r.addedNodes.length; j++) walk(r.addedNodes[j]);
        } else if (r.type === 'characterData') {
          translateText(r.target);
        } else if (r.type === 'attributes') {
          translateAttrs(r.target);
        }
      }
    });
    observer.observe(root, {
      childList: true,
      subtree: true,
      characterData: true,
      attributes: true,
      attributeFilter: ATTRS
    });

    // Swagger UI 在 window.onload 中初始化，load 后再兜底扫一次
    window.addEventListener('load', function () { walk(root); });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', start);
  } else {
    start();
  }
})();
