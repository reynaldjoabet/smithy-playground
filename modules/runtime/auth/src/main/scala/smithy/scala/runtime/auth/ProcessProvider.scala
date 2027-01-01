package smithy.scala.runtime
package auth

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Duration
import java.util.concurrent.TimeUnit
import java.util.Locale

import scala.annotation.tailrec

private[auth] object ProcessProvider {

  import CredentialSupport.*
  // ---------------------------------------------------------------------------------------------
  // credential_process
  // ---------------------------------------------------------------------------------------------

  /**
    * How often a running command's output is taken. Its exit is noticed at once.
    */
  private val PollInterval = Duration.ofMillis(10)

  /**
    * Runs `command` through the shell and reads the JSON it prints: `Version` 1, `AccessKeyId`,
    * `SecretAccessKey`, and optional `SessionToken` and `Expiration`. The command, and anything it
    * started, is killed when it hasn't finished within `timeout`. A background process it leaves
    * behind when it exits is neither waited for nor killed.
    */
  def credentialProcess(
      command: String,
      profileName: String = "credential_process",
      timeout: Duration = Duration.ofMinutes(1)
  ): Credentials = {
    val shell =
      if (sys.props("os.name").toLowerCase(Locale.ROOT).contains("win"))
        List("cmd.exe", "/C", command)
      else List("sh", "-c", command)
    val proc     = new ProcessBuilder(shell*).redirectInput(ProcessBuilder.Redirect.INHERIT).start()
    val deadline = System.nanoTime() + timeout.toNanos

    val stdout = new ByteArrayOutputStream()
    val stderr = new ByteArrayOutputStream()

    // Takes what is there and never waits for more. A read that waits for the end of the output would also wait for
    // a background process the command left behind, which holds the same pipe.
    def take(from: InputStream, to: ByteArrayOutputStream): Unit =
      to.write(from.readNBytes(from.available()))

    // Taking the output while waiting keeps a chatty process from filling a pipe and blocking.
    @tailrec
    def finish(): Unit = {
      val left   = math.max(0L, deadline - System.nanoTime())
      val exited = proc.waitFor(math.min(left, PollInterval.toNanos), TimeUnit.NANOSECONDS)
      take(proc.getInputStream, stdout)
      take(proc.getErrorStream, stderr)
      if (!exited) {
        if (left == 0L)
          throw new CredentialsException(
            s"profile [$profileName]: credential_process timed out after $timeout"
          )
        finish()
      }
    }

    try finish()
    catch {
      case e: IOException =>
        throw new CredentialsException(
          s"profile [$profileName]: cannot read credential_process's output: $e",
          e
        )
    } finally if (proc.isAlive) killTree(proc.toHandle)
    if (proc.exitValue() != 0)
      throw new CredentialsException(
        s"profile [$profileName]: credential_process exited with ${proc.exitValue()}: ${stderr.toString(UTF_8).trim}"
      )
    val fields = CredentialJson.flat(stdout.toByteArray)
    if (!fields.get("Version").contains("1"))
      throw new CredentialsException(
        s"profile [$profileName]: credential_process printed Version ${fields.getOrElse("Version", "(none)")}, not 1"
      )
    fromJson(fields, s"profile [$profileName] credential_process", token = "SessionToken")
  }

  /**
    * Kills a process, then what it started. In the other order a shell sees its command end, and
    * goes on with the next one before it is killed itself.
    */
  private def killTree(process: ProcessHandle): Unit = {
    // Listed first: once their parent is gone, nothing says whose children they were.
    val children = process.children().toList
    process.destroyForcibly(): Unit
    children.forEach(killTree(_))
  }

}
