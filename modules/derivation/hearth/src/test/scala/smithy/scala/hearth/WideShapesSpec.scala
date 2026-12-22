package smithy.scala.hearth

import java.nio.charset.StandardCharsets.UTF_8

import smithy.scala.runtime.*
import smithy.scala.runtime.codecs.*

/**
  * Shapes wider than nested code can be: the derivation used to overflow the compiler's stack at an
  * enum of 200 values, a structure of 120 members or a union of 250. That this file compiles is
  * half the test.
  */
class WideShapesSpec extends munit.FunSuite {

  import WideShapesSpec.*

  private val json = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))

  private def write[A](value: A)(using c: SchemaCodec[A]): String =
    new String(json.serialize(w => c.write(w, c.schema, value)), UTF_8)

  private def read[A](text: String)(using c: SchemaCodec[A]): A =
    json.deserialize(text.getBytes(UTF_8))(r => c.read(r, c.schema))

  test("an enum of 250 values lists them in order") {
    assertEquals(HearthCodec.enumValues[Many].map(_.ordinal), (0 until 250).toList)
  }

  test("a structure of 200 members: every member is written in order and read into its own field") {
    // Odd members are Ints, even ones Strings.
    val all =
      (0 until 200).map(i => if (i % 2 == 1) s""""m$i":${i + 1000}""" else s""""m$i":"v$i"""")
    val text  = all.mkString("{", ",", "}")
    val value = read[Wide](text)
    assertEquals(value.m0, Some("v0"))
    assertEquals(value.m199, 1199)
    assertEquals(write(value), text)
    assertEquals(read[Wide](all.reverse.mkString("{", ",", "}")), value)
  }

  test("a structure of 200 members: missing ones get their default or None") {
    val value = read[Wide]("""{"m65":7,"m198":"x"}""")
    assertEquals((value.m1, value.m65, value.m199), (1, 7, 199))
    assertEquals((value.m0, value.m198), (None, Some("x")))
  }

  test("a union of 150 members reads and writes the first, the last and those between") {
    for (i <- List(0, 63, 64, 128, 149)) {
      val text  = s"""{"c$i":$i}"""
      val value = read[Choice](text)
      assertEquals(value.ordinal, i)
      assertEquals(write(value), text)
    }
    assertEquals(read[Choice]("""{"other":1}"""), Choice.UnknownMember("other"))
  }

}

object WideShapesSpec {

  enum Many derives CanEqual {

    case V0, V1, V2, V3, V4, V5, V6, V7, V8, V9, V10, V11
    case V12, V13, V14, V15, V16, V17, V18, V19, V20, V21, V22, V23
    case V24, V25, V26, V27, V28, V29, V30, V31, V32, V33, V34, V35
    case V36, V37, V38, V39, V40, V41, V42, V43, V44, V45, V46, V47
    case V48, V49, V50, V51, V52, V53, V54, V55, V56, V57, V58, V59
    case V60, V61, V62, V63, V64, V65, V66, V67, V68, V69, V70, V71
    case V72, V73, V74, V75, V76, V77, V78, V79, V80, V81, V82, V83
    case V84, V85, V86, V87, V88, V89, V90, V91, V92, V93, V94, V95
    case V96, V97, V98, V99, V100, V101, V102, V103, V104, V105, V106, V107
    case V108, V109, V110, V111, V112, V113, V114, V115, V116, V117, V118, V119
    case V120, V121, V122, V123, V124, V125, V126, V127, V128, V129, V130, V131
    case V132, V133, V134, V135, V136, V137, V138, V139, V140, V141, V142, V143
    case V144, V145, V146, V147, V148, V149, V150, V151, V152, V153, V154, V155
    case V156, V157, V158, V159, V160, V161, V162, V163, V164, V165, V166, V167
    case V168, V169, V170, V171, V172, V173, V174, V175, V176, V177, V178, V179
    case V180, V181, V182, V183, V184, V185, V186, V187, V188, V189, V190, V191
    case V192, V193, V194, V195, V196, V197, V198, V199, V200, V201, V202, V203
    case V204, V205, V206, V207, V208, V209, V210, V211, V212, V213, V214, V215
    case V216, V217, V218, V219, V220, V221, V222, V223, V224, V225, V226, V227
    case V228, V229, V230, V231, V232, V233, V234, V235, V236, V237, V238, V239
    case V240, V241, V242, V243, V244, V245, V246, V247, V248, V249

  }

  final case class Wide(
      m0: Option[String],
      m1: Int = 1,
      m2: Option[String],
      m3: Int = 3,
      m4: Option[String],
      m5: Int = 5,
      m6: Option[String],
      m7: Int = 7,
      m8: Option[String],
      m9: Int = 9,
      m10: Option[String],
      m11: Int = 11,
      m12: Option[String],
      m13: Int = 13,
      m14: Option[String],
      m15: Int = 15,
      m16: Option[String],
      m17: Int = 17,
      m18: Option[String],
      m19: Int = 19,
      m20: Option[String],
      m21: Int = 21,
      m22: Option[String],
      m23: Int = 23,
      m24: Option[String],
      m25: Int = 25,
      m26: Option[String],
      m27: Int = 27,
      m28: Option[String],
      m29: Int = 29,
      m30: Option[String],
      m31: Int = 31,
      m32: Option[String],
      m33: Int = 33,
      m34: Option[String],
      m35: Int = 35,
      m36: Option[String],
      m37: Int = 37,
      m38: Option[String],
      m39: Int = 39,
      m40: Option[String],
      m41: Int = 41,
      m42: Option[String],
      m43: Int = 43,
      m44: Option[String],
      m45: Int = 45,
      m46: Option[String],
      m47: Int = 47,
      m48: Option[String],
      m49: Int = 49,
      m50: Option[String],
      m51: Int = 51,
      m52: Option[String],
      m53: Int = 53,
      m54: Option[String],
      m55: Int = 55,
      m56: Option[String],
      m57: Int = 57,
      m58: Option[String],
      m59: Int = 59,
      m60: Option[String],
      m61: Int = 61,
      m62: Option[String],
      m63: Int = 63,
      m64: Option[String],
      m65: Int = 65,
      m66: Option[String],
      m67: Int = 67,
      m68: Option[String],
      m69: Int = 69,
      m70: Option[String],
      m71: Int = 71,
      m72: Option[String],
      m73: Int = 73,
      m74: Option[String],
      m75: Int = 75,
      m76: Option[String],
      m77: Int = 77,
      m78: Option[String],
      m79: Int = 79,
      m80: Option[String],
      m81: Int = 81,
      m82: Option[String],
      m83: Int = 83,
      m84: Option[String],
      m85: Int = 85,
      m86: Option[String],
      m87: Int = 87,
      m88: Option[String],
      m89: Int = 89,
      m90: Option[String],
      m91: Int = 91,
      m92: Option[String],
      m93: Int = 93,
      m94: Option[String],
      m95: Int = 95,
      m96: Option[String],
      m97: Int = 97,
      m98: Option[String],
      m99: Int = 99,
      m100: Option[String],
      m101: Int = 101,
      m102: Option[String],
      m103: Int = 103,
      m104: Option[String],
      m105: Int = 105,
      m106: Option[String],
      m107: Int = 107,
      m108: Option[String],
      m109: Int = 109,
      m110: Option[String],
      m111: Int = 111,
      m112: Option[String],
      m113: Int = 113,
      m114: Option[String],
      m115: Int = 115,
      m116: Option[String],
      m117: Int = 117,
      m118: Option[String],
      m119: Int = 119,
      m120: Option[String],
      m121: Int = 121,
      m122: Option[String],
      m123: Int = 123,
      m124: Option[String],
      m125: Int = 125,
      m126: Option[String],
      m127: Int = 127,
      m128: Option[String],
      m129: Int = 129,
      m130: Option[String],
      m131: Int = 131,
      m132: Option[String],
      m133: Int = 133,
      m134: Option[String],
      m135: Int = 135,
      m136: Option[String],
      m137: Int = 137,
      m138: Option[String],
      m139: Int = 139,
      m140: Option[String],
      m141: Int = 141,
      m142: Option[String],
      m143: Int = 143,
      m144: Option[String],
      m145: Int = 145,
      m146: Option[String],
      m147: Int = 147,
      m148: Option[String],
      m149: Int = 149,
      m150: Option[String],
      m151: Int = 151,
      m152: Option[String],
      m153: Int = 153,
      m154: Option[String],
      m155: Int = 155,
      m156: Option[String],
      m157: Int = 157,
      m158: Option[String],
      m159: Int = 159,
      m160: Option[String],
      m161: Int = 161,
      m162: Option[String],
      m163: Int = 163,
      m164: Option[String],
      m165: Int = 165,
      m166: Option[String],
      m167: Int = 167,
      m168: Option[String],
      m169: Int = 169,
      m170: Option[String],
      m171: Int = 171,
      m172: Option[String],
      m173: Int = 173,
      m174: Option[String],
      m175: Int = 175,
      m176: Option[String],
      m177: Int = 177,
      m178: Option[String],
      m179: Int = 179,
      m180: Option[String],
      m181: Int = 181,
      m182: Option[String],
      m183: Int = 183,
      m184: Option[String],
      m185: Int = 185,
      m186: Option[String],
      m187: Int = 187,
      m188: Option[String],
      m189: Int = 189,
      m190: Option[String],
      m191: Int = 191,
      m192: Option[String],
      m193: Int = 193,
      m194: Option[String],
      m195: Int = 195,
      m196: Option[String],
      m197: Int = 197,
      m198: Option[String],
      m199: Int = 199
  )

  object Wide {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "Wide"), ShapeType.Structure)(
      (0 until 200).map(i =>
        MemberDef(s"m$i", () => if (i % 2 == 1) Prelude.Integer else Prelude.String)
      )*
    )

    given codec: SchemaCodec[Wide] = HearthCodec.derived[Wide](schema)

  }

  enum Choice derives CanEqual {

    case C0(value: Int)
    case C1(value: Int)
    case C2(value: Int)
    case C3(value: Int)
    case C4(value: Int)
    case C5(value: Int)
    case C6(value: Int)
    case C7(value: Int)
    case C8(value: Int)
    case C9(value: Int)
    case C10(value: Int)
    case C11(value: Int)
    case C12(value: Int)
    case C13(value: Int)
    case C14(value: Int)
    case C15(value: Int)
    case C16(value: Int)
    case C17(value: Int)
    case C18(value: Int)
    case C19(value: Int)
    case C20(value: Int)
    case C21(value: Int)
    case C22(value: Int)
    case C23(value: Int)
    case C24(value: Int)
    case C25(value: Int)
    case C26(value: Int)
    case C27(value: Int)
    case C28(value: Int)
    case C29(value: Int)
    case C30(value: Int)
    case C31(value: Int)
    case C32(value: Int)
    case C33(value: Int)
    case C34(value: Int)
    case C35(value: Int)
    case C36(value: Int)
    case C37(value: Int)
    case C38(value: Int)
    case C39(value: Int)
    case C40(value: Int)
    case C41(value: Int)
    case C42(value: Int)
    case C43(value: Int)
    case C44(value: Int)
    case C45(value: Int)
    case C46(value: Int)
    case C47(value: Int)
    case C48(value: Int)
    case C49(value: Int)
    case C50(value: Int)
    case C51(value: Int)
    case C52(value: Int)
    case C53(value: Int)
    case C54(value: Int)
    case C55(value: Int)
    case C56(value: Int)
    case C57(value: Int)
    case C58(value: Int)
    case C59(value: Int)
    case C60(value: Int)
    case C61(value: Int)
    case C62(value: Int)
    case C63(value: Int)
    case C64(value: Int)
    case C65(value: Int)
    case C66(value: Int)
    case C67(value: Int)
    case C68(value: Int)
    case C69(value: Int)
    case C70(value: Int)
    case C71(value: Int)
    case C72(value: Int)
    case C73(value: Int)
    case C74(value: Int)
    case C75(value: Int)
    case C76(value: Int)
    case C77(value: Int)
    case C78(value: Int)
    case C79(value: Int)
    case C80(value: Int)
    case C81(value: Int)
    case C82(value: Int)
    case C83(value: Int)
    case C84(value: Int)
    case C85(value: Int)
    case C86(value: Int)
    case C87(value: Int)
    case C88(value: Int)
    case C89(value: Int)
    case C90(value: Int)
    case C91(value: Int)
    case C92(value: Int)
    case C93(value: Int)
    case C94(value: Int)
    case C95(value: Int)
    case C96(value: Int)
    case C97(value: Int)
    case C98(value: Int)
    case C99(value: Int)
    case C100(value: Int)
    case C101(value: Int)
    case C102(value: Int)
    case C103(value: Int)
    case C104(value: Int)
    case C105(value: Int)
    case C106(value: Int)
    case C107(value: Int)
    case C108(value: Int)
    case C109(value: Int)
    case C110(value: Int)
    case C111(value: Int)
    case C112(value: Int)
    case C113(value: Int)
    case C114(value: Int)
    case C115(value: Int)
    case C116(value: Int)
    case C117(value: Int)
    case C118(value: Int)
    case C119(value: Int)
    case C120(value: Int)
    case C121(value: Int)
    case C122(value: Int)
    case C123(value: Int)
    case C124(value: Int)
    case C125(value: Int)
    case C126(value: Int)
    case C127(value: Int)
    case C128(value: Int)
    case C129(value: Int)
    case C130(value: Int)
    case C131(value: Int)
    case C132(value: Int)
    case C133(value: Int)
    case C134(value: Int)
    case C135(value: Int)
    case C136(value: Int)
    case C137(value: Int)
    case C138(value: Int)
    case C139(value: Int)
    case C140(value: Int)
    case C141(value: Int)
    case C142(value: Int)
    case C143(value: Int)
    case C144(value: Int)
    case C145(value: Int)
    case C146(value: Int)
    case C147(value: Int)
    case C148(value: Int)
    case C149(value: Int)
    case UnknownMember(name: String)

  }

  object Choice {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "Choice"), ShapeType.Union)(
      (0 until 150).map(i => MemberDef(s"c$i", () => Prelude.Integer))*
    )

    given codec: SchemaCodec[Choice] = HearthCodec.derived[Choice](schema)

  }

}
