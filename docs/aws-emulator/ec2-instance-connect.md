# AWS EC2 Instance Connect

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `EC2 Instance Connect`
- **sigv4 signing name:** `ec2-instance-connect`
- **Endpoint prefix:** `ec2-instance-connect`
- **ARN namespace:** `ec2-instance-connect`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `ec2-instance-connect`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `SendSSHPublicKey`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:ec2-instance-connect" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AWSEC2InstanceConnectService.SendSSHPublicKey' \
  --data-binary '{"InstanceId":"i-00000000000000001","InstanceOSUser":"ec2-user","SSHPublicKey":"ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIGRvY3MtZGVtby1rZXktbm90LWEtcmVhbC1vbmUtMDAwMDAwMDA docs-demo"}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Push a public key to an instance for 60 seconds, so an SSH client holding the private key can log in. There is no instance with this id, so the call names that error, the one an SDK has to handle. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. SendSSHPublicKey

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEC2InstanceConnectService.SendSSHPublicKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095704Z
Content-Length: 179
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/ec2-instance-connect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "InstanceId": "i-00000000000000001",
  "InstanceOSUser": "ec2-user",
  "SSHPublicKey": "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIGRvY3MtZGVtby1rZXktbm90LWEtcmVhbC1vbmUtMDAwMDAwMDA docs-demo"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 73
date: Wed, 16 Dec 2026 09:57:04 GMT

{
  "__type": "EC2InstanceNotFoundException",
  "Message": "Instance not found."
}
```

### 2. SendSerialConsoleSSHPublicKey

The same, for the instance's serial console.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEC2InstanceConnectService.SendSerialConsoleSSHPublicKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095704Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/ec2-instance-connect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "InstanceId": "i-00000000000000001",
  "SSHPublicKey": "ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIGRvY3MtZGVtby1rZXktbm90LWEtcmVhbC1vbmUtMDAwMDAwMDA docs-demo"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 202
date: Wed, 16 Dec 2026 09:57:04 GMT

{
  "__type": "SerialConsoleAccessDisabledException",
  "Message": "The account (000000000000) is not authorized to use the EC2 Serial Console. To authorize the account, run the EnableSerialConsoleAccess API."
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 2 operations, 0 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### SendSSHPublicKey

Pushes an SSH public key to the specified EC2 instance for use by the specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEC2InstanceConnectService.SendSSHPublicKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095704Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/ec2-instance-connect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "InstanceId": "examplexxx",
  "InstanceOSUser": "example",
  "SSHPublicKey": "examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 199
date: Wed, 16 Dec 2026 09:57:04 GMT

{
  "__type": "InvalidArgsException",
  "Message": "1 validation error detected: Value 'examplexxx' at 'instanceId' failed to satisfy constraint: Member must satisfy regular expression pattern: i-[a-f0-9]+"
}
```

`400` `InvalidArgsException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-sendsshpublickey) for a successful call.

### SendSerialConsoleSSHPublicKey

Pushes an SSH public key to the specified EC2 instance.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEC2InstanceConnectService.SendSerialConsoleSSHPublicKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095704Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/ec2-instance-connect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "InstanceId": "examplexxx",
  "SSHPublicKey": "examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 199
date: Wed, 16 Dec 2026 09:57:04 GMT

{
  "__type": "InvalidArgsException",
  "Message": "1 validation error detected: Value 'examplexxx' at 'instanceId' failed to satisfy constraint: Member must satisfy regular expression pattern: i-[a-f0-9]+"
}
```

`400` `InvalidArgsException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-sendserialconsolesshpublickey) for a successful call.
