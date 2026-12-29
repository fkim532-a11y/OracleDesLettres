import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// La clé de signature : ses mots de passe vivent dans keystore.properties, à la
// racine, ignoré par git (22/11/2026). Sans ce fichier, la version publiée sort
// non signée ; la version de développement n'en a pas besoin.
val proprietesDeLaCle = Properties().apply {
    val fichier = rootProject.file("keystore.properties")
    if (fichier.exists()) fichier.inputStream().use { load(it) }
}

android {
    namespace = "com.kim.oraclelettres"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.kim.oraclelettres"
        minSdk = 26
        targetSdk = 37
        versionCode = 7
        versionName = "1.0.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Room écrit le schéma de la base dans app/schemas : c'est ce qui permettra
        // d'écrire une migration sûre quand le modèle évoluera.
        ksp { arg("room.schemaLocation", "$projectDir/schemas") }
    }

    signingConfigs {
        if (proprietesDeLaCle.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(proprietesDeLaCle.getProperty("storeFile"))
                storePassword = proprietesDeLaCle.getProperty("storePassword")
                keyAlias = proprietesDeLaCle.getProperty("keyAlias")
                keyPassword = proprietesDeLaCle.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // « ./gradlew installDebug -Pvideo » : la version de test sans ses fonctions d'essai (lien « Essai »,
        // appui long de Mon ciel ; l'appui long du démarrage reste), pour filmer une présentation ; même signature, s'installe par-dessus (24/11)
        debug {
            if (project.hasProperty("video")) isDebuggable = false
            // « ./gradlew installDebug -Pessai » : une copie séparée « Oracle (essai) », à côté de la version
            // du Play Store, sans toucher à ses données (29/12)
            if (project.hasProperty("essai")) {
                applicationIdSuffix = ".essai"
                versionNameSuffix = "-essai"
            }
            // l'appui long qui rejoue le démarrage reste actif dans la version « vidéo »
            resValue("bool", "video_build", project.hasProperty("video").toString())
        }
        release {
            resValue("bool", "video_build", "false")
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // Build reproductible F-Droid (07/12) : ne pas inscrire le commit git dans l'APK
            vcsInfo {
                include = false
            }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        resValues = true   // video_build (version « vidéo », 24/11)
    }
    if (project.hasProperty("essai")) sourceSets.getByName("debug").res.directories.add("src/essai/res")
    bundle {
        // Sans ça, Play ne livre que la langue du téléphone : les pastilles Français / English
        // des Réglages n'ont alors aucun texte de l'autre langue à charger (vécu sur Marie, 12/10)
        language {
            enableSplit = false
        }
    }
    dependenciesInfo {
        // Bloc chiffré de Google dans la signature de l'APK : F-Droid le refuse (07/12)
        includeInApk = false
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)   // vrai org.json pour les tests (celui d'Android n'est qu'une coquille hors du téléphone)
    testImplementation(libs.icu4j)      // le calendrier hébreu d'ICU pour les tests (celui d'Android ne tourne que sur le téléphone)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}