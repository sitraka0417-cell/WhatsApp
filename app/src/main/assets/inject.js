(function () {
  if (window.__waArchive) return;
  window.__waArchive = true;
  const B = window.AndroidArchive;
  if (!B) return;

  const MAX_BYTES = 40 * 1024 * 1024; // tsy mitahiry media mihoatra 40 MB
  const CHUNK = 384 * 1024;           // ampitomboina 3 mba ho marina ny base64
  const inflight = new Set();
  const seenText = new Set();
  let lastRowId = null;

  const chatName = () => {
    const h = document.querySelector('#main header span[title]');
    return h ? h.getAttribute('title') : '?';
  };

  function readChunk(blob, off) {
    return new Promise((res, rej) => {
      const fr = new FileReader();
      fr.onload = () => res(String(fr.result).split(',')[1] || '');
      fr.onerror = rej;
      fr.readAsDataURL(blob.slice(off, off + CHUNK));
    });
  }

  async function sendBlob(id, url, name) {
    if (inflight.has(id) || B.hasMedia(id)) return;
    inflight.add(id);
    try {
      const blob = await (await fetch(url)).blob();
      if (blob.size > MAX_BYTES || blob.size === 0) return;
      B.mediaStart(id, blob.type || '', name || '');
      for (let off = 0; off < blob.size; off += CHUNK) {
        B.mediaChunk(id, await readChunk(blob, off));
      }
      B.mediaEnd(id);
    } catch (e) { /* blob efa tsy misy intsony */ }
    finally { inflight.delete(id); }
  }

  // ---- Lisitry ny chat/contact rehetra (tsy ny nosokafana ihany) ----
  const chatSet = new Set();
  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
  let sweeping = false;
  let swept = false;

  function scanSidebar() {
    const names = [];
    document.querySelectorAll('#pane-side [role="listitem"], #pane-side [role="row"]').forEach((r) => {
      const s = r.querySelector('span[title]');
      const n = s && s.getAttribute('title');
      if (n && !chatSet.has(n)) { chatSet.add(n); names.push(n); }
    });
    if (names.length) B.saveChats(JSON.stringify(names));
  }

  // Mandeha manaraka ny lisitra mba hanangona ny anarana rehetra (virtualisé ny lisitra)
  async function sweep() {
    const p = document.querySelector('#pane-side');
    if (!p || sweeping || swept) return;
    sweeping = true;
    try {
      let last = -1;
      p.scrollTop = 0;
      for (let i = 0; i < 300; i++) {
        scanSidebar();
        p.scrollTop += p.clientHeight * 0.8;
        await sleep(350);
        if (p.scrollTop === last) break;
        last = p.scrollTop;
      }
      scanSidebar();
      p.scrollTop = 0;
      swept = true;
    } finally { sweeping = false; }
  }
  // antsoin'ny app rehefa manao actualisation
  window.__waRefreshChats = () => { chatSet.clear(); swept = false; setTimeout(sweep, 500); };

  function scan() {
    scanSidebar();
    if (!swept && !sweeping && document.querySelector('#pane-side')) setTimeout(sweep, 3000);

    document.querySelectorAll('#main [data-id]').forEach((row) => {
      const id = row.getAttribute('data-id');
      if (!id || id.indexOf('_') < 0) return;

      let ts = '', sender = id.startsWith('true_') ? 'Moi' : '';
      const meta = row.querySelector('[data-pre-plain-text]');
      if (meta) {
        const m = meta.getAttribute('data-pre-plain-text').match(/^\[(.*?)\]\s*(.*?):\s*$/);
        if (m) { ts = m[1]; if (!id.startsWith('true_')) sender = m[2]; }
      }
      const body = Array.from(row.querySelectorAll('span.selectable-text'))
        .map((e) => e.innerText).join('\n').trim();

      const key = id + '|' + body;
      if (!seenText.has(key)) {
        seenText.add(key);
        B.saveMessage(JSON.stringify({ id, chat: chatName(), sender, ts, body }));
      }

      // sary / video / audio izay efa voaloa (blob:)
      row.querySelectorAll('img[src^="blob:"], video[src^="blob:"], audio[src^="blob:"]').forEach((el) => {
        if (el.tagName === 'IMG' && el.naturalWidth && el.naturalWidth < 80) return; // avatar
        sendBlob(id, el.src, '');
      });
    });
  }

  // Tadidio ny hafatra nikitihana rehefa mandefa rakitra (doc)
  document.addEventListener('click', (e) => {
    const r = e.target.closest && e.target.closest('[data-id]');
    if (r) lastRowId = r.getAttribute('data-id');
  }, true);

  const origClick = HTMLAnchorElement.prototype.click;
  HTMLAnchorElement.prototype.click = function () {
    try {
      if (this.href && this.href.startsWith('blob:') && lastRowId) {
        sendBlob(lastRowId, this.href, this.download || '');
      }
    } catch (e) {}
    return origClick.apply(this, arguments);
  };

  let t = null;
  new MutationObserver(() => {
    clearTimeout(t);
    t = setTimeout(scan, 800);
  }).observe(document.body, { childList: true, subtree: true });
  setInterval(scan, 5000);
})();
