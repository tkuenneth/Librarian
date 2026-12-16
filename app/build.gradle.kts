import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.util.UUID
import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.aboutLibraries.android)
    alias(libs.plugins.baselineprofile)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

android {
    namespace = "dev.tkuenneth.librarian"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "dev.tkuenneth.librarian"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = providers.gradleProperty("release.versionCode").map(String::toInt).getOrElse(5)
        versionName = providers.gradleProperty("release.versionName").getOrElse("0.0.5")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["notAnnotation"] = "dev.tkuenneth.librarian.backup.BackupRoundTrip"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            optimization {
                enable = true
            }
        }
        create("nonMinifiedRelease") {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    testOptions {
        animationsDisabled = true
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                test.inputs.dir(rootProject.file("third_party"))
                    .withPathSensitivity(PathSensitivity.RELATIVE)
                    .withPropertyName("thirdPartyLicenses")
                test.inputs.dir(layout.projectDirectory.dir("src/release/generated/baselineProfiles"))
                    .withPathSensitivity(PathSensitivity.RELATIVE)
                    .withPropertyName("baselineProfiles")
            }
        }
        screenshotTests.create("screenshotTest") {
            engineVersion = libs.versions.screenshot.get()
            targetVariants.add("debug")
            dependencies {
                implementation(libs.androidx.ui.tooling)
                implementation(libs.screenshot.validation.api)
                implementation(libs.androidx.ui.test)
            }
        }
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    jvmToolchain(21)
}

abstract class GenerateAboutLibrariesConfig : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val thirdParty: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val androidLibraries: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val config: DirectoryProperty

    @TaskAction
    fun generate() {
        val libraries = config.get().dir("libraries").asFile
        val licenses = config.get().dir("licenses").asFile
        config.get().asFile.deleteRecursively()
        libraries.mkdirs()
        licenses.mkdirs()
        thirdParty.get().asFile.listFiles(File::isDirectory).orEmpty().forEach { component ->
            File(component, LIBRARY).copyTo(File(libraries, "${component.name}.json"))
            val text = component.listFiles { file -> file.isFile && !file.isHidden && file.name !in setOf(LIBRARY, LICENSE) }.orEmpty().single()
            val details = JsonSlurper().parse(File(component, LICENSE)) as Map<*, *>
            File(licenses, "${component.name}.json").writeText(JsonOutput.toJson(details + ("content" to text.readText())))
        }
        val noticesByComponent = androidLibraries.files.flatMap(::bundledNotices).groupBy(Notice::component).toSortedMap()
        noticesByComponent.entries.forEachIndexed { index, (component, notices) ->
            val texts = notices.map(Notice::text).distinctBy { it.split(Regex("\\s+")) }
            val hashes = texts.map { text ->
                val hash = "notice-${UUID.nameUUIDFromBytes(text.toByteArray())}"
                File(licenses, "$hash.json").writeText(JsonOutput.toJson(mapOf("hash" to hash, "name" to NOTICE_NAME, "content" to text)))
                hash
            }
            val library = mapOf("uniqueId" to "third-party-notice:$component", "name" to component, "licenses" to hashes)
            File(libraries, "notice-$index.json").writeText(JsonOutput.toJson(library))
        }
    }

    private fun bundledNotices(androidLibrary: File): List<Notice> = ZipFile(androidLibrary).use { archive ->
        fun read(name: String) = archive.getEntry(name)?.let { entry -> archive.getInputStream(entry).use { it.readBytes() } }
        val index = read("third_party_licenses.json")
        if (index != null) {
            val texts = checkNotNull(read("third_party_licenses.txt")) { "${androidLibrary.name} has no license texts" }
            (JsonSlurper().parse(index) as Map<*, *>).map { (component, position) ->
                val (start, length) = (position as Map<*, *>).let { it["start"] as Int to it["length"] as Int }
                Notice(component.toString(), texts.decodeToString(start, start + length).trim('\n'))
            }
        } else {
            read("THIRD_PARTY_NOTICE.txt")?.decodeToString()?.let(::splitByComponent).orEmpty()
        }
    }

    private fun splitByComponent(notices: String): List<Notice> {
        val text = "\n\n" + notices.replace("\r\n", "\n").replace(Regex("[ \\t]+\n"), "\n")
        val separator = if (SEPARATOR_LINE in text) SEPARATOR_LINE else COMPONENT_HEADING
        return text.split(separator).map { it.trim('\n') }.filter(String::isNotEmpty).map {
            Notice(it.substringBefore('\n').removeSuffix(":"), it.substringAfter('\n').trim('\n'))
        }
    }

    private data class Notice(val component: String, val text: String)

    private companion object {
        const val LIBRARY = "library.json"
        const val LICENSE = "license.json"
        const val NOTICE_NAME = "Third-party notice"
        val SEPARATOR_LINE = Regex("\n={17}\n")
        val COMPONENT_HEADING = Regex("(?:\n{3,}(?=\\S[^\n]*:\n\n)|\n\n(?=\\S[^\n]*:\n\n\n))(?!From |Files:)")
    }
}

val generateAboutLibrariesConfig = tasks.register<GenerateAboutLibrariesConfig>("generateAboutLibrariesConfig") {
    thirdParty = rootProject.layout.projectDirectory.dir("third_party")
    config = layout.buildDirectory.dir("generated/aboutLibrariesConfig")
}

androidComponents {
    onVariants(selector().withName("release")) { variant ->
        val androidLibraries = variant.runtimeConfiguration.incoming.artifactView {
            attributes { attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "aar") }
        }.files
        generateAboutLibrariesConfig.configure { this.androidLibraries.from(androidLibraries) }
    }
    onVariants(selector().withBuildType("nonMinifiedRelease")) { variant ->
        variant.sources.manifests.addStaticManifestFile("src/nonMinifiedRelease/AndroidManifest.xml")
    }
}

aboutLibraries {
    collect {
        configPath = generateAboutLibrariesConfig.flatMap { it.config }
    }
}

baselineProfile {
    filter {
        exclude("dev.tkuenneth.librarian.profile.**")
    }
}

dependencies {
    baselineProfile(project(":baselineprofile"))
    implementation(libs.androidx.profileinstaller)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.adaptive.navigation.suite)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.coil.compose)
    implementation(libs.aboutlibraries.core)
    implementation(libs.aboutlibraries.compose.m3)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigationevent)
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.compose)
    implementation(libs.kotlinx.coroutines.guava)
    constraints {
        implementation(libs.guava) {
            because("CameraX 1.7.0 asks for Guava 33.2.1, which lacks the j2objc annotations R8 needs (google/guava#7397)")
        }
    }

    implementation(libs.litertlm.android)
    constraints {
        implementation(libs.androidx.work.runtime) {
            because("LiteRT-LM 0.20.1 brings WorkManager 2.9.1 with Room 2.5.0, whose keep rules lose the database constructor in R8 (b/392657750)")
        }
    }
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.sqlite.framework)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.androidx.lifecycle.runtime.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)

    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.sqlite.bundled)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.lifecycle.runtime.testing)
    androidTestImplementation(libs.truth)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.uiautomator)
}
