# Amazon Cognito User Pools

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: AWSCognitoIdentityProviderService.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `Cognito Identity Provider`
- **sigv4 signing name:** `cognito-idp`
- **Endpoint prefix:** `cognito-idp`
- **ARN namespace:** `cognito-idp`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `cognito-idp`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListUserPools`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:cognito-idp" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPools' \
  --data-binary '{"MaxResults": 10}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a user pool and an app client, create a user with a temporary password, sign in, set a permanent password, and read the user with the access token. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateUserPool

Users of this pool sign in with their email address.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "PoolName": "docs-demo-users",
  "Policies": {
    "PasswordPolicy": {
      "MinimumLength": 8,
      "RequireUppercase": true,
      "RequireLowercase": true,
      "RequireNumbers": true,
      "RequireSymbols": false
    }
  },
  "AutoVerifiedAttributes": [
    "email"
  ],
  "UsernameAttributes": [
    "email"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 38e7c518-0e50-4704-8faf-31febba74871
content-length: 4828
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "UserPool": {
    "Id": "us-east-1_240871187",
    "Name": "docs-demo-users",
    "Policies": {
      "PasswordPolicy": {
        "MinimumLength": 8,
        "RequireUppercase": true,
        "RequireLowercase": true,
        "RequireNumbers": true,
        "RequireSymbols": false,
        "TemporaryPasswordValidityDays": 7
      },
      "SignInPolicy": {
        "AllowedFirstAuthFactors": [
          "PASSWORD"
        ]
      }
    },
    "DeletionProtection": "INACTIVE",
    "LambdaConfig": {},
    "LastModifiedDate": 1798748038.832,
    "CreationDate": 1798748038.832,
    "SchemaAttributes": [
      {
        "Name": "sub",
        "AttributeDataType": "String",
        "DeveloperOnlyAttribute": false,
        "Mutable": false,
        "Required": true,
        "StringAttributeConstraints": {
          "MinLength": "1",
          "MaxLength": "2048"
        }
      },
      {
        "Name": "name",
        "AttributeDataType": "String",
        "DeveloperOnlyAttribute": false,
        "Mutable": true,
        "Required": false,
        "StringAttributeConstraints": {
          "MinLength": "0",
          "MaxLength": "2048"
        }
      },
      {
        "Name": "given_name",
        "AttributeDataType": "String",
        "DeveloperOnlyAttribute": false,
        "Mutable": true,
        "Required": false,
        "StringAttributeConstraints": {
          "MinLength": "0",
          "MaxLength": "2048"
        }
      },
      {
        "Name": "family_name",
        "AttributeDataType": "String",
… (234 more lines)
```

### 2. CreateUserPoolClient

An app client is what a front end signs in through; this one allows plain username and password sign-in.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_240871187",
  "ClientName": "docs-demo-web",
  "ExplicitAuthFlows": [
    "ALLOW_USER_PASSWORD_AUTH",
    "ALLOW_REFRESH_TOKEN_AUTH"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: beece6b3-cf30-4c14-8ccd-7ca95d1de5f0
content-length: 517
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "UserPoolClient": {
    "UserPoolId": "us-east-1_240871187",
    "ClientName": "docs-demo-web",
    "ClientId": "dd888c53cbf34428beb1bfced5",
    "LastModifiedDate": 1798748039.037,
    "CreationDate": 1798748039.037,
    "RefreshTokenValidity": 30,
    "TokenValidityUnits": {},
    "ExplicitAuthFlows": [
      "ALLOW_USER_PASSWORD_AUTH",
      "ALLOW_REFRESH_TOKEN_AUTH"
    ],
    "AllowedOAuthFlowsUserPoolClient": false,
    "PreventUserExistenceErrors": "LEGACY",
    "EnableTokenRevocation": true,
    "EnablePropagateAdditionalUserContextData": false,
    "AuthSessionValidity": 3,
    "ClientType": "REGULAR"
  }
}
```

### 3. AdminCreateUser

An administrator creates the user with a temporary password (redacted); `SUPPRESS` skips the invitation email. The user starts in `FORCE_CHANGE_PASSWORD`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminCreateUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 232
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_240871187",
  "Username": "ada@example.com",
  "UserAttributes": [
    {
      "Name": "email",
      "Value": "ada@example.com"
    },
    {
      "Name": "email_verified",
      "Value": "true"
    }
  ],
  "TemporaryPassword": "<redacted>",
  "MessageAction": "SUPPRESS"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4736c7ad-e94c-4ce7-879e-6773b922131d
content-length: 341
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "User": {
    "Username": "b12d0e3b-5149-4fbb-84a4-a3310c415f78",
    "Attributes": [
      {
        "Name": "email",
        "Value": "ada@example.com"
      },
      {
        "Name": "email_verified",
        "Value": "true"
      },
      {
        "Name": "sub",
        "Value": "b12d0e3b-5149-4fbb-84a4-a3310c415f78"
      }
    ],
    "UserCreateDate": 1798748039.04,
    "UserLastModifiedDate": 1798748039.04,
    "Enabled": true,
    "UserStatus": "FORCE_CHANGE_PASSWORD"
  }
}
```

### 4. InitiateAuth

Signing in with the temporary password does not return tokens yet: it returns the `NEW_PASSWORD_REQUIRED` challenge and a `Session` (redacted) to answer it with.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "dd888c53cbf34428beb1bfced5"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2538ba9a-4f84-4c53-a00a-556f08d9586c
content-length: 674
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "ChallengeName": "NEW_PASSWORD_REQUIRED",
  "Session": "<redacted>",
  "ChallengeParameters": {
    "userAttributes": "{\"email\":\"ada@example.com\",\"email_verified\":\"true\"}",
    "USER_ID_FOR_SRP": "b12d0e3b-5149-4fbb-84a4-a3310c415f78",
    "requiredAttributes": "[]",
    "USERNAME": "b12d0e3b-5149-4fbb-84a4-a3310c415f78"
  }
}
```

### 5. RespondToAuthChallenge

Answering the challenge with a new password (redacted) completes sign-in: the response carries the ID, access and refresh tokens (all redacted). Emulator 1.0.595 answered `501 NotImplemented` here; 1.0.629 implements it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.RespondToAuthChallenge
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 567
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "dd888c53cbf34428beb1bfced5",
  "ChallengeName": "NEW_PASSWORD_REQUIRED",
  "Session": "<redacted>",
  "ChallengeResponses": {
    "USERNAME": "ada@example.com",
    "NEW_PASSWORD": "<redacted>"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 754a2c40-e5ff-4e30-8d39-02bb4f90c9ea
content-length: 3724
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "ChallengeParameters": {},
  "AuthenticationResult": {
    "AccessToken": "<redacted>",
    "ExpiresIn": 3600,
    "TokenType": "Bearer",
    "RefreshToken": "<redacted>",
    "IdToken": "<redacted>"
  }
}
```

### 6. AdminSetUserPassword

An administrator can also set a permanent password (redacted), which moves a user out of `FORCE_CHANGE_PASSWORD` without the user's help. Here the user already changed it in step 5, and the call still succeeds.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminSetUserPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_240871187",
  "Username": "ada@example.com",
  "Password": "<redacted>",
  "Permanent": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: cf6d75c7-dbb4-4bcd-b81d-8928b9e6522b
content-length: 2
date: Thu, 31 Dec 2026 20:13:59 GMT

{}
```

### 7. InitiateAuth

Signing in with the new password returns the ID, access and refresh tokens (all redacted).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "dd888c53cbf34428beb1bfced5"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ef61ed59-8cca-4f33-aaa9-5860f5fba98e
content-length: 3724
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "ChallengeParameters": {},
  "AuthenticationResult": {
    "AccessToken": "<redacted>",
    "ExpiresIn": 3600,
    "TokenType": "Bearer",
    "RefreshToken": "<redacted>",
    "IdToken": "<redacted>"
  }
}
```

### 8. GetUser

The access token alone identifies the user; in AWS this call needs no SigV4 credentials.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ceba2769-baa9-45bd-bd57-df965146694d
content-length: 216
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "Username": "b12d0e3b-5149-4fbb-84a4-a3310c415f78",
  "UserAttributes": [
    {
      "Name": "email",
      "Value": "ada@example.com"
    },
    {
      "Name": "email_verified",
      "Value": "true"
    },
    {
      "Name": "sub",
      "Value": "b12d0e3b-5149-4fbb-84a4-a3310c415f78"
    }
  ]
}
```

### 9. InitiateAuth

A wrong password answers `NotAuthorizedException`, with the same message as a user that does not exist.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "dd888c53cbf34428beb1bfced5"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 79a3bd4a-fda0-40e1-8d81-83cd5242d9a1
content-length: 79
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Incorrect username or password."
}
```

### 10. AdminGetUser

The user is now `CONFIRMED`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminGetUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_240871187",
  "Username": "ada@example.com"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 02098551-a2f3-476b-8d8a-8fe8c8815b57
content-length: 325
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "Username": "b12d0e3b-5149-4fbb-84a4-a3310c415f78",
  "UserAttributes": [
    {
      "Name": "email",
      "Value": "ada@example.com"
    },
    {
      "Name": "email_verified",
      "Value": "true"
    },
    {
      "Name": "sub",
      "Value": "b12d0e3b-5149-4fbb-84a4-a3310c415f78"
    }
  ],
  "UserCreateDate": 1798748039.04,
  "UserLastModifiedDate": 1798748039.049,
  "Enabled": true,
  "UserStatus": "CONFIRMED"
}
```

### 11. DeleteUserPool

Deleting the pool deletes its clients and users.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_240871187"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5db04472-815d-4f3c-857d-9c0cf06201d1
content-length: 2
date: Thu, 31 Dec 2026 20:13:59 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 132 operations, 3 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.629* answered `501` in 1.0.595.

### AddCustomAttributes

Adds additional user attributes to the user pool schema.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AddCustomAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "CustomAttributes": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8e133551-9d57-4305-8665-ef540d0a2ab3
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AddUserPoolClientSecret

Creates a new client secret for an existing confidential user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AddUserPoolClientSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8cd9c798-96f4-40d4-9053-5696ecc99c0e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminAddUserToGroup

Adds a user to a group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminAddUserToGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5addf6d4-b0a3-4494-b48d-f09b3f1b54b2
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminConfirmSignUp

Confirms user sign-up as an administrator.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminConfirmSignUp
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 219d5707-aaa8-4c9f-b9ec-62cd62f53f7f
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminCreateUser

Creates a new user in the specified user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminCreateUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c49bd4a3-bc69-443d-9290-0b5cd9fcd568
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-admincreateuser) for a successful call.

### AdminDeleteSoftwareToken

Deletes a user's registered time-based one-time password (TOTP) multi-factor authentication (MFA) factor, also known as a software token.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDeleteSoftwareToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5e94f0b0-3989-4ccb-90a7-684e878bb5f6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminDeleteUser

Deletes a user profile in your user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDeleteUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6e3ed945-8527-4390-97b1-d9379aec1cde
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminDeleteUserAttributes

Deletes attribute values from a user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDeleteUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "UserAttributeNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0f24a88b-1ada-4416-8df3-57a456f0f032
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminDisableProviderForUser

Prevents the user from signing in with the specified external (SAML or social) identity provider (IdP).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDisableProviderForUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "User": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 06e9d3aa-ba8e-4fad-a32d-ddd9ccc9c1ea
content-length: 90
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter ProviderName"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminDisableUser

Deactivates a user profile and revokes all access tokens for the user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDisableUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 52045aa1-7e55-4c6c-a2c1-6451acb3c505
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminEnableUser

Activates sign-in for a user profile that previously had sign-in access disabled.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminEnableUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8820cffe-bd25-46f9-8fd9-7f4bc3b322f7
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminForgetDevice

Forgets, or deletes, a remembered device from a user's profile.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminForgetDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 67b9d8a9-7d97-4afe-b4b9-20ae66eec569
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminGetDevice

Given the device key, returns details for a user's device.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminGetDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example",
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 57e194f7-cccb-489b-ba66-c8155eb1a690
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminGetUser

Given a username, returns details about a user profile in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminGetUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ba0a2637-889c-4a4c-8d52-5646bb14ca18
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#10-admingetuser) for a successful call.

### AdminGetUserAuthFactors

Lists the authentication options for a user in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminGetUserAuthFactors
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ea64cf97-a6ab-43d4-9000-711a02301e39
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminInitiateAuth

Starts sign-in for applications with a server-side component, for example a traditional web application.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminInitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "AuthFlow": "USER_SRP_AUTH"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0271dafb-270e-415f-9f92-b305db21862f
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminLinkProviderForUser

Links an existing user account in a user pool, or DestinationUser , to an identity from an external IdP, or SourceUser , based on a specified attribute name and value from the external IdP.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminLinkProviderForUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "DestinationUser": {},
  "SourceUser": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 66a7c0fa-ed3a-4f90-af67-976266215e6a
content-length: 90
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter ProviderName"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminListDevices

Lists a user's registered devices.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminListDevices
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 04dbc18e-0f89-4416-8734-8a58648a2acb
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminListGroupsForUser

Lists the groups that a user belongs to.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminListGroupsForUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Username": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 52c9d0a7-a048-48f5-8ad9-3d9d16aa6881
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminListUserAuthEvents

Requests a history of user activity and any risks detected as part of Amazon Cognito threat protection.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminListUserAuthEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 88cebc9f-a283-427c-8623-cf6a7defd064
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminRemoveUserFromGroup

Given a username and a group name, removes them from the group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminRemoveUserFromGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9cf1d41c-c81c-46c7-875e-90dc863a4a28
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminResetUserPassword

Begins the password reset process.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminResetUserPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0fa3e5bd-59a5-44da-aab3-21439bb2b6ef
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminRespondToAuthChallenge

Some API operations in a user pool generate a challenge, like a prompt for an MFA code, for device authentication that bypasses MFA, or for a custom authentication challenge.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminRespondToAuthChallenge
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "ChallengeName": "SMS_MFA"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c6eee78d-c755-49d5-aef1-284e678099a5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminSetUserMFAPreference

Sets the user's multi-factor authentication (MFA) preference, including which MFA options are activated, and if any are preferred.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminSetUserMFAPreference
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Username": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5717e28c-1d9d-4c70-aff2-342f68a29dde
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminSetUserPassword

Sets the specified user's password in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminSetUserPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "Password": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3a2c5d6f-450d-487b-9dd9-f79fb0e12818
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-adminsetuserpassword) for a successful call.

### AdminSetUserSettings

This action is no longer supported.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminSetUserSettings
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "MFAOptions": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d91284a4-d248-4536-a372-e4513055a56c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminUpdateAuthEventFeedback

Provides the feedback for an authentication event generated by threat protection features.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminUpdateAuthEventFeedback
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "EventId": "example",
  "FeedbackValue": "Valid"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ed59803b-e77f-4a83-8ed1-0b07c3c34a44
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminUpdateDeviceStatus

Updates the status of a user's device so that it is marked as remembered or not remembered for the purpose of device authentication.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminUpdateDeviceStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f8832a69-08f6-4cc2-89b5-d877c16252eb
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminUpdateUserAttributes

Updates the specified user's attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminUpdateUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "UserAttributes": [
    {
      "Name": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 94990116-4b86-4118-ba5a-30e3adf443b9
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminUserGlobalSignOut

Invalidates the identity, access, and refresh tokens that Amazon Cognito issued to a user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminUserGlobalSignOut
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ecf304b0-4753-4c8c-ae20-bd94aacf9025
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AssociateSoftwareToken

Begins setup of time-based one-time password (TOTP) multi-factor authentication (MFA) for a user, with a unique private key that Amazon Cognito generates and returns in the API response.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AssociateSoftwareToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 4d597bce-2d79-4285-91b4-531582ca7340
content-length: 68
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### ChangePassword

Changes the password for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ChangePassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ProposedPassword": "<redacted>",
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 6dfa59a1-7750-492c-805d-1329c03c0cf2
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CompleteWebAuthnRegistration

Completes registration of a passkey authenticator for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CompleteWebAuthnRegistration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "Credential": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 73cd8d22-35c1-4b3e-9722-8f31eac9cdab
content-length: 68
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### ConfirmDevice

Confirms a device that a user wants to remember.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ConfirmDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cc24ac29-efb3-435f-986c-3aeba2732821
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ConfirmForgotPassword

This public API operation accepts a confirmation code that Amazon Cognito sent to a user and accepts a new password for that user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ConfirmForgotPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example",
  "ConfirmationCode": "example",
  "Password": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 127b8e51-4e0e-4af8-88f1-655890a5590c
content-length: 92
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Username/client id combination not found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ConfirmSignUp

Confirms the account of a new user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ConfirmSignUp
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example",
  "ConfirmationCode": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 172bf2d3-88fd-4c27-acc7-720e55de07ee
content-length: 92
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Username/client id combination not found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateGroup

Creates a new group in the specified user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 816b2923-bea0-45a7-92c2-4e15d885dc83
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateIdentityProvider

Adds a configuration and trust relationship between a third-party identity provider (IdP) and a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example",
  "ProviderType": "SAML",
  "ProviderDetails": {
    "key": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: defd489a-cdcc-43b2-a6e1-d85b03fa7b9f
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateManagedLoginBranding

Creates a new set of branding settings for a user pool style and associates it with an app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateManagedLoginBranding
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 613bb01c-4779-4eed-aaa4-526312de32c3
content-length: 112
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateResourceServer

Creates a new OAuth2.0 resource server and defines custom scopes within it.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 57318732-093e-4250-bc9e-a79da326bd66
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateTerms

Creates terms documents for the requested app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "TermsName": "example",
  "TermsSource": "LINK",
  "Enforcement": "NONE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a8d29a0e-e8e3-4cd5-9d0a-de5a55cb786a
x-amzn-errortype: InvalidParameterException:
content-length: 353
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'termsName' failed to satisfy constraint: Member must satisfy regular expression pattern: ^(terms-of-use|privacy-policy)$"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateUserImportJob

Creates a user import job.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserImportJob
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "JobName": "example",
  "UserPoolId": "example",
  "CloudWatchLogsRoleArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c8d646b-2dd8-4d7c-a2ab-4b886698bbfc
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateUserPool

Creates a new Amazon Cognito user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "PoolName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: acc8ba76-4ebe-49ac-ad6f-6638cd0d09e1
content-length: 4753
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "UserPool": {
    "Id": "us-east-1_51824c2d5",
    "Name": "example",
    "Policies": {
      "PasswordPolicy": {
        "MinimumLength": 8,
        "RequireUppercase": true,
        "RequireLowercase": true,
        "RequireNumbers": true,
        "RequireSymbols": true,
        "TemporaryPasswordValidityDays": 7
      },
      "SignInPolicy": {
        "AllowedFirstAuthFactors": [
          "PASSWORD"
        ]
      }
    },
    "DeletionProtection": "INACTIVE",
… (268 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#1-createuserpool) for a successful call.

### CreateUserPoolClient

Creates an app client in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 16e91914-25a7-4abc-aefa-c79d28db7b57
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createuserpoolclient) for a successful call.

### CreateUserPoolDomain

A user pool domain hosts managed login, an authorization server and web server for authentication in your application.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e6dbb9ff-17d4-49c8-a9c4-3801f8890baf
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateUserPoolReplica

Creates a replica of an existing user pool in a specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPoolReplica
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 695c88b5-8f86-4157-8c58-f32f50c33a1d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteGroup

Deletes a group from the specified user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cee8f7fa-e9c9-4d94-854f-f95af563cfa1
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteIdentityProvider

Deletes a user pool identity provider (IdP).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 34e27bbf-095f-41a6-aed8-d0e98c6f286a
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteManagedLoginBranding

Deletes a managed login branding style.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteManagedLoginBranding
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ManagedLoginBrandingId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 271b1dd8-2bca-45cb-9e5d-7a8ef63a48b9
x-amzn-errortype: InvalidParameterException:
content-length: 423
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'managedLoginBrandingId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteResourceServer

Deletes a resource server.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 381872a5-240a-4857-828d-d4e3cadbe9be
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteTerms

Deletes the terms documents with the requested ID from your app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: eb3fbd0b-c781-4c90-9f1b-f000dc096011
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'termsId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteUser

Deletes the profile of the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: cba4073b-b6a4-42ca-8765-1ba71e8fd779
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserAttributes

Deletes attributes from the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserAttributeNames": [
    "example"
  ],
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: ed8fdc4d-d1c7-494d-b132-906eb443631e
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserPool

Deletes a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0439546e-1683-4285-8504-d27d01f8c0e2
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#11-deleteuserpool) for a successful call.

### DeleteUserPoolClient

Deletes a user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 678e2420-323c-4c3d-834a-253ccde6427a
content-length: 112
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserPoolClientSecret

Deletes a specific client secret from a user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolClientSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "ClientSecretId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 38d08467-178d-4e6c-bbfe-9f370d1253b7
content-length: 112
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserPoolDomain

Given a user pool ID and domain identifier, deletes a user pool domain.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4af4b345-8b9f-4443-88cf-4f3d06a7cca6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteUserPoolReplica

Deletes a secondary replica user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolReplica
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d620b2f5-cd9e-48f1-a306-83e548afdeab
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteWebAuthnCredential

Deletes a registered passkey, or WebAuthn, authenticator for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteWebAuthnCredential
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "CredentialId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 52f3ee0f-2c9c-428b-9be2-3a43e9e06446
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeIdentityProvider

Given a user pool ID and identity provider (IdP) name, returns details about the IdP.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0a3ba31a-5e1f-4777-96bd-004860f4e76c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeManagedLoginBranding

Given the ID of a managed login branding style, returns detailed information about the style.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeManagedLoginBranding
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ManagedLoginBrandingId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0d9b603c-b49b-41bb-88f1-18e8dbfe9097
x-amzn-errortype: InvalidParameterException:
content-length: 423
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'managedLoginBrandingId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeManagedLoginBrandingByClient

Given the ID of a user pool app client, returns detailed information about the style assigned to the app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeManagedLoginBrandingByClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 30a1cab9-b38d-4d3a-b4eb-cfe82b51ed07
content-length: 112
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeResourceServer

Describes a resource server.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a78025f1-fdc6-4203-af2d-0f3654cf8f0c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeRiskConfiguration

Given an app client or user pool ID where threat protection is configured, describes the risk configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeRiskConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ef4ef0ea-0137-4453-988c-48f2d52bb9de
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeTerms

Returns details for the requested terms documents ID.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3e9f4840-74bf-461d-89e1-117213982496
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'termsId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeTermsByClient

Returns details for the terms documents that are associated with an app client, identified by the app client ID, user pool ID, and terms name.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeTermsByClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "UserPoolId": "example",
  "TermsName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c12b034f-3fe5-4fc5-8758-6f5a69877e43
x-amzn-errortype: InvalidParameterException:
content-length: 353
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'termsName' failed to satisfy constraint: Member must satisfy regular expression pattern: ^(terms-of-use|privacy-policy)$"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeUserImportJob

Describes a user import job.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserImportJob
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 53a4e7b8-7a9f-4cf8-83c5-096728be7d3a
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'jobId' failed to satisfy constraint: Member must satisfy regular expression pattern: import-[0-9a-zA-Z-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeUserPool

Given a user pool ID, returns configuration information.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 83e0eb24-3bee-4d90-af81-ed2d3ac905e1
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeUserPoolClient

Given an app client ID, returns configuration information.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 0560fe5c-568c-49a2-bbf5-59729ab4c656
content-length: 112
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeUserPoolDomain

Given a user pool domain name, returns information about the domain configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 05487cd2-c1ff-4829-ad99-07c3345c8fb2
content-length: 24
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "DomainDescription": {}
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ForgetDevice

Given a device key, deletes a remembered device as the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ForgetDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 14dc0fde-65ec-4747-9e65-a150b513722e
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ForgotPassword

Sends a password-reset confirmation code to the email address or phone number of the requested username.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ForgotPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 0c967c18-81c4-4c20-b003-30d2c23ab57f
content-length: 92
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Username/client id combination not found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCSVHeader

Given a user pool ID, generates a comma-separated value (CSV) list populated with available user attributes in the user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetCSVHeader
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a0b5030e-15dd-43e3-9665-deb80a6901ab
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetClientToken

Issues an access token for machine-to-machine (M2M) authorization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetClientToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Secret": "example00000000000000000"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 5d6529bc-d052-44aa-9d18-627c4865fca4
content-length: 91
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDevice

Given a device key, returns information about a remembered device for the current user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2bd4f043-901b-411e-80be-b63d2f7c3e2e
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetGroup

Given a user pool ID and a group name, returns information about the user group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 835e6a00-9e61-4121-81e7-b8fe4dddf33d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetIdentityProviderByIdentifier

Given the identifier of an identity provider (IdP), for example examplecorp , returns information about the user pool configuration for that IdP.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetIdentityProviderByIdentifier
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "IdpIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 093f39dc-75cc-4ea1-8df1-5a29b637b1cb
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetLogDeliveryConfiguration

Given a user pool ID, returns the logging configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetLogDeliveryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f38c0d6e-72a8-485c-b7b9-0c4685b3613b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetProvisionedLimit

Returns the current provisioned limit for a specific API category.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetProvisionedLimit
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "LimitDefinition": {
    "LimitClass": "API_CATEGORY",
    "Attributes": {
      "key": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: f76f6810-4080-4b6b-9391-bdb2ed990e1a
content-length: 152
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "The limit definition must include the attribute Category to identify the API_CATEGORY limit it means."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetSigningCertificate

Given a user pool ID, returns the signing certificate for SAML 2.0 federation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetSigningCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c74d814c-4459-40a3-a04e-faeda56d0563
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetTokensFromRefreshToken

Given a refresh token, issues new ID, access, and optionally refresh tokens for the user who owns the submitted token.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetTokensFromRefreshToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1425
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RefreshToken": "<redacted>",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 01fe737b-f041-442f-93a7-ffdbaf733f6a
content-length: 91
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUICustomization

Given a user pool ID or app client, returns information about classic hosted UI branding that you applied, if any.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUICustomization
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0dc722d6-7abd-4b1f-8c79-33c4e777e97b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetUser

Gets user attributes and and MFA settings for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: ef6e122c-b6fd-463e-a9b7-144c14aede15
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-getuser) for a successful call.

### GetUserAttributeVerificationCode

Given an attribute name, sends a user attribute verification code for the specified attribute name to the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserAttributeVerificationCode
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "AttributeName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: dcd82e03-1aef-40e0-a2b8-4007057685c2
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUserAuthFactors

Lists the authentication options for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserAuthFactors
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 3d5cc3ea-3939-4d8a-b24e-d72b926d090d
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUserPoolMfaConfig

Given a user pool ID, returns configuration for sign-in with WebAuthn authenticators and for multi-factor authentication (MFA).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserPoolMfaConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fb6aaf52-14d6-4134-9a4d-db5100583338
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GlobalSignOut

Invalidates the identity, access, and refresh tokens that Amazon Cognito issued to a user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GlobalSignOut
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: cd578bc3-f795-48cb-ba07-417ceba28a4e
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### InitiateAuth

Declares an authentication flow and initiates sign-in for a user in the Amazon Cognito user directory.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_SRP_AUTH",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 5ee6a7dd-4bbe-438a-ada9-480f323a1d10
content-length: 159
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value at 'authParameters' failed to satisfy constraint: Member must not be null"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-initiateauth) for a successful call.

### ListDevices

Lists the devices that Amazon Cognito has registered to the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListDevices
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 66955ca0-bee9-4001-84ae-a00ded046b41
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListGroups

Given a user pool ID, returns user pool groups and their details.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 28e82a54-8883-43d2-ba83-a91ac0316925
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListIdentityProviders

Given a user pool ID, returns information about configured identity providers (IdPs).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListIdentityProviders
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1de3a4f8-8b6a-4249-9fdb-33eba879da69
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListResourceServers

Given a user pool ID, returns all resource servers and their details.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListResourceServers
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 27ecba0a-8165-42bd-9960-6d928e6c99ee
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists the tags that are assigned to an Amazon Cognito user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 4850dfc1-a134-4df8-a1de-cd83a4592d1a
content-length: 144
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid user pool ARN: arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListTerms

Returns details about all terms documents for the requested user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3dc4eb48-58b0-4424-8cf0-32a7a2fec8e9
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserImportJobs

Given a user pool ID, returns user import jobs and their details.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserImportJobs
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "MaxResults": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fa7c5f47-d471-421a-a7ca-def36501f4f4
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserPoolClientSecrets

Lists all client secrets associated with a user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPoolClientSecrets
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 07a85d5c-96df-46f2-980b-e5ac968dcbf8
content-length: 112
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListUserPoolClients

Given a user pool ID, lists app clients.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPoolClients
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ecce4536-0d5c-47a2-8d04-883a5a87428c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserPoolReplicas

Lists all replicas for a user pool, including both primary and secondary replicas.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPoolReplicas
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ed8bf064-0e91-4e29-a610-be718e982019
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserPools

Lists user pools and their details in the current Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPools
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MaxResults": 1
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7484640b-afc5-4fd9-8bbb-b20be7ba3ee7
content-length: 174
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "UserPools": [
    {
      "Id": "us-east-1_51824c2d5",
      "Name": "example",
      "LambdaConfig": {},
      "LastModifiedDate": 1798748039.119,
      "CreationDate": 1798748039.119,
      "ReplicaRegions": [
        "us-east-1"
      ]
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListUsers

Given a user pool ID, returns a list of users and their basic details in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUsers
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 94f4ed78-a073-4908-85a8-4c2904b04706
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUsersInGroup

Given a user pool ID and a group name, returns a list of users in the group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUsersInGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4d0c9fbe-c0d5-4e0a-9139-a0f883f66470
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListWebAuthnCredentials

Generates a list of the currently signed-in user's registered passkey, or WebAuthn, credentials.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListWebAuthnCredentials
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 8d4175f2-2f2f-48aa-95d9-b445cd88a1c5
content-length: 68
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### ResendConfirmationCode

Resends the code that confirms a new account for a user who has signed up in your user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ResendConfirmationCode
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 70f6d776-fcbf-419a-912c-bf70839c1440
content-length: 92
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Username/client id combination not found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RespondToAuthChallenge

Some API operations in a user pool generate a challenge, like a prompt for an MFA code, for device authentication that bypasses MFA, or for a custom authentication challenge.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.RespondToAuthChallenge
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "ChallengeName": "SMS_MFA"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: fc451823-4575-4896-8310-491868b32d97
content-length: 85
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter Session"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### RevokeToken

Revokes all of the access tokens generated by, and at the same time as, the specified refresh token.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.RevokeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Token": "<redacted>",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: UnauthorizedException:
x-amzn-requestid: b25458cc-6180-478c-8f56-cdd3c5df81c6
content-length: 65
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "UnauthorizedException",
  "message": "Invalid client id."
}
```

`400` `UnauthorizedException`.

### SetLogDeliveryConfiguration

Sets up or modifies the logging configuration of a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetLogDeliveryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "LogConfigurations": [
    {
      "LogLevel": "ERROR",
      "EventSource": "userNotification"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ec3313c6-0bc2-4382-8c23-0402d5bca9d1
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetRiskConfiguration

Configures threat protection for a user pool or app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetRiskConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3e8f39fa-e73a-4cb1-8c84-1304be349518
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetUICustomization

Configures UI branding settings for domains with the hosted UI (classic) branding version.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUICustomization
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 20785c11-1006-4a18-bb32-15115fea013a
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetUserMFAPreference

Set the user's multi-factor authentication (MFA) method preference, including which MFA factors are activated and if any are preferred.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUserMFAPreference
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: cfee1e5c-112e-487d-8c58-9b2a5ffa010e
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SetUserPoolMfaConfig

Sets user pool multi-factor authentication (MFA) and passkey configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUserPoolMfaConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 30dde415-e5eb-4fbd-a552-d70b5f277190
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetUserSettings

This action is no longer supported.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUserSettings
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "MFAOptions": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 098ced81-e8ae-4214-aec4-e1ed240b45d3
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SignUp

Registers a user with an app client and requests a user name, password, and user attributes in the user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SignUp
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 07b567e2-caef-446d-86fd-12bd578925dd
content-length: 91
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartUserImportJob

Instructs your user pool to start importing users from a CSV file that contains their usernames and attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.StartUserImportJob
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 99fa7826-fece-4d5d-b3c1-f6f261a5e6cb
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'jobId' failed to satisfy constraint: Member must satisfy regular expression pattern: import-[0-9a-zA-Z-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### StartWebAuthnRegistration

Requests credential creation options from your user pool for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.StartWebAuthnRegistration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 2a20dae3-acb1-407e-95fa-a770d1440708
content-length: 68
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### StopUserImportJob

Instructs your user pool to stop a running job that's importing users from a CSV file that contains their usernames and attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.StopUserImportJob
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 635d9ad4-9ddb-4c64-abaa-720f3878c016
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'jobId' failed to satisfy constraint: Member must satisfy regular expression pattern: import-[0-9a-zA-Z-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### TagResource

Assigns a set of tags to an Amazon Cognito user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example",
  "Tags": {
    "key": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 4af03922-d5ca-403a-ad4c-5f82a97ad76b
content-length: 144
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid user pool ARN: arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UntagResource

Given tag IDs that you previously assigned to a user pool, removes them.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 1c8ca58f-4ee0-46a7-8600-138c936d755c
content-length: 144
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid user pool ARN: arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateAuthEventFeedback

Provides the feedback for an authentication event generated by threat protection features.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateAuthEventFeedback
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "EventId": "example",
  "FeedbackToken": "example",
  "FeedbackValue": "Valid"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4a0c7ff3-6d67-4476-bda9-3ac56d4fa4c1
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateDeviceStatus

Updates the status of a the currently signed-in user's device so that it is marked as remembered or not remembered for the purpose of device authentication.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateDeviceStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 22f2c9a3-b22a-4f59-a765-d92317857641
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateGroup

Given the name of a user pool group, updates any of the properties for precedence, IAM role, or description.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3f7bf772-0dcc-49a1-9683-43b57f5a89c9
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateIdentityProvider

Modifies the configuration and trust relationship between a third-party identity provider (IdP) and a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: bdee6310-bd0d-46e6-94f2-6e52672122d9
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateManagedLoginBranding

Configures the branding settings for a user pool style.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateManagedLoginBranding
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: e9a46be7-5f90-4bf2-b769-24ba0eea4828
content-length: 88
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter UserPoolId"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateProvisionedLimit

Sets the provisioned limit for a specific API category.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateProvisionedLimit
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "LimitDefinition": {
    "LimitClass": "API_CATEGORY",
    "Attributes": {
      "key": "example"
    }
  },
  "RequestedLimitValue": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 26b2e924-9639-42af-b14f-03dae4540447
content-length: 152
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "The limit definition must include the attribute Category to identify the API_CATEGORY limit it means."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateResourceServer

Updates the name and scopes of a resource server.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 485af40e-304d-4afa-9c61-dd7ae61d4371
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateTerms

Modifies existing terms documents for the requested app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8b312036-fa05-4822-9a9f-f8a918f0f5ff
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'termsId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateUserAttributes

Updates the currently signed-in user's attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1145
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserAttributes": [
    {
      "Name": "example"
    }
  ],
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: ea5384a9-b637-47b6-8536-b42b52c6c658
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateUserPool

Updates the configuration of a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 120edda9-c552-4f6e-b25d-12bfd6b75ae2
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateUserPoolClient

Given a user pool app client ID, updates the configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: fc34032d-46e9-4608-b0e2-58d9437111de
content-length: 112
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateUserPoolDomain

A user pool domain hosts managed login, an authorization server and web server for authentication in your application.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 61d5a955-5cc1-4de6-a057-7dcc7bfe52a2
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateUserPoolReplica

Updates replica-specific settings for a user pool replica.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPoolReplica
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example",
  "Status": "ACTIVE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e839d03c-bd6b-4dcc-ad9e-b4694d6d63fb
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### VerifySoftwareToken

Registers the current user's time-based one-time password (TOTP) authenticator with a code generated in their authenticator app from a private key that's supplied by your user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.VerifySoftwareToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserCode": "100000"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 0cc47dc2-f84b-41ff-b102-2355834622a3
content-length: 68
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### VerifyUserAttribute

Submits a verification code for a signed-in user who has added or changed a value of an auto-verified attribute.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.VerifyUserAttribute
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 1150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "AttributeName": "example",
  "Code": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 7e09e3b3-be2a-4531-8cb6-4f765f4e1d09
content-length: 96
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_240871187 does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/cognito-idp/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Cognito User Pools answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `message`, plus the `x-amzn-errortype` header.
