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
