--
-- gatedial - a stargate dialing computer for OpenComputers (OpenOS)
--
-- For SGCraft (Greg Ewing's, and SGCraft 2.x) and Just Stargate Mod 1.12.2, through the
-- gate's "stargate" component, and for Just Stargate Mod 1.20.1 on OpenComputers CE, whose
-- Adapter block turns JSG's CC: Tweaked peripheral into a "stargate" component (CC: Tweaked
-- has to be installed too). Uses the same address book (dialer_addresses.db), trusted
-- iris codes (iris_codes.db) and gate log (gate_log.db) as the ComputerCraft programs.
--
--   Up / Down   pick an address          Enter   dial it
--   X           close the wormhole       I       open or close the iris
--   N           new address              E       edit       D   delete
--   A           automatic iris on/off    L       the gate log
--   Q           quit
--
-- Touch works too: tap an address to pick it, tap it again to dial, or use the buttons.
--
-- On a tier 2 or tier 3 screen gatedial shows the console: the address book, the selected
-- address with big Dial, Close and Iris buttons, switches, the GDO (iris codes) and the gate
-- with its chevrons. Set screen = "ags" below for a tier 3 screen laid out like Auspex Gate
-- Systems: the entries on the left, the gate in the middle wired to the address it dials, and
-- the gate's symbols down the right to dial by hand. Set screen = "classic" for the plain list
-- of gatedial 1.0.
--

local VERSION = "2.3"

--
-- CONFIGURATION
--
local CONFIG = {
    dataFile = "dialer_addresses.db",
    codesFile = "iris_codes.db",
    logFile = "gate_log.db",
    -- "console": panels, big buttons and the gate (needs a tier 2 or tier 3 screen and graphics card)
    -- "ags": laid out like Auspex Gate Systems, with the gate's symbols to dial by hand
    --        (needs a tier 3 screen and graphics card; on a smaller one gatedial uses the console)
    -- "classic": the address list of gatedial 1.0
    screen = "console",
    -- the big letters at the top of the console: A-Z, 0-9, - and spaces
    logo = "SGC",
    -- The three switches below can also be flipped on the console, which remembers them
    -- in the address book; these are the values they start with.
    -- open the iris when the gate that dialed in sends a trusted code (see the idc program)
    irisCodes = true,
    -- close the iris when another gate dials in
    autoIris = false,
    -- beep while another gate is dialing in
    alarm = true,
    -- draw the gate (needs a tier 3 screen and graphics card)
    gatePicture = true,
    -- seconds between gate checks
    pollInterval = 1,
}
--
-- END OF CONFIGURATION
--

local OC = require("sgc.oc")
OC.install()

local component = require("component")
local computer = require("computer")
local event = require("event")
local keyboard = require("keyboard")
local term = require("term")
local unicode = require("unicode")
local hasThread, thread = pcall(require, "thread")

local A = require("sgc.address")
local Book = require("sgc.book")
local CallLog = require("sgc.calllog")
local Gate = require("sgc.gate")
local IDC = require("sgc.idc")
local Pixels = require("sgc.pixels")
local Ring = require("sgc.ring")
local Styles = require("sgc.styles")

local gpu = component.gpu
local oldW, oldH = gpu.getResolution()
local W, H = gpu.maxResolution()
gpu.setResolution(W, H)
local depth = gpu.getDepth()
local paletteColors = depth >= 4
local oldPalette = {}
if paletteColors then
    for i = 0, 15 do oldPalette[i] = gpu.getPaletteColor(i) end
end

---------------------------------------------------------------------------
-- Drawing
---------------------------------------------------------------------------

local function index(c)
    return math.floor(math.log(c) / math.log(2) + 0.5)
end

local curFg, curBg
local function setFg(c)
    if c == curFg then return end
    curFg = c
    if paletteColors then gpu.setForeground(index(c), true)
    else gpu.setForeground(c == colors.black and 0x000000 or 0xFFFFFF) end
end
local function setBg(c)
    if c == curBg then return end
    curBg = c
    if paletteColors then gpu.setBackground(index(c), true)
    else gpu.setBackground(c == colors.black and 0x000000 or (c == colors.white and 0xFFFFFF or 0x000000)) end
end

local function fit(s, n)
    s = tostring(s or "")
    local len = unicode.len(s)
    if len > n then return unicode.sub(s, 1, math.max(0, n)) end
    return s .. (" "):rep(n - len)
end

-- The console is drawn into a buffer first, and only the cells that changed since the last
-- frame go to the screen: a GPU call costs time on OpenComputers, a table write does not.
local UTF8_CHAR = "[\1-\127\194-\244][\128-\191]*"
local buffered = false
local back, front = {}, {}

local function bufClear()
    for y = 1, H do
        local row = back[y]
        if not row then row = { c = {}, f = {}, b = {} } back[y] = row end
        local c, f, b = row.c, row.f, row.b
        for x = 1, W do c[x], f[x], b[x] = " ", colors.white, colors.black end
    end
end

-- forget what is on the screen, so the next flush draws every cell
local function bufInvalidate()
    for y = 1, H do front[y] = { c = {}, f = {}, b = {} } end
end

local function bufText(x, y, s, fg, bg)
    local row = back[y]
    if not row then return end
    local c, f, b = row.c, row.f, row.b
    for ch in s:gmatch(UTF8_CHAR) do
        if x >= 1 and x <= W then c[x], f[x], b[x] = ch, fg, bg end
        x = x + 1
    end
end

local function bufFill(x, y, w, h, bg)
    for yy = math.max(1, y), math.min(H, y + h - 1) do
        local row = back[yy]
        for xx = math.max(1, x), math.min(W, x + w - 1) do
            row.c[xx], row.f[xx], row.b[xx] = " ", colors.white, bg
        end
    end
end

-- a cell needs drawing if its character or background changed, or the colour of a visible character
local function changed(bc, bf, bb, fc, ff, fb, x)
    return bc[x] ~= fc[x] or bb[x] ~= fb[x] or (bf[x] ~= ff[x] and bc[x] ~= " ")
end

local function flush()
    for y = 1, H do
        local bc, bf, bb = back[y].c, back[y].f, back[y].b
        local fc, ff, fb = front[y].c, front[y].f, front[y].b
        local x = 1
        while x <= W do
            if changed(bc, bf, bb, fc, ff, fb, x) then
                -- one gpu.set for a run of cells in the same colours, through short unchanged stretches
                local cf, cb = bf[x], bb[x]
                local last, n = x, x + 1
                while n <= W and bb[n] == cb and (bf[n] == cf or bc[n] == " ") and n - last <= 6 do
                    if changed(bc, bf, bb, fc, ff, fb, n) then last = n end
                    n = n + 1
                end
                setFg(cf)
                setBg(cb)
                gpu.set(x, y, table.concat(bc, "", x, last))
                for i = x, last do fc[i], ff[i], fb[i] = bc[i], bf[i], bb[i] end
                x = last + 1
            else
                x = x + 1
            end
        end
    end
end

local function text(x, y, s, fg, bg)
    if buffered then bufText(x, y, tostring(s), fg or colors.white, bg or colors.black) return end
    setFg(fg or colors.white)
    setBg(bg or colors.black)
    gpu.set(x, y, s)
end

local function fill(x, y, w, h, bg)
    if w < 1 or h < 1 then return end
    if buffered then bufFill(x, y, w, h, bg or colors.black) return end
    setBg(bg or colors.black)
    gpu.fill(x, y, w, h, " ")
end

local hits = {}
local function hit(x1, y1, x2, y2, fn) hits[#hits + 1] = { x1, y1, x2, y2, fn } end
local function button(x, y, label, fg, bg, fn)
    text(x, y, label, fg, bg)
    hit(x, y, x + unicode.len(label) - 1, y, fn)
    return x + unicode.len(label)
end

local function applyPalette(map)
    if not paletteColors then return end
    for i = 0, 15 do gpu.setPaletteColor(i, OC.PALETTE[i]) end
    for c, hex in pairs(map or {}) do gpu.setPaletteColor(index(c), hex) end
    curFg, curBg = nil, nil
end

---------------------------------------------------------------------------
-- State
---------------------------------------------------------------------------

local book = Book.open(CONFIG.dataFile)
local log = CallLog.open(CONFIG.logFile)
local gate = Gate.find()
local style = Styles.forGate(gate)
local sel, scroll = 1, 0
local view = "list" -- or "log"
local logPage = 1
local message = { text = "", color = colors.lightGray }
local dial = { active = false, abort = false, entry = nil, address = nil, endedAt = -10, failed = false }
local call = nil
local running = true
local dirty, full = true, true
local alarmBeep = 0
local lastTap = { row = nil, t = 0 }
local L = {}
local canvas, ring
local pictureAt = 0
-- the switches; the console remembers them in the address book's settings
local opts = {
    irisCodes = book:setting("gatedial.irisCodes", CONFIG.irisCodes),
    autoIris = book:setting("gatedial.autoIris", CONFIG.autoIris),
    alarm = book:setting("gatedial.alarm", CONFIG.alarm),
}
-- the last iris code that came in and the last one we sent: { code, result, who }
local gdo = { incoming = nil, outgoing = nil }
local trustedCount = #IDC.load(CONFIG.codesFile)
local maxEnergy = gate and tonumber(gate:call("getMaxEnergyStored")) or nil

local function setMessage(s, c)
    message.text, message.color = s or "", c or colors.lightGray
    dirty = true
end

local OPT_NAMES = { irisCodes = "Iris code check", autoIris = "Automatic iris", alarm = "Alarm" }

local function toggleOpt(key)
    opts[key] = not opts[key]
    book:set("gatedial." .. key, opts[key])
    setMessage(OPT_NAMES[key] .. (opts[key] and " on" or " off"), opts[key] and colors.lime or colors.lightGray)
end

local function entries()
    return book:visible(gate and gate.localAddress)
end

local function logCall(e)
    pcall(log.add, log, e)
end

---------------------------------------------------------------------------
-- Layout
---------------------------------------------------------------------------

-- 5 x 7 letters for the console's logo, drawn with half blocks
local FONT = {
    A = ".###. #...# #...# ##### #...# #...# #...#", B = "####. #...# #...# ####. #...# #...# ####.",
    C = ".###. #...# #.... #.... #.... #...# .###.", D = "####. #...# #...# #...# #...# #...# ####.",
    E = "##### #.... #.... ####. #.... #.... #####", F = "##### #.... #.... ####. #.... #.... #....",
    G = ".###. #...# #.... #.### #...# #...# .####", H = "#...# #...# #...# ##### #...# #...# #...#",
    I = ".###. ..#.. ..#.. ..#.. ..#.. ..#.. .###.", J = "..### ...#. ...#. ...#. ...#. #..#. .##..",
    K = "#...# #..#. #.#.. ##... #.#.. #..#. #...#", L = "#.... #.... #.... #.... #.... #.... #####",
    M = "#...# ##.## #.#.# #.#.# #...# #...# #...#", N = "#...# #...# ##..# #.#.# #..## #...# #...#",
    O = ".###. #...# #...# #...# #...# #...# .###.", P = "####. #...# #...# ####. #.... #.... #....",
    Q = ".###. #...# #...# #...# #.#.# #..#. .##.#", R = "####. #...# #...# ####. #.#.. #..#. #...#",
    S = ".#### #.... #.... .###. ....# ....# ####.", T = "##### ..#.. ..#.. ..#.. ..#.. ..#.. ..#..",
    U = "#...# #...# #...# #...# #...# #...# .###.", V = "#...# #...# #...# #...# #...# .#.#. ..#..",
    W = "#...# #...# #...# #.#.# #.#.# #.#.# .#.#.", X = "#...# #...# .#.#. ..#.. .#.#. #...# #...#",
    Y = "#...# #...# .#.#. ..#.. ..#.. ..#.. ..#..", Z = "##### ....# ...#. ..#.. .#... #.... #####",
    ["0"] = ".###. #...# #..## #.#.# ##..# #...# .###.", ["1"] = "..#.. .##.. ..#.. ..#.. ..#.. ..#.. .###.",
    ["2"] = ".###. #...# ....# ...#. ..#.. .#... #####", ["3"] = "##### ...#. ..#.. ...#. ....# #...# .###.",
    ["4"] = "...#. ..##. .#.#. #..#. ##### ...#. ...#.", ["5"] = "##### #.... ####. ....# ....# #...# .###.",
    ["6"] = "..##. .#... #.... ####. #...# #...# .###.", ["7"] = "##### ....# ...#. ..#.. .#... .#... .#...",
    ["8"] = ".###. #...# #...# .###. #...# #...# .###.", ["9"] = ".###. #...# #...# .#### ....# ...#. .##..",
    ["-"] = "..... ..... ..... ##### ..... ..... .....", [" "] = "..... ..... ..... ..... ..... ..... .....",
}

local function logoWidth(s, scale)
    local n = unicode.len(s)
    if n == 0 then return 0 end
    return (n * 6 - 1) * scale
end

-- the logo as rows of half-block characters, scale = how many screen pixels per letter pixel
local function logoRows(s, scale)
    local w = logoWidth(s, scale)
    local px = {}
    for y = 1, 7 * scale + 1 do px[y] = {} end
    local i = 0
    for ch in s:upper():gmatch(UTF8_CHAR) do
        local g = FONT[ch] or FONT[" "]
        local r = 0
        for row in g:gmatch("%S+") do
            r = r + 1
            for k = 1, 5 do
                if row:sub(k, k) == "#" then
                    for dy = 1, scale do
                        for dx = 1, scale do px[(r - 1) * scale + dy][i * 6 * scale + (k - 1) * scale + dx] = true end
                    end
                end
            end
        end
        i = i + 1
    end
    local out = {}
    for row = 1, math.ceil(7 * scale / 2) do
        local top, bottom, line = px[2 * row - 1], px[2 * row], {}
        for x = 1, w do
            local t, b = top[x], bottom[x]
            line[x] = (t and b) and "\226\150\136" or (t and "\226\150\128" or (b and "\226\150\132" or " "))
        end
        out[row] = table.concat(line)
    end
    return out
end

-- The console: three columns under a header
--   header   logo | gate type and local address | state, iris and energy
--   main     address book | selected address, buttons, switches, GDO | the gate and its chevrons
--   footer   message line and keys
local function layoutConsole()
    L.mode = "console"
    L.picture = CONFIG.gatePicture and W >= 120 and H >= 36
    L.big = H >= 40 and W >= 120
    -- the logo: as large as fits the first column
    L.logo = tostring(CONFIG.logo or "")
    local room = L.picture and math.floor(W * 0.25) or math.floor((W - 24) / 2)
    L.logoScale = 0
    for _, scale in ipairs(L.big and { 2, 1 } or { 1 }) do
        if L.logoScale == 0 and logoWidth(L.logo, scale) <= room then L.logoScale = scale end
    end
    L.logoRows = L.logoScale > 0 and logoRows(L.logo, L.logoScale) or nil
    L.logoW = L.logoScale > 0 and logoWidth(L.logo, L.logoScale) or unicode.len(L.logo)
    L.headY = 2
    L.headH = (L.big and L.logoScale == 2) and 7 or (L.big and 6 or 4)
    L.sepY = L.headY + L.headH
    L.mainY = L.sepY + 1
    L.footY = H - 2
    L.messageY = H - 1
    L.hintY = H
    L.mainH = L.footY - L.mainY
    -- columns, with a dashed line between them
    L.aX = 3
    if L.picture then
        L.aW = math.floor(W * 0.25)
        L.bW = math.floor(W * 0.21)
    else
        local free = W - 4 - 14 - 6
        L.aW = math.floor(free / 2)
        L.bW = free - L.aW
    end
    L.sep1 = L.aX + L.aW + 1
    L.bX = L.sep1 + 2
    L.sep2 = L.bX + L.bW + 1
    L.cX = L.sep2 + 2
    L.cW = W - 1 - L.cX
    -- the address book box and the buttons under it
    L.bookButtonRows = L.big and 2 or 1
    L.listH = L.mainH - 3 - (L.big and 4 or 2)
    L.logRows = L.mainH - 5
    -- the gate and its chevrons
    L.chevW = L.picture and 19 or L.cW
    if L.picture then
        L.picX, L.picY = L.cX, L.mainY + 1
        L.picW, L.picH = L.cW - L.chevW - 1, L.mainH - 4
        canvas = Pixels.newHalf(L.picW, L.picH, colors.black)
        ring = Ring.new(canvas, canvas.w / 2, canvas.h / 2 + 0.5, math.min(canvas.w, canvas.h) / 2 / 1.1)
    end
    buffered = true
    bufClear()
    bufInvalidate()
end

-- The AGS screen, after Auspex Gate Systems (tier 3, 160 x 50):
--   left    the entries (or the gate log), then Quit, Help, Close Gate and Toggle Iris
--   middle  Dial, Add Entry and Edit Entry, and the gate, wired from each chevron to its symbol
--   right   the address being dialed with Reset, then Origin and the gate's symbols to pick from
--   bottom  the system status, and this gate's addresses or the settings
local U = unicode.char
local DB = { tl = U(0x2554), tr = U(0x2557), bl = U(0x255A), br = U(0x255D), h = U(0x2550), v = U(0x2551),
    tabL = U(0x2561), tabR = U(0x255E), join = U(0x2562), left = U(0x2560), right = U(0x2563), top = U(0x2566), bottom = U(0x2569) }
local SB = { tl = U(0x250C), tr = U(0x2510), bl = U(0x2514), br = U(0x2518), h = U(0x2500), v = U(0x2502), join = U(0x2524), up = U(0x2534) }
-- wire pieces by the directions they join: 1 up, 2 right, 4 down, 8 left
local WIRE = { [1] = SB.v, [4] = SB.v, [5] = SB.v, [2] = SB.h, [8] = SB.h, [10] = SB.h, [3] = SB.bl, [9] = SB.br,
    [6] = SB.tl, [12] = SB.tr, [7] = U(0x251C), [13] = U(0x2524), [11] = U(0x2534), [14] = U(0x252C), [15] = U(0x253C) }
local MOVE_UP, MOVE_DOWN, DELETE_MARK = U(0x21E7), U(0x21E9), U(0x00D7)

local Dk -- sgc.dhd, loaded with the AGS screen: the symbols each kind of gate dials with
local ags = {
    draft = nil,          -- symbols picked by hand, nil while the selected entry is shown
    info = "addresses",   -- the tab at the bottom right: "addresses" or "settings"
    help = false,
    keys = nil,           -- sgc.dhd's keys for the gate: symbols, origin, lengths
    own = {},             -- this gate's addresses: { label, symbols or text, own }
    extras = {}, extrasAt = -99,
    wires = {},           -- the cells of each chevron's wire
    rim = nil,            -- the cells of the ring and its chevrons
}

-- The colours of AGS. The canvas only shows the wormhole and the iris: the ring and its
-- chevrons are drawn over it (see agsRim), so the horizon reaches a little under the ring.
local AGS_STYLE = {
    id = "ags", name = "AGS", shape = "light", track = false, chevronWidth = 1,
    ring = { track = 0.79, rim = 0.79, horizon = 0.79 }, horizon = "swirl", master = colors.orange,
    palette = {
        [colors.black] = 0x000000, [colors.white] = 0xFFFFFF,
        [colors.lightGray] = 0x878787, -- marked text
        [colors.gray] = 0x5A5A5A,      -- the ring
        [colors.brown] = 0x1E1E1E,     -- wires that are not lit, buttons that can't be used
        [colors.magenta] = 0x662400,   -- chevrons that are not lit
        [colors.orange] = 0xFF8A1E, [colors.yellow] = 0xFFD27A, [colors.pink] = 0xB7BCC5,
        [colors.red] = 0xE0301E, [colors.lime] = 0x00DB00, [colors.green] = 0xA9AEB6, [colors.purple] = 0x5C6068,
        [colors.blue] = 0x0B3C9E, [colors.cyan] = 0x1E73E8, [colors.lightBlue] = 0x7DB8FF,
    },
}

-- The ring is 60 x 30 cells, with its middle between two columns and two rows. It is drawn
-- with braille characters, which OpenComputers' font fills in as 2 x 4 square pixels.
local RIM = { x = 50, y = 8, w = 60, h = 30, outer = 59.9, inner = 45 }
-- the middle of each round chevron, in those pixels from the middle of the ring
local RIM_CHEVRONS = { { 31, -42 }, { 51, -14 }, { 47, 22 }, { -47, 22 }, { -51, -14 }, { -31, -42 }, { 21, 50 }, { -21, 50 } }
local BRAILLE = { { 1, 8 }, { 2, 16 }, { 4, 32 }, { 64, 128 } } -- the dot at [row][column] of a cell
local PART_NONE, PART_HOLE, PART_STONE = 0, 11, 10              -- and 1-9, a chevron

local function rimPart(x, y)
    local d = math.sqrt(x * x + y * y)
    if d > RIM.outer then return PART_NONE end
    if d < RIM.inner then return PART_HOLE end
    -- the top chevron: a triangle pointing in, 12 pixels wide and 10 high
    local depth = y + 58
    if depth > 0 and depth < 10 and math.abs(x) < 6.3 - depth * 0.55 then return 9 end
    for k, c in ipairs(RIM_CHEVRONS) do
        local dx, dy = math.abs(x - c[1]), math.abs(y - c[2])
        if dx < 5 and dy < 5 and dx + dy < 6.5 then return k end
    end
    return PART_STONE
end

-- The cells of the ring, worked out once: three lists, because a table for every cell or a
-- canvas of all the pixels would take too much of an OpenComputers computer's memory.
local function agsRim()
    local at, char, parts = {}, {}, {}
    for row = 0, RIM.h - 1 do
        for col = 0, RIM.w - 1 do
            local px, stone, other, light, chevron, outside = {}, 0, 0, 0, nil, PART_NONE
            for py = 1, 4 do
                for pxl = 1, 2 do
                    local part = rimPart(col * 2 + pxl - 0.5 - RIM.w, row * 4 + py - 0.5 - RIM.h * 2)
                    px[#px + 1] = part
                    if part == PART_STONE then stone = stone + 1
                    elseif part == PART_NONE or part == PART_HOLE then other, outside = other + 1, part
                    else light, chevron = light + 1, part end
                end
            end
            if other < 8 then
                -- a cell shows two colours: the chevron or the ring, on what is behind it. A corner of
                -- a chevron gives way where the edge of the ring takes up more of the cell.
                if light < other then chevron = nil end
                local fg = chevron or PART_STONE
                local bg = (chevron and stone >= other) and PART_STONE or outside
                local dots = 0
                for i, part in ipairs(px) do
                    if part == fg or (not chevron and part < PART_STONE and part > PART_NONE) then dots = dots + BRAILLE[math.floor((i - 1) / 2) + 1][(i - 1) % 2 + 1] end
                end
                at[#at + 1] = (RIM.y + row) * 256 + RIM.x + col
                char[#char + 1] = U(0x2800 + dots)
                parts[#parts + 1] = fg * 16 + bg
            end
        end
    end
    ags.rim = { at = at, char = char, parts = parts }
end

-- direction masks without Lua 5.3's bit operators (OpenComputers can run Lua 5.2)
local function hasBit(mask, bit) return math.floor(mask / bit) % 2 == 1 end
local function orMask(a, b)
    for _, bit in ipairs({ 1, 2, 4, 8 }) do
        if hasBit(b, bit) and not hasBit(a, bit) then a = a + bit end
    end
    return a
end

-- The wires: a bracket beside each chevron, and a line from it to the chevron's place in the
-- address box. The ones on the right go across to the box, the ones on the left go round under
-- the gate, and the two at the bottom drop below those. Each has its own column beside the box.
-- bracket: the cells it spans, and the side its ends point to; path: corners, from the bracket on
local WIRES = {
    { bracket = { 93, 8, 97, 8 }, ends = 4, path = { 95, 8, 95, 7, 124, 7 } },
    { bracket = { 110, 18, 110, 20 }, ends = 8, path = { 110, 19, 112, 19, 112, 8, 124, 8 } },
    { bracket = { 109, 27, 109, 29 }, ends = 8, path = { 109, 28, 114, 28, 114, 9, 124, 9 } },
    { bracket = { 50, 27, 50, 29 }, ends = 2, path = { 50, 28, 48, 28, 48, 39, 116, 39, 116, 10, 124, 10 } },
    { bracket = { 49, 18, 49, 20 }, ends = 2, path = { 49, 19, 46, 19, 46, 40, 118, 40, 118, 11, 124, 11 } },
    { bracket = { 62, 8, 66, 8 }, ends = 4, path = { 64, 8, 64, 7, 44, 7, 44, 41, 120, 41, 120, 12, 124, 12 } },
    { bracket = { 88, 38, 92, 38 }, ends = 1, path = { 90, 38, 90, 42, 122, 42, 122, 13, 124, 13 } },
    { bracket = { 67, 38, 71, 38 }, ends = 1, path = { 69, 38, 69, 43, 124, 43, 124, 14 } },
    { bracket = { 76, 7, 83, 7 }, ends = 4, path = {} },
}

local function agsWires()
    -- every cell a wire passes: wires[y][x] = { [k] = directions }
    local cells = {}
    local function mark(x, y, k, bit)
        cells[y] = cells[y] or {}
        local c = cells[y][x] or {}
        cells[y][x] = c
        c[k] = orMask(c[k] or 0, bit)
    end
    local function line(k, x1, y1, x2, y2)
        local dx = x2 > x1 and 1 or (x2 < x1 and -1 or 0)
        local dy = y2 > y1 and 1 or (y2 < y1 and -1 or 0)
        local fwd = dx == 1 and 2 or (dx == -1 and 8 or (dy == 1 and 4 or 1))
        local back = dx == 1 and 8 or (dx == -1 and 2 or (dy == 1 and 1 or 4))
        while x1 ~= x2 or y1 ~= y2 do
            mark(x1, y1, k, fwd)
            x1, y1 = x1 + dx, y1 + dy
            mark(x1, y1, k, back)
        end
    end
    for k, wire in ipairs(WIRES) do
        local b, p = wire.bracket, wire.path
        line(k, b[1], b[2], b[3], b[4])
        mark(b[1], b[2], k, wire.ends)
        mark(b[3], b[4], k, wire.ends)
        for i = 1, #p - 3, 2 do line(k, p[i], p[i + 1], p[i + 2], p[i + 3]) end
    end
    ags.wires = cells
end

-- the thick wire from the top chevron to Origin
local THICK = { h = U(0x2836), left = U(0x28B8), right = U(0x2847), cornerL = U(0x28B0), cornerR = U(0x2876) }

local function drawOriginWire(c)
    text(79, 3, THICK.cornerL .. THICK.cornerR .. THICK.h:rep(L.gx - 81), c)
    for y = 4, 6 do text(79, y, THICK.left .. THICK.right, c) end
end

-- this gate's addresses: JSG gives one for each kind of symbols
local SYMBOL_TYPES = { { "MILKYWAY", "Milky Way", "milky_way" }, { "UNIVERSE", "Universe", "universe" }, { "PEGASUS", "Pegasus", "pegasus" } }

local function ownAddresses()
    local out = {}
    if not gate then return out end
    if gate.mod == "jsg112" or gate.mod == "jsg" then
        local map = gate:call(gate.mod == "jsg112" and "stargateAddress" or "getStargateAddress")
        if type(map) == "table" then
            local seen = {}
            for _, t in ipairs(SYMBOL_TYPES) do
                local list = map[t[1]]
                if type(list) == "table" and #list > 0 then
                    seen[t[1]] = true
                    out[#out + 1] = { label = t[2], symbols = list, own = gate.typeId == t[3] }
                end
            end
            for k, list in pairs(map) do
                if not seen[k] and type(list) == "table" and #list > 0 then out[#out + 1] = { label = tostring(k), symbols = list } end
            end
        end
    end
    if #out == 0 and gate.localAddress then
        out[1] = { label = gate.typeName, text = A.format(gate.localAddress), own = true }
    end
    return out
end

local function agsGate()
    ags.keys = Dk and gate and Dk.keys(gate) or nil
    ags.own = ownAddresses()
    ags.extrasAt = -99
end

-- laid out on the 160 x 50 cells of a tier 3 screen, cell for cell like AGS
local function layoutAGS()
    L.mode = "ags"
    -- left
    L.lx, L.ly, L.lw, L.lh = 1, 2, 39, 39
    L.listY, L.listH = L.ly + 1, L.lh - 2
    L.logRows = L.listH
    L.buttonY = 41
    -- bottom: the two boxes share a side
    L.statusX, L.statusY, L.statusW, L.statusH = 1, 44, 46, 6
    L.infoX, L.infoY, L.infoW, L.infoH = 46, 44, 115, 6
    L.messageY = 50
    -- right: Origin and the symbols, and the address box beside them
    L.gx, L.gy, L.gw, L.gh = 143, 2, 18, 41
    L.ax, L.ay, L.aw = 125, 6, 18
    -- the wormhole and the iris, inside the ring
    L.picX, L.picY, L.picW, L.picH = RIM.x, RIM.y, RIM.w, RIM.h
    L.picture = true
    canvas = Pixels.newHalf(L.picW, L.picH, colors.black)
    ring = Ring.new(canvas, canvas.w / 2, canvas.h / 2, canvas.w / 2)
    agsRim()
    agsWires()
    if not Dk then
        local ok, m = pcall(require, "sgc.dhd")
        Dk = ok and m or nil
    end
    agsGate()
    buffered = true
    bufClear()
    bufInvalidate()
end

local function layout()
    if CONFIG.screen == "ags" and paletteColors and W >= 160 and H >= 50 then
        if W ~= 160 or H ~= 50 then
            W, H = 160, 50
            gpu.setResolution(W, H)
        end
        return layoutAGS()
    end
    if CONFIG.screen ~= "classic" and paletteColors and W >= 80 and H >= 25 then return layoutConsole() end
    L.mode = "classic"
    buffered = false
    L.picture = CONFIG.gatePicture and paletteColors and W >= 100 and H >= 30
    L.listW = L.picture and math.floor(W * 0.45) or W
    L.listY = 3
    L.listH = H - 7
    L.chevronY = H - 3
    L.stateY = H - 2
    L.messageY = H - 1
    L.buttonY = H
    if L.picture then
        L.picX, L.picY = L.listW + 2, 3
        L.picW, L.picH = W - L.listW - 2, H - 7
        canvas = Pixels.newHalf(L.picW, L.picH, colors.black)
        ring = Ring.new(canvas, canvas.w / 2, canvas.h / 2 + 0.5, math.min(canvas.w, canvas.h) / 2 / 1.1)
    end
end

---------------------------------------------------------------------------
-- The gate
---------------------------------------------------------------------------

local function chevronPlan()
    if not gate then return {}, 7, 0 end
    local origin = gate.originSymbol
    local syms
    if dial.active and dial.address then
        syms = A.symbols(dial.address)
    elseif gate.remote and gate.state ~= "IDLE" then
        syms = A.symbols(gate.remote)
    end
    local lit = gate.connected and 99 or gate.chevrons
    if syms then
        if origin ~= nil then syms[#syms + 1] = origin end
        return syms, #syms, math.min(lit, #syms)
    end
    syms = {}
    for i, s in ipairs(gate.engaged) do syms[i] = s end
    local total = math.max(7, #syms)
    return syms, total, math.min(lit, total)
end

local function shortSymbol(s)
    if type(s) == "number" then return s == 0 and "PoO" or tostring(s) end
    if type(s) == "string" then
        if A.isOriginName(s) then return "PoO" end
        return s:sub(1, 3)
    end
    return "?"
end

local function sendCode(entry)
    if not (entry and entry.idc) then return end
    if gate.mod == "lanteacraft" then
        -- LanteaCraft codes go from a traveller's GDO, not from a computer
        setMessage("Wormhole established to " .. entry.name .. " - send code " .. entry.idc .. " with your GDO", colors.lightBlue)
        return
    end
    local ok, why = gate:sendMessage(IDC.message(entry.idc))
    gdo.outgoing = { code = entry.idc, result = ok and "sent" or "not sent", who = entry.name }
    if ok then setMessage("Wormhole established to " .. entry.name .. " - iris code sent", colors.lightBlue)
    else setMessage("Wormhole established to " .. entry.name .. " - could not send the iris code: " .. tostring(why), colors.orange) end
end

local function onCode(code, info)
    if not opts.irisCodes or gate.outgoing then return end
    if info and info.gateAccepted then
        -- LanteaCraft: the gate checked the code against its own GDO code and moves the iris itself
        local what = info.action == "close" and " - it closes the iris" or " - it opens the iris"
        setMessage("Iris code " .. code .. " accepted by the gate" .. what, colors.lime)
        gdo.incoming = { code = code, result = "accepted", who = "by the gate" }
        logCall({ kind = "code", text = code .. " accepted by the gate" })
        return
    end
    local codes = IDC.load(CONFIG.codesFile)
    trustedCount = #codes
    local trusted = IDC.check(codes, code)
    gdo.incoming = { code = code, result = trusted and "accepted" or "rejected", who = trusted and trusted.name ~= "" and trusted.name or nil }
    if trusted then
        local who = trusted.name ~= "" and trusted.name or ("code " .. code)
        local opening = gate.hasIris and (gate.iris or 0) > 0 and not (info and info.action == "close")
        if opening then
            local ok, why = gate:openIris()
            if ok == false then
                setMessage("Iris code " .. code .. " accepted: " .. who .. " - but the iris won't open: " .. tostring(why), colors.orange)
                logCall({ kind = "code", text = code .. " accepted (" .. who .. ")" })
                return
            end
        end
        gate:sendMessage("IDC:ACCEPTED " .. who)
        setMessage("Iris code " .. code .. " accepted: " .. who .. (opening and " - opening the iris" or ""), colors.lime)
        logCall({ kind = "code", text = code .. " accepted (" .. who .. ")" })
    else
        gate:sendMessage("IDC:REJECTED")
        local iris = gate.hasIris and ((gate.iris or 0) > 0 and " - the iris stays closed" or " - the iris is open") or ""
        setMessage("Unknown iris code " .. code .. iris, colors.red)
        logCall({ kind = "code", text = code .. " rejected" })
    end
end

local function beginCall(kind, name, address)
    call = { name = name, address = address, start = computer.uptime() }
    logCall({ kind = kind, name = name, address = address })
end

local function onGateEvent(info)
    if not info then return end
    local ty = info.type
    if (ty == "chevron" and info.incoming) or ty == "dialin" then
        if dial.active then dial.abort = true end
        if opts.autoIris and gate.hasIris and (gate.iris or 0) < 100 then gate:closeIris() end
        setMessage("Unscheduled offworld activation", colors.red)
    elseif ty == "incoming" then
        local who = info.address and book:describe(info.address)
        setMessage("Incoming wormhole" .. (who and (" from " .. who) or ""), colors.red)
        if opts.autoIris and gate.hasIris and (gate.iris or 0) < 100 then gate:closeIris() end
        beginCall("in", info.address and book:find(info.address) and who or nil, info.address)
    elseif ty == "outgoing" then
        if not dial.active and computer.uptime() - dial.endedAt > 2 then
            local entry = info.address and book:find(info.address)
            beginCall("out", entry and entry.name, info.address)
            sendCode(entry)
        end
    elseif ty == "closed" or ty == "reset" then
        if call and ty == "closed" then
            logCall({ kind = "closed", name = call.name, address = call.address, seconds = computer.uptime() - call.start, text = info.reason })
        end
        call = nil
        if not dial.active and computer.uptime() - dial.endedAt > 2 then
            if info.error then setMessage("Gate reset: " .. tostring(info.reason), colors.red)
            else setMessage("Wormhole closed" .. (info.reason and (": " .. info.reason) or ""), colors.lightGray) end
        end
    elseif ty == "traveler" then
        local name = info.name and tostring(info.name) or "Traveller"
        logCall({ kind = "traveler", text = (info.direction == "out" and "out: " or "in: ") .. name })
        setMessage(name .. (info.direction == "out" and " stepped through the gate" or " came through the gate"), colors.lightBlue)
    elseif ty == "thud" then
        setMessage("Something hit the iris", colors.red)
    elseif ty == "message" then
        local kind, value = IDC.parse(info.text)
        if kind == "code" then onCode(value, info)
        elseif kind == "accepted" then
            setMessage("Iris code accepted" .. (value and (" as " .. value) or "") .. " - the way is open", colors.lime)
            if gdo.outgoing then gdo.outgoing.result = "accepted" end
            logCall({ kind = "code", text = "our code accepted" })
        elseif kind == "rejected" then
            if gdo.outgoing then gdo.outgoing.result = "rejected" end
            setMessage("Iris code rejected - their iris stays closed", colors.red)
            logCall({ kind = "code", text = "our code rejected" })
        else
            setMessage("Message: " .. tostring(info.text), colors.yellow)
        end
    end
    dirty = true
end

local function runDial()
    local ok, why = gate:dial(dial.address, {
        abort = function() return dial.abort end,
        onStep = function() dirty = true computer.pushSignal("gatedial_redraw") end,
    })
    local entry = dial.entry
    if ok then
        setMessage("Wormhole established" .. (entry and (" to " .. entry.name) or ""), colors.lightBlue)
        if entry then entry.last = "ok" end
        beginCall("out", entry and entry.name, dial.address)
        sendCode(entry)
    elseif why == "aborted" then
        setMessage("Dialing aborted", colors.orange)
    else
        setMessage("Dialing failed: " .. tostring(why), colors.red)
        if entry then entry.last = "fail" end
        logCall({ kind = "fail", name = entry and entry.name, address = dial.address, text = tostring(why) })
    end
    if entry then book:save() end
    dial.active, dial.abort = false, false
    dial.endedAt, dial.failed = computer.uptime(), not ok
    gate:poll()
    dirty = true
    computer.pushSignal("gatedial_redraw")
end

local function startDial(entry)
    if not gate then setMessage("No stargate connected", colors.red) return end
    if not (entry and entry.address) then setMessage("That entry has no address yet", colors.orange) return end
    if dial.active then setMessage("Already dialing - X aborts", colors.orange) return end
    gate:poll()
    if gate.state ~= "IDLE" then setMessage("The gate is busy", colors.red) return end
    local dialable, why = A.dialableBy(entry.address, gate.mod)
    if not dialable then setMessage(why, colors.red) return end
    dial.active, dial.abort, dial.entry, dial.address = true, false, entry, entry.address
    gate.remote, gate.outgoing = entry.address, true
    setMessage("Dialing " .. entry.name, colors.lightGray)
    if hasThread then thread.create(runDial) else runDial() end
end

local function closeGate()
    if dial.active then dial.abort = true setMessage("Aborting dial...", colors.orange) return end
    if not gate then return end
    gate:poll()
    if gate.state == "IDLE" then setMessage("The gate is already idle", colors.gray) return end
    local ok, why = gate:close()
    if ok == false and why then setMessage(tostring(why), colors.red)
    else setMessage("Closing the gate", colors.lightGray) end
end

local function toggleIris()
    if not (gate and gate.hasIris) then setMessage("This gate has no iris", colors.gray) return end
    gate:poll()
    if (gate.iris or 0) >= 50 then gate:openIris() setMessage("Opening the iris", colors.lightGray)
    else gate:closeIris() setMessage("Closing the iris", colors.lightGray) end
end

---------------------------------------------------------------------------
-- Screens
---------------------------------------------------------------------------

local STATE_COLORS = { IDLE = colors.gray, DIALING = colors.orange, OPEN = colors.lightBlue, INCOMING = colors.red,
    CLOSING = colors.lightGray, OFFLINE = colors.gray }

local function drawHeader()
    fill(1, 1, W, 1, colors.gray)
    local title = " STARGATE COMMAND"
    if gate then
        local addr = gate.localAddress and A.format(gate.localAddress)
        -- on a narrow screen JSG's symbol names are shortened: Aqu-Cet-Gem-Leo-Sco-Ori
        if addr and unicode.len(title .. gate.typeName .. addr) + 4 > W - 12 and A.kind(gate.localAddress) == "names" then
            local short = {}
            for i, s in ipairs(A.strip(gate.localAddress)) do short[i] = unicode.sub(tostring(s), 1, 3) end
            addr = table.concat(short, "-")
        end
        title = title .. "  " .. gate.typeName .. (addr and ("  " .. addr) or "")
    end
    text(1, 1, fit(title, W - 12), colors.white, colors.gray)
    local st = gate and gate.state or "NO GATE"
    text(W - 11, 1, fit(" " .. st, 11), colors.black, STATE_COLORS[st] or colors.gray)
end

local function drawList()
    local list = entries()
    sel = math.max(1, math.min(sel, math.max(1, #list)))
    if sel <= scroll then scroll = sel - 1 end
    if sel > scroll + L.listH then scroll = sel - L.listH end
    fill(1, L.listY - 1, L.listW, 1, colors.black)
    text(1, L.listY - 1, fit(" ADDRESS BOOK (" .. #list .. ")", L.listW), colors.orange, colors.black)
    for row = 1, L.listH do
        local i = scroll + row
        local e = list[i]
        local y = L.listY + row - 1
        local bg = (i == sel) and colors.gray or colors.black
        if e then
            local addr = e.address and A.format(e.address) or "no address yet"
            local nameW = math.max(8, L.listW - unicode.len(addr) - 4)
            text(1, y, fit(" " .. e.name, nameW), e.last == "fail" and colors.red or colors.white, bg)
            text(nameW + 1, y, fit(" " .. addr, L.listW - nameW), e.address and colors.orange or colors.gray, bg)
            hit(1, y, L.listW, y, function()
                local now = computer.uptime()
                if lastTap.row == i and now - lastTap.t < 1.5 then startDial(e) end
                sel, lastTap.row, lastTap.t = i, i, now
                dirty = true
            end)
        else
            fill(1, y, L.listW, 1, colors.black)
        end
    end
end

local LOG_COLORS = { ["in"] = colors.red, out = colors.lightBlue, fail = colors.orange, closed = colors.lightGray,
    traveler = colors.white, code = colors.lime }

local function drawLog()
    local per = L.listH
    local pages = math.max(1, math.ceil(#log.entries / per))
    logPage = math.max(1, math.min(logPage, pages))
    fill(1, L.listY - 1, L.listW, 1, colors.black)
    text(1, L.listY - 1, fit(" GATE LOG  page " .. logPage .. "/" .. pages .. "  (L: back, Up/Down: pages)", L.listW), colors.orange, colors.black)
    for row = 1, per do
        local e = log.entries[(logPage - 1) * per + row]
        local y = L.listY + row - 1
        fill(1, y, L.listW, 1, colors.black)
        if e then
            local when, label, info = CallLog.describe(e)
            text(2, y, fit(label, 6), LOG_COLORS[e.kind] or colors.white, colors.black)
            text(8, y, fit(when, 14), colors.lightGray, colors.black)
            text(23, y, fit(info, L.listW - 23), colors.white, colors.black)
        end
    end
    if #log.entries == 0 then text(2, L.listY, "Nothing has gone through the gate yet", colors.lightGray, colors.black) end
end

local function drawPicture()
    if not L.picture or not gate then return end
    local t = computer.uptime()
    local syms, total, lit = chevronPlan()
    canvas:clear(colors.black)
    if style.stars or style.backdrop then
        for y = 1, canvas.h do
            for x = 1, canvas.w do
                local c = Ring.backdropAt(style, x, y, ring.cx, ring.cy, ring.R)
                if c then canvas:set(x, y, c) end
            end
        end
    end
    local glyphs = {}
    if gate.originSymbol == 0 then for _, s in ipairs(gate.engaged) do glyphs[s] = true end end
    ring:draw(style, {
        t = t, symbols = gate.symbolCount or 39, rotation = gate:rotation() or 0,
        lit = lit, total = total, glyphs = glyphs,
        chase = (gate.state == "DIALING" or (gate.state == "INCOMING" and not gate.connected)) and (t * 200) % 360 or nil,
        openedAt = gate.connected and gate.openedAt or nil,
        closingAt = not gate.connected and gate.closingAt or nil,
        iris = gate.iris,
    })
    canvas:drawHalf(function(x, y, s, fgi, bgi)
        if buffered then return bufText(x, y, s, 2 ^ fgi, 2 ^ bgi) end
        setFg(2 ^ fgi)
        setBg(2 ^ bgi)
        gpu.set(x, y, s)
    end, L.picX, L.picY)
    pictureAt = t
end

local function drawStatus()
    -- chevrons
    fill(1, L.chevronY, W, 1, colors.black)
    local syms, total, lit = chevronPlan()
    local x = 2
    for i = 1, total do
        local on = i <= lit
        local label = "\226\150\188" .. (syms[i] ~= nil and shortSymbol(syms[i]) or "")
        if x + unicode.len(label) > W then break end
        text(x, L.chevronY, label, on and (i == total and colors.red or colors.orange) or colors.gray, colors.black)
        x = x + unicode.len(label) + 1
    end
    -- state line
    fill(1, L.stateY, W, 1, colors.black)
    if gate then
        local s = gate.state
        if gate.connected then
            local secs = math.floor(gate:openSeconds() or 0)
            local who = gate.remote and book:describe(gate.remote)
            s = (gate.outgoing and "Wormhole open" .. (who and (" to " .. who) or "") or "Incoming wormhole" .. (who and (" from " .. who) or ""))
                .. string.format("  %02d:%02d", math.floor(secs / 60), secs % 60)
        elseif dial.active then
            s = "Dialing " .. (dial.entry and dial.entry.name or A.format(dial.address))
        end
        local iris = gate.hasIris and (gate.iris == nil and "?" or (gate.iris >= 100 and "closed" or (gate.iris <= 0 and "open" or "moving"))) or "none"
        local energy = gate.energy and string.format("  Energy %.0f %s", gate.energy, gate.energyUnit or "") or ""
        text(2, L.stateY, fit(s .. "   Iris: " .. iris .. energy, W - 2), STATE_COLORS[gate.state] or colors.white, colors.black)
    else
        text(2, L.stateY, "No stargate component - connect the computer to the gate", colors.red, colors.black)
    end
    -- message
    fill(1, L.messageY, W, 1, colors.black)
    text(2, L.messageY, fit(message.text, W - 2), message.color, colors.black)
    -- buttons
    fill(1, L.buttonY, W, 1, colors.gray)
    local bx = 2
    local list = entries()
    bx = button(bx, L.buttonY, " Dial ", colors.black, colors.orange, function() startDial(list[sel]) end) + 1
    bx = button(bx, L.buttonY, dial.active and " Abort " or " Close ", colors.white, colors.red, closeGate) + 1
    bx = button(bx, L.buttonY, " Iris ", colors.black, colors.lightGray, toggleIris) + 1
    bx = button(bx, L.buttonY, view == "log" and " List " or " Log ", colors.black, colors.lightGray, function()
        view = view == "log" and "list" or "log"
        full = true
    end) + 1
    bx = button(bx, L.buttonY, " Quit ", colors.white, colors.gray, function() running = false end)
    text(math.max(bx + 2, W - 30), L.buttonY, fit("N new  E edit  D delete", math.min(30, W - bx - 2)), colors.lightGray, colors.gray)
end

---------------------------------------------------------------------------
-- The console
---------------------------------------------------------------------------

local editEntry, deleteEntry -- below, with the other typed input

local DASH_H, DASH_V = "\226\149\140", "\226\149\142" -- U+254C, U+254E
local BOX = { tl = "\226\148\140", tr = "\226\148\144", bl = "\226\148\148", br = "\226\148\152", h = "\226\148\128", v = "\226\148\130" }
local UP, DOWN = "\226\150\178", "\226\150\188" -- U+25B2, U+25BC

local function centered(s, w)
    s = tostring(s)
    local n = unicode.len(s)
    if n >= w then return unicode.sub(s, 1, w) end
    local l = math.floor((w - n) / 2)
    return (" "):rep(l) .. s .. (" "):rep(w - n - l)
end

local function rightAligned(s, w)
    s = tostring(s)
    local n = unicode.len(s)
    if n >= w then return unicode.sub(s, 1, w) end
    return (" "):rep(w - n) .. s
end

local function label(x, y, s, w)
    text(x, y, w and fit(s, w) or s, colors.lightGray, colors.black)
end

-- a filled block with its label in the middle; tapping it calls fn
local function block(x, y, w, h, s, fg, bg, fn)
    if w < 1 then return end
    fill(x, y, w, h, bg)
    text(x, y + math.floor((h - 1) / 2), centered(s, w), fg, bg)
    if fn then hit(x, y, x + w - 1, y + h - 1, fn) end
end

-- buttons side by side, sharing the width w: list of { label, fg, bg, fn }
local function buttonRow(x, y, w, h, list)
    local n = #list
    local bw = math.floor((w - (n - 1)) / n)
    for i, b in ipairs(list) do
        local bx = x + (i - 1) * (bw + 1)
        block(bx, y, i == n and (x + w - bx) or bw, h, b[1], b[2], b[3], b[4])
    end
end

local function box(x, y, w, h, color)
    text(x, y, BOX.tl .. BOX.h:rep(w - 2) .. BOX.tr, color)
    for yy = y + 1, y + h - 2 do
        text(x, yy, BOX.v, color)
        text(x + w - 1, yy, BOX.v, color)
    end
    text(x, y + h - 1, BOX.bl .. BOX.h:rep(w - 2) .. BOX.br, color)
end

-- words (or JSG symbol names) on lines of at most w characters
local function wrap(address, w, maxLines)
    local words = {}
    if A.kind(address) == "names" then
        local names = A.strip(address)
        for i, s in ipairs(names) do words[i] = tostring(s) .. (i < #names and "," or "") end
    else
        for word in tostring(A.format(address)):gmatch("%S+") do words[#words + 1] = word end
    end
    local lines, line = {}, ""
    for _, word in ipairs(words) do
        if line == "" then line = word
        elseif unicode.len(line) + 1 + unicode.len(word) <= w then line = line .. " " .. word
        else lines[#lines + 1] = line line = word end
    end
    if line ~= "" then lines[#lines + 1] = line end
    if maxLines and #lines > maxLines then
        local last = lines[maxLines]
        for i = maxLines + 1, #lines do last = last .. " " .. lines[i] end
        lines = { table.unpack(lines, 1, maxLines) }
        lines[maxLines] = unicode.len(last) > w and (unicode.sub(last, 1, w - 3) .. "...") or last
    end
    return lines
end

-- JSG's symbol names shortened: Aqu-Cet-Gem-Leo-Sco-Ori
local function shortAddress(address)
    if A.kind(address) ~= "names" then return A.format(address) end
    local short = {}
    for i, s in ipairs(A.strip(address)) do short[i] = unicode.sub(tostring(s), 1, 3) end
    return table.concat(short, "-")
end

local function energyText(e, unit)
    if type(e) ~= "number" then return "-" end
    local s
    if e >= 1e9 then s = string.format("%.2fG", e / 1e9)
    elseif e >= 1e6 then s = string.format("%.2fM", e / 1e6)
    elseif e >= 1e4 then s = string.format("%.1fk", e / 1e3)
    else s = string.format("%.0f", e) end
    return s .. " " .. (unit or "")
end

local function mmss(secs)
    secs = math.floor(secs or 0)
    return string.format("%02d:%02d", math.floor(secs / 60), secs % 60)
end

local function flashOn() return math.floor(computer.uptime() * 2) % 2 == 0 end

-- what the gate is doing: badge text, text colour, badge colour
local function stateBadge()
    if not gate then return "NO GATE", colors.lightGray, colors.gray end
    local st = gate.state
    if gate.connected then
        if gate.outgoing then return "WORMHOLE OPEN", colors.black, colors.lightBlue end
        return "INCOMING WORMHOLE", colors.white, colors.red
    end
    if dial.active or st == "DIALING" then return "DIALING", colors.black, colors.orange end
    if st == "INCOMING" then return "INCOMING", colors.white, flashOn() and colors.red or colors.magenta end
    if st == "CLOSING" then return "CLOSING", colors.black, colors.lightGray end
    if st == "OFFLINE" then return "OFFLINE", colors.lightGray, colors.gray end
    return "IDLE", colors.black, colors.lightGray
end

local function irisBadge()
    if not (gate and gate.hasIris) then return "NO IRIS", colors.lightGray, colors.gray end
    local i = gate.iris
    if i == nil then return "UNKNOWN", colors.black, colors.lightGray end
    if i >= 100 then return "CLOSED", colors.white, colors.red end
    if i <= 0 then return "OPEN", colors.black, colors.lime end
    return "MOVING", colors.black, colors.yellow
end

-- one line about the wormhole, and its colour
local function gateLine()
    if not gate then return "No stargate: cable the computer to the gate", colors.red end
    if gate.connected then
        local who = gate.remote and book:describe(gate.remote)
        local secs = mmss(gate:openSeconds())
        if gate.outgoing then return "Wormhole open" .. (who and (" to " .. who) or "") .. "  " .. secs, colors.lightBlue end
        return "Incoming wormhole" .. (who and (" from " .. who) or "") .. "  " .. secs, colors.red
    end
    if dial.active then
        local _, total, lit = chevronPlan()
        return "Dialing " .. (dial.entry and dial.entry.name or A.format(dial.address)) .. "  chevron " .. lit .. " of " .. total, colors.orange
    end
    local st = gate.state
    if st == "INCOMING" then return "Unscheduled offworld activation", colors.red end
    if st == "DIALING" then return "Dialing (DHD)", colors.orange end
    if st == "CLOSING" then return "Wormhole closing", colors.lightGray end
    if st == "OFFLINE" then return "The gate is not complete", colors.gray end
    return "Gate idle", colors.lightGray
end

local function drawFrame()
    local c = colors.gray
    text(1, 1, DASH_H:rep(W), c)
    text(1, L.sepY, DASH_H:rep(W), c)
    text(1, L.footY, DASH_H:rep(W), c)
    for y = 2, L.footY - 1 do
        if y ~= L.sepY then
            text(1, y, DASH_V, c)
            text(W, y, DASH_V, c)
            if not (view == "log" and y > L.sepY) then text(L.sep1, y, DASH_V, c) end
            text(L.sep2, y, DASH_V, c)
        end
    end
end

local function drawConsoleHeader()
    local y = L.headY
    -- logo
    if L.logoRows then
        for i, row in ipairs(L.logoRows) do text(L.aX, y + i - 1, row, colors.orange) end
        local lx = L.aX + L.logoW + 2
        if L.sep1 - lx >= 10 then
            text(lx, y, fit("gatedial", L.sep1 - lx - 1), colors.lightGray)
            text(lx, y + 1, fit("v" .. VERSION, L.sep1 - lx - 1), colors.gray)
        end
    else
        text(L.aX, y, fit(L.logo, L.aW), colors.orange)
        text(L.aX, y + 1, fit("gatedial " .. VERSION, L.aW), colors.lightGray)
    end
    -- the gate
    local x, w = L.bX, L.bW
    if not gate then
        text(x, y, fit("NO STARGATE", w), colors.red)
        text(x, y + 1, fit("Cable the computer to the", w), colors.lightGray)
        text(x, y + 2, fit("gate's base or interface", w), colors.lightGray)
    else
        local addr = gate.localAddress
        if L.headH >= 6 then
            label(x, y, "STARGATE", w)
            text(x, y + 1, fit(gate.typeName, w), colors.white)
            text(x, y + 2, fit(gate.interfaceName, w), colors.gray)
            label(x, y + L.headH - 3, "LOCAL ADDRESS", w)
            local lines = addr and wrap(addr, w, 2) or { "unknown" }
            for i, s in ipairs(lines) do text(x, y + L.headH - 3 + i, fit(s, w), colors.orange) end
        else
            text(x, y, fit(gate.typeName .. " stargate", w), colors.white)
            label(x, y + 1, "LOCAL ADDRESS", w)
            local lines = addr and wrap(addr, w, 2) or { "unknown" }
            for i, s in ipairs(lines) do text(x, y + 1 + i, fit(s, w), colors.orange) end
        end
    end
    -- state, iris and energy
    x, w = L.cX, L.cW
    local st, stFg, stBg = stateBadge()
    local ir, irFg, irBg = irisBadge()
    local energy = gate and energyText(gate.energy, gate.energyUnit) or "-"
    if L.headH >= 6 then
        local sw = math.floor(w * 0.42)
        local iw = math.floor(w * 0.2)
        local ex = x + sw + iw + 4
        local ew = x + w - ex
        label(x, y, "GATE STATUS", sw)
        block(x, y + 1, sw, 3, st, stFg, stBg)
        label(x + sw + 2, y, "IRIS", iw)
        block(x + sw + 2, y + 1, iw, 3, ir, irFg, irBg, gate and gate.hasIris and toggleIris or nil)
        label(ex, y, "ENERGY", ew)
        text(ex, y + 2, fit(energy, ew), colors.white)
        if maxEnergy and maxEnergy > 0 and gate and type(gate.energy) == "number" then
            local filled = math.floor(math.max(0, math.min(1, gate.energy / maxEnergy)) * ew + 0.5)
            fill(ex, y + 3, filled, 1, colors.orange)
            fill(ex + filled, y + 3, ew - filled, 1, colors.gray)
        end
        -- the gate on the other side
        local remote = dial.active and dial.address or (gate and gate.state ~= "IDLE" and gate.remote) or nil
        local who = remote and book:describe(remote)
        label(x, y + 5, "REMOTE", 8)
        if remote then
            text(x + 8, y + 5, fit(who, w - 8), colors.white)
            local used = 8 + unicode.len(who) + 2
            if who ~= A.format(remote) and used < w then text(x + used, y + 5, fit(shortAddress(remote), w - used), colors.orange) end
        else
            text(x + 8, y + 5, fit(gate and gate.state ~= "IDLE" and "unknown gate" or "-", w - 8), colors.gray)
        end
    else
        block(x, y, w, 1, st, stFg, stBg)
        block(x, y + 1, w, 1, ir == "NO IRIS" and ir or ("IRIS " .. ir), irFg, irBg, gate and gate.hasIris and toggleIris or nil)
        text(x, y + 2, fit(energy, w), colors.white)
        if gate and gate.connected then text(x, y + 3, fit("open " .. mmss(gate:openSeconds()), w), colors.lightGray) end
    end
end

local function drawBook()
    local x, y, w = L.aX, L.mainY, L.aW
    local list = entries()
    sel = math.max(1, math.min(sel, math.max(1, #list)))
    if sel <= scroll then scroll = sel - 1 end
    if sel > scroll + L.listH then scroll = sel - L.listH end
    scroll = math.max(0, math.min(scroll, math.max(0, #list - L.listH)))
    label(x, y, "ADDRESS BOOK", w - 6)
    text(x + w - 6, y, rightAligned(tostring(#list), 6), colors.gray)
    box(x, y + 1, w, L.listH + 2, colors.gray)
    for row = 1, L.listH do
        local i = scroll + row
        local e = list[i]
        local yy = y + 1 + row
        if e then
            local selected = i == sel
            local bg = selected and colors.blue or colors.black
            local fg = selected and colors.white or (e.last == "fail" and colors.red or (e.address and colors.white or colors.gray))
            local tag = e.idc and "IDC " or ""
            text(x + 1, yy, fit(" " .. e.name, w - 2 - unicode.len(tag)), fg, bg)
            if tag ~= "" then text(x + w - 1 - unicode.len(tag), yy, tag, selected and colors.lightBlue or colors.cyan, bg) end
            hit(x + 1, yy, x + w - 2, yy, function()
                local now = computer.uptime()
                if lastTap.row == i and now - lastTap.t < 1.5 then startDial(e) end
                sel, lastTap.row, lastTap.t = i, i, now
                dirty = true
            end)
        end
    end
    if #list == 0 then text(x + 2, y + 2, fit("Empty - N adds an address", w - 4), colors.lightGray) end
    if scroll > 0 then text(x + w - 1, y + 2, UP, colors.orange) end
    if scroll + L.listH < #list then text(x + w - 1, y + 1 + L.listH, DOWN, colors.orange) end
    hit(x + w - 1, y + 2, x + w - 1, y + 2, function() sel = math.max(1, sel - L.listH) end)
    hit(x + w - 1, y + 1 + L.listH, x + w - 1, y + 1 + L.listH, function() sel = sel + L.listH end)
    local blue, white = colors.blue, colors.white
    local function new() editEntry(nil) end
    local function edit() editEntry(list[sel]) end
    local function delete() deleteEntry(list[sel]) end
    local function openLog() view = "log" full = true end
    local by = L.mainY + L.mainH - 1
    if L.big then
        buttonRow(x, by - 2, w, 1, { { "NEW", white, blue, new }, { "EDIT", white, blue, edit }, { "DELETE", white, blue, delete } })
        buttonRow(x, by, w, 1, { { "LOG", white, blue, openLog }, { "QUIT", colors.lightGray, colors.gray, function() running = false end } })
    else
        buttonRow(x, by, w, 1, { { "NEW", white, blue, new }, { "EDIT", white, blue, edit }, { "DEL", white, blue, delete }, { "LOG", white, blue, openLog } })
    end
end

local function drawConsoleLog()
    local x, y = L.aX, L.mainY
    local w = L.bX + L.bW - x
    local per = L.logRows
    local pages = math.max(1, math.ceil(#log.entries / per))
    logPage = math.max(1, math.min(logPage, pages))
    label(x, y, "GATE LOG", w - 12)
    text(x + w - 12, y, rightAligned("page " .. logPage .. "/" .. pages, 12), colors.gray)
    box(x, y + 1, w, per + 2, colors.gray)
    for row = 1, per do
        local e = log.entries[(logPage - 1) * per + row]
        local yy = y + 1 + row
        if e then
            local when, kind, info = CallLog.describe(e)
            text(x + 2, yy, fit(kind, 6), LOG_COLORS[e.kind] or colors.white)
            text(x + 9, yy, fit(when, 14), colors.lightGray)
            text(x + 24, yy, fit(info, w - 26), colors.white)
        end
    end
    if #log.entries == 0 then text(x + 2, y + 2, "Nothing has gone through the gate yet", colors.lightGray) end
    local blue, white = colors.blue, colors.white
    buttonRow(x, y + L.mainH - 1, w, 1, {
        { "BACK", white, blue, function() view = "list" full = true end },
        { "NEWER", white, blue, function() logPage = logPage - 1 end },
        { "OLDER", white, blue, function() logPage = logPage + 1 end },
    })
end

local function toggleLine(x, y, w, name, key)
    local on = opts[key]
    text(x, y, fit(name, w - 6), colors.white)
    text(x + w - 5, y, on and " ON  " or " OFF ", on and colors.black or colors.lightGray, on and colors.lime or colors.gray)
    hit(x, y, x + w - 1, y, function() toggleOpt(key) end)
end

local GDO_COLORS = { accepted = colors.lime, rejected = colors.red, sent = colors.lightBlue, ["not sent"] = colors.orange }

local function gdoLine(x, y, w, prefix, g)
    if not g then
        text(x, y, fit(prefix .. "  -", w), colors.gray)
        return
    end
    local s = prefix .. "  " .. g.code .. "  " .. g.result .. (g.who and (" (" .. g.who .. ")") or "")
    text(x, y, fit(s, w), GDO_COLORS[g.result] or colors.white)
end

local function drawControls()
    local x, y, w = L.bX, L.mainY, L.bW
    local list = entries()
    local e = list[sel]
    label(x, y, "SELECTED", w - 8)
    if #list > 0 then text(x + w - 8, y, rightAligned(sel .. "/" .. #list, 8), colors.gray) end
    local busy = gate and (gate.state ~= "IDLE" or dial.active)
    local dialLabel, dialFg, dialBg = "DIAL", colors.white, colors.blue
    if dial.active then dialLabel, dialFg, dialBg = "ABORT DIALING", colors.black, colors.orange
    elseif not (gate and e and e.address) or busy then dialFg, dialBg = colors.lightGray, colors.gray end
    local closeFg, closeBg = colors.lightGray, colors.gray
    if gate and gate.state ~= "IDLE" and not dial.active then closeFg, closeBg = colors.white, colors.red end
    local irisLabel, irisFg, irisBg = "NO IRIS", colors.lightGray, colors.gray
    if gate and gate.hasIris then
        irisLabel = (gate.iris or 0) >= 50 and "OPEN IRIS" or "CLOSE IRIS"
        irisFg, irisBg = colors.white, colors.blue
    end
    local function dialIt() if dial.active then closeGate() else startDial(e) end end
    local codeText = e and (e.idc or "none") or ""
    if L.mainH >= 34 then
        label(x, y + 2, "NAME", w)
        block(x, y + 3, w, 1, "", colors.white, colors.gray)
        text(x + 1, y + 3, fit(e and e.name or "-", w - 2), colors.white, colors.gray)
        label(x, y + 5, "ADDRESS", w)
        fill(x, y + 6, w, 2, colors.gray)
        local lines = e and e.address and wrap(e.address, w - 2, 2) or { e and "no address yet" or "-" }
        for i, s in ipairs(lines) do text(x + 1, y + 5 + i, fit(s, w - 2), e and e.address and colors.orange or colors.lightGray, colors.gray) end
        label(x, y + 9, "IRIS CODE TO SEND", w)
        fill(x, y + 10, w, 1, colors.gray)
        text(x + 1, y + 10, fit(codeText, w - 2), e and e.idc and colors.white or colors.lightGray, colors.gray)
        block(x, y + 12, w, 3, dialLabel, dialFg, dialBg, dialIt)
        block(x, y + 16, w, 3, "CLOSE GATE", closeFg, closeBg, closeGate)
        block(x, y + 20, w, 3, irisLabel, irisFg, irisBg, toggleIris)
        label(x, y + 24, "SWITCHES", w)
        toggleLine(x, y + 25, w, "Automatic iris", "autoIris")
        toggleLine(x, y + 26, w, "Iris code check", "irisCodes")
        toggleLine(x, y + 27, w, "Alarm", "alarm")
        label(x, y + 29, "GDO", w - 10)
        text(x + w - 10, y + 29, rightAligned(trustedCount .. " trusted", 10), colors.gray)
        gdoLine(x, y + 30, w, "IN ", gdo.incoming)
        gdoLine(x, y + 31, w, "OUT", gdo.outgoing)
        text(x, y + 32, fit("idc add <code> <name>", w), colors.gray)
    else
        fill(x, y + 1, w, 3, colors.gray)
        text(x + 1, y + 1, fit(e and e.name or "-", w - 2), colors.white, colors.gray)
        text(x + 1, y + 2, fit(e and e.address and shortAddress(e.address) or (e and "no address yet" or "-"), w - 2), e and e.address and colors.orange or colors.lightGray, colors.gray)
        text(x + 1, y + 3, fit("Code " .. codeText, w - 2), colors.lightGray, colors.gray)
        block(x, y + 5, w, 1, dialLabel, dialFg, dialBg, dialIt)
        buttonRow(x, y + 7, w, 1, { { "CLOSE", closeFg, closeBg, closeGate }, { irisLabel, irisFg, irisBg, toggleIris } })
        toggleLine(x, y + 9, w, "Auto iris", "autoIris")
        toggleLine(x, y + 10, w, "Code check", "irisCodes")
        toggleLine(x, y + 11, w, "Alarm", "alarm")
        label(x, y + 13, "GDO  " .. trustedCount .. " trusted", w)
        gdoLine(x, y + 14, w, "IN ", gdo.incoming)
        gdoLine(x, y + 15, w, "OUT", gdo.outgoing)
    end
end

-- the chevrons, top to bottom: a box each, lit as it locks, with its symbol
local function drawChevrons()
    local syms, total, lit = chevronPlan()
    local x, w = L.cX + L.cW - L.chevW, L.chevW
    if L.picture then
        label(x, L.mainY, "CHEVRONS", w)
        local top, rows = L.picY, L.picH
        local gap = total > 1 and math.min(2, math.floor((rows - total * 3) / (total - 1))) or 0
        gap = math.max(0, gap)
        local used = total * 3 + (total - 1) * gap
        local y = top + math.max(0, math.floor((rows - used) / 2))
        for i = 1, total do
            local on = i <= lit
            local c = on and (i == total and colors.red or colors.orange) or colors.gray
            local name = syms[i] ~= nil and (A.isOriginName(syms[i]) and "Origin" or (syms[i] == 0 and "PoO" or tostring(syms[i]))) or ""
            if on then
                fill(x, y, 5, 3, c)
                text(x, y + 1, centered(tostring(i), 5), colors.black, c)
            else
                box(x, y, 5, 3, c)
                text(x + 1, y + 1, centered(tostring(i), 3), colors.gray)
            end
            text(x + 6, y + 1, fit(name, w - 6), on and colors.white or colors.gray)
            y = y + 3 + gap
        end
    else
        label(L.cX, L.mainY, "CHEVRONS", L.cW)
        for i = 1, total do
            local on = i <= lit
            local c = on and (i == total and colors.red or colors.orange) or colors.gray
            local y = L.mainY + 1 + i
            text(L.cX, y, on and "\226\150\160" or "\226\150\161", c) -- U+25A0, U+25A1
            text(L.cX + 2, y, fit(i .. " " .. (syms[i] ~= nil and shortSymbol(syms[i]) or ""), L.cW - 2), on and colors.white or colors.gray)
        end
        local line, c = gateLine()
        local lines = {}
        for word in line:gmatch("%S+") do
            if #lines == 0 or unicode.len(lines[#lines]) + 1 + unicode.len(word) > L.cW then lines[#lines + 1] = word
            else lines[#lines] = lines[#lines] .. " " .. word end
        end
        for i = 1, math.min(#lines, L.mainH - total - 3) do
            text(L.cX, L.mainY + total + 2 + i, fit(lines[i], L.cW), c)
        end
    end
end

local function drawGatePanel()
    if L.picture then
        label(L.cX, L.mainY, gate and (gate.typeName:upper() .. " STARGATE") or "STARGATE", L.picW)
        if gate then drawPicture()
        else text(L.cX + 2, L.picY + math.floor(L.picH / 2), fit("No stargate connected", L.picW - 4), colors.red) end
        local line, c = gateLine()
        local y = L.mainY + L.mainH - 2
        text(L.cX, y, fit(line, L.cW), c)
        -- the chevrons as a bar
        local _, total, lit = chevronPlan()
        local bw = L.cW - 8
        local filled = total > 0 and math.floor(bw * lit / total + 0.5) or 0
        fill(L.cX, y + 1, filled, 1, gate and gate.connected and colors.lightBlue or colors.orange)
        fill(L.cX + filled, y + 1, bw - filled, 1, colors.gray)
        text(L.cX + bw + 1, y + 1, fit(lit .. "/" .. total, 7), colors.lightGray)
    end
    drawChevrons()
end

local function drawFooter()
    text(3, L.messageY, fit(message.text, W - 4), message.color)
    local hints = "Enter dial  X close  I iris  A auto iris  N/E/D new/edit/delete  L log  Q quit"
    if W < 120 then hints = "Enter dial  X close  I iris  A auto iris  L log  Q quit" end
    local ver = "gatedial " .. VERSION
    text(3, L.hintY, fit(hints, W - 6 - unicode.len(ver)), colors.gray)
    text(W - 1 - unicode.len(ver), L.hintY, ver, colors.gray)
end

local function drawConsole()
    drawFrame()
    drawConsoleHeader()
    if view == "log" then drawConsoleLog()
    else
        drawBook()
        drawControls()
    end
    drawGatePanel()
    drawFooter()
end

---------------------------------------------------------------------------
-- The AGS screen
---------------------------------------------------------------------------

local function dbox(x, y, w, h, c)
    text(x, y, DB.tl .. DB.h:rep(w - 2) .. DB.tr, c)
    for yy = y + 1, y + h - 2 do
        text(x, yy, DB.v, c)
        text(x + w - 1, yy, DB.v, c)
    end
    text(x, y + h - 1, DB.bl .. DB.h:rep(w - 2) .. DB.br, c)
end

-- a tab in the top edge of a box; returns the column after it
local function dtab(x, y, s, active, fn, fg, bg)
    local n = unicode.len(s)
    text(x, y, DB.tabL, colors.white)
    text(x + 1, y, s, fg or colors.white, bg or (active and colors.lightGray or colors.black))
    text(x + 1 + n, y, DB.tabR, colors.white)
    if fn then hit(x + 1, y, x + n, y, fn) end
    return x + n + 2
end

-- a button in a box of single lines, pad spaces either side of its text; returns the column
-- for the next one
local function agsButton(x, y, s, enabled, fn, pad)
    s = (" "):rep(pad or 0) .. s .. (" "):rep(pad or 0)
    local n = unicode.len(s)
    local c = enabled and colors.white or colors.brown
    text(x, y, SB.tl .. SB.h:rep(n) .. SB.tr, c)
    text(x, y + 1, SB.v .. s .. SB.v, c)
    text(x, y + 2, SB.bl .. SB.h:rep(n) .. SB.br, c)
    if enabled and fn then hit(x, y, x + n + 1, y + 2, fn) end
    return x + n + 3
end

-- the address in the box beside the gate, how many of its chevrons have locked, and what it is:
-- "dial" (being dialed), "remote" (the other side), "draft" (picked by hand) or "entry"
local function agsAddress()
    if dial.active and dial.address then
        local _, _, lit = chevronPlan()
        return A.symbols(dial.address), lit, "dial"
    end
    if gate and gate.state ~= "IDLE" then
        if gate.remote then
            local _, _, lit = chevronPlan()
            return A.symbols(gate.remote), lit, "remote"
        end
        return {}, 0, "remote"
    end
    if ags.draft then return ags.draft, 0, "draft" end
    local e = entries()[sel]
    if e and e.address then return A.symbols(e.address), 0, "entry" end
    return {}, 0, "entry"
end

local function agsSelect(i)
    sel = i
    ags.draft = nil
end

-- a symbol tapped in the list: add it to the address, or take it out again
local function agsPick(symbol)
    if not (gate and ags.keys) then return end
    if dial.active or gate.state ~= "IDLE" then setMessage("The gate is busy", colors.orange) return end
    local draft = ags.draft or {}
    ags.draft = draft
    if ags.keys.kind ~= "letters" then
        for i, s in ipairs(draft) do
            if tostring(s):lower() == tostring(symbol):lower() then
                table.remove(draft, i)
                return
            end
        end
    end
    if #draft >= ags.keys.max then
        setMessage("An address has at most " .. ags.keys.max .. " symbols here", colors.orange)
        return
    end
    draft[#draft + 1] = symbol
end

local function agsReset()
    ags.draft = {}
    setMessage("Address cleared: pick its symbols on the right", colors.lightGray)
end

local function agsBackspace()
    if ags.draft and #ags.draft > 0 then table.remove(ags.draft) end
end

-- dials what the box shows: the symbols picked by hand, or the selected entry
local function agsDial()
    if dial.active then setMessage("Already dialing - Close Gate stops it", colors.orange) return end
    local symbols, _, from = agsAddress()
    if from ~= "draft" then return startDial(entries()[sel]) end
    if #symbols == 0 then setMessage("Pick the symbols of an address on the right, or an entry", colors.orange) return end
    if not ags.keys.lengths[#symbols] then
        setMessage("An address for this gate has " .. Dk.lengthText(ags.keys) .. " symbols", colors.orange)
        return
    end
    local address = Dk.address(ags.keys, symbols)
    startDial(book:find(address) or { name = book:describe(address), address = address })
end

local function agsNew()
    local count = #book.entries
    local preset = ags.draft and #ags.draft > 0 and Dk.address(ags.keys, ags.draft) or nil
    editEntry(nil, preset)
    if #book.entries > count then
        ags.draft = nil
        local list = entries()
        for i, e in ipairs(list) do if e == book.entries[#book.entries] then sel = i end end
    end
end

-- moves entry i of the list one place up (-1) or down (1)
local function moveEntry(i, dir)
    local list = entries()
    local a, b = list[i], list[i + dir]
    if not (a and b) then return end
    local ia, ib
    for k, e in ipairs(book.entries) do
        if e == a then ia = k elseif e == b then ib = k end
    end
    book.entries[ia], book.entries[ib] = b, a
    book:save()
    if sel == i then sel = i + dir elseif sel == i + dir then sel = i end
end

local function wireLit(k, lit, total)
    if not gate then return false end
    if k == 9 then return gate.connected or (total > 0 and lit >= total) end
    return k < total and k <= lit
end

-- the ring over the wormhole, its chevrons lit as they lock
local function drawRim()
    local _, total, lit = chevronPlan()
    local color = { [PART_STONE] = colors.gray, [PART_NONE] = colors.black }
    for k = 1, 9 do color[k] = wireLit(k, lit, total) and colors.orange or colors.magenta end
    local at, char, parts = ags.rim.at, ags.rim.char, ags.rim.parts
    for i = 1, #at do
        local x, y = at[i] % 256, math.floor(at[i] / 256)
        local row = back[y]
        row.c[x], row.f[x] = char[i], color[math.floor(parts[i] / 16)]
        local behind = parts[i] % 16
        -- along the inside of the ring, the wormhole or the iris stays behind it
        if behind ~= PART_HOLE then row.b[x] = color[behind] end
    end
end

-- the wires go where the gate leaves the screen empty
local function drawWires()
    local _, total, lit = chevronPlan()
    local litWire = {}
    for k = 1, 9 do litWire[k] = wireLit(k, lit, total) end
    for y, row in pairs(ags.wires) do
        for x, c in pairs(row) do
            -- where wires cross, a lit one is on top, then the one that goes lowest
            local top
            for k in pairs(c) do
                if not top or (litWire[k] and not litWire[top]) or (litWire[k] == litWire[top] and k > top) then top = k end
            end
            bufText(x, y, WIRE[c[top]] or SB.h, litWire[top] and colors.orange or colors.brown, colors.black)
        end
    end
    drawOriginWire(litWire[9] and colors.orange or colors.brown)
end

local function drawEntries()
    local x, y, w, h = L.lx, L.ly, L.lw, L.lh
    dbox(x, y, w, h, colors.white)
    dtab(x + 1, y, "Gate Entries", view ~= "log", function() view = "list" full = true end)
    dtab(x + w - 10, y, "History", view == "log", function() view = "log" full = true end)
    if view == "log" then
        local per = L.listH
        local pages = math.max(1, math.ceil(#log.entries / per))
        logPage = math.max(1, math.min(logPage, pages))
        for row = 1, per do
            local e = log.entries[(logPage - 1) * per + row]
            if e then
                local _, kind, info = CallLog.describe(e)
                text(x + 2, y + row, fit(kind, 5), LOG_COLORS[e.kind] or colors.white)
                text(x + 8, y + row, fit(e.time or "", 5), colors.lightGray)
                text(x + 14, y + row, fit(info, w - 15), colors.white)
            end
        end
        if #log.entries == 0 then text(x + 2, y + 1, "Nothing has gone through yet", colors.lightGray) end
        if pages > 1 then
            local nx = dtab(x + w - 18, y + h - 1, "Newer", false, function() logPage = logPage - 1 end, logPage > 1 and colors.white or colors.gray)
            dtab(nx - 1, y + h - 1, "Older", false, function() logPage = logPage + 1 end, logPage < pages and colors.white or colors.gray)
            text(x + 2, y + h - 1, " " .. logPage .. "/" .. pages .. " ", colors.lightGray)
        end
        return
    end
    local list = entries()
    sel = math.max(1, math.min(sel, math.max(1, #list)))
    if sel <= scroll then scroll = sel - 1 end
    if sel > scroll + L.listH then scroll = sel - L.listH end
    scroll = math.max(0, math.min(scroll, math.max(0, #list - L.listH)))
    local nameW = w - 10
    for row = 1, L.listH do
        local i = scroll + row
        local e = list[i]
        local yy = y + row
        if e then
            local selected = i == sel and not ags.draft
            local fg = e.last == "fail" and colors.red or ((e.address or selected) and colors.white or colors.lightGray)
            local bg = selected and colors.lightGray or colors.black
            text(x + 2, yy, fit(e.name, e.idc and nameW - 4 or nameW), fg, bg)
            if e.idc then text(x + nameW - 2, yy, " IDC", selected and colors.white or colors.cyan, bg) end
            if i == sel and ags.draft then text(x + 1, yy, ">", colors.lightGray) end
            local ix = x + w - 7
            text(ix, yy, MOVE_UP, i > 1 and colors.white or colors.brown)
            if i > 1 then hit(ix, yy, ix, yy, function() moveEntry(i, -1) end) end
            text(ix + 2, yy, MOVE_DOWN, i < #list and colors.white or colors.brown)
            if i < #list then hit(ix + 2, yy, ix + 2, yy, function() moveEntry(i, 1) end) end
            text(ix + 4, yy, DELETE_MARK, colors.white)
            hit(ix + 4, yy, ix + 4, yy, function() deleteEntry(e) end)
            hit(x + 1, yy, x + nameW + 1, yy, function()
                local now = computer.uptime()
                if lastTap.row == i and now - lastTap.t < 1.5 and not ags.draft then startDial(e) end
                agsSelect(i)
                lastTap.row, lastTap.t = i, now
            end)
        end
    end
    if #list == 0 then text(x + 2, y + 1, "No entries - Add Entry makes one", colors.lightGray) end
    if scroll > 0 then
        text(x + w - 1, y + 1, UP, colors.orange)
        hit(x + w - 1, y + 1, x + w - 1, y + 1, function() agsSelect(math.max(1, sel - L.listH)) end)
    end
    if scroll + L.listH < #list then
        text(x + w - 1, y + h - 2, DOWN, colors.orange)
        hit(x + w - 1, y + h - 2, x + w - 1, y + h - 2, function() agsSelect(math.min(#list, sel + L.listH)) end)
    end
end

local function drawAGSButtons()
    local busy = gate and (gate.state ~= "IDLE" or dial.active)
    local bx = agsButton(L.lx, L.buttonY, "Quit", true, function() running = false end)
    bx = agsButton(bx, L.buttonY, "Help", true, function() ags.help = not ags.help end)
    bx = agsButton(bx, L.buttonY, "Close Gate", busy and true or false, closeGate)
    agsButton(bx, L.buttonY, "Toggle Iris", gate and gate.hasIris or false, toggleIris)
    -- over the gate
    local list = entries()
    local symbols, _, from = agsAddress()
    local canDial = gate and not busy and #symbols > 0 and (from == "draft" or from == "entry") or false
    bx = agsButton(41, 2, "Dial", canDial, agsDial, 2)
    bx = agsButton(bx, 2, "Add Entry", true, agsNew)
    agsButton(bx, 2, "Edit Entry", list[sel] ~= nil, function() editEntry(list[sel]) end)
end

local function drawAddressBox()
    local symbols, lit, from = agsAddress()
    -- a line for each chevron on a wire; SGCraft and LanteaCraft addresses can have a ninth letter
    local rows = math.max(8, #symbols)
    local x, y, w = L.ax, L.ay, L.aw
    text(x, y, SB.tl .. SB.h:rep(w - 2) .. SB.tr, colors.white)
    text(x, y + rows + 1, SB.bl .. SB.h:rep(w - 2) .. SB.br, colors.white)
    for i = 1, rows do
        text(x, y + i, i <= 8 and SB.join or SB.v, colors.white)
        text(x + w - 1, y + i, SB.v, colors.white)
        local s = symbols[i]
        if s ~= nil then text(x + 1, y + i, centered(tostring(s), w - 2), i <= lit and colors.orange or colors.white) end
    end
    -- the line that joins it to the symbols
    text(x + 8, y - 1, SB.tl .. SB.h:rep(L.gx - x - 9), colors.white)
    text(x + 8, y, SB.up, colors.white)
    if #symbols == 0 then
        local hint = from == "remote" and "unknown gate" or (from == "draft" and "pick symbols" or "no address")
        text(x + 1, y + 1, centered(hint, w - 2), colors.lightGray)
    end
    agsButton(x + 5, y + rows + 2, "Reset", from == "draft" or from == "entry", agsReset)
end

local function drawGlyphs()
    local keys = ags.keys
    local symbols, lit, from = agsAddress()
    local originLit = (from == "dial" or from == "remote") and #symbols > 0 and lit > #symbols
    local label = (keys and keys.origin ~= nil) and "Origin" or "Engage"
    local busy = gate and (gate.state ~= "IDLE" or dial.active)
    local x, y, w = L.gx, L.gy, L.gw
    dbox(x, y, w, L.gh, colors.white)
    text(x, y + 2, DB.left .. DB.h:rep(w - 2) .. DB.right, colors.white)
    text(x, L.ay - 1, DB.join, colors.white)
    -- the point of origin ends the address: tapping it dials what the box shows
    text(x + 1, y + 1, centered(label, w - 2), originLit and colors.black or ((gate and not busy) and colors.white or colors.lightGray),
        originLit and colors.orange or colors.black)
    if gate and not busy then hit(x, y, x + w - 1, y + 2, agsDial) end
    local top = y + 3
    if not (gate and keys) or #keys.symbols == 0 then
        text(x + 1, top, centered(gate and "no symbols" or "no stargate", w - 2), colors.lightGray)
        return
    end
    local rows = L.gh - 4
    local list = keys.symbols
    local cols = #list > rows and 2 or 1
    local colW = math.floor((w - 2) / cols)
    -- symbols in the address are marked, and those whose chevron has locked are lit
    local inAddress, locked = {}, {}
    for i, s in ipairs(symbols) do
        local key = tostring(s):lower()
        inAddress[key] = true
        if i <= lit and (from == "dial" or from == "remote") then locked[key] = true end
    end
    for i, s in ipairs(list) do
        local cx = x + 1 + math.floor((i - 1) / rows) * colW
        local cy = top + (i - 1) % rows
        local name = tostring(s)
        local key = name:lower()
        local n = math.min(unicode.len(name), colW)
        local fg, bg = colors.white, colors.black
        if locked[key] then fg, bg = colors.black, colors.orange
        elseif inAddress[key] then bg = colors.lightGray end
        text(cx + math.floor((colW - n) / 2), cy, unicode.sub(name, 1, n), fg, bg)
        hit(cx, cy, cx + colW - 1, cy, function() agsPick(s) end)
    end
end

-- how big a number of RF or SU is, in full: 7128000
local function amount(v)
    if type(v) ~= "number" then return "?" end
    if v == math.floor(v) or v >= 1e4 then return string.format("%.0f", v) end
    return string.format("%.1f", v)
end

local function refreshExtras()
    ags.extrasAt = computer.uptime()
    if not gate then ags.extras = {} return end
    local _, cur, max = gate:call("getIrisDurability")
    ags.extras = { capacitors = tonumber(gate:call("getCapacitorsInstalled")), irisNow = tonumber(cur), irisMax = tonumber(max) }
end

local function drawSystemStatus()
    local x, y, w, h = L.statusX, L.statusY, L.statusW, L.statusH
    dbox(x, y, w, h, colors.white)
    local st, stFg, stBg = stateBadge()
    if st == "IDLE" then st, stFg, stBg = "GATE CLOSED", colors.black, colors.lime end
    local ir, irFg, irBg = irisBadge()
    if ir == "OPEN" then irFg, irBg = colors.white, colors.black end
    ir = ir == "NO IRIS" and ir or ("IRIS " .. ir)
    -- the title makes room for long badges such as INCOMING WORMHOLE
    local title = unicode.len(st) + unicode.len(ir) + 21 <= w - 2 and "System Status" or "Status"
    local tx = dtab(x + 1, y, title, false)
    tx = dtab(tx, y, st, false, nil, stFg, stBg)
    dtab(tx, y, " " .. ir .. " ", false, gate and gate.hasIris and toggleIris or nil, irFg, irBg)
    local lines = {}
    if gate then
        if type(gate.energy) == "number" then
            local s = "Energy Level: " .. amount(gate.energy)
            if maxEnergy and maxEnergy > 0 then
                s = s .. "/" .. amount(maxEnergy) .. " " .. (gate.energyUnit or "") .. " " .. math.floor(gate.energy / maxEnergy * 100 + 0.5) .. "%"
            else
                s = s .. " " .. (gate.energyUnit or "")
            end
            lines[#lines + 1] = { s }
        end
        local ex = ags.extras
        -- JSG gates take up to three capacitors
        if ex.capacitors then lines[#lines + 1] = { "Capacitors Installed: " .. ex.capacitors .. "/3" } end
        if gate.zpmCount then lines[#lines + 1] = { "ZPMs: " .. gate.zpmCount .. (gate.zpmEnergy and ("  " .. amount(gate.zpmEnergy)) or "") } end
        if ex.irisMax and ex.irisMax > 0 then lines[#lines + 1] = { "Iris Durability: " .. (ex.irisNow or "?") .. "/" .. ex.irisMax }
        else lines[#lines + 1] = { gate.hasIris and "Iris: installed" or "Iris: none" } end
    end
    local total = computer.totalMemory()
    if total and total > 0 then
        lines[#lines + 1] = { "Computer Memory Remaining: " .. math.floor(computer.freeMemory() / total * 100 + 0.5) .. "%" }
    end
    for i = 1, math.min(#lines, h - 2) do
        local line = lines[i]
        text(x + 2, y + i, fit(line[1], w - 3), line[2] or colors.white)
    end
end

local function agsToggle(x, y, name, key)
    local on = opts[key]
    text(x, y, name, colors.white)
    local bx = x + unicode.len(name) + 1
    text(bx, y, on and " ON " or " OFF ", on and colors.black or colors.lightGray, on and colors.lime or colors.gray)
    hit(x, y, bx + 4, y, function() toggleOpt(key) end)
    return bx + 8
end

local function drawInfo()
    local x, y, w, h = L.infoX, L.infoY, L.infoW, L.infoH
    dbox(x, y, w, h, colors.white)
    text(x, y, DB.top, colors.white)
    text(x, y + h - 1, DB.bottom, colors.white)
    local tx = dtab(x + 1, y, "This Stargate's Addresses", ags.info == "addresses", function() ags.info = "addresses" end)
    dtab(tx, y, "Settings", ags.info == "settings", function() ags.info = "settings" end)
    if ags.info == "settings" then
        local tx2 = agsToggle(x + 2, y + 1, "Automatic iris", "autoIris")
        tx2 = agsToggle(tx2, y + 1, "Iris code check", "irisCodes")
        agsToggle(tx2, y + 1, "Alarm", "alarm")
        gdoLine(x + 2, y + 2, w - 4, "GDO in ", gdo.incoming)
        gdoLine(x + 2, y + 3, w - 4, "GDO out", gdo.outgoing)
        text(x + 2, y + 4, fit(trustedCount .. " trusted iris codes. In the shell: idc add <code> <name> trusts one, idc lists them", w - 4), colors.lightGray)
        return
    end
    local row = y + 1
    for _, a in ipairs(ags.own) do
        if row > y + h - 3 then break end
        local s = a.text
        if not s then
            local names = {}
            for i, v in ipairs(a.symbols) do names[i] = tostring(v) end
            s = "[" .. table.concat(names, " - ") .. "]"
        end
        text(x + 2, row, fit(a.label, 9), colors.white)
        text(x + 12, row, fit(s, w - 14), colors.white)
        row = row + 1
    end
    if #ags.own == 0 then text(x + 2, row, gate and "This gate's address is not known" or "No stargate connected", colors.lightGray) end
    -- the gate on the other side
    local remote = dial.active and dial.address or (gate and gate.state ~= "IDLE" and gate.remote) or nil
    if remote then
        local who = book:describe(remote)
        local s = who ~= A.format(remote) and (who .. "  [" .. A.format(remote) .. "]") or ("[" .. who .. "]")
        text(x + 2, y + h - 2, fit("Far side", 9), colors.lightGray)
        text(x + 12, y + h - 2, fit(s, w - 14), colors.white)
    end
end

local HELP = {
    { "gatedial " .. VERSION .. " - the AGS screen", colors.orange },
    { "" },
    { "Tap an entry to show its address beside the gate, and tap it" },
    { "again or press Dial to dial it." },
    { "Or tap the gate's symbols on the right to dial an address by hand." },
    { "Origin (or Dial) dials it, Reset clears it." },
    { "The arrows move an entry up or down the list; the cross deletes it." },
    { "Add Entry and Edit Entry ask their questions on the bottom line." },
    { "" },
    { "Keys", colors.orange },
    { "Up / Down   pick an entry       Enter      dial" },
    { "X           close the gate      I          open or close the iris" },
    { "A           automatic iris      L          the gate log" },
    { "N / E / D   new, edit, delete   Backspace  take a symbol back" },
    { "Tab         addresses/settings  Q          quit" },
    { "" },
    { "Iris codes: idc add <code> <name> in the shell trusts a code." },
    { "Entries with IDC send their code when the wormhole opens." },
    { "" },
    { "Tap anywhere to close this help.", colors.lightGray },
}

local function drawHelp()
    local x, y, w, h = 45, 11, 76, #HELP + 2
    fill(x, y, w, h, colors.black)
    dbox(x, y, w, h, colors.white)
    for i, line in ipairs(HELP) do text(x + 2, y + i, fit(line[1], w - 4), line[2] or colors.white) end
end

local function drawAGS()
    drawPicture()
    drawRim()
    if not gate then text(68, 22, "No stargate connected", colors.red) end
    drawWires()
    if ags.help then drawHelp() end
    drawEntries()
    drawAGSButtons()
    drawAddressBox()
    drawGlyphs()
    drawSystemStatus()
    drawInfo()
    -- the bottom line: the last message, and what the gate is doing
    text(2, L.messageY, fit(message.text, W - 2), message.color)
    if gate and (gate.state ~= "IDLE" or dial.active) then
        local s, c = gateLine()
        -- without a name in the address book an address can be too long to fit beside the message
        if unicode.len(message.text) + unicode.len(s) + 5 > W then s = gate.connected and mmss(gate:openSeconds()) or "" end
        text(W - unicode.len(s) - 1, L.messageY, " " .. s, c)
    end
    if ags.help then hit(1, 1, W, H - 1, function() ags.help = false end) end
end

local function draw()
    hits = {}
    if L.mode == "console" or L.mode == "ags" then
        if full then
            bufInvalidate()
            full = false
        end
        bufClear()
        -- the picture is painted into the buffer every frame; the flush sends what changed
        if canvas then canvas:invalidate() end
        if L.mode == "ags" then drawAGS() else drawConsole() end
        flush()
        pictureAt = computer.uptime()
        dirty = false
        return
    end
    if full then
        fill(1, 1, W, H, colors.black)
        if canvas then canvas:invalidate() end
        full = false
    end
    drawHeader()
    if view == "log" then drawLog() else drawList() end
    drawPicture()
    drawStatus()
    dirty = false
end

---------------------------------------------------------------------------
-- Editing (typed on the computer)
---------------------------------------------------------------------------

-- OpenOS can't put text in the input line to start with (term.read's first argument is
-- a history), so the current value is shown in [brackets]: Enter keeps it, "-" clears it
local function prompt(label, current)
    if current == "" then current = nil end
    if current then
        local shown = unicode.len(current) > 40 and (unicode.sub(current, 1, 37) .. "...") or current
        label = label .. " [" .. shown .. "]"
    end
    fill(1, L.messageY, W, 1, colors.black)
    text(2, L.messageY, label .. ": ", colors.yellow, colors.black)
    if buffered then flush() end
    term.setCursor(4 + unicode.len(label), L.messageY)
    setFg(colors.white)
    setBg(colors.black)
    local line = term.read({ current }, false)
    -- term.read drew on the screen itself
    curFg, curBg = nil, nil
    if buffered then bufInvalidate() end
    if not line then return nil end
    line = line:gsub("[\r\n]+$", "")
    if line == "" and current then return current end
    if line == "-" then return "" end
    return line
end

-- preset: the address a new entry starts with (the AGS screen's symbols picked by hand)
function editEntry(entry, preset)
    local name = prompt("Name", entry and entry.name)
    if not name then setMessage("Cancelled") return end
    local current = entry and entry.address or (not entry and preset) or nil
    local addrText = prompt(current and "Address" or "Address (empty for a planned one)", current and A.format(current))
    if not addrText then setMessage("Cancelled") return end
    local address
    if addrText:match("%S") then
        local why
        address, why = A.parse(addrText)
        if not address then setMessage(why, colors.red) return end
    end
    local code = prompt(entry and entry.idc and "Iris code" or "Iris code to send (empty for none)", entry and entry.idc)
    if code == nil then setMessage("Cancelled") return end
    local data = { name = name ~= "" and name or (address and A.format(address)), address = address, note = entry and entry.note or "",
        group = entry and entry.group, color = entry and entry.color, idc = code, home = entry and entry.home }
    local clean = Book.clean(data)
    if not clean then setMessage("Give it a name or an address", colors.red) return end
    if code:match("%S") and not clean.idc then setMessage("An iris code is 1-16 letters, digits or dashes", colors.red) return end
    if entry then
        for k in pairs(entry) do entry[k] = nil end
        for k, v in pairs(clean) do entry[k] = v end
    else
        book.entries[#book.entries + 1] = clean
    end
    book:save()
    setMessage("Saved " .. clean.name, colors.lime)
    full = true
end

function deleteEntry(entry)
    if not entry then return end
    local answer = prompt("Delete " .. entry.name .. "? (y/n)")
    if answer and answer:lower():sub(1, 1) == "y" then
        for i, e in ipairs(book.entries) do
            if e == entry then table.remove(book.entries, i) break end
        end
        book:save()
        setMessage("Deleted " .. entry.name, colors.lightGray)
    else
        setMessage("Kept " .. entry.name)
    end
    full = true
end

---------------------------------------------------------------------------
-- Input
---------------------------------------------------------------------------

local function onKey(char, code)
    local list = entries()
    local k = keyboard.keys
    if L.mode == "ags" then
        if ags.help then ags.help = false dirty = true return end
        local onList = view ~= "log"
        if code == k.h then ags.help = true dirty = true return
        elseif code == k.tab then ags.info = ags.info == "settings" and "addresses" or "settings" dirty = true return
        elseif onList and code == k.back then agsBackspace() dirty = true return
        elseif onList and (code == k.enter or code == k.numpadenter) then agsDial() dirty = true return
        elseif onList and code == k.n then agsNew() dirty = true return
        elseif onList and (code == k.up or code == k.down or code == k.pageUp or code == k.pageDown) then ags.draft = nil
        end
    end
    if view == "log" then
        if code == k.up or code == k.pageUp then logPage = logPage - 1
        elseif code == k.down or code == k.pageDown then logPage = logPage + 1
        elseif code == k.l or code == k.back then view = "list" full = true
        -- the gate keys work here too: the log is often open when a wormhole comes in
        elseif code == k.x then closeGate()
        elseif code == k.i then toggleIris()
        elseif code == k.a then toggleOpt("autoIris")
        elseif code == k.q then running = false end
        dirty = true
        return
    end
    if code == k.up then sel = sel - 1
    elseif code == k.down then sel = sel + 1
    elseif code == k.pageUp then sel = sel - L.listH
    elseif code == k.pageDown then sel = sel + L.listH
    elseif code == k.enter or code == k.numpadenter then startDial(list[sel])
    elseif code == k.x then closeGate()
    elseif code == k.i then toggleIris()
    elseif code == k.a then toggleOpt("autoIris")
    elseif code == k.l then view = "log" full = true
    elseif code == k.n then editEntry(nil)
    elseif code == k.e then editEntry(list[sel])
    elseif code == k.d then deleteEntry(list[sel])
    elseif code == k.q then running = false
    end
    dirty = true
end

local function onTouch(x, y)
    for i = #hits, 1, -1 do
        local h = hits[i]
        if x >= h[1] and x <= h[3] and y >= h[2] and y <= h[4] then h[5]() dirty = true return end
    end
end

---------------------------------------------------------------------------
-- Run
---------------------------------------------------------------------------

-- gate signals are collected by listeners, so none are missed while a gate call is waiting
local queue = {}
local listeners = {}
for name in pairs(Gate.EVENTS) do
    local fn = function(...) queue[#queue + 1] = table.pack(...) end
    listeners[name] = fn
    event.listen(name, fn)
end

local function cleanup()
    for name, fn in pairs(listeners) do event.ignore(name, fn) end
    if paletteColors then for i = 0, 15 do gpu.setPaletteColor(i, oldPalette[i]) end end
    gpu.setForeground(0xFFFFFF)
    gpu.setBackground(0x000000)
    gpu.setResolution(oldW, oldH)
    term.clear()
    OC.uninstall()
end

local function main()
    layout()
    if L.mode == "ags" then style = AGS_STYLE end
    applyPalette(style.palette)
    if book.notice then setMessage(book.notice, colors.yellow)
    elseif not gate then setMessage("No stargate found - cable the computer to the gate, or to an Adapter beside it", colors.red)
    elseif CONFIG.screen == "ags" and L.mode ~= "ags" then setMessage("The AGS screen needs a tier 3 screen and graphics card - showing the console", colors.yellow)
    elseif L.mode == "ags" then setMessage("Ready. Tap an entry and Dial, or pick the symbols on the right. H: help", colors.lightGray)
    else setMessage("Ready. Enter dials the selected address.", colors.lightGray) end
    local nextPoll = 0
    while running do
        if dirty then draw() end
        local e = table.pack(event.pull(0.25))
        local name = e[1]
        if name == "interrupted" then
            running = false
        elseif name == "key_down" then
            onKey(e[3], e[4])
        elseif name == "touch" then
            onTouch(e[3], e[4])
        elseif name == "scroll" then
            if view == "log" then logPage = logPage - (e[5] or 0)
            else
                sel = sel - (e[5] or 0)
                ags.draft = nil
            end
            dirty = true
        elseif name == "component_added" or name == "component_removed" then
            if e[3] == "stargate" then
                gate = Gate.find()
                style = L.mode == "ags" and AGS_STYLE or Styles.forGate(gate)
                maxEnergy = gate and tonumber(gate:call("getMaxEnergyStored")) or nil
                if L.mode == "ags" then agsGate() end
                applyPalette(style.palette)
                setMessage(gate and "Stargate connected" or "Stargate disconnected", gate and colors.lime or colors.red)
                full = true
            end
        elseif name == "gatedial_redraw" then
            dirty = true
        end
        if #queue > 0 and gate then
            local pending = queue
            queue = {}
            for _, ge in ipairs(pending) do onGateEvent(gate:event(ge)) end
        end
        local now = computer.uptime()
        if gate and now >= nextPoll then
            gate:poll()
            nextPoll = now + CONFIG.pollInterval
            dirty = true
        end
        -- capacitors and iris durability for the AGS screen's system status
        if L.mode == "ags" and now - ags.extrasAt > 5 then refreshExtras() end
        -- keep the gate moving on screen while something happens
        if gate and gate.state ~= "IDLE" and now - pictureAt > 0.5 then dirty = true end
        if opts.alarm and gate and gate.state == "INCOMING" and not gate.connected and now - alarmBeep > 0.6 then
            alarmBeep = now
            computer.beep(1200, 0.15)
        end
    end
end

local ok, err = pcall(main)
cleanup()
if not ok and err ~= "interrupted" then io.stderr:write(tostring(err) .. "\n") end
print("gatedial " .. VERSION .. " closed.")
