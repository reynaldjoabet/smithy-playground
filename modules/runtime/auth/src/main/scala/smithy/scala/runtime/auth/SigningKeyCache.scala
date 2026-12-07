package smithy.scala.runtime
package auth

import java.time.Instant
import java.util.concurrent.locks.StampedLock
import java.util.LinkedHashMap
import java.util.Map as JMap

/**
  * SigV4 signing keys, kept for the UTC day they were derived for. A key depends only on the secret
  * key, the date, the region and the service, so deriving it (four HMACs) once a day per scope is
  * enough. This follows aws-sdk-java-v2's `V4SigningKeyCache`: keyed on (secret, region, service),
  * one shared instance of at most 300 entries, the oldest entry dropped first, and copies handed
  * out so no caller can change the cached key.
  */
private[auth] final class SigningKeyCache(maxSize: Int) {

  require(maxSize > 0, "maxSize must be positive")

  import SigningKeyCache.*

  // Insertion order: a get doesn't reorder the map, so reads can share the lock.
  private val store = new LinkedHashMap[Key, Entry] {
    override def removeEldestEntry(eldest: JMap.Entry[Key, Entry]): Boolean = this.size() > maxSize
  }

  private val lock = new StampedLock()

  /**
    * The key for `key` on the day of `at`, or `None` when it isn't cached for that day.
    */
  def get(key: Key, at: Instant): Option[Array[Byte]] = {
    val stamp = lock.readLock()
    val entry =
      try store.get(key)
      finally lock.unlockRead(stamp)
    Option(entry).filter(_.day == day(at)).map(_.signingKey.clone())
  }

  def put(key: Key, signingKey: Array[Byte], at: Instant): Unit = {
    val entry = Entry(signingKey.clone(), day(at))
    val stamp = lock.writeLock()
    try store.put(key, entry): Unit
    finally lock.unlockWrite(stamp)
  }

  private[auth] def size: Int = {
    val stamp = lock.readLock()
    try store.size()
    finally lock.unlockRead(stamp)
  }

}

private[auth] object SigningKeyCache {

  final case class Key(secretAccessKey: String, region: String, service: String) {
    // Never print the secret.
    override def toString: String = s"Key(<secret>, $region, $service)"
  }

  private final class Entry(val signingKey: Array[Byte], val day: Long)

  val MaxSize = 300

  /**
    * The cache every client in the process shares.
    */
  val shared = new SigningKeyCache(MaxSize)

  private def day(at: Instant): Long = Math.floorDiv(at.getEpochSecond, 86400L)

}
