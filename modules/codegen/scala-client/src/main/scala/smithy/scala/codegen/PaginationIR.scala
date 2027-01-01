package smithy.scala.codegen

/**
  * How an operation's paginator gets the next page: the output field that holds the token, and the
  * input field it goes back in. `conversion` turns the output token into `tokenType`, when needed.
  */
private[codegen] final case class PaginationIR(
    input: String,
    tokenType: String,
    output: String,
    optional: Boolean,
    conversion: Option[String]
)
