(function () {
    'use strict';

    var HOST = (typeof window !== 'undefined' && window.location && window.location.hostname
        ? String(window.location.hostname)
        : '').toLowerCase();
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

    function isAllowedAntigravityFrame() {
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
    if (!isAllowedAntigravityFrame()) {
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

    function norm(s) {
        if (!s) return '';
        return String(s)
            .replace(/\s+/g, ' ')
            .replace(/[‘’]/g, "'")
            .replace(/[“”]/g, '"')
            .replace(/…/g, '...')
            .trim();
    }

    // Web Remote 专有断连 / 实例选择文案兜底（桌面词典已包含的词条始终以桌面词典为准）
    var WEB_REMOTE_EXTRAS = {
        'Antigravity Remote': 'Antigravity 远程控制台',
        'Remote Control': '远程控制',
        'Remote Instances': '远程实例',
        'Desktop Instances': '桌面实例',
        'Connect to a desktop': '连接到桌面端',
        'Go to instance selector': '前往实例选择页',
        'Instance Disconnected': '桌面实例已断开',
        'This instance is no longer connected': '当前桌面实例已断开连接',
        'Pick another one': '选择其他实例',
        'Pick another instance': '选择其他实例',
        'Select an instance': '选择一个实例',
        'Select a host': '选择一台主机',
        'Select a desktop': '选择一台桌面端',
        'Select a device': '选择一台在线设备',
        'No remote instances found': '暂未发现远程实例',
        'No instances connected': '暂无已连接实例',
        'No devices found': '暂未发现设备',
        'No active devices': '暂无在线设备',
        'Connecting to instance': '正在连接到桌面实例...',
        'Connecting to instance...': '正在连接到桌面实例...',
        'Connecting to remote': '正在连接远程主机...',
        'Connecting to remote...': '正在连接远程主机...',
        'Starting instance': '正在启动实例...',
        'Starting instance...': '正在启动实例...',
        'Establishing connection': '正在建立连接...',
        'Establishing connection...': '正在建立连接...',
        'Trying to reconnect': '正在尝试重连...',
        'Trying to reconnect...': '正在尝试重连...',
        'Waiting for connection': '正在等待连接恢复...',
        'Waiting for connection...': '正在等待连接恢复...',
        'Waiting for connection or Wi-Fi to resume': '正在等待连接或 Wi-Fi 恢复',
        'Connection lost': '连接已断开',
        'Reconnecting...': '重连中...'
    };

    // 保留英文或用户指定不翻译的条目，与桌面端默认策略及用户偏好对齐
    var EXCLUDED_EXACT_KEYS = new Set(['Antigravity', 'Low', 'Medium', 'High', 'XHigh', 'now']);
    var LOWER_WORDS_EXCLUDE = new Set([
        'on', 'in', 'to', 'at', 'by', 'for', 'with', 'as', 'system', 'review', 'active', 'browser',
        'global', 'including', 'and', 'or', 'file', 'files', 'help', 'app', 'plan', 'search',
        'coordinator', 'verify', 'applied', 'chosen', 'failed', 'move', 'never', 'resolve', 'self',
        'context usage', 'navigation', 'suggestions', 'recommended', 'days', 'arguments', 'output',
        'result', 'response', 'input', 'parameters', 'folder', 'drive', 'steps', 'step', 'automation',
        'low', 'medium', 'high', 'xhigh', 'now'
    ]);

    var rawDictObj = null;
    var rawDictJsonStr = '';
    var bridgeDictLoaded = false;
    var lastDictReqAt = 0;
    var map = new Map();
    var lowerMap = new Map();
    var longEntries = [];
    var EXACT_DYNAMIC_CACHE = new Map();

    var originalTextValues = new WeakMap();
    var originalAttrValues = new WeakMap();
    var createdAuxNodes = new WeakSet();
    var translatedValues = new WeakMap();
    var translatedAttrValues = new WeakMap();
    var unchangedTextValues = new WeakMap();
    var longMissCache = new WeakMap();
    var originalParentTexts = new WeakMap();
    var dfsParentTexts = new WeakMap();
    var protectedPluginNames = new WeakMap();
    var collapsedGaps = new WeakMap();
    var edgeSpacedBase = new WeakMap();

    function requestDictFromTopIfNeeded() {
        if (bridgeDictLoaded || IS_TOP) return;
        var now = Date.now();
        if (now - lastDictReqAt < 1000) return;
        lastDictReqAt = now;
        try {
            if (window.top && typeof window.top.postMessage === 'function') {
                window.top.postMessage({ __agyZhCnDictReq: true }, '*');
            }
        } catch (_) {}
    }

    function applyRawDictJson(jsonStr) {
        if (!jsonStr || typeof jsonStr !== 'string') return false;
        try {
            var parsed = JSON.parse(jsonStr);
            if (parsed && typeof parsed === 'object' && Object.keys(parsed).length > 0) {
                rawDictJsonStr = jsonStr;
                rawDictObj = parsed;
                bridgeDictLoaded = true;
                return true;
            }
        } catch (_) {}
        return false;
    }

    function loadDictionaryFromBridge() {
        if (bridgeDictLoaded && rawDictObj !== null) return rawDictObj;
        try {
            var bridge = window.AntigravityBridge;
            if (bridge && typeof bridge.getZhCnDictChunkCount === 'function' && typeof bridge.getZhCnDictChunk === 'function') {
                var count = bridge.getZhCnDictChunkCount() | 0;
                if (count > 0) {
                    var parts = new Array(count);
                    for (var i = 0; i < count; i++) {
                        parts[i] = bridge.getZhCnDictChunk(i) || '';
                    }
                    applyRawDictJson(parts.join(''));
                }
            }
        } catch (_) {}
        rawDictObj = rawDictObj || {};
        return rawDictObj;
    }

    function buildDictionaries() {
        var dict = loadDictionaryFromBridge();
        map = new Map();
        lowerMap = new Map();
        EXACT_DYNAMIC_CACHE.clear();
        unchangedTextValues = new WeakMap();
        longMissCache = new WeakMap();

        var extraKeys = Object.keys(WEB_REMOTE_EXTRAS);
        for (var i = 0; i < extraKeys.length; i++) {
            var ek = norm(extraKeys[i]);
            if (ek && !EXCLUDED_EXACT_KEYS.has(ek)) {
                map.set(ek, WEB_REMOTE_EXTRAS[extraKeys[i]]);
            }
        }
        var dictKeys = Object.keys(dict);
        for (var j = 0; j < dictKeys.length; j++) {
            var rawK = dictKeys[j];
            var nk = norm(rawK);
            if (nk && !EXCLUDED_EXACT_KEYS.has(nk)) {
                map.set(nk, dict[rawK]);
            }
        }

        map.forEach(function (v, k) {
            var lowerK = k.toLowerCase();
            if (LOWER_WORDS_EXCLUDE.has(lowerK) && k !== lowerK) {
                return;
            }
            if (!LOWER_WORDS_EXCLUDE.has(lowerK)) {
                lowerMap.set(lowerK, v);
            }
        });
        // 允许纯小写本身也作为词典键的条目保留（除用户禁用的 now/low/high 等）
        map.forEach(function (v, k) {
            var lowerK = k.toLowerCase();
            if (k === lowerK && !EXCLUDED_EXACT_KEYS.has(k) && lowerK !== 'low' && lowerK !== 'medium' && lowerK !== 'high' && lowerK !== 'xhigh' && lowerK !== 'now') {
                lowerMap.set(lowerK, v);
            }
        });

        longEntries = [];
        map.forEach(function (v, k) {
            if (k.length > 15 && k.indexOf(' ') !== -1) {
                longEntries.push([k, v, k.toLowerCase()]);
            }
        });
        longEntries.sort(function (a, b) {
            return b[0].length - a[0].length;
        });
    }

    buildDictionaries();

    var trackedTextNodes = new Set();
    var trackedAttrElements = new Set();
    var trackedCollapsedGaps = new Set();
    var trackedAuxNodes = new Set();
    var observedRoots = new WeakSet();
    var observedRootCount = 0;
    var boundIframes = new WeakSet();
    var boundIframeCount = 0;
    var shadowHooked = false;
    var lastScanMs = 0;

    function pruneDisconnectedSet(set, limit) {
        if (set.size <= limit) return;
        set.forEach(function (item) {
            if (!item || !item.isConnected) set.delete(item);
        });
    }

    function applyTranslatedText(node, newText) {
        if (!node || node.nodeType !== 3) return;
        var cur = node.nodeValue;
        if (!originalTextValues.has(node)) {
            originalTextValues.set(node, cur);
        }
        unchangedTextValues.delete(node);
        translatedValues.set(node, newText);
        trackedTextNodes.add(node);
        if (trackedTextNodes.size > 6000) pruneDisconnectedSet(trackedTextNodes, 6000);
        if (cur !== newText) {
            node.nodeValue = newText;
        }
    }

    function applyTranslatedAttr(el, attr, newVal) {
        if (!el || !attr) return;
        var curVal = el.getAttribute ? el.getAttribute(attr) : null;
        var origMap = originalAttrValues.get(el);
        if (!origMap) {
            origMap = Object.create(null);
            originalAttrValues.set(el, origMap);
        }
        if (!Object.prototype.hasOwnProperty.call(origMap, attr)) {
            origMap[attr] = curVal;
        }
        var attrMap = translatedAttrValues.get(el);
        if (!attrMap) {
            attrMap = Object.create(null);
            translatedAttrValues.set(el, attrMap);
        }
        attrMap[attr] = newVal;
        trackedAttrElements.add(el);
        if (trackedAttrElements.size > 3500) pruneDisconnectedSet(trackedAttrElements, 3500);
        el.setAttribute(attr, newVal);
        if (attr === 'placeholder' && 'placeholder' in el && el.placeholder !== newVal) {
            el.placeholder = newVal;
        }
    }

    var SKIP_TAGS = new Set(['SCRIPT', 'STYLE', 'PRE', 'CODE', 'NOSCRIPT', 'SVG', 'MATH', 'CANVAS', 'VIDEO', 'AUDIO']);
    var SHORT_TEXT_SKIP_TAGS = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'SVG', 'MATH']);
    // 注意：不替换 aria-label，避免影响 AntigravityConfig.kt 对 Send / Stop / Watchdog 的按钮识别
    var TRANSLATABLE_ATTRS = ['placeholder', 'aria-placeholder', 'data-placeholder', 'title', 'data-tooltip'];
    var HAS_LATIN_RE = /[A-Za-z]/;

    function readBoundedTextRaw(el, maxLen, maxVisited, maxDirectChildren) {
        if (maxLen === undefined) maxLen = 500;
        if (maxVisited === undefined) maxVisited = 48;
        if (maxDirectChildren === undefined) maxDirectChildren = 16;
        if (!el) return '';
        if (typeof document !== 'undefined' && (el === document.body || el === document.documentElement)) return null;
        if (el.childElementCount > maxDirectChildren) return null;
        var rootChildren = el.childNodes;
        if (!rootChildren || rootChildren.length === 0) return '';
        if (rootChildren.length > maxVisited) return null;
        var acc = '';
        var visited = 0;
        var stack = [];
        for (var i = rootChildren.length - 1; i >= 0; i--) stack.push(rootChildren[i]);
        while (stack.length > 0) {
            var cur = stack.pop();
            if (!cur) continue;
            if (++visited > maxVisited) return null;
            var nt = cur.nodeType;
            if (nt === 3) {
                var v = cur.nodeValue;
                if (v) {
                    acc += v;
                    if (acc.length > maxLen) return null;
                }
            } else if (nt === 1) {
                var t = (cur.tagName || '').toUpperCase();
                if (SHORT_TEXT_SKIP_TAGS.has(t)) continue;
                var ch = cur.childNodes;
                if (ch && ch.length > 0) {
                    if (ch.length > maxVisited - visited) return null;
                    for (var j = ch.length - 1; j >= 0; j--) stack.push(ch[j]);
                }
            }
        }
        return acc;
    }

    function readBoundedText(el, maxLen, maxVisited, maxDirectChildren) {
        var res = readBoundedTextRaw(el, maxLen, maxVisited, maxDirectChildren);
        return res === null ? '' : res;
    }

    function getParentText(p) {
        if (!p) return '';
        if (dfsParentTexts.has(p)) return dfsParentTexts.get(p);
        if (originalParentTexts.has(p)) return originalParentTexts.get(p);
        return readBoundedText(p, 500, 32);
    }

    // 关键：仅隔离具体的代码编辑器容器 (.monaco-editor/.cm-editor)，绝不能误杀外层 .monaco-workbench、根部 [translate="no"] 或 Google 网页常见的根部 .notranslate
    var CODE_ISOLATION_SELECTOR = 'script, style, pre, code, .monaco-editor, .cm-editor, .cm-line, [contenteditable="true"], [contenteditable="plaintext-only"], [contenteditable=""], [data-lexical-editor], .terminal, .xterm, .code-line, .code-block, .line-content, [aria-label="File Viewer"], [aria-label="文件查看器"], [data-file-uri], [data-uri], [class*="diffEditor"], .token, .hljs, .prism, .diff-line, [class*="mtk"], .font-mono, [data-quotable-inline="true"], .context-scope-mention, [data-testid="file-title-name"], [data-testid="entity-pill"], [data-project-card="true"], [data-testid="conversation-row-sidebar"] span.truncate, [data-testid="conversation-row-history"] span.truncate, [data-no-translate="true"], .md-divider-spacing, .cursor-edit, [data-testid="user-input-step"] [data-quotable="true"], [data-testid="user-input-step"] .whitespace-pre-wrap, [data-testid="planner-response-text"], [data-testid="thinking-collapsible-trigger"] + div, [data-testid="thinking-collapsible-trigger"] ~ div, .msg-body, .sys-text, .node-label, .raw-meta .path, .o2-mauth, .hv-nm, .o2-wchip.bee > span:last-child, .o2-m[data-o2who]:not(.all) > span:last-child';
    var HARD_CODE_ISOLATION_SELECTOR = 'script, style, pre, code, .monaco-editor, .cm-editor, .cm-line, [contenteditable="true"], [contenteditable="plaintext-only"], [contenteditable=""], [data-lexical-editor], .terminal, .xterm, .code-line, .line-content, [aria-label="File Viewer"], [aria-label="文件查看器"], [data-file-uri], [data-uri], [class*="diffEditor"], .token, .hljs, .prism, [class*="mtk"], [data-quotable-inline="true"], .context-scope-mention, [data-testid="file-title-name"], [data-testid="entity-pill"], [data-project-card="true"], [data-testid="conversation-row-sidebar"] span.truncate, [data-testid="conversation-row-history"] span.truncate, .cursor-edit, [data-testid="user-input-step"] [data-quotable="true"], [data-testid="user-input-step"] .whitespace-pre-wrap, [data-testid="planner-response-text"], .msg-body, .sys-text, .node-label, .raw-meta .path, .o2-mauth, .hv-nm, .o2-wchip.bee > span:last-child, .o2-m[data-o2who]:not(.all) > span:last-child';
    var RAW_CODE_ISOLATION_SELECTOR = 'script, style, pre, code, .monaco-editor, .cm-editor, .cm-line, [contenteditable="true"], [contenteditable="plaintext-only"], [contenteditable=""], [data-lexical-editor], .terminal, .xterm, .code-line, .line-content, [aria-label="File Viewer"], [aria-label="文件查看器"], [class*="diffEditor"], .token, .hljs, .prism, [class*="mtk"], [data-testid="planner-response-text"], [data-testid="user-input-step"], [data-testid="conversation-row-sidebar"], [data-testid="conversation-row-history"], .msg-body, .sys-text, .node-label';
    var TOOL_CODE_BOX_SELECTOR = 'pre, code, .code-block, .hljs, .prism, .code-line, .line-content, .cm-editor, .monaco-editor, .font-mono, .terminal, .xterm, [class*="language-"], [class*="mtk"]';
    var ATTR_ONLY_HARD_BLOCK_SELECTOR = 'script, style, pre, code, .monaco-editor, .cm-editor, .terminal, .xterm, [data-no-translate="true"]';
    var ICON_FONT_SELECTOR = '.google-symbols, .material-symbols-outlined, .material-symbols-rounded, .material-symbols-sharp, .material-icons';

    function isLeafNotranslate(el) {
        if (!el || el.nodeType !== 1 || !el.classList || !el.classList.contains('notranslate')) return false;
        if (typeof document !== 'undefined' && (el === document.documentElement || el === document.body)) return false;
        var id = el.id || '';
        if (id === 'root' || id === 'app' || id === '__next') return false;
        return typeof el.childElementCount === 'number' && el.childElementCount <= 6;
    }

    var PERMISSION_PILL_LABELS = {
        'Request Review': '请求审查',
        'Default': '默认',
        'Auto': '自动',
        'Turbo': '极速',
        'Machine': '整机'
    };

    var ICON_FONT_FALLBACK_PATHS = {
        restore_page: ['M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8', 'M3 3v5h5'],
        comment: ['M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z'],
        format_quote: ['M3 21c3 0 7-1 7-8V5c0-1.25-.756-2.017-2-2H4c-1.25 0-2 .75-2 1.972V11c0 1.25.75 2 2 2 1 0 1 0 1 1v1c0 1-1 2-2 2s-1 .008-1 1.031V20c0 1 0 1 1 1z', 'M15 21c3 0 7-1 7-8V5c0-1.25-.757-2.017-2-2h-4c-1.25 0-2 .75-2 1.972V11c0 1.25.75 2 2 2h.75c0 2.25.25 4-2.75 4v3c0 1 0 1 1 1z'],
        laptop_shield: ['M20 16V7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9m16 0H4m16 0 1.28 2.55a1 1 0 0 1-.9 1.45H3.62a1 1 0 0 1-.9-1.45L4 16', 'M12 8l3 1.2v1.8c0 1.6-1.3 2.7-3 3.2-1.7-.5-3-1.6-3-3.2V9.2z']
    };

    function isComposerOrFormFieldAttrHost(el) {
        if (!el || el.nodeType !== 1) return false;
        var tag = el.tagName;
        if (tag === 'INPUT' || tag === 'TEXTAREA') return true;
        if (el.isContentEditable) return true;
        if (el.getAttribute && el.getAttribute('data-lexical-editor') === 'true') return true;
        return false;
    }

    function isCodeOrEditor(node, forAttribute) {
        try {
            if (!node) return false;
            var el = node.nodeType === 1 ? node : node.parentElement;
            if (!el && typeof node.getRootNode === 'function') {
                el = node.getRootNode().host || null;
            }
            if (!el) return false;
            var isFormFieldAttr = Boolean(forAttribute && node.nodeType === 1 && isComposerOrFormFieldAttrHost(el));
            if (isFormFieldAttr) {
                var check = el;
                while (check) {
                    if (typeof check.closest === 'function' && check.closest(ATTR_ONLY_HARD_BLOCK_SELECTOR)) {
                        return true;
                    }
                    var rt = typeof check.getRootNode === 'function' ? check.getRootNode() : null;
                    check = (rt && rt.host) ? rt.host : null;
                }
                return false;
            }
            if (el.isContentEditable) return true;
            if (node.nodeType === 3 && el) {
                if (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT') return true;
                if (el.tagName === 'OPTION' && !el.hasAttribute('value')) return true;
            }
            var active = typeof document !== 'undefined' ? document.activeElement : null;
            if (active && (active.isContentEditable || active.tagName === 'INPUT' || active.tagName === 'TEXTAREA' || (active.getAttribute && active.getAttribute('data-lexical-editor') === 'true')) && (active === el || active.contains(el))) {
                return true;
            }
            while (el) {
                if (el.isContentEditable) return true;
                if (isLeafNotranslate(el)) return true;
                if (typeof el.closest === 'function' && el.closest(CODE_ISOLATION_SELECTOR)) {
                    return true;
                }
                var root = typeof el.getRootNode === 'function' ? el.getRootNode() : null;
                el = (root && root.host) ? root.host : null;
            }
            return false;
        } catch (e) {
            return true;
        }
    }

    function isElementSelfIsolated(el) {
        try {
            if (!el) return false;
            if (el.isContentEditable) return true;
            if (isLeafNotranslate(el)) return true;
            var active = typeof document !== 'undefined' ? document.activeElement : null;
            if (active === el && (active.isContentEditable || active.tagName === 'INPUT' || active.tagName === 'TEXTAREA' || (active.getAttribute && active.getAttribute('data-lexical-editor') === 'true'))) {
                return true;
            }
            if (typeof el.matches === 'function') {
                return el.matches(CODE_ISOLATION_SELECTOR);
            }
            return isCodeOrEditor(el, false);
        } catch (e) {
            return true;
        }
    }

    function lookupDict(s) {
        var k = norm(s);
        return map.get(k) || lowerMap.get(k.toLowerCase()) || null;
    }

    function translateWithShortcut(val) {
        if (!val) return null;
        var match = val.match(/^(.+?)\s*\(((?:Ctrl|Cmd|Alt|Shift|⌘|⌥|⇧|⌃)\+?[^)]*|Enter|Escape|Esc|Space|Tab|Backspace|Delete|⏎|←|→|↑|↓|Aa|ab|\.\*|-|[a-zA-Z])\)$/i);
        if (match) {
            var prefix = match[1].trim();
            var normPref = norm(prefix);
            var transPref = map.get(normPref) || lowerMap.get(normPref.toLowerCase());
            if (transPref) {
                return transPref + ' (' + match[2] + ')';
            }
        }
        return null;
    }

    function isFilePathOrUri(s) {
        if (!s) return false;
        return /^[a-zA-Z]:[\\/]/.test(s) || /^[\\/~].*[\\/]/.test(s) || /[\\/]SKILL\.md/i.test(s) || /[\\/]\.gemini[\\/]/i.test(s) || /^file:\/\//i.test(s);
    }

    var UNIT_MAP = {
        s: '秒',
        m: '分钟',
        h: '小时',
        d: '天',
        w: '周',
        mo: '个月',
        yr: '年'
    };

    var UNIT_ALIAS_TO_KEY = {
        year: 'yr', years: 'yr', yr: 'yr',
        month: 'mo', months: 'mo', mo: 'mo',
        week: 'w', weeks: 'w', w: 'w',
        day: 'd', days: 'd', d: 'd',
        hour: 'h', hours: 'h', h: 'h',
        minute: 'm', minutes: 'm', min: 'm', m: 'm',
        second: 's', seconds: 's', sec: 's', s: 's'
    };

    function formatUsageDuration(value) {
        var text = String(value || '').trim();
        var tokens = /([0-9]+(?:\.[0-9]+)?)\s*(years?|yr|months?|mo|weeks?|w|days?|d|hours?|h|minutes?|min|m|seconds?|sec|s)(?![a-z])/gi;
        var parts = [];
        var end = 0;
        var match;
        while ((match = tokens.exec(text)) !== null) {
            var gap = text.slice(end, match.index);
            if (!/^[\s,]*$/.test(gap) && !(end === 0 && gap.trim() === '<')) return null;
            var unitKey = UNIT_ALIAS_TO_KEY[match[2].toLowerCase()] || 's';
            var name = UNIT_MAP[unitKey];
            parts.push((end === 0 && gap.trim() === '<' ? '<' : '') + match[1] + ' ' + name);
            end = match.index + match[0].length;
        }
        return parts.length && !text.slice(end).trim() ? parts.join(' ') : null;
    }

    function translateLimitLabel(raw) {
        var s = String(raw || '').trim();
        if (/^daily\s+limit$/i.test(s)) return '每日限额';
        if (/^weekly\s+limit$/i.test(s)) return '每周限额';
        if (/^monthly\s+limit$/i.test(s)) return '每月限额';
        var m = s.match(/^([0-9]+)(?:[- ]*(s|sec|seconds?|m|min|minutes?|h|hr|hours?|d|days?|w|wk|weeks?))\s+limit$/i);
        if (m) {
            var unit = m[2].toLowerCase();
            var unitName = /^(?:w|wk|weeks?)$/.test(unit) ? '周'
                : /^(?:d|days?)$/.test(unit) ? '天'
                : /^(?:h|hr|hours?)$/.test(unit) ? '小时'
                : /^(?:m|min|minutes?)$/.test(unit) ? '分钟' : '秒';
            return m[1] + ' ' + unitName + '限额';
        }
        return null;
    }

    function translateResetPart(raw) {
        var reset = String(raw || '').trim().match(/^(?:Resets|Refreshes)\s+in\s+(.+)$/i);
        if (!reset) return null;
        var duration = formatUsageDuration(reset[1]);
        return duration ? (duration + ' 后重置') : null;
    }

    function translateUsageText(value) {
        var combo = value.match(/^(.+?),\s*((?:resets|refreshes)\s+in\s+.+)$/i);
        if (combo) {
            var limitPart = translateLimitLabel(combo[1]) || map.get(combo[1].trim()) || lowerMap.get(combo[1].trim().toLowerCase());
            var resetPart = translateResetPart(combo[2]);
            if (limitPart && resetPart) return limitPart + '，' + resetPart;
        }
        var limitLabel = translateLimitLabel(value);
        if (limitLabel) return limitLabel;
        var remaining = value.match(/^([0-9]+(?:\.[0-9]+)?\s*%|%)\s+left$/i);
        if (remaining) return remaining[1] + ' 剩余';
        var reset = translateResetPart(value);
        if (reset) return reset;
        return null;
    }

    function formatCompactDuration(str) {
        return String(str || '').trim().replace(/(\d+)\s*(d|h|m|s)\b/gi, function (_, num, u) {
            var name = UNIT_MAP[u.toLowerCase()];
            return num + ' ' + (name || u);
        });
    }

    var SCOPED_SWARM_MAP = {
        'Board': '看板',
        'Graph': '关系图',
        'Raw': '原始数据',
        'Reconnecting': '正在重连',
        'Replay': '回放',
        'Follow': '跟随',
        'Latest': '最新',
        'Channels': '频道',
        'Filters': '筛选',
        'Coordinator': '协调器',
        'Waiting': '等待中',
        'Retired': '已退役',
        'Paused': '已暂停',
        'Working...': '工作中...',
        'Working': '工作中',
        'Empty.': '暂无内容。',
        '(empty)': '（空）',
        'stale': '已过期',
        'system:': '系统：',
        'Goal': '目标',
        'Team': '团队',
        'Threads': '工作线',
        'Now': '当前',
        'Progress': '进度',
        'Tasks': '任务',
        'Other': '其他',
        'Moving': '推进中',
        'Reply': '回复',
        'Frames': '画面',
        'All': '全部',
        'all channels': '全部频道',
        'Remote': '远程',
        'updating': '更新中',
        'watching': '监听中',
        'stopped': '已停止',
        'Needs you': '待你处理',
        'Not started': '未开始',
        'Blocked': '受阻',
        'Running': '运行中',
        'Done': '已完成',
        'Open': '打开',
        'Active': '活跃',
        'Killed': '已终止',
        'queued': '排队中',
        'running': '运行中',
        'blocked': '受阻',
        'done': '已完成',
        'active': '活跃',
        'paused': '已暂停',
        'Hive': '蜂巢',
        'Tasks done': '任务已完成',
        'Message just sent': '刚发送消息',
        'Waiting on': '等待中',
        'Stuck': '已卡住',
        'Resting': '休息中',
        'Latest action': '最新动作',
        'Zoom': '缩放'
    };

    var SWARM_UI_SELECTOR = '[data-testid^="swarm-"], .o2, .player, .graph-legend, .raw-toolbar, #tab-overview, #tab-hive, #tab-body-feed, #tab-body-graph, #tab-body-raw, #swarm-title, #replay-label';

    var TOOL_CALL_SECTION_LABELS = {
        'arguments': '参数',
        'output': '输出',
        'result': '结果',
        'response': '响应',
        'input': '输入',
        'parameters': '参数',
        'tool arguments': '工具参数',
        'tool output': '工具输出',
        'tool result': '工具结果',
        'return value': '返回值',
        'tool response': '工具响应',
        'command output': '命令输出'
    };

    function lookupToolCallSectionLabel(valNorm) {
        if (!valNorm) return null;
        var hasColon = valNorm.slice(-1) === ':';
        var base = (hasColon ? valNorm.slice(0, -1) : valNorm).trim().toLowerCase();
        if (!Object.prototype.hasOwnProperty.call(TOOL_CALL_SECTION_LABELS, base)) return null;
        return TOOL_CALL_SECTION_LABELS[base] + (hasColon ? '：' : '');
    }

    function translateTruncatedNotice(valNorm) {
        if (!valNorm) return null;
        var mMore = valNorm.match(/^(\.\.\.\s*)?([\d,]+)\s+more\s+(lines?|characters?|chars?|bytes?|items?),\s*truncated for display\.?$/i);
        if (mMore) {
            var uLow = mMore[3].toLowerCase();
            var uZh = uLow.indexOf('line') === 0 ? '行'
                : (uLow.indexOf('char') === 0 ? '个字符'
                : (uLow.indexOf('byte') === 0 ? '个字节' : '项'));
            return (mMore[1] ? '... ' : '') + '还有 ' + mMore[2] + ' ' + uZh + '，已截断显示。';
        }
        var mBare = valNorm.match(/^(\.\.\.\s*)?truncated for display\.?$/i);
        if (mBare) {
            return (mBare[1] ? '... ' : '') + '已截断显示。';
        }
        return null;
    }

    function isInsideActualThinkingBody(el) {
        if (!el || el.nodeType !== 1) return false;
        var cur = el;
        while (cur && typeof document !== 'undefined' && cur !== document.body && cur !== document.documentElement) {
            var prev = cur.previousElementSibling;
            if (cur.tagName === 'DIV' && prev && typeof prev.matches === 'function' && prev.matches('[data-testid="thinking-collapsible-trigger"]')) {
                var trigText = norm(prev.textContent || '');
                if (/^(?:Thought|Thinking|已思考|正在思考)\b/i.test(trigText)) {
                    return true;
                }
            }
            cur = cur.parentElement;
        }
        return false;
    }

    function isCodeBoxNode(el) {
        if (!el || el.nodeType !== 1) return false;
        return (typeof el.matches === 'function' && el.matches(TOOL_CODE_BOX_SELECTOR)) ||
            (typeof el.querySelector === 'function' && Boolean(el.querySelector(TOOL_CODE_BOX_SELECTOR)));
    }

    function hasAdjacentCodeBlock(el) {
        if (!el || el.nodeType !== 1) return false;
        if ((typeof el.closest === 'function' && el.closest(HARD_CODE_ISOLATION_SELECTOR)) || isInsideActualThinkingBody(el)) return false;
        var cur = el;
        for (var d = 0; cur && d < 3 && typeof document !== 'undefined' && cur !== document.body && cur !== document.documentElement; d++, cur = cur.parentElement) {
            if (d > 0) {
                var chCount = cur.children ? cur.children.length : Array.from(cur.childNodes || []).filter(function (c) { return c.nodeType === 1; }).length;
                if (isCodeBoxNode(cur) || norm(cur.textContent || '').length > 48 || chCount > 4) break;
            }
            if (isCodeBoxNode(cur.nextElementSibling)) return true;
        }
        var parent = el.parentElement;
        if (parent && typeof document !== 'undefined' && parent !== document.body && parent !== document.documentElement) {
            if ((typeof parent.closest === 'function' && parent.closest(HARD_CODE_ISOLATION_SELECTOR)) || isInsideActualThinkingBody(parent)) return false;
            var siblings = parent.children || Array.from(parent.childNodes || []).filter(function (c) { return c.nodeType === 1; });
            if (siblings.length <= 6) {
                for (var i = 0; i < siblings.length; i++) {
                    var sib = siblings[i];
                    if (sib !== el && typeof sib.matches === 'function' && sib.matches('pre, code, .code-block, .hljs, .cm-editor, .monaco-editor')) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    function replaceElementTextNodes(el, newText) {
        if (!el || !newText) return false;
        var tNodes = Array.from(el.childNodes || []).filter(function (c) { return c.nodeType === 3; });
        if (tNodes.length === 0) return false;
        var elChildrenCount = el.children ? el.children.length : Array.from(el.childNodes || []).filter(function (c) { return c.nodeType === 1; }).length;
        if (tNodes.length === 1) {
            if (norm(tNodes[0].nodeValue) !== norm(el.textContent || '')) return false;
            if (tNodes[0].nodeValue !== newText) {
                applyTranslatedText(tNodes[0], newText);
            }
            return true;
        }
        if (elChildrenCount === 0) {
            for (var i = 0; i < tNodes.length; i++) {
                applyTranslatedText(tNodes[i], i === 0 ? newText : '');
            }
            return true;
        }
        return false;
    }

    function translateIsolatedToolCallChrome(container) {
        if (!container || container.nodeType !== 1 || container.isContentEditable) return;
        if (typeof container.matches === 'function' && container.matches(RAW_CODE_ISOLATION_SELECTOR)) return;
        if (typeof container.closest === 'function' && container.closest(RAW_CODE_ISOLATION_SELECTOR)) return;
        if (isInsideActualThinkingBody(container)) return;

        var candidates = [container];
        if (typeof container.querySelectorAll === 'function') {
            var subs = container.querySelectorAll('div, span, p, em, i, strong, b, h1, h2, h3, h4, h5, h6, label, summary, button, dt, dd');
            for (var i = 0; i < subs.length; i++) candidates.push(subs[i]);
        }
        var strictCodeSel = 'pre, code, .code-block, .hljs, .code-line, .line-content, .cm-editor, .monaco-editor, .terminal, .xterm';
        for (var j = 0; j < candidates.length; j++) {
            var el = candidates[j];
            if (!el || el.isContentEditable) continue;
            if (typeof el.matches === 'function' && el.matches(RAW_CODE_ISOLATION_SELECTOR)) continue;
            if (typeof el.closest === 'function' && el.closest(RAW_CODE_ISOLATION_SELECTOR)) continue;
            if (isInsideActualThinkingBody(el)) continue;
            if (typeof el.querySelector === 'function' && el.querySelector(strictCodeSel)) continue;
            var fullNorm = norm(readBoundedText(el, 240, 24));
            if (!fullNorm) continue;
            var truncZh = translateTruncatedNotice(fullNorm);
            if (truncZh) {
                replaceElementTextNodes(el, truncZh);
                continue;
            }
            if (typeof el.closest === 'function' && el.closest(HARD_CODE_ISOLATION_SELECTOR)) continue;
            var secZh = lookupToolCallSectionLabel(fullNorm);
            if (secZh && hasAdjacentCodeBlock(el)) {
                replaceElementTextNodes(el, secZh);
            }
        }
    }

    function isSwarmUiContext(el) {
        try {
            var cur = el && el.nodeType === 1 ? el : (el && el.parentElement) || null;
            if (!cur && el && typeof el.getRootNode === 'function') {
                cur = el.getRootNode().host || null;
            }
            while (cur) {
                if (typeof cur.closest === 'function' && cur.closest(SWARM_UI_SELECTOR)) {
                    return true;
                }
                var root = typeof cur.getRootNode === 'function' ? cur.getRootNode() : null;
                cur = (root && root.host) ? root.host : null;
            }
        } catch (_) {}
        return false;
    }

    function translateSwarmComposite(raw) {
        if (!raw || typeof raw !== 'string') return null;
        var trimmed = raw.trim();
        var m;
        if ((m = trimmed.match(/^([^\s→]+)\s*→\s*([^\s:]+):\s*(\d+)\s+direct(?:,\s*(\d+)\s+via @all)?$/i))) {
            return m[1] + ' → ' + m[2] + '：' + m[3] + ' 次直接提及' + (m[4] ? ('，' + m[4] + ' 次通过 @all') : '');
        }
        if ((m = trimmed.match(/^(\S+)\s+\(not on the roster\)$/i))) {
            return m[1] + '（不在成员名单中）';
        }
        if ((m = trimmed.match(/^Shared\s+(.+?)\s+board(?:\s+(.*))?$/i))) {
            return '共享 ' + m[1] + ' 看板' + (m[2] ? ' ' + m[2] : '');
        }
        if ((m = trimmed.match(/^Runs on\s+(.+)$/))) {
            return '运行于 ' + m[1];
        }
        if ((m = trimmed.match(/^Error:\s*(.+)$/i))) {
            return '错误：' + m[1];
        }
        if ((m = trimmed.match(/^Open\s+(@?[a-z0-9][a-z0-9._-]*)$/))) {
            return '打开 ' + m[1];
        }
        if ((m = trimmed.match(/^Working for\s+(@\S+)$/i))) {
            return '正在为 ' + m[1] + ' 工作';
        }
        if ((m = trimmed.match(/^Waiting on\s+(@\S+)$/i))) {
            return '正在等待 ' + m[1];
        }
        if ((m = trimmed.match(/^Waiting on\s+(\d+)$/i))) {
            return '正在等待 ' + m[1] + ' 位成员';
        }
        if ((m = trimmed.match(/^(\d+)\s+waiting on\s+(@\S+)$/i))) {
            return m[1] + ' 位正在等待 ' + m[2];
        }
        if ((m = trimmed.match(/^(\d+)\s+of\s+(\d+)\s+(?:tasks\s+)?done$/i))) {
            return '已完成 ' + m[1] + ' / ' + m[2] + ' 项';
        }
        if ((m = trimmed.match(/^(\d+)\s+bees?$/i))) {
            return m[1] + ' 位成员';
        }
        if ((m = trimmed.match(/^(\d+)\s+(stuck|needs?\s+you|in\s+review|active|working|waiting|done|threads?\s+open)$/i))) {
            var cnt = m[1];
            var k = m[2].toLowerCase().replace(/\s+/g, ' ');
            if (k === 'stuck') return cnt + ' 项卡住';
            if (k === 'needs you' || k === 'need you') return cnt + ' 项待您处理';
            if (k === 'in review') return cnt + ' 项审查中';
            if (k === 'active') return cnt + ' 项活跃';
            if (k === 'working') return cnt + ' 个工作中';
            if (k === 'waiting') return cnt + ' 个等待中';
            if (k === 'done') return cnt + ' 个已完成';
            return cnt + ' 条工作线进行中';
        }
        if ((m = trimmed.match(/^(Thinking|Latest action):\s*([\s\S]+)$/))) {
            return (m[1] === 'Thinking' ? '思考中：' : '最新动作：') + m[2];
        }
        if ((m = trimmed.match(/^last seen\s+(.+)\s+ago$/i))) {
            return '最近活跃于 ' + formatCompactDuration(m[1]) + ' 前';
        }
        if ((m = trimmed.match(/^@(\S+)\s+(ran out of quota|looks stuck|hit an error)$/i))) {
            var ak = m[2].toLowerCase();
            var amsg = ak === 'ran out of quota' ? ' 配额已耗尽' : (ak === 'looks stuck' ? ' 似乎卡住了' : ' 发生错误');
            return '@' + m[1] + amsg;
        }
        if (!raw.includes('·') && !raw.includes('\n')) return null;
        var changed = false;
        var lines = raw.split('\n').map(function (line) {
            var ln = norm(line);
            if (map.has(ln)) {
                changed = true;
                return map.get(ln);
            }
            if (line.indexOf(' · ') === -1) return line;
            return line.split(' · ').map(function (seg) {
                var s = seg.trim();
                if (Object.prototype.hasOwnProperty.call(SCOPED_SWARM_MAP, s)) {
                    changed = true;
                    return SCOPED_SWARM_MAP[s];
                }
                if (/^\d+\s+posts?$/i.test(s)) { changed = true; return s.replace(/^(\d+)\s+posts?$/i, '$1 条消息'); }
                if (/^\d+\s+members?$/i.test(s)) { changed = true; return s.replace(/^(\d+)\s+members?$/i, '$1 位成员'); }
                if (/^\d+\s+frames?$/i.test(s)) { changed = true; return s.replace(/^(\d+)\s+frames?$/i, '$1 帧'); }
                if (/^\d+\s+steps?$/i.test(s)) { changed = true; return s.replace(/^(\d+)\s+steps?$/i, '$1 步'); }
                if (/^\d+\s+unread$/i.test(s)) { changed = true; return s.replace(/^(\d+)\s+unread$/i, '$1 条未读'); }
                if (/^runs on\s+(.+)$/i.test(s)) { changed = true; return s.replace(/^runs on\s+(.+)$/i, '运行于 $1'); }
                return seg;
            }).join(' · ');
        });
        return changed ? lines.join('\n') : null;
    }

    function translatePermissionChoice(value) {
        if (typeof value !== 'string') return null;
        var saveRule = value.match(/^\s*Yes,\s+save rule for\s+('[\s\S]*'|"[\s\S]*")\s+(in this conversation|globally)\s*$/i);
        if (saveRule) {
            var pattern = saveRule[1];
            return saveRule[2].toLowerCase() === 'in this conversation'
                ? ('是，在此会话中为 ' + pattern + ' 保存规则')
                : ('是，全局为 ' + pattern + ' 保存规则');
        }
        var match = value.match(/^\s*Yes,\s+and always allow\s+([\s\S]+)$/i);
        if (!match || /^in this (?:project|conversation)$/i.test(norm(match[1]))) return null;
        var scoped = match[1].match(/^('[\s\S]*'|"[\s\S]*")\s+in this (project|conversation)\s*$/i);
        var command = scoped ? scoped[1] : match[1].trimEnd();
        var scope = scoped && scoped[2] ? scoped[2].toLowerCase() : '';
        if (scope === 'conversation') return '是，且在此会话中始终允许运行 ' + command;
        if (scope === 'project') return '是，且在此项目中始终允许运行 ' + command;
        return '是，且始终允许运行 ' + command;
    }

    var ENTITY_NOUN_MAP = {
        project: '项目', projects: '项目',
        workspace: '工作区', workspaces: '工作区',
        folder: '文件夹', folders: '文件夹',
        rule: '规则', rules: '规则',
        workflow: '工作流', workflows: '工作流',
        agent: '智能体', agents: '智能体',
        subagent: '子智能体', subagents: '子智能体',
        group: '分组', bundle: '套件', bundles: '套件',
        plugin: '插件', plugins: '插件',
        skill: '技能', skills: '技能',
        server: '服务器', servers: '服务器',
        'mcp server': 'MCP 服务器', 'mcp servers': 'MCP 服务器',
        site: '网站', sites: '网站',
        host: '主机', hosts: '主机',
        account: '账户', secret: '密钥',
        shortcut: '快捷键', shortcuts: '快捷键',
        conversation: '会话', conversations: '会话',
        'side question': '侧边提问',
        automation: '自动化任务', 'scheduled task': '定时任务',
        task: '任务', tasks: '任务',
        file: '文件', files: '文件',
        tab: '标签页', window: '窗口', panel: '面板', terminal: '终端',
        recording: '录音', recordings: '录音', voice: '声音',
        model: '模型', models: '模型',
        environment: '环境', artifact: '产物', plan: '计划',
        comment: '评论', preview: '预览', browser: '浏览器',
        'virtual machine': '虚拟机', cookies: 'Cookie',
        app: '应用', apps: '应用',
        command: '命令', commands: '命令',
        result: '结果', results: '结果',
        item: '项目', items: '项目',
        extension: '扩展', extensions: '扩展',
        tool: '工具', tools: '工具'
    };

    var ACTION_VERB_MAP = {
        add: '添加', cancel: '取消', close: '关闭', configure: '配置',
        connect: '连接', delete: '删除', disconnect: '断开连接', enable: '启用',
        install: '安装', new: '新建', open: '打开', reconnect: '重新连接',
        remove: '移除', restart: '重启', stop: '停止', toggle: '切换', view: '查看'
    };

    function translateNoun(word) {
        var k = norm(word);
        var low = k.toLowerCase();
        if (Object.prototype.hasOwnProperty.call(ENTITY_NOUN_MAP, low)) {
            return ENTITY_NOUN_MAP[low];
        }
        return lookupDict(k) || k;
    }

    var MONTH_NAME_TO_NUM = {
        january: 1, jan: 1, february: 2, feb: 2, march: 3, mar: 3, april: 4, apr: 4,
        may: 5, june: 6, jun: 6, july: 7, jul: 7, august: 8, aug: 8,
        september: 9, sept: 9, sep: 9, october: 10, oct: 10, november: 11, nov: 11, december: 12, dec: 12
    };

    function formatEnglishDate(raw) {
        var s = String(raw || '').trim();
        var m = s.match(/^([A-Za-z]+)\.?\s+(\d{1,2})(?:st|nd|rd|th)?,\s*(\d{4})$/i);
        if (m) {
            var mon = MONTH_NAME_TO_NUM[m[1].toLowerCase()];
            if (mon) return m[3] + ' 年 ' + mon + ' 月 ' + parseInt(m[2], 10) + ' 日';
        }
        m = s.match(/^(\d{1,2})(?:st|nd|rd|th)?\s+([A-Za-z]+)\.?\s+(\d{4})$/i);
        if (m) {
            var mon2 = MONTH_NAME_TO_NUM[m[2].toLowerCase()];
            if (mon2) return m[3] + ' 年 ' + mon2 + ' 月 ' + parseInt(m[1], 10) + ' 日';
        }
        m = s.match(/^(\d{4})-(\d{2})-(\d{2})$/);
        if (m) return m[1] + ' 年 ' + parseInt(m[2], 10) + ' 月 ' + parseInt(m[3], 10) + ' 日';
        m = s.match(/^([A-Za-z]+)\.?\s+(\d{1,2})(?:st|nd|rd|th)?$/i);
        if (m) {
            var mon3 = MONTH_NAME_TO_NUM[m[1].toLowerCase()];
            if (mon3) return mon3 + ' 月 ' + parseInt(m[2], 10) + ' 日';
        }
        return s;
    }

    function formatPlanAudience(raw) {
        var s = String(raw || '').trim();
        var low = s.toLowerCase();
        var audienceMap = {
            'all users': '所有用户', 'everyone': '所有用户',
            'your current plan': '您当前的方案', 'your plan': '您的方案',
            'free tier': '免费版', 'free users': '免费版用户',
            'paid plans': '付费方案', 'paid users': '付费用户',
            'pro users': 'Pro 用户', 'pro plan': 'Pro 方案',
            'ultra users': 'Ultra 用户', 'ultra plan': 'Ultra 方案',
            'plus users': 'Plus 用户', 'enterprise users': '企业版用户',
            'team users': '团队版用户', 'early access': '抢先体验用户',
            'google ai pro': 'Google AI Pro', 'google ai ultra': 'Google AI Ultra',
            'ai pro': 'AI Pro', 'ai ultra': 'AI Ultra'
        };
        if (Object.prototype.hasOwnProperty.call(audienceMap, low)) return audienceMap[low];
        if (/\s+and\s+/i.test(s)) {
            return s.split(/\s+and\s+/i).map(function (p) { return formatPlanAudience(p); }).join(' 和 ');
        }
        return s;
    }

    function formatModelAvailability(model, timing, aud) {
        return model + (/^now$/i.test(timing) ? ' 现已向 ' : ' 目前已向 ') + formatPlanAudience(aud) + ' 开放';
    }

    var REACTION_LABEL_MAP = {
        'thumbs up': '赞',
        'thumbs down': '踩',
        'eyes': '关注',
        'heart': '爱心'
    };

    function translateReactionLabel(raw) {
        var k = norm(raw).toLowerCase();
        return Object.prototype.hasOwnProperty.call(REACTION_LABEL_MAP, k) ? REACTION_LABEL_MAP[k] : raw;
    }

    // 与桌面端保持一致，且按用户要求不翻译 "3h/2d/5d/now" 和 "Low/Medium/High/XHigh"
    var DYNAMIC_RULES = [
        [/^Show\s+(\d+)\s+more(\s+(results?|items?|commands?|options?))?(\.\.\.|…)?$/i, function (m, num, p2, type, ell) {
            var tail = ell || '';
            if (type) {
                if (/result/i.test(type)) return '显示另外 ' + num + ' 个结果' + tail;
                if (/command/i.test(type)) return '显示另外 ' + num + ' 个命令' + tail;
                if (/item/i.test(type)) return '显示另外 ' + num + ' 个项目' + tail;
                if (/option/i.test(type)) return '显示另外 ' + num + ' 个选项' + tail;
            }
            return '显示另外 ' + num + ' 个' + tail;
        }],
        [/^Show\s+(\d+)\s+breakdown(s)?$/i, function (m, num) { return '显示 ' + num + ' 项细目'; }],
        [/^Hide\s+breakdown(s)?$/i, function () { return '收起细目'; }],
        [/^Show\s+breakdown(s)?$/i, function () { return '显示细目'; }],
        [/^(?:\+\s*)?See\s+(\d+)\s+more(?:\s+(.+))?$/i, function (m, num) { return (/^\+/.test(m) ? '+ ' : '') + '展开另外 ' + num + ' 项'; }],
        [/^See\s+more\s+in\s+(.+)$/i, function (m, name) { return '在 ' + name + ' 中展开更多'; }],
        [/^See all\s*\((\d+)\)$/i, function (m, num) { return '显示全部 (' + num + ')'; }],
        [/^Show all\s*\((\d+)\)$/i, function (m, n) { return '显示全部 (' + n + ')'; }],
        [/^(?:(Permanently delete)\s+)?(.+?)\s+including\s+(\d+)\s+active conversations?([.。])?$/i, function (m, del, name, count, dot) {
            return (del ? '永久删除 ' : '') + name + '（包含 ' + count + ' 个活跃会话）' + (dot ? '。' : '');
        }],
        [/^including\s+(\d+)\s+active conversations?([.。])?$/i, function (m, count, dot) { return '包含 ' + count + ' 个活跃会话' + (dot ? '。' : ''); }],
        [/^(\d+)\s+active conversations?([.。])?$/i, function (m, count, dot) { return count + ' 个活跃会话' + (dot ? '。' : ''); }],
        [/^Marked\s+(\d+)\s+conversations?\s+as\s+read$/i, function (m, count) { return '已将 ' + count + ' 个会话标记为已读'; }],
        [/^No more older messages,\s*showing\s+(\d+)\s+of\s+(\d+)$/i, function (m, a, b) { return '没有更多历史消息，当前显示 ' + a + ' / ' + b + ' 条'; }],
        [/^Load older messages,\s*showing\s+(\d+)\s+of\s+(\d+)$/i, function (m, a, b) { return '加载更早的消息，当前显示 ' + a + ' / ' + b + ' 条'; }],
        [/^Hey\s+(.+?),\s+what should we build today\??$/i, function (m, name) {
            return name.trim().toLowerCase() === 'there' ? '嗨，今天我们要构建什么？' : ('嗨 ' + name.trim() + '，今天我们要构建什么？');
        }],
        [/^Welcome back,\s*(.+?)\.\s*Where should we pick up\??$/i, function (m, name) { return '欢迎回来，' + name.trim() + '。我们从哪里继续？'; }],
        [/^Welcome back\.\s*Where should we pick up\??$/i, function () { return '欢迎回来。我们从哪里继续？'; }],
        [/^Good to see you,\s*(.+?)\.\s*What's next\??$/i, function (m, name) { return '很高兴见到您，' + name.trim() + '。接下来做什么？'; }],
        [/^Good to see you\.\s*What's next\??$/i, function () { return '很高兴见到您。接下来做什么？'; }],
        [/^Send message\s+(Enter|⏎|\u23ce)$/i, function (m, key) { return '发送消息 ' + key; }],
        [/^Queue message\s+(Enter|⏎|\u23ce)$/i, function (m, key) { return '排队发送消息 ' + key; }],
        [/^Send all\s*\((\d+)\)$/i, function (m, num) { return '全部发送 (' + num + ')'; }],
        [/^(?:Refreshes|You have (?:used (?:some|all) of|reached) your (?:weekly|5-hour) limit, it will fully refresh) in (\d+) days?, (\d+) hours?\.?$/i, function (m, d, h) { return d + ' 天 ' + h + ' 小时后刷新'; }],
        [/^(?:Refreshes|You have (?:used (?:some|all) of|reached) your (?:weekly|5-hour) limit, it will fully refresh) in (\d+) hours?, (\d+) minutes?\.?$/i, function (m, h, min) { return h + ' 小时 ' + min + ' 分钟后刷新'; }],
        [/^(?:Refreshes|You have (?:used (?:some|all) of|reached) your (?:weekly|5-hour) limit, it will fully refresh) in (\d+) days?\.?$/i, function (m, d) { return d + ' 天后刷新'; }],
        [/^(?:Refreshes|You have (?:used (?:some|all) of|reached) your (?:weekly|5-hour) limit, it will fully refresh) in (\d+) hours?\.?$/i, function (m, h) { return h + ' 小时后刷新'; }],
        [/^(?:Refreshes|You have (?:used (?:some|all) of|reached) your (?:weekly|5-hour) limit, it will fully refresh) in (\d+) minutes?\.?$/i, function (m, min) { return min + ' 分钟后刷新'; }],
        [/^(?:Refreshes|You have (?:used (?:some|all) of|reached) your (?:weekly|5-hour) limit, it will fully refresh) in less than a minute\.?$/i, function () { return '不到 1 分钟后刷新'; }],
        [/^(?:Refreshes|You have (?:used (?:some|all) of|reached) your (?:weekly|5-hour) limit, it will fully refresh) in a few seconds\.?$/i, function () { return '几秒后刷新'; }],
        [/^Available AI Credits:\s*(.+)$/i, function (m, val) { return '可用 AI 额度：' + val; }],
        [/^Models within this group:\s*(.+)$/i, function (m, models) { return '此分组包含的模型：' + models; }],
        [/^(.+?)\s+(Weekly|Daily|Monthly|Five[- ]Hour|5[- ]Hour)\s+Limit$/i, function (m, prefix, unit) {
            var u = unit.toLowerCase();
            var uSc = u === 'weekly' ? '每周限额' : u === 'daily' ? '每日限额' : u === 'monthly' ? '每月限额' : '5 小时限额';
            return prefix + ' ' + uSc;
        }],
        [/^(\d+) (subagents\/tasks|subagents?|tasks?) running$/i, function (m, n, kind) {
            var k = kind.toLowerCase();
            var lSc = k === 'subagents/tasks' ? ' 个子智能体/任务' : (k.indexOf('subagent') === 0 ? ' 个子智能体' : ' 个任务');
            return n + lSc + '运行中';
        }],
        [/^(\d+) subagents? blocked$/i, function (m, n) { return n + ' 个子智能体受阻'; }],
        [/^Learn more about (.+)$/i, function (m, p) {
            var pLow = p.toLowerCase();
            var translated = pLow === 'default' ? '默认 (Default)'
                : pLow === 'inherit global' ? '继承全局 (Inherit Global)'
                : pLow === 'full machine' ? '全机访问 (Full Machine)'
                : pLow === 'turbo mode' ? '极速模式 (Turbo Mode)'
                : pLow === 'custom' ? '自定义 (Custom)'
                : (lookupDict(p) || p);
            return '了解更多关于 ' + translated + ' 的信息';
        }],
        [/^Yes, allow downloads from (.+) for this run$/i, function (m, site) { return '是，本次运行允许从 ' + site + ' 下载'; }],
        [/^Yes, allow downloads from (.+) in this conversation$/i, function (m, site) { return '是，在此会话中允许从 ' + site + ' 下载'; }],
        [/^Yes, always allow downloads from (.+)$/i, function (m, site) { return '是，始终允许从 ' + site + ' 下载'; }],
        [/^Yes, allow (.+) in this conversation$/i, function (m, target) { return '是，在此会话中允许 ' + target; }],
        [/^Yes, always allow (.+)$/i, function (m, target) { return '是，始终允许 ' + target; }],
        [/^(\d+) tools? enabled$/i, function (m, num) { return num + ' 个工具已启用'; }],
        [/^(\d+)\s+tools?$/i, function (m, num) { return num + ' 个工具'; }],
        [/^(\d+)\s+tools?\s+excluded$/i, function (m, num) { return num + ' 个工具已排除'; }],
        [/^Version\s+([\d.]+)$/i, function (m, v) { return '版本 ' + v; }],
        // 带 ago 的时间戳按桌面端规则翻译，例如 "2m ago" -> "2分钟前"；不翻译裸的 "3h"/"2d"/"now"
        [/^(\d+)(s|m|h|d|w|mo|yr)\s+ago$/i, function (m, num, unit) {
            var zh = UNIT_MAP[unit.toLowerCase()];
            return num + (zh || unit) + '前';
        }],
        [/^Send feedback as(\s+(.+))?$/i, function (m, p1, email) {
            return email ? ('以 ' + email + ' 身份发送反馈') : '以如下身份发送反馈：';
        }],
        [/^(Thought|Thinking|Worked) for\s+(.+)$/i, function (m, verb, rest) {
            var vZh = /^Thought/i.test(verb) ? '已思考 ' : (/^Thinking/i.test(verb) ? '正在思考 ' : '已工作 ');
            var durPart = rest.trim();
            var updateSuffix = '';
            var updMatch = durPart.match(/^(.*?)\s*·\s*(\d+)\s+updates?$/i);
            if (updMatch) {
                durPart = updMatch[1].trim();
                updateSuffix = ' · ' + updMatch[2] + ' 项更新';
            }
            var dZh = durPart
                .replace(/(\d+)\s*h(?:ours?|r)?(?![a-z])/gi, '$1 小时')
                .replace(/(\d+)\s*m(?:inutes?|in)?(?![a-z])/gi, '$1 分钟')
                .replace(/(\d+)\s*s(?:econds?|ec)?(?![a-z])/gi, '$1 秒');
            return vZh + dZh + updateSuffix;
        }],
        [/^(?:(·\s*))?(\d+)\s+updates?$/i, function (m, dot, num) { return (dot ? ' · ' : '') + num + ' 项更新'; }],
        [/^Step\s+(\d+)\s+of\s+(\d+)$/i, function (m, a, b) { return '第 ' + a + ' 步，共 ' + b + ' 步'; }],
        [/^\+(\d+)\s+more$/i, function (m, num) { return '另外 +' + num + ' 项'; }],
        [/^Stop\s+(\d+)\s+agents?\?$/i, function (m, count) { return '要停止 ' + count + ' 个智能体吗？'; }],
        [/^(?:(?:Exploring|Explored|Editing|Edited|Running|Ran|Searching|Searched|Using|Used|Reading|Read|Writing|Wrote|Viewing|Viewed|Checking|Checked)(?:\s+(?:(?:\d+\s+)?(?:files?|folders?|searches?|commands?|tasks?|pages?|browsers?|images?|actions?|artifacts?|tools?|web|mcp tools?)))?|\d+\s+(?:files?|folders?|searches?|commands?|tasks?|pages?|browsers?|images?|actions?|artifacts?|tools?|mcp tools?))(?:\s*,\s*(?:(?:Exploring|Explored|Editing|Edited|Running|Ran|Searching|Searched|Using|Used|Reading|Read|Writing|Wrote|Viewing|Viewed|Checking|Checked)(?:\s+(?:(?:\d+\s+)?(?:files?|folders?|searches?|commands?|tasks?|pages?|browsers?|images?|actions?|artifacts?|tools?|web|mcp tools?)))?|\d+\s+(?:files?|folders?|searches?|commands?|tasks?|pages?|browsers?|images?|actions?|artifacts?|tools?|mcp tools?)))*$/i, function (m) {
            if (m.indexOf(',') === -1 && !/\s+(?:files?|folders?|searches?|commands?|tasks?|pages?|browsers?|images?|actions?|artifacts?|tools?|web|mcp tools?)$/i.test(m)) {
                return m;
            }
            var verbMap = {
                exploring: '正在探索', explored: '已探索', editing: '正在编辑', edited: '已编辑',
                running: '正在运行', ran: '已运行', searching: '正在搜索', searched: '已搜索',
                using: '正在使用', used: '已使用', reading: '正在读取', read: '已读取',
                writing: '正在写入', wrote: '已写入', viewing: '正在查看', viewed: '已查看',
                checking: '正在检查', checked: '已检查'
            };
            var nounMap = {
                file: '文件', files: '文件', folder: '文件夹', folders: '文件夹', search: '搜索', searches: '搜索',
                command: '命令', commands: '命令', task: '任务', tasks: '任务', page: '网页', pages: '网页',
                browser: '浏览器', browsers: '浏览器', image: '图片', images: '图片', action: '操作', actions: '操作',
                artifact: '工件', artifacts: '工件', tool: '工具', tools: '工具', web: '网页', 'mcp tool': 'MCP 工具', 'mcp tools': 'MCP 工具'
            };
            var countNounMap = {
                file: '个文件', files: '个文件', folder: '个文件夹', folders: '个文件夹', search: '次搜索', searches: '次搜索',
                command: '个命令', commands: '个命令', task: '个任务', tasks: '个任务', page: '个网页', pages: '个网页',
                browser: '次浏览器操作', browsers: '次浏览器操作', image: '张图片', images: '张图片', action: '项操作', actions: '项操作',
                artifact: '个工件', artifacts: '个工件', tool: '个工具', tools: '个工具', 'mcp tool': '个 MCP 工具', 'mcp tools': '个 MCP 工具'
            };
            return m.split(/\s*,\s*/).map(function (part) {
                var pm = part.trim().match(/^(?:(Exploring|Explored|Editing|Edited|Running|Ran|Searching|Searched|Using|Used|Reading|Read|Writing|Wrote|Viewing|Viewed|Checking|Checked)(?:\s+(?:(\d+)\s+)?(files?|folders?|searches?|commands?|tasks?|pages?|browsers?|images?|actions?|artifacts?|tools?|web|mcp tools?))?|(\d+)\s+(files?|folders?|searches?|commands?|tasks?|pages?|browsers?|images?|actions?|artifacts?|tools?|mcp tools?))$/i);
                if (!pm) return part;
                if (pm[4]) return pm[4] + ' ' + (countNounMap[pm[5].toLowerCase()] || pm[5]);
                var v = verbMap[pm[1].toLowerCase()] || pm[1];
                if (pm[2]) return v + ' ' + pm[2] + ' ' + (countNounMap[pm[3].toLowerCase()] || pm[3]);
                if (pm[3]) return v + (nounMap[pm[3].toLowerCase()] || pm[3]);
                return v;
            }).join('，');
        }],
        [/^Thinking \((\d+)s\)\.\.\.$/i, function (m, s) { return '正在思考 (' + s + ' 秒)...'; }],
        [/^Still thinking,\s*(\d+) seconds$/i, function (m, s) { return '仍在思考，' + s + ' 秒'; }],
        [/^Working\s*·\s*(\d+)s$/i, function (m, s) { return '工作中 · ' + s + ' 秒'; }],
        [/^Using browser(?:\s*·\s*(.+?))?(?:\s*\((\d+)s\))?$/i, function (m, action, s) {
            return '正在使用浏览器' + (action ? (' · ' + (lookupDict(action) || action)) : '') + (s ? (' (' + s + ' 秒)') : '');
        }],
        [/^Turn\s+(\d+)\s+of\s+(\d+)$/i, function (m, c, tot) { return '第 ' + c + ' 轮（共 ' + tot + ' 轮）'; }],
        [/^Go to turn\s+(\d+)\s+of\s+(\d+)$/i, function (m, c, tot) { return '跳至第 ' + c + ' / ' + tot + ' 轮'; }],
        [/^(\d+)\s+attachments?$/i, function (m, n) { return n + ' 个附件'; }],
        [/^(\d+)\s+of\s+(\d+)$/i, function (m, a, b) { return a + ' / ' + b; }],
        [/^(\d+)\s+archived conversations?$/i, function (m, n) { return n + ' 个已归档会话'; }],
        [/^(\d+)\s+background tasks?$/i, function (m, n) { return n + ' 个后台任务'; }],
        [/^(\d+)\s+browser steps?$/i, function (m, n) { return n + ' 个浏览器步骤'; }],
        [/^(\d+)\s+models?\s+selected$/i, function (m, n) { return '已选择 ' + n + ' 个模型'; }],
        [/^(\d+)\s+waiting on you$/i, function (m, n) { return n + ' 项待您处理'; }],
        [/^(\d+)\s+Files?\s+With Changes$/i, function (m, n) { return n + ' 个文件有更改'; }],
        [/^(\d+)\s+files?\s+changed(?:\s+([+-]\d+(?:\s*[+-]\d+)?))?$/i, function (m, n, diff) { return n + ' 个文件已更改' + (diff ? (' ' + diff) : ''); }],
        [/^(\d+)\s*\/\s*(\d+)\s+steps?$/i, function (m, done, total) { return done + '/' + total + ' 步骤'; }],
        [/^(\d+)\s+lines?\s+added,\s*(\d+)\s+lines?\s+removed$/i, function (m, a, b) { return '新增 ' + a + ' 行，删除 ' + b + ' 行'; }],
        [/^Ran command:\s*(.+)$/i, function (m, cmd) { return '已运行命令：' + cmd; }],
        [/^Used MCP tool:\s*(.+)$/i, function (m, tool) { return '已使用 MCP 工具：' + tool; }],
        [/^Used tool:\s*(.+)$/i, function (m, tool) { return '已使用工具：' + tool; }],
        [/^Viewed (.+)$/i, function (m, target) { return '已查看 ' + target; }],
        [/^Listed directory (.+)$/i, function (m, dir) { return '已列出目录 ' + dir; }],
        [/^Read URL:\s*(.+)$/i, function (m, u) { return '已读取 URL：' + u; }],
        [/^Invoked subagent:\s*(.+)$/i, function (m, name) { return '已调用子智能体：' + name; }],
        [/^Agent finished:\s*(.+)$/i, function (m, summary) { return '智能体已完成：' + summary; }],
        [/^Sort and filter conversations\s*\((\d+)\s+active\)$/i, function (m, n) { return '排序和筛选会话 (' + n + ' 个已启用)'; }],
        [/^Scroll to Bottom\s*\((\d+)\s+unread\)$/i, function (m, n) { return '滚动到底部 (' + n + ' 条未读)'; }],
        [/^(\d+)\s+repl(?:y|ies)$/i, function (m, n) { return n + ' 条回复'; }],
        [/^(\d+\+?)\s+match(?:es)?$/i, function (m, n) { return n + ' 个匹配项'; }],
        [/^Connecting to\s+(.+?)(\.\.\.|…)?$/i, function (m, host, ell) { return '正在连接到 ' + host + (ell || ''); }],
        [/^Connected to\s+(.+)$/i, function (m, host) { return '已连接到 ' + host; }],
        [/^Where the agent runs,\s*current:\s*(.+)$/i, function (m, rest) {
            var rNorm = norm(rest);
            var r = lookupDict(rNorm) || rNorm.replace(/^Remote$/i, '远程').replace(/^This computer$/i, '此电脑');
            return '智能体运行位置，当前：' + r;
        }],
        [/^Agent permissions preset selector,\s*current:\s*(.+)$/i, function (m, p) { return '智能体权限预设选择器，当前：' + (lookupDict(p) || p); }],
        [/^(.+?)\s+is\s+(currently|now)\s+available\s+(to|on)\s+(.+?)\.\s+(.+?)\s+will no longer be available on your current plan starting on\s+(.+?)(\.)?$/i, function (m, model, timing, prep, aud, model2, dateStr, dot) {
            var subj = /^it$/i.test(model2.trim()) ? '它' : model2.trim();
            return formatModelAvailability(model, timing, aud) + '。' + subj + ' 将自 ' + formatEnglishDate(dateStr) + ' 起不再在您当前的方案中提供' + (dot ? '。' : '');
        }],
        [/^(.+?)\s+is\s+(currently|now)\s+available\s+(to|on)\s+(.+?)(\.)?$/i, function (m, model, timing, prep, aud, dot) {
            return formatModelAvailability(model, timing, aud) + (dot ? '。' : '');
        }],
        [/^(.+?)\s+will no longer be available on your current plan starting on\s+(.+?)(\.)?$/i, function (m, model, dateStr, dot) {
            return model + ' 将自 ' + formatEnglishDate(dateStr) + ' 起不再在您当前的方案中提供' + (dot ? '。' : '');
        }],
        [/^Leaving on\s+([A-Za-z]+\.?\s+\d{1,2}(?:st|nd|rd|th)?(?:,\s*\d{4})?|\d{1,2}(?:st|nd|rd|th)?\s+[A-Za-z]+\.?(?:\s+\d{4})?|\d{4}-\d{2}-\d{2})(\.)?$/i, function (m, dateStr, dot) {
            var dFmt = formatEnglishDate(dateStr);
            return '将于 ' + dFmt + (/[\u4e00-\u9fff]$/.test(dFmt) ? '' : ' ') + '下线' + (dot ? '。' : '');
        }],
        [/^(?:(·\s*))?Exited with code\s+(-?\d+)$/i, function (m, dot, code) { return (dot ? '· ' : '') + '已退出，退出码 ' + code; }],
        [/^(.+?)\.\s*View site information$/i, function (m, summary) { return summary + '。查看站点信息'; }],
        [/^(.+?)\s+\((\d+)\),\s*click to remove your reaction$/i, function (m, r, n) { return translateReactionLabel(r) + ' (' + n + ')，点击移除您的回应'; }],
        [/^Uploading\s+(.+?)(\.\.\.|…)?$/i, function (m, item, ell) { return '正在上传 ' + item + (ell || ''); }],
        [/^No settings match\s+[“"](.+?)[”"]$/i, function (m, q) { return '没有匹配“' + q + '”的设置'; }],
        [/^No (plugins|skills|rules|agents|bundles|sites|results|items|servers|commands|hosts|conversations|workflows|shortcuts|apps|files|folders|projects|workspaces|mcp servers|models|extensions|tools) found for(?:\s+"([^"]*)"\s*\.?|\s*:?\s*)$/i, function (m, kind, query) {
            var kZh = translateNoun(kind);
            if (query !== undefined) return '未找到与“' + query + '”匹配的' + kZh;
            return '未找到匹配的' + kZh + '：';
        }],
        [/^(Running|Ran|Searching|Searched|Analyzing|Analyzed|Reading|Editing|Edited|Writing|Wrote|Creating|Created|Deleting|Deleted|Viewing|Listing|Listed|Checking|Checked|Calling|Called|Invoking|Invoked|Executing|Executed|Fetching|Fetched|Updating|Updated|Waiting for)\s+(.+)$/, function (m, verb, rest) {
            var restTrim = rest.trim();
            if (!restTrim || restTrim.length > 100 || /[.!?。！？]$/.test(restTrim)) return m;
            if (verb === 'Waiting for' && /^you\b/i.test(restTrim)) return m;
            var verbMap = {
                Running: '正在运行', Ran: '已运行', Searching: '正在搜索', Searched: '已搜索',
                Analyzing: '正在分析', Analyzed: '已分析', Reading: '正在读取',
                Editing: '正在编辑', Edited: '已编辑', Writing: '正在写入', Wrote: '已写入',
                Creating: '正在创建', Created: '已创建', Deleting: '正在删除', Deleted: '已删除',
                Viewing: '正在查看', Listing: '正在列出', Listed: '已列出',
                Checking: '正在检查', Checked: '已检查', Calling: '正在调用', Called: '已调用',
                Invoking: '正在调用', Invoked: '已调用', Executing: '正在执行', Executed: '已执行',
                Fetching: '正在获取', Fetched: '已获取', Updating: '正在更新', Updated: '已更新',
                'Waiting for': '正在等待'
            };
            var vZh = verbMap[verb];
            if (!vZh) return m;
            var formattedRest = restTrim.replace(/(\s+)((?:\d+(?:d|h|m|s)\s*)+)$/i, function (_, sp, dur) {
                return sp + formatCompactDuration(dur);
            });
            return vZh + ' ' + formattedRest;
        }],
        [/^(\.\.\.\s*)?([\d,]+)\s+more\s+(lines?|characters?|chars?|bytes?|items?),\s*truncated for display\.?$/i, function (m, ell, num, unit) {
            var uLow = unit.toLowerCase();
            var uZh = uLow.indexOf('line') === 0 ? '行' : (uLow.indexOf('char') === 0 ? '个字符' : (uLow.indexOf('byte') === 0 ? '个字节' : '项'));
            return (ell ? '... ' : '') + '还有 ' + num + ' ' + uZh + '，已截断显示。';
        }],
        [/^(\.\.\.\s*)?truncated for display\.?$/i, function (m, ell) { return (ell ? '... ' : '') + '已截断显示。'; }],
        [/^(Add|Cancel|Close|Configure|Connect|Delete|Disconnect|Enable|Install|New|Open|Reconnect|Remove|Restart|Stop|Toggle|View)\s+(?:the\s+)?([a-zA-Z][a-zA-Z ]{1,30})(\??)$/i, function (m, verb, noun, qMark) {
            var nLow = norm(noun).toLowerCase();
            if (!Object.prototype.hasOwnProperty.call(ENTITY_NOUN_MAP, nLow)) return m;
            var vZh = ACTION_VERB_MAP[verb.toLowerCase()];
            if (!vZh) return m;
            return vZh + ENTITY_NOUN_MAP[nLow] + (qMark ? '吗？' : '');
        }]
    ];

    var MAX_EXACT_DYNAMIC_CACHE = 8000;
    function exactDynamicCacheSet(key, val) {
        if (EXACT_DYNAMIC_CACHE.has(key)) {
            EXACT_DYNAMIC_CACHE.delete(key);
        } else if (EXACT_DYNAMIC_CACHE.size >= MAX_EXACT_DYNAMIC_CACHE) {
            var first = EXACT_DYNAMIC_CACHE.keys().next();
            if (!first.done) EXACT_DYNAMIC_CACHE.delete(first.value);
        }
        EXACT_DYNAMIC_CACHE.set(key, val);
    }

    function translateExactOrDynamic(t) {
        if (!t || !HAS_LATIN_RE.test(t) || EXCLUDED_EXACT_KEYS.has(t)) return null;
        if (EXACT_DYNAMIC_CACHE.has(t)) return EXACT_DYNAMIC_CACHE.get(t);
        var res = translateUsageText(t);
        if (res === null || res === undefined) res = translateWithShortcut(t);
        if ((res === null || res === undefined) && map.has(t)) res = map.get(t);
        if (res === null || res === undefined) {
            var lower = t.toLowerCase();
            if (lowerMap.has(lower)) res = lowerMap.get(lower);
        }
        if (res === null || res === undefined) {
            for (var i = 0; i < DYNAMIC_RULES.length; i++) {
                var rule = DYNAMIC_RULES[i];
                if (rule[0].test(t)) {
                    res = t.replace(rule[0], rule[1]);
                    break;
                }
            }
        }
        var out = (res !== null && res !== undefined && res !== t) ? res : null;
        if (out !== null || t.length <= 200) {
            exactDynamicCacheSet(t, out);
        }
        return out;
    }

    function recordProtectedPluginName(scope, name) {
        if (!scope || !name) return;
        var clean = norm(name);
        if (!clean || clean.length < 2 || clean.length > 64) return;
        var set = protectedPluginNames.get(scope);
        if (!set) {
            set = new Set();
            protectedPluginNames.set(scope, set);
        }
        set.add(clean.toLowerCase());
    }

    function isModelMenuText(node) {
        var el = node.parentElement;
        if (!el || typeof el.closest !== 'function') return false;
        if (el.closest('[data-testid="model-selector-panel"], [data-testid="model-selector-item"], [data-testid="model-selector-custom-item"], [data-testid="model-selector-orchestrator"]')) {
            return true;
        }
        var menu = el.closest('[role="menu"]');
        if (!menu) return false;
        var label = menu.getAttribute('aria-label');
        if (!label) {
            var root = menu.getRootNode();
            label = (menu.getAttribute('aria-labelledby') || '').trim().split(/\s+/).map(function (id) {
                var target = (root && root.getElementById && root.getElementById(id)) || (typeof document !== 'undefined' && document.getElementById(id));
                return target ? (target.getAttribute('aria-label') || target.textContent || '') : '';
            }).join(' ');
        }
        return /^(Select model|选择模型)/i.test(norm(label || ''));
    }

    function isSlashCommandNameNode(node, valNorm) {
        if (!valNorm || valNorm.indexOf(' ') !== -1) return false;
        if (/^\/[a-zA-Z0-9][a-zA-Z0-9_.:/-]*$/.test(valNorm)) return true;
        if (!/^[a-zA-Z0-9][a-zA-Z0-9_.:-]*$/.test(valNorm)) return false;
        var prevText = node && node.previousSibling ? norm(node.previousSibling.textContent || '') : '';
        if (prevText === '/' || prevText.slice(-1) === '/') return true;
        var el = node && node.parentElement ? node.parentElement : null;
        if (!el) return false;
        if (el.previousElementSibling && norm(el.previousElementSibling.textContent || '').slice(-1) === '/') {
            return true;
        }
        var item = typeof el.closest === 'function'
            ? el.closest('[role="option"], [role="menuitem"], [cmdk-item], [data-testid*="slash"], [data-testid*="command-menu"], [data-testid*="action-menu"]')
            : null;
        if (item && valNorm === valNorm.toLowerCase()) {
            var hasSiblingDesc = Boolean(
                (el.nextElementSibling && norm(el.nextElementSibling.textContent || '')) ||
                (el.parentElement && el.parentElement !== item && el.parentElement.nextElementSibling && norm(el.parentElement.nextElementSibling.textContent || ''))
            );
            var itemText = norm(item.textContent || '');
            if (hasSiblingDesc || itemText.indexOf('/' + valNorm) === 0) {
                return true;
            }
        }
        return false;
    }

    var PLUGIN_UI_CHROME_SET = new Set([
        'connect account', 'disconnect', 'sign in', 'sign out', 'configure', 'settings',
        'details', 'permissions', 'tools', 'accounts', 'enable', 'disable', 'install',
        'uninstall', 'remove', 'plugins', 'view', 'open', 'close'
    ]);

    function isSidebarPluginNameNode(node, valNorm) {
        if (!valNorm || valNorm.length > 48 || /[.!?。！？]$/.test(valNorm)) return false;
        var low = valNorm.toLowerCase();
        if (PLUGIN_UI_CHROME_SET.has(low)) return false;
        var el = node && node.parentElement ? node.parentElement : null;
        var cur = el;
        for (var depth = 0; cur && depth < 6; depth++, cur = cur.parentElement) {
            var pSet = protectedPluginNames.get(cur);
            if (pSet && pSet.has(low)) return true;
            if (typeof cur.matches === 'function' && cur.matches('[data-plugin-id], [data-plugin-name], [data-testid*="sidebar-plugin"], [data-testid*="plugin-sidebar"], [data-testid*="plugin-nav"], [data-testid*="plugin-tab"], [data-testid*="plugin-name"], [data-testid*="plugin-title"]')) {
                return true;
            }
        }
        return false;
    }

    function keepSourceEllipsis(source, out) {
        if (typeof out !== 'string' || typeof source !== 'string' || source.indexOf('…') === -1) return out;
        if (source.indexOf('...') === -1) return out.replace(/\.\.\./g, '…');
        return /…\s*$/.test(source) ? out.replace(/\.\.\.(\s*)$/, '…$1') : out;
    }

    function translateContextualText(node, originalVal, valNorm) {
        var p = node.parentElement;
        if (!p) return null;
        var pText = getParentText(p);

        // 用户要求：不要将 "3h"、"2d"、"5d"、"now" 等独立短相对时间翻成 "3小时/2天/5天/刚刚"
        if (/^(?:\d+(?:d|h|m|s)\s+)+\d+(?:d|h|m|s)$/i.test(valNorm)) {
            return formatCompactDuration(valNorm);
        }
        if (/^steps?$/i.test(valNorm)) {
            var gp = p.parentElement && typeof document !== 'undefined' && p.parentElement !== document.body && p.parentElement !== document.documentElement ? p.parentElement : null;
            var gpText = gp ? getParentText(gp) : '';
            if (/^\d+\s*\/\s*\d+\s*steps?$/i.test(pText.trim()) || (gpText.length < 80 && /^\d+\s*\/\s*\d+\s*steps?$/i.test(gpText.trim()))) {
                return (originalVal.charAt(0) === ' ' ? ' ' : '') + '步骤';
            }
        }
        if (/^more\s+(lines?|characters?|chars?|bytes?|items?),\s*truncated for display\.?$/i.test(valNorm)) {
            var gp2 = p.parentElement && typeof document !== 'undefined' && p.parentElement !== document.body && p.parentElement !== document.documentElement ? p.parentElement : null;
            var gpText2 = gp2 ? getParentText(gp2) : '';
            var ctxText = /\d/.test(pText) ? pText : (gpText2.length < 200 ? gpText2 : '');
            if (/\d[\d,]*\s+more\s+(?:lines?|characters?|chars?|bytes?|items?),\s*truncated for display/i.test(ctxText)) {
                var uLow = valNorm.match(/^more\s+(\w+)/i)[1].toLowerCase();
                var uZh = uLow.indexOf('line') === 0 ? '行' : (uLow.indexOf('char') === 0 ? '个字符' : (uLow.indexOf('byte') === 0 ? '个字节' : '项'));
                return (originalVal.charAt(0) === ' ' ? ' ' : '') + uZh + '，已截断显示。';
            }
        }
        var toolLabelZh = lookupToolCallSectionLabel(valNorm);
        if (toolLabelZh && norm(pText) === valNorm && hasAdjacentCodeBlock(p)) {
            return toolLabelZh;
        }
        if (/^(?:·\s*)?Exited with code$/i.test(valNorm)) {
            var gp3 = p.parentElement && typeof document !== 'undefined' && p.parentElement !== document.body && p.parentElement !== document.documentElement ? p.parentElement : null;
            var gpText3 = gp3 ? getParentText(gp3) : '';
            if (/Exited with code\s+-?\d+/i.test(pText) || (gpText3.length < 120 && /Exited with code\s+-?\d+/i.test(gpText3))) {
                return (valNorm.charAt(0) === '·' ? '· ' : '') + '已退出，退出码' + (originalVal.slice(-1) === ' ' ? ' ' : '');
            }
        }
        return null;
    }

    function translateElementAttributes(node, skipIsolationCheck, onlyAttrs) {
        if (!enabled) return;
        if (!node || node.nodeType !== 1 || typeof node.getAttribute !== 'function') return;
        var tag = node.tagName.toUpperCase();
        if (SKIP_TAGS.has(tag)) return;
        var attrs = onlyAttrs ? Array.from(onlyAttrs) : TRANSLATABLE_ATTRS;
        var hasAny = false;
        for (var i = 0; i < attrs.length; i++) {
            var a = attrs[i];
            if (TRANSLATABLE_ATTRS.indexOf(a) !== -1 && node.getAttribute(a)) {
                hasAny = true;
                break;
            }
        }
        if (!hasAny) return;
        if (!skipIsolationCheck && isCodeOrEditor(node, true)) return;

        var inSwarmEl;
        function getInSwarmEl() {
            if (inSwarmEl === undefined) inSwarmEl = isSwarmUiContext(node);
            return inSwarmEl;
        }

        for (var j = 0; j < attrs.length; j++) {
            var attr = attrs[j];
            if (TRANSLATABLE_ATTRS.indexOf(attr) === -1) continue;
            var v = node.getAttribute(attr);
            if (!v) continue;
            var t = norm(v);
            if (!t) continue;
            if (attr === 'title') {
                var plugMatch = t.match(/^(?:Open the\s+(.+?)\s+plugin|App view for\s+(.+)|Managed by the\s+(.+?)\s+plugin)$/i);
                if (plugMatch) {
                    recordProtectedPluginName(node, plugMatch[1] || plugMatch[2] || plugMatch[3]);
                }
            }
            var newAttr = translatePermissionChoice(v);
            if (!newAttr && Object.prototype.hasOwnProperty.call(SCOPED_SWARM_MAP, t) && getInSwarmEl()) {
                newAttr = SCOPED_SWARM_MAP[t];
            }
            if (!newAttr) {
                if (isFilePathOrUri(t)) continue;
                newAttr = translateExactOrDynamic(t);
                if (!newAttr && (attr === 'placeholder' || attr === 'aria-placeholder' || attr === 'data-placeholder')) {
                    var egMatch = t.match(/^e\.g\.,?\s+(.+)$/i);
                    if (egMatch) newAttr = '例如：' + egMatch[1];
                }
            }
            if (!newAttr && getInSwarmEl()) {
                newAttr = translateSwarmComposite(v);
            }
            newAttr = keepSourceEllipsis(v, newAttr);
            if (newAttr && newAttr !== v) {
                applyTranslatedAttr(node, attr, newAttr);
            }
        }
    }

    function replaceWithBoundary(text, key, replacement) {
        var needStartBoundary = /[A-Za-z0-9_]/.test(key.charAt(0));
        var needEndBoundary = /[A-Za-z0-9_]/.test(key.charAt(key.length - 1));
        var pos = 0;
        var out = '';
        var replaced = false;
        while (pos <= text.length - key.length) {
            var idx = text.indexOf(key, pos);
            if (idx === -1) break;
            var prevCh = idx > 0 ? text.charAt(idx - 1) : '';
            var nextCh = idx + key.length < text.length ? text.charAt(idx + key.length) : '';
            var startOk = !needStartBoundary || !/[A-Za-z0-9_]/.test(prevCh);
            var endOk = !needEndBoundary || !/[A-Za-z0-9_]/.test(nextCh);
            if (startOk && endOk) {
                out += text.slice(pos, idx) + replacement;
                pos = idx + key.length;
                replaced = true;
            } else {
                out += text.slice(pos, idx + 1);
                pos = idx + 1;
            }
        }
        return replaced ? out + text.slice(pos) : null;
    }

    // React 相邻中文空白自动收合（可逆）
    var CJK_TAIL = /[\u3400-\u9fff\u3000-\u303f\uff00-\uffef]$/;
    var CJK_HEAD = /^[\u3400-\u9fff\u3000-\u303f\uff00-\uffef]/;
    var GAP_EDGE_DEPTH = 4;
    var GAP_FILLER_MAX = 4;
    var GAP_UNKNOWN = {};

    function gapEdgeTextNode(n, fromEnd, depth) {
        if (depth === undefined) depth = 0;
        if (!n || n.nodeType === 8) return null;
        if (n.nodeType === 3) return n.nodeValue ? n : null;
        if (n.nodeType !== 1 || depth >= GAP_EDGE_DEPTH || n.childElementCount > 2) return GAP_UNKNOWN;
        var kids = n.childNodes;
        var limit = Math.min(kids.length, GAP_FILLER_MAX + 1);
        for (var k = 0; k < limit; k++) {
            var found = gapEdgeTextNode(kids[fromEnd ? kids.length - 1 - k : k], fromEnd, depth + 1);
            if (found) return found;
        }
        return kids.length > limit ? GAP_UNKNOWN : null;
    }

    function isGapFiller(n) {
        return !!n && (n.nodeType === 8 || (n.nodeType === 3 && !n.nodeValue && !collapsedGaps.has(n)));
    }

    function gapNeighbor(n, dir) {
        var s = n[dir];
        var skippedText = false;
        for (var i = 0; isGapFiller(s); i++) {
            if (i >= GAP_FILLER_MAX) return { node: GAP_UNKNOWN, skippedText: skippedText };
            if (s.nodeType === 3) skippedText = true;
            s = s[dir];
        }
        return { node: s, skippedText: skippedText };
    }

    function isCjkGap(n) {
        return !!n && n.nodeType === 3 && (n.nodeValue === ' ' || (n.nodeValue === '' && collapsedGaps.has(n)));
    }

    function isOwnTranslation(n) {
        return translatedValues.has(n) && translatedValues.get(n) === n.nodeValue;
    }

    function cjkGapShouldCollapse(gap) {
        var p = gapNeighbor(gap, 'previousSibling');
        var q = gapNeighbor(gap, 'nextSibling');
        var prev = p.node;
        var next = q.node;
        if (!prev || !next || prev === GAP_UNKNOWN || next === GAP_UNKNOWN) return false;
        if (!p.skippedText && !q.skippedText && prev.nodeType !== 3 && next.nodeType !== 3) return false;
        var before = gapEdgeTextNode(prev, true);
        var after = gapEdgeTextNode(next, false);
        if (!before || !after || before === GAP_UNKNOWN || after === GAP_UNKNOWN) return false;
        if (!CJK_TAIL.test(before.nodeValue) || !CJK_HEAD.test(after.nodeValue)) return false;
        return isOwnTranslation(before) || isOwnTranslation(after);
    }

    function refreshCjkGap(gap) {
        if (isCodeOrEditor(gap, false)) return;
        if (cjkGapShouldCollapse(gap)) {
            if (gap.nodeValue) {
                collapsedGaps.set(gap, gap.nodeValue);
                trackedCollapsedGaps.add(gap);
                translatedValues.set(gap, '');
                gap.nodeValue = '';
            }
        } else if (!gap.nodeValue && collapsedGaps.has(gap)) {
            var original = collapsedGaps.get(gap);
            collapsedGaps.delete(gap);
            trackedCollapsedGaps.delete(gap);
            translatedValues.delete(gap);
            gap.nodeValue = original;
        }
    }

    function adjacentEdgeText(node, dir) {
        var s = gapNeighbor(node, dir).node;
        if (!s || s === GAP_UNKNOWN) return null;
        var edge = gapEdgeTextNode(s, dir === 'previousSibling');
        return edge && edge !== GAP_UNKNOWN ? edge.nodeValue : null;
    }

    function adaptEdgeSpaces(node, base) {
        var out = base;
        if (out.length > 1 && out.charAt(0) === ' ' && CJK_HEAD.test(out.slice(1))) {
            var before = adjacentEdgeText(node, 'previousSibling');
            if (before && CJK_TAIL.test(before)) out = out.slice(1);
        }
        if (out.length > 1 && out.charAt(out.length - 1) === ' ' && CJK_TAIL.test(out.slice(0, -1))) {
            var after = adjacentEdgeText(node, 'nextSibling');
            if (after && CJK_HEAD.test(after)) out = out.slice(0, -1);
        }
        return out;
    }

    function refreshEdgeSpaces(node) {
        var base = edgeSpacedBase.get(node);
        if (!base || translatedValues.get(node) !== node.nodeValue || isCodeOrEditor(node, false)) return;
        var out = adaptEdgeSpaces(node, base);
        if (out !== node.nodeValue) applyTranslatedText(node, out);
    }

    function refreshNeighborSpacing(n, dir) {
        var s = gapNeighbor(n, dir).node;
        if (!s || s === GAP_UNKNOWN) return;
        if (isCjkGap(s)) refreshCjkGap(s);
        else if (edgeSpacedBase.has(s)) refreshEdgeSpaces(s);
    }

    function refreshGapsAround(node) {
        var n = node;
        for (var depth = 0; n && depth <= GAP_EDGE_DEPTH; depth++) {
            refreshNeighborSpacing(n, 'previousSibling');
            refreshNeighborSpacing(n, 'nextSibling');
            n = n.parentElement;
        }
    }

    function refreshGapsAtRemoval(m) {
        var siblings = [m.previousSibling, m.nextSibling];
        for (var i = 0; i < siblings.length; i++) {
            var s = siblings[i];
            if (!s) continue;
            if (isCjkGap(s)) refreshCjkGap(s);
            else {
                if (edgeSpacedBase.has(s)) refreshEdgeSpaces(s);
                refreshGapsAround(s);
            }
        }
        refreshGapsAround(m.target);
    }

    function isIconFallbackSvg(n) {
        return !!n && n.nodeType === 1 && typeof n.hasAttribute === 'function' && n.hasAttribute('data-ag-icon-fallback');
    }

    function handleIconFontText(node, originalVal) {
        var parent = node.parentElement;
        var iconHost = parent && typeof parent.matches === 'function' && parent.matches(ICON_FONT_SELECTOR) ? parent : null;
        if (!iconHost) {
            if (isIconFallbackSvg(node.previousSibling)) node.previousSibling.remove();
            return false;
        }
        // 字体图标内部的 ligature 名称（如 search/settings/comment/close）绝不能被当成界面英文翻成中文
        if (originalVal) unchangedTextValues.set(node, originalVal);
        return true;
    }

    var USER_NAME_SLOTS = [['Agents created by', 'run in a dedicated']];
    function isFragmentNode(n, source) {
        if (!n || n === GAP_UNKNOWN || n.nodeType !== 3 || !n.nodeValue) return false;
        if (n.nodeValue.length > 64) return false;
        var v = norm(n.nodeValue);
        if (v === source) return true;
        var tr = map.get(source);
        return typeof tr === 'string' && v === norm(tr);
    }

    function isUserNameSlot(node) {
        var prev = gapNeighbor(node, 'previousSibling').node;
        if (!prev || prev === GAP_UNKNOWN || prev.nodeType !== 3) return false;
        var next = gapNeighbor(node, 'nextSibling').node;
        for (var i = 0; i < USER_NAME_SLOTS.length; i++) {
            if (isFragmentNode(prev, USER_NAME_SLOTS[i][0]) && isFragmentNode(next, USER_NAME_SLOTS[i][1])) {
                return true;
            }
        }
        return false;
    }

    function bindIframe(iframe) {
        if (!iframe || boundIframes.has(iframe)) return;
        boundIframes.add(iframe);
        boundIframeCount++;
        function scanFrame() {
            try {
                if (!enabled) return;
                var idoc = iframe.contentDocument;
                if (!idoc) return;
                var target = idoc.body || idoc.documentElement;
                if (target) {
                    observeRoot(target);
                    translateNode(target, false);
                }
            } catch (_) {}
        }
        try {
            iframe.addEventListener('load', scanFrame, false);
        } catch (_) {}
        scanFrame();
    }

    function translateNode(node, ancestorChecked) {
        try {
            if (!node || !enabled) return;
            var nt = node.nodeType;

            if (nt === 9) {
                var docRoot = node.body || node.documentElement;
                if (docRoot) {
                    observeRoot(docRoot);
                    translateNode(docRoot, false);
                }
                return;
            }

            if (nt === 11) {
                if (!ancestorChecked && node.host && isCodeOrEditor(node.host, false)) return;
                var fragChildren = node.childNodes;
                for (var fi = 0; fi < fragChildren.length; fi++) {
                    translateNode(fragChildren[fi], true);
                }
                return;
            }

            if (nt === 1) {
                var tag = node.tagName.toUpperCase();
                if (SKIP_TAGS.has(tag)) return;
                if (tag === 'IFRAME') {
                    bindIframe(node);
                    return;
                }
                if (tag === 'INPUT' || tag === 'TEXTAREA') {
                    translateElementAttributes(node, false, null);
                    return;
                }
                if (tag === 'OPTION' && !node.hasAttribute('value')) {
                    translateElementAttributes(node, false, null);
                    return;
                }

                // 在跳过 [contenteditable] / [data-lexical-editor] 子树前，先允许翻译它自身的 placeholder/aria-placeholder/data-placeholder/title
                if (isComposerOrFormFieldAttrHost(node)) {
                    translateElementAttributes(node, false, null);
                    return;
                }

                var isolated = ancestorChecked ? isElementSelfIsolated(node) : isCodeOrEditor(node, false);
                if (isolated || node.isContentEditable) {
                    if (!node.isContentEditable) translateIsolatedToolCallChrome(node);
                    return;
                }

                translateElementAttributes(node, true, null);

                var rawBounded = readBoundedText(node, 500, 32, 16);
                var elText = rawBounded ? rawBounded.trim() : '';
                if (elText && /^Show\s+\d+\s+more(?:\.\.\.|…)?$/i.test(elText)) {
                    var textChildren = Array.from(node.childNodes).filter(function (c) { return c.nodeType === 3; });
                    if (textChildren.length >= 2) {
                        for (var ti = 0; ti < textChildren.length; ti++) {
                            var tc = textChildren[ti];
                            var tv = tc.nodeValue;
                            if (tv === 'Show ' || norm(tv) === 'Show') {
                                applyTranslatedText(tc, '显示另外 ');
                            } else if (/^more(\.\.\.|…)?$/i.test(tv.trim())) {
                                var mm = tv.trim().match(/^more(\.\.\.|…)?$/i);
                                applyTranslatedText(tc, ' 个' + (mm && mm[1] ? mm[1] : ''));
                            }
                        }
                    } else if (textChildren.length === 1 && node.childNodes.length === 1) {
                        var sm = elText.match(/^Show\s+(\d+)\s+more(\.\.\.|…)?$/i);
                        if (sm) applyTranslatedText(textChildren[0], '显示另外 ' + sm[1] + ' 个' + (sm[2] || ''));
                    }
                }

                if (node.getAttribute && node.getAttribute('data-testid') === 'voice-picker-use') {
                    var vChildren = Array.from(node.childNodes).filter(function (c) { return c.nodeType === 3; });
                    for (var vi = 0; vi < vChildren.length; vi++) {
                        if (vChildren[vi].nodeValue === 'Use ' || norm(vChildren[vi].nodeValue) === 'Use') {
                            applyTranslatedText(vChildren[vi], '使用 ');
                        }
                    }
                }

                if (elText && /^Get Anything Done with\s+(.+)$/i.test(elText)) {
                    var gChildren = Array.from(node.childNodes).filter(function (c) { return c.nodeType === 3; });
                    if (gChildren.length >= 2 && norm(gChildren[0].nodeValue) === 'Get Anything Done with') {
                        applyTranslatedText(gChildren[0], '用 ');
                        var suffixNode = document.createTextNode(' 搞定一切');
                        createdAuxNodes.add(suffixNode);
                        trackedAuxNodes.add(suffixNode);
                        translatedValues.set(suffixNode, suffixNode.nodeValue);
                        node.appendChild(suffixNode);
                    }
                }

                if (elText && /^Available for\s+.+?\s+project$/i.test(elText)) {
                    var aChildren = Array.from(node.childNodes).filter(function (c) { return c.nodeType === 3; });
                    for (var ai = 0; ai < aChildren.length; ai++) {
                        var an = norm(aChildren[ai].nodeValue);
                        if (an === 'Available for') applyTranslatedText(aChildren[ai], '适用于 ');
                        else if (an === 'project') applyTranslatedText(aChildren[ai], ' 项目');
                    }
                }

                if (elText && node.childNodes.length > 1) {
                    var elChildrenCount = typeof node.childElementCount === 'number'
                        ? node.childElementCount
                        : Array.from(node.childNodes || []).filter(function (c) { return c.nodeType === 1; }).length;
                    if (elChildrenCount === 0) {
                        var truncZh = translateTruncatedNotice(norm(elText));
                        if (truncZh && replaceElementTextNodes(node, truncZh)) return;
                    }
                }

                if (node.shadowRoot) {
                    observeRoot(node.shadowRoot);
                    translateNode(node.shadowRoot, true);
                }

                var useParentSnapshot = node.childNodes.length > 1;
                if (useParentSnapshot) {
                    dfsParentTexts.set(node, rawBounded);
                    if (rawBounded && !originalParentTexts.has(node)) {
                        originalParentTexts.set(node, rawBounded);
                    }
                }
                try {
                    var children = node.childNodes;
                    for (var ci = 0; ci < children.length; ci++) {
                        translateNode(children[ci], true);
                    }
                    for (var gi = 0; gi < children.length; gi++) {
                        var chNode = children[gi];
                        if (isCjkGap(chNode)) refreshCjkGap(chNode);
                        else if (edgeSpacedBase.has(chNode)) refreshEdgeSpaces(chNode);
                    }
                } finally {
                    if (useParentSnapshot) dfsParentTexts.delete(node);
                }

            } else if (nt === 3) {
                if (!ancestorChecked && isCodeOrEditor(node, false)) {
                    if (node.parentElement && !node.parentElement.isContentEditable) {
                        translateIsolatedToolCallChrome(node.parentElement);
                    }
                    return;
                }

                var originalVal = node.nodeValue;
                var cachedValue = translatedValues.get(node);
                if (cachedValue !== undefined && cachedValue !== originalVal) {
                    translatedValues.delete(node);
                    originalTextValues.delete(node);
                    edgeSpacedBase.delete(node);
                }
                if (originalVal && collapsedGaps.has(node)) collapsedGaps.delete(node);
                if (handleIconFontText(node, originalVal)) return;
                if (originalVal === ' ') {
                    refreshCjkGap(node);
                    return;
                }
                if (!originalVal || originalVal.trim().length < 1) return;

                var newDefaultLabel = map.get('New');
                if (cachedValue === originalVal) {
                    if (originalVal !== newDefaultLabel && norm(originalVal) !== newDefaultLabel) return;
                } else if (unchangedTextValues.get(node) === originalVal) {
                    return;
                }

                if (cachedValue !== originalVal) {
                    var permChoiceTrans = translatePermissionChoice(originalVal);
                    if (permChoiceTrans && permChoiceTrans !== originalVal) {
                        applyTranslatedText(node, permChoiceTrans);
                        return;
                    }
                }

                var parentText = node.parentElement ? getParentText(node.parentElement).trim() : '';
                if (isFilePathOrUri(originalVal.trim()) || isFilePathOrUri(parentText)) return;
                if (parentText && (
                    /^(?:Show|显示另外)\s+\d+\s+(?:more|个)(?:\.\.\.|…)?$/i.test(parentText) ||
                    (node.parentElement.getAttribute && String(node.parentElement.getAttribute('value') || '').indexOf('fastpick-show-more:') === 0)
                )) {
                    if (originalVal === 'Show ' || norm(originalVal) === 'Show') {
                        applyTranslatedText(node, '显示另外 ');
                        return;
                    }
                    var moreTail = originalVal.trim().match(/^more(\.\.\.|…)?$/i);
                    if (moreTail) {
                        applyTranslatedText(node, ' 个' + (moreTail[1] || ''));
                        return;
                    }
                }

                if (originalVal.toLowerCase().indexOf('pack.info') !== -1) {
                    var skParent = node.parentElement;
                    if (skParent && skParent.classList) {
                        try { if (!skParent.classList.contains('notranslate')) skParent.classList.add('notranslate'); } catch (_) {}
                    }
                    return;
                }

                var valNorm = norm(originalVal);
                if (EXCLUDED_EXACT_KEYS.has(valNorm)) return;
                if (isSlashCommandNameNode(node, valNorm) || isSidebarPluginNameNode(node, valNorm)) return;

                if ((valNorm === 'New' || (cachedValue === originalVal && valNorm === newDefaultLabel)) && isModelMenuText(node)) {
                    if (originalVal !== '新') applyTranslatedText(node, '新');
                    return;
                }
                if (valNorm === 'Unavailable' && isModelMenuText(node)) {
                    if (originalVal !== '不可用') applyTranslatedText(node, '不可用');
                    return;
                }
                if (cachedValue === originalVal || unchangedTextValues.get(node) === originalVal) return;

                if (isUserNameSlot(node)) {
                    unchangedTextValues.set(node, originalVal);
                    return;
                }

                if (Object.prototype.hasOwnProperty.call(PERMISSION_PILL_LABELS, valNorm) &&
                    node.parentElement && typeof node.parentElement.closest === 'function' &&
                    node.parentElement.closest('[data-testid="permissions-selector-trigger"]')) {
                    applyTranslatedText(node, PERMISSION_PILL_LABELS[valNorm]);
                    return;
                }

                var newVal = originalVal;
                var inSwarmText;
                function getInSwarmText() {
                    if (inSwarmText === undefined) inSwarmText = isSwarmUiContext(node.parentElement);
                    return inSwarmText;
                }

                var scopedSwarmHit = (Object.prototype.hasOwnProperty.call(SCOPED_SWARM_MAP, valNorm) && getInSwarmText())
                    ? SCOPED_SWARM_MAP[valNorm]
                    : null;
                var scopedHintHit = null;
                if (scopedSwarmHit === null && node.parentElement) {
                    var p = node.parentElement;
                    var pTxt = getParentText(p);
                    if (/^files?\s+changed$/i.test(valNorm)) {
                        var gp = p.parentElement && typeof document !== 'undefined' && p.parentElement !== document.body && p.parentElement !== document.documentElement ? p.parentElement : null;
                        var gpTxt = gp ? getParentText(gp) : '';
                        if (/^\d+\s*files?\s+changed\b/i.test(pTxt.trim()) || (gpTxt.length < 120 && /^\d+\s*files?\s+changed\b/i.test(gpTxt.trim()))) {
                            scopedHintHit = (originalVal.charAt(0) === ' ' ? ' ' : '') + '个文件已更改';
                        }
                    } else if (p.getAttribute && p.getAttribute('data-testid') === 'chat-mention-section-header') {
                        if (valNorm === 'People') scopedHintHit = '人员';
                        else if (valNorm === 'Agents') scopedHintHit = '智能体';
                    }
                }

                var commonTrans = scopedSwarmHit !== null
                    ? scopedSwarmHit
                    : (scopedHintHit !== null ? scopedHintHit : translateExactOrDynamic(valNorm));

                if (commonTrans !== null) {
                    newVal = commonTrans;
                } else {
                    var ctxTrans = translateContextualText(node, originalVal, valNorm);
                    if (ctxTrans !== null) {
                        newVal = ctxTrans;
                    } else {
                        var swarmComp = (HAS_LATIN_RE.test(valNorm) && getInSwarmText()) ? translateSwarmComposite(originalVal) : null;
                        if (swarmComp !== null) {
                            newVal = swarmComp;
                        } else if (valNorm.length > 15 && valNorm.indexOf(' ') !== -1 && HAS_LATIN_RE.test(valNorm) && longMissCache.get(node) !== valNorm) {
                            var isTruncated = valNorm.slice(-3) === '...' && valNorm.length >= 26;
                            var cleanVal = isTruncated ? valNorm.slice(0, -3).trim().toLowerCase() : '';
                            var matchedLong = false;
                            for (var li = 0; li < longEntries.length; li++) {
                                var entry = longEntries[li];
                                var key = entry[0], translated = entry[1], keyLower = entry[2];
                                if (key.length <= valNorm.length) {
                                    var replaced = replaceWithBoundary(newVal.indexOf(key) !== -1 ? newVal : valNorm, key, translated);
                                    if (replaced !== null) {
                                        if (newVal.indexOf(key) !== -1) {
                                            newVal = replaced;
                                        } else {
                                            var lead = originalVal.match(/^\s*/)[0];
                                            var trail = originalVal.match(/\s*$/)[0];
                                            newVal = lead + replaced + trail;
                                        }
                                        matchedLong = true;
                                        break;
                                    }
                                }
                                if (isTruncated && cleanVal.length >= 22 && keyLower.indexOf(cleanVal) === 0) {
                                    newVal = translated;
                                    matchedLong = true;
                                    break;
                                }
                            }
                            if (!matchedLong) {
                                longMissCache.set(node, valNorm);
                            }
                        }
                    }
                }

                newVal = keepSourceEllipsis(originalVal, newVal);
                if (newVal !== originalVal && newVal.length > 1 && (newVal.charAt(0) === ' ' || newVal.charAt(newVal.length - 1) === ' ')) {
                    edgeSpacedBase.set(node, newVal);
                    newVal = adaptEdgeSpaces(node, newVal);
                } else {
                    edgeSpacedBase.delete(node);
                }

                if (newVal !== originalVal) {
                    var pNode = node.parentElement;
                    if (pNode && !originalParentTexts.has(pNode)) {
                        var snap = getParentText(pNode);
                        if (snap) originalParentTexts.set(pNode, snap);
                    }
                    applyTranslatedText(node, newVal);
                } else {
                    unchangedTextValues.set(node, originalVal);
                }
            }
        } catch (_) {}
    }

    var pendingNodes = new Set();
    var pendingAttrNodes = new Map();
    var flushScheduled = false;
    var diagTimer = null;

    function getDiag() {
        return {
            frame: IS_TOP ? 'top' : ('sub:' + (HOST || 'opaque')),
            host: HOST || 'opaque',
            installed: true,
            enabled: enabled,
            dictCount: map.size,
            bridgeOk: bridgeDictLoaded,
            translatedTexts: trackedTextNodes.size,
            translatedAttrs: trackedAttrElements.size,
            rootsObserved: observedRootCount,
            shadowHooked: shadowHooked,
            iframesBound: boundIframeCount,
            childFrames: (typeof window !== 'undefined' && window.frames) ? window.frames.length : 0,
            lastScanMs: lastScanMs
        };
    }

    function scheduleDiagReport() {
        if (diagTimer) return;
        diagTimer = setTimeout(function () {
            diagTimer = null;
            var diag = getDiag();
            window.__agyZhCnDiag = diag;
            try {
                if (window.AntigravityBridge && typeof window.AntigravityBridge.onZhCnDiag === 'function') {
                    window.AntigravityBridge.onZhCnDiag(JSON.stringify(diag));
                }
            } catch (_) {}
        }, 450);
    }

    function hasAncestorInSet(node, nodeSet) {
        var p = node && (node.parentElement || (node.parentNode && node.parentNode.nodeType === 11 ? node.parentNode : null));
        while (p) {
            if (nodeSet.has(p)) return true;
            p = p.parentElement || (p.parentNode && p.parentNode.nodeType === 11 ? p.parentNode : null);
        }
        return false;
    }

    function invalidateChildTextCaches(target) {
        if (!target || !target.childNodes) return;
        var ch = target.childNodes;
        for (var i = 0; i < ch.length; i++) {
            if (ch[i].nodeType === 3) unchangedTextValues.delete(ch[i]);
        }
    }

    function flushPendingTranslations() {
        flushScheduled = false;
        if (!enabled) {
            pendingAttrNodes.clear();
            pendingNodes.clear();
            return;
        }
        var attrEntries = Array.from(pendingAttrNodes.entries());
        var rawNodes = Array.from(pendingNodes);
        pendingAttrNodes.clear();
        pendingNodes.clear();

        var rawNodeSet = new Set(rawNodes);
        var nodes = rawNodes.length > 1
            ? rawNodes.filter(function (n) { return !hasAncestorInSet(n, rawNodeSet); })
            : rawNodes;
        var queuedSet = new Set(nodes);

        var t0 = Date.now();
        for (var i = 0; i < attrEntries.length; i++) {
            var el = attrEntries[i][0];
            var attrSet = attrEntries[i][1];
            if (!queuedSet.has(el) && !hasAncestorInSet(el, queuedSet)) {
                translateElementAttributes(el, false, attrSet);
            }
        }
        for (var j = 0; j < nodes.length; j++) {
            translateNode(nodes[j], false);
            refreshGapsAround(nodes[j]);
        }
        lastScanMs = Date.now() - t0;
        scheduleDiagReport();
    }

    function scheduleMutationFlush() {
        if (flushScheduled) return;
        flushScheduled = true;
        if (typeof queueMicrotask === 'function') {
            queueMicrotask(flushPendingTranslations);
        } else {
            Promise.resolve().then(flushPendingTranslations);
        }
    }

    var obsOpts = {
        childList: true,
        subtree: true,
        characterData: true,
        attributes: true,
        attributeFilter: ['placeholder', 'aria-placeholder', 'data-placeholder', 'title', 'data-tooltip', 'aria-labelledby', 'role']
    };

    var observer = typeof MutationObserver === 'function' ? new MutationObserver(function (mutations) {
        if (!enabled) return;
        for (var i = 0; i < mutations.length; i++) {
            var m = mutations[i];
            if (m.type === 'childList') {
                if (m.removedNodes && m.removedNodes.length > 0) {
                    originalParentTexts.delete(m.target);
                    refreshGapsAtRemoval(m);
                }
                invalidateChildTextCaches(m.target);
                for (var ai = 0; ai < m.addedNodes.length; ai++) {
                    pendingNodes.add(m.addedNodes[ai]);
                }
            } else if (m.type === 'characterData') {
                if (m.target.nodeValue !== translatedValues.get(m.target)) {
                    originalTextValues.delete(m.target);
                    translatedValues.delete(m.target);
                    edgeSpacedBase.delete(m.target);
                    unchangedTextValues.delete(m.target);
                    if (m.target.parentElement) originalParentTexts.delete(m.target.parentElement);
                    pendingNodes.add(m.target);
                }
            } else if (m.type === 'attributes') {
                if (m.attributeName === 'role' || m.attributeName === 'aria-labelledby') {
                    invalidateChildTextCaches(m.target);
                    pendingNodes.add(m.target);
                } else if (m.attributeName) {
                    var lastAttrs = translatedAttrValues.get(m.target);
                    var curVal = m.target.getAttribute ? m.target.getAttribute(m.attributeName) : null;
                    if (!lastAttrs || lastAttrs[m.attributeName] !== curVal) {
                        var origAttrs = originalAttrValues.get(m.target);
                        if (origAttrs && Object.prototype.hasOwnProperty.call(origAttrs, m.attributeName)) {
                            delete origAttrs[m.attributeName];
                        }
                        if (lastAttrs && Object.prototype.hasOwnProperty.call(lastAttrs, m.attributeName)) {
                            delete lastAttrs[m.attributeName];
                        }
                        var attrSet = pendingAttrNodes.get(m.target);
                        if (!attrSet) {
                            attrSet = new Set();
                            pendingAttrNodes.set(m.target, attrSet);
                        }
                        attrSet.add(m.attributeName);
                    }
                }
            }
        }
        if (pendingNodes.size > 0 || pendingAttrNodes.size > 0) {
            scheduleMutationFlush();
        }
    }) : null;

    function observeRoot(root) {
        if (!observer || !root || observedRoots.has(root)) return;
        try {
            observer.observe(root, obsOpts);
            observedRoots.add(root);
            observedRootCount++;
        } catch (_) {}
    }

    function hookAttachShadow() {
        try {
            if (typeof Element !== 'undefined' && Element.prototype && Element.prototype.attachShadow && !Element.prototype.attachShadow.__agyZhCnPatched) {
                var origAttachShadow = Element.prototype.attachShadow;
                var wrappedAttachShadow = function (init) {
                    var sr = origAttachShadow.call(this, init);
                    if (sr) {
                        observeRoot(sr);
                        if (enabled) {
                            pendingNodes.add(sr);
                            scheduleMutationFlush();
                        }
                    }
                    return sr;
                };
                wrappedAttachShadow.__agyZhCnPatched = true;
                Element.prototype.attachShadow = wrappedAttachShadow;
                shadowHooked = true;
            } else if (typeof Element !== 'undefined' && Element.prototype && Element.prototype.attachShadow && Element.prototype.attachShadow.__agyZhCnPatched) {
                shadowHooked = true;
            }
        } catch (_) {}
    }

    function restoreAllTracked() {
        trackedAuxNodes.forEach(function (aux) {
            createdAuxNodes.delete(aux);
            if (aux && aux.parentNode) {
                try { aux.parentNode.removeChild(aux); } catch (_) {}
            }
        });
        trackedAuxNodes.clear();

        trackedCollapsedGaps.forEach(function (gap) {
            if (gap && collapsedGaps.has(gap)) {
                var origGap = collapsedGaps.get(gap);
                if (gap.nodeValue === '') gap.nodeValue = origGap;
                collapsedGaps.delete(gap);
                translatedValues.delete(gap);
            }
        });
        trackedCollapsedGaps.clear();

        trackedTextNodes.forEach(function (node) {
            if (!node) return;
            if (originalTextValues.has(node)) {
                var origText = originalTextValues.get(node);
                if (translatedValues.get(node) === node.nodeValue) {
                    node.nodeValue = origText;
                }
                originalTextValues.delete(node);
                translatedValues.delete(node);
                edgeSpacedBase.delete(node);
            }
        });
        trackedTextNodes.clear();

        trackedAttrElements.forEach(function (el) {
            if (!el) return;
            var origAttrs = originalAttrValues.get(el);
            var lastAttrs = translatedAttrValues.get(el);
            if (origAttrs) {
                var keys = Object.keys(origAttrs);
                for (var i = 0; i < keys.length; i++) {
                    var attr = keys[i];
                    var origVal = origAttrs[attr];
                    if (lastAttrs && el.getAttribute && el.getAttribute(attr) === lastAttrs[attr]) {
                        if (origVal === null || origVal === undefined) {
                            el.removeAttribute(attr);
                        } else {
                            el.setAttribute(attr, origVal);
                            if (attr === 'placeholder' && 'placeholder' in el) {
                                el.placeholder = origVal;
                            }
                        }
                    }
                }
                originalAttrValues.delete(el);
                translatedAttrValues.delete(el);
            }
        });
        trackedAttrElements.clear();

        unchangedTextValues = new WeakMap();
        longMissCache = new WeakMap();
        originalParentTexts = new WeakMap();
    }

    function scanFullPage() {
        if (!enabled || typeof document === 'undefined') return;
        if (!bridgeDictLoaded) {
            buildDictionaries();
            requestDictFromTopIfNeeded();
        }
        var t0 = Date.now();
        var root = document.body || document.documentElement || document;
        if (root) {
            observeRoot(root);
            translateNode(root, false);
        }
        try {
            var iframes = document.querySelectorAll ? document.querySelectorAll('iframe') : [];
            for (var i = 0; i < iframes.length; i++) bindIframe(iframes[i]);
        } catch (_) {}
        lastScanMs = Date.now() - t0;
        scheduleDiagReport();
    }

    function broadcastToChildFrames(msg) {
        try {
            if (typeof window === 'undefined' || !window.frames) return;
            for (var i = 0; i < window.frames.length; i++) {
                try { window.frames[i].postMessage(msg, '*'); } catch (_) {}
            }
        } catch (_) {}
    }

    function applyEnabledLocal(nextEnabled) {
        var flag = !!nextEnabled;
        if (flag === enabled && flag === false) return;
        enabled = flag;
        if (!enabled) {
            pendingNodes.clear();
            pendingAttrNodes.clear();
            restoreAllTracked();
            if (observer && typeof observer.takeRecords === 'function') {
                try { observer.takeRecords(); } catch (_) {}
            }
            scheduleDiagReport();
        } else {
            if (!bridgeDictLoaded || map.size === 0) buildDictionaries();
            scanFullPage();
        }
    }

    window.__agySetZhCnEnabled = function (nextEnabled) {
        var flag = !!nextEnabled;
        applyEnabledLocal(flag);
        broadcastToChildFrames({ __agyZhCnCmd: 'setEnabled', enabled: flag });
    };

    window.__agyRescanZhCn = function () {
        if (enabled) {
            if (!bridgeDictLoaded || map.size === 0) buildDictionaries();
            scanFullPage();
        }
        broadcastToChildFrames({ __agyZhCnCmd: 'rescan', enabled: enabled });
    };

    window.addEventListener('message', function (ev) {
        try {
            var d = ev && ev.data;
            if (!d || typeof d !== 'object') return;
            if (d.__agyZhCnCmd === 'setEnabled') {
                applyEnabledLocal(!!d.enabled);
                broadcastToChildFrames({ __agyZhCnCmd: 'setEnabled', enabled: !!d.enabled });
            } else if (d.__agyZhCnCmd === 'rescan') {
                if (typeof d.enabled === 'boolean' && d.enabled !== enabled) {
                    applyEnabledLocal(d.enabled);
                } else if (enabled) {
                    if (!bridgeDictLoaded || map.size === 0) buildDictionaries();
                    scanFullPage();
                }
                broadcastToChildFrames({ __agyZhCnCmd: 'rescan', enabled: enabled });
            } else if (d.__agyZhCnDictReq && IS_TOP && ev.source && typeof ev.source.postMessage === 'function') {
                if (!bridgeDictLoaded) buildDictionaries();
                if (rawDictJsonStr) {
                    ev.source.postMessage({ __agyZhCnDictRes: rawDictJsonStr }, '*');
                }
            } else if (d.__agyZhCnDictRes && typeof d.__agyZhCnDictRes === 'string' && !bridgeDictLoaded) {
                if (applyRawDictJson(d.__agyZhCnDictRes)) {
                    buildDictionaries();
                    if (enabled) scanFullPage();
                }
            }
        } catch (_) {}
    });

    requestDictFromTopIfNeeded();

    window.__agyZhCnGetDiag = getDiag;

    hookAttachShadow();

    if (typeof document !== 'undefined') {
        observeRoot(document);
        if (document.documentElement) observeRoot(document.documentElement);
        if (document.body) observeRoot(document.body);

        if (enabled) {
            if (document.readyState === 'loading') {
                document.addEventListener('DOMContentLoaded', scanFullPage, { once: true });
            } else {
                scanFullPage();
            }
        }
        window.addEventListener('load', function () {
            if (enabled) scanFullPage();
        }, false);
    }

    function hookSpaRoutes() {
        try {
            if (typeof history !== 'undefined' && !history.__agyZhCnHooked) {
                history.__agyZhCnHooked = true;
                ['pushState', 'replaceState'].forEach(function (fnName) {
                    var orig = history[fnName];
                    if (typeof orig === 'function') {
                        history[fnName] = function () {
                            var ret = orig.apply(this, arguments);
                            setTimeout(function () { if (enabled) scanFullPage(); }, 180);
                            setTimeout(function () { if (enabled) scanFullPage(); }, 700);
                            return ret;
                        };
                    }
                });
                window.addEventListener('popstate', function () {
                    setTimeout(function () { if (enabled) scanFullPage(); }, 180);
                });
                window.addEventListener('hashchange', function () {
                    setTimeout(function () { if (enabled) scanFullPage(); }, 180);
                });
            }
        } catch (_) {}
    }
    hookSpaRoutes();

    // 兜底首屏异步挂载（仅做轻量扫描，unchangedTextValues O(1) 跳过已检节点）
    setTimeout(function () { if (enabled) scanFullPage(); }, 600);
    setTimeout(function () { if (enabled) scanFullPage(); }, 1800);
    scheduleDiagReport();
})();
