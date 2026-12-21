--
-- sgc.ring - draws a stargate on a pixel canvas (sgc.pixels)
--
-- local ring = Ring.new(canvas, cx, cy, radius)
-- ring:draw(style, view)
--
-- view = {
--   t        = os.clock(),           animation clock
--   symbols  = 39,                   symbols on the ring
--   rotation = 0,                    inner ring rotation in degrees
--   lit      = 3, total = 7,         chevrons locked / chevrons in the address
--   glyphs   = { [26] = true },      lit symbols (Pegasus and Universe style gates)
--   chase    = 123,                  angle of the dialing light, or nil
--   openedAt = clock, closingAt = clock,   wormhole open / closing since
--   iris     = 0-100,                percent closed, nil = no iris
--   incoming = true,                 the wormhole comes from another gate (some looks show it)
-- }
--

local S = require("sgc.styles")

local Ring = {}
Ring.__index = Ring

local IDX = {}
for i = 0, 15 do IDX[2 ^ i] = i end

local sin, cos, floor, sqrt, atan2, rad, abs = math.sin, math.cos, math.floor, math.sqrt, math.atan2 or math.atan, math.rad, math.abs
if not math.atan2 then atan2 = function(y, x) return math.atan(y, x) end end

-- chevron angles (clockwise from the top) in locking order; the 9th is the master chevron
Ring.CHEVRON_ANGLES = { 40, 80, 120, 240, 280, 320, 160, 200, 0 }
local POSITION_OF_ANGLE = {}
for k, a in ipairs(Ring.CHEVRON_ANGLES) do POSITION_OF_ANGLE[a / 40] = k end

-- position (1-9) of chevron number i in an address of total chevrons
function Ring.position(i, total)
    if i >= total then return 9 end
    return i
end

local Z_NONE, Z_STONE, Z_SHADE, Z_TRACK, Z_RIM, Z_HORIZON, Z_BAND, Z_FROST, Z_HAZARD, Z_STUD = 0, 1, 2, 3, 4, 5, 6, 7, 8, 9

function Ring.new(canvas, cx, cy, radius)
    local self = setmetatable({ canvas = canvas, cx = cx, cy = cy, R = radius, zones = {} }, Ring)
    local pi, prn, pang = {}, {}, {}
    local w = canvas.w
    local reach = radius * 1.09
    for y = math.max(1, floor(cy - reach)), math.min(canvas.h, floor(cy + reach) + 1) do
        for x = math.max(1, floor(cx - reach)), math.min(canvas.w, floor(cx + reach) + 1) do
            local dx, dy = (x - 0.5) - cx, (y - 0.5) - cy
            local d = sqrt(dx * dx + dy * dy) / radius
            if d <= 1.09 then
                local a = math.deg(atan2(dx, -dy)) % 360
                pi[#pi + 1] = (y - 1) * w + x
                prn[#prn + 1] = d
                pang[#pang + 1] = a
            end
        end
    end
    self.pi, self.prn, self.pang = pi, prn, pang
    return self
end

-- pixels just outside the ring (1.09 to 1.35 radii), for light shining out of the gate
function Ring:halo()
    if self.haloPixels then return self.haloPixels end
    local hp, hd, ha = {}, {}, {}
    local w, R, cx, cy = self.canvas.w, self.R, self.cx, self.cy
    local reach = R * 1.35
    for y = math.max(1, floor(cy - reach)), math.min(self.canvas.h, floor(cy + reach) + 1) do
        for x = math.max(1, floor(cx - reach)), math.min(w, floor(cx + reach) + 1) do
            local dx, dy = (x - 0.5) - cx, (y - 0.5) - cy
            local d = sqrt(dx * dx + dy * dy) / R
            if d > 1.09 and d <= 1.35 then
                hp[#hp + 1] = (y - 1) * w + x
                hd[#hd + 1] = d
                ha[#ha + 1] = math.deg(atan2(dx, -dy)) % 360
            end
        end
    end
    self.haloPixels = { hp, hd, ha }
    return self.haloPixels
end

-- light rays around the ring while the wormhole is open (the Ark of Truth look)
function Ring:drawRays(view, t)
    local hp, hd, ha = table.unpack(self:halo())
    local px = self.canvas.px
    local open = view.openedAt ~= nil
    local strength = open and math.min(1, (t - view.openedAt) / 1.2) or 0
    local black, dim, bright = IDX[colors.black], IDX[colors.brown], IDX[colors.orange]
    for j = 1, #hp do
        local c = black
        if strength > 0 then
            local d, a = hd[j], rad(ha[j])
            -- narrow spokes of light that turn slowly and breathe
            local ray = (0.5 + 0.5 * sin(a * 16 + t * 0.7)) ^ 4 * (0.65 + 0.35 * sin(a * 5 - t * 0.4))
            local v = ray * strength * (1.35 - d) / 0.26 * 1.7
            if v > 0.62 then c = bright elseif v > 0.34 then c = dim end
        end
        px[hp[j]] = c
    end
end

-- a fixed starfield for space backgrounds (the Ori supergate): colour or nil
function Ring.starAt(x, y)
    local h = (x * 7919 + y * 104729 + (x * y) % 131) % 1009
    if h < 3 then return colors.white end
    if h < 9 then return colors.lightGray end
    if h < 14 then return colors.gray end
    return nil
end

-- the gate room wall of Stargate Infinity: lime light bars radiating around the gate
local function infinityWall(x, y, cx, cy, R)
    local dx, dy = (x - 0.5) - cx, (y - 0.5) - cy
    local d = sqrt(dx * dx + dy * dy) / R
    if d < 1.12 or d > 1.7 then return nil end
    local a = math.deg(atan2(dx, -dy)) % 360
    local bars = 20
    local slot = floor(((a - 9) % 360) / (360 / bars) + 0.5) % bars
    local diff = abs(((a - 9) % 360) - slot * 360 / bars)
    if diff > 180 then diff = 360 - diff end
    -- an elongated capsule pointing at the gate
    local along = (d - 1.41) / 0.27
    local across = rad(diff) * d / 0.075
    local v = along * along + across * across
    if v > 1 then return nil end
    if v > 0.62 then return colors.gray end    -- ink outline
    if v < 0.18 then return colors.yellow end  -- highlight
    return colors.orange
end

-- the Carter Addon Pack scene: sky, a red marble floor, the gate on a stepped grey
-- pedestal with a red carpet up the middle, and the round orange DHD in front
local function capScene(x, y, cx, cy, R)
    local dx, dy = (x - 0.5) - cx, (y - 0.5) - cy
    -- the DHD: an orange disc seen at an angle, with keys round a blue dome
    local ex, ey = dx / (R * 0.42), (dy - R * 1.62) / (R * 0.2)
    local e = ex * ex + ey * ey
    if e <= 1 then
        if e < 0.12 then return colors.lightBlue end
        if e < 0.2 then return colors.cyan end
        if e > 0.82 then return colors.yellow end
        if e > 0.3 and e < 0.72 and (floor(math.deg(atan2(ex, ey)) / 18) % 2 == 0) then return colors.gray end
        return colors.orange
    end
    if ey > 0 and ey < 2.6 and abs(dx) < R * 0.32 * (1 - (ey - 1) * 0.08) and dy > R * 1.62 then return colors.orange end
    -- the pedestal: three steps out from under the gate
    local top = R * 0.9
    if dy >= top and dy < top + R * 0.39 then
        local step = floor((dy - top) / (R * 0.13))
        local half = R * 1.08 + step * R * 0.2
        if abs(dx) <= half then
            if abs(dx) < R * 0.2 then return colors.red end   -- the carpet
            local edge = (dy - top) % (R * 0.13) < R * 0.04
            return edge and colors.gray or colors.lightGray
        end
    end
    -- the floor and the sky
    if dy > R * 0.62 then return colors.red end
    return colors.lightBlue
end

-- a test chamber (Aperture): a wall of white panels with dark seams, a darker floor
local function apertureWall(x, y, cx, cy, R)
    local dy = (y - 0.5) - cy
    if dy > R * 1.14 then
        -- floor tiles, wider and darker
        local p = math.max(8, floor(R * 0.55))
        if (x % p == 0) or (floor(y - cy) % floor(p / 2) == 0) then return colors.gray end
        return colors.magenta
    end
    local p = math.max(6, floor(R * 0.36))
    if (floor(x - cx) % p == 0) or (floor(y - cy) % p == 0) then return colors.pink end
    return colors.brown
end

-- a holoprojector (Hologram): a flat emitter under the gate and a faint beam up to it
local function holoProjector(x, y, cx, cy, R)
    local dx, dy = (x - 0.5) - cx, (y - 0.5) - cy
    local ey = R * 1.22
    local ex, ez = dx / (R * 0.34), (dy - ey) / (R * 0.075)
    local e = ex * ex + ez * ez
    if e <= 1 then return e > 0.55 and colors.lightGray or colors.gray end
    if dy < ey and dy > -R * 0.15 then
        local half = (ey - dy) / (ey + R * 0.15) * R * 1.02
        if abs(dx) < half then
            local h = (x * 7 + y * 13) % 9
            if h == 0 or (abs(abs(dx) - half) < 1 and y % 2 == 0) then return colors.gray end
        end
    end
    return nil
end

-- a green toy baseplate under the gate (Brick), studded
local function baseplate(x, y, cx, cy, R)
    local dy = (y - 0.5) - cy
    if dy < R * 0.97 then return nil end
    if x % 4 == 1 and y % 3 == 2 then return colors.gray end
    return colors.lime
end

-- what is behind the gate: black, a starfield, or a style's own wall (nil = black)
function Ring.backdropAt(style, x, y, cx, cy, R)
    if style.stars then return Ring.starAt(x, y) end
    if style.backdrop == "infinity" then return infinityWall(x, y, cx, cy, R) end
    if style.backdrop == "cap" then return capScene(x, y, cx, cy, R) end
    if style.backdrop == "aperture" then return apertureWall(x, y, cx, cy, R) end
    if style.backdrop == "holo" then return holoProjector(x, y, cx, cy, R) end
    if style.backdrop == "baseplate" then return baseplate(x, y, cx, cy, R) end
    return nil
end

-- background colour of every gate pixel for styles with a backdrop (cached per style)
function Ring:background(style)
    self.bgs = self.bgs or {}
    if self.bgs[style.id] then return self.bgs[style.id] end
    local bg, w = {}, self.canvas.w
    local black = IDX[colors.black]
    for j, p in ipairs(self.pi) do
        local x, y = (p - 1) % w + 1, floor((p - 1) / w) + 1
        local c = Ring.backdropAt(style, x, y, self.cx, self.cy, self.R)
        bg[j] = c and IDX[c] or black
    end
    self.bgs[style.id] = bg
    return bg
end

-- zones of a supergate: separate segments with gaps, no symbols or chevrons
--   100 + k  segment body      200 + k  glowing seam      400 + k  segment edge
--   300 + b  gap before segment b (energy arcs jump across it)
function Ring:segmentZones(style)
    local zone = {}
    local n = style.segments or 40
    local segW = 360 / n
    local inner, horizonR = style.ring.track, style.ring.horizon
    local px = 1 / self.R
    local seamIn, seamOut = inner + (1 - inner) * 0.38, inner + (1 - inner) * 0.62
    for j = 1, #self.pi do
        local d, a = self.prn[j], self.pang[j]
        local z = Z_NONE
        if d <= horizonR then
            z = Z_HORIZON
        elseif d >= inner and d <= 1 then
            local sgm = a / segW
            local k = floor(sgm)
            local f = sgm - k
            -- the gap is about 1.5 pixels wide whatever the size, or wide gaps between
            -- the arms of a jumpgate
            local gap = style.armGap and style.armGap / 2 or math.max(0.06, 0.75 / (d * self.R * rad(segW)))
            if f < gap then
                z = 300 + k % n
            elseif f > 1 - gap then
                z = 300 + (k + 1) % n
            elseif d > 1 - 1.2 * px or d < inner + 1.0 * px or f < gap + 0.05 or f > 1 - gap - 0.05 then
                z = 400 + k % n
            elseif d > seamIn and d < seamOut then
                -- a jumpgate's arm has a row of separate lights along it
                if style.armLights and floor(rad(a) * d * self.R / 2.2) % 2 == 1 then
                    z = 100 + k % n
                else
                    z = 200 + k % n
                end
            else
                z = 100 + k % n
            end
        end
        zone[j] = z
    end
    return zone
end

-- zones of the SGC dialing computer's picture of the gate: lines on a dark screen
local Z_LINE, Z_DIM, Z_WTRACK, Z_GRID = 50, 51, 52, 53

-- chevron zone (10 + k housing, 20 + k light, 30 + k core) of a pixel, or nil
local function chevronZone(d, a, r0, r1, hwIn, hwOut, vShape)
    if d < r0 or d > r1 then return nil end
    local slot = floor(a / 40 + 0.5) % 9
    local diff = abs(a - slot * 40)
    if diff > 180 then diff = 360 - diff end
    local f = (d - r0) / (r1 - r0)
    local hw = hwIn + (hwOut - hwIn) * f
    if diff > hw then return nil end
    local k = POSITION_OF_ANGLE[slot]
    if vShape then
        local light = diff <= hw * 0.62 and f > 0.12 and f < 0.86
        local core = diff <= hw * 0.22 and f > 0.2 and f < 0.8
        return core and (30 + k) or light and (20 + k) or (10 + k)
    end
    return (diff <= hw * 0.45 and f > 0.2 and f < 0.8) and (30 + k) or (20 + k)
end

function Ring:wireZones(style)
    local zone = {}
    local R, w = self.R, self.canvas.w
    local ring = style.ring
    local trackR, rimR, horizonR = ring.track, ring.rim, ring.horizon
    local px = 1 / R
    local cw = style.chevronWidth
    for j = 1, #self.pi do
        local d, a = self.prn[j], self.pang[j]
        local z = Z_NONE
        if d <= horizonR - 1.2 * px then
            z = Z_HORIZON
            -- a crosshair and a circle at half the radius, like a sighting screen
            local p = self.pi[j]
            local x, y = (p - 1) % w + 1, floor((p - 1) / w) + 1
            local dx, dy = (x - 0.5) - self.cx, (y - 0.5) - self.cy
            if (abs(dx) < 0.5 or abs(dy) < 0.5) and d > 0.06 then z = Z_GRID end
            if abs(d - horizonR * 0.5) < 0.6 * px then z = Z_GRID end
        elseif d <= horizonR then
            z = Z_LINE
        elseif d > rimR - 1.0 * px and d <= rimR then
            z = Z_LINE
        elseif d > rimR and d < trackR - 1.0 * px then
            z = Z_WTRACK
        elseif d >= trackR - 1.0 * px and d <= trackR then
            z = Z_LINE
        elseif d > 1 - 1.2 * px and d <= 1 then
            z = Z_LINE
        elseif d > 0.95 - 0.8 * px and d <= 0.95 then
            z = Z_DIM
        elseif d > trackR and d <= 1 then
            -- short ticks across the stone between the chevrons
            local seam = (a + 20) % 40
            if rad(math.min(seam, 40 - seam)) * d * R < 0.55 then z = Z_DIM end
        end
        z = chevronZone(d, a, trackR - 0.05, 1.06, 2.2 * cw, 7.5 * cw, true) or z
        zone[j] = z
    end
    return zone
end

-- per pixel zone for a style (cached)
function Ring:zonesFor(style)
    local cached = self.zones[style.id]
    if cached then return cached end
    if style.shape == "wire" then
        self.zones[style.id] = self:wireZones(style)
        return self.zones[style.id]
    end
    if style.shape == "segments" then
        self.zones[style.id] = self:segmentZones(style)
        return self.zones[style.id]
    end
    local zone = {}
    local R = self.R
    local ring = style.ring
    local trackR, rimR, horizonR = ring.track, ring.rim, ring.horizon
    local px = 1 / R -- one pixel in radius units
    local cw = style.chevronWidth
    local ribGap = style.ribs and 360 / style.ribs or 40
    local r0, r1, hwIn, hwOut
    if style.shape == "light" then
        r0, r1, hwIn, hwOut = 0.86, 0.97, 2.4, 2.4
    elseif style.shape == "slim" then
        r0, r1, hwIn, hwOut = 0.83, 1.03, 1.4, 3.4
    else
        r0, r1, hwIn, hwOut = trackR - 0.05, 1.06, 2.2 * cw, 7.5 * cw
    end
    for j = 1, #self.pi do
        local d, a = self.prn[j], self.pang[j]
        local z = Z_NONE
        if d <= horizonR then
            z = Z_HORIZON
        elseif d <= rimR then
            z = Z_RIM
        elseif d <= trackR then
            z = style.track and Z_TRACK or Z_STONE
        elseif d <= 1 then
            z = Z_STONE
            -- shading: outer edge, inner edge and the seams between chevrons (none on a flat ring)
            if style.flat then
                z = Z_STONE
            elseif d > 1 - 1.2 * px or d < trackR + 1.0 * px then
                z = Z_SHADE
            else
                -- ribbed stone (Aunis) has a seam every few degrees, not only between chevrons
                local seam = (a + ribGap / 2) % ribGap
                if rad(math.min(seam, ribGap - seam)) * d * R < 0.55 then z = Z_SHADE end
            end
        end
        if z == Z_STONE and not style.track and style.shape == "light" and d > rimR + 0.05 and d < 0.84 then
            z = Z_BAND
        end
        -- yellow and black hazard stripes, slanted, round the outer edge (Black Mesa)
        if style.hazard and (z == Z_STONE or z == Z_SHADE) and d > 0.87 and d < 1 - 1.2 * px then
            local stripes = math.max(12, floor(2 * math.pi * R / 8))
            local q = a / 360 * stripes + d * R / 4
            z = (floor(q) % 2 == 0) and Z_HAZARD or Z_SHADE
        end
        -- toy bricks: two courses of bricks with staggered joints, studs along the rim (Brick)
        if style.bricks then
            local mid = (trackR + 1) / 2
            if z == Z_STONE then
                local course = d > mid and 1 or 0
                local s = rad(a) * d * R + course * 5.5
                if s % 11 < 1 or abs(d - mid) < 0.6 * px then z = Z_SHADE end
            elseif z == Z_NONE and d > 1 and d <= 1 + 2.2 * px then
                local s = rad(a) * R
                if s % 5 > 1.2 and s % 5 < 3.8 then z = Z_STUD end
            end
        end
        -- weathered stone: worn, darker specks; frozen stone: specks of ice, more on the outer edge
        if (style.weathered or style.frost) and (z == Z_STONE or z == Z_TRACK or z == Z_SHADE and d > trackR) then
            local p = self.pi[j]
            local x, y = (p - 1) % self.canvas.w + 1, floor((p - 1) / self.canvas.w) + 1
            local h = (x * 3571 + y * 2909 + (x * y) % 97) % 61
            if style.weathered and z ~= Z_SHADE and h < 6 then z = Z_SHADE end
            if style.frost then
                -- a less regular pattern than the wear, so the ice doesn't form streaks
                local n = x * 157 + y * 311
                if (n * n * 41 + n * 7) % 1009 < (d > 0.93 and 150 or 70) then z = Z_FROST end
            end
        end
        -- chevrons
        if style.shape == "dot" then
            -- round lights set into the stone, and a triangle at the top pointing in
            if d >= rimR and d <= 1 then
                local slot = floor(a / 40 + 0.5) % 9
                local diff = a - slot * 40
                if diff > 180 then diff = diff - 360 end
                local u = abs(rad(diff) * d * R)            -- across the ring, in pixels
                local v = abs(d - (rimR + 1) / 2) * R        -- along the radius, in pixels
                local r = (1 - rimR) * R * 0.36
                local k = POSITION_OF_ANGLE[slot]
                if slot == 0 then
                    local depth = (1 - d) / (1 - rimR)       -- 0 at the outer edge, 1 at the rim
                    if depth <= 0.8 and u <= r * 1.35 * (1 - depth / 0.8) + 0.5 then z = 20 + k end
                elseif u <= r and v <= r and u + v <= r * 1.42 then
                    z = 20 + k
                end
            end
        elseif d >= r0 and d <= r1 then
            local slot = floor(a / 40 + 0.5) % 9
            local diff = abs(a - slot * 40)
            if diff > 180 then diff = 360 - diff end
            local f = (d - r0) / (r1 - r0)
            local hw = hwIn + (hwOut - hwIn) * f
            if diff <= hw then
                local k = POSITION_OF_ANGLE[slot]
                if style.shape == "v" then
                    -- housing with a V shaped light inside
                    local light = diff <= hw * 0.62 and f > 0.12 and f < 0.86
                    local core = diff <= hw * 0.22 and f > 0.2 and f < 0.8
                    z = core and (30 + k) or light and (20 + k) or (10 + k)
                else
                    z = (diff <= hw * 0.45 and f > 0.2 and f < 0.8) and (30 + k) or (20 + k)
                end
            end
        end
        zone[j] = z
    end
    self.zones[style.id] = zone
    return zone
end

local function horizonSwirl(h, a, t)
    local ar = rad(a)
    -- rings of light rolling outwards, bent by two slow waves around the gate
    local bend = 1.3 * h * sin(ar * 2 + t * 0.6) + 0.7 * h * h * sin(ar * 5 - t * 0.9)
    return 0.24 + 0.46 * (1 - h) ^ 1.4 + 0.17 * sin(h * 15 - t * 3 + bend)
end

-- a deep blue pool flecked with white specks that drift outwards (LanteaCraft, JSG).
-- rpx: the horizon's radius in pixels, so a speck stays about two pixels across.
-- glow: a bright core, like JSG's wormhole
local function speckleColor(h, a, t, rpx, glow, boost)
    local core = glow and (0.15 + boost * 0.35) or boost * 0.3
    if h < core then return IDX[colors.white] end
    if h < core * 1.8 then return IDX[colors.lightBlue] end
    if h > 0.93 then return IDX[colors.cyan] end
    -- cells about 2 pixels square on rings that roll out from the middle
    local band = h * rpx / 2 - t * 1.6
    local ring = floor(band)
    -- the same number of cells all the way round each ring
    local hc = (ring + 0.5 + t * 1.6) * 2 / rpx
    local slots = math.max(6, floor(2 * math.pi * hc * rpx / 2.2))
    local cell = floor((a / 360 + (ring % 89) * 0.618) * slots) % slots
    local v = abs(sin(ring * 12.9898 + cell * 78.233)) * 43758.5453
    local n = floor((v - floor(v)) * 997)
    if n < 25 then return IDX[colors.white] end
    if n < 110 then return IDX[colors.lightBlue] end
    if glow and h < core * 2.8 and n < 520 then return IDX[colors.cyan] end
    return IDX[colors.blue]
end

local function swirlColor(v)
    if v < 0.36 then return IDX[colors.blue] end
    if v < 0.56 then return IDX[colors.cyan] end
    if v < 0.8 then return IDX[colors.lightBlue] end
    return IDX[colors.white]
end

-- a jumpgate's vortex (Babylon 5): three spiral arms round a bright eye. It swirls in,
-- yellow, when this gate opens it, and out, blue, when something comes through
local function vortexColor(h, a, t, incoming)
    if h < 0.07 then return IDX[colors.white] end
    local dir = incoming and -1 or 1
    local q = a / 360 * 3 + math.log(h) * 1.4 + dir * t * 0.8
    local v = (0.5 + 0.5 * sin(q * 2 * math.pi)) * 0.6 + (1 - h) ^ 1.6 * 0.55
    if incoming then return swirlColor(v) end
    if v < 0.36 then return IDX[colors.magenta] end
    if v < 0.56 then return IDX[colors.brown] end
    if v < 0.8 then return IDX[colors.pink] end
    return IDX[colors.white]
end

-- a portal (Aperture): a glowing rim, blue going out and orange coming in, and the
-- panels of the chamber on the other side seen through it
local function portalColor(h, a, t, incoming, x, y, rpx)
    local s = 0.025 * sin(rad(a) * 9 + t * 5)
    if h > 0.9 + s then return IDX[incoming and colors.yellow or colors.lightBlue] end
    if h > 0.8 + s then return IDX[incoming and colors.orange or colors.cyan] end
    local p = math.max(5, floor(rpx * 0.42))
    if (x + floor(p / 2)) % p == 0 or y % p == 0 then return IDX[colors.gray] end
    return IDX[colors.blue]
end

-- a border-world portal (Black Mesa): a green swirl with bolts of lightning across it
local function xenBolt(h, a, t, rpx)
    local frame = floor(t * 6)
    if frame % 3 == 2 or h < 0.12 then return false end
    for b = 1, 3 do
        local seed = frame * 7 + b * 13
        local base = (seed * 137.508) % 360
        local jag = base + 16 * sin(h * 9 + seed) + 7 * sin(h * 23 + seed * 3)
        local diff = abs((a - jag + 180) % 360 - 180)
        if rad(diff) * h * rpx < 1.2 then return true end
    end
    return false
end

-- the gate as the SGC's dialing computer draws it: circles and ticks, the symbol
-- track turning with the ring, chevrons that fill in as they lock, rippling lines
-- for the wormhole and a line drawing of the iris
function Ring:drawWire(style, view)
    local zone = self:zonesFor(style)
    local px = self.canvas.px
    local pi, prn, pang = self.pi, self.prn, self.pang
    local t = view.t or 0
    local symbols = view.symbols or 39
    local segW = 360 / symbols
    local rot = view.rotation or 0
    local glyphs = view.glyphs or {}
    local ring = style.ring
    local horizonR, trackR, rimR = ring.horizon, ring.track, ring.rim
    local R = self.R
    local total, lit = view.total or 7, view.lit or 0
    local chevOn = {}
    for i = 1, math.min(lit, total) do chevOn[Ring.position(i, total)] = true end

    local BLACK, LINE, DIM = IDX[colors.black], IDX[colors.lightGray], IDX[colors.gray]
    local OFF, ON, CORE = IDX[colors.magenta], IDX[colors.orange], IDX[colors.yellow]
    local LITGLYPH = IDX[colors.orange]
    local IRIS_LINE, IRIS_FILL = IDX[colors.purple], IDX[colors.green]
    local WHITE, LIGHT, MID, DEEP = IDX[colors.white], IDX[colors.lightBlue], IDX[colors.cyan], IDX[colors.blue]

    local mode, age = nil, 0
    if view.openedAt then
        age = t - view.openedAt
        mode = age < 1.6 and "kawoosh" or "open"
    elseif view.closingAt and t - view.closingAt < 0.8 then
        mode, age = "closing", t - view.closingAt
    end
    local irisAperture = view.iris and (1 - view.iris / 100) * horizonR or nil
    local chase = view.chase and floor(((view.chase - rot) % 360) / segW + 0.5) % symbols
    local bandIn, bandOut = rimR + (trackR - rimR) * 0.3, trackR - (trackR - rimR) * 0.3
    -- a hologram: scan lines, and a brighter line sweeping down through it
    local holo, w = style.holo, self.canvas.w
    local sweep = holo and (t * 14) % (self.R * 3) or 0
    local BG = style.backdrop and self:background(style) or nil

    for j = 1, #pi do
        local z = zone[j]
        local c = BLACK
        if z == Z_NONE then
            if BG then c = BG[j] end
        elseif z == Z_LINE then
            c = LINE
        elseif z == Z_DIM then
            c = DIM
        elseif z == Z_WTRACK then
            local d = prn[j]
            local s = ((pang[j] - rot) % 360) / segW + 0.5
            local seg = floor(s)
            local f = s - seg
            seg = seg % symbols
            -- one colour per cell besides black keeps the teletext characters clean:
            -- dim spokes between the symbols, a bright mark on a lit symbol
            local edge = 0.5 / (d * R * rad(segW))
            if glyphs[seg] or chase == seg then
                if d > bandIn and d < bandOut and f > 0.3 and f < 0.7 then c = LITGLYPH end
            elseif f < edge or f > 1 - edge then
                c = DIM
            end
        elseif z == Z_HORIZON or z == Z_GRID then
            local d = prn[j]
            local h = d / horizonR
            if irisAperture and d >= irisAperture then
                -- the blades as lines on a dark disc
                local q = pang[j] / 360 * 20 + h * 2.4
                c = (q - floor(q) < 0.12) and IRIS_LINE or IRIS_FILL
            elseif mode == "kawoosh" and age < 0.55 then
                local burst = age / 0.55 * 1.2
                if h < burst * 0.55 then c = WHITE elseif h < burst * 0.85 then c = LIGHT elseif h < burst then c = MID end
            elseif mode and not (mode == "closing" and h > 1 - age / 0.8) then
                -- rings of light running out from the middle
                local q = h * 5 - t * 0.9 + 0.15 * sin(rad(pang[j]) * 3 + t)
                local f = q - floor(q)
                if h < 0.07 then c = WHITE
                elseif f < 0.16 then c = LIGHT
                elseif f < 0.3 then c = MID
                else c = DEEP end
                if mode == "kawoosh" and h < 1 - (age - 0.55) / 1.05 * 0.6 and f >= 0.3 then c = MID end
            elseif z == Z_GRID then
                c = DIM
            end
        elseif z >= 10 and z < 40 then
            local k, kind = z % 10, floor(z / 10)
            local on = chevOn[k]
            if kind == 1 then c = on and ON or DIM
            elseif kind == 2 then c = on and ON or BLACK
            else c = on and CORE or OFF end
        end
        if holo and c ~= BLACK and z ~= Z_NONE then
            local y = floor((pi[j] - 1) / w) + 1
            local row = (y - self.cy + self.R * 1.5) % (self.R * 3)
            if abs(row - sweep) < 1 then c = WHITE
            elseif y % 3 == 0 then c = (c == LINE or c == ON or c == CORE or c == WHITE or c == LIGHT) and DIM or BLACK end
        end
        px[pi[j]] = c
    end
end

function Ring:draw(style, view)
    if style.shape == "wire" then return self:drawWire(style, view) end
    local zone = self:zonesFor(style)
    local px = self.canvas.px
    local pi, prn, pang = self.pi, self.prn, self.pang
    local t = view.t or 0
    local symbols = view.symbols or 39
    local segW = 360 / symbols
    local rot = view.rotation or 0
    local glyphs = view.glyphs or {}
    local horizonR = style.ring.horizon
    local trackR, rimR = style.ring.track, style.ring.rim
    local R = self.R
    local total = view.total or 7
    local lit = view.lit or 0

    -- chevron colours by position
    local chevOn = {}
    for i = 1, math.min(lit, total) do
        chevOn[Ring.position(i, total)] = IDX[S.chevronColor(style, i, total)]
    end
    local OFF, HOUSING, CORE = IDX[colors.magenta], IDX[style.housing or colors.gray], IDX[colors.yellow]
    local STONE, SHADE, TRACK, GLYPH, LITGLYPH, RIM = IDX[colors.lightGray], IDX[colors.gray], IDX[colors.brown], IDX[colors.pink], IDX[colors.orange], IDX[colors.gray]
    local BLACK = IDX[colors.black]
    local IRIS_DARK, IRIS_LIGHT = IDX[colors.purple], IDX[colors.green]

    -- horizon mode
    local mode, age = nil, 0
    if view.openedAt then
        age = t - view.openedAt
        mode = age < 1.6 and "kawoosh" or "open"
    elseif view.closingAt and t - view.closingAt < 0.8 then
        mode, age = "closing", t - view.closingAt
    end
    local irisAperture = view.iris and (1 - view.iris / 100) * horizonR or nil
    local chase = view.chase and floor(((view.chase - rot) % 360) / segW + 0.5) % symbols
    local BG = (style.stars or style.backdrop) and self:background(style) or nil

    -- supergate segments: they light one after another as the gate dials
    local segLit, arcs = {}, false
    if style.shape == "segments" then
        local n = style.segments or 40
        local count = (view.openedAt or (total > 0 and lit >= total)) and n or floor(n * lit / math.max(total, 1))
        for k = 0, count - 1 do segLit[k] = true end
        if view.chase and count < n and floor(t * 6) % 2 == 0 then segLit[count] = true end
        -- energy arcs while it dials and as the wormhole forms
        arcs = not style.noArcs and count > 0 and (not view.openedAt or t - view.openedAt < 1.6)
    end
    local LIT, HOT, ARC, WHITE = IDX[colors.orange], IDX[colors.yellow], IDX[colors.lightBlue], IDX[colors.white]
    if style.rays then self:drawRays(view, t) end

    for j = 1, #pi do
        local z = zone[j]
        local c
        if z >= 100 then
            local kind, k = floor(z / 100), z % 100
            if kind == 3 then
                local n = style.segments or 40
                if arcs and segLit[(k - 1) % n] and segLit[k] then
                    local flicker = (k * 13 + floor(t * 14) + floor(prn[j] * R)) % 5
                    c = flicker == 0 and WHITE or flicker < 3 and ARC or (BG and BG[j] or BLACK)
                else
                    c = BG and BG[j] or BLACK
                end
            elseif kind == 4 then
                -- a jumpgate's arm: its edge glows when the arm is lit
                c = (style.armLights and segLit[k]) and LIT or SHADE
            elseif kind == 2 then
                c = segLit[k] and HOT or SHADE
            else
                c = (segLit[k] and not style.armLights) and LIT or STONE
            end
        elseif z == Z_NONE then
            c = BG and BG[j] or nil
        elseif z == Z_STONE then
            c = STONE
        elseif z == Z_FROST then
            c = IDX[colors.white]
        elseif z == Z_HAZARD then
            c = CORE
        elseif z == Z_STUD then
            c = STONE
        elseif z == Z_SHADE or z == Z_RIM then
            c = SHADE
        elseif z == Z_TRACK or z == Z_BAND then
            local d = prn[j]
            local s = ((pang[j] - rot) % 360) / segW + 0.5
            local seg = floor(s)
            local f = s - seg
            seg = seg % symbols
            local band = z == Z_TRACK and (d > rimR + (trackR - rimR) * 0.28 and d < trackR - (trackR - rimR) * 0.22)
                or (z == Z_BAND and d > rimR + 0.03 and d < 0.82)
            if z == Z_TRACK and (f < 0.5 / (d * R * rad(segW)) * 1.0 or f > 1 - 0.5 / (d * R * rad(segW))) then
                c = SHADE
            elseif band and f > 0.32 and f < 0.68 then
                c = (style.glyphLight and (glyphs[seg] or chase == seg)) and LITGLYPH or GLYPH
            else
                c = z == Z_TRACK and TRACK or STONE
            end
        elseif z == Z_HORIZON then
            local d = prn[j]
            if irisAperture and d >= irisAperture then
                local q = pang[j] / 360 * 20 + (d / horizonR) * 2.4
                local f = q - floor(q)
                c = (f < 0.14) and IRIS_DARK or IRIS_LIGHT
                if d > horizonR - 1.2 / R then c = IRIS_DARK end
            elseif mode then
                local h = d / horizonR
                local a = pang[j]
                if style.horizon == "portal" and mode == "kawoosh" and age < 0.55 then
                    -- a portal opens from the middle, rim first
                    local edge = age / 0.55
                    if h < edge - 0.12 then
                        local p = pi[j]
                        c = portalColor(h / math.max(edge, 0.01), a, t, view.incoming, (p - 1) % self.canvas.w + 1, floor((p - 1) / self.canvas.w) + 1, horizonR * R)
                    elseif h < edge then
                        c = IDX[view.incoming and colors.yellow or colors.lightBlue]
                    else
                        c = BG and BG[j] or BLACK
                    end
                elseif mode == "kawoosh" and age < 0.55 then
                    local burst = age / 0.55 * 1.2
                    if h < burst * 0.55 then c = IDX[colors.white]
                    elseif h < burst * 0.85 then c = IDX[colors.lightBlue]
                    elseif h < burst then c = IDX[colors.cyan]
                    else c = BG and BG[j] or BLACK end
                elseif mode == "closing" and h > 1 - age / 0.8 then
                    c = BG and BG[j] or BLACK
                elseif style.horizon == "speckle" then
                    local boost = 0
                    if mode == "kawoosh" then boost = math.max(0, 1 - (age - 0.55) / 1.05) end
                    c = speckleColor(h, a, t, horizonR * R, style.glow, boost)
                elseif style.horizon == "portal" then
                    local p = pi[j]
                    c = portalColor(h, a, t, view.incoming, (p - 1) % self.canvas.w + 1, floor((p - 1) / self.canvas.w) + 1, horizonR * R)
                elseif style.horizon == "vortex" then
                    c = vortexColor(h, a, t, view.incoming)
                elseif style.horizon == "xen" then
                    if xenBolt(h, a, t, horizonR * R) then
                        c = IDX[colors.white]
                    else
                        local v = horizonSwirl(h, a, t)
                        if mode == "kawoosh" then v = v + (1 - (age - 0.55) / 1.05) * 0.45 end
                        c = swirlColor(v)
                    end
                elseif style.horizon == "blocky" then
                    -- the swirl in chunky blocks laid like bricks, 4 x 2 pixels each
                    local p, cw = pi[j], self.canvas.w
                    local x, y = (p - 1) % cw + 1, floor((p - 1) / cw) + 1
                    local by = floor((y - 1) / 2)
                    local shift = (by % 2) * 2
                    local bx = floor((x - 1 + shift) / 4) * 4 + 2 - shift
                    local dx, dy = (bx + 0.5) - self.cx, (by * 2 + 1) - self.cy
                    local bd = sqrt(dx * dx + dy * dy) / R / horizonR
                    local v = horizonSwirl(math.min(bd, 1), math.deg(atan2(dx, -dy)) % 360, t)
                    if mode == "kawoosh" then v = v + (1 - (age - 0.55) / 1.05) * 0.45 end
                    c = swirlColor(v)
                elseif style.horizon == "spiral" then
                    -- a cartoon whirlpool: ink lines curling into the middle
                    local q = a / 360 * 16 + h * 2.2 - t * 0.25
                    local f = q - floor(q)
                    if f < 0.07 and h > 0.14 then c = IDX[colors.blue]
                    elseif h < 0.35 then c = IDX[colors.white]
                    elseif h < 0.8 then c = IDX[colors.lightBlue]
                    else c = IDX[colors.cyan] end
                else
                    local v = horizonSwirl(h, a, t)
                    if mode == "kawoosh" then v = v + (1 - (age - 0.55) / 1.05) * 0.45 end
                    if mode == "closing" then v = v + 0.2 end
                    c = swirlColor(v)
                end
            else
                c = BG and BG[j] or BLACK
            end
        elseif z >= 10 then
            local k = z % 10
            local kind = floor(z / 10)
            local on = chevOn[k]
            if kind == 1 then
                c = HOUSING
            elseif kind == 2 then
                c = on or OFF
            else
                c = on and CORE or OFF
            end
        end
        if c then px[pi[j]] = c end
    end
end

-- a small gate icon for cards: ring, nine chevron dots and a coloured horizon
function Ring.icon(canvas, cx, cy, r, ringColor, horizonColor, chevronColor)
    local px, w = canvas.px, canvas.w
    local rc, hc, cc = IDX[ringColor], horizonColor and IDX[horizonColor], IDX[chevronColor or ringColor]
    for y = math.max(1, floor(cy - r - 1)), math.min(canvas.h, floor(cy + r + 1)) do
        for x = math.max(1, floor(cx - r - 1)), math.min(canvas.w, floor(cx + r + 1)) do
            local dx, dy = (x - 0.5) - cx, (y - 0.5) - cy
            local d = sqrt(dx * dx + dy * dy)
            local c
            if d <= r + 0.2 and d >= r * 0.66 then
                c = rc
                local a = math.deg(atan2(dx, -dy)) % 360
                local slot = floor(a / 40 + 0.5) % 9
                local diff = abs(a - slot * 40)
                if diff > 180 then diff = 360 - diff end
                if d >= r * 0.8 and rad(diff) * d < 0.75 then c = cc end
            elseif d < r * 0.66 and hc then
                c = hc
            end
            if c then px[(y - 1) * w + x] = c end
        end
    end
end

return Ring
