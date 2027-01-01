package org.vndba.data.release

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vndba.data.release.model.Medium
import org.vndba.data.release.model.ReleaseImageType
import org.vndba.data.release.model.ReleaseType
import org.vndba.data.release.model.Voicing

class ReleaseCodesTest {
    private fun <C, T> check(
        of: (C) -> T,
        known: List<T>,
        unknown: Pair<C, T>,
        expected: Map<C, T>,
    ) {
        assertEquals(expected.values.toList(), known)
        for ((code, value) in expected) assertEquals(value, of(code))
        assertEquals(unknown.second, of(unknown.first))
    }

    @Test
    fun everyCodeIsFoundAndAnUnknownOneIsKept() {
        check(
            Voicing::of,
            Voicing.Known.entries,
            9 to Voicing.Unrecognised(9),
            mapOf(
                1 to Voicing.Known.NotVoiced,
                2 to Voicing.Known.EroScenesOnly,
                3 to Voicing.Known.PartiallyVoiced,
                4 to Voicing.Known.FullyVoiced,
            ),
        )
        check(
            Medium::of,
            Medium.Known.entries,
            "zzz" to Medium.Unrecognised("zzz"),
            mapOf(
                "blr" to Medium.Known.BluRay,
                "mrt" to Medium.Known.Cartridge,
                "cas" to Medium.Known.CassetteTape,
                "cd" to Medium.Known.Cd,
                "dc" to Medium.Known.DownloadCard,
                "dvd" to Medium.Known.Dvd,
                "flp" to Medium.Known.Floppy,
                "gdr" to Medium.Known.GdRom,
                "in" to Medium.Known.InternetDownload,
                "mem" to Medium.Known.MemoryCard,
                "nod" to Medium.Known.NintendoOpticalDisc,
                "umd" to Medium.Known.Umd,
                "otc" to Medium.Known.Other,
            ),
        )
        check(
            ReleaseType::of,
            ReleaseType.Known.entries,
            "zzz" to ReleaseType.Unrecognised("zzz"),
            mapOf(
                "trial" to ReleaseType.Known.Trial,
                "partial" to ReleaseType.Known.Partial,
                "complete" to ReleaseType.Known.Complete,
            ),
        )
        check(
            ReleaseImageType::of,
            ReleaseImageType.Known.entries,
            "zzz" to ReleaseImageType.Unrecognised("zzz"),
            mapOf(
                "pkgfront" to ReleaseImageType.Known.PackageFront,
                "pkgback" to ReleaseImageType.Known.PackageBack,
                "pkgcontent" to ReleaseImageType.Known.PackageContents,
                "pkgside" to ReleaseImageType.Known.PackageSide,
                "pkgmed" to ReleaseImageType.Known.Media,
                "dig" to ReleaseImageType.Known.Digital,
            ),
        )
    }
}
