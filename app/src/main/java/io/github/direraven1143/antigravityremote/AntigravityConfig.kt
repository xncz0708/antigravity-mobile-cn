package io.github.direraven1143.antigravityremote

import org.json.JSONObject

data class QuickCommand(
    val label: String,
    val command: String,
    val description: String,
    val autoSubmit: Boolean = false
)

object AntigravityConfig {
    const val OFFICIAL_PORTAL_URL = "https://antigravity.google.com"
    const val OFFICIAL_DOCS_URL = "https://antigravity.google/docs"
    const val DESKTOP_CHROME_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    val QUICK_COMMANDS: List<QuickCommand> = listOf(
        QuickCommand("/plan", "/plan ", "执行前分步规划"),
        QuickCommand("/goal", "/goal ", "长任务自主推进"),
        QuickCommand("/compact", "/compact", "压缩会话上下文", autoSubmit = true),
        QuickCommand("/boost", "/boost ", "深度策略思考模式"),
        QuickCommand("/grill-me", "/grill-me ", "交互式需求追问"),
        QuickCommand("/schedule", "/schedule ", "定时或周期任务"),
        QuickCommand("/learn", "/learn ", "沉淀配置或经验规则"),
        QuickCommand("继续执行", "Proceed", "批准并继续当前计划", autoSubmit = true),
        QuickCommand("查进度", "What is the current status?", "快速询问当前进度", autoSubmit = true)
    )

    private val VERSION_UA_REGEX = Regex("""Version/\d+\.\d+\s+""")
    private val REMOTE_INSTANCE_URL_REGEX =
        Regex("""^https://antigravity\.google\.com/r/[A-Za-z0-9._-]+(?:[/?#].*)?$""", RegexOption.IGNORE_CASE)
    private val REMOTE_ID_EXTRACT_REGEX =
        Regex("""^https://antigravity\.google\.com/r/([A-Za-z0-9._-]+)(?:[/?#].*)?$""", RegexOption.IGNORE_CASE)
    private val PORTAL_HOST_PATH_REGEX =
        Regex("""^https://([A-Za-z0-9.-]+)(/.*)?$""", RegexOption.IGNORE_CASE)
    private val REMOTE_INSTANCE_PATH_EXTRACT_REGEX = Regex("""^/r/([^/?#]+)""")
    private val INSTANCE_VERSION_SUFFIX_REGEX = Regex("""-v\d+$""", RegexOption.IGNORE_CASE)

    fun isRemoteInstanceUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return REMOTE_INSTANCE_URL_REGEX.matches(url.trim())
    }

    fun isHostPickerPortalUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val match = PORTAL_HOST_PATH_REGEX.find(url.trim()) ?: return false
        val host = match.groupValues.getOrNull(1)?.lowercase() ?: return false
        if (host != "antigravity.google.com" &&
            host != "antigravity.google" &&
            !host.endsWith(".antigravity.google.com")
        ) {
            return false
        }
        val rawRest = match.groupValues.getOrNull(2).orEmpty().ifEmpty { "/" }
        val path = rawRest.substringBefore('?').substringBefore('#').ifEmpty { "/" }
        return !REMOTE_INSTANCE_PATH_EXTRACT_REGEX.containsMatchIn(path)
    }

    fun extractRemoteBaseInstanceId(url: String?): String {
        if (!isRemoteInstanceUrl(url)) return ""
        val rawId = REMOTE_ID_EXTRACT_REGEX.find(url!!.trim())?.groupValues?.getOrNull(1) ?: return ""
        return rawId.replace(INSTANCE_VERSION_SUFFIX_REGEX, "").lowercase()
    }

    fun extractRemoteTargetP(url: String?): String {
        if (!isRemoteInstanceUrl(url)) return ""
        return try {
            val noHash = url!!.trim().substringBefore('#')
            val rawQuery = noHash.substringAfter('?', "")
            if (rawQuery.isEmpty()) return ""
            for (pair in rawQuery.split("&")) {
                val idx = pair.indexOf('=')
                if (idx > 0 && pair.substring(0, idx) == "p") {
                    return java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8").trimStart('/')
                }
            }
            ""
        } catch (_: Exception) {
            ""
        }
    }

    fun shouldMaskRemoteRecoveryOverlay(
        currentUrl: String?,
        savedRemoteUrl: String?,
        userRequestedHostPicker: Boolean,
        remoteSessionReady: Boolean,
        remoteDisconnectCardVisible: Boolean,
        portalConfirmedAuthPage: Boolean,
        hasConnectionError: Boolean,
        userDismissedMask: Boolean = false
    ): Boolean {
        if (hasConnectionError || userRequestedHostPicker || userDismissedMask) return false
        if (!isRemoteInstanceUrl(savedRemoteUrl)) return false
        if (isRemoteInstanceUrl(currentUrl)) {
            return !remoteSessionReady || remoteDisconnectCardVisible
        }
        if (isHostPickerPortalUrl(currentUrl)) {
            return !portalConfirmedAuthPage
        }
        return false
    }

    fun resolveInitialLaunchUrl(deepLinkUrl: String?, lastRemoteUrl: String?): String {
        val deep = deepLinkUrl?.trim()
        if (!deep.isNullOrEmpty()) return deep
        val saved = lastRemoteUrl?.trim()
        if (isRemoteInstanceUrl(saved)) return saved!!
        return OFFICIAL_PORTAL_URL
    }

    fun buildSanitizedUserAgent(rawDefaultUa: String?): String {
        if (rawDefaultUa.isNullOrBlank()) {
            return "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }
        return rawDefaultUa
            .replace("; wv)", ")")
            .replace(" wv ", " ")
            .replace(VERSION_UA_REGEX, "")
    }

    fun buildDocumentStartScript(cleanWebRtcMode: Boolean): String {
        return "window.__AGY_CLEAN_WEBRTC_MODE__ = $cleanWebRtcMode;\n" + NATIVE_FEEL_INJECTION_SCRIPT
    }

    val NATIVE_FEEL_INJECTION_SCRIPT: String = """
        (function() {
            const _agyHost = (window.location && window.location.hostname ? String(window.location.hostname) : '').toLowerCase();
            if (_agyHost === 'accounts.google.com' ||
                _agyHost.endsWith('.accounts.google.com') ||
                _agyHost === 'myaccount.google.com' ||
                _agyHost === 'accounts.youtube.com') {
                return;
            }
            // 1. Intercept URL.createObjectURL / revokeObjectURL + <a download="..."> + cross-frame relay FIRST
            //    so document-start runs cleanly in all frames before document.head/documentElement exists.
            try {
                window.__agyDocStartHooked = true;
                if (window.top === window && !window.__agyPageBootAt) {
                    window.__agyPageBootAt = Date.now();
                }
                if (!window.__agyDownloadCaptureReady) {
                    window.__agyDownloadCaptureReady = true;

                    const getSharedBlobCache = function() {
                        try {
                            if (window.top && window.top !== window) {
                                if (!window.top.__agyBlobCache) {
                                    window.top.__agyBlobCache = new Map();
                                }
                                return window.top.__agyBlobCache;
                            }
                        } catch (_) {}
                        if (!window.__agyBlobCache) {
                            window.__agyBlobCache = new Map();
                        }
                        return window.__agyBlobCache;
                    };

                    const getSharedMeta = function() {
                        try {
                            if (window.top && window.top !== window) return window.top;
                        } catch (_) {}
                        return window;
                    };

                    const hookUrlCtor = function(urlObj) {
                        if (!urlObj || typeof urlObj.createObjectURL !== 'function' || urlObj.__agyHooked) return;
                        urlObj.__agyHooked = true;
                        const origCreateObjectURL = urlObj.createObjectURL;
                        const origRevokeObjectURL = urlObj.revokeObjectURL;

                        urlObj.createObjectURL = function(obj) {
                            const url = origCreateObjectURL.apply(this, arguments);
                            try {
                                const isBlobLike = obj && (
                                    (typeof Blob !== 'undefined' && obj instanceof Blob) ||
                                    typeof obj.arrayBuffer === 'function' ||
                                    typeof obj.slice === 'function'
                                );
                                if (url && typeof url === 'string' && url.indexOf('blob:') === 0 && isBlobLike) {
                                    const objName = (obj && typeof obj.name === 'string') ? obj.name.trim() : '';
                                    const entry = { blob: obj, mime: obj.type || '', name: objName, createdAt: Date.now() };
                                    if (!window.__agyBlobCache) window.__agyBlobCache = new Map();
                                    window.__agyBlobCache.set(url, entry);
                                    if (window.__agyBlobCache.size > 25) {
                                        window.__agyBlobCache.delete(window.__agyBlobCache.keys().next().value);
                                    }
                                    const cache = getSharedBlobCache();
                                    if (cache && cache !== window.__agyBlobCache) {
                                        cache.set(url, entry);
                                        if (cache.size > 25) {
                                            cache.delete(cache.keys().next().value);
                                        }
                                    }
                                }
                            } catch (_) {}
                            return url;
                        };

                        if (typeof origRevokeObjectURL === 'function') {
                            urlObj.revokeObjectURL = function(url) {
                                try {
                                    setTimeout(function() {
                                        try { origRevokeObjectURL.call(urlObj, url); } catch (_) {}
                                    }, 30000);
                                } catch (_) {
                                    return origRevokeObjectURL.apply(this, arguments);
                                }
                            };
                        }
                    };
                    if (typeof URL !== 'undefined') hookUrlCtor(URL);
                    if (typeof webkitURL !== 'undefined') hookUrlCtor(webkitURL);

                    const noteBlobHandledLocally = function(url) {
                        if (!url) return;
                        try {
                            if (!window.__agyHandledBlobUrls) window.__agyHandledBlobUrls = new Set();
                            window.__agyHandledBlobUrls.add(url);
                            if (window.__agyHandledBlobUrls.size > 32) {
                                const oldest = window.__agyHandledBlobUrls.values().next().value;
                                window.__agyHandledBlobUrls.delete(oldest);
                            }
                        } catch (_) {}
                        try {
                            if (window.top && window.top !== window) {
                                if (!window.top.__agyHandledBlobUrls) window.top.__agyHandledBlobUrls = new Set();
                                window.top.__agyHandledBlobUrls.add(url);
                            }
                        } catch (_) {}
                        try {
                            if (window.AntigravityBridge && window.AntigravityBridge.markBlobHandled) {
                                window.AntigravityBridge.markBlobHandled(url);
                            }
                        } catch (_) {}
                        try {
                            if (window.top && window.top !== window) {
                                window.top.postMessage({ __agyBlobFoundAck: url }, '*');
                            }
                        } catch (_) {}
                    };

                    window.__agyReadAndSendBlob = function(blob, fileName, mimeType, blobUrl) {
                        if (blobUrl) {
                            noteBlobHandledLocally(blobUrl);
                        }
                        const reader = new FileReader();
                        reader.onloadend = function() {
                            const result = typeof reader.result === 'string' ? reader.result : '';
                            if (!result) {
                                if (window.AntigravityBridge && window.AntigravityBridge.onBlobDownloadError) {
                                    window.AntigravityBridge.onBlobDownloadError('Empty blob data');
                                }
                                return;
                            }
                            if (window.AntigravityBridge && window.AntigravityBridge.saveBase64Download) {
                                if (blobUrl && window.AntigravityBridge.markBlobHandled) {
                                    window.AntigravityBridge.markBlobHandled(blobUrl);
                                }
                                window.AntigravityBridge.saveBase64Download(result, fileName, mimeType || blob.type || 'application/octet-stream');
                            } else if (window.top && window.top !== window) {
                                window.top.postMessage({
                                    __agyBlobData: result,
                                    name: fileName,
                                    mime: mimeType || blob.type || 'application/octet-stream',
                                    url: blobUrl || ''
                                }, '*');
                            } else if (window.AntigravityBridge && window.AntigravityBridge.onBlobDownloadError) {
                                window.AntigravityBridge.onBlobDownloadError('Unable to transfer downloaded data to Android');
                            }
                        };
                        reader.onerror = function() {
                            if (window.AntigravityBridge && window.AntigravityBridge.onBlobDownloadError) {
                                window.AntigravityBridge.onBlobDownloadError('Failed reading blob stream');
                            }
                        };
                        reader.readAsDataURL(blob);
                    };

                    const agyGetComposerText = function(el) {
                        if (!el) return '';
                        const rv = (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT')
                            ? (el.value || '')
                            : (el.innerText || el.textContent || '');
                        return rv.replace(/[\u200B-\u200D\uFEFF\u00A0]/g, ' ').trim();
                    };

                    const agyIsComposerEmptyOrPlaceholder = function(el) {
                        const cleanVal = agyGetComposerText(el);
                        const lowVal = cleanVal.toLowerCase();
                        const ph = ((el && el.getAttribute && (el.getAttribute('placeholder') || el.getAttribute('aria-placeholder') || el.getAttribute('data-placeholder'))) || '').trim().toLowerCase();
                        return !cleanVal ||
                            (ph && lowVal === ph) ||
                            lowVal.indexOf('ask anything') === 0 ||
                            lowVal.indexOf('type a message') === 0 ||
                            lowVal.indexOf('send a message') === 0 ||
                            lowVal.indexOf('提问任何问题') === 0 ||
                            lowVal.indexOf('输入消息') === 0 ||
                            lowVal.indexOf('发送消息') === 0;
                    };

                    const agyHasBusyControl = function(doc) {
                        const rootDoc = doc || document;
                        const btns = rootDoc.querySelectorAll('button, [role="button"]');
                        for (let i = 0; i < btns.length; i++) {
                            const b = btns[i];
                            const rect = b.getBoundingClientRect ? b.getBoundingClientRect() : null;
                            if (!rect || rect.width === 0 || rect.height === 0) continue;
                            const aria = ((b.getAttribute && b.getAttribute('aria-label')) || '').trim().toLowerCase();
                            const title = ((b.getAttribute && b.getAttribute('title')) || '').trim().toLowerCase();
                            const txt = (b.textContent || '').trim().toLowerCase();
                            if (aria.indexOf('stop') !== -1 || title.indexOf('stop') !== -1 || txt === 'stop' ||
                                aria.indexOf('停止') !== -1 || title.indexOf('停止') !== -1 || txt === '停止' ||
                                txt === '停止执行' || txt === '停止生成' ||
                                (aria.indexOf('cancel') !== -1 && (txt.indexOf('compact') !== -1 || txt.indexOf('压缩') !== -1)) ||
                                txt.indexOf('compacting') !== -1 ||
                                txt.indexOf('正在压缩上下文') !== -1) {
                                return true;
                            }
                        }
                        return false;
                    };

                    const agyIsSearchInput = function(el) {
                        if (!el || el.nodeType !== 1) return false;
                        if (el.tagName === 'INPUT') {
                            const t = String(el.type || '').toLowerCase();
                            if (t === 'search') return true;
                        }
                        const hint = (
                            (el.getAttribute && (el.getAttribute('placeholder') || el.getAttribute('aria-placeholder') || el.getAttribute('aria-label'))) || ''
                        ).toLowerCase();
                        return hint.indexOf('search') !== -1 || hint.indexOf('搜索') !== -1 ||
                            hint.indexOf('filter') !== -1 || hint.indexOf('筛选') !== -1;
                    };

                    const agyFindComposerInDoc = function(doc) {
                        const rootDoc = doc || document;
                        const sel = 'textarea, [contenteditable="true"], [contenteditable=""], [contenteditable="plaintext-only"], [role="textbox"], input[type="text"]';
                        const list = Array.from(rootDoc.querySelectorAll(sel)).filter(function(el) {
                            if (agyIsSearchInput(el)) return false;
                            const rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                            return rect && rect.width > 80 && rect.height > 16;
                        });
                        list.sort(function(a, b) {
                            return b.getBoundingClientRect().bottom - a.getBoundingClientRect().bottom;
                        });
                        return list[0] || null;
                    };

                    const agyInsertTextAsync = function(el, rawText, onInserted) {
                        if (!el) {
                            onInserted(false);
                            return;
                        }
                        const text = String(rawText || '');
                        const needle = text.trim().toLowerCase();
                        const doc = el.ownerDocument || document;
                        const win = doc.defaultView || window;
                        const beforeText = agyGetComposerText(el);
                        const wasEmpty = agyIsComposerEmptyOrPlaceholder(el);
                        const shouldReplace = wasEmpty || text.indexOf('/') === 0;
                        const insertPayload = (!shouldReplace && beforeText) ? (' ' + text) : text;
                        const hasExpectedText = function() {
                            if (!needle) return true;
                            const cur = agyGetComposerText(el).toLowerCase();
                            return cur.indexOf(needle) !== -1;
                        };
                        try { el.focus(); } catch (_) {}
                        try {
                            if (doc.activeElement !== el && typeof el.click === 'function') {
                                el.click();
                                el.focus();
                            }
                        } catch (_) {}

                        if (hasExpectedText()) {
                            onInserted(true);
                            return;
                        }

                        if (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT') {
                            const proto = el.tagName === 'TEXTAREA'
                                ? win.HTMLTextAreaElement.prototype
                                : win.HTMLInputElement.prototype;
                            const desc = Object.getOwnPropertyDescriptor(proto, 'value');
                            const nativeSetter = desc && desc.set;
                            const cur = el.value || '';
                            const nextVal = text.indexOf('/') === 0 ? text : (cur ? cur + ' ' + text : text);
                            if (nativeSetter) nativeSetter.call(el, nextVal);
                            else el.value = nextVal;
                            el.dispatchEvent(new win.Event('input', { bubbles: true }));
                            el.dispatchEvent(new win.Event('change', { bubbles: true }));
                            onInserted(hasExpectedText());
                            return;
                        }

                        const placeSelectionInEl = function(selectAll) {
                            try {
                                el.focus();
                                const sel = win.getSelection ? win.getSelection() : null;
                                if (sel && doc.createRange) {
                                    const range = doc.createRange();
                                    if (selectAll) {
                                        range.selectNodeContents(el);
                                    } else {
                                        const targetNode = (el.lastElementChild && el.lastElementChild.tagName === 'P')
                                            ? el.lastElementChild
                                            : el;
                                        range.selectNodeContents(targetNode);
                                        range.collapse(false);
                                    }
                                    sel.removeAllRanges();
                                    sel.addRange(range);
                                }
                            } catch (_) {}
                        };

                        // Sync Lexical internal selection via focus + selectionchange before injecting
                        placeSelectionInEl(shouldReplace);
                        setTimeout(function() {
                            // Attempt 1: execCommand('insertText')
                            placeSelectionInEl(shouldReplace);
                            try { doc.execCommand('insertText', false, insertPayload); } catch (_) {}
                            setTimeout(function() {
                                if (hasExpectedText()) {
                                    onInserted(true);
                                    return;
                                }
                                // Only bail early if Attempt 1 mutated the composer unexpectedly
                                if (agyGetComposerText(el) !== beforeText) {
                                    onInserted(false);
                                    return;
                                }
                                // Attempt 2: InputEvent('beforeinput') — native Lexical handler
                                placeSelectionInEl(shouldReplace);
                                try {
                                    if (typeof win.InputEvent === 'function') {
                                        el.dispatchEvent(new win.InputEvent('beforeinput', {
                                            bubbles: true,
                                            cancelable: true,
                                            inputType: 'insertText',
                                            data: insertPayload
                                        }));
                                    }
                                } catch (_) {}
                                setTimeout(function() {
                                    if (hasExpectedText()) {
                                        onInserted(true);
                                        return;
                                    }
                                    if (agyGetComposerText(el) !== beforeText) {
                                        onInserted(false);
                                        return;
                                    }
                                    // Attempt 3: ClipboardEvent('paste') — Lexical PASTE_COMMAND fallback
                                    placeSelectionInEl(shouldReplace);
                                    try {
                                        if (typeof win.DataTransfer === 'function' && typeof win.ClipboardEvent === 'function') {
                                            const dt = new win.DataTransfer();
                                            dt.setData('text/plain', insertPayload);
                                            el.dispatchEvent(new win.ClipboardEvent('paste', {
                                                bubbles: true,
                                                cancelable: true,
                                                clipboardData: dt
                                            }));
                                        }
                                    } catch (_) {}
                                    setTimeout(function() {
                                        onInserted(hasExpectedText());
                                    }, 90);
                                }, 90);
                            }, 90);
                        }, 45);
                    };

                    const agyDispatchEnter = function(el) {
                        const doc = (el && el.ownerDocument) || document;
                        const win = doc.defaultView || window;
                        const opts = { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true };
                        el.dispatchEvent(new win.KeyboardEvent('keydown', opts));
                        el.dispatchEvent(new win.KeyboardEvent('keypress', opts));
                        el.dispatchEvent(new win.KeyboardEvent('keyup', opts));
                    };

                    const agyClickSendButtonScoped = function(el) {
                        const doc = (el && el.ownerDocument) || document;
                        const win = doc.defaultView || window;
                        const cr = el && el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                        let scopeRoot = null;
                        let p = el ? el.parentElement : null;
                        let depth = 0;
                        while (p && p !== doc.body && p !== doc.documentElement && depth < 8) {
                            const pr = p.getBoundingClientRect ? p.getBoundingClientRect() : null;
                            if (!pr || pr.height > (win.innerHeight || 800) * 0.45) break;
                            if (cr && pr.top < cr.top - 120) break;
                            const hasBtn = p.querySelector && p.querySelector('button, [role="button"]');
                            if (hasBtn) {
                                scopeRoot = p;
                                if (p.tagName === 'FORM') break;
                            }
                            p = p.parentElement;
                            depth++;
                        }
                        const rawBtns = Array.from((scopeRoot || doc).querySelectorAll('button, [role="button"]'));
                        const isExcludedLabel = function(lbl) {
                            return lbl.indexOf('stop') !== -1 || lbl.indexOf('cancel') !== -1 ||
                                lbl.indexOf('voice') !== -1 || lbl.indexOf('mic') !== -1 ||
                                lbl.indexOf('record') !== -1 || lbl.indexOf('attach') !== -1 ||
                                lbl.indexOf('upload') !== -1 || lbl.indexOf('image') !== -1 ||
                                lbl.indexOf('model') !== -1 || lbl.indexOf('plus') !== -1 ||
                                lbl.indexOf('add') !== -1 || lbl.indexOf('停止') !== -1 ||
                                lbl.indexOf('取消') !== -1 || lbl.indexOf('语音') !== -1 ||
                                lbl.indexOf('麦克风') !== -1 || lbl.indexOf('录音') !== -1 ||
                                lbl.indexOf('附加') !== -1 || lbl.indexOf('上传') !== -1 ||
                                lbl.indexOf('图片') !== -1 || lbl.indexOf('模型') !== -1 ||
                                lbl.indexOf('添加') !== -1;
                        };
                        const enabledBtns = rawBtns.filter(function(btn) {
                            if (btn.disabled || btn.getAttribute('aria-disabled') === 'true') return false;
                            const r = btn.getBoundingClientRect ? btn.getBoundingClientRect() : null;
                            if (!r || r.width < 16 || r.height < 16) return false;
                            if (!scopeRoot && cr) {
                                if (r.top < cr.top - 48 || r.bottom > cr.bottom + 140 ||
                                    r.left < cr.left - 40 || r.right > cr.right + 120) {
                                    return false;
                                }
                            }
                            return true;
                        });
                        const labeled = enabledBtns.filter(function(btn) {
                            const label = ((btn.getAttribute('aria-label') || '') + ' ' + (btn.title || '') + ' ' + (btn.innerText || '')).toLowerCase();
                            if (isExcludedLabel(label)) return false;
                            return label.indexOf('send') !== -1 || label.indexOf('submit') !== -1 ||
                                label.indexOf('发送') !== -1 || label.indexOf('提交') !== -1;
                        });
                        if (labeled.length > 0) {
                            labeled.sort(function(a, b) {
                                return b.getBoundingClientRect().right - a.getBoundingClientRect().right;
                            });
                            labeled[0].click();
                            return true;
                        }
                        // Spatial fallback: right-most enabled non-excluded button aligned near the composer (the circular -> button)
                        if (cr) {
                            const near = enabledBtns.filter(function(btn) {
                                const label = ((btn.getAttribute('aria-label') || '') + ' ' + (btn.title || '') + ' ' + (btn.innerText || '')).toLowerCase();
                                if (isExcludedLabel(label)) return false;
                                const r = btn.getBoundingClientRect();
                                return r.top >= cr.top - 40 && r.bottom <= cr.bottom + 140 && r.left >= cr.left + cr.width * 0.5;
                            });
                            near.sort(function(a, b) {
                                return b.getBoundingClientRect().right - a.getBoundingClientRect().right;
                            });
                            if (near.length > 0) {
                                near[0].click();
                                return true;
                            }
                        }
                        return false;
                    };

                    const agyIsAlreadyCompactedInDom = function(doc, composerEl) {
                        try {
                            const rootDoc = doc || document;
                            const win = rootDoc.defaultView || window;
                            const vw = win.innerWidth || (rootDoc.documentElement && rootDoc.documentElement.clientWidth) || 360;
                            const cr = composerEl && composerEl.getBoundingClientRect ? composerEl.getBoundingClientRect() : null;
                            if (!cr || cr.top < 120) return false;
                            let composerBox = composerEl;
                            let p = composerEl.parentElement;
                            let d = 0;
                            while (p && p !== rootDoc.body && p !== rootDoc.documentElement && d < 6) {
                                const pr = p.getBoundingClientRect ? p.getBoundingClientRect() : null;
                                if (!pr || pr.height > (win.innerHeight || 800) * 0.35 || pr.top < cr.top - 90) break;
                                composerBox = p;
                                p = p.parentElement;
                                d++;
                            }
                            const upperBound = 48;
                            const lowerBound = cr.top + 4;
                            let lowestCompactBottom = -1;
                            const chatRects = [];
                            const stack = [rootDoc.body || rootDoc.documentElement];
                            let visited = 0;
                            while (stack.length > 0 && visited < 3500) {
                                const n = stack.pop();
                                if (!n) continue;
                                visited++;
                                if (n.nodeType !== 1) continue;
                                if (n.id === 'agy-native-usage-pill' || n.id === 'agy-native-fs-btn') continue;
                                if (composerBox && composerBox.contains(n)) continue;
                                if (n.shadowRoot) {
                                    const sc = n.shadowRoot.children;
                                    for (let si = sc.length - 1; si >= 0; si--) stack.push(sc[si]);
                                }
                                const ch = n.children;
                                if (ch) {
                                    for (let ci = ch.length - 1; ci >= 0; ci--) stack.push(ch[ci]);
                                }
                                const r = n.getBoundingClientRect ? n.getBoundingClientRect() : null;
                                if (!r || r.width < 8 || r.height < 8) continue;
                                if (r.top < upperBound || r.bottom > lowerBound) continue;
                                const isBtn = n.tagName === 'BUTTON' || (n.getAttribute && n.getAttribute('role') === 'button');
                                const rawTxt = (n.innerText || n.textContent || '').replace(/[\u200B-\u200D\uFEFF\u00A0\s]+/g, ' ').trim();
                                const btnLabel = isBtn
                                    ? (((n.getAttribute && (n.getAttribute('aria-label') || n.getAttribute('title'))) || '').trim())
                                    : '';
                                if (!rawTxt && !btnLabel) continue;
                                if (rawTxt && (/^compacting\.{0,3}$/i.test(rawTxt) || /^正在压缩上下文(?:\.{0,3}|…)?$/.test(rawTxt)) && r.width <= 240 && r.height <= 64 && (!ch || ch.length <= 2)) {
                                    return true;
                                }
                                if (rawTxt && /^(?:[><»›×x]\s*)?\/?compact$/i.test(rawTxt) &&
                                    r.width >= 32 && r.width <= 260 && r.height >= 14 && r.height <= 84 &&
                                    r.left >= vw * 0.42 && r.right >= vw * 0.65 &&
                                    (!ch || ch.length <= 4)) {
                                    if (r.bottom > lowestCompactBottom) {
                                        lowestCompactBottom = r.bottom;
                                    }
                                    continue;
                                }
                                if ((!ch || ch.length === 0) || isBtn) {
                                    chatRects.push({
                                        top: r.top,
                                        bottom: r.bottom,
                                        left: r.left,
                                        isBtn: isBtn,
                                        txt: rawTxt || btnLabel || 'btn'
                                    });
                                }
                            }
                            if (lowestCompactBottom < 0) return false;
                            for (let j = 0; j < chatRects.length; j++) {
                                const item = chatRects[j];
                                if (item.top <= lowestCompactBottom + 6) continue;
                                if (/^compacting\.{0,3}$/i.test(item.txt) || /^正在压缩上下文(?:\.{0,3}|…)?$/.test(item.txt)) continue;
                                const isMetaOrActionItem = item.isBtn ||
                                    /^(?:just now|\d+\s*[smhdw](?:\s*ago)?|copy|copied|undo|edit|retry|revert|like|dislike|good|bad|helpful|not helpful|btn)$/i.test(item.txt) ||
                                    (item.bottom <= lowestCompactBottom + 48 &&
                                        item.left >= vw * 0.42 &&
                                        item.txt.length <= 24);
                                if (isMetaOrActionItem) continue;
                                return false;
                            }
                            return true;
                        } catch (_) {
                            return false;
                        }
                    };

                    window.__agyRunPromptCommand = function(cmd, onDone, explicitComposer) {
                        const finish = function(st) {
                            window.__agyPromptCmdInFlightUntil = 0;
                            if (typeof onDone === 'function') {
                                try { onDone(st); } catch (_) {}
                            }
                            return st;
                        };
                        if (!cmd || typeof cmd !== 'object') return finish('INVALID_CMD');
                        if (cmd.id && window.__agyLastPromptCmdId === cmd.id) return finish('DUP');
                        if (window.__agyPromptCmdInFlightUntil && Date.now() < window.__agyPromptCmdInFlightUntil) {
                            return finish('BUSY');
                        }
                        if (cmd.requireIdleEmpty && (Date.now() - (window.__agyLastAutoCompactMs || 0)) < 15000) {
                            return finish('COOLDOWN');
                        }
                        const composer = explicitComposer || agyFindComposerInDoc(document);
                        if (!composer) return null;
                        const doc = composer.ownerDocument || document;
                        if (cmd.requireIdleEmpty) {
                            if (agyHasBusyControl(doc)) return finish('BUSY');
                            if (/^\/?compact$/i.test(String(cmd.text || '').trim()) && agyIsAlreadyCompactedInDom(doc, composer)) {
                                return finish('ALREADY_COMPACTED_DOM');
                            }
                            if (!agyIsComposerEmptyOrPlaceholder(composer)) {
                                return finish('USER_TYPING:' + agyGetComposerText(composer).slice(0, 24));
                            }
                        }
                        window.__agyLastPromptCmdId = cmd.id || '';
                        window.__agyPromptCmdInFlightUntil = Date.now() + 4000;
                        const text = String(cmd.text || '');
                        if (cmd.autoSend && /^\/?compact$/i.test(text.trim())) {
                            window.__agyCompactingUntil = Date.now() + 20000;
                            try { if (window.top) window.top.__agyCompactingUntil = window.__agyCompactingUntil; } catch (_) {}
                        }

                        agyInsertTextAsync(composer, text, function(inserted) {
                            if (!inserted) {
                                finish('INJECT_EMPTY');
                                return;
                            }
                            if (!cmd.autoSend) {
                                finish('INJECTED_OK');
                                return;
                            }
                            // Step 1: accept slash-command dropdown (if open) or submit directly
                            setTimeout(function() {
                                try {
                                    composer.focus();
                                    agyDispatchEnter(composer);
                                } catch (_) {}
                            }, 180);
                            // Step 2: if composer still holds text (e.g., slash-command chip selected), click scoped Send or press Enter
                            setTimeout(function() {
                                try {
                                    if (!agyIsComposerEmptyOrPlaceholder(composer) && !agyHasBusyControl(doc)) {
                                        composer.focus();
                                        if (!agyClickSendButtonScoped(composer)) {
                                            agyDispatchEnter(composer);
                                        }
                                    }
                                } catch (_) {}
                                if (!cmd.requireIdleEmpty) {
                                    finish('INJECTED_OK');
                                }
                            }, 500);
                            if (!cmd.requireIdleEmpty) {
                                return;
                            }
                            // Step 3 (verified auto-compact): defer final status until post-send check confirms submission
                            const isSubmittedNow = function() {
                                try {
                                    if (!composer.isConnected) return true;
                                    if (agyHasBusyControl(doc)) return true;
                                    if (agyIsComposerEmptyOrPlaceholder(composer)) return true;
                                    const cur = agyGetComposerText(composer).trim().toLowerCase();
                                    const targetLow = text.trim().toLowerCase();
                                    const targetBare = targetLow.replace(/^\/+/, '');
                                    if (cur === targetLow || (targetBare && cur === targetBare)) return false;
                                    return targetLow.length > 0 &&
                                        cur.indexOf(targetLow) === -1 &&
                                        (!targetBare || cur.indexOf(targetBare) === -1);
                                } catch (_) {
                                    return false;
                                }
                            };
                            setTimeout(function() {
                                if (isSubmittedNow()) {
                                    window.__agyLastAutoCompactMs = Date.now();
                                    finish('AUTO_COMPACT_SENT');
                                    return;
                                }
                                try {
                                    composer.focus();
                                    if (!agyClickSendButtonScoped(composer)) {
                                        agyDispatchEnter(composer);
                                    }
                                } catch (_) {}
                                setTimeout(function() {
                                    if (isSubmittedNow()) {
                                        window.__agyLastAutoCompactMs = Date.now();
                                        finish('AUTO_COMPACT_SENT');
                                    } else {
                                        finish('AUTO_COMPACT_NOT_SUBMITTED');
                                    }
                                }, 450);
                            }, 1050);
                        });

                        return cmd.requireIdleEmpty ? 'VERIFYING' : 'INJECTED_OK';
                    };

                    window.addEventListener('message', function(ev) {
                        try {
                            const d = ev && ev.data;
                            if (!d || typeof d !== 'object') return;
                            if (d.__agyFindBlob && window.__agyBlobCache && window.__agyBlobCache.has(d.__agyFindBlob)) {
                                const targetUrl = d.__agyFindBlob;
                                if (window.__agyHandledBlobUrls && window.__agyHandledBlobUrls.has(targetUrl)) {
                                    if (window.top) {
                                        window.top.postMessage({ __agyBlobFoundAck: targetUrl }, '*');
                                    }
                                    return;
                                }
                                const entry = window.__agyBlobCache.get(targetUrl);
                                if (entry && entry.blob) {
                                    noteBlobHandledLocally(targetUrl);
                                    const reader = new FileReader();
                                    reader.onloadend = function() {
                                        const res = typeof reader.result === 'string' ? reader.result : '';
                                        if (res && window.top) {
                                            window.top.postMessage({
                                                __agyBlobData: res,
                                                name: (entry.name && entry.name.trim()) ? entry.name.trim() : (d.name || 'download'),
                                                mime: entry.mime || d.mime || 'application/octet-stream',
                                                url: targetUrl
                                            }, '*');
                                        }
                                    };
                                    reader.readAsDataURL(entry.blob);
                                }
                            } else if (d.__agyBlobFoundAck && window.top === window) {
                                const ackUrl = String(d.__agyBlobFoundAck || '');
                                if (ackUrl) {
                                    window.__agyPendingCrossFrameBlob = ackUrl;
                                    noteBlobHandledLocally(ackUrl);
                                }
                            } else if (d.__agyBlobData && window.top === window) {
                                if (d.url) {
                                    window.__agyPendingCrossFrameBlob = String(d.url);
                                    noteBlobHandledLocally(String(d.url));
                                }
                                if (window.AntigravityBridge && window.AntigravityBridge.saveBase64Download) {
                                    window.AntigravityBridge.saveBase64Download(d.__agyBlobData, d.name || 'download', d.mime || 'application/octet-stream');
                                }
                            } else if (d.__agyPromptCmd && typeof d.__agyPromptCmd === 'object') {
                                const cmd = d.__agyPromptCmd;
                                const syncRes = window.__agyRunPromptCommand(cmd, function(status) {
                                    if (window.top) {
                                        window.top.postMessage({ __agyPromptCmdRes: { id: cmd.id, status: status } }, '*');
                                    }
                                });
                                if (syncRes === null) {
                                    // Relay further down to nested iframes if any
                                    for (let i = 0; i < window.frames.length; i++) {
                                        try { window.frames[i].postMessage({ __agyPromptCmd: cmd }, '*'); } catch (_) {}
                                    }
                                }
                            } else if (d.__agyPromptCmdRes && window.top === window) {
                                window.__agyLastPromptCmdRes = d.__agyPromptCmdRes;
                                const st = String(d.__agyPromptCmdRes.status || '');
                                const resId = String(d.__agyPromptCmdRes.id || '');
                                if (window.AntigravityBridge && window.AntigravityBridge.onAutoCompactResult &&
                                    resId.indexOf('ac_') === 0) {
                                    window.AntigravityBridge.onAutoCompactResult(st);
                                }
                                if (window.AntigravityBridge && window.AntigravityBridge.onPromptCmdResult &&
                                    resId.indexOf('pr_') === 0) {
                                    window.AntigravityBridge.onPromptCmdResult(resId, st);
                                }
                            }
                        } catch (_) {}
                    });

                    const recordAnchorDownload = function(el) {
                        try {
                            if (!el) return false;
                            const dl = (el.getAttribute && el.getAttribute('download')) || el.download;
                            const href = (el.getAttribute && el.getAttribute('href')) || el.href || '';
                            const meta = getSharedMeta();
                            let resolvedName = '';
                            if (dl && typeof dl === 'string' && dl.trim()) {
                                resolvedName = dl.trim();
                                meta.__agyLastDownloadName = resolvedName;
                                meta.__agyLastDownloadAt = Date.now();
                            } else if (href && href.indexOf('blob:') !== 0 && href.indexOf('data:') !== 0) {
                                const seg = href.split('?')[0].split('#')[0].split('/').pop();
                                if (seg && seg.indexOf('.') !== -1) {
                                    resolvedName = decodeURIComponent(seg);
                                    meta.__agyLastDownloadName = resolvedName;
                                    meta.__agyLastDownloadAt = Date.now();
                                }
                            } else {
                                const hintSrc = ((el.getAttribute && (el.getAttribute('title') || el.getAttribute('aria-label'))) || el.textContent || '').trim();
                                const apkMatch = hintSrc.match(/([A-Za-z0-9._-]+\.apk)\b/i);
                                if (apkMatch && apkMatch[1]) {
                                    resolvedName = apkMatch[1];
                                    meta.__agyLastDownloadName = resolvedName;
                                    meta.__agyLastDownloadAt = Date.now();
                                }
                            }

                            if (href && href.indexOf('blob:') === 0) {
                                const sc = getSharedBlobCache();
                                const entry = (window.__agyBlobCache && window.__agyBlobCache.get(href)) ||
                                    (sc && sc.get(href)) || null;
                                if (entry && entry.blob) {
                                    if (resolvedName && !entry.name) {
                                        entry.name = resolvedName;
                                    }
                                    let alreadyHandled = !!(window.__agyHandledBlobUrls && window.__agyHandledBlobUrls.has(href));
                                    if (!alreadyHandled) {
                                        try {
                                            alreadyHandled = !!(window.top && window.top.__agyHandledBlobUrls && window.top.__agyHandledBlobUrls.has(href));
                                        } catch (_) {}
                                    }
                                    if (alreadyHandled) {
                                        return true;
                                    }
                                    window.__agyReadAndSendBlob(
                                        entry.blob,
                                        resolvedName || (entry.name && entry.name.trim()) || 'download',
                                        entry.mime || '',
                                        href
                                    );
                                    return true;
                                }
                            }
                        } catch (_) {}
                        return false;
                    };

                    document.addEventListener('click', function(e) {
                        const a = e.target && e.target.closest ? e.target.closest('a[download], a[href^="blob:"], a[href^="data:"]') : null;
                        if (a && recordAnchorDownload(a)) {
                            e.preventDefault();
                            e.stopImmediatePropagation();
                        }
                    }, true);

                    if (typeof HTMLAnchorElement !== 'undefined' && HTMLAnchorElement.prototype && HTMLAnchorElement.prototype.click) {
                        const origAnchorClick = HTMLAnchorElement.prototype.click;
                        HTMLAnchorElement.prototype.click = function() {
                            if (recordAnchorDownload(this)) {
                                return;
                            }
                            return origAnchorClick.apply(this, arguments);
                        };
                    }

                    if (typeof EventTarget !== 'undefined' && EventTarget.prototype && EventTarget.prototype.dispatchEvent) {
                        const origDispatchEvent = EventTarget.prototype.dispatchEvent;
                        EventTarget.prototype.dispatchEvent = function(ev) {
                            try {
                                if (ev && ev.type === 'click' && this && this.tagName === 'A' && recordAnchorDownload(this)) {
                                    if (typeof ev.preventDefault === 'function') ev.preventDefault();
                                    return false;
                                }
                            } catch (_) {}
                            return origDispatchEvent.apply(this, arguments);
                        };
                    }
                }
            } catch (_) {}

            // 2. Style polish + inline toolbar fullscreen button styles
            try {
                const mountStyle = function() {
                    try {
                        if (!window.__agyLinkContextMenuHooked &&
                            window.AntigravityBridge &&
                            typeof window.AntigravityBridge.onLinkLongPressed === 'function') {
                            window.__agyLinkContextMenuHooked = true;
                            document.addEventListener('contextmenu', function(ev) {
                                try {
                                    let anchor = null;
                                    const path = typeof ev.composedPath === 'function' ? ev.composedPath() : null;
                                    if (path && path.length) {
                                        for (let i = 0; i < path.length; i++) {
                                            const n = path[i];
                                            if (n && n.nodeType === 1 && n.tagName === 'A' && n.href) {
                                                anchor = n;
                                                break;
                                            }
                                        }
                                    }
                                    if (!anchor && ev.target && typeof ev.target.closest === 'function') {
                                        anchor = ev.target.closest('a[href]');
                                    }
                                    if (anchor && anchor.href && !/^javascript:/i.test(anchor.href)) {
                                        ev.preventDefault();
                                        ev.stopPropagation();
                                        window.AntigravityBridge.onLinkLongPressed(String(anchor.href));
                                    }
                                } catch (_) {}
                            }, true);
                        }
                        if (!window.__agyClipboardBridged &&
                            window.AntigravityBridge &&
                            typeof window.AntigravityBridge.copyToClipboard === 'function') {
                            window.__agyClipboardBridged = true;
                            const origClipboard = navigator.clipboard;
                            const origWriteText = origClipboard && typeof origClipboard.writeText === 'function'
                                ? origClipboard.writeText.bind(origClipboard)
                                : null;
                            if (origClipboard && origWriteText) {
                                try {
                                    origClipboard.writeText = function(text) {
                                        const s = text == null ? '' : String(text);
                                        try { window.AntigravityBridge.copyToClipboard(s); } catch (_) {}
                                        return origWriteText(s).catch(function() { return undefined; });
                                    };
                                } catch (_) {}
                            }
                        }
                    } catch (_) {}
                    try {
                        if (document.getElementById('agy-native-android-style')) return;
                        const target = document.head || document.documentElement;
                        if (!target) return;
                        const style = document.createElement('style');
                        style.id = 'agy-native-android-style';
                        style.textContent = `
                            :root {
                                color-scheme: light dark;
                            }
                            * {
                                -webkit-tap-highlight-color: transparent !important;
                            }
                            html, body {
                                overscroll-behavior-x: none !important;
                            }
                            p, li, pre, code, blockquote, td, th, h1, h2, h3, h4, h5, h6, a,
                            article, [role="article"], [role="log"] *,
                            [role="region"] p, [role="region"] li, [role="region"] pre,
                            [role="region"] code, [role="region"] span, [role="region"] a {
                                -webkit-user-select: text !important;
                                user-select: text !important;
                                -webkit-touch-callout: default !important;
                            }
                            button, button *, [role="button"], [role="button"] *,
                            nav, nav *, header, header *, svg, svg *,
                            #agy-native-fs-btn, #agy-native-usage-pill {
                                -webkit-user-select: none !important;
                                user-select: none !important;
                            }
                            ::selection {
                                background: rgba(99, 102, 241, 0.35) !important;
                            }
                            ::-webkit-scrollbar {
                                width: 4px;
                                height: 4px;
                            }
                            ::-webkit-scrollbar-thumb {
                                background: rgba(129, 140, 248, 0.35);
                                border-radius: 2px;
                            }
                            #agy-native-fs-btn {
                                display: inline-flex;
                                align-items: center;
                                justify-content: center;
                                width: 30px;
                                height: 30px;
                                min-width: 30px;
                                padding: 0;
                                margin: 0 2px;
                                border: none;
                                border-radius: 6px;
                                background: transparent;
                                color: inherit;
                                opacity: 0.8;
                                cursor: pointer;
                                flex-shrink: 0;
                                vertical-align: middle;
                                transition: opacity 0.15s ease, background-color 0.15s ease;
                            }
                            #agy-native-fs-btn:hover, #agy-native-fs-btn:active {
                                opacity: 1;
                                background: rgba(128, 128, 128, 0.18);
                            }
                            #agy-native-fs-btn svg {
                                width: 18px;
                                height: 18px;
                                display: block;
                                pointer-events: none;
                            }
                            #agy-native-usage-pill {
                                display: inline-flex;
                                align-items: center;
                                justify-content: center;
                                height: 22px;
                                padding: 0 7px;
                                margin: 0 3px;
                                border: 1px solid rgba(148, 163, 184, 0.45);
                                border-radius: 11px;
                                background: rgba(15, 23, 42, 0.78);
                                color: #e2e8f0;
                                font-size: 10px;
                                font-weight: 600;
                                font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
                                letter-spacing: 0.01em;
                                white-space: nowrap;
                                cursor: pointer;
                                flex-shrink: 0;
                                vertical-align: middle;
                            }
                            #agy-native-usage-pill.agy-sev-ok {
                                border-color: rgba(16, 185, 129, 0.55);
                                color: #6ee7b7;
                            }
                            #agy-native-usage-pill.agy-sev-warn {
                                border-color: rgba(245, 158, 11, 0.6);
                                color: #fcd34d;
                            }
                            #agy-native-usage-pill.agy-sev-danger {
                                border-color: rgba(239, 68, 68, 0.7);
                                color: #fca5a5;
                            }
                            #agy-native-usage-pill.agy-sev-muted {
                                border-color: rgba(148, 163, 184, 0.45);
                                color: #cbd5e1;
                            }
                            #agy-native-usage-pill.agy-seg-mode {
                                border-color: rgba(148, 163, 184, 0.45);
                                color: #cbd5e1;
                            }
                            #agy-native-usage-pill .agy-seg-ok {
                                color: #6ee7b7;
                            }
                            #agy-native-usage-pill .agy-seg-warn {
                                color: #fcd34d;
                            }
                            #agy-native-usage-pill .agy-seg-danger {
                                color: #fca5a5;
                            }
                            #agy-native-usage-pill .agy-seg-muted {
                                color: #cbd5e1;
                            }
                            #agy-native-usage-pill .agy-seg-sep {
                                color: rgba(148, 163, 184, 0.7);
                                margin: 0 3px;
                            }
                        `;
                        target.appendChild(style);
                    } catch (_) {}
                };
                if (document.head || document.documentElement) {
                    mountStyle();
                } else {
                    document.addEventListener('DOMContentLoaded', mountStyle);
                }
            } catch (_) {}

            // 3. WebSocket + EventSource registry for connection persistence & resume reconnect
            try {
                if (!window.__AGY_CLEAN_WEBRTC_MODE__) {
                if (!window.__agyWsPatched && typeof window.WebSocket === 'function') {
                    window.__agyWsPatched = true;
                    window.__agySockets = new Set();
                    const OrigWS = window.WebSocket;
                    const origSend = OrigWS.prototype && OrigWS.prototype.send;
                    if (origSend) {
                        OrigWS.prototype.send = function() {
                            try { this.__agyLastTx = Date.now(); } catch (_) {}
                            return origSend.apply(this, arguments);
                        };
                    }
                    const PatchedWS = function(url, protocols) {
                        const ws = protocols !== undefined ? new OrigWS(url, protocols) : new OrigWS(url);
                        try {
                            const now = Date.now();
                            ws.__agyCreatedAt = now;
                            ws.__agyLastRx = now;
                            ws.__agyLastTx = now;
                            window.__agySockets.add(ws);
                            ws.addEventListener('open', function() { ws.__agyLastRx = Date.now(); });
                            ws.addEventListener('message', function() { ws.__agyLastRx = Date.now(); });
                            ws.addEventListener('close', function(ev) {
                                window.__agySockets.delete(ws);
                                try {
                                    window.__agyLastWsClose = String((ev && ev.code) || 0);
                                    if (typeof window.__agyNotifyNetDiag === 'function') window.__agyNotifyNetDiag();
                                } catch (_) {}
                            });
                        } catch (_) {}
                        return ws;
                    };
                    PatchedWS.prototype = OrigWS.prototype;
                    try { Object.setPrototypeOf(PatchedWS, OrigWS); } catch (_) {}
                    PatchedWS.CONNECTING = OrigWS.CONNECTING;
                    PatchedWS.OPEN = OrigWS.OPEN;
                    PatchedWS.CLOSING = OrigWS.CLOSING;
                    PatchedWS.CLOSED = OrigWS.CLOSED;
                    window.WebSocket = PatchedWS;
                }

                if (!window.__agyEsPatched && typeof window.EventSource === 'function') {
                    window.__agyEsPatched = true;
                    window.__agyEventSources = new Set();
                    const OrigES = window.EventSource;
                    const PatchedES = function(url, config) {
                        const es = config !== undefined ? new OrigES(url, config) : new OrigES(url);
                        try {
                            es.__agyLastRx = Date.now();
                            window.__agyEventSources.add(es);
                            es.addEventListener('open', function() { es.__agyLastRx = Date.now(); });
                            es.addEventListener('message', function() { es.__agyLastRx = Date.now(); });
                            es.addEventListener('error', function() {
                                if (es.readyState === 2) {
                                    window.__agyEventSources.delete(es);
                                }
                            });
                        } catch (_) {}
                        return es;
                    };
                    PatchedES.prototype = OrigES.prototype;
                    try { Object.setPrototypeOf(PatchedES, OrigES); } catch (_) {}
                    PatchedES.CONNECTING = OrigES.CONNECTING;
                    PatchedES.OPEN = OrigES.OPEN;
                    PatchedES.CLOSED = OrigES.CLOSED;
                    window.EventSource = PatchedES;
                }

                if (!window.__agyRtcPatched && typeof window.RTCPeerConnection === 'function') {
                    window.__agyRtcPatched = true;
                    window.__agyPeerConnections = new Set();
                    const OrigRTC = window.RTCPeerConnection;
                    if (OrigRTC.prototype &&
                        typeof OrigRTC.prototype.createDataChannel === 'function' &&
                        !OrigRTC.prototype.__agyCreateDcPatched) {
                        OrigRTC.prototype.__agyCreateDcPatched = true;
                        const origCreateDc = OrigRTC.prototype.createDataChannel;
                        OrigRTC.prototype.createDataChannel = function() {
                            const dc = origCreateDc.apply(this, arguments);
                            try {
                                if (dc && typeof window.__agyAttachDataChannel === 'function') {
                                    window.__agyAttachDataChannel(dc);
                                }
                            } catch (_) {}
                            return dc;
                        };
                    }
                    const PatchedRTC = function() {
                        const pc = new OrigRTC(...arguments);
                        try {
                            pc.__agyCreatedAt = Date.now();
                            pc.__agyDropStartedAt = 0;
                            window.__agyPeerConnections.add(pc);
                            if (typeof window.__agyOldestIceDropMs !== 'function') {
                                window.__agyOldestIceDropMs = function() {
                                    let maxAge = 0;
                                    const nowTs = Date.now();
                                    if (window.__agyPeerConnections) {
                                        window.__agyPeerConnections.forEach(function(p) {
                                            if (!p || !p.__agyDropStartedAt) return;
                                            const dropped = p.iceConnectionState === 'disconnected' ||
                                                p.iceConnectionState === 'failed' ||
                                                p.connectionState === 'disconnected' ||
                                                p.connectionState === 'failed';
                                            if (!dropped) {
                                                p.__agyDropStartedAt = 0;
                                                return;
                                            }
                                            if ((window.__agyLastDcRxAt && window.__agyLastDcRxAt > p.__agyDropStartedAt) ||
                                                (window.__agyLastHttpRxAt && window.__agyLastHttpRxAt > p.__agyDropStartedAt)) {
                                                p.__agyDropStartedAt = 0;
                                                return;
                                            }
                                            const age = nowTs - p.__agyDropStartedAt;
                                            if (age > maxAge) maxAge = age;
                                        });
                                    }
                                    return maxAge;
                                };
                            }
                            const hasHealthyRemoteTransport = function(sinceTs) {
                                if (typeof window.__agyGetDisconnectOverlayKind === 'function' &&
                                    window.__agyGetDisconnectOverlayKind() === 'CARD') {
                                    return false;
                                }
                                const baseline = sinceTs || (Date.now() - 6000);
                                if (window.__agyLastDcRxAt && window.__agyLastDcRxAt > baseline) return true;
                                if (window.__agyLastHttpRxAt && window.__agyLastHttpRxAt > baseline) return true;
                                let healthyPc = false;
                                if (window.__agyPeerConnections) {
                                    window.__agyPeerConnections.forEach(function(p) {
                                        if (p &&
                                            p.connectionState === 'connected' &&
                                            (p.iceConnectionState === 'connected' || p.iceConnectionState === 'completed')) {
                                            healthyPc = true;
                                        }
                                    });
                                }
                                return healthyPc;
                            };
                            const scheduleRtcDropRecovery = function() {
                                if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) return;
                                const dropTs = pc.__agyDropStartedAt || (pc.__agyDropStartedAt = Date.now());
                                // Wake Chromium HTTP/2 & QUIC socket pool onto the new Wi-Fi AP / VPN route immediately
                                try {
                                    fetch(window.location.origin + '/favicon.ico?_roam=' + Date.now(), {
                                        method: 'HEAD',
                                        mode: 'no-cors',
                                        cache: 'no-store'
                                    }).catch(function() {});
                                } catch (_) {}
                                if (window.__agyRtcDropTimer) return;
                                window.__agyRtcDropTimer = setTimeout(function() {
                                    window.__agyRtcDropTimer = null;
                                    try {
                                        if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) return;
                                        if (hasHealthyRemoteTransport(dropTs)) {
                                            pc.__agyDropStartedAt = 0;
                                            return;
                                        }
                                        const nowR = Date.now();
                                        if (!pc.__agyIceRestartedAt || (nowR - pc.__agyIceRestartedAt) > 12000) {
                                            pc.__agyIceRestartedAt = nowR;
                                            if (typeof pc.restartIce === 'function') {
                                                try { pc.restartIce(); } catch (_) {}
                                            }
                                            try { window.dispatchEvent(new Event('online')); } catch (_) {}
                                            window.__agyRtcDropTimer = setTimeout(function() {
                                                window.__agyRtcDropTimer = null;
                                                try {
                                                    if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) return;
                                                    if (hasHealthyRemoteTransport(dropTs)) {
                                                        pc.__agyDropStartedAt = 0;
                                                        return;
                                                    }
                                                    if (typeof window.__agyIsUserTyping === 'function' && window.__agyIsUserTyping()) return;
                                                    if (window.AntigravityBridge && typeof window.AntigravityBridge.onRemoteSessionStuck === 'function') {
                                                        window.AntigravityBridge.onRemoteSessionStuck('rtc_disconnected');
                                                    }
                                                } catch (_) {}
                                            }, 5000);
                                            return;
                                        }
                                        if (typeof window.__agyIsUserTyping === 'function' && window.__agyIsUserTyping()) return;
                                        if (window.AntigravityBridge && typeof window.AntigravityBridge.onRemoteSessionStuck === 'function') {
                                            window.AntigravityBridge.onRemoteSessionStuck('rtc_disconnected');
                                        }
                                    } catch (_) {}
                                }, 1200);
                            };
                            const cleanupIfClosed = function() {
                                try {
                                    window.__agyLastPcState = String(pc.connectionState || '') + '/' + String(pc.iceConnectionState || '');
                                    if (typeof window.__agyNotifyNetDiag === 'function') window.__agyNotifyNetDiag();
                                    if (pc.connectionState === 'closed' || pc.signalingState === 'closed') {
                                        pc.__agyDropStartedAt = 0;
                                        window.__agyPeerConnections.delete(pc);
                                    } else if (pc.iceConnectionState === 'connected' || pc.iceConnectionState === 'completed') {
                                        if (pc.connectionState === 'connected') {
                                            pc.__agyDropStartedAt = 0;
                                        }
                                        if (typeof window.__agyScheduleReadyCheck === 'function') {
                                            window.__agyScheduleReadyCheck(60);
                                        }
                                    } else if (pc.iceConnectionState === 'disconnected' ||
                                        pc.iceConnectionState === 'failed' ||
                                        pc.connectionState === 'disconnected' ||
                                        pc.connectionState === 'failed') {
                                        if (!pc.__agyDropStartedAt) {
                                            pc.__agyDropStartedAt = Date.now();
                                        }
                                        if (typeof window.__agyScheduleReadyCheck === 'function') {
                                            window.__agyScheduleReadyCheck(40);
                                        }
                                        scheduleRtcDropRecovery();
                                    }
                                } catch (_) {}
                            };
                            pc.addEventListener('connectionstatechange', cleanupIfClosed);
                            pc.addEventListener('iceconnectionstatechange', cleanupIfClosed);
                            pc.addEventListener('datachannel', function(ev) {
                                try {
                                    if (ev && ev.channel && typeof window.__agyAttachDataChannel === 'function') {
                                        window.__agyAttachDataChannel(ev.channel);
                                    }
                                } catch (_) {}
                            });
                        } catch (_) {}
                        return pc;
                    };
                    PatchedRTC.prototype = OrigRTC.prototype;
                    try { Object.setPrototypeOf(PatchedRTC, OrigRTC); } catch (_) {}
                    if (typeof OrigRTC.generateCertificate === 'function') {
                        PatchedRTC.generateCertificate = OrigRTC.generateCertificate;
                    }
                    window.RTCPeerConnection = PatchedRTC;
                }
                }
            } catch (_) {}

            // 4. Inline web toolbar integration for Fullscreen Exit button + SPA route resync
            try {
                if (!window.__agyToolbarHelperReady) {
                    window.__agyToolbarHelperReady = true;

                    const isNonMountTag = function(el) {
                        if (!el || !el.tagName) return true;
                        const tag = el.tagName.toUpperCase();
                        return tag === 'BUTTON' || tag === 'A' || tag === 'SVG' || tag === 'INPUT' || tag === 'IMG';
                    };

                    const queryAllDeep = function(root, selector) {
                        const out = [];
                        const seen = new Set();
                        const start = root === document ? (document.documentElement || document.body) : root;
                        if (!start) return out;
                        const stack = [start];
                        let count = 0;
                        while (stack.length > 0 && count < 4000) {
                            const node = stack.pop();
                            if (!node || seen.has(node)) continue;
                            seen.add(node);
                            count++;
                            if (node.nodeType === 1) {
                                try {
                                    if (node.matches && node.matches(selector)) {
                                        out.push(node);
                                    }
                                } catch (_) {}
                                if (node.shadowRoot) {
                                    const sc = node.shadowRoot.children;
                                    for (let i = sc.length - 1; i >= 0; i--) {
                                        stack.push(sc[i]);
                                    }
                                }
                                const ch = node.children;
                                if (ch) {
                                    for (let i = ch.length - 1; i >= 0; i--) {
                                        stack.push(ch[i]);
                                    }
                                }
                            }
                        }
                        return out;
                    };

                    window.__agyFindWebToolbar = function() {
                        const vw = window.innerWidth || document.documentElement.clientWidth || 360;

                        // Strategy 1: Direct top-right header action group (e.g., Feedback / Account Avatar)
                        const controls = queryAllDeep(document, 'button, [role="button"], a').filter(function(el) {
                            if (!el || el.id === 'agy-native-fs-btn' || el === window.__agyFsBtnRef) return false;
                            const st = window.getComputedStyle(el);
                            if (st.display === 'none' || st.visibility === 'hidden' || st.opacity === '0') return false;
                            const rect = el.getBoundingClientRect();
                            return rect.top >= -4 &&
                                rect.top <= 76 &&
                                rect.bottom <= 96 &&
                                rect.height >= 20 &&
                                rect.height <= 64 &&
                                rect.width >= 20 &&
                                rect.width <= 64 &&
                                rect.right >= vw * 0.55;
                        });

                        if (controls.length > 0) {
                            controls.sort(function(a, b) {
                                return b.getBoundingClientRect().right - a.getBoundingClientRect().right;
                            });
                            const rightmost = controls[0];
                            let bestActionGroup = null;
                            let fallbackBar = null;
                            let cur = rightmost.parentElement;
                            let depth = 0;
                            while (cur && depth < 4 && cur !== document.body && cur !== document.documentElement) {
                                if (!isNonMountTag(cur)) {
                                    const st = window.getComputedStyle(cur);
                                    const pRect = cur.getBoundingClientRect();
                                    const isHoriz = st.display &&
                                        (st.display.indexOf('flex') !== -1 || st.display.indexOf('grid') !== -1) &&
                                        st.flexDirection !== 'column';
                                    if (st.display !== 'none' &&
                                        st.visibility !== 'hidden' &&
                                        isHoriz &&
                                        pRect.top >= -4 &&
                                        pRect.top <= 52 &&
                                        pRect.height >= 24 &&
                                        pRect.height <= 92 &&
                                        pRect.width >= 60 &&
                                        pRect.right >= vw * 0.85) {
                                        let containedCount = 0;
                                        for (let j = 0; j < controls.length; j++) {
                                            if (cur.contains(controls[j])) containedCount++;
                                        }
                                        if (!bestActionGroup && pRect.width < vw * 0.65 && containedCount >= 2) {
                                            bestActionGroup = cur;
                                            break;
                                        }
                                        if (!fallbackBar && pRect.width >= vw * 0.45) {
                                            fallbackBar = cur;
                                        }
                                    }
                                }
                                cur = cur.parentElement;
                                depth++;
                            }
                            if (bestActionGroup) return bestActionGroup;
                            if (fallbackBar) return fallbackBar;
                        }

                        // Strategy 2: Semantic / flex-or-grid fallback
                        const isVisibleBar = function(el, minWidthRatio) {
                            if (!el || el.id === 'agy-native-fs-btn' || el === window.__agyFsBtnRef || isNonMountTag(el)) return false;
                            const st = window.getComputedStyle(el);
                            if (st.display === 'none' || st.visibility === 'hidden' || st.opacity === '0') return false;
                            const rect = el.getBoundingClientRect();
                            return rect.top >= -4 &&
                                rect.top <= 40 &&
                                rect.height >= 26 &&
                                rect.height <= 92 &&
                                rect.width >= vw * minWidthRatio;
                        };

                        let bar = null;
                        const semantic = queryAllDeep(
                            document,
                            'header, [role="toolbar"], [role="banner"], mat-toolbar, .monaco-workbench .part.titlebar'
                        ).filter(function(el) { return isVisibleBar(el, 0.45); });

                        if (semantic.length > 0) {
                            semantic.sort(function(a, b) {
                                return a.getBoundingClientRect().top - b.getBoundingClientRect().top;
                            });
                            bar = semantic[0];
                        } else {
                            const candidates = queryAllDeep(document, 'nav, div').filter(function(el) {
                                if (!isVisibleBar(el, 0.65)) return false;
                                const st = window.getComputedStyle(el);
                                if (!st.display || (st.display.indexOf('flex') === -1 && st.display.indexOf('grid') === -1)) return false;
                                if (st.flexDirection === 'column') return false;
                                return queryAllDeep(el, 'button, [role="button"], a').length >= 1;
                            });
                            if (candidates.length > 0) {
                                candidates.sort(function(a, b) {
                                    const rectDiff = a.getBoundingClientRect().top - b.getBoundingClientRect().top;
                                    if (Math.abs(rectDiff) > 8) return rectDiff;
                                    return b.querySelectorAll('*').length < a.querySelectorAll('*').length ? 1 : -1;
                                });
                                bar = candidates[candidates.length - 1];
                            }
                        }

                        if (!bar || isNonMountTag(bar)) return null;

                        const barRect = bar.getBoundingClientRect();
                        const children = Array.from(bar.children);
                        for (let i = children.length - 1; i >= 0; i--) {
                            const ch = children[i];
                            if (!ch || ch.id === 'agy-native-fs-btn' || ch === window.__agyFsBtnRef || isNonMountTag(ch)) continue;
                            const chRect = ch.getBoundingClientRect();
                            const chStyle = window.getComputedStyle(ch);
                            if (chStyle.display !== 'none' &&
                                chRect.height >= 20 &&
                                chRect.width > 0 &&
                                chRect.width < barRect.width * 0.72 &&
                                chRect.right >= barRect.right - 28 &&
                                (queryAllDeep(ch, 'button, [role="button"], a').length >= 1 ||
                                    chStyle.display.indexOf('flex') !== -1 ||
                                    chStyle.display.indexOf('grid') !== -1)) {
                                return ch;
                            }
                        }
                        return bar;
                    };

                    const hasHeaderCollision = function(targetToolbar, injectedNodes) {
                        try {
                            const vw = window.innerWidth || document.documentElement.clientWidth || 360;
                            const validNodes = injectedNodes.filter(function(n) { return !!(n && n.isConnected); });
                            if (!validNodes.length) return false;

                            const rects = validNodes.map(function(n) { return n.getBoundingClientRect(); });
                            for (let i = 0; i < rects.length; i++) {
                                const r = rects[i];
                                if (r.width <= 0 || r.height <= 0) continue;
                                if (r.left < 4 || r.right > vw - 2) return true;
                            }

                            if (targetToolbar && targetToolbar.scrollWidth > targetToolbar.clientWidth + 3) {
                                return true;
                            }

                            const headerPeers = queryAllDeep(document, 'button, [role="button"], a, img, svg').filter(function(el) {
                                if (!el || el.id === 'agy-native-fs-btn' || el.id === 'agy-native-usage-pill') return false;
                                for (let k = 0; k < validNodes.length; k++) {
                                    if (el === validNodes[k] || validNodes[k].contains(el) || el.contains(validNodes[k])) {
                                        return false;
                                    }
                                }
                                const st = window.getComputedStyle(el);
                                if (st.display === 'none' || st.visibility === 'hidden' || parseFloat(st.opacity || '1') <= 0.05) {
                                    return false;
                                }
                                const er = el.getBoundingClientRect();
                                return er.width >= 10 && er.height >= 10 && er.top >= -4 && er.top <= 84 && er.bottom <= 104;
                            });

                            for (let i = 0; i < rects.length; i++) {
                                const a = rects[i];
                                if (a.width <= 0 || a.height <= 0) continue;
                                for (let j = 0; j < headerPeers.length; j++) {
                                    const b = headerPeers[j].getBoundingClientRect();
                                    const overlapX = Math.min(a.right, b.right) - Math.max(a.left, b.left);
                                    const overlapY = Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top);
                                    if (overlapX > 2 && overlapY > 2) {
                                        return true;
                                    }
                                }
                            }
                        } catch (_) {}
                        return false;
                    };

                    const renderUsagePillContent = function(pill) {
                        const segs = Array.isArray(window.__agyUsagePillSegments) ? window.__agyUsagePillSegments : null;
                        if (segs && segs.length > 0) {
                            pill.className = 'agy-seg-mode';
                            while (pill.firstChild) pill.removeChild(pill.firstChild);
                            for (let i = 0; i < segs.length; i++) {
                                const seg = segs[i];
                                if (!seg || !seg.text) continue;
                                if (i > 0) {
                                    const sep = document.createElement('span');
                                    sep.className = 'agy-seg-sep';
                                    sep.textContent = '·';
                                    pill.appendChild(sep);
                                }
                                const sp = document.createElement('span');
                                const sev = (seg.severity === 'ok' || seg.severity === 'warn' || seg.severity === 'danger')
                                    ? seg.severity
                                    : 'muted';
                                sp.className = 'agy-seg-' + sev;
                                sp.textContent = String(seg.text);
                                pill.appendChild(sp);
                            }
                        } else {
                            pill.textContent = window.__agyUsagePillLabel || 'Usage';
                            pill.className = 'agy-sev-' + (window.__agyUsagePillSev || 'muted');
                        }
                    };

                    window.__agySyncUsagePillInToolbar = function(targetToolbar, fsBtn) {
                        try {
                            const existingPill = window.__agyUsagePillRef || document.getElementById('agy-native-usage-pill');
                            const shouldShow = !!(window.__agyImmersiveMode && window.__agyUsageHudEnabled !== false && targetToolbar && fsBtn);
                            if (!shouldShow) {
                                if (existingPill && existingPill.parentNode) {
                                    existingPill.parentNode.removeChild(existingPill);
                                }
                                return false;
                            }
                            let pill = existingPill;
                            if (!pill) {
                                pill = document.createElement('button');
                                pill.id = 'agy-native-usage-pill';
                                pill.type = 'button';
                                pill.setAttribute('aria-label', 'Open Usage and Quota Details');
                                pill.title = 'Usage & Quota Details';
                                pill.addEventListener('click', function(e) {
                                    e.preventDefault();
                                    e.stopPropagation();
                                    if (window.AntigravityBridge && window.AntigravityBridge.openUsageSheet) {
                                        window.AntigravityBridge.openUsageSheet();
                                    }
                                });
                                window.__agyUsagePillRef = pill;
                            }
                            renderUsagePillContent(pill);
                            if (fsBtn.parentNode === targetToolbar && pill.nextSibling !== fsBtn) {
                                targetToolbar.insertBefore(pill, fsBtn);
                            }
                            if (hasHeaderCollision(targetToolbar, [pill, fsBtn])) {
                                if (pill.parentNode) pill.parentNode.removeChild(pill);
                                return false;
                            }
                            return true;
                        } catch (_) {
                            return false;
                        }
                    };

                    window.__agyUpdateInlineUsagePill = function(enabled, label, severity, segmentsJson) {
                        const nextEnabled = !!enabled;
                        const nextLabel = (typeof label === 'string' && label) ? label : (window.__agyUsagePillLabel || '');
                        const nextSev = (typeof severity === 'string' && severity) ? severity : (window.__agyUsagePillSev || 'muted');
                        const nextSegRaw = (typeof segmentsJson === 'string' && segmentsJson) ? segmentsJson : '';
                        const nextSig = (nextEnabled ? '1' : '0') + '|' + nextLabel + '|' + nextSev + '|' + nextSegRaw;
                        const existingPill = window.__agyUsagePillRef || document.getElementById('agy-native-usage-pill');
                        if (window.__agyUsagePillLastSig === nextSig) {
                            if (!nextEnabled && (!existingPill || !existingPill.isConnected)) return;
                            if (nextEnabled && existingPill && existingPill.isConnected) return;
                        }
                        window.__agyUsagePillLastSig = nextSig;
                        window.__agyUsageHudEnabled = nextEnabled;
                        if (nextLabel) window.__agyUsagePillLabel = nextLabel;
                        if (nextSev) window.__agyUsagePillSev = nextSev;
                        if (nextSegRaw) {
                            try {
                                const parsed = JSON.parse(nextSegRaw);
                                if (Array.isArray(parsed) && parsed.length > 0) {
                                    window.__agyUsagePillSegments = parsed;
                                }
                            } catch (_) {}
                        }
                        if (nextEnabled && window.__agyImmersiveMode && existingPill && existingPill.isConnected) {
                            existingPill.className = 'agy-sev-' + (window.__agyUsagePillSev || 'muted');
                            renderUsagePillContent(existingPill, window.__agyUsagePillSegments, window.__agyUsagePillLabel || 'Usage');
                            return;
                        }
                        if (window.__agyImmersiveMode && typeof window.__agySyncFullscreenButton === 'function') {
                            window.__agySyncFullscreenButton(true);
                        } else {
                            window.__agySyncUsagePillInToolbar(null, null);
                        }
                    };

                    window.__agySyncFullscreenButton = function(isImmersive) {
                        if (typeof isImmersive === 'boolean') {
                            window.__agyImmersiveMode = isImmersive;
                        }
                        const active = !!window.__agyImmersiveMode;
                        const existing = window.__agyFsBtnRef || document.getElementById('agy-native-fs-btn');
                        const vwNow = window.innerWidth || document.documentElement.clientWidth || 360;
                        const layoutKey = vwNow + '|' + (window.location.pathname || '');

                        if (!active) {
                            window.__agyCollisionBlockedKey = '';
                            if (existing && existing.parentNode) {
                                existing.parentNode.removeChild(existing);
                            }
                            window.__agySyncUsagePillInToolbar(null, null);
                            if (window.AntigravityBridge && window.AntigravityBridge.onWebToolbarMountState) {
                                window.AntigravityBridge.onWebToolbarMountState(false);
                            }
                            return false;
                        }

                        if (window.__agyCollisionBlockedKey === layoutKey && (!existing || !existing.isConnected)) {
                            return false;
                        }

                        const targetToolbar = window.__agyFindWebToolbar();
                        if (!targetToolbar || isNonMountTag(targetToolbar)) {
                            if (existing && existing.parentNode) {
                                existing.parentNode.removeChild(existing);
                            }
                            window.__agySyncUsagePillInToolbar(null, null);
                            if (window.AntigravityBridge && window.AntigravityBridge.onWebToolbarMountState) {
                                window.AntigravityBridge.onWebToolbarMountState(false);
                            }
                            return false;
                        }

                        let btn = existing;
                        if (!btn) {
                            btn = document.createElement('button');
                            btn.id = 'agy-native-fs-btn';
                            btn.type = 'button';
                            btn.setAttribute('aria-label', 'Exit Fullscreen');
                            btn.title = 'Exit Fullscreen';
                            btn.style.cssText = 'display:inline-flex;align-items:center;justify-content:center;width:32px;height:32px;min-width:32px;padding:0;margin:0 4px;border:none;border-radius:50%;background:transparent;opacity:0.82;cursor:pointer;flex-shrink:0;vertical-align:middle;';
                            window.__agyFsBtnRef = btn;

                            const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
                            svg.setAttribute('viewBox', '0 0 24 24');
                            svg.setAttribute('fill', 'currentColor');
                            svg.style.cssText = 'width:18px;height:18px;display:block;pointer-events:none;';
                            const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
                            path.setAttribute('d', 'M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z');
                            svg.appendChild(path);
                            btn.appendChild(svg);

                            btn.addEventListener('click', function(e) {
                                e.preventDefault();
                                e.stopPropagation();
                                if (window.AntigravityBridge && window.AntigravityBridge.exitFullscreen) {
                                    window.AntigravityBridge.exitFullscreen();
                                }
                            });
                        }

                        if (btn.parentNode !== targetToolbar) {
                            const siblings = Array.from(targetToolbar.querySelectorAll('button, [role="button"], a')).filter(function(el) {
                                return el !== btn && el.id !== 'agy-native-fs-btn';
                            });
                            let iconSibling = null;
                            for (let k = 0; k < siblings.length; k++) {
                                if (siblings[k].querySelector && siblings[k].querySelector('svg')) {
                                    iconSibling = siblings[k];
                                    break;
                                }
                            }
                            const colorRef = iconSibling || siblings[0] || targetToolbar;
                            btn.style.color = window.getComputedStyle(colorRef).color || 'inherit';

                            if (targetToolbar.getBoundingClientRect().width < vwNow * 0.65 && targetToolbar.firstChild) {
                                targetToolbar.insertBefore(btn, targetToolbar.firstChild);
                            } else {
                                targetToolbar.appendChild(btn);
                            }
                        }

                        const bRect = btn.getBoundingClientRect();
                        let visible = !!(btn.isConnected && bRect.width > 0 && bRect.height > 0);
                        if (visible && window.__agyUsageHudEnabled !== false && typeof window.__agySyncUsagePillInToolbar === 'function') {
                            const pillFits = window.__agySyncUsagePillInToolbar(targetToolbar, btn);
                            if (!pillFits) {
                                // Crowded header: fall back cleanly to the native 36dp slim top bar instead of overlapping icons
                                if (btn.parentNode) btn.parentNode.removeChild(btn);
                                visible = false;
                                window.__agyCollisionBlockedKey = layoutKey;
                            } else {
                                window.__agyCollisionBlockedKey = '';
                            }
                        } else if (visible && hasHeaderCollision(targetToolbar, [btn])) {
                            if (btn.parentNode) btn.parentNode.removeChild(btn);
                            window.__agySyncUsagePillInToolbar(null, null);
                            visible = false;
                            window.__agyCollisionBlockedKey = layoutKey;
                        } else if (visible) {
                            window.__agyCollisionBlockedKey = '';
                        }
                        if (window.AntigravityBridge && window.AntigravityBridge.onWebToolbarMountState) {
                            window.AntigravityBridge.onWebToolbarMountState(visible);
                        }
                        return visible;
                    };

                    let syncScheduled = false;
                    const scheduleSync = function() {
                        if (!window.__agyImmersiveMode || syncScheduled) return;
                        syncScheduled = true;
                        setTimeout(function() {
                            syncScheduled = false;
                            if (window.__agyImmersiveMode) {
                                window.__agySyncFullscreenButton(true);
                            }
                        }, 180);
                    };

                    const isTopWindow = (function() {
                        try { return window.top === window; } catch (_) { return false; }
                    })();

                    const notifyTopUrlChanged = function() {
                        if (!isTopWindow) return;
                        try {
                            const href = window.location.href;
                            if (href && href !== window.__agyLastReportedUrl) {
                                window.__agyLastReportedUrl = href;
                                if (window.AntigravityBridge && typeof window.AntigravityBridge.onUrlChanged === 'function') {
                                    window.AntigravityBridge.onUrlChanged(href);
                                }
                            }
                        } catch (_) {}
                    };

                    const handleRouteMutation = function(kind) {
                        scheduleSync();
                        notifyTopUrlChanged();
                        if (isTopWindow && typeof window.__agyOnSpaRouteChange === 'function') {
                            try { window.__agyOnSpaRouteChange(kind); } catch (_) {}
                        }
                    };

                    if (!window.__agyHistoryPatched && typeof history !== 'undefined') {
                        window.__agyHistoryPatched = true;
                        const origPushState = history.pushState;
                        const origReplaceState = history.replaceState;
                        if (typeof origPushState === 'function') {
                            history.pushState = function() {
                                const ret = origPushState.apply(this, arguments);
                                handleRouteMutation('pushState');
                                return ret;
                            };
                        }
                        if (typeof origReplaceState === 'function') {
                            history.replaceState = function() {
                                const ret = origReplaceState.apply(this, arguments);
                                handleRouteMutation('replaceState');
                                return ret;
                            };
                        }
                        window.addEventListener('popstate', function() {
                            handleRouteMutation('popstate');
                        });
                    }

                    if (isTopWindow) {
                        notifyTopUrlChanged();
                        if (document.readyState === 'loading') {
                            document.addEventListener('DOMContentLoaded', notifyTopUrlChanged);
                        }
                    }

                    const attachObserver = function() {
                        const root = document.body || document.documentElement;
                        if (!root || window.__agyToolbarObserver) return;
                        let fastCardTimer = null;
                        const runDisconnectMutationCheck = function() {
                            fastCardTimer = null;
                            if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) {
                                if (window.__agyLastCardReported) {
                                    window.__agyLastCardReported = false;
                                    if (window.AntigravityBridge && typeof window.AntigravityBridge.onDisconnectCardState === 'function') {
                                        window.AntigravityBridge.onDisconnectCardState(false);
                                    }
                                }
                                return;
                            }
                            const kind = typeof window.__agyGetDisconnectOverlayKind === 'function'
                                ? window.__agyGetDisconnectOverlayKind()
                                : 'NONE';
                            const isCard = (kind === 'CARD');
                            if (isCard !== !!window.__agyLastCardReported) {
                                window.__agyLastCardReported = isCard;
                                if (window.AntigravityBridge && typeof window.AntigravityBridge.onDisconnectCardState === 'function') {
                                    window.AntigravityBridge.onDisconnectCardState(isCard);
                                }
                            }
                            if (isCard && !window.__agyCardConfirmTimer) {
                                window.__agyCardConfirmTimer = setTimeout(function() {
                                    window.__agyCardConfirmTimer = null;
                                    try {
                                        if (/^\/r\/[^/?#]+/.test(window.location.pathname || '') &&
                                            typeof window.__agyGetDisconnectOverlayKind === 'function' &&
                                            window.__agyGetDisconnectOverlayKind() === 'CARD' &&
                                            window.AntigravityBridge &&
                                            typeof window.AntigravityBridge.onRemoteSessionStuck === 'function') {
                                            window.AntigravityBridge.onRemoteSessionStuck('instance_disconnected');
                                        }
                                    } catch (_) {}
                                }, 600);
                            } else if (!isCard && typeof window.__agyScheduleReadyCheck === 'function') {
                                window.__agyScheduleReadyCheck(80);
                            }
                        };
                        window.__agyToolbarObserver = new MutationObserver(function() {
                            if (window.__agyImmersiveMode) {
                                const btn = window.__agyFsBtnRef || document.getElementById('agy-native-fs-btn');
                                if (!btn || !btn.isConnected) {
                                    scheduleSync();
                                }
                            }
                            if (isTopWindow && /^\/r\/[^/?#]+/.test(window.location.pathname || '')) {
                                if (!fastCardTimer) {
                                    fastCardTimer = setTimeout(runDisconnectMutationCheck, 120);
                                }
                            }
                        });
                        window.__agyToolbarObserver.observe(root, { childList: true, subtree: true });
                        if (isTopWindow) {
                            setTimeout(runDisconnectMutationCheck, 150);
                        }
                    };

                    if (document.readyState === 'loading') {
                        document.addEventListener('DOMContentLoaded', attachObserver);
                    } else {
                        attachObserver();
                    }
                }
            } catch (_) {}

            // 5. Passive touch tracking & non-destructive WebView compositor scroll recovery
            try {
                if (!window.__agyScrollRecoveryReady) {
                    window.__agyScrollRecoveryReady = true;
                    window.__agyTouchActive = false;

                    window.addEventListener('touchstart', function() {
                        window.__agyTouchActive = true;
                    }, { passive: true, capture: true });
                    window.addEventListener('touchend', function(ev) {
                        if (!ev || !ev.touches || ev.touches.length === 0) {
                            window.__agyTouchActive = false;
                        }
                    }, { passive: true, capture: true });
                    window.addEventListener('touchcancel', function() {
                        window.__agyTouchActive = false;
                    }, { passive: true, capture: true });
                    window.addEventListener('blur', function() {
                        window.__agyTouchActive = false;
                    });
                    document.addEventListener('visibilitychange', function() {
                        if (document.visibilityState !== 'visible') {
                            window.__agyTouchActive = false;
                        }
                    });

                    const collectScrollables = function(rootNode, visited, out) {
                        if (!rootNode || visited.count >= 6000) return;
                        const stack = [rootNode];
                        while (stack.length > 0 && visited.count < 6000) {
                            const el = stack.pop();
                            if (!el) continue;
                            visited.count++;
                            if (el.nodeType === 1) {
                                if (el !== document.documentElement && el !== document.body && el.clientHeight > 60) {
                                    const sh = el.scrollHeight;
                                    const ch = el.clientHeight;
                                    if (sh > ch + 2) {
                                        const st = window.getComputedStyle(el);
                                        const oy = st.overflowY;
                                        if (oy === 'auto' || oy === 'scroll' || oy === 'overlay' || el.scrollTop > 0) {
                                            out.push({ el: el, st: st });
                                        }
                                    }
                                }
                                if (el.shadowRoot) {
                                    const sChildren = el.shadowRoot.children;
                                    for (let i = sChildren.length - 1; i >= 0; i--) {
                                        stack.push(sChildren[i]);
                                    }
                                }
                                const children = el.children;
                                if (children) {
                                    for (let i = children.length - 1; i >= 0; i--) {
                                        stack.push(children[i]);
                                    }
                                }
                            }
                        }
                    };

                    window.__agyRecoverScroll = function(reason, attempt) {
                        const tryCount = attempt || 0;
                        if (window.__agyTouchActive) {
                            if (tryCount < 3) {
                                setTimeout(function() {
                                    window.__agyRecoverScroll(reason, tryCount + 1);
                                }, 250);
                            }
                            return 0;
                        }
                        const root = document.body || document.documentElement;
                        if (!root) return 0;

                        const targets = [];
                        collectScrollables(root, { count: 0 }, targets);

                        for (let i = 0; i < targets.length; i++) {
                            const item = targets[i];
                            const el = item.el;
                            const st = item.st;
                            try {
                                const prevTop = el.scrollTop;
                                const maxScroll = el.scrollHeight - el.clientHeight;
                                const wasAtBottom = (maxScroll - prevTop) <= 4;
                                const prevInlineOverflowY = el.style.overflowY;

                                el.style.overflowY = 'hidden';
                                void el.offsetHeight;
                                el.style.overflowY = prevInlineOverflowY;
                                void el.offsetHeight;
                                el.style.webkitOverflowScrolling = 'touch';

                                if (st.touchAction === 'none' &&
                                    el.tagName !== 'CANVAS' &&
                                    el.tagName !== 'SVG' &&
                                    el.style.touchAction === 'none') {
                                    el.style.touchAction = '';
                                }

                                el.scrollTop = prevTop > 0 ? prevTop - 1 : 1;
                                (function(node, savedTop, stickBottom) {
                                    requestAnimationFrame(function() {
                                        if (window.__agyTouchActive) return;
                                        try {
                                            const nextMax = Math.max(0, node.scrollHeight - node.clientHeight);
                                            node.scrollTop = stickBottom ? Math.max(savedTop, nextMax) : savedTop;
                                        } catch (_) {}
                                    });
                                })(el, prevTop, wasAtBottom);
                            } catch (_) {}
                        }

                        try {
                            const se = document.scrollingElement;
                            if (se && se.scrollHeight > se.clientHeight + 2) {
                                const seTop = se.scrollTop;
                                const seAtBottom = (se.scrollHeight - se.clientHeight - seTop) <= 4;
                                se.scrollTop = seTop > 0 ? seTop - 1 : 1;
                                requestAnimationFrame(function() {
                                    if (window.__agyTouchActive) return;
                                    try {
                                        const nextMax = Math.max(0, se.scrollHeight - se.clientHeight);
                                        se.scrollTop = seAtBottom ? Math.max(seTop, nextMax) : seTop;
                                    } catch (_) {}
                                });
                            }
                        } catch (_) {}

                        try {
                            window.dispatchEvent(new Event('resize'));
                        } catch (_) {}
                        return targets.length;
                    };

                    const nudgeLocalRepaint = function() {
                        if (window.__agyTouchActive) return;
                        requestAnimationFrame(function() {
                            if (window.__agyTouchActive) return;
                            try {
                                window.dispatchEvent(new Event('resize'));
                                const b = document.body;
                                if (b) {
                                    const prev = b.style.transform;
                                    b.style.transform = 'translateZ(0)';
                                    requestAnimationFrame(function() {
                                        try { b.style.transform = prev; } catch (_) {}
                                    });
                                }
                            } catch (_) {}
                        });
                    };

                    window.__agyRepaintNudge = function() {
                        nudgeLocalRepaint();
                        try {
                            for (let i = 0; i < window.frames.length; i++) {
                                try { window.frames[i].postMessage({ __agyRepaintNudge: true }, '*'); } catch (_) {}
                            }
                        } catch (_) {}
                    };

                    window.addEventListener('message', function(ev) {
                        if (ev && ev.data && ev.data.__agyRepaintNudge === true) {
                            nudgeLocalRepaint();
                        }
                    });

                    document.addEventListener('visibilitychange', function() {
                        if (document.visibilityState === 'visible') {
                            setTimeout(function() {
                                if (typeof window.__agyRepaintNudge === 'function') {
                                    window.__agyRepaintNudge();
                                }
                            }, 120);
                        }
                    });
                }
            } catch (_) {}

            // 6. Zero-disconnect in-place conversation router for antigravity.google.com
            try {
                if (window.top === window && !window.__agyChatRouterReady) {
                    window.__agyChatRouterReady = true;

                    const isRemotePath = function(pathname) {
                        return /^\/r\/[^/?#]+/.test(pathname || '');
                    };

                    const getPParam = function(search) {
                        try {
                            return (new URLSearchParams(search || '').get('p') || '').replace(/^\/+/, '');
                        } catch (_) {
                            return '';
                        }
                    };

                    const pushPOnCurrentRemote = function(targetP) {
                        try {
                            const u = new URL(window.location.href);
                            u.searchParams.delete('agy_open_chat');
                            u.searchParams.delete('agy_host');
                            if (getPParam(u.search) === targetP) {
                                return 'ALREADY_OPEN';
                            }
                            u.searchParams.set('p', targetP);
                            window.history.pushState(window.history.state, '', u.pathname + u.search + u.hash);
                            try {
                                window.dispatchEvent(new PopStateEvent('popstate', { state: window.history.state }));
                            } catch (_) {
                                window.dispatchEvent(new Event('popstate'));
                            }
                            return 'NAVIGATED';
                        } catch (_) {
                            return 'ERROR';
                        }
                    };

                    const tryClickHostInstance = function(hostLower) {
                        try {
                            if (isRemotePath(window.location.pathname)) return false;
                            const candidates = Array.from(document.querySelectorAll(
                                '.instances-stack a, .instances-stack button, .instances-stack [role="button"], a[href*="/r/"]'
                            )).filter(function(el) {
                                if (!el || el.disabled) return false;
                                if (el.classList && el.classList.contains('btn-delete-inst')) return false;
                                const aria = (el.getAttribute('aria-label') || el.title || '').toLowerCase();
                                if (aria.indexOf('delete') !== -1 || aria.indexOf('remove') !== -1) return false;
                                const rect = el.getBoundingClientRect();
                                return rect.width > 0 && rect.height > 0;
                            });
                            if (candidates.length === 0) return false;
                            let chosen = null;
                            if (hostLower) {
                                for (let i = 0; i < candidates.length; i++) {
                                    const txt = ((candidates[i].innerText || '') + ' ' + (candidates[i].getAttribute('aria-label') || '')).toLowerCase();
                                    if (txt.indexOf(hostLower) !== -1) {
                                        chosen = candidates[i];
                                        break;
                                    }
                                }
                            }
                            if (!chosen) {
                                const rLinks = candidates.filter(function(el) {
                                    const href = (el.getAttribute && el.getAttribute('href')) || '';
                                    return href.indexOf('/r/') !== -1;
                                });
                                if (rLinks.length === 1) {
                                    chosen = rLinks[0];
                                }
                            }
                            if (chosen) {
                                chosen.click();
                                return true;
                            }
                        } catch (_) {}
                        return false;
                    };

                    window.__agyPendingChat = null;
                    window.__agyPendingChatTimer = null;

                    const clearPendingChat = function() {
                        if (window.__agyPendingChatTimer) {
                            clearInterval(window.__agyPendingChatTimer);
                            window.__agyPendingChatTimer = null;
                        }
                        window.__agyPendingChat = null;
                    };

                    const tickPendingChat = function() {
                        const pending = window.__agyPendingChat;
                        if (!pending) {
                            clearPendingChat();
                            return;
                        }
                        if (Date.now() > pending.expiresAt) {
                            clearPendingChat();
                            return;
                        }
                        if (isRemotePath(window.location.pathname)) {
                            if (!pending.dispatchedOnRemote) {
                                pending.dispatchedOnRemote = true;
                                setTimeout(function() {
                                    if (window.__agyPendingChat === pending && isRemotePath(window.location.pathname)) {
                                        pushPOnCurrentRemote(pending.targetP);
                                    }
                                }, 60);
                            } else if (getPParam(window.location.search) !== pending.targetP && pending.retriesLeft > 0) {
                                pending.retriesLeft--;
                                pushPOnCurrentRemote(pending.targetP);
                            }
                        } else if (!pending.clickedInstance && (Date.now() - pending.startedAt) >= 1200) {
                            if (tryClickHostInstance(pending.hostLower)) {
                                pending.clickedInstance = true;
                            }
                        }
                    };

                    const restoreRecoveredChatIfAny = function() {
                        try {
                            if (!isRemotePath(window.location.pathname)) return;
                            const raw = window.sessionStorage && window.sessionStorage.getItem('__agyRecoverChat');
                            if (!raw) return;
                            const rec = JSON.parse(raw);
                            if (!rec || !rec.expiresAt || Date.now() > rec.expiresAt) {
                                window.sessionStorage.removeItem('__agyRecoverChat');
                                return;
                            }
                            if (!rec.clickedHost) return;
                            window.sessionStorage.removeItem('__agyRecoverChat');
                            const targetP = String(rec.targetP || '').replace(/^\/+/, '');
                            if (targetP && getPParam(window.location.search) !== targetP) {
                                setTimeout(function() {
                                    if (isRemotePath(window.location.pathname) && getPParam(window.location.search) !== targetP) {
                                        pushPOnCurrentRemote(targetP);
                                    }
                                }, 180);
                            }
                        } catch (_) {}
                    };

                    if (!window.__agyManualHostPickerHooked) {
                        window.__agyManualHostPickerHooked = true;
                        document.addEventListener('click', function(ev) {
                            try {
                                if (!ev || !ev.isTrusted || !ev.target || typeof ev.target.closest !== 'function') return;
                                const btn = ev.target.closest('a, button, [role="button"]');
                                if (!btn) return;
                                const label = ((btn.innerText || '') + ' ' + (btn.getAttribute('aria-label') || '')).trim().toLowerCase();
                                if (label.indexOf('instance selector') !== -1) {
                                    try { window.sessionStorage.removeItem('__agyRecoverChat'); } catch (_) {}
                                    if (window.AntigravityBridge && typeof window.AntigravityBridge.onUserRequestedHostPicker === 'function') {
                                        window.AntigravityBridge.onUserRequestedHostPicker();
                                    }
                                }
                            } catch (_) {}
                        }, true);
                    }

                    window.__agyOnSpaRouteChange = function(kind) {
                        if (window.top !== window) return;
                        restoreRecoveredChatIfAny();
                        const pending = window.__agyPendingChat;
                        if (!pending) return;
                        if (Date.now() > pending.expiresAt) {
                            clearPendingChat();
                            return;
                        }
                        if (isRemotePath(window.location.pathname)) {
                            const curP = getPParam(window.location.search);
                            if (kind === 'replaceState' && curP === pending.targetP) {
                                clearPendingChat();
                                return;
                            }
                            if (!pending.dispatchedOnRemote) {
                                pending.dispatchedOnRemote = true;
                                setTimeout(function() {
                                    if (window.__agyPendingChat === pending && isRemotePath(window.location.pathname)) {
                                        pushPOnCurrentRemote(pending.targetP);
                                    }
                                }, 60);
                            } else if (kind === 'replaceState' && curP !== pending.targetP && pending.retriesLeft > 0) {
                                pending.retriesLeft--;
                                setTimeout(function() {
                                    if (window.__agyPendingChat === pending && isRemotePath(window.location.pathname)) {
                                        pushPOnCurrentRemote(pending.targetP);
                                    }
                                }, 80);
                            }
                        }
                    };

                    window.__agyOpenConversation = function(conversationId, hostName) {
                        const convId = String(conversationId || '').trim();
                        if (!convId) return 'INVALID';
                        const targetP = 'c/' + convId;
                        const hostLower = String(hostName || '').trim().toLowerCase();
                        clearPendingChat();

                        if (isRemotePath(window.location.pathname)) {
                            if (getPParam(window.location.search) === targetP) {
                                return 'ALREADY_OPEN';
                            }
                            pushPOnCurrentRemote(targetP);
                            window.__agyPendingChat = {
                                id: convId,
                                targetP: targetP,
                                hostLower: hostLower,
                                warm: true,
                                dispatchedOnRemote: true,
                                retriesLeft: 2,
                                startedAt: Date.now(),
                                expiresAt: Date.now() + 2500
                            };
                            window.__agyPendingChatTimer = setInterval(function() {
                                const p = window.__agyPendingChat;
                                if (!p || Date.now() > p.expiresAt) {
                                    clearPendingChat();
                                }
                            }, 500);
                            return 'NAVIGATED';
                        }

                        const pending = {
                            id: convId,
                            targetP: targetP,
                            hostLower: hostLower,
                            warm: false,
                            clickedInstance: false,
                            dispatchedOnRemote: false,
                            retriesLeft: 4,
                            startedAt: Date.now(),
                            expiresAt: Date.now() + 15000
                        };
                        window.__agyPendingChat = pending;
                        window.__agyPendingChatTimer = setInterval(tickPendingChat, 350);
                        return 'QUEUED';
                    };

                    window.__agyNavigateDirectUrl = function(targetUrl) {
                        try {
                            const target = new URL(targetUrl);
                            const cur = new URL(window.location.href);
                            if (target.origin === cur.origin && isRemotePath(target.pathname) && target.pathname === cur.pathname) {
                                const targetP = getPParam(target.search);
                                if (getPParam(cur.search) === targetP) {
                                    return 'ALREADY_OPEN';
                                }
                                if (targetP) {
                                    clearPendingChat();
                                    pushPOnCurrentRemote(targetP);
                                    window.__agyPendingChat = {
                                        id: targetP,
                                        targetP: targetP,
                                        hostLower: '',
                                        warm: true,
                                        dispatchedOnRemote: true,
                                        retriesLeft: 2,
                                        startedAt: Date.now(),
                                        expiresAt: Date.now() + 2500
                                    };
                                    window.__agyPendingChatTimer = setInterval(function() {
                                        const p = window.__agyPendingChat;
                                        if (!p || Date.now() > p.expiresAt) {
                                            clearPendingChat();
                                        }
                                    }, 500);
                                    return 'NAVIGATED_IN_PLACE';
                                }
                            }
                        } catch (_) {}
                        return 'NEEDS_LOAD';
                    };

                    restoreRecoveredChatIfAny();
                    if (document.readyState === 'loading') {
                        document.addEventListener('DOMContentLoaded', restoreRecoveredChatIfAny);
                    }
                }
            } catch (_) {}

            // 7. Fix WebRTC DataChannel chunk-arm mismatch & add backpressure queue for binary uploads
            try {
                if (!window.__AGY_CLEAN_WEBRTC_MODE__ &&
                    window.top === window &&
                    typeof RTCDataChannel !== 'undefined' &&
                    RTCDataChannel.prototype &&
                    typeof RTCDataChannel.prototype.send === 'function' &&
                    !RTCDataChannel.prototype.__agyChunkFixPatched) {
                    RTCDataChannel.prototype.__agyChunkFixPatched = true;
                    const origDcSend = RTCDataChannel.prototype.send;
                    const channelStates = new WeakMap();
                    const HIGH_WATER = 4 * 1024 * 1024;
                    const LOW_WATER = 1 * 1024 * 1024;

                    const utf8ToBase64 = function(str) {
                        const bytes = new TextEncoder().encode(str);
                        let bin = '';
                        for (let i = 0; i < bytes.length; i += 8192) {
                            bin += String.fromCharCode.apply(null, bytes.subarray(i, i + 8192));
                        }
                        return window.btoa(bin);
                    };

                    const normalizeChunkedProxyRequest = function(state, data) {
                        if (typeof data !== 'string' || data.indexOf('"proxyRequest"') === -1) {
                            return data;
                        }
                        if (state.chunkedIds.size === 0 && data.indexOf('"isFinal":false') === -1) {
                            return data;
                        }
                        try {
                            const msg = JSON.parse(data);
                            const pr = msg && msg.proxyRequest;
                            const reqId = pr && pr.requestId != null ? String(pr.requestId) : '';
                            if (!reqId) return data;
                            const isChunked = (pr.isFinal === false) || state.chunkedIds.has(reqId);
                            if (!isChunked) return data;
                            if (pr.isFinal === false) {
                                state.chunkedIds.add(reqId);
                            } else {
                                state.chunkedIds.delete(reqId);
                            }
                            if (typeof pr.payloadText === 'string' && pr.payload === undefined) {
                                pr.payload = utf8ToBase64(pr.payloadText);
                                delete pr.payloadText;
                                return JSON.stringify(msg);
                            }
                        } catch (_) {}
                        return data;
                    };

                    const drainQueue = function(dc, state) {
                        if (dc.readyState === 'closing' || dc.readyState === 'closed') {
                            state.queue.length = 0;
                            if (state.timer) {
                                clearInterval(state.timer);
                                state.timer = null;
                            }
                            return;
                        }
                        while (state.queue.length > 0 &&
                            dc.readyState === 'open' &&
                            (typeof dc.bufferedAmount !== 'number' || dc.bufferedAmount < HIGH_WATER)) {
                            const next = state.queue.shift();
                            try {
                                origDcSend.call(dc, next);
                                state.failCount = 0;
                            } catch (err) {
                                state.failCount = (state.failCount || 0) + 1;
                                if (state.failCount < 20) {
                                    state.queue.unshift(next);
                                } else {
                                    state.queue.length = 0;
                                    state.failCount = 0;
                                }
                                break;
                            }
                        }
                        if (state.queue.length === 0 && state.timer) {
                            clearInterval(state.timer);
                            state.timer = null;
                        }
                    };

                    RTCDataChannel.prototype.send = function(data) {
                        try {
                            if (typeof window.__agyAttachDataChannel === 'function') {
                                window.__agyAttachDataChannel(this);
                            }
                        } catch (_) {}
                        let state = channelStates.get(this);
                        if (!state) {
                            state = { chunkedIds: new Set(), queue: [], timer: null, attached: false };
                            channelStates.set(this, state);
                        }
                        const out = normalizeChunkedProxyRequest(state, data);
                        try {
                            if (typeof window.__agyOnOutgoingProxyRequest === 'function') {
                                window.__agyOnOutgoingProxyRequest(this, out);
                            }
                        } catch (_) {}
                        if (state.queue.length === 0 &&
                            (typeof this.bufferedAmount !== 'number' || this.bufferedAmount < HIGH_WATER)) {
                            return origDcSend.call(this, out);
                        }
                        state.queue.push(out);
                        if (!state.attached) {
                            state.attached = true;
                            const dc = this;
                            try { dc.bufferedAmountLowThreshold = LOW_WATER; } catch (_) {}
                            const onDrain = function() { drainQueue(dc, state); };
                            dc.addEventListener('bufferedamountlow', onDrain);
                            dc.addEventListener('close', onDrain);
                            dc.addEventListener('error', onDrain);
                        }
                        if (!state.timer) {
                            const dc = this;
                            state.timer = setInterval(function() {
                                drainQueue(dc, state);
                            }, 50);
                        }
                    };
                }
            } catch (_) {}

            // 8. Stuck disconnected overlay & active typing detection helpers
            try {
                if (!window.__agyDisconnectHelperReady) {
                    window.__agyDisconnectHelperReady = true;

                    window.__agyIsUserTyping = function() {
                        try {
                            let active = document.activeElement;
                            while (active && active.shadowRoot && active.shadowRoot.activeElement) {
                                active = active.shadowRoot.activeElement;
                            }
                            if (!active) return false;
                            const tag = (active.tagName || '').toUpperCase();
                            if (tag === 'TEXTAREA') return true;
                            if (tag === 'INPUT') {
                                const t = (active.type || 'text').toLowerCase();
                                return t === 'text' || t === 'search' || t === 'url' || t === 'email';
                            }
                            return !!(active.isContentEditable ||
                                active.getAttribute('contenteditable') === 'true' ||
                                active.getAttribute('role') === 'textbox');
                        } catch (_) {
                            return false;
                        }
                    };

                    window.__agyGetDisconnectOverlayKind = function() {
                        try {
                            const root = document.body || document.documentElement;
                            if (!root) return 'NONE';

                            const isElevatedOverlay = function(node) {
                                let cur = node;
                                for (let d = 0; cur && d < 5; d++) {
                                    const role = (cur.getAttribute && cur.getAttribute('role') || '').toLowerCase();
                                    if (role === 'alert' || role === 'status' || role === 'dialog' || role === 'alertdialog') {
                                        return true;
                                    }
                                    const win = (cur.ownerDocument && cur.ownerDocument.defaultView) || window;
                                    const cst = win.getComputedStyle(cur);
                                    if (cst.position === 'fixed' || cst.position === 'sticky' ||
                                        (cst.position === 'absolute' && cst.zIndex !== 'auto')) {
                                        return true;
                                    }
                                    cur = cur.parentElement;
                                }
                                return false;
                            };
                            const isInsideProseOrCode = function(node) {
                                let cur = node;
                                for (let d = 0; cur && d < 5; d++) {
                                    const tag = (cur.tagName || '').toUpperCase();
                                    if (tag === 'CODE' || tag === 'PRE' || tag === 'TEXTAREA' || tag === 'INPUT' ||
                                        tag === 'BLOCKQUOTE' || tag === 'LI' || tag === 'UL' || tag === 'OL' ||
                                        tag === 'TABLE' || tag === 'TD' || tag === 'TH' || tag === 'ARTICLE') {
                                        return true;
                                    }
                                    if (cur.isContentEditable) return true;
                                    cur = cur.parentElement;
                                }
                                return false;
                            };
                            const isVisibleNow = function(el) {
                                const win = (el.ownerDocument && el.ownerDocument.defaultView) || window;
                                const st = win.getComputedStyle(el);
                                if (st.display === 'none' || st.visibility === 'hidden' || parseFloat(st.opacity || '1') <= 0.05) {
                                    return false;
                                }
                                const rect = el.getBoundingClientRect();
                                return rect.width > 0 && rect.height > 0;
                            };
                            const isSelectorButton = function(el, txt) {
                                if (!txt || txt.length > 48 || (txt.indexOf('go to instance selector') === -1 && txt.indexOf('前往实例选择页') === -1)) {
                                    return false;
                                }
                                const tag = (el.tagName || '').toUpperCase();
                                const role = (el.getAttribute && el.getAttribute('role') || '').toLowerCase();
                                if (tag !== 'BUTTON' && tag !== 'A' && role !== 'button') {
                                    return false;
                                }
                                if (isInsideProseOrCode(el) || !isVisibleNow(el)) {
                                    return false;
                                }
                                const rect = el.getBoundingClientRect();
                                return rect.width >= 60 && rect.height >= 22;
                            };
                            let hasVisibleComposer = false;
                            let sawEmptyStateCardText = false;
                            let sawToast = false;
                            let sawBootingUi = false;
                            const stack = [root];
                            const seen = new Set();
                            const seenDocs = new Set([document]);
                            let count = 0;
                            while (stack.length > 0 && count < 4500) {
                                const el = stack.pop();
                                if (!el || seen.has(el)) continue;
                                seen.add(el);
                                count++;
                                if (el.nodeType === 1) {
                                    if (!hasVisibleComposer) {
                                        try {
                                            if (el.matches && el.matches(
                                                'textarea, [contenteditable="true"], [contenteditable=""], [contenteditable="plaintext-only"], [role="textbox"], .monaco-workbench'
                                            ) && isVisibleNow(el)) {
                                                const cr = el.getBoundingClientRect();
                                                if (cr.width > 80 && cr.height > 16) {
                                                    hasVisibleComposer = true;
                                                }
                                            }
                                        } catch (_) {}
                                    }
                                    const ch = el.children;
                                    const chLen = ch ? ch.length : 0;
                                    if (el !== document.body && el !== document.documentElement && chLen <= 6 && !el.shadowRoot) {
                                        const rawTxt = (el.textContent || '').trim();
                                        if (rawTxt.length > 0 && rawTxt.length <= 240) {
                                            const txt = rawTxt.toLowerCase();
                                            if (isSelectorButton(el, txt)) {
                                                if (!window.__agyCardVisibleSince) {
                                                    window.__agyCardVisibleSince = Date.now();
                                                }
                                                window.__agyToastVisibleSince = 0;
                                                return 'CARD';
                                            }
                                            if (!isInsideProseOrCode(el)) {
                                                const matchesEmptyCard =
                                                    txt === 'instance disconnected' ||
                                                    txt === '桌面实例已断开' ||
                                                    (txt.indexOf('instance disconnected') !== -1 &&
                                                        (txt.indexOf('no longer connected') !== -1 || txt.indexOf('pick another one') !== -1)) ||
                                                    (txt.indexOf('桌面实例已断开') !== -1 &&
                                                        (txt.indexOf('已断开连接') !== -1 || txt.indexOf('选择其他实例') !== -1)) ||
                                                    txt.indexOf('this instance is no longer connected') !== -1 ||
                                                    txt.indexOf('当前桌面实例已断开连接') !== -1 ||
                                                    txt.indexOf('waiting for connection or wi-fi to resume') !== -1 ||
                                                    txt.indexOf('正在等待连接或 wi-fi 恢复') !== -1;
                                                const matchesBoot = !matchesEmptyCard && rawTxt.length <= 96 && (
                                                    txt.indexOf('connecting to instance') !== -1 ||
                                                    txt.indexOf('connecting to remote') !== -1 ||
                                                    txt.indexOf('starting instance') !== -1 ||
                                                    txt.indexOf('establishing connection') !== -1 ||
                                                    txt.indexOf('正在连接到桌面实例') !== -1 ||
                                                    txt.indexOf('正在连接远程主机') !== -1 ||
                                                    txt.indexOf('正在启动实例') !== -1 ||
                                                    txt.indexOf('正在建立连接') !== -1 ||
                                                    txt === 'connecting...' ||
                                                    txt === 'connecting…' ||
                                                    txt === '正在连接...' ||
                                                    txt === '正在连接…'
                                                );
                                                const matchesToast = !matchesEmptyCard && !matchesBoot && rawTxt.length <= 120 && (
                                                    txt.indexOf('waiting for connection') !== -1 ||
                                                    txt.indexOf('trying to reconnect') !== -1 ||
                                                    txt.indexOf('connection lost') !== -1 ||
                                                    txt.indexOf('reconnecting...') !== -1 ||
                                                    txt.indexOf('reconnecting…') !== -1 ||
                                                    txt.indexOf('正在等待连接恢复') !== -1 ||
                                                    txt.indexOf('正在尝试重连') !== -1 ||
                                                    txt.indexOf('连接已断开') !== -1 ||
                                                    txt.indexOf('重连中...') !== -1 ||
                                                    txt.indexOf('重连中…') !== -1
                                                );
                                                if (!sawEmptyStateCardText && matchesEmptyCard && isVisibleNow(el)) {
                                                    sawEmptyStateCardText = true;
                                                }
                                                if (!sawBootingUi && matchesBoot && isVisibleNow(el)) {
                                                    sawBootingUi = true;
                                                }
                                                if (!sawToast && matchesToast && isVisibleNow(el) && isElevatedOverlay(el)) {
                                                    sawToast = true;
                                                }
                                            }
                                        }
                                    }
                                    if (el.tagName === 'IFRAME') {
                                        try {
                                            const idoc = el.contentDocument;
                                            if (idoc && !seenDocs.has(idoc)) {
                                                seenDocs.add(idoc);
                                                const iroot = idoc.body || idoc.documentElement;
                                                if (iroot) stack.push(iroot);
                                            }
                                        } catch (_) {}
                                    }
                                    if (el.shadowRoot) {
                                        const sc = el.shadowRoot.children;
                                        for (let i = sc.length - 1; i >= 0; i--) {
                                            stack.push(sc[i]);
                                        }
                                    }
                                    if (ch) {
                                        for (let i = chLen - 1; i >= 0; i--) {
                                            stack.push(ch[i]);
                                        }
                                    }
                                }
                            }
                            if (sawEmptyStateCardText && !hasVisibleComposer) {
                                if (!window.__agyCardVisibleSince) {
                                    window.__agyCardVisibleSince = Date.now();
                                }
                                window.__agyToastVisibleSince = 0;
                                return 'CARD';
                            }
                            if (sawBootingUi && !hasVisibleComposer) {
                                window.__agyCardVisibleSince = 0;
                                return 'BOOTING_UI';
                            }
                            if (sawToast) {
                                if (!window.__agyToastVisibleSince) {
                                    window.__agyToastVisibleSince = Date.now();
                                }
                                window.__agyCardVisibleSince = 0;
                                return 'TOAST';
                            }
                            window.__agyCardVisibleSince = 0;
                            window.__agyToastVisibleSince = 0;
                            return 'NONE';
                        } catch (_) {}
                        return 'NONE';
                    };

                    window.__agyIsDisconnectedOverlayVisible = function() {
                        const k = window.__agyGetDisconnectOverlayKind();
                        return k === 'CARD' || k === 'TOAST';
                    };

                    window.__agyCheckRemoteWorkspaceReady = function() {
                        try {
                            if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) return 'NOT_REMOTE';
                            const kind = window.__agyGetDisconnectOverlayKind();
                            if (kind === 'CARD') return 'CARD';
                            if (kind === 'BOOTING_UI' || kind === 'TOAST') return 'BOOTING';

                            const bootAt = window.__agyPageBootAt || 0;
                            let hasConnectedPc = false;
                            let hasDroppedPc = false;
                            if (window.__agyPeerConnections) {
                                window.__agyPeerConnections.forEach(function(pc) {
                                    if (!pc) return;
                                    if (pc.connectionState === 'connected' ||
                                        pc.iceConnectionState === 'connected' ||
                                        pc.iceConnectionState === 'completed') {
                                        hasConnectedPc = true;
                                    } else if (pc.connectionState === 'disconnected' ||
                                        pc.connectionState === 'failed' ||
                                        pc.iceConnectionState === 'disconnected' ||
                                        pc.iceConnectionState === 'failed') {
                                        hasDroppedPc = true;
                                    }
                                });
                            }
                            const hasOpenDc = (window.__agyOpenDcCount || 0) > 0 ||
                                !!(window.__agyLastDcRxAt && window.__agyLastDcRxAt >= bootAt);
                            if (hasDroppedPc && !hasConnectedPc && !hasOpenDc) {
                                return 'BOOTING';
                            }

                            let hasComposer = false;
                            let visibleControls = 0;
                            const root = document.body || document.documentElement;
                            if (root) {
                                const stack = [root];
                                const seen = new Set();
                                const seenDocs = new Set([document]);
                                let steps = 0;
                                while (stack.length > 0 && steps < 4000) {
                                    const node = stack.pop();
                                    if (!node || seen.has(node)) continue;
                                    seen.add(node);
                                    steps++;
                                    if (node.nodeType === 1) {
                                        try {
                                            if (!hasComposer && node.matches && node.matches(
                                                'textarea, [contenteditable="true"], [contenteditable=""], [contenteditable="plaintext-only"], [role="textbox"], .monaco-workbench'
                                            )) {
                                                const r = node.getBoundingClientRect();
                                                if (r.width > 80 && r.height > 16) {
                                                    hasComposer = true;
                                                }
                                            }
                                            if (visibleControls < 5 && node.matches && node.matches('button, a[href], [role="button"]')) {
                                                const cr = node.getBoundingClientRect();
                                                if (cr.width >= 20 && cr.height >= 20) {
                                                    visibleControls++;
                                                }
                                            }
                                        } catch (_) {}
                                        if (hasComposer && visibleControls >= 3) break;
                                        if (node.tagName === 'IFRAME') {
                                            try {
                                                const idoc = node.contentDocument;
                                                if (idoc && !seenDocs.has(idoc)) {
                                                    seenDocs.add(idoc);
                                                    const ir = idoc.body || idoc.documentElement;
                                                    if (ir) stack.push(ir);
                                                }
                                            } catch (_) {}
                                        }
                                        if (node.shadowRoot) {
                                            const sc = node.shadowRoot.children;
                                            for (let i = sc.length - 1; i >= 0; i--) stack.push(sc[i]);
                                        }
                                        const ch = node.children;
                                        if (ch) {
                                            for (let i = ch.length - 1; i >= 0; i--) stack.push(ch[i]);
                                        }
                                    }
                                }
                            }

                            const hasLiveRtc = hasConnectedPc || hasOpenDc;
                            const hasLiveHttpThisBoot = !!(window.__agyLastHttpRxAt && window.__agyLastHttpRxAt >= bootAt) ||
                                Number(window.__agyActiveHttpStreams || 0) > 0;
                            if (hasComposer && !hasDroppedPc) {
                                return 'READY';
                            }
                            if (hasLiveRtc && document.readyState === 'complete' && visibleControls >= 2) {
                                return 'READY';
                            }
                            if (hasLiveHttpThisBoot && document.readyState === 'complete' &&
                                visibleControls >= 4 && (Date.now() - bootAt) >= 2500) {
                                return 'READY';
                            }
                            if (document.readyState === 'complete' && !hasDroppedPc &&
                                (Date.now() - bootAt) >= 4500) {
                                return 'READY';
                            }
                            return 'BOOTING';
                        } catch (_) {
                            return 'BOOTING';
                        }
                    };

                    window.__agyScheduleReadyCheck = function(delayMs) {
                        if (window.top !== window) return;
                        if (window.__agyReadyCheckTimer) return;
                        window.__agyReadyCheckTimer = setTimeout(function() {
                            window.__agyReadyCheckTimer = null;
                            try {
                                const st = window.__agyCheckRemoteWorkspaceReady();
                                if (st === 'CARD') {
                                    if (window.AntigravityBridge && typeof window.AntigravityBridge.onDisconnectCardState === 'function') {
                                        window.AntigravityBridge.onDisconnectCardState(true);
                                    }
                                } else if (st === 'READY') {
                                    if (window.AntigravityBridge && typeof window.AntigravityBridge.onRemoteSessionHealthy === 'function') {
                                        window.AntigravityBridge.onRemoteSessionHealthy();
                                    }
                                }
                            } catch (_) {}
                        }, typeof delayMs === 'number' ? delayMs : 80);
                    };
                }
            } catch (_) {}

            // 9. Web-only Usage & Quota Telemetry Collector (RTCDataChannel + HTTP gRPC-Web/JSPB)
            try {
                if (window.top === window && !window.__agyUsageTelemetryReady) {
                    window.__agyUsageTelemetryReady = true;

                    const attachedDcs = typeof WeakSet !== 'undefined' ? new WeakSet() : null;
                    const trackedDcs = new Set();
                    const pendingReqs = new Map();
                    const respChunks = new Map();
                    const syntheticReqIds = new Set();
                    const summaryTitlesByCid = new Map();
                    const genMetaByConv = new Map();
                    const checkpointStateByCid = new Map();
                    const lastGenMetaReqByCid = new Map();
                    const lastTelemetrySigByCid = new Map();
                    const lastEmitAt = { route: 0, conversation: 0, quota: 0, diagnostics: 0 };
                    const pendingTimers = {};
                    const sharedEncoder = typeof TextEncoder !== 'undefined' ? new TextEncoder() : null;
                    const sharedDecoder = typeof TextDecoder !== 'undefined' ? new TextDecoder('utf-8', { fatal: false }) : null;
                    let syntheticSeq = 1;
                    let lastProxyDc = null;
                    let lastProxyHeaders = null;
                    let lastGrpcProxyHeaders = null;
                    let preferPayloadText = true;
                    let lastInstanceUuid = '';
                    let lastProxyCommandUrl = '';
                    let lastHttpProxyHeaders = {};
                    let lastHttpWithCreds = true;
                    let lastInnerReqCt = 'application/grpc-web+proto';

                    const notifyRemoteHealthyThrottled = function(nowTs) {
                        if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) return;
                        if (typeof window.__agyCheckRemoteWorkspaceReady === 'function' &&
                            window.__agyCheckRemoteWorkspaceReady() !== 'READY') {
                            if (typeof window.__agyScheduleReadyCheck === 'function') {
                                window.__agyScheduleReadyCheck(180);
                            }
                            return;
                        }
                        const t = nowTs || Date.now();
                        if (!window.__agyLastHealthyNotifyAt || (t - window.__agyLastHealthyNotifyAt) >= 8000) {
                            window.__agyLastHealthyNotifyAt = t;
                            try {
                                if (window.AntigravityBridge && typeof window.AntigravityBridge.onRemoteSessionHealthy === 'function') {
                                    window.AntigravityBridge.onRemoteSessionHealthy();
                                }
                            } catch (_) {}
                        }
                    };
                    let lastInnerReqHeaders = null;
                    let lastInnerHdrIsArray = true;
                    let lastQuotaReqAt = 0;
                    let lastSummaryQuotaAt = 0;
                    let lastAutoQuotaConvId = '';
                    let lastRouteConvId = '';
                    let lastFallbackTryAt = 0;
                    let initialAutoQuotaAttempts = 0;
                    let initialAutoQuotaTimer = null;
                    let lastAutoGenMetaTimer = null;

                    const diag = {
                        rpcHits: {},
                        lastRpcPath: '',
                        lastContentType: '',
                        lastError: '',
                        openDataChannels: 0,
                        dcTxMsgs: 0,
                        dcRxMsgs: 0,
                        quotaSummaryStatus: '',
                        genMetaStatus: ''
                    };

                    const rpcPattern = /(?:RetrieveUserQuotaSummary|GetUserQuotaSummary|GetUserStatus|GetCascadeModelConfigData|ListAvailableModels|GetAvailableModels|GetConversation|StreamAgentStateUpdates|GetCascadeTrajectory|GetCascadeTrajectorySteps|GetCascadeTrajectoryGeneratorMetadata|GetTrajectoryTurns|GetAllCascadeTrajectories|SendUserCascadeMessage|StreamCascadeReactiveUpdates|RequestAgentStatePageUpdate|ProxyCommand|StreamProxyCommand|ForwardProxyCommand|ForwardStreamProxyCommand|JetboxSubscribe)/i;
                    const priorityRpcRegex = /^(?:RetrieveUserQuotaSummary|GetUserQuotaSummary|GetUserStatus|GetCascadeModelConfigData|ListAvailableModels|GetAvailableModels|StreamAgentStateUpdates|GetCascadeTrajectory|GetCascadeTrajectorySteps|GetCascadeTrajectoryGeneratorMetadata|GetTrajectoryTurns|GetConversation|StreamCascadeReactiveUpdates|RequestAgentStatePageUpdate|JetboxSubscribeToSummaries|SendUserCascadeMessage)$/i;

                    const resolveMethodName = function(rpcUrlOrPath, overrideInnerPath) {
                        if (overrideInnerPath && typeof overrideInnerPath === 'string') {
                            return overrideInnerPath.split('/').pop().split('?')[0] || overrideInnerPath;
                        }
                        const raw = String(rpcUrlOrPath || '');
                        const qIdx = raw.indexOf('?');
                        if (qIdx !== -1) {
                            try {
                                const params = new URLSearchParams(raw.slice(qIdx + 1));
                                const uniqueKey = String.fromCharCode(36) + 'unique';
                                const u = params.get(uniqueKey);
                                if (u) return u;
                            } catch (_) {}
                        }
                        const base = (qIdx !== -1 ? raw.slice(0, qIdx) : raw).split('/').pop();
                        return base || 'unknown';
                    };

                    const countOpenDcs = function() {
                        let open = 0;
                        trackedDcs.forEach(function(ch) {
                            try {
                                if (ch && ch.readyState === 'open') open++;
                            } catch (_) {}
                        });
                        diag.openDataChannels = open;
                        window.__agyOpenDcCount = open;
                        if (open > 0 && typeof window.__agyScheduleReadyCheck === 'function') {
                            window.__agyScheduleReadyCheck(50);
                        }
                    };

                    const sendBridgeNow = function(payload) {
                        try {
                            if (window.AntigravityBridge && typeof window.AntigravityBridge.onUsageUpdate === 'function') {
                                window.AntigravityBridge.onUsageUpdate(JSON.stringify(payload));
                            }
                        } catch (_) {}
                    };

                    const emitUpdate = function(kind, body, immediate) {
                        const now = Date.now();
                        const minGap = kind === 'diagnostics' ? 2000 : (kind === 'conversation' ? 400 : 0);
                        diag.pcState = String(window.__agyLastPcState || '');
                        diag.wsClose = String(window.__agyLastWsClose || '');
                        const fullPayload = Object.assign({}, body || {}, {
                            kind: kind,
                            diagnostics: diag
                        });
                        if (immediate || minGap === 0 || (now - (lastEmitAt[kind] || 0)) >= minGap) {
                            if (pendingTimers[kind]) {
                                clearTimeout(pendingTimers[kind]);
                                pendingTimers[kind] = null;
                            }
                            lastEmitAt[kind] = now;
                            sendBridgeNow(fullPayload);
                            return;
                        }
                        if (pendingTimers[kind]) {
                            clearTimeout(pendingTimers[kind]);
                        }
                        pendingTimers[kind] = setTimeout(function() {
                            pendingTimers[kind] = null;
                            lastEmitAt[kind] = Date.now();
                            sendBridgeNow(fullPayload);
                        }, minGap);
                    };

                    window.__agyNotifyNetDiag = function() {
                        try { emitUpdate('diagnostics', {}, false); } catch (_) {}
                    };

                    const noteRpcHit = function(rpcPath, contentType, errStr, overrideInnerPath) {
                        const shortName = resolveMethodName(rpcPath, overrideInnerPath);
                        if (priorityRpcRegex.test(shortName)) {
                            diag.rpcHits[shortName] = (diag.rpcHits[shortName] || 0) + 1;
                        } else {
                            diag.rpcHits.other = (diag.rpcHits.other || 0) + 1;
                        }
                        diag.lastRpcPath = String(overrideInnerPath || rpcPath || '').slice(0, 120);
                        if (contentType) diag.lastContentType = String(contentType).slice(0, 96);
                        if (errStr) diag.lastError = String(errStr).slice(0, 120);
                        emitUpdate('diagnostics', {}, false);
                    };

                    const maybeScheduleInitialQuota = function() {
                        if (lastSummaryQuotaAt > 0 || initialAutoQuotaTimer || initialAutoQuotaAttempts >= 3) return;
                        if ((lastProxyDc && lastProxyDc.readyState === 'open') || lastInstanceUuid) {
                            initialAutoQuotaAttempts++;
                            const delayMs = initialAutoQuotaAttempts === 1 ? 1500 : 10000;
                            initialAutoQuotaTimer = setTimeout(function() {
                                initialAutoQuotaTimer = null;
                                if (lastSummaryQuotaAt === 0 && typeof window.__agyRequestQuotaRefresh === 'function') {
                                    window.__agyRequestQuotaRefresh(false);
                                    if (initialAutoQuotaAttempts < 3) {
                                        setTimeout(maybeScheduleInitialQuota, 12000);
                                    }
                                }
                            }, delayMs);
                        }
                    };

                    const b64ToBytes = function(b64) {
                        try {
                            const bin = window.atob(String(b64 || ''));
                            const len = bin.length;
                            const out = new Uint8Array(len);
                            for (let i = 0; i < len; i++) {
                                out[i] = bin.charCodeAt(i) & 0xff;
                            }
                            return out;
                        } catch (_) {
                            return null;
                        }
                    };

                    const bytesToB64 = function(u8) {
                        let bin = '';
                        for (let i = 0; i < u8.length; i += 8192) {
                            bin += String.fromCharCode.apply(null, u8.subarray(i, i + 8192));
                        }
                        return window.btoa(bin);
                    };

                    const utf8ToB64 = function(str) {
                        return bytesToB64(sharedEncoder ? sharedEncoder.encode(str) : new TextEncoder().encode(str));
                    };

                    const encodeVarint = function(n) {
                        const out = [];
                        let v = Math.max(0, Math.floor(Number(n) || 0));
                        while (v >= 0x80) {
                            out.push((v % 128) | 0x80);
                            v = Math.floor(v / 128);
                        }
                        out.push(v & 0x7f);
                        return out;
                    };

                    const encodeStringField = function(fno, str) {
                        const s = String(str || '');
                        const raw = sharedEncoder ? sharedEncoder.encode(s) : new TextEncoder().encode(s);
                        const hdr = encodeVarint((fno << 3) | 2).concat(encodeVarint(raw.length));
                        const out = new Uint8Array(hdr.length + raw.length);
                        out.set(hdr, 0);
                        out.set(raw, hdr.length);
                        return out;
                    };

                    const frameGrpcWeb = function(protoBytes) {
                        const b = protoBytes || new Uint8Array(0);
                        const len = b.length >>> 0;
                        const out = new Uint8Array(5 + len);
                        out[0] = 0;
                        out[1] = (len >>> 24) & 0xff;
                        out[2] = (len >>> 16) & 0xff;
                        out[3] = (len >>> 8) & 0xff;
                        out[4] = len & 0xff;
                        if (len > 0) out.set(b, 5);
                        return out;
                    };

                    const extractGrpcTrailerErr = function(u8) {
                        if (!u8 || u8.length < 5) return '';
                        let pos = 0;
                        while (pos + 5 <= u8.length) {
                            const flags = u8[pos];
                            if (flags !== 0 && flags !== 1 && flags !== 2 && flags !== 128 && flags !== 129 && flags !== 130) {
                                break;
                            }
                            const flen = ((u8[pos + 1] << 24) >>> 0) + (u8[pos + 2] << 16) + (u8[pos + 3] << 8) + u8[pos + 4];
                            if (pos + 5 + flen > u8.length) break;
                            if ((flags & 128) !== 0) {
                                const tr = bytesToUtf8(u8.subarray(pos + 5, pos + 5 + flen));
                                const m = /grpc-status:\s*(\d+)/i.exec(tr);
                                const mm = /grpc-message:\s*([^\r\n]+)/i.exec(tr);
                                if (m && m[1] !== '0') {
                                    return 'grpc-' + m[1] + (mm ? (':' + mm[1].trim().slice(0, 60)) : '');
                                }
                            }
                            pos += 5 + flen;
                        }
                        return '';
                    };

                    const bytesToUtf8 = function(u8) {
                        try {
                            return sharedDecoder ? sharedDecoder.decode(u8) : new TextDecoder('utf-8', { fatal: false }).decode(u8);
                        } catch (_) {
                            return '';
                        }
                    };

                    const dcDataToText = function(rawData) {
                        if (typeof rawData === 'string') return rawData;
                        try {
                            if (typeof ArrayBuffer !== 'undefined') {
                                if (rawData instanceof ArrayBuffer) {
                                    return bytesToUtf8(new Uint8Array(rawData));
                                }
                                if (ArrayBuffer.isView && ArrayBuffer.isView(rawData)) {
                                    return bytesToUtf8(new Uint8Array(rawData.buffer, rawData.byteOffset, rawData.byteLength));
                                }
                            }
                        } catch (_) {}
                        return '';
                    };

                    const concatChunks = function(arr) {
                        let total = 0;
                        for (let i = 0; i < arr.length; i++) total += arr[i].length;
                        const out = new Uint8Array(total);
                        let off = 0;
                        for (let i = 0; i < arr.length; i++) {
                            out.set(arr[i], off);
                            off += arr[i].length;
                        }
                        return out;
                    };

                    const unwrapFrames = function(u8) {
                        if (!u8 || u8.length < 5) return [{ flags: 0, body: u8 }];
                        const frames = [];
                        let pos = 0;
                        while (pos + 5 <= u8.length) {
                            const flags = u8[pos];
                            if (flags !== 0 && flags !== 1 && flags !== 2 && flags !== 128 && flags !== 129 && flags !== 130) {
                                break;
                            }
                            const len = ((u8[pos + 1] << 24) >>> 0) + (u8[pos + 2] << 16) + (u8[pos + 3] << 8) + u8[pos + 4];
                            if (len > u8.length - (pos + 5)) break;
                            frames.push({ flags: flags, body: u8.subarray(pos + 5, pos + 5 + len) });
                            pos += 5 + len;
                        }
                        if (frames.length > 0 && pos === u8.length) {
                            return frames.filter(function(fr) { return (fr.flags & 128) === 0; });
                        }
                        return [{ flags: 0, body: u8 }];
                    };

                    // Lightweight bounded protobuf wire decoder
                    const decodeProtoFields = function(u8) {
                        const out = {};
                        if (!u8 || !u8.length) return out;
                        let pos = 0;
                        let steps = 0;
                        const dv = new DataView(u8.buffer, u8.byteOffset, u8.byteLength);
                        const addField = function(fno, kind, val) {
                            if (!out[fno]) out[fno] = [];
                            out[fno].push({ k: kind, v: val });
                        };
                        const readVarint = function() {
                            let val = 0;
                            let mult = 1;
                            for (let shift = 0; shift < 10 && pos < u8.length; shift++) {
                                const b = u8[pos++];
                                val += (b & 0x7f) * mult;
                                if ((b & 0x80) === 0) return val;
                                mult *= 128;
                            }
                            return val;
                        };
                        while (pos < u8.length && steps < 4000) {
                            steps++;
                            const tag = readVarint();
                            const wire = tag & 0x07;
                            const fno = Math.floor(tag / 8);
                            if (fno <= 0) break;
                            if (wire === 0) {
                                addField(fno, 'v', readVarint());
                            } else if (wire === 1) {
                                if (pos + 8 > u8.length) break;
                                const f64 = dv.getFloat64(pos, true);
                                const lo = dv.getUint32(pos, true);
                                const hi = dv.getUint32(pos + 4, true);
                                pos += 8;
                                addField(fno, '64', { f64: f64, u64: lo + hi * 4294967296 });
                            } else if (wire === 2) {
                                const len = readVarint();
                                if (len < 0 || pos + len > u8.length) break;
                                addField(fno, 'b', u8.subarray(pos, pos + len));
                                pos += len;
                            } else if (wire === 5) {
                                if (pos + 4 > u8.length) break;
                                const f32 = dv.getFloat32(pos, true);
                                const u32 = dv.getUint32(pos, true);
                                pos += 4;
                                addField(fno, '32', { f32: f32, u32: u32 });
                            } else {
                                break;
                            }
                        }
                        return out;
                    };

                    const pbStr = function(fields, fno) {
                        const list = fields[fno];
                        if (!list || !list.length || list[0].k !== 'b') return '';
                        return bytesToUtf8(list[0].v);
                    };

                    const pbInt = function(fields, fno) {
                        const list = fields[fno];
                        if (!list || !list.length) return 0;
                        const item = list[0];
                        if (item.k === 'v') return item.v;
                        if (item.k === '32') return item.v.u32;
                        if (item.k === '64') return item.v.u64;
                        return 0;
                    };

                    const pbFloat = function(fields, fno) {
                        const list = fields[fno];
                        if (!list || !list.length) return NaN;
                        const item = list[0];
                        if (item.k === '64') return item.v.f64;
                        if (item.k === '32') return item.v.f32;
                        if (item.k === 'v') return item.v;
                        return NaN;
                    };

                    const pbUint32List = function(fields, fno) {
                        const out = [];
                        const list = fields[fno];
                        if (!list || !list.length) return out;
                        for (let i = 0; i < list.length; i++) {
                            const item = list[i];
                            if (item.k === 'v') {
                                out.push(item.v);
                            } else if (item.k === 'b' && item.v && item.v.length) {
                                const pb = item.v;
                                let p = 0;
                                while (p < pb.length && out.length < 4000) {
                                    let val = 0;
                                    let mult = 1;
                                    for (let s = 0; s < 10 && p < pb.length; s++) {
                                        const by = pb[p++];
                                        val += (by & 0x7f) * mult;
                                        if ((by & 0x80) === 0) break;
                                        mult *= 128;
                                    }
                                    out.push(val);
                                }
                            }
                        }
                        return out;
                    };

                    const pbResetMs = function(fields, fno) {
                        const list = fields[fno];
                        if (!list || !list.length || list[0].k !== 'b') return 0;
                        const sub = decodeProtoFields(list[0].v);
                        const sec = pbInt(sub, 1);
                        return sec > 1000000000 ? sec * 1000 : 0;
                    };

                    const parseResetTimeAny = function(rt) {
                        if (!rt) return 0;
                        if (typeof rt === 'string') {
                            const t = Date.parse(rt);
                            return isNaN(t) ? 0 : t;
                        }
                        if (Array.isArray(rt)) {
                            const sec = Number(rt[0] || rt[1] || 0);
                            return sec > 1000000000 ? sec * 1000 : 0;
                        }
                        if (typeof rt === 'object') {
                            const sec = Number(rt.seconds || rt.secs || 0);
                            return sec > 1000000000 ? sec * 1000 : 0;
                        }
                        return 0;
                    };

                    const emitQuotaBuckets = function(buckets, source) {
                        if (!buckets || !buckets.length) return false;
                        const src = source || 'summary';
                        if (src === 'summary') lastSummaryQuotaAt = Date.now();
                        emitUpdate('quota', { buckets: buckets, source: src }, true);
                        return true;
                    };

                    const isPrintableId = function(s) {
                        return typeof s === 'string' && s.length >= 1 && s.length <= 120 && /^[\x20-\x7e]+$/.test(s);
                    };

                    const parseQuotaSummaryFromProto = function(u8, depth) {
                        if (depth > 3 || !u8 || !u8.length) return [];
                        const f = decodeProtoFields(u8);
                        // Unwrap exa.language_server_pb.RetrieveUserQuotaSummaryResponse { opt response = 1; } first
                        if (depth < 3 && f[1] && f[1].length === 1 && f[1][0].k === 'b' &&
                            !f[2] && !f[3] && !f[4] && !f[6] && !f[8]) {
                            const unwrapped = parseQuotaSummaryFromProto(f[1][0].v, depth + 1);
                            if (unwrapped.length > 0) return unwrapped;
                        }
                        const buckets = [];
                        const seenBucketIds = new Set();
                        const pushParsedBucket = function(bid, disp, winStr, frac, resetMs, disabled) {
                            if (!isPrintableId(bid) || seenBucketIds.has(bid)) return;
                            if (isNaN(frac) || frac < 0 || frac > 1) return;
                            seenBucketIds.add(bid);
                            buckets.push({
                                bucketId: bid,
                                displayName: isPrintableId(disp) ? disp : bid,
                                window: (winStr && isPrintableId(winStr) && winStr.length <= 40) ? winStr : '',
                                remainingFraction: frac,
                                resetAtEpochMs: resetMs || 0,
                                disabled: !!disabled
                            });
                        };
                        const addBucketMsg = function(bBytes, groupName) {
                            const bf = decodeProtoFields(bBytes);
                            const bid = pbStr(bf, 1);
                            if (!isPrintableId(bid)) return;
                            const rawDisp = pbStr(bf, 2);
                            const gClean = (groupName && isPrintableId(groupName) && groupName.length <= 40) ? groupName.trim() : '';
                            let disp = isPrintableId(rawDisp) ? rawDisp.trim() : '';
                            if (gClean) {
                                if (!disp) {
                                    disp = gClean;
                                } else if (disp.toLowerCase().indexOf(gClean.toLowerCase()) === -1) {
                                    disp = gClean + ' · ' + disp;
                                }
                            }
                            // v1internal.QuotaSummaryBucket: 1=bucket_id, 2=display_name, 3=window, 4=remaining_fraction(f32), 5=remaining_amount, 6=reset_time, 7=description, 8=disabled
                            const f4 = bf[4] && bf[4][0];
                            if (!(f4 && f4.k === 'b')) {
                                const hasF4Float = !!(f4 && (f4.k === '32' || f4.k === '64'));
                                const rawWin3 = pbStr(bf, 3);
                                const win3 = (isPrintableId(rawWin3) && rawWin3.length <= 40) ? rawWin3 : '';
                                const reset6 = pbResetMs(bf, 6);
                                let frac4 = hasF4Float ? pbFloat(bf, 4) : NaN;
                                if (isNaN(frac4) && !bf[4] && (!bf[5] || pbInt(bf, 5) === 0) && (reset6 > 1700000000000 || win3)) {
                                    frac4 = 0.0;
                                }
                                if (!isNaN(frac4) && frac4 >= 0 && frac4 <= 1 && (hasF4Float || reset6 > 1700000000000 || win3)) {
                                    pushParsedBucket(bid, disp, win3, frac4, reset6, pbInt(bf, 8) !== 0);
                                    return;
                                }
                            }
                            // v1main.QuotaSummaryBucket fallback: 1=bucket_id, 2=display_name, 3=description, 4=window, 5=remaining_fraction(f32), 6=remaining_amount, 7=disabled, 8=reset_time
                            const f5 = bf[5] && bf[5][0];
                            if (!(f5 && f5.k === 'b')) {
                                const hasF5Float = !!(f5 && (f5.k === '32' || f5.k === '64'));
                                const rawWin4 = pbStr(bf, 4);
                                const win4 = (isPrintableId(rawWin4) && rawWin4.length <= 40) ? rawWin4 : '';
                                const reset8 = pbResetMs(bf, 8);
                                let frac5 = hasF5Float ? pbFloat(bf, 5) : NaN;
                                if (isNaN(frac5) && !bf[5] && (!bf[6] || pbInt(bf, 6) === 0) && (reset8 > 1700000000000 || win4)) {
                                    frac5 = 0.0;
                                }
                                if (!isNaN(frac5) && frac5 >= 0 && frac5 <= 1 && (hasF5Float || reset8 > 1700000000000 || win4)) {
                                    pushParsedBucket(bid, disp, win4, frac5, reset8, pbInt(bf, 7) !== 0);
                                }
                            }
                        };
                        if (f[1]) {
                            for (let i = 0; i < f[1].length; i++) {
                                if (f[1][i].k === 'b') addBucketMsg(f[1][i].v, '');
                            }
                        }
                        if (f[2]) {
                            for (let i = 0; i < f[2].length; i++) {
                                if (f[2][i].k === 'b') {
                                    const gf = decodeProtoFields(f[2][i].v);
                                    const gNameInt = pbStr(gf, 2);
                                    const gNameMain = pbStr(gf, 1);
                                    if (gf[1]) {
                                        for (let j = 0; j < gf[1].length; j++) {
                                            if (gf[1][j].k === 'b') addBucketMsg(gf[1][j].v, gNameInt);
                                        }
                                    }
                                    if (gf[3]) {
                                        for (let j = 0; j < gf[3].length; j++) {
                                            if (gf[3][j].k === 'b') addBucketMsg(gf[3][j].v, gNameMain);
                                        }
                                    }
                                }
                            }
                        }
                        return buckets;
                    };

                    const parseModelQuotaFromProto = function(u8) {
                        const buckets = [];
                        const seenIds = new Set();
                        const stack = [{ bytes: u8, depth: 0 }];
                        let steps = 0;
                        while (stack.length > 0 && steps < 1200) {
                            const item = stack.pop();
                            if (!item || !item.bytes || item.bytes.length < 4 || item.depth > 6) continue;
                            steps++;
                            const sub = decodeProtoFields(item.bytes);
                            let label = '';
                            for (let li = 1; li <= 4; li++) {
                                const cand = pbStr(sub, li);
                                if (cand && cand.length >= 3 && cand.length <= 64 && /^[\w .:/()-]+$/.test(cand)) {
                                    label = cand;
                                    break;
                                }
                            }
                            // Check direct QuotaInfo children (often field 6 or 15 or any child submessage with [1=frac in 0..1, 2=Timestamp])
                            const keys = Object.keys(sub);
                            for (let k = 0; k < keys.length; k++) {
                                const list = sub[keys[k]];
                                for (let i = 0; i < list.length; i++) {
                                    if (list[i].k !== 'b' || list[i].v.length < 4) continue;
                                    const child = decodeProtoFields(list[i].v);
                                    const rawFrac = pbFloat(child, 1);
                                    const resetMs = pbResetMs(child, 2);
                                    const frac = (!isNaN(rawFrac)) ? rawFrac : ((!child[1] && resetMs > 1700000000000 && resetMs < 2200000000000) ? 0 : NaN);
                                    if (!isNaN(frac) && frac >= 0 && frac <= 1 && resetMs > 1700000000000 && resetMs < 2200000000000) {
                                        const id = label || ('pool_' + keys[k] + '_' + seenIds.size);
                                        if (!seenIds.has(id)) {
                                            seenIds.add(id);
                                            buckets.push({
                                                bucketId: id,
                                                displayName: label || ('Model Pool ' + (seenIds.size)),
                                                window: '',
                                                remainingFraction: frac,
                                                resetAtEpochMs: resetMs,
                                                disabled: false
                                            });
                                        }
                                    } else {
                                        stack.push({ bytes: list[i].v, depth: item.depth + 1 });
                                    }
                                }
                            }
                        }
                        return buckets;
                    };

                    const extractQuotaFromJson = function(root) {
                        const buckets = [];
                        const seenIds = new Set();
                        const pushBucket = function(bid, name, win, frac, resetMs, disabled) {
                            const id = String(bid || name || '');
                            if (!id || seenIds.has(id)) return;
                            if (typeof frac !== 'number' || isNaN(frac) || frac < 0 || frac > 1) return;
                            seenIds.add(id);
                            buckets.push({
                                bucketId: id,
                                displayName: String(name || id),
                                window: String(win || ''),
                                remainingFraction: frac,
                                resetAtEpochMs: resetMs || 0,
                                disabled: !!disabled
                            });
                        };
                        const stack = [{ node: root, depth: 0 }];
                        let visited = 0;
                        while (stack.length > 0 && visited < 600) {
                            const item = stack.pop();
                            const n = item.node;
                            const d = item.depth;
                            if (!n || typeof n !== 'object' || d > 10) continue;
                            visited++;
                            if (Array.isArray(n)) {
                                // Check JSPB positional QuotaSummaryBucket [bucketId, displayName, window, remainingFraction, ...]
                                if (typeof n[0] === 'string' && n[0].length > 1 && n[0].length < 80) {
                                    const frac0 = (typeof n[3] === 'number' && n[3] >= 0 && n[3] <= 1) ? n[3] : NaN;
                                    const frac1 = (typeof n[4] === 'number' && n[4] >= 0 && n[4] <= 1) ? n[4] : NaN;
                                    if (!isNaN(frac0) && (typeof n[2] === 'string' || Array.isArray(n[5]))) {
                                        pushBucket(n[0], n[1] || n[0], n[2] || '', frac0, parseResetTimeAny(n[5]), !!n[7]);
                                    } else if (!isNaN(frac1) && (typeof n[3] === 'string' || Array.isArray(n[6]))) {
                                        pushBucket(n[1] || n[0], n[2] || n[0], n[3] || '', frac1, parseResetTimeAny(n[6]), !!n[8]);
                                    }
                                }
                                for (let i = n.length - 1; i >= 0; i--) {
                                    if (n[i] && typeof n[i] === 'object') stack.push({ node: n[i], depth: d + 1 });
                                }
                            } else {
                                if (typeof n.bucketId === 'string' || typeof n.bucket_id === 'string') {
                                    const frac = n.remainingFraction !== undefined ? Number(n.remainingFraction) :
                                        (n.remaining_fraction !== undefined ? Number(n.remaining_fraction) : NaN);
                                    pushBucket(
                                        n.bucketId || n.bucket_id,
                                        n.displayName || n.display_name || n.bucketId || n.bucket_id,
                                        n.window || '',
                                        frac,
                                        parseResetTimeAny(n.resetTime || n.reset_time),
                                        n.disabled
                                    );
                                }
                                if (n.quotaInfo || n.quota_info) {
                                    const qi = n.quotaInfo || n.quota_info;
                                    const label = n.label || n.displayName || n.display_name || n.modelId || n.model_id || '';
                                    const frac = qi.remainingFraction !== undefined ? Number(qi.remainingFraction) :
                                        (qi.remaining_fraction !== undefined ? Number(qi.remaining_fraction) : NaN);
                                    if (label && !isNaN(frac)) {
                                        pushBucket(
                                            n.modelId || n.model_id || label,
                                            label,
                                            '',
                                            frac,
                                            parseResetTimeAny(qi.resetTime || qi.reset_time),
                                            false
                                        );
                                    }
                                }
                                const keys = Object.keys(n);
                                for (let i = 0; i < keys.length; i++) {
                                    const v = n[keys[i]];
                                    if (v && typeof v === 'object') stack.push({ node: v, depth: d + 1 });
                                }
                            }
                        }
                        return buckets;
                    };

                    const normalizeConvId = function(raw) {
                        const s = String(raw || '').trim();
                        if (!s) return '';
                        const m = /([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})/i.exec(s);
                        if (m) return m[1].toLowerCase();
                        return s.split(/[/?#&]/)[0].trim();
                    };

                    const getActiveRouteConversationId = function() {
                        try {
                            const p = new URLSearchParams(window.location.search || '').get('p') || '';
                            const clean = p.replace(/^\/+/, '');
                            if (clean.indexOf('c/') === 0) return normalizeConvId(clean.slice(2));
                        } catch (_) {}
                        return '';
                    };

                    const findVisibleChatTitle = function() {
                        try {
                            const t = (document.title || '').trim();
                            if (t && t.toLowerCase() !== 'antigravity' && t.toLowerCase() !== 'google antigravity') {
                                return t.replace(/\s*[-–|]\s*Antigravity.*$/i, '').trim();
                            }
                        } catch (_) {}
                        return '';
                    };

                    const extractConversationFromJson = function(root, overrideCid) {
                        const res = {
                            conversationId: normalizeConvId(overrideCid || getActiveRouteConversationId()),
                            title: '',
                            model: '',
                            estimatedContextTokens: 0,
                            maxContextTokens: 0,
                            inputTokens: 0,
                            cacheReadTokens: 0,
                            outputTokens: 0,
                            thinkingTokens: 0,
                            responseTokens: 0,
                            generationCount: 0,
                            estimatedCostUsd: null,
                            cumulative: true
                        };
                        let foundAny = false;
                        let summedInput = 0, summedCache = 0, summedOut = 0, summedThink = 0, summedResp = 0, summedCalls = 0;
                        let latestModelUsageCtx = 0;
                        let sawCwu = false;

                        const stack = [{ node: root, depth: 0 }];
                        let visited = 0;
                        while (stack.length > 0 && visited < 1500) {
                            const item = stack.pop();
                            const n = item.node;
                            const d = item.depth;
                            if (!n || typeof n !== 'object' || d > 12) continue;
                            visited++;
                            if (Array.isArray(n)) {
                                for (let i = n.length - 1; i >= 0; i--) {
                                    if (n[i] && typeof n[i] === 'object') stack.push({ node: n[i], depth: d + 1 });
                                }
                                continue;
                            }
                            const rawCid = n.conversationId || n.conversation_id;
                            if (rawCid && typeof rawCid === 'string') {
                                const normCid = normalizeConvId(rawCid);
                                if (normCid) res.conversationId = normCid;
                            }
                            if (typeof n.pinnedModel === 'string' && n.pinnedModel) res.model = n.pinnedModel;
                            if (typeof n.pinned_model === 'string' && n.pinned_model) res.model = n.pinned_model;

                            const cwu = n.contextWindowUsage || n.context_window_usage || n.contextWindowMetadata || n.context_window_metadata;
                            if (cwu && typeof cwu === 'object') {
                                const est = Number(cwu.estimatedTokensUsed !== undefined ? cwu.estimatedTokensUsed : (cwu.estimated_tokens_used || 0));
                                const maxT = Number(cwu.maxContextTokens !== undefined ? cwu.maxContextTokens : (cwu.max_context_tokens || 0));
                                if (est > 0) { res.estimatedContextTokens = est; sawCwu = true; foundAny = true; }
                                if (maxT > 0) { res.maxContextTokens = maxT; foundAny = true; }
                            }

                            const cs = n.costSummary || n.cost_summary;
                            if (cs && typeof cs === 'object' && cs.total && typeof cs.total === 'object') {
                                const cum = cs.total.cumulativeTotal || cs.total.cumulative_total || cs.total.turn;
                                if (cum && typeof cum === 'object') {
                                    const rdSec = function(sec) {
                                        return sec && typeof sec === 'object' ? Number(sec.tokens || 0) : 0;
                                    };
                                    const rdCost = function(sec) {
                                        return sec && typeof sec === 'object' && typeof sec.estimatedCostUsd === 'number'
                                            ? sec.estimatedCostUsd
                                            : (sec && typeof sec === 'object' && typeof sec.estimated_cost_usd === 'number' ? sec.estimated_cost_usd : 0);
                                    };
                                    const sIn = cum.input;
                                    const sCr = cum.cacheRead || cum.cache_read;
                                    const sOut = cum.output;
                                    const sTh = cum.thinking;
                                    const sRe = cum.response;
                                    if (sIn || sCr || sOut) {
                                        res.inputTokens = Math.max(res.inputTokens, rdSec(sIn));
                                        res.cacheReadTokens = Math.max(res.cacheReadTokens, rdSec(sCr));
                                        res.outputTokens = Math.max(res.outputTokens, rdSec(sOut));
                                        res.thinkingTokens = Math.max(res.thinkingTokens, rdSec(sTh));
                                        res.responseTokens = Math.max(res.responseTokens, rdSec(sRe));
                                        res.generationCount = Math.max(res.generationCount, Number((sOut && (sOut.generationCount || sOut.generation_count)) || 0));
                                        const costSum = rdCost(sIn) + rdCost(sCr) + rdCost(sOut);
                                        if (costSum > 0) res.estimatedCostUsd = costSum;
                                        foundAny = true;
                                    }
                                }
                            }

                            const mu = n.modelUsage || n.model_usage;
                            if (mu && typeof mu === 'object') {
                                const mIn = Number(mu.inputTokens !== undefined ? mu.inputTokens : (mu.input_tokens || 0));
                                const mOut = Number(mu.outputTokens !== undefined ? mu.outputTokens : (mu.output_tokens || 0));
                                const mCr = Number(mu.cacheReadTokens !== undefined ? mu.cacheReadTokens : (mu.cache_read_tokens || 0));
                                const mTh = Number(mu.thinkingOutputTokens !== undefined ? mu.thinkingOutputTokens : (mu.thinking_output_tokens || 0));
                                const mRe = Number(mu.responseOutputTokens !== undefined ? mu.responseOutputTokens : (mu.response_output_tokens || 0));
                                if (mIn > 0 || mOut > 0 || mCr > 0) {
                                    summedInput += mIn;
                                    summedCache += mCr;
                                    summedOut += mOut;
                                    summedThink += mTh;
                                    summedResp += mRe;
                                    summedCalls += 1;
                                    if (mIn + mCr > 0) latestModelUsageCtx = mIn + mCr;
                                    foundAny = true;
                                }
                                if (typeof mu.model === 'string' && mu.model && mu.model !== 'MODEL_UNSPECIFIED') {
                                    res.model = mu.model;
                                }
                            }

                            if (typeof n.generatorModel === 'string' && n.generatorModel) res.model = n.generatorModel;
                            if (typeof n.generator_model === 'string' && n.generator_model) res.model = n.generator_model;

                            const keys = Object.keys(n);
                            for (let i = 0; i < keys.length; i++) {
                                const v = n[keys[i]];
                                if (v && typeof v === 'object') stack.push({ node: v, depth: d + 1 });
                            }
                        }

                        if (res.inputTokens === 0 && summedInput > 0) res.inputTokens = summedInput;
                        if (res.cacheReadTokens === 0 && summedCache > 0) res.cacheReadTokens = summedCache;
                        if (res.outputTokens === 0 && summedOut > 0) res.outputTokens = summedOut;
                        if (res.thinkingTokens === 0 && summedThink > 0) res.thinkingTokens = summedThink;
                        if (res.responseTokens === 0 && summedResp > 0) res.responseTokens = summedResp;
                        if (res.generationCount === 0 && summedCalls > 0) res.generationCount = summedCalls;

                        const jsonGenCount = res.generationCount;
                        const gmAggJson = res.conversationId ? aggregateGenMetaForCid(res.conversationId) : null;
                        if (gmAggJson) {
                            res.inputTokens = Math.max(res.inputTokens, gmAggJson.inputTokens);
                            res.cacheReadTokens = Math.max(res.cacheReadTokens, gmAggJson.cacheReadTokens);
                            res.outputTokens = Math.max(res.outputTokens, gmAggJson.outputTokens);
                            res.thinkingTokens = Math.max(res.thinkingTokens, gmAggJson.thinkingTokens);
                            res.responseTokens = Math.max(res.responseTokens, gmAggJson.responseTokens);
                            res.generationCount = Math.max(res.generationCount, gmAggJson.generationCount);
                            if (gmAggJson.estimatedCostUsd) {
                                res.estimatedCostUsd = Math.max(res.estimatedCostUsd || 0, gmAggJson.estimatedCostUsd);
                            }
                            if (!res.model && gmAggJson.model) res.model = gmAggJson.model;
                            const gmCtx = gmAggJson.estimatedContextTokens || 0;
                            const gmMaxCtx = gmAggJson.maxContextTokens || 0;
                            const compactedDown = gmCtx > 0 && res.estimatedContextTokens > 0 && gmCtx < (res.estimatedContextTokens * 0.85);
                            const preferGmCtx = gmCtx > 0 && (
                                res.estimatedContextTokens <= 0 ||
                                compactedDown ||
                                gmAggJson.cacheDropReason === 'post-compact' ||
                                (gmAggJson.generationCount > 0 && gmAggJson.generationCount >= jsonGenCount && gmCtx < res.estimatedContextTokens)
                            );
                            if (preferGmCtx) {
                                res.estimatedContextTokens = gmCtx;
                                res.contextSource = 'gen_meta';
                                foundAny = true;
                            } else if (sawCwu && res.estimatedContextTokens > 0) {
                                res.contextSource = 'cwu';
                            }
                            if (gmMaxCtx > 0 && res.maxContextTokens <= 0) res.maxContextTokens = gmMaxCtx;
                            if (gmAggJson.breakdown && (!res.breakdown || preferGmCtx)) res.breakdown = gmAggJson.breakdown;
                            if (gmAggJson.lastTurnCacheHitPct !== null && gmAggJson.lastTurnCacheHitPct !== undefined) {
                                res.lastTurnCacheHitPct = gmAggJson.lastTurnCacheHitPct;
                                res.prevTurnCacheHitPct = gmAggJson.prevTurnCacheHitPct;
                                res.cacheDropReason = gmAggJson.cacheDropReason || '';
                            }
                            if (gmAggJson.burnRatePerCall > 0) res.burnRatePerCall = gmAggJson.burnRatePerCall;
                        } else if (latestModelUsageCtx > 0 && (res.estimatedContextTokens <= 0 || latestModelUsageCtx < (res.estimatedContextTokens * 0.85))) {
                            res.estimatedContextTokens = latestModelUsageCtx;
                            res.contextSource = 'gen_meta';
                            foundAny = true;
                        } else if (sawCwu && res.estimatedContextTokens > 0) {
                            res.contextSource = 'cwu';
                        }

                        if (foundAny && !res.title && res.conversationId) {
                            res.title = summaryTitlesByCid.get(res.conversationId) || findVisibleChatTitle();
                        }
                        return foundAny ? res : null;
                    };

                    const ingestSummariesFromProto = function(u8) {
                        if (!u8 || !u8.length) return '';
                        const top = decodeProtoFields(u8);
                        if (top[1]) {
                            for (let i = 0; i < top[1].length; i++) {
                                if (top[1][i].k !== 'b') continue;
                                const entry = decodeProtoFields(top[1][i].v);
                                const cid = normalizeConvId(pbStr(entry, 1));
                                if (!cid) continue;
                                if (!entry[2] || !entry[2][0] || entry[2][0].k !== 'b') continue;
                                const sum = decodeProtoFields(entry[2][0].v);
                                let title = '';
                                if (sum[15] && sum[15][0] && sum[15][0].k === 'b') {
                                    const ann = decodeProtoFields(sum[15][0].v);
                                    title = pbStr(ann, 1);
                                }
                                if (!title) title = pbStr(sum, 1);
                                title = String(title || '').replace(/\s+/g, ' ').trim();
                                if (title.length > 80) title = title.slice(0, 77) + '...';
                                if (title && title.toLowerCase() !== 'antigravity' && title.toLowerCase() !== 'google antigravity') {
                                    summaryTitlesByCid.set(cid, title);
                                    if (summaryTitlesByCid.size > 200) {
                                        summaryTitlesByCid.delete(summaryTitlesByCid.keys().next().value);
                                    }
                                }
                            }
                        }
                        const activeCid = getActiveRouteConversationId();
                        return activeCid ? (summaryTitlesByCid.get(activeCid) || '') : '';
                    };

                    const isPlausibleTokens = function(v) {
                        return typeof v === 'number' && !isNaN(v) && v >= 0 && v <= 500000000 && Math.floor(v) === v;
                    };

                    const decodeTokenGroupsBreakdown = function(groupList) {
                        if (!groupList || !groupList.length) return null;
                        const bd = { messages: 0, toolsMcp: 0, system: 0, rulesSkills: 0, other: 0 };
                        let total = 0;
                        for (let i = 0; i < groupList.length; i++) {
                            if (groupList[i].k !== 'b') continue;
                            const gf = decodeProtoFields(groupList[i].v);
                            const gt = pbInt(gf, 2);
                            const gtok = pbInt(gf, 4);
                            if (!isPlausibleTokens(gtok) || gtok <= 0) continue;
                            if (gt === 7) bd.messages += gtok;
                            else if (gt === 2 || gt === 4) bd.toolsMcp += gtok;
                            else if (gt === 1) bd.system += gtok;
                            else if (gt === 3 || gt === 5 || gt === 8) bd.rulesSkills += gtok;
                            else bd.other += gtok;
                            total += gtok;
                        }
                        return total > 0 ? bd : null;
                    };

                    // CortexStepGeneratorMetadata: 1=ChatModelMetadata (4=ModelUsageStats, 5=model_cost, 9=chat_start, 19=response_model, 21=model_display_name)
                    const parseSingleGenMeta = function(bytes) {
                        if (!bytes || !bytes.length) return null;
                        const gm = decodeProtoFields(bytes);
                        if (!gm[1] || !gm[1][0] || gm[1][0].k !== 'b') return null;
                        const cm = decodeProtoFields(gm[1][0].v);
                        const dispModel = pbStr(cm, 21) || pbStr(cm, 19);
                        const model = (isPrintableId(dispModel) && dispModel.length <= 80) ? dispModel : '';
                        let inTok = 0, outTok = 0, cacheTok = 0, thinkTok = 0, respTok = 0;
                        let hasUsage = false;
                        if (cm[4] && cm[4][0] && cm[4][0].k === 'b') {
                            const u = decodeProtoFields(cm[4][0].v);
                            const vIn = pbInt(u, 2);
                            const vOut = pbInt(u, 3);
                            const vCr = pbInt(u, 5);
                            const vTh = pbInt(u, 9);
                            const vRe = pbInt(u, 10);
                            if (isPlausibleTokens(vIn) && isPlausibleTokens(vOut) && isPlausibleTokens(vCr) &&
                                (vIn > 0 || vOut > 0 || vCr > 0)) {
                                inTok = vIn;
                                outTok = vOut;
                                cacheTok = vCr;
                                thinkTok = isPlausibleTokens(vTh) ? vTh : 0;
                                respTok = isPlausibleTokens(vRe) ? vRe : 0;
                                hasUsage = true;
                            }
                        }
                        let breakdown = null;
                        let breakdownTotal = 0;
                        let maxCtxTok = 0;
                        if (cm[9] && cm[9][0] && cm[9][0].k === 'b') {
                            const cs = decodeProtoFields(cm[9][0].v);
                            if (cs[10] && cs[10][0] && cs[10][0].k === 'b') {
                                const cw = decodeProtoFields(cs[10][0].v);
                                const rawBudget = pbInt(cw, 4);
                                if (isPlausibleTokens(rawBudget) && rawBudget >= 4096 && rawBudget <= 10000000) {
                                    maxCtxTok = rawBudget;
                                }
                                if (cw[3] && cw[3][0] && cw[3][0].k === 'b') {
                                    const bdf = decodeProtoFields(cw[3][0].v);
                                    if (bdf[1] && bdf[1].length) {
                                        breakdown = decodeTokenGroupsBreakdown(bdf[1]);
                                        if (breakdown) {
                                            breakdownTotal = (breakdown.messages || 0) + (breakdown.toolsMcp || 0) +
                                                (breakdown.system || 0) + (breakdown.rulesSkills || 0) + (breakdown.other || 0);
                                        }
                                    }
                                }
                            }
                        }
                        const ctxTok = breakdownTotal > 0 ? breakdownTotal : (hasUsage ? (inTok + cacheTok) : 0);
                        const rawCost = pbFloat(cm, 5);
                        const cost = (!isNaN(rawCost) && rawCost > 0 && rawCost < 100000) ? rawCost : 0;
                        if (!hasUsage && !model && cost <= 0 && !breakdown) return null;
                        return {
                            hasUsage: hasUsage,
                            inTok: inTok,
                            cacheTok: cacheTok,
                            outTok: outTok,
                            thinkTok: thinkTok,
                            respTok: respTok,
                            ctxTok: ctxTok,
                            maxCtxTok: maxCtxTok,
                            cost: cost,
                            model: model,
                            breakdown: breakdown
                        };
                    };

                    const aggregateGenMetaForCid = function(cid) {
                        const map = cid ? genMetaByConv.get(cid) : null;
                        if (!map || map.size === 0) return null;
                        let inSum = 0, cacheSum = 0, outSum = 0, thinkSum = 0, respSum = 0, calls = 0, costSum = 0;
                        let model = '';
                        const mainEntries = [];
                        map.forEach(function(e, key) {
                            if (e.hasUsage) {
                                inSum += e.inTok;
                                cacheSum += e.cacheTok;
                                outSum += e.outTok;
                                thinkSum += e.thinkTok;
                                respSum += e.respTok;
                                calls += 1;
                            }
                            if (e.cost > 0) costSum += e.cost;
                            if (e.model) model = e.model;
                            if (typeof key === 'string' && key.indexOf('m:') === 0) {
                                const idxNum = parseInt(key.slice(2), 10);
                                mainEntries.push({ idx: isNaN(idxNum) ? 0 : idxNum, e: e });
                            }
                        });
                        mainEntries.sort(function(a, b) { return a.idx - b.idx; });

                        let latestBreakdown = null;
                        let latestBreakdownTotal = 0;
                        let latestCtxTokens = 0;
                        let latestMaxCtxTokens = 0;
                        const usageSeq = [];
                        for (let i = 0; i < mainEntries.length; i++) {
                            const ent = mainEntries[i].e;
                            if (ent.breakdown) {
                                latestBreakdown = ent.breakdown;
                                latestBreakdownTotal = (ent.breakdown.messages || 0) + (ent.breakdown.toolsMcp || 0) +
                                    (ent.breakdown.system || 0) + (ent.breakdown.rulesSkills || 0) + (ent.breakdown.other || 0);
                            } else if (ent.ctxTok > 0 && latestBreakdownTotal > 0 && ent.ctxTok < (latestBreakdownTotal * 0.85)) {
                                latestBreakdown = null;
                                latestBreakdownTotal = 0;
                            }
                            if (ent.ctxTok > 0) latestCtxTokens = ent.ctxTok;
                            if (ent.maxCtxTok > 0) latestMaxCtxTokens = ent.maxCtxTok;
                            if (ent.hasUsage && (ent.inTok + ent.cacheTok) > 0) {
                                usageSeq.push(ent);
                            }
                        }

                        let lastTurnCacheHitPct = null;
                        let prevTurnCacheHitPct = null;
                        let cacheDropReason = '';
                        if (usageSeq.length >= 1) {
                            const last = usageSeq[usageSeq.length - 1];
                            const lastDen = last.inTok + last.cacheTok;
                            lastTurnCacheHitPct = Math.round((last.cacheTok * 100) / lastDen);
                            if (usageSeq.length >= 2) {
                                const prev = usageSeq[usageSeq.length - 2];
                                const prevDen = prev.inTok + prev.cacheTok;
                                prevTurnCacheHitPct = Math.round((prev.cacheTok * 100) / prevDen);
                                const dropPp = prevTurnCacheHitPct - lastTurnCacheHitPct;
                                const shrunk = prevDen > 0 && lastDen < (prevDen * 0.65);
                                if (dropPp >= 15 || (shrunk && lastTurnCacheHitPct < 50)) {
                                    if (shrunk) cacheDropReason = 'post-compact';
                                    else if (last.model && prev.model && last.model !== prev.model) cacheDropReason = 'model switch';
                                    else cacheDropReason = 'TTL / prefix shift';
                                }
                            }
                        }

                        let burnRatePerCall = 0;
                        if (usageSeq.length >= 2) {
                            const deltas = [];
                            for (let i = Math.max(1, usageSeq.length - 12); i < usageSeq.length; i++) {
                                const prevCtx = usageSeq[i - 1].inTok + usageSeq[i - 1].cacheTok;
                                const curCtx = usageSeq[i].inTok + usageSeq[i].cacheTok;
                                const d = curCtx - prevCtx;
                                if (d > 0 && d < 200000) deltas.push(d);
                            }
                            const recent = deltas.slice(-8);
                            if (recent.length > 0) {
                                recent.sort(function(a, b) { return a - b; });
                                const mid = Math.floor(recent.length / 2);
                                burnRatePerCall = (recent.length % 2 === 1)
                                    ? recent[mid]
                                    : Math.round((recent[mid - 1] + recent[mid]) / 2);
                            }
                        }

                        if (calls === 0 && !model && costSum <= 0 && !latestBreakdown) return null;
                        return {
                            inputTokens: inSum,
                            cacheReadTokens: cacheSum,
                            outputTokens: outSum,
                            thinkingTokens: thinkSum,
                            responseTokens: respSum,
                            generationCount: calls,
                            estimatedCostUsd: costSum > 0 ? costSum : null,
                            estimatedContextTokens: latestCtxTokens,
                            maxContextTokens: latestMaxCtxTokens,
                            model: model,
                            breakdown: latestBreakdown,
                            lastTurnCacheHitPct: lastTurnCacheHitPct,
                            prevTurnCacheHitPct: prevTurnCacheHitPct,
                            cacheDropReason: cacheDropReason,
                            burnRatePerCall: burnRatePerCall
                        };
                    };

                    const recordGenMetaEntries = function(cid, entries, replaceMainPrefix) {
                        if (!cid || !entries || !entries.length) return null;
                        let map = genMetaByConv.get(cid);
                        if (!map) {
                            map = new Map();
                            genMetaByConv.set(cid, map);
                            if (genMetaByConv.size > 20) {
                                genMetaByConv.delete(genMetaByConv.keys().next().value);
                            }
                        }
                        if (replaceMainPrefix) {
                            const toDelete = [];
                            map.forEach(function(_, k) {
                                if (typeof k === 'string' && k.indexOf('m:') === 0) toDelete.push(k);
                            });
                            for (let di = 0; di < toDelete.length; di++) {
                                map.delete(toDelete[di]);
                            }
                        }
                        for (let i = 0; i < entries.length; i++) {
                            const item = entries[i];
                            if (!item || !item.key || !item.parsed) continue;
                            map.set(item.key, item.parsed);
                            if (map.size > 2000) {
                                map.delete(map.keys().next().value);
                            }
                        }
                        return aggregateGenMetaForCid(cid);
                    };

                    const extractConversationFromProto = function(u8, isGenMetadataRpc, overrideCid) {
                        if (!u8 || !u8.length) return null;
                        const res = {
                            conversationId: normalizeConvId(overrideCid || getActiveRouteConversationId()),
                            title: '',
                            model: '',
                            estimatedContextTokens: 0,
                            maxContextTokens: 0,
                            inputTokens: 0,
                            cacheReadTokens: 0,
                            outputTokens: 0,
                            thinkingTokens: 0,
                            responseTokens: 0,
                            generationCount: 0,
                            estimatedCostUsd: null,
                            cumulative: true
                        };
                        let found = false;

                        const readCostDisplaySection = function(dispBytes) {
                            const ds = decodeProtoFields(dispBytes);
                            const rdCatTok = function(fno) {
                                if (!ds[fno] || !ds[fno][0] || ds[fno][0].k !== 'b') return 0;
                                const cf = decodeProtoFields(ds[fno][0].v);
                                const v = pbInt(cf, 1);
                                return isPlausibleTokens(v) ? v : 0;
                            };
                            const rdCatCost = function(fno) {
                                if (!ds[fno] || !ds[fno][0] || ds[fno][0].k !== 'b') return 0;
                                const cf = decodeProtoFields(ds[fno][0].v);
                                const c = pbFloat(cf, 2);
                                return (!isNaN(c) && c >= 0 && c < 100000) ? c : 0;
                            };
                            const cIn = rdCatTok(1);
                            const cCr = rdCatTok(2);
                            const cOut = rdCatTok(3);
                            const cTh = rdCatTok(4);
                            const cRe = rdCatTok(5);
                            const cCalls = pbInt(ds, 8);
                            const rawTotCost = pbFloat(ds, 9);
                            let secCost = (!isNaN(rawTotCost) && rawTotCost > 0 && rawTotCost < 100000) ? rawTotCost : 0;
                            if (secCost <= 0) {
                                secCost = rdCatCost(1) + rdCatCost(2) + rdCatCost(3) + rdCatCost(4) + rdCatCost(5);
                            }
                            let secModel = '';
                            if (ds[10] && ds[10][0] && ds[10][0].k === 'b') {
                                const mp = decodeProtoFields(ds[10][0].v);
                                const mn = pbStr(mp, 4);
                                if (isPrintableId(mn) && mn.length <= 80) secModel = mn;
                            }
                            return {
                                inTok: cIn,
                                cacheTok: cCr,
                                outTok: cOut,
                                thinkTok: cTh,
                                respTok: cRe,
                                calls: (cCalls > 0 && cCalls < 100000) ? cCalls : 0,
                                cost: secCost,
                                model: secModel
                            };
                        };

                        const applyCostStats = function(stats) {
                            if (!stats) return;
                            if (stats.inTok > 0 || stats.cacheTok > 0 || stats.outTok > 0 || stats.calls > 0) {
                                res.inputTokens = Math.max(res.inputTokens, stats.inTok);
                                res.cacheReadTokens = Math.max(res.cacheReadTokens, stats.cacheTok);
                                res.outputTokens = Math.max(res.outputTokens, stats.outTok);
                                res.thinkingTokens = Math.max(res.thinkingTokens, stats.thinkTok);
                                res.responseTokens = Math.max(res.responseTokens, stats.respTok);
                                if (stats.calls > 0) res.generationCount = Math.max(res.generationCount, stats.calls);
                                found = true;
                            }
                            if (stats.cost > 0) {
                                res.estimatedCostUsd = Math.max(res.estimatedCostUsd || 0, stats.cost);
                            }
                            if (!res.model && stats.model) res.model = stats.model;
                        };

                        const ingestTrajectoryUpdateSteps = function(tuBytes, cid) {
                            if (!cid) return;
                            const tu = decodeProtoFields(tuBytes);
                            if (!tu[1] || !tu[1][0] || tu[1][0].k !== 'b') return;
                            const su = decodeProtoFields(tu[1][0].v);
                            if (!su[2] || !su[2].length) return;
                            const indices = pbUint32List(su, 1);
                            let cp = checkpointStateByCid.get(cid);
                            if (!cp) {
                                cp = {
                                    maxStepIdx: -1,
                                    maxPlannerIdx: -1,
                                    maxCheckpointIdx: -1,
                                    summaryBytes: 0
                                };
                                checkpointStateByCid.set(cid, cp);
                                if (checkpointStateByCid.size > 30) {
                                    checkpointStateByCid.delete(checkpointStateByCid.keys().next().value);
                                }
                            }
                            const appendMissing = indices.length === 0 && cp.maxStepIdx >= 0 && su[2].length <= cp.maxStepIdx;
                            let nextStepIdx = cp.maxStepIdx + 1;
                            let batchMaxPlannerIdx = -1;
                            let newCpEffIdx = -1;
                            let newCpSummaryLen = 0;
                            for (let i = 0; i < su[2].length; i++) {
                                if (su[2][i].k !== 'b') continue;
                                const st = decodeProtoFields(su[2][i].v);
                                const stepType = pbInt(st, 1);
                                const stepIdx = (indices.length > i)
                                    ? indices[i]
                                    : (appendMissing ? (nextStepIdx++) : i);
                                if (stepIdx > cp.maxStepIdx) cp.maxStepIdx = stepIdx;
                                if (stepType === 15) {
                                    if (stepIdx > cp.maxPlannerIdx) cp.maxPlannerIdx = stepIdx;
                                    if (stepIdx > batchMaxPlannerIdx) batchMaxPlannerIdx = stepIdx;
                                } else if (stepType === 23 && st[30] && st[30][0] && st[30][0].k === 'b') {
                                    const cpFields = decodeProtoFields(st[30][0].v);
                                    const summaryLen = (cpFields[5] && cpFields[5][0] && cpFields[5][0].k === 'b')
                                        ? cpFields[5][0].v.length
                                        : 0;
                                    const explicitCpIdx = pbInt(cpFields, 12);
                                    const effCpIdx = explicitCpIdx > 0 ? Math.max(stepIdx, explicitCpIdx) : stepIdx;
                                    if (effCpIdx >= cp.maxCheckpointIdx) {
                                        const isNewCp = effCpIdx > cp.maxCheckpointIdx || (summaryLen > 0 && summaryLen !== cp.summaryBytes);
                                        if (isNewCp && effCpIdx >= newCpEffIdx) {
                                            newCpEffIdx = effCpIdx;
                                            newCpSummaryLen = summaryLen;
                                        }
                                    }
                                }
                            }
                            if (newCpEffIdx >= 0) {
                                cp.maxCheckpointIdx = newCpEffIdx;
                                if (newCpSummaryLen > 0) cp.summaryBytes = newCpSummaryLen;
                                if (batchMaxPlannerIdx <= (newCpEffIdx + 1) && cp.maxPlannerIdx <= (newCpEffIdx + 1)) {
                                    emitUpdate('compact_triggered', { conversationId: cid }, true);
                                }
                            }
                        };

                        const ingestTrajectoryUpdateGenMeta = function(tuBytes, keyPrefix, cid) {
                            const tu = decodeProtoFields(tuBytes);
                            if (!tu[2] || !tu[2][0] || tu[2][0].k !== 'b') return;
                            const gmu = decodeProtoFields(tu[2][0].v);
                            if (!gmu[2] || !gmu[2].length) return;
                            const indices = pbUint32List(gmu, 1);
                            let maxExistingIdx = -1;
                            const existingMap = cid ? genMetaByConv.get(cid) : null;
                            if (existingMap && indices.length < gmu[2].length) {
                                existingMap.forEach(function(_, k) {
                                    if (typeof k === 'string' && k.indexOf(keyPrefix) === 0) {
                                        const n = parseInt(k.slice(keyPrefix.length), 10);
                                        if (!isNaN(n) && n > maxExistingIdx) maxExistingIdx = n;
                                    }
                                });
                            }
                            const appendMissingIndices = indices.length === 0 && maxExistingIdx >= 0 && gmu[2].length <= maxExistingIdx;
                            let nextAppendIdx = maxExistingIdx + 1;
                            const entries = [];
                            for (let i = 0; i < gmu[2].length; i++) {
                                if (gmu[2][i].k !== 'b') continue;
                                const parsed = parseSingleGenMeta(gmu[2][i].v);
                                if (!parsed) continue;
                                const idxVal = (indices.length > i)
                                    ? indices[i]
                                    : (appendMissingIndices ? (nextAppendIdx++) : (maxExistingIdx >= 0 && indices.length > 0 ? (nextAppendIdx++) : i));
                                entries.push({ key: keyPrefix + idxVal, parsed: parsed });
                            }
                            if (entries.length > 0 && cid) {
                                recordGenMetaEntries(cid, entries, false);
                            }
                        };

                        const readAgentOrCascadeMsg = function(bytes) {
                            const sf = decodeProtoFields(bytes);
                            const cid = normalizeConvId(pbStr(sf, 1));
                            if (cid && /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(cid)) {
                                res.conversationId = cid;
                            }

                            // ContextWindowUsage on AgentStateUpdate (field 28) or CascadeState (field 20)
                            const cwuField = (sf[28] && sf[28][0] && sf[28][0].k === 'b')
                                ? sf[28][0].v
                                : ((sf[20] && sf[20][0] && sf[20][0].k === 'b') ? sf[20][0].v : null);
                            if (cwuField) {
                                const cwu = decodeProtoFields(cwuField);
                                const est = pbInt(cwu, 3);
                                const maxT = pbInt(cwu, 4);
                                if (isPlausibleTokens(est) && est > 0 && isPlausibleTokens(maxT) && maxT >= 4096 && maxT <= 10000000) {
                                    res.estimatedContextTokens = est;
                                    res.maxContextTokens = maxT;
                                    found = true;
                                }
                                if (cwu[5] && cwu[5].length) {
                                    const cwuBd = decodeTokenGroupsBreakdown(cwu[5]);
                                    if (cwuBd) res.breakdown = cwuBd;
                                }
                            }

                            // ConversationCostSummary on AgentStateUpdate (field 16: 1=turn_costs, 2=total, 3=pricing)
                            if (sf[16] && sf[16][0] && sf[16][0].k === 'b') {
                                const convCost = decodeProtoFields(sf[16][0].v);
                                if (convCost[3] && convCost[3][0] && convCost[3][0].k === 'b') {
                                    const pr = decodeProtoFields(convCost[3][0].v);
                                    const mn = pbStr(pr, 4);
                                    if (!res.model && isPrintableId(mn) && mn.length <= 80) res.model = mn;
                                }
                                let gotTotal = false;
                                if (convCost[2] && convCost[2][0] && convCost[2][0].k === 'b') {
                                    const turnCost = decodeProtoFields(convCost[2][0].v);
                                    const dispBytes = (turnCost[3] && turnCost[3][0] && turnCost[3][0].k === 'b')
                                        ? turnCost[3][0].v
                                        : ((turnCost[1] && turnCost[1][0] && turnCost[1][0].k === 'b')
                                            ? turnCost[1][0].v
                                            : ((turnCost[2] && turnCost[2][0] && turnCost[2][0].k === 'b') ? turnCost[2][0].v : null));
                                    if (dispBytes) {
                                        const st = readCostDisplaySection(dispBytes);
                                        if (st.inTok > 0 || st.cacheTok > 0 || st.outTok > 0 || st.calls > 0) {
                                            applyCostStats(st);
                                            gotTotal = true;
                                        } else if (st.cost > 0 || st.model) {
                                            applyCostStats(st);
                                        }
                                    }
                                }
                                if (!gotTotal && convCost[1] && convCost[1].length) {
                                    const turnSum = { inTok: 0, cacheTok: 0, outTok: 0, thinkTok: 0, respTok: 0, calls: 0, cost: 0, model: '' };
                                    for (let i = 0; i < convCost[1].length; i++) {
                                        if (convCost[1][i].k !== 'b') continue;
                                        const entry = decodeProtoFields(convCost[1][i].v);
                                        if (!entry[2] || !entry[2][0] || entry[2][0].k !== 'b') continue;
                                        const tc = decodeProtoFields(entry[2][0].v);
                                        if (tc[3] && tc[3][0] && tc[3][0].k === 'b') {
                                            applyCostStats(readCostDisplaySection(tc[3][0].v));
                                        }
                                        const parts = [1, 2];
                                        for (let pi = 0; pi < parts.length; pi++) {
                                            const pno = parts[pi];
                                            if (tc[pno] && tc[pno][0] && tc[pno][0].k === 'b') {
                                                const ps = readCostDisplaySection(tc[pno][0].v);
                                                turnSum.inTok += ps.inTok;
                                                turnSum.cacheTok += ps.cacheTok;
                                                turnSum.outTok += ps.outTok;
                                                turnSum.thinkTok += ps.thinkTok;
                                                turnSum.respTok += ps.respTok;
                                                turnSum.calls += ps.calls;
                                                turnSum.cost += ps.cost;
                                                if (!turnSum.model && ps.model) turnSum.model = ps.model;
                                            }
                                        }
                                    }
                                    applyCostStats(turnSum);
                                }
                            }

                            // Passively record GeneratorMetadatasUpdate & Checkpoint steps from main_trajectory_update (field 7) & subtrajectory_updates (field 8)
                            const targetCid = res.conversationId || getActiveRouteConversationId();
                            if (targetCid && sf[7] && sf[7][0] && sf[7][0].k === 'b') {
                                ingestTrajectoryUpdateGenMeta(sf[7][0].v, 'm:', targetCid);
                                ingestTrajectoryUpdateSteps(sf[7][0].v, targetCid);
                            }
                            if (targetCid && sf[8] && sf[8].length) {
                                for (let i = 0; i < sf[8].length; i++) {
                                    if (sf[8][i].k !== 'b') continue;
                                    const subEntry = decodeProtoFields(sf[8][i].v);
                                    const subKey = pbStr(subEntry, 1) || String(i);
                                    if (subEntry[2] && subEntry[2][0] && subEntry[2][0].k === 'b') {
                                        ingestTrajectoryUpdateGenMeta(subEntry[2][0].v, 's:' + subKey + ':', targetCid);
                                    }
                                }
                            }
                            const gmAgg = aggregateGenMetaForCid(targetCid);
                            if (gmAgg) {
                                const costGenCount = res.generationCount;
                                res.inputTokens = Math.max(res.inputTokens, gmAgg.inputTokens);
                                res.cacheReadTokens = Math.max(res.cacheReadTokens, gmAgg.cacheReadTokens);
                                res.outputTokens = Math.max(res.outputTokens, gmAgg.outputTokens);
                                res.thinkingTokens = Math.max(res.thinkingTokens, gmAgg.thinkingTokens);
                                res.responseTokens = Math.max(res.responseTokens, gmAgg.responseTokens);
                                res.generationCount = Math.max(res.generationCount, gmAgg.generationCount);
                                if (gmAgg.estimatedCostUsd) {
                                    res.estimatedCostUsd = Math.max(res.estimatedCostUsd || 0, gmAgg.estimatedCostUsd);
                                }
                                if (!res.model && gmAgg.model) res.model = gmAgg.model;
                                const gmCtx = gmAgg.estimatedContextTokens || 0;
                                const gmMaxCtx = gmAgg.maxContextTokens || 0;
                                const compactedDown = gmCtx > 0 && res.estimatedContextTokens > 0 && gmCtx < (res.estimatedContextTokens * 0.85);
                                const preferGmCtx = gmCtx > 0 && (
                                    res.estimatedContextTokens <= 0 ||
                                    compactedDown ||
                                    gmAgg.cacheDropReason === 'post-compact' ||
                                    (gmAgg.generationCount > 0 && gmAgg.generationCount >= costGenCount && gmCtx < res.estimatedContextTokens)
                                );
                                if (preferGmCtx) {
                                    res.estimatedContextTokens = gmCtx;
                                    res.contextSource = 'gen_meta';
                                } else if (res.estimatedContextTokens > 0) {
                                    res.contextSource = 'cwu';
                                }
                                if (gmMaxCtx > 0 && res.maxContextTokens <= 0) {
                                    res.maxContextTokens = gmMaxCtx;
                                }
                                if (gmAgg.breakdown && (!res.breakdown || preferGmCtx)) res.breakdown = gmAgg.breakdown;
                                if (gmAgg.lastTurnCacheHitPct !== null && gmAgg.lastTurnCacheHitPct !== undefined) {
                                    res.lastTurnCacheHitPct = gmAgg.lastTurnCacheHitPct;
                                    res.prevTurnCacheHitPct = gmAgg.prevTurnCacheHitPct;
                                    res.cacheDropReason = gmAgg.cacheDropReason || '';
                                }
                                if (gmAgg.burnRatePerCall > 0) res.burnRatePerCall = gmAgg.burnRatePerCall;
                                found = true;
                            } else if (res.estimatedContextTokens > 0) {
                                res.contextSource = 'cwu';
                            }
                        };

                        const topFields = decodeProtoFields(u8);
                        if (isGenMetadataRpc && topFields[1] && topFields[1].length && !topFields[28] && !topFields[20] && !topFields[16]) {
                            const entries = [];
                            let inlineIn = 0, inlineCr = 0, inlineOut = 0, inlineTh = 0, inlineRe = 0, inlineCalls = 0, inlineCost = 0;
                            let inlineCtxTok = 0, inlineMaxCtxTok = 0;
                            let inlineModel = '';
                            for (let i = 0; i < topFields[1].length; i++) {
                                if (topFields[1][i].k !== 'b') continue;
                                const parsed = parseSingleGenMeta(topFields[1][i].v);
                                if (!parsed) continue;
                                entries.push({ key: 'm:' + i, parsed: parsed });
                                if (parsed.hasUsage) {
                                    inlineIn += parsed.inTok;
                                    inlineCr += parsed.cacheTok;
                                    inlineOut += parsed.outTok;
                                    inlineTh += parsed.thinkTok;
                                    inlineRe += parsed.respTok;
                                    inlineCalls += 1;
                                }
                                if (parsed.ctxTok > 0) inlineCtxTok = parsed.ctxTok;
                                if (parsed.maxCtxTok > 0) inlineMaxCtxTok = parsed.maxCtxTok;
                                if (parsed.cost > 0) inlineCost += parsed.cost;
                                if (parsed.model) inlineModel = parsed.model;
                            }
                            if (entries.length > 0) {
                                const agg = res.conversationId ? recordGenMetaEntries(res.conversationId, entries, true) : null;
                                const src = agg || {
                                    inputTokens: inlineIn,
                                    cacheReadTokens: inlineCr,
                                    outputTokens: inlineOut,
                                    thinkingTokens: inlineTh,
                                    responseTokens: inlineRe,
                                    generationCount: inlineCalls,
                                    estimatedCostUsd: inlineCost > 0 ? inlineCost : null,
                                    estimatedContextTokens: inlineCtxTok,
                                    maxContextTokens: inlineMaxCtxTok,
                                    model: inlineModel
                                };
                                res.inputTokens = Math.max(res.inputTokens, src.inputTokens);
                                res.cacheReadTokens = Math.max(res.cacheReadTokens, src.cacheReadTokens);
                                res.outputTokens = Math.max(res.outputTokens, src.outputTokens);
                                res.thinkingTokens = Math.max(res.thinkingTokens, src.thinkingTokens);
                                res.responseTokens = Math.max(res.responseTokens, src.responseTokens);
                                res.generationCount = Math.max(res.generationCount, src.generationCount);
                                if (src.estimatedCostUsd) {
                                    res.estimatedCostUsd = Math.max(res.estimatedCostUsd || 0, src.estimatedCostUsd);
                                }
                                if (!res.model && src.model) res.model = src.model;
                                if ((src.estimatedContextTokens || 0) > 0) {
                                    res.estimatedContextTokens = src.estimatedContextTokens;
                                    res.contextSource = 'gen_meta';
                                }
                                if ((src.maxContextTokens || 0) > 0 && res.maxContextTokens <= 0) {
                                    res.maxContextTokens = src.maxContextTokens;
                                }
                                if (src.breakdown && !res.breakdown) res.breakdown = src.breakdown;
                                if (src.lastTurnCacheHitPct !== null && src.lastTurnCacheHitPct !== undefined) {
                                    res.lastTurnCacheHitPct = src.lastTurnCacheHitPct;
                                    res.prevTurnCacheHitPct = src.prevTurnCacheHitPct;
                                    res.cacheDropReason = src.cacheDropReason || '';
                                }
                                if (src.burnRatePerCall > 0) res.burnRatePerCall = src.burnRatePerCall;
                                found = true;
                            }
                        }

                        // Unwrap StreamAgentStateUpdatesResponse { opt AgentStateUpdate update = 1; }
                        // without corrupting direct AgentStateUpdate payloads where field 1 is conversation_id (UUID string)
                        let msgBytes = u8;
                        if (!found && topFields[1] && topFields[1].length === 1 && topFields[1][0].k === 'b' &&
                            !topFields[16] && !topFields[28] && !topFields[20] && !topFields[7] && !topFields[8]) {
                            const cand = topFields[1][0].v;
                            const candStr = cand.length <= 64 ? bytesToUtf8(cand) : '';
                            if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(candStr)) {
                                msgBytes = cand;
                            }
                        }
                        if (!found) {
                            readAgentOrCascadeMsg(msgBytes);
                        }

                        if (isGenMetadataRpc && !found) {
                            let summedIn = 0, summedOut = 0, summedCache = 0, summedThink = 0, summedResp = 0, summedCalls = 0;
                            const stack = [{ bytes: msgBytes, depth: 0 }];
                            let steps = 0;
                            while (stack.length > 0 && steps < 1200) {
                                const item = stack.pop();
                                if (!item || !item.bytes || item.bytes.length < 4 || item.depth > 6) continue;
                                steps++;
                                const sf = decodeProtoFields(item.bytes);

                                // ContextWindowMetadata: 1=estimated_tokens_used, 4=max_context_tokens
                                if (sf[1] && sf[1][0] && sf[1][0].k === 'v' && sf[4] && sf[4][0] && sf[4][0].k === 'v') {
                                    const estMeta = pbInt(sf, 1);
                                    const maxMeta = pbInt(sf, 4);
                                    if (isPlausibleTokens(estMeta) && estMeta > 0 &&
                                        isPlausibleTokens(maxMeta) && maxMeta >= 16384 && maxMeta <= 10000000 &&
                                        estMeta <= maxMeta * 2) {
                                        res.estimatedContextTokens = estMeta;
                                        res.maxContextTokens = maxMeta;
                                        found = true;
                                    }
                                }

                                // ModelUsageStats: varints 2=input, 3=output, 5=cacheRead, 9=thinking, 10=response
                                if (sf[2] && sf[2][0] && sf[2][0].k === 'v' && sf[3] && sf[3][0] && sf[3][0].k === 'v') {
                                    const mIn = pbInt(sf, 2);
                                    const mOut = pbInt(sf, 3);
                                    const hasCache = !!(sf[5] && sf[5][0] && sf[5][0].k === 'v');
                                    const hasThinkOrResp = !!(sf[9] && sf[9][0] && sf[9][0].k === 'v') || !!(sf[10] && sf[10][0] && sf[10][0].k === 'v');
                                    const mCr = hasCache ? pbInt(sf, 5) : 0;
                                    const mTh = (sf[9] && sf[9][0] && sf[9][0].k === 'v') ? pbInt(sf, 9) : 0;
                                    const mRe = (sf[10] && sf[10][0] && sf[10][0].k === 'v') ? pbInt(sf, 10) : 0;
                                    const hasModelEnum = sf[1] && sf[1][0] && sf[1][0].k === 'v' && sf[1][0].v >= 1 && sf[1][0].v <= 2000;
                                    if (hasModelEnum && (hasCache || hasThinkOrResp || (mIn >= 100 && mOut >= 1)) &&
                                        isPlausibleTokens(mIn) && isPlausibleTokens(mOut) &&
                                        isPlausibleTokens(mCr) && (mIn > 0 || mOut > 0 || mCr > 0) && mOut < 2000000) {
                                        summedIn += mIn;
                                        summedOut += mOut;
                                        summedCache += mCr;
                                        if (isPlausibleTokens(mTh)) summedThink += mTh;
                                        if (isPlausibleTokens(mRe)) summedResp += mRe;
                                        summedCalls += 1;
                                        found = true;
                                    }
                                }

                                const keys = Object.keys(sf);
                                for (let k = 0; k < keys.length; k++) {
                                    const list = sf[keys[k]];
                                    for (let i = 0; i < list.length; i++) {
                                        if (list[i].k === 'b' && list[i].v.length >= 6) {
                                            stack.push({ bytes: list[i].v, depth: item.depth + 1 });
                                        }
                                    }
                                }
                            }
                            if (res.inputTokens === 0 && (summedIn > 0 || summedOut > 0 || summedCache > 0)) {
                                res.inputTokens = summedIn;
                                res.outputTokens = summedOut;
                                res.cacheReadTokens = summedCache;
                                res.thinkingTokens = summedThink;
                                res.responseTokens = summedResp;
                                res.generationCount = summedCalls;
                            }
                        }
                        if (found && !res.title && res.conversationId) {
                            res.title = summaryTitlesByCid.get(res.conversationId) || findVisibleChatTitle();
                        }
                        return found ? res : null;
                    };

                    const extractInnerHeaders = function(rawHeaders) {
                        const out = {};
                        if (Array.isArray(rawHeaders)) {
                            for (let i = 0; i < rawHeaders.length; i++) {
                                const pair = rawHeaders[i];
                                if (Array.isArray(pair) && pair.length >= 2) {
                                    out[String(pair[0] || '').toLowerCase()] = String(pair[1] || '');
                                }
                            }
                        } else if (rawHeaders && typeof rawHeaders === 'object') {
                            const keys = Object.keys(rawHeaders);
                            for (let i = 0; i < keys.length; i++) {
                                out[keys[i].toLowerCase()] = String(rawHeaders[keys[i]] || '');
                            }
                        }
                        return out;
                    };

                    const processProxyPayloadEntry = function(rpcUrl, innerRpcPath, rawPayload, rawHeaders, outerStatus, xhrState, overrideCid) {
                        const hdrs = extractInnerHeaders(rawHeaders);
                        const innerCt = hdrs['content-type'] || '';
                        const innerGrpcStatus = hdrs['grpc-status'];
                        const innerGrpcMsg = hdrs['grpc-message'] || '';
                        const innerGrpcErr = (innerGrpcStatus !== undefined && innerGrpcStatus !== '' && innerGrpcStatus !== '0')
                            ? ('grpc-' + innerGrpcStatus + (innerGrpcMsg ? (':' + innerGrpcMsg.trim().slice(0, 60)) : ''))
                            : '';
                        const effCid = overrideCid || (xhrState && xhrState.overrideCid) || '';
                        const lowInner = (String(rpcUrl || '') + ' ' + String(innerRpcPath || '')).toLowerCase();
                        const isSummaryQuotaInner = lowInner.indexOf('quotasummary') !== -1 || lowInner.indexOf('retrieveuserquota') !== -1;
                        const isGenMetaInner = lowInner.indexOf('getcascadetrajectorygeneratormetadata') !== -1;

                        let bytes = null;
                        let txt = '';
                        if (typeof rawPayload === 'string' && rawPayload.length > 0) {
                            const ch0 = rawPayload.trim().charAt(0);
                            if (ch0 === '{' || ch0 === '[') {
                                txt = rawPayload;
                            } else {
                                bytes = b64ToBytes(rawPayload);
                            }
                        }

                        if (innerGrpcErr && !(bytes && bytes.length > 0) && !txt) {
                            noteRpcHit(rpcUrl, 'inner:' + (innerCt || 'grpc-err'), innerGrpcErr, innerRpcPath);
                            if (isSummaryQuotaInner) {
                                diag.quotaSummaryStatus = innerGrpcErr;
                                emitUpdate('diagnostics', {}, true);
                            } else if (isGenMetaInner) {
                                diag.genMetaStatus = innerGrpcErr;
                                emitUpdate('diagnostics', {}, true);
                            }
                            return;
                        }

                        if (bytes && bytes.length > 0) {
                            const tagCt = (innerCt || 'application/grpc-web+proto') + ' (b64:' + bytes.length + 'B)';
                            if (xhrState) {
                                // StreamProxyCommand may split a single gRPC-Web frame across multiple ProxyCommandResponse chunks
                                if (xhrState.grpcSize + bytes.length <= 16 * 1024 * 1024) {
                                    xhrState.grpcBuf = xhrState.grpcBuf && xhrState.grpcBuf.length
                                        ? concatChunks([xhrState.grpcBuf, bytes])
                                        : bytes;
                                    xhrState.grpcSize = xhrState.grpcBuf.length;
                                }
                                let pos = 0;
                                const gbuf = xhrState.grpcBuf;
                                let emittedFrame = false;
                                while (pos + 5 <= gbuf.length) {
                                    const flags = gbuf[pos];
                                    if (flags !== 0 && flags !== 1 && flags !== 2 && flags !== 128 && flags !== 129 && flags !== 130) {
                                        break;
                                    }
                                    const flen = ((gbuf[pos + 1] << 24) >>> 0) + (gbuf[pos + 2] << 16) + (gbuf[pos + 3] << 8) + gbuf[pos + 4];
                                    if (pos + 5 + flen > gbuf.length) break;
                                    const frameBody = gbuf.subarray(pos + 5, pos + 5 + flen);
                                    pos += 5 + flen;
                                    emittedFrame = true;
                                    if ((flags & 128) === 0 && frameBody.length > 0) {
                                        processTelemetryPayload(rpcUrl, tagCt, '', frameBody, outerStatus || 200, innerRpcPath, effCid);
                                    }
                                }
                                if (pos > 0) {
                                    xhrState.grpcBuf = gbuf.subarray(pos);
                                    xhrState.grpcSize = xhrState.grpcBuf.length;
                                } else if (!emittedFrame && innerCt.indexOf('grpc-web') === -1 && innerCt.indexOf('connect') === -1) {
                                    // Non-gRPC-web raw binary/JSON payload
                                    xhrState.grpcBuf = new Uint8Array(0);
                                    xhrState.grpcSize = 0;
                                    processTelemetryPayload(rpcUrl, tagCt, '', bytes, outerStatus || 200, innerRpcPath, effCid);
                                }
                            } else {
                                processTelemetryPayload(rpcUrl, tagCt, '', bytes, outerStatus || 200, innerRpcPath, effCid);
                            }
                        } else if (txt) {
                            processTelemetryPayload(rpcUrl, innerCt || 'application/json', txt, null, outerStatus || 200, innerRpcPath, effCid);
                        } else {
                            const emptyErr = innerGrpcErr || (outerStatus >= 400 ? ('HTTP ' + outerStatus) : '');
                            noteRpcHit(rpcUrl, 'inner:' + (innerCt || 'empty'), emptyErr, innerRpcPath);
                            if (isSummaryQuotaInner) {
                                diag.quotaSummaryStatus = innerGrpcErr || 'http-empty';
                                emitUpdate('diagnostics', {}, true);
                            } else if (isGenMetaInner) {
                                diag.genMetaStatus = innerGrpcErr || 'http-empty';
                                emitUpdate('diagnostics', {}, true);
                            }
                        }
                    };

                    const handleProxyJspbArray = function(parsed, rpcUrl, innerRpcPath, outerStatus, xhrState, overrideCid) {
                        if (!Array.isArray(parsed)) return false;
                        // Unary ProxyCommandResponse: [payloadB64, headersPairs?]
                        if (typeof parsed[0] === 'string' && parsed.length <= 4) {
                            processProxyPayloadEntry(rpcUrl, innerRpcPath, parsed[0], parsed[1], outerStatus, null, overrideCid);
                            return true;
                        }
                        // Wrapped StreamProxyCommand / Dqa: [ [ [payloadB64, headersPairs?], ... ], status? ]
                        if (Array.isArray(parsed[0])) {
                            const msgs = parsed[0];
                            if (msgs.length > 0 && Array.isArray(msgs[0]) && typeof msgs[0][0] === 'string') {
                                for (let i = 0; i < msgs.length; i++) {
                                    if (Array.isArray(msgs[i]) && typeof msgs[i][0] === 'string') {
                                        processProxyPayloadEntry(rpcUrl, innerRpcPath, msgs[i][0], msgs[i][1], outerStatus, xhrState, overrideCid);
                                    }
                                }
                                return true;
                            }
                            if (msgs.length > 0 && typeof msgs[0] === 'string') {
                                processProxyPayloadEntry(rpcUrl, innerRpcPath, msgs[0], msgs[1], outerStatus, xhrState, overrideCid);
                                return true;
                            }
                        }
                        return false;
                    };

                    const noteConversationTelemetry = function(conv, isGenMetaSource) {
                        if (!conv) return;
                        const convCid = normalizeConvId(conv.conversationId || getActiveRouteConversationId());
                        if (!convCid) return;
                        if (convCid !== lastAutoQuotaConvId) {
                            lastAutoQuotaConvId = convCid;
                            if (lastSummaryQuotaAt === 0) {
                                setTimeout(function() {
                                    if (lastSummaryQuotaAt === 0 && typeof window.__agyRequestQuotaRefresh === 'function') {
                                        window.__agyRequestQuotaRefresh(false);
                                    }
                                }, 2500);
                            }
                        }
                        const estCtx = conv.estimatedContextTokens || 0;
                        const calls = conv.generationCount || 0;
                        const inTok = conv.inputTokens || 0;
                        const outTok = conv.outputTokens || 0;
                        const hasCum = inTok > 0 || (conv.cacheReadTokens || 0) > 0 || outTok > 0 || calls > 0;
                        const prevSig = lastTelemetrySigByCid.get(convCid) || null;
                        const changed = !prevSig ||
                            (estCtx > 0 && estCtx !== prevSig.estCtx) ||
                            (calls > prevSig.calls) ||
                            (inTok > prevSig.inTok) ||
                            (outTok > prevSig.outTok) ||
                            (!hasCum && estCtx > 0);
                        if (estCtx > 0 || calls > 0) {
                            lastTelemetrySigByCid.set(convCid, {
                                estCtx: estCtx || (prevSig ? prevSig.estCtx : 0),
                                calls: Math.max(calls, prevSig ? prevSig.calls : 0),
                                inTok: Math.max(inTok, prevSig ? prevSig.inTok : 0),
                                outTok: Math.max(outTok, prevSig ? prevSig.outTok : 0)
                            });
                        }
                        if (lastTelemetrySigByCid.size > 50) {
                            lastTelemetrySigByCid.delete(lastTelemetrySigByCid.keys().next().value);
                        }
                        const turnAdvanced = !!prevSig && (calls > prevSig.calls || outTok > prevSig.outTok);
                        if (!isGenMetaSource && changed) {
                            if (lastAutoGenMetaTimer) clearTimeout(lastAutoGenMetaTimer);
                            lastAutoGenMetaTimer = setTimeout(function() {
                                lastAutoGenMetaTimer = null;
                                if (typeof window.__agyRequestConversationUsage === 'function') {
                                    window.__agyRequestConversationUsage(turnAdvanced);
                                }
                            }, turnAdvanced ? 1200 : 2500);
                        }
                    };

                    const processTelemetryPayload = function(rpcPath, contentType, textPayload, rawBytes, statusCode, overrideInnerPath, overrideCid) {
                        noteRpcHit(rpcPath, contentType, statusCode >= 400 ? ('HTTP ' + statusCode) : '', overrideInnerPath);
                        const methodTag = resolveMethodName(rpcPath, overrideInnerPath);
                        const methodLow = String(methodTag || '').toLowerCase();
                        const lowPath = (String(rpcPath || '') + ' ' + String(overrideInnerPath || '') + ' ' + methodLow).toLowerCase();
                        const isSummaryQuota = lowPath.indexOf('quotasummary') !== -1 ||
                            lowPath.indexOf('retrieveuserquota') !== -1 ||
                            lowPath.indexOf('getuserquota') !== -1;
                        const isModelQuota = !isSummaryQuota && (
                            lowPath.indexOf('getuserstatus') !== -1 ||
                            lowPath.indexOf('modelconfig') !== -1 ||
                            lowPath.indexOf('availablemodels') !== -1
                        );
                        const isQuotaPath = isSummaryQuota || isModelQuota;
                        const isSummariesStream = lowPath.indexOf('jetboxsubscribetosummaries') !== -1;
                        const isGenMetaOnlyRpc = methodLow === 'getcascadetrajectorygeneratormetadata';
                        const isGenMetadataRpc = isGenMetaOnlyRpc || methodLow === 'getcascadetrajectory';
                        const isConvStateRpc = !isQuotaPath && !isSummariesStream && (
                            lowPath.indexOf('streamagentstateupdates') !== -1 ||
                            lowPath.indexOf('requestagentstatepageupdate') !== -1 ||
                            lowPath.indexOf('getconversation') !== -1 ||
                            lowPath.indexOf('getcascadetrajectory') !== -1 ||
                            lowPath.indexOf('gettrajectoryturns') !== -1 ||
                            lowPath.indexOf('streamcascadereactiveupdates') !== -1
                        );

                        if (statusCode && statusCode >= 400) {
                            if (isSummaryQuota) {
                                diag.quotaSummaryStatus = 'http-' + statusCode;
                                emitUpdate('diagnostics', {}, true);
                            } else if (isGenMetaOnlyRpc) {
                                diag.genMetaStatus = 'http-' + statusCode;
                                emitUpdate('diagnostics', {}, true);
                            }
                            return;
                        }

                        let bytes = rawBytes;
                        let txt = textPayload || '';
                        if (bytes && !txt) {
                            const trailerErr = extractGrpcTrailerErr(bytes);
                            const frames = unwrapFrames(bytes);
                            let summaryFoundBuckets = 0;
                            let summaryBodyBytes = 0;
                            let genMetaCalls = 0;
                            let genMetaHasData = false;
                            for (let i = 0; i < frames.length; i++) {
                                const body = frames[i].body;
                                if (!body || !body.length) continue;
                                summaryBodyBytes += body.length;
                                let firstNonWs = 0;
                                for (let bi = 0; bi < body.length && bi < 16; bi++) {
                                    if (body[bi] > 32) {
                                        firstNonWs = body[bi];
                                        break;
                                    }
                                }
                                if (firstNonWs === 0x7b || firstNonWs === 0x5b) {
                                    const asText = bytesToUtf8(body).trim();
                                    processTelemetryPayload(rpcPath, contentType, asText, null, 200, overrideInnerPath, overrideCid);
                                } else {
                                    if (isQuotaPath) {
                                        const pbBuckets = isSummaryQuota
                                            ? parseQuotaSummaryFromProto(body, 0)
                                            : parseModelQuotaFromProto(body);
                                        if (pbBuckets.length > 0) {
                                            if (isSummaryQuota) summaryFoundBuckets += pbBuckets.length;
                                            emitQuotaBuckets(pbBuckets, isSummaryQuota ? 'summary' : 'model_status');
                                        }
                                    } else if (isSummariesStream) {
                                        const activeTitle = ingestSummariesFromProto(body);
                                        const activeCid = getActiveRouteConversationId();
                                        if (activeCid && activeTitle) {
                                            emitUpdate('conversation', {
                                                conversationId: activeCid,
                                                title: activeTitle,
                                                titleOnly: true,
                                                setActive: false
                                            }, false);
                                        }
                                    } else if (isConvStateRpc) {
                                        const convProto = extractConversationFromProto(body, isGenMetadataRpc, overrideCid);
                                        if (convProto) {
                                            genMetaHasData = true;
                                            genMetaCalls = Math.max(genMetaCalls, convProto.generationCount || 0);
                                            emitUpdate('conversation', convProto, false);
                                            noteConversationTelemetry(convProto, isGenMetaOnlyRpc);
                                        }
                                    }
                                }
                            }
                            if (trailerErr) {
                                diag.lastError = trailerErr;
                            }
                            if (isSummaryQuota) {
                                diag.quotaSummaryStatus = summaryFoundBuckets > 0
                                    ? ('ok(' + summaryFoundBuckets + 'b)')
                                    : (trailerErr || ('empty(' + summaryBodyBytes + 'B)'));
                                emitUpdate('diagnostics', {}, true);
                            } else if (isGenMetaOnlyRpc) {
                                diag.genMetaStatus = genMetaHasData
                                    ? ('ok(' + genMetaCalls + 'c)')
                                    : (trailerErr || ('empty(' + summaryBodyBytes + 'B)'));
                                emitUpdate('diagnostics', {}, true);
                            }
                            return;
                        }

                        if (!txt) {
                            if (isSummaryQuota) {
                                diag.quotaSummaryStatus = 'empty(0B)';
                                emitUpdate('diagnostics', {}, true);
                            } else if (isGenMetaOnlyRpc) {
                                diag.genMetaStatus = 'empty(0B)';
                                emitUpdate('diagnostics', {}, true);
                            }
                            return;
                        }
                        let trimmed = txt.trim();
                        if (trimmed.indexOf(")]}'") === 0) {
                            const nl = trimmed.indexOf('\n');
                            trimmed = nl !== -1 ? trimmed.slice(nl + 1).trim() : trimmed.slice(4).trim();
                        }
                        if (trimmed.charAt(0) !== '{' && trimmed.charAt(0) !== '[') return;
                        try {
                            const parsed = JSON.parse(trimmed);
                            // Handle JSPB ProxyCommandResponse [payloadB64, headersPairs] if not already unwrapped
                            if (Array.isArray(parsed) && handleProxyJspbArray(parsed, rpcPath, overrideInnerPath, statusCode, null, overrideCid)) {
                                return;
                            }
                            // Unwrap ProxyResponse object envelope if present
                            if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
                                if (typeof parsed.payloadText === 'string') {
                                    processTelemetryPayload(rpcPath, 'application/json', parsed.payloadText, null, parsed.statusCode || 200, overrideInnerPath, overrideCid);
                                    return;
                                }
                                if (typeof parsed.payload === 'string') {
                                    const b = b64ToBytes(parsed.payload);
                                    if (b) {
                                        processTelemetryPayload(rpcPath, 'application/proto', '', b, parsed.statusCode || 200, overrideInnerPath, overrideCid);
                                        return;
                                    }
                                }
                            }
                            if (isQuotaPath) {
                                const qb = extractQuotaFromJson(parsed);
                                if (isSummaryQuota) {
                                    diag.quotaSummaryStatus = qb.length > 0 ? ('ok(' + qb.length + 'b)') : 'empty(json)';
                                    emitUpdate('diagnostics', {}, true);
                                }
                                if (qb.length > 0) emitQuotaBuckets(qb, isSummaryQuota ? 'summary' : 'model_status');
                            } else if (isConvStateRpc) {
                                const conv = extractConversationFromJson(parsed, overrideCid);
                                if (isGenMetaOnlyRpc) {
                                    diag.genMetaStatus = conv ? ('ok(' + (conv.generationCount || 0) + 'c)') : 'empty(json)';
                                    emitUpdate('diagnostics', {}, true);
                                }
                                if (conv) {
                                    emitUpdate('conversation', conv, false);
                                    noteConversationTelemetry(conv, isGenMetaOnlyRpc);
                                }
                            }
                        } catch (_) {}
                    };

                    const emitCurrentRoute = function() {
                        const cid = getActiveRouteConversationId();
                        const title = summaryTitlesByCid.get(cid) || findVisibleChatTitle();
                        if (cid && cid !== lastRouteConvId) {
                            lastRouteConvId = cid;
                            emitUpdate('route', { conversationId: cid, title: title }, true);
                            setTimeout(function() {
                                if (typeof window.__agyRequestConversationUsage === 'function') {
                                    window.__agyRequestConversationUsage(false);
                                }
                            }, 2000);
                            setTimeout(function() {
                                if (lastSummaryQuotaAt === 0 && typeof window.__agyRequestQuotaRefresh === 'function') {
                                    window.__agyRequestQuotaRefresh(false);
                                }
                            }, 3500);
                        }
                    };

                    const collectProtoStrings = function(bytes, depth, out) {
                        if (!bytes || !bytes.length || depth > 5 || out.length >= 24) return;
                        const f = decodeProtoFields(bytes);
                        const keys = Object.keys(f);
                        for (let ki = 0; ki < keys.length; ki++) {
                            const list = f[keys[ki]];
                            for (let li = 0; li < list.length; li++) {
                                if (list[li].k !== 'b' || !list[li].v || !list[li].v.length) continue;
                                const sub = list[li].v;
                                const s = bytesToUtf8(sub);
                                let printable = s.length > 0 && s.length <= 4096;
                                if (printable) {
                                    for (let ci = 0; ci < s.length; ci++) {
                                        const cc = s.charCodeAt(ci);
                                        if ((cc < 32 && cc !== 9 && cc !== 10 && cc !== 13) || cc === 65533) {
                                            printable = false;
                                            break;
                                        }
                                    }
                                }
                                if (printable) {
                                    const trimmed = s.trim();
                                    if (trimmed) out.push(trimmed);
                                } else {
                                    collectProtoStrings(sub, depth + 1, out);
                                }
                            }
                        }
                    };

                    const handleOutgoingSendCascadeMessage = function(rawBytes, rawText) {
                        try {
                            const nowOut = Date.now();
                            let topCompactUntil = 0;
                            try { topCompactUntil = (window.top && window.top.__agyCompactingUntil) || 0; } catch (_) {}
                            const compactUntil = Math.max(window.__agyCompactingUntil || 0, topCompactUntil);
                            let cid = getActiveRouteConversationId();
                            if (compactUntil > nowOut) {
                                if (cid) emitUpdate('compact_triggered', { conversationId: cid }, true);
                                return;
                            }
                            const userParts = [];
                            if (rawBytes && rawBytes.length > 0) {
                                const frames = unwrapFrames(rawBytes);
                                for (let fi = 0; fi < frames.length; fi++) {
                                    const body = frames[fi].body;
                                    if (!body || !body.length) continue;
                                    const sf = decodeProtoFields(body);
                                    const reqCid = normalizeConvId(pbStr(sf, 1));
                                    if (reqCid && /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(reqCid)) {
                                        cid = reqCid;
                                    }
                                    // Field 2 of SendUserCascadeMessageRequest holds user items (text & slash/workflow chips)
                                    if (sf[2] && sf[2].length) {
                                        for (let ii = 0; ii < sf[2].length; ii++) {
                                            if (sf[2][ii].k === 'b' && sf[2][ii].v) {
                                                collectProtoStrings(sf[2][ii].v, 0, userParts);
                                            }
                                        }
                                    }
                                }
                            }
                            if (userParts.length === 0 && typeof rawText === 'string' && rawText.trim()) {
                                const rt = rawText.trim();
                                if (rt.charAt(0) === '{' || rt.charAt(0) === '[') {
                                    try {
                                        const walkJson = function(node, depth) {
                                            if (!node || depth > 5 || userParts.length >= 24) return;
                                            if (typeof node === 'string') {
                                                const t = node.trim();
                                                if (t && !/^[0-9a-f]{8}-[0-9a-f]{4}-/i.test(t) && t.indexOf('gemini-') !== 0 && t.indexOf('claude-') !== 0) {
                                                    userParts.push(t);
                                                }
                                            } else if (Array.isArray(node)) {
                                                for (let i = 0; i < node.length; i++) walkJson(node[i], depth + 1);
                                            } else if (typeof node === 'object') {
                                                if (node.items) walkJson(node.items, depth + 1);
                                                else if (node.text) walkJson(node.text, depth + 1);
                                            }
                                        };
                                        walkJson(JSON.parse(rt), 0);
                                    } catch (_) {}
                                } else if (/\/compact(?=$|[\s\x00-\x20\x22\x27])/i.test(rt)) {
                                    userParts.push('/compact');
                                }
                            }
                            if (!cid || userParts.length === 0) {
                                if (cid && rawBytes && rawBytes.length > 0 && rawBytes.length <= 16384) {
                                    const rawStr = bytesToUtf8(rawBytes);
                                    if (/(?:^|[\x00-\x20\x22\x27])\/compact(?=$|[\x00-\x20\x22\x27])/i.test(rawStr)) {
                                        emitUpdate('compact_triggered', { conversationId: cid }, true);
                                    }
                                }
                                return;
                            }
                            const joined = userParts.join(' ').trim();
                            if (!joined) return;
                            const isCompact = /^\/?compact$/i.test(joined) ||
                                userParts.every(function(p) { return /^\/?compact$/i.test(p); }) ||
                                /(?:^|\s)\/compact(?=$|\s)/i.test(joined);
                            emitUpdate(isCompact ? 'compact_triggered' : 'user_turn_sent', { conversationId: cid }, true);
                        } catch (_) {}
                    };

                    window.__agyOnOutgoingProxyRequest = function(dc, rawData) {
                        try {
                            const txt = dcDataToText(rawData);
                            if (!txt || txt.indexOf('"proxyRequest"') === -1) return;
                            const msg = JSON.parse(txt);
                            const pr = msg && msg.proxyRequest;
                            if (!pr || pr.requestId == null) return;
                            diag.dcTxMsgs = (diag.dcTxMsgs || 0) + 1;
                            const reqId = String(pr.requestId);
                            if (syntheticReqIds.has(reqId)) return;

                            if (dc && dc.readyState === 'open') {
                                lastProxyDc = dc;
                                countOpenDcs();
                            }
                            if (typeof pr.payloadText === 'string') preferPayloadText = true;
                            else if (typeof pr.payload === 'string') preferPayloadText = false;

                            if (pr.headers && typeof pr.headers === 'object') {
                                const cleanHeaders = {};
                                const hk = Object.keys(pr.headers);
                                for (let i = 0; i < hk.length; i++) {
                                    const name = hk[i];
                                    const low = name.toLowerCase();
                                    if (low === 'content-length' || low === 'host' || low === 'authorization' || low.charAt(0) === ':') {
                                        continue;
                                    }
                                    cleanHeaders[name] = pr.headers[name];
                                }
                                if (Object.keys(cleanHeaders).length > 0) {
                                    lastProxyHeaders = cleanHeaders;
                                    const ctVal = String(cleanHeaders['content-type'] || cleanHeaders['Content-Type'] || '').toLowerCase();
                                    if (ctVal.indexOf('grpc-web') !== -1 || ctVal.indexOf('proto') !== -1) {
                                        lastGrpcProxyHeaders = cleanHeaders;
                                    }
                                }
                            }

                            const rpcPath = pr.rpcPath || '';
                            if (rpcPath) {
                                if (rpcPattern.test(rpcPath)) {
                                    noteRpcHit(rpcPath, '', '', rpcPath);
                                }
                                if (rpcPath.indexOf('SendUserCascadeMessage') !== -1) {
                                    const pb = (typeof pr.payload === 'string' && pr.payload.length > 0 && pr.payload.length <= 32768)
                                        ? b64ToBytes(pr.payload)
                                        : null;
                                    const ptxt = typeof pr.payloadText === 'string' ? pr.payloadText : '';
                                    handleOutgoingSendCascadeMessage(pb, ptxt);
                                }
                                pendingReqs.set(reqId, { rpcPath: rpcPath, sentAt: Date.now(), force: false });
                                if (pendingReqs.size > 512) {
                                    const oldest = pendingReqs.keys().next().value;
                                    pendingReqs.delete(oldest);
                                }
                            }
                            maybeScheduleInitialQuota();
                        } catch (_) {}
                    };

                    const drainDcFrames = function(acc, rpcPath, reqInfo) {
                        const buf = acc.grpcBuf;
                        if (!buf || !buf.length) return;
                        let pos = 0;
                        const overrideCid = (reqInfo && reqInfo.cid) || '';
                        while (pos + 5 <= buf.length) {
                            const flags = buf[pos];
                            if (flags !== 0 && flags !== 1 && flags !== 2 && flags !== 128 && flags !== 129 && flags !== 130) {
                                break;
                            }
                            const flen = ((buf[pos + 1] << 24) >>> 0) + (buf[pos + 2] << 16) + (buf[pos + 3] << 8) + buf[pos + 4];
                            if (pos + 5 + flen > buf.length) break;
                            const body = buf.subarray(pos + 5, pos + 5 + flen);
                            pos += 5 + flen;
                            acc.sawFramed = true;
                            if ((flags & 128) !== 0) {
                                const tr = bytesToUtf8(body);
                                const m = /grpc-status:\s*(\d+)/i.exec(tr);
                                const mm = /grpc-message:\s*([^\r\n]+)/i.exec(tr);
                                if (m && m[1] !== '0') {
                                    acc.grpcErr = 'grpc-' + m[1] + (mm ? (':' + mm[1].trim().slice(0, 60)) : '');
                                    noteRpcHit(rpcPath, acc.ct, acc.grpcErr, rpcPath);
                                } else if (!acc.sawDataFrame) {
                                    acc.sawEmptyTrailer = true;
                                }
                            } else if (body.length > 0) {
                                acc.sawDataFrame = true;
                                if (reqInfo) reqInfo.completed = true;
                                processTelemetryPayload(rpcPath, (acc.ct || 'dc:grpc-web') + ' (dc:' + body.length + 'B)', '', body, acc.statusCode || 200, rpcPath, overrideCid);
                            } else {
                                acc.sawEmptyData = true;
                            }
                        }
                        if (pos > 0) {
                            acc.grpcBuf = buf.subarray(pos);
                        }
                    };

                    const handleIncomingDcData = function(rawData) {
                        const txt = dcDataToText(rawData);
                        if (!txt || txt.indexOf('"proxyResponse"') === -1) return false;
                        let msg;
                        try {
                            msg = JSON.parse(txt);
                        } catch (_) {
                            return false;
                        }
                        const resp = msg && msg.proxyResponse;
                        if (!resp || resp.requestId == null) return false;
                        diag.dcRxMsgs = (diag.dcRxMsgs || 0) + 1;
                        const nowRx = Date.now();
                        window.__agyLastDcRxAt = nowRx;
                        notifyRemoteHealthyThrottled(nowRx);
                        const reqId = String(resp.requestId);
                        const isSynthetic = syntheticReqIds.has(reqId);
                        const reqInfo = pendingReqs.get(reqId);
                        const rpcPath = (reqInfo && reqInfo.rpcPath) || '';
                        const isForced = !!(reqInfo && reqInfo.force);

                        if (!isSynthetic && !rpcPattern.test(rpcPath)) {
                            if (resp.isFinal !== false) pendingReqs.delete(reqId);
                            return false;
                        }

                        const isFinal = resp.isFinal !== false;
                        let acc = respChunks.get(reqId);
                        if (!acc) {
                            acc = {
                                grpcBuf: new Uint8Array(0),
                                statusCode: Number(resp.statusCode || 200),
                                ct: '',
                                sawFramed: false,
                                sawDataFrame: false,
                                sawEmptyData: false,
                                sawEmptyTrailer: false,
                                grpcErr: '',
                                force: isForced
                            };
                            if (resp.headers && typeof resp.headers === 'object') {
                                acc.ct = resp.headers['content-type'] || resp.headers['Content-Type'] || '';
                                const hGrpcStatus = resp.headers['grpc-status'] || resp.headers['Grpc-Status'];
                                const hGrpcMsg = resp.headers['grpc-message'] || resp.headers['Grpc-Message'] || '';
                                if (hGrpcStatus !== undefined && hGrpcStatus !== '' && hGrpcStatus !== '0') {
                                    acc.grpcErr = 'grpc-' + hGrpcStatus + (hGrpcMsg ? (':' + String(hGrpcMsg).trim().slice(0, 60)) : '');
                                }
                            }
                            respChunks.set(reqId, acc);
                            if (respChunks.size > 64) {
                                respChunks.delete(respChunks.keys().next().value);
                            }
                        }
                        if (typeof resp.statusCode === 'number') acc.statusCode = resp.statusCode;

                        let chunkBytes = null;
                        if (typeof resp.payloadText === 'string' && resp.payloadText.length > 0) {
                            chunkBytes = sharedEncoder ? sharedEncoder.encode(resp.payloadText) : new TextEncoder().encode(resp.payloadText);
                        } else if (typeof resp.payload === 'string' && resp.payload.length > 0) {
                            chunkBytes = b64ToBytes(resp.payload);
                        }

                        if (chunkBytes && chunkBytes.length > 0) {
                            if (acc.grpcBuf.length + chunkBytes.length <= 16 * 1024 * 1024) {
                                acc.grpcBuf = acc.grpcBuf.length > 0
                                    ? concatChunks([acc.grpcBuf, chunkBytes])
                                    : chunkBytes;
                            } else {
                                // Prevent unbounded growth on endless streams if an unframed chunk appears
                                acc.grpcBuf = chunkBytes;
                            }
                            // Drain streaming gRPC-Web frames immediately even while isFinal === false!
                            drainDcFrames(acc, rpcPath, reqInfo);
                        }

                        if (isFinal) {
                            respChunks.delete(reqId);
                            pendingReqs.delete(reqId);
                            if (isSynthetic) syntheticReqIds.delete(reqId);
                            if (acc.grpcBuf.length > 0 && !acc.sawFramed) {
                                acc.sawDataFrame = true;
                                if (reqInfo) reqInfo.completed = true;
                                processTelemetryPayload(rpcPath, acc.ct || 'dc:raw', '', acc.grpcBuf, acc.statusCode, rpcPath, (reqInfo && reqInfo.cid) || '');
                            }
                            if (isSynthetic && reqInfo && reqInfo.kindTag === 'quota') {
                                if (!acc.sawDataFrame || acc.grpcErr || acc.statusCode >= 400) {
                                    const errTag = acc.grpcErr || (acc.statusCode >= 400 ? ('HTTP ' + acc.statusCode) : '');
                                    noteRpcHit(rpcPath, acc.ct || 'dc:grpc-web', errTag, rpcPath);
                                    diag.quotaSummaryStatus = acc.grpcErr
                                        ? ('dc-' + acc.grpcErr)
                                        : (acc.statusCode >= 400 ? ('dc-' + acc.statusCode) : 'dc-empty');
                                    emitUpdate('diagnostics', {}, true);
                                }
                                const failedOrStale = acc.statusCode >= 400 || !!acc.grpcErr || !acc.sawDataFrame || (Date.now() - lastSummaryQuotaAt) > 10000;
                                if (failedOrStale && !reqInfo.fallbackFired) {
                                    const now = Date.now();
                                    if (acc.force || (now - lastFallbackTryAt) > 15000) {
                                        lastFallbackTryAt = now;
                                        reqInfo.fallbackFired = true;
                                        sendHttpProxyRpcPayload(
                                            '/exa.language_server_pb.LanguageServerService/RetrieveUserQuotaSummary',
                                            acc.force ? new Uint8Array([0x10, 0x01]) : new Uint8Array(0),
                                            acc.force ? '{"forceRefresh":true}' : '{}',
                                            { force: !!acc.force, cid: '', kindTag: 'quota' },
                                            function() { emitUpdate('quota_status', { inFlight: false }, true); }
                                        );
                                        return isSynthetic;
                                    }
                                }
                                emitUpdate('quota_status', { inFlight: false }, true);
                            } else if (isSynthetic && reqInfo && reqInfo.kindTag === 'genmeta') {
                                if ((!acc.sawDataFrame || acc.grpcErr || acc.statusCode >= 400) && !reqInfo.fallbackFired && reqInfo.cid) {
                                    const errTag = acc.grpcErr || (acc.statusCode >= 400 ? ('HTTP ' + acc.statusCode) : '');
                                    noteRpcHit(rpcPath, acc.ct || 'dc:grpc-web', errTag, rpcPath);
                                    diag.genMetaStatus = acc.grpcErr
                                        ? ('dc-' + acc.grpcErr)
                                        : (acc.statusCode >= 400 ? ('dc-' + acc.statusCode) : 'dc-empty');
                                    emitUpdate('diagnostics', {}, true);
                                    reqInfo.fallbackFired = true;
                                    sendHttpProxyRpcPayload(
                                        '/exa.language_server_pb.LanguageServerService/GetCascadeTrajectoryGeneratorMetadata',
                                        encodeStringField(1, reqInfo.cid),
                                        JSON.stringify({ cascadeId: reqInfo.cid, generatorMetadataOffset: 0, includeMessages: false }),
                                        { force: !!acc.force, cid: reqInfo.cid, kindTag: 'genmeta' }
                                    );
                                }
                            } else if (isSynthetic && reqInfo && reqInfo.kindTag === 'probe') {
                                // Silent handover liveness probe completed
                            } else if (isSynthetic) {
                                emitUpdate('quota_status', { inFlight: false }, true);
                            }
                        }
                        return isSynthetic;
                    };

                    const sendSyntheticProxyRpcPayload = function(rpcPath, protoBytes, jsonStr, reqMeta, onTimeoutOrFail) {
                        if (!lastProxyDc || lastProxyDc.readyState !== 'open') return false;
                        const reqId = '990000' + (syntheticSeq++);
                        const kindTag = (reqMeta && reqMeta.kindTag) || '';
                        const reqState = {
                            rpcPath: rpcPath,
                            sentAt: Date.now(),
                            force: !!(reqMeta && reqMeta.force),
                            cid: (reqMeta && reqMeta.cid) || '',
                            kindTag: kindTag,
                            fallbackFired: false,
                            completed: false
                        };
                        syntheticReqIds.add(reqId);
                        pendingReqs.set(reqId, reqState);
                        const baseHeaders = lastGrpcProxyHeaders || lastProxyHeaders || { 'content-type': 'application/grpc-web+proto', 'x-grpc-web': '1' };
                        const mergedHeaders = Object.assign({}, baseHeaders);
                        const hdrCt = String(mergedHeaders['content-type'] || mergedHeaders['Content-Type'] || '').toLowerCase();
                        const isFramedProto = hdrCt.indexOf('grpc-web') !== -1 || hdrCt.indexOf('connect+proto') !== -1;
                        const isRawProto = !isFramedProto && hdrCt.indexOf('proto') !== -1;
                        const envelope = {
                            proxyRequest: {
                                requestId: reqId,
                                rpcPath: rpcPath,
                                headers: mergedHeaders,
                                isFinal: true
                            }
                        };
                        if (isFramedProto) {
                            envelope.proxyRequest.payload = bytesToB64(frameGrpcWeb(protoBytes));
                        } else if (isRawProto) {
                            envelope.proxyRequest.payload = (protoBytes && protoBytes.length) ? bytesToB64(protoBytes) : '';
                        } else if (preferPayloadText) {
                            envelope.proxyRequest.payloadText = jsonStr || '{}';
                        } else {
                            envelope.proxyRequest.payload = utf8ToB64(jsonStr || '{}');
                        }
                        try {
                            lastProxyDc.send(JSON.stringify(envelope));
                            if (kindTag === 'quota' && diag.quotaSummaryStatus.indexOf('ok(') !== 0) {
                                diag.quotaSummaryStatus = 'dc-sent';
                                emitUpdate('diagnostics', {}, true);
                            } else if (kindTag === 'genmeta' && diag.genMetaStatus.indexOf('ok(') !== 0) {
                                diag.genMetaStatus = 'dc-sent';
                                emitUpdate('diagnostics', {}, true);
                            }
                            setTimeout(function() {
                                if (!reqState.completed && !reqState.fallbackFired) {
                                    reqState.fallbackFired = true;
                                    if (kindTag === 'quota' && diag.quotaSummaryStatus === 'dc-sent') {
                                        diag.quotaSummaryStatus = 'dc-timeout';
                                        emitUpdate('diagnostics', {}, true);
                                    } else if (kindTag === 'genmeta' && diag.genMetaStatus === 'dc-sent') {
                                        diag.genMetaStatus = 'dc-timeout';
                                        emitUpdate('diagnostics', {}, true);
                                    }
                                    if (typeof onTimeoutOrFail === 'function') {
                                        onTimeoutOrFail();
                                    }
                                }
                            }, 3500);
                            setTimeout(function() {
                                if (syntheticReqIds.has(reqId)) {
                                    syntheticReqIds.delete(reqId);
                                    pendingReqs.delete(reqId);
                                    respChunks.delete(reqId);
                                    if (kindTag === 'quota') {
                                        emitUpdate('quota_status', { inFlight: false }, true);
                                    }
                                }
                            }, 8000);
                            return true;
                        } catch (_) {
                            syntheticReqIds.delete(reqId);
                            pendingReqs.delete(reqId);
                            return false;
                        }
                    };

                    const sendHttpProxyRpcPayload = function(innerRpcPath, protoBytes, jsonStr, reqMeta, onDone) {
                        if (typeof reqMeta === 'function') {
                            onDone = reqMeta;
                            reqMeta = {};
                        }
                        const meta = reqMeta || {};
                        const kindTag = meta.kindTag || '';
                        const reqCid = meta.cid || '';
                        let instanceUuid = lastInstanceUuid;
                        if (!instanceUuid) {
                            const m = /^\/r\/([^/?#]+)/.exec(window.location.pathname || '');
                            if (m) instanceUuid = m[1];
                        }
                        if (!instanceUuid) {
                            if (kindTag === 'quota') diag.quotaSummaryStatus = 'no-instance-uuid';
                            else if (kindTag === 'genmeta') diag.genMetaStatus = 'no-instance-uuid';
                            emitUpdate('diagnostics', {}, true);
                            if (onDone) onDone(false, 0);
                            return false;
                        }
                        const hasCapturedProxy = !!(lastProxyCommandUrl || Object.keys(lastHttpProxyHeaders || {}).length > 0);
                        if (!hasCapturedProxy) {
                            if (kindTag === 'quota' && diag.quotaSummaryStatus.indexOf('ok(') !== 0) {
                                diag.quotaSummaryStatus = 'wait-proxy';
                                emitUpdate('diagnostics', {}, true);
                            } else if (kindTag === 'genmeta' && diag.genMetaStatus.indexOf('ok(') !== 0) {
                                diag.genMetaStatus = 'wait-proxy';
                                emitUpdate('diagnostics', {}, true);
                            }
                            if (onDone) onDone(false, 0);
                            return false;
                        }
                        const method = resolveMethodName(innerRpcPath, innerRpcPath);
                        const uniqueKey = String.fromCharCode(36) + 'unique';
                        let url = '';
                        if (lastProxyCommandUrl) {
                            try {
                                const u = new URL(lastProxyCommandUrl, window.location.origin);
                                u.searchParams.set(uniqueKey, method);
                                url = u.toString();
                            } catch (_) {
                                url = lastProxyCommandUrl;
                            }
                        }
                        if (!url) {
                            url = window.location.origin + '/' + String.fromCharCode(36) + 'rpc/devtools_jetski_boq_api_proto.ApiService/ProxyCommand?' + uniqueKey + '=' + encodeURIComponent(method);
                        }
                        const hdrSource = Object.assign({}, lastInnerReqHeaders || {
                            'content-type': lastInnerReqCt || 'application/grpc-web+proto',
                            'x-grpc-web': '1'
                        });
                        const ctVal = String(hdrSource['content-type'] || hdrSource['Content-Type'] || 'application/grpc-web+proto');
                        const ctLow = ctVal.toLowerCase();
                        const isFramedProto = ctLow.indexOf('grpc-web') !== -1 || ctLow.indexOf('connect+proto') !== -1;
                        const isRawProto = !isFramedProto && ctLow.indexOf('proto') !== -1;
                        const innerPayloadB64 = isFramedProto
                            ? bytesToB64(frameGrpcWeb(protoBytes))
                            : (isRawProto ? ((protoBytes && protoBytes.length) ? bytesToB64(protoBytes) : '') : utf8ToB64(jsonStr || '{}'));
                        const innerHdrs = lastInnerHdrIsArray
                            ? Object.keys(hdrSource).map(function(k) { return [k, hdrSource[k]]; })
                            : hdrSource;
                        const body = JSON.stringify([instanceUuid, innerRpcPath, innerPayloadB64, innerHdrs]);

                        try {
                            const x = new XMLHttpRequest();
                            x.__agySyntheticQuotaXhr = true;
                            x.open('POST', url, true);
                            x.withCredentials = lastHttpWithCreds;
                            let hasCt = false;
                            const hk = Object.keys(lastHttpProxyHeaders || {});
                            for (let i = 0; i < hk.length; i++) {
                                const k = hk[i];
                                if (k.toLowerCase() === 'content-type') hasCt = true;
                                try { x.setRequestHeader(k, lastHttpProxyHeaders[k]); } catch (_) {}
                            }
                            if (!hasCt) {
                                try { x.setRequestHeader('Content-Type', 'application/json+protobuf'); } catch (_) {}
                            }
                            if (kindTag === 'quota' && diag.quotaSummaryStatus.indexOf('ok(') !== 0) {
                                diag.quotaSummaryStatus = 'http-sent';
                                emitUpdate('diagnostics', {}, true);
                            } else if (kindTag === 'genmeta' && diag.genMetaStatus.indexOf('ok(') !== 0) {
                                diag.genMetaStatus = 'http-sent';
                                emitUpdate('diagnostics', {}, true);
                            }
                            x.addEventListener('load', function() {
                                try {
                                    if (x.status >= 200 && x.status < 300 && x.responseText) {
                                        let trimmed = String(x.responseText).trim();
                                        if (trimmed.indexOf(")]}'") === 0) {
                                            const nl = trimmed.indexOf('\n');
                                            trimmed = nl !== -1 ? trimmed.slice(nl + 1).trim() : trimmed.slice(4).trim();
                                        }
                                        const arr = JSON.parse(trimmed);
                                        if (Array.isArray(arr)) {
                                            const rawHdrs = (typeof arr[0] === 'string') ? arr[1] : (Array.isArray(arr[0]) ? arr[0][1] : null);
                                            const hdrCheck = extractInnerHeaders(rawHdrs);
                                            const gStat = hdrCheck['grpc-status'];
                                            const gMsg = hdrCheck['grpc-message'] || '';
                                            if (gStat !== undefined && gStat !== '' && gStat !== '0') {
                                                const gErr = 'http-grpc-' + gStat + (gMsg ? (':' + gMsg.trim().slice(0, 60)) : '');
                                                noteRpcHit(url, 'http:' + x.status, gErr, innerRpcPath);
                                                if (kindTag === 'quota') {
                                                    diag.quotaSummaryStatus = gErr;
                                                    emitUpdate('diagnostics', {}, true);
                                                } else if (kindTag === 'genmeta') {
                                                    diag.genMetaStatus = gErr;
                                                    emitUpdate('diagnostics', {}, true);
                                                }
                                                if (onDone) onDone(false, x.status);
                                                return;
                                            }
                                        }
                                        if (Array.isArray(arr) && typeof arr[0] === 'string') {
                                            processProxyPayloadEntry(url, innerRpcPath, arr[0], arr[1], x.status, null, reqCid);
                                        } else if (Array.isArray(arr) && Array.isArray(arr[0]) && typeof arr[0][0] === 'string') {
                                            processProxyPayloadEntry(url, innerRpcPath, arr[0][0], arr[0][1], x.status, null, reqCid);
                                        } else {
                                            noteRpcHit(url, 'http:' + x.status, 'http-empty', innerRpcPath);
                                            if (kindTag === 'quota') diag.quotaSummaryStatus = 'http-empty';
                                            else if (kindTag === 'genmeta') diag.genMetaStatus = 'http-empty';
                                            emitUpdate('diagnostics', {}, true);
                                        }
                                        if (onDone) onDone(true, x.status);
                                        return;
                                    }
                                    const errTag = 'http-' + x.status + '(u:' + (lastProxyCommandUrl ? 1 : 0) + ',h:' + Object.keys(lastHttpProxyHeaders || {}).length + ')';
                                    noteRpcHit(url, 'http:' + x.status, 'HTTP ' + x.status, innerRpcPath);
                                    if (kindTag === 'quota' && (meta.force || diag.quotaSummaryStatus.indexOf('ok(') !== 0)) {
                                        diag.quotaSummaryStatus = errTag;
                                    } else if (kindTag === 'genmeta' && (meta.force || diag.genMetaStatus.indexOf('ok(') !== 0)) {
                                        diag.genMetaStatus = errTag;
                                    }
                                    emitUpdate('diagnostics', {}, true);
                                } catch (e) {
                                    noteRpcHit(url, 'http:' + (x.status || 0), 'http-parse-err', innerRpcPath);
                                    if (kindTag === 'quota') diag.quotaSummaryStatus = 'http-parse-err';
                                    else if (kindTag === 'genmeta') diag.genMetaStatus = 'http-parse-err';
                                    emitUpdate('diagnostics', {}, true);
                                }
                                if (onDone) onDone(false, x.status || 0);
                            });
                            x.addEventListener('error', function() {
                                noteRpcHit(url, 'http:err', 'http-net-err', innerRpcPath);
                                if (kindTag === 'quota') diag.quotaSummaryStatus = 'http-net-err';
                                else if (kindTag === 'genmeta') diag.genMetaStatus = 'http-net-err';
                                emitUpdate('diagnostics', {}, true);
                                if (onDone) onDone(false, 0);
                            });
                            x.send(body);
                            return true;
                        } catch (_) {
                            if (onDone) onDone(false, 0);
                            return false;
                        }
                    };

                    window.__agyRequestConversationUsage = function(force) {
                        const cid = getActiveRouteConversationId();
                        if (!cid || !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(cid)) {
                            return 'NO_CONV';
                        }
                        const now = Date.now();
                        const isForce = !!force;
                        if (!isForce && document.visibilityState !== 'visible') return 'BACKGROUND';
                        const lastAt = lastGenMetaReqByCid.get(cid) || 0;
                        if (!isForce && (now - lastAt) < 20000) return 'THROTTLED';
                        lastGenMetaReqByCid.set(cid, now);
                        if (lastGenMetaReqByCid.size > 50) {
                            lastGenMetaReqByCid.delete(lastGenMetaReqByCid.keys().next().value);
                        }

                        const rpcPath = '/exa.language_server_pb.LanguageServerService/GetCascadeTrajectoryGeneratorMetadata';
                        const protoBytes = encodeStringField(1, cid);
                        const jsonStr = JSON.stringify({
                            cascadeId: cid,
                            generatorMetadataOffset: 0,
                            includeMessages: false
                        });
                        const reqMeta = { force: isForce, cid: cid, kindTag: 'genmeta' };

                        if (lastProxyDc && lastProxyDc.readyState === 'open') {
                            const sentDc = sendSyntheticProxyRpcPayload(rpcPath, protoBytes, jsonStr, reqMeta, function() {
                                sendHttpProxyRpcPayload(rpcPath, protoBytes, jsonStr, reqMeta);
                            });
                            if (sentDc) return 'SENT_DC';
                        }

                        if (lastInstanceUuid || /^\/r\/[^/?#]+/.test(window.location.pathname || '')) {
                            const sentHttp = sendHttpProxyRpcPayload(rpcPath, protoBytes, jsonStr, reqMeta);
                            return sentHttp ? 'SENT_HTTP' : 'FAILED';
                        }

                        diag.genMetaStatus = 'no-channel';
                        emitUpdate('diagnostics', {}, true);
                        return 'NO_CHANNEL';
                    };

                    window.__agyProbeRemoteAfterHandover = function(timeoutMs) {
                        try {
                            if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) {
                                return 'NOT_REMOTE';
                            }
                            if (typeof performance !== 'undefined' && performance.now() < 6000) {
                                return 'TOO_EARLY';
                            }
                            if (typeof window.__agyIsUserTyping === 'function' && window.__agyIsUserTyping()) {
                                return 'TYPING';
                            }
                            if (typeof window.__agyIsDisconnectedOverlayVisible === 'function' &&
                                window.__agyIsDisconnectedOverlayVisible()) {
                                return 'DISCONNECTED_NOW';
                            }
                            const nowProbe = Date.now();
                            if ((window.__agyLastDcRxAt && (nowProbe - window.__agyLastDcRxAt) < 4000) ||
                                (window.__agyLastHttpRxAt && (nowProbe - window.__agyLastHttpRxAt) < 8000)) {
                                return 'ALIVE';
                            }
                            const dcOpen = !!(lastProxyDc && lastProxyDc.readyState === 'open');
                            if (!dcOpen) {
                                if ((window.__agyActiveHttpStreams || 0) > 0) {
                                    return 'ALIVE';
                                }
                                let activeRtc = 0;
                                if (window.__agyPeerConnections) {
                                    window.__agyPeerConnections.forEach(function(pc) {
                                        if (pc && (pc.connectionState === 'connected' ||
                                            pc.connectionState === 'connecting' ||
                                            pc.connectionState === 'new') &&
                                            pc.iceConnectionState !== 'disconnected' &&
                                            pc.iceConnectionState !== 'failed' &&
                                            pc.iceConnectionState !== 'closed') {
                                            activeRtc++;
                                        }
                                    });
                                }
                                if (activeRtc > 0 && (diag.openDataChannels || 0) > 0) {
                                    return 'ALIVE';
                                }
                                return activeRtc > 0 ? 'CONNECTING' : 'DEAD_NOW';
                            }
                            const beforeRx = diag.dcRxMsgs || 0;
                            const probeId = (window.__agyHandoverProbeSeq || 0) + 1;
                            window.__agyHandoverProbeSeq = probeId;
                            const sent = sendSyntheticProxyRpcPayload(
                                '/exa.language_server_pb.LanguageServerService/RetrieveUserQuotaSummary',
                                new Uint8Array(0),
                                '{}',
                                { force: false, cid: '', kindTag: 'probe' },
                                null
                            );
                            if (!sent) return 'DEAD_NOW';
                            const waitMs = Math.max(2500, Math.min(8000, Number(timeoutMs) || 5000));
                            setTimeout(function() {
                                try {
                                    if (window.__agyHandoverProbeSeq !== probeId) return;
                                    if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) return;
                                    if ((diag.dcRxMsgs || 0) > beforeRx) return;
                                    if (typeof window.__agyIsUserTyping === 'function' && window.__agyIsUserTyping()) return;
                                    if (window.AntigravityBridge && typeof window.AntigravityBridge.onRemoteSessionStuck === 'function') {
                                        window.AntigravityBridge.onRemoteSessionStuck('probe_timeout');
                                    }
                                } catch (_) {}
                            }, waitMs);
                            return 'PROBING';
                        } catch (_) {
                            return 'ERROR';
                        }
                    };

                    window.__agyRequestQuotaRefresh = function(force) {
                        const now = Date.now();
                        const isForce = !!force;
                        if (isForce && typeof window.__agyRequestConversationUsage === 'function') {
                            window.__agyRequestConversationUsage(true);
                        }
                        if (!isForce && document.visibilityState !== 'visible') return 'BACKGROUND';
                        const cooldownMs = lastSummaryQuotaAt === 0 ? 15000 : 60000;
                        if (!isForce && (now - lastQuotaReqAt) < cooldownMs) return 'THROTTLED';

                        const quotaRpc = '/exa.language_server_pb.LanguageServerService/RetrieveUserQuotaSummary';
                        const quotaProto = isForce ? new Uint8Array([0x10, 0x01]) : new Uint8Array(0);
                        const quotaJson = isForce ? '{"forceRefresh":true}' : '{}';
                        const quotaMeta = { force: isForce, cid: '', kindTag: 'quota' };
                        const beforeSummaryAt = lastSummaryQuotaAt;

                        if (lastProxyDc && lastProxyDc.readyState === 'open') {
                            lastQuotaReqAt = now;
                            emitUpdate('quota_status', { inFlight: true }, true);
                            const startedAny = sendSyntheticProxyRpcPayload(quotaRpc, quotaProto, quotaJson, quotaMeta, function() {
                                if (lastSummaryQuotaAt <= beforeSummaryAt) {
                                    sendHttpProxyRpcPayload(quotaRpc, quotaProto, quotaJson, quotaMeta, function() {
                                        emitUpdate('quota_status', { inFlight: false }, true);
                                    });
                                } else {
                                    emitUpdate('quota_status', { inFlight: false }, true);
                                }
                            });
                            if (startedAny) {
                                return 'SENT_DC';
                            }
                        }

                        if (lastInstanceUuid || /^\/r\/[^/?#]+/.test(window.location.pathname || '')) {
                            lastQuotaReqAt = now;
                            emitUpdate('quota_status', { inFlight: true }, true);
                            const started = sendHttpProxyRpcPayload(quotaRpc, quotaProto, quotaJson, quotaMeta, function(ok) {
                                if (!ok && (now - lastFallbackTryAt) > 60000) {
                                    lastFallbackTryAt = Date.now();
                                    sendHttpProxyRpcPayload('/exa.language_server_pb.LanguageServerService/GetUserStatus', new Uint8Array(0), '{}', {}, function(ok2) {
                                        if (!ok2) {
                                            sendHttpProxyRpcPayload('/exa.language_server_pb.LanguageServerService/GetCascadeModelConfigData', new Uint8Array(0), '{}', {}, function() {
                                                emitUpdate('quota_status', { inFlight: false }, true);
                                            });
                                        } else {
                                            emitUpdate('quota_status', { inFlight: false }, true);
                                        }
                                    });
                                } else {
                                    emitUpdate('quota_status', { inFlight: false }, true);
                                }
                            });
                            return started ? 'SENT_HTTP' : 'FAILED';
                        }

                        diag.quotaSummaryStatus = 'no-channel';
                        emitUpdate('diagnostics', {}, true);
                        emitUpdate('quota_status', { inFlight: false }, true);
                        return 'NO_CHANNEL';
                    };

                    const isSyntheticDcResponse = function(rawData) {
                        if (!syntheticReqIds || syntheticReqIds.size === 0) return false;
                        const txt = dcDataToText(rawData);
                        if (!txt || txt.indexOf('990000') === -1) return false;
                        return /"requestId"\s*:\s*"?990000\d+"?/.test(txt);
                    };

                    window.__agyAttachDataChannel = function(dc) {
                        if (!dc) return;
                        if (attachedDcs && attachedDcs.has(dc)) return;
                        if (attachedDcs) attachedDcs.add(dc);
                        if (dc.__agyDcAttached) return;
                        dc.__agyDcAttached = true;
                        trackedDcs.add(dc);
                        countOpenDcs();
                        const origAdd = typeof dc.addEventListener === 'function' ? dc.addEventListener : null;
                        const origRem = typeof dc.removeEventListener === 'function' ? dc.removeEventListener : null;
                        const listenerMap = typeof WeakMap !== 'undefined' ? new WeakMap() : null;

                        if (origAdd) {
                            origAdd.call(dc, 'open', countOpenDcs);
                            origAdd.call(dc, 'close', function() {
                                trackedDcs.delete(dc);
                                countOpenDcs();
                                if ((diag.openDataChannels || 0) === 0) {
                                    respChunks.clear();
                                }
                            });
                            origAdd.call(dc, 'message', function(ev) {
                                const payload = ev && ev.data;
                                if (!payload) return;
                                setTimeout(function() {
                                    try { handleIncomingDcData(payload); } catch (_) {}
                                }, 0);
                            });

                            dc.addEventListener = function(type, fn, opts) {
                                if (type === 'message' && typeof fn === 'function' && listenerMap) {
                                    let wrapped = listenerMap.get(fn);
                                    if (!wrapped) {
                                        wrapped = function(ev) {
                                            try {
                                                if (ev && isSyntheticDcResponse(ev.data)) {
                                                    return;
                                                }
                                            } catch (_) {}
                                            return fn.apply(this, arguments);
                                        };
                                        listenerMap.set(fn, wrapped);
                                    }
                                    return origAdd.call(this, type, wrapped, opts);
                                }
                                return origAdd.apply(this, arguments);
                            };
                            if (origRem) {
                                dc.removeEventListener = function(type, fn, opts) {
                                    if (type === 'message' && listenerMap && listenerMap.has(fn)) {
                                        return origRem.call(this, type, listenerMap.get(fn), opts);
                                    }
                                    return origRem.apply(this, arguments);
                                };
                            }
                        }

                        try {
                            const protoDesc = typeof RTCDataChannel !== 'undefined' && RTCDataChannel.prototype
                                ? Object.getOwnPropertyDescriptor(RTCDataChannel.prototype, 'onmessage')
                                : null;
                            if (protoDesc && protoDesc.set) {
                                let userOnMessage = protoDesc.get ? protoDesc.get.call(dc) : null;
                                const bindUserHandler = function() {
                                    protoDesc.set.call(dc, userOnMessage ? function(ev) {
                                        try {
                                            if (ev && isSyntheticDcResponse(ev.data)) {
                                                return;
                                            }
                                        } catch (_) {}
                                        return userOnMessage.call(this, ev);
                                    } : null);
                                };
                                Object.defineProperty(dc, 'onmessage', {
                                    configurable: true,
                                    get: function() { return userOnMessage; },
                                    set: function(fn) {
                                        userOnMessage = typeof fn === 'function' ? fn : null;
                                        bindUserHandler();
                                    }
                                });
                                if (userOnMessage) bindUserHandler();
                            }
                        } catch (_) {}
                    };

                    // Passive HTTP fetch & XHR hook for direct gRPC-Web / JSPB calls
                    if (!window.__agyHttpUsagePatched && typeof window.fetch === 'function') {
                        window.__agyHttpUsagePatched = true;
                        const origFetch = window.fetch;
                        window.fetch = function(input, init) {
                            const url = typeof input === 'string' ? input : ((input && input.url) || '');
                            const matched = rpcPattern.test(url);
                            const isUnaryProxy = /(?:^|\/)(?:Forward)?ProxyCommand(?:[?#]|$)/i.test(url);
                            const isStreamProxyFetch = /(?:^|\/)(?:Forward)?StreamProxyCommand(?:[?#]|$)/i.test(url);
                            const isAnyProxyFetch = isUnaryProxy || isStreamProxyFetch;
                            const isStream = /Stream(?:AgentStateUpdates|ProxyCommand|CascadeReactiveUpdates)/i.test(url);
                            try {
                                const fBody = init && init.body;
                                if (matched && typeof fBody === 'string' && fBody.length > 0 && fBody.length <= 49152 && fBody.indexOf('SendUserCascadeMessage') !== -1 && fBody.trim().charAt(0) === '[') {
                                    const fArr = JSON.parse(fBody);
                                    if (Array.isArray(fArr) && typeof fArr[1] === 'string' && fArr[1].indexOf('SendUserCascadeMessage') !== -1 && typeof fArr[2] === 'string') {
                                        handleOutgoingSendCascadeMessage(b64ToBytes(fArr[2]), '');
                                    }
                                }
                            } catch (_) {}
                            const p = origFetch.apply(this, arguments);
                            if (matched) {
                                p.then(function(res) {
                                    try {
                                        if (!res || typeof res.clone !== 'function') return;
                                        if (res.status >= 200 && res.status < 300 && isAnyProxyFetch) {
                                            const nowHttp = Date.now();
                                            window.__agyLastHttpRxAt = nowHttp;
                                            notifyRemoteHealthyThrottled(nowHttp);
                                            if (isUnaryProxy) {
                                                lastProxyCommandUrl = url;
                                            }
                                            if (init && init.credentials) {
                                                lastHttpWithCreds = init.credentials !== 'omit';
                                            }
                                            const hdrIn = (init && init.headers) || (input && typeof input === 'object' && input.headers) || null;
                                            if (hdrIn) {
                                                const copied = {};
                                                if (typeof hdrIn.forEach === 'function') {
                                                    hdrIn.forEach(function(v, k) { copied[k] = String(v); });
                                                } else if (Array.isArray(hdrIn)) {
                                                    for (let hi = 0; hi < hdrIn.length; hi++) {
                                                        if (Array.isArray(hdrIn[hi]) && hdrIn[hi].length >= 2) {
                                                            copied[String(hdrIn[hi][0])] = String(hdrIn[hi][1]);
                                                        }
                                                    }
                                                } else if (typeof hdrIn === 'object') {
                                                    const hks = Object.keys(hdrIn);
                                                    for (let hi = 0; hi < hks.length; hi++) {
                                                        copied[hks[hi]] = String(hdrIn[hks[hi]]);
                                                    }
                                                }
                                                if (Object.keys(copied).length > 0 && (isUnaryProxy || Object.keys(lastHttpProxyHeaders).length === 0)) {
                                                    lastHttpProxyHeaders = copied;
                                                }
                                            }
                                        }
                                        if (!isStream) {
                                            const ct = (res.headers && res.headers.get && res.headers.get('content-type')) || '';
                                            res.clone().text().then(function(txt) {
                                                processTelemetryPayload(url, ct, txt, null, res.status);
                                            }).catch(function() {});
                                        }
                                    } catch (_) {}
                                }).catch(function() {});
                            }
                            return p;
                        };
                    }

                    const scanDqaStream = function(xhrState, full, url, ct, statusCode) {
                        if (!full) return;
                        // Stateful scanner over Google Dqa streaming array: [[ [elem], [elem], ... ], status?]
                        let pos = xhrState.scanPos || 0;
                        if (pos === 0) {
                            while (pos < full.length && full.charCodeAt(pos) <= 32) pos++;
                            if (full.slice(pos, pos + 4) === ")]}'") {
                                const nl = full.indexOf('\n', pos);
                                pos = nl !== -1 ? nl + 1 : pos + 4;
                            }
                        }
                        let depth = xhrState.depth || 0;
                        let inStr = xhrState.inStr || false;
                        let esc = xhrState.esc || false;
                        let elemStart = xhrState.elemStart !== undefined ? xhrState.elemStart : -1;

                        while (pos < full.length) {
                            const ch = full.charAt(pos);
                            if (inStr) {
                                if (esc) {
                                    esc = false;
                                } else if (ch === '\\') {
                                    esc = true;
                                } else if (ch === '"') {
                                    inStr = false;
                                }
                            } else {
                                if (ch === '"') {
                                    inStr = true;
                                } else if (ch === '[' || ch === '{') {
                                    if (depth === 2 && ch === '[' && elemStart === -1) {
                                        elemStart = pos;
                                    }
                                    depth++;
                                } else if (ch === ']' || ch === '}') {
                                    depth--;
                                    if (depth === 2 && elemStart !== -1) {
                                        const slice = full.slice(elemStart, pos + 1);
                                        elemStart = -1;
                                        try {
                                            const item = JSON.parse(slice);
                                            if (Array.isArray(item) && typeof item[0] === 'string') {
                                                processProxyPayloadEntry(url, xhrState.innerRpcPath, item[0], item[1], statusCode, xhrState);
                                            }
                                        } catch (_) {}
                                    }
                                }
                            }
                            pos++;
                        }
                        xhrState.scanPos = pos;
                        xhrState.depth = depth;
                        xhrState.inStr = inStr;
                        xhrState.esc = esc;
                        xhrState.elemStart = elemStart;
                    };

                    if (!window.__agyXhrUsagePatched && typeof XMLHttpRequest !== 'undefined' && XMLHttpRequest.prototype) {
                        window.__agyXhrUsagePatched = true;
                        const origOpen = XMLHttpRequest.prototype.open;
                        const origSetHdr = XMLHttpRequest.prototype.setRequestHeader;
                        const origSend = XMLHttpRequest.prototype.send;

                        XMLHttpRequest.prototype.open = function(method, url) {
                            try {
                                this.__agyUrl = String(url || '');
                                this.__agyReqHeaders = {};
                            } catch (_) {}
                            return origOpen.apply(this, arguments);
                        };

                        if (typeof origSetHdr === 'function') {
                            XMLHttpRequest.prototype.setRequestHeader = function(name, value) {
                                try {
                                    if (!this.__agySyntheticQuotaXhr && this.__agyReqHeaders && name) {
                                        this.__agyReqHeaders[String(name)] = String(value);
                                    }
                                } catch (_) {}
                                return origSetHdr.apply(this, arguments);
                            };
                        }

                        XMLHttpRequest.prototype.send = function(reqBody) {
                            try {
                                const url = this.__agyUrl || '';
                                if (!this.__agySyntheticQuotaXhr && rpcPattern.test(url) && !this.__agyUsageHooked) {
                                    this.__agyUsageHooked = true;
                                    const xhr = this;
                                    let innerRpcPath = '';

                                    // Inspect outgoing ProxyCommand JSPB [uuid, rpcPath, payloadB64, headersPairs]
                                    if (typeof reqBody === 'string' && reqBody.trim().charAt(0) === '[') {
                                        try {
                                            const reqArr = JSON.parse(reqBody);
                                            if (Array.isArray(reqArr)) {
                                                if (typeof reqArr[0] === 'string' && reqArr[0]) {
                                                    lastInstanceUuid = reqArr[0];
                                                }
                                                if (typeof reqArr[1] === 'string' && reqArr[1].indexOf('/') !== -1) {
                                                    innerRpcPath = reqArr[1];
                                                    if (innerRpcPath.indexOf('SendUserCascadeMessage') !== -1 &&
                                                        typeof reqArr[2] === 'string' && reqArr[2].length > 0 && reqArr[2].length <= 32768) {
                                                        handleOutgoingSendCascadeMessage(b64ToBytes(reqArr[2]), '');
                                                    }
                                                }
                                                if (reqArr[3]) {
                                                    lastInnerHdrIsArray = Array.isArray(reqArr[3]);
                                                    const rh = extractInnerHeaders(reqArr[3]);
                                                    if (rh['content-type']) lastInnerReqCt = rh['content-type'];
                                                    const kept = {};
                                                    const rKeys = Object.keys(rh);
                                                    for (let i = 0; i < rKeys.length; i++) {
                                                        const k = rKeys[i];
                                                        if (k === 'content-length' || k === 'host' || k === 'authorization' || k.charAt(0) === ':') {
                                                            continue;
                                                        }
                                                        kept[k] = rh[k];
                                                    }
                                                    if (Object.keys(kept).length > 0) {
                                                        const kCt = String(kept['content-type'] || '').toLowerCase();
                                                        if (!lastInnerReqHeaders || kCt.indexOf('grpc-web') !== -1 || kCt.indexOf('proto') !== -1) {
                                                            lastInnerReqHeaders = kept;
                                                        }
                                                    }
                                                }
                                            }
                                        } catch (_) {}
                                    }

                                    const isStreamProxy = url.indexOf('StreamProxyCommand') !== -1 || url.indexOf('ForwardStreamProxyCommand') !== -1;
                                    const isUnaryProxy = /(?:^|\/)(?:Forward)?ProxyCommand(?:[?#]|$)/i.test(url);
                                    const isAnyProxy = isUnaryProxy || isStreamProxy;
                                    if (isStreamProxy) {
                                        window.__agyActiveHttpStreams = (window.__agyActiveHttpStreams || 0) + 1;
                                        xhr.addEventListener('loadend', function() {
                                            window.__agyActiveHttpStreams = Math.max(0, (window.__agyActiveHttpStreams || 1) - 1);
                                        });
                                    }
                                    const xhrState = {
                                        innerRpcPath: innerRpcPath,
                                        scanPos: 0,
                                        depth: 0,
                                        inStr: false,
                                        esc: false,
                                        elemStart: -1,
                                        grpcBuf: new Uint8Array(0),
                                        grpcSize: 0,
                                        oversized: false,
                                        progressTimer: null
                                    };

                                    let capturedHdrs = false;
                                    const captureReqHeadersOnSuccess = function() {
                                        if (isAnyProxy && xhr.status >= 200 && xhr.status < 300) {
                                            const nowHttp = Date.now();
                                            window.__agyLastHttpRxAt = nowHttp;
                                            notifyRemoteHealthyThrottled(nowHttp);
                                        }
                                        if (capturedHdrs) return;
                                        if (xhr.status >= 200 && xhr.status < 300 && xhr.__agyReqHeaders) {
                                            capturedHdrs = true;
                                            if (isAnyProxy) {
                                                if (isUnaryProxy) {
                                                    lastProxyCommandUrl = url;
                                                }
                                                const copied = {};
                                                const hk = Object.keys(xhr.__agyReqHeaders);
                                                for (let i = 0; i < hk.length; i++) {
                                                    const k = hk[i];
                                                    copied[k] = xhr.__agyReqHeaders[k];
                                                }
                                                if (Object.keys(copied).length > 0 && (isUnaryProxy || Object.keys(lastHttpProxyHeaders).length === 0)) {
                                                    lastHttpProxyHeaders = copied;
                                                }
                                                lastHttpWithCreds = !!xhr.withCredentials;
                                            }
                                            maybeScheduleInitialQuota();
                                        }
                                    };

                                    const handleProgressOrLoad = function(isDone) {
                                        try {
                                            if (xhrState.oversized) return;
                                            if (xhr.responseType && xhr.responseType !== '' && xhr.responseType !== 'text') return;
                                            if (isAnyProxy && xhr.status >= 200 && xhr.status < 300) {
                                                const nowHttp = Date.now();
                                                window.__agyLastHttpRxAt = nowHttp;
                                                notifyRemoteHealthyThrottled(nowHttp);
                                            }
                                            const full = xhr.responseText || '';
                                            if (!full) return;
                                            if (full.length > 32 * 1024 * 1024) {
                                                xhrState.oversized = true;
                                                return;
                                            }
                                            const ct = xhr.getResponseHeader ? (xhr.getResponseHeader('content-type') || '') : '';
                                            if (isStreamProxy || full.trim().indexOf('[[') === 0) {
                                                scanDqaStream(xhrState, full, url, ct, xhr.status || 200);
                                            } else if (isDone) {
                                                processTelemetryPayload(url, ct, full, null, xhr.status || 200, innerRpcPath);
                                            }
                                        } catch (_) {}
                                    };

                                    xhr.addEventListener('readystatechange', function() {
                                        if (xhr.readyState >= 2) captureReqHeadersOnSuccess();
                                    });
                                    xhr.addEventListener('progress', function() {
                                        if (!isStreamProxy || xhrState.oversized) return;
                                        if (isAnyProxy && xhr.status >= 200 && xhr.status < 300) {
                                            const nowHttp = Date.now();
                                            window.__agyLastHttpRxAt = nowHttp;
                                            notifyRemoteHealthyThrottled(nowHttp);
                                        }
                                        if (!xhrState.progressTimer) {
                                            xhrState.progressTimer = setTimeout(function() {
                                                xhrState.progressTimer = null;
                                                handleProgressOrLoad(false);
                                            }, 500);
                                        }
                                    });
                                    xhr.addEventListener('load', function() {
                                        try {
                                            if (xhrState.progressTimer) {
                                                clearTimeout(xhrState.progressTimer);
                                                xhrState.progressTimer = null;
                                            }
                                            captureReqHeadersOnSuccess();
                                            const ct = xhr.getResponseHeader ? (xhr.getResponseHeader('content-type') || '') : '';
                                            if (xhr.responseType === 'arraybuffer' && xhr.response) {
                                                processTelemetryPayload(url, ct, '', new Uint8Array(xhr.response), xhr.status || 200, innerRpcPath);
                                            } else {
                                                handleProgressOrLoad(true);
                                            }
                                        } catch (_) {}
                                    });
                                }
                            } catch (_) {}
                            return origSend.apply(this, arguments);
                        };
                    }

                    // Hook route checks so we track active conversationId cleanly
                    const prevRouteCb = window.__agyOnSpaRouteChange;
                    window.__agyOnSpaRouteChange = function(kind) {
                        if (typeof prevRouteCb === 'function') {
                            try { prevRouteCb(kind); } catch (_) {}
                        }
                        emitCurrentRoute();
                    };
                    setInterval(emitCurrentRoute, 2000);
                    if (document.readyState === 'loading') {
                        document.addEventListener('DOMContentLoaded', emitCurrentRoute);
                    } else {
                        emitCurrentRoute();
                    }
                }
            } catch (_) {}
        })();
    """.trimIndent()

    fun buildScrollRecoveryScript(reason: String): String {
        return """
            (function() {
                try {
                    if (typeof window.__agyRecoverScroll === 'function') {
                        return window.__agyRecoverScroll(${JSONObject.quote(reason)}, 0);
                    }
                } catch (_) {}
                return -1;
            })();
        """.trimIndent()
    }

    fun buildCheckDisconnectedOverlayScript(): String {
        return """
            (function() {
                try {
                    var kind = typeof window.__agyGetDisconnectOverlayKind === 'function'
                        ? window.__agyGetDisconnectOverlayKind()
                        : ((typeof window.__agyIsDisconnectedOverlayVisible === 'function' && window.__agyIsDisconnectedOverlayVisible()) ? 'CARD' : 'NONE');
                    if (kind === 'NONE') return 'CLEAR';
                    var typing = typeof window.__agyIsUserTyping === 'function'
                        ? window.__agyIsUserTyping()
                        : false;
                    return typing ? (kind + '_TYPING') : kind;
                } catch (_) {
                    return 'CLEAR';
                }
            })();
        """.trimIndent()
    }

    fun buildCheckSessionHealthScript(): String {
        return """
            (function() {
                try {
                    if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) {
                        return 'NOT_REMOTE';
                    }
                    if (typeof performance !== 'undefined' && performance.now() < 8000) {
                        return 'TOO_EARLY';
                    }
                    var nowTs = Date.now();
                    var typing = typeof window.__agyIsUserTyping === 'function'
                        ? window.__agyIsUserTyping()
                        : false;
                    var kind = typeof window.__agyGetDisconnectOverlayKind === 'function'
                        ? window.__agyGetDisconnectOverlayKind()
                        : 'NONE';
                    if (kind === 'CARD') {
                        if (typing) return 'TYPING';
                        var cardAge = window.__agyCardVisibleSince ? (nowTs - window.__agyCardVisibleSince) : 0;
                        return cardAge >= 1200 ? 'CARD_READY' : 'CARD_WAIT';
                    }
                    if (kind === 'BOOTING_UI') {
                        return 'BOOTING';
                    }
                    if (kind === 'TOAST') {
                        if (typing) return 'TYPING';
                        var toastSince = window.__agyToastVisibleSince || nowTs;
                        var rxAfterToast = (window.__agyLastDcRxAt && window.__agyLastDcRxAt > toastSince) ||
                            (window.__agyLastHttpRxAt && window.__agyLastHttpRxAt > toastSince);
                        if (!rxAfterToast && (nowTs - toastSince) >= 14000) {
                            return 'TOAST_STUCK';
                        }
                        return 'TOAST_WAIT';
                    }
                    if (typeof window.__agyOldestIceDropMs === 'function') {
                        var iceDropMs = window.__agyOldestIceDropMs();
                        if (iceDropMs >= 7500) {
                            return typing ? 'TYPING' : 'ICE_STUCK';
                        }
                    }
                    if (!window.__agyWsPatched || !window.__agyRtcPatched) {
                        return 'HEALTHY';
                    }
                    var openWs = 0;
                    if (window.__agySockets) {
                        window.__agySockets.forEach(function(ws) {
                            if (ws && (ws.readyState === 0 || ws.readyState === 1)) openWs++;
                        });
                    }
                    var openEs = 0;
                    if (window.__agyEventSources) {
                        window.__agyEventSources.forEach(function(es) {
                            if (es && (es.readyState === 0 || es.readyState === 1)) openEs++;
                        });
                    }
                    var activeRtc = 0;
                    if (window.__agyPeerConnections) {
                        window.__agyPeerConnections.forEach(function(pc) {
                            if (pc && (pc.connectionState === 'connected' ||
                                pc.connectionState === 'connecting' ||
                                pc.connectionState === 'new') &&
                                pc.iceConnectionState !== 'disconnected' &&
                                pc.iceConnectionState !== 'failed' &&
                                pc.iceConnectionState !== 'closed') {
                                activeRtc++;
                            }
                        });
                    }
                    var recentDcRx = !!(window.__agyLastDcRxAt && (nowTs - window.__agyLastDcRxAt) < 15000);
                    var recentHttpRx = !!(window.__agyLastHttpRxAt && (nowTs - window.__agyLastHttpRxAt) < 25000);
                    var activeHttpStreams = Number(window.__agyActiveHttpStreams || 0);
                    if (openWs === 0 && openEs === 0 && activeRtc === 0 && !recentDcRx && !recentHttpRx && activeHttpStreams <= 0) {
                        return typing ? 'TYPING' : 'DEAD_SESSION';
                    }
                    var readyStatus = typeof window.__agyCheckRemoteWorkspaceReady === 'function'
                        ? window.__agyCheckRemoteWorkspaceReady()
                        : 'READY';
                    var rtcDataChannelWedged = typeof performance !== 'undefined' &&
                        performance.now() >= 15000 &&
                        activeRtc > 0 &&
                        Number(window.__agyOpenDcCount || 0) === 0 &&
                        !recentDcRx &&
                        !recentHttpRx &&
                        activeHttpStreams <= 0 &&
                        readyStatus !== 'READY';
                    if (rtcDataChannelWedged) {
                        return typing ? 'TYPING' : 'DEAD_SESSION';
                    }
                    if (readyStatus !== 'READY') {
                        return 'BOOTING';
                    }
                    return 'HEALTHY';
                } catch (_) {
                    return 'ERROR';
                }
            })();
        """.trimIndent()
    }

    fun buildProbeRemoteAfterHandoverScript(timeoutMs: Long = 2600L): String {
        return """
            (function() {
                try {
                    if (typeof window.__agyProbeRemoteAfterHandover === 'function') {
                        return window.__agyProbeRemoteAfterHandover($timeoutMs);
                    }
                    return 'UNREADY';
                } catch (_) {
                    return 'ERROR';
                }
            })();
        """.trimIndent()
    }

    fun buildCheckDeadRemoteSessionScript(): String {
        return """
            (function() {
                try {
                    if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) {
                        return 'NOT_REMOTE';
                    }
                    if (typeof performance !== 'undefined' && performance.now() < 10000) {
                        return 'TOO_EARLY';
                    }
                    if (!window.__agyWsPatched || !window.__agyRtcPatched) {
                        return 'UNPATCHED';
                    }
                    var openWs = 0;
                    if (window.__agySockets) {
                        window.__agySockets.forEach(function(ws) {
                            if (ws && (ws.readyState === 0 || ws.readyState === 1)) {
                                openWs++;
                            }
                        });
                    }
                    var openEs = 0;
                    if (window.__agyEventSources) {
                        window.__agyEventSources.forEach(function(es) {
                            if (es && (es.readyState === 0 || es.readyState === 1)) {
                                openEs++;
                            }
                        });
                    }
                    var activeRtc = 0;
                    if (window.__agyPeerConnections) {
                        window.__agyPeerConnections.forEach(function(pc) {
                            if (pc && (pc.connectionState === 'connected' ||
                                pc.connectionState === 'connecting' ||
                                pc.connectionState === 'new') &&
                                pc.iceConnectionState !== 'disconnected' &&
                                pc.iceConnectionState !== 'failed' &&
                                pc.iceConnectionState !== 'closed') {
                                activeRtc++;
                            }
                        });
                    }
                    var nowDeadChk = Date.now();
                    var recentDcRx = !!(window.__agyLastDcRxAt && (nowDeadChk - window.__agyLastDcRxAt) < 15000);
                    var recentHttpRx = !!(window.__agyLastHttpRxAt && (nowDeadChk - window.__agyLastHttpRxAt) < 25000);
                    var activeHttpStreams = Number(window.__agyActiveHttpStreams || 0);
                    if (openWs === 0 && openEs === 0 && activeRtc === 0 && !recentDcRx && !recentHttpRx && activeHttpStreams <= 0) {
                        var typing = typeof window.__agyIsUserTyping === 'function'
                            ? window.__agyIsUserTyping()
                            : false;
                        return typing ? 'DEAD_TYPING' : 'DEAD_SESSION';
                    }
                    return 'ALIVE';
                } catch (_) {
                    return 'ERROR';
                }
            })();
        """.trimIndent()
    }

    fun buildFastReconnectScript(
        idleMs: Long,
        networkChanged: Boolean,
        force: Boolean = false
    ): String {
        return """
            (function() {
                try {
                    const idleMs = $idleMs;
                    const networkChanged = $networkChanged;
                    const force = $force;

                    // 1. Wake Chromium HTTP/2 & QUIC socket pool immediately
                    try {
                        fetch(window.location.origin + '/favicon.ico?_wakeup=' + Date.now(), {
                            method: 'HEAD',
                            mode: 'no-cors',
                            cache: 'no-store'
                        }).catch(function() {});
                    } catch (_) {}

                    // 2. Only recycle genuinely stale OPEN sockets after an actual handover or manual force (never kill CONNECTING handshakes or healthy idle Wi-Fi links)
                    let recycledAny = false;
                    if (window.__agySockets && window.__agySockets.size > 0) {
                        const now = Date.now();
                        window.__agySockets.forEach(function(ws) {
                            try {
                                const rxAge = now - (ws.__agyLastRx || 0);
                                const isStaleOpen = ws.readyState === 1 && (
                                    (force && rxAge > 10000) ||
                                    (networkChanged && rxAge > 40000)
                                );
                                if (isStaleOpen) {
                                    recycledAny = true;
                                    ws.close(4000, 'android_fast_reconnect');
                                }
                            } catch (_) {}
                        });
                    }

                    if (window.__agyPeerConnections && window.__agyPeerConnections.size > 0) {
                        window.__agyPeerConnections.forEach(function(pc) {
                            try {
                                const broken = pc.connectionState === 'disconnected' ||
                                    pc.connectionState === 'failed' ||
                                    pc.iceConnectionState === 'disconnected' ||
                                    pc.iceConnectionState === 'failed';
                                const isHealthy = pc.connectionState === 'connected' &&
                                    (pc.iceConnectionState === 'connected' || pc.iceConnectionState === 'completed');
                                if (broken || ((force || networkChanged) && !isHealthy)) {
                                    if (typeof pc.restartIce === 'function') {
                                        pc.restartIce();
                                    }
                                    recycledAny = true;
                                }
                            } catch (_) {}
                        });
                    }

                    // 3. Only notify web client with synthetic wake events after an actual network handover, force, or socket recycle
                    if (force || networkChanged || recycledAny) {
                        try {
                            window.dispatchEvent(new Event('online'));
                            window.dispatchEvent(new Event('focus'));
                            document.dispatchEvent(new Event('visibilitychange'));
                        } catch (_) {}
                    }

                    // 4. Auto-click Reconnect/Retry buttons, or Remote Control refresh icon if hosts show Offline
                    const clickReconnectButtons = function() {
                        try {
                            const btns = Array.from(document.querySelectorAll('button, [role="button"]'));
                            for (let i = 0; i < btns.length; i++) {
                                const btn = btns[i];
                                if (btn.disabled || btn.id === 'agy-native-fs-btn' || btn.id === 'agy-native-usage-pill') continue;
                                const rect = btn.getBoundingClientRect();
                                if (rect.width <= 0 || rect.height <= 0) continue;
                                const text = ((btn.innerText || '') + ' ' + (btn.getAttribute('aria-label') || '') + ' ' + (btn.title || '')).trim().toLowerCase();
                                if (text === 'reconnect' ||
                                    text === 'retry' ||
                                    text === 'try again' ||
                                    text.indexOf('reconnect now') !== -1 ||
                                    (text.indexOf('reconnect') !== -1 && text.length < 24)) {
                                    btn.click();
                                }
                            }

                            // If on Remote Control list (never inside /r/ chats) and showing Offline hosts, click the list refresh icon
                            if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) {
                                const bodyText = (document.body && document.body.innerText ? document.body.innerText : '').toLowerCase();
                                if (bodyText.indexOf('remote control') !== -1 && bodyText.indexOf('offline') !== -1) {
                                    let headingRect = null;
                                    const headings = Array.from(document.querySelectorAll('h1, h2, h3, div, span'));
                                    for (let h = 0; h < headings.length; h++) {
                                        const t = (headings[h].innerText || '').trim().toLowerCase();
                                        if (t === 'remote control' || t === 'remote control instances' || t.indexOf('remote control instance') === 0) {
                                            const hr = headings[h].getBoundingClientRect();
                                            if (hr.width > 60 && hr.height > 12 && hr.top > 16 && hr.top < 320) {
                                                headingRect = hr;
                                                break;
                                            }
                                        }
                                    }
                                    if (headingRect) {
                                        for (let i = 0; i < btns.length; i++) {
                                            const btn = btns[i];
                                            if (btn.disabled || btn.id === 'agy-native-fs-btn' || btn.id === 'agy-native-usage-pill') continue;
                                            const r = btn.getBoundingClientRect();
                                            if (r.width >= 16 && r.width <= 56 && r.height >= 16 && r.height <= 56 &&
                                                Math.abs((r.top + r.height / 2) - (headingRect.top + headingRect.height / 2)) < 36 &&
                                                r.left > headingRect.right) {
                                                btn.click();
                                                break;
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (_) {}
                    };

                    clickReconnectButtons();
                    setTimeout(clickReconnectButtons, 250);
                    setTimeout(clickReconnectButtons, 700);
                    setTimeout(clickReconnectButtons, 1600);
                } catch (_) {}
            })();
        """.trimIndent()
    }

    fun buildCheckRemoteReadyOrCardScript(): String {
        return """
            (function() {
                try {
                    if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) return 'NOT_REMOTE';
                    if (typeof window.__agyCheckRemoteWorkspaceReady === 'function') {
                        return window.__agyCheckRemoteWorkspaceReady();
                    }
                    return 'BOOTING';
                } catch (_) {
                    return 'BOOTING';
                }
            })();
        """.trimIndent()
    }

    fun buildHostPickerOfflineCheckAndRefreshScript(
        clickRefresh: Boolean,
        autoSelectOnline: Boolean = true,
        savedRemoteUrl: String? = null
    ): String {
        val fallbackBaseId = extractRemoteBaseInstanceId(savedRemoteUrl)
        val fallbackTargetP = extractRemoteTargetP(savedRemoteUrl)
        val safeSavedRemote = if (isRemoteInstanceUrl(savedRemoteUrl)) savedRemoteUrl!!.trim() else ""
        return """
            (function() {
                try {
                    const path = (window.location && window.location.pathname) ? window.location.pathname : '/';
                    if (/^\/r\/[^/?#]+/.test(path)) return 'NOT_HOST_PICKER';
                    const collectDeepTextAndAuth = function() {
                        const chunks = [];
                        let hasAuthInput = false;
                        const root = document.body || document.documentElement;
                        if (!root) return { text: '', hasAuthInput: false };
                        const stack = [root];
                        const seen = new Set();
                        let steps = 0;
                        while (stack.length > 0 && steps < 3500) {
                            const node = stack.pop();
                            if (!node || seen.has(node)) continue;
                            seen.add(node);
                            steps++;
                            if (node.nodeType === 1) {
                                const tag = (node.tagName || '').toUpperCase();
                                if (tag === 'INPUT') {
                                    const t = (node.type || '').toLowerCase();
                                    if (t === 'email' || t === 'password') hasAuthInput = true;
                                }
                                const ch = node.children;
                                const chLen = ch ? ch.length : 0;
                                if (!node.shadowRoot && chLen === 0 && tag !== 'SCRIPT' && tag !== 'STYLE') {
                                    const txt = (node.textContent || '').trim();
                                    if (txt) chunks.push(txt);
                                }
                                if (node.shadowRoot) {
                                    const sc = node.shadowRoot.children;
                                    for (let i = sc.length - 1; i >= 0; i--) stack.push(sc[i]);
                                }
                                if (ch) {
                                    for (let i = chLen - 1; i >= 0; i--) stack.push(ch[i]);
                                }
                            }
                        }
                        return { text: chunks.join(' ').toLowerCase(), hasAuthInput: hasAuthInput };
                    };
                    const deep = collectDeepTextAndAuth();
                    const bodyText = ((document.body && document.body.innerText ? document.body.innerText : '') + ' ' + deep.text).toLowerCase();
                    if (bodyText.indexOf('remote control') === -1) {
                        const isAuthPath = /^\/(?:login|signin|auth)\b/i.test(path);
                        const hasSignInPrompt = deep.hasAuthInput ||
                            bodyText.indexOf('sign in with google') !== -1 ||
                            bodyText.indexOf('choose an account') !== -1 ||
                            (isAuthPath && bodyText.indexOf('sign in') !== -1);
                        if (hasSignInPrompt) {
                            return 'AUTH_REQUIRED';
                        }
                        const isKnownHostPickerRoute = path === '/' ||
                            path.indexOf('/remote') === 0 ||
                            path.indexOf('/view/remote') === 0;
                        if (isKnownHostPickerRoute || document.readyState !== 'complete') {
                            return 'LOADING';
                        }
                        return bodyText.trim().length > 40 ? 'AUTH_REQUIRED' : 'LOADING';
                    }
                    const hasOnline = /\bonline\b/.test(bodyText);
                    const hasOffline = /\boffline\b/.test(bodyText);
                    const fallbackBaseId = ${JSONObject.quote(fallbackBaseId)};
                    const fallbackTargetP = ${JSONObject.quote(fallbackTargetP)};
                    const fallbackSavedRemote = ${JSONObject.quote(safeSavedRemote)};
                    let targetHostStillOffline = false;
                    if (hasOnline && $autoSelectOnline) {
                        try {
                            let rec = null;
                            const recRaw = window.sessionStorage && window.sessionStorage.getItem('__agyRecoverChat');
                            if (recRaw) {
                                const parsed = JSON.parse(recRaw);
                                if (parsed && parsed.expiresAt && Date.now() <= parsed.expiresAt) {
                                    rec = parsed;
                                } else if (window.sessionStorage) {
                                    window.sessionStorage.removeItem('__agyRecoverChat');
                                }
                            }
                            const baseId = String((rec && rec.baseInstanceId) || fallbackBaseId || '').toLowerCase();
                            const targetP = String((rec && rec.targetP) || fallbackTargetP || '').replace(/^\/+/, '');
                            let instPath = String((rec && rec.instancePath) || '');
                            if (!instPath && fallbackSavedRemote) {
                                try { instPath = new URL(fallbackSavedRemote).pathname || ''; } catch (_) {}
                            }
                            const persistRecoveryTarget = function() {
                                if (!window.sessionStorage) return;
                                try {
                                    window.sessionStorage.setItem('__agyRecoverChat', JSON.stringify({
                                        targetP: targetP,
                                        instancePath: instPath,
                                        baseInstanceId: baseId,
                                        expiresAt: Date.now() + 600000,
                                        clickedHost: true
                                    }));
                                } catch (_) {}
                            };
                            const isDeleteControl = function(el) {
                                if (!el) return false;
                                if (el.classList && el.classList.contains('btn-delete-inst')) return true;
                                const aria = ((el.getAttribute && (el.getAttribute('aria-label') || el.title)) || '').toLowerCase();
                                return aria.indexOf('delete') !== -1 || aria.indexOf('remove') !== -1;
                            };
                            const allCards = Array.from(document.querySelectorAll(
                                '.instances-stack a, .instances-stack button, .instances-stack [role="button"], a[href*="/r/"], button, [role="button"], [tabindex="0"], div, li'
                            )).filter(function(el) {
                                if (!el || el.disabled || el.id === 'agy-native-fs-btn' || el.id === 'agy-native-usage-pill') return false;
                                if (isDeleteControl(el)) return false;
                                const r = el.getBoundingClientRect();
                                return r.width >= 140 && r.height >= 40 && r.height <= 190;
                            });
                            const clickCardSafely = function(cardEl) {
                                persistRecoveryTarget();
                                const innerLink = cardEl.querySelector && cardEl.querySelector('a[href*="/r/"]');
                                if (innerLink && !isDeleteControl(innerLink)) {
                                    innerLink.click();
                                    return;
                                }
                                cardEl.click();
                            };
                            if (baseId) {
                                const matching = allCards.filter(function(el) {
                                    const href = String((el.getAttribute && el.getAttribute('href')) || '').toLowerCase();
                                    return href.indexOf(baseId) !== -1;
                                });
                                if (matching.length > 0) {
                                    const onlineMatch = matching.find(function(el) {
                                        const t = ((el.innerText || '') + ' ' + ((el.parentElement && el.parentElement.innerText) || '')).toLowerCase();
                                        return !/\boffline\b/.test(t);
                                    });
                                    if (onlineMatch) {
                                        clickCardSafely(onlineMatch);
                                        return 'ONLINE_AUTO_SELECTED';
                                    }
                                    targetHostStillOffline = true;
                                }
                            }
                            if (!targetHostStillOffline) {
                                const onlineCards = allCards.filter(function(el) {
                                    const t = (el.innerText || '').toLowerCase();
                                    return /\bonline\b/.test(t) && !/\boffline\b/.test(t) && t.indexOf('remote control') === -1;
                                });
                                const innermostOnline = onlineCards.filter(function(el) {
                                    return !onlineCards.some(function(other) {
                                        return other !== el && el.contains(other);
                                    });
                                });
                                if (innermostOnline.length === 1) {
                                    clickCardSafely(innermostOnline[0]);
                                    return 'ONLINE_AUTO_SELECTED';
                                }
                                if (fallbackSavedRemote) {
                                    persistRecoveryTarget();
                                    window.location.replace(fallbackSavedRemote);
                                    return 'ONLINE_AUTO_SELECTED';
                                }
                                if (!hasOffline && instPath && /^\/r\/[^/?#]+/.test(instPath)) {
                                    persistRecoveryTarget();
                                    const dest = instPath + (targetP ? ('?p=' + encodeURIComponent(targetP)) : '');
                                    window.location.replace(dest);
                                    return 'ONLINE_AUTO_SELECTED';
                                }
                            }
                        } catch (_) {}
                        if (!targetHostStillOffline) {
                            return 'ONLINE';
                        }
                    }
                    if (hasOnline && !$autoSelectOnline) {
                        return 'ONLINE';
                    }
                    if (!hasOffline) return 'LOADING';
                    if (!$clickRefresh) return 'STILL_OFFLINE';

                    try {
                        window.dispatchEvent(new Event('online'));
                        window.dispatchEvent(new Event('focus'));
                        document.dispatchEvent(new Event('visibilitychange'));
                    } catch (_) {}

                    let clicked = false;
                    const btns = Array.from(document.querySelectorAll('button, [role="button"]'));
                    let headingRect = null;
                    const headings = Array.from(document.querySelectorAll('h1, h2, h3, div, span'));
                    for (let h = 0; h < headings.length; h++) {
                        const t = (headings[h].innerText || '').trim().toLowerCase();
                        if (t === 'remote control' || t === 'remote control instances' || t.indexOf('remote control instance') === 0) {
                            const hr = headings[h].getBoundingClientRect();
                            if (hr.width > 60 && hr.height > 12 && hr.top > 16 && hr.top < 320) {
                                headingRect = hr;
                                break;
                            }
                        }
                    }
                    if (headingRect) {
                        for (let i = 0; i < btns.length; i++) {
                            const btn = btns[i];
                            if (btn.disabled || btn.id === 'agy-native-fs-btn' || btn.id === 'agy-native-usage-pill') continue;
                            const r = btn.getBoundingClientRect();
                            if (r.width >= 16 && r.width <= 56 && r.height >= 16 && r.height <= 56 &&
                                Math.abs((r.top + r.height / 2) - (headingRect.top + headingRect.height / 2)) < 36 &&
                                r.left > headingRect.right) {
                                btn.click();
                                clicked = true;
                                break;
                            }
                        }
                    }
                    if (!clicked) {
                        for (let i = 0; i < btns.length; i++) {
                            const btn = btns[i];
                            if (btn.disabled || btn.id === 'agy-native-fs-btn' || btn.id === 'agy-native-usage-pill') continue;
                            const r = btn.getBoundingClientRect();
                            if (r.width <= 0 || r.height <= 0) continue;
                            const label = ((btn.innerText || '') + ' ' + (btn.getAttribute('aria-label') || '') + ' ' + (btn.title || '')).trim().toLowerCase();
                            if (label.indexOf('refresh') !== -1 || label.indexOf('reload') !== -1 || label.indexOf('retry') !== -1) {
                                btn.click();
                                clicked = true;
                                break;
                            }
                        }
                    }
                    return clicked ? 'OFFLINE_REFRESHED' : 'OFFLINE_NO_BTN';
                } catch (_) {
                    return 'ERROR';
                }
            })();
        """.trimIndent()
    }

    fun buildPrepareDirectRemoteReloadScript(): String {
        return """
            (function() {
                try {
                    const params = new URLSearchParams(window.location.search || '');
                    const targetP = (params.get('p') || '').replace(/^\/+/, '');
                    const instPath = window.location.pathname || '';
                    const mInst = /^\/r\/([^/?#]+)/.exec(instPath);
                    const rawInstId = mInst ? mInst[1] : '';
                    const baseInstId = rawInstId.replace(/-v\d+$/i, '');
                    if (rawInstId) {
                        try {
                            window.sessionStorage.setItem('__agyRecoverChat', JSON.stringify({
                                targetP: targetP,
                                instancePath: instPath,
                                baseInstanceId: baseInstId,
                                expiresAt: Date.now() + 600000,
                                clickedHost: false
                            }));
                        } catch (_) {}
                    }
                    if (window.__agyRtcDropTimer) {
                        clearTimeout(window.__agyRtcDropTimer);
                        window.__agyRtcDropTimer = null;
                    }
                    if (window.__agyPeerConnections) {
                        window.__agyPeerConnections.forEach(function(pc) {
                            try {
                                if (pc && typeof pc.close === 'function' && pc.connectionState !== 'closed') {
                                    pc.close();
                                }
                            } catch (_) {}
                        });
                        window.__agyPeerConnections.clear();
                    }
                    return 'PREPARED';
                } catch (_) {
                    return 'ERROR';
                }
            })();
        """.trimIndent()
    }

    fun buildPromptInjectionScript(
        textToInsert: String,
        autoSend: Boolean,
        commandId: String = "pr_${System.currentTimeMillis()}"
    ): String {
        return """
            (function() {
                try {
                    const text = ${JSONObject.quote(textToInsert)};
                    const autoSend = $autoSend;
                    const cmdId = ${JSONObject.quote(commandId)};

                    const isSearchLike = function(el) {
                        if (!el || el.nodeType !== 1) return false;
                        if (el.tagName === 'INPUT' && String(el.type || '').toLowerCase() === 'search') return true;
                        const hint = (
                            (el.getAttribute && (el.getAttribute('placeholder') || el.getAttribute('aria-placeholder') || el.getAttribute('aria-label'))) || ''
                        ).toLowerCase();
                        return hint.indexOf('search') !== -1 || hint.indexOf('搜索') !== -1 ||
                            hint.indexOf('filter') !== -1 || hint.indexOf('筛选') !== -1;
                    };

                    const queryDeep = function(rootDoc, selector) {
                        const out = [];
                        const visitedDocs = new Set();
                        const walkRoot = function(root) {
                            if (!root) return;
                            const stack = [root];
                            let steps = 0;
                            while (stack.length > 0 && steps < 4000) {
                                const node = stack.pop();
                                steps++;
                                if (!node) continue;
                                if (node.nodeType === 1) {
                                    try {
                                        if (node.matches && node.matches(selector)) out.push(node);
                                    } catch (_) {}
                                    if (node.tagName === 'IFRAME') {
                                        try {
                                            const idoc = node.contentDocument;
                                            if (idoc && !visitedDocs.has(idoc)) {
                                                visitedDocs.add(idoc);
                                                if (idoc.body) stack.push(idoc.body);
                                                else if (idoc.documentElement) stack.push(idoc.documentElement);
                                            }
                                        } catch (_) {}
                                    }
                                    if (node.shadowRoot) {
                                        const sc = node.shadowRoot.children;
                                        for (let i = sc.length - 1; i >= 0; i--) stack.push(sc[i]);
                                    }
                                }
                                const ch = node.children;
                                if (ch) {
                                    for (let i = ch.length - 1; i >= 0; i--) stack.push(ch[i]);
                                }
                            }
                        };
                        visitedDocs.add(rootDoc);
                        walkRoot(rootDoc.body || rootDoc.documentElement);
                        return out;
                    };

                    const getDeepActive = function(doc) {
                        let active = doc ? doc.activeElement : null;
                        let guard = 0;
                        while (active && guard < 10) {
                            guard++;
                            if (active.shadowRoot && active.shadowRoot.activeElement) {
                                active = active.shadowRoot.activeElement;
                                continue;
                            }
                            if (active.tagName === 'IFRAME') {
                                try {
                                    if (active.contentDocument && active.contentDocument.activeElement) {
                                        active = active.contentDocument.activeElement;
                                        continue;
                                    }
                                } catch (_) {}
                            }
                            break;
                        }
                        return active;
                    };

                    const isEditable = function(el) {
                        if (!el) return false;
                        const ce = el.getAttribute ? el.getAttribute('contenteditable') : null;
                        return el.tagName === 'TEXTAREA' ||
                            (el.tagName === 'INPUT' && (el.type === 'text' || el.type === 'search' || !el.type)) ||
                            el.isContentEditable ||
                            ce === 'true' || ce === '' || ce === 'plaintext-only' ||
                            (el.getAttribute && el.getAttribute('role') === 'textbox');
                    };

                    let target = getDeepActive(document);
                    if (!isEditable(target) || isSearchLike(target)) {
                        const candidates = queryDeep(
                            document,
                            'textarea, [contenteditable="true"], [contenteditable=""], [contenteditable="plaintext-only"], [role="textbox"], input[type="text"]'
                        ).filter(function(el) {
                            if (isSearchLike(el)) return false;
                            const rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                            return rect && rect.width > 80 && rect.height > 16;
                        });
                        candidates.sort(function(a, b) {
                            return b.getBoundingClientRect().bottom - a.getBoundingClientRect().bottom;
                        });
                        target = candidates[0] || null;
                    }

                    if (autoSend && /^\/?compact$/i.test(String(text || '').trim())) {
                        window.__agyCompactingUntil = Date.now() + 20000;
                        try { if (window.top) window.top.__agyCompactingUntil = window.__agyCompactingUntil; } catch (_) {}
                    }

                    if (!target) {
                        const cmd = { id: cmdId, text: text, autoSend: autoSend, requireIdleEmpty: false };
                        let relayed = 0;
                        for (let i = 0; i < window.frames.length; i++) {
                            try { window.frames[i].postMessage({ __agyPromptCmd: cmd }, '*'); relayed++; } catch (_) {}
                        }
                        return relayed > 0 ? ("RELAYED:" + cmdId) : "NO_COMPOSER_FOUND";
                    }

                    if (typeof window.__agyRunPromptCommand === 'function') {
                        const directRes = window.__agyRunPromptCommand(
                            { id: cmdId, text: text, autoSend: autoSend, requireIdleEmpty: false },
                            function(status) {
                                try {
                                    if (window.AntigravityBridge && window.AntigravityBridge.onPromptCmdResult) {
                                        window.AntigravityBridge.onPromptCmdResult(cmdId, String(status || ''));
                                    }
                                } catch (_) {}
                            },
                            target
                        );
                        return directRes ? ("RELAYED:" + cmdId) : "NO_COMPOSER_FOUND";
                    }

                    const doc = target.ownerDocument || document;
                    const win = doc.defaultView || window;
                    const getTxt = function(el) {
                        const rv = (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT')
                            ? (el.value || '')
                            : (el.innerText || el.textContent || '');
                        return rv.replace(/[\u200B-\u200D\uFEFF\u00A0]/g, ' ').trim();
                    };
                    const needle = String(text || '').trim().toLowerCase();
                    const hasExpected = function() {
                        return !needle || getTxt(target).toLowerCase().indexOf(needle) !== -1;
                    };
                    target.focus();
                    if (doc.activeElement !== target && typeof target.click === 'function') {
                        try { target.click(); target.focus(); } catch (_) {}
                    }

                    if (target.tagName === 'TEXTAREA' || target.tagName === 'INPUT') {
                        const proto = target.tagName === 'TEXTAREA'
                            ? win.HTMLTextAreaElement.prototype
                            : win.HTMLInputElement.prototype;
                        const nativeSetter = Object.getOwnPropertyDescriptor(proto, 'value')?.set;
                        const currentVal = target.value || '';
                        const nextVal = text.startsWith('/') ? text : (currentVal ? currentVal + ' ' + text : text);
                        if (nativeSetter) {
                            nativeSetter.call(target, nextVal);
                        } else {
                            target.value = nextVal;
                        }
                        target.dispatchEvent(new win.Event('input', { bubbles: true }));
                        target.dispatchEvent(new win.Event('change', { bubbles: true }));
                    } else {
                        const selectAllInTarget = function() {
                            try {
                                target.focus();
                                const sel = win.getSelection ? win.getSelection() : null;
                                if (sel && doc.createRange) {
                                    const r = doc.createRange();
                                    r.selectNodeContents(target);
                                    sel.removeAllRanges();
                                    sel.addRange(r);
                                }
                            } catch (_) {}
                        };
                        selectAllInTarget();
                        try { doc.execCommand('insertText', false, text); } catch (_) {}
                        if (!hasExpected()) {
                            try {
                                if (typeof win.InputEvent === 'function') {
                                    target.dispatchEvent(new win.InputEvent('beforeinput', {
                                        bubbles: true,
                                        cancelable: true,
                                        inputType: 'insertText',
                                        data: text
                                    }));
                                }
                            } catch (_) {}
                        }
                        if (!hasExpected()) {
                            try {
                                if (typeof win.DataTransfer === 'function' && typeof win.ClipboardEvent === 'function') {
                                    const dt = new win.DataTransfer();
                                    dt.setData('text/plain', text);
                                    target.dispatchEvent(new win.ClipboardEvent('paste', {
                                        bubbles: true,
                                        cancelable: true,
                                        clipboardData: dt
                                    }));
                                }
                            } catch (_) {}
                        }
                    }

                    if (autoSend) {
                        const sendEnter = function() {
                            const opts = { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true };
                            target.dispatchEvent(new win.KeyboardEvent('keydown', opts));
                            target.dispatchEvent(new win.KeyboardEvent('keypress', opts));
                            target.dispatchEvent(new win.KeyboardEvent('keyup', opts));
                        };
                        const clickScopedSend = function() {
                            const cr = target.getBoundingClientRect ? target.getBoundingClientRect() : null;
                            let scope = null;
                            let p = target.parentElement;
                            let depth = 0;
                            while (p && p !== doc.body && p !== doc.documentElement && depth < 8) {
                                const pr = p.getBoundingClientRect ? p.getBoundingClientRect() : null;
                                if (!pr || pr.height > (win.innerHeight || 800) * 0.45) break;
                                if (cr && pr.top < cr.top - 120) break;
                                if (p.querySelector && p.querySelector('button, [role="button"]')) {
                                    scope = p;
                                    if (p.tagName === 'FORM') break;
                                }
                                p = p.parentElement;
                                depth++;
                            }
                            const btns = Array.from((scope || doc).querySelectorAll('button, [role="button"]')).filter(function(btn) {
                                if (btn.disabled || btn.getAttribute('aria-disabled') === 'true') return false;
                                const r = btn.getBoundingClientRect ? btn.getBoundingClientRect() : null;
                                if (!r || r.width < 16 || r.height < 16) return false;
                                if (!scope && cr && (r.top < cr.top - 48 || r.bottom > cr.bottom + 140)) return false;
                                const lbl = ((btn.getAttribute('aria-label') || '') + ' ' + (btn.title || '') + ' ' + (btn.innerText || '')).toLowerCase();
                                return lbl.indexOf('stop') === -1 && lbl.indexOf('cancel') === -1 &&
                                    lbl.indexOf('voice') === -1 && lbl.indexOf('mic') === -1 &&
                                    lbl.indexOf('attach') === -1 && lbl.indexOf('model') === -1 &&
                                    lbl.indexOf('plus') === -1 && lbl.indexOf('add') === -1;
                            });
                            const labeled = btns.filter(function(btn) {
                                const lbl = ((btn.getAttribute('aria-label') || '') + ' ' + (btn.title || '') + ' ' + (btn.innerText || '')).toLowerCase();
                                return lbl.indexOf('send') !== -1 || lbl.indexOf('submit') !== -1;
                            });
                            if (labeled.length > 0) {
                                labeled.sort(function(a, b) { return b.getBoundingClientRect().right - a.getBoundingClientRect().right; });
                                labeled[0].click();
                                return true;
                            }
                            if (cr) {
                                const near = btns.filter(function(btn) {
                                    const r = btn.getBoundingClientRect();
                                    return r.top >= cr.top - 40 && r.bottom <= cr.bottom + 140 && r.left >= cr.left + cr.width * 0.5;
                                });
                                near.sort(function(a, b) { return b.getBoundingClientRect().right - a.getBoundingClientRect().right; });
                                if (near.length > 0) {
                                    near[0].click();
                                    return true;
                                }
                            }
                            return false;
                        };
                        setTimeout(function() {
                            try { target.focus(); sendEnter(); } catch (_) {}
                        }, 220);
                        setTimeout(function() {
                            try {
                                const cur = getTxt(target).toLowerCase();
                                if (cur.length > 0 && cur.indexOf('ask anything') !== 0 && cur.indexOf('提问任何问题') !== 0) {
                                    target.focus();
                                    if (!clickScopedSend()) sendEnter();
                                }
                            } catch (_) {}
                        }, 560);
                    }
                    return "INJECTED_OK";
                } catch (err) {
                    return "ERROR:" + err.message;
                }
            })();
        """.trimIndent()
    }

    fun buildAutoCompactIfIdleScript(): String {
        return """
            (function() {
                try {
                    const p = new URLSearchParams(window.location.search || '').get('p') || '';
                    if (p.replace(/^\/+/, '').indexOf('c/') !== 0) return 'NO_CHAT_ROUTE';

                    let iframeCount = 0;
                    let shadowCount = 0;
                    const queryDeep = function(rootDoc, selector) {
                        const out = [];
                        const visitedDocs = new Set();
                        const walkRoot = function(root) {
                            if (!root) return;
                            const stack = [root];
                            let steps = 0;
                            while (stack.length > 0 && steps < 4000) {
                                const node = stack.pop();
                                steps++;
                                if (!node) continue;
                                if (node.nodeType === 1) {
                                    try {
                                        if (node.matches && node.matches(selector)) out.push(node);
                                    } catch (_) {}
                                    if (node.tagName === 'IFRAME') {
                                        iframeCount++;
                                        try {
                                            const idoc = node.contentDocument;
                                            if (idoc && !visitedDocs.has(idoc)) {
                                                visitedDocs.add(idoc);
                                                if (idoc.body) stack.push(idoc.body);
                                                else if (idoc.documentElement) stack.push(idoc.documentElement);
                                            }
                                        } catch (_) {}
                                    }
                                    if (node.shadowRoot) {
                                        shadowCount++;
                                        const sc = node.shadowRoot.children;
                                        for (let i = sc.length - 1; i >= 0; i--) stack.push(sc[i]);
                                    }
                                }
                                const ch = node.children;
                                if (ch) {
                                    for (let i = ch.length - 1; i >= 0; i--) stack.push(ch[i]);
                                }
                            }
                        };
                        visitedDocs.add(rootDoc);
                        walkRoot(rootDoc.body || rootDoc.documentElement);
                        return out;
                    };

                    // Locate the bottom-most composer across Shadow DOM & same-origin iframes
                    const candidates = queryDeep(
                        document,
                        'textarea, [contenteditable="true"], [contenteditable=""], [contenteditable="plaintext-only"], [role="textbox"], input[type="text"]'
                    ).filter(function(el) {
                        const rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
                        return rect && rect.width > 80 && rect.height > 16;
                    });
                    candidates.sort(function(a, b) {
                        return b.getBoundingClientRect().bottom - a.getBoundingClientRect().bottom;
                    });
                    const composer = candidates[0] || null;
                    const cmd = { id: 'ac_' + Date.now(), text: '/compact', autoSend: true, requireIdleEmpty: true };
                    if (!composer) {
                        if (window.frames && window.frames.length > 0) {
                            for (let i = 0; i < window.frames.length; i++) {
                                try { window.frames[i].postMessage({ __agyPromptCmd: cmd }, '*'); } catch (_) {}
                            }
                            return 'RELAYED_TO_FRAMES(' + window.frames.length + ')';
                        }
                        return 'NO_COMPOSER(if=' + iframeCount + ',sr=' + shadowCount + ')';
                    }

                    if (typeof window.__agyRunPromptCommand === 'function') {
                        const syncRes = window.__agyRunPromptCommand(cmd, function(status) {
                            if (window.AntigravityBridge && window.AntigravityBridge.onAutoCompactResult) {
                                window.AntigravityBridge.onAutoCompactResult(String(status || ''));
                            }
                        }, composer);
                        return syncRes === 'VERIFYING' ? 'VERIFYING_DIRECT' : (syncRes || 'NO_COMPOSER_DIRECT');
                    }
                    return 'NO_PROMPT_HELPER';
                } catch (e) {
                    return 'ERR:' + (e && e.message ? e.message : 'unknown');
                }
            })();
        """.trimIndent()
    }

    fun buildBlobDownloadScript(
        blobUrl: String,
        fallbackFileName: String,
        mimeType: String
    ): String {
        return """
            (function() {
                try {
                    const blobUrl = ${JSONObject.quote(blobUrl)};
                    const fallbackName = ${JSONObject.quote(fallbackFileName)};
                    const fallbackMime = ${JSONObject.quote(mimeType)};
                    let resolvedName = fallbackName;
                    if (window.__agyLastDownloadName && (Date.now() - (window.__agyLastDownloadAt || 0)) < 20000) {
                        resolvedName = window.__agyLastDownloadName;
                    }

                    const isAlreadyHandled = function() {
                        return !!(
                            (window.__agyHandledBlobUrls && window.__agyHandledBlobUrls.has(blobUrl)) ||
                            window.__agyPendingCrossFrameBlob === blobUrl
                        );
                    };
                    if (isAlreadyHandled()) return;

                    const cached = (window.__agyBlobCache && window.__agyBlobCache.get(blobUrl)) ||
                        (window.top && window.top.__agyBlobCache && window.top.__agyBlobCache.get(blobUrl));
                    if (cached && cached.blob) {
                        if (!window.__agyHandledBlobUrls) window.__agyHandledBlobUrls = new Set();
                        window.__agyHandledBlobUrls.add(blobUrl);
                        if (window.AntigravityBridge && window.AntigravityBridge.markBlobHandled) {
                            window.AntigravityBridge.markBlobHandled(blobUrl);
                        }
                        if (cached.name && cached.name.trim() && (!resolvedName || resolvedName === fallbackName)) {
                            resolvedName = cached.name.trim();
                        }
                        if (typeof window.__agyReadAndSendBlob === 'function') {
                            window.__agyReadAndSendBlob(cached.blob, resolvedName, cached.mime || fallbackMime, blobUrl);
                        } else {
                            const r = new FileReader();
                            r.onloadend = function() {
                                const res = typeof r.result === 'string' ? r.result : '';
                                if (res && window.AntigravityBridge && window.AntigravityBridge.saveBase64Download) {
                                    window.AntigravityBridge.saveBase64Download(res, resolvedName, cached.mime || fallbackMime || 'application/octet-stream');
                                }
                            };
                            r.readAsDataURL(cached.blob);
                        }
                        return;
                    }

                    const broadcastToFrames = function(win, depth) {
                        if (!win || depth > 3) return;
                        let frameLen = 0;
                        try { frameLen = win.frames ? win.frames.length : 0; } catch (_) { frameLen = 0; }
                        for (let i = 0; i < frameLen; i++) {
                            try {
                                const child = win.frames[i];
                                if (child) {
                                    child.postMessage({ __agyFindBlob: blobUrl, name: resolvedName, mime: fallbackMime }, '*');
                                    broadcastToFrames(child, depth + 1);
                                }
                            } catch (_) {}
                        }
                    };

                    const reportErrorIfUnhandled = function(msg) {
                        setTimeout(function() {
                            if (!isAlreadyHandled() && window.AntigravityBridge && window.AntigravityBridge.onBlobDownloadError) {
                                window.AntigravityBridge.onBlobDownloadError(msg);
                            }
                        }, 2500);
                    };

                    const transferBlob = function(blob) {
                        if (isAlreadyHandled()) return;
                        if (!window.__agyHandledBlobUrls) window.__agyHandledBlobUrls = new Set();
                        window.__agyHandledBlobUrls.add(blobUrl);
                        if (window.AntigravityBridge && window.AntigravityBridge.markBlobHandled) {
                            window.AntigravityBridge.markBlobHandled(blobUrl);
                        }
                        if (typeof window.__agyReadAndSendBlob === 'function') {
                            window.__agyReadAndSendBlob(blob, resolvedName, blob.type || fallbackMime, blobUrl);
                        } else {
                            const reader = new FileReader();
                            reader.onloadend = function() {
                                const result = typeof reader.result === 'string' ? reader.result : '';
                                if (result && window.AntigravityBridge && window.AntigravityBridge.saveBase64Download) {
                                    window.AntigravityBridge.saveBase64Download(result, resolvedName, blob.type || fallbackMime || 'application/octet-stream');
                                }
                            };
                            reader.readAsDataURL(blob);
                        }
                    };

                    broadcastToFrames(window, 0);

                    if (blobUrl.indexOf('blob:null/') === 0) {
                        reportErrorIfUnhandled('Unable to read sandboxed blob');
                        return;
                    }

                    try {
                        const xhr = new XMLHttpRequest();
                        xhr.open('GET', blobUrl, true);
                        xhr.responseType = 'blob';
                        xhr.onload = function() {
                            if (xhr.response) {
                                transferBlob(xhr.response);
                            } else {
                                reportErrorIfUnhandled('Empty blob response');
                            }
                        };
                        xhr.onerror = function() {
                            reportErrorIfUnhandled('Unable to read blob URL');
                        };
                        xhr.send();
                    } catch (_) {
                        reportErrorIfUnhandled('Unable to open blob URL');
                    }
                } catch (err) {
                    if (window.AntigravityBridge && window.AntigravityBridge.onBlobDownloadError) {
                        window.AntigravityBridge.onBlobDownloadError(err && err.message ? err.message : 'Blob download error');
                    }
                }
            })();
        """.trimIndent()
    }

    fun buildSyncFullscreenScript(isImmersive: Boolean): String {
        return """
            (function() {
                window.__agyImmersiveMode = $isImmersive;
                if (typeof window.__agySyncFullscreenButton === 'function') {
                    return window.__agySyncFullscreenButton($isImmersive);
                }
                return false;
            })();
        """.trimIndent()
    }

    fun buildKeepAliveHeartbeatScript(): String {
        return """
            (function() {
                try {
                    if (!/^\/r\/[^/?#]+/.test(window.location.pathname || '')) return 'NOT_REMOTE';
                    var nowTs = Date.now();
                    var lastRx = Math.max(Number(window.__agyLastHttpRxAt || 0), Number(window.__agyLastDcRxAt || 0));
                    if (lastRx > 0 && (nowTs - lastRx) < 20000) {
                        window.__agyLastKeepAliveAt = nowTs;
                        return 'SKIP_ACTIVE';
                    }
                    fetch(window.location.origin + '/favicon.ico?_ka=' + nowTs, {
                        method: 'HEAD',
                        mode: 'no-cors',
                        cache: 'no-store'
                    }).catch(function() {});
                    window.__agyLastKeepAliveAt = nowTs;
                    return 'PINGED';
                } catch (_) {
                    return 'ERR';
                }
            })();
        """.trimIndent()
    }

    fun buildOpenConversationScript(conversationId: String, hostName: String?): String {
        val quotedId = JSONObject.quote(conversationId)
        val quotedHost = JSONObject.quote(hostName ?: "")
        return """
            (function() {
                try {
                    if (typeof window.__agyOpenConversation === 'function') {
                        return window.__agyOpenConversation($quotedId, $quotedHost);
                    }
                } catch (_) {}
                return 'NOT_READY';
            })();
        """.trimIndent()
    }

    fun buildInPlaceRouteScript(targetUrl: String): String {
        val quotedUrl = JSONObject.quote(targetUrl)
        return """
            (function() {
                try {
                    if (typeof window.__agyNavigateDirectUrl === 'function') {
                        return window.__agyNavigateDirectUrl($quotedUrl);
                    }
                } catch (_) {}
                return 'NEEDS_LOAD';
            })();
        """.trimIndent()
    }

    fun buildRefreshQuotaScript(force: Boolean): String {
        return """
            (function() {
                try {
                    if (typeof window.__agyRequestQuotaRefresh === 'function') {
                        return window.__agyRequestQuotaRefresh($force);
                    }
                } catch (_) {}
                return 'NOT_READY';
            })();
        """.trimIndent()
    }

    fun buildRefreshConversationUsageScript(force: Boolean): String {
        return """
            (function() {
                try {
                    if (typeof window.__agyRequestConversationUsage === 'function') {
                        return window.__agyRequestConversationUsage($force);
                    }
                } catch (_) {}
                return 'NOT_READY';
            })();
        """.trimIndent()
    }

    fun buildUpdateInlineUsagePillScript(
        enabled: Boolean,
        label: String,
        severity: String,
        segmentsJson: String = ""
    ): String {
        val qLabel = JSONObject.quote(label)
        val qSev = JSONObject.quote(severity)
        val qSegs = JSONObject.quote(segmentsJson)
        return """
            (function() {
                try {
                    if (typeof window.__agyUpdateInlineUsagePill === 'function') {
                        window.__agyUpdateInlineUsagePill($enabled, $qLabel, $qSev, $qSegs);
                        return true;
                    }
                } catch (_) {}
                return false;
            })();
        """.trimIndent()
    }
}
