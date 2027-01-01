package example

import java.net.InetSocketAddress
import java.net.Socket

import scala.util.Using

import smithy.scala.runtime.*

/**
  * Specs that run the generated clients against the AWS Emulator on 127.0.0.1:9297 (see
  * docs/aws-emulator). Their tests are skipped when it isn't running.
  *
  * Specs make their own resources under a new name and remove them, so they can be repeated on the
  * same emulator.
  */
trait EmulatorSuite extends munit.FunSuite {

  private lazy val isEmulatorRunning: Boolean =
    Using(new Socket())(_.connect(new InetSocketAddress("127.0.0.1", 9297), 500)).isSuccess

  protected lazy val emulatorConfig: ClientConfig = EmulatorDemo.config()

  protected def emulatorTest(name: String)(body: => Unit)(using munit.Location): Unit =
    test(name) {
      assume(isEmulatorRunning, "the AWS Emulator isn't running on 127.0.0.1:9297")
      body
    }

  protected def uniqueName(prefix: String): String =
    s"$prefix-${java.util.UUID.randomUUID().toString.take(13)}"

}
