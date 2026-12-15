plugins {
    id("java")
    id("xland.gradle.forge-init-injector") version "3.1.0"
    id("com.modrinth.minotaur") version "2.+"
}

group = "xland.mcmod"
version = project.ext["mod_version"]!!

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/") {
        name = "Fabric"
    }
    maven("https://maven.gegy.dev") {
        name = "Gegy Maven" // for PrideLib
    }
    maven("https://libraries.minecraft.net") {
        name = "Mojang Libraries"
    }
}

dependencies {
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("net.fabricmc:sponge-mixin:0.16.5+mixin.0.8.7")
    implementation("org.slf4j:slf4j-api:2.0.17")
    implementation("io.github.queerbric:pridelib:1.6.0-alpha.2+26.1-pre-2") {
        isTransitive = false
    }
    implementation("com.mojang:datafixerupper:9.0.19")
    compileOnly("org.jetbrains:annotations:26.1.0")
    implementation("org.ow2.asm:asm-commons:9.9.1")

    testRuntimeOnly("org.apache.logging.log4j:log4j-slf4j2-impl:2.25.2")
    testRuntimeOnly("org.ow2.asm:asm-commons:9.11.1")
    testRuntimeOnly("com.google.guava:guava:33.8.0-jre")
}

forgeInitInjector {
    modId = "pridespecial"
    stubPackage = "ER7bEax68TozOW9Y7J2hu"
    neoFlag("post_20_5")
    setClientEntrypoint("ygp/pridespecial/PrideSpecial")
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml")) {
        expand("version" to project.version)
    }

    from("LICENSE") {
        rename { "LICENSE_pridespecial" }
    }
}

java.withSourcesJar()

java.toolchain {
    languageVersion = JavaLanguageVersion.of(25)
    vendor = JvmVendorSpec.MICROSOFT
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.test {
    failOnNoDiscoveredTests.set(false)
}

fun supportedGameVersions() : Provider<List<String>> = provider {
    // Stable game versions, since 26.1
    val ret = mutableListOf(
        "26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4"
    )
    // Beta versions
    ret += listOf("26.4.1-rc-1")
    ret
}

private val mrToken = providers.environmentVariable("MR_TOKEN")
modrinth {
    token = mrToken
    projectId = "XiW3GKO0"
    versionNumber = project.version.toString()
    versionName = providers.gradleProperty("mr_version_name_template").map {
        it.format(project.version)
    }
    changelog = providers.gradleProperty("mr_changelog")
    file = tasks.jar.flatMap { it.archiveFile }
    additionalFiles.add(tasks["sourcesJar"])
    versionType = providers.gradleProperty("mr_version_type")
    gameVersions = supportedGameVersions()
    loaders = providers.gradleProperty("mr_supported_loaders").map {
        it.split(',').map(String::trim)
    }
    //dependencies = listOf()

    detectLoaders = false
    autoAddDependsOn = false
}

tasks.modrinth {
    doFirst {
        require(mrToken.isPresent) { "MR_TOKEN environment variable is not set" }
    }
}
