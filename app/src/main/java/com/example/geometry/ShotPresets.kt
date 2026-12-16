package com.example.geometry

data class ShotPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val mode: ShotMode,
    val cueBall: Vec2,
    val objectBall: Vec2,
    val pocket: PocketId,
    val rails: List<RailId>,
)

object ShotPresets {
    val all = listOf(
        ShotPreset(
            id = "ref_bank",
            title = "Cross-Side Bank",
            subtitle = "1-rail top cushion into bottom middle pocket",
            mode = ShotMode.BANK,
            cueBall = Vec2(240.0, 295.0),
            objectBall = Vec2(355.0, 185.0),
            pocket = PocketId.BM,
            rails = listOf(RailId.TOP),
        ),
        ShotPreset(
            id = "corner_bank",
            title = "Corner Cross Bank",
            subtitle = "1-rail bottom cushion into top-right corner",
            mode = ShotMode.BANK,
            cueBall = Vec2(210.0, 160.0),
            objectBall = Vec2(470.0, 235.0),
            pocket = PocketId.TR,
            rails = listOf(RailId.BOTTOM),
        ),
        ShotPreset(
            id = "double_bank",
            title = "Double-Rail Mirror Bank",
            subtitle = "2-rail top-then-bottom zigzag to bottom-middle",
            mode = ShotMode.BANK,
            cueBall = Vec2(160.0, 240.0),
            objectBall = Vec2(250.0, 175.0),
            pocket = PocketId.BM,
            rails = listOf(RailId.TOP, RailId.BOTTOM),
        ),
        ShotPreset(
            id = "one_rail_kick",
            title = "1-Rail Safety Kick",
            subtitle = "Cue bounces off top rail to pot object ball in BR",
            mode = ShotMode.KICK,
            cueBall = Vec2(170.0, 270.0),
            objectBall = Vec2(590.0, 250.0),
            pocket = PocketId.BR,
            rails = listOf(RailId.TOP),
        ),
        ShotPreset(
            id = "z_kick",
            title = "2-Rail Z-Kick Escape",
            subtitle = "Bottom-to-top cue kick into bottom-left pocket",
            mode = ShotMode.KICK,
            cueBall = Vec2(620.0, 150.0),
            objectBall = Vec2(205.0, 255.0),
            pocket = PocketId.BL,
            rails = listOf(RailId.BOTTOM, RailId.TOP),
        ),
        ShotPreset(
            id = "end_rail_kick",
            title = "End-Rail Reverse Kick",
            subtitle = "Cue rebounds off right cushion back into BL pocket",
            mode = ShotMode.KICK,
            cueBall = Vec2(470.0, 130.0),
            objectBall = Vec2(310.0, 270.0),
            pocket = PocketId.BL,
            rails = listOf(RailId.RIGHT),
        ),
    )
}
