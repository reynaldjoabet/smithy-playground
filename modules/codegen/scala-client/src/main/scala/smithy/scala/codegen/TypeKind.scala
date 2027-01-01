package smithy.scala.codegen

/**
  * What a shape is in Scala, as far as its name, schema and default value are concerned.
  */
private[codegen] enum TypeKind derives CanEqual {

  case Simple(method: String, scalaType: String, prelude: String)
  case Opaque(name: String, base: TypeKind.Simple)
  case EnumK(name: String)
  case IntEnumK(name: String)
  case Aggregate(name: String)
  case InlineCollection(scalaType: String)
  case UnitK

}
