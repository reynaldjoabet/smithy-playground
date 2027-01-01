package example

import java.util.concurrent.Callable
import java.util.concurrent.Executors

import scala.annotation.tailrec
import scala.jdk.CollectionConverters.*
import scala.util.Using

import smithy.scala.runtime.Blob
import example.dynamodb.*
import example.dynamodb.AttributeValue.*
import example.mirror.dynamodb as mirror

/**
  * The generated DynamoDB client (`awsJson1_0`) against the emulator.
  */
class EmulatorDynamoDBSpec extends EmulatorSuite {

  private lazy val dynamoDB = DynamoDBClient(emulatorConfig)

  private def key(partition: String, sort: Int): Map[String, AttributeValue] =
    Map("partition" -> S(partition), "sort" -> N(sort.toString))

  // Creating and deleting a table takes about two seconds, so the tests share one. Those that need an
  // item to be missing at first use a partition of their own.
  private var createdTable: Option[String] = None

  private lazy val tableName: String = {
    val newTableName = uniqueName("spec")
    val _            = dynamoDB.createTable(
      CreateTableInput(
        tableName = newTableName,
        attributeDefinitions = Some(
          List(
            AttributeDefinition("partition", ScalarAttributeType.S),
            AttributeDefinition("sort", ScalarAttributeType.N)
          )
        ),
        keySchema = Some(
          List(
            KeySchemaElement("partition", KeyType.HASH),
            KeySchemaElement("sort", KeyType.RANGE)
          )
        ),
        billingMode = Some(BillingMode.PAY_PER_REQUEST)
      )
    )
    createdTable = Some(newTableName)
    waitUntilActive(newTableName, triesLeft = 100)
    newTableName
  }

  override def afterAll(): Unit = createdTable.foreach { table =>
    val _ = dynamoDB.deleteTable(DeleteTableInput(table))
  }

  @tailrec
  private def waitUntilActive(table: String, triesLeft: Int): Unit = {
    val tableStatus =
      dynamoDB.describeTable(DescribeTableInput(table)).table.flatMap(_.tableStatus)
    if (!tableStatus.contains(TableStatus.ACTIVE)) {
      assert(triesLeft > 0, s"$table is still $tableStatus")
      Thread.sleep(100)
      waitUntilActive(table, triesLeft - 1)
    }
  }

  private def storedItem(
      itemKey: Map[String, AttributeValue]
  ): Option[Map[String, AttributeValue]] =
    dynamoDB
      .getItem(GetItemInput(tableName = tableName, key = itemKey, consistentRead = Some(true)))
      .item

  private val itemOfEveryType: Map[String, AttributeValue] = key("every-type", 1) ++ Map(
    "text"      -> S("ünï 🚀 \u0001"),
    "emptyText" -> S(""),
    "number"    -> N("12345678901234567890123456789012345678"),
    "binary"    -> B(Blob(Array.tabulate[Byte](256)(_.toByte))),
    "textSet"   -> SS(List("a")),
    "numberSet" -> NS(List("1")),
    "binarySet" -> BS(List(Blob(Array[Byte](0, -1)))),
    "nested"    -> M(Map("list" -> L(List(M(Map.empty), L(Nil), NULL(true))))),
    "no"        -> BOOL(false)
  )

  emulatorTest("an item with every attribute type is stored and read back") {
    val _ = dynamoDB.putItem(PutItemInput(tableName = tableName, item = itemOfEveryType))
    assertEquals(storedItem(key("every-type", 1)), Some(itemOfEveryType))
    assertEquals(storedItem(key("every-type", 2)), None)
  }

  emulatorTest("the Mirror-derived client reads what the Hearth-derived one wrote") {
    val _          = dynamoDB.putItem(PutItemInput(tableName = tableName, item = itemOfEveryType))
    val mirrorItem = mirror
      .DynamoDBClient(emulatorConfig)
      .getItem(
        mirror.GetItemInput(
          tableName = tableName,
          key = Map(
            "partition" -> mirror.AttributeValue.S("every-type"),
            "sort"      -> mirror.AttributeValue.N("1")
          )
        )
      )
      .item
    assertEquals(
      mirrorItem.map(_.view.mapValues(_.toString).toMap),
      Some(itemOfEveryType.view.mapValues(_.toString).toMap)
    )
  }

  emulatorTest("a failed condition returns the item that is there") {
    val _         = dynamoDB.putItem(PutItemInput(tableName = tableName, item = itemOfEveryType))
    val exception = intercept[ConditionalCheckFailedException](
      dynamoDB.putItem(
        PutItemInput(
          tableName = tableName,
          item = key("every-type", 1),
          conditionExpression = Some("attribute_not_exists(#partition)"),
          expressionAttributeNames = Some(Map("#partition" -> "partition")),
          returnValuesOnConditionCheckFailure = Some(ReturnValuesOnConditionCheckFailure.ALL_OLD)
        )
      )
    )
    assertEquals(exception.item, Some(itemOfEveryType))
  }

  emulatorTest("a cancelled transaction says why, item by item") {
    def putNew(sort: Int): TransactWriteItem = TransactWriteItem(put =
      Some(
        Put(
          tableName = tableName,
          item = key("transaction", sort),
          conditionExpression = Some("attribute_not_exists(#partition)"),
          expressionAttributeNames = Some(Map("#partition" -> "partition"))
        )
      )
    )
    val _ =
      dynamoDB.putItem(PutItemInput(tableName = tableName, item = key("transaction", 2)))
    val exception = intercept[TransactionCanceledException](
      dynamoDB.transactWriteItems(
        TransactWriteItemsInput(transactItems = List(putNew(1), putNew(2)))
      )
    )
    assertEquals(
      exception.cancellationReasons.map(_.map(_.code)),
      Some(List(Some("None"), Some("ConditionalCheckFailed")))
    )
    assertEquals(storedItem(key("transaction", 1)), None)
  }

  emulatorTest("a transaction sent again after a lost answer runs once") {
    val transport = new LostAnswerTransport(emulatorConfig.transport)
    val addOne    = Update(
      tableName = tableName,
      key = key("counter", 1),
      updateExpression = "ADD hits :one",
      expressionAttributeValues = Some(Map(":one" -> N("1")))
    )
    val _ = DynamoDBClient(emulatorConfig.copy(transport = transport)).transactWriteItems(
      TransactWriteItemsInput(transactItems = List(TransactWriteItem(update = Some(addOne))))
    )
    assertEquals(transport.requestCount, 2)
    assertEquals(
      storedItem(key("counter", 1)).flatMap(_.get("hits")),
      Some(N("1"))
    )
  }

  emulatorTest("the query paginator returns every item in order, one call per page used") {
    val sortKeys = (1 to 20).toList
    val _        = dynamoDB.batchWriteItem(
      BatchWriteItemInput(requestItems =
        Map(
          tableName -> sortKeys.map(sort =>
            WriteRequest(putRequest = Some(PutRequest(key("page", sort))))
          )
        )
      )
    )
    val attemptCounter  = new AttemptCounter
    val countedDynamoDB =
      DynamoDBClient(emulatorConfig.copy(interceptors = List(attemptCounter)))
    def pages: Iterator[QueryOutput] = countedDynamoDB.queryPaginator(
      QueryInput(
        tableName = tableName,
        limit = Some(7),
        keyConditionExpression = Some("#partition = :page"),
        expressionAttributeNames = Some(Map("#partition" -> "partition")),
        expressionAttributeValues = Some(Map(":page" -> S("page")))
      )
    )
    assertEquals(pages.flatMap(_.items.getOrElse(Nil)).toList, sortKeys.map(key("page", _)))
    assertEquals(attemptCounter.count, 3)
    assertEquals(pages.take(1).size, 1)
    assertEquals(attemptCounter.count, 4)
  }

  emulatorTest("one client serves many threads at once") {
    val _                                                       = dynamoDB.putItem(PutItemInput(tableName = tableName, item = itemOfEveryType))
    val readItem: Callable[Option[Map[String, AttributeValue]]] =
      () => storedItem(key("every-type", 1))
    val items = Using.resource(Executors.newVirtualThreadPerTaskExecutor()) { executor =>
      executor.invokeAll(List.fill(200)(readItem).asJava).asScala.map(_.get).toList
    }
    assertEquals(items.size, 200)
    assertEquals(items.distinct, List(Some(itemOfEveryType)))
  }

}
