package smithy.scala.runtime

/**
  * A value that can't be written or read: a missing required member, a malformed input, a value
  * outside its type's range.
  */
final class SerializationException(message: String, cause: Throwable = null)
    extends RuntimeException(message, cause)
