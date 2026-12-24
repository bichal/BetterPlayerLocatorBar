import net.bichal.gradle.BichalModExtension
import net.bichal.gradle.gameRuns
import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import net.fabricmc.loom.api.LoomGradleExtensionAPI

// Shared build logic: bichal-build-logic's bichal.mod (NeoForge or Fabric node by name,
// dependencies, resources, legal files, buildAndCollect). Only what is specific to
// Better Player Locator Bar belongs here.
plugins {
    id("bichal.mod")
    idea
}

val modProps = extensions.getByType(BichalModExtension::class.java).props
val waypoints = extensions.getByType(StonecutterBuildExtension::class.java).current.parsed >= "1.21.6"

// Loader specific code lives in net.bichal.bplb.platform.<loader>; the other loader's package
// never reaches the compiler. The legacy (own bar) and waypoint modes have their own classes.
val otherLoader = if (modProps.isFabric) "neoforge" else "fabric"
sourceSets.main {
    java.exclude("**/platform/$otherLoader/**")
    if (waypoints) {
        java.exclude("**/server/**", "**/network/**", "**/mixin/HotbarMixin.java")
    } else {
        java.exclude(
            "**/WaypointSource.java", "**/mixin/WaypointBarMixin.java",
            "**/mixin/ServerWaypointManagerMixin.java", "**/waypoint/ServerOps.java"
        )
    }
}

sourceSets.test {
    if (waypoints) java.exclude("**/network/**", "**/server/**")
    else java.exclude("**/WaypointSourceTest.java")
}

tasks.test {
    systemProperty("bplb.bench", providers.systemProperty("bplb.bench").getOrElse("false"))
    workingDir = layout.buildDirectory.dir("test-work").get().asFile.also { it.mkdirs() }
}

// The mixin that draws the locator bar depends on the mode.
tasks.processResources {
    val locatorMixin = if (waypoints) "WaypointBarMixin" else "HotbarMixin"
    // Only the waypoint mode has a server mixin (it speeds up the vanilla waypoint manager).
    val serverMixin = if (waypoints) "\"ServerWaypointManagerMixin\"" else ""
    inputs.property("locator_mixin", locatorMixin)
    inputs.property("server_mixin", serverMixin)
    filesMatching("bplb.mixins.json") {
        filter { it.replace("@LOCATOR_MIXIN@", locatorMixin).replace("\"@SERVER_MIXIN@\"", serverMixin) }
    }
}

val quickplay: String? = providers.gradleProperty("bplb.quickplay").orNull
// -Pbplb.addMods=<jar>[,<jar>] loads extra mods in Fabric dev runs (for example Carpet fake players)
val addMods: String? = providers.gradleProperty("bplb.addMods").orNull

if (modProps.isFabric) {
    // bichal.mod supplies the optional API. Keep the menu available in dev clients.
    dependencies {
        add(if (modProps.obfuscated) "modLocalRuntime" else "runtimeOnly",
            "com.terraformersmc:modmenu:${modProps.req(project, "modmenu_version")}") { isTransitive = false }
    }

    val loom = extensions.getByType(LoomGradleExtensionAPI::class.java)
    afterEvaluate {
        loom.runs.named("client") {
            jvmArguments.add("-Dbplb.debug=true")
            addMods?.let { jvmArguments.add("-Dfabric.addMods=$it") }
            quickplay?.let { programArguments.addAll("--quickPlayMultiplayer", it) }
        }
        loom.runs.named("server") {
            runDirectory.set(layout.projectDirectory.dir("run-server"))
            addMods?.let { jvmArguments.add("-Dfabric.addMods=$it") }
        }
    }
} else {
    extensions.configure<net.neoforged.moddevgradle.dsl.NeoForgeExtension>("neoForge") {
        gameRuns(project)
        runs.named("client") {
            quickplay?.let { programArguments.addAll("--quickPlayMultiplayer", it) }
        }
        runs.named("server") {
            gameDirectory = rootProject.file("versions/${modProps.currentVersion}/run-server")
        }
        unitTest {
            enable()
            testedMod = mods.getByName(modProps.modId)
        }
    }
}
