-- Saves the Aseprite files of design/aseprite as the PNG files of the game. Those files are the source, edit them in
-- Aseprite; this changes nothing in them. A file with several frames becomes one strip, the first frame on top, as
-- Minecraft wants its moving textures. Pictures that did not change are left alone. Run: sh tools/art.sh
local root = app.params.root or "."
local from, to = root .. "/design/aseprite/", root .. "/src/main/resources/assets/create_circuit/textures/"

local function save(source, target)
  for _, file in ipairs(app.fs.listFiles(from .. source)) do
    if app.fs.fileExtension(file) == "aseprite" then
      local sprite = app.open(from .. source .. "/" .. file)
      local strip = Image(sprite.width, sprite.height * #sprite.frames, ColorMode.RGB)
      for i = 1, #sprite.frames do strip:drawSprite(sprite, i, Point(0, sprite.height * (i - 1))) end
      local png = to .. target .. "/" .. app.fs.fileTitle(file) .. ".png"
      local old = app.fs.isFile(png) and Image { fromFile = png }
      if not old or not old:isEqual(strip) then strip:saveAs(png) end
      sprite:close()
    end
  end
end

save("item", "item")
save("block", "block")
save("gui", "gui/sprites")
save("gui/icon", "gui/sprites/icon")
