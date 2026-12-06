package smithy.scala.runtime

import java.time.Instant

/**
  * The reading side: a codec positions a reader on one value at a time.
  */
trait ShapeReader {

  /**
    * True when the current value is absent or null.
    */
  def isNull: Boolean

  /**
    * Calls `onMember` for every member of `schema` present in the input. Names that aren't members
    * go to `onUnknown` (unions use it to record unknown variants); everything else is skipped.
    */
  def readStruct(schema: Schema, onUnknown: String => Unit = _ => ())(
      onMember: (Schema, ShapeReader) => Unit
  ): Unit

  def readList(schema: Schema)(onElement: ShapeReader => Unit): Unit
  def readMap(schema: Schema)(onEntry: (String, ShapeReader) => Unit): Unit

  def readBoolean(schema: Schema): Boolean
  def readByte(schema: Schema): Byte
  def readShort(schema: Schema): Short
  def readInteger(schema: Schema): Int
  def readLong(schema: Schema): Long
  def readFloat(schema: Schema): Float
  def readDouble(schema: Schema): Double
  def readBigInteger(schema: Schema): BigInt
  def readBigDecimal(schema: Schema): BigDecimal
  def readString(schema: Schema): String
  def readBlob(schema: Schema): Blob
  def readTimestamp(schema: Schema): Instant
  def readDocument(schema: Schema): Document

}
