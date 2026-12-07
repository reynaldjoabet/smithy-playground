package smithy.scala.runtime
package codecs

/**
  * How a protocol wants JSON written.
  *
  * @param useJsonName
  *   honour `@jsonName` (restJson1 does; awsJson and rpcv2Json don't)
  * @param useTimestampFormat
  *   honour `@timestampFormat` (awsJson does; rpcv2Json always uses epoch seconds)
  */
final case class JsonSettings(useJsonName: Boolean, useTimestampFormat: Boolean)
