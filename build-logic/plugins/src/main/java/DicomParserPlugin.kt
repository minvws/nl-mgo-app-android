import io.kjson.JSON
import io.kjson.pointer.JSONPointer
import net.pwall.json.schema.codegen.CodeGenerator
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class DicomParserPlugin : Plugin<Project> {
  override fun apply(target: Project) {
    target.tasks.register("updateDicomParser") {
      // Files are downloaded to this directory
      val workingDir = File(target.rootDir, "dicomParserTmp")
      workingDir.mkdir()

      // Step 1: Download files
      downloadGithubArtifact(workflowId = "286745966", workingDir = workingDir)

      // Step 2: Move files
      target.moveFiles(workingDir)

      // Step 3: Generate kotlin classes
      target.generateKotlinClasses(workingDir)

      // Step 3: Clean up
      workingDir.deleteRecursively()
    }
  }

  private fun Project.moveFiles(workingDir: File) {
    // Move version.json to correct location
    val targetVersionFile = File(workingDir, "version.json")
    println("Downloaded dicom parser configuration files. Version: ${targetVersionFile.readText()}")
    val destinationVersionFile = File(project.rootDir, "data/dicom/src/main/assets/version.json")
    targetVersionFile.copyTo(destinationVersionFile, overwrite = true)

    // Move mgo-dicom-api.iife.js to correct location
    val targetJsFile = File(workingDir, "mgo-dicom-api.iife.js")
    val destinationJsFileMain = File(project.rootDir, "data/dicom/src/main/assets/mgo-dicom-api.iife.js")
    val destinationJsFileTest = File(project.rootDir, "data/dicom/src/testFixtures/resources/mgo-dicom-api.iife.js")
    targetJsFile.copyTo(destinationJsFileMain, overwrite = true)
    targetJsFile.copyTo(destinationJsFileTest, overwrite = true)
  }

  private fun Project.generateKotlinClasses(workingDir: File) {
    // Delete old generated kotlin classes
    val kotlinClassesDir = File(project.rootDir, "data/dicom/src/main/java/nl/rijksoverheid/mgo/data/dicom/models")
    kotlinClassesDir.deleteRecursively()

    val jsonSchemaFile = File(workingDir, "mgo-dicom-api.schema.json")
    val jsonSchema = JSONObject(jsonSchemaFile.readText())

    // Generate kotlin classes based on the json schema
    CodeGenerator().apply {
      basePackageName = "nl.rijksoverheid.mgo.data.dicom.models"
      baseDirectoryName = File(project.rootDir, "data/dicom/src/main/java").path
      configure(File(project.rootDir, "build-logic/plugins/resources/json-schema-config.json"))
      generateAll(JSON.parseNonNull(jsonSchema.toString()), JSONPointer("/definitions"))
    }
  }
}
