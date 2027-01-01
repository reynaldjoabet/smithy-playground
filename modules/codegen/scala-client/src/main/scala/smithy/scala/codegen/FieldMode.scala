package smithy.scala.codegen

/**
  * Whether a constructor parameter has to be passed, and its default value when it doesn't.
  */
private[codegen] enum FieldMode derives CanEqual {

  case Required
  case Optional
  case Default(expr: String)

}
