import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskProvider
import org.gradle.work.DisableCachingByDefault

/**
 * Architecture test 1 (ARCH-DEP-8): module edges are read from the resolved dependency graph, not from the text of
 * the build files, so a dependency added through a helper, a convention plugin or the `api` of another module is seen.
 *
 * Applied to the root project. Every project gets a `writeModuleEdges` task that reads the resolution result of its
 * compile and runtime classpaths through providers (configuration-cache safe: no `Project` and no resolved object is
 * captured by a task action). The root task `checkModuleGraph` aggregates the edge files and applies
 * [ModuleGraphRules].
 */
class ModuleGraphPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        require(target == target.rootProject) { "vndba.module.graph is applied to the root project only" }

        val modulePaths = target.subprojects.map { it.path }
        val edgeTasks = target.subprojects.map { registerEdgesTask(it) }

        target.tasks.register("checkModuleGraph", CheckModuleGraph::class.java) {
            group = "verification"
            description = "Checks the module edges against the matrix of ARCH-DEP-1 (architecture test 1)."
            modules.set(modulePaths)
            edgeFiles.from(edgeTasks)
            report.set(target.layout.buildDirectory.file("module-graph/report.txt"))
        }
    }

    private fun registerEdgesTask(module: Project): TaskProvider<WriteModuleEdges> {
        val task =
            module.tasks.register("writeModuleEdges", WriteModuleEdges::class.java) {
                modulePath.set(module.path)
                edgesFile.set(module.layout.buildDirectory.file("module-graph/edges.txt"))
            }
        // `matching` is live: the Android variant classpaths appear when AGP creates them.
        module.configurations
            .matching { it.name.matches(CLASSPATH_NAME) }
            .configureEach {
                val classpath = this
                task.configure {
                    declared.addAll(classpath.projectPaths(transitive = false))
                    if (classpath.name.contains("compile", ignoreCase = true)) {
                        exposed.addAll(classpath.projectPaths(transitive = true))
                    }
                }
            }
        return task
    }

    private companion object {
        /** `compileClasspath`, `runtimeClasspath`, and their `debug` and `release` variants; never a test classpath. */
        val CLASSPATH_NAME = Regex("^((debug|release)(Compile|Runtime)|(compile|runtime))Classpath$")
    }
}

/** The project paths of a resolved classpath, as a provider so that resolution stays lazy and cache safe. */
private fun Configuration.projectPaths(transitive: Boolean): Provider<Set<String>> =
    incoming.resolutionResult.rootComponent.map { root -> projectPathsOf(root, transitive) }

private fun projectPathsOf(
    root: ResolvedComponentResult,
    transitive: Boolean,
): Set<String> {
    val found = linkedSetOf<String>()
    val visited = mutableSetOf<ResolvedComponentResult>()

    fun walk(component: ResolvedComponentResult) {
        if (!visited.add(component)) return
        component.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { dependency ->
            val selected = dependency.selected
            val id = selected.id
            if (id is ProjectComponentIdentifier && id.build.buildPath == ":") {
                found += id.projectPath
                if (transitive) walk(selected)
            } else if (transitive) {
                walk(selected)
            }
        }
    }
    walk(root)
    return found
}

@DisableCachingByDefault(because = "It only writes a small text file")
abstract class WriteModuleEdges : DefaultTask() {
    @get:Input
    abstract val modulePath: Property<String>

    /** The project dependencies of the module itself, from the first level of the resolved graph. */
    @get:Input
    abstract val declared: SetProperty<String>

    /** Every project reachable on the compile classpath: what the module can use, `api` re-exports included. */
    @get:Input
    abstract val exposed: SetProperty<String>

    @get:OutputFile
    abstract val edgesFile: RegularFileProperty

    @TaskAction
    fun write() {
        val from = modulePath.get()
        val declaredPaths = declared.get()
        val lines =
            declaredPaths.sorted().map { "$from ${ModuleEdge.Kind.DECLARED} $it" } +
                (exposed.get() - declaredPaths).sorted().map { "$from ${ModuleEdge.Kind.EXPOSED} $it" }
        edgesFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(lines.joinToString("\n", postfix = if (lines.isEmpty()) "" else "\n"))
        }
    }
}

@DisableCachingByDefault(because = "It only reads small text files")
abstract class CheckModuleGraph : DefaultTask() {
    @get:Input
    abstract val modules: SetProperty<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val edgeFiles: ConfigurableFileCollection

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val edges =
            edgeFiles.files.flatMap { file ->
                file.readLines().filter { it.isNotBlank() }.map { line ->
                    val (from, kind, to) = line.split(' ')
                    ModuleEdge(from, to, ModuleEdge.Kind.valueOf(kind))
                }
            }
        val violations = ModuleGraphRules.checkModules(modules.get()) + ModuleGraphRules.checkEdges(edges)
        report.get().asFile.apply {
            parentFile.mkdirs()
            writeText(violations.joinToString("\n", postfix = if (violations.isEmpty()) "" else "\n"))
        }
        if (violations.isNotEmpty()) {
            throw GradleException(
                "The module graph breaks the dependency rules:\n" +
                    violations.joinToString("\n") { " - $it" } +
                    "\nSee docs/architecture/dependency-rules.md.",
            )
        }
    }
}
