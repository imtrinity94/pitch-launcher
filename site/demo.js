'use strict'
const $ = (s, r = document) => r.querySelector(s), $$ = (s, r = document) => [...r.querySelectorAll(s)]
const screen = $('#screen'), phone = $('#phone'), live = $('#live')
const calm = matchMedia('(prefers-reduced-motion:reduce)').matches

/* ---- What the made-up phone holds ---- */
const G = { // simple drawings, 24 by 24
  mail: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M4 7l8 6 8-6"/>', video: '<rect x="3" y="5" width="18" height="14" rx="4"/><path class="f" d="M10 9l5 3-5 3z"/>',
  shop: '<path d="M5 9h14l-1 11H6zM9 9V7a3 3 0 0 1 6 0v2"/>', contacts: '<circle cx="12" cy="8" r="4"/><path d="M4 20c1-4 4-6 8-6s7 2 8 6"/>', files: '<path d="M3 6h6l2 2h10v11H3z"/>', notes: '<path d="M5 3h14v18H5zM9 8h6M9 12h6M9 16h3"/>',
  photos: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M4 18l5-6 4 4 3-3 4 4"/><circle class="f" cx="16" cy="9" r="1.6"/>', maps: '<path d="M12 21c-4-5-6-8-6-11a6 6 0 0 1 12 0c0 3-2 6-6 11z"/><circle class="f" cx="12" cy="10" r="2"/>', phone: '<path d="M6 3h3l2 5-2.500 1.500a12 12 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z"/>',
  messages: '<path d="M4 4h16v12H10l-5 4v-4H4z"/>', music: '<path d="M9 18V5l11-2v13"/><circle class="f" cx="6.500" cy="18" r="2.700"/><circle class="f" cx="17.500" cy="16" r="2.700"/>', weather: '<circle cx="9" cy="8" r="3.500"/><path d="M8 19h9a3.500 3.500 0 0 0 0-7 5 5 0 0 0-9 1 3 3 0 0 0 0 6z"/>',
  browser: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c5 5 5 13 0 18M12 3c-5 5-5 13 0 18"/>', camera: '<path d="M3 7h4l2-3h6l2 3h4v12H3z"/><circle cx="12" cy="13" r="3.500"/>', calendar: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>',
  wallet: '<rect x="3" y="6" width="18" height="13" rx="2"/><path d="M3 10h18M15 15h3"/>', clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>', books: '<path d="M12 6c-3-2-6-2-9-1v14c3-1 6-1 9 1 3-2 6-2 9-1V5c-3-1-6-1-9 1zM12 6v14"/>', recorder: '<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>', settings: '<circle cx="12" cy="12" r="3"/><path d="M12 3v4M12 17v4M3 12h4M17 12h4M5.600 5.600l2.900 2.900M15.500 15.500l2.900 2.900M5.600 18.400l2.900-2.900M15.500 8.500l2.900-2.900"/>',
}
const APPS = [['Mail', '#ff6b5e', 'mail'], ['Video', '#ff4d4d', 'video'], ['Shop', '#ff7a2b', 'shop'], ['Contacts', '#ff9a4d', 'contacts'], ['Files', '#ffb84d', 'files'], ['Notes', '#ffd23f', 'notes'], ['Photos', '#d8e04a', 'photos'], ['Maps', '#6fdc5b', 'maps'], ['Phone', '#4ade80', 'phone'], ['Messages', '#2fe07a', 'messages'], ['Music', '#2fd9a0', 'music'], ['Weather', '#3fd0c9', 'weather'], ['Browser', '#5ab8ff', 'browser'], ['Camera', '#5aa0ff', 'camera'], ['Calendar', '#6d8dff', 'calendar'], ['Wallet', '#8a7dff', 'wallet'], ['Clock', '#a78bfa', 'clock'], ['Books', '#d07dff', 'books'], ['Recorder', '#ff6fa8', 'recorder'], ['Settings', '#c4c4c4', 'settings']]
const app = (n) => APPS.find((a) => a[0] === n)
const REST = [['Wi-Fi', 'Settings'], ['Bluetooth', 'Settings'], ['Battery saver', 'Settings'], ['Display brightness', 'Settings'], ['Sound volume', 'Settings'], ['Priyanka', 'Contact'], ['Priyanka: On my way', 'Message'], ['Your parcel arrives today', 'Message'], ['Home', 'Maps'], ['Mark all as read', 'Mail'], ['New event', 'Calendar']]
const TRACKS = ['Night Bus, Paper Lanterns', 'Low Tide, The Quiet Hours', 'Second Floor, Mira Vale']
const NEWS = [['The library that lends out telescopes', 'One town swapped its late fees for a shed full of lenses, and a waiting list followed.', 'The Slow Week, 12 min. ago'], ['Why old maps put east at the top', '', 'Atlas Notes, 40 min. ago'], ['A night train returns after twenty years', '', 'Platform Nine, 1 hr. ago'], ['How to repair a kettle, and when not to', '', 'Fix It Twice, 2 hr. ago'], ['The village that moved uphill, house by house', '', 'The Slow Week, 3 hr. ago']]
const FACES = [['Metropolis', 'Metropolis', 800, -.055], ['Plex', 'clock_plex', 400, -.02], ['Anton', 'clock_anton', 400, 0], ['League Gothic', 'clock_league', 400, 0], ['Sofia', 'clock_sofia', 400, 0], ['Unbounded', 'clock_unbounded', 400, -.02], ['Fredoka', 'clock_fredoka', 400, -.03], ['Fraunces', 'clock_fraunces', 400, 0], ['Bodoni', 'clock_bodoni', 400, 0], ['Instrument', 'clock_instrument', 400, -.02], ['Outfit, thin', 'clock_outfit', 400, -.03], ['Barlow, thin', 'clock_barlow', 400, 0], ['Doto, dots', 'clock_doto', 400, 0]]
const TINTS = [['Plain', ''], ['Sand', '#e9b872'], ['Orange', '#ff7a2b'], ['Red', '#ff4d4d'], ['Pink', '#ff6fa8'], ['Violet', '#a78bfa'], ['Blue', '#5aa9ff'], ['Teal', '#3fd0c9'], ['Green', '#4ade80']]
const LIGHTS = [['paper', 'Plain white', '#fff'], ['snow', 'Snow', '#c7d8ea'], ['eclipse', 'Eclipse', '#ff8a1f'], ['ridge', 'Ridge', '#1f466c'], ['terrace', 'Terrace', '#17603a'], ['current', 'Current', '#2b56c8'], ['fern', 'Fern', '#2f7a47'], ['coral', 'Coral', '#e2483b'], ['poppy', 'Poppy', '#b81a14'], ['grain', 'Grain', '#8a4520'], ['balloon', 'Balloon', '#b3261e'], ['bamboo', 'Bamboo', '#3b7d45'], ['morpho', 'Butterfly', '#1f6fe0'], ['whale', 'Whale', '#14304d'], ['cactus', 'Cactus', '#246b45'], ['tulip', 'Tulips', '#6d329c'], ['flamingo', 'Flamingo', '#e85a8c'], ['sail', 'Sailboat', '#c8352b'], ['fuji', 'Fuji', '#27476e'], ['sakura', 'Blossom', '#e8709c'], ['monstera', 'Monstera', '#1f6b42'], ['giraffe', 'Giraffe', '#e3a04a'], ['elephant', 'Elephant', '#6b829e'], ['penguin', 'Penguins', '#1f2e3f'], ['pagoda', 'Pagoda', '#b3261e'], ['bicycle', 'Bicycle', '#1f8a7a'], ['teapot', 'Tea', '#24708f'], ['pines', 'Pines', '#1d4f4c'], ['lavender', 'Lavender', '#8460cc'], ['sunflower', 'Sunflower', '#e89a14'], ['strawberry', 'Strawberry', '#d42a33'], ['toucan', 'Toucan', '#f0941f'], ['fox', 'Fox', '#e0742a'], ['hummingbird', 'Hummingbird', '#1f9a6a'], ['lemon', 'Lemons', '#f2bd1d'], ['umbrella', 'Umbrella', '#d4343f'], ['kite', 'Kite', '#1f6fa8'], ['paperboat', 'Paper boats', '#e0503c'], ['windmill', 'Windmill', '#8a4a2c'], ['olive', 'Olives', '#55733c'], ['maple', 'Maple', '#cf3a1f'], ['swan', 'Swan', '#9fb0c6'], ['rickshaw', 'Rickshaw', '#f0b424'], ['mango', 'Mango', '#eda21c'], ['guitar', 'Guitar', '#d98a2c'], ['camera', 'Camera', '#b5613a'], ['cat', 'Cat', '#38424f'], ['hibiscus', 'Hibiscus', '#d42a50'], ['pineapple', 'Pineapple', '#e39a1c'], ['ladybird', 'Ladybird', '#d4281f'], ['hills', 'Hills', '#c27a84']]
const WALLS = [['none', 'Plain black', '#000'], ['dune', 'Dune', '#e9b872'], ['giant', 'Giant', '#ff7a2b'], ['summit', 'Summit', '#cfe8ff'], ['canyon', 'Canyon', '#e0532f'], ['tide', 'Tide', '#25b5cf'], ['leaf', 'Leaf', '#3cd68a'], ['lava', 'Lava', '#ffb21e'], ['bloom', 'Bloom', '#ff6fae'], ['rings', 'Rings', '#f0c98a'], ['moon', 'Moon', '#dcd5c5'], ['aurora', 'Aurora', '#17a673'], ['jelly', 'Jellyfish', '#ff95ca'], ['koi', 'Koi', '#ff6a2b'], ['comet', 'Comet', '#58abef'], ['citrus', 'Citrus', '#ffa62e'], ['saturn', 'Saturn', '#f4c987'], ['lighthouse', 'Lighthouse', '#d8392b'], ['lantern', 'Lanterns', '#ff8a2a'], ['city', 'City', '#ffd36b'], ['owl', 'Owl', '#8a5a34'], ['volcano', 'Volcano', '#ff5a1c'], ['tent', 'Camp', '#ff9b3c'], ['rocket', 'Rocket', '#e0362f'], ['astronaut', 'Astronaut', '#2f7fd1'], ['fireworks', 'Fireworks', '#ff4f7b'], ['lotus', 'Lotus', '#ec86b5'], ['feather', 'Peacock', '#1fb58a'], ['vinyl', 'Vinyl', '#ff5a3c'], ['orbits', 'Orbits', '#ffb33c'], ['dandelion', 'Dandelion', '#eef2f7'], ['mushroom', 'Mushrooms', '#2bd0d0'], ['turtle', 'Turtle', '#2f9a72'], ['manta', 'Manta', '#4f8fc4'], ['angler', 'Deep sea', '#8ff5dc'], ['kiwi', 'Kiwi', '#7cc135'], ['melon', 'Melon', '#ff4f5e'], ['crystal', 'Crystal', '#8f5cf0'], ['fan', 'Fan', '#b8242a'], ['crane', 'Paper crane', '#dfe3ec'], ['sunset', 'Sunset', '#ff7452'], ['island', 'Island', '#2fae6a'], ['galaxy', 'Galaxy', '#a05ad0'], ['chilli', 'Chilli', '#e62e24'], ['coffee', 'Coffee', '#a5642e'], ['ramen', 'Ramen', '#eaa64a'], ['honey', 'Honey', '#ffb31f'], ['diya', 'Diya', '#ffad33'], ['rangoli', 'Rangoli', '#d6246e'], ['cassette', 'Cassette', '#ff7a2b'], ['bulb', 'Bulb', '#ffd24a']]

const S = { view: 'home', wide: false, theme: 'black', walls: { black: 'dune', white: 'snow' }, get wall() { return this.walls[this.theme] }, q: '', face: 0, lay: 'line', fill: 'solid', tint: 0, playing: true, track: 0, timer: 0, tool: '', alarm: 390, on: true, spent: 0, locked: false, app: '', chat: [['Did you get the tickets?', 0], ['Yes, both of them', 1], ['Leaving now', 0], ['Wait for me at the gate', 0], ['On my way', 0]], shots: [], dial: '', film: false,
  note: 'For the trip\n\nCharger\nWarm socks\nThe good camera\n\nAsk Priyanka about the keys',
  todo: [['Book the train', 0], ['Call the plumber', 0], ['Water the plants', 1]], news: { Messages: [3, 'Priyanka: On my way'], Mail: [12, 'Your ticket for Friday'] },
  recent: ['Messages', 'Browser', 'Music', 'Mail', 'Camera'], usual: ['Maps', 'Notes', 'Calendar', 'Weather', 'Books', 'Wallet'], pins: ['Phone', 'Photos'] }
const art = {} // wallpapers already loaded

/* ---- The clock, drawn by the height of its digits like the app does ---- */
const pen = document.createElement('canvas').getContext('2d')
function metrics(f) { // at a text size of 100
  pen.font = `${f[2]} 100px "${f[1]}"`
  const m = (t) => pen.measureText(t), w = (t) => m(t).width + f[3] * 100 * t.length
  return { d: m('0').actualBoundingBoxAscent, cap: m('T').actualBoundingBoxAscent, up: m('Tdfhk').actualBoundingBoxAscent, down: m('gy').actualBoundingBoxDescent, w, one: Math.max(...'0123456789'.split('').map(w)), left: (t) => -m(t).actualBoundingBoxLeft }
}
const ONES = ' one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen'.split(' '), TENS = ['', '', 'twenty', 'thirty', 'forty', 'fifty']
const hourWord = (h) => { const w = ONES[(h + 11) % 12 + 1]; return w[0].toUpperCase() + w.slice(1) }
const minWord = (m) => m === 0 ? 'o’clock' : m < 10 ? 'oh ' + ONES[m] : m < 20 ? ONES[m] : TENS[m / 10 | 0] + (m % 10 ? '-' + ONES[m % 10] : '')
function clockSvg(h, m, { face = 0, lay = 'line', fill = 'solid', tint = '' } = {}, room = 335, most = 92, thin = 2) {
  const f = FACES[face], k = metrics(f), hh = String((h + 11) % 12 + 1), mm = String(m).padStart(2, '0')
  const c = tint || 'currentColor', two = fill === 'two'
  const paint = (second) => { const col = two ? (second ? tint || '#9a9a9a' : 'currentColor') : c, line = fill === 'outline' || (fill === 'half' && second); return line ? `fill="none" stroke="${col}" stroke-width="${thin}" stroke-linejoin="round"` : `fill="${col}"` }
  let s, H, body
  const attr = () => `font-family="${f[1]}" font-weight="${f[2]}" font-size="${(100 * s).toFixed(2)}" letter-spacing="${(f[3] * 100 * s).toFixed(2)}"`
  const T = (t, x, y, second) => `<text x="${x.toFixed(1)}" y="${y.toFixed(1)}" ${attr()} ${paint(second)}>${t}</text>`
  if (lay === 'words') {
    const a = hourWord(h), b = minWord(m), long = Math.max(...['Eleven', 'Twelve', 'thirty-seven', 'twenty-seven', 'forty-eight'].map(k.w))
    s = Math.min(most * .62 / k.cap, room / long); const step = (k.up + k.down) * .97 * s
    H = k.up * s + step + k.down * s; body = T(a, -k.left(a) * s, k.up * s, 0) + T(b, -k.left(b) * s, k.up * s + step, 1)
  } else if (lay === 'stack') {
    s = Math.min(most / k.d, room / (k.one * 2)); H = k.d * 2.13 * s
    body = T(hh, -k.left(hh) * s, k.d * s, 0) + T(mm, -k.left(mm) * s, H, 1)
  } else {
    s = Math.min(most / k.d, room / (k.one * (hh.length + 2) + k.w(':'))); H = k.d * s
    const x = -k.left(hh) * s; body = T(hh + ':', x, H, 0) + T(mm, x + k.w(hh + ':') * s, H, 1)
  }
  return `<svg width="${room}" height="${H.toFixed(1)}" viewBox="0 0 ${room} ${H.toFixed(1)}" aria-hidden="true">${body}</svg>`
}

/* ---- Screens ---- */
const glyph = (n) => { const a = app(n); return `<svg class="gl2" viewBox="0 0 24 24" style="--c:${tone(a[1])}" aria-hidden="true">${G[a[2]]}</svg>` }
const white = () => S.theme === 'white'
const tone = (c) => white() ? `color-mix(in srgb, ${c} 58%, #000)` : c
const ampm = (m) => `${(m / 60 + 11 | 0) % 12 + 1}:${String(m % 60).padStart(2, '0')} ${m < 720 ? 'am' : 'pm'}`
const PAUSE = '<svg viewBox="0 0 24 24"><path d="M6 4h4v16H6zM14 4h4v16h-4z"/></svg>', PLAY = '<svg viewBox="0 0 24 24"><path d="M7 4l13 8-13 8z"/></svg>', NEXT = '<svg viewBox="0 0 24 24"><path d="M4 4l11 8-11 8zM16 4h4v16h-4z"/></svg>'
const left = () => { const s = Math.max(0, Math.ceil((S.timer - Date.now()) / 1000)); return `${s / 60 | 0}:${String(s % 60).padStart(2, '0')}` }

function line(n, small) {
  const w = S.news[n], music = n === 'Music' && !small, c = tone(app(n)[1])
  const info = music ? TRACKS[S.track] : w && !small ? w[1] : ''
  return `<div class="ap${w ? ' new' : ''}" style="--c:${c}"><button class="go" data-a="open" data-v="${n}">${n}${info ? `<em>${info}</em>` : ''}</button>` +
    (music ? `<button class="ic" data-a="toggle" aria-label="${S.playing ? 'Pause' : 'Play'}">${S.playing ? PAUSE : PLAY}</button><button class="ic" data-a="next" aria-label="Next track">${NEXT}</button>` : w ? `<span class="ct" aria-label="${w[0]} new">${w[0]}</span>` : '') + '</div>'
}
function home() {
  const d = new Date(), h = d.getHours(), open = S.todo.map((t, i) => [...t, i]).filter((t) => !t[1])
  const style = { face: S.face, lay: S.lay, fill: S.fill, tint: TINTS[S.tint][1] && tone(TINTS[S.tint][1]) }
  const tools = S.tool === 'timer' ? [5, 10, 15, 25, 45].map((n) => `<button class="num" data-a="start" data-v="${n}">${n}</button>`).join('') + `<button class="sub" data-a="tool" data-v="${S.timer ? 'stop' : ''}">${S.timer ? 'Stop' : 'Cancel'}</button>`
    : S.tool === 'alarm' ? `<button class="num" data-a="step" data-v="-5" aria-label="Earlier">−</button><b>${ampm(S.alarm)}</b><button class="num" data-a="step" data-v="5" aria-label="Later">+</button><button data-a="set">Set</button><button class="sub" data-a="tool" data-v="">Cancel</button>`
    : `<button data-a="tool" data-v="alarm">${S.on ? 'Alarm ' + ampm(S.alarm) : 'Set alarm'}</button><button data-a="tool" data-v="timer">${S.timer ? 'Timer <span data-left>' + left() + '</span>' : 'Start timer'}</button><em class="sub">2 h 48 min</em>`
  const head = `<div class="ck" data-hold="clock" role="button" tabindex="0" data-a="clock" aria-label="Clock. Press to restyle it">${clockSvg(h, d.getMinutes(), style, S.wide ? 330 : 345)}</div><div class="date">${d.toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long' }).replace(',', '')}</div><div class="tools">${tools}</div>`
  const todo = `<button class="hd" data-a="todo"><span>To do</span><span>Add</span></button>` + open.slice(0, 2).map((t) => `<button class="tk" data-a="tick" data-v="${t[2]}"><i></i><span>${esc(t[0])}</span></button>`).join('')
  const tall = S.lay === 'line' ? 5 : 3
  // Whatever plays is always on home, as in the app.
  const most = S.wide ? 6 : tall, top = S.recent.slice(0, most), rec = top.includes('Music') ? top : ['Music', ...S.recent].slice(0, most)
  const lists = `<div class="hd">Pinned</div><div class="two2">${S.pins.map((n) => line(n, 1)).join('')}</div><div class="hd">Recent</div>${rec.map((n) => line(n)).join('')}<div class="hd">Usually around ${(h + 11) % 12 + 1} ${h < 12 ? 'am' : 'pm'}</div>${S.usual.filter((n) => !rec.includes(n)).slice(0, S.wide ? 5 : 3).map((n) => line(n)).join('')}`
  const up = `<button class="up" data-a="apps">Swipe up to search</button>`
  return S.wide ? `<div class="cols"><div>${head}${todo}</div><div>${lists}</div></div>${up}` : `<div class="main">${head}${todo}${lists}</div>${up}`
}
const esc = (s) => s.replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]))
const bar = () => { const d = new Date(); return `<div class="bar"><span>${(d.getHours() + 11) % 12 + 1}:${String(d.getMinutes()).padStart(2, '0')}</span><svg viewBox="0 0 26 14" aria-hidden="true"><rect x=".75" y=".75" width="21.500" height="12.500" rx="3" fill="none" stroke="currentColor" stroke-width="1.500"/><path fill="currentColor" d="M3 3h14v8H3zM23.500 5h2v4h-2z"/></svg></div>` }
const IN = { Contact: 'Contacts', Message: 'Messages' }
function found() {
  const q = S.q.trim().toLowerCase(), hit = (n) => n.toLowerCase().split(/[ -]/).some((w) => w.startsWith(q)) || (q.length > 2 && n.toLowerCase().includes(q))
  const a = APPS.filter((x) => !q || hit(x[0]))
  let out = `<div class="gr">${a.map(([n]) => `<button data-a="open" data-v="${n}" aria-label="${n}">${glyph(n)}${q ? `<span>${n}</span>` : ''}</button>`).join('')}</div>`
  if (q) out += `<div class="rs">${[...REST.filter((r) => hit(r[0])), [esc(S.q.trim()), 'Search the web'], [esc(S.q.trim()), 'Play Store']].map(([n, w]) => `<button data-a="${app(IN[w] || w) ? 'open' : 'say'}" data-v="${app(IN[w] || w) ? IN[w] || w : w === 'Search the web' ? 'Searches the web' : 'Opens ' + w}">${n}<small>${w}</small></button>`).join('')}</div>`
  return out
}
const views = {
  apps: () => `<div class="top"><input id="q" aria-label="Search" placeholder="Search" autocomplete="off" autocapitalize="none" spellcheck="false" inputmode="none"><button class="sub" data-a="home">Close</button></div><div class="scroll" id="found">${found()}</div><div class="keys">${['qwertyuiop', 'asdfghjkl', 'zxcvbnm'].map((r, i) => `<div>${[...r].map((k) => `<button data-a="key" data-v="${k}" tabindex="-1">${k}</button>`).join('')}${i === 2 ? '<button class="m" data-a="key" data-v="del" tabindex="-1">Delete</button>' : ''}</div>`).join('')}<div><button class="w" data-a="key" data-v=" " tabindex="-1">space</button><button class="m" data-a="key" data-v="go" tabindex="-1">Open</button></div></div>`,
  todo: () => `<div class="top"><input id="t" aria-label="Add a task" placeholder="Add a task" autocomplete="off"><button class="sub" data-a="add">Done</button></div><div class="scroll">${S.todo.map((t, i) => [t, i]).sort((a, b) => a[0][1] - b[0][1]).map(([t, i]) => `<button class="tk${t[1] ? ' done' : ''}" data-a="tick" data-v="${i}"><i></i><span>${esc(t[0])}</span></button>`).join('')}</div>`,
  clock: () => {
    const d = new Date(), h = d.getHours(), m = d.getMinutes(), t = TINTS[S.tint][1] && tone(TINTS[S.tint][1]), st = { face: S.face, lay: S.lay, fill: S.fill, tint: t }
    const opt = (k, all) => `<div class="opt">${all.map(([v, n]) => `<button data-a="style" data-k="${k}" data-v="${v}" aria-pressed="${S[k] === v}">${n}</button>`).join('')}</div>`
    return `<div class="top"><b>Clock</b><button data-a="home">Done</button></div><div style="padding:18px 0;border-bottom:1px solid var(--l)">${clockSvg(h, m, st, 345)}</div><div class="scroll"><div class="sub">Layout</div>${opt('lay', [['line', 'One line'], ['stack', 'Stacked'], ['words', 'In words']])}<div class="sub" style="margin-top:8px">Style</div>${opt('fill', [['solid', 'Solid'], ['outline', 'Outline'], ['half', 'Half outline'], ['two', 'Two tone']])}<div class="sub" style="margin-top:8px">Colour</div><div class="dots">${TINTS.map(([n, c], i) => `<button data-a="style" data-k="tint" data-v="${i}" aria-label="${n}" aria-pressed="${S.tint === i}"><i style="--c:${c ? tone(c) : 'var(--i)'}"></i></button>`).join('')}</div><div class="sub" style="margin-top:8px">Font</div><div class="fg">${FACES.map((f, i) => `<button data-a="style" data-k="face" data-v="${i}" aria-pressed="${S.face === i}">${clockSvg(h, m, { ...st, face: i, lay: 'line' }, 138, 46, 1.2)}${f[0]}</button>`).join('')}</div></div>`
  },
  feed: () => `<div class="top"><b style="font-size:32px">The Hinge Times</b><button class="sub" data-a="home">Home</button></div><div class="scroll">${NEWS.map(([t, d, s]) => `<div class="st"><h4>${t}</h4>${d ? `<p>${d}</p>` : ''}<small>${s}</small></div>`).join('')}</div>`,
}
/* ---- The made-up apps: tap one and it opens ---- */
const rows = (l) => `<div class="scroll">${l.map(([t, s, r, a]) => { const x = `<span><b>${t}</b>${s ? `<small>${s}</small>` : ''}</span>${r ? `<em>${r}</em>` : ''}`; return a ? `<button class="rw" data-a="${a[0]}" data-v="${a[1]}">${x}</button>` : `<div class="rw">${x}</div>` }).join('')}</div>`
const shot = (n) => `<img src="walls/${n}.svg" alt="" draggable="false">`
const SCENES = ['summit', 'dune', 'canyon', 'tide', 'fern', 'poppy']
const INSIDE = {
  Messages: () => `<div class="sub nm2">Priyanka</div><div class="scroll chat">${S.chat.map(([t, me]) => `<p class="${me ? 'me' : ''}">${esc(t)}</p>`).join('')}</div><div class="wr"><input id="c" aria-label="Write to Priyanka" placeholder="Write a message" autocomplete="off"><button data-a="send">Send</button></div>`,
  Music: () => { const [t, by] = TRACKS[S.track].split(', '), c = ['#5aa9ff', '#3fd0c9', '#ff7a2b'][S.track]; return `<div class="mu"><svg viewBox="0 0 300 300" aria-hidden="true"><rect width="300" height="300" fill="${c}"/>${[130, 104, 78, 52, 26].map((r, i) => `<circle cx="${[210, 90, 150][S.track]}" cy="${[90, 210, 150][S.track]}" r="${r}" fill="${i % 2 ? c : '#000'}"/>`).join('')}</svg><h4>${t}</h4><div class="sub">${by}</div><div class="pg"><i style="width:${[38, 12, 61][S.track]}%"></i></div><div class="mc"><button class="back" data-a="prev" aria-label="Previous track">${NEXT}</button><button data-a="toggle" aria-label="${S.playing ? 'Pause' : 'Play'}">${S.playing ? PAUSE : PLAY}</button><button data-a="next" aria-label="Next track">${NEXT}</button></div></div>` },
  Camera: () => `<div class="cam">${shot(SCENES[S.shots.length % SCENES.length])}</div><div class="sh"><span class="sub">${S.shots.length ? S.shots.length + ' taken' : ''}</span><button data-a="snap" aria-label="Take a photo"></button><button data-a="open" data-v="Photos">Photos</button></div>`,
  Photos: () => `<div class="scroll"><div class="ph">${[...S.shots, 'dune', 'leaf', 'snow', 'coral', 'rings', 'terrace', 'lava', 'ridge', 'bloom'].map(shot).join('')}</div></div>`,
  Maps: () => `<div class="map"><svg viewBox="0 0 355 600" aria-hidden="true"><g fill="none" stroke="var(--l)" stroke-width="10"><path d="M-390 140L750 -10M-390 310L750 130M-390 490L750 280M-390 600L750 480M54 -110L106 710M186 -110L219 710M295 -110L335 710M-190 -110L-140 710M-60 -110L-20 710M410 -110L450 710M540 -110L570 710"/></g><path d="M-390 520C-250 420 -120 520 -10 480C90 440 150 500 230 460S330 420 370 430S600 480 750 400" fill="none" stroke="var(--c)" stroke-opacity=".3" stroke-width="26"/><path d="M92 505L82 405L204 382L196 217L313 199" fill="none" stroke="var(--c)" stroke-width="7" stroke-linejoin="round" stroke-linecap="round"/><circle cx="92" cy="505" r="10" fill="var(--p)" stroke="var(--i)" stroke-width="5"/><path d="M313 199c-15-19-23-31-23-44a23 23 0 0 1 46 0c0 13-8 25-23 44z" fill="var(--c)"/><circle cx="313" cy="155" r="8" fill="var(--p)"/></svg></div><div class="rw"><span><b>Home</b><small>By the river road</small></span><em>12 min</em></div>`,
  Notes: () => `<textarea id="n" aria-label="Note" spellcheck="false">${esc(S.note)}</textarea>`,
  Calendar: () => { const d = new Date(), y = d.getFullYear(), m = d.getMonth(), off = (new Date(y, m, 1).getDay() + 6) % 7, days = new Date(y, m + 1, 0).getDate(); return `<div class="mo">${d.toLocaleDateString('en-GB', { month: 'long', year: 'numeric' })}</div><div class="cg">${[...'MTWTFSS'].map((x) => `<span class="sub">${x}</span>`).join('')}${'<span></span>'.repeat(off)}${Array.from({ length: days }, (_, i) => `<span${i + 1 === d.getDate() ? ' class="now"' : ''}>${i + 1}</span>`).join('')}</div>${rows([['Dentist', 'Today', '4:30 pm'], ['Train to the coast', 'Friday', '7:40 am'], ['Dinner with Rahul', 'Saturday', '8 pm']])}` },
  Weather: () => `<div class="wx">24°</div><div class="mo">Clear, with a light wind</div>${rows([['Today', 'Clear', '24° 13°'], ['Tomorrow', 'Clear', '25° 13°'], ['Day after', 'Some cloud', '22° 12°'], ['Then', 'Light rain', '19° 11°'], ['Later', 'Clear again', '23° 12°']])}`,
  Phone: () => `<div class="dl" aria-live="polite">${esc(S.dial) || '<span class="sub">Type a number</span>'}</div><div class="pad">${[...'123456789*0#'].map((k) => `<button data-a="dial" data-v="${k}">${k}</button>`).join('')}</div><div class="cl"><button data-a="dial" data-v="del">Delete</button><button class="ok" data-a="call" data-v="">Call</button></div>`,
  Contacts: () => rows(['Aarav Mehta', 'Isha Kapoor', 'Priyanka', 'Rahul Sen', 'Tara Bose', 'Vikram Das'].map((n) => [n, '', 'Call', ['call', n]])),
  Mail: () => rows([['Your ticket for Friday', 'Coast Rail', '9:12'], ['Your parcel arrives today', 'Parcel Post', '8:40'], ['Notes from Monday', 'Isha Kapoor', 'Mon'], ['The library newsletter', 'Town Library', 'Sun'], ['Your bill is ready', 'City Power', 'Sat']]),
  Clock: () => `${rows([['Alarm', S.on ? 'On' : 'Off', ampm(S.alarm), ['flip', '']], ['Timer', S.timer ? 'Tap to stop' : 'Tap to start 5 minutes', S.timer ? `<span data-left>${left()}</span>` : '5:00', S.timer ? ['tool', 'stop'] : ['start', 5]]])}`,
  Settings: () => rows([['Page colour', 'Changes this website too', white() ? 'White' : 'Black', ['page', white() ? 'black' : 'white']], ['Clock', 'Font, layout and colour', FACES[S.face][0], ['clock2', '']], ['Wi-Fi', 'Connected', 'On'], ['Battery', 'About a day left', '70%'], ['Screen time', 'Today', '2 h 48 min']]),
  Browser: () => rows(NEWS.map(([t, , s]) => [t, s])),
  Books: () => `<div class="scroll bk"><h4>The Lamp Keeper</h4><p>The lamp at the end of the pier had not been lit in eleven years, and still Mr Anand climbed the stairs to it every evening with a cloth and a tin of polish.</p><p>Nobody had asked him to. The harbour had a new light now, a white one on a steel pole that switched itself on. It never missed a night, and it never waved back.</p><p>On the first of December, a boat came in that was looking for the old one.</p></div>`,
  Video: () => `<button class="vd" data-a="toggle2" aria-label="${S.film ? 'Pause' : 'Play'}">${shot('tide')}${S.film ? '' : PLAY}</button>${rows([['One hour of waves', 'Playing next: A walk in the hills', '1:00:00'], ['A walk in the hills', 'Slow Films', '24:10'], ['How rope is made', 'The Workshop', '11:52']])}`,
  Shop: () => rows([['Desk lamp', 'In your basket', '₹1,450'], ['Linen shirt', 'Saved', '₹1,900'], ['Steel kettle', 'Saved', '₹1,250'], ['Notebook, set of three', 'Delivered', '₹360']]),
  Files: () => rows([['Downloads', '14 files'], ['Documents', '32 files'], ['Ticket.pdf', 'Yesterday', '84 KB'], ['Pitch.apk', 'Today', '7 MB']]),
  Wallet: () => rows([['Coast Rail', 'Friday, coach 4, seat 22', '7:40 am'], ['Town Library', 'Member card'], ['Cinema', 'Saturday, row F', '6:15 pm']]),
  Recorder: () => rows([['Idea on the bus', 'Today', '0:42'], ['Rain on the roof', 'Sunday', '3:10'], ['Meeting', 'Friday', '28:05']]),
}
views.app = () => `<div class="top"><b>${S.app}</b>${glyph(S.app)}</div><div class="apx" style="--c:${tone(app(S.app)[1])}">${INSIDE[S.app]()}</div><button class="pill" data-a="home" aria-label="Home"><i></i></button>`
const enter = { app: 'opens', apps: 'rise', clock: 'fadein', feed: 'fromleft', todo: 'fadein' }
let shown = ''
function draw() {
  const w = art[S.wall + (S.wide ? '_inner' : '_cover')], isHome = S.view === 'home', box = S.wide ? '0 0 780 866' : '0 0 411 960'
  screen.className = 'screen ' + (white() ? 'white' : 'black'); phone.classList.toggle('wide', S.wide)
  let html
  if (isHome) {
    const c = home(), pic = (x, id) => `<svg class="pic" viewBox="${box}" aria-hidden="true">${x.replaceAll('ID', id)}</svg>`
    html = w ? `${pic(w.back, 'b')}<div class="lay" data-back>${c}</div>${w.front ? pic(w.front, 'f') : ''}<div class="lay print" aria-hidden="true" inert style="clip-path:path('${w.bright.replace(/,/g, ' ')}')">${c}</div><div class="lid"></div>${bar()}` : `<div class="lay" data-back>${c}</div>${bar()}`
  } else html = `<div class="lay ${S.view === 'feed' ? 'news ' : ''}${shown !== S.view ? enter[S.view] : ''}">${bar()}${views[S.view]()}</div>`
  if (S.locked) html += '<button class="off" data-a="wake">Locked. Tap to wake.</button>'
  const keep = $('.scroll', screen)?.scrollTop, same = shown === S.view
  screen.innerHTML = html
  if (same && keep) $('.scroll', screen).scrollTop = keep
  if (isHome) $$('.lay', screen).forEach(trim)
  const chat = $('.chat', screen); if (chat) chat.scrollTop = chat.scrollHeight
  shown = S.view
}
/** Leaves out apps there is no whole row for, and a heading left with nothing under it. */
function trim(lay) {
  $$('.main,.cols>div:last-child', lay).forEach((m) => {
    const end = m.matches('.main') ? m.clientHeight : lay.clientHeight - 90
    while (m.lastElementChild && (m.lastElementChild.offsetTop - m.offsetTop + m.lastElementChild.offsetHeight > end || m.lastElementChild.matches('.hd:not(button)'))) m.lastElementChild.remove()
  })
}
function go(v) { S.view = v; S.tool = ''; if (v === 'apps') S.q = ''; draw(); if (v === 'apps' || v === 'todo') $('input', screen)?.focus({ preventScroll: true }) }
let hush
function say(t) { $('.toast', screen)?.remove(); live.textContent = t; const e = document.createElement('div'); e.className = 'toast'; e.textContent = t; screen.append(e); clearTimeout(hush); hush = setTimeout(() => e.remove(), 1500) }
function open(n) { delete S.news[n]; S.recent = [n, ...S.recent.filter((x) => x !== n)]; if (S.pins.includes(n)) S.recent.shift(); S.app = n; go('app'); live.textContent = n + ' is open. Swipe up from the bottom, or press Escape, to go home.' }
function search() { $('#found', screen).innerHTML = found(); $('#found', screen).scrollTop = 0; const i = $('#q', screen); if (i.value !== S.q) i.value = S.q }
function first() { const a = $('#found .gr button', screen); if (a) open(a.dataset.v) }
function add() { const i = $('#t', screen), v = i.value.trim(); if (v) { S.todo.unshift([v.slice(0, 60), 0]); draw(); $('#t', screen).focus({ preventScroll: true }) } else go('home') }

let answer = 0
function send() {
  const i = $('#c', screen), v = i.value.trim(); if (!v) return
  S.chat.push([v.slice(0, 140), 1]); draw(); $('#c', screen).focus({ preventScroll: true }); clearTimeout(answer)
  // Go home before she answers and the answer waits there, in colour.
  answer = setTimeout(() => {
    const t = ['See you soon', 'Perfect', 'Ha, all right'][S.chat.length % 3], here = S.view === 'app' && S.app === 'Messages'; S.chat.push([t, 0])
    if (!here) { S.news.Messages = [1, 'Priyanka: ' + t]; if (S.view === 'home' && !down) draw(); return }
    const typed = $('#c', screen).value, on = document.activeElement?.id === 'c'; draw(); $('#c', screen).value = typed; if (on) $('#c', screen).focus({ preventScroll: true })
  }, 3500)
}

const acts = {
  send, prev: () => { S.track = (S.track + TRACKS.length - 1) % TRACKS.length; S.playing = true; draw() },
  snap: () => { S.shots.unshift(SCENES[S.shots.length % SCENES.length]); draw(); const f = document.createElement('div'); f.className = 'flash'; screen.append(f); setTimeout(() => f.remove(), 260) },
  dial: (v) => { S.dial = v === 'del' ? S.dial.slice(0, -1) : (S.dial + v).slice(0, 13); draw() }, call: (v) => say(v || S.dial ? 'Calling ' + esc(v || S.dial) : 'Type a number first'),
  flip: () => { S.on = !S.on; draw() }, page: (v) => change(() => { S.theme = v }), clock2: () => go('clock'), toggle2: () => { S.film = !S.film; draw() },
  home: () => go('home'), apps: () => go('apps'), todo: () => go('todo'), clock: () => go('clock'), add,
  open: (v) => open(v), say: (v) => { go('home'); say(v) }, wake: () => { S.locked = false; draw() },
  tool: (v) => { if (v === 'stop') { S.timer = 0; v = '' } S.tool = v; draw() }, start: (v) => { S.timer = Date.now() + v * 6e4; S.tool = ''; draw() },
  step: (v) => { S.alarm = (S.alarm + +v + 1440) % 1440; draw() }, set: () => { S.on = true; S.tool = ''; draw(); say('Alarm set for ' + ampm(S.alarm)) },
  tick: (v) => { S.todo[v][1] ^= 1; draw() }, toggle: () => { S.playing = !S.playing; draw() }, next: () => { S.track = (S.track + 1) % TRACKS.length; S.playing = true; draw() },
  key: (v) => { if (v === 'go') return S.q && first(); S.q = v === 'del' ? S.q.slice(0, -1) : S.q + v; search() },
  style: (v, d) => { S[d.k] = d.k === 'tint' || d.k === 'face' ? +v : v; draw() },
}

/* ---- Fingers ---- */
let down = null, held = 0, moved = false, tapAt = 0
screen.addEventListener('pointerdown', (e) => {
  down = { x: e.clientX, y: e.clientY, t: e.target }; moved = false; clearTimeout(held)
  const hold = e.target.closest('[data-hold]')
  if (hold && S.view === 'home') held = setTimeout(() => { moved = true; go('clock') }, 450)
})
addEventListener('pointermove', (e) => { if (down && Math.hypot(e.clientX - down.x, e.clientY - down.y) > 9) { clearTimeout(held); moved = true } })
addEventListener('pointercancel', () => { down = null; clearTimeout(held) })
addEventListener('pointerup', (e) => {
  clearTimeout(held); if (!down) return
  const dx = e.clientX - down.x, dy = e.clientY - down.y, from = down.t; down = null
  if (S.locked) return
  if (Math.abs(dx) > 45 && Math.abs(dx) > Math.abs(dy) * 1.3) { if (dx > 0 && S.view === 'home') go('feed'); else if (dx < 0 && S.view === 'feed') go('home') }
  else if (Math.abs(dy) > 45) { if (dy < 0 && S.view === 'home') go('apps'); else if (dy < 0 && S.view === 'app' && from.closest?.('.pill')) go('home'); else if (dy > 0 && S.view === 'apps' && !($('#found', screen)?.scrollTop)) go('home') }
  else if (!moved && S.view === 'home' && !from.closest?.('button')) { const n = performance.now(); if (n - tapAt < 350) { tapAt = 0; lock() } else tapAt = n }
})
function lock() { S.locked = true; draw(); live.textContent = 'Locked. Tap to wake.' }
screen.addEventListener('click', (e) => {
  if (moved && e.detail) { moved = false; return }
  const b = e.target.closest('[data-a]'); if (!b) return
  if (b.dataset.a === 'clock' && e.detail) return // with a finger or mouse the clock is held, with a keyboard it is pressed
  acts[b.dataset.a](b.dataset.v, b.dataset)
})
screen.addEventListener('keydown', (e) => {
  if (e.key === 'Escape' && S.view !== 'home') return go('home')
  if (e.target.id === 'q' && e.key === 'Enter' && S.q) first()
  if (e.target.id === 't' && e.key === 'Enter') add()
  if (e.target.id === 'c' && e.key === 'Enter') send()
  if (e.target.matches('.ck') && (e.key === 'Enter' || e.key === ' ')) { e.preventDefault(); go('clock') }
})
screen.addEventListener('input', (e) => { if (e.target.id === 'q') { S.q = e.target.value; search() } if (e.target.id === 'n') S.note = e.target.value })
screen.addEventListener('contextmenu', (e) => { if (e.target.closest('.ck')) e.preventDefault() })

/* ---- Beside the phone ---- */
async function load(n, wide) {
  const k = n + (wide ? '_inner' : '_cover'); if (art[k] || n === 'none' || n === 'paper') return
  try { art[k] = await (await fetch(`walls/${k}.json`)).json() } catch { /* the page stays plain */ }
}
/** Folded, the cover screen. Unfolded, two pages side by side: clock and tasks, then apps. */
async function fold(wide, goal) {
  await load(S.wall, wide); if (wide === S.wide) return
  swing(wide, goal, () => {
    S.wide = wide; S.locked = false; $$('[data-do=fold]').forEach((b) => { b.innerHTML = wide ? '<b>Fold</b> the phone' : '<b>Unfold</b> the phone' })
    if (S.view !== 'app') S.view = 'home'; fit(); draw(); choices()
  })
}

/* ---- The hinge ----
   While it moves, the phone is swapped for a solid stand-in made of copies: the right half lies still and
   the left half swings like a book, with the cover screen on its back. The real phone returns at the end.
   It plays with reduced motion on too: it is short, and only runs when the visitor presses the button. */
const SWING = 1200, HALF = 400, TALL = 886, THICK = 18, ROUND = 36
let settle = null, copies = 0 // settle finishes a running fold at once
function copy() {
  const c = document.createElement('div'), n = '-r' + ++copies
  // Its own drawing names, or the cover would borrow the colours of the inner wallpaper.
  c.innerHTML = phone.outerHTML.replace(/ id="(phone|screen)"/g, '').replace(/\bid="([^"]+)"/g, `id="$1${n}"`).replace(/url\((&quot;|'|)#([^)&']+)\1\)/g, `url(#$2${n})`).replace(/href="#([^"]+)"/g, `href="#$1${n}"`)
  const p = c.firstElementChild; p.style.transform = 'none'
  const s = $('.screen', p); s.removeAttribute('role'); s.removeAttribute('aria-label'); s.insertAdjacentHTML('beforeend', '<div class="rig-shade"></div>')
  const at = $('.scroll', screen)?.scrollTop || 0
  return { p, scroll: () => { const x = $('.scroll', p); if (x) x.scrollTop = at } }
}
/** The metal edge of one half: strips standing around its outline. The left half is the mirror image. */
function edge(to, mirror) {
  const pts = [[0, 0]], arc = (from, y) => { for (let a = from; a <= from + 90; a += 15) pts.push([HALF - ROUND + ROUND * Math.cos(a * Math.PI / 180), y + ROUND * Math.sin(a * Math.PI / 180)]) }
  arc(-90, ROUND); arc(0, TALL - ROUND); pts.push([0, TALL], [0, 0])
  pts.slice(1).forEach(([x2, y2], i) => {
    let [x1, y1] = pts[i]; if (mirror) { x1 = HALF - x1; x2 = HALF - x2 }
    const e = document.createElement('div'); e.className = 'rig-edge'; e.style.width = Math.hypot(x2 - x1, y2 - y1) + .5 + 'px'
    e.style.transform = `translate3d(${x1}px,${y1}px,0) rotateZ(${Math.atan2(y2 - y1, x2 - x1)}rad) rotateX(-90deg)`; to.append(e)
  })
}
/** change() switches the phone. goal(top, height) says where its top should end up in the window, given its new height. */
function swing(wide, goal, change) {
  settle?.()
  const top0 = phone.getBoundingClientRect().top, was = copy(); change(); const now = copy()
  const [open, cover] = wide ? [now, was] : [was, now], A = size(true), B = size(false), end = wide ? A : B, top1 = goal ? goal(top0, end.h * end.s) : null
  const rig = document.createElement('div'); rig.className = 'rig'; rig.inert = true; rig.setAttribute('aria-hidden', 'true')
  rig.innerHTML = '<div class="rig-shadow"></div><div class="rig-body"><div class="rig-side"><div class="rig-half rig-right"></div></div><div class="rig-swing"><div class="rig-half rig-left"></div><div class="rig-half rig-cover"></div></div></div>'
  const [shadow, body, side, right, leaf, left, back] = ['shadow', 'body', 'side', 'right', 'swing', 'left', 'cover'].map((n) => $('.rig-' + n, rig))
  left.append(open.p.cloneNode(true)); right.append(open.p); open.p.style.left = -HALF + 'px'
  back.append(cover.p); cover.p.style.transform = `scale(${HALF / B.w},${TALL / B.h})`
  edge(side, false); edge(leaf, true); $('.fit').append(rig); open.scroll(); cover.scroll()
  { const a = $('.scroll', left), b = $('.scroll', right); if (a && b) a.scrollTop = b.scrollTop }
  phone.style.visibility = 'hidden'
  const mix = (a, b, c) => a + (b - a) * c
  const pose = (c, e) => { // c: 0 is open, 1 is closed
    const x = mix(A.s, B.s * B.w / HALF, c), y = mix(A.s, B.s * B.h / TALL, c), tilt = Math.sin(c * Math.PI), half = HALF * x, reach = Math.max(0, Math.cos(c * Math.PI)) * half
    body.style.transform = `scale3d(${x},${y},${x}) translate3d(${-HALF / 2 * c}px,0,${-THICK * c}px)`; leaf.style.transform = `rotateY(${180 * c}deg)`
    left.style.setProperty('--shade', .38 * tilt); back.style.setProperty('--shade', .3 * tilt); right.style.setProperty('--shade', .32 * c)
    shadow.style.cssText = `width:${half + reach}px;height:${TALL * y}px;transform:translateX(${-half / 2 * c - reach}px)`
    room(mix(A.room, B.room, c), TALL * y)
    if (goal) scrollBy({ top: $('.fit').getBoundingClientRect().top - mix(top0, top1, e), behavior: 'instant' })
  }
  let t0, frame
  const step = (t) => { t0 ??= t; const k = Math.min(1, (t - t0) / SWING), e = k < .5 ? 4 * k ** 3 : 1 - (2 - 2 * k) ** 3 / 2; pose(wide ? 1 - e : e, e); if (k < 1) frame = requestAnimationFrame(step); else settle() }
  settle = () => { settle = null; cancelAnimationFrame(frame); rig.remove(); phone.style.visibility = ''; fit() }
  pose(wide ? 1 : 0, 0); frame = requestAnimationFrame(step)
}
// A press or a resize finishes the fold first, so the copies never show an old setting.
// A second press on the fold buttons lets it play on, and the opposite one turns it around (see swing).
addEventListener('click', (e) => { if (!e.target.closest?.('#pages, [data-do=fold]')) settle?.() }, true); addEventListener('resize', () => settle?.())
$$('[data-do]').forEach((b) => b.addEventListener('click', async () => {
  const d = b.dataset.do; S.locked = false
  if (d === 'fold') {
    const small = innerWidth < 1081, middle = (top, h) => Math.max(12, (innerHeight - h) / 2)
    // On a small screen the phone is further down, so bring it into view before it moves.
    if (small) { const to = phone.getBoundingClientRect(), by = to.top - middle(0, to.height); if (Math.abs(by) > 4) { scrollBy({ top: by, behavior: calm ? 'instant' : 'smooth' }); if (!calm) await new Promise((ok) => { addEventListener('scrollend', ok, { once: true }); setTimeout(ok, 900) }) } }
    return fold(!S.wide, small && middle)
  } else if (d === 'lock') { S.view = 'home'; lock() } else if (d === 'open') open('Messages'); else go(d)
  if (innerWidth < 1081) phone.scrollIntoView({ block: 'center', behavior: calm ? 'auto' : 'smooth' })
}))
const walls = $('#walls'), pages = $('#pages')
/** The choices under the phone. The black page and the white page each have their own wallpapers. */
function choices() {
  const pick = (name, now, l) => `<span role="group" aria-label="${name}">${l.map(([v, n]) => `<button data-v="${v}" aria-pressed="${now === v}">${n}</button>`).join('')}</span>`
  pages.innerHTML = pick('Page colour', S.theme, [['black', 'Black'], ['white', 'White']]) + pick('Phone', S.wide ? 'open' : 'shut', [['shut', 'Folded'], ['open', 'Unfolded']])
  walls.innerHTML = (white() ? LIGHTS : WALLS).map(([v, n, c]) => `<button data-v="${v}" title="${n}" aria-label="${n}" aria-pressed="${S.wall === v}"><i style="background:${c}"></i></button>`).join('')
}
async function change(set) { set(); await load(S.wall, S.wide); S.locked = false; if (S.view === 'feed' || S.view === 'apps') S.view = 'home'; choices(); draw(); site() }
pages.addEventListener('click', (e) => { const b = e.target.closest('button'); if (!b) return; const v = b.dataset.v; if (v === 'open' || v === 'shut') { const f = $('.fit').getBoundingClientRect().bottom; /* the buttons stay under the finger, unless that hides the top of the open phone */ fold(v === 'open', (_, h) => v === 'open' ? Math.max(12, f - h) : f - h) } else change(() => { S.theme = v }) })
walls.addEventListener('click', (e) => { const b = e.target.closest('button'); if (b) change(() => { S.walls[S.theme] = b.dataset.v }) })
choices()
// The other side's wallpaper is fetched early, so the first fold starts at once.
addEventListener('load', () => load(S.wall, !S.wide))

/** The phone's size, its scale on this window, and the room kept for it. */
function size(wide) {
  const w = (wide ? 780 : 411) + 20, h = (wide ? 866 : 960) + 20, small = innerWidth < 1081
  const s = Math.min(small ? .86 : .92, (small ? innerWidth - 48 : innerWidth * (wide ? .36 : .4)) / w, (small ? 720 : Math.max(620, innerHeight - 200)) / h)
  return { w, h, s, room: Math.max(w * s, 250) }
}
const room = (w, h) => { const d = $('.device').style; d.setProperty('--dw', w + 'px'); d.setProperty('--dh', h + 'px') }
function fit() { const z = size(S.wide); $('.device').style.setProperty('--s', z.s); room(z.room, z.h * z.s) }
addEventListener('resize', fit)
setInterval(() => {
  if (S.timer) { if (Date.now() >= S.timer) { S.timer = 0; if (S.view === 'home') draw(); say('Time is up') } else $$('[data-left]', screen).forEach((e) => { e.textContent = left() }) }
  const m = new Date().getMinutes(); if (m !== minute) { minute = m; if (S.view === 'home' && !S.locked && !down) draw() }
}, 500)
let minute = new Date().getMinutes()

/* ---- Blocks ---- */
const finds = () => { $('#find').innerHTML = ['Maps', 'Mail', 'Music', 'Camera', 'Notes', 'Phone', 'Files', 'Books'].map((n, i) => glyph(n).replace('gl2"', i < 2 ? 'gl2"' : 'gl2 no"')).join('') }
finds()
const ALL = [...WALLS.slice(1), ...LIGHTS.slice(1)]
$('#nine').innerHTML = ALL.map(([v, n], i) => `<button data-i="${i}" aria-label="Open the ${n} wallpaper"><img src="walls/${v}.svg" alt="" loading="lazy" style="--n:${i}${v === 'giant' ? ';object-position:100% 0' : ''}"></button>`).join('')

/* ---- One wallpaper at a time, to look at and to keep ---- */
const view = $('#view'), vpic = $('#vpic'), vget = $('#vget'), made = {}
const V = { i: 0, size: 'cover' }, SIZES = { cover: [411, 960, 1440 / 411], inner: [780, 866, 3] }
/** Draws a wallpaper at full size, with a small faint signature near the bottom. */
async function picture(i, size) {
  const k = i + size; if (made[k]) return made[k]
  const n = ALL[i][0], [w, h, s] = SIZES[size], light = i >= WALLS.length - 1, page = light ? '#fff' : '#000'
  await load(n, size === 'inner'); const g = art[n + '_' + size]; if (!g) throw new Error('no picture')
  const W = Math.round(w * s), H = Math.round(h * s)
  const url = URL.createObjectURL(new Blob([`<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${w} ${h}"><rect width="${w}" height="${h}" fill="${page}"/>${(g.back + g.front).replaceAll('ID', 'v')}</svg>`], { type: 'image/svg+xml' }))
  const im = new Image(); im.src = url; await im.decode()
  const c = document.createElement('canvas'); c.width = W; c.height = H; const x = c.getContext('2d', { willReadFrequently: true })
  x.drawImage(im, 0, 0, W, H); URL.revokeObjectURL(url)
  await document.fonts.load('500 20px Metropolis')
  const t = 'Pitch by @imtrinity94', px = 7.5 * s; x.font = `500 ${px}px Metropolis`; x.textAlign = 'right'; x.textBaseline = 'alphabetic'
  const tw = x.measureText(t).width, right = W - 22 * s, base = H - 20 * s
  const d = x.getImageData(right - tw, base - px, tw, px * 1.2).data; let l = 0
  for (let j = 0; j < d.length; j += 4) l += .2126 * d[j] + .7152 * d[j + 1] + .0722 * d[j + 2]
  l /= d.length / 4; x.fillStyle = l > 110 ? 'rgba(0,0,0,.2)' : 'rgba(255,255,255,.24)'; x.fillText(t, right, base)
  const b = await new Promise((ok) => c.toBlob(ok, 'image/png'))
  return made[k] = { url: URL.createObjectURL(b), W, H }
}
async function show() {
  const { i, size } = V, n = ALL[i][1]
  view.classList.toggle('light', i >= WALLS.length - 1); $('#vname').textContent = n
  $$('.vs button').forEach((b) => b.setAttribute('aria-pressed', b.dataset.v === size))
  try {
    const p = await picture(i, size); if (V.i !== i || V.size !== size) return
    vpic.width = p.W; vpic.height = p.H; vpic.src = p.url; vpic.alt = n + ' wallpaper'
    vget.href = p.url; vget.download = `Pitch ${n}${size === 'inner' ? ' tablet' : ''}.png`; vget.textContent = 'Download'
    picture((i + 1) % ALL.length, size).catch(() => {})
  } catch { vget.removeAttribute('href'); vget.textContent = 'Could not load. Check your connection.' }
}
const turn = (by) => { V.i = (V.i + by + ALL.length) % ALL.length; show() }
$('#nine').addEventListener('click', (e) => { const b = e.target.closest('button'); if (!b) return; e.stopPropagation(); V.i = +b.dataset.i; view.showModal(); show() })
view.addEventListener('click', (e) => { const v = e.target.closest('[data-v]')?.dataset.v; if (v === 'close') view.close(); else if (v === 'cover' || v === 'inner') { V.size = v; show() } else if (v) turn(+v) })
view.addEventListener('keydown', (e) => { if (e.key === 'ArrowLeft') turn(-1); if (e.key === 'ArrowRight') turn(1) })
view.addEventListener('close', () => $(`#nine [data-i="${V.i}"]`)?.focus({ preventScroll: true }))
let vx = null
$('.vm').addEventListener('pointerdown', (e) => { vx = e.isPrimary ? e.clientX : null })
$('.vm').addEventListener('pointerup', (e) => { if (vx !== null && Math.abs(e.clientX - vx) > 45) turn(e.clientX < vx ? 1 : -1); vx = null })
$('.vm').addEventListener('pointercancel', () => { vx = null })
const blocks = $$('article')
/** The whole website follows the page colour picked under the phone. */
function site() {
  document.documentElement.classList.toggle('white', white()); $('meta[name=theme-color]').content = white() ? '#ffffff' : '#000000'
  finds(); faces()
}
if (!calm && 'IntersectionObserver' in window) {
  const seen = new IntersectionObserver((l) => l.forEach((e) => { if (e.isIntersecting) { e.target.classList.remove('arm'); seen.unobserve(e.target) } }), { threshold: .55 })
  blocks.forEach((a) => { a.classList.add('play', 'arm'); seen.observe(a)
    let busy = 0; const again = () => { if (a.classList.contains('arm') || performance.now() - busy < 4500) return; busy = performance.now(); a.classList.remove('play'); void a.offsetWidth; a.classList.add('play') }
    a.addEventListener('pointerenter', again); a.addEventListener('click', again) })
}

/* ---- Start ---- */
FACES.slice(1).forEach((f) => document.fonts.add(new FontFace(f[1], `url(fonts/${f[1]}.woff2)`)))
fit(); draw()
load(S.wall, false).then(draw)
Promise.all([document.fonts.load('800 100px Metropolis'), document.fonts.load('300 20px Metropolis')]).then(draw)
function faces() {
  const look = [[2, 'line', 'solid'], [7, 'line', 'solid'], [0, 'words', 'outline'], [12, 'line', 'two', '#4ade80'], [9, 'stack', 'solid'], [5, 'line', 'half'], [0, 'line', 'two', '#ff7a2b']]
  $('#faces').innerHTML = look.map(([face, lay, fill, tint], i) => clockSvg(9, 41, { face, lay, fill, tint: tint && tone(tint) }, 330, lay === 'stack' ? 66 : 96).replace('<svg ', `<svg style="--n:${i}" `)).join('')
}
Promise.all([...document.fonts].map((f) => f.load().catch(() => 0))).then(faces)
