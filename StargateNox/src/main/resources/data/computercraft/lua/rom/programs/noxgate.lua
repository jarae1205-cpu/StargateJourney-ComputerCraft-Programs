-- Stargate dialing screen, from the Stargate Nox mod.
-- Put this computer (or a modem) next to a Stargate, any block of its ring, or a DHD, then run:
--   noxgate             the dialing screen (click a gate or press its number)
--   noxgate list        list the gates you can dial
--   noxgate dial <name> dial a gate by name, or by address like 12-5-30-2-19-7
--   noxgate close       close the wormhole
--   noxgate iris        open or close the iris (or shield)
-- On a monitor: monitor <side> noxgate

local sg = peripheral.find("noxgate")
if not sg then
  printError("No Stargate found.")
  print("Put this computer, or a modem connected to it, next to a Stargate, its ring or a DHD.")
  return
end

local function pretty(id)
  return (id:gsub("_", " "):gsub("(%a)(%w*)", function(a, b) return a:upper() .. b end))
end

local function address(a)
  return table.concat(a, "-")
end

local args = { ... }
local cmd = args[1] and args[1]:lower()

if cmd == "list" then
  local gates = sg.getGates()
  if #gates == 0 then print("No other Stargates yet.") end
  for _, g in ipairs(gates) do
    print(("%s  %s  %s"):format(g.name, address(g.address), g.distance and (g.distance .. " blocks") or g.dimension))
  end
  return
elseif cmd == "dial" then
  local target = table.concat(args, " ", 2)
  if target == "" then printError("Usage: noxgate dial <name or address>") return end
  local ok, err = sg.dial(target)
  if ok then print("Dialing " .. target .. "...") else printError(err) end
  return
elseif cmd == "close" then
  print(sg.disconnect() and "Closing the wormhole." or "Nothing to close.")
  return
elseif cmd == "iris" then
  local ok, err = sg.toggleIris()
  if not ok then printError(err) return end
  local word = sg.getIrisType() == "shield" and "Shield" or "Iris"
  print(word .. (sg.isIrisClosed() and " closed." or " opened."))
  return
elseif cmd ~= nil then
  printError("Unknown command: " .. cmd)
  print("Try: noxgate, noxgate list, noxgate dial <name>, noxgate close, noxgate iris")
  return
end

-- ------------------------------------------------------------------ the dialing screen

local colour = term.isColour()
local function fg(c) if colour or c == colours.white or c == colours.black or c == colours.grey or c == colours.lightGrey then term.setTextColour(c) end end
local function bg(c) if colour or c == colours.white or c == colours.black or c == colours.grey or c == colours.lightGrey then term.setBackgroundColour(c) end end

local w, h = term.getSize()
local per = math.max(1, math.min(9, h - 8))
local page = 1
local gates = sg.getGates()
local message, messageColour = "Click a gate, or press its number, to dial it.", colours.lightGrey

local function say(text, c)
  message, messageColour = text, c or colours.white
end

local function stateText(s)
  local state, other = s.state, s.connectedGate or "?"
  if state == "idle" then return "Ready to dial", colours.lime
  elseif state == "dialing" then return "Dialing " .. other .. "...", colours.yellow
  elseif state == "incoming" then return "Incoming wormhole from " .. other .. "!", colours.red
  elseif state == "opening" or state == "open" then
    return (s.outgoing and "Wormhole open to " or "Wormhole open from ") .. other, colours.lightBlue
  else return "Shutting down...", colours.orange end
end

local function draw()
  -- ask the gate first (that waits a game tick), then draw everything at once so the screen never flickers
  local s = sg.getStatus()
  bg(colours.black)
  term.clear()
  term.setCursorPos(1, 1)
  bg(colours.blue) fg(colours.white)
  term.clearLine()
  term.write((" STARGATE - " .. s.name .. "  (" .. pretty(s.type) .. ")"):sub(1, w))
  bg(colours.black)

  term.setCursorPos(1, 2) fg(colours.lightGrey) term.write("Address  ")
  fg(colours.white) term.write(address(s.address))

  local text, c = stateText(s)
  term.setCursorPos(1, 3) fg(colours.lightGrey) term.write("Status   ")
  fg(c) term.write(text:sub(1, w - 9))

  term.setCursorPos(1, 4) fg(colours.lightGrey) term.write("Chevrons ")
  for i = 1, 7 do
    fg(i <= s.chevrons and colours.orange or colours.grey)
    term.write(i <= s.chevrons and "V " or "v ")
  end
  if s.hasIris then
    local shield = s.irisType == "shield"
    fg(colours.lightGrey) term.write(shield and " Shield " or " Iris ")
    if s.irisClosed then fg(colours.red) term.write(shield and "UP" or "CLOSED")
    else fg(colours.lime) term.write(shield and "down" or "open") end
  end

  term.setCursorPos(1, 6) fg(colours.yellow)
  if #gates == 0 then term.write("No other Stargates yet. Build another one!")
  else term.write("Gates you can dial:") end
  local pages = math.max(1, math.ceil(#gates / per))
  if page > pages then page = pages end
  for i = 1, per do
    local g = gates[(page - 1) * per + i]
    if not g then break end
    term.setCursorPos(1, 6 + i)
    fg(colours.cyan) term.write(i .. " ")
    fg(colours.white) term.write(g.name)
    fg(colours.grey) term.write("  " .. (g.distance and (g.distance .. " blocks") or g.dimension))
  end

  term.setCursorPos(1, h - 1) fg(messageColour) term.write(message:sub(1, w))
  term.setCursorPos(1, h) bg(colours.grey) fg(colours.white) term.clearLine()
  term.write(("1-9 dial  C close  I iris  </> page %d/%d  Q quit"):format(page, pages):sub(1, w))
  bg(colours.black)
end

local function dialRow(row)
  local g = gates[(page - 1) * per + row]
  if not g then return end
  local ok, err = sg.dial(g.name)
  if ok then say("Dialing " .. g.name .. "...", colours.yellow) else say(err, colours.red) end
end

local events = {
  noxgate_dialing = function(name) say("Dialing " .. name .. "...", colours.yellow) end,
  noxgate_incoming = function(name) say("Incoming wormhole from " .. name .. "!", colours.red) end,
  noxgate_chevron_locked = function(n) say("Chevron " .. n .. (n == 7 and " locked!" or " encoded"), colours.orange) end,
  noxgate_open = function(name, out) say("Wormhole open " .. (out and "to " or "from ") .. name, colours.lightBlue) end,
  noxgate_closed = function() say("Wormhole closed", colours.lightGrey) end,
  noxgate_traveller = function(who, dir) say(who .. (dir == "in" and " came through the gate" or " went through the gate"), colours.white) end,
  noxgate_blocked = function(who) say(who .. " hit the iris!", colours.red) end,
  noxgate_iris = function(closed)
    local word = sg.getIrisType() == "shield" and "Shield" or "Iris"
    say(word .. (closed and " closed" or " opened"), closed and colours.red or colours.lime)
  end,
}

local timer = os.startTimer(1)
while true do
  draw()
  local ev = { os.pullEvent() }
  local name = ev[1]
  if name == "char" then
    local ch = ev[2]:lower()
    if ch == "q" then break
    elseif ch == "c" then say(sg.disconnect() and "Closing the wormhole" or "Nothing to close", colours.orange)
    elseif ch == "i" then
      local ok, err = sg.toggleIris()
      if not ok then say(err, colours.red) end
    elseif ch == "r" then gates = sg.getGates() say("Gate list updated", colours.lightGrey)
    elseif tonumber(ch) and tonumber(ch) >= 1 then dialRow(tonumber(ch))
    end
  elseif name == "key" then
    if ev[2] == keys.left or ev[2] == keys.up then page = math.max(1, page - 1)
    elseif ev[2] == keys.right or ev[2] == keys.down then page = page + 1 end
  elseif name == "mouse_click" or name == "monitor_touch" then
    local y = ev[4]
    if y >= 7 and y < 7 + per then dialRow(y - 6) end
  elseif name == "timer" and ev[2] == timer then
    timer = os.startTimer(1)
  elseif events[name] then
    events[name](table.unpack(ev, 3))
    if name == "noxgate_closed" then gates = sg.getGates() end
  end
end

bg(colours.black) fg(colours.white)
term.clear()
term.setCursorPos(1, 1)
