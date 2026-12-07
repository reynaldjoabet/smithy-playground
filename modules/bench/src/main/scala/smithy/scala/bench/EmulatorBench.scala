package smithy.scala.bench

import java.util.concurrent.TimeUnit

import org.openjdk.jmh.annotations.*
import example.dynamodb.*
import example.EmulatorDemo

/**
  * DynamoDB `PutItem` with the 50-attribute item, against the AWS Emulator container on
  * 127.0.0.1:9297: awsJson1_0 over TLS, signed with SigV4, stored by a real implementation. Unlike
  * [[TransportBench]], the time includes the emulator's own work.
  *
  * Start the emulator first (see docs/aws-emulator). The table is created in setup and deleted in
  * teardown.
  */
@State(Scope.Benchmark)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.MICROSECONDS)
class EmulatorBench {

  private var client: DynamoDBClient = scala.compiletime.uninitialized
  private val table                  = s"emulator-bench-${System.nanoTime}"

  @Setup
  def setup(): Unit = {
    client = DynamoDBClient(EmulatorDemo.config())
    client.createTable(
      CreateTableInput(
        attributeDefinitions = Some(List(AttributeDefinition("pk", ScalarAttributeType.S))),
        tableName = table,
        keySchema = Some(List(KeySchemaElement("pk", KeyType.HASH))),
        billingMode = Some(BillingMode.PAY_PER_REQUEST)
      )
    ): Unit
    var polls = 0
    while (
      !client
        .describeTable(DescribeTableInput(table))
        .table
        .flatMap(_.tableStatus)
        .contains(TableStatus.ACTIVE) && polls < 50
    ) { Thread.sleep(100); polls += 1 }
  }

  @TearDown
  def tearDown(): Unit = client.deleteTable(DeleteTableInput(table)): Unit

  // Each call writes the same key, so the table stays one item and the emulator's cost stays flat.
  private val input = PutItemInput(table, Payloads.put.item + ("pk" -> AttributeValue.S("bench")))

  /**
    * One caller: the latency of a call.
    */
  @Benchmark
  def oneThread(): PutItemOutput = client.putItem(input)

  /**
    * Eight callers sharing one client.
    */
  @Benchmark
  @Threads(8)
  def eightThreads(): PutItemOutput = client.putItem(input)

}
