-- Tab completion for the "noxgate" program (Stargate Nox mod).
local completion = require "cc.shell.completion"
shell.setCompletionFunction("rom/programs/noxgate.lua", completion.build(
  { completion.choice, { "list", "dial ", "close", "iris" } }
))
