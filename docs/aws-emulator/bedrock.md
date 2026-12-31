# Amazon Bedrock

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Bedrock`
- **sigv4 signing name:** `bedrock`
- **Endpoint prefix:** `bedrock`
- **ARN namespace:** `bedrock`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `bedrock`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListFoundationModels`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:bedrock" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/foundation-models'
```

## End-to-end walkthrough

Find a model, read its details, call it through Bedrock Runtime's `Converse`, then create and delete a guardrail. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. ListFoundationModels

Filtered to text models from one provider.

**Request**

```http
GET /foundation-models?byProvider=Amazon&byOutputModality=TEXT HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: eb12ee81-b553-48a8-9953-3fac94b6171e
content-length: 11225
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "modelSummaries": [
    {
      "modelArn": "arn:aws:bedrock:us-east-1::foundation-model/amazon.ergo-1.0",
      "modelId": "amazon.ergo-1.0",
      "modelName": "Ergo 1.0",
      "providerName": "Amazon",
      "inputModalities": [
        "TEXT",
        "IMAGE"
      ],
      "outputModalities": [
        "TEXT"
      ],
      "responseStreamingSupported": true,
      "customizationsSupported": [],
      "inferenceTypesSupported": [
        "ON_DEMAND"
      ],
      "modelLifecycle": {
        "status": "ACTIVE",
        "startOfLifeTime": "2026-12-01T17:00:00Z"
      },
      "modelFamily": "Ergo",
      "inferenceAPIsSupported": {
        "asyncInvoke": false,
        "converse": {
          "streaming": true,
          "sync": true
        },
        "invokeModel": {
          "bidirectionalStreaming": false,
          "responseStreaming": true,
          "sync": true
        },
        "openAiChatCompletions": false,
        "openAiResponses": false
      },
      "featuresSupported": {
        "batchInference": {
          "crossRegion": false,
          "inRegion": false
        },
        "countTokens": false,
        "intelligentPromptRouting": false,
        "latencyOptimization": false,
        "promptCaching": true,
        "promptOptimization": false,
        "provisionedThroughput": false
      },
      "guardrailsSupported": true,
      "explicitPromptCaching": {
        "isSupported": true
      },
      "intelligentPromptRouting": {
        "isSupported": false
      },
      "latencyOptimizationSupported": false,
      "batchSupported": {
        "baseModelSupported": false,
… (526 more lines)
```

### 2. GetFoundationModel

**Request**

```http
GET /foundation-models/amazon.nova-micro-v1%3A0 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b8128fb4-19f1-4b55-8c1c-64186583273f
content-length: 1383
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "modelDetails": {
    "modelArn": "arn:aws:bedrock:us-east-1::foundation-model/amazon.nova-micro-v1:0",
    "modelId": "amazon.nova-micro-v1:0",
    "modelName": "Nova Micro",
    "providerName": "Amazon",
    "inputModalities": [
      "TEXT"
    ],
    "outputModalities": [
      "TEXT"
    ],
    "responseStreamingSupported": true,
    "customizationsSupported": [
      "FINE_TUNING",
      "DISTILLATION"
    ],
    "inferenceTypesSupported": [
      "ON_DEMAND"
    ],
    "modelLifecycle": {
      "status": "ACTIVE",
      "startOfLifeTime": "2024-12-03T00:00:00Z"
    },
    "modelFamily": "Nova",
    "inferenceAPIsSupported": {
      "asyncInvoke": false,
      "converse": {
        "streaming": true,
        "sync": true
      },
      "invokeModel": {
        "bidirectionalStreaming": false,
        "responseStreaming": true,
        "sync": true
      },
      "openAiChatCompletions": false,
      "openAiResponses": false
    },
    "featuresSupported": {
      "batchInference": {
        "crossRegion": true,
        "inRegion": false
      },
      "countTokens": false,
      "intelligentPromptRouting": true,
      "latencyOptimization": true,
      "promptCaching": true,
      "promptOptimization": true,
      "provisionedThroughput": false
    },
    "guardrailsSupported": true,
    "explicitPromptCaching": {
      "isSupported": true
    },
    "intelligentPromptRouting": {
      "isSupported": true
    },
    "latencyOptimizationSupported": true,
    "batchSupported": {
… (15 more lines)
```

### 3. Amazon Bedrock Runtime: Converse

The model-independent chat API. Newer models are called through a cross-region inference profile (`us.` before the model id), not on demand by the model id itself. The emulator runs no model: it answers with a fixed message and plausible token counts.

**Request**

```http
POST /model/us.amazon.nova-micro-v1%3A0/converse HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "text": "Say hello in one word."
        }
      ]
    }
  ],
  "inferenceConfig": {
    "maxTokens": 20,
    "temperature": 0.0
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 72915ccf-5765-4fe4-aab8-ca720b318a8f
content-length: 392
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "metrics": {
    "latencyMs": 1
  },
  "output": {
    "message": {
      "role": "assistant",
      "content": [
        {
          "text": "No language model runs in this emulator. amazon.nova-micro-v1:0 generated no text"
        }
      ]
    }
  },
  "stopReason": "max_tokens",
  "usage": {
    "inputTokens": 6,
    "outputTokens": 20,
    "totalTokens": 26,
    "cacheReadInputTokens": 0,
    "cacheWriteInputTokens": 0,
    "serverToolUsage": {},
    "cacheReadInputTokenCount": 0,
    "cacheWriteInputTokenCount": 0
  }
}
```

### 4. CreateGuardrail

Filters harmful content in prompts and answers.

**Request**

```http
POST /guardrails HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 238
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs-demo",
  "blockedInputMessaging": "Sorry, I can't help with that.",
  "blockedOutputsMessaging": "Sorry, I can't answer that.",
  "contentPolicyConfig": {
    "filtersConfig": [
      {
        "type": "HATE",
        "inputStrength": "HIGH",
        "outputStrength": "HIGH"
      }
    ]
  }
}
```

**Response**

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: b3c73f06-9c8b-4d85-a2ea-342340792b36
content-length: 166
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "guardrailId": "0000018y5p8h",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/0000018y5p8h",
  "version": "DRAFT",
  "createdAt": "2026-12-31T20:13:53.541Z"
}
```

### 5. GetGuardrail

**Request**

```http
GET /guardrails/0000018y5p8h HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: a67bae68-9b46-414a-8b52-8fee3cd7c52f
content-length: 524
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "name": "docs-demo",
  "guardrailId": "0000018y5p8h",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/0000018y5p8h",
  "version": "DRAFT",
  "status": "READY",
  "contentPolicy": {
    "filters": [
      {
        "type": "HATE",
        "inputStrength": "HIGH",
        "outputStrength": "HIGH"
      }
    ],
    "tier": {
      "tierName": "CLASSIC"
    }
  },
  "createdAt": "2026-12-31T20:13:53.541Z",
  "updatedAt": "2026-12-31T20:13:53.541Z",
  "statusReasons": [],
  "failureRecommendations": [],
  "blockedInputMessaging": "Sorry, I can't help with that.",
  "blockedOutputsMessaging": "Sorry, I can't answer that."
}
```

### 6. DeleteGuardrail

**Request**

```http
DELETE /guardrails/0000018y5p8h HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: b12d3174-384a-453c-9933-1ee773eff92e
content-length: 2
date: Thu, 31 Dec 2026 20:13:53 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 133 operations, 25 accepted the placeholder call, 12 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1528* answered `501` in 1.0.1285.

### ArchiveProject

Archives a project.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST /projects/example/archive HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 58cc810f-93b9-4015-b63a-ea04fec5b6bf
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The requested project was not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### BatchDeleteAdvancedPromptOptimizationJob

Deletes one or more advanced prompt optimization jobs.

```http
POST /advanced-prompt-optimization-job/batch-delete HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1c5ac88e-5ea7-42e0-b044-6f666b004c41
content-length: 417
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'jobIdentifiers' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 1011, Member must have length greater than or equal to 0, Member must satisfy regular expression pattern: ((arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:advanced-prompt-optimization-job/)?[a-z0-9]{12})]"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### BatchDeleteEvaluationJob

Deletes a batch of evaluation jobs.

```http
POST /evaluation-jobs/batch-delete HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f7b0bde9-82bd-43ab-8a70-f43ca3fba91c
content-length: 408
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value '[example]' at 'jobIdentifiers' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 1011, Member must have length greater than or equal to 0, Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:evaluation-job/[a-z0-9]{12})]"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CancelAutomatedReasoningPolicyBuildWorkflow

Cancels a running Automated Reasoning policy build workflow.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/cancel HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 50b8a9dd-98bb-4dc5-9bd0-226ae2b45f5b
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAdvancedPromptOptimizationJob

Creates an advanced prompt optimization job.

```http
POST /advanced-prompt-optimization-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "inputConfig": {
    "s3Uri": "example"
  },
  "outputConfig": {
    "s3Uri": "example"
  },
  "modelConfigurations": [
    {
      "modelId": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 022bddca-922d-48a5-98ba-0453c2686332
content-length: 1079
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'inputConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?; Value at 'outputConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/; Value at 'modelConfigurations.1.member.modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: (([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|))|(arn:aws(|-us-gov|-cn|-iso|-iso-b|-iso-f):bedrock:[a-z0-9-]{1,20}:[0-9]{12}:application-inference-profile/[a-zA-Z0-9-:.]+)|(arn:aws(|-us-gov|-cn|-iso|-iso-b|-iso-f):bedrock:[a-z0-9-]{1,20}:([0-9]{12})?:inference-profile/[a-zA-Z0-9-:.]+)|(arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}::foundation-model/[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63})))"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAutomatedReasoningPolicy

Creates an Automated Reasoning policy for Amazon Bedrock Guardrails.

```http
POST /automated-reasoning-policies HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 42c4627a-e39a-4aa8-8733-470b65f817b8
content-length: 355
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "policyArn": "arn:aws:bedrock:us-east-1:000000000000:automated-reasoning-policy/0000019iiusb",
  "version": "DRAFT",
  "name": "example",
  "definitionHash": "f16ba1ceca36e1d21adce559481add6a4998b79ae203d933fd0206a28d5c2896513dd62f57b293cba282441269a72063b1d9da02fcf2b421e9bf8495ff8c87af",
  "createdAt": "2026-12-31T20:13:53.575Z",
  "updatedAt": "2026-12-31T20:13:53.575Z"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateAutomatedReasoningPolicyTestCase

Creates a test for an Automated Reasoning policy.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "guardContent": "example",
  "expectedAggregatedFindingsResult": "VALID"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 53f2fe8b-0831-45aa-89a1-5640a2e29b25
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAutomatedReasoningPolicyVersion

Creates a new version of an existing Automated Reasoning policy.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/versions HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "lastUpdatedDefinitionHash": "examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 659193a6-1b62-4975-b392-fa6f3384cdda
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateCustomModel

Creates a new custom model in Amazon Bedrock.

```http
POST /custom-models/create-custom-model HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 64e09158-8cc1-4b86-8d1d-c3245273ad44
content-length: 140
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "either modelSourceConfig or customModelDataSource must be specified to name the model artifacts"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateCustomModelDeployment

Deploys a custom model for on-demand inference in Amazon Bedrock.

```http
POST /model-customization/custom-model-deployments HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelDeploymentName": "example",
  "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 8a0d39b5-91f4-491a-8855-625fac41e921
content-length: 378
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:[a-z0-9-]{1,20}:[0-9]{12}:custom-model/(imported|[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})/[a-z0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateEvaluationJob

Creates an evaluation job.

```http
POST /evaluation-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 349
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "roleArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "evaluationConfig": {
    "automated": {
      "datasetMetricConfigs": [
        {
          "taskType": "Summarization",
          "dataset": {
            "name": "example"
          },
          "metricNames": [
            "example"
          ]
        }
      ]
    }
  },
  "inferenceConfig": {
    "models": [
      {
        "bedrockModel": {
          "modelIdentifier": "example"
        }
      }
    ]
  },
  "outputDataConfig": {
    "s3Uri": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0cf14f45-0c4d-406e-a1b5-00bd3d905fa4
content-length: 1300
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+; Value 'example' at 'inferenceConfig.models.1.member.bedrockModel.modelIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:((:foundation-model/[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63}))|([0-9]{12}:provisioned-model/[a-z0-9]{12})|([0-9]{12}:imported-model/[a-z0-9]{12})|([0-9]{12}:application-inference-profile/[a-z0-9]{12})|([0-9]{12}:inference-profile/(([a-z-]{2,8}.)[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63})))|([0-9]{12}:(default-prompt-router|prompt-router)/[a-zA-Z0-9-:.]+)))|(([a-z]{2,4}[.]{1})([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63})))|([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63}))|arn:aws(-[^:]+)?:sagemaker:[a-z0-9-]{1,20}:[0-9]{12}:endpoint/[a-z0-9-]{1,63}; Value 'example' at 'outputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateFoundationModelAgreement

Request a model access agreement for the specified model.

```http
POST /create-foundation-model-agreement HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "offerToken": "example",
  "modelId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b1084e03-0a95-46da-abcb-f9de0c53f596
content-length: 288
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateGuardrail

Creates a guardrail to block topics and to implement safeguards for your generative AI applications.

```http
POST /guardrails HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "blockedInputMessaging": "example",
  "blockedOutputsMessaging": "example"
}
```

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: 8b68fceb-5d9a-43a0-9cf4-400554a9efb0
content-length: 166
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "guardrailId": "0000029saol2",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/0000029saol2",
  "version": "DRAFT",
  "createdAt": "2026-12-31T20:13:53.591Z"
}
```

Accepted: the emulator answered `202 Accepted` even with placeholder values.

### CreateGuardrailVersion

Creates a version of the guardrail.

```http
POST /guardrails/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c1c10527-d30c-4818-a99a-e428289d239b
content-length: 81
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "This guardrail does not exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateInferenceProfile

Creates an application inference profile to track metrics and costs when invoking a model.

```http
POST /inference-profiles HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "inferenceProfileName": "example",
  "modelSource": {
    "copyFrom": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1ec5c591-0ba0-47cf-b6a3-c416f3babb10
content-length: 310
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelSource.copyFrom' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:(|[0-9a-z-]{0,20}):(|[0-9]{12}):(inference-profile|foundation-model)/[a-zA-Z0-9-:.]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateMarketplaceModelEndpoint

Creates an endpoint for a model from Amazon Bedrock Marketplace.

```http
POST /marketplace-model/endpoints HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelSourceIdentifier": "example",
  "endpointConfig": {
    "sageMaker": {
      "initialInstanceCount": 1,
      "instanceType": "example",
      "executionRole": "example"
    }
  },
  "endpointName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 011efe0b-613d-4f96-b6ac-129b7b731c39
content-length: 420
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'modelSourceIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: .*arn:aws:sagemaker:.*:hub-content/SageMakerPublicHub/Model/.*; Value at 'endpointConfig.sageMaker.executionRole' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateModelCopyJob

Copies a model to another region so that it can be used there.

```http
POST /model-copy-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "sourceModelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "targetModelName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b97d3121-fe72-4997-8595-a49a5b002e33
content-length: 445
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'sourceModelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:(([0-9]{12}:custom-model/((imported)|([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}))(([:][a-z0-9-]{1,63}){0,2})?/[a-z0-9]{12})|(:foundation-model/[a-z0-9-]{1,63}[.]{1}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}))"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateModelCustomizationJob

Creates a fine-tuning job to customize a base model.

```http
POST /model-customization-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 211
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "customModelName": "example",
  "roleArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "baseModelIdentifier": "example",
  "trainingDataConfig": {},
  "outputDataConfig": {
    "s3Uri": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 62d8af87-5930-4120-b406-c0e7c4ca4418
content-length: 419
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+; Value at 'outputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateModelImportJob

Creates a model import job to import model that you have customized in other environments, such as Amazon SageMaker.

```http
POST /model-import-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "importedModelName": "example",
  "roleArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "modelDataSource": {
    "s3DataSource": {
      "s3Uri": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7401f58d-671a-4955-b717-0c980a3262b4
content-length: 431
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+; Value at 'modelDataSource.s3DataSource.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateModelInvocationJob

Creates a batch inference job to invoke a model on multiple prompts.

```http
POST /model-invocation-job HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "roleArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "modelId": "example",
  "inputDataConfig": {
    "s3InputDataConfig": {
      "s3Uri": "example"
    }
  },
  "outputDataConfig": {
    "s3OutputDataConfig": {
      "s3Uri": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 64bf57ab-5a78-4296-9073-c9b0740d5b31
content-length: 660
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+; Value at 'inputDataConfig.s3InputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?; Value at 'outputDataConfig.s3OutputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateProject

Creates a project: a workload boundary within the account that inference requests can be associated with.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST /projects HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: c829993c-cd03-44a6-9179-f69208b6d264
content-length: 224
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "id": "proj_t26kjzxxa54wt5sa6u4p",
  "arn": "arn:aws:bedrock:us-east-1:000000000000:project/proj_t26kjzxxa54wt5sa6u4p",
  "name": "example",
  "status": "active",
  "createdAt": "2026-12-31T20:13:53.613Z",
  "dataRetention": {
    "mode": "inherit"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreatePromptRouter

Creates a prompt router that manages the routing of requests between multiple foundation models based on the routing criteria.

```http
POST /prompt-routers HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 247
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "promptRouterName": "example",
  "models": [
    {
      "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
    }
  ],
  "routingCriteria": {
    "responseQualityDifference": 1
  },
  "fallbackModel": {
    "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5ea593e2-cceb-491a-8722-8cd68c588650
content-length: 889
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'models.1.member.modelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: .*(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}::foundation-model/[a-z0-9-]{1,63}[.]{1}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})|(^arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:(|[0-9a-z-]{0,20}):(|[0-9]{12}):(inference-profile|application-inference-profile)/[a-zA-Z0-9-:.]+); Value at 'fallbackModel.modelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: .*(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}::foundation-model/[a-z0-9-]{1,63}[.]{1}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})|(^arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:(|[0-9a-z-]{0,20}):(|[0-9]{12}):(inference-profile|application-inference-profile)/[a-zA-Z0-9-:.]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateProvisionedModelThroughput

Creates dedicated throughput for a base or custom model with the model units and for the duration that you specify.

```http
POST /provisioned-model-throughput HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelUnits": 1,
  "provisionedModelName": "example",
  "modelId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 19cf272d-f73b-497b-bd81-613e9f32fb8f
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAccountDataRetentionStorage

Deletes your account's retention storage configuration for a model provider.

```http
DELETE /v1/data_retention/storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 6ecb8259-7243-48ac-93f6-a9bb4ff17eff
content-length: 134
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteAccountDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteAutomatedReasoningPolicy

Deletes an Automated Reasoning policy or policy version.

```http
DELETE /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 69dd5de7-a999-497b-a1a5-6caae05d682e
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAutomatedReasoningPolicyBuildWorkflow

Deletes an Automated Reasoning policy build workflow and its associated artifacts.

```http
DELETE /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example?updatedAt=2026-01-01T00%3A00%3A00Z HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b539c895-5dd3-4076-9e5f-567981d6040b
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAutomatedReasoningPolicyTestCase

Deletes an Automated Reasoning policy test.

```http
DELETE /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example?updatedAt=2026-01-01T00%3A00%3A00Z HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 6dac0f15-e3e0-4a7a-bad7-4ef539927ae2
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteCustomModel

Deletes a custom model that you created earlier.

```http
DELETE /custom-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: cefb70cc-c796-474c-9d5a-d6cc669bc41d
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteCustomModelDeployment

Deletes a custom model deployment.

```http
DELETE /model-customization/custom-model-deployments/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: fda694d6-7da0-44fc-b81a-672475ee920e
content-length: 128
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteCustomModelDeployment is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteEnforcedGuardrailConfiguration

Deletes the account-level enforced guardrail configuration.

```http
DELETE /enforcedGuardrailsConfiguration/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a6a86ff1-bba9-43e9-bb84-0947e60e108c
content-length: 128
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No default guardrail configuration found for the specified config identifier."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFoundationModelAgreement

Delete the model access agreement for the specified model.

```http
POST /delete-foundation-model-agreement HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b11de695-99c0-4b4b-81c7-66a9e75bffa0
content-length: 288
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteGuardrail

Deletes a guardrail.

```http
DELETE /guardrails/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: fe5b8647-d21a-4d07-a153-310956887601
content-length: 81
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "This guardrail does not exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deleteguardrail) for a successful call.

### DeleteImportedModel

Deletes a custom model that you imported earlier.

```http
DELETE /imported-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: ea7c2b88-9aed-478e-ab6d-1f9e745558fd
content-length: 120
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteImportedModel is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteInferenceProfile

Deletes an application inference profile.

```http
DELETE /inference-profiles/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 7f94a566-4705-45b8-b9f3-6a52681113fb
content-length: 79
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Inference profile not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteMarketplaceModelEndpoint

Deletes an endpoint for a model from Amazon Bedrock Marketplace.

```http
DELETE /marketplace-model/endpoints/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 04e7ff90-db98-43f0-8a3a-5b39ca068d4d
content-length: 131
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteMarketplaceModelEndpoint is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteModelInvocationLoggingConfiguration

Delete the invocation logging.

```http
DELETE /logging/modelinvocations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 1f844e44-19c7-4086-a84c-d7329e4243c0
content-length: 2
date: Thu, 31 Dec 2026 20:13:53 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteOrganizationDataRetentionStorage

Deletes the organization's retention storage configuration for a model provider.

```http
DELETE /v1/data_retention/organization-storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: a717832a-552b-49bb-83ae-634f8b536042
content-length: 139
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteOrganizationDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteProjectDataRetentionStorage

Deletes a project's retention storage configuration for a model provider.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
DELETE /v1/projects/example/data_retention/storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: cfc5b7ee-2b26-4df4-a407-a429f15ef3ee
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The requested project was not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeletePromptRouter

Deletes a specified prompt router.

```http
DELETE /prompt-routers/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5c2def17-5ff1-43e1-8b65-8dd9d7627738
content-length: 270
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'promptRouterArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:(default-)?prompt-router/[a-zA-Z0-9-:.]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteProvisionedModelThroughput

Deletes a Provisioned Throughput.

```http
DELETE /provisioned-model-throughput/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d86741dd-b06e-4e97-9b25-b09341bb806b
content-length: 114
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Provisioned model with the provided name example was not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResourcePolicy

Deletes a previously created Bedrock resource policy.

```http
DELETE /resource-policy/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 395987e5-85e6-42c1-8321-4244efbe155c
content-length: 180
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified resource Amazon Resource Name (ARN) was not found. Check the Amazon Resource Name (ARN) and try your request again."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterMarketplaceModelEndpoint

Deregisters an endpoint for a model from Amazon Bedrock Marketplace.

```http
DELETE /marketplace-model/endpoints/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/registration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a2683225-c296-447d-8366-7b2b0b67defc
content-length: 78
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Bedrock Resource not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ExportAutomatedReasoningPolicyVersion

Exports the policy definition for an Automated Reasoning policy version.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/export HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5ab7a345-dac6-49d3-8346-eaf2ded9b2fd
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAccountDataRetention

Returns the account-wide data retention mode for Amazon Bedrock.

```http
GET /data-retention HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 688a190b-357d-4322-b6f5-1724addee0b2
content-length: 18
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "mode": "default"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAccountDataRetentionStorage

Returns your account's stored retention storage configuration for a model provider.

```http
GET /v1/data_retention/storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: c60c9253-a797-4402-8438-34cc7929382a
content-length: 131
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetAccountDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetAdvancedPromptOptimizationJob

Gets information about an advanced prompt optimization job.

```http
GET /advanced-prompt-optimization-jobs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 311f2381-d3af-4b0b-975a-e42762f76f75
content-length: 278
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ((arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:advanced-prompt-optimization-job/)?[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicy

Retrieves details about an Automated Reasoning policy or policy version.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: da08c172-25e0-4583-86b1-8995b7ba54f1
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyAnnotations

Retrieves the current annotations for an Automated Reasoning policy build workflow.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/annotations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 817a4272-ae31-48ed-8176-c19d98f7c80f
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyBuildWorkflow

Retrieves detailed information about an Automated Reasoning policy build workflow, including its status, configuration, and metadata.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e9359d77-a703-417f-8e7d-0b5f2533ed73
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyBuildWorkflowResultAssets

Retrieves the resulting assets from a completed Automated Reasoning policy build workflow, including build logs, quality reports, and generated policy artifacts.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/result-assets?assetType=BUILD_LOG HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d31066b0-ea43-4219-9202-7f1d573d2684
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyNextScenario

Retrieves the next test scenario for validating an Automated Reasoning policy.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/scenarios HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c4b35ba5-3adb-4502-acda-6d41c617876a
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyTestCase

Retrieves details about a specific Automated Reasoning policy test.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: cb2167ad-4f20-45d7-86d7-adb7ed4e191a
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyTestResult

Retrieves the test result for a specific Automated Reasoning policy test.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/test-cases/example/test-results HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: aabef77c-249e-4fc6-813e-66a798697483
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetCustomModel

Get the properties associated with a Amazon Bedrock custom model that you have created.

```http
GET /custom-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 56ba5b41-4039-47fa-93a2-aa0dd0cabf73
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetCustomModelDeployment

Retrieves information about a custom model deployment, including its status, configuration, and metadata.

```http
GET /model-customization/custom-model-deployments/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1da28ce3-a089-432b-9563-cd2b04cbf864
content-length: 104
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided custom model deployment identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetEvaluationJob

Gets information about an evaluation job, such as the status of the job.

```http
GET /evaluation-jobs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0feaffe6-59e4-4b79-8946-ebe58b592d00
content-length: 267
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:evaluation-job/[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetFoundationModel

Get details about a Amazon Bedrock foundation model.

```http
GET /foundation-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 79abd5eb-dcba-4330-905e-cf6677287a0d
content-length: 421
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'modelIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}::foundation-model/[a-z0-9-]{1,63}[.]{1}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})|([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.]?[a-z0-9-]{1,63})([:][a-z0-9-]{1,63}){0,2})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-getfoundationmodel) for a successful call.

### GetFoundationModelAvailability

Get information about the Foundation model availability.

```http
GET /foundation-model-availability/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 79ee621f-0023-4275-8813-721a87604b1c
content-length: 288
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetGuardrail

Gets details about a guardrail.

```http
GET /guardrails/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c74d773d-0e49-4926-af77-65ef36bd2be7
content-length: 81
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "This guardrail does not exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-getguardrail) for a successful call.

### GetImportedModel

Gets properties associated with a customized model you imported.

```http
GET /imported-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c91f334f-93bb-4d61-be1f-0704ae767b88
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetInferenceProfile

Gets information about an inference profile.

```http
GET /inference-profiles/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d1374efd-d242-41bb-9002-ce805c9c55e1
content-length: 79
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Inference profile not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMarketplaceModelEndpoint

Retrieves details about a specific endpoint for a model from Amazon Bedrock Marketplace.

```http
GET /marketplace-model/endpoints/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4f72cf18-83ab-4b8c-88a6-5df19f23ea0c
content-length: 128
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Could not find endpoint \"arn:aws:bedrock:us-east-1:000000000000:example/example\"."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModelCopyJob

Retrieves information about a model copy job.

```http
GET /model-copy-jobs/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5b40caa8-5cb9-450f-9f0f-95cd69fdb4e4
content-length: 305
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'jobArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:model-copy-job/[a-z0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModelCustomizationJob

Retrieves the properties associated with a model-customization job, including the status of the job.

```http
GET /model-customization-jobs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 38fbf52c-7b05-4cfe-b70a-4c3dc79539de
content-length: 84
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided job identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModelImportJob

Retrieves the properties associated with import model job, including the status of the job.

```http
GET /model-import-jobs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 5622eaac-0a25-4bf6-9514-22cb96d88e9e
content-length: 118
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "no model import job answers to example in this account in us-east-1"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetModelInvocationJob

Gets details about a batch inference job.

```http
GET /model-invocation-job/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: fbbb6c55-2cb2-4210-b9c7-143d0fbc9fa7
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModelInvocationLoggingConfiguration

Get the current configuration values for model invocation logging.

```http
GET /logging/modelinvocations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: abf48650-c680-4187-bc9c-7be9775f42b5
content-length: 22
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "loggingConfig": null
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetOrganizationDataRetentionStorage

Returns the organization's retention storage configuration for a model provider.

```http
GET /v1/data_retention/organization-storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: a1f1c47f-4957-4b4c-ab40-33cf613d12a2
content-length: 136
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetOrganizationDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetProject

Retrieves a project.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
GET /projects/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 1016007c-05f6-45bb-b18f-2733eafc3804
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The requested project was not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetProjectDataRetentionStorage

Returns a project's retention storage configuration for a model provider.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
GET /v1/projects/example/data_retention/storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a3b463f7-8faf-48a9-8846-d74c10083881
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The requested project was not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPromptRouter

Retrieves details about a prompt router.

```http
GET /prompt-routers/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 32004039-93bb-4e5d-8b6b-85b8ce3f8133
content-length: 270
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'promptRouterArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:(default-)?prompt-router/[a-zA-Z0-9-:.]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetProvisionedModelThroughput

Returns details for a Provisioned Throughput.

```http
GET /provisioned-model-throughput/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 3d68d35a-166d-4296-b665-186086a3248f
content-length: 114
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Provisioned model with the provided name example was not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResourcePolicy

Gets the resource policy document for a Bedrock resource

```http
GET /resource-policy/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c162460f-2f57-4245-a9cf-3fddf30690e0
content-length: 180
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified resource Amazon Resource Name (ARN) was not found. Check the Amazon Resource Name (ARN) and try your request again."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTrustedAccessProgram

Gets trusted access program details and resolves participation for your account and its current organization.

```http
GET /trusted-access-programs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: affef449-919b-4364-8763-790bf7806831
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTrustedAccessProgramAccountEnrollment

Gets the calling account's stored enrollment setting for a trusted access program.

```http
GET /trusted-access-programs/example/account-enrollment HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: bd8ec208-080a-4229-bf29-01ab44a84365
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTrustedAccessProgramOrganizationEnrollment

Gets the current organization's stored enrollment setting for a trusted access program.

```http
GET /trusted-access-programs/example/organization-enrollment HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7936ca7e-b5c2-45c2-91d7-3f4728d5b85e
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTrustedAccessProgramProjectEnrollment

Gets a named project's stored enrollment setting for a trusted access program.

```http
GET /trusted-access-programs/example/project-enrollment/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 677cadf5-6561-48b5-a307-99c3c7a80abf
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetUseCaseForModelAccess

Get usecase for model access.

```http
GET /use-case-for-model-access HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 51cbba0a-762e-4d37-8584-1235187e3c73
content-length: 133
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "You have not filled out the request form. Fill out the form before getting access."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAdvancedPromptOptimizationJobs

Lists the advanced prompt optimization jobs in your account.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
GET /advanced-prompt-optimization-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 906bcd33-20bc-4d0d-b36a-f416992623b2
content-length: 19
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "jobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAutomatedReasoningPolicies

Lists all Automated Reasoning policies in your account, with optional filtering by policy ARN.

```http
GET /automated-reasoning-policies HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 9542f303-bdf9-4f44-9cc8-57e082e93398
content-length: 273
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "automatedReasoningPolicySummaries": [
    {
      "policyArn": "arn:aws:bedrock:us-east-1:000000000000:automated-reasoning-policy/0000019iiusb",
      "name": "example",
      "version": "DRAFT",
      "policyId": "0000019iiusb",
      "createdAt": "2026-12-31T20:13:53.575Z",
      "updatedAt": "2026-12-31T20:13:53.575Z"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAutomatedReasoningPolicyBuildWorkflows

Lists all build workflows for an Automated Reasoning policy, showing the history of policy creation and modification attempts.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: ba894f97-afa6-4630-b4bc-ac53c7fbe0b7
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAutomatedReasoningPolicyTestCases

Lists tests for an Automated Reasoning policy.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 9be1ac59-e79d-48bb-8ad8-022373778ac7
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAutomatedReasoningPolicyTestResults

Lists test results for an Automated Reasoning policy, showing how the policy performed against various test scenarios and validation checks.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/test-results HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e2294863-a89d-4c17-8104-19cf5410ce6a
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListCustomModelDeployments

Lists custom model deployments in your account.

```http
GET /model-customization/custom-model-deployments HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 96698769-ad12-40e7-b19d-925bc4518147
content-length: 31
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "modelDeploymentSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCustomModels

Returns a list of the custom models that you have created with the CreateModelCustomizationJob operation.

```http
GET /custom-models HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: cb043c92-804c-4fa1-b6ce-a03fd1ee1aa6
content-length: 21
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "modelSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListEnforcedGuardrailsConfiguration

Lists the account-level enforced guardrail configurations.

```http
GET /enforcedGuardrailsConfiguration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 4b0b1f7e-fea8-4f47-a388-186f6ea93713
content-length: 23
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "guardrailsConfig": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListEvaluationJobs

Lists all existing evaluation jobs.

```http
GET /evaluation-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: ac229f08-9270-4fff-9c04-a1138ee8198f
content-length: 19
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "jobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFoundationModelAgreementOffers

Get the offers associated with the specified model.

```http
GET /list-foundation-model-agreement-offers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e65bda17-a6d4-42c2-9b48-01e62f4eba18
content-length: 288
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListFoundationModels

Lists Amazon Bedrock foundation models that you can use.

```http
GET /foundation-models HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 064d3c56-d274-4ee7-8bfb-a1326d657082
content-length: 198568
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "modelSummaries": [
    {
      "modelArn": "arn:aws:bedrock:us-east-1::foundation-model/amazon.ergo-1.0",
      "modelId": "amazon.ergo-1.0",
      "modelName": "Ergo 1.0",
      "providerName": "Amazon",
      "inputModalities": [
        "TEXT",
        "IMAGE"
      ],
      "outputModalities": [
        "TEXT"
      ],
      "responseStreamingSupported": true,
      "customizationsSupported": [],
      "inferenceTypesSupported": [
        "ON_DEMAND"
      ],
      "modelLifecycle": {
… (9779 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGuardrails

Lists details about all the guardrails in an account.

```http
GET /guardrails HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: c2c1dc93-85b9-4657-80a4-c23ae8d4bcf5
content-length: 238
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "guardrails": [
    {
      "id": "0000029saol2",
      "arn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/0000029saol2",
      "status": "READY",
      "name": "example",
      "version": "DRAFT",
      "createdAt": "2026-12-31T20:13:53.591Z",
      "updatedAt": "2026-12-31T20:13:53.591Z"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListImportedModels

Returns a list of models you've imported.

```http
GET /imported-models HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: fdd935e6-ee9b-46f9-adbb-852569d8a4f0
content-length: 119
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListImportedModels is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListInferenceProfiles

Returns a list of inference profiles that you can use.

```http
GET /inference-profiles HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: eec55c06-2763-4530-a299-562fc9bacea7
content-length: 66198
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "inferenceProfileSummaries": [
    {
      "inferenceProfileName": "US Anthropic Claude 3 Haiku",
      "description": "Routes requests to Anthropic Claude 3 Haiku in us-east-1 and us-west-2.",
      "createdAt": "2024-08-26T00:00:00Z",
      "updatedAt": "2024-08-26T00:00:00Z",
      "inferenceProfileArn": "arn:aws:bedrock:us-east-1:000000000000:inference-profile/us.anthropic.claude-3-haiku-20240307-v1:0",
      "models": [
        {
          "modelArn": "arn:aws:bedrock:us-east-1::foundation-model/anthropic.claude-3-haiku-20240307-v1:0"
        },
        {
          "modelArn": "arn:aws:bedrock:us-west-2::foundation-model/anthropic.claude-3-haiku-20240307-v1:0"
        }
      ],
      "inferenceProfileId": "us.anthropic.claude-3-haiku-20240307-v1:0",
      "status": "ACTIVE",
      "type": "SYSTEM_DEFINED",
      "toolboxArn": null
… (2056 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListMarketplaceModelEndpoints

Lists the endpoints for models from Amazon Bedrock Marketplace in your Amazon Web Services account.

```http
GET /marketplace-model/endpoints HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 424fda75-086c-4efb-862b-c291322ce493
content-length: 32
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "marketplaceModelEndpoints": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListModelCopyJobs

Returns a list of model copy jobs that you have submitted.

```http
GET /model-copy-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: df01e961-23f3-49ce-bad2-7ed939c4633f
content-length: 28
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "modelCopyJobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListModelCustomizationJobs

Returns a list of model customization jobs that you have submitted.

```http
GET /model-customization-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 1379ad71-2a7a-4fff-8031-031b45e50b20
content-length: 37
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "modelCustomizationJobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListModelImportJobs

Returns a list of import jobs you've submitted.

```http
GET /model-import-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 1ed47f9d-6a17-4815-8f51-fcadeb98aaae
content-length: 120
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListModelImportJobs is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListModelInvocationJobs

Lists all batch inference jobs in the account.

```http
GET /model-invocation-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 1d298bc5-652e-47da-aae7-a1375e11e9b0
content-length: 29
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "invocationJobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListProjects

Lists the account's projects.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
GET /projects HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: f37fd81e-c26a-4885-9cb8-0c945d842631
content-length: 247
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "projectSummaries": [
    {
      "id": "proj_t26kjzxxa54wt5sa6u4p",
      "arn": "arn:aws:bedrock:us-east-1:000000000000:project/proj_t26kjzxxa54wt5sa6u4p",
      "name": "example",
      "status": "active",
      "createdAt": "2026-12-31T20:13:53.613Z",
      "dataRetention": {
        "mode": "inherit"
      }
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPromptRouters

Retrieves a list of prompt routers.

```http
GET /prompt-routers HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: f470bc41-488b-4594-9e54-b9ede73fd895
content-length: 2184
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "promptRouterSummaries": [
    {
      "promptRouterName": "Nova Prompt Router",
      "routingCriteria": {
        "responseQualityDifference": 0.0
      },
      "description": "Routes requests among models in the Nova family",
      "createdAt": "2025-04-21T07:00:00.000Z",
      "updatedAt": "2025-04-21T07:00:00.000Z",
      "promptRouterArn": "arn:aws:bedrock:us-east-1:000000000000:default-prompt-router/amazon.nova:1",
      "models": [
        {
          "modelArn": "arn:aws:bedrock:us-east-1:000000000000:inference-profile/us.amazon.nova-lite-v1:0"
        },
        {
          "modelArn": "arn:aws:bedrock:us-east-1:000000000000:inference-profile/us.amazon.nova-pro-v1:0"
        }
      ],
      "fallbackModel": {
… (53 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListProvisionedModelThroughputs

Lists the Provisioned Throughputs in the account.

```http
GET /provisioned-model-throughputs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: cf795f3c-b6e0-48c4-a245-ffddc8fda7bd
content-length: 32
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "provisionedModelSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

List the tags associated with the specified resource.

```http
POST /listTagsForResource HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceARN": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: af81164a-4256-47a5-8d90-09379c8252f3
content-length: 393
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'resourceARN' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-cn|-iso|-iso-[a-z]|-us-gov):bedrock:[a-z0-9-]*:[0-9]{12}:(blueprint|data-automation-project|blueprint-optimization-invocation|data-automation-library|data-automation-library-ingestion-job)/[a-zA-Z0-9-]{12,36}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTrustedAccessPrograms

Lists all trusted access programs visible to your account, ordered by program ID.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
GET /trusted-access-programs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 2cbf5522-9d5f-41f5-807e-a78c55111873
content-length: 2788
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "programSummaries": [
    {
      "programId": "amazon-model-improvement",
      "name": "Amazon model improvement program",
      "description": "Shares a sample of the prompts and completions your account sends to Amazon's foundation models with Amazon, which uses them to improve those models. Participation changes no model's availability.",
      "providerName": "Amazon",
      "detailsUrl": "https://docs.aws.amazon.com/bedrock/latest/userguide/trusted-access-programs.html",
      "status": "eligible",
      "source": "program_default",
      "eligibilityScope": "program_default",
      "resolvedFor": {
        "accountId": "000000000000"
      },
      "optIn": "inherit"
    },
    {
      "programId": "anthropic-expanded-model-access",
      "name": "Anthropic expanded model access",
      "description": "Grants access to Anthropic models and model capabilities that Anthropic releases to approved accounts only. Anthropic reviews each application before granting access.",
… (42 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutAccountDataRetention

Sets the account-wide data retention mode for Amazon Bedrock.

```http
PUT /data-retention HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "mode": "default"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b1b84fe9-efc6-43bd-ad9d-7a96add30c0f
content-length: 57
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "mode": "default",
  "updatedAt": "2026-12-31T20:13:53.737Z"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutAccountDataRetentionStorage

Creates or replaces the calling account's retention storage record for a model provider.

```http
PUT /v1/data_retention/storage/anthropic HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 53f16943-cfdd-4f10-8087-80280d41c7f2
content-length: 131
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation PutAccountDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutEnforcedGuardrailConfiguration

Sets the account-level enforced guardrail configuration.

```http
PUT /enforcedGuardrailsConfiguration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "guardrailInferenceConfig": {
    "guardrailIdentifier": "example",
    "guardrailVersion": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 013db1d6-5f03-4a2e-916b-2db91e24d6d2
content-length: 220
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'guardrailInferenceConfig.guardrailVersion' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-9][0-9]{0,7}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutModelInvocationLoggingConfiguration

Set the configuration values for model invocation logging.

```http
PUT /logging/modelinvocations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "loggingConfig": {}
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: bff72cbd-0b4f-4169-84b3-55d9ceeff3ec
content-length: 2
date: Thu, 31 Dec 2026 20:13:53 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutOrganizationDataRetentionStorage

Creates or replaces the organization's retention storage record for a model provider.

```http
PUT /v1/data_retention/organization-storage/anthropic HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 4bd65843-b56c-4b5c-876f-81eb5519daef
content-length: 136
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation PutOrganizationDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutProjectDataRetentionStorage

Creates or replaces a project's retention storage record for a model provider.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
PUT /v1/projects/example/data_retention/storage/anthropic HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d3aaa794-f949-40e4-8c9b-1561754479da
content-length: 169
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "storageConfiguration with s3BucketArn, kmsKeyArn, and s3BucketOwner is required when storageDestination is customer_managed."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutResourcePolicy

Adds a resource policy for a Bedrock resource.

```http
POST /resource-policy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "resourcePolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 008ea31a-faf2-4ded-9e07-782613657a52
content-length: 235
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided policy document does not conform to the supported policy formats. For more information about valid policy document formats, check out the Amazon Bedrock Guardrails documentation"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutTrustedAccessProgramAccountEnrollment

Sets your account's enrollment preference for a trusted access program.

```http
PUT /trusted-access-programs/example/account-enrollment HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: eaf26a36-8049-4061-bce8-8563fac21ea5
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutTrustedAccessProgramOrganizationEnrollment

Sets the current organization's enrollment preference for a trusted access program.

```http
PUT /trusted-access-programs/example/organization-enrollment HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 6c301e41-eee4-41fd-9503-781b7109972d
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutTrustedAccessProgramProjectEnrollment

Sets a named project's enrollment preference for a trusted access program.

```http
PUT /trusted-access-programs/example/project-enrollment/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7ae2b464-d9d2-4c19-b211-565525b4cda1
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutUseCaseForModelAccess

Put usecase for model access.

```http
POST /use-case-for-model-access HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "formData": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: bfd35778-4153-4ecb-bcfc-d76b0ecc158d
content-length: 175
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'formData' failed to satisfy constraint: Member must have length greater than or equal to 10"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RegisterMarketplaceModelEndpoint

Registers an existing Amazon SageMaker endpoint with Amazon Bedrock Marketplace, allowing it to be used with Amazon Bedrock APIs.

```http
POST /marketplace-model/endpoints/example/registration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelSourceIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7f1f256c-c4a3-4a18-9f5c-faffa72b8fc0
content-length: 247
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelSourceIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: .*arn:aws:sagemaker:.*:hub-content/SageMakerPublicHub/Model/.*"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartAutomatedReasoningPolicyBuildWorkflow

Starts a new build workflow for an Automated Reasoning policy.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/INGEST_CONTENT/start HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e2286da2-2e75-4ad2-a059-b6cd9b5488c9
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartAutomatedReasoningPolicyTestWorkflow

Initiates a test workflow to validate Automated Reasoning policy tests.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/test-workflows HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a085ae97-cc85-4328-9720-3f75f3c4304b
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartTrustedAccessProgramAccountApplication

Prepare a provider application handoff for the calling account.

```http
POST /trusted-access-programs/example/account-application HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c95179d3-e580-43f3-8fc2-1bb7d984a343
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartTrustedAccessProgramOrganizationApplication

Prepare a provider application handoff for the calling account's current organization.

```http
POST /trusted-access-programs/example/organization-application HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: afdacf3b-b5d6-47c7-ada9-e0a993d6b238
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartTrustedAccessProgramProjectApplication

Prepare a provider application handoff for a named project.

```http
POST /trusted-access-programs/example/project-application/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c4010f13-db9c-4753-ab18-0ac18a8393f3
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Invalid trusted access program identifier."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StopAdvancedPromptOptimizationJob

Stops an advanced prompt optimization job that is in progress.

```http
POST /advanced-prompt-optimization-jobs/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e4a3fe1a-ad00-4452-913c-c52662bf64f7
content-length: 278
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ((arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:advanced-prompt-optimization-job/)?[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StopEvaluationJob

Stops an evaluation job that is current being created or running.

```http
POST /evaluation-job/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f29c79b0-0710-465e-8082-94e9b6b27568
content-length: 267
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:evaluation-job/[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StopModelCustomizationJob

Stops an active model customization job.

```http
POST /model-customization-jobs/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: dd3ab905-8fce-4251-afb5-37726bb8422b
content-length: 84
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided job identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StopModelInvocationJob

Stops a batch inference job.

```http
POST /model-invocation-job/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a6ccaa6e-c037-4c27-801b-6c241b0a6f49
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Associate tags with a resource.

```http
POST /tagResource HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceARN": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "tags": [
    {
      "key": "example",
      "value": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 152cdd41-5370-4bef-9cd3-ac20608edd7c
content-length: 393
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'resourceARN' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-cn|-iso|-iso-[a-z]|-us-gov):bedrock:[a-z0-9-]*:[0-9]{12}:(blueprint|data-automation-project|blueprint-optimization-invocation|data-automation-library|data-automation-library-ingestion-job)/[a-zA-Z0-9-]{12,36}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UntagResource

Remove one or more tags from a resource.

```http
POST /untagResource HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceARN": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "tagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0a229dda-5cf6-4e42-865e-550ad01c3f19
content-length: 393
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'resourceARN' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-cn|-iso|-iso-[a-z]|-us-gov):bedrock:[a-z0-9-]*:[0-9]{12}:(blueprint|data-automation-project|blueprint-optimization-invocation|data-automation-library|data-automation-library-ingestion-job)/[a-zA-Z0-9-]{12,36}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAutomatedReasoningPolicy

Updates an existing Automated Reasoning policy with new rules, variables, or configuration.

```http
PATCH /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "policyDefinition": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b78c7981-d468-40e7-8608-b3841fbeb530
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAutomatedReasoningPolicyAnnotations

Updates the annotations for an Automated Reasoning policy build workflow.

```http
PATCH /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/annotations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 265
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "annotations": [
    {
      "addType": {
        "name": "example",
        "description": "example",
        "values": [
          {
            "value": "example"
          }
        ]
      }
    }
  ],
  "lastUpdatedAnnotationSetHash": "examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 27890433-e4be-45ba-9cec-c3cb6a54c4ea
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAutomatedReasoningPolicyTestCase

Updates an existing Automated Reasoning policy test.

```http
PATCH /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "guardContent": "example",
  "lastUpdatedAt": "2026-01-01T00:00:00Z",
  "expectedAggregatedFindingsResult": "VALID"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: be4afa92-2c9c-45b8-966b-87802cc7f65e
content-length: 73
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided ARN is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateCustomModelDeployment

Updates a custom model deployment with a new custom model.

```http
PATCH /model-customization/custom-model-deployments/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 422ab4df-af27-4c46-9a8e-9e1385e56489
content-length: 378
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:[a-z0-9-]{1,20}:[0-9]{12}:custom-model/(imported|[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})/[a-z0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateGuardrail

Updates a guardrail with the values you specify.

```http
PUT /guardrails/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "blockedInputMessaging": "example",
  "blockedOutputsMessaging": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: eea9c087-794e-4243-9f1c-f6d949c27f69
content-length: 81
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "This guardrail does not exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateMarketplaceModelEndpoint

Updates the configuration of an existing endpoint for a model from Amazon Bedrock Marketplace.

```http
PATCH /marketplace-model/endpoints/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "endpointConfig": {
    "sageMaker": {
      "initialInstanceCount": 1,
      "instanceType": "example",
      "executionRole": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: fb2fcfdb-c520-4167-b522-c16bce6a82db
content-length: 244
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'endpointConfig.sageMaker.executionRole' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateProject

Updates one mutable project field per call: exactly one of name or dataRetention must be set.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST /projects/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: cb324360-de83-426e-a67b-bd31aab4c484
content-length: 89
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Either 'name' or 'dataRetention' must be set"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateProvisionedModelThroughput

Updates the name or associated model for a Provisioned Throughput.

```http
PATCH /provisioned-model-throughput/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: be57dee1-ea32-487e-98b6-ca7f786fa380
content-length: 133
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateProvisionedModelThroughput is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
