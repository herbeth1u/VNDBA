"""Tests of the scripts of this folder. Run: python3 -m unittest discover -s config/updates

Each check also fails on a faulty sample (QUAL-7).
"""

import contextlib
import io
import tempfile
import unittest
import zipfile
from pathlib import Path

import check_catalog
import check_platforms
import compare_release

CATALOG = """[versions]
# https://github.com/google/ksp/releases/tag/2.3.16
ksp = "2.3.16"
# https://developer.android.com/jetpack/androidx/releases/room3
room3 = "3.0.3"

[libraries]
"""
DEPENDENCIES = "| KSP | 2.3.16 | Apache-2.0 | x | |\n| Room 3 | 3.0.3 | Apache-2.0 | x | |\n"


class CatalogTest(unittest.TestCase):
    def test_a_consistent_catalog_passes(self):
        self.assertEqual([], check_catalog.check(CATALOG, DEPENDENCIES))

    def test_a_version_changed_alone_fails_twice(self):
        problems = check_catalog.check(CATALOG.replace('ksp = "2.3.16"', 'ksp = "2.3.17"'), DEPENDENCIES)
        self.assertEqual(2, len(problems))
        self.assertIn("the URL is the one of 2.3.16", problems[0])
        self.assertIn("2.3.17 is not in the table", problems[1])

    def test_a_missing_url_fails(self):
        catalog = CATALOG.replace("# https://developer.android.com/jetpack/androidx/releases/room3\n", "")
        self.assertEqual(1, len(check_catalog.check(catalog, DEPENDENCIES)))

    def test_an_empty_catalog_fails(self):
        self.assertTrue(check_catalog.check("[versions]\n[libraries]\n", DEPENDENCIES))


class PlatformsTest(unittest.TestCase):
    project = {"compileSdk": (37, 2), "targetSdk": 37, "jdk": 21}

    def test_reads_the_project(self):
        configuration = "const val TARGET_SDK = 37\n // `release(37) { x }`.\n version = release(37) { minorApiLevel = 2 }\n"
        self.assertEqual(self.project, check_platforms.project_versions(configuration, "toolchainVersion=21\n"))

    def test_a_project_that_cannot_be_read_is_an_error(self):
        with self.assertRaises(ValueError):
            check_platforms.project_versions("", "toolchainVersion=21\n")

    def test_ignores_previews_and_extensions(self):
        paths = ("android-37.2", "android-38.0-beta2", "android-37.2-ext25", "android-36", "android-Baklava")
        packages = "".join(f'<remotePackage path="platforms;{path}"/>' for path in paths)
        self.assertEqual((37, 2), check_platforms.latest_platform(f"<r>{packages}</r>"))

    def test_nothing_new(self):
        self.assertEqual([], check_platforms.new_versions(self.project, (37, 2), 21, {}))

    def test_a_minor_platform_concerns_compile_sdk_only(self):
        messages = check_platforms.new_versions(self.project, (37, 3), 21, {})
        self.assertEqual(["compileSdk: 37.3 is available, the project uses 37.2"], messages)

    def test_a_major_platform_concerns_both(self):
        self.assertEqual(2, len(check_platforms.new_versions(self.project, (38, 0), 21, {})))

    def test_a_postponed_version_is_silent_and_the_next_one_is_not(self):
        postponed = {"jdk": {"25": "reason"}}
        self.assertEqual([], check_platforms.new_versions(self.project, (37, 2), 25, postponed))
        self.assertEqual(1, len(check_platforms.new_versions(self.project, (37, 2), 29, postponed)))


MAPPING = """# compiler: R8
org.vndba.app.MainActivity -> org.vndba.app.MainActivity:
    void onCreate() -> onCreate
org.vndba.app.Key -> a.b:
androidx.room3.Dao -> c:
androidx.room3.Gone -> R8$$REMOVED$$CLASS$$0:
androidx.room3.Dao$1 -> d:
"""
TREE = r"""
+--- project :core:ui
|    +--- com.squareup.okhttp3:okhttp:4.12.1 -> 5.5.1
|    \--- androidx.compose.ui:ui -> 1.13.1 (*)
\--- io.ktor:ktor-client-core:3.6.3
"""


class CompareReleaseTest(unittest.TestCase):
    def build(self, root, mapping=MAPPING, rules="-keep class A", manifest="<manifest/>", dex=b"dex", tree=TREE):
        folder = Path(root) / compare_release.MAPPING
        folder.mkdir(parents=True)
        (folder / "mapping.txt").write_text(mapping)
        (folder / "seeds.txt").write_text("org.vndba.app.MainActivity\n")
        (folder / "configuration.txt").write_text(f"# extracted file: {root}\n{rules}\n")
        path = Path(root) / compare_release.MANIFEST
        path.parent.mkdir(parents=True)
        path.write_text(manifest)
        (Path(root) / compare_release.APKS).mkdir(parents=True)
        with zipfile.ZipFile(Path(root) / compare_release.APKS / "app.apk", "w") as apk:
            apk.writestr("classes.dex", dex)
        if tree:
            (Path(root) / compare_release.DEPENDENCIES).write_text(tree)

    def run_compare(self, **after):
        with tempfile.TemporaryDirectory() as before_root, tempfile.TemporaryDirectory() as after_root:
            self.build(before_root)
            self.build(after_root, **after)
            output = io.StringIO()
            with contextlib.redirect_stdout(output):
                code = compare_release.main([before_root, after_root])
            return code, output.getvalue()

    def test_two_equal_builds_are_identical(self):
        code, output = self.run_compare()
        self.assertEqual(0, code)
        self.assertIn("IDENTICAL", output)

    def test_an_obfuscated_name_that_moves_is_not_a_difference(self):
        self.assertEqual(0, self.run_compare(mapping=MAPPING.replace("-> a.b:", "-> z.z:"))[0])

    def test_a_class_that_loses_its_name_is_found(self):
        code, output = self.run_compare(mapping=MAPPING.replace("-> org.vndba.app.MainActivity:", "-> e:"))
        self.assertEqual(1, code)
        self.assertIn("now renamed\norg.vndba.app.MainActivity", output)

    def test_a_removed_class_is_found(self):
        code, output = self.run_compare(mapping=MAPPING.replace("-> a.b:", "-> R8$$REMOVED$$CLASS$$1:"))
        self.assertEqual(1, code)
        self.assertIn("- org.vndba.app.Key", output)

    def test_a_changed_rule_a_permission_and_a_dex_are_found(self):
        self.assertIn("+ -dontwarn B", self.run_compare(rules="-keep class A\n-dontwarn B")[1])
        self.assertIn("+ <uses-permission/>", self.run_compare(manifest="<manifest/>\n<uses-permission/>")[1])
        self.assertIn("classes.dex: 3 -> 4 bytes", self.run_compare(dex=b"dex2")[1])

    def test_a_transitive_library_that_moves_is_found(self):
        self.assertIn("okhttp: 5.5.1 -> 5.6.0", self.run_compare(tree=TREE.replace("5.5.1", "5.6.0"))[1])

    def test_libraries_that_are_not_compared_are_never_identical(self):
        code, output = self.run_compare(tree=None)
        self.assertEqual(1, code)
        self.assertIn("NOT COMPARED", output)

    def test_a_missing_build_is_an_error(self):
        with tempfile.TemporaryDirectory() as root, contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(2, compare_release.main([root, root]))

    def test_reads_the_resolved_versions(self):
        self.assertEqual(
            {"com.squareup.okhttp3:okhttp": "5.5.1", "androidx.compose.ui:ui": "1.13.1", "io.ktor:ktor-client-core": "3.6.3"},
            compare_release.parse_dependencies(TREE),
        )


if __name__ == "__main__":
    unittest.main()
