package com.example.tvcleaner.feature.launcher

object ThemeRepository {

    val UPSTREAM_THEMES = listOf(
        ThemeItem(
            name = "aerial",
            title = "Aerial Earth",
            description = "High resolution satellite and orbital sunrise imagery",
            config = ThemeConfig(background_color = "#000000", wallpaper = true, wallpaper_rotation_minutes = 15, dock_glass = true, dock_opacity = 50)
        ),
        ThemeItem(
            name = "ambient-glass",
            title = "Ambient Glass",
            description = "Translucent frosted glass dock over scenic mountain landscapes",
            config = ThemeConfig(background_color = "#101010", wallpaper = true, wallpaper_rotation_minutes = 30, dock_glass = true, dock_opacity = 40)
        ),
        ThemeItem(
            name = "aurora",
            title = "Aurora Borealis",
            description = "Vibrant polar aurora lights with dark minimalist UI",
            config = ThemeConfig(background_color = "#050B14", wallpaper = true, wallpaper_rotation_minutes = 20, dock_glass = false)
        ),
        ThemeItem(
            name = "blocky",
            title = "Blocky World",
            description = "Voxel landscape art featuring day, dusk, night, and biome rotations",
            config = ThemeConfig(background_color = "#1C242B", wallpaper = true, wallpaper_rotation_minutes = 10, dock_glass = false)
        ),
        ThemeItem(
            name = "default",
            title = "Minimal Clean",
            description = "Dark, fast, distraction-free default TV layout",
            config = ThemeConfig(background_color = "#000000", wallpaper = false, dock_glass = false, dock_opacity = 0)
        )
    )
}
