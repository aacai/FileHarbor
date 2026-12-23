plugins { alias(libs.plugins.kotlinJvm) }
dependencies {
    implementation(project(":workbench-core"))
    implementation("com.mysql:mysql-connector-j:9.2.0")
    implementation(libs.kotlinx.coroutinesSwing)
    testImplementation(libs.kotlin.test)
}

tasks.test {
    if (System.getenv("DBVIEWER_TEST_PASSWORD") != null) outputs.upToDateWhen { false }
}
