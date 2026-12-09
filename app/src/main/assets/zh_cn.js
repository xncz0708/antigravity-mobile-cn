(function () {
  'use strict';

  var HOST = (window.location && window.location.hostname ? String(window.location.hostname) : '').toLowerCase();
  if (HOST !== 'antigravity.google.com' && HOST !== 'antigravity.google') {
    return;
  }

  if (window.__agyZhCnInstalled) {
    if (typeof window.__agySetZhCnEnabled === 'function' && typeof window.__AGY_ZH_CN_ENABLED__ === 'boolean') {
      window.__agySetZhCnEnabled(window.__AGY_ZH_CN_ENABLED__);
    }
    return;
  }
  window.__agyZhCnInstalled = true;

  var enabled = window.__AGY_ZH_CN_ENABLED__ !== false;
  var originalTextMap = new WeakMap();
  var originalAttrMap = new WeakMap();

  var SKIP_TAGS = {
    SCRIPT: 1,
    STYLE: 1,
    NOSCRIPT: 1,
    PRE: 1,
    CODE: 1,
    KBD: 1,
    SAMP: 1,
    VAR: 1,
    TEXTAREA: 1,
    SVG: 1,
    MATH: 1
  };

  // Exact match dictionary (case-insensitive normalized keys -> Simplified Chinese)
  var EXACT = {
    // Top bar & navigation
    'antigravity': 'Antigravity',
    'remote control': '远程控制',
    'remote agents': '云端代理',
    'new chat': '新建对话',
    'new conversation': '新建对话',
    'new session': '新建会话',
    'new task': '新建任务',
    'conversations': '会话列表',
    'sessions': '会话',
    'history': '历史记录',
    'recent': '最近使用',
    'workspaces': '工作区',
    'workspace': '工作区',
    'devices': '设备列表',
    'device': '设备',
    'hosts': '主机',
    'instances': '实例',
    'projects': '项目',
    'files': '文件',
    'terminal': '终端',
    'settings': '设置',
    'preferences': '偏好设置',
    'appearance': '外观',
    'account': '账号',
    'profile': '个人资料',
    'sign in': '登录',
    'sign out': '退出登录',
    'switch account': '切换账号',
    'help': '帮助',
    'documentation': '文档',
    'docs': '文档',
    'feedback': '反馈',
    'home': '主页',
    'back': '返回',
    'close': '关闭',
    'done': '完成',
    'save': '保存',
    'apply': '应用',
    'reset': '重置',
    'refresh': '刷新',
    'reload': '重新加载',
    'retry': '重试',
    'reconnect': '重新连接',
    'connect': '连接',
    'disconnect': '断开连接',
    'copy': '复制',
    'copied': '已复制',
    'copied!': '已复制',
    'paste': '粘贴',
    'edit': '编辑',
    'delete': '删除',
    'remove': '移除',
    'rename': '重命名',
    'archive': '归档',
    'unarchive': '取消归档',
    'pin': '置顶',
    'unpin': '取消置顶',
    'search': '搜索',
    'filter': '筛选',
    'clear': '清空',
    'download': '下载',
    'upload': '上传',
    'attach': '附加文件',
    'attach file': '附加文件',
    'add files': '添加文件',
    'share': '分享',
    'export': '导出',
    'more': '更多',
    'more options': '更多选项',
    'show more': '展开更多',
    'show less': '收起',
    'expand': '展开',
    'collapse': '折叠',
    'view diff': '查看差异',
    'hide diff': '隐藏差异',
    'changes': '变更',
    'diff': '代码差异',
    'review': '审阅',
    'open': '打开',
    'cancel': '取消',
    'confirm': '确认',
    'continue': '继续',
    'proceed': '继续执行',
    'submit': '提交',
    'send': '发送',
    'stop': '停止',
    'stop generating': '停止生成',
    'pause': '暂停',
    'resume': '恢复',

    // Approval & permission cards
    'approve': '允许',
    'allow': '允许',
    'allow once': '仅允许本次',
    'allow for this session': '本会话始终允许',
    'allow always': '始终允许',
    'always allow': '始终允许',
    'accept': '接受',
    'accept all': '全部接受',
    'accept edits': '自动接受编辑',
    'deny': '拒绝',
    'reject': '拒绝',
    'reject all': '全部拒绝',
    'decline': '拒绝',
    'skip': '跳过',
    'run': '运行',
    'run command': '运行命令',
    'execute': '执行',
    'permission required': '需要人工授权',
    'approval required': '等待审批',
    'waiting for approval': '等待审批',
    'waiting for confirmation': '等待确认',
    'waiting for input': '等待输入',
    'action required': '需要你处理',
    'review changes': '审阅改动',
    'apply changes': '应用改动',
    'discard': '放弃',
    'discard changes': '放弃改动',
    'undo': '撤销',
    'redo': '重做',

    // Status & connection
    'online': '在线',
    'offline': '离线',
    'connected': '已连接',
    'connecting': '连接中…',
    'connecting...': '连接中…',
    'reconnecting': '重连中…',
    'reconnecting...': '重连中…',
    'disconnected': '已断开',
    'instance disconnected': '桌面实例已断开',
    'thinking': '思考中…',
    'thinking...': '思考中…',
    'thought process': '思考过程',
    'planning': '规划中…',
    'plan': '执行计划',
    'implementation plan': '实施方案',
    'working': '执行中…',
    'running': '运行中…',
    'generating': '生成中…',
    'generating...': '生成中…',
    'loading': '加载中…',
    'loading...': '加载中…',
    'completed': '已完成',
    'finished': '已完成',
    'failed': '执行失败',
    'error': '错误',
    'warning': '警告',
    'idle': '空闲',
    'ready': '就绪',

    // Composer, model & voice
    'model': '模型',
    'models': '模型',
    'select model': '选择模型',
    'mode': '模式',
    'reasoning': '推理强度',
    'thinking level': '思考深度',
    'effort': '思考强度',
    'low': '低',
    'medium': '中',
    'high': '高',
    'auto': '自动',
    'default': '默认',
    'voice': '语音',
    'voice mode': '语音模式',
    'start voice': '开启语音',
    'stop voice': '停止语音',
    'listening': '正在聆听…',
    'listening...': '正在聆听…',
    'microphone': '麦克风',
    'usage': '用量',
    'quota': '配额',
    'context': '上下文',
    'compact': '压缩上下文',
    'compact conversation': '压缩当前上下文',

    // Placeholders & hints
    'ask anything...': '输入指令或问题…',
    'ask anything': '输入指令或问题…',
    'type a message...': '输入消息…',
    'type a message': '输入消息…',
    'send a message...': '发送消息…',
    'send a message': '发送消息…',
    'message antigravity...': '给 Antigravity 发指令…',
    'search conversations...': '搜索历史会话…',
    'search conversations': '搜索历史会话…',
    'no conversations yet': '暂无会话记录',
    'no active devices': '暂无在线设备',
    'select a device': '选择一台在线设备',
    'select a workspace': '选择工作区',
    'enable remote control': '启用远程控制'
  };

  var REGEX_RULES = [
    [/^Thought for (\d+(?:\.\d+)?)s$/i, '已思考 $1 秒'],
    [/^Thought for (\d+) seconds?$/i, '已思考 $1 秒'],
    [/^(\d+) files? changed$/i, '已修改 $1 个文件'],
    [/^(\d+) changes?$/i, '$1 处变更'],
    [/^(\d+) steps?$/i, '$1 个步骤'],
    [/^(\d+) tools? called$/i, '调用了 $1 个工具'],
    [/^Running (.+)\.\.\.$/i, '正在运行 $1…'],
    [/^Reading (.+)\.\.\.$/i, '正在读取 $1…'],
    [/^Editing (.+)\.\.\.$/i, '正在编辑 $1…'],
    [/^Searching (.+)\.\.\.$/i, '正在检索 $1…'],
    [/^Last active (\d+)m ago$/i, '$1 分钟前活跃'],
    [/^Last active (\d+)h ago$/i, '$1 小时前活跃'],
    [/^(\d+)m ago$/i, '$1 分钟前'],
    [/^(\d+)h ago$/i, '$1 小时前'],
    [/^(\d+)d ago$/i, '$1 天前'],
    [/^Just now$/i, '刚刚']
  ];

  function isInsideExcludedElement(el) {
    var cur = el;
    var depth = 0;
    while (cur && cur.nodeType === 1 && depth < 14) {
      if (SKIP_TAGS[cur.tagName]) return true;
      if (cur.isContentEditable) return true;
      var cls = typeof cur.className === 'string' ? cur.className : '';
      if (cls && (
        cls.indexOf('monaco-') !== -1 ||
        cls.indexOf('cm-editor') !== -1 ||
        cls.indexOf('hljs') !== -1 ||
        cls.indexOf('prism') !== -1 ||
        cls.indexOf('code-block') !== -1 ||
        cls.indexOf('diff-line') !== -1
      )) {
        return true;
      }
      if (cur.getAttribute && (cur.getAttribute('translate') === 'no' || cur.getAttribute('data-no-translate') === 'true')) {
        return true;
      }
      cur = cur.parentElement;
      depth++;
    }
    return false;
  }

  function translateString(raw) {
    if (!raw || typeof raw !== 'string') return null;
    var trimmed = raw.trim();
    if (!trimmed || trimmed.length > 96) return null;
    // Skip strings that look like paths, URLs, or already Chinese
    if (/[\u4e00-\u9fa5]/.test(trimmed)) return null;
    if (/^(?:https?:\/\/|[a-zA-Z]:\\|\/[\w.-]+\/)/.test(trimmed)) return null;

    var key = trimmed.toLowerCase();
    var hit = EXACT[key];
    if (hit) {
      return raw.replace(trimmed, hit);
    }
    for (var i = 0; i < REGEX_RULES.length; i++) {
      var rule = REGEX_RULES[i];
      if (rule[0].test(trimmed)) {
        return raw.replace(trimmed, trimmed.replace(rule[0], rule[1]));
      }
    }
    return null;
  }

  function processTextNode(node) {
    if (!node || node.nodeType !== 3) return;
    var parent = node.parentElement;
    if (!parent || isInsideExcludedElement(parent)) return;

    if (!enabled) {
      if (originalTextMap.has(node)) {
        var orig = originalTextMap.get(node);
        if (node.nodeValue !== orig) node.nodeValue = orig;
      }
      return;
    }

    var current = node.nodeValue;
    if (!current) return;
    var translated = translateString(current);
    if (translated && translated !== current) {
      if (!originalTextMap.has(node)) {
        originalTextMap.set(node, current);
      }
      node.nodeValue = translated;
    }
  }

  var ATTRS = ['placeholder', 'aria-label', 'title'];
  function processElementAttrs(el) {
    if (!el || el.nodeType !== 1) return;
    if (SKIP_TAGS[el.tagName]) return;
    for (var i = 0; i < ATTRS.length; i++) {
      var attr = ATTRS[i];
      if (!el.hasAttribute(attr)) continue;
      var val = el.getAttribute(attr);
      if (!enabled) {
        var saved = originalAttrMap.get(el);
        if (saved && saved[attr] !== undefined && val !== saved[attr]) {
          el.setAttribute(attr, saved[attr]);
        }
        continue;
      }
      var translated = translateString(val);
      if (translated && translated !== val) {
        var map = originalAttrMap.get(el);
        if (!map) {
          map = {};
          originalAttrMap.set(el, map);
        }
        if (map[attr] === undefined) {
          map[attr] = val;
        }
        el.setAttribute(attr, translated);
      }
    }
  }

  function walkSubtree(root) {
    if (!root) return;
    try {
      if (root.nodeType === 3) {
        processTextNode(root);
        return;
      }
      if (root.nodeType !== 1 && root.nodeType !== 11 && root.nodeType !== 9) return;
      if (root.nodeType === 1) {
        if (isInsideExcludedElement(root)) return;
        processElementAttrs(root);
      }
      var walker = document.createTreeWalker(
        root,
        NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT,
        null
      );
      var n = walker.nextNode();
      while (n) {
        if (n.nodeType === 3) {
          processTextNode(n);
        } else if (n.nodeType === 1) {
          processElementAttrs(n);
        }
        n = walker.nextNode();
      }
    } catch (_) {}
  }

  var pendingRoots = new Set();
  var rafScheduled = false;
  function scheduleSweep(root) {
    pendingRoots.add(root || document.body || document.documentElement);
    if (rafScheduled) return;
    rafScheduled = true;
    var run = function () {
      rafScheduled = false;
      var list = Array.from(pendingRoots);
      pendingRoots.clear();
      for (var i = 0; i < list.length; i++) {
        walkSubtree(list[i]);
      }
    };
    if (typeof window.requestAnimationFrame === 'function') {
      window.requestAnimationFrame(run);
    } else {
      setTimeout(run, 50);
    }
  }

  var observer = null;
  function startObserver() {
    if (observer || !document.documentElement) return;
    observer = new MutationObserver(function (mutations) {
      if (!enabled) return;
      for (var i = 0; i < mutations.length; i++) {
        var m = mutations[i];
        if (m.type === 'characterData' && m.target) {
          scheduleSweep(m.target);
        } else if (m.type === 'attributes' && m.target) {
          processElementAttrs(m.target);
        } else if (m.addedNodes && m.addedNodes.length) {
          for (var j = 0; j < m.addedNodes.length; j++) {
            scheduleSweep(m.addedNodes[j]);
          }
        }
      }
    });
    observer.observe(document.documentElement, {
      childList: true,
      subtree: true,
      characterData: true,
      attributes: true,
      attributeFilter: ATTRS
    });
  }

  window.__agySetZhCnEnabled = function (nextEnabled) {
    enabled = !!nextEnabled;
    window.__AGY_ZH_CN_ENABLED__ = enabled;
    walkSubtree(document.body || document.documentElement);
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () {
      startObserver();
      walkSubtree(document.body || document.documentElement);
    }, { once: true });
  } else {
    startObserver();
    walkSubtree(document.body || document.documentElement);
  }
})();
