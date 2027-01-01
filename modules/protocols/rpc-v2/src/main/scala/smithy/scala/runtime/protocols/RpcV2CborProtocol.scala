package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.*

/**
  * `smithy.protocols#rpcv2Cbor`: RPC v2 with CBOR bodies ([[codecs.CborCodec]]).
  */
final class RpcV2CborProtocol(service: ServiceInfo)
    extends RpcV2Protocol(service, new CborCodec, "rpc-v2-cbor") {
  val id: String = ProtocolInfo.RpcV2Cbor.traitId
}
