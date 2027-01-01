package smithy.scala.runtime

/**
  * Narrows an integer that was read to a Smithy `byte`, `short` or `integer`. A value outside the
  * range is an error: `toByte` would keep the lowest bits and turn 300 into 44.
  */
private[runtime] object IntegerRange {

  def byte(schema: Schema, value: Long): Byte =
    if (value.isValidByte) value.toByte else outOfRange(schema, "a byte", value.toString)

  def short(schema: Schema, value: Long): Short =
    if (value.isValidShort) value.toShort else outOfRange(schema, "a short", value.toString)

  def integer(schema: Schema, value: Long): Int =
    if (value.isValidInt) value.toInt else outOfRange(schema, "an integer", value.toString)

  def outOfRange(schema: Schema, expected: String, value: String): Nothing =
    throw new SerializationException(s"Expected $expected for ${schema.id}, got $value")

}
