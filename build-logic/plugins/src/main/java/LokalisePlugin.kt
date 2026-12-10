import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.zip.ZipInputStream

class LokalisePlugin : Plugin<Project> {
  override fun apply(project: Project) {
    project.tasks.register("updateCopy") {
      doLast {
        val projectId =
          System.getenv("MGO_LOKALISE_PROJECT_ID")
            ?: throw GradleException("Missing MGO_LOKALISE_PROJECT_ID")
        val apiToken =
          System.getenv("MGO_LOKALISE_API_TOKEN")
            ?: throw GradleException("Missing MGO_LOKALISE_API_TOKEN")

        val downloadDir = File(project.rootDir, "framework/copy/src/main/res/")
        if (!downloadDir.exists()) {
          downloadDir.mkdirs()
        }

        println("Downloading copy from Lokalise...")
        val client = HttpClient.newHttpClient()

        val requestJson =
          JSONObject().apply {
            put("format", "xml")
            put("bundle_structure", "values-%LANG_ISO%/strings.xml")
            put("replace_breaks", false)
            put("export_empty_as", "base")
            put("export_sort", "first_added")
            put("original_filenames", false)
          }

        val downloadLinkRequest =
          HttpRequest
            .newBuilder()
            .uri(URI.create("https://api.lokalise.com/api2/projects/$projectId/files/download"))
            .header("X-Api-Token", apiToken)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestJson.toString()))
            .build()

        val downloadLinkResponse = client.send(downloadLinkRequest, HttpResponse.BodyHandlers.ofString())
        if (downloadLinkResponse.statusCode() !in 200..299) {
          throw GradleException("Failed to connect to Lokalise: ${downloadLinkResponse.body()}")
        }

        val downloadUrl = JSONObject(downloadLinkResponse.body()).getString("bundle_url")
        val downloadRequest =
          HttpRequest
            .newBuilder()
            .uri(URI.create(downloadUrl))
            .GET()
            .build()

        val downloadResponse = client.send(downloadRequest, HttpResponse.BodyHandlers.ofInputStream())
        if (downloadResponse.statusCode() !in 200..299) {
          throw GradleException("Failed to download copy from Lokalise: HTTP ${downloadResponse.statusCode()}")
        }

        val zipFile = File(downloadDir, "lokalise_files.zip")
        downloadResponse.body().use { inputStream ->
          FileOutputStream(zipFile).use { outputStream ->
            inputStream.copyTo(outputStream)
          }
        }
        unzip(zipFile, downloadDir)
        zipFile.delete()
        println("Successfully updated copy")
      }
    }
  }

  private fun unzip(
    zipFile: File,
    targetDir: File,
  ) {
    ZipInputStream(zipFile.inputStream()).use { zipInputStream ->
      var entry = zipInputStream.nextEntry
      while (entry != null) {
        val file = File(targetDir, entry.name)
        if (entry.isDirectory) {
          file.mkdirs()
        } else {
          file.parentFile?.mkdirs()
          FileOutputStream(file).use { outputStream ->
            zipInputStream.copyTo(outputStream)
          }
        }
        zipInputStream.closeEntry()
        entry = zipInputStream.nextEntry
      }
    }
  }
}
