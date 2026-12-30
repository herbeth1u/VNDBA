package org.vndba.domain.vnformatting

import org.vndba.domain.designsystem.catalog.PlatformFamily
import org.vndba.domain.designsystem.catalog.PlatformUi
import org.vndba.domain.designsystem.message.UiText
import org.vndba.support.vndbmodel.Platform
import org.vndba.support.vndbmodel.Platform.Known

/** A platform that the app does not know shows its code. */
fun Platform.toUi(): PlatformUi =
    when (this) {
        is Known -> toUi()
        is Platform.Unrecognised -> PlatformUi(UiText.Plain(code), PlatformFamily.Other)
    }

@Suppress("CyclomaticComplexMethod", "LongMethod") // One line per platform.
private fun Known.toUi(): PlatformUi =
    when (this) {
        Known.Windows -> platform(R.string.vnformatting_platform_windows, PlatformFamily.Windows)
        Known.MacOs -> platform(R.string.vnformatting_platform_mac_os, PlatformFamily.Apple)
        Known.Ios -> platform(R.string.vnformatting_platform_ios, PlatformFamily.Apple)
        Known.Android -> platform(R.string.vnformatting_platform_android, PlatformFamily.Android)
        Known.PlayStation1 -> platform(R.string.vnformatting_platform_play_station1, PlatformFamily.Sony)
        Known.PlayStation2 -> platform(R.string.vnformatting_platform_play_station2, PlatformFamily.Sony)
        Known.PlayStation3 -> platform(R.string.vnformatting_platform_play_station3, PlatformFamily.Sony)
        Known.PlayStation4 -> platform(R.string.vnformatting_platform_play_station4, PlatformFamily.Sony)
        Known.PlayStation5 -> platform(R.string.vnformatting_platform_play_station5, PlatformFamily.Sony)
        Known.PlayStationPortable -> platform(R.string.vnformatting_platform_play_station_portable, PlatformFamily.Sony)
        Known.PlayStationVita -> platform(R.string.vnformatting_platform_play_station_vita, PlatformFamily.Sony)
        Known.Famicom -> platform(R.string.vnformatting_platform_famicom, PlatformFamily.Nintendo)
        Known.SuperFamicom -> platform(R.string.vnformatting_platform_super_famicom, PlatformFamily.Nintendo)
        Known.GameBoyAdvance -> platform(R.string.vnformatting_platform_game_boy_advance, PlatformFamily.Nintendo)
        Known.GameBoyColor -> platform(R.string.vnformatting_platform_game_boy_color, PlatformFamily.Nintendo)
        Known.NintendoDs -> platform(R.string.vnformatting_platform_nintendo_ds, PlatformFamily.Nintendo)
        Known.Nintendo3ds -> platform(R.string.vnformatting_platform_nintendo3ds, PlatformFamily.Nintendo)
        Known.NintendoWii -> platform(R.string.vnformatting_platform_nintendo_wii, PlatformFamily.Nintendo)
        Known.NintendoWiiU -> platform(R.string.vnformatting_platform_nintendo_wii_u, PlatformFamily.Nintendo)
        Known.NintendoSwitch -> platform(R.string.vnformatting_platform_nintendo_switch, PlatformFamily.Nintendo)
        Known.NintendoSwitch2 -> platform(R.string.vnformatting_platform_nintendo_switch2, PlatformFamily.Nintendo)
        Known.Xbox -> platform(R.string.vnformatting_platform_xbox, PlatformFamily.Microsoft)
        Known.Xbox360 -> platform(R.string.vnformatting_platform_xbox360, PlatformFamily.Microsoft)
        Known.XboxOne -> platform(R.string.vnformatting_platform_xbox_one, PlatformFamily.Microsoft)
        Known.XboxSeries -> platform(R.string.vnformatting_platform_xbox_series, PlatformFamily.Microsoft)
        Known.Linux -> platform(R.string.vnformatting_platform_linux, PlatformFamily.Other)
        Known.Website -> platform(R.string.vnformatting_platform_website, PlatformFamily.Other)
        Known.ThreeDo -> platform(R.string.vnformatting_platform_three_do, PlatformFamily.Other)
        Known.BluRayPlayer -> platform(R.string.vnformatting_platform_blu_ray_player, PlatformFamily.Other)
        Known.Dos -> platform(R.string.vnformatting_platform_dos, PlatformFamily.Other)
        Known.DvdPlayer -> platform(R.string.vnformatting_platform_dvd_player, PlatformFamily.Other)
        Known.Dreamcast -> platform(R.string.vnformatting_platform_dreamcast, PlatformFamily.Other)
        Known.Fm7 -> platform(R.string.vnformatting_platform_fm7, PlatformFamily.Other)
        Known.Fm8 -> platform(R.string.vnformatting_platform_fm8, PlatformFamily.Other)
        Known.FmTowns -> platform(R.string.vnformatting_platform_fm_towns, PlatformFamily.Other)
        Known.Msx -> platform(R.string.vnformatting_platform_msx, PlatformFamily.Other)
        Known.Pc88 -> platform(R.string.vnformatting_platform_pc88, PlatformFamily.Other)
        Known.Pc98 -> platform(R.string.vnformatting_platform_pc98, PlatformFamily.Other)
        Known.PcEngine -> platform(R.string.vnformatting_platform_pc_engine, PlatformFamily.Other)
        Known.PcFx -> platform(R.string.vnformatting_platform_pc_fx, PlatformFamily.Other)
        Known.SegaMegaDrive -> platform(R.string.vnformatting_platform_sega_mega_drive, PlatformFamily.Other)
        Known.SegaMegaCd -> platform(R.string.vnformatting_platform_sega_mega_cd, PlatformFamily.Other)
        Known.SegaSaturn -> platform(R.string.vnformatting_platform_sega_saturn, PlatformFamily.Other)
        Known.Vnds -> platform(R.string.vnformatting_platform_vnds, PlatformFamily.Other)
        Known.SharpX1 -> platform(R.string.vnformatting_platform_sharp_x1, PlatformFamily.Other)
        Known.SharpX68000 -> platform(R.string.vnformatting_platform_sharp_x68000, PlatformFamily.Other)
        Known.OtherMobile -> platform(R.string.vnformatting_platform_other_mobile, PlatformFamily.Other)
        Known.Other -> platform(R.string.vnformatting_platform_other, PlatformFamily.Other)
    }

private fun platform(
    nameId: Int,
    family: PlatformFamily,
) = PlatformUi(UiText.Resource(nameId), family)
