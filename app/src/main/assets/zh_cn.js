(function () {
  'use strict';

  var HOST = (window.location && window.location.hostname ? String(window.location.hostname) : '').toLowerCase();
  if (HOST !== 'antigravity.google.com' && HOST !== 'antigravity.google' && !HOST.endsWith('.antigravity.google.com')) {
    return;
  }

  function readBridgeEnabled() {
    try {
      if (window.AntigravityBridge && typeof window.AntigravityBridge.isChineseUiEnabled === 'function') {
        return !!window.AntigravityBridge.isChineseUiEnabled();
      }
    } catch (_) {}
    return true;
  }

  function resolveDesiredEnabled() {
    if (typeof window.__AGY_ZH_CN_ENABLED__ === 'boolean') {
      return window.__AGY_ZH_CN_ENABLED__;
    }
    return readBridgeEnabled();
  }

  if (window.__agyZhCnInstalled) {
    if (typeof window.__agySetZhCnEnabled === 'function') {
      window.__agySetZhCnEnabled(resolveDesiredEnabled());
    } else if (typeof window.__agyRescanZhCn === 'function') {
      window.__agyRescanZhCn();
    }
    return;
  }
  window.__agyZhCnInstalled = true;

  var enabled = resolveDesiredEnabled();
  var originalTextMap = new WeakMap();
  var originalAttrMap = new WeakMap();
  var observedRoots = new WeakSet();
  var boundIframes = new WeakSet();
  var hostToShadowMap = new WeakMap();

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
    // Top bar, brand & portal navigation
    'antigravity': 'Antigravity',
    'antigravity remote': 'Antigravity 远程控制台',
    'remote control': '远程控制',
    'remote agents': '云端代理',
    'remote instances': '远程实例',
    'new chat': '新建对话',
    'new conversation': '新建对话',
    'start a new chat': '开始新对话',
    'start a new conversation': '开始新对话',
    'new session': '新建会话',
    'new task': '新建任务',
    'new agent': '新建代理',
    'chats': '对话',
    'conversations': '会话列表',
    'sessions': '会话',
    'all sessions': '全部会话',
    'recent sessions': '最近会话',
    'history': '历史记录',
    'recent': '最近使用',
    'workspaces': '工作区',
    'workspace': '工作区',
    'switch workspace': '切换工作区',
    'open workspace': '打开工作区',
    'no open workspace': '未打开工作区',
    'devices': '设备列表',
    'device': '设备',
    'hosts': '主机',
    'instances': '实例',
    'desktop instances': '桌面实例',
    'projects': '项目',
    'files': '文件',
    'terminal': '终端',
    'browser': '浏览器',
    'artifacts': '产出文档',
    'walkthrough': '流程说明',
    'task list': '任务清单',
    'inbox': '收件箱',
    'manager': '控制台',
    'settings': '设置',
    'preferences': '偏好设置',
    'general': '常规',
    'appearance': '外观',
    'theme': '主题',
    'dark': '深色',
    'light': '浅色',
    'system': '跟随系统',
    'privacy': '隐私',
    'shortcuts': '快捷键',
    'keyboard shortcuts': '键盘快捷键',
    'account': '账号',
    'profile': '个人资料',
    'about': '关于',
    'sign in': '登录',
    'sign in with google': '使用 Google 账号登录',
    'continue with google': '使用 Google 账号继续',
    'get started': '开始使用',
    'try antigravity': '体验 Antigravity',
    'learn more': '了解更多',
    'features': '功能特性',
    'pricing': '价格方案',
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
    'retry connection': '重试连接',
    'reconnect': '重新连接',
    'connect': '连接',
    'connect to a desktop': '连接到桌面端',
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
    'upload image': '上传图片',
    'take photo': '拍照上传',
    'attach': '附加文件',
    'attach file': '附加文件',
    'add files': '添加文件',
    'add context': '添加上下文',
    'share': '分享',
    'export': '导出',
    'more': '更多',
    'more options': '更多选项',
    'view all': '查看全部',
    'show more': '展开更多',
    'show less': '收起',
    'expand': '展开',
    'collapse': '折叠',
    'view diff': '查看差异',
    'hide diff': '隐藏差异',
    'changes': '变更',
    'files changed': '个文件变更',
    'diff': '代码差异',
    'review': '审阅',
    'open': '打开',
    'open in browser': '在浏览器中打开',
    'cancel': '取消',
    'confirm': '确认',
    'continue': '继续',
    'proceed': '继续执行',
    'submit': '提交',
    'send': '发送',
    'send message': '发送消息',
    'stop': '停止',
    'stop generating': '停止生成',
    'pause': '暂停',
    'resume': '恢复',

    // Approval & permission cards
    'approve': '允许',
    'allow': '允许',
    'allow once': '仅允许本次',
    'allow this time': '仅允许本次',
    'allow for this session': '本会话始终允许',
    'allow always': '始终允许',
    'always allow': '始终允许',
    'always proceed': '始终自动继续',
    'ask before running': '运行前询问',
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
    'background command': '后台命令',
    'execute': '执行',
    'permission required': '需要人工授权',
    'approval required': '等待审批',
    'waiting for approval': '等待审批',
    'waiting for confirmation': '等待确认',
    'waiting for input': '等待输入',
    'waiting for user': '等待用户确认',
    'action required': '需要你处理',
    'review changes': '审阅改动',
    'apply changes': '应用改动',
    'discard': '放弃',
    'discard changes': '放弃改动',
    'undo': '撤销',
    'redo': '重做',

    // Status, host picker & connection
    'online': '在线',
    'offline': '离线',
    'active': '活跃',
    'inactive': '未激活',
    'connected': '已连接',
    'connecting': '连接中…',
    'connecting...': '连接中…',
    'connecting to instance': '正在连接到桌面实例…',
    'connecting to instance...': '正在连接到桌面实例…',
    'connecting to remote': '正在连接远程主机…',
    'starting instance': '正在启动实例…',
    'establishing connection': '正在建立连接…',
    'reconnecting': '重连中…',
    'reconnecting...': '重连中…',
    'trying to reconnect': '正在尝试重连…',
    'trying to reconnect...': '正在尝试重连…',
    'waiting for connection': '正在等待连接恢复…',
    'connection lost': '连接已断开',
    'disconnected': '已断开',
    'instance disconnected': '桌面实例已断开',
    'this instance is no longer connected': '当前桌面实例已断开连接',
    'pick another one': '选择其他实例',
    'pick another instance': '选择其他实例',
    'select an instance': '选择一个实例',
    'select a host': '选择一台主机',
    'select a desktop': '选择一台桌面端',
    'no remote instances found': '暂未发现远程实例',
    'no instances connected': '暂无已连接实例',
    'no devices found': '暂未发现设备',
    'start antigravity on your computer': '请在电脑上启动 Antigravity 桌面端',
    'thinking': '思考中…',
    'thinking...': '思考中…',
    'thought process': '思考过程',
    'thinking process': '思考过程',
    'planning': '规划中…',
    'fast': '快速',
    'execution': '执行',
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
    'voice input': '语音输入',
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
    'compacting': '正在压缩上下文…',
    'compacting...': '正在压缩上下文…',

    // Placeholders & hints
    'ask anything...': '输入指令或问题…',
    'ask anything': '输入指令或问题…',
    'ask anything, @ to mention, / for commands': '输入指令，@ 引用文件，/ 触发快捷命令…',
    'type @ to mention, / for commands': '输入 @ 引用上下文，/ 触发命令…',
    'type @ to mention': '输入 @ 引用文件或上下文',
    '@ to mention, / for commands': '@ 引用，/ 命令',
    'type a message...': '输入消息…',
    'type a message': '输入消息…',
    'send a message...': '发送消息…',
    'send a message': '发送消息…',
    'message antigravity...': '给 Antigravity 发指令…',
    'search conversations...': '搜索历史会话…',
    'search conversations': '搜索历史会话…',
    'select a conversation': '选择一个会话',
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
    [/^Found (\d+) results?$/i, '找到 $1 条结果'],
    [/^Connecting to (.+)\.\.\.$/i, '正在连接 $1…'],
    [/^Running (.+)\.\.\.$/i, '正在运行 $1…'],
    [/^Reading (.+)\.\.\.$/i, '正在读取 $1…'],
    [/^Viewed (.+)$/i, '已查看 $1'],
    [/^Analyzed (.+)$/i, '已分析 $1'],
    [/^Explored (.+)$/i, '已探索 $1'],
    [/^Edited (.+)$/i, '已编辑 $1'],
    [/^Created (.+)$/i, '已创建 $1'],
    [/^Deleted (.+)$/i, '已删除 $1'],
    [/^Editing (.+)\.\.\.$/i, '正在编辑 $1…'],
    [/^Searching (.+)\.\.\.$/i, '正在检索 $1…'],
    [/^Searched (.+)$/i, '已检索 $1'],
    [/^Ran command (.+)$/i, '已执行命令 $1'],
    [/^Last active (\d+)m ago$/i, '$1 分钟前活跃'],
    [/^Last active (\d+)h ago$/i, '$1 小时前活跃'],
    [/^Last seen (\d+)m ago$/i, '$1 分钟前在线'],
    [/^Last seen (\d+)h ago$/i, '$1 小时前在线'],
    [/^Last seen just now$/i, '刚刚在线'],
    [/^(\d+)m ago$/i, '$1 分钟前'],
    [/^(\d+)h ago$/i, '$1 小时前'],
    [/^(\d+)d ago$/i, '$1 天前'],
    [/^Just now$/i, '刚刚']
  ];

  function isInsideExcludedElement(el) {
    var cur = el;
    var depth = 0;
    while (cur && depth < 16) {
      if (cur.nodeType === 11) {
        cur = cur.host || null;
        depth++;
        continue;
      }
      if (cur.nodeType !== 1) {
        cur = cur.parentElement || (cur.parentNode && cur.parentNode.host) || null;
        depth++;
        continue;
      }
      if (SKIP_TAGS[cur.tagName]) return true;
      if (cur.isContentEditable) return true;
      if (cur.id === 'agy-native-usage-pill' || cur.id === 'agy-native-fs-btn') return true;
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
      cur = cur.parentElement || (cur.parentNode && cur.parentNode.host) || null;
      depth++;
    }
    return false;
  }

  function translateString(raw) {
    if (!raw || typeof raw !== 'string') return null;
    var trimmed = raw.replace(/[\u200B-\u200D\uFEFF\u00A0]+/g, ' ').trim();
    if (!trimmed || trimmed.length > 240) return null;
    if (/[\u4e00-\u9fa5]/.test(trimmed)) return null;
    if (/^(?:https?:\/\/|[a-zA-Z]:\\|\/[\w.-]+\/)/.test(trimmed)) return null;

    var key = trimmed.replace(/\s+/g, ' ').toLowerCase();
    var hit = EXACT[key];
    if (hit) {
      return raw.replace(raw.trim(), hit);
    }
    var normalizedTrim = trimmed.replace(/\s+/g, ' ');
    for (var i = 0; i < REGEX_RULES.length; i++) {
      var rule = REGEX_RULES[i];
      if (rule[0].test(normalizedTrim)) {
        return raw.replace(raw.trim(), normalizedTrim.replace(rule[0], rule[1]));
      }
    }
    return null;
  }

  function processTextNode(node) {
    if (!node || node.nodeType !== 3) return;
    var parent = node.parentElement || (node.parentNode && node.parentNode.nodeType === 11 ? node.parentNode.host : null);
    if (parent && isInsideExcludedElement(parent)) return;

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

  var ATTRS = ['placeholder', 'aria-placeholder', 'data-placeholder', 'aria-label', 'title', 'data-tooltip'];
  function processElementAttrs(el) {
    if (!el || el.nodeType !== 1) return;
    if (SKIP_TAGS[el.tagName]) return;
    if (isInsideExcludedElement(el)) return;

    var isInputButton = el.tagName === 'INPUT' && /^(button|submit|reset)$/i.test(String(el.type || ''));
    var attrsToCheck = isInputButton ? ATTRS.concat(['value']) : ATTRS;

    for (var i = 0; i < attrsToCheck.length; i++) {
      var attr = attrsToCheck[i];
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

  function getShadowForElement(el) {
    if (!el) return null;
    if (el.shadowRoot) return el.shadowRoot;
    return hostToShadowMap.get(el) || null;
  }

  function attachRootObserver(root) {
    if (!root || observedRoots.has(root)) return;
    observedRoots.add(root);
    try {
      var obs = new MutationObserver(function (mutations) {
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
      obs.observe(root, {
        childList: true,
        subtree: true,
        characterData: true,
        attributes: true,
        attributeFilter: ATTRS
      });
    } catch (_) {}
  }

  function bindIframeElement(iframeEl) {
    if (!iframeEl || iframeEl.tagName !== 'IFRAME') return;
    if (!boundIframes.has(iframeEl)) {
      boundIframes.add(iframeEl);
      try {
        iframeEl.addEventListener('load', function () {
          try {
            var doc = iframeEl.contentDocument;
            if (doc) {
              attachRootObserver(doc);
              scheduleSweep(doc.body || doc.documentElement || doc);
            }
          } catch (_) {}
        });
      } catch (_) {}
    }
    try {
      var idoc = iframeEl.contentDocument;
      if (idoc) {
        attachRootObserver(idoc);
        return idoc.body || idoc.documentElement || idoc;
      }
    } catch (_) {}
    return null;
  }

  function walkSubtree(startNode) {
    if (!startNode) return;
    var stack = [startNode];
    var visited = 0;
    var maxVisit = 12000;
    while (stack.length > 0 && visited < maxVisit) {
      var node = stack.pop();
      if (!node) continue;
      visited++;
      var nt = node.nodeType;
      if (nt === 3) {
        processTextNode(node);
        continue;
      }
      if (nt === 1) {
        if (isInsideExcludedElement(node)) continue;
        processElementAttrs(node);

        var sr = getShadowForElement(node);
        if (sr) {
          attachRootObserver(sr);
          stack.push(sr);
        }
        if (node.tagName === 'IFRAME') {
          var iframeRoot = bindIframeElement(node);
          if (iframeRoot) stack.push(iframeRoot);
        }
      } else if (nt === 9 || nt === 11) {
        attachRootObserver(node);
      } else {
        continue;
      }

      var children = node.childNodes;
      if (children && children.length) {
        for (var i = children.length - 1; i >= 0; i--) {
          stack.push(children[i]);
        }
      }
    }
  }

  var pendingRoots = new Set();
  var rafScheduled = false;
  function scheduleSweep(root) {
    var target = root || document.body || document.documentElement || document;
    if (target) pendingRoots.add(target);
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
      setTimeout(run, 40);
    }
  }

  // Hook Element.prototype.attachShadow as early as document-start to catch both open & closed Shadow DOMs
  try {
    if (typeof Element !== 'undefined' && Element.prototype && typeof Element.prototype.attachShadow === 'function' && !Element.prototype.attachShadow.__agyZhHooked) {
      var origAttachShadow = Element.prototype.attachShadow;
      var hookedAttachShadow = function () {
        var shadow = origAttachShadow.apply(this, arguments);
        try {
          if (shadow) {
            hostToShadowMap.set(this, shadow);
            attachRootObserver(shadow);
            if (enabled) scheduleSweep(shadow);
          }
        } catch (_) {}
        return shadow;
      };
      hookedAttachShadow.__agyZhHooked = true;
      Element.prototype.attachShadow = hookedAttachShadow;
    }
  } catch (_) {}

  window.__agyRescanZhCn = function () {
    enabled = resolveDesiredEnabled();
    walkSubtree(document.body || document.documentElement || document);
  };

  window.__agySetZhCnEnabled = function (nextEnabled) {
    enabled = !!nextEnabled;
    window.__AGY_ZH_CN_ENABLED__ = enabled;
    walkSubtree(document.body || document.documentElement || document);
    try {
      var frames = document.querySelectorAll('iframe');
      for (var i = 0; i < frames.length; i++) {
        try {
          var fw = frames[i].contentWindow;
          if (fw && typeof fw.__agySetZhCnEnabled === 'function') {
            fw.__agySetZhCnEnabled(enabled);
          }
        } catch (_) {}
      }
    } catch (_) {}
  };

  // Document node (nodeType 9) always exists even at document-start before documentElement mounts
  attachRootObserver(document);
  if (document.body || document.documentElement) {
    walkSubtree(document.body || document.documentElement);
  }
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () {
      attachRootObserver(document);
      walkSubtree(document.body || document.documentElement || document);
    }, { once: true });
    window.addEventListener('load', function () {
      scheduleSweep(document.body || document.documentElement || document);
    }, { once: true });
  }
})();
