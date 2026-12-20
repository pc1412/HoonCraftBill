plugins { java }
group = "net.hooncraft"
version = "2.0.2-26.4.1-alpha1"
repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.codemc.io/repository/creatorfromhell/") {
        content { includeGroup("net.milkbowl.vault") }
    }
}
dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.79-alpha")
    compileOnly("net.milkbowl.vault:VaultUnlockedAPI:2.21") {
        // VaultUnlocked is supplied by the server; Paper supplies Bukkit.
        isTransitive = false
    }
}
java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }
tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("plugin.yml") { expand("version" to project.version) }
}

val legacyCompatibilityTest by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("net.hooncraft.hooncraftbill.LegacyCompatibilityTest")
    javaLauncher.set(javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
    })
}
tasks.check { dependsOn(legacyCompatibilityTest) }
