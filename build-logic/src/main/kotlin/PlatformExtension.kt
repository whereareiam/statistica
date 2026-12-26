import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.kotlin.dsl.getByType
import javax.inject.Inject

/** The services a platform module sends to. */
abstract class PlatformExtension @Inject constructor(private val project: Project) {
    /**
     * Makes each service an optional feature of the module, which brings the service's integration and library.
     *
     * @param names the services that support this platform, such as `bstats`
     */
    fun services(vararg names: String) {
        val publishedName = project.extensions.extraProperties["publishedName"]
        val main = project.extensions.getByType<SourceSetContainer>().getByName("main")

        names.forEach { service ->
            project.extensions.getByType<JavaPluginExtension>().registerFeature(service) {
                usingSourceSet(main)
                capability(project.group.toString(), "$publishedName-$service", project.version.toString())
            }
        }
    }
}
