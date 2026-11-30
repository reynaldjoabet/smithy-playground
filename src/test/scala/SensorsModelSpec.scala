package example

import java.nio.file.Paths

import scala.jdk.CollectionConverters.*

import software.amazon.smithy.model.shapes.ShapeId
import software.amazon.smithy.model.validation.Severity
import software.amazon.smithy.model.Model

/**
  * models/sensors/sensors.smithy, the MQTT example in docs/smithy/wire-protocols.md, loads with no
  * errors or dangers.
  */
class SensorsModelSpec extends munit.FunSuite {
  test("the MQTT Sensors model is valid under smithy-mqtt-traits' rules") {
    val result = Model
      .assembler()
      .discoverModels(getClass.getClassLoader)
      .addImport(Paths.get("models/sensors/sensors.smithy"))
      .assemble()

    // DANGER and ERROR, the two severities that fail a build (strictEquality rules out == on the Java enum).
    val problems =
      result.getValidationEvents.asScala.filter(_.getSeverity.compareTo(Severity.DANGER) >= 0)
    assert(problems.isEmpty, problems.mkString("\n"))

    val model = result.unwrap()
    assert(model.getShape(ShapeId.from("example.sensors#Sensors")).isPresent)
    assert(model.getShape(ShapeId.from("example.sensors#WatchReadings")).isPresent)
  }
}
