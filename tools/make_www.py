#!/usr/bin/env python3
"""Tạo www/index.html (bản chạy trong APK) từ app-goc.html (bản trên Claude).
Chạy: python3 tools/make_www.py"""
import pathlib, re, sys
root = pathlib.Path(__file__).resolve().parent.parent
s = (root / 'app-goc.html').read_text(encoding='utf-8')

def rep(a, b, first=False):
    """Thay a bằng b. first=True: chỉ thay chỗ đầu tiên (trang chính, không đụng mẫu bản xem offline)."""
    global s
    n = s.count(a)
    if n == 0 or (n > 1 and not first):
        sys.exit(f'Không tìm thấy đúng chỗ cần sửa ({n} lần): {a[:70]}')
    s = s.replace(a, b, 1)

# chạy offline: font, thư viện Excel nằm sẵn trong app
s, n = re.subn(r'<link rel="preconnect"[^>]*>\s*<link rel="preconnect"[^>]*>\s*<link href="https://fonts\.googleapis\.com[^>]*>', '<link rel="stylesheet" href="fonts.css">', s)
assert n == 1, 'font links'
rep('<script src="https://cdnjs.cloudflare.com/ajax/libs/xlsx/0.18.5/xlsx.full.min.js"></script>', '<script src="xlsx.full.min.js"></script>')
rep('content="width=device-width,initial-scale=1"', 'content="width=device-width,initial-scale=1,viewport-fit=cover"', first=True)
rep('</head>', '<script src="native.js"></script>\n</head>', first=True)

# chừa chỗ cho thanh trạng thái / thanh điều hướng của điện thoại
rep('</style>', '''.hd{padding-top:calc(clamp(20px,3vw,36px) + env(safe-area-inset-top,0px))}
body{padding-bottom:env(safe-area-inset-bottom,0px)}
.btcd{margin-top:14px;border-top:1px solid var(--line);padding-top:12px}.btcd h3{margin:0 0 8px;font-size:17px}
.btr{display:flex;align-items:center;flex-wrap:wrap;gap:8px;min-height:48px;font-weight:600}.btr input[type=checkbox]{width:22px;height:22px;flex:none}
.btr select,.btr input[type=time]{width:auto!important;flex:none;font:inherit;font-size:17px;padding:6px 10px;border-radius:10px;border:1px solid var(--line);background:var(--card);color:inherit;min-height:42px}
.btr select:disabled,.btr input:disabled{opacity:.45}
.nhp,.nhbt{margin-bottom:env(safe-area-inset-bottom,0px)}
.toast{bottom:calc(20px + env(safe-area-inset-bottom,0px))}
</style>''', first=True)
# lưu file qua bảng Chia sẻ của điện thoại
rep("use('downloads').then(d=>{", "(window.NATIVE?Promise.resolve(window.NATIVE.dl):use('downloads')).then(d=>{")
# thông báo nhắc giao trên điện thoại
rep("  lgChips();renderNhac();\n}\n", "  lgChips();renderNhac();if(window.NATIVE)window.NATIVE.plan(lich);\n}\n")
# chữ hiển thị
rep("st('Đang lưu tạm trên trình duyệt này (mở trên claude.ai để lưu online)');", "st('Dữ liệu lưu trên điện thoại này');")
rep("$('#foot').textContent='Dữ liệu đang lưu trên trình duyệt này, chưa đồng bộ online.';", "$('#foot').textContent='Dữ liệu lưu trong app trên điện thoại này. Gỡ app hoặc xoá dữ liệu app sẽ mất sổ, nên tải file sao lưu định kỳ.';")
a = s.index('<div class="card bk" id="multi">')
b = s.index('\n  </div>', s.index('id="inst"')) + len('\n  </div>')
s = s[:a] + '''<div class="card bk" id="multi">
    <div class="qh"><h2>App trên điện thoại</h2><button type="button" class="qm ql" aria-expanded="false" aria-controls="wApp" aria-label="Hướng dẫn">?</button></div>
    <p class="note">Dữ liệu lưu ngay trên điện thoại này, dùng được cả khi không có mạng.</p>
    <div class="why whyl" id="wApp" hidden><p>Dữ liệu không tự đồng bộ với link Claude hay máy khác.</p>
    <ol class="steps">
      <li><b>Chuyển dữ liệu từ link Claude sang:</b> trên link Claude vào Sao lưu → Tải file sao lưu, gửi file sang điện thoại (Zalo, Drive...), rồi ở app này bấm "Chọn file sao lưu".</li>
      <li><b>Nhắc giao hàng:</b> app tự báo lúc 7h sáng và 8h tối nếu có đơn. Ngoài ra có <b>báo thức hàng ngày lúc 6h sáng</b> và <b>báo thức trước giờ hẹn giao 12 tiếng</b> (chỉnh giờ ở mục Hẹn giờ báo thức bên dưới): điện thoại kêu chuông báo thức liên tục, bật sáng màn hình và hiện danh sách đơn cần giao, cho tới khi bấm <b>Tắt</b> hoặc <b>Báo lại 10 phút</b>. Đơn không ghi giờ thì tính là giao lúc 7h sáng, nên báo lúc 7h tối hôm trước. Cho phép thông báo, quyền "Báo thức và lời nhắc" và "Hiện thông báo toàn màn hình" khi app hỏi.</li>
      <li><b>Cập nhật app:</b> cài file APK mới đè lên bản cũ, dữ liệu vẫn giữ nguyên. Đừng gỡ app trước khi cài.</li>
    </ol></div>
    <div class="btcd">
      <h3>⏰ Hẹn giờ báo thức</h3>
      <label class="btr"><input type="checkbox" id="btOnT"> <span>Báo trước giờ hẹn giao</span> <select id="btT"><option value="1">1</option><option value="2">2</option><option value="3">3</option><option value="6">6</option><option value="12">12</option><option value="24">24</option></select> <span>tiếng</span></label>
      <label class="btr"><input type="checkbox" id="btOnS"> <span>Báo hàng ngày lúc</span> <input type="time" id="btS" value="06:00"></label>
      <p class="note">Báo thức kêu chuông liên tục và hiện danh sách đơn cần giao. Báo hàng ngày chỉ kêu khi hôm đó có đơn cần giao hoặc còn đơn quá hạn. Đơn không ghi giờ tính là giao lúc 7h sáng.</p>
      <div class="acts"><button type="button" class="btn gh" id="btThu">⏰ Thử báo thức (kêu sau 5 giây)</button></div>
      <p class="note" id="btMsg"></p>
    </div>
    <input id="appUrl" hidden><button id="cpUrl" hidden></button><button id="inst" hidden></button>
  </div>''' + s[b:]
_i = s.rindex('</body>')
s = s[:_i] + '''<script>
(function(){var g=function(i){return document.getElementById(i)},B=window.NATIVE&&window.NATIVE.bt;if(!B||!B.get||!g('btT'))return;
var c=B.get(),T=g('btT');if(![].some.call(T.options,function(o){return +o.value===c.truoc})){var o=document.createElement('option');o.value=o.textContent=c.truoc;T.appendChild(o)}
T.value=String(c.truoc);g('btOnT').checked=c.onTruoc;g('btS').value=c.sang;g('btOnS').checked=c.onSang;
var sync=function(){T.disabled=!g('btOnT').checked;g('btS').disabled=!g('btOnS').checked};sync();
var save=function(){sync();var v={truoc:+T.value,onTruoc:g('btOnT').checked,sang:g('btS').value||'06:00',onSang:g('btOnS').checked};Promise.resolve(B.set(v)).catch(function(){});
 g('btMsg').textContent='Đã lưu: '+[v.onTruoc?'báo trước giờ giao '+v.truoc+' tiếng':'',v.onSang?'báo hàng ngày lúc '+v.sang:''].filter(Boolean).join(' và ')+(v.onTruoc||v.onSang?'.':'đã tắt báo thức.')};
['btT','btOnT','btS','btOnS'].forEach(function(i){g(i).addEventListener('change',save)})})();
(function(){var b=document.getElementById('btThu'),m=document.getElementById('btMsg');if(!b)return;
b.onclick=async function(){m.textContent='';try{var r=await window.NATIVE.bt.thu();m.textContent='Đã đặt. Tắt màn hình chờ 5 giây để xem báo thức.'+(r&&r.full===false?' Máy chưa cho hiện toàn màn hình nên báo thức chỉ hiện ở thanh thông báo.':'')+(r&&r.exact===false?' Chưa bật quyền "Báo thức và lời nhắc" nên có thể báo trễ.':'')}catch(e){m.textContent=(e&&e.message)||'Không đặt được báo thức.'}}})();
</script>
''' + s[_i:]
(root / 'www' / 'index.html').write_text(s, encoding='utf-8')
print('Đã tạo www/index.html')
