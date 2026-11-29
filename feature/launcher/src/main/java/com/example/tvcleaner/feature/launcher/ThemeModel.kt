package com.example.tvcleaner.feature.launcher

data class ThemeConfig(
    val background_color: String = "#000000",
    val wallpaper: Boolean = true,
    val wallpaper_rotation_minutes: Int = 15,
    val wallpaper_order: String = "shuffle",
    val wallpaper_captions: Boolean = true,
    val rows_below_dock: Int = 0,
    val dock_title: Boolean = true,
    val dock_glass: Boolean = true,
    val dock_opacity: Int = 50,
    val dock_even_padding: Boolean = true,
    val ambient_glow: Boolean = false,
    val icon_only_buttons: Boolean = true,
    val icon_only_inputs: Boolean = true,
    val home_idle_clock_minutes: Int = 3,
    val back_opens_clock: Boolean = true,
    val clock_wallpaper: Boolean = true,
    val clock_wallpaper_dim: Int = 25
)

data class ThemeItem(
    val name: String,
    val title: String,
    val description: String,
    val config: ThemeConfig,
    val wallpapers: List<String> = emptyList()
)
