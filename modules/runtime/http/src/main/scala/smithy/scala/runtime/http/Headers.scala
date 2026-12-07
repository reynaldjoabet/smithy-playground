package smithy.scala.runtime
package http

/**
  * Header names compare case-insensitively; order is kept. Entries are named tuples.
  */
final case class Headers(entries: Vector[(name: String, value: String)]) {

  def get(name: String): Option[String] = entries.find(_.name.equalsIgnoreCase(name)).map(_.value)

  def set(name: String, value: String): Headers =
    Headers(entries.filterNot(_.name.equalsIgnoreCase(name)).appended((name = name, value = value)))

  override def toString: String =
    entries.map(e => s"${e.name}: ${e.value}").mkString("Headers(", ", ", ")")

}

object Headers {

  val empty: Headers = Headers(Vector.empty)

  def apply(pairs: (String, String)*): Headers = Headers(
    pairs.toVector.map((n, v) => (name = n, value = v))
  )

}
