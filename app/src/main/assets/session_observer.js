(function () {
  'use strict';

  var HOST = (window.location && window.location.hostname ? String(window.location.hostname) : '').toLowerCase();
  var IS_TOP = (function () {
    try { return window.top === window; } catch (_) { return false; }
  })();
  var IS_AUTH_HOST = HOST === 'accounts.google.com' ||
    HOST.endsWith('.accounts.google.com') ||
    HOST === 'myaccount.google.com' ||
    HOST === 'ogs.google.com' ||
    HOST === 'accounts.youtube.com' ||
    HOST.indexOf('recaptcha') !== -1;
  if (IS_AUTH_HOST) {
    return;
  }
  var IS_OFFICIAL_HOST = HOST === 'antigravity.google.com' ||
    HOST === 'antigravity.google' ||
    HOST.endsWith('.antigravity.google.com');

  function isAllowedObserverFrame() {
    if (IS_OFFICIAL_HOST) return true;
    if (IS_TOP) return false;
    try {
      if (window.AntigravityBridge && typeof window.AntigravityBridge.isOfficialTopUrl === 'function') {
        if (window.AntigravityBridge.isOfficialTopUrl()) return true;
      }
    } catch (_) {}
    try {
      var ref = (typeof document !== 'undefined' && document.referrer) ? String(document.referrer).toLowerCase() : '';
      if (ref.indexOf('https://antigravity.google.com') === 0 || ref.indexOf('https://antigravity.google/') === 0) {
        return true;
      }
    } catch (_) {}
    return HOST === '' || HOST.endsWith('.googleusercontent.com') || HOST.endsWith('.usercontent.goog');
  }
  if (!isAllowedObserverFrame()) {
    return;
  }

  function readBridgeAlerts() {
    try {
      if (window.AntigravityBridge && typeof window.AntigravityBridge.areBackgroundAlertsEnabled === 'function') {
        return !!window.AntigravityBridge.areBackgroundAlertsEnabled();
      }
    } catch (_) {}
    return true;
  }

  function readBridgeDangerHighlight() {
    try {
      if (window.AntigravityBridge && typeof window.AntigravityBridge.isDangerHighlightEnabled === 'function') {
        return !!window.AntigravityBridge.isDangerHighlightEnabled();
      }
    } catch (_) {}
    return true;
  }

  var cfg = {
    alerts: typeof window.__AGY_EVENT_ALERTS__ === 'boolean' ? window.__AGY_EVENT_ALERTS__ : readBridgeAlerts(),
    dangerHighlight: typeof window.__AGY_DANGER_HIGHLIGHT__ === 'boolean' ? window.__AGY_DANGER_HIGHLIGHT__ : readBridgeDangerHighlight()
  };

  if (window.__agySessionObserverInstalled) {
    if (typeof window.__agyUpdateObserverConfig === 'function') {
      window.__agyUpdateObserverConfig(cfg.alerts, cfg.dangerHighlight);
    }
    return;
  }
  window.__agySessionObserverInstalled = true;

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

  var HIGH_CAUTION_BUTTONS = {
    'always allow': 1,
    'allow for this session': 1,
    'allow always': 1,
    'always proceed': 1,
    'accept all': 1,
    'run command': 1,
    '始终允许': 1,
    '始终自动继续': 1,
    '本会话始终允许': 1,
    '是，且始终允许': 1,
    '是，且在此项目中始终允许': 1,
    '是，且在此会话中始终允许': 1,
    '全部接受': 1,
    '运行命令': 1,
    '全部允许': 1
  };

  var MEDIUM_CAUTION_BUTTONS = {
    'allow once': 1,
    'allow this time': 1,
    'approve': 1,
    'allow': 1,
    'execute': 1,
    'apply changes': 1,
    '仅允许本次': 1,
    '批准': 1,
    '允许': 1,
    '执行': 1,
    '应用改动': 1
  };

  var APPROVAL_BUTTONS = {
    'allow once': 1,
    'allow this time': 1,
    'allow for this session': 1,
    'always allow': 1,
    'allow always': 1,
    'approve': 1,
    'allow': 1,
    'deny': 1,
    'reject': 1,
    'accept all': 1,
    'run command': 1,
    '仅允许本次': 1,
    '本会话始终允许': 1,
    '始终允许': 1,
    '是，且始终允许': 1,
    '是，且在此项目中始终允许': 1,
    '是，且在此会话中始终允许': 1,
    '批准': 1,
    '允许': 1,
    '驳回': 1,
    '拒绝': 1,
    '全部驳回': 1,
    '全部接受': 1,
    '运行命令': 1
  };

  var APPROVAL_STATUS_TEXT = {
    'approval required': 1,
    'waiting for approval': 1,
    'permission required': 1,
    'action required': 1,
    'waiting for user': 1,
    '等待审批': 1,
    '需要人工授权': 1,
    '需要你处理': 1,
    '等待用户确认': 1
  };

  var STOP_GENERATING_BUTTONS = {
    'stop': 1,
    'stop generating': 1,
    'stop execution': 1,
    '停止': 1,
    '停止生成': 1,
    '停止执行': 1,
    '停止智能体': 1
  };

  var ACTIVE_STATUS_TEXT = {
    'thinking': 1,
    'thinking...': 1,
    'thinking…': 1,
    'generating': 1,
    'generating...': 1,
    'generating…': 1,
    'working': 1,
    'running': 1,
    'planning': 1,
    '思考中': 1,
    '思考中…': 1,
    '生成中': 1,
    '生成中…': 1,
    '执行中': 1,
    '执行中…': 1,
    '运行中': 1,
    '运行中…': 1,
    '规划中': 1,
    '规划中…': 1
  };

  var savedStyleMap = new WeakMap();
  var highlightedSet = new Set();
  var observedRoots = new WeakSet();
  var hostToShadowMap = new WeakMap();

  function isInsideExcluded(el) {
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
      var cls = typeof cur.className === 'string' ? cur.className : '';
      if (cls && (
        cls.indexOf('monaco-editor') !== -1 ||
        cls.indexOf('terminal') !== -1 ||
        cls.indexOf('xterm') !== -1 ||
        cls.indexOf('cm-editor') !== -1 ||
        cls.indexOf('hljs') !== -1 ||
        cls.indexOf('prism') !== -1 ||
        cls.indexOf('code-block') !== -1 ||
        cls.indexOf('diff-line') !== -1
      )) {
        return true;
      }
      cur = cur.parentElement || (cur.parentNode && cur.parentNode.host) || null;
      depth++;
    }
    return false;
  }

  function isElementVisible(el) {
    if (!el || !el.isConnected) return false;
    var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
    if (!rect || rect.width <= 0 || rect.height <= 0) return false;
    var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
    if (st && (st.visibility === 'hidden' || st.display === 'none' || st.opacity === '0')) return false;
    return true;
  }

  function restoreButtonHighlight(el) {
    if (!el || !savedStyleMap.has(el)) return;
    var prev = savedStyleMap.get(el);
    try {
      el.style.outline = prev.outline;
      el.style.outlineOffset = prev.outlineOffset;
      el.style.boxShadow = prev.boxShadow;
    } catch (_) {}
    savedStyleMap.delete(el);
    highlightedSet.delete(el);
  }

  function applyButtonHighlight(el, level) {
    if (!el) return;
    if (!savedStyleMap.has(el)) {
      savedStyleMap.set(el, {
        outline: el.style.outline || '',
        outlineOffset: el.style.outlineOffset || '',
        boxShadow: el.style.boxShadow || ''
      });
    }
    highlightedSet.add(el);
    if (level === 'high') {
      el.style.outline = '2px solid rgba(239, 68, 68, 0.92)';
      el.style.outlineOffset = '2px';
      el.style.boxShadow = '0 0 0 3px rgba(239, 68, 68, 0.16)';
    } else {
      el.style.outline = '2px solid rgba(245, 158, 11, 0.88)';
      el.style.outlineOffset = '2px';
      el.style.boxShadow = '0 0 0 2px rgba(245, 158, 11, 0.14)';
    }
  }

  function clearAllHighlights() {
    highlightedSet.forEach(function (el) {
      restoreButtonHighlight(el);
    });
    highlightedSet.clear();
  }

  function collectDeepNodes() {
    var buttons = [];
    var statusNodes = [];
    var start = document.body || document.documentElement;
    if (!start) return { buttons: buttons, statusNodes: statusNodes };
    var stack = [start];
    var visited = 0;
    while (stack.length > 0 && visited < 6000) {
      var n = stack.pop();
      if (!n || n.nodeType !== 1) continue;
      visited++;
      var tag = n.tagName;
      if (tag === 'BUTTON' || (n.getAttribute && n.getAttribute('role') === 'button')) {
        buttons.push(n);
      } else if (tag === 'SPAN' || tag === 'DIV' || tag === 'P' || (n.getAttribute && (n.getAttribute('role') === 'status' || n.getAttribute('role') === 'alert'))) {
        statusNodes.push(n);
      }
      var sr = n.shadowRoot || hostToShadowMap.get(n);
      if (sr) {
        attachRootObserver(sr);
        var sc = sr.children;
        for (var si = sc.length - 1; si >= 0; si--) stack.push(sc[si]);
      }
      if (tag === 'IFRAME') {
        try {
          var idoc = n.contentDocument;
          if (idoc) {
            attachRootObserver(idoc);
            var iroot = idoc.body || idoc.documentElement;
            if (iroot) stack.push(iroot);
          }
        } catch (_) {}
      }
      var ch = n.children;
      if (ch && ch.length) {
        for (var ci = ch.length - 1; ci >= 0; ci--) stack.push(ch[ci]);
      }
    }
    return { buttons: buttons, statusNodes: statusNodes };
  }

  var state = {
    wasApprovalVisible: false,
    wasGenerating: false,
    generatingSinceMs: 0,
    idleConfirmCount: 0,
    bootAtMs: Date.now()
  };

  function sweepPage() {
    if (!document.body && !document.documentElement) return;
    var sawApproval = false;
    var sawGenerating = false;
    var now = Date.now();

    try {
      var found = collectDeepNodes();
      var buttons = found.buttons;
      for (var i = 0; i < buttons.length; i++) {
        var btn = buttons[i];
        if (!btn || isInsideExcluded(btn) || !isElementVisible(btn)) {
          if (savedStyleMap.has(btn)) restoreButtonHighlight(btn);
          continue;
        }
        var label = (btn.innerText || btn.textContent || btn.getAttribute('aria-label') || '').trim().replace(/\s+/g, ' ').toLowerCase();
        if (!label || label.length > 48) {
          if (savedStyleMap.has(btn)) restoreButtonHighlight(btn);
          continue;
        }

        if (cfg.dangerHighlight) {
          if (HIGH_CAUTION_BUTTONS[label]) {
            applyButtonHighlight(btn, 'high');
          } else if (MEDIUM_CAUTION_BUTTONS[label]) {
            applyButtonHighlight(btn, 'med');
          } else if (savedStyleMap.has(btn)) {
            restoreButtonHighlight(btn);
          }
        } else if (savedStyleMap.has(btn)) {
          restoreButtonHighlight(btn);
        }

        if (cfg.alerts) {
          if (APPROVAL_BUTTONS[label]) {
            sawApproval = true;
          }
          if (STOP_GENERATING_BUTTONS[label]) {
            sawGenerating = true;
          }
        }
      }

      if (cfg.alerts && !sawApproval) {
        var badges = found.statusNodes;
        var maxScan = Math.min(badges.length, 400);
        for (var j = 0; j < maxScan; j++) {
          var node = badges[j];
          if (!node || node.children.length > 2 || isInsideExcluded(node) || !isElementVisible(node)) continue;
          var txt = (node.textContent || '').trim().replace(/\s+/g, ' ').toLowerCase();
          if (!txt || txt.length > 48) continue;
          if (APPROVAL_STATUS_TEXT[txt]) {
            sawApproval = true;
            break;
          }
          if (ACTIVE_STATUS_TEXT[txt]) {
            sawGenerating = true;
          }
        }
      }

      if (cfg.alerts && (now - state.bootAtMs) > 2000) {
        if (sawApproval && !state.wasApprovalVisible) {
          if (window.AntigravityBridge && typeof window.AntigravityBridge.onAgentEvent === 'function') {
            window.AntigravityBridge.onAgentEvent('approval', '检测到待审批操作，请返回确认是否允许');
          }
        }

        if (sawGenerating) {
          if (!state.wasGenerating) {
            state.wasGenerating = true;
            state.generatingSinceMs = now;
          }
          state.idleConfirmCount = 0;
        } else if (state.wasGenerating && !sawApproval) {
          state.idleConfirmCount++;
          if (state.idleConfirmCount >= 2 && (now - state.generatingSinceMs) >= 1500) {
            state.wasGenerating = false;
            state.idleConfirmCount = 0;
            if (window.AntigravityBridge && typeof window.AntigravityBridge.onAgentEvent === 'function') {
              window.AntigravityBridge.onAgentEvent('completed', 'AI 已完成本轮回复，可点击返回查看');
            }
          }
        } else if (sawApproval) {
          state.wasGenerating = false;
          state.idleConfirmCount = 0;
        }
      }

      state.wasApprovalVisible = sawApproval;
    } catch (_) {}
  }

  var sweepTimer = null;
  function scheduleSweep() {
    if (sweepTimer !== null) return;
    sweepTimer = setTimeout(function () {
      sweepTimer = null;
      sweepPage();
    }, 450);
  }

  function attachRootObserver(root) {
    if (!root || observedRoots.has(root)) return;
    observedRoots.add(root);
    try {
      var obs = new MutationObserver(function () {
        if (!cfg.alerts && !cfg.dangerHighlight) return;
        scheduleSweep();
      });
      obs.observe(root, {
        childList: true,
        subtree: true,
        characterData: true
      });
    } catch (_) {}
  }

  try {
    if (typeof Element !== 'undefined' && Element.prototype && typeof Element.prototype.attachShadow === 'function' && !Element.prototype.attachShadow.__agyObsHooked) {
      var origAttach = Element.prototype.attachShadow;
      var hookedAttach = function () {
        var shadow = origAttach.apply(this, arguments);
        try {
          if (shadow) {
            hostToShadowMap.set(this, shadow);
            attachRootObserver(shadow);
            if (cfg.alerts || cfg.dangerHighlight) scheduleSweep();
          }
        } catch (_) {}
        return shadow;
      };
      hookedAttach.__agyObsHooked = true;
      Element.prototype.attachShadow = hookedAttach;
    }
  } catch (_) {}

  function broadcastObserverConfig(alertsEnabled, dangerHighlightEnabled) {
    try {
      if (typeof window === 'undefined' || !window.frames) return;
      for (var i = 0; i < window.frames.length; i++) {
        try {
          window.frames[i].postMessage({
            __agyObsCmd: 'setConfig',
            alerts: !!alertsEnabled,
            dangerHighlight: !!dangerHighlightEnabled
          }, '*');
        } catch (_) {}
      }
    } catch (_) {}
  }

  function applyObserverConfig(alertsEnabled, dangerHighlightEnabled) {
    cfg.alerts = !!alertsEnabled;
    cfg.dangerHighlight = !!dangerHighlightEnabled;
    window.__AGY_EVENT_ALERTS__ = cfg.alerts;
    window.__AGY_DANGER_HIGHLIGHT__ = cfg.dangerHighlight;
    if (!cfg.dangerHighlight) {
      clearAllHighlights();
    }
    sweepPage();
  }

  window.__agyUpdateObserverConfig = function (alertsEnabled, dangerHighlightEnabled) {
    applyObserverConfig(alertsEnabled, dangerHighlightEnabled);
    broadcastObserverConfig(alertsEnabled, dangerHighlightEnabled);
  };

  window.addEventListener('message', function (ev) {
    try {
      var d = ev && ev.data;
      if (!d || typeof d !== 'object' || d.__agyObsCmd !== 'setConfig') return;
      applyObserverConfig(!!d.alerts, !!d.dangerHighlight);
      broadcastObserverConfig(!!d.alerts, !!d.dangerHighlight);
    } catch (_) {}
  });

  attachRootObserver(document);
  if (document.body || document.documentElement) {
    sweepPage();
  }
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () {
      attachRootObserver(document);
      sweepPage();
    }, { once: true });
  }
})();
