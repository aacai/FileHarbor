plugins { alias(libs.plugins.kotlinJvm) }
dependencies {
    implementation(project(":workbench-core"))
    implementation("org.postgresql:postgresql:42.7.15")
    implementation(libs.kotlinx.coroutinesSwing)
    testImplementation(libs.kotlin.test)
}

tasks.test {
    if (System.getenv("DBVIEWER_PG_TEST_PASSWORD") != null) outputs.upToDateWhen { false }
}
