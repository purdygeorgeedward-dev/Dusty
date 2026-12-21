/*
 * Dusty engine. You should not need to edit this file: the things to cut out
 * live in dusty-rules.css. Dusty runs this script on every page load with:
 *   window.__dustyCss   = the style sheet built from the switches that are on
 *   window.__dustyFlags = the js= flags of the switches that are on (e.g. ["motion","sound"])
 *   window.__dustyHideTexts = words from "@hide-button-text" lines of switches that are on
 */
(function () {
  var css = window.__dustyCss || '';
  var flags = window.__dustyFlags || [];
  function on(flag) { return flags.indexOf(flag) !== -1; }

  // ---- Style sheet: add it, and put it back if the page removes it ----------
  function applyStyle() {
    var root = document.head || document.documentElement;
    if (!root) return;
    var s = document.getElementById('dusty-rules');
    if (!s) {
      s = document.createElement('style');
      s.id = 'dusty-rules';
      root.appendChild(s);
    }
    if (s.textContent !== css) s.textContent = css;
  }
  applyStyle();
  window.__dustyApply = applyStyle;

  if (!window.__dustyObserver && window.MutationObserver && document.documentElement) {
    // Watches only <html> and <head> children, not the whole page, so it stays cheap.
    var watchedHead = null;
    var obs = new MutationObserver(function () {
      if (document.head && document.head !== watchedHead) {
        watchedHead = document.head;
        obs.observe(watchedHead, { childList: true });
      }
      if (!document.getElementById('dusty-rules')) applyStyle();
    });
    obs.observe(document.documentElement, { childList: true });
    if (document.head) { watchedHead = document.head; obs.observe(watchedHead, { childList: true }); }
    window.__dustyObserver = obs;
  }

  // ---- js=motion: tell the page "reduce motion", stop scripted smooth scroll --
  // The patches are installed once; each one checks the current flags, so a
  // switch turned off in Settings takes effect on the next call.
  window.__dustyFlagsLive = flags;
  function live(flag) { return (window.__dustyFlagsLive || []).indexOf(flag) !== -1; }

  if (!window.__dustyMotionPatched) {
    window.__dustyMotionPatched = true;

    var realMatchMedia = window.matchMedia ? window.matchMedia.bind(window) : null;
    if (realMatchMedia) {
      window.matchMedia = function (query) {
        var result = realMatchMedia(query);
        if (!live('motion')) return result;
        var q = String(query).toLowerCase().replace(/\s+/g, '');
        var forced = null;
        if (q.indexOf('prefers-reduced-motion:reduce') !== -1) forced = true;
        else if (q.indexOf('prefers-reduced-motion:no-preference') !== -1) forced = false;
        if (forced === null) return result;
        return new Proxy(result, {
          get: function (target, prop) {
            if (prop === 'matches') return forced;
            var v = target[prop];
            return typeof v === 'function' ? v.bind(target) : v;
          }
        });
      };
    }

    function noSmooth(args) {
      if (live('motion') && args.length === 1 && args[0] && typeof args[0] === 'object' && args[0].behavior === 'smooth') {
        var copy = {};
        for (var k in args[0]) copy[k] = args[0][k];
        copy.behavior = 'auto';
        return [copy];
      }
      return args;
    }
    function patch(obj, name) {
      if (!obj || typeof obj[name] !== 'function') return;
      var real = obj[name];
      obj[name] = function () { return real.apply(this, noSmooth(Array.prototype.slice.call(arguments))); };
    }
    patch(window, 'scrollTo');
    patch(window, 'scrollBy');
    patch(window, 'scroll');
    patch(Element.prototype, 'scrollTo');
    patch(Element.prototype, 'scrollBy');
    patch(Element.prototype, 'scroll');
    patch(Element.prototype, 'scrollIntoView');
  }

  // ---- js=sound: mute page audio and video, block vibration -----------------
  if (!window.__dustySoundPatched) {
    window.__dustySoundPatched = true;

    if (window.HTMLMediaElement) {
      var realPlay = HTMLMediaElement.prototype.play;
      HTMLMediaElement.prototype.play = function () {
        if (live('sound')) { this.muted = true; this.volume = 0; }
        return realPlay.apply(this, arguments);
      };
    }

    // Web Audio: suspend any audio context the page makes while the switch is on.
    ['AudioContext', 'webkitAudioContext'].forEach(function (name) {
      var Real = window[name];
      if (typeof Real !== 'function') return;
      var Wrapped = function () {
        var ctx = new (Function.prototype.bind.apply(Real, [null].concat(Array.prototype.slice.call(arguments))))();
        if (live('sound')) { try { ctx.suspend(); } catch (e) {} }
        var realResume = ctx.resume.bind(ctx);
        ctx.resume = function () { return live('sound') ? Promise.resolve() : realResume(); };
        return ctx;
      };
      Wrapped.prototype = Real.prototype;
      window[name] = Wrapped;
    });

    if (navigator.vibrate) {
      var realVibrate = navigator.vibrate.bind(navigator);
      navigator.vibrate = function () { return live('sound') ? false : realVibrate.apply(null, arguments); };
    }
  }

  // ---- js=selection: keep the page from reacting to selected text -----------
  // Pages show their popups by listening for "selectionchange". Outside the
  // message box, Dusty stops that event before the page sees it, so Android's
  // own select / copy menu is all that shows. Inside the message box the event
  // still goes through, because the editor needs it to place the cursor.
  if (!window.__dustySelectionPatched) {
    window.__dustySelectionPatched = true;
    window.addEventListener('selectionchange', function (e) {
      if (!live('selection')) return;
      var sel = document.getSelection ? document.getSelection() : null;
      var node = sel && sel.anchorNode;
      var el = node && (node.nodeType === 1 ? node : node.parentElement);
      if (el && el.closest && el.closest('[contenteditable=""], [contenteditable="true"], textarea, input')) return;
      e.stopImmediatePropagation();
    }, true);
  }

  // ---- "@hide-button-text": hide buttons by the words on them --------------
  window.__dustyHideTextsLive = window.__dustyHideTexts || [];
  function hideByText() {
    var texts = window.__dustyHideTextsLive || [];
    var buttons = document.querySelectorAll('button, [role="button"]');
    for (var i = 0; i < buttons.length; i++) {
      var b = buttons[i];
      var t = (b.textContent || '').trim();
      var hit = false;
      for (var j = 0; j < texts.length; j++) if (texts[j] && t.indexOf(texts[j]) !== -1) { hit = true; break; }
      if (hit) { b.style.setProperty('display', 'none', 'important'); b.setAttribute('data-dusty-hidden', '1'); }
      else if (b.getAttribute('data-dusty-hidden')) { b.style.removeProperty('display'); b.removeAttribute('data-dusty-hidden'); }
    }
  }
  if (!window.__dustyTextObserver && window.MutationObserver && document.documentElement) {
    // Checks at most about three times a second, so streaming replies stay smooth.
    var pending = false;
    var textObs = new MutationObserver(function () {
      if (pending || !(window.__dustyHideTextsLive || []).length) return;
      pending = true;
      setTimeout(function () { pending = false; hideByText(); }, 300);
    });
    textObs.observe(document.documentElement, { childList: true, subtree: true });
    window.__dustyTextObserver = textObs;
  }
  hideByText();

  // Mute anything already playing when the switch is on now.
  if (on('sound')) {
    var media = document.querySelectorAll('audio, video');
    for (var i = 0; i < media.length; i++) { media[i].muted = true; media[i].volume = 0; }
  }
})();

/* Chat-image sizing only. Read the delivered raster without replacing its URL or reparenting site nodes. */
(function () {
  'use strict';
  if (window.__dustyChatImages || !document.documentElement) return;
  var scopes = {
    'chatgpt.com': '[data-message-author-role], [data-testid^="conversation-turn-"]',
    'claude.ai': '[data-testid="user-message"], [data-testid="assistant-message"], .font-claude-response, [data-testid^="chat-message-"]',
    'gemini.google.com': 'user-query, model-response'
  };
  var scope = scopes[location.hostname];
  if (!scope) return;
  window.__dustyChatImages = true;
  var sizes = new Map(), boxes = new Map(), pending = 0;
  var css = document.createElement('style');
  css.textContent =
    '[data-dusty-image-box]{overflow-x:auto!important;min-width:0!important;max-width:100%!important;overscroll-behavior-x:contain}' +
    'img[data-dusty-chat-image]{position:relative!important;inset:auto!important;display:block!important;' +
    'float:none!important;flex:none!important;box-sizing:content-box!important;max-width:none!important;max-height:none!important;' +
    'min-width:0!important;min-height:0!important;width:var(--dusty-image-w)!important;' +
    'height:var(--dusty-image-h)!important;object-fit:fill!important;-webkit-touch-callout:none}' +
    'dialog[data-dusty-image-menu]{max-width:calc(100vw - 48px);padding:14px;border:1px solid ButtonBorder;' +
    'border-radius:10px;background:Canvas;color:CanvasText;color-scheme:light dark;font:16px system-ui}' +
    'dialog[data-dusty-image-menu] button{all:revert;display:block;width:100%;min-height:44px;margin-top:4px}';
  function ensureStyle() {
    if (!css.isConnected) (document.head || document.documentElement).appendChild(css);
  }
  function eligible(img) {
    return img instanceof HTMLImageElement && img.closest(scope) &&
      !img.closest('nav, header, footer, [contenteditable], [aria-hidden="true"], [role="presentation"],' +
                   ' [data-testid*="avatar" i], [data-testid*="profile" i], [class*="avatar" i], [class*="emoji" i]') &&
      !/^(?:avatar|profile picture|user profile|emoji)\b/i.test(img.alt || '');
  }
  function boxFor(img) {
    var p = img.parentElement;
    if (p && p.tagName === 'PICTURE') p = p.parentElement;
    return p;
  }
  function unset(img, info) {
    img.removeAttribute('data-dusty-chat-image');
    img.style.removeProperty('--dusty-image-w');
    img.style.removeProperty('--dusty-image-h');
    var count = boxes.get(info.box) || 1;
    if (count === 1) { boxes.delete(info.box); info.box.removeAttribute('data-dusty-image-box'); }
    else boxes.set(info.box, count - 1);
    sizes.delete(img);
  }
  function layout(img, info) {
    var viewport = window.visualViewport;
    var ratio = (window.devicePixelRatio || 1) * (viewport ? viewport.scale : 1);
    var w = info.width / ratio, h = info.height / ratio;
    if (info.fit) {
      var usableW = Math.min(info.box.clientWidth || Infinity, viewport ? viewport.width : window.innerWidth);
      var usableH = viewport ? viewport.height : window.innerHeight;
      var fit = Math.min(1, usableW / w, usableH / h);
      w *= fit; h *= fit;
    }
    img.style.setProperty('--dusty-image-w', w + 'px');
    img.style.setProperty('--dusty-image-h', h + 'px');
  }
  function track(img) {
    var url = img.currentSrc || img.src;
    var info = sizes.get(img), box = boxFor(img);
    if (!box || !url || !img.complete || !img.naturalWidth || !img.naturalHeight) return;
    if (!info || info.box !== box) {
      if (info) unset(img, info);
      info = {box:box, fit:false, url:null};
      sizes.set(img, info);
      boxes.set(box, (boxes.get(box) || 0) + 1);
      box.setAttribute('data-dusty-image-box','');
      img.setAttribute('data-dusty-chat-image','');
    }
    if (info.url !== url) {
      info.url = url;
      info.width = img.naturalWidth;
      info.height = img.naturalHeight;
      // A responsive source may report density-corrected natural dimensions.
      // Decode the already-loaded element when possible, not a guessed full-size URL.
      if ((img.srcset || img.parentElement.tagName === 'PICTURE') && window.createImageBitmap) {
        (function (state, source) {
          createImageBitmap(img).then(function (bmp) {
            var width = bmp.width, height = bmp.height;
            bmp.close();
            if (sizes.get(img) === state && state.url === source) {
              state.width = width;
              state.height = height;
              layout(img, state);
            }
          }).catch(function () {});
        })(info, url);
      }
    }
    layout(img, info);
  }
  function scan() {
    pending = 0;
    ensureStyle();
    sizes.forEach(function (info,img) {
      if (!img.isConnected || !eligible(img) || boxFor(img) !== info.box) unset(img,info);
    });
    document.querySelectorAll(scope).forEach(function (message) {
      message.querySelectorAll('img').forEach(function (img) {
        if (eligible(img)) track(img);
      });
    });
  }
  function later() { if (!pending) pending = setTimeout(scan, 100); }
  var observer = new MutationObserver(later);
  observer.observe(document.documentElement,{subtree:true,childList:true,attributes:true,attributeFilter:['src','srcset','sizes']});
  window.addEventListener('load', function(e) { if (eligible(e.target)) later(); }, true);
  window.addEventListener('resize',later);
  if (window.visualViewport) window.visualViewport.addEventListener('resize',later);
  scan();

  var last = 0, press = null, dialog = null;
  function stopPress() { if (press) clearTimeout(press.timer); press = null; }
  function menu(img) {
    var info = sizes.get(img);
    if (!info || (dialog && dialog.open) || !document.body) return;
    dialog = document.createElement('dialog');
    dialog.setAttribute('data-dusty-image-menu','');
    dialog.setAttribute('aria-label','Image size');
    var dims = document.createElement('div');
    dims.textContent = info.width + ' × ' + info.height + ' px';
    dialog.appendChild(dims);
    function button(label, mode) {
      var b = document.createElement('button');
      b.type = 'button';
      b.textContent = label;
      b.addEventListener('click',function () {
        if (mode !== null && sizes.get(img) === info) {
          info.fit = mode;
          info.box.scrollLeft = 0;
          layout(img,info);
        }
        dialog.close();
      });
      dialog.appendChild(b);
    }
    button('Fit to screen',true);
    button('Actual size',false);
    button('Cancel',null);
    dialog.addEventListener('close',function (event) {
      event.currentTarget.remove();
      dialog = null;
    });
    document.body.appendChild(dialog);
    dialog.showModal();
  }
  window.addEventListener('contextmenu',function(e) {
    if (!sizes.has(e.target)) return;
    e.preventDefault();
    e.stopImmediatePropagation();
    stopPress();
    last = Date.now();
    menu(e.target);
  },true);
  window.addEventListener('pointerdown',function(e) {
    stopPress();
    if (e.pointerType !== 'touch' || !e.isPrimary || !sizes.has(e.target)) return;
    press = {id:e.pointerId, x:e.clientX, y:e.clientY, timer:setTimeout(function () {
      stopPress();
      last = Date.now();
      menu(e.target);
    }, 500)};
  },true);
  window.addEventListener('pointermove',function (e) {
    if (press && press.id === e.pointerId && Math.hypot(e.clientX-press.x,e.clientY-press.y)>8) stopPress();
  },true);
  window.addEventListener('pointerup',stopPress,true);
  window.addEventListener('pointercancel',stopPress,true);
  window.addEventListener('click',function(e) {
    if (sizes.has(e.target) && Date.now()-last<900) {
      e.preventDefault();
      e.stopImmediatePropagation();
    }
  },true);
})();
