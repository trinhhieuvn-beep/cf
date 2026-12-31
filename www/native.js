/* Cầu nối giữa app và điện thoại Android (Capacitor).
   - Lưu / gửi file (Excel, sao lưu, lịch) qua bảng Chia sẻ của điện thoại.
   - Thông báo nhắc giao hàng lúc 6h, 7h sáng và 8h tối, kể cả khi đang dùng app khác.
   - Báo thức (chuông báo thức) 12 tiếng trước giờ hẹn giao của từng đơn.
   - Đọc tin báo tiền vào để app tự tích "đã trả" (TienVao). */
(function () {
  var C = window.Capacitor;
  if (!C || typeof C.isNativePlatform !== 'function' || !C.isNativePlatform()) return;
  var P = C.Plugins || {}, LN = P.LocalNotifications, FS = P.Filesystem, SH = P.Share;

  var pad = function (n) { return String(n).padStart(2, '0'); };
  var ymd = function (d) { return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()); };
  var WD = ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'];
  var lab = function (s) { var d = new Date(s + 'T00:00'); return WD[d.getDay()] + ' ' + pad(d.getDate()) + '/' + pad(d.getMonth() + 1); };
  var byWhen = function (a, b) { return a.ngay.localeCompare(b.ngay) || (a.gio || '99').localeCompare(b.gio || '99'); };

  // ----- lưu file -----
  function b64(u8) { var s = ''; for (var i = 0; i < u8.length; i += 0x8000) s += String.fromCharCode.apply(null, u8.subarray(i, i + 0x8000)); return btoa(s); }
  var TPx = P.TienVao || (typeof C.registerPlugin === 'function' ? C.registerPlugin('TienVao') : null);
  var dl = {
    quiet: true,
    // gửi ảnh thẳng vào 1 app (Zalo, Messenger...)
    gui: TPx ? async function (o) {
      if (!FS) { var e0 = new Error('no plugin'); e0.code = 'host_unavailable'; throw e0; }
      var name = String(o.filename || 'hoa-don.png').replace(/[^\w.\-]+/g, '_'), d = o.data;
      var u8 = d instanceof Uint8Array ? d : new Uint8Array(d.buffer || d);
      var r = await FS.writeFile({ path: name, directory: 'CACHE', data: b64(u8) });
      try { await TPx.guiAnh({ path: r.uri, pkg: o.pkg || '' }); }
      catch (er) { var e = new Error((er && er.message) || 'Không gửi được'); e.code = er && er.code; throw e; }
      return { status: 'sent' };
    } : null,
    save: async function (o) {
      if (!FS || !SH) { var e = new Error('no plugin'); e.code = 'host_unavailable'; throw e; }
      var name = String(o.filename || 'file').replace(/[^\w.\-]+/g, '_'), data = o.data, opts = { path: name, directory: 'CACHE' };
      if (typeof data === 'string') { opts.data = data; opts.encoding = 'utf8'; }
      else { var u8 = data instanceof Uint8Array ? data : data instanceof ArrayBuffer ? new Uint8Array(data) : new Uint8Array(data.buffer || data); opts.data = b64(u8); }
      if (o.quiet) {
        try {
          await FS.writeFile(Object.assign({}, opts, { path: 'SoBanCaPhe/' + name, directory: 'DOCUMENTS', recursive: true }));
          return { status: 'saved', where: 'Tài liệu (Documents) › SoBanCaPhe' };
        } catch (er) {
          try {
            await FS.writeFile(Object.assign({}, opts, { path: 'SoBanCaPhe/' + name, directory: 'EXTERNAL', recursive: true }));
            return { status: 'saved', where: 'Android › data › vn.sobancaphe.app › files › SoBanCaPhe' };
          } catch (er2) {}
        }
      }
      var r = await FS.writeFile(opts);
      try { await SH.share({ title: o.filename, files: [r.uri], dialogTitle: 'Lưu hoặc gửi file' }); }
      catch (er) { if (/cancel/i.test(String(er && er.message))) return { status: 'declined' }; throw er; }
      return { status: 'saved' };
    }
  };

  // ----- thông báo nhắc giao -----
  var lich = [], tmr = 0, perm = null, CH = 'giao-hang', BT = 'bao-thuc', BT_GIO = '07:00', btCh = false, LBT = 'caphe-baothuc-cd';
  var CD0 = { truoc: 12, onTruoc: true, sang: '06:00', onSang: true };
  function cd() {
    var o = {}; try { o = JSON.parse(localStorage.getItem(LBT)) || {}; } catch (e) {}
    var r = Object.assign({}, CD0, o);
    r.truoc = Math.min(48, Math.max(1, Math.round(+r.truoc) || 12));
    if (!/^\d{2}:\d{2}$/.test(r.sang)) r.sang = '06:00';
    r.onTruoc = r.onTruoc !== false; r.onSang = r.onSang !== false;
    return r;
  }
  async function ensurePerm() {
    if (perm !== null) return perm;
    try {
      var p = await LN.checkPermissions();
      if (p.display !== 'granted') p = await LN.requestPermissions();
      perm = p.display === 'granted';
      if (perm) {
        try { await LN.createChannel({ id: CH, name: 'Nhắc giao hàng', description: 'Nhắc đơn cần giao lúc 6h, 7h và 8h tối', importance: 5, visibility: 1, vibration: true }); } catch (e) {}
        try {
          if (!localStorage.getItem('caphe-exact-asked') && LN.checkExactNotificationSetting) {
            var x = await LN.checkExactNotificationSetting();
            if (x && x.exact_alarm && x.exact_alarm !== 'granted') {
              localStorage.setItem('caphe-exact-asked', '1');
              if (confirm('Để thông báo nhắc giao đến đúng 6h, 7h và 8h tối, hãy bật quyền "Báo thức và lời nhắc" cho app. Mở cài đặt ngay?')) await LN.changeExactNotificationSetting();
            }
          }
        } catch (e) {}
      }
    } catch (e) { perm = false; }
    return perm;
  }
  var line = function (x, od) { return (od ? (x.gio ? x.gio + ' · ' : '') : (x.gio || 'Trong ngày') + ' · ') + x.ten + (x.noidung ? ' – ' + x.noidung : ''); };
  function build() {
    var out = [], now = Date.now(), open = lich.filter(function (x) { return x && !x.xong && /^\d{4}-\d{2}-\d{2}$/.test(x.ngay); });
    for (var i = 0; i < 8; i++) {
      var d = new Date(); d.setHours(0, 0, 0, 0); d.setDate(d.getDate() + i);
      var d1 = new Date(d); d1.setDate(d1.getDate() + 1);
      var D = ymd(d), D1 = ymd(d1);
      var due = open.filter(function (x) { return x.ngay <= D; }).sort(byWhen);
      var tod = due.filter(function (x) { return x.ngay === D; }), od = due.length - tod.length;
      var tom = open.filter(function (x) { return x.ngay === D1; }).sort(byWhen);
      var noSang = cd().onSang;
      [6, 7, 20].forEach(function (h, k) {
        if (h === 6 && noSang) return; // đã có báo thức buổi sáng
        var at = new Date(d); at.setHours(h, 0, 0, 0);
        if (at.getTime() <= now + 30000) return;
        var title, lines;
        if (h === 20) {
          if (!due.length && !tom.length) return;
          title = '🌙 Kiểm tra 8h tối: ' + (due.length ? 'còn ' + due.length + ' đơn chưa giao' : 'hôm nay đã giao hết') + (tom.length ? ' · mai ' + tom.length + ' đơn' : '');
          lines = (due.length ? due.map(function (x) { return '• ' + (x.ngay < D ? 'Quá hạn ' + lab(x.ngay) + ' · ' + line(x, 1) : line(x)); }) : ['✅ Hôm nay đã giao hết.'])
            .concat(tom.length ? ['Ngày mai (' + lab(D1) + '):'].concat(tom.map(function (x) { return '• ' + line(x); })) : ['Ngày mai chưa có lịch giao.']);
        } else {
          if (!due.length) return;
          title = h === 7 ? '🔔 Nhắc lại 7h: còn ' + due.length + ' đơn chưa giao'
            : tod.length ? '☕ Hôm nay cần giao ' + tod.length + ' đơn' + (od ? ' + ' + od + ' quá hạn' : '')
            : '⚠️ Còn ' + od + ' đơn quá hạn chưa giao';
          lines = due.map(function (x) { return '• ' + (x.ngay < D ? 'Quá hạn ' + lab(x.ngay) + ' · ' + line(x, 1) : line(x)); });
        }
        out.push({ id: 1000 + i * 10 + k, title: title, body: lines.slice(0, 2).join('\n') + (lines.length > 2 ? '\n…' : ''), largeBody: lines.join('\n'),
          channelId: CH, schedule: { at: at, allowWhileIdle: true }, extra: { go: 'lich-giao' } });
      });
    }
    return out;
  }
  // báo thức 12 tiếng trước giờ hẹn giao; đơn không ghi giờ thì coi như giao lúc 07:00
  var TP = P.TienVao || (typeof C.registerPlugin === 'function' ? C.registerPlugin('TienVao') : null);
  var dong = function (y) { return '• ' + (y.gio || 'Trong ngày') + ' · ' + y.ten + (y.noidung ? ' – ' + y.noidung : '') + (y.diachi ? ' · ' + y.diachi : '') + (y.sdt ? ' · ' + y.sdt : ''); };
  function buildSang() {
    var c = cd(); if (!c.onSang) return [];
    var out = [], now = Date.now(), hm = c.sang.split(':'), open = lich.filter(function (x) { return x && !x.xong && /^\d{4}-\d{2}-\d{2}$/.test(x.ngay); });
    for (var i = 0; i < 8; i++) {
      var d = new Date(); d.setHours(+hm[0], +hm[1], 0, 0); d.setDate(d.getDate() + i);
      if (d.getTime() <= now + 30000) continue;
      var D = ymd(d), tod = open.filter(function (x) { return x.ngay === D; }).sort(byWhen), od = open.filter(function (x) { return x.ngay < D; }).sort(byWhen);
      if (!tod.length && !od.length) continue;
      var lines = [];
      if (tod.length) lines = lines.concat(['Hôm nay (' + lab(D) + ') cần giao:']).concat(tod.map(dong));
      if (od.length) lines = lines.concat(['Quá hạn chưa giao:']).concat(od.map(function (y) { return '• ' + lab(y.ngay) + ' · ' + dong(y).slice(2); }));
      out.push({ id: 2100 + i, at: d.getTime(), title: tod.length ? '☕ ' + c.sang + ' · Hôm nay cần giao ' + tod.length + ' đơn' + (od.length ? ' + ' + od.length + ' quá hạn' : '') : '⚠️ ' + c.sang + ' · Còn ' + od.length + ' đơn quá hạn chưa giao', lines: lines });
    }
    return out;
  }
  function buildBT() {
    var c = cd(), BT_H = c.truoc; if (!c.onTruoc) return [];
    var now = Date.now(), end = now + 15 * 864e5, g = {}, open = lich.filter(function (x) { return x && !x.xong && /^\d{4}-\d{2}-\d{2}$/.test(x.ngay); });
    open.forEach(function (x) {
      var gio = /^\d{1,2}:\d{2}$/.test(x.gio || '') ? x.gio : BT_GIO, hm = gio.split(':');
      var t = new Date(x.ngay + 'T00:00'); t.setHours(+hm[0], +hm[1], 0, 0);
      var at = t.getTime() - BT_H * 36e5;
      if (at <= now + 30000 || at > end) return;
      (g[at] = g[at] || []).push(x);
    });
    return Object.keys(g).map(Number).sort().slice(0, 60).map(function (at, k) {
      var xs = g[at].sort(byWhen), x = xs[0], d = new Date(at + BT_H * 36e5);
      var when = x.gio ? 'lúc ' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ' ' + lab(x.ngay) : 'ngày ' + lab(x.ngay);
      var other = open.filter(function (y) { return y.ngay === x.ngay && xs.indexOf(y) < 0; }).sort(byWhen);
      var lines = ['Cần giao ' + when + ':'].concat(xs.map(dong));
      if (other.length) lines = lines.concat(['Cũng giao ' + lab(x.ngay) + ':']).concat(other.map(dong));
      return { id: 2000 + k, at: at, title: '⏰ Còn ' + BT_H + ' tiếng: giao ' + (xs.length > 1 ? xs.length + ' đơn' : x.ten) + ' ' + when, lines: lines };
    });
  }
  var askedFull = function () { try { return !!localStorage.getItem('caphe-fsi-asked'); } catch (e) { return true; } };
  async function checkFull(r) {
    if (!r || r.full !== false || askedFull()) return;
    try { localStorage.setItem('caphe-fsi-asked', '1'); } catch (e) {}
    if (confirm('Để báo thức giao hàng bật sáng màn hình và hiện danh sách đơn (cả khi đang khoá máy), hãy cho app quyền "Hiện thông báo toàn màn hình". Mở cài đặt ngay?')) {
      try { await TP.moQuyenBaoThuc({ loai: 'full' }); } catch (e) {}
    }
  }
  async function planBT() {
    var items = buildBT().concat(buildSang());
    if (TP && TP.datBaoThuc) {
      try { var r = await TP.datBaoThuc({ items: items }); checkFull(r); return []; } catch (e) {}
    }
    // bản cũ không có báo thức riêng: dùng thông báo thường
    await ensureBT();
    return items.map(function (o) {
      return { id: o.id, title: o.title, body: o.lines.slice(1, 3).join('\n') + (o.lines.length > 3 ? '\n…' : ''), largeBody: o.lines.join('\n'),
        channelId: btCh ? BT : CH, schedule: { at: new Date(o.at), allowWhileIdle: true }, extra: { go: 'lich-giao' } };
    });
  }
  async function ensureBT() {
    if (btCh) return;
    try { if (TP && TP.baoThuc) { await TP.baoThuc(); btCh = true; return; } } catch (e) {}
    try { await LN.createChannel({ id: BT, name: 'Báo thức giao hàng (trước 12 tiếng)', importance: 5, visibility: 1, vibration: true }); btCh = true; } catch (e) {}
  }
  // nút "Thử báo thức": kêu sau 5 giây với các đơn sắp giao
  async function thuBT() {
    if (!TP || !TP.thuBaoThuc) throw Object.assign(new Error('Bản app này chưa có báo thức. Cài bản APK mới.'), { code: 'host_unavailable' });
    if (LN) await ensurePerm();
    var open = lich.filter(function (x) { return x && !x.xong && /^\d{4}-\d{2}-\d{2}$/.test(x.ngay); }).sort(byWhen).slice(0, 12);
    var it = { title: '⏰ Thử báo thức: ' + (open.length ? open.length + ' đơn sắp giao' : 'chưa có đơn nào'), lines: ['Đơn sắp giao:'].concat(open.length ? open.map(function (y) { return '• ' + lab(y.ngay) + ' · ' + dong(y).slice(2); }) : ['• Chưa có đơn nào.']) };
    var r = await TP.thuBaoThuc({ item: it, sec: 5 });
    try { localStorage.removeItem('caphe-fsi-asked'); } catch (e) {}
    await checkFull(r);
    return r;
  }
  async function apply() {
    if (!LN || !(await ensurePerm())) return;
    try {
      var p = await LN.getPending();
      var ids = (p.notifications || []).map(function (n) { return { id: Number(n.id) }; }).filter(function (n) { return n.id >= 1000 && n.id < 3000; });
      if (ids.length) await LN.cancel({ notifications: ids });
    } catch (e) {}
    var list = build().concat(await planBT());
    if (list.length) await LN.schedule({ notifications: list });
  }
  if (LN) {
    try { LN.addListener('localNotificationActionPerformed', function () { location.hash = 'lich-giao'; }); } catch (e) {}
  }

  // ----- tiền vào tự động: đọc tin báo biến động số dư (Zalo, app ngân hàng) -----
  var TVP = P.TienVao || (typeof C.registerPlugin === 'function' ? C.registerPlugin('TienVao') : null);
  var tv = TVP ? {
    status: function () { return TVP.status().then(function (r) { return !!(r && r.on); }); },
    info: function () { return TVP.status().then(function (r) { return r || {}; }); },
    scan: function () { return TVP.scan ? TVP.scan().then(function (r) { return r || {}; }) : Promise.resolve({ ok: false }); },
    logs: function () { return TVP.logs ? TVP.logs().then(function (r) { return (r && r.items) || []; }) : Promise.resolve([]); },
    openSettings: function () { return TVP.openSettings(); },
    openAppInfo: function () { return TVP.openAppInfo(); },
    pending: function () { return TVP.pending().then(function (r) { return (r && r.items) || []; }); },
    ack: function (ids) { return TVP.ack({ ids: ids }); },
    on: function (cb) { try { TVP.addListener('tien', cb); } catch (e) {} }
  } : null;

  window.NATIVE = {
    tv: tv,
    bt: {
      thu: thuBT,
      get: cd,
      set: function (o) { try { localStorage.setItem(LBT, JSON.stringify(Object.assign(cd(), o || {}))); } catch (e) {} clearTimeout(tmr); return apply(); }
    },
    dl: dl,
    plan: function (l) { lich = (l || []).slice(); clearTimeout(tmr); tmr = setTimeout(function () { apply().catch(function () {}); }, 1500); }
  };
})();
