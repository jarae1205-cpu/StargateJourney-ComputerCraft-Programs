--
-- sgc.styles - how each gate looks
--
-- A style recolours the 16 palette slots of the screen it is drawn on, so a
-- monitor can show a stone grey Milky Way ring, a slate Pegasus ring or a dark
-- Universe ring. Every style keeps the same meaning for each slot:
--
--   black      background             white      bright text, brightest horizon
--   lightGray  ring stone, dim text   gray       ring shadow, lines
--   brown      symbol track           pink       symbols (glyphs)
--   magenta    chevron off            orange     chevron lit, accent colour
--   yellow     chevron glow, flash    red        alarm
--   lime       ok                     green      iris (light)
--   purple     iris (dark)            blue/cyan/lightBlue  event horizon, deep to light
--

local S = {}

-- CC: Tweaked default palette
S.DEFAULT = {
    [colors.white] = 0xF0F0F0, [colors.orange] = 0xF2B233, [colors.magenta] = 0xE57FD8, [colors.lightBlue] = 0x99B2F2,
    [colors.yellow] = 0xDEDE6C, [colors.lime] = 0x7FCC19, [colors.pink] = 0xF2B2CC, [colors.gray] = 0x4C4C4C,
    [colors.lightGray] = 0x999999, [colors.cyan] = 0x4C99B2, [colors.purple] = 0xB266E5, [colors.blue] = 0x3366CC,
    [colors.brown] = 0x7F664C, [colors.green] = 0x57A64E, [colors.red] = 0xCC4C4C, [colors.black] = 0x111111,
}

local BASE = {
    [colors.black] = 0x07090D, [colors.white] = 0xF2F6FF, [colors.red] = 0xE0301E, [colors.lime] = 0x6FD34A,
    [colors.green] = 0xA9AEB6, [colors.purple] = 0x5C6068,
    [colors.blue] = 0x0B3C9E, [colors.cyan] = 0x1E73E8, [colors.lightBlue] = 0x7DB8FF,
    [colors.lightGray] = 0x8C9099, [colors.gray] = 0x44484F, [colors.brown] = 0x666A72, [colors.pink] = 0xB7BCC5,
    [colors.magenta] = 0x5E3420, [colors.orange] = 0xFF6A1F, [colors.yellow] = 0xFFC05A,
}

local function palette(over)
    local p = {}
    for k, v in pairs(BASE) do p[k] = v end
    for k, v in pairs(over or {}) do p[k] = v end
    return p
end

-- ring = radii as a fraction of the outer radius:
--   track  outer edge of the symbol track (inner ring)
--   rim    inner edge of the stone
--   horizon  edge of the event horizon
S.LIST = {
    {
        id = "milky_way", room = "GATE ROOM", name = "Milky Way", series = "Stargate Journey",
        shape = "v", track = true,
        palette = palette({ [colors.orange] = 0xFF8A26, [colors.yellow] = 0xFFD27A }),
    },
    {
        id = "sg1", room = "STARGATE COMMAND", name = "SG-1", series = "Stargate SG-1", place = "Stargate Command",
        shape = "v", track = true,
        palette = palette({ [colors.orange] = 0xFF4E1A, [colors.yellow] = 0xFFB050, [colors.magenta] = 0x5A2A1A }),
    },
    {
        -- the SGC's dialing computer: the gate drawn in teal lines on a dark screen,
        -- each symbol shown big over the gate as it is encoded, then filed in its
        -- numbered box beside it. Pick it with STYLE; any gate can use it
        id = "sgc_computer", room = "STARGATE COMMAND", name = "SGC Computer", series = "Stargate SG-1", place = "Stargate Command",
        shape = "wire", track = true, computer = true,
        palette = palette({
            [colors.black] = 0x020A0A, [colors.white] = 0xDFFFF8,
            [colors.lightGray] = 0x36B3A6, [colors.gray] = 0x0F4A45, [colors.brown] = 0x0A2E2B, [colors.pink] = 0x2C8C83,
            [colors.magenta] = 0x0D3B37, [colors.orange] = 0x5CF5DC, [colors.yellow] = 0xE0FFF8,
            [colors.blue] = 0x06303E, [colors.cyan] = 0x1B8FAE, [colors.lightBlue] = 0x8CE6FF,
            [colors.green] = 0x0B2C2A, [colors.purple] = 0x45D6C4,
            [colors.red] = 0xFF4B3A, [colors.lime] = 0x8CFF9E,
        }),
    },
    {
        id = "movie", room = "STARGATE COMMAND", name = "Movie", series = "Stargate (1994)", place = "Giza, Earth",
        shape = "v", track = true, chevronWidth = 1.3,
        palette = palette({
            [colors.lightGray] = 0xA69A86, [colors.gray] = 0x5E554A, [colors.brown] = 0x7C7266, [colors.pink] = 0xCDC3B2,
            [colors.magenta] = 0x6A4A2A, [colors.orange] = 0xFFA235, [colors.yellow] = 0xFFE08A,
            [colors.blue] = 0x0D4B9A, [colors.cyan] = 0x2A8BE0, [colors.lightBlue] = 0x9CCBFF,
        }),
    },
    {
        -- the Giza gate in 1939 (Stargate Origins): weathered, dusty stone, amber
        -- lamp-lit chevrons and a faded, film-toned horizon
        id = "origins", room = "GIZA, 1939", name = "Origins", series = "Stargate Origins", place = "Giza, Egypt",
        shape = "v", track = true, chevronWidth = 1.15, weathered = true,
        palette = palette({
            [colors.black] = 0x0D0A07, [colors.white] = 0xF2E8D5,
            [colors.lightGray] = 0x8F826F, [colors.gray] = 0x483E33, [colors.brown] = 0x6B5F50, [colors.pink] = 0xBBAD93,
            [colors.magenta] = 0x4D3925, [colors.orange] = 0xE8963A, [colors.yellow] = 0xFFD89C,
            [colors.blue] = 0x1E3D63, [colors.cyan] = 0x40739B, [colors.lightBlue] = 0xA2C2D3,
            [colors.green] = 0xA59A86, [colors.purple] = 0x5B5144,
        }),
    },
    {
        -- Stargate: Continuum (2008): the gate found frozen in the Arctic ice of the
        -- altered timeline: frosted blue-grey stone flecked with ice, icy horizon
        id = "continuum", room = "CONTINUUM", name = "Continuum", series = "Stargate: Continuum", place = "Arctic",
        shape = "v", track = true, frost = true,
        palette = palette({
            [colors.black] = 0x050A11, [colors.white] = 0xEEF6FF,
            [colors.lightGray] = 0x9FAFBF, [colors.gray] = 0x46535F, [colors.brown] = 0x77858F, [colors.pink] = 0xCFDDE8,
            [colors.magenta] = 0x584640, [colors.orange] = 0xFF7A33, [colors.yellow] = 0xFFD7A8,
            [colors.blue] = 0x0E3C8A, [colors.cyan] = 0x2C86D9, [colors.lightBlue] = 0xA8DCFF,
            [colors.green] = 0xB7C4D0, [colors.purple] = 0x56636F,
        }),
    },
    {
        -- Stargate: The Ark of Truth (2008): an Ancient gate in aged gold; the wormhole
        -- is a pool of the Ark's golden light that shines out in rays around the ring
        id = "ark", room = "ARK OF TRUTH", name = "Ark of Truth", series = "Stargate: The Ark of Truth",
        shape = "v", track = true, rays = true,
        palette = palette({
            [colors.black] = 0x0B0803, [colors.white] = 0xFFF8E6,
            [colors.lightGray] = 0xB08D4F, [colors.gray] = 0x56401F, [colors.brown] = 0x8A6B38, [colors.pink] = 0xE9CF8C,
            [colors.magenta] = 0x5C3D1A, [colors.orange] = 0xFFC94D, [colors.yellow] = 0xFFF4CF,
            [colors.blue] = 0x7A4A0E, [colors.cyan] = 0xD08A1E, [colors.lightBlue] = 0xFFD36B,
            [colors.green] = 0xC9A764, [colors.purple] = 0x6E5328,
        }),
    },
    {
        id = "pegasus", room = "GATE ROOM", name = "Pegasus", series = "Stargate Journey",
        shape = "v", track = true, glyphLight = true,
        palette = palette({
            [colors.lightGray] = 0x56637A, [colors.gray] = 0x2A3342, [colors.brown] = 0x394557, [colors.pink] = 0x5C86B0,
            [colors.magenta] = 0x203A57, [colors.orange] = 0x38C8FF, [colors.yellow] = 0xCFF4FF,
            [colors.blue] = 0x0A2F86, [colors.cyan] = 0x1666E0, [colors.lightBlue] = 0x6FB0FF,
            [colors.green] = 0x8E9AAE, [colors.purple] = 0x46526A,
        }),
    },
    {
        id = "atlantis", room = "ATLANTIS GATE ROOM", name = "Atlantis", series = "Stargate Atlantis", place = "Lantea, Pegasus",
        shape = "v", track = true, glyphLight = true,
        palette = palette({
            [colors.lightGray] = 0x4F6276, [colors.gray] = 0x243140, [colors.brown] = 0x334457, [colors.pink] = 0x4E9CC0,
            [colors.magenta] = 0x1A3D52, [colors.orange] = 0x2FE3FF, [colors.yellow] = 0xD8FBFF,
            [colors.blue] = 0x08308E, [colors.cyan] = 0x146CE8, [colors.lightBlue] = 0x68BCFF,
            [colors.green] = 0x8A9DB2, [colors.purple] = 0x40546C,
        }),
    },
    {
        id = "universe", room = "DESTINY GATE ROOM", name = "Universe", series = "Stargate Universe", place = "Destiny",
        shape = "light", track = false, glyphLight = true, ring = { track = 0.74, rim = 0.74, horizon = 0.70 },
        palette = palette({
            [colors.lightGray] = 0x585B62, [colors.gray] = 0x2B2D32, [colors.brown] = 0x44474D, [colors.pink] = 0x8C9199,
            [colors.magenta] = 0x34363B, [colors.orange] = 0xF4F7FF, [colors.yellow] = 0xFFFFFF,
            [colors.blue] = 0x102A6A, [colors.cyan] = 0x2A5FC8, [colors.lightBlue] = 0x86AEF0,
        }),
    },
    {
        id = "tollan", room = "TOLLAN GATE", name = "Tollan", series = "Stargate SG-1", place = "Tollana",
        shape = "slim", track = false, ring = { track = 0.88, rim = 0.88, horizon = 0.84 },
        palette = palette({
            [colors.lightGray] = 0xD5DAE1, [colors.gray] = 0x8E959E, [colors.brown] = 0xC0C6CE, [colors.pink] = 0xE6EAF0,
            [colors.magenta] = 0x7D8C9C, [colors.orange] = 0x8FD6FF, [colors.yellow] = 0xE6F8FF,
        }),
    },
    {
        id = "classic", room = "GATE ROOM", name = "Classic", series = "Stargate Journey",
        shape = "v", track = true, chevronWidth = 1.4,
        palette = palette({
            [colors.lightGray] = 0x8A7356, [colors.gray] = 0x4E4031, [colors.brown] = 0x6E5B44, [colors.pink] = 0xB49E7C,
            [colors.magenta] = 0x5A3A22, [colors.orange] = 0xFF7B22, [colors.yellow] = 0xFFD27A,
        }),
    },
    {
        -- the animated series: a cartoon gate with black ink outlines, dark claw
        -- chevrons that light lime-yellow, a white-blue whirlpool drawn with ink
        -- lines, in front of a brown wall with lime light bars around the gate
        id = "infinity", room = "STARGATE INFINITY", name = "Infinity", series = "Stargate Infinity",
        shape = "v", track = true, horizon = "spiral", chevronWidth = 1.2, backdrop = "infinity",
        palette = palette({
            [colors.black] = 0x45331F, [colors.white] = 0xF4F8FC,
            [colors.lightGray] = 0xB4C0D2, [colors.gray] = 0x14161C, [colors.brown] = 0x9AA7BB, [colors.pink] = 0x3A4252,
            [colors.magenta] = 0x2E3440, [colors.orange] = 0xD6F23C, [colors.yellow] = 0xF7FFB0,
            [colors.blue] = 0x1A1E26, [colors.cyan] = 0xB7D3EE, [colors.lightBlue] = 0xD9E9F7,
            [colors.green] = 0xC2CCDA, [colors.purple] = 0x2A303A,
        }),
    },
    {
        -- a ring of separate segments in space: no symbols, no chevrons; the segments
        -- light one after another as it dials and energy arcs between them
        id = "ori", room = "ORI SUPERGATE", name = "Ori Supergate", series = "Stargate SG-1 / The Ark of Truth",
        shape = "segments", segments = 40, track = false, stars = true,
        ring = { track = 0.84, rim = 0.84, horizon = 0.82 },
        palette = palette({
            [colors.black] = 0x03040A, [colors.lightGray] = 0x5C5866, [colors.gray] = 0x24222B,
            [colors.orange] = 0xFFB347, [colors.yellow] = 0xFFF2CC,
            [colors.blue] = 0x0A2A78, [colors.cyan] = 0x2466D8, [colors.lightBlue] = 0x9CD8FF,
        }),
    },
    {
        id = "hybrid", room = "GATE ROOM", name = "Legacy Hybrid", series = "Stargate Journey",
        shape = "v", track = true,
        -- amber, red and purple chevron pairs with a blue master chevron
        lit = { colors.orange, colors.red, colors.purple, colors.purple, colors.red, colors.orange, colors.yellow, colors.yellow },
        master = colors.lightBlue,
        palette = palette({ [colors.orange] = 0xFFB020, [colors.red] = 0xFF3B30, [colors.purple] = 0xB45CFF,
                            [colors.yellow] = 0xFFE6A0, [colors.magenta] = 0x3E2A3A }),
    },
    {
        -- Chevron Seven's Stargate Network gate: dark steel-blue, a ring of letters, blue chevrons
        id = "network", room = "GATE ROOM", name = "Stargate Network", series = "Chevron Seven",
        shape = "v", track = true,
        palette = palette({
            [colors.lightGray] = 0x4A5466, [colors.gray] = 0x242A36, [colors.brown] = 0x2E3440, [colors.pink] = 0xCCE0FF,
            [colors.magenta] = 0x24344C, [colors.orange] = 0x52B4FF, [colors.yellow] = 0xD2ECFF,
            [colors.green] = 0x8E9AAE, [colors.purple] = 0x46526A,
        }),
    },
    {
        -- the Carter Addon Pack for Garry's Mod: the gate on a stepped stone pedestal with a
        -- red carpet up to it, the big round orange DHD in front, under an open sky
        id = "cap", room = "GATE ROOM", name = "Carter Addon Pack", series = "Garry's Mod",
        shape = "v", track = true, backdrop = "cap", gateScale = 0.72, gateLift = 0.16,
        palette = palette({
            [colors.red] = 0x8E2A20, [colors.lightBlue] = 0xA9C8F0, [colors.cyan] = 0x3FB6E6,
            [colors.orange] = 0xE8762A, [colors.yellow] = 0xF6BE48,
            [colors.lightGray] = 0x8A8D93, [colors.gray] = 0x55585E,
        }),
    },
    {
        id = "sgcraft", room = "GATE ROOM", name = "SGCraft", series = "Greg's SGCraft",
        shape = "v", track = true,
        palette = palette({ [colors.orange] = 0xFF5A20, [colors.lightGray] = 0x8E8E8E, [colors.gray] = 0x474747,
                            [colors.brown] = 0x6A6A6A, [colors.pink] = 0xB8B8B8 }),
    },
    {
        -- Just Stargate Mod (1.20.1): smooth grey stone, orange chevrons, and a wormhole
        -- of deep blue flecked with white around a bright core. JSG's Milky Way gates use it
        id = "jsg", room = "GATE ROOM", name = "JSG", series = "Just Stargate Mod",
        shape = "v", track = true, horizon = "speckle", glow = true,
        palette = palette({
            [colors.lightGray] = 0x8C8B87, [colors.gray] = 0x4B4A47, [colors.brown] = 0x6F6D68, [colors.pink] = 0xB5B2AA,
            [colors.magenta] = 0x5A2E16, [colors.orange] = 0xFF7A1A, [colors.yellow] = 0xFFD58A,
            [colors.blue] = 0x0A2A7A, [colors.cyan] = 0x2C6CDE, [colors.lightBlue] = 0x9CCBFF,
        }),
    },
    {
        -- Aunis, the 1.12.2 mod JSG grew out of: a dark ribbed ring with pale chevron
        -- housings. JSG's 1.12.2 Milky Way gates use it
        id = "aunis", room = "GATE ROOM", name = "Aunis", series = "Aunis / JSG (1.12.2)",
        shape = "v", track = true, ribs = 36, housing = colors.pink, horizon = "speckle", glow = true,
        palette = palette({
            [colors.lightGray] = 0x4C4946, [colors.gray] = 0x262422, [colors.brown] = 0x3A3734, [colors.pink] = 0xC9C1B3,
            [colors.magenta] = 0x4A2A1A, [colors.orange] = 0xFF8A2A, [colors.yellow] = 0xFFE0A0,
            [colors.blue] = 0x0A2A7A, [colors.cyan] = 0x2C6CDE, [colors.lightBlue] = 0x9CCBFF,
        }),
    },
    {
        -- SGCraft 2.x, the "Stargate Network" mod (1.12.2): dark stone carved with symbols,
        -- red-orange chevrons that glow yellow at the heart. SGCraft 2.x gates use it
        id = "sgnet", room = "GATE ROOM", name = "SG Network", series = "SGCraft 2.x (Stargate Network)",
        shape = "v", track = true, chevronWidth = 1.2,
        palette = palette({
            [colors.lightGray] = 0x5A5753, [colors.gray] = 0x2C2A28, [colors.brown] = 0x46433F, [colors.pink] = 0x8C877E,
            [colors.magenta] = 0x4E1C10, [colors.orange] = 0xF2471B, [colors.yellow] = 0xFFC93C,
        }),
    },
    {
        -- its Pegasus gate: near-black stone with symbols and chevrons that light blue.
        -- The computer can't tell it from the Milky Way gate, so pick it with STYLE
        id = "sgnet_pegasus", room = "GATE ROOM", name = "SG Network Pegasus", series = "SGCraft 2.x (Stargate Network)",
        shape = "v", track = true, glyphLight = true, chevronWidth = 1.2,
        palette = palette({
            [colors.lightGray] = 0x35383E, [colors.gray] = 0x1A1C20, [colors.brown] = 0x272A2F, [colors.pink] = 0x41719C,
            [colors.magenta] = 0x15304D, [colors.orange] = 0x3FB0FF, [colors.yellow] = 0xD8F2FF,
            [colors.green] = 0x8E9AAE, [colors.purple] = 0x46526A,
        }),
    },
    {
        -- LanteaCraft: a dark slate ring of letter glyphs with amber chevrons and a deep
        -- navy wormhole flecked with white. LanteaCraft gates use it
        id = "lanteacraft", room = "GATE ROOM", name = "LanteaCraft", series = "LanteaCraft",
        shape = "v", track = true, horizon = "speckle",
        palette = palette({
            [colors.lightGray] = 0x3F4147, [colors.gray] = 0x1D1E22, [colors.brown] = 0x2C2E33, [colors.pink] = 0x9CA2AC,
            [colors.magenta] = 0x4A3510, [colors.orange] = 0xF5B21E, [colors.yellow] = 0xFFF0B0,
            [colors.blue] = 0x07164A, [colors.cyan] = 0x1A49B8, [colors.lightBlue] = 0xB7D2FF,
        }),
    },
    {
        -- a dialing console: boxed panels and blue buttons down the left, the gate a
        -- plain grey ring on the right whose iris closes to a white disc. Any gate can use it
        id = "console", room = "DIALING CONSOLE", name = "Console", series = "Dialing console",
        shape = "slim", track = false, console = true, ring = { track = 0.87, rim = 0.87, horizon = 0.83 },
        palette = palette({
            [colors.black] = 0x000000, [colors.white] = 0xF4F4F4,
            [colors.lightGray] = 0x6E737B, [colors.gray] = 0x33363C, [colors.brown] = 0x5A5E66, [colors.pink] = 0x9AA0A8,
            [colors.magenta] = 0x3A2A1E, [colors.orange] = 0xFF8C1A, [colors.yellow] = 0xFFD48A,
            [colors.blue] = 0x1446C8, [colors.cyan] = 0x2F7BFF, [colors.lightBlue] = 0x9CC6FF,
            [colors.green] = 0xF0F0F0, [colors.purple] = 0xA9AEB6,
        }),
    },

    -- Looks from other series and games. Pick them with STYLE; any gate can use them.

    {
        -- a starship computer screen in the style of Star Trek's LCARS: black, with
        -- an orange elbow and bars of orange, lavender, peach and periwinkle around the
        -- panels, the gate drawn as a schematic in lines. Panels down the left like the Console
        id = "lcars", room = "STARGATE OPERATIONS", name = "LCARS", series = "Star Trek",
        shape = "wire", track = true, console = true, lcars = true,
        palette = palette({
            [colors.black] = 0x000000, [colors.white] = 0xF5F0FF,
            [colors.lightGray] = 0x9999FF, [colors.gray] = 0x33335C, [colors.brown] = 0x1A1A33, [colors.pink] = 0xCC99CC,
            [colors.magenta] = 0x3D2A14, [colors.orange] = 0xFF9900, [colors.yellow] = 0xFFCC99,
            [colors.blue] = 0x14204D, [colors.cyan] = 0x4D6BD9, [colors.lightBlue] = 0x99CCFF,
            [colors.purple] = 0xCC99CC, [colors.green] = 0x1F1633,
            [colors.red] = 0xCC4444, [colors.lime] = 0x99DD66,
        }),
    },
    {
        -- a jumpgate in the style of Babylon 5: four long arms round a vortex, in space.
        -- The rows of lights along the arms come on as the address is encoded; the vortex
        -- swirls in, yellow, when this gate opens it, and out, blue, when a ship comes through
        id = "jumpgate", room = "JUMPGATE CONTROL", name = "Jumpgate", series = "Babylon 5",
        shape = "segments", segments = 4, armGap = 0.2, armLights = true, noArcs = true, stars = true,
        track = false, horizon = "vortex", ring = { track = 0.78, rim = 0.78, horizon = 0.74 },
        palette = palette({
            [colors.black] = 0x02030A, [colors.white] = 0xFFFBEA,
            [colors.lightGray] = 0x8A8F99, [colors.gray] = 0x3A3D45,
            [colors.orange] = 0xFFB52E, [colors.yellow] = 0xFFF0A0,
            -- the yellow vortex (outgoing)
            [colors.magenta] = 0x5C3300, [colors.brown] = 0xD98A10, [colors.pink] = 0xFFD45C,
            -- the blue vortex (incoming)
            [colors.blue] = 0x0A2470, [colors.cyan] = 0x2F6FE0, [colors.lightBlue] = 0x9CCBFF,
        }),
    },
    {
        -- a test chamber in the style of Portal: a white ring in front of a wall of white
        -- panels. Outgoing, the gate opens a blue portal; incoming, an orange one, and you
        -- see the panels of the chamber on the other side through it
        id = "aperture", room = "TEST CHAMBER", name = "Aperture", series = "Portal",
        shape = "slim", track = false, horizon = "portal", backdrop = "aperture", accent = colors.lightBlue,
        ring = { track = 0.8, rim = 0.8, horizon = 0.76 },
        lit = { colors.cyan, colors.orange }, master = colors.lightBlue,
        palette = palette({
            [colors.black] = 0x15171A, [colors.white] = 0xF7F9FB,
            [colors.lightGray] = 0xE3E7EB, [colors.gray] = 0x5E656D,
            -- the chamber wall: panels and their seams
            [colors.brown] = 0xB9BFC6, [colors.pink] = 0x8E959D,
            [colors.magenta] = 0x50565E, [colors.orange] = 0xFF8A1E, [colors.yellow] = 0xFFC870,
            -- the far chamber through the portal, and the blue portal
            [colors.blue] = 0x4A5058, [colors.cyan] = 0x1E9BFF, [colors.lightBlue] = 0x9AE0FF,
        }),
    },
    {
        -- a test lab in the style of Half-Life: a steel ring with yellow and black hazard
        -- stripes round its edge, chevrons that light the orange of a hazard suit, and a
        -- green border-world portal crackling with lightning
        id = "blackmesa", room = "ANOMALOUS MATERIALS", name = "Black Mesa", series = "Half-Life",
        shape = "v", track = true, chevronWidth = 1.1, hazard = true, horizon = "xen",
        palette = palette({
            [colors.black] = 0x0B0C0C,
            [colors.lightGray] = 0x70757A, [colors.gray] = 0x2E3033, [colors.brown] = 0x4C5054, [colors.pink] = 0xA3A9AE,
            [colors.magenta] = 0x4A2A0E, [colors.orange] = 0xFF8C00, [colors.yellow] = 0xFFD028,
            [colors.blue] = 0x0C3A14, [colors.cyan] = 0x2E9C3C, [colors.lightBlue] = 0xA6F070, [colors.white] = 0xF4FFDC,
        }),
    },
    {
        -- a hologram in the style of Star Wars: The Clone Wars: the gate projected in blue
        -- lines with scan lines running through it, over a holoprojector
        id = "hologram", room = "HOLOPROJECTOR", name = "Hologram", series = "Star Wars: The Clone Wars",
        shape = "wire", track = true, holo = true, backdrop = "holo",
        palette = palette({
            [colors.black] = 0x02060C, [colors.white] = 0xE6F8FF,
            [colors.lightGray] = 0x6FCBFF, [colors.gray] = 0x1D4F78, [colors.brown] = 0x0C2236, [colors.pink] = 0x3A8CC4,
            [colors.magenta] = 0x10304A, [colors.orange] = 0xBFEFFF, [colors.yellow] = 0xFFFFFF,
            [colors.blue] = 0x0A2540, [colors.cyan] = 0x2A7FC0, [colors.lightBlue] = 0x8ED8FF,
            [colors.purple] = 0x6FCBFF, [colors.green] = 0x0E2A40,
            [colors.red] = 0xFF4A3A, [colors.lime] = 0x8CFF9E,
        }),
    },
    {
        -- a gate built from toy bricks, like a Lego City set: grey bricks with studs round
        -- the rim, white printed tiles for the symbols, red chevron bricks that light up,
        -- a wormhole of chunky blue blocks, and a green baseplate under it all
        id = "brick", room = "BRICK CITY", name = "Brick", series = "Toy bricks",
        shape = "v", track = true, bricks = true, horizon = "blocky", backdrop = "baseplate", gateLift = 0.05, accent = colors.yellow,
        palette = palette({
            [colors.black] = 0x101418, [colors.white] = 0xF4F4F4,
            [colors.lightGray] = 0xA3A7AB, [colors.gray] = 0x55595D, [colors.brown] = 0x6C6E68, [colors.pink] = 0xE8EAEC,
            [colors.magenta] = 0x7A120C, [colors.orange] = 0xFF4A1E, [colors.yellow] = 0xFFD500,
            [colors.blue] = 0x0055BF, [colors.cyan] = 0x2C9BE6, [colors.lightBlue] = 0xA9D4F5,
            [colors.lime] = 0x4B9F4A,
        }),
    },
}

S.BY_ID = {}
for i, s in ipairs(S.LIST) do
    s.index = i
    s.ring = s.ring or { track = 0.86, rim = 0.70, horizon = 0.66 }
    s.chevronWidth = s.chevronWidth or 1
    s.horizon = s.horizon or "swirl"
    s.master = s.master or colors.orange
    S.BY_ID[s.id] = s
end

-- picks the style for a gate from its type and variant
local VARIANT_MATCH = {
    { "origins", "origins" }, { "1939", "origins" }, { "continuum", "continuum" }, { "arctic", "continuum" },
    { "%f[%a]ark%f[%A]", "ark" }, { "truth", "ark" },
    { "sg%-?1", "sg1" }, { "promo", "sg1" }, { "movie", "movie" }, { "atlantis", "atlantis" }, { "lantea", "atlantis" },
    { "infinity", "infinity" }, { "hybrid", "hybrid" }, { "legacy", "hybrid" }, { "destiny", "universe" },
    { "universe", "universe" }, { "tollan", "tollan" }, { "classic", "classic" },
    { "supergate", "ori" }, { "%f[%a]ori%f[%A]", "ori" }, { "carter", "cap" }, { "%f[%a]cap%f[%A]", "cap" },
    { "%f[%a]network%f[%A]", "network" }, { "computer", "sgc_computer" },
}

function S.forGate(gate)
    if not gate then return S.BY_ID.milky_way end
    local v = gate.variant and gate.variant:lower()
    if v then
        for _, m in ipairs(VARIANT_MATCH) do
            if v:find(m[1]) then return S.BY_ID[m[2]] end
        end
    end
    -- gates of a mod with a look of its own
    if gate.mod == "lanteacraft" or gate.mod == "lanteacraft17" then return S.BY_ID.lanteacraft end
    -- SGCraft 2.x is the one SGCraft with ZPMs
    if gate.mod == "sgcraft" and gate.hasZpm then return S.BY_ID.sgnet end
    if gate.typeId == "milky_way" then
        if gate.mod == "jsg" then return S.BY_ID.jsg end
        if gate.mod == "jsg112" then return S.BY_ID.aunis end
    end
    return S.BY_ID[gate.typeId] or S.BY_ID.milky_way
end

-- style for a setting value ("auto" or a style id)
function S.resolve(setting, gate)
    if setting and setting ~= "auto" and S.BY_ID[setting] then return S.BY_ID[setting] end
    return S.forGate(gate)
end

-- next setting value when cycling: auto, then every style
function S.nextSetting(setting)
    if setting == nil or setting == "auto" then return S.LIST[1].id end
    local s = S.BY_ID[setting]
    if not s or s.index == #S.LIST then return "auto" end
    return S.LIST[s.index + 1].id
end

local function setPalette(t, map)
    if not t.setPaletteColour then return end
    for c, hex in pairs(map) do t.setPaletteColour(c, hex) end
end

function S.apply(t, style)
    setPalette(t, style.palette)
end

function S.reset(t)
    setPalette(t, S.DEFAULT)
end

-- colour of chevron i (1-based) when lit; total = chevrons in the address incl. point of origin
function S.chevronColor(style, i, total)
    if i == total then return style.master end
    if style.lit then return style.lit[(i - 1) % #style.lit + 1] end
    return colors.orange
end

-- palette used by the Network Hub: default hues for the portal colours, space blue background
S.HUB = {}
for k, v in pairs(S.DEFAULT) do S.HUB[k] = v end
S.HUB[colors.black] = 0x070B18
S.HUB[colors.gray] = 0x1C2440
S.HUB[colors.lightGray] = 0x8D97B5
S.HUB[colors.blue] = 0x2F6BFF
S.HUB[colors.lightBlue] = 0x7FC2FF
S.HUB[colors.cyan] = 0x2FD3E8
S.HUB[colors.purple] = 0xA45CFF
S.HUB[colors.red] = 0xF0413A
S.HUB[colors.orange] = 0xFF9A2E
S.HUB[colors.lime] = 0x6CE04A

return S
