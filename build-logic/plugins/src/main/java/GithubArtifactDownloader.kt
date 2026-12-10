import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

/**
 * Downloads and extracts the most recent GitHub Actions artifact for a given workflow.
 *
 * @param workflowId The unique identifier of the GitHub Actions workflow whose artifact will be fetched.
 * @param workingDir The target directory where the downloaded ZIP file will be extracted.
 */
fun downloadGithubArtifact(
  workflowId: String,
  workingDir: File,
) {
  val githubToken = System.getenv("MGO_GITHUB_PAT") ?: throw IllegalStateException("Missing env MGO_GITHUB_PAT")
  val client =
    HttpClient
      .newBuilder()
      .followRedirects(HttpClient.Redirect.NEVER)
      .build()

  val workflowsResponse =
    client.get(
      url = "https://api.github.com/repos/minvws/nl-mgo-app-web-private/actions/workflows/$workflowId/runs?branch=main&status=success",
      githubToken = githubToken,
      followRedirects = false,
    )
  val workflowResponseJson = JSONObject(workflowsResponse.body)
  val workflowRunId = workflowResponseJson.getJSONArray("workflow_runs").getJSONObject(0).getBigInteger("id")

  val artifactsResponse =
    client.get(
      url = "https://api.github.com/repos/minvws/nl-mgo-app-web-private/actions/runs/$workflowRunId/artifacts",
      githubToken = githubToken,
      followRedirects = false,
    )
  val artifactsResponseJson = JSONObject(artifactsResponse.body)
  val artifactId = artifactsResponseJson.getJSONArray("artifacts").getJSONObject(0).getBigInteger("id")

  val artifactResponse =
    client.get(
      url = "https://api.github.com/repos/minvws/nl-mgo-app-web-private/actions/artifacts/$artifactId/zip",
      githubToken = githubToken,
      followRedirects = true,
    )

  val zipFile = File(workingDir, "artifact.zip")
  artifactResponse.stream.use { inputStream ->
    FileOutputStream(zipFile).use { outputStream ->
      inputStream.copyTo(outputStream)
    }
  }
  unzip(zipFile, workingDir)
  zipFile.delete()

  val tarFile = workingDir.listFiles()?.first { file -> file.extension == "gz" }!!
  extractTarGz(tarFile, workingDir)
  tarFile.delete()
}

private data class GithubResponse(
  val body: String,
  val stream: java.io.InputStream,
)

private fun HttpClient.get(
  url: String,
  githubToken: String,
  followRedirects: Boolean,
): GithubResponse {
  var current = url
  var sendAuthorization = true
  repeat(5) {
    val request =
      HttpRequest
        .newBuilder(URI.create(current))
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "nl-mgo-app-android")
        .apply {
          if (sendAuthorization) {
            header("Authorization", "Bearer $githubToken")
          }
        }.GET()
        .build()
    val response = send(request, HttpResponse.BodyHandlers.ofInputStream())
    if (followRedirects && response.statusCode() in 300..399) {
      val location =
        response
          .headers()
          .firstValue("Location")
          .orElseThrow { IllegalStateException("Redirect without location from $current") }
      response.body().close()
      current = URI.create(current).resolve(location).toString()
      sendAuthorization = false
      return@repeat
    }
    if (response.statusCode() !in 200..299) {
      val error = response.body().bufferedReader().use { it.readText() }
      throw IllegalStateException("Failed to download github artifact: $error")
    }
    val stream = response.body()
    return if (followRedirects) {
      GithubResponse(body = "", stream = stream)
    } else {
      GithubResponse(body = stream.bufferedReader().use { it.readText() }, stream = stream)
    }
  }
  throw IllegalStateException("Too many redirects for $url")
}
