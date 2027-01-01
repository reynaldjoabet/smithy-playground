package smithy.scala.runtime
package auth

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
  * The parsed `~/.aws/credentials` and `~/.aws/config`: profiles, and `[sso-session …]` sections.
  */
private[runtime] final case class ProfileFiles(
    profiles: Map[String, Map[String, String]],
    ssoSessions: Map[String, Map[String, String]],
    sources: List[Path]
)

private[runtime] object ProfileFiles {

  def home(env: Map[String, String]): Path =
    Paths.get(env.get("HOME").filter(_.nonEmpty).getOrElse(sys.props("user.home")))

  private def path(env: Map[String, String], variable: String, default: String): Path =
    env.get(variable).filter(_.nonEmpty) match {
      case Some(p) if p.startsWith("~/") => home(env).resolve(p.drop(2))
      case Some(p)                       => Paths.get(p)
      case None                          => home(env).resolve(".aws").resolve(default)
    }

  /**
    * The credentials file, then the config file.
    */
  def paths(env: Map[String, String]): List[Path] =
    List(
      path(env, "AWS_SHARED_CREDENTIALS_FILE", "credentials"),
      path(env, "AWS_CONFIG_FILE", "config")
    )

  def load(env: Map[String, String]): ProfileFiles = {
    val config      = path(env, "AWS_CONFIG_FILE", "config")
    val credentials = path(env, "AWS_SHARED_CREDENTIALS_FILE", "credentials")
    val fromConfig  = parse(config)
    // In the config file a profile is [profile name], except [default]; [sso-session name] is separate.
    val configProfiles = fromConfig.collect {
      case ("default", kv)                     => "default"                      -> kv
      case (s, kv) if s.startsWith("profile ") => s.stripPrefix("profile ").trim -> kv
    }
    val ssoSessions = fromConfig.collect {
      case (s, kv) if s.startsWith("sso-session ") => s.stripPrefix("sso-session ").trim -> kv
    }
    val credProfiles = parse(credentials)
    val names        = configProfiles.keySet ++ credProfiles.keySet
    ProfileFiles(
      names.iterator
        .map(n =>
          n -> (configProfiles.getOrElse(n, Map.empty) ++ credProfiles.getOrElse(n, Map.empty))
        )
        .toMap,
      ssoSessions,
      List(credentials, config)
    )
  }

  /**
    * INI as the AWS CLI reads it: `[section]`, `key = value`, `#` and `;` comments. An indented
    * line after a key with no value is a sub-property (`s3 =` then `  signature_version = s3v4`);
    * those are skipped.
    */
  def parse(file: Path): Map[String, Map[String, String]] =
    if (!Files.isRegularFile(file)) Map.empty
    else {
      val sections = scala.collection.mutable.LinkedHashMap.empty[String, Map[String, String]]
      var current  = Option.empty[String]
      Files.readAllLines(file, UTF_8).forEach { raw =>
        val line    = raw.stripTrailing()
        val trimmed = line.trim
        if (
          trimmed.isEmpty || trimmed.startsWith("#") || trimmed.startsWith(";") || raw.headOption
            .exists(_.isWhitespace)
        ) ()
        else if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
          val name = trimmed.drop(1).dropRight(1).trim
          current = Some(name)
          sections.getOrElseUpdate(name, Map.empty): Unit
        } else
          for {
            section <- current
            eq       = trimmed.indexOf('=') if eq > 0
          } {
            val key   = trimmed.take(eq).trim
            val value = trimmed.drop(eq + 1).trim
            sections(section) = sections(section) + (key -> value)
          }
      }
      sections.toMap
    }

}
