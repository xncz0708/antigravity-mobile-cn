(function () {
  'use strict';

  var HOST = (window.location && window.location.hostname ? String(window.location.hostname) : '').toLowerCase();
  if (HOST !== 'antigravity.google.com' && HOST !== 'antigravity.google') {
    return;
  }

  var cfg = {
    alerts: window.__AGY_EVENT_ALERTS__ !== false,
    dangerHighlight: window.__AGY_DANGER_HIGHLIGHT__ !== false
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
    'accept all': 1,
    'run command': 1,
    '始终允许': 1,
    '本会话始终允许': 1,
    '全部接受': 1,
    '运行命令': 1,
    '全部允许': 1
  };

  var MEDIUM_CAUTION_BUTTONS = {
    'allow once': 1,
    'approve': 1,
    'allow': 1,
    'execute': 1,
    'apply changes': 1,
    '仅允许本次': 1,
    '允许': 1,
    '执行': 1,
    '应用改动': 1
  };

  var APPROVAL_BUTTONS = {
    'allow once': 1,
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
    '允许': 1,
    '拒绝': 1,
    '全部接受': 1,
    '运行命令': 1
  };

  var APPROVAL_STATUS_TEXT = {
    'approval required': 1,
    'waiting for approval': 1,
    'permission required': 1,
    'action required': 1,
    '等待审批': 1,
    '需要人工授权': 1,
    '需要你处理': 1
  };

  var STOP_GENERATING_BUTTONS = {
    'stop': 1,
    'stop generating': 1,
    '停止': 1,
    '停止生成': 1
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
    '思考中…': 1,
    '生成中…': 1,
    '执行中…': 1,
    '运行中…': 1,
    '规划中…': 1
  };

  var savedStyleMap = new WeakMap();
  var highlightedSet = new Set();

  function isInsideExcluded(el) {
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
      cur = cur.parentElement;
      depth++;
    }
    return false;
  }

  function isElementVisible(el) {
    if (!el || !el.isConnected) return false;
    if (el.offsetParent === null) {
      var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
      if (!st || st.position !== 'fixed') return false;
    }
    var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
    return !!(rect && rect.width > 0 && rect.height > 0);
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

  var state = {
    wasApprovalVisible: false,
    wasGenerating: false,
    generatingSinceMs: 0,
    idleConfirmCount: 0,
    bootAtMs: Date.now()
  };

  function sweepPage() {
    if (!document.body) return;
    var sawApproval = false;
    var sawGenerating = false;
    var now = Date.now();

    try {
      var buttons = document.body.querySelectorAll('button, [role="button"]');
      for (var i = 0; i < buttons.length; i++) {
        var btn = buttons[i];
        if (!btn || isInsideExcluded(btn) || !isElementVisible(btn)) {
          if (savedStyleMap.has(btn)) restoreButtonHighlight(btn);
          continue;
        }
        var label = (btn.innerText || btn.textContent || '').trim().replace(/\s+/g, ' ').toLowerCase();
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
        var badges = document.body.querySelectorAll('[role="status"], [role="alert"], span, div, p');
        var maxScan = Math.min(badges.length, 320);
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

  var observer = null;
  function startObserver() {
    if (observer || !document.documentElement) return;
    observer = new MutationObserver(function () {
      if (!cfg.alerts && !cfg.dangerHighlight) return;
      scheduleSweep();
    });
    observer.observe(document.documentElement, {
      childList: true,
      subtree: true,
      characterData: true
    });
  }

  window.__agyUpdateObserverConfig = function (alertsEnabled, dangerHighlightEnabled) {
    cfg.alerts = !!alertsEnabled;
    cfg.dangerHighlight = !!dangerHighlightEnabled;
    window.__AGY_EVENT_ALERTS__ = cfg.alerts;
    window.__AGY_DANGER_HIGHLIGHT__ = cfg.dangerHighlight;
    if (!cfg.dangerHighlight) {
      clearAllHighlights();
    }
    sweepPage();
  };

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', function () {
      startObserver();
      sweepPage();
    }, { once: true });
  } else {
    startObserver();
    sweepPage();
  }
})();
