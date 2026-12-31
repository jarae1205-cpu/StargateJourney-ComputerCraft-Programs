--
--   Gate Control
--   Touch screens for a stargate, on one to three advanced monitors (CC: Tweaked)
--
--   control   the symbols of the gate to tap an address together, the bookmarks,
--             and a hand scan to pass before the gate dials
--   status    the state of the gate, its addresses, energy and iris, and what happened
--   gate      the gate itself: chevrons, the symbol the ring is at, the wormhole
--
--   With fewer than three monitors, tap the blue title bar of the control screen
--   to page through the screens that have no monitor of their own.
--
--   The screens are drawn after "Lantea: Stargates Gate Control" by HoodyBooti
--   (https://github.com/HoodyBooti/L-S-Gate-Control). This is a program of its own,
--   on the sgc library, so it works with every gate mod the library knows.
--
--   Usage:
--     gatecontrol                             monitors in the order of their names
--     gatecontrol <control> [status] [gate]   these monitors, "-" for none
--     gatecontrol identify                    show every monitor's name on it
--     gatecontrol term                        everything on this screen
--

local VERSION = "1.0"

--
-- CONFIGURATION
--
local CONFIG = {
    -- address book shared with the Gate Room, the Hub, the DHD and the Personal Dialer
    dataFile = "dialer_addresses.db",
    -- peripheral name of the gate interface, nil = first one found
    interfaceName = nil,
    -- which monitor shows what: a name, "-" for none, nil = pick by itself.
    -- Also: set gatecontrol.control monitor_3 (or .status, .gate) in the shell
    monitors = { control = nil, status = nil, gate = nil },
    -- text scale of the control monitor, nil = the largest that fits
    controlScale = nil,

    -- ask for a hand on the control monitor before dialing. It is there for the
    -- show: it does not know whose hand it is
    handScan = true,
    -- seconds the hand has to stay, and the longest pause between two touches
    scanTime = 2.5,
    scanGap = 0.8,
    -- close the scan again after this many seconds without a touch
    scanTimeout = 30,

    -- the names of the symbols under their numbers (Lantea: Stargates tells them),
    -- if there is room for at least this many letters
    showNames = true,
    minName = 6,
    -- between the thousands of the energy
    thousands = ".",

    -- send the iris code of the address book entry when the wormhole is open
    sendCodes = true,
    -- dialing speed
    symbolDelay = 0.5,
    chevronDelay = 0.4,
    stepTimeout = 60,
    connectTimeout = 10,
    fastDial = false,
    -- seconds between looks at the gate, and while it dials
    pollInterval = 1,
    dialPollInterval = 0.25,
    -- seconds between animation frames
    frameTime = 0.2,
}
--
-- END OF CONFIGURATION
--

local A = require("sgc.address")
local Book = require("sgc.book")
local D = require("sgc.dhd")
local Gate = require("sgc.gate")
local IDC = require("sgc.idc")
local Pixels = require("sgc.pixels")
local UI = require("sgc.ui")

local args = { ... }
local floor, max, min = math.floor, math.max, math.min
local atan2 = math.atan2 or math.atan
local ROLES = { "control", "status", "gate" }

---------------------------------------------------------------------------
-- Monitors
---------------------------------------------------------------------------

local native = term.current()

-- the advanced monitors, monitor_2 before monitor_10
local function monitorNames()
    local out = {}
    for _, name in ipairs(peripheral.getNames()) do
        if peripheral.getType(name) == "monitor" and peripheral.call(name, "isColor") then out[#out + 1] = name end
    end
    local function key(s) return (s:gsub("%d+", function(n) return ("%08d"):format(tonumber(n)) end)) end
    table.sort(out, function(a, b) return key(a) < key(b) end)
    return out
end

if args[1] == "identify" then
    local names = monitorNames()
    if #names == 0 then print("No advanced monitor found.") return end
    for _, name in ipairs(names) do
        local m = peripheral.wrap(name)
        m.setTextScale(1)
        m.setBackgroundColor(colors.blue)
        m.setTextColor(colors.white)
        m.clear()
        local w, h = m.getSize()
        m.setCursorPos(max(1, floor((w - #name) / 2) + 1), floor((h + 1) / 2))
        m.write(name)
        print(name)
    end
    print("Every monitor shows its name for 15 seconds.")
    sleep(15)
    for _, name in ipairs(names) do
        if peripheral.isPresent(name) then
            local m = peripheral.wrap(name)
            m.setBackgroundColor(colors.black)
            m.clear()
        end
    end
    return
end

-- the monitor asked for: on the command line, in the settings or in CONFIG
local function wanted(i, role)
    if args[1] == "term" then return "-" end
    return args[i] or settings.get("gatecontrol." .. role) or CONFIG.monitors[role]
end

local screens = {} -- role -> { t, ui, name, W, H, clear }

local function openScreens()
    screens = {}
    local free, asked = {}, {}
    for i, role in ipairs(ROLES) do
        local name = wanted(i, role)
        if name then asked[name] = role end
    end
    for _, name in ipairs(monitorNames()) do
        if not asked[name] then free[#free + 1] = name end
    end
    for i, role in ipairs(ROLES) do
        local name = wanted(i, role)
        if not name then
            name = table.remove(free, 1)
        elseif name == "-" or peripheral.getType(name) ~= "monitor" or not peripheral.call(name, "isColor") then
            name = nil
        end
        if name then
            local m = peripheral.wrap(name)
            screens[role] = { role = role, t = m, ui = UI.new(m), name = name, clear = true }
        end
    end
    -- no monitor to touch: the computer's own screen
    if not screens.control then
        screens.control = { role = "control", t = native, ui = UI.new(native), clear = true }
    end
end

for i = 1, 3 do
    local name = args[i]
    if name and name ~= "-" and name ~= "term" then
        if peripheral.getType(name) ~= "monitor" then error("No monitor called " .. name, 0) end
        if not peripheral.call(name, "isColor") then error("Gate Control needs advanced monitors", 0) end
    end
end

---------------------------------------------------------------------------
-- State
---------------------------------------------------------------------------

local book = Book.open(CONFIG.dataFile)
local gate, keyset
local names = {}         -- symbol -> name, as the gate tells it
local page = "dial"      -- what the control monitor shows: dial, book, scan, status or gate
local bookPage = 1
local seq = {}           -- the symbols tapped so far
local scan = nil         -- { address, entry, since, first, last, held } while the hand scan is up
local dial = { active = false, abort = false, pending = false, step = 0, total = 0, address = nil, entry = nil }
local failedAt = nil     -- os.clock() when the last dial failed
local sureAbout = nil    -- { entry, till }: the bookmark whose DEL was tapped once
local notice = { text = nil, color = nil, till = 0 }
local events = {}        -- newest first: { time, text }
local console = {}       -- lines on the computer's own screen
local input = ""
local spin = nil         -- the symbol the ring is at
local shownState = nil
local identifyTill = nil -- the monitors show their names until then
local dirty, running = true, true
local jobs, gateEvents = {}, {}

local function refresh() dirty = true end

local function addEvent(text)
    text = tostring(text)
    local time = os.date("%H:%M:%S")
    table.insert(events, 1, { time, text })
    while #events > 60 do table.remove(events) end
    console[#console + 1] = { time .. " " .. text, colors.lightGray }
    while #console > 60 do table.remove(console, 1) end
    dirty = true
end

-- a line for whoever is at the screens, and in the events
local function say(text, color)
    notice.text, notice.color, notice.till = text, color or colors.white, os.clock() + 5
    addEvent(text)
end

local function currentNotice()
    if notice.text and os.clock() < notice.till then return notice.text, notice.color end
end

-- what the state is called, the colour of its box, of the text on it, and of the text alone
local STATES = {
    IDLE     = { "READY", colors.gray, colors.black, colors.gray },
    DIALING  = { "DIALING", colors.orange, colors.black, colors.orange },
    OPEN     = { "CONNECTED", colors.lime, colors.black, colors.lime },
    INCOMING = { "INCOMING", colors.red, colors.white, colors.red },
    CLOSING  = { "CLOSING", colors.lightBlue, colors.black, colors.lightBlue },
    OFFLINE  = { "OFFLINE", colors.red, colors.white, colors.red },
    FAULT    = { "FAULT", colors.red, colors.white, colors.red },
    NONE     = { "NO STARGATE", colors.red, colors.white, colors.red },
}

local function state()
    if not gate then return STATES.NONE end
    if gate.fault then return STATES.FAULT end
    if dial.active and gate.state == "IDLE" then return STATES.DIALING end
    return STATES[gate.state] or STATES.IDLE
end

---------------------------------------------------------------------------
-- Symbols and addresses
---------------------------------------------------------------------------

local function short(symbol)
    if type(symbol) == "number" then return ("%02d"):format(symbol) end
    return D.label(symbol)
end

local function joined(address, separator, origin)
    if type(address) == "string" then return A.format(address) end
    local out = {}
    for i, s in ipairs(A.symbols(address)) do out[i] = short(s) end
    if origin and gate and gate.originSymbol ~= nil and #out > 0 then
        out[#out + 1] = type(address[1]) == "number" and "00" or "Orig"
    end
    return table.concat(out, separator)
end

-- the two lines of a key: "18" and "Lyra", or "Canis" and "Minor" on a JSG gate
local function keyLines(symbol, width)
    if type(symbol) == "number" then return short(symbol), names[symbol] end
    if #symbol <= 2 then return symbol, nil end
    local first, rest = symbol:match("^(%S+)%s+(.+)$")
    first, rest = first or symbol, rest
    return first:sub(1, width), rest
end

-- names cut to the width; where two would look the same, the space goes ("CanisMa", "CanisMi")
local function cutNames(width)
    local out, count = {}, {}
    for symbol, name in pairs(names) do
        local cut = name:sub(1, width):gsub("%s+$", "")
        out[symbol] = cut
        count[cut] = (count[cut] or 0) + 1
    end
    for symbol, name in pairs(names) do
        local first, second = name:match("^(%S+)%s+(%S+)")
        if count[out[symbol]] > 1 and first then out[symbol] = (first:sub(1, width - 2) .. second:sub(1, 2)):sub(1, width) end
    end
    return out
end

local function readNames()
    names = {}
    if not gate or keyset.kind ~= "numbers" or not gate:has("getSymbolName") then return end
    local tasks = {}
    for _, symbol in ipairs(keyset.symbols) do
        tasks[#tasks + 1] = function()
            local name = gate:call("getSymbolName", symbol)
            if type(name) == "string" and name:find("%a") then
                -- "ursa_major" or "mod.symbol.ursa_major" if that is how the gate says it
                name = name:gsub("^.*[%.:]", ""):gsub("_", " ")
                names[symbol] = name:gsub("^%l", string.upper)
            end
        end
    end
    if #tasks > 0 then parallel.waitForAll(table.unpack(tasks)) end
end

local function findGate()
    gate = Gate.find(CONFIG.interfaceName)
    if gate and (gate.mod == "lanteacraft" or gate.mod == "lanteacraft17") then A.plainLetters = true end
    keyset = D.keys(gate)
    -- here the gate gets the whole address, so leave it to the gate how long one may be
    if gate and gate.mod == "lantea" then keyset.lengths[8], keyset.max = true, 8 end
    readNames()
    seq = {}
end

local function selected(symbol)
    for _, s in ipairs(seq) do if s == symbol then return true end end
    return false
end

-- the bookmarks this gate can dial
local function bookmarks()
    local out = {}
    for _, e in ipairs(book:visible(gate and gate.localAddress)) do
        if e.address and (not gate or A.dialableBy(e.address, gate.mod)) then out[#out + 1] = e end
    end
    return out
end

-- the address on the gate now, and how many chevrons it takes
local function gateAddress()
    local address
    if dial.active then address = dial.address
    elseif gate and gate.state ~= "IDLE" then address = gate.remote end
    if not address then return nil, 7 end
    return address, #A.symbols(address) + (gate and gate.originSymbol ~= nil and 1 or 0)
end

-- how many chevrons are locked, and which one is being locked. JSG gates forget
-- their count when the last one has locked, so the dialing steps count as well
local function chevronPlan(total)
    if not gate then return 0 end
    local locked = gate.chevrons or 0
    if gate.connected then return max(locked, total) end
    if gate.state == "IDLE" and not dial.active then return 0 end
    if dial.active then
        locked = max(locked, dial.step - 1)
        if dial.step > locked then return locked, dial.step end
    end
    return locked
end

---------------------------------------------------------------------------
-- Pages of the control monitor
---------------------------------------------------------------------------

-- the pages with a picture or a lot of text want the smallest text scale
local SMALL_TEXT = { scan = true, status = true, gate = true }

local grid -- how the symbols are laid out on the control monitor

local function hasNames()
    return CONFIG.showNames and (next(names) ~= nil or keyset.kind == "names")
end

-- the symbols in rows and columns, or nil if they don't fit
local function gridFor(W, H, named)
    if W < 24 or H < 10 then return nil end
    local n = #keyset.symbols
    local g = { named = named, top = 4, buttons = max(1, min(4, floor(H / 8))) }
    local room = H - 3 - g.buttons
    local height = named and 2 or 1
    local width = named and CONFIG.minName or (keyset.kind == "names" and 4 or 2)
    for pitch = height + 1, height, -1 do
        local rows = floor((room + pitch - height) / pitch)
        if rows > 0 then
            local cols = max(math.ceil(n / rows), min(n, floor((W - 1) / (named and 13 or 7))))
            local cw = floor((W - 1) / cols)
            if cw > width then
                g.cols, g.cw, g.height = cols, cw, height
                g.pitch = min(height + 2, floor((room + pitch - height) / math.ceil(n / cols)))
                return g
            end
        end
    end
end

local function measure(s)
    s.W, s.H = s.t.getSize()
    s.clear = true
end

-- the largest text scale at which the symbols fit, with their names if possible
local function fitControl(s)
    if not s.name then
        measure(s)
    elseif SMALL_TEXT[page] then
        s.t.setTextScale(0.5)
        measure(s)
    elseif CONFIG.controlScale then
        s.t.setTextScale(CONFIG.controlScale)
        measure(s)
    else
        local best = 0.5
        for _, named in ipairs(hasNames() and { true, false } or { false }) do
            local found
            for scale = 5, 0.5, -0.5 do
                s.t.setTextScale(scale)
                local W, H = s.t.getSize()
                if gridFor(W, H, named) then found = scale break end
            end
            if found then best = found break end
        end
        s.t.setTextScale(best)
        measure(s)
    end
    grid = hasNames() and gridFor(s.W, s.H, true) or gridFor(s.W, s.H, false)
    if grid and grid.named then grid.names = cutNames(grid.cw - 1) end
end

local function layout()
    for role, s in pairs(screens) do
        if role == "control" then
            fitControl(s)
        else
            s.t.setTextScale(0.5)
            measure(s)
        end
        s.view = nil
    end
    dirty = true
end

local function show(name)
    if page ~= name then
        local small = SMALL_TEXT[page]
        page = name
        sureAbout = nil
        if small ~= SMALL_TEXT[name] then fitControl(screens.control) end
        screens.control.clear = true
    end
    dirty = true
end

-- the title bar pages through the screens without a monitor
local function nextPage()
    local pages = { "dial" }
    if not screens.gate then pages[#pages + 1] = "gate" end
    if not screens.status then pages[#pages + 1] = "status" end
    local at = 0
    for i, p in ipairs(pages) do if p == page then at = i end end
    show(pages[at % #pages + 1])
end

---------------------------------------------------------------------------
-- Actions. Nothing here calls the gate: that is for the gate and dialer tasks,
-- so that the screens keep answering while the gate is slow
---------------------------------------------------------------------------

local function press(symbol)
    if dial.active then say("Gate is busy - press STOP", colors.orange) return end
    if keyset.kind ~= "letters" and selected(symbol) then
        say(short(symbol) .. " is already in the address", colors.orange)
        return
    end
    if #seq >= keyset.max then say("The address is full", colors.orange) return end
    seq[#seq + 1] = symbol
    notice.text = nil
    dirty = true
end

local function startDial(address, entry)
    scan = nil
    failedAt = nil
    dial.active, dial.abort, dial.pending = true, false, true
    dial.address, dial.entry = address, entry
    dial.step, dial.total = 0, #A.symbols(address) + (gate.originSymbol ~= nil and 1 or 0)
    gate.remote, gate.outgoing = address, true
    addEvent("Dialing: " .. joined(address, "-", true))
    show("dial")
    os.queueEvent("gatecontrol_dial")
end

-- true if the address may be dialed now, or false and why
local function canDial(address)
    if not gate then return false, "No stargate connected" end
    if keyset.why and gate.canDial == false then return false, keyset.why end
    if dial.active or gate.state ~= "IDLE" then return false, "Gate is busy - press STOP" end
    local ok, why = A.dialableBy(address, gate.mod)
    if not ok then return false, why end
    if not keyset.lengths[#A.symbols(address)] then return false, "An address has " .. D.lengthText(keyset) .. " symbols" end
    return true
end

local function requestDial(address, atKeyboard)
    local ok, why = canDial(address)
    if not ok then say(why, colors.orange) return end
    local entry = book:find(address)
    if CONFIG.handScan and not atKeyboard then
        scan = { address = address, entry = entry, since = os.clock() }
        addEvent("Authorization: place hand")
        show("scan")
    else
        startDial(address, entry)
    end
end

local function dialKeys()
    if #seq == 0 then say("Tap the symbols of an address first", colors.orange) return end
    requestDial(D.address(keyset, seq))
end

local function cancelScan(why)
    scan = nil
    addEvent(why)
    show("dial")
end

-- a hand on the display; held (the mouse button on the computer's screen) or touched again and again
local function touchHand()
    local t = os.clock()
    if not scan.last or t - scan.last > CONFIG.scanGap then scan.first = t end
    scan.last = t
    if t - scan.first >= CONFIG.scanTime then
        local address, entry = scan.address, scan.entry
        -- something may have dialed in meanwhile
        local ok, why = canDial(address)
        if not ok then
            scan = nil
            show("dial")
            say(why, colors.orange)
            return
        end
        addEvent("Authorization granted")
        startDial(address, entry)
    end
    dirty = true
end

local function scanProgress()
    if not (scan and scan.first) then return 0 end
    return max(0, min(0.99, (os.clock() - scan.first) / CONFIG.scanTime))
end

local function stop()
    if scan then cancelScan("Authorization cancelled") return end
    if dial.active then
        if not dial.abort then say("Stopping", colors.orange) end
        dial.abort = true
        return
    end
    local g = gate
    if not g then return end
    jobs[#jobs + 1] = function()
        g:poll()
        if g.state == "IDLE" then say("The gate is idle", colors.lightGray) return end
        local ok, why = g:close()
        if ok == false then say(tostring(why or "The gate would not close"), colors.orange)
        else say("Closing the gate", colors.lightGray) end
    end
end

local function toggleIris()
    local g = gate
    if not g then return end
    if not g.hasIris then say("No iris installed on this gate", colors.orange) return end
    jobs[#jobs + 1] = function()
        local ok, why = g:toggleIris()
        if ok == false then say("Iris: " .. tostring(why), colors.orange) end
    end
end

local function loadEntry(e)
    if dial.active then say("Gate is busy - press STOP", colors.orange) return end
    seq = A.symbols(e.address)
    show("dial")
    say("Loaded: " .. e.name, colors.white)
end

local function saveBookmark()
    local address = #seq > 0 and D.address(keyset, seq) or (gate and gate.state ~= "IDLE" and gate.remote) or nil
    if not address then say("Tap an address first, then SAVE", colors.orange) return end
    if not keyset.lengths[#A.symbols(address)] then say("An address has " .. D.lengthText(keyset) .. " symbols", colors.orange) return end
    book:reload()
    local known = book:find(address)
    if known then say("Already saved as " .. known.name, colors.orange) return end
    local used = {}
    for _, e in ipairs(book.entries) do used[e.name:lower()] = true end
    local n = #bookmarks() + 1
    while used["address " .. n] do n = n + 1 end
    book.entries[#book.entries + 1] = Book.clean({ name = "Address " .. n, address = address })
    book:save()
    bookPage = math.huge
    say("Saved as Address " .. n, colors.lime)
end

local function removeBookmark(entry)
    for i, e in ipairs(book.entries) do
        if e == entry then
            table.remove(book.entries, i)
            book:save()
            say("Deleted " .. entry.name, colors.lightGray)
            return
        end
    end
end

local function deleteTapped(entry)
    if sureAbout and sureAbout.entry == entry and os.clock() < sureAbout.till then
        sureAbout = nil
        removeBookmark(entry)
    else
        sureAbout = { entry = entry, till = os.clock() + 5 }
    end
    dirty = true
end

---------------------------------------------------------------------------
-- Drawing: control
---------------------------------------------------------------------------

local function title(s, text)
    local ui = s.ui
    ui:fill(1, 1, s.W, 1, colors.blue)
    ui:center(1, 1, s.W, text, colors.white, colors.blue)
    if s.role == "control" and page ~= "scan" and not (screens.gate and screens.status) then
        ui:write(s.W - 1, 1, "\16", colors.white, colors.blue)
        ui:hit(1, 1, s.W, 1, nextPage)
    end
end

-- a row of buttons over the whole width: { label, colour, action, width }
local function buttonRow(s, y, height, list, gap)
    local W, ui = s.W, s.ui
    local x = 1
    for i, b in ipairs(list) do
        local w = b[4] or floor((W - gap * (#list - 1)) / #list)
        if i == #list then w = W - x + 1 end
        ui:fill(x, y, w, height, b[2])
        local label = b[1]
        if #label > w then label = label:sub(1, w) end
        ui:center(x, y + (gap == 0 and floor((height - 1) / 2) or 0), w, label, colors.white, b[2])
        ui:hit(x, y, x + w - 1, y + height - 1, b[3])
        x = x + w + gap
    end
end

local function drawBand(s)
    local ui, W = s.ui, s.W
    local st = state()
    ui:fill(1, 2, W, 2, st[2])
    ui:center(1, 2, W, st[1], st[3], st[2])
    local plain = st[2] == colors.gray
    local count = #seq .. "/" .. keyset.max
    ui:write(2, 3, count, plain and colors.lightBlue or st[3], st[2])
    local text, color = currentNotice()
    if not text then
        if dial.active then
            text = joined(dial.address, "-", true)
        elseif #seq > 0 then
            text, color = joined(D.address(keyset, seq), "-"), colors.yellow
        else
            text, color = "Tap symbols", colors.lightGray
        end
    end
    local room = W - #count - 4
    if #text > room then text = text:sub(1, room) end
    ui:write(#count + 4, 3, text, plain and color or st[3], st[2])
end

local function drawDial(s)
    local ui, W, H = s.ui, s.W, s.H
    title(s, "STARGATE | DIAL")
    drawBand(s)
    ui:fill(1, 4, W, H - 3, colors.black)
    if not grid then
        ui:center(1, min(H, 5), W, "Monitor too small", colors.orange, colors.black)
        return
    end
    for i, symbol in ipairs(keyset.symbols) do
        local x = 2 + ((i - 1) % grid.cols) * grid.cw
        local y = grid.top + floor((i - 1) / grid.cols) * grid.pitch
        local w = grid.cw - 1
        local on = selected(symbol)
        local bg = on and colors.yellow or colors.black
        if on then ui:fill(x, y, w, grid.height, bg) end
        if grid.named then
            local top, bottom = keyLines(symbol, w)
            bottom = grid.names[symbol] or (bottom and bottom:sub(1, w))
            ui:center(x, y, w, top, on and colors.black or colors.white, bg)
            if bottom then ui:center(x, y + 1, w, bottom, on and colors.black or colors.lightBlue, bg) end
        else
            ui:center(x, y, w, short(symbol), on and colors.black or colors.white, bg)
        end
        ui:hit(x, y, x + grid.cw - 1, y + max(grid.height, grid.pitch) - 1, function() press(symbol) end)
    end
    local iris = gate and gate.hasIris
    buttonRow(s, H - grid.buttons + 1, grid.buttons, {
        { "DIAL", colors.cyan, dialKeys },
        { "STOP", colors.red, stop },
        { "BACK", colors.blue, function() if not dial.active then seq[#seq] = nil dirty = true end end },
        { W < 36 and "CLR" or "CLEAR", colors.lightGray, function() if not dial.active then seq = {} notice.text = nil dirty = true end end },
        { "IRIS", iris and colors.purple or colors.gray, toggleIris },
        { "BOOK", colors.blue, function() book:reload() bookPage = 1 show("book") end },
    }, 0)
end

local function drawBook(s)
    local ui, W, H = s.ui, s.W, s.H
    local buttons = H >= 20 and 2 or 1
    local room = H - 3 - buttons
    local pitch = room >= 12 and 3 or 2
    local perPage = max(1, floor(room / pitch))
    local list = bookmarks()
    local pages = max(1, math.ceil(#list / perPage))
    bookPage = max(1, min(bookPage, pages))
    title(s, "BOOKMARKS")
    ui:fill(1, 2, W, H - 1, colors.black)
    ui:center(1, 2, W, "ADDRESSES  |  PAGE " .. bookPage .. "/" .. pages, colors.lightBlue, colors.black)
    local text, color = currentNotice()
    if text then ui:center(1, 3, W, text, color, colors.black) end
    for i = 1, perPage do
        local n = (bookPage - 1) * perPage + i
        local e = list[n]
        if not e then break end
        local y = 4 + (i - 1) * pitch
        local bg = n % 2 == 1 and colors.gray or colors.black
        ui:fill(1, y, W - 7, 2, bg)
        ui:write(2, y, UI.fit(("%02d  %s"):format(n, e.name), W - 9), colors.white, bg)
        ui:write(2, y + 1, joined(e.address, " "):sub(1, W - 9), colors.lightBlue, bg)
        ui:hit(1, y, W - 7, y + 1, function() loadEntry(e) end)
        local sure = sureAbout and sureAbout.entry == e and os.clock() < sureAbout.till
        ui:fill(W - 6, y, 7, 2, sure and colors.red or colors.blue)
        ui:center(W - 6, y, 7, sure and "TAP" or "X", colors.white, sure and colors.red or colors.blue)
        ui:center(W - 6, y + 1, 7, sure and "AGAIN" or "DEL", colors.white, sure and colors.red or colors.blue)
        ui:hit(W - 6, y, W, y + 1, function() deleteTapped(e) end)
    end
    if #list == 0 then ui:center(1, 6, W, "No bookmarks yet", colors.lightGray, colors.black) end
    local arrow = W >= 40 and 6 or 4
    local wide = floor((W - 2 * arrow - 5) / 2)
    buttonRow(s, H - buttons + 1, buttons, {
        { "DIAL", colors.gray, function() show("dial") end, wide },
        { "SAVE", colors.cyan, saveBookmark, wide },
        { "<", colors.blue, function() bookPage = bookPage - 1 dirty = true end, arrow },
        { ">", colors.blue, function() bookPage = bookPage + 1 dirty = true end },
    }, 1)
end

-- a hand, palm out: { x, y, width, height } in pixels, 32 x 38 of them
local HAND = {
    { 8, 4, 3, 1 },  { 7, 5, 5, 15 },  -- the fingers, their tips a little narrower
    { 14, 0, 3, 1 }, { 13, 1, 5, 19 },
    { 20, 2, 3, 1 }, { 19, 3, 5, 17 },
    { 26, 8, 3, 1 }, { 25, 9, 5, 11 },
    { 7, 19, 23, 10 }, { 8, 29, 21, 3 }, { 9, 32, 19, 3 }, { 11, 35, 15, 3 },
    { 1, 15, 3, 1 }, { 0, 16, 5, 4 }, { 1, 20, 5, 3 }, { 3, 23, 4, 3 }, { 5, 26, 2, 2 }, -- the thumb
}
local HAND_W, HAND_H = 32, 38

local function drawScan(s)
    local ui, W, H = s.ui, s.W, s.H
    title(s, "AUTHORIZATION")
    ui:fill(1, 2, W, 2, colors.black)
    ui:center(1, 2, W, "Place hand on display", colors.lime, colors.black)
    ui:write(2, 3, joined(scan.address, " "):sub(1, W - 2), colors.lightBlue, colors.black)
    if scan.entry then
        local name = scan.entry.name
        if #name + #joined(scan.address, " ") + 6 <= W then ui:write(W - #name, 3, name, colors.white, colors.black) end
    end
    local pw, ph = W - 2, H - 5
    ui:fill(1, 4, 1, ph, colors.black)
    ui:fill(W, 4, 1, ph, colors.black)
    if s.view ~= "scan" then
        -- the hand only once: it doesn't move
        s.view = "scan"
        local c = Pixels.new(pw, ph - 1, colors.gray)
        local u = min(floor(c.w / HAND_W), floor(c.h / HAND_H))
        if u >= 1 then
            local x0, y0 = floor((c.w - HAND_W * u) / 2) + 1, floor((c.h - HAND_H * u) / 2) + 1
            for _, r in ipairs(HAND) do c:rect(x0 + r[1] * u, y0 + r[2] * u, r[3] * u, r[4] * u, colors.lime) end
        end
        c:draw(s.t, 2, 4)
    end
    local p = scanProgress()
    local lit = floor(pw * p + 0.5)
    ui:fill(2, H - 2, pw, 1, colors.gray)
    ui:fill(2, H - 2, lit, 1, colors.lime)
    ui:fill(1, H - 1, W, 1, colors.black)
    ui:center(1, H - 1, W, "Scan " .. floor(p * 100) .. "%", colors.white, colors.black)
    ui:fill(1, H, W, 1, colors.red)
    ui:center(1, H, W, "CANCEL", colors.white, colors.red)
    ui:hit(1, 2, W, H - 1, touchHand)
    ui:hit(1, H, W, H, function() cancelScan("Authorization cancelled") end)
end

---------------------------------------------------------------------------
-- Drawing: status
---------------------------------------------------------------------------

local function thousands(n)
    if type(n) ~= "number" then return "?" end
    local s = ("%.0f"):format(n)
    local out = s:reverse():gsub("(%d%d%d)", "%1" .. CONFIG.thousands):reverse()
    if out:sub(1, 1) == CONFIG.thousands then out = out:sub(2) end
    return out
end

local function irisText()
    if not (gate and gate.hasIris) then return "none", colors.gray end
    local p = gate.iris or 0
    if p <= 0 then return "open", colors.white end
    if p >= 100 then return "closed", colors.red end
    return "moving", colors.orange
end

local function drawStatus(s)
    local ui, W, H = s.ui, s.W, s.H
    local st = state()
    title(s, "STARGATE STATUS")
    ui:fill(1, 2, W, H - 1, colors.black)
    local y
    if H >= 20 then
        ui:fill(1, 3, W, 3, st[2])
        ui:center(1, 4, W, st[1], st[3], st[2])
        y = 7
    else
        ui:fill(1, 2, W, 1, st[2])
        ui:center(1, 2, W, st[1], st[3], st[2])
        y = 3
    end
    local function row(label, value, color)
        if y > H then return end
        ui:write(2, y, label .. ": ", colors.lightGray, colors.black)
        -- addresses of symbol names can take a second line
        for _, line in ipairs(UI.wrap(tostring(value), max(1, W - #label - 3))) do
            if y > H then return end
            ui:write(4 + #label, y, line, color or colors.white, colors.black)
            y = y + 1
        end
    end
    if gate then
        local target = gateAddress()
        local mine = gate.localAddress
        if type(mine) == "table" then
            mine = type(mine[1]) == "number" and table.concat(mine, "-") or joined(mine, " ")
        elseif mine then
            mine = A.format(mine)
        end
        local open = gate.connected and gate:openSeconds()
        local iris, irisColor = irisText()
        row("Local", mine or "?")
        if gate.originSymbol ~= nil then row("Origin", gate.originSymbol) end
        local names = type(target) == "table" and type(target[1]) == "string"
        row("Target", target and joined(target, names and " " or "-", true) or "-", colors.yellow)
        row("Time", open and UI.duration(open) or "--:--")
        row("Chevrons", chevronPlan(select(2, gateAddress())) .. "/9")
        row("Energy", gate.energy and (thousands(gate.energy) .. " " .. (gate.energyUnit or "FE")) or "?")
        row("Iris", iris, irisColor)
        row("Gate state", gate.state:lower(), colors.gray)
    else
        row("Gate", "not connected", colors.red)
    end
    if H >= 20 then y = y + 1 end
    if y <= H then
        ui:write(2, y, "Events:", colors.lightGray, colors.black)
        for _, e in ipairs(events) do
            for i, line in ipairs(UI.wrap(e[2], max(8, W - 11))) do
                y = y + 1
                if y > H then return end
                if i == 1 then ui:write(2, y, e[1], colors.gray, colors.black) end
                ui:write(11, y, line, colors.gray, colors.black)
            end
        end
    end
end

---------------------------------------------------------------------------
-- Drawing: the gate
---------------------------------------------------------------------------

-- 3 x 5 squares each, row by row
local FONT = {
    ["0"] = "111101101101111", ["1"] = "110010010010111", ["2"] = "111001111100111", ["3"] = "111001111001111",
    ["4"] = "101101111001001", ["5"] = "111100111001111", ["6"] = "111100111101111", ["7"] = "111001001001001",
    ["8"] = "111101111101111", ["9"] = "111101111001111",
    A = "111101111101101", B = "110101110101110", C = "111100100100111", D = "110101101101110", E = "111100110100111",
    F = "111100110100100", G = "111100101101111", H = "101101111101101", I = "111010010010111", J = "001001001101111",
    K = "101101110101101", L = "100100100100111", M = "101111111101101", N = "110101101101101", O = "111101101101111",
    P = "111101111100100", Q = "111101101111001", R = "111101110101101", S = "111100111001111", T = "111010010010010",
    U = "101101101101111", V = "101101101101010", W = "101101111111101", X = "101101010101101", Y = "101101111010010",
    Z = "111001010100111", ["-"] = "000000111000000", ["+"] = "000010111010000",
}

-- the chevrons around the ring, clockwise from the top one (0): the order they lock
-- in. The last one of an address is always the top one
local ORDER = { 1, 2, 3, 6, 7, 8, 4, 5 }
local SEGMENTS = 25

-- The gate on a square of pixels. Measures are for a gate of 72 pixels: the ring
-- runs from 20 to 28, the chevrons stand on it and reach to the edge.
local function newGateView(cols, rows)
    local c = Pixels.new(cols, rows, colors.black)
    local v = { canvas = c, ring = {}, inner = {}, chevrons = {}, k = min(c.w, c.h) / 72 }
    local k = v.k
    local cx, cy = c.w / 2, c.h / 2
    v.cx, v.cy = cx, cy
    for p = 0, 8 do v.chevrons[p] = {} end
    for y = 1, c.h do
        for x = 1, c.w do
            local dx, dy = (x - 0.5 - cx) / k, (y - 0.5 - cy) / k
            local r = math.sqrt(dx * dx + dy * dy)
            local i = (y - 1) * c.w + x
            if r < 19.5 then
                v.inner[#v.inner + 1] = { i, r, atan2(dy, dx) }
            elseif r > 27.3 and r < 28 then
                v.ring[#v.ring + 1] = { i, colors.lightBlue }
            elseif r >= 20 and r < 28 then
                -- dark lines between the segments
                local a = (math.deg(atan2(dx, -dy)) / 360 * SEGMENTS - 0.1) % 1
                local off = min(a, 1 - a) / SEGMENTS * 2 * math.pi * r
                if off > max(0.5, 0.5 / k) then v.ring[#v.ring + 1] = { i, colors.blue } end
            elseif r >= 28 then
                for p = 0, 8 do
                    local a = math.rad(p * 40)
                    -- along the chevron's axis, and to its side
                    local along = dx * math.sin(a) - dy * math.cos(a)
                    local side = math.abs(dx * math.cos(a) + dy * math.sin(a))
                    if along <= 36.2 and along >= 28.3 and (side <= (along - 29) * 0.86 or p == 0 and side <= 2 and along < 32) then
                        local list = v.chevrons[p]
                        list[#list + 1] = i
                    end
                end
            end
        end
    end
    return v
end

local function drawWord(v, word)
    local c = v.canvas
    local u = min(floor(36 * v.k / (#word * 4 - 1)), floor(22 * v.k / 5))
    if u < 1 then return end
    local x0, y0 = floor(v.cx - (#word * 4 - 1) * u / 2) + 1, floor(v.cy - 5 * u / 2) + 1
    for n = 1, #word do
        local shape = FONT[word:sub(n, n)]
        if shape then
            for i = 0, 14 do
                if shape:sub(i + 1, i + 1) == "1" then
                    c:rect(x0 + ((n - 1) * 4 + i % 3) * u, y0 + floor(i / 3) * u, u, u, colors.cyan)
                end
            end
        end
    end
end

local function drawGatePicture(v, total, now)
    local c, px = v.canvas, v.canvas.px
    local index = Pixels.index
    c:clear(colors.black)
    for _, p in ipairs(v.ring) do px[p[1]] = index[p[2]] end
    local locked, current = chevronPlan(total)
    local blink = floor(now * 2) % 2 == 0
    for p = 0, 8 do
        local place = nil -- which chevron of the address stands here
        for i = 1, total - 1 do if ORDER[i] == p then place = i end end
        if p == 0 then place = total end
        local color = colors.gray
        if place and place <= locked then color = colors.red
        elseif place and place == current and blink then color = colors.lightBlue end
        for _, i in ipairs(v.chevrons[p]) do px[i] = index[color] end
    end
    if gate and gate.connected then
        for _, p in ipairs(v.inner) do
            px[p[1]] = index[floor((p[2] - now * 4) / 2) % 2 == 0 and colors.lightBlue or colors.blue]
        end
    elseif dial.active or (gate and gate.state == "DIALING") then
        local symbol = spin or (dial.active and A.symbols(dial.address)[max(1, dial.step)])
        if symbol then drawWord(v, short(symbol):upper()) end
    end
    -- the iris closes from the ring to the middle
    local shut = gate and gate.hasIris and gate.iris or 0
    if shut > 0 then
        local edge = 19.5 * (1 - shut / 100)
        for _, p in ipairs(v.inner) do
            if p[2] >= edge then
                local blade = floor((p[3] / (2 * math.pi) * 20 + p[2] / 9) % 20)
                px[p[1]] = index[(p[2] < 17.5 and blade % 2 == 0) and colors.lightGray or colors.gray]
            end
        end
    end
end

local PANEL = 20 -- width of the column beside the gate

local function drawGate(s)
    local ui, W, H = s.ui, s.W, s.H
    local now = os.clock()
    local top = s.role == "control" and 2 or 1 -- the control monitor keeps its title bar
    if top == 2 then title(s, "STARGATE | GATE") end
    local rows = H - top + 1
    local side = W >= PANEL + 22 and rows >= 14
    if s.view ~= "gate" then
        s.view = "gate"
        s.gateRows = side and rows or rows - 2
        s.gateCols = side and min(W - PANEL - 1, floor(rows * 1.5)) or W
        s.gateView = newGateView(s.gateCols, max(1, s.gateRows))
    end
    local address, total = gateAddress()
    local v = s.gateView
    if not address and gate and gate.state ~= "IDLE" then total = max(7, gate.chevrons or 0) end
    drawGatePicture(v, total, now)
    v.canvas:draw(s.t, 1, top)

    local st = state()
    local statusLine = "STATUS: " .. st[1]
    local destination = address and joined(address, "-") or "-"
    if not side then
        ui:write(1, H - 1, UI.pad(statusLine, W), st[4], colors.black)
        ui:write(1, H, UI.pad(destination, W), colors.yellow, colors.black)
        return
    end
    -- the column stands right of the gate, with a column of space
    local x = s.gateCols + 2
    local w = W - x + 1
    ui:write(x, top, UI.pad("DESTINATION:", w), colors.lightBlue, colors.black)
    local entry = address and book:find(address)
    if entry and #entry.name + 14 <= w then ui:write(x + 13, top, entry.name, colors.white, colors.black) end
    ui:write(x, top + 1, (destination .. (" "):rep(w)):sub(1, w), colors.yellow, colors.black)
    local locked, current = chevronPlan(total)
    -- an incoming call shows the symbols it locks, if the gate tells them
    local symbols = address and A.symbols(address) or (gate and gate.state ~= "IDLE" and gate.engaged) or {}
    local first, last = top + 3, H - 4
    -- a line between the bars if there is room
    local pitch = first + 2 * total - 2 <= last and 2 or 1
    for y = first, last do
        local i = (y - first) / pitch + 1
        if i > total or i % 1 ~= 0 then
            ui:write(x, y, (" "):rep(w), colors.white, colors.black)
        else
            local color, label = colors.gray, ""
            if i <= locked then
                color = colors.brown
                label = symbols[i] and short(symbols[i]) or (i == total and address and "00") or ""
            elseif i == current and floor(now * 2) % 2 == 0 then
                color = colors.lightBlue
            end
            ui:write(x, y, ("%d "):format(i), colors.lightBlue, colors.black)
            ui:fill(x + 2, y, 10, 1, color)
            ui:center(x + 2, y, 10, label, colors.white, color)
        end
    end
    ui:write(x, H - 2, UI.pad(statusLine, w), st[4], colors.black)
    local bits = {}
    for i = 1, min(w, PANEL) do bits[i] = math.random(0, 1) end
    ui:write(x, H - 1, table.concat(bits), colors.gray, colors.black)
    local sys, sysColor = "SYS: NOMINAL", colors.lightBlue
    if not gate then sys, sysColor = "SYS: NO STARGATE", colors.red
    elseif gate.fault then sys, sysColor = "SYS: GATE FAULT", colors.red
    elseif failedAt then sys, sysColor = "SYS: DIAL FAILED", colors.orange end
    ui:write(x, H, UI.pad(sys, w), sysColor, colors.black)
end

---------------------------------------------------------------------------
-- Drawing: the computer's own screen, and everything
---------------------------------------------------------------------------

local function drawConsole()
    if not screens.control.name then return end
    local W, H = native.getSize()
    local ui = UI.new(native)
    ui:fill(1, 1, W, H, colors.black)
    ui:write(1, 1, UI.pad("Gate Control " .. VERSION .. " - type help, Ctrl+T ends it", W), colors.white, colors.blue)
    local parts = {}
    for _, role in ipairs(ROLES) do parts[#parts + 1] = role .. ": " .. (screens[role] and screens[role].name or "-") end
    ui:write(1, 2, UI.fit(table.concat(parts, "  "), W), colors.lightBlue, colors.black)
    local room = H - 4
    for i = 1, room do
        local line = console[#console - room + i]
        if line then ui:write(1, 2 + i, line[1]:sub(1, W), line[2], colors.black) end
    end
    ui:write(1, H, "> " .. input:sub(-(W - 4)) .. "_", colors.yellow, colors.black)
end

local PAGES = { dial = drawDial, book = drawBook, scan = drawScan, status = drawStatus, gate = drawGate }

local function drawScreen(s, name)
    s.ui:clearHits()
    if s.clear then
        s.clear, s.view = false, nil
        s.t.setBackgroundColor(colors.black)
        s.t.clear()
    end
    PAGES[name](s)
    if identifyTill and s.name then
        s.ui:fill(1, 1, s.W, 1, colors.orange)
        s.ui:center(1, 1, s.W, s.role .. ": " .. s.name, colors.black, colors.orange)
    end
end

local function draw()
    drawScreen(screens.control, page)
    if screens.status then drawScreen(screens.status, "status") end
    if screens.gate then drawScreen(screens.gate, "gate") end
    drawConsole()
end

-- only what moves
local function drawFrame()
    if screens.gate then drawScreen(screens.gate, "gate") end
    if page == "gate" or page == "scan" then drawScreen(screens.control, page) end
end

---------------------------------------------------------------------------
-- Commands typed at the computer
---------------------------------------------------------------------------

local function out(text, color)
    console[#console + 1] = { text, color or colors.white }
    while #console > 60 do table.remove(console, 1) end
    dirty = true
end

local COMMANDS = {}

function COMMANDS.help()
    out("list                 the bookmarks")
    out("dial <no.|address>   dial, without the hand scan")
    out("save <address>       add an address to the bookmarks")
    out("name <no.> <text>    rename a bookmark")
    out("del <no.>            delete a bookmark")
    out("stop   iris   identify   quit")
end

function COMMANDS.list()
    book:reload()
    local list = bookmarks()
    for i, e in ipairs(list) do out(("%02d  %s  %s"):format(i, e.name, joined(e.address, " "))) end
    if #list == 0 then out("No bookmarks yet") end
end

local function numbered(text)
    local n = tonumber(text:match("^%s*(%d+)%s*$"))
    return n and bookmarks()[n]
end

function COMMANDS.dial(text)
    local entry = numbered(text)
    local address, why
    if entry then address = entry.address else address, why = A.parse(text) end
    if not address then out(why or "No such bookmark", colors.orange) return end
    if scan then scan = nil show("dial") end
    requestDial(address, true)
end

function COMMANDS.save(text)
    local address, why = A.parse(text)
    if not address then out(why, colors.orange) return end
    local before = seq
    seq = A.symbols(address)
    saveBookmark()
    seq = before
end

function COMMANDS.name(text)
    local n, name = text:match("^%s*(%d+)%s+(.-)%s*$")
    local entry = n and numbered(n)
    if not entry or name == "" then out("name <no.> <text>, see list for the numbers", colors.orange) return end
    entry.name = name:sub(1, 40)
    book:save()
    out("Bookmark " .. n .. " is now " .. entry.name, colors.lime)
end

function COMMANDS.del(text)
    local entry = numbered(text)
    if not entry then out("del <no.>, see list for the numbers", colors.orange) return end
    removeBookmark(entry)
end

COMMANDS.stop = stop
COMMANDS.iris = toggleIris
function COMMANDS.quit() running = false end

function COMMANDS.identify()
    identifyTill = os.clock() + 10
    for _, role in ipairs(ROLES) do
        if screens[role] then out(role .. ": " .. screens[role].name) end
    end
end

local function command(line)
    local word, rest = line:match("^%s*(%S+)%s*(.-)%s*$")
    if not word then return end
    out("> " .. line, colors.yellow)
    local fn = COMMANDS[word:lower()]
    if fn then fn(rest) else out("Unknown command, type help", colors.orange) end
end

---------------------------------------------------------------------------
-- Tasks
---------------------------------------------------------------------------

local function sendCode(g, entry)
    if not (CONFIG.sendCodes and entry and entry.idc) then return end
    if g.mod == "lanteacraft" then
        say("Send code " .. entry.idc .. " with your GDO", colors.lightBlue)
        return
    end
    local ok, why = g:sendMessage(IDC.message(entry.idc))
    say(ok and "Iris code sent" or ("Iris code not sent: " .. tostring(why)), ok and colors.lime or colors.orange)
end

local function dialerTask()
    while true do
        while not dial.pending do os.pullEvent("gatecontrol_dial") end
        dial.pending = false
        local g = gate
        local ok, why = g:dial(dial.address, {
            fast = CONFIG.fastDial, symbolDelay = CONFIG.symbolDelay, chevronDelay = CONFIG.chevronDelay,
            stepTimeout = CONFIG.stepTimeout, connectTimeout = CONFIG.connectTimeout,
            abort = function() return dial.abort end,
            onStep = function(i, symbol, total)
                dial.step, dial.total = i, total
                addEvent("Symbol " .. i .. "/" .. total .. ": " .. short(symbol))
            end,
        })
        local entry = dial.entry
        if ok then
            say("Wormhole open" .. (entry and (" to " .. entry.name) or ""), colors.lime)
            seq = {}
        elseif why == "aborted" then
            say("Dialing stopped", colors.orange)
        else
            failedAt = os.clock()
            say("Dialing failed: " .. tostring(why), colors.red)
        end
        if entry and why ~= "aborted" then
            -- another program may have changed the book meanwhile
            book:reload()
            local e = book:find(dial.address)
            if e then
                e.last = ok and "ok" or "fail"
                book:save()
            end
        end
        if ok then sendCode(g, entry) end
        g:poll()
        dial.active, dial.abort = false, false
        dirty = true
    end
end

local function onGateEvent(info)
    if not info then return end
    local ty = info.type
    if ty == "incoming" or ty == "dialin" or (ty == "chevron" and info.incoming) then
        if dial.active then dial.abort = true end
        if scan then cancelScan("Authorization cancelled") end
        if ty ~= "chevron" then
            say("Incoming wormhole" .. (info.address and (" from " .. book:describe(info.address)) or ""), colors.red)
        end
    elseif ty == "chevron" and info.n then
        addEvent("Chevron " .. tostring(info.n) .. (info.unset and " released" or " locked"))
    elseif ty == "traveler" then
        addEvent((info.name and tostring(info.name) or "Traveller") .. (info.direction == "out" and " went through" or " came through"))
    elseif ty == "iris" then
        addEvent("Iris: " .. tostring(info.state):lower())
    elseif ty == "thud" then
        addEvent("Something hit the iris")
    elseif ty == "reset" and info.error and info.reason and not dial.active then
        say("Gate reset: " .. tostring(info.reason), colors.red)
    elseif ty == "message" then
        local kind, value = IDC.parse(info.text)
        if kind == "accepted" then say("Iris code accepted" .. (value and (" as " .. value) or ""), colors.lime)
        elseif kind == "rejected" then say("Iris code rejected - their iris stays closed", colors.red)
        elseif kind ~= "code" then addEvent("Message: " .. tostring(info.text)) end
    end
end

-- everything that asks the gate for something, except dialing. A task that waits
-- for the gate misses the events of that time, so it looks at its queues instead
local function gateTask()
    local nextPoll = 0
    while true do
        if #jobs > 0 then
            table.remove(jobs, 1)()
            nextPoll = 0
        elseif #gateEvents > 0 then
            local e = table.remove(gateEvents, 1)
            if gate then onGateEvent(gate:event(e)) end
            dirty = true
        elseif os.clock() >= nextPoll then
            local g = gate
            if g then
                g:poll()
                local busy = g.state == "DIALING"
                local at = busy and g:call("getCurrentSymbol")
                spin = type(at) == "number" and at or nil
                nextPoll = os.clock() + (busy and CONFIG.dialPollInterval or CONFIG.pollInterval)
            else
                nextPoll = os.clock() + CONFIG.pollInterval
            end
            local name = state()[1]
            if name ~= shownState then
                shownState = name
                addEvent("Status: " .. name)
            end
            dirty = true
        else
            os.pullEvent("gatecontrol_tick")
        end
    end
end

local function tickTask()
    while true do
        sleep(max(0.05, min(CONFIG.frameTime, 0.5)))
        os.queueEvent("gatecontrol_tick")
    end
end

local function key(k)
    if screens.control.name then
        if k == keys.backspace then input = input:sub(1, -2)
        elseif k == keys.enter or k == keys.numPadEnter then
            local line = input
            input = ""
            command(line)
        end
    elseif page == "dial" then
        if k == keys.backspace and not dial.active then seq[#seq] = nil
        elseif k == keys.enter or k == keys.numPadEnter then dialKeys() end
    end
    dirty = true
end

-- This task never calls the gate, so it gets every event. It passes the gate's own
-- events on to the gate task.
local function uiTask()
    local nextFrame = 0
    local touch = {} -- the last one on a monitor
    while running do
        local e = table.pack(os.pullEventRaw())
        local name, now = e[1], os.clock()
        if Gate.EVENTS[name] then
            gateEvents[#gateEvents + 1] = e
            os.queueEvent("gatecontrol_tick")
        elseif name == "terminate" then
            running = false
        elseif name == "monitor_touch" then
            -- holding the button down touches the spot again every 0.2 seconds. That is
            -- one tap (DEL asks before it deletes), but the hand scan wants it
            local held = touch.name == e[2] and touch.x == e[3] and touch.y == e[4] and now - touch.at < 0.3
            touch = { name = e[2], x = e[3], y = e[4], at = now }
            for _, s in pairs(screens) do
                if s.name == e[2] then
                    if not held then s.ui:click(e[3], e[4], 1)
                    elseif scan and s.role == "control" then touchHand() end
                end
            end
            dirty = true
        elseif name == "mouse_click" and not screens.control.name then
            screens.control.ui:click(e[3], e[4], e[2])
            if scan then scan.held = true end
            dirty = true
        elseif name == "mouse_up" and scan then
            scan.held = false
        elseif name == "key" then
            key(e[2])
        elseif (name == "char" or name == "paste") and screens.control.name then
            input = (input .. tostring(e[2]):gsub("[\r\n]", " ")):sub(1, 200)
            dirty = true
        elseif name == "monitor_resize" or name == "term_resize" then
            -- finding the text scale resizes the monitor too: only a new size counts
            for _, s in pairs(screens) do
                local W, H = s.t.getSize()
                if W ~= s.W or H ~= s.H then layout() break end
            end
        elseif name == "peripheral" then
            local kind = peripheral.getType(e[2])
            if kind == "monitor" then
                openScreens()
                layout()
            elseif not gate and Gate.isInterfaceType(kind) then
                jobs[#jobs + 1] = function()
                    findGate()
                    layout()
                    if gate then say("Stargate connected", colors.lime) end
                end
            end
        elseif name == "peripheral_detach" then
            if gate and e[2] == gate.name then
                if dial.active then dial.abort = true end
                scan, gate, seq = nil, nil, {}
                if page == "scan" then page = "dial" end
                say("Stargate disconnected", colors.red)
            end
            for _, s in pairs(screens) do
                if s.name == e[2] then
                    if page == "status" or page == "gate" then page = "dial" end
                    openScreens()
                    layout()
                    break
                end
            end
        end
        if scan then
            if scan.held then touchHand() end
            if scan and scan.last and now - scan.last > CONFIG.scanGap and scan.first then
                -- the hand is gone: start over
                scan.first, scan.since = nil, now
                dirty = true
            end
            if scan and not scan.first and now - scan.since > CONFIG.scanTimeout then cancelScan("Authorization timed out") end
        end
        if identifyTill and now >= identifyTill then
            identifyTill = nil
            layout()
        end
        if running then
            if dirty then
                dirty = false
                draw()
                nextFrame = now + CONFIG.frameTime
            elseif now >= nextFrame then
                drawFrame()
                nextFrame = now + CONFIG.frameTime
            end
        end
    end
end

---------------------------------------------------------------------------
-- Start
---------------------------------------------------------------------------

findGate()
openScreens()
layout()
if book.notice then addEvent(book.notice) end
if not gate then say("No stargate found - connect one", colors.red)
elseif gate.canDial == false and keyset.why then say(keyset.why, colors.orange) end

local ok, err = pcall(parallel.waitForAny, uiTask, gateTask, dialerTask, tickTask)

-- don't leave the ring half dialed
if dial.active and gate then pcall(gate.abortCleanup, gate) end
for _, s in pairs(screens) do
    pcall(function()
        s.t.setBackgroundColor(colors.black)
        s.t.setTextColor(colors.white)
        s.t.clear()
        s.t.setCursorPos(1, 1)
    end)
end
native.setBackgroundColor(colors.black)
native.setTextColor(colors.white)
native.clear()
native.setCursorPos(1, 1)
if not ok and err ~= "Terminated" then printError(err) else print("Gate Control closed.") end
