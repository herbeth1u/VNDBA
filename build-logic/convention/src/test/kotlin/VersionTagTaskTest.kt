import java.io.File
import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Gate G5 for `checkVersionTag`: it passes for the matching tag and fails for a different one or none. */
class VersionTagTaskTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun project(versionName: String = "5.0.0", versionCode: Int = 50000): File {
        val root = folder.newFolder()
        File(root, "settings.gradle.kts").writeText("rootProject.name = \"sample\"\n")
        File(root, "build.gradle.kts").writeText("plugins { id(\"vndba.version.tag\") }\n")
        File(root, "app").mkdirs()
        File(root, "app/build.gradle.kts").writeText(
            "android {\n  defaultConfig {\n    versionCode = $versionCode\n    versionName = \"$versionName\"\n  }\n}\n",
        )
        return root
    }

    private fun runner(
        root: File,
        vararg arguments: String,
    ) = GradleRunner
        .create()
        .withProjectDir(root)
        .withPluginClasspath()
        .withArguments("checkVersionTag", "--stacktrace", *arguments)

    @Test
    fun theMatchingTagPasses() {
        val result = runner(project(), "--tag=v5.0.0").build()
        assertTrue(result.output, "BUILD SUCCESSFUL" in result.output)
    }

    @Test
    fun aDifferentTagFails() {
        val result = runner(project(), "--tag=v5.0.1").buildAndFail()
        assertTrue(result.output, "differs from versionName" in result.output)
    }

    @Test
    fun aMissingTagFails() {
        val result = runner(project()).buildAndFail()
        assertTrue(result.output, "--tag=vX.Y.Z" in result.output)
    }

    @Test
    fun aVersionCodeThatBreaksTheFormulaFails() {
        val result = runner(project(versionCode = 50001), "--tag=v5.0.0").buildAndFail()
        assertTrue(result.output, "gives 50000" in result.output)
    }

    @Test
    fun aVersionAssignedInAnotherBuildFileFails() {
        val root = project()
        File(root, "other.gradle.kts").writeText("extra[\"x\"] = 1\nversionName = \"9.9.9\"\n")
        val result = runner(root, "--tag=v5.0.0").buildAndFail()
        assertTrue(result.output, "other.gradle.kts:2 assigns a version" in result.output)
    }
}
