package smithy.scala.runtime
package auth

import java.time.Duration
import java.time.Instant

private[auth] object CredentialCache {

  /**
    * Keeps the credentials, and fetches new ones before they expire, as the AWS SDK for Java's
    * `CachedSupplier` does:
    *   - Credentials without an expiration (long-term keys) are fetched once.
    *   - From `refreshBefore` their expiration, one call refreshes them while the others keep
    *     getting the current ones (the SDK's default `OneCallerBlocks`). If the refresh fails, the
    *     current credentials are kept and a later call tries again.
    *   - When there are none yet, or they have expired, calls wait for one fetch.
    *
    * @param background
    *   where the refresh in the window runs: on the calling thread by default, or
    *   [[CredentialsProvider.refreshThread]] so no call waits (the SDK's opt-in
    *   `asyncCredentialUpdateEnabled`)
    */
  def cached(
      provider: CredentialsProvider,
      refreshBefore: Duration = Duration.ofMinutes(5),
      clock: () => Instant = () => Instant.now(),
      background: Runnable => Unit = _.run()
  ): CredentialsProvider = new CredentialsProvider {
    @volatile private var current: Option[Credentials] = None
    private val refreshing                             = new java.util.concurrent.atomic.AtomicBoolean(false)

    private def fresh(c: Credentials): Boolean =
      c.expiration.forall(e => clock().isBefore(e.minus(refreshBefore)))
    private def valid(c: Credentials): Boolean = c.expiration.forall(e => clock().isBefore(e))

    def resolve(): Credentials = current match {
      case Some(c) if fresh(c) => c
      case Some(c) if valid(c) =>
        refresh()
        current.filter(valid).getOrElse(c)
      case _ => fetchNow()
    }

    /**
      * Starts a refresh unless one is running. A failure keeps the current credentials.
      */
    private def refresh(): Unit =
      if (refreshing.compareAndSet(false, true))
        try
          background { () =>
            try current = Some(provider.resolve())
            catch { case _: RuntimeException => () }
            finally refreshing.set(false)
          }
        catch { case e: Throwable => refreshing.set(false); throw e }

    private def fetchNow(): Credentials = synchronized {
      current match {
        case Some(c) if valid(c) => c // another thread fetched them while this one waited
        case _                   =>
          val c = provider.resolve()
          current = Some(c)
          c
      }
    }
  }

  /**
    * For [[cached]]: runs each refresh on its own daemon thread, which never keeps the JVM alive.
    */
  val refreshThread: Runnable => Unit = r => {
    val t = new Thread(r, "smithy-credentials-refresh")
    t.setDaemon(true)
    t.start()
  }

}
