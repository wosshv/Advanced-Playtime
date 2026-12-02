plugins {
    java
    id("com.gradleup.shadow") version "9.3.1"
}

group = property("pluginGroup").toString()
version = property("pluginVersion").toString()

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    maven("https://repo.opencollab.dev/main/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:${property("paperApiVersion")}")
    compileOnly("me.clip:placeholderapi:${property("placeholderApiVersion")}")
    compileOnly("org.geysermc.floodgate:api:${property("floodgateApiVersion")}")
    implementation("com.zaxxer:HikariCP:${property("hikariVersion")}")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(property("javaVersion").toString().toInt())
    }

    processResources {
        val props = mapOf("version" to project.version.toString())
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    shadowJar {
        archiveBaseName.set("AdvancedPlaytime")
        archiveClassifier.set("")
        relocate("com.zaxxer.hikari", "id.advancedplaytime.libs.hikari")
        minimize()
    }

    build {
        dependsOn(shadowJar)
    }
}
