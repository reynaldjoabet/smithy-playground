package smithy.scala.runtime

/**
  * Everything the pipeline needs to call one operation. Generated once per operation.
  */
final class Operation[I, O](
    val id: ShapeId,
    inputCodec: SchemaCodec[I],
    outputCodec: SchemaCodec[O],
    val errors: TypeRegistry,
    val authSchemes: List[String],
    val traits: Traits
) {

  def name: String         = id.name
  def inputSchema: Schema  = inputCodec.schema
  def outputSchema: Schema = outputCodec.schema

  def writeInput(writer: ShapeWriter, value: I): Unit =
    inputCodec.write(writer, inputCodec.schema, value)

  def readOutput(reader: ShapeReader): O = outputCodec.read(reader, outputCodec.schema)

  /**
    * The reverse directions, for servers and for protocol tests that build an input from the model.
    */
  def readInput(reader: ShapeReader): I = inputCodec.read(reader, inputCodec.schema)

  def writeOutput(writer: ShapeWriter, value: O): Unit =
    outputCodec.write(writer, outputCodec.schema, value)

}

object Operation {

  /**
    * The input and output codecs come from context bounds, named with `as`. `traits` are the
    * operation's runtime traits, such as `@http` for the HTTP binding protocols; most operations
    * have none.
    */
  def of[I: SchemaCodec as in, O: SchemaCodec as out](
      id: ShapeId,
      errors: TypeRegistry,
      authSchemes: List[String],
      traits: Traits = Traits.empty
  ): Operation[I, O] =
    new Operation(id, in, out, errors, authSchemes, traits)

}
