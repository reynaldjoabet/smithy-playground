#!/usr/bin/env bash
# Regenerates the Scala clients in examples/ (codecs derived by Hearth, the default),
# Mirror-derived copies in the integration project's tests, and the clients for Smithy's protocol test services in
# modules/protocol-tests, with the generator in modules/codegen.
# Only sources with this service's generated header are replaced or pruned.
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
examples="$root/examples"
models="$root/aws-models"

generate() { # <model file> <service shape id> <scala package> [output dir] [--derivation=...]
  local project="aws/${3#example.}"
  case "$3" in
    example.weather|example.notes) project="${3#example.}" ;;
  esac
  local out="$examples/$project/src/main/scala"
  sbt --client "codegen/runMain smithy.scala.codegen.Main ${5:-} $1 $2 $3 ${4:-$out}"
}

generate "$models/sqs/sqs.json"                          'com.amazonaws.sqs#AmazonSQS'              example.sqs
generate "$models/dynamodb/dynamodb.json"                'com.amazonaws.dynamodb#DynamoDB_20120810' example.dynamodb
generate "$models/kms/kms.json"                          'com.amazonaws.kms#TrentService'          example.kms
generate "$models/secrets-manager/secrets-manager.json"  'com.amazonaws.secretsmanager#secretsmanager' example.secretsmanager
generate "$models/cognito-identity-provider/cognito-identity-provider.json" \
  'com.amazonaws.cognitoidentityprovider#AWSCognitoIdentityProviderService' example.cognitoidp
generate "$models/iam/iam.json"                          'com.amazonaws.iam#AWSIdentityManagementV20100508' example.iam
generate "$models/elastic-load-balancing-v2/elastic-load-balancing-v2.json" \
  'com.amazonaws.elasticloadbalancingv2#ElasticLoadBalancing_v10' example.elbv2
generate "$root/model/weather.smithy" 'example.weather#Weather'              example.weather
generate "$root/model/notes.smithy"   'example.notes#Notes'                  example.notes

# Copies with the runtime's Mirror derivation, for the integration project's ParitySpec.
mirror="$examples/integration/src/test/scala"
generate "$models/dynamodb/dynamodb.json"                'com.amazonaws.dynamodb#DynamoDB_20120810' example.mirror.dynamodb "$mirror" --derivation=mirror
generate "$root/model/weather.smithy" 'example.weather#Weather'              example.mirror.weather  "$mirror" --derivation=mirror

# Copies with --opaque-types (named simple shapes as opaque types), for the integration project's OpaqueTypesSpec.
generate "$root/model/weather.smithy" 'example.weather#Weather'              example.opaque.weather  "$mirror" --opaque-types
generate "$root/model/weather.smithy" 'example.weather#Weather'              example.opaque.mirror.weather "$mirror" '--derivation=mirror --opaque-types'

# Clients for Smithy's protocol compliance test services, which ProtocolComplianceSpec runs the test cases against.
# Their models come from the smithy-protocol-tests and smithy-aws-protocol-tests jars, on protocolTestsGen's
# classpath; discover.smithy is only the starting file the generator needs.
tests="$root/modules/protocol-tests"
generate_test() { # <service shape id> <scala package>
  sbt --client "protocolTestsGen/runMain smithy.scala.codegen.Main $tests/model/discover.smithy $1 $2 $tests/src/main/scala"
}
generate_test 'aws.protocoltests.restjson#RestJson'           protocoltests.restjson
generate_test 'smithy.protocoltests.rpcv2Cbor#RpcV2Protocol'  protocoltests.rpcv2cbor
generate_test 'aws.protocoltests.query#AwsQuery'              protocoltests.awsquery
generate_test 'aws.protocoltests.json10#JsonRpc10'           protocoltests.awsjson10
generate_test 'aws.protocoltests.json#JsonProtocol'          protocoltests.awsjson11
