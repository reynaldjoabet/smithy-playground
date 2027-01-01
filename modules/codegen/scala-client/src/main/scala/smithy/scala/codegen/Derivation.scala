package smithy.scala.codegen

/**
  * Which compile-time derivation the generated `given codec`s call:
  *   - `Hearth` (the default): `smithy.scala.hearth.HearthCodec` from the `hearth` module (a Hearth
  *     macro), so generated code needs that module, Hearth and its Cross Quotes plugin;
  *   - `Mirror`: the runtime's own `ShapeCodec.struct` / `union` / `enumValues` (Scala 3 `Mirror`s
  *     and inline code), which needs nothing beyond the runtime.
  */
enum Derivation(val struct: String, val union: String, val enumValues: String) derives CanEqual {

  case Mirror
      extends Derivation("rt.ShapeCodec.struct", "rt.ShapeCodec.union", "rt.ShapeCodec.enumValues")

  case Hearth
      extends Derivation(
        "smithy.scala.hearth.HearthCodec.derived",
        "smithy.scala.hearth.HearthCodec.derived",
        "smithy.scala.hearth.HearthCodec.enumValues"
      )

}

object Derivation {

  def parse(name: String): Derivation = name.toLowerCase(java.util.Locale.ROOT) match {
    case "mirror" => Mirror
    case "hearth" => Hearth
    case other    =>
      throw new IllegalArgumentException(s"derivation must be mirror or hearth, not $other")
  }

}
