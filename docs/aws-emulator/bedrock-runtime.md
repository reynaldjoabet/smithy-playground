# Amazon Bedrock Runtime

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Bedrock Runtime`
- **sigv4 signing name:** `bedrock`
- **Endpoint prefix:** `bedrock-runtime`
- **ARN namespace:** `bedrock-runtime`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `bedrock`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListAsyncInvokes`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:bedrock" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/async-invoke'
```

## End-to-end walkthrough

Call a model through the model-independent `Converse` API and through `InvokeModel` with the model's own request format, and count the tokens of a prompt. The emulator runs no model: it answers with a fixed message. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. Converse

Messages, a system prompt and inference settings, the same for every model.

**Request**

```http
POST /model/us.amazon.nova-micro-v1%3A0/converse HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "system": [
    {
      "text": "Answer in one short sentence."
    }
  ],
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "text": "What is an SQS dead-letter queue?"
        }
      ]
    }
  ],
  "inferenceConfig": {
    "maxTokens": 100,
    "temperature": 0.2
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b5de59a3-e5cc-4e20-80a9-dc51e6f43881
content-length: 466
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "metrics": {
    "latencyMs": 59
  },
  "output": {
    "message": {
      "role": "assistant",
      "content": [
        {
          "text": "No language model runs in this emulator. amazon.nova-micro-v1:0 generated no text for this request. The request carried 1 message(s) and 15 input token(s)."
        }
      ]
    }
  },
  "stopReason": "end_turn",
  "usage": {
    "inputTokens": 15,
    "outputTokens": 39,
    "totalTokens": 54,
    "cacheReadInputTokens": 0,
    "cacheWriteInputTokens": 0,
    "serverToolUsage": {},
    "cacheReadInputTokenCount": 0,
    "cacheWriteInputTokenCount": 0
  }
}
```

### 2. InvokeModel

The body is the model's native request format, here Amazon Nova's.

**Request**

```http
POST /model/us.amazon.nova-micro-v1%3A0/invoke HTTP/1.1
Content-Type: application/json
Accept: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=accept;content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "text": "Say hello."
        }
      ]
    }
  ],
  "inferenceConfig": {
    "maxTokens": 20
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-bedrock-performanceconfig-latency: standard
x-amzn-requestid: 46af069e-4869-4ab4-b9e9-5eaa02612cff
content-length: 294
date: Thu, 31 Dec 2026 20:13:53 GMT

{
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
    "inputTokens": 3,
    "outputTokens": 20,
    "totalTokens": 23,
    "cacheReadInputTokenCount": 0,
    "cacheWriteInputTokenCount": 0
  }
}
```

### 3. CountTokens

What a prompt would cost, without running the model. Only some models count tokens (Anthropic's do, Amazon Nova's don't), so this one asks about Claude Sonnet 4.5.

**Request**

```http
POST /model/anthropic.claude-sonnet-4-5-20250929-v1%3A0/count-tokens HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "input": {
    "converse": {
      "messages": [
        {
          "role": "user",
          "content": [
            {
              "text": "What is an SQS dead-letter queue?"
            }
          ]
        }
      ]
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b029145c-11e3-4e58-b185-faf8e353ef21
content-length: 17
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "inputTokens": 9
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 11 operations, 1 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1285* answered `501` in 1.0.1031.

### ApplyGuardrail

The action to apply a guardrail.

```http
POST /guardrail/example/version/example/apply HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "source": "INPUT",
  "content": [
    {
      "text": {
        "text": "example"
      }
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b80869cb-afe1-414f-9cbd-3d5d2ee3d534
content-length: 100
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "Guardrail was enabled but input is in incorrect format."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### Converse

Sends messages to the specified Amazon Bedrock model.

```http
POST /model/example/converse HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d1fcdfed-2b5f-4542-83df-d0bbc291f114
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-converse) for a successful call.

### ConverseStream

Sends messages to the specified Amazon Bedrock model and returns the response in a stream.

```http
POST /model/example/converse-stream HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 8e052c49-b66b-4b29-b625-846546f7977f
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CountTokens

Returns the token count for a given inference request.

```http
POST /model/example/count-tokens HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "input": {
    "invokeModel": {
      "body": "ZXhhbXBsZQ=="
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 06d00763-691e-4488-91bd-f56daec8bbfa
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-counttokens) for a successful call.

### GetAsyncInvoke

Retrieve information about an asynchronous invocation.

```http
GET /async-invoke/arn%3Aaws%3Abedrock-runtime%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: fcc3e22a-4948-4f71-bb31-e4532bbc5baf
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided Async Invoke arn is not valid"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### InvokeGuardrailChecks

Evaluates messages against inline guardrail checks.

```http
POST /guardrail-checks/invoke HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "text": "example"
        }
      ]
    }
  ],
  "checks": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4f15c703-37f7-466b-9669-9104f08b3492
content-length: 87
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "At least one check type must be configured"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### InvokeModel

Invokes the specified Amazon Bedrock model to run inference using the prompt and inference parameters provided in the request body.

```http
POST /model/example/invoke HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 95e67902-88eb-42dc-bc99-a885b5f3fbca
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-invokemodel) for a successful call.

### InvokeModelWithBidirectionalStream

Invoke the specified Amazon Bedrock model to run inference using the bidirectional stream.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST /model/example/invoke-with-bidirectional-stream HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 12
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "chunk": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d4022948-266b-4948-b9f8-f98c4696dc4f
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### InvokeModelWithResponseStream

Invoke the specified Amazon Bedrock model to run inference using the prompt and inference parameters provided in the request body.

```http
POST /model/example/invoke-with-response-stream HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: eeeb17fe-9b01-4eef-90d3-d0dcc01f1b67
content-length: 86
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAsyncInvokes

Lists asynchronous invocations.

```http
GET /async-invoke HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 5b931dbd-b5b4-46e0-aa28-b9d7b7947ace
content-length: 27
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "asyncInvokeSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### StartAsyncInvoke

Starts an asynchronous invocation.

```http
POST /async-invoke HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelId": "example",
  "modelInput": {},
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
x-amzn-requestid: c16bbd77-d38f-4f91-bd1c-ba3a0e4dfffb
content-length: 262
date: Thu, 31 Dec 2026 20:13:53 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'outputDataConfig.s3OutputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][\\.\\-a-z0-9]{1,61}[a-z0-9](/.*)?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
